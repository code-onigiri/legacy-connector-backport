package dev.modding.legacyconnector.host.recipe;

import com.google.gson.JsonSyntaxException;
import com.mojang.serialization.Codec;
import java.util.Collection;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.crafting.Ingredient;

/** Members of Ingredient and NonNullList that 1.20.1 does not have. */
public final class Ingredients {
    public static final Codec<Ingredient> CODEC = JsonCodecs.of(json -> Ingredient.fromJson(json, true), Ingredient::toJson);
    public static final Codec<Ingredient> CODEC_NONEMPTY = JsonCodecs.of(json -> Ingredient.fromJson(json, false), i -> {
        if (i.isEmpty() && i.isVanilla()) throw new JsonSyntaxException("The ingredient is empty");
        return i.toJson();
    });

    private Ingredients() {
    }

    public static <E> NonNullList<E> list(Collection<? extends E> values) {
        NonNullList<E> list = NonNullList.create();
        list.addAll(values);
        return list;
    }

    /** The ingredient the mod wrote, or null for one of Minecraft or another mod. */
    public static ICustomIngredient custom(Ingredient ingredient) {
        return ingredient instanceof CustomIngredient c ? c.custom() : null;
    }

    /** An ingredient of all stacks that the test accepts; it cannot show any. */
    public static Ingredient matching(java.util.function.Predicate<net.minecraft.world.item.ItemStack> test) {
        return new Ingredient(java.util.stream.Stream.empty()) {
            @Override
            public boolean test(net.minecraft.world.item.ItemStack stack) {
                return stack != null && test.test(stack);
            }
        };
    }
}
