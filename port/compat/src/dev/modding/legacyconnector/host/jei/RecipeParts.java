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

    /** {@code IRecipeRegistration.addRecipes}; the recipes of the game have no holder around them here. */
    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void add(mezz.jei.api.registration.IRecipeRegistration registration, mezz.jei.api.recipe.RecipeType type, List<?> recipes) {
        registration.addRecipes(type, recipes.stream().map(r -> r instanceof dev.modding.legacyconnector.host.RecipeHolder<?> h ? h.value() : r).toList());
    }

    public static <T> RecipeParts of(mezz.jei.api.recipe.IRecipeManager manager, IRecipeCategory<T> category, T recipe) {
        IJeiRuntime runtime = JeiRuntimePlugin.runtime;
        return new RecipeParts(manager
                .createRecipeLayoutDrawable(category, recipe, runtime.getJeiHelpers().getFocusFactory().getEmptyFocusGroup()).orElse(null));
    }

    public List<ITypedIngredient<?>> getIngredients(RecipeIngredientRole role) {
        if (layout == null) return List.of();
        return layout.getRecipeSlotsView().getSlotViews(role).stream().<ITypedIngredient<?>>flatMap(slot -> slot.getAllIngredients()).toList();
    }
}
