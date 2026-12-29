package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.core.LegacyMods;
import dev.modding.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import dev.modding.legacyconnector.v1_12_2.bridge.Enchantments1122;
import dev.modding.legacyconnector.v1_7_10.bridge.Enchantments1710;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.MobType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * What the enchantments of legacy mods add to a melee hit, and mods' hooks on the enchantment getters to its knockback (upstream: EnchantmentHelperLegacyDamageMixin and
 * LivingEnchantmentGetters1122Mixin). The priority is below {@link MeleeEnchantmentHookMixin}: coremods' hooks get the total with this bonus.
 */
@Mixin(value = {Player.class, Mob.class}, priority = 900)
public abstract class LegacyMeleeEnchantmentMixin {
    @WrapOperation(method = {"attack", "doHurtTarget"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getDamageBonus(Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/entity/MobType;)F"), require = 0)
    private float legacyconnector$enchantmentDamage(ItemStack tool, MobType type, Operation<Float> original, @Local(argsOnly = true) Entity target) {
        float bonus = original.call(tool, type);
        if (!tool.isEnchanted()) return bonus;
        if (LegacyMods.hasFamily("1.12.2")) bonus += Enchantments1122.meleeBonus(tool, target);
        if (LegacyMods.hasFamily("1.7.10")) bonus += Enchantments1710.meleeBonus(tool, target);
        return bonus;
    }

    @WrapOperation(method = {"attack", "doHurtTarget"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getKnockbackBonus(Lnet/minecraft/world/entity/LivingEntity;)I"), require = 0)
    private int legacyconnector$hookedKnockback(LivingEntity attacker, Operation<Integer> original) {
        int bonus = original.call(attacker);
        return LegacyMods.hasFamily("1.12.2") ? (int) EnchantmentGetters1122.knockback(attacker, bonus) : bonus;
    }
}
