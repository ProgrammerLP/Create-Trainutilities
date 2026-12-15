package net.adeptstack.mixin;

import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * The selection outline of a door normally only covers the half you look at, so its edge cuts across the middle of
 * the door. For train doors the outline covers both halves, like one tall block.
 */
@Mixin(LevelRenderer.class)
public abstract class TrainDoorOutlineMixin {

    @Redirect(method = "renderHitOutline", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/block/state/BlockState;getShape(Lnet/minecraft/world/level/BlockGetter;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/phys/shapes/CollisionContext;)Lnet/minecraft/world/phys/shapes/VoxelShape;"))
    private VoxelShape trainutilities$wholeDoorOutline(BlockState state, BlockGetter level, BlockPos pos,
                                                       CollisionContext context) {
        VoxelShape shape = state.getShape(level, pos, context);
        if (!(state.getBlock() instanceof TrainSlidingDoorBlock) || !state.hasProperty(DoorBlock.HALF))
            return shape;

        boolean lower = state.getValue(DoorBlock.HALF) == DoubleBlockHalf.LOWER;
        BlockPos otherPos = lower ? pos.above() : pos.below();
        BlockState other = level.getBlockState(otherPos);
        if (other.getBlock() != state.getBlock())
            return shape;

        VoxelShape otherShape = other.getShape(level, otherPos, context).move(0, lower ? 1 : -1, 0);
        return Shapes.or(shape, otherShape);
    }
}
