package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.core.LegacyMods;
import dev.modding.legacyconnector.v1_12_2.bridge.EnchantmentGetters1122;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A coremod's hook in {@code EnchantmentHelper.getEfficiencyModifier} counts for the digging speed. 1.20.1 adds the square of the level and one to it. */
@Mixin(Player.class)
public abstract class PlayerEfficiencyHook1122Mixin {
    @WrapOperation(method = "getDigSpeed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;getBlockEfficiency(Lnet/minecraft/world/entity/LivingEntity;)I"), require = 0)
    private int legacyconnector$hookedEfficiency(LivingEntity player, Operation<Integer> original) {
        int level = original.call(player);
        if (!LegacyMods.hasFamily("1.12.2")) return level;
        double bonus = level > 0 ? level * level + 1 : 0, hooked = EnchantmentGetters1122.efficiency(player, bonus);
        return hooked == bonus ? level : hooked <= 1 ? 0 : (int) Math.round(Math.sqrt(hooked - 1));
    }
}
