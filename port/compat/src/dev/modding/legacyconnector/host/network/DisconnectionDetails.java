package dev.modding.legacyconnector.host.network;

import net.minecraft.network.chat.Component;

/** Why a connection ended; 1.20.1 hands on the text only. */
public record DisconnectionDetails(Component reason) {
}
