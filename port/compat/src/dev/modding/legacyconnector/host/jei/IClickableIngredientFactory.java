package dev.modding.legacyconnector.host.jei;

import java.util.Optional;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.ingredients.IIngredientType;
import mezz.jei.api.ingredients.ITypedIngredient;
import mezz.jei.api.runtime.IClickableIngredient;
import net.minecraft.client.renderer.Rect2i;
import net.minecraft.world.item.ItemStack;

/** JEI 19's builder of what is under the mouse, on JEI 15's ingredient manager. */
public final class IClickableIngredientFactory {
    public static final IClickableIngredientFactory INSTANCE = new IClickableIngredientFactory();

    private IClickableIngredientFactory() {}

    public <V> Builder<V> createBuilder(IIngredientType<V> type, V ingredient) {
        return new Builder<>(type, ingredient);
    }

    public <V> Builder<V> createBuilder(ITypedIngredient<V> ingredient) {
        return new Builder<>(ingredient.getType(), ingredient.getIngredient());
    }

    public Builder<ItemStack> createBuilder(ItemStack stack) {
        return new Builder<>(VanillaTypes.ITEM_STACK, stack);
    }

    public record Builder<V>(IIngredientType<V> type, V ingredient) {
        public Optional<IClickableIngredient<V>> buildWithArea(Rect2i area) {
            var runtime = JeiRuntimePlugin.runtime;
            return runtime == null ? Optional.empty() : runtime.getIngredientManager().createClickableIngredient(type, ingredient, area, true);
        }

        public Optional<IClickableIngredient<V>> buildWithArea(int x, int y, int width, int height) {
            return buildWithArea(new Rect2i(x, y, width, height));
        }
    }
}
