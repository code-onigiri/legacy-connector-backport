package dev.modding.legacyconnector.host.component;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.StringJoiner;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.advancements.critereon.BlockPredicate;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.util.ExtraCodecs;

public final class AdventureModePredicate {
    /** A block predicate as 1.21.1 writes it: {@code blocks} is an id, a list of them or a tag. */
    public static final Codec<BlockPredicate> BLOCK_CODEC = ExtraCodecs.JSON.comapFlatMap(AdventureModePredicate::parse, AdventureModePredicate::write);
    private static final Codec<AdventureModePredicate> FULL = RecordCodecBuilder.create(i -> i.group(BLOCK_CODEC.listOf().fieldOf("predicates").forGetter(p -> p.predicates),
            Codec.BOOL.optionalFieldOf("show_in_tooltip", true).forGetter(p -> p.showInTooltip)).apply(i, AdventureModePredicate::new));
    public static final Codec<AdventureModePredicate> CODEC = Codec.either(FULL, BLOCK_CODEC).xmap(e -> e.map(p -> p, b -> new AdventureModePredicate(List.of(b), true)), Either::left);

    private final List<BlockPredicate> predicates;
    private final boolean showInTooltip;

    public AdventureModePredicate(List<BlockPredicate> predicates, boolean showInTooltip) {
        this.predicates = List.copyOf(predicates);
        this.showInTooltip = showInTooltip;
    }

    public AdventureModePredicate withTooltip(boolean show) {
        return new AdventureModePredicate(predicates, show);
    }

    public boolean showInTooltip() {
        return showInTooltip;
    }

    private static DataResult<BlockPredicate> parse(JsonElement json) {
        try {
            JsonObject o = json.getAsJsonObject().deepCopy();
            JsonElement blocks = o.remove("blocks");
            if (blocks != null && blocks.isJsonPrimitive() && blocks.getAsString().startsWith("#")) {
                o.addProperty("tag", blocks.getAsString().substring(1));
            } else if (blocks != null) {
                JsonArray list = new JsonArray();
                if (blocks.isJsonArray()) list.addAll(blocks.getAsJsonArray());
                else list.add(blocks);
                o.add("blocks", list);
            }
            return DataResult.success(BlockPredicate.fromJson(o));
        } catch (RuntimeException e) {
            return DataResult.error(() -> "Not a block predicate: " + json + ": " + e);
        }
    }

    private static JsonElement write(BlockPredicate predicate) {
        JsonElement json = predicate.serializeToJson();
        JsonObject out = new JsonObject();
        if (!json.isJsonObject()) return out;
        JsonObject o = json.getAsJsonObject();
        if (o.has("tag")) out.addProperty("blocks", "#" + o.get("tag").getAsString());
        else if (o.has("blocks")) out.add("blocks", o.getAsJsonArray("blocks").size() == 1 ? o.getAsJsonArray("blocks").get(0) : o.get("blocks"));
        for (String key : List.of("state", "nbt")) if (o.has(key) && !o.get(key).isJsonNull()) out.add(key, o.get(key));
        return out;
    }

    /** From {@code CanDestroy} or {@code CanPlaceOn}, block arguments of commands: {@code #tag} or {@code id[property=value]{nbt}}. */
    static AdventureModePredicate load(ListTag list, boolean showInTooltip) {
        List<BlockPredicate> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) {
            Matcher m = ARGUMENT.matcher(list.getString(i));
            if (!m.matches()) continue;
            JsonObject o = new JsonObject();
            o.addProperty("blocks", m.group(1));
            if (m.group(2) != null && !m.group(2).isBlank()) {
                JsonObject state = new JsonObject();
                for (String p : m.group(2).split(",")) if (p.indexOf('=') > 0) state.addProperty(p.substring(0, p.indexOf('=')).strip(), p.substring(p.indexOf('=') + 1).strip());
                o.add("state", state);
            }
            if (m.group(3) != null) o.addProperty("nbt", m.group(3));
            parse(o).result().ifPresent(out::add);
        }
        return out.isEmpty() ? null : new AdventureModePredicate(out, showInTooltip);
    }

    private static final Pattern ARGUMENT = Pattern.compile("(#?[a-z0-9_.:/-]+)(?:\\[(.*?)])?(\\{.*})?", Pattern.DOTALL);

    /** One argument for each block; a range of property values has no words in an argument and lets every value through. */
    ListTag save() {
        ListTag out = new ListTag();
        for (BlockPredicate predicate : predicates) {
            JsonObject o = write(predicate).getAsJsonObject();
            if (!o.has("blocks")) continue;
            StringBuilder rest = new StringBuilder();
            if (o.has("state")) {
                StringJoiner state = new StringJoiner(",", "[", "]").setEmptyValue("");
                for (Map.Entry<String, JsonElement> e : o.getAsJsonObject("state").entrySet()) if (e.getValue().isJsonPrimitive()) state.add(e.getKey() + "=" + e.getValue().getAsString());
                rest.append(state);
            }
            if (o.has("nbt")) rest.append(o.get("nbt").getAsString());
            if (o.get("blocks").isJsonArray()) for (JsonElement b : o.getAsJsonArray("blocks")) out.add(StringTag.valueOf(b.getAsString() + rest));
            else out.add(StringTag.valueOf(o.get("blocks").getAsString() + rest));
        }
        return out;
    }

    private Set<JsonElement> values() {
        return predicates.stream().map(AdventureModePredicate::write).collect(Collectors.toSet());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof AdventureModePredicate p && showInTooltip == p.showInTooltip && values().equals(p.values());
    }

    @Override
    public int hashCode() {
        return 31 * values().hashCode() + Boolean.hashCode(showInTooltip);
    }

    @Override
    public String toString() {
        return "AdventureModePredicate{predicates=" + values() + ", showInTooltip=" + showInTooltip + "}";
    }
}
