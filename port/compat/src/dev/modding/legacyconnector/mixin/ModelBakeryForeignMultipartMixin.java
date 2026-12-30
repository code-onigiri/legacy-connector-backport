package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.core.client.ForeignMultiparts;
import dev.modding.legacyconnector.v1_12_2.adapter.Legacy1122Block;
import net.minecraft.client.renderer.block.model.BlockModelDefinition;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A multipart blockstate file that a hosted 1.8 to 1.12.2 block's states cannot answer does not replace the translated one (ForeignMultipartMixin of 1.21.1). */
@Mixin(ModelBakery.class)
public abstract class ModelBakeryForeignMultipartMixin {
    @WrapOperation(method = "loadModel", require = 0,
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/renderer/block/model/BlockModelDefinition;isMultiPart()Z"))
    private boolean legacyconnector$skipOldMultipart(BlockModelDefinition file, Operation<Boolean> original, @Local StateDefinition<Block, BlockState> states) {
        boolean multipart = original.call(file);
        return multipart && (!(states.getOwner() instanceof Legacy1122Block) || ForeignMultiparts.readable(file, states));
    }
}
