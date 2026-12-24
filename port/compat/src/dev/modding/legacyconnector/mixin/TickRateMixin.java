package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.host.TickRate;
import java.util.function.BooleanSupplier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MinecraftServer.class)
public abstract class TickRateMixin {
    @ModifyConstant(method = "runServer", constant = @Constant(longValue = 50L))
    private long legacyconnector$tickMillis(long millis) {
        return TickRate.of((MinecraftServer) (Object) this).millis();
    }

    @Inject(method = "tickServer", at = @At("HEAD"))
    private void legacyconnector$beginTick(BooleanSupplier hasTime, CallbackInfo ci) {
        TickRate.of((MinecraftServer) (Object) this).beginTick();
    }

    @WrapOperation(method = "tickChildren", at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;tick(Ljava/util/function/BooleanSupplier;)V"))
    private void legacyconnector$tickLevel(ServerLevel level, BooleanSupplier hasTime, Operation<Void> tick) {
        TickRate.of((MinecraftServer) (Object) this).tickLevel(level, hasTime, () -> tick.call(level, hasTime));
    }
}
