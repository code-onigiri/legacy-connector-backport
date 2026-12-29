package dev.modding.legacyconnector.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.modding.legacyconnector.core.pack.FolderLanguages;
import java.util.Set;
import net.minecraft.client.resources.language.ClientLanguage;
import net.minecraft.server.packs.resources.ResourceManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** Translations of a namespace only a later pack has override those of the mods, as in 1.7.10 ({@link FolderLanguages#inPackOrder}). */
@Mixin(ClientLanguage.class)
public abstract class ClientLanguagePackOrderMixin {
    @ModifyExpressionValue(method = "loadFrom", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/server/packs/resources/ResourceManager;getNamespaces()Ljava/util/Set;"))
    private static Set<String> legacyconnector$packOrder(Set<String> namespaces, @Local(argsOnly = true) ResourceManager resources) {
        return FolderLanguages.inPackOrder(resources, namespaces);
    }
}
