package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.modding.legacyconnector.host.event.DamageContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(LivingEntity.class)
public abstract class ArmorReductionMixin {
    @ModifyReturnValue(method = "getDamageAfterArmorAbsorb", at = @At("RETURN"))
    private float legacyconnector$armorReduction(float left, DamageSource source, float damage) {
        return DamageContainer.afterArmor((LivingEntity) (Object) this, source, damage, left);
    }
}
