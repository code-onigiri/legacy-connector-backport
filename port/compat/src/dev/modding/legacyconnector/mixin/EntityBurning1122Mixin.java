package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.core.LegacyMods;
import dev.modding.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** The burning time 1.12.2 mods' hooks on the enchantment getter give ({@link EnchantmentGetters1122#burning}); nothing without such a hook. */
@Mixin(Entity.class)
public abstract class EntityBurning1122Mixin {
    @WrapOperation(method = "setSecondsOnFire", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/ProtectionEnchantment;getFireAfterDampener(Lnet/minecraft/world/entity/LivingEntity;I)I"), require = 0)
    private int legacyconnector$hookedBurning(LivingEntity entity, int ticks, Operation<Integer> original) {
        int modern = original.call(entity, ticks);
        return LegacyMods.hasFamily("1.12.2") ? EnchantmentGetters1122.burning(entity, ticks, modern) : modern;
    }
}
