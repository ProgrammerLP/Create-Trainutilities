package net.adeptstack.utils;

import net.adeptstack.Main;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Settings of a single sliding door, stored on the block entity of its lower half.
 * <p>
 * The sounds are keys of door sound definitions ({@code assets/<namespace>/train_door_sounds/<name>.json}).
 * Those can come from resource packs, so only clients resolve them, the server just stores the keys.
 * The durations are the lengths of the opening and closing animation, they follow the length of the chosen sounds.
 * Clients work them out when a sound is picked and send them along, because the server needs them for the door
 * hold but cannot read sound files.
 * <p>
 * Trains beep before their doors close, if the closing sound comes with a warning sound. {@code warningDuration} is
 * how long that warning plays, worked out by the client like the other durations, 0 if the closing sound has none.
 * {@code warning} lets players turn the beeping off.
 * <p>
 * {@code autoClose}: a door opened by hand closes on its own after a while, placed and on contraptions.
 */
public record DoorSettings(ResourceLocation openSound, ResourceLocation closeSound, int openDuration, int closeDuration,
                           boolean warning, int warningDuration, boolean autoClose) {

    public static final String NBT_KEY = "DoorSettings";
    public static final int MIN_DURATION = 5;
    public static final int MAX_DURATION = 100;

    /** Only used for blocks that are not one of our doors, which should never happen. */
    public static final DoorSettings FALLBACK = new DoorSettings(Main.asResource("standard"), 7, 7);

    public DoorSettings {
        openDuration = Mth.clamp(openDuration, MIN_DURATION, MAX_DURATION);
        closeDuration = Mth.clamp(closeDuration, MIN_DURATION, MAX_DURATION);
        warningDuration = Mth.clamp(warningDuration, 0, MAX_DURATION);
    }

    /** Settings with automatic closing, the default. */
    public DoorSettings(ResourceLocation openSound, ResourceLocation closeSound, int openDuration, int closeDuration,
                        boolean warning, int warningDuration) {
        this(openSound, closeSound, openDuration, closeDuration, warning, warningDuration, true);
    }

    /** Settings without a warning before closing. */
    public DoorSettings(ResourceLocation openSound, ResourceLocation closeSound, int openDuration, int closeDuration) {
        this(openSound, closeSound, openDuration, closeDuration, true, 0);
    }

    public DoorSettings(ResourceLocation sound, int openDuration, int closeDuration) {
        this(sound, sound, openDuration, closeDuration);
    }

    public ResourceLocation sound(boolean open) {
        return open ? openSound : closeSound;
    }

    public int duration(boolean open) {
        return open ? openDuration : closeDuration;
    }

    /** Chase speed of the linear animation towards open (1) or closed (0). */
    public float animationSpeed(boolean opening) {
        return 1f / duration(opening);
    }

    /** @return how long a train door beeps before it closes, 0 if it does not */
    public int warningTicks() {
        return warning ? warningDuration : 0;
    }

    /** @return these settings with the sound and animation duration of one direction replaced */
    public DoorSettings with(boolean open, ResourceLocation sound, int duration) {
        return open ? new DoorSettings(sound, closeSound, duration, closeDuration, warning, warningDuration, autoClose)
                : new DoorSettings(openSound, sound, openDuration, duration, warning, warningDuration, autoClose);
    }

    public DoorSettings withWarning(boolean warning) {
        return new DoorSettings(openSound, closeSound, openDuration, closeDuration, warning, warningDuration, autoClose);
    }

    public DoorSettings withWarningDuration(int warningDuration) {
        return new DoorSettings(openSound, closeSound, openDuration, closeDuration, warning, warningDuration, autoClose);
    }

    public DoorSettings withAutoClose(boolean autoClose) {
        return new DoorSettings(openSound, closeSound, openDuration, closeDuration, warning, warningDuration, autoClose);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("OpenSound", openSound.toString());
        tag.putString("CloseSound", closeSound.toString());
        tag.putInt("OpenDuration", openDuration);
        tag.putInt("CloseDuration", closeDuration);
        tag.putBoolean("Warning", warning);
        tag.putInt("WarningDuration", warningDuration);
        tag.putBoolean("AutoClose", autoClose);
        return tag;
    }

    /**
     * @param blockEntityData the full data of the door's block entity, may be null
     * @param defaults        used for every field that is missing or invalid
     * @return the stored settings, or null if the door has none (yet)
     */
    @Nullable
    public static DoorSettings read(@Nullable CompoundTag blockEntityData, DoorSettings defaults) {
        if (blockEntityData == null || !blockEntityData.contains(NBT_KEY, Tag.TAG_COMPOUND))
            return null;

        CompoundTag tag = blockEntityData.getCompound(NBT_KEY);
        ResourceLocation open = parse(tag.getString("OpenSound"));
        ResourceLocation close = parse(tag.getString("CloseSound"));
        // early v4 development builds stored a single duration for both directions
        int legacy = tag.contains("Duration", Tag.TAG_ANY_NUMERIC) ? tag.getInt("Duration") : -1;
        return new DoorSettings(open != null ? open : defaults.openSound(),
                close != null ? close : defaults.closeSound(),
                readDuration(tag, "OpenDuration", legacy, defaults.openDuration()),
                readDuration(tag, "CloseDuration", legacy, defaults.closeDuration()),
                tag.contains("Warning", Tag.TAG_ANY_NUMERIC) ? tag.getBoolean("Warning") : defaults.warning(),
                tag.contains("WarningDuration", Tag.TAG_ANY_NUMERIC) ? tag.getInt("WarningDuration") : defaults.warningDuration(),
                tag.contains("AutoClose", Tag.TAG_ANY_NUMERIC) ? tag.getBoolean("AutoClose") : defaults.autoClose());
    }

    /** Like {@link #read}, but returns the defaults instead of null. */
    public static DoorSettings readOrDefault(@Nullable CompoundTag blockEntityData, DoorSettings defaults) {
        DoorSettings settings = read(blockEntityData, defaults);
        return settings != null ? settings : defaults;
    }

    /** For packets. The durations are clamped when reading. */
    public static DoorSettings read(FriendlyByteBuf buf) {
        return new DoorSettings(buf.readResourceLocation(), buf.readResourceLocation(), buf.readVarInt(), buf.readVarInt(),
                buf.readBoolean(), buf.readVarInt(), buf.readBoolean());
    }

    public void write(FriendlyByteBuf buf) {
        buf.writeResourceLocation(openSound);
        buf.writeResourceLocation(closeSound);
        buf.writeVarInt(openDuration);
        buf.writeVarInt(closeDuration);
        buf.writeBoolean(warning);
        buf.writeVarInt(warningDuration);
        buf.writeBoolean(autoClose);
    }

    private static int readDuration(CompoundTag tag, String key, int legacy, int fallback) {
        if (tag.contains(key, Tag.TAG_ANY_NUMERIC))
            return tag.getInt(key);
        return legacy > 0 ? legacy : fallback;
    }

    @Nullable
    private static ResourceLocation parse(String value) {
        // tryParse would turn an empty string into "minecraft:"
        return value.isEmpty() ? null : ResourceLocation.tryParse(value);
    }
}
