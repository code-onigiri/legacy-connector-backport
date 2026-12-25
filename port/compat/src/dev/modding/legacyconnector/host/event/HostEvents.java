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
        modBus.addListener((net.minecraftforge.registries.NewRegistryEvent e) -> dev.modding.legacyconnector.host.recipe.IngredientType.createRegistry(e));
        modBus.addListener(net.minecraftforge.eventbus.api.EventPriority.LOWEST, (net.minecraftforge.registries.RegisterEvent e) -> dev.modding.legacyconnector.host.recipe.IngredientType.registered(e));
        modBus.addListener((net.minecraftforge.registries.RegisterEvent e) -> dev.modding.legacyconnector.host.world.AddStructureSpawns.register(e));
        modBus.addListener((FMLCommonSetupEvent e) -> e.enqueueWork(() -> modBus.post(new ModifyDefaultComponentsEvent())));
    }

    public static void registerCommon() {
        showIssues();
        IEventBus bus = MinecraftForge.EVENT_BUS;
        bus.addListener((TickEvent.ServerTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new ServerTickEvent.Pre(e::haveTime, e.getServer()) : new ServerTickEvent.Post(e::haveTime, e.getServer())));
        bus.addListener((TickEvent.LevelTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new LevelTickEvent.Pre(e::haveTime, e.level) : new LevelTickEvent.Post(e::haveTime, e.level)));
        bus.addListener((TickEvent.PlayerTickEvent e) -> bus.post(e.phase == TickEvent.Phase.START
                ? new PlayerTickEvent.Pre(e.player) : new PlayerTickEvent.Post(e.player)));
    }

    /** The issues of the loader ({@code CandidateLocator.ISSUES}, one per line: severity, tab, text). It has no other way to the screen of 1.20.1. */
    private static void showIssues() {
        var mod = net.minecraftforge.fml.ModLoadingContext.get().getActiveContainer().getModInfo();
        System.getProperty("legacyconnector.host.issues", "").lines().filter(line -> !line.isBlank()).forEach(line ->
                net.minecraftforge.fml.ModLoader.get().addWarning(new net.minecraftforge.fml.ModLoadingWarning(mod,
                        net.minecraftforge.fml.ModLoadingStage.CONSTRUCT, "legacyconnector.host.issue", line.substring(line.indexOf('\t') + 1))));
    }

    /** The mod bus's part of the client. */
    public static void registerModClient(IEventBus modBus) {
        // the first client event after the registries are filled
        modBus.addListener((net.minecraftforge.client.event.RegisterClientReloadListenersEvent e) -> modBus.post(new RegisterClientExtensionsEvent()));
        modBus.addListener((net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent e) -> e.enqueueWork(() -> modBus.post(new RegisterRenderBuffersEvent())));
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
