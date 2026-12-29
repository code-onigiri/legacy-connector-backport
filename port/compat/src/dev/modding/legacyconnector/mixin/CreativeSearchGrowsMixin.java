package dev.modding.legacyconnector.mixin;

import dev.modding.legacyconnector.core.client.GradualSearches;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** A search made before the index is complete is repeated every half second until it is; the list stays at its row ({@link GradualSearches}). */
@Mixin(CreativeModeInventoryScreen.class)
public abstract class CreativeSearchGrowsMixin {
    @Shadow private static CreativeModeTab selectedTab;
    @Shadow private EditBox searchBox;
    @Unique private boolean legacyconnector$partial;
    @Unique private int legacyconnector$ticks;

    @Shadow private void refreshCurrentTabContents(Collection<ItemStack> items) {}

    @Inject(method = "refreshSearchResults", at = @At("HEAD"))
    private void legacyconnector$searched(CallbackInfo ci) {
        legacyconnector$partial = legacyconnector$textSearch() && GradualSearches.incomplete();
    }

    @Inject(method = "containerTick", at = @At("TAIL"))
    private void legacyconnector$repeat(CallbackInfo ci) {
        boolean waiting = legacyconnector$partial && legacyconnector$textSearch();
        GradualSearches.searching(waiting);
        if (waiting && (++legacyconnector$ticks % 10 == 0 || !GradualSearches.incomplete())) refreshCurrentTabContents(List.of());
    }

    @Unique
    private boolean legacyconnector$textSearch() {
        return selectedTab.hasSearchBar() && !searchBox.getValue().isEmpty() && !searchBox.getValue().startsWith("#");
    }
}
