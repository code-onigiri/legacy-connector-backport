package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.v1_7_10.bridge.VanillaSwap1710;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.LootParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** The explosion's part of {@link VanillaSwapState1710Mixin}: 1.20.1 asks for the drops of a blown up block here. */
@Mixin(Explosion.class)
public abstract class ExplosionSwap1710Mixin {
    @Shadow
    private float radius;

    @WrapOperation(method = "finalizeExplosion", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getDrops(Lnet/minecraft/world/level/storage/loot/LootParams$Builder;)Ljava/util/List;"))
    private List<ItemStack> legacyconnector$swapExplosion(BlockState state, LootParams.Builder params, Operation<List<ItemStack>> original) {
        if (VanillaSwap1710.swapOf(state.getBlock(), state) == null) return original.call(state, params);
        List<List<ItemStack>> drops = new java.util.ArrayList<>(1);
        VanillaSwap1710.explode(radius, () -> drops.add(original.call(state, params)));
        return drops.isEmpty() ? List.of() : drops.get(0);
    }
}
