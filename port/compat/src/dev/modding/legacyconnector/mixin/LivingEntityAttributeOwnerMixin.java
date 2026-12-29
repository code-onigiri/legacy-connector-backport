package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.host.AttributeOwner;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LivingEntity.class)
public abstract class LivingEntityAttributeOwnerMixin {
    @Inject(method = "<init>", at = @At("RETURN"))
    private void legacyconnector$attributeOwner(EntityType<?> type, Level level, CallbackInfo ci) {
        LivingEntity self = (LivingEntity) (Object) this;
        ((AttributeOwner) self.getAttributes()).legacyconnector$setOwner(self);
    }
}
