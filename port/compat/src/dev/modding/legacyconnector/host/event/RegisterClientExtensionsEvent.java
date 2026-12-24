package dev.modding.legacyconnector.host.event;

import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.client.extensions.common.IClientBlockExtensions;
import net.minecraftforge.client.extensions.common.IClientFluidTypeExtensions;
import net.minecraftforge.client.extensions.common.IClientItemExtensions;
import net.minecraftforge.client.extensions.common.IClientMobEffectExtensions;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fluids.FluidType;
import net.minecraftforge.fml.event.IModBusEvent;

/** Puts the extensions where Forge's own {@code initializeClient} would have. */
public class RegisterClientExtensionsEvent extends Event implements IModBusEvent {
    public void registerItem(IClientItemExtensions extensions, Item... items) {
        for (Item item : items) item.renderProperties = extensions;
    }

    public void registerBlock(IClientBlockExtensions extensions, Block... blocks) {
        for (Block block : blocks) block.renderProperties = extensions;
    }

    public void registerFluidType(IClientFluidTypeExtensions extensions, FluidType... types) {
        for (FluidType type : types) type.renderProperties = extensions;
    }

    public void registerMobEffect(IClientMobEffectExtensions extensions, MobEffect... effects) {
        for (MobEffect effect : effects) effect.effectRenderer = extensions;
    }
}
