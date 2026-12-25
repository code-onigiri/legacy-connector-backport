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
    /** Neither are the triggers of advancements ({@link DeferredHolder#register} hands them to {@code CriteriaTriggers}) and the parts of item predicates. */
    public static final ResourceKey<Registry<net.minecraft.advancements.CriterionTrigger<?>>> TRIGGER_TYPE = ResourceKey.createRegistryKey(new ResourceLocation("trigger_type"));
    public static final ResourceKey<Registry<Object>> ITEM_SUB_PREDICATE_TYPE = ResourceKey.createRegistryKey(new ResourceLocation("item_sub_predicate_type"));
    /** NeoForge's registry of attachments, as far as a {@code DeferredRegister} is made from it. */
    public static final Unregistered<dev.modding.legacyconnector.host.attachment.AttachmentType<?>> ATTACHMENT_TYPES =
            new Unregistered<>(ResourceKey.createRegistryKey(new ResourceLocation("neoforge", "attachment_types")));

    public record Unregistered<T>(ResourceKey<Registry<T>> key) {}

    public static final ResourceKey<Registry<dev.modding.legacyconnector.host.world.JukeboxSong>> JUKEBOX_SONG = ResourceKey.createRegistryKey(new ResourceLocation("jukebox_song"));

    private static final RegistryAccess BUILT_IN = RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);

    private Registries() {
    }

    public static RegistryAccess current() {
        MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
        if (server != null) return server.registryAccess();
        RegistryAccess client = FMLEnvironment.dist == Dist.CLIENT ? Client.access() : null;
        return client != null ? client : BUILT_IN;
    }

    /** Which registry's event comes last; Forge does not tell. */
    public static java.util.List<ResourceLocation> registrationOrder() {
        return java.util.List.of(net.minecraftforge.registries.ForgeRegistries.Keys.GLOBAL_LOOT_MODIFIER_SERIALIZERS.location());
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
