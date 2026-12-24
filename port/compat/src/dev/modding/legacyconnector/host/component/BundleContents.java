package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;

public final class BundleContents {
    public static final BundleContents EMPTY = new BundleContents(List.of());
    public static final Codec<BundleContents> CODEC = ItemStack.CODEC.listOf().xmap(BundleContents::new, c -> c.items);

    private final List<ItemStack> items;

    public BundleContents(List<ItemStack> items) {
        this.items = items;
    }

    public ItemStack getItemUnsafe(int index) {
        return items.get(index);
    }

    public Iterable<ItemStack> items() {
        return items;
    }

    public Iterable<ItemStack> itemsCopy() {
        return itemCopyStream().toList();
    }

    public Stream<ItemStack> itemCopyStream() {
        return items.stream().map(ItemStack::copy);
    }

    public int size() {
        return items.size();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof BundleContents c && StackLists.same(items, c.items);
    }

    @Override
    public int hashCode() {
        return StackLists.hash(items);
    }

    @Override
    public String toString() {
        return "BundleContents" + items;
    }
}
