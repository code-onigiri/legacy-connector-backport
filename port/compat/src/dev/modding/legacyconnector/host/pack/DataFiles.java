package dev.modding.legacyconnector.host.pack;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.modding.legacyconnector.host.recipe.StackCodecs;
import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import java.util.function.Supplier;
import net.minecraft.server.packs.PackResources;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import net.minecraft.server.packs.repository.ServerPacksSource;
import net.minecraft.server.packs.resources.IoSupplier;
import net.minecraft.resources.ResourceLocation;
import org.slf4j.LoggerFactory;

/**
 * The contents of data files, between the form of 1.21.1 the layer writes and reads and the one 1.20.1 has. The names of the folders are the
 * business of {@code port/rules/replace-20-data.txt}; here it is what differs inside a file: the result of a recipe, ingredients with
 * components, the icon of an advancement, and number providers.
 */
public final class DataFiles {

    private DataFiles() {
    }

    /** The folder of the tags of a registry; {@code kind} is its name in 1.21.1. */
    public static String tagFolder(String kind) {
        return switch (kind) {
            case "item", "block", "entity_type", "fluid", "game_event" -> kind + "s";
            default -> kind;
        };
    }

    /** Whether two results of recipes, in either form, are stacks with the same data (the count aside). */
    public static boolean sameData(JsonObject a, JsonObject b) {
        try {
            return java.util.Objects.equals(StackCodecs.convert(a).get("nbt"), StackCodecs.convert(b).get("nbt"));
        } catch (RuntimeException e) {
            return false; // an item that is not there
        }
    }

    // ------------------------------------------------------------------ writing

    /** The file at {@code path} of a generated pack, turned into the form of 1.20.1 when the game reads it. */
    public static Supplier<byte[]> convert(String path, Supplier<byte[]> file) {
        if (file == null || !path.startsWith("data/") || !path.endsWith(".json")) return file;
        String[] parts = path.split("/", 5);
        if (parts.length < 4) return file;
        return switch (parts[2]) {
            case "recipes" -> () -> rewrite(path, file.get(), DataFiles::recipe);
            case "advancements" -> () -> rewrite(path, file.get(), DataFiles::advancement);
            case "dimension_type", "worldgen" -> () -> rewrite(path, file.get(), DataFiles::providers);
            default -> file;
        };
    }

    private static byte[] rewrite(String path, byte[] bytes, java.util.function.Predicate<JsonObject> change) {
        try {
            JsonElement json = JsonParser.parseString(new String(bytes, StandardCharsets.UTF_8));
            return json.isJsonObject() && change.test(json.getAsJsonObject()) ? json.toString().getBytes(StandardCharsets.UTF_8) : bytes;
        } catch (RuntimeException e) {
            LoggerFactory.getLogger("LegacyConnector/Pack").warn("{} stays in the form of 1.21.1: {}", path, e.toString());
            return bytes;
        }
    }

    /** Changes a recipe in place; whether anything changed. */
    static boolean recipe(JsonObject recipe) {
        boolean changed = false;
        String type = recipe.has("type") && recipe.get("type").isJsonPrimitive() ? recipe.get("type").getAsString() : "";
        if (type.equals("minecraft:stonecutting") && recipe.get("result") instanceof JsonObject result) {
            recipe.addProperty("count", result.has("count") ? result.get("count").getAsInt() : 1);
            recipe.addProperty("result", (result.has("id") ? result.get("id") : result.get("item")).getAsString());
            changed = true;
        } else if (!type.startsWith("legacyconnector:")) { // the layer's own recipes read both forms
            for (String key : new String[] {"result", "container"}) {
                JsonElement stack = recipe.get(key);
                if (isStack(stack)) {
                    recipe.add(key, StackCodecs.convert(stack.getAsJsonObject()));
                    changed = true;
                } else if (stack instanceof JsonArray list) {
                    // Farmer's Delight: {"item": {"id", "count"}, "chance"} was {"item", "count", "chance"}
                    for (JsonElement e : list) {
                        if (!(e instanceof JsonObject entry) || !isStack(entry.get("item"))) continue;
                        StackCodecs.convert(entry.remove("item").getAsJsonObject()).entrySet().forEach(p -> entry.add(p.getKey(), p.getValue()));
                        changed = true;
                    }
                }
            }
        }
        for (String key : new String[] {"ingredient", "ingredients", "key", "base", "addition", "template"}) {
            JsonElement old = recipe.get(key);
            if (old == null) continue;
            JsonElement now = key.equals("ingredients") && old instanceof JsonArray list ? eachIngredient(list) : ingredients(old);
            if (now == old) continue;
            recipe.add(key, now);
            changed = true;
        }
        return changed;
    }

    private static boolean isStack(JsonElement e) {
        return e instanceof JsonObject o && o.has("id") && !o.has("amount"); // with an amount it is a fluid
    }

    /** The list of a shapeless recipe: the alternatives of one ingredient stay an array inside it, or each would be asked for as well. */
    private static JsonElement eachIngredient(JsonArray list) {
        JsonArray out = new JsonArray();
        boolean changed = false;
        for (JsonElement x : list) {
            JsonElement y = ingredients(x);
            changed |= y != x;
            out.add(y);
        }
        return changed ? out : list;
    }

    /** The element with every ingredient in it that names components as one that names NBT; the same object when there is none. */
    private static JsonElement ingredients(JsonElement e) {
        if (e instanceof JsonArray a) {
            JsonArray out = new JsonArray();
            boolean changed = false;
            for (JsonElement x : a) {
                JsonElement y = ingredients(x);
                changed |= y != x;
                // 1.20.1 takes alternatives as an array only, and none in an array inside another
                if (y != x && y instanceof JsonArray list) out.addAll(list);
                else out.add(y);
            }
            return changed ? out : e;
        }
        if (!(e instanceof JsonObject o)) return e;
        String type = o.has("type") && o.get("type").isJsonPrimitive() ? o.get("type").getAsString() : "";
        if (type.endsWith("forge:components")) return components(o);
        if (type.endsWith("forge:compound") && o.has("children")) return ingredients(o.get("children"));
        JsonObject out = null;
        for (var entry : o.entrySet()) {
            JsonElement y = ingredients(entry.getValue());
            if (y == entry.getValue()) continue;
            if (out == null) out = o.deepCopy();
            out.add(entry.getKey(), y);
        }
        return out == null ? e : out;
    }

    private static JsonElement components(JsonObject o) {
        JsonArray items = new JsonArray();
        if (o.get("items") instanceof JsonArray list) items.addAll(list);
        else items.add(o.get("items"));
        boolean strict = o.has("strict") && o.get("strict").getAsBoolean();
        JsonArray out = new JsonArray();
        for (JsonElement item : items) {
            JsonObject stack = new JsonObject();
            stack.add("id", item);
            if (o.has("components")) stack.add("components", o.get("components"));
            JsonObject now = StackCodecs.convert(stack);
            if (now.has("nbt")) now.addProperty("type", strict ? "forge:nbt" : "forge:partial_nbt");
            out.add(now);
        }
        return out.size() == 1 ? out.get(0) : out;
    }

    static boolean advancement(JsonObject advancement) {
        if (!(advancement.get("display") instanceof JsonObject display) || !(display.get("icon") instanceof JsonObject icon) || !icon.has("id")) return false;
        display.add("icon", StackCodecs.convert(icon));
        return true;
    }

    private static final java.util.Set<String> RANGES = java.util.Set.of("uniform", "biased_to_bottom", "clamped", "clamped_normal", "trapezoid");

    /**
     * Int and float providers with a range keep it under {@code value} in 1.20.1. Height providers of the same names, whose bounds are objects,
     * do not, and neither does anything else with such bounds ({@code range_choice} of the density functions).
     */
    static boolean providers(JsonElement e) {
        boolean changed = false;
        if (e instanceof JsonArray a) {
            for (JsonElement x : a) changed |= providers(x);
        } else if (e instanceof JsonObject o) {
            for (var entry : o.entrySet()) changed |= providers(entry.getValue());
            JsonElement type = o.get("type"), least = o.has("min_inclusive") ? o.get("min_inclusive") : o.get("min");
            if (!o.has("value") && type != null && type.isJsonPrimitive() && least != null && least.isJsonPrimitive()
                    && RANGES.contains(type.getAsString().replaceFirst("^minecraft:", ""))) {
                JsonObject value = new JsonObject();
                for (String key : new java.util.ArrayList<>(o.keySet())) if (!key.equals("type")) value.add(key, o.remove(key));
                o.add("value", value);
                changed = true;
            }
        }
        return changed;
    }

    // ------------------------------------------------------------------ reading

    /** The game's own data pack, whose recipes are given in the form of 1.21.1 (the result as an object with an {@code id}). */
    public static PackResources vanillaPack() {
        return new Vanilla(ServerPacksSource.createVanillaPackSource());
    }

    /** Changes a recipe of 1.20.1 in place. */
    static void modern(JsonObject recipe) {
        JsonElement result = recipe.get("result");
        if (result == null) return;
        JsonObject now;
        if (result.isJsonPrimitive()) {
            now = new JsonObject();
            now.add("id", result);
            if (recipe.has("count")) now.add("count", recipe.remove("count"));
        } else if (result.isJsonObject() && result.getAsJsonObject().has("item")) {
            now = result.getAsJsonObject();
            now.add("id", now.remove("item"));
        } else {
            return;
        }
        recipe.add("result", now);
    }

    private record Vanilla(PackResources pack) implements PackResources {
        @Override
        public IoSupplier<InputStream> getRootResource(String... path) {
            return pack.getRootResource(path);
        }

        @Override
        public IoSupplier<InputStream> getResource(PackType type, ResourceLocation id) {
            return read(type, id, pack.getResource(type, id));
        }

        @Override
        public void listResources(PackType type, String namespace, String path, ResourceOutput output) {
            pack.listResources(type, namespace, path, (id, file) -> output.accept(id, read(type, id, file)));
        }

        private static IoSupplier<InputStream> read(PackType type, ResourceLocation id, IoSupplier<InputStream> file) {
            if (file == null || type != PackType.SERVER_DATA || !id.getPath().startsWith("recipes/")) return file;
            return () -> {
                byte[] bytes;
                try (InputStream in = file.get()) {
                    bytes = in.readAllBytes();
                }
                return new ByteArrayInputStream(rewrite(id.toString(), bytes, recipe -> {
                    modern(recipe);
                    return true;
                }));
            };
        }

        @Override
        public Set<String> getNamespaces(PackType type) {
            return pack.getNamespaces(type);
        }

        @Override
        public <T> T getMetadataSection(MetadataSectionSerializer<T> serializer) throws java.io.IOException {
            return pack.getMetadataSection(serializer);
        }

        @Override
        public String packId() {
            return pack.packId();
        }

        @Override
        public boolean isBuiltin() {
            return pack.isBuiltin();
        }

        @Override
        public void close() {
            pack.close();
        }
    }

    /** Replaces the item of a recipe's result, in either form, by its swap; the data of the result is dropped. */
    public static boolean swapResult(JsonObject recipe, java.util.Map<String, String> results) {
        if (!recipe.has("result") || !recipe.get("result").isJsonObject()) return false;
        JsonObject result = recipe.getAsJsonObject("result");
        String key = result.has("item") ? "item" : "id";
        if (!result.has(key) || !result.get(key).isJsonPrimitive()) return false;
        String to = results.get(result.get(key).getAsString());
        if (to == null) return false;
        result.addProperty(key, to);
        result.remove("components");
        result.remove("nbt");
        return true;
    }
}
