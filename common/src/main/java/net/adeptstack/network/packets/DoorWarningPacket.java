package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import net.adeptstack.Main;
import net.adeptstack.client.ClientWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/**
 * Sent to players near a train door that starts or stops beeping before it closes. Only the server knows when a
 * train wants to depart, the clients play the warning sound that belongs to the door's closing sound.
 */
public class DoorWarningPacket implements CustomPacketPayload {

    public static final Type<DoorWarningPacket> TYPE = new Type<>(Main.asResource("door_warning"));
    public static final StreamCodec<RegistryFriendlyByteBuf, DoorWarningPacket> CODEC =
            StreamCodec.ofMember(DoorWarningPacket::encode, DoorWarningPacket::new);

    private final int entityId;
    private final BlockPos localPos;
    private final boolean start;

    /**
     * @param entityId id of the contraption entity the door is part of
     * @param localPos position of the door's lower half within the contraption
     * @param start    true when the warning starts, false when it was called off before the door closed
     */
    public DoorWarningPacket(int entityId, BlockPos localPos, boolean start) {
        this.entityId = entityId;
        this.localPos = localPos;
        this.start = start;
    }

    public DoorWarningPacket(RegistryFriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBlockPos(), buf.readBoolean());
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBlockPos(localPos);
        buf.writeBoolean(start);
    }

    @Override
    public Type<DoorWarningPacket> type() {
        return TYPE;
    }

    public void apply(NetworkManager.PacketContext context) {
        if (context.getEnvironment() != Env.CLIENT)
            return;
        context.queue(() -> ClientWrapper.handleDoorWarning(entityId, localPos, start));
    }
}
