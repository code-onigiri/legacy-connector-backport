package dev.modding.legacyconnector.host;

import java.util.AbstractSet;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Set;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;

/** The items of a creative tab and those of its search, which 1.20.1 keeps in one map with the visibility for value. */
public final class TabEntries extends AbstractSet<ItemStack> {
    private final BuildCreativeModeTabContentsEvent event;
    /** The visibility an entry of the other list has. */
    private final TabVisibility other;

    private TabEntries(BuildCreativeModeTabContentsEvent event, TabVisibility other) {
        this.event = event;
        this.other = other;
    }

    public static Set<ItemStack> parent(BuildCreativeModeTabContentsEvent event) {
        return new TabEntries(event, TabVisibility.SEARCH_TAB_ONLY);
    }

    public static Set<ItemStack> search(BuildCreativeModeTabContentsEvent event) {
        return new TabEntries(event, TabVisibility.PARENT_TAB_ONLY);
    }

    public static void remove(BuildCreativeModeTabContentsEvent event, ItemStack stack, TabVisibility from) {
        TabVisibility now = event.getEntries().get(stack);
        if (now == null) return;
        if (from == TabVisibility.PARENT_AND_SEARCH_TABS || now == from) event.getEntries().remove(stack);
        else if (now == TabVisibility.PARENT_AND_SEARCH_TABS) {
            event.getEntries().put(stack, from == TabVisibility.PARENT_TAB_ONLY ? TabVisibility.SEARCH_TAB_ONLY : TabVisibility.PARENT_TAB_ONLY);
        }
    }

    @Override
    public boolean contains(Object stack) {
        if (!(stack instanceof ItemStack s)) return false;
        TabVisibility now = event.getEntries().get(s);
        return now != null && now != other;
    }

    @Override
    public Iterator<ItemStack> iterator() {
        List<ItemStack> all = new ArrayList<>();
        for (var e : event.getEntries()) if (e.getValue() != other) all.add(e.getKey());
        return all.iterator();
    }

    @Override
    public int size() {
        int n = 0;
        for (var e : event.getEntries()) if (e.getValue() != other) n++;
        return n;
    }
}
