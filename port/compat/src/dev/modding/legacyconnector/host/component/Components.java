package dev.modding.legacyconnector.host.component;

import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import java.util.Map;
import java.util.Optional;
import java.util.function.Supplier;
import java.util.function.UnaryOperator;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ItemLike;
import net.minecraftforge.fluids.FluidStack;

/** The component methods of ItemStack and FluidStack. */
public final class Components {
    /** An empty stack is an empty map. */
    public static final Codec<ItemStack> OPTIONAL_CODEC = Codec.either(Codec.unboundedMap(Codec.STRING, Codec.PASSTHROUGH).comapFlatMap(
            map -> map.isEmpty() ? DataResult.success(ItemStack.EMPTY) : DataResult.error(() -> "Not empty"), stack -> Map.of()), ItemStack.CODEC)
            .xmap(e -> e.map(empty -> empty, stack -> stack), stack -> stack.isEmpty() ? Either.left(stack) : Either.right(stack));

    private Components() {
    }

    private static <T> T get(Item item, CompoundTag tag, DataComponentType<T> type) {
        T own = tag == null ? null : type.read(item, tag);
        return own != null ? own : ItemDefaults.get(item, type);
    }

    /** The tag with the component changed: null when nothing is left. The old tag stays as it is. */
    private static <T> CompoundTag with(Item item, CompoundTag tag, DataComponentType<T> type, T value) {
        CompoundTag out = StackTag.shallow(tag);
        if (tag != null && tag.isEmpty()) out.put(StackTag.KEPT, new CompoundTag());
        T usual = ItemDefaults.get(item, type);
        if (value == null && usual != null) type.writeRemoved(item, out);
        else type.write(item, out, value == null || value.equals(usual) ? null : value);
        // a tag without keys says that there is custom data and it is empty; beside other components an empty compound does
        if (out.size() == 1 && out.get(StackTag.KEPT) instanceof CompoundTag c && c.isEmpty()) return new CompoundTag();
        return out.isEmpty() ? null : out;
    }

    // ------------------------------------------------------------------ item stacks

    public static <T> T get(ItemStack stack, DataComponentType<? extends T> type) {
        return stack == ItemStack.EMPTY ? null : get(stack.getItem(), stack.getTag(), type);
    }

    public static <T> T get(ItemStack stack, Supplier<? extends DataComponentType<? extends T>> type) {
        return get(stack, type.get());
    }

    public static <T> T getOrDefault(ItemStack stack, DataComponentType<? extends T> type, T fallback) {
        T value = get(stack, type);
        return value != null ? value : fallback;
    }

    public static <T> T getOrDefault(ItemStack stack, Supplier<? extends DataComponentType<? extends T>> type, T fallback) {
        return getOrDefault(stack, type.get(), fallback);
    }

    public static boolean has(ItemStack stack, DataComponentType<?> type) {
        return get(stack, type) != null;
    }

    public static boolean has(ItemStack stack, Supplier<? extends DataComponentType<?>> type) {
        return has(stack, type.get());
    }

    /** @return the old value */
    @SuppressWarnings("unchecked")
    public static <T> T set(ItemStack stack, DataComponentType<? super T> type, T value) {
        if (stack == ItemStack.EMPTY) return null;
        T old = (T) get(stack, type);
        stack.setTag(with(stack.getItem(), stack.getTag(), (DataComponentType<T>) type, value));
        return old;
    }

    public static <T> T set(ItemStack stack, Supplier<? extends DataComponentType<? super T>> type, T value) {
        return set(stack, type.get(), value);
    }

    @SuppressWarnings("unchecked")
    public static <T> T remove(ItemStack stack, DataComponentType<? extends T> type) {
        return set(stack, (DataComponentType<T>) type, null);
    }

    public static <T> T remove(ItemStack stack, Supplier<? extends DataComponentType<? extends T>> type) {
        return remove(stack, type.get());
    }

    public static <T> T update(ItemStack stack, DataComponentType<T> type, T fallback, UnaryOperator<T> change) {
        return set(stack, type, change.apply(getOrDefault(stack, type, fallback)));
    }

    public static DataComponentMap all(ItemStack stack) {
        return stack.isEmpty() ? DataComponentMap.EMPTY : new DataComponentMap.OfStack(stack);
    }

    public static DataComponentMap defaults(ItemStack stack) {
        return stack.isEmpty() ? DataComponentMap.EMPTY : ItemDefaults.of(stack.getItem());
    }

    public static DataComponentPatch changes(ItemStack stack) {
        return stack.isEmpty() ? DataComponentPatch.EMPTY : DataComponentPatch.of(stack.getItem(), stack.getTag());
    }

    public static void apply(ItemStack stack, DataComponentPatch patch) {
        for (Map.Entry<DataComponentType<?>, Optional<?>> e : patch.entrySet()) setUnchecked(stack, e.getKey(), e.getValue().orElse(null));
    }

    public static void apply(ItemStack stack, DataComponentMap map) {
        for (TypedDataComponent<?> c : map) setUnchecked(stack, c.type(), c.value());
    }

    @SuppressWarnings("unchecked")
    private static <T> void setUnchecked(ItemStack stack, DataComponentType<T> type, Object value) {
        set(stack, type, (T) value);
    }

    /** Makes {@code patch} all the stack has beyond its item, as after the item of a stack was exchanged. */
    public static void replace(ItemStack stack, DataComponentPatch patch) {
        stack.setTag(null);
        apply(stack, patch);
    }

    public static ItemStack of(Holder<Item> item, int count, DataComponentPatch patch) {
        ItemStack out = new ItemStack(item, count);
        apply(out, patch);
        return out;
    }

    /** The tag a stack with {@code patch} has; null when it has none. */
    public static CompoundTag tag(Holder<Item> item, DataComponentPatch patch) {
        return of(item, 1, patch).getTag();
    }

    public static Optional<ItemStack> parse(Tag tag) {
        return tag instanceof CompoundTag c ? Optional.of(ItemStack.of(c)).filter(s -> !s.isEmpty()) : Optional.empty();
    }

    public static ItemStack transmute(ItemStack stack, ItemLike item) {
        return transmute(stack, item, stack.getCount());
    }

    public static ItemStack transmute(ItemStack stack, ItemLike item, int count) {
        if (stack.isEmpty()) return ItemStack.EMPTY;
        ItemStack out = new ItemStack(item, count);
        apply(out, changes(stack.copy()));
        return out;
    }

    // ------------------------------------------------------------------ fluid stacks, whose data is all custom data

    public static <T> T get(FluidStack stack, DataComponentType<? extends T> type) {
        return get(Items.AIR, stack.getTag(), type);
    }

    public static <T> T getOrDefault(FluidStack stack, DataComponentType<? extends T> type, T fallback) {
        T value = get(stack, type);
        return value != null ? value : fallback;
    }

    public static boolean has(FluidStack stack, DataComponentType<?> type) {
        return get(stack, type) != null;
    }

    @SuppressWarnings("unchecked")
    public static <T> T set(FluidStack stack, DataComponentType<? super T> type, T value) {
        T old = (T) get(stack, type);
        stack.setTag(with(Items.AIR, stack.getTag(), (DataComponentType<T>) type, value));
        return old;
    }

    public static DataComponentPatch changes(FluidStack stack) {
        return stack.isEmpty() ? DataComponentPatch.EMPTY : DataComponentPatch.of(Items.AIR, stack.getTag());
    }

    // ------------------------------------------------------------------ block entities

    /** Hands the stack's data to a block entity, as when the block is placed. */
    public static void apply(net.minecraft.world.level.block.entity.BlockEntity be, ItemStack stack) {
        if (be instanceof net.minecraft.world.level.block.entity.BannerBlockEntity banner) {
            banner.fromItem(stack, ((net.minecraft.world.level.block.AbstractBannerBlock) be.getBlockState().getBlock()).getColor());
            return;
        }
        CompoundTag data = net.minecraft.world.item.BlockItem.getBlockEntityData(stack);
        if (data != null) be.load(be.saveWithoutMetadata().merge(data));
        if (stack.hasCustomHoverName() && be instanceof net.minecraft.world.level.block.entity.BaseContainerBlockEntity c) c.setCustomName(stack.getHoverName());
    }
}
