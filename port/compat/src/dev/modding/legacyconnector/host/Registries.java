package dev.modding.legacyconnector.host;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.server.ServerLifecycleHooks;

/** The registries for methods that get them as an argument in 1.21.1 and not in 1.20.1. */
public final class Registries {
    /** Loot tables are no registry in 1.20.1; the key only gives names to theirs. */
    public static final ResourceKey<Registry<LootTable>> LOOT_TABLE = ResourceKey.createRegistryKey(new ResourceLocation("loot_table"));
    private static final RegistryAccess BUILT_IN = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private Registries() {
    }

    public static RegistryAccess current() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess();
        RegistryAccess client = FMLEnvironment.dist == Dist.CLIENT ? Client.access() : null;
        return client != null ? client : BUILT_IN;
    }

    public static RegistryAccess access(HolderLookup.Provider provider) {
        return provider instanceof RegistryAccess a ? a : current();
    }

    /** Kept apart so that a dedicated server never loads the client classes. */
    private static final class Client {
        static RegistryAccess access() {
            var level = net.minecraft.client.Minecraft.getInstance().level;
            return level == null ? null : level.registryAccess();
        }
    }

    /** Who gets the data of a sync event: the player who joined, or everybody after a reload. */
    public static java.util.stream.Stream<net.minecraft.server.level.ServerPlayer> receivers(net.minecraftforge.event.OnDatapackSyncEvent event) {
        return event.getPlayer() != null ? java.util.stream.Stream.of(event.getPlayer()) : event.getPlayerList().getPlayers().stream();
    }
}
