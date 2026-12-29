package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.core.client.PlainIdSearch;
import dev.modding.legacyconnector.core.client.SearchTags;
import java.util.List;
import java.util.function.Function;
import java.util.stream.Stream;
import net.minecraft.client.searchtree.IdSearchTree;
import net.minecraft.client.searchtree.ResourceLocationSearchTree;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The creative search's id and tag index: a legacy item with thousands of subtypes and tags is indexed by each subtype's own names ({@link SearchTags}),
 * and a large index is not sorted ({@link PlainIdSearch}).
 */
@Mixin(value = IdSearchTree.class, priority = 1500)
public abstract class IdSearchTreeTagsMixin {
    @Redirect(method = "<init>", require = 0, at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/searchtree/ResourceLocationSearchTree;create(Ljava/util/List;Ljava/util/function/Function;)Lnet/minecraft/client/searchtree/ResourceLocationSearchTree;"))
    private ResourceLocationSearchTree<Object> legacyconnector$ownTags(List<Object> contents, Function<Object, Stream<ResourceLocation>> tags) {
        return PlainIdSearch.create(contents, SearchTags.limit(tags));
    }
}
