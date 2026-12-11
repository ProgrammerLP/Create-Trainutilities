package net.adeptstack.blocks.doors.slidingDoor;

import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.simibubi.create.content.equipment.clipboard.ClipboardCloneable;
import net.adeptstack.client.doorSound.DoorSoundPlayer;
import net.adeptstack.utils.DoorSettings;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.DoorHingeSide;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

public class TrainSlidingDoorBlockEntity extends SlidingDoorBlockEntity implements ClipboardCloneable {

    // Create's SlidingDoorBlockEntity has fields with these names too, but they are package private, so these
    // are separate copies. The renderer and the movement behaviour only ever use these ones.
    public LerpedFloat animation;
    int bridgeTicks;

    /** Null until a player changes the settings, the door type's defaults apply until then. */
    @Nullable
    private DoorSettings settings;

    public TrainSlidingDoorBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
        animation = LerpedFloat.linear()
                .startWithValue(isOpen(state) ? 1 : 0);
    }

    public DoorSettings getSettings() {
        return settings != null ? settings : TrainSlidingDoorBlock.getDefaultSettings(getBlockState());
    }

    public void setSettings(DoorSettings settings) {
        this.settings = settings;
        notifyUpdate();
    }

    @Override
    public void tick() {
        super.tick();
        BlockState state = getBlockState();
        boolean open = isOpen(state);
        boolean wasSettled = animation.settled();
        animation.chase(open ? 1 : 0, getSettings().animationSpeed(open), LerpedFloat.Chaser.LINEAR);
        animation.tickChaser();

        if (level.isClientSide()) {
            if (bridgeTicks < 2 && open)
                bridgeTicks++;
            else if (bridgeTicks > 0 && !open && isVisible(state))
                bridgeTicks--;

            if (wasSettled && !animation.settled() && shouldPlaySound(state))
                DoorSoundPlayer.playDoorSound(level, Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0),
                        getSettings(), TrainSlidingDoorBlock.getDefaultSettings(state), open);
            return;
        }

        if (!open && !wasSettled && animation.settled() && !isVisible(state))
            revealBlockModel();
    }

    /** Only one door of a double door plays the sound, like on contraptions. */
    private boolean shouldPlaySound(BlockState state) {
        return state.getValue(DoorBlock.HINGE) == DoorHingeSide.RIGHT
                || !TrainSlidingDoorBlock.isDoubleDoor(level, worldPosition, state);
    }

    @Override
    protected void showBlockModel() {
        // Create's SlidingDoorBlockEntity calls this as soon as its own animation, which always runs at a fixed
        // speed, has finished. That would show the closed block model while our animation is still running,
        // so it is ignored here and our own tick calls revealBlockModel() instead.
    }

    private void revealBlockModel() {
        level.setBlock(worldPosition, getBlockState().setValue(TrainSlidingDoorBlock.VISIBLE, true), 3);
    }

    @Override
    protected void write(CompoundTag tag, boolean clientPacket) {
        super.write(tag, clientPacket);
        // also part of client packets: clients need the settings to animate and play sounds, and contraptions
        // send the client packet data of their blocks to the client
        if (settings != null)
            tag.put(DoorSettings.NBT_KEY, settings.write());
    }

    @Override
    protected void read(CompoundTag tag, boolean clientPacket) {
        super.read(tag, clientPacket);
        settings = DoorSettings.read(tag, TrainSlidingDoorBlock.getDefaultSettings(getBlockState()));
    }

    // Create's clipboard: right click a door to copy its settings, left click other doors to paste them.
    // The upper half forwards to these, see TrainSlidingDoorUpperBlockEntity.

    public static final String CLIPBOARD_KEY = "TrainDoor";

    @Override
    public String getClipboardKey() {
        return CLIPBOARD_KEY;
    }

    @Override
    public boolean writeToClipboard(CompoundTag tag, Direction side) {
        tag.put(DoorSettings.NBT_KEY, getSettings().write());
        return true;
    }

    @Override
    public boolean readFromClipboard(CompoundTag tag, Player player, Direction side, boolean simulate) {
        // same rule as the settings screen, no changes in adventure or spectator mode
        if (!tag.contains(DoorSettings.NBT_KEY, Tag.TAG_COMPOUND) || !player.mayBuild())
            return false;
        if (simulate)
            return true;

        BlockState state = getBlockState();
        DoorSettings pasted = DoorSettings.readOrDefault(tag, TrainSlidingDoorBlock.getDefaultSettings(state));
        setSettings(pasted);
        // both doors of a double door share their settings, like in the settings screen
        if (TrainSlidingDoorBlock.isDoubleDoor(level, worldPosition, state)
                && level.getBlockEntity(TrainSlidingDoorBlock.getDoubleDoorPartner(worldPosition, state)) instanceof TrainSlidingDoorBlockEntity partner)
            partner.setSettings(pasted);
        return true;
    }

    @Override
    protected AABB createRenderBoundingBox() {
        return super.createRenderBoundingBox().inflate(1);
    }

    protected boolean isVisible(BlockState state) {
        return state.getOptionalValue(TrainSlidingDoorBlock.VISIBLE)
                .orElse(true);
    }

    protected boolean shouldRenderSpecial(BlockState state) {
        return !isVisible(state) || bridgeTicks != 0;
    }

    public static boolean isOpen(BlockState state) {
        return state.getOptionalValue(DoorBlock.OPEN)
                .orElse(false);
    }
}
