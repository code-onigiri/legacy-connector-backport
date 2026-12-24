package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonElement;
import java.util.stream.Stream;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.IIngredientSerializer;

/** Forge's side of an {@link ICustomIngredient}. */
public final class CustomIngredient extends AbstractIngredient {
    private final ICustomIngredient custom;
    private ItemStack[] shown;

    CustomIngredient(ICustomIngredient custom) {
        super(Stream.empty());
        this.custom = custom;
    }

    public ICustomIngredient custom() {
        return custom;
    }

    @Override
    public boolean test(ItemStack stack) {
        return stack != null && custom.test(stack);
    }

    @Override
    public ItemStack[] getItems() {
        if (shown == null) shown = custom.getItems().toArray(ItemStack[]::new);
        return shown;
    }

    /** The class above would answer from its own, empty list of values. */
    @Override
    public it.unimi.dsi.fastutil.ints.IntList getStackingIds() {
        var ids = new it.unimi.dsi.fastutil.ints.IntArrayList();
        for (ItemStack s : getItems()) ids.add(net.minecraft.world.entity.player.StackedContents.getStackingIndex(s));
        ids.sort(it.unimi.dsi.fastutil.ints.IntComparators.NATURAL_COMPARATOR);
        return ids;
    }

    @Override
    public boolean isEmpty() {
        return getItems().length == 0;
    }

    @Override
    protected void invalidate() {
        super.invalidate();
        shown = null;
    }

    @Override
    public boolean isSimple() {
        return custom.isSimple();
    }

    @Override
    public IIngredientSerializer<? extends Ingredient> getSerializer() {
        return custom.getType();
    }

    @Override
    public JsonElement toJson() {
        return custom.getType().write(custom);
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof CustomIngredient c && custom.equals(c.custom);
    }

    @Override
    public int hashCode() {
        return custom.hashCode();
    }
}
