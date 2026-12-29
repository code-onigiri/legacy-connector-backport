package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.v1_7_10.bridge.VanillaSwap1710;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Explosion.class)
public abstract class VanillaSwapExplosion1710Mixin {
    @WrapOperation(method = "finalizeExplosion", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/block/state/BlockState;onBlockExploded(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/Explosion;)V", remap = false))
    private void legacyconnector$swapExplosion(BlockState state, Level level, BlockPos pos, Explosion explosion, Operation<Void> original) {
        if (VanillaSwap1710.swapOf(state.getBlock(), state) == null) original.call(state, level, pos, explosion);
        else VanillaSwap1710.explode(explosion.radius, () -> original.call(state, level, pos, explosion));
    }
}
