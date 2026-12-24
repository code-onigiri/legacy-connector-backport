package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import dev.modding.legacyconnector.host.Codecs;
import dev.modding.legacyconnector.host.component.Components;
import dev.modding.legacyconnector.host.component.DataComponentPatch;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.TagParser;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Item stacks in data files. Reads the forms of both versions: {@code id} or {@code item}, {@code count} or {@code Count}, and the data as
 * {@code components}, {@code tag} or {@code nbt}. Writes the form 1.20.1 recipes have ({@code item}, {@code count}, {@code nbt}).
 */
public final class StackCodecs {
    public static final Codec<ItemStack> ITEM = JsonCodecs.of(json -> read(json, true), StackCodecs::write);
    /** A single item, whatever count is given. */
    public static final Codec<ItemStack> SINGLE_ITEM = JsonCodecs.of(json -> read(json, false), stack -> write(stack.copyWithCount(1)));

    private StackCodecs() {
    }

    /** An item stack in the form of 1.21.1 ({@code id}, {@code components}) as recipes and icons of 1.20.1 name it. */
    public static JsonObject convert(JsonObject stack) {
        JsonObject o = write(read(stack, true));
        if (stack.has("count")) o.add("count", stack.get("count"));
        return o;
    }

    static ItemStack read(JsonElement json, boolean counted) {
        if (json.isJsonPrimitive()) return new ItemStack(item(json.getAsString()));
        JsonObject o = GsonHelper.convertToJsonObject(json, "item");
        String id = o.has("id") ? GsonHelper.getAsString(o, "id") : GsonHelper.getAsString(o, "item");
        int count = o.has("count") ? GsonHelper.getAsInt(o, "count") : GsonHelper.getAsInt(o, "Count", 1);
        ItemStack stack = new ItemStack(item(id), counted ? count : 1);
        JsonElement tag = o.has("nbt") ? o.get("nbt") : o.get("tag");
        if (tag != null && !tag.isJsonNull()) stack.setTag(tag(tag));
        if (o.has("components")) Components.apply(stack, Codecs.getOrThrow(DataComponentPatch.CODEC.parse(JsonOps.INSTANCE, o.get("components")), JsonSyntaxException::new));
        return stack;
    }

    private static Item item(String id) {
        ResourceLocation key = new ResourceLocation(id);
        return BuiltInRegistries.ITEM.getOptional(key).orElseThrow(() -> new JsonSyntaxException("Unknown item '" + key + "'"));
    }

    private static CompoundTag tag(JsonElement json) {
        if (!json.isJsonPrimitive()) return (CompoundTag) JsonOps.INSTANCE.convertTo(NbtOps.INSTANCE, json);
        try {
            return TagParser.parseTag(json.getAsString());
        } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
            throw new JsonSyntaxException("Invalid NBT: " + e.getMessage(), e);
        }
    }

    static JsonObject write(ItemStack stack) {
        JsonObject o = new JsonObject();
        o.addProperty("item", BuiltInRegistries.ITEM.getKey(stack.getItem()).toString());
        if (stack.getCount() != 1) o.addProperty("count", stack.getCount());
        if (stack.hasTag()) o.addProperty("nbt", stack.getTag().toString());
        return o;
    }
}
