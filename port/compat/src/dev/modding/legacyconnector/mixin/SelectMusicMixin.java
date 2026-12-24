package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.host.event.SelectMusicEvent;
import net.minecraft.client.Minecraft;
import net.minecraft.client.sounds.MusicManager;
import net.minecraftforge.common.MinecraftForge;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MusicManager.class)
public abstract class SelectMusicMixin {
    @Shadow @Final private Minecraft minecraft;

    @Shadow public abstract void stopPlaying();

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void legacyconnector$selectMusic(CallbackInfo ci) {
        SelectMusicEvent event = new SelectMusicEvent(minecraft.getSituationalMusic());
        MinecraftForge.EVENT_BUS.post(event);
        if (event.getMusic() != null) return;
        stopPlaying();
        ci.cancel();
    }
}
