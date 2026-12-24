package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.MapCodec;
import dev.modding.legacyconnector.host.network.MinecraftCodecs;
import dev.modding.legacyconnector.host.network.RegistryFriendlyByteBuf;
import dev.modding.legacyconnector.host.network.StreamCodec;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.NonNullList;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.item.crafting.Ingredient;

/** The grid of a shaped recipe. Rows and columns without an ingredient at the edges are cut off when it is read. */
public record ShapedRecipePattern(int width, int height, NonNullList<Ingredient> ingredients, Optional<ShapedRecipePattern.Data> data) {
    /** The rows as they stand in the file. */
    public record Data(Map<Character, Ingredient> key, List<String> pattern) {
    }

    public static final MapCodec<ShapedRecipePattern> MAP_CODEC = JsonCodecs.map(ShapedRecipePattern::read, ShapedRecipePattern::toJson);
    public static final StreamCodec<RegistryFriendlyByteBuf, ShapedRecipePattern> STREAM_CODEC = StreamCodec.of((out, p) -> {
        out.writeVarInt(p.width);
        out.writeVarInt(p.height);
        for (Ingredient i : p.ingredients) MinecraftCodecs.INGREDIENT.encode(out, i);
    }, in -> {
        int width = in.readVarInt(), height = in.readVarInt();
        NonNullList<Ingredient> list = NonNullList.withSize(width * height, Ingredient.EMPTY);
        list.replaceAll(i -> MinecraftCodecs.INGREDIENT.decode(in));
        return new ShapedRecipePattern(width, height, list, Optional.empty());
    });

    public static ShapedRecipePattern of(net.minecraft.world.item.crafting.ShapedRecipe recipe) {
        return new ShapedRecipePattern(recipe.getWidth(), recipe.getHeight(), recipe.getIngredients(), Optional.empty());
    }

    public static ShapedRecipePattern of(Map<Character, Ingredient> key, String... pattern) {
        return of(key, List.of(pattern));
    }

    public static ShapedRecipePattern of(Map<Character, Ingredient> key, List<String> pattern) {
        String[] rows = shrink(pattern);
        int width = rows.length == 0 ? 0 : rows[0].length();
        NonNullList<Ingredient> list = NonNullList.withSize(width * rows.length, Ingredient.EMPTY);
        for (int y = 0; y < rows.length; y++) {
            for (int x = 0; x < width; x++) {
                char c = rows[y].charAt(x);
                Ingredient i = c == ' ' ? Ingredient.EMPTY : key.get(c);
                if (i == null) throw new JsonSyntaxException("Pattern references symbol '" + c + "' but it's not defined in the key");
                list.set(x + y * width, i);
            }
        }
        return new ShapedRecipePattern(width, rows.length, list, Optional.of(new Data(Map.copyOf(key), List.copyOf(pattern))));
    }

    private static String[] shrink(List<String> rows) {
        int left = Integer.MAX_VALUE, right = -1, top = -1, bottom = -1;
        for (int y = 0; y < rows.size(); y++) {
            String row = rows.get(y);
            if (row.length() != rows.get(0).length()) throw new JsonSyntaxException("Invalid pattern: each row must be the same width");
            if (row.isBlank()) continue;
            int last = row.length() - 1;
            while (row.charAt(last) == ' ') last--;
            int first = 0;
            while (row.charAt(first) == ' ') first++;
            left = Math.min(left, first);
            right = Math.max(right, last);
            if (top < 0) top = y;
            bottom = y;
        }
        if (top < 0) return new String[0];
        List<String> out = new ArrayList<>();
        for (int y = top; y <= bottom; y++) out.add(rows.get(y).substring(left, right + 1));
        return out.toArray(String[]::new);
    }

    private static ShapedRecipePattern read(JsonObject json) {
        Map<Character, Ingredient> key = new HashMap<>();
        for (var e : GsonHelper.getAsJsonObject(json, "key").entrySet()) {
            if (e.getKey().length() != 1 || e.getKey().equals(" ")) throw new JsonSyntaxException("Invalid key entry: '" + e.getKey() + "'");
            key.put(e.getKey().charAt(0), Ingredient.fromJson(e.getValue(), false));
        }
        List<String> rows = new ArrayList<>();
        for (var row : GsonHelper.getAsJsonArray(json, "pattern")) rows.add(GsonHelper.convertToString(row, "pattern"));
        return of(key, rows);
    }

    JsonObject toJson() {
        Data d = data.orElseGet(this::named);
        JsonObject key = new JsonObject();
        d.key.forEach((c, i) -> key.add(String.valueOf(c), i.toJson()));
        JsonArray rows = new JsonArray();
        d.pattern.forEach(rows::add);
        JsonObject json = new JsonObject();
        json.add("pattern", rows);
        json.add("key", key);
        return json;
    }

    /** Gives every ingredient a letter. */
    private Data named() {
        Map<Character, Ingredient> key = new HashMap<>();
        List<String> rows = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            StringBuilder row = new StringBuilder();
            for (int x = 0; x < width; x++) {
                Ingredient i = ingredients.get(x + y * width);
                char c = ' ';
                if (!i.isEmpty() || !i.isVanilla()) {
                    c = key.entrySet().stream().filter(e -> e.getValue() == i).map(Map.Entry::getKey).findFirst().orElse((char) ('A' + key.size()));
                    key.put(c, i);
                }
                row.append(c);
            }
            rows.add(row.toString());
        }
        return new Data(key, rows);
    }

    /** Whether the grid holds the pattern, or its mirror image. */
    public boolean matches(CraftingContainer grid) {
        for (int x = 0; x <= grid.getWidth() - width; x++) {
            for (int y = 0; y <= grid.getHeight() - height; y++) {
                if (matches(grid, x, y, false) || matches(grid, x, y, true)) return true;
            }
        }
        return false;
    }

    private boolean matches(CraftingContainer grid, int left, int top, boolean mirrored) {
        for (int x = 0; x < grid.getWidth(); x++) {
            for (int y = 0; y < grid.getHeight(); y++) {
                int px = x - left, py = y - top;
                Ingredient i = px >= 0 && py >= 0 && px < width && py < height ? ingredients.get((mirrored ? width - px - 1 : px) + py * width) : Ingredient.EMPTY;
                if (!i.test(grid.getItem(x + y * grid.getWidth()))) return false;
            }
        }
        return true;
    }
}
