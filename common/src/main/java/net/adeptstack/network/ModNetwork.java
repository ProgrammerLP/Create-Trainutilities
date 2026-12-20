package net.adeptstack.network;

import dev.architectury.networking.NetworkManager;
import dev.architectury.platform.Platform;
import dev.architectury.utils.Env;
import net.adeptstack.network.packets.ConfigureContraptionDoorPacket;
import net.adeptstack.network.packets.ConfigureDoorPacket;
import net.adeptstack.network.packets.ContraptionDoorSettingsPacket;
import net.adeptstack.network.packets.DoorWarningPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;

public class ModNetwork {

    public static void init() {
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ConfigureDoorPacket.TYPE, ConfigureDoorPacket.CODEC,
                (packet, context) -> packet.apply(context));
        NetworkManager.registerReceiver(NetworkManager.Side.C2S, ConfigureContraptionDoorPacket.TYPE, ConfigureContraptionDoorPacket.CODEC,
                (packet, context) -> packet.apply(context));
        // packets to the client only get a receiver on the client, a dedicated server just has to know the type
        if (Platform.getEnvironment() == Env.CLIENT) {
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, DoorWarningPacket.TYPE, DoorWarningPacket.CODEC,
                    (packet, context) -> packet.apply(context));
            NetworkManager.registerReceiver(NetworkManager.Side.S2C, ContraptionDoorSettingsPacket.TYPE, ContraptionDoorSettingsPacket.CODEC,
                    (packet, context) -> packet.apply(context));
        } else {
            NetworkManager.registerS2CPayloadType(ContraptionDoorSettingsPacket.TYPE, ContraptionDoorSettingsPacket.CODEC);
            NetworkManager.registerS2CPayloadType(DoorWarningPacket.TYPE, DoorWarningPacket.CODEC);
        }
    }

    public static void sendToServer(CustomPacketPayload packet) {
        NetworkManager.sendToServer(packet);
    }

    public static void sendToPlayers(Iterable<ServerPlayer> players, CustomPacketPayload packet) {
        NetworkManager.sendToPlayers(players, packet);
    }
}
