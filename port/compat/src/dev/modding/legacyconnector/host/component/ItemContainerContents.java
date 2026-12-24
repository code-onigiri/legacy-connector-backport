package dev.modding.legacyconnector.host.component;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Stream;
import net.minecraft.core.NonNullList;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;

public final class ItemContainerContents {
    private record Slot(int index, ItemStack item) {
        static final Codec<Slot> CODEC = RecordCodecBuilder.create(i -> i.group(ExtraCodecs.intRange(0, 255).fieldOf("slot").forGetter(Slot::index),
                ItemStack.CODEC.fieldOf("item").forGetter(Slot::item)).apply(i, Slot::new));
    }

    public static final ItemContainerContents EMPTY = new ItemContainerContents(List.of());
    public static final Codec<ItemContainerContents> CODEC = Slot.CODEC.listOf().xmap(ItemContainerContents::fromSlots, ItemContainerContents::slots);

    private final List<ItemStack> items;

    /** Ends with the last slot that has something in it. */
    private ItemContainerContents(List<ItemStack> items) {
        this.items = items;
    }

    public static ItemContainerContents fromItems(List<ItemStack> items) {
        int size = items.size();
        while (size > 0 && items.get(size - 1).isEmpty()) size--;
        return size == 0 ? EMPTY : new ItemContainerContents(items.subList(0, size).stream().map(ItemStack::copy).toList());
    }

    private static ItemContainerContents fromSlots(List<Slot> slots) {
        int size = 0;
        for (Slot s : slots) size = Math.max(size, s.index + 1);
        List<ItemStack> items = new ArrayList<>(Collections.nCopies(size, ItemStack.EMPTY));
        for (Slot s : slots) items.set(s.index, s.item);
        return fromItems(items);
    }

    private List<Slot> slots() {
        List<Slot> out = new ArrayList<>();
        for (int i = 0; i < items.size(); i++) if (!items.get(i).isEmpty()) out.add(new Slot(i, items.get(i)));
        return out;
    }

    static ItemContainerContents load(ListTag list) {
        List<Slot> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i++) out.add(new Slot(list.getCompound(i).getByte("Slot") & 255, ItemStack.of(list.getCompound(i))));
        return fromSlots(out);
    }

    ListTag save() {
        ListTag out = new ListTag();
        for (Slot s : slots()) {
            CompoundTag c = new CompoundTag();
            c.putByte("Slot", (byte) s.index);
            out.add(s.item.save(c));
        }
        return out;
    }

    public void copyInto(NonNullList<ItemStack> to) {
        for (int i = 0; i < to.size(); i++) to.set(i, i < items.size() ? items.get(i).copy() : ItemStack.EMPTY);
    }

    public ItemStack copyOne() {
        return items.isEmpty() ? ItemStack.EMPTY : items.get(0).copy();
    }

    public int getSlots() {
        return items.size();
    }

    public ItemStack getStackInSlot(int slot) {
        if (slot < 0 || slot >= items.size()) throw new UnsupportedOperationException("Slot " + slot + " not in valid range - [0," + items.size() + ")");
        return items.get(slot).copy();
    }

    public Stream<ItemStack> stream() {
        return items.stream().map(ItemStack::copy);
    }

    public Stream<ItemStack> nonEmptyStream() {
        return items.stream().filter(s -> !s.isEmpty()).map(ItemStack::copy);
    }

    public Iterable<ItemStack> nonEmptyItems() {
        return items.stream().filter(s -> !s.isEmpty()).toList();
    }

    public Iterable<ItemStack> nonEmptyItemsCopy() {
        return nonEmptyStream().toList();
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ItemContainerContents c && StackLists.same(items, c.items);
    }

    @Override
    public int hashCode() {
        return StackLists.hash(items);
    }

    @Override
    public String toString() {
        return "ItemContainerContents" + items;
    }
}
