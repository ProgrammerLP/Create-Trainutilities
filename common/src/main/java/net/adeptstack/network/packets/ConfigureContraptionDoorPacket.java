package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import net.adeptstack.Main;
import net.adeptstack.utils.ContraptionDoorSettings;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;

/**
 * Sent by the door settings screen for a door on a train, elevator or other contraption, see
 * {@link ConfigureDoorPacket} for placed doors. Applies to the other door of a double door as well.
 */
public class ConfigureContraptionDoorPacket implements CustomPacketPayload {

    public static final Type<ConfigureContraptionDoorPacket> TYPE = new Type<>(Main.asResource("configure_contraption_door"));
    public static final StreamCodec<RegistryFriendlyByteBuf, ConfigureContraptionDoorPacket> CODEC =
            StreamCodec.ofMember(ConfigureContraptionDoorPacket::encode, ConfigureContraptionDoorPacket::new);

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

    public ConfigureContraptionDoorPacket(RegistryFriendlyByteBuf buf) {
        this(buf.readVarInt(), buf.readBlockPos(), DoorSettings.read(buf));
    }

    public void encode(RegistryFriendlyByteBuf buf) {
        buf.writeVarInt(entityId);
        buf.writeBlockPos(localPos);
        settings.write(buf);
    }

    @Override
    public Type<ConfigureContraptionDoorPacket> type() {
        return TYPE;
    }

    public void apply(NetworkManager.PacketContext context) {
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
