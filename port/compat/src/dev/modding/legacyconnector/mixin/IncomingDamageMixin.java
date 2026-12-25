package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.ref.LocalFloatRef;
import dev.modding.legacyconnector.host.event.DamageContainer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@code LivingIncomingDamageEvent} of NeoForge, where it posts it: after the checks that turn a hit away, before anything happens to the entity. */
@Mixin(LivingEntity.class)
public abstract class IncomingDamageMixin {
    @WrapMethod(method = "hurt")
    private boolean legacyconnector$hit(DamageSource source, float amount, Operation<Boolean> original) {
        DamageContainer outer = DamageContainer.enter();
        try {
            return original.call(source, amount);
        } finally {
            DamageContainer.leave(outer);
        }
    }

    @Inject(method = "hurt", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;isSleeping()Z", ordinal = 0), cancellable = true)
    private void legacyconnector$incoming(DamageSource source, float amount, CallbackInfoReturnable<Boolean> cir, @Local(argsOnly = true) LocalFloatRef damage) {
        DamageContainer container = DamageContainer.incoming((LivingEntity) (Object) this, source, amount);
        if (container == null) cir.setReturnValue(false);
        else damage.set(container.getNewDamage());
    }

    @ModifyConstant(method = "hurt", constant = @Constant(intValue = 20))
    private int legacyconnector$cooldown(int ticks) {
        return DamageContainer.invulnerability((LivingEntity) (Object) this, ticks);
    }
}
