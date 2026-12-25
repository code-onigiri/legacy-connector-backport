package dev.modding.legacyconnector.host;

import com.mojang.datafixers.util.Pair;
import java.util.List;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;

/** 1.21.1's record of a food. There saturation is the amount, in 1.20.1 a factor of the nutrition. */
public final class Foods {
    private Foods() {
    }

    public static FoodProperties of(int nutrition, float saturation, boolean always, float seconds, Object convertsTo, List<Pair<MobEffectInstance, Float>> effects) {
        var out = new FoodProperties.Builder().nutrition(nutrition).saturationMod(nutrition == 0 ? 0.0F : saturation / (nutrition * 2.0F));
        if (always) out.alwaysEat();
        if (seconds < 1.0F) out.fast();
        for (var e : effects) out.effect(() -> new MobEffectInstance(e.getFirst()), e.getSecond());
        return out.build();
    }

    /** What an entity gets from eating a stack; without food values nothing, as {@code FoodData.eat} does with such a stack. */
    public static net.minecraft.world.food.FoodProperties eaten(net.minecraft.world.item.ItemStack stack, net.minecraft.world.entity.LivingEntity entity) {
        var food = stack.getFoodProperties(entity);
        return food != null ? food : new net.minecraft.world.food.FoodProperties.Builder().build();
    }
}
