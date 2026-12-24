package dev.modding.legacyconnector.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/** A 1.12.2 mod's {@code maxHurtResistantTime}: the window that a full hit starts. NeoForge has it in the damage container. */
@Mixin(LivingEntity.class)
public abstract class HurtWindow1122Mixin {
    @ModifyConstant(method = "hurt", constant = @Constant(intValue = 20))
    private int legacyconnector$hurtWindow(int ticks) {
        return legacyconnector.v1_12_2.net.minecraft.entity.EntityLivingBase.mcc$hurtWindow((LivingEntity) (Object) this, ticks);
    }
}
