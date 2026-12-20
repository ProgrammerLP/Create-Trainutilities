package net.adeptstack.behaviour.slidingDoor;

import com.simibubi.create.api.behaviour.movement.MovementBehaviour;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.contraptions.elevator.ElevatorColumn;
import com.simibubi.create.content.contraptions.elevator.ElevatorContraption;
import com.simibubi.create.content.decoration.slidingDoor.DoorControl;
import com.simibubi.create.content.decoration.slidingDoor.DoorControlBehaviour;
import com.simibubi.create.content.trains.entity.Carriage;
import com.simibubi.create.content.trains.entity.CarriageContraptionEntity;
import com.simibubi.create.content.trains.station.GlobalStation;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.adeptstack.utils.DeferredContraptionUpdates;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.client.doorSound.DoorSoundPlayer;
import net.adeptstack.compat.SteamNRailsCompat;
import net.adeptstack.network.ModNetwork;
import net.adeptstack.network.packets.DoorWarningPacket;
import net.adeptstack.utils.DoorSettings;
import net.adeptstack.utils.TrainDoorHelper;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;
import org.apache.commons.lang3.tuple.MutablePair;
import org.jetbrains.annotations.Nullable;

import java.lang.ref.WeakReference;
import java.util.List;

public class TrainSlidingDoorMovementBehaviour implements MovementBehaviour {

    /** Ticks a door may stay open where it should not be, e.g. opened by hand, before it closes on its own. */
    public static final int AUTO_CLOSE_TICKS = 180;
    private static final String OPEN = "Open";
    private static final String OPEN_TICKS = "OpenTicks";
    /** Remaining ticks of the warning before the door closes. */
    private static final String WARNING_TICKS = "WarningTicks";
    /** Set once the warning is over, the door may close then. */
    private static final String WARNED = "Warned";
    /** Remaining ticks of the warning of a door closed by hand or on its own, it closes once they are over. */
    private static final String HAND_WARNING_TICKS = "HandWarningTicks";
    /** Players this close to a door hear its warning, squared. Sounds at full volume carry 16 blocks. */
    private static final double WARNING_RANGE_SQR = 32 * 32;

    String type;

    public TrainSlidingDoorMovementBehaviour(String type) {
        this.type = type;
    }

    @Override
    public void tick(MovementContext context) {
        StructureTemplate.StructureBlockInfo info = context.contraption.getBlocks()
                .get(context.localPos);
        if (info == null)
            return;
        BlockState state = info.state();
        boolean open = TrainSlidingDoorBlockEntity.isOpen(state);

        if (!context.world.isClientSide()) {
            // the lower half operates both halves of the door, see toggleDoor
            if (state.getValue(DoorBlock.HALF) == DoubleBlockHalf.UPPER)
                return;
            boolean shouldOpen = shouldOpen(context);
            if (!tickHandWarning(context, open) && !tickWarning(context, state, open)) {
                tickOpen(context, open, shouldOpen);
                tickAutoClose(context, open, shouldOpen);
            }
            // after this tick's changes: a door that just started closing has to count as closing right away,
            // otherwise the train sees "closed and not closing" for one tick and leaves without waiting
            TrainDoorHelper.trackClosingAnimation(context, isOpenNow(context));
            return;
        }

        // only the lower half has a block entity, it animates and renders both halves
        if (!(context.contraption.getBlockEntityClientSide(context.localPos) instanceof TrainSlidingDoorBlockEntity sdbe))
            return;

        DoorSettings settings = sdbe.getSettings();
        boolean wasSettled = sdbe.animation.settled();
        sdbe.animation.chase(open ? 1 : 0, settings.animationSpeed(open), LerpedFloat.Chaser.LINEAR);
        sdbe.animation.tickChaser();

        if (wasSettled && !sdbe.animation.settled()) {
            // the warning ends as soon as the door starts closing
            if (!open)
                DoorSoundPlayer.stopWarning(sdbe);
            if (shouldPlaySound(context, state))
                DoorSoundPlayer.playDoorSound(context.world, context.position, settings,
                        TrainSlidingDoorBlock.getDefaultSettings(state), open);
        }
    }

    /**
     * Train doors beep before they close: when the train wants to depart, a door whose closing sound comes with a
     * warning stays open while the warning plays, and closes afterwards. The train waits for that as well, because
     * the door is still open. The same for elevators that were called to another floor.
     *
     * @return whether the door has to stay open this tick
     */
    private boolean tickWarning(MovementContext context, BlockState state, boolean open) {
        CompoundTag data = context.data;
        boolean departing = open && TrainDoorHelper.isDoorCloseRequested(context);
        if (!departing) {
            if (data.contains(WARNING_TICKS)) {
                // called off, e.g. the driver let go of the controls again
                data.remove(WARNING_TICKS);
                sendWarning(context, state, false);
            }
            data.remove(WARNED);
            return false;
        }
        if (data.getBoolean(WARNED))
            return false;

        int ticks;
        if (data.contains(WARNING_TICKS)) {
            ticks = data.getInt(WARNING_TICKS);
        } else {
            DoorSettings settings = DoorSettings.readOrDefault(context.blockEntityData, TrainSlidingDoorBlock.getDefaultSettings(state));
            ticks = settings.warningTicks();
            if (ticks > 0)
                sendWarning(context, state, true);
        }

        if (ticks <= 0) {
            data.remove(WARNING_TICKS);
            data.putBoolean(WARNED, true);
            return false;
        }
        data.putInt(WARNING_TICKS, ticks - 1);
        return true;
    }

    /**
     * A train door is closed by hand, or on its own after a while: like a placed door it warns first, if its closing sound comes with a
     * warning, and closes once the warning is over. Clicking again during the warning closes it right away. The
     * other door of a double door warns and closes along. Server only.
     *
     * @return true if the door stays open for its warning, false if it may close right away
     */
    public static boolean holdForHandWarning(Contraption contraption, BlockPos pos) {
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(pos);
        if (info == null || !(info.state().getBlock() instanceof TrainSlidingDoorBlock))
            return false;
        BlockPos lowerPos = info.state().getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos : pos.below();
        StructureTemplate.StructureBlockInfo lowerInfo = contraption.getBlocks()
                .get(lowerPos);
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(lowerPos);
        if (lowerInfo == null || actor == null || !TrainSlidingDoorBlockEntity.isOpen(lowerInfo.state()))
            return false;
        MovementContext context = actor.right;
        BlockState state = lowerInfo.state();
        MovementContext partner = getDoubleDoorPartner(contraption, lowerPos, state);

        if (context.data.contains(HAND_WARNING_TICKS)) {
            // clicked again during the warning
            stopHandWarning(context, state);
            if (partner != null)
                stopHandWarning(partner, partner.contraption.getBlocks().get(partner.localPos).state());
            return false;
        }
        // already warning because the train departs, clicking closes it right away as before
        if (context.data.contains(WARNING_TICKS))
            return false;

        int ticks = DoorSettings.readOrDefault(context.blockEntityData, TrainSlidingDoorBlock.getDefaultSettings(state))
                .warningTicks();
        if (ticks <= 0)
            return false;
        startHandWarning(context, state, ticks);
        if (partner != null) {
            StructureTemplate.StructureBlockInfo partnerInfo = contraption.getBlocks()
                    .get(partner.localPos);
            if (partnerInfo != null && TrainSlidingDoorBlockEntity.isOpen(partnerInfo.state()))
                startHandWarning(partner, partnerInfo.state(), ticks);
        }
        return true;
    }

    private static void startHandWarning(MovementContext context, BlockState state, int ticks) {
        context.data.putInt(HAND_WARNING_TICKS, ticks);
        sendWarning(context, state, true);
    }

    private static void stopHandWarning(MovementContext context, BlockState state) {
        if (!context.data.contains(HAND_WARNING_TICKS))
            return;
        context.data.remove(HAND_WARNING_TICKS);
        sendWarning(context, state, false);
    }

    /** @return the movement context of the other door of a double door, or null if the door is a single one */
    @Nullable
    private static MovementContext getDoubleDoorPartner(Contraption contraption, BlockPos lowerPos, BlockState state) {
        DoorHingeSide hinge = state.getValue(TrainSlidingDoorBlock.HINGE);
        Direction facing = state.getValue(TrainSlidingDoorBlock.FACING);
        BlockPos doublePos = lowerPos.relative(hinge == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
        StructureTemplate.StructureBlockInfo doubleInfo = contraption.getBlocks()
                .get(doublePos);
        // not Create's isDoubleDoor, that one wants the doors in opposite open states
        BlockState other = doubleInfo == null ? null : doubleInfo.state();
        if (other == null || !(other.getBlock() instanceof TrainSlidingDoorBlock) || other.getValue(TrainSlidingDoorBlock.HINGE) == hinge
                || other.getValue(TrainSlidingDoorBlock.FACING) != facing || other.getValue(DoorBlock.HALF) != state.getValue(DoorBlock.HALF))
            return null;
        MutablePair<StructureTemplate.StructureBlockInfo, MovementContext> actor = contraption.getActorAt(doublePos);
        return actor == null ? null : actor.right;
    }

    /**
     * Counts down the warning of a door a player closed by hand, see {@link #holdForHandWarning}, and closes the
     * door once it is over.
     *
     * @return whether the door has to stay open this tick, or was just closed
     */
    private boolean tickHandWarning(MovementContext context, boolean open) {
        CompoundTag data = context.data;
        if (!data.contains(HAND_WARNING_TICKS))
            return false;
        if (!open) {
            // closed some other way in the meantime
            data.remove(HAND_WARNING_TICKS);
            return false;
        }
        int ticks = data.getInt(HAND_WARNING_TICKS);
        if (ticks > 0) {
            data.putInt(HAND_WARNING_TICKS, ticks - 1);
            return true;
        }
        data.remove(HAND_WARNING_TICKS);
        StructureTemplate.StructureBlockInfo info = context.contraption.getBlocks()
                .get(context.localPos);
        if (info != null && info.state().hasProperty(DoorBlock.OPEN))
            closeDoor(context.localPos, context.contraption, info);
        return true;
    }

    /** Tells nearby players to start or stop the warning sound. Only one door of a double door plays it. */
    private static void sendWarning(MovementContext context, BlockState state, boolean start) {
        if (!(context.world instanceof ServerLevel level) || context.position == null || !shouldPlaySound(context, state))
            return;
        List<ServerPlayer> players = level.getPlayers(player -> player.distanceToSqr(context.position) < WARNING_RANGE_SQR);
        if (!players.isEmpty())
            ModNetwork.sendToPlayers(players, new DoorWarningPacket(context.contraption.entity.getId(), context.localPos, start));
    }

    private static boolean isOpenNow(MovementContext context) {
        StructureTemplate.StructureBlockInfo info = context.contraption.getBlocks()
                .get(context.localPos);
        return info != null && TrainSlidingDoorBlockEntity.isOpen(info.state());
    }

    /** Only one door of a double door plays the sound. */
    private static boolean shouldPlaySound(MovementContext context, BlockState state) {
        DoorHingeSide hinge = state.getValue(TrainSlidingDoorBlock.HINGE);
        return hinge == DoorHingeSide.RIGHT
                || !TrainSlidingDoorBlock.isDoubleDoor(hinge, context.localPos, state.getValue(TrainSlidingDoorBlock.FACING), context);
    }

    protected void tickOpen(MovementContext context, boolean currentlyOpen, boolean shouldOpen) {
        // a door left open by hand does not show up in shouldUpdate, but the train is waiting for it
        boolean forceClose = currentlyOpen && !shouldOpen && TrainDoorHelper.isDoorCloseRequested(context);
        if (!shouldUpdate(context, shouldOpen) && !forceClose)
            return;
        if (currentlyOpen == shouldOpen)
            return;

        StructureTemplate.StructureBlockInfo info = context.contraption.getBlocks()
                .get(context.localPos);
        if (info == null || !info.state().hasProperty(DoorBlock.OPEN))
            return;

        toggleDoor(context.localPos, context.contraption, info);
        mirrorPlatformDoor(context, shouldOpen);
    }

    /**
     * Platform screen doors: a door placed in the world right in front of this door opens and closes with it, like
     * Create does for its own sliding doors. Only doors facing along the same axis, so doors beside the track
     * that just happen to be there are left alone.
     */
    private void mirrorPlatformDoor(MovementContext context, boolean open) {
        if (context.position == null)
            return;
        Direction facing = getDoorFacing(context);
        BlockPos pos = BlockPos.containing(context.position).relative(facing);
        BlockState state = context.world.getBlockState(pos);
        if (!(state.getBlock() instanceof DoorBlock door) || !state.hasProperty(DoorBlock.OPEN)
                || !state.hasProperty(DoorBlock.FACING) || state.getValue(DoorBlock.FACING).getAxis() != facing.getAxis())
            return;
        door.setOpen(null, context.world, state, pos, open);
        // train doors in the world play their own sounds
        if (open && !(door instanceof TrainSlidingDoorBlock))
            context.world.playSound(null, BlockPos.containing(context.position), SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, .125f, 1);
    }

    /**
     * Closes a door that has been open for a while although it should not be, e.g. because a player opened it
     * by hand. Doors in Steam 'n' Rails' manual mode are left as the player left them, and so are doors with
     * automatic closing turned off in their settings.
     */
    private void tickAutoClose(MovementContext context, boolean open, boolean shouldOpen) {
        CompoundTag data = context.data;
        if (!open || shouldOpen) {
            if (data.contains(OPEN_TICKS))
                data.remove(OPEN_TICKS);
            return;
        }

        int ticksOpen = data.getInt(OPEN_TICKS) + 1;
        if (ticksOpen <= AUTO_CLOSE_TICKS) {
            data.putInt(OPEN_TICKS, ticksOpen);
            return;
        }

        data.remove(OPEN_TICKS);
        if (!SteamNRailsCompat.canOpenAutomatically(context.blockEntityData))
            return;
        StructureTemplate.StructureBlockInfo info = context.contraption.getBlocks()
                .get(context.localPos);
        if (info == null || !info.state().hasProperty(DoorBlock.OPEN))
            return;
        // turned off for this door: it stays open until someone closes it or the train departs
        if (!DoorSettings.readOrDefault(context.blockEntityData, TrainSlidingDoorBlock.getDefaultSettings(info.state())).autoClose())
            return;
        data.putBoolean(OPEN, false);
        // warns first, like a door closed by hand
        if (!holdForHandWarning(context.contraption, context.localPos))
            closeDoor(context.localPos, context.contraption, info);
    }

    private static void closeDoor(BlockPos pos, Contraption contraption, StructureTemplate.StructureBlockInfo info) {
        BlockState newState = info.state().setValue(DoorBlock.OPEN, false);
        contraption.entity.setBlock(pos, new StructureTemplate.StructureBlockInfo(info.pos(), newState, info.nbt()));

        BlockPos otherPos = newState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        StructureTemplate.StructureBlockInfo otherInfo = contraption.getBlocks()
                .get(otherPos);
        if (otherInfo != null && otherInfo.state().hasProperty(DoorBlock.OPEN)) {
            BlockState otherState = otherInfo.state().setValue(DoorBlock.OPEN, false);
            contraption.entity.setBlock(otherPos, new StructureTemplate.StructureBlockInfo(otherInfo.pos(), otherState, otherInfo.nbt()));
        }
        DeferredContraptionUpdates.requestColliderUpdate(contraption);
    }

    private void toggleDoor(BlockPos pos, Contraption contraption, StructureTemplate.StructureBlockInfo info) {
        BlockState newState = info.state().cycle(DoorBlock.OPEN);
        contraption.entity.setBlock(pos, new StructureTemplate.StructureBlockInfo(info.pos(), newState, info.nbt()));

        BlockPos otherPos = newState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        info = contraption.getBlocks()
                .get(otherPos);
        if (info != null && info.state().hasProperty(DoorBlock.OPEN)) {
            newState = info.state().cycle(DoorBlock.OPEN);
            contraption.entity.setBlock(otherPos, new StructureTemplate.StructureBlockInfo(info.pos(), newState, info.nbt()));
            DeferredContraptionUpdates.requestColliderUpdate(contraption);
        }
    }

    /**
     * @return whether the door should be moved this tick, i.e. whether {@code shouldOpen} changed since the
     *         last tick. Only writes to the context data when something changed.
     */
    protected boolean shouldUpdate(MovementContext context, boolean shouldOpen) {
        if (context.firstMovement && shouldOpen)
            return false;
        CompoundTag data = context.data;
        if (data.contains(OPEN) && data.getBoolean(OPEN) == shouldOpen)
            return false;
        data.putBoolean(OPEN, shouldOpen);
        // Steam 'n' Rails: doors in manual mode are never operated by station door controls.
        // Only checked on changes, it does not change while the door is part of a contraption.
        return SteamNRailsCompat.canOpenAutomatically(context.blockEntityData);
    }

    protected boolean shouldOpen(MovementContext context) {
        if (context.disabled)
            return false;
        // the train wants to depart, close up before it starts moving
        if (TrainDoorHelper.isDoorCloseRequested(context))
            return false;
        Contraption contraption = context.contraption;
        // Elevators: only once they have arrived. Standing still is not enough, an elevator that reverses mid-way
        // stands still for a tick, and the doors would open and close again right away (Create's own sliding
        // doors do that too).
        boolean canOpen = contraption instanceof ElevatorContraption ec ? ec.arrived
                : context.motion.length() < 1 / 128f && !contraption.entity.isStalled();

        if (!canOpen) {
            context.temporaryData = null;
            return false;
        }

        if (context.temporaryData instanceof StopCache cache) {
            DoorControlBehaviour controls = cache.controls();
            if (controls != null)
                return shouldOpenAt(controls, cache, context);
        }

        context.temporaryData = null;
        DoorControlBehaviour doorControls = null;

        if (contraption instanceof ElevatorContraption ec)
            doorControls = getElevatorDoorControl(ec, context);
        if (context.contraption.entity instanceof CarriageContraptionEntity cce)
            doorControls = getTrainStationDoorControl(cce, context);

        if (doorControls == null)
            return false;

        StopCache cache = new StopCache(doorControls);
        context.temporaryData = cache;
        return shouldOpenAt(doorControls, cache, context);
    }

    protected boolean shouldOpenAt(DoorControlBehaviour controller, StopCache cache, MovementContext context) {
        if (controller.mode == DoorControl.ALL)
            return true;
        if (controller.mode == DoorControl.NONE)
            return false;
        // the contraption cannot turn while it stands still, so the side a door faces stays the same
        if (cache.facing == null)
            cache.facing = getDoorFacing(context);
        return controller.mode.matches(cache.facing);
    }

    protected DoorControlBehaviour getElevatorDoorControl(ElevatorContraption ec, MovementContext context) {
        Integer currentTargetY = ec.getCurrentTargetY(context.world);
        if (currentTargetY == null)
            return null;
        ElevatorColumn.ColumnCoords columnCoords = ec.getGlobalColumn();
        if (columnCoords == null)
            return null;
        ElevatorColumn elevatorColumn = ElevatorColumn.get(context.world, columnCoords);
        if (elevatorColumn == null)
            return null;
        return BlockEntityBehaviour.get(context.world, elevatorColumn.contactAt(currentTargetY),
                DoorControlBehaviour.TYPE);
    }

    protected DoorControlBehaviour getTrainStationDoorControl(CarriageContraptionEntity cce, MovementContext context) {
        Carriage carriage = cce.getCarriage();
        if (carriage == null || carriage.train == null)
            return null;
        GlobalStation currentStation = carriage.train.getCurrentStation();
        if (currentStation == null)
            return null;

        BlockPos stationPos = currentStation.getBlockEntityPos();
        ResourceKey<Level> stationDim = currentStation.getBlockEntityDimension();
        MinecraftServer server = context.world.getServer();
        if (server == null)
            return null;
        ServerLevel stationLevel = server.getLevel(stationDim);
        if (stationLevel == null || !stationLevel.isLoaded(stationPos))
            return null;
        return BlockEntityBehaviour.get(stationLevel, stationPos, DoorControlBehaviour.TYPE);
    }

    protected Direction getDoorFacing(MovementContext context) {
        Direction stateFacing = context.state.getValue(DoorBlock.FACING);
        Direction originalFacing = Direction.get(Direction.AxisDirection.POSITIVE, stateFacing.getAxis());
        Vec3 centerOfContraption = context.contraption.bounds.getCenter();
        Vec3 diff = Vec3.atCenterOf(context.localPos)
                .add(Vec3.atLowerCornerOf(stateFacing.getNormal())
                        .scale(-.45f))
                .subtract(centerOfContraption);
        if (originalFacing.getAxis()
                .choose(diff.x, diff.y, diff.z) < 0)
            originalFacing = originalFacing.getOpposite();

        Vec3 directionVec = Vec3.atLowerCornerOf(originalFacing.getNormal());
        directionVec = context.rotation.apply(directionVec);
        return Direction.getNearest(directionVec.x, directionVec.y, directionVec.z);
    }

    @Override
    public boolean mustTickWhileDisabled() {
        return true;
    }

    /**
     * Remembered while the contraption stands at a stop: the door controls of the station or elevator floor,
     * and the side this door faces, which is only worked out once per stop.
     */
    protected static final class StopCache {
        private final WeakReference<DoorControlBehaviour> controls;
        @Nullable
        private Direction facing;

        private StopCache(DoorControlBehaviour controls) {
            this.controls = new WeakReference<>(controls);
        }

        /** @return the door controls, or null once their block entity is gone */
        @Nullable
        private DoorControlBehaviour controls() {
            DoorControlBehaviour behaviour = controls.get();
            if (behaviour == null || behaviour.blockEntity == null || behaviour.blockEntity.isRemoved())
                return null;
            return behaviour;
        }
    }
}
