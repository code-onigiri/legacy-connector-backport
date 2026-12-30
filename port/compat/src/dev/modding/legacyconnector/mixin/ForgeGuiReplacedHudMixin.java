package dev.modding.legacyconnector.mixin;

import com.google.common.collect.ImmutableList;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.v1_12_2.client.Hud1122;
import java.util.function.Consumer;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import net.minecraftforge.client.gui.overlay.IGuiOverlay;
import net.minecraftforge.client.gui.overlay.NamedGuiOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** A 1.12.2 or 1.8.9 mod's own HUD in place of the game's (GuiLayerManagerReplacedHudMixin of 1.21.1), between the events around the HUD. */
@Mixin(value = ForgeGui.class, remap = false)
public abstract class ForgeGuiReplacedHudMixin {
    @WrapOperation(method = {"render", "m_280421_"}, at = @At(value = "INVOKE", target = "Lcom/google/common/collect/ImmutableList;forEach(Ljava/util/function/Consumer;)V"), require = 0)
    private void legacyconnector$ownHud(ImmutableList<NamedGuiOverlay> overlays, Consumer<NamedGuiOverlay> draw, Operation<Void> original, GuiGraphics graphics, float partialTick) {
        Hud1122.drawLayers(graphics, partialTick, () -> original.call(overlays, draw));
    }

    @WrapOperation(method = "lambda$render$0", at = @At(value = "INVOKE",
            target = "Lnet/minecraftforge/client/gui/overlay/IGuiOverlay;render(Lnet/minecraftforge/client/gui/overlay/ForgeGui;Lnet/minecraft/client/gui/GuiGraphics;FII)V"), require = 0)
    private void legacyconnector$leftOut(IGuiOverlay body, ForgeGui gui, GuiGraphics graphics, float partialTick, int width, int height, Operation<Void> original,
            @Local(argsOnly = true) NamedGuiOverlay overlay) {
        if (!Hud1122.leavesOut(overlay.id())) original.call(body, gui, graphics, partialTick, width, height);
    }
}
