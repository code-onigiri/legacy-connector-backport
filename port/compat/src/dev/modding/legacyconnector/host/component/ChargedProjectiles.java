package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import java.util.List;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ChargedProjectiles {
    public static final ChargedProjectiles EMPTY = new ChargedProjectiles(List.of());
    public static final Codec<ChargedProjectiles> CODEC = ItemStack.CODEC.listOf().xmap(ChargedProjectiles::new, c -> c.items);

    private final List<ItemStack> items;

    private ChargedProjectiles(List<ItemStack> items) {
        this.items = items;
    }

    public static ChargedProjectiles of(ItemStack stack) {
        return new ChargedProjectiles(List.of(stack.copy()));
    }

    public static ChargedProjectiles of(List<ItemStack> stacks) {
        return new ChargedProjectiles(stacks.stream().map(ItemStack::copy).toList());
    }

    public boolean contains(Item item) {
        return items.stream().anyMatch(s -> s.is(item));
    }

    public List<ItemStack> getItems() {
        return items.stream().map(ItemStack::copy).toList();
    }

    public boolean isEmpty() {
        return items.isEmpty();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ChargedProjectiles c && StackLists.same(items, c.items);
    }

    @Override
    public int hashCode() {
        return StackLists.hash(items);
    }

    @Override
    public String toString() {
        return "ChargedProjectiles[items=" + items + "]";
    }
}
