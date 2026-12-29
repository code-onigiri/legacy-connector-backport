package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.core.SizeAttributes;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.network.protocol.game.ClientboundUpdateAttributesPacket;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** An entity whose {@link SizeAttributes} the server sent takes its new size; 1.20.1 has no place where a living entity hears of a changed attribute. */
@Mixin(ClientPacketListener.class)
public abstract class ClientSizeAttributesMixin {
    @Shadow
    private ClientLevel level;

    @Inject(method = "handleUpdateAttributes", at = @At("TAIL"))
    private void legacyconnector$sizeChanged(ClientboundUpdateAttributesPacket packet, CallbackInfo ci) {
        if (level == null || !(level.getEntity(packet.getEntityId()) instanceof LivingEntity entity)) return;
        for (var value : packet.getValues()) {
            if (SizeAttributes.isSize(value.getAttribute())) {
                entity.refreshDimensions();
                return;
            }
        }
    }
}
