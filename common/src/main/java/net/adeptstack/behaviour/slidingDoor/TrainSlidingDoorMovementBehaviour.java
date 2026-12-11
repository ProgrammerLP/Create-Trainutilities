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
import net.adeptstack.TrainUtilitiesPlatformSpecific;
import net.adeptstack.compat.SteamNRailsCompat;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.utils.TrainDoorHelper;
import net.adeptstack.utils.TrainSlidingDoorProperties;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.registry.TrainUtilitiesBuilderTransformers;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.Vec3;

import java.lang.ref.WeakReference;
import java.util.Map;

public class TrainSlidingDoorMovementBehaviour implements MovementBehaviour {

    String type;

    public TrainSlidingDoorMovementBehaviour(String type) {
        this.type = type;
    }

    @Override
    public void tick(MovementContext context) {
        StructureTemplate.StructureBlockInfo structureBlockInfo = context.contraption.getBlocks()
                .get(context.localPos);
        if (structureBlockInfo == null)
            return;
        boolean open = TrainSlidingDoorBlockEntity.isOpen(structureBlockInfo.state());
        if (!context.world.isClientSide()) {
            TrainDoorHelper.trackClosingAnimation(context, structureBlockInfo.state(), open);
            tickOpen(context, open);
            if (!context.world.isClientSide()) {
                if (open && !shouldOpen(context)) {
                    int ticksOpen = context.data.getInt("OpenTicks");
                    ticksOpen++;
                    context.data.putInt("OpenTicks", ticksOpen);
                    if (ticksOpen > 180) {
                        tickClose(context, true);
                        context.data.putInt("OpenTicks", 0);
                    }
                }
                else {
                    context.data.putInt("OpenTicks", 0);
                }
            }
        }

        // everything below is animation and sound, so bail out before doing any of that work on a server
        if (!(TrainUtilitiesPlatformSpecific.getClientContraptionBlockEntity(context.contraption, context.localPos) instanceof TrainSlidingDoorBlockEntity sdbe))
            return;

        int sound = TrainSlidingDoorBlockEntity.getDoorSoundValue(structureBlockInfo.state());
        TrainSlidingDoorProperties tsdp = TrainUtilitiesBuilderTransformers.GetSlidingDoorProperties(sound);

        boolean wasSettled = sdbe.animation.settled();
        sdbe.animation.chase(open ? 1 : 0, tsdp.GetSpeed(), LerpedFloat.Chaser.LINEAR);
        sdbe.animation.tickChaser();

        if (TrainSlidingDoorBlock.isDoubleDoor(structureBlockInfo.state().getValue(TrainSlidingDoorBlock.HINGE), context.localPos, context.state.getValue(TrainSlidingDoorBlock.FACING), context)) {
            if (structureBlockInfo.state().getValue(TrainSlidingDoorBlock.HINGE) == DoorHingeSide.RIGHT) {
                playSounds(context, open, sound, sdbe, wasSettled, tsdp);
            }
        } else {
            playSounds(context, open, sound, sdbe, wasSettled, tsdp);
        }
    }

    private void playSounds(MovementContext context, boolean open, int sound, TrainSlidingDoorBlockEntity sdbe, boolean wasSettled, TrainSlidingDoorProperties tsdp) {
        if (wasSettled && !sdbe.animation.settled() && !open && sound != 1) {
            context.world.playLocalSound(context.position.x, context.position.y, context.position.z,
                    tsdp.GetClose(), SoundSource.BLOCKS, 1f, 1, false);
        }

        if (wasSettled && !sdbe.animation.settled() && open && sound != 1) {
            context.world.playLocalSound(context.position.x, context.position.y, context.position.z,
                    tsdp.GetOpen(), SoundSource.BLOCKS, 1f, 1, false);
        }
    }

    protected void tickOpen(MovementContext context, boolean currentlyOpen) {
        boolean shouldOpen = shouldOpen(context);
        // a door left open by hand does not show up in shouldUpdate, but the train is waiting for it
        boolean forceClose = currentlyOpen && !shouldOpen && TrainDoorHelper.isDoorCloseRequested(context);
        if (!shouldUpdate(context, shouldOpen) && !forceClose)
            return;
        if (currentlyOpen == shouldOpen)
            return;

        BlockPos pos = context.localPos;
        Contraption contraption = context.contraption;

        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(pos);
        if (info == null || !info.state().hasProperty(DoorBlock.OPEN))
            return;

        toggleDoor(pos, contraption, info);
    }

    protected void tickClose(MovementContext context, boolean currentlyClose) {
        boolean shouldClose = !shouldOpen(context);
        if (!shouldUpdate(context, shouldClose)) {
            return;
        }
        if (currentlyClose == shouldClose) {
            return;
        }

        BlockPos pos = context.localPos;
        Contraption contraption = context.contraption;

        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(pos);
        if (info == null || !info.state().hasProperty(DoorBlock.OPEN))
            return;

        closeDoor(pos, contraption, info);
    }

    private void closeDoor(BlockPos pos, Contraption contraption, StructureTemplate.StructureBlockInfo info) {
        BlockState newState = info.state().setValue(DoorBlock.OPEN, false);
        contraption.entity.setBlock(pos, new StructureTemplate.StructureBlockInfo(info.pos(), newState, info.nbt()));

        BlockPos otherPos = newState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        info = contraption.getBlocks()
                .get(otherPos);
        if (info != null && info.state().hasProperty(DoorBlock.OPEN)) {
            newState = info.state().setValue(DoorBlock.OPEN, false);
            contraption.entity.setBlock(otherPos, new StructureTemplate.StructureBlockInfo(info.pos(), newState, info.nbt()));
            contraption.invalidateColliders();
        }
        contraption.invalidateColliders();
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
            contraption.invalidateColliders();
        }
    }

    /**
     * Steam 'n' Rails keeps the door mode on the lower half of the door only, but both halves
     * tick as their own actor, so the upper one has to look the mode up on its partner.
     */
    private CompoundTag getDoorModeData(MovementContext context) {
        if (!context.state.hasProperty(DoorBlock.HALF)
                || context.state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER)
            return context.blockEntityData;

        StructureTemplate.StructureBlockInfo lowerInfo = context.contraption.getBlocks()
                .get(context.localPos.below());
        return lowerInfo == null ? null : lowerInfo.nbt();
    }

    protected boolean shouldUpdate(MovementContext context, boolean shouldOpen) {
        // Steam 'n' Rails: doors in manual mode are never operated by station door controls
        if (!SteamNRailsCompat.canOpenAutomatically(getDoorModeData(context)))
            return false;
        if (context.firstMovement && shouldOpen)
            return false;
        if (!context.data.contains("Open")) {
            context.data.putBoolean("Open", shouldOpen);
            return true;
        }
        boolean wasOpen = context.data.getBoolean("Open");
        context.data.putBoolean("Open", shouldOpen);
        return wasOpen != shouldOpen;
    }

    protected boolean shouldOpen(MovementContext context) {
        if (context.disabled)
            return false;
        // the train wants to depart, close up before it starts moving
        if (TrainDoorHelper.isDoorCloseRequested(context))
            return false;
        Contraption contraption = context.contraption;
        boolean canOpen = context.motion.length() < 1 / 128f && !contraption.entity.isStalled()
                || contraption instanceof ElevatorContraption ec && ec.arrived;

        if (!canOpen) {
            context.temporaryData = null;
            return false;
        }

        if (context.temporaryData instanceof WeakReference<?> wr && wr.get() instanceof DoorControlBehaviour dcb)
            if (dcb.blockEntity != null && !dcb.blockEntity.isRemoved())
                return shouldOpenAt(dcb, context);

        context.temporaryData = null;
        DoorControlBehaviour doorControls = null;

        if (contraption instanceof ElevatorContraption ec)
            doorControls = getElevatorDoorControl(ec, context);
        if (context.contraption.entity instanceof CarriageContraptionEntity cce)
            doorControls = getTrainStationDoorControl(cce, context);

        if (doorControls == null)
            return false;

        context.temporaryData = new WeakReference<>(doorControls);
        return shouldOpenAt(doorControls, context);
    }

    protected boolean shouldOpenAt(DoorControlBehaviour controller, MovementContext context) {
        if (controller.mode == DoorControl.ALL)
            return true;
        if (controller.mode == DoorControl.NONE)
            return false;
        return controller.mode.matches(getDoorFacing(context));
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
}
