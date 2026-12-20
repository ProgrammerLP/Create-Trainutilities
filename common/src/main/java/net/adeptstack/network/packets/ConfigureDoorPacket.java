package net.adeptstack.network.packets;

import dev.architectury.networking.NetworkManager;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.Vec3;

import java.util.function.Supplier;

/**
 * Sent by the door settings screen, applies new settings to a door and to the other door of a double door.
 */
public class ConfigureDoorPacket {

    /** Players have to be at most this far away from the door, squared. */
    private static final double MAX_DISTANCE_SQR = 8 * 8;

    private final BlockPos pos;
    private final DoorSettings settings;

    public ConfigureDoorPacket(BlockPos pos, DoorSettings settings) {
        this.pos = pos;
        this.settings = settings;
    }

    public ConfigureDoorPacket(FriendlyByteBuf buf) {
        // DoorSettings clamps the durations
        this(buf.readBlockPos(), new DoorSettings(buf.readResourceLocation(), buf.readResourceLocation(),
                buf.readVarInt(), buf.readVarInt(), buf.readBoolean(), buf.readVarInt(), buf.readBoolean()));
    }

    public void encode(FriendlyByteBuf buf) {
        buf.writeBlockPos(pos);
        buf.writeResourceLocation(settings.openSound());
        buf.writeResourceLocation(settings.closeSound());
        buf.writeVarInt(settings.openDuration());
        buf.writeVarInt(settings.closeDuration());
        buf.writeBoolean(settings.warning());
        buf.writeVarInt(settings.warningDuration());
        buf.writeBoolean(settings.autoClose());
    }

    public void apply(Supplier<NetworkManager.PacketContext> contextSupplier) {
        NetworkManager.PacketContext context = contextSupplier.get();
        context.queue(() -> {
            Player player = context.getPlayer();
            // mayBuild is false in adventure and spectator mode
            if (player == null || !player.mayBuild())
                return;
            Level level = player.level();
            if (!level.isLoaded(pos) || player.distanceToSqr(Vec3.atCenterOf(pos)) > MAX_DISTANCE_SQR)
                return;

            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof TrainSlidingDoorBlock))
                return;
            BlockPos lowerPos = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            BlockState lowerState = level.getBlockState(lowerPos);
            if (!(lowerState.getBlock() instanceof TrainSlidingDoorBlock))
                return;

            applyTo(level, lowerPos);
            // both doors of a double door share their settings
            if (TrainSlidingDoorBlock.isDoubleDoor(level, lowerPos, lowerState))
                applyTo(level, TrainSlidingDoorBlock.getDoubleDoorPartner(lowerPos, lowerState));
        });
    }

    private void applyTo(Level level, BlockPos lowerPos) {
        if (level.getBlockEntity(lowerPos) instanceof TrainSlidingDoorBlockEntity door)
            door.setSettings(settings);
    }
}
