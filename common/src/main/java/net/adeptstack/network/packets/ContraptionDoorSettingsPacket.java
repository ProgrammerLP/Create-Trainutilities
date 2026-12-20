package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import dev.architectury.utils.Env;
import net.adeptstack.client.ClientWrapper;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;

import java.util.function.Supplier;

/**
 * Tells clients the new settings of a door on a contraption, after a player changed them.
 */
public class ContraptionDoorSettingsPacket {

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

    public ContraptionDoorSettingsPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBlockPos(), DoorSettings.read(buf));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBlockPos(localPos);
        settings.write(buf);
    }

    public void apply(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        if (context.getEnvironment() != Env.CLIENT)
            return;
        context.queue(() -> ClientWrapper.handleContraptionDoorSettings(entityId, localPos, settings));
    }
}
