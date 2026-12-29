package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.core.client.GradualSearches;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.FullTextSearchTree;
import net.minecraft.client.searchtree.PlainTextSearchTree;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** The creative search's text index is made over many frames when it is large ({@link GradualSearches}). */
@Mixin(FullTextSearchTree.class)
public abstract class FullTextSearchTreeGradualMixin<T> implements GradualSearches.Tree {
    @Shadow private PlainTextSearchTree<T> plainTextSearchTree;

    @Redirect(method = "refresh", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/searchtree/PlainTextSearchTree;create(Ljava/util/List;Ljava/util/function/Function;)Lnet/minecraft/client/searchtree/PlainTextSearchTree;"))
    private PlainTextSearchTree<T> legacyconnector$gradual(List<T> contents, Function<T, Stream<String>> filler) {
        legacyconnector$drop();
        return GradualSearches.create(contents, filler);
    }

    @Override
    public void legacyconnector$drop() {
        GradualSearches.drop(plainTextSearchTree);
    }
}
