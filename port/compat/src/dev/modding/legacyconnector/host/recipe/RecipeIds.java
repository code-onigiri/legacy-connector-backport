package dev.modding.legacyconnector.host.recipe;

import com.google.common.collect.MapMaker;
import java.util.Map;
import java.util.function.Supplier;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;

/**
 * The ids of recipes that are made without one, as in 1.21.1, where only the holder of a recipe knows its id. A 1.20.1 recipe has to answer
 * {@code getId()}: the recipe classes of this package look it up here. It is set by the serializer that reads the recipe and by the holder that
 * names it.
 */
public final class RecipeIds {
    /** The id of a recipe nobody named yet. */
    public static final ResourceLocation UNNAMED = new ResourceLocation("legacyconnector", "unnamed");
    private static final Map<Recipe<?>, ResourceLocation> IDS = new MapMaker().weakKeys().makeMap();
    private static final ThreadLocal<ResourceLocation> READING = new ThreadLocal<>();

    private RecipeIds() {
    }

    /** The id of a recipe of this package. */
    public static ResourceLocation of(Recipe<?> recipe) {
        ResourceLocation id = IDS.get(recipe);
        return id != null ? id : UNNAMED;
    }

    public static <T extends Recipe<?>> T name(T recipe, ResourceLocation id) {
        IDS.put(recipe, id);
        return recipe;
    }

    /** The id for a recipe of a Minecraft class that is made now: that of the recipe being read. */
    public static ResourceLocation current() {
        ResourceLocation id = READING.get();
        return id != null ? id : UNNAMED;
    }

    static <T extends Recipe<?>> T reading(ResourceLocation id, Supplier<T> read) {
        ResourceLocation outer = READING.get();
        READING.set(id);
        try {
            return name(read.get(), id);
        } finally {
            if (outer == null) READING.remove();
            else READING.set(outer);
        }
    }
}
