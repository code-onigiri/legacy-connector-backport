package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.mixinplugin.CoremodHook;
import dev.modding.legacyconnector.v1_12_2.bridge.CoremodSitesGame1122;
import dev.modding.legacyconnector.v1_7_10.bridge.CoremodSitesWorld;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** {@link EnchantmentHelperLegacyHookMixin} and {@link EnchantmentHelperGame1122Mixin} for melee hits: 1.20.1 asks for the enchantments' damage and knockback where the hit is made. */
@CoremodHook
@Mixin({Player.class, Mob.class})
public abstract class MeleeEnchantmentHookMixin {
    @WrapOperation(method = {"attack", "doHurtTarget"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageBonus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F"), require = 0)
    private float legacyconnector$coremodMeleeDamage(ItemStack tool, MobType type, Operation<Float> original, @Local(argsOnly = true) Entity target) {
        float bonus = original.call(tool, type);
        boolean melee = CoremodSitesWorld.MELEE_BONUS.listed() || CoremodSitesWorld.MELEE_BONUS_LIVING.listed();
        if (!melee && !CoremodSitesGame1122.CREATURE_DAMAGE.listed()) return bonus;
        float base = (float) legacyconnector$self().getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.ATTACK_DAMAGE), total = base + bonus;
        var source = legacyconnector$source();
        if (CoremodSitesGame1122.CREATURE_DAMAGE.listed()) total = CoremodSitesGame1122.creatureDamage(tool, target, source, total);
        if (melee) total = CoremodSitesWorld.meleeDamage(target, source, base, total);
        return total - base;
    }

    @WrapOperation(method = {"attack", "doHurtTarget"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getKnockbackBonus(Lnet/minecraft/world/entity/LivingEntity;)I"), require = 0)
    private int legacyconnector$coremodKnockback(LivingEntity attacker, Operation<Integer> original, @Local(argsOnly = true) Entity target) {
        int bonus = original.call(attacker);
        return CoremodSitesWorld.MELEE_KNOCKBACK.listed() ? Math.round(CoremodSitesWorld.meleeKnockback(target, legacyconnector$source(), 0.0F, bonus)) : bonus;
    }

    @Unique
    private LivingEntity legacyconnector$self() {
        return (LivingEntity) (Object) this;
    }

    @Unique
    private net.minecraft.world.damagesource.DamageSource legacyconnector$source() {
        LivingEntity self = legacyconnector$self();
        return self instanceof Player player ? self.damageSources().playerAttack(player) : self.damageSources().mobAttack(self);
    }
}
