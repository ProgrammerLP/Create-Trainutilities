package net.adeptstack.blocks.doors.slidingDoor;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.simibubi.create.foundation.blockEntity.renderer.SafeBlockEntityRenderer;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.adeptstack.registry.ModPartialModels;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.data.Iterate;
import net.createmod.catnip.math.AngleHelper;
import net.createmod.catnip.render.CachedBuffers;
import net.createmod.catnip.render.SuperByteBuffer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import dev.engine_room.flywheel.api.visualization.VisualizationManager;
import net.adeptstack.client.TintedDoorBuffer;
import net.adeptstack.client.TintedDoorModels;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

import java.util.IdentityHashMap;
import java.util.Map;

public class TrainSlidingDoorBlockRenderer extends SafeBlockEntityRenderer<TrainSlidingDoorBlockEntity> {

    /** Leaves of folding and split doors per block, so the registry lookup does not happen every frame. */
    private static final Map<Block, Couple<PartialModel>> LEAVES = new IdentityHashMap<>();

    public TrainSlidingDoorBlockRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    protected void renderSafe(TrainSlidingDoorBlockEntity be, float partialTicks, PoseStack ms, MultiBufferSource buffer,
                              int light, int overlay) {
        BlockState blockState = be.getBlockState();
        if (!be.shouldRenderSpecial(blockState))
            return;

        Direction facing = blockState.getValue(DoorBlock.FACING);
        Direction movementDirection = facing.getClockWise();

        if (blockState.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT)
            movementDirection = movementDirection.getOpposite();

        float value = be.animation.getValue(partialTicks);
        float value2 = Mth.clamp(value * 10, 0, 1);

        // Tinted glass needs blending, cutout would drop its pixels or draw them fully opaque (black).
        // - Fabulous: not RenderType.translucent(), that one draws into the translucent target, which Minecraft
        //   clears right after block entities are drawn, so the door would be invisible. translucentMovingBlock
        //   (vanilla's moving glass on pistons) works there.
        // - Fast and Fancy: drawn after the translucent blocks of the world, see TintedDoorBuffer. Drawn with the
        //   block entities the glass hid water, ice and other translucent things behind it.
        boolean tinted = ((TrainSlidingDoorBlock) blockState.getBlock()).hasTintedGlass();
        VertexConsumer vb = !tinted ? buffer.getBuffer(RenderType.cutoutMipped())
                : Minecraft.useShaderTransparency() ? buffer.getBuffer(RenderType.translucentMovingBlock())
                : TintedDoorBuffer.getBuffer();
        // plain numbers instead of Vec3s, this runs every frame for every door on a visible train
        float slide = value * value * 13 / 16f;
        float push = value2 / 32f;

        TrainSlidingDoorBlock door = (TrainSlidingDoorBlock) blockState.getBlock();
        if (door.hasLeaves()) {
            Couple<PartialModel> partials = LEAVES.computeIfAbsent(blockState.getBlock(),
                    block -> ModPartialModels.DOOR_LEAVES.get(BuiltInRegistries.BLOCK.getKey(block)));

            if (door.getDoorType() == TrainDoorType.SPLIT) {
                for (boolean left : Iterate.trueAndFalse)
                    CachedBuffers.partial(partials.get(left), blockState)
                            .translate(facing.getStepX() * push, -1 / 512f, facing.getStepZ() * push)
                            .rotateCentered(Mth.DEG_TO_RAD * AngleHelper.horizontalAngle(facing.getClockWise()), Direction.UP)
                            .translate(0, 0, TrainSlidingDoorBlock.getSplitLeafOffset(be.getLevel(), be.getBlockPos(), blockState, left, value))
                            .light(light)
                            .renderInto(ms, vb);
                return;
            }

            boolean flip = blockState.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT;
            for (boolean left : Iterate.trueAndFalse) {
                SuperByteBuffer partial = CachedBuffers.partial(partials.get(left ^ flip), blockState);
                float f = flip ? -1 : 1;

                partial.translate(0, -1 / 512f, 0)
                        .translate(facing.getStepX() * push, 0, facing.getStepZ() * push);
                partial.rotateCentered(
                        Mth.DEG_TO_RAD * AngleHelper.horizontalAngle(facing.getClockWise()), Direction.UP);

                if (flip)
                    partial.translate(0, 0, 1);
                partial.rotateYDegrees(91 * f * value * value);

                if (!left)
                    partial.translate(0, 0, f / 2f)
                            .rotateYDegrees(-181 * f * value * value);

                if (flip)
                    partial.translate(0, 0, -1 / 2f);

                partial.light(light)
                        .renderInto(ms, vb);
            }

            return;
        }

        // with Flywheel, the visual draws everything but the glass of tinted doors, see TrainSlidingDoorVisual
        boolean glassOnly = tinted && VisualizationManager.supportsVisualization(Minecraft.getInstance().level);
        for (DoubleBlockHalf half : DoubleBlockHalf.values()) {
            int currentLight = light;
            if (half == DoubleBlockHalf.UPPER && be.getLevel() != null) {
                currentLight = LevelRenderer.getLightColor(be.getLevel(), be.getBlockPos().above());
            }

            BlockState halfState = blockState.setValue(DoorBlock.OPEN, false)
                    .setValue(DoorBlock.HALF, half);
            (glassOnly ? TintedDoorModels.glass(halfState) : CachedBuffers.block(halfState))
                    .translate(0, half == DoubleBlockHalf.UPPER ? 1 - 1 / 512f : 0, 0)
                    .translate(movementDirection.getStepX() * slide + facing.getStepX() * push, 0,
                            movementDirection.getStepZ() * slide + facing.getStepZ() * push)
                    .light(currentLight)
                    .renderInto(ms, vb);
        }

    }
}
