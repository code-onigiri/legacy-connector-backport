package dev.modding.legacyconnector.host.event;

import dev.modding.legacyconnector.host.DeltaTracker;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;

/** Posts the tick events of NeoForge 1.21.1 from Forge's phased ones. The mod constructor calls the registration of its side. */
public final class HostEvents {
    private HostEvents() {
    }

    /** Called at the end of the mod's constructor, when its own listeners are there. */
    public static void registerMod(IEventBus modBus) {
        modBus.post(new dev.modding.legacyconnector.host.network.RegisterPayloadHandlersEvent());
        MinecraftForge.EVENT_BUS.addListener((net.minecraftforge.registries.IdMappingEvent e) -> dev.modding.legacyconnector.host.Aliases.restore());
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> modBus.post(new ModifyDefaultComponentsEvent())));
    }

    public static void registerCommon() {
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ServerTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new ServerTickEvent.Pre(e::haveTime, e.getServer()) : new ServerTickEvent.Post(e::haveTime, e.getServer())));
        bus.addListener((TickEvent.LevelTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new LevelTickEvent.Pre(e::haveTime, e.level) : new LevelTickEvent.Post(e::haveTime, e.level)));
        bus.addListener((TickEvent.PlayerTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new PlayerTickEvent.Pre(e.player) : new PlayerTickEvent.Post(e.player)));
    }

    public static void registerClient() {
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ClientTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new ClientTickEvent.Pre() : new ClientTickEvent.Post()));
        bus.addListener((TickEvent.RenderTickEvent e) -> {
            DeltaTracker delta = DeltaTracker.of(e.renderTickTime);
            bus.post(e.phase == TickEvent.Phase.START ? new RenderFrameEvent.Pre(delta) : new RenderFrameEvent.Post(delta));
        });
    }
}
