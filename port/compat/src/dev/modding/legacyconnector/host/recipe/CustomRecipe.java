package dev.modding.legacyconnector.host.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.CraftingBookCategory;

public abstract class CustomRecipe extends net.minecraft.world.item.crafting.CustomRecipe {
    protected CustomRecipe(CraftingBookCategory category) {
        super(RecipeIds.current(), category);
    }

    @Override
    public ResourceLocation getId() {
        return RecipeIds.of(this);
    }
}
