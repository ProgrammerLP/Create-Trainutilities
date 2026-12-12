package net.adeptstack.utils;

import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.entity.Train;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jetbrains.annotations.Nullable;

public class TrainDoorHelper {

    /** Remaining ticks of the closing animation, stored per door in its MovementContext. */
    public static final String CLOSING_TICKS = "TrainUtilitiesClosingTicks";
    /** Last known open state of a door, used to detect the moment it starts closing. */
    public static final String WAS_OPEN = "TrainUtilitiesWasOpen";

    /** Extra ticks added to the animation duration to cover block state sync to the clients. */
    public static final int SYNC_BUFFER_TICKS = 3;
    /**
     * Failsafe: never block a departure for longer than this, e.g. if a door is stuck open. Leaves room for the
     * longest warning plus the longest closing animation.
     */
    public static final int MAX_HOLD_TICKS = 2 * DoorSettings.MAX_DURATION + 60;
    /** Ticks a close request stays active after the last departure attempt. */
    public static final int REQUEST_LINGER_TICKS = 10;
    /** Below this the train counts as standing still (same threshold Create uses for its doors). */
    public static final double MOVING_THRESHOLD = 1 / 128f;

    /**
     * @return how many ticks the closing animation of the given door takes, including the sync buffer.
     *         Only works for the lower half, which is the one holding the block entity data.
     */
    public static int getCloseDuration(MovementContext context) {
        DoorSettings defaults = TrainSlidingDoorBlock.getDefaultSettings(context.state);
        return DoorSettings.readOrDefault(context.blockEntityData, defaults).closeDuration() + SYNC_BUFFER_TICKS;
    }

    /**
     * @return whether any carriage of the train still has a sliding door that is open or in the
     *         middle of its closing animation. Always false on the client, departures are held
     *         server side only.
     */
    public static boolean hasUnclosedDoors(Train train) {
        if (train.carriages == null)
            return false;

        for (Carriage carriage : train.carriages) {
            if (carriage == null)
                continue;
            CarriageContraptionEntity entity = carriage.anyAvailableEntity();
            if (entity == null)
                continue;
            if (entity.level().isClientSide())
                return false;
            if (hasUnclosedDoors(entity.getContraption()))
                return true;
        }

        return false;
    }

    /**
     * @return whether the contraption has a sliding door that is open or in the middle of its closing
     *         animation. Always false on the client.
     */
    public static boolean hasUnclosedDoors(@Nullable Contraption contraption) {
        if (contraption == null || contraption.entity == null || contraption.entity.level().isClientSide())
            return false;

        for (MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor : contraption.getActors()) {
            MovementContext context = actor.right;
            if (context == null || context.localPos == null)
                continue;

            StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                    .get(context.localPos);
            if (info == null || !(info.state().getBlock() instanceof TrainSlidingDoorBlock))
                continue;
            // the lower half operates and tracks both halves
            if (info.state().getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER)
                continue;

            if (TrainSlidingDoorBlockEntity.isOpen(info.state()))
                return true;
            if (context.data.getInt(CLOSING_TICKS) > 0)
                return true;
        }

        return false;
    }

    /**
     * @return whether the train or elevator this door belongs to wants to depart and therefore needs the door shut
     */
    public static boolean isDoorCloseRequested(MovementContext context) {
        if (context.contraption instanceof ElevatorDoorHold elevator)
            return elevator.trainutilities$isDoorCloseRequested(context.world.getGameTime());
        if (!(context.contraption.entity instanceof CarriageContraptionEntity cce))
            return false;
        Carriage carriage = cce.getCarriage();
        if (carriage == null || carriage.train == null)
            return false;
        return carriage.train instanceof TrainDoorHold hold && hold.trainutilities$isDoorCloseRequested();
    }

    /**
     * Keeps track of the remaining closing animation of a door, so the server knows when it is
     * safe to move the train. Has to run after the door state was updated in the same tick, with the current
     * state, so a door that starts closing counts as closing in that very tick. Only for the lower half.
     */
    public static void trackClosingAnimation(MovementContext context, boolean open) {
        boolean wasOpen = context.data.getBoolean(WAS_OPEN);
        if (wasOpen != open) {
            context.data.putBoolean(WAS_OPEN, open);
            context.data.putInt(CLOSING_TICKS, open ? 0 : getCloseDuration(context));
        }

        int closing = context.data.getInt(CLOSING_TICKS);
        if (closing > 0)
            context.data.putInt(CLOSING_TICKS, closing - 1);
    }
}
