package dev.modding.legacyconnector.host.recipe;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.Container;

/** A recipe that does not know its id itself. */
public interface Recipe<C extends Container> extends net.minecraft.world.item.crafting.Recipe<C> {
    @Override
    default ResourceLocation getId() {
        return RecipeIds.of(this);
    }
}
