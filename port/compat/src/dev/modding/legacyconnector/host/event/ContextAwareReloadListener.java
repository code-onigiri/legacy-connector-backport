package dev.modding.legacyconnector.host.event;

import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.PreparableReloadListener;
import net.minecraftforge.common.crafting.conditions.ICondition;

/** A reload listener NeoForge tells the conditions of the reload; Forge has them in its own event instead. */
public abstract class ContextAwareReloadListener implements PreparableReloadListener {
    private ICondition.IContext context = ICondition.IContext.EMPTY;

    public void injectContext(ICondition.IContext context, HolderLookup.Provider registries) {
        this.context = context;
    }

    protected final ICondition.IContext getContext() {
        return context;
    }
}
