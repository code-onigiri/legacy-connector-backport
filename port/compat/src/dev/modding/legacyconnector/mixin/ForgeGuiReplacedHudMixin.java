package dev.modding.legacyconnector.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.v1_12_2.client.Hud1122;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(value = ForgeGui.class, remap = false)
public abstract class ForgeGuiReplacedHudMixin {
    @WrapOperation(method = {"render", "m_280421_"}, at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList;forEach(Ljava/util/function/Consumer;)V"))
    private void legacyconnector$drawHud(ImmutableList<NamedGuiOverlay> overlays, Consumer<NamedGuiOverlay> render, Operation<Void> original,
            @Local(argsOnly = true) GuiGraphics graphics, @Local(argsOnly = true) float partialTick) {
        Hud1122.drawLayers(graphics, partialTick, () -> original.call(overlays, render));
    }
}
