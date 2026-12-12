package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import net.adeptstack.client.ClientWrapper;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

/**
 * Sent to players near a train door that starts or stops beeping before it closes. Only the server knows when a
 * train wants to depart, the clients play the warning sound that belongs to the door's closing sound.
 */
public class DoorWarningPacket {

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

    public DoorWarningPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBlockPos(), buf.readBoolean());
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBlockPos(localPos);
        buf.writeBoolean(start);
    }

    public void apply(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        if (context.getEnvironment() != Env.CLIENT)
            return;
        context.queue(() -> ClientWrapper.handleDoorWarning(entityId, localPos, start));
    }
}
