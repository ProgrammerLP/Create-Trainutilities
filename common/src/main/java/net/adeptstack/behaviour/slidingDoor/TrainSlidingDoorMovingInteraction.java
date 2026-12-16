package net.adeptstack.behaviour.slidingDoor;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import com.simibubi.create.content.contraptions.behaviour.SimpleBlockMovingInteraction;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.compat.SteamNRailsCompat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;

public class TrainSlidingDoorMovingInteraction extends SimpleBlockMovingInteraction {

    @Override
    public boolean handlePlayerInteraction(Player player, InteractionHand activeHand, BlockPos localPos,
                                           AbstractContraptionEntity contraptionEntity) {
        Contraption contraption = contraptionEntity.getContraption();
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(localPos);
        // closing a train door by hand: it may warn first, which only the server knows
        if (player != null && info != null && info.state().getBlock() instanceof TrainSlidingDoorBlock
                && TrainSlidingDoorBlockEntity.isOpen(info.state())
                && !isLockedForPlayer(player, contraption, localPos, info.state())) {
            if (contraptionEntity.level().isClientSide())
                return true; // passes the click on to the server
            if (TrainSlidingDoorMovementBehaviour.holdForHandWarning(contraption, localPos))
                return true;
        }
        return super.handlePlayerInteraction(player, activeHand, localPos, contraptionEntity);
    }

    @Override
    protected BlockState handle(Player player, Contraption contraption, BlockPos pos, BlockState currentState) {
        if (!(currentState.getBlock() instanceof DoorBlock))
            return currentState;

        if (isLockedForPlayer(player, contraption, pos, currentState))
            return currentState;

        boolean trainDoor = currentState.getBlock() instanceof TrainSlidingDoorBlock;
        SoundEvent sound = currentState.getValue(DoorBlock.OPEN) ? trainDoor ? null : SoundEvents.WOODEN_DOOR_CLOSE
                : trainDoor ? SoundEvents.IRON_DOOR_OPEN : SoundEvents.WOODEN_DOOR_OPEN;

        BlockPos otherPos = currentState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER ? pos.above() : pos.below();
        StructureTemplate.StructureBlockInfo info = contraption.getBlocks()
                .get(otherPos);
        if (info.state().hasProperty(DoorBlock.OPEN)) {
            BlockState newState = info.state().cycle(DoorBlock.OPEN);
            setContraptionBlockData(contraption.entity, otherPos, new StructureTemplate.StructureBlockInfo(info.pos(), newState, info.nbt()));
        }

        currentState = currentState.cycle(DoorBlock.OPEN);

        if (player != null) {

            if (trainDoor) {
                DoorHingeSide hinge = currentState.getValue(TrainSlidingDoorBlock.HINGE);
                Direction facing = currentState.getValue(TrainSlidingDoorBlock.FACING);
                BlockPos doublePos =
                        pos.relative(hinge == DoorHingeSide.LEFT ? facing.getClockWise() : facing.getCounterClockWise());
                StructureTemplate.StructureBlockInfo doubleInfo = contraption.getBlocks()
                        .get(doublePos);
                if (doubleInfo != null && TrainSlidingDoorBlock.isDoubleDoor(currentState, hinge, facing, doubleInfo.state())) {
                    handlePlayerInteraction(null, InteractionHand.MAIN_HAND, doublePos, contraption.entity);
                }
            }
            else {
                float pitch = player.level().random.nextFloat() * 0.1F + 0.9F;
                if (sound != null)

                    playSound(player, sound, pitch);
            }
        }

        return currentState;
    }

    /**
     * Steam 'n' Rails: doors in special mode are meant to be driven by the station only, a player
     * has to sneak to override them. The mode lives on the lower half of the door.
     */
    private boolean isLockedForPlayer(Player player, Contraption contraption, BlockPos pos, BlockState currentState) {
        if (player == null || player.isShiftKeyDown())
            return false;

        boolean lower = currentState.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        StructureTemplate.StructureBlockInfo lowerInfo = contraption.getBlocks()
                .get(lower ? pos : pos.below());
        if (lowerInfo == null)
            return false;

        return !SteamNRailsCompat.canOpenByHand(lowerInfo.nbt());
    }

    @Override
    protected boolean updateColliders() {
        return true;
    }
}
