package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.core.HostedBeds;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Lying down in a legacy mod's bed: 1.20.1 reads its direction from a property the block does not have, and makes it the spawn point at once. */
@Mixin(ServerPlayer.class)
public abstract class ServerPlayerHostedBedMixin {
    @WrapOperation(method = "startSleepInBed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getValue(Lnet/minecraft/world/level/block/state/properties/Property;)Ljava/lang/Comparable;"))
    private Comparable<?> legacyconnector$bedDirection(BlockState state, Property<?> property, Operation<Comparable<?>> original, BlockPos pos) {
        ServerPlayer self = (ServerPlayer) (Object) this;
        return HostedBeds.isBed(self.level(), pos, state, self) ? state.getBedDirection(self.level(), pos) : original.call(state, property);
    }

    /** Getting up does it, as in the old games (HostedBeds). */
    @WrapOperation(method = "startSleepInBed", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/level/ServerPlayer;setRespawnPosition(Lnet/minecraft/resources/ResourceKey;Lnet/minecraft/core/BlockPos;FZZ)V"))
    private void legacyconnector$bedSpawn(ServerPlayer self, ResourceKey<Level> level, BlockPos pos, float angle, boolean forced, boolean tell, Operation<Void> original) {
        if (!HostedBeds.isBed(self.level(), pos, self.level().getBlockState(pos), self)) original.call(self, level, pos, angle, forced, tell);
    }
}
