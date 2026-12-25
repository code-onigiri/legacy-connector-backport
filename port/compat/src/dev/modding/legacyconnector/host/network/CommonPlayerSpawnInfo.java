package dev.modding.legacyconnector.host.network;

import java.util.Optional;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.network.protocol.game.ClientboundRespawnPacket;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeManager;
import net.minecraft.world.level.dimension.DimensionType;

/** What a client is told of the level it appears in; 1.20.1's packets take the values one by one. */
public record CommonPlayerSpawnInfo(Holder<DimensionType> dimensionType, ResourceKey<Level> dimension, long seed, GameType gameType, GameType previousGameType,
        boolean isDebug, boolean isFlat, Optional<GlobalPos> lastDeathLocation, int portalCooldown) {
    public static CommonPlayerSpawnInfo of(ServerPlayer player, ServerLevel level) {
        return new CommonPlayerSpawnInfo(level.dimensionTypeRegistration(), level.dimension(), BiomeManager.obfuscateSeed(level.getSeed()),
                player.gameMode.getGameModeForPlayer(), player.gameMode.getPreviousGameModeForPlayer(), level.isDebug(), level.isFlat(),
                player.getLastDeathLocation(), player.getPortalCooldown());
    }

    public ClientboundRespawnPacket respawn(byte dataToKeep) {
        return new ClientboundRespawnPacket(dimensionType.unwrapKey().orElseThrow(), dimension, seed, gameType, previousGameType, isDebug, isFlat, dataToKeep,
                lastDeathLocation, portalCooldown);
    }
}
