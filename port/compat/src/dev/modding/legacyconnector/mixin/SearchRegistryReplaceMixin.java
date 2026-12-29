package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.core.client.GradualSearches;
import java.util.List;
import net.minecraft.client.searchtree.RefreshableSearchTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Work on an index stops when a newer one takes its place ({@link GradualSearches}). */
@Mixin(targets = "net.minecraft.client.searchtree.SearchRegistry$TreeEntry")
public abstract class SearchRegistryReplaceMixin<T> {
    @Shadow RefreshableSearchTree<T> tree;

    @Inject(method = "populate", at = @At("HEAD"))
    private void legacyconnector$dropOld(List<T> contents, CallbackInfo ci) {
        if (tree instanceof GradualSearches.Tree old) old.legacyconnector$drop();
    }
}
