package net.adeptstack.blocks.doors.slidingDoor;

import com.simibubi.create.content.contraptions.behaviour.MovementContext;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import net.adeptstack.client.ClientWrapper;
import net.adeptstack.utils.DoorSettings;
import net.adeptstack.utils.PlacementUtils;
import net.adeptstack.registry.ModBlockEntities;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import net.minecraft.world.phys.BlockHitResult;

public class TrainSlidingDoorBlock extends SlidingDoorBlock {

    /** Sounds and duration a door of this type starts with, until a player changes them. */
    private final DoorSettings defaultSettings;

    public TrainSlidingDoorBlock(Properties properties, BlockSetType type, boolean isFolding, DoorSettings defaultSettings) {
        super(properties, type, isFolding);
        this.defaultSettings = defaultSettings;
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
        return isDoubleDoor(state, state.getValue(HINGE), state.getValue(FACING), partner);
    }

    @Override
    public InteractionResult use(BlockState pState, Level pLevel, BlockPos pPos, Player pPlayer, InteractionHand pHand, BlockHitResult pHit) {
        // players that may not build (adventure, spectator) cannot change door settings
        if (!pPlayer.isShiftKeyDown() || !pPlayer.mayBuild()) {
            return super.use(pState, pLevel, pPos, pPlayer, pHand, pHit);
        } else {
            if (pLevel.isClientSide) {
                ClientWrapper.openDoorSettingsScreen(pPos, pState);
            }
            return InteractionResult.SUCCESS;
        }
    }

    @Override
    public BlockEntityType<? extends TrainSlidingDoorBlockEntity> getBlockEntityType() {
        return ModBlockEntities.SLIDING_DOOR.get();
    }
}
