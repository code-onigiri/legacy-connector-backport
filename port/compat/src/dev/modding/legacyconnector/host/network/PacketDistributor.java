package dev.modding.legacyconnector.host.network;

import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;

/** The senders of NeoForge, over Forge's targets. */
public final class PacketDistributor {
    private PacketDistributor() {
    }

    private static void send(net.minecraftforge.network.PacketDistributor.PacketTarget target, CustomPacketPayload payload, CustomPacketPayload... more) {
        Payloads.packets(payload, PacketFlow.CLIENTBOUND, target::send);
        for (CustomPacketPayload p : more) Payloads.packets(p, PacketFlow.CLIENTBOUND, target::send);
    }

    public static void sendToServer(CustomPacketPayload payload, CustomPacketPayload... more) {
        var server = net.minecraftforge.network.PacketDistributor.SERVER.noArg();
        Payloads.packets(payload, PacketFlow.SERVERBOUND, server::send);
        for (CustomPacketPayload p : more) Payloads.packets(p, PacketFlow.SERVERBOUND, server::send);
    }

    public static void sendToPlayer(ServerPlayer player, CustomPacketPayload payload, CustomPacketPayload... more) {
        if (player.connection == null) return;
        send(net.minecraftforge.network.PacketDistributor.PLAYER.with(() -> player), payload, more);
    }

    public static void sendToPlayersInDimension(ServerLevel level, CustomPacketPayload payload, CustomPacketPayload... more) {
        send(net.minecraftforge.network.PacketDistributor.DIMENSION.with(level::dimension), payload, more);
    }

    public static void sendToPlayersNear(ServerLevel level, ServerPlayer excluded, double x, double y, double z, double radius, CustomPacketPayload payload, CustomPacketPayload... more) {
        send(net.minecraftforge.network.PacketDistributor.NEAR.with(() -> new net.minecraftforge.network.PacketDistributor.TargetPoint(excluded, x, y, z, radius, level.dimension())), payload, more);
    }

    public static void sendToAllPlayers(CustomPacketPayload payload, CustomPacketPayload... more) {
        send(net.minecraftforge.network.PacketDistributor.ALL.noArg(), payload, more);
    }

    public static void sendToPlayersTrackingEntity(Entity entity, CustomPacketPayload payload, CustomPacketPayload... more) {
        send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY.with(() -> entity), payload, more);
    }

    public static void sendToPlayersTrackingEntityAndSelf(Entity entity, CustomPacketPayload payload, CustomPacketPayload... more) {
        send(net.minecraftforge.network.PacketDistributor.TRACKING_ENTITY_AND_SELF.with(() -> entity), payload, more);
    }

    public static void sendToPlayersTrackingChunk(ServerLevel level, ChunkPos pos, CustomPacketPayload payload, CustomPacketPayload... more) {
        for (ServerPlayer player : level.getChunkSource().chunkMap.getPlayers(pos, false)) sendToPlayer(player, payload, more);
    }
}
