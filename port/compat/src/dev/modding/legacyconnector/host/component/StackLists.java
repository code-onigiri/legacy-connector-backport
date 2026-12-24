package dev.modding.legacyconnector.host.component;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.world.item.ItemStack;

/** Item stacks inside components. */
final class StackLists {
    private StackLists() {
    }

    static boolean same(List<ItemStack> a, List<ItemStack> b) {
        if (a.size() != b.size()) return false;
        for (int i = 0; i < a.size(); i++) if (!ItemStack.matches(a.get(i), b.get(i))) return false;
        return true;
    }

    static int hash(List<ItemStack> stacks) {
        int h = 0;
        for (ItemStack s : stacks) h = 31 * h + (s.isEmpty() ? 0 : 31 * (31 * s.getItem().hashCode() + s.getCount()) + Objects.hashCode(s.getTag()));
        return h;
    }

    static ListTag save(Iterable<ItemStack> stacks) {
        ListTag out = new ListTag();
        for (ItemStack s : stacks) out.add(s.save(new CompoundTag()));
        return out;
    }

    static List<ItemStack> load(ListTag list) {
        List<ItemStack> out = new ArrayList<>(list.size());
        for (int i = 0; i < list.size(); i++) out.add(ItemStack.of(list.getCompound(i)));
        return out;
    }
}
