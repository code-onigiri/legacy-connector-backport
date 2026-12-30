package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.host.network.Menus;
import java.util.OptionalInt;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.MenuProvider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A menu that tells the client more than its number, opened by the game's own call: Forge 1.20.1 has another call for those. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerMenuDataMixin {
    @Inject(method = "openMenu", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$withData(MenuProvider provider, CallbackInfoReturnable<OptionalInt> cir) {
        if (provider instanceof Menus.WithData menu) cir.setReturnValue(Menus.open((ServerPlayer) (Object) this, menu, menu::writeClientSideData));
    }
}
