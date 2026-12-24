package dev.modding.legacyconnector.host.component;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.PartialNBTIngredient;
import net.minecraftforge.common.crafting.StrictNBTIngredient;

/** An ingredient that looks at the components of a stack: at all of them when strict, else at those the example has. */
public final class ComponentIngredient {
    private ComponentIngredient() {
    }

    public static Ingredient of(boolean strict, ItemStack stack) {
        if (strict) return StrictNBTIngredient.of(stack);
        return stack.hasTag() ? PartialNBTIngredient.of(stack.getItem(), stack.getTag()) : Ingredient.of(stack);
    }
}
