package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.adeptstack.utils.ContraptionDoorSettings;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * Sent by the door settings screen for a door on a train, elevator or other contraption, see
 * {@link ConfigureDoorPacket} for placed doors. Applies to the other door of a double door as well.
 */
public class ConfigureContraptionDoorPacket {

    /** Players have to be at most this far away from the door, squared. */
    private static final double MAX_DISTANCE_SQR = 8 * 8;

    private final int entityId;
    private final BlockPos localPos;
    private final DoorSettings settings;

    /**
     * @param entityId id of the contraption entity the door is part of
     * @param localPos position of the door's lower half within the contraption
     */
    public ConfigureContraptionDoorPacket(int entityId, BlockPos localPos, DoorSettings settings) {
        this.entityId = entityId;
        this.localPos = localPos;
        this.settings = settings;
    }

    public ConfigureContraptionDoorPacket(FriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBlockPos(), DoorSettings.read(buf));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBlockPos(localPos);
        settings.write(buf);
    }

    public void apply(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            Player player = context.getPlayer();
            // mayBuild is false in adventure and spectator mode
            if (player == null || !player.mayBuild()
                    || !(player.level().getEntity(entityId) instanceof AbstractContraptionEntity entity) || entity.getContraption() == null)
                return;
            // the train may have left without the player while the screen was open
            if (player.distanceToSqr(entity.toGlobalVector(Vec3.atCenterOf(localPos), 1)) > MAX_DISTANCE_SQR)
                return;
            ContraptionDoorSettings.configure(entity, localPos, settings);
        });
    }
}
