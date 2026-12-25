package dev.modding.legacyconnector.host;

import java.util.List;
import net.minecraft.core.NonNullList;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.CraftingContainer;
import net.minecraft.world.inventory.TransientCraftingContainer;
import net.minecraft.world.item.ItemStack;

/** Crafting grids for recipe look-ups without an open menu (1.21.1: {@code CraftingInput}). */
public final class CraftingGrid {
    private CraftingGrid() {
    }

    public static CraftingContainer of(int width, int height, List<ItemStack> stacks) {
        NonNullList<ItemStack> items = NonNullList.withSize(width * height, ItemStack.EMPTY);
        for (int i = 0; i < items.size() && i < stacks.size(); i++) items.set(i, stacks.get(i));
        return new TransientCraftingContainer(new NoMenu(), width, height, items);
    }

    /** The part of a grid that has items, and where it is. A recipe of 1.20.1 looks for its place in the whole grid. */
    public record Positioned(CraftingContainer input, int left, int top) {}

    public static Positioned positioned(int width, int height, List<ItemStack> stacks) {
        return new Positioned(of(width, height, stacks), 0, 0);
    }

    public static ItemStack item(CraftingContainer grid, int column, int row) {
        return grid.getItem(row * grid.getWidth() + column);
    }

    public static int count(CraftingContainer grid) {
        int n = 0;
        for (int i = 0; i < grid.getContainerSize(); i++) if (!grid.getItem(i).isEmpty()) n++;
        return n;
    }

    private static final class NoMenu extends AbstractContainerMenu {
        NoMenu() {
            super(null, -1);
        }

        @Override
        public ItemStack quickMoveStack(Player player, int slot) {
            return ItemStack.EMPTY;
        }

        @Override
        public boolean stillValid(Player player) {
            return false;
        }
    }
}
