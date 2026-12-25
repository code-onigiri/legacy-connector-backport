package dev.modding.legacyconnector.host.event;

import net.minecraftforge.eventbus.api.Event;
import net.minecraftforge.eventbus.api.IEventBus;

public final class Events {
    private Events() {
    }

    /** NeoForge's bus gives the event back; Forge's says whether it was cancelled. */
    public static <E extends Event> E post(IEventBus bus, E event) {
        bus.post(event);
        return event;
    }

    /** {@code CommonHooks.fireBlockBreak}: the event with the answer of the listeners. */
    public static net.minecraftforge.event.level.BlockEvent.BreakEvent blockBreak(net.minecraft.world.level.Level level, net.minecraft.world.level.GameType mode,
            net.minecraft.server.level.ServerPlayer player, net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state) {
        int xp = net.minecraftforge.common.ForgeHooks.onBlockBreakEvent(level, mode, player, pos);
        var event = new net.minecraftforge.event.level.BlockEvent.BreakEvent(level, pos, state, player);
        event.setCanceled(xp == -1);
        return event;
    }

    /** {@code EventHooks.fireBonemealEvent}: the same for bone meal. */
    public static net.minecraftforge.event.entity.player.BonemealEvent bonemeal(net.minecraft.world.entity.player.Player player, net.minecraft.world.level.Level level,
            net.minecraft.core.BlockPos pos, net.minecraft.world.level.block.state.BlockState state, net.minecraft.world.item.ItemStack stack) {
        var event = new net.minecraftforge.event.entity.player.BonemealEvent(player, level, pos, state, stack);
        int answer = net.minecraftforge.event.ForgeEventFactory.onApplyBonemeal(player, level, pos, state, stack);
        event.setCanceled(answer < 0);
        event.setResult(answer > 0 ? Event.Result.ALLOW : Event.Result.DEFAULT);
        return event;
    }

    /** {@code CommonHooks.fireCriticalHit}: always an event, which 1.20.1 has only for a hit that counts. */
    public static net.minecraftforge.event.entity.player.CriticalHitEvent criticalHit(net.minecraft.world.entity.player.Player player, net.minecraft.world.entity.Entity target,
            boolean vanilla, float modifier) {
        var event = net.minecraftforge.common.ForgeHooks.getCriticalHit(player, target, vanilla, modifier);
        if (event != null) return event;
        event = new net.minecraftforge.event.entity.player.CriticalHitEvent(player, target, modifier, vanilla);
        event.setResult(Event.Result.DENY);
        return event;
    }

    /** The mod's own bus, or null when it is no Java mod. */
    public static IEventBus busOf(net.minecraftforge.fml.ModContainer mod) {
        return mod instanceof net.minecraftforge.fml.javafmlmod.FMLModContainer java ? java.getEventBus() : null;
    }

    /** An item only lives on in 1.20.1 when the event is cancelled too. */
    public static void extraLife(net.minecraftforge.event.entity.item.ItemExpireEvent event, int ticks) {
        event.setExtraLife(event.getExtraLife() + ticks);
        event.setCanceled(true);
    }

    public static boolean critical(net.minecraftforge.event.entity.player.CriticalHitEvent event) {
        var r = event.getResult();
        return r == net.minecraftforge.eventbus.api.Event.Result.ALLOW || event.isVanillaCritical() && r == net.minecraftforge.eventbus.api.Event.Result.DEFAULT;
    }
}
