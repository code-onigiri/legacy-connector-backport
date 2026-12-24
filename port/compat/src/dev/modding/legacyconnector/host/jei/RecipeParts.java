package dev.modding.legacyconnector.host.jei;

import java.util.List;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.gui.IRecipeLayoutDrawable;
import mezz.jei.api.runtime.IJeiRuntime;

/** The ingredients of a recipe by role ({@code IRecipeManager.getRecipeIngredients} of JEI 19), read from its laid out slots. */
public final class RecipeParts {
    private final IRecipeLayoutDrawable<?> layout;

    private RecipeParts(IRecipeLayoutDrawable<?> layout) {
        this.layout = layout;
    }

    public static <T> RecipeParts of(IJeiRuntime runtime, IRecipeCategory<T> category, T recipe) {
        return new RecipeParts(runtime.getRecipeManager()
                .createRecipeLayoutDrawable(category, recipe, runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElse(null));
    }

    public List<ITypedIngredient<?>> getIngredients(RecipeIngredientRole role) {
        if (layout == null) return List.of();
        return layout.getRecipeSlotsView().getSlotViews(role).stream().<ITypedIngredient<?>>flatMap(slot -> slot.getAllIngredients()).toList();
    }
}
