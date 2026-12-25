package dev.modding.legacyconnector.host;

import dev.modding.legacyconnector.host.recipe.RecipeIds;
import java.util.Collection;
import java.util.List;
import java.util.Optional;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeManager;

/** A recipe with its id, which in 1.20.1 the recipe itself knows. */
public record RecipeHolder<T extends Recipe<?>>(ResourceLocation id, T value) {
    public RecipeHolder {
        if (!id.equals(value.getId())) RecipeIds.name(value, id);
    }

    public RecipeHolder(T recipe) {
        this(recipe.getId(), recipe);
    }

    public static <T extends Recipe<?>> List<RecipeHolder<T>> of(Collection<T> recipes) {
        return recipes.stream().map(r -> new RecipeHolder<>(r)).toList();
    }

    public static Collection<RecipeHolder<?>> all(RecipeManager manager) {
        return manager.getRecipes().stream().<RecipeHolder<?>>map(r -> new RecipeHolder<Recipe<?>>(r)).toList();
    }

    public static Optional<RecipeHolder<?>> byKey(RecipeManager manager, ResourceLocation id) {
        return manager.byKey(id).map(r -> new RecipeHolder<Recipe<?>>(r));
    }

    public static void replace(RecipeManager manager, Iterable<? extends RecipeHolder<?>> recipes) {
        List<Recipe<?>> all = new java.util.ArrayList<>();
        recipes.forEach(h -> all.add(h.value()));
        manager.replaceRecipes(all);
    }

    /** As in 1.21.1, two holders with the same id are the same recipe. */
    @Override
    public boolean equals(Object o) {
        return o instanceof RecipeHolder<?> h && id.equals(h.id);
    }

    @Override
    public int hashCode() {
        return id.hashCode();
    }

    @Override
    public String toString() {
        return id.toString();
    }

    public static List<Recipe<?>> recipes(Collection<? extends RecipeHolder<?>> holders) {
        return holders.stream().<Recipe<?>>map(RecipeHolder::value).toList();
    }
}
