package dev.modding.legacyconnector.host;

import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;

public final class Items {
    private Items() {
    }

    public static void hurtAndBreak(ItemStack stack, int amount, LivingEntity entity, EquipmentSlot slot) {
        stack.hurtAndBreak(amount, entity, e -> e.broadcastBreakEvent(slot));
    }

    /** The saturation the food restores: 1.20.1 stores the modifier, 1.21.1 the product. */
    public static float saturation(FoodProperties food) {
        return food.getNutrition() * food.getSaturationModifier() * 2;
    }
}
