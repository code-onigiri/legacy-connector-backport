package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.host.Entities;
import net.minecraft.world.effect.AttackDamageMobEffect;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin({MobEffect.class, AttackDamageMobEffect.class})
public abstract class EffectCurveMixin {
    @Inject(method = "getAttributeModifierValue", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$curve(int amplifier, AttributeModifier modifier, CallbackInfoReturnable<Double> cir) {
        Double amount = Entities.curveAmount((MobEffect) (Object) this, amplifier, modifier);
        if (amount != null) cir.setReturnValue(amount);
    }
}
