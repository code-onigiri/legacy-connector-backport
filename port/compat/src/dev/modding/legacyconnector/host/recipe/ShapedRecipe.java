package dev.modding.legacyconnector.host.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;

/** The constructors of 1.21.1's shaped recipe. */
public class ShapedRecipe extends net.minecraft.world.item.crafting.ShapedRecipe {
    public ShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result, boolean showNotification) {
        super(RecipeIds.current(), group, category, pattern.width(), pattern.height(), pattern.ingredients(), result, showNotification);
    }

    public ShapedRecipe(String group, CraftingBookCategory category, ShapedRecipePattern pattern, ItemStack result) {
        this(group, category, pattern, result, true);
    }

    @Override
    public ResourceLocation getId() {
        return RecipeIds.of(this);
    }
}
