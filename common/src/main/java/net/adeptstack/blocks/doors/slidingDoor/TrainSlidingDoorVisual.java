package net.adeptstack.blocks.doors.slidingDoor;

import dev.engine_room.flywheel.api.instance.Instance;
import dev.engine_room.flywheel.api.visual.DynamicVisual;
import dev.engine_room.flywheel.api.visualization.VisualizationContext;
import dev.engine_room.flywheel.lib.instance.InstanceTypes;
import dev.engine_room.flywheel.lib.instance.TransformedInstance;
import dev.engine_room.flywheel.api.model.Model;
import dev.engine_room.flywheel.lib.model.ModelUtil;
import dev.engine_room.flywheel.lib.model.Models;
import dev.engine_room.flywheel.lib.model.baked.BakedModelBuilder;
import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import dev.engine_room.flywheel.lib.visual.AbstractBlockEntityVisual;
import dev.engine_room.flywheel.lib.util.RendererReloadCache;
import dev.engine_room.flywheel.lib.visual.SimpleDynamicVisual;
import net.adeptstack.client.TintedDoorModels;
import net.adeptstack.registry.ModPartialModels;
import net.createmod.catnip.data.Couple;
import net.createmod.catnip.math.AngleHelper;
import net.minecraft.core.Direction;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;
import org.jetbrains.annotations.Nullable;

import java.util.function.Consumer;

/**
 * Draws a moving train door with Flywheel instead of {@link TrainSlidingDoorBlockRenderer}: the door's models are
 * uploaded to the GPU once, and every frame only their position changes. Used in the world and on contraptions,
 * whenever Flywheel is active; otherwise the renderer takes over.
 * <p>
 * The transformations are the same as in the renderer, keep both in sync.
 */
public class TrainSlidingDoorVisual extends AbstractBlockEntityVisual<TrainSlidingDoorBlockEntity> implements SimpleDynamicVisual {

    // Leaves of folding doors are partial models, which have no block state Flywheel could take the render type
    // from, so it would draw them solid: see-through pixels of windows came out white. They get the render type
    // the renderer uses instead. Flywheel clears this cache when resources are reloaded.
    private static final RendererReloadCache<PartialModel, Model> CUTOUT_LEAVES = new RendererReloadCache<>(partial ->
            new BakedModelBuilder(partial.get())
                    .materialFunc((ignored, shaded) -> ModelUtil.getMaterial(RenderType.cutoutMipped(), shaded))
                    .build());

    /**
     * Doors with tinted glass also need the renderer: Flywheel draws before the translucent blocks of the world, and
     * glass drawn there hid water, ice and other translucent things behind it. This visual draws everything but the
     * glass, the renderer only the glass (see TintedDoorModels). Tinted folding doors are left to the renderer.
     */
    public static boolean renderedNormally(TrainSlidingDoorBlockEntity door) {
        return door.getBlockState().getBlock() instanceof TrainSlidingDoorBlock block && block.hasTintedGlass();
    }

    /** Sliding doors: the closed block models of the lower and the upper half. Null for folding and split doors. */
    @Nullable
    private final TransformedInstance lower;
    @Nullable
    private final TransformedInstance upper;
    /** Folding and split doors: the left and the right leaf. Null for sliding doors. */
    @Nullable
    private final TransformedInstance leftLeaf;
    @Nullable
    private final TransformedInstance rightLeaf;

    /** What was drawn last frame, to skip the update while the door does not move. */
    private float lastValue = Float.NaN;
    private boolean lastShown;

    public TrainSlidingDoorVisual(VisualizationContext context, TrainSlidingDoorBlockEntity blockEntity, float partialTick) {
        super(context, blockEntity, partialTick);
        // VISIBLE=true: Flywheel only builds models for blocks whose render shape is MODEL, and a door with
        // VISIBLE=false (always on contraptions, on placed doors while they move) says it is drawn by its block entity
        BlockState state = blockState.setValue(DoorBlock.OPEN, false)
                .setValue(TrainSlidingDoorBlock.VISIBLE, true);

        TrainSlidingDoorBlock block = (TrainSlidingDoorBlock) blockState.getBlock();
        Couple<PartialModel> leaves = block.hasLeaves()
                ? ModPartialModels.DOOR_LEAVES.get(BuiltInRegistries.BLOCK.getKey(block)) : null;
        if (block.hasTintedGlass() && leaves == null) {
            // the glass is drawn by the renderer, see renderedNormally
            lower = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                    TintedDoorModels.frame(state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER))).createInstance();
            upper = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                    TintedDoorModels.frame(state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER))).createInstance();
            leftLeaf = null;
            rightLeaf = null;
        } else if (block.hasTintedGlass()) {
            // drawn by the renderer, see renderedNormally
            lower = null;
            upper = null;
            leftLeaf = null;
            rightLeaf = null;
        } else if (leaves != null) {
            lower = null;
            upper = null;
            leftLeaf = instancerProvider().instancer(InstanceTypes.TRANSFORMED, CUTOUT_LEAVES.get(leaves.getFirst()))
                    .createInstance();
            rightLeaf = instancerProvider().instancer(InstanceTypes.TRANSFORMED, CUTOUT_LEAVES.get(leaves.getSecond()))
                    .createInstance();
        } else {
            lower = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                    Models.block(state.setValue(DoorBlock.HALF, DoubleBlockHalf.LOWER))).createInstance();
            upper = instancerProvider().instancer(InstanceTypes.TRANSFORMED,
                    Models.block(state.setValue(DoorBlock.HALF, DoubleBlockHalf.UPPER))).createInstance();
            leftLeaf = null;
            rightLeaf = null;
        }

        update(partialTick);
        updateLight(partialTick);
    }

    @Override
    public void beginFrame(DynamicVisual.Context context) {
        update(context.partialTick());
    }

    @Override
    public void update(float partialTick) {
        BlockState state = blockEntity.getBlockState();
        // like the renderer: only while the door moves, or on a contraption, otherwise the block model shows it
        boolean shown = state.getBlock() instanceof TrainSlidingDoorBlock && blockEntity.shouldRenderSpecial(state);
        float value = blockEntity.animation.getValue(partialTick);
        if (shown == lastShown && value == lastValue)
            return;
        lastShown = shown;
        lastValue = value;

        if (lower == null && leftLeaf == null)
            return;
        if (!shown) {
            forEachInstance(TransformedInstance::setZeroTransform);
            forEachInstance(TransformedInstance::setChanged);
            return;
        }

        Direction facing = state.getValue(DoorBlock.FACING);
        float push = Mth.clamp(value * 10, 0, 1) / 32f;

        if (leftLeaf != null && rightLeaf != null) {
            if (((TrainSlidingDoorBlock) state.getBlock()).getDoorType() == TrainDoorType.SPLIT) {
                transformSplitLeaf(leftLeaf, TrainSlidingDoorBlock.getSplitLeafOffset(
                        blockEntity.getLevel(), blockEntity.getBlockPos(), state, true, value), facing, push);
                transformSplitLeaf(rightLeaf, TrainSlidingDoorBlock.getSplitLeafOffset(
                        blockEntity.getLevel(), blockEntity.getBlockPos(), state, false, value), facing, push);
                return;
            }
            boolean flip = state.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT;
            // the renderer draws the left partial first; with a right hinge the partials swap
            transformLeaf(flip ? rightLeaf : leftLeaf, true, flip, facing, push, value);
            transformLeaf(flip ? leftLeaf : rightLeaf, false, flip, facing, push, value);
            return;
        }

        Direction movementDirection = facing.getClockWise();
        if (state.getValue(DoorBlock.HINGE) == DoorHingeSide.LEFT)
            movementDirection = movementDirection.getOpposite();
        float slide = value * value * 13 / 16f;
        float x = movementDirection.getStepX() * slide + facing.getStepX() * push;
        float z = movementDirection.getStepZ() * slide + facing.getStepZ() * push;

        lower.setIdentityTransform()
                .translate(getVisualPosition())
                .translate(x, 0, z)
                .setChanged();
        upper.setIdentityTransform()
                .translate(getVisualPosition())
                .translate(x, 1 - 1 / 512f, z)
                .setChanged();
    }

    private void transformSplitLeaf(TransformedInstance leaf, float offset, Direction facing, float push) {
        leaf.setIdentityTransform()
                .translate(getVisualPosition())
                .translate(facing.getStepX() * push, -1 / 512f, facing.getStepZ() * push)
                .rotateCentered(Mth.DEG_TO_RAD * AngleHelper.horizontalAngle(facing.getClockWise()), Direction.UP)
                .translate(0, 0, offset)
                .setChanged();
    }

    private void transformLeaf(TransformedInstance leaf, boolean left, boolean flip, Direction facing, float push, float value) {
        float f = flip ? -1 : 1;
        leaf.setIdentityTransform()
                .translate(getVisualPosition())
                .translate(0, -1 / 512f, 0)
                .translate(facing.getStepX() * push, 0, facing.getStepZ() * push)
                .rotateCentered(Mth.DEG_TO_RAD * AngleHelper.horizontalAngle(facing.getClockWise()), Direction.UP);
        if (flip)
            leaf.translate(0, 0, 1);
        leaf.rotateYDegrees(91 * f * value * value);
        if (!left)
            leaf.translate(0, 0, f / 2f)
                    .rotateYDegrees(-181 * f * value * value);
        if (flip)
            leaf.translate(0, 0, -1 / 2f);
        leaf.setChanged();
    }

    @Override
    public void updateLight(float partialTick) {
        if (lower != null && upper != null) {
            relight(pos, lower);
            relight(pos.above(), upper);
        } else if (leftLeaf != null && rightLeaf != null) {
            relight(pos, leftLeaf, rightLeaf);
        }
    }

    @Override
    public void collectCrumblingInstances(Consumer<@Nullable Instance> consumer) {
        forEachInstance(consumer::accept);
    }

    @Override
    protected void _delete() {
        forEachInstance(TransformedInstance::delete);
    }

    private void forEachInstance(Consumer<TransformedInstance> action) {
        for (TransformedInstance instance : new TransformedInstance[]{lower, upper, leftLeaf, rightLeaf})
            if (instance != null)
                action.accept(instance);
    }
}
