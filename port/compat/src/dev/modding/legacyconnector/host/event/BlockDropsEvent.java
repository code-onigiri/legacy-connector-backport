package dev.modding.legacyconnector.host.event;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.level.BlockEvent;
import net.minecraftforge.eventbus.api.Cancelable;

/** NeoForge's event for the items a broken block drops, before they enter the world. {@code BlockDropsMixin} holds them back and posts it. */
@Cancelable
public final class BlockDropsEvent extends BlockEvent {
    /** The items held back on this thread, or null when none are. A drop can break another block. */
    private static final ThreadLocal<List<ItemEntity>> HELD = new ThreadLocal<>();

    private final ServerLevel level;
    private final BlockEntity blockEntity;
    private final List<ItemEntity> drops;
    private final Entity breaker;
    private final ItemStack tool;

    public BlockDropsEvent(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity, List<ItemEntity> drops, Entity breaker, ItemStack tool) {
        super(level, pos, state);
        this.level = level;
        this.blockEntity = blockEntity;
        this.drops = drops;
        this.breaker = breaker;
        this.tool = tool;
    }

    /** Runs {@code drop}, which spawns the items of the block, and lets the listeners change them first. */
    public static void around(ServerLevel level, BlockPos pos, BlockState state, BlockEntity blockEntity, Entity breaker, ItemStack tool, Runnable drop) {
        List<ItemEntity> outer = HELD.get(), held = new ArrayList<>();
        HELD.set(held);
        try {
            drop.run();
        } finally {
            HELD.set(outer);
        }
        BlockDropsEvent event = new BlockDropsEvent(level, pos, state, blockEntity, held, breaker, tool);
        if (!MinecraftForge.EVENT_BUS.post(event)) for (ItemEntity item : event.drops) level.addFreshEntity(item);
    }

    /** Whether the item waits for the event instead of entering the world now. */
    public static boolean hold(Entity entity) {
        List<ItemEntity> held = HELD.get();
        return held != null && entity instanceof ItemEntity item && held.add(item);
    }

    @Override
    public ServerLevel getLevel() {
        return level;
    }

    public BlockEntity getBlockEntity() {
        return blockEntity;
    }

    public List<ItemEntity> getDrops() {
        return drops;
    }

    public Entity getBreaker() {
        return breaker;
    }

    public ItemStack getTool() {
        return tool;
    }
}
