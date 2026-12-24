package dev.modding.legacyconnector.host.recipe;

import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** An ingredient with a test of its own. In Forge it is a subclass of Ingredient: {@link #toVanilla()} makes one around it. */
public interface ICustomIngredient {
    boolean test(ItemStack stack);

    Stream<ItemStack> getItems();

    boolean isSimple();

    IngredientType<?> getType();

    default Ingredient toVanilla() {
        return new CustomIngredient(this);
    }
}
