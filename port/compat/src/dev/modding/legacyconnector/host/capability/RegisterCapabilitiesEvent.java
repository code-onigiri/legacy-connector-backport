package dev.modding.legacyconnector.host.capability;

import net.minecraft.core.Direction;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ItemLike;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraftforge.common.capabilities.Capability;
import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.fml.event.IModBusEvent;

/** NeoForge's registration of capabilities by type, posted once the registries are filled; {@link Capabilities} answers from it. */
public final class RegisterCapabilitiesEvent extends Event implements IModBusEvent {
    public <T, BE extends BlockEntity> void registerBlockEntity(Capability<T> capability, BlockEntityType<? extends BE> type,
            ICapabilityProvider<? super BE, Direction, T> provider) {
        Capabilities.BLOCK_ENTITIES.add(capability, type, provider);
    }

    public <T> void registerItem(Capability<T> capability, ICapabilityProvider<ItemStack, Void, T> provider, ItemLike... items) {
        for (ItemLike item : items) Capabilities.ITEMS.add(capability, item.asItem(), provider);
    }
}
