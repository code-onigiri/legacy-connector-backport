package dev.modding.legacyconnector.host;

import net.minecraft.core.HolderLookup;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.MinecraftServer;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraftforge.server.ServerLifecycleHooks;

/** The registries for methods that get them as an argument in 1.21.1 and not in 1.20.1. */
public final class Registries {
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
}
