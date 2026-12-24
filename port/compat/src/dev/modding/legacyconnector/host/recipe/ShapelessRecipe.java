package dev.modding.legacyconnector.host.recipe;

import net.minecraft.core.NonNullList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;

/** The constructor of 1.21.1's shapeless recipe. */
public class ShapelessRecipe extends net.minecraft.world.item.crafting.ShapelessRecipe {
    public ShapelessRecipe(String group, CraftingBookCategory category, ItemStack result, NonNullList<Ingredient> ingredients) {
        super(RecipeIds.current(), group, category, result, ingredients);
    }

    @Override
    public ResourceLocation getId() {
        return RecipeIds.of(this);
    }
}
