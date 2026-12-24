package dev.modding.legacyconnector.host.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.BlastingRecipe;
import net.minecraft.world.item.crafting.CampfireCookingRecipe;
import net.minecraft.world.item.crafting.CookingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SmeltingRecipe;
import net.minecraft.world.item.crafting.SmokingRecipe;

/** The cooking recipes as 1.21.1 makes them, without an id. */
public final class CookingRecipes {
    private CookingRecipes() {
    }

    public static SmeltingRecipe smelting(String group, CookingBookCategory category, Ingredient in, ItemStack out, float experience, int time) {
        return new SmeltingRecipe(RecipeIds.current(), group, category, in, out, experience, time) {
            @Override
            public ResourceLocation getId() {
                return RecipeIds.of(this);
            }
        };
    }

    public static BlastingRecipe blasting(String group, CookingBookCategory category, Ingredient in, ItemStack out, float experience, int time) {
        return new BlastingRecipe(RecipeIds.current(), group, category, in, out, experience, time) {
            @Override
            public ResourceLocation getId() {
                return RecipeIds.of(this);
            }
        };
    }

    public static SmokingRecipe smoking(String group, CookingBookCategory category, Ingredient in, ItemStack out, float experience, int time) {
        return new SmokingRecipe(RecipeIds.current(), group, category, in, out, experience, time) {
            @Override
            public ResourceLocation getId() {
                return RecipeIds.of(this);
            }
        };
    }

    public static CampfireCookingRecipe campfire(String group, CookingBookCategory category, Ingredient in, ItemStack out, float experience, int time) {
        return new CampfireCookingRecipe(RecipeIds.current(), group, category, in, out, experience, time) {
            @Override
            public ResourceLocation getId() {
                return RecipeIds.of(this);
            }
        };
    }
}
