package net.adeptstack.blocks.doors.slidingDoor;

import com.simibubi.create.content.contraptions.ContraptionWorld;
import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import net.adeptstack.client.ClientWrapper;
import net.adeptstack.utils.DoorSettings;
import net.adeptstack.utils.PlacementUtils;
import net.adeptstack.registry.DoorBlockEntityTypes;
import net.adeptstack.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;

public class TrainSlidingDoorBlock extends SlidingDoorBlock {

    /** How far each leaf of a split door slides, in blocks. Together they open as wide as a sliding door. */
    private static final float SPLIT_SLIDE = 6.5f / 16;

    // the two leaves of an open split door
    private static final VoxelShape SPLIT_EAST = Shapes.or(Block.box(0, 0, -6.5, 3, 16, 1.5), Block.box(0, 0, 14.5, 3, 16, 22.5));
    private static final VoxelShape SPLIT_WEST = Shapes.or(Block.box(13, 0, -6.5, 16, 16, 1.5), Block.box(13, 0, 14.5, 16, 16, 22.5));
    private static final VoxelShape SPLIT_SOUTH = Shapes.or(Block.box(-6.5, 0, 0, 1.5, 16, 3), Block.box(14.5, 0, 0, 22.5, 16, 3));
    private static final VoxelShape SPLIT_NORTH = Shapes.or(Block.box(-6.5, 0, 13, 1.5, 16, 16), Block.box(14.5, 0, 13, 22.5, 16, 16));

    /** Sounds and duration a door of this type starts with, until a player changes them. */
    private final DoorSettings defaultSettings;
    private final TrainDoorType doorType;
    /** Semi transparent glass, has to be rendered translucent instead of cutout. */
    private final boolean tintedGlass;

    public TrainSlidingDoorBlock(Properties properties, BlockSetType type, TrainDoorType doorType, boolean tintedGlass, DoorSettings defaultSettings) {
        super(properties, type, doorType == TrainDoorType.FOLDING);
        this.doorType = doorType;
        this.tintedGlass = tintedGlass;
        this.defaultSettings = defaultSettings;
        // every door, ours and those of addons, has to be a valid block of the door block entity types
        DoorBlockEntityTypes.addDoor(this);
    }

    public TrainDoorType getDoorType() {
        return doorType;
    }

    /** @return whether the moving door is drawn as two leaves with models of their own, see ModPartialModels */
    public boolean hasLeaves() {
        return doorType != TrainDoorType.SLIDING;
    }

    /** Create only knows the shapes of open sliding and folding doors. */
    @Override
    public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        boolean closed = !state.getValue(OPEN) && (state.getValue(VISIBLE) || level instanceof ContraptionWorld);
        // as part of a double door it opens like a sliding one, see getSplitLeafOffset
        if (doorType != TrainDoorType.SPLIT || closed || isDoubleDoor(level, pos, state))
            return super.getShape(state, level, pos, context);
        return switch (state.getValue(FACING)) {
            case SOUTH -> SPLIT_SOUTH;
            case WEST -> SPLIT_WEST;
            case NORTH -> SPLIT_NORTH;
            default -> SPLIT_EAST;
        };
    }

    /**
     * Where a leaf of a split door is while the door moves, along the width of the door in blocks. The leaves slide
     * apart from the middle. As part of a double door both slide to the side of the hinge instead: one of them would
     * block the opening of the other door.
     *
     * @param level the level of the block entity, for contraptions their render level
     * @param value progress of the animation, 0 closed to 1 open
     */
    static float getSplitLeafOffset(@Nullable BlockGetter level, BlockPos pos, BlockState state, boolean left, float value) {
        float closed = left ? 0 : 1 / 2f;
        float progress = value * value;
        if (level != null && isDoubleDoor(level, pos, state))
            return closed + progress * (state.getValue(HINGE) == DoorHingeSide.RIGHT ? 13 / 16f : -13 / 16f);
        return closed + progress * (left ? -SPLIT_SLIDE : SPLIT_SLIDE);
    }

    public boolean hasTintedGlass() {
        return tintedGlass;
    }

    public DoorSettings getDefaultSettings() {
        return defaultSettings;
    }

    public static DoorSettings getDefaultSettings(BlockState state) {
        return state.getBlock() instanceof TrainSlidingDoorBlock door ? door.defaultSettings : DoorSettings.FALLBACK;
    }

    public static boolean isDoubleDoor(DoorHingeSide hinge, BlockPos pos, Direction facing, MovementContext context) {
        if (hinge == DoorHingeSide.LEFT) {
            BlockPos posH2 = PlacementUtils.getPlaceDirectionLeft(pos, facing);
            StructureTemplate.StructureBlockInfo structureBlockInfo = context.contraption.getBlocks().get(posH2);
            if (structureBlockInfo == null)
                return false;
            if (structureBlockInfo.state().getBlock() instanceof TrainSlidingDoorBlock) {
                return structureBlockInfo.state().getValue(HINGE) == DoorHingeSide.RIGHT;
            }
        }
        else {
            BlockPos posH2 = PlacementUtils.getPlaceDirectionRight(pos, facing);
            StructureTemplate.StructureBlockInfo structureBlockInfo = context.contraption.getBlocks().get(posH2);
            if (structureBlockInfo == null)
                return false;
            if (structureBlockInfo.state().getBlock() instanceof TrainSlidingDoorBlock) {
                return structureBlockInfo.state().getValue(HINGE) == DoorHingeSide.LEFT;
            }
        }
        return false;
    }

    /** @return the position of the other door, if this door is one half of a double door */
    public static BlockPos getDoubleDoorPartner(BlockPos pos, BlockState state) {
        Direction facing = state.getValue(FACING);
        return pos.relative(state.getValue(HINGE) == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
    }

    /** In world counterpart of the contraption check above. */
    public static boolean isDoubleDoor(BlockGetter level, BlockPos pos, BlockState state) {
        BlockState partner = level.getBlockState(getDoubleDoorPartner(pos, state));
        // not Create's SlidingDoorBlock.isDoubleDoor: that one also requires the other door to be in the opposite
        // open state, because Create calls it with the state a door is about to switch to
        return partner.getBlock() instanceof TrainSlidingDoorBlock
                && partner.getValue(HINGE) != state.getValue(HINGE)
                && partner.getValue(FACING) == state.getValue(FACING)
                && partner.getValue(HALF) == state.getValue(HALF);
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        // players that may not build (adventure, spectator) cannot change door settings
        if (!pPlayer.isShiftKeyDown() || !pPlayer.mayBuild()) {
            // closing by hand: warn first, if the closing sound comes with a warning. Clicking again during the
            // warning closes the door right away.
            BlockPos lowerPos = pState.getValue(HALF) == DoubleBlockHalf.UPPER ? pPos.below() : pPos;
            if (pState.getValue(OPEN) && pLevel.getBlockEntity(lowerPos) instanceof TrainSlidingDoorBlockEntity door
                    && !door.isWarning() && door.getSettings().warningTicks() > 0) {
                if (!pLevel.isClientSide())
                    door.holdForWarning(TrainSlidingDoorBlockEntity.WarningCause.HAND);
                return InteractionResult.sidedSuccess(pLevel.isClientSide());
            }
            InteractionResult result = super.use(pState, pLevel, pPos, pPlayer, pHand, pHit);
            // opened by hand: closes on its own. The other door of a double door comes through here as well.
            if (!pLevel.isClientSide() && !pState.getValue(OPEN)
                    && pLevel.getBlockEntity(lowerPos) instanceof TrainSlidingDoorBlockEntity door)
                door.startAutoClose();
            return result;
        } else {
            if (pLevel.isClientSide) {
                ClientWrapper.openDoorSettingsScreen(pPos, pState);
            }
            return InteractionResult.SUCCESS;
        }
    }

    /** Sneaking with Create's wrench opens the settings too, the same way as on contraptions, instead of picking the door up. */
    @Override
    public InteractionResult onSneakWrenched(BlockState state, UseOnContext context) {
        if (context.getLevel().isClientSide())
            ClientWrapper.openDoorSettingsScreen(context.getClickedPos(), state);
        return InteractionResult.SUCCESS;
    }

    @Override
    public void setOpen(@Nullable Entity entity, Level level, BlockState state, BlockPos pos, boolean open) {
        // not used by players: a train in front of a platform door wants it open, even if it already is
        if (open && !level.isClientSide()) {
            BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            if (level.getBlockEntity(lowerPos) instanceof TrainSlidingDoorBlockEntity door)
                door.cancelAutoClose();
        }
        super.setOpen(entity, level, state, pos, open);
    }

    /**
     * A door that is not part of a train warns before it closes when its redstone signal goes off, if its closing
     * sound comes with a warning: it stays open while the warning plays, its block entity closes it afterwards.
     * Closing by hand works the same way, see {@link #use}.
     */
    @Override
    public void neighborChanged(BlockState state, Level level, BlockPos pos, Block block, BlockPos fromPos, boolean isMoving) {
        if (!level.isClientSide() && state.getValue(OPEN) && state.getValue(POWERED) && !isDoorPowered(level, pos, state)) {
            BlockPos lowerPos = state.getValue(HALF) == DoubleBlockHalf.UPPER ? pos.below() : pos;
            if (level.getBlockEntity(lowerPos) instanceof TrainSlidingDoorBlockEntity door
                    && door.holdForWarning(TrainSlidingDoorBlockEntity.WarningCause.REDSTONE))
                return;
        }
        super.neighborChanged(state, level, pos, block, fromPos, isMoving);
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER)
            return ModBlockEntities.SLIDING_DOOR_UPPER.create(pos, state);
        return super.newBlockEntity(pos, state);
    }

    @Override
    public <S extends BlockEntity> BlockEntityTicker<S> getTicker(Level level, BlockState state, BlockEntityType<S> type) {
        // the block entity of the upper half only forwards clipboard actions, it has nothing to tick
        if (state.getValue(HALF) == DoubleBlockHalf.UPPER)
            return null;
        return super.getTicker(level, state, type);
    }

    @Override
    public BlockEntityType<? extends TrainSlidingDoorBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SLIDING_DOOR.get();
    }
}
