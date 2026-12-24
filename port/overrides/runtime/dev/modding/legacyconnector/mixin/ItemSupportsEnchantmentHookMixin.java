package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.host.Holders;
import dev.modding.legacyconnector.mixinplugin.CoremodHook;
import dev.modding.legacyconnector.v1_12_2.bridge.CoremodSites1122;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** {@code CoremodSites1122.ENCHANT_FITS} and {@code DAMAGE_ENCHANT_FITS}: the anvil asks {@code canEnchant}, the enchanting table the other one. */
@CoremodHook
@Mixin(Enchantment.class)
public abstract class ItemSupportsEnchantmentHookMixin {
    @Inject(method = {"canEnchant", "canApplyAtEnchantingTable"}, at = @At("RETURN"), cancellable = true, require = 0)
    private void legacyconnector$coremodEnchantmentFits(ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() || !(CoremodSites1122.ENCHANT_FITS.listed() || CoremodSites1122.DAMAGE_ENCHANT_FITS.listed())) return;
        if (CoremodSites1122.enchantmentFits(Holders.enchantment((Enchantment) (Object) this), stack)) cir.setReturnValue(true);
    }
}
