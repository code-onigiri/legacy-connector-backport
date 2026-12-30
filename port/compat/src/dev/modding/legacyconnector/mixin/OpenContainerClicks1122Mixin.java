package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.modding.legacyconnector.v1_12_2.bridge.OpenContainers1122;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * The listener's half of {@link OpenContainerEvent1122Mixin}: the game asks the menu before it takes a click, which 1.12 did not. A mixin of its own, as
 * {@code tick} has another name in the listener than in the player.
 */
@Mixin(ServerGamePacketListenerImpl.class)
public abstract class OpenContainerClicks1122Mixin {
    @Shadow
    public ServerPlayer player;

    @ModifyExpressionValue(method = {"handleContainerClick", "handlePlaceRecipe", "handleContainerButtonClick"}, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/inventory/AbstractContainerMenu;stillValid(Lnet/minecraft/world/entity/player/Player;)Z"), require = 0)
    private boolean legacyconnector$openContainerEvent(boolean own) {
        return OpenContainers1122.mayStayOpen(player, own);
    }
}
