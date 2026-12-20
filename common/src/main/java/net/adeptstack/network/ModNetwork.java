package net.adeptstack.network;

import dev.architectury.networking.NetworkChannel;
import net.adeptstack.network.packets.ConfigureContraptionDoorPacket;
import net.adeptstack.network.packets.ConfigureDoorPacket;
import net.adeptstack.network.packets.ContraptionDoorSettingsPacket;
import net.adeptstack.network.packets.DoorWarningPacket;
import net.minecraft.resources.ResourceLocation;

import static net.adeptstack.Main.MOD_ID;

public class ModNetwork {

    public static final NetworkChannel CHANNEL = NetworkChannel.create(new ResourceLocation(MOD_ID, MOD_ID + "_network"));

    public static void init() {
        CHANNEL.register(ConfigureDoorPacket.class, ConfigureDoorPacket::encode, ConfigureDoorPacket::new, ConfigureDoorPacket::apply);
        CHANNEL.register(DoorWarningPacket.class, DoorWarningPacket::encode, DoorWarningPacket::new, DoorWarningPacket::apply);
        CHANNEL.register(ConfigureContraptionDoorPacket.class, ConfigureContraptionDoorPacket::encode, ConfigureContraptionDoorPacket::new, ConfigureContraptionDoorPacket::apply);
        CHANNEL.register(ContraptionDoorSettingsPacket.class, ContraptionDoorSettingsPacket::encode, ContraptionDoorSettingsPacket::new, ContraptionDoorSettingsPacket::apply);
    }
}
