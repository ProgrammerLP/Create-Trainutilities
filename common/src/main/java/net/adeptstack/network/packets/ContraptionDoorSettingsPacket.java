package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import net.adeptstack.Main;
import net.adeptstack.client.ClientWrapper;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Tells clients the new settings of a door on a contraption, after a player changed them.
 */
public class ContraptionDoorSettingsPacket implements CustomPacketPayload {

    public static final Type<ContraptionDoorSettingsPacket> TYPE = new Type<>(Main.asResource("contraption_door_settings"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ContraptionDoorSettingsPacket> CODEC =
            StreamCodec.ofMember(ContraptionDoorSettingsPacket::encode, ContraptionDoorSettingsPacket::new);

    private final int entityId;
    private final BlockPos localPos;
    private final DoorSettings settings;

    /**
     * @param entityId id of the contraption entity the door is part of
     * @param localPos position of the door's lower half within the contraption
     */
    public ContraptionDoorSettingsPacket(int entityId, BlockPos localPos, DoorSettings settings) {
        this.entityId = entityId;
        this.localPos = localPos;
        this.settings = settings;
    }

    public ContraptionDoorSettingsPacket(RegistryFriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBlockPos(), DoorSettings.read(buf));
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBlockPos(localPos);
        settings.write(buf);
    }

    @Override
    public Type<ContraptionDoorSettingsPacket> type() {
        return TYPE;
    }

    public void apply(NetworkManager.PacketContext context) {
        if (context.getEnvironment() != Env.CLIENT)
            return;
        context.queue(() -> ClientWrapper.handleContraptionDoorSettings(entityId, localPos, settings));
    }
}
