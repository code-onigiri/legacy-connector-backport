package dev.modding.legacyconnector.host.component;

import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.function.Consumer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.TagParser;
import net.minecraft.world.item.ItemStack;

public final class CustomData {
    public static final CustomData EMPTY = new CustomData(new CompoundTag());
    /** Reads the text of a tag too, as recipes name data ({@code TagParser.AS_CODEC} of 1.21.1). */
    private static final Codec<CompoundTag> TEXT = Codec.STRING.comapFlatMap(text -> {
        try {
            return DataResult.success(TagParser.parseTag(text));
        } catch (CommandSyntaxException e) {
            return DataResult.error(e::getMessage);
        }
    }, CompoundTag::toString);
    public static final Codec<CustomData> CODEC = Codec.either(CompoundTag.CODEC, TEXT).xmap(e -> new CustomData(e.map(t -> t, t -> t)), d -> Either.left(d.tag));

    private final CompoundTag tag;

    private CustomData(CompoundTag tag) {
        this.tag = tag;
    }

    public static CustomData of(CompoundTag tag) {
        return new CustomData(tag.copy());
    }

    /** Without a copy, for a tag nobody changes. */
    static CustomData wrap(CompoundTag tag) {
        return new CustomData(tag);
    }

    public static void update(DataComponentType<CustomData> type, ItemStack stack, Consumer<CompoundTag> change) {
        set(type, stack, Components.getOrDefault(stack, type, EMPTY).update(change).tag);
    }

    public static void set(DataComponentType<CustomData> type, ItemStack stack, CompoundTag tag) {
        Components.set(stack, type, tag.isEmpty() ? null : of(tag));
    }

    public CustomData update(Consumer<CompoundTag> change) {
        CompoundTag copy = copyTag();
        change.accept(copy);
        return new CustomData(copy);
    }

    public boolean matchedBy(CompoundTag expected) {
        return NbtUtils.compareNbt(expected, tag, true);
    }

    public boolean contains(String key) {
        return tag.contains(key);
    }

    public int size() {
        return tag.size();
    }

    public boolean isEmpty() {
        return tag.isEmpty();
    }

    public CompoundTag copyTag() {
        return tag.copy();
    }

    /** To be read only. */
    public CompoundTag getUnsafe() {
        return tag;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CustomData d && tag.equals(d.tag);
    }

    @Override
    public int hashCode() {
        return tag.hashCode();
    }

    @Override
    public String toString() {
        return tag.toString();
    }
}
