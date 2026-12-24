package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.mixinplugin.CoremodHook;
import dev.modding.legacyconnector.v1_7_10.bridge.CoremodSitesClientGui;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.util.profiling.ProfilerFiller;
import net.minecraftforge.client.gui.overlay.ForgeGui;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** {@link ClientGuiSectionHudHookMixin} for the parts of the HUD that Forge 1.20.1 draws in {@code ForgeGui}. */
@CoremodHook
@Mixin(value = ForgeGui.class, remap = false)
public abstract class ClientGuiSectionForgeHudHookMixin {
    @WrapOperation(method = {"renderBossHealth", "renderArmor", "renderAir", "renderHealth", "renderFood", "renderSleepFade", "renderHUDText", "renderRecordOverlay",
            "renderTitle", "renderChat"}, at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;push(Ljava/lang/String;)V", remap = true), require = 0)
    private void legacyconnector$coremodHudSection(ProfilerFiller profiler, String name, Operation<Void> original, @Local(argsOnly = true) GuiGraphics graphics) {
        if (!CoremodSitesClientGui.PROFILE.listed()) {
            original.call(profiler, name);
            return;
        }
        GuiGraphics previous = CoremodSitesClientGui.guiSection(graphics);
        try {
            original.call(profiler, name);
        } finally {
            CoremodSitesClientGui.guiSection(previous);
        }
    }

    @WrapOperation(method = "renderHealthMount", at = @At(value = "INVOKE", target = "Lnet/minecraft/util/profiling/ProfilerFiller;popPush(Ljava/lang/String;)V", remap = true), require = 0)
    private void legacyconnector$coremodHudSectionSwap(ProfilerFiller profiler, String name, Operation<Void> original, @Local(argsOnly = true) GuiGraphics graphics) {
        if (!CoremodSitesClientGui.PROFILE.listed()) {
            original.call(profiler, name);
            return;
        }
        GuiGraphics previous = CoremodSitesClientGui.guiSection(graphics);
        try {
            original.call(profiler, name);
        } finally {
            CoremodSitesClientGui.guiSection(previous);
        }
    }
}
