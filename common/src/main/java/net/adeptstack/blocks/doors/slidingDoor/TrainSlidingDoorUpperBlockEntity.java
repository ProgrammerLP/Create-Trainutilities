package net.adeptstack.blocks.doors.slidingDoor;

import com.simibubi.create.content.equipment.clipboard.ClipboardCloneable;
import com.simibubi.create.foundation.blockEntity.SmartBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * Block entity of the upper door half. It has no data and does not tick: it only exists because Create's clipboard
 * needs a block entity at the clicked position, so copying and pasting also works on the upper half.
 * Everything is forwarded to the block entity of the lower half.
 */
public class TrainSlidingDoorUpperBlockEntity extends SmartBlockEntity implements ClipboardCloneable {

    public TrainSlidingDoorUpperBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public void addBehaviours(List<BlockEntityBehaviour> behaviours) {}

    @Nullable
    private TrainSlidingDoorBlockEntity lowerHalf() {
        if (level != null && level.getBlockEntity(worldPosition.below()) instanceof TrainSlidingDoorBlockEntity lower)
            return lower;
        return null;
    }

    @Override
    public String getClipboardKey() {
        return TrainSlidingDoorBlockEntity.CLIPBOARD_KEY;
    }

    @Override
    public boolean writeToClipboard(HolderLookup.Provider registries, CompoundTag tag, Direction side) {
        TrainSlidingDoorBlockEntity lower = lowerHalf();
        return lower != null && lower.writeToClipboard(registries, tag, side);
    }

    @Override
    public boolean readFromClipboard(HolderLookup.Provider registries, CompoundTag tag, Player player, Direction side, boolean simulate) {
        TrainSlidingDoorBlockEntity lower = lowerHalf();
        return lower != null && lower.readFromClipboard(registries, tag, player, side, simulate);
    }
}
