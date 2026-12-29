package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.host.network.LoginPayloads;
import java.util.List;
import net.minecraft.network.Connection;
import net.minecraftforge.network.HandshakeHandler;
import net.minecraftforge.network.NetworkHooks;
import net.minecraftforge.network.NetworkRegistry;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(value = HandshakeHandler.class, remap = false)
public abstract class ForgeLoginPayloadsMixin {
    @Shadow @Final private Connection manager;
    @Shadow private List<NetworkRegistry.LoginPayload> messageList;
    @Unique private boolean legacyconnector$queued;

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void legacyconnector$queuePayloads(CallbackInfoReturnable<Boolean> cir) {
        if (legacyconnector$queued || manager.isMemoryConnection() || NetworkHooks.getConnectionData(manager) == null) return;
        legacyconnector$queued = true;
        LoginPayloads.append(manager, messageList::add);
    }
}
