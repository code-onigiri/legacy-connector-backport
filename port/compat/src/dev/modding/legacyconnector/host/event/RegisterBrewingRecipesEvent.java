package dev.modding.legacyconnector.host.event;

import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.brewing.BrewingRecipeRegistry;
import net.minecraftforge.common.brewing.IBrewingRecipe;
import net.minecraftforge.eventbus.api.Event;

/** Asks for the brewing recipes. The brewing of 1.20.1 is static, so this comes once, when the tags are there for the first time. */
public class RegisterBrewingRecipesEvent extends Event {
    private static boolean posted;
    private final RegistryAccess registries;

    public RegisterBrewingRecipesEvent(RegistryAccess registries) {
        this.registries = registries;
    }

    static synchronized void post(RegistryAccess registries) {
        if (posted) return;
        posted = true;
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.post(new RegisterBrewingRecipesEvent(registries));
    }

    public Builder getBuilder() {
        return new Builder();
    }

    public RegistryAccess getRegistryAccess() {
        return registries;
    }

    /** {@code PotionBrewing.Builder}. */
    public static final class Builder {
        public void addContainer(Item container) {
            PotionBrewing.addContainer(container);
        }

        public void addContainerRecipe(Item from, Item ingredient, Item to) {
            PotionBrewing.addContainerRecipe(from, ingredient, to);
        }

        public void addMix(Holder<Potion> from, Item ingredient, Holder<Potion> to) {
            PotionBrewing.addMix(from.value(), ingredient, to.value());
        }

        public void addRecipe(Ingredient input, Ingredient ingredient, ItemStack output) {
            BrewingRecipeRegistry.addRecipe(input, ingredient, output);
        }

        public void addRecipe(IBrewingRecipe recipe) {
            BrewingRecipeRegistry.addRecipe(recipe);
        }
    }
}
