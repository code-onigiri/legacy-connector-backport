package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.modding.legacyconnector.core.pack.OldModPacks;
import net.minecraftforge.forgespi.language.IModFileInfo;
import net.minecraftforge.resource.PathPackResources;
import net.minecraftforge.resource.ResourcePackLoader;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Jars older than data packs serve no data ({@link OldModPacks}); upstream does it in ResourcePackLoaderLegacy1201Mixin. */
@Mixin(value = ResourcePackLoader.class, remap = false)
public abstract class ModPackOldDataMixin {
    @ModifyReturnValue(method = "createPackForMod", at = @At("RETURN"), require = 0)
    private static PathPackResources legacyconnector$withoutOldData(PathPackResources pack, IModFileInfo file) {
        return OldModPacks.forMod(file, pack);
    }
}
