package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.modding.legacyconnector.host.event.BlockDropsEvent;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Posts {@link BlockDropsEvent} for the three ways a block drops its items. */
@Mixin(Block.class)
public abstract class BlockDropsMixin {
    @WrapOperation(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", remap = false))
    private static void legacyconnector$drops(List<ItemStack> drops, Consumer<ItemStack> pop, Operation<Void> original, BlockState state, Level level, BlockPos pos) {
        BlockDropsEvent.around((ServerLevel) level, pos, state, null, null, ItemStack.EMPTY, () -> original.call(drops, pop));
    }

    @WrapOperation(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/LevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", remap = false))
    private static void legacyconnector$drops(List<ItemStack> drops, Consumer<ItemStack> pop, Operation<Void> original, BlockState state, LevelAccessor level, BlockPos pos,
            BlockEntity blockEntity) {
        BlockDropsEvent.around((ServerLevel) level, pos, state, blockEntity, null, ItemStack.EMPTY, () -> original.call(drops, pop));
    }

    // the overload with the flag is Forge's; the one without it calls this one
    @WrapOperation(method = "dropResources(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/entity/BlockEntity;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/item/ItemStack;Z)V",
            at = @At(value = "INVOKE", target = "Ljava/util/List;forEach(Ljava/util/function/Consumer;)V", remap = false), remap = false)
    private static void legacyconnector$drops(List<ItemStack> drops, Consumer<ItemStack> pop, Operation<Void> original, BlockState state, Level level, BlockPos pos,
            BlockEntity blockEntity, Entity breaker, ItemStack tool, boolean dropExperience) {
        BlockDropsEvent.around((ServerLevel) level, pos, state, blockEntity, breaker, tool, () -> original.call(drops, pop));
    }

    @WrapOperation(method = "popResource(Lnet/minecraft/world/level/Level;Ljava/util/function/Supplier;Lnet/minecraft/world/item/ItemStack;)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;addFreshEntity(Lnet/minecraft/world/entity/Entity;)Z"))
    private static boolean legacyconnector$hold(Level level, Entity item, Operation<Boolean> original) {
        return BlockDropsEvent.hold(item) || original.call(level, item);
    }
}
