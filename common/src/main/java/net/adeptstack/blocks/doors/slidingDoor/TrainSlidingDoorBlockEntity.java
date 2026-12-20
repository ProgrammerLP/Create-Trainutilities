package net.adeptstack.blocks.doors.slidingDoor;

import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlockEntity;
import com.simibubi.create.content.equipment.clipboard.ClipboardCloneable;
import net.adeptstack.behaviour.slidingDoor.TrainSlidingDoorMovementBehaviour;
import net.adeptstack.client.doorSound.DoorSoundPlayer;
import net.adeptstack.utils.DoorSettings;
import net.createmod.catnip.animation.LerpedFloat;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.Blocks;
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

    /** What closes the door once its warning is over. */
    enum WarningCause {
        /** its redstone signal went off */
        REDSTONE,
        /** a player closed it by hand */
        HAND
    }

    /** Server: remaining ticks of the warning before the door closes, 0 if it does not warn. */
    private int warningTicks;
    private WarningCause warningCause = WarningCause.REDSTONE;
    /** Server: set while the door closes after its warning, so the block lets the change through. */
    private boolean closingAfterWarning;
    /** Server: remaining ticks before a door opened by hand closes on its own, 0 if it stays open. */
    private int autoCloseTicks;
    /** Client: whether the server says the door is warning, synced with the block entity data. */
    private boolean warningSynced;
    /** Client: whether this door plays its warning sound right now. */
    private boolean warningPlaying;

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

    /** Client: for the door of a contraption, whose block entity only exists to be drawn. */
    public void setContraptionSettings(DoorSettings settings) {
        this.settings = settings;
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

            tickWarningSound(state, open);
            if (wasSettled && !animation.settled()) {
                if (shouldPlaySound(state))
                    DoorSoundPlayer.playDoorSound(level, Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0),
                            getSettings(), TrainSlidingDoorBlock.getDefaultSettings(state), open);
            }
            return;
        }

        if (warningTicks > 0)
            tickWarning(state, open);
        else if (autoCloseTicks > 0)
            tickAutoClose(state, open);

        if (!open && !wasSettled && animation.settled() && !isVisible(state))
            revealBlockModel();
    }

    /** Called by the block when a player opened this door by hand: it closes on its own after a while, like on trains. */
    void startAutoClose() {
        autoCloseTicks = TrainSlidingDoorMovementBehaviour.AUTO_CLOSE_TICKS;
        setChanged();
    }

    /** Called by the block when something else than a player wants this door open, e.g. a train in front of it. */
    void cancelAutoClose() {
        autoCloseTicks = 0;
        setChanged();
    }

    private void tickAutoClose(BlockState state, boolean open) {
        if (!open || !getSettings().autoClose()) {
            autoCloseTicks = 0;
            return;
        }
        if (--autoCloseTicks > 0)
            return;
        // held open by redstone: look again later
        if (SlidingDoorBlock.isDoorPowered(level, worldPosition, state)) {
            startAutoClose();
            return;
        }
        // both close the double door partner as well
        if (!holdForWarning(WarningCause.HAND) && state.getBlock() instanceof TrainSlidingDoorBlock door)
            door.setOpen(null, level, state, worldPosition, false);
    }

    /** @return whether the door is warning before it closes, on the server and on clients */
    public boolean isWarning() {
        return level != null && level.isClientSide() ? warningSynced : warningTicks > 0;
    }

    /**
     * Called by the block when this open door is about to close, because its redstone signal went off or a player
     * closed it by hand. Starts the warning of its closing sound, for both doors of a double door.
     *
     * @return true if the door has to stay open for its warning, false if it may close right away
     */
    boolean holdForWarning(WarningCause cause) {
        if (closingAfterWarning)
            return false;
        if (warningTicks > 0)
            return true;
        int ticks = getSettings().warningTicks();
        if (ticks <= 0)
            return false;
        startWarning(ticks, cause);
        // the other door warns along: only the right one of a double door plays the sound
        BlockState state = getBlockState();
        if (TrainSlidingDoorBlock.isDoubleDoor(level, worldPosition, state)
                && level.getBlockEntity(TrainSlidingDoorBlock.getDoubleDoorPartner(worldPosition, state)) instanceof TrainSlidingDoorBlockEntity partner
                && partner.warningTicks == 0 && !partner.closingAfterWarning)
            partner.startWarning(ticks, cause);
        return true;
    }

    private void startWarning(int ticks, WarningCause cause) {
        warningTicks = ticks;
        warningCause = cause;
        sendData();
        setChanged();
    }

    private void tickWarning(BlockState state, boolean open) {
        // powered again: the door stays open, as if the signal had never gone off
        if (warningCause == WarningCause.REDSTONE && SlidingDoorBlock.isDoorPowered(level, worldPosition, state)) {
            warningTicks = 0;
            sendData();
            setChanged();
            return;
        }
        if (open && --warningTicks > 0)
            return;
        warningTicks = 0;
        sendData();
        setChanged();

        closingAfterWarning = true;
        try {
            if (warningCause == WarningCause.REDSTONE) {
                // let the block handle the redstone change it held back: it closes this door and its double door
                // partner. Also when the door was closed by hand in the meantime, otherwise it would not open
                // again on the next signal. Not with the door itself as the changed block: Create's
                // SlidingDoorBlock ignores updates coming from its own block type.
                state.handleNeighborChanged(level, worldPosition, Blocks.AIR, worldPosition, false);
            } else if (open && state.getBlock() instanceof TrainSlidingDoorBlock door) {
                // closes the double door partner as well
                door.setOpen(null, level, state, worldPosition, false);
            }
        } finally {
            closingAfterWarning = false;
        }
    }

    /** Client: plays the warning while the server says the door is warning, and stops it when it is over. */
    private void tickWarningSound(BlockState state, boolean open) {
        boolean warn = warningSynced && open;
        if (warn && !warningPlaying) {
            warningPlaying = true;
            if (shouldPlaySound(state))
                DoorSoundPlayer.startWarning(this, Vec3.atBottomCenterOf(worldPosition).add(0, 1, 0), getSettings(),
                        TrainSlidingDoorBlock.getDefaultSettings(state));
        } else if (!warn && warningPlaying) {
            warningPlaying = false;
            DoorSoundPlayer.stopWarning(this);
        }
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
    protected void write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.write(tag, registries, clientPacket);
        // also part of client packets: clients need the settings to animate and play sounds, and contraptions
        // send the client packet data of their blocks to the client
        if (settings != null)
            tag.put(DoorSettings.NBT_KEY, settings.write());
        if (clientPacket) {
            if (warningTicks > 0)
                tag.putBoolean("Warning", true);
        } else if (warningTicks > 0) {
            tag.putInt("WarningTicks", warningTicks);
            tag.putString("WarningCause", warningCause.name());
        }
        if (!clientPacket && autoCloseTicks > 0)
            tag.putInt("AutoCloseTicks", autoCloseTicks);
    }

    @Override
    protected void read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket) {
        super.read(tag, registries, clientPacket);
        settings = DoorSettings.read(tag, TrainSlidingDoorBlock.getDefaultSettings(getBlockState()));
        if (clientPacket) {
            warningSynced = tag.getBoolean("Warning");
        } else {
            warningTicks = tag.getInt("WarningTicks");
            autoCloseTicks = tag.getInt("AutoCloseTicks");
            warningCause = "HAND".equals(tag.getString("WarningCause")) ? WarningCause.HAND : WarningCause.REDSTONE;
        }
    }

    // Create's clipboard: right click a door to copy its settings, left click other doors to paste them.
    // The upper half forwards to these, see TrainSlidingDoorUpperBlockEntity.

    public static final String CLIPBOARD_KEY = "TrainDoor";

    @Override
    public String getClipboardKey() {
        return CLIPBOARD_KEY;
    }

    @Override
    public boolean writeToClipboard(HolderLookup.Provider registries, CompoundTag tag, Direction side) {
        tag.put(DoorSettings.NBT_KEY, getSettings().write());
        return true;
    }

    @Override
    public boolean readFromClipboard(HolderLookup.Provider registries, CompoundTag tag, Player player, Direction side, boolean simulate) {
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
