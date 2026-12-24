package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.mixinplugin.CoremodHook;
import dev.modding.legacyconnector.v1_12_2.bridge.CoremodSitesMore1122;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.item.FallingBlockEntity;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.projectile.LlamaSpit;
import net.minecraft.world.entity.projectile.ShulkerBullet;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * Coremod hook sites (generic, {@code CoremodSitesMore1122.gravity}): the gravity constants of 1.12.2 entities. 1.20.1 has no common method for an
 * entity's gravity, so each constant is changed where its entity falls. A no-op without such hooks.
 */
@CoremodHook
@Mixin({FallingBlockEntity.class, PrimedTnt.class, ExperienceOrb.class, AbstractMinecart.class, AbstractArrow.class, LlamaSpit.class, ShulkerBullet.class, Boat.class})
public abstract class EntityGravityHook1122Mixin {
    @ModifyConstant(method = {"tick", "floatBoat"}, constant = {@Constant(doubleValue = -0.04), @Constant(doubleValue = -0.03), @Constant(doubleValue = -0.06F),
            @Constant(doubleValue = -0.04F)}, require = 0)
    private double legacyconnector$coremodGravityAdded(double value) {
        return CoremodSitesMore1122.gravityListed() ? -CoremodSitesMore1122.gravity((Entity) (Object) this, -value) : value;
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = 0.05F), require = 0)
    private double legacyconnector$coremodGravityTaken(double value) {
        return CoremodSitesMore1122.gravityListed() && (Object) this instanceof AbstractArrow arrow ? CoremodSitesMore1122.gravity(arrow, value) : value;
    }
}
