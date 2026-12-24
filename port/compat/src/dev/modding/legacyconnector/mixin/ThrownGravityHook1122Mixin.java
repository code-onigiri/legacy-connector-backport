package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.modding.legacyconnector.mixinplugin.CoremodHook;
import dev.modding.legacyconnector.v1_12_2.bridge.CoremodSitesMore1122;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link EntityGravityHook1122Mixin} for thrown items, whose gravity is a method. */
@CoremodHook
@Mixin(net.minecraft.world.entity.projectile.ThrowableProjectile.class)
public abstract class ThrownGravityHook1122Mixin {
    @ModifyReturnValue(method = "getGravity", at = @At("RETURN"), require = 0)
    private float legacyconnector$coremodGravity(float value) {
        return CoremodSitesMore1122.gravityListed() ? (float) CoremodSitesMore1122.gravity((Entity) (Object) this, value) : value;
    }
}
