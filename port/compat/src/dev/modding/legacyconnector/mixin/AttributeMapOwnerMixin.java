package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.core.SizeAttributes;
import dev.modding.legacyconnector.host.AttributeOwner;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(AttributeMap.class)
public abstract class AttributeMapOwnerMixin implements AttributeOwner {
    @Unique private LivingEntity legacyconnector$owner;

    @Override
    public void legacyconnector$setOwner(LivingEntity entity) {
        legacyconnector$owner = entity;
    }

    @Inject(method = "onAttributeModified", at = @At("TAIL"))
    private void legacyconnector$attributeModified(AttributeInstance instance, CallbackInfo ci) {
        if (legacyconnector$owner != null) SizeAttributes.changed(legacyconnector$owner, instance.getAttribute());
    }
}
