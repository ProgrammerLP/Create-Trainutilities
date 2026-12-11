package net.adeptstack.utils;

import net.adeptstack.Main;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;

/**
 * Settings of a single sliding door, stored on the block entity of its lower half.
 * <p>
 * The sounds are keys of door sound definitions ({@code assets/<namespace>/train_door_sounds/<name>.json}).
 * Those can come from resource packs, so only clients resolve them, the server just stores the keys.
 * The duration is needed on both sides: clients animate with it, the server uses it for the door hold.
 */
public record DoorSettings(ResourceLocation openSound, ResourceLocation closeSound, int duration) {

    public static final String NBT_KEY = "DoorSettings";
    public static final int MIN_DURATION = 5;
    public static final int MAX_DURATION = 80;

    /** Only used for blocks that are not one of our doors, which should never happen. */
    public static final DoorSettings FALLBACK = new DoorSettings(Main.asResource("standard"), 7);

    public DoorSettings {
        duration = Mth.clamp(duration, MIN_DURATION, MAX_DURATION);
    }

    public DoorSettings(ResourceLocation sound, int duration) {
        this(sound, sound, duration);
    }

    public ResourceLocation sound(boolean open) {
        return open ? openSound : closeSound;
    }

    /** Chase speed of a linear animation from 0 to 1 that takes {@link #duration} ticks. */
    public float animationSpeed() {
        return 1f / duration;
    }

    public DoorSettings withSound(boolean open, ResourceLocation sound) {
        return open ? new DoorSettings(sound, closeSound, duration) : new DoorSettings(openSound, sound, duration);
    }

    public DoorSettings withDuration(int duration) {
        return new DoorSettings(openSound, closeSound, duration);
    }

    public CompoundTag write() {
        CompoundTag tag = new CompoundTag();
        tag.putString("OpenSound", openSound.toString());
        tag.putString("CloseSound", closeSound.toString());
        tag.putInt("Duration", duration);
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
        int duration = tag.contains("Duration", Tag.TAG_ANY_NUMERIC) ? tag.getInt("Duration") : defaults.duration();
        return new DoorSettings(open != null ? open : defaults.openSound(),
                close != null ? close : defaults.closeSound(), duration);
    }

    /** Like {@link #read}, but returns the defaults instead of null. */
    public static DoorSettings readOrDefault(@Nullable CompoundTag blockEntityData, DoorSettings defaults) {
        DoorSettings settings = read(blockEntityData, defaults);
        return settings != null ? settings : defaults;
    }

    @Nullable
    private static ResourceLocation parse(String value) {
        // tryParse would turn an empty string into "minecraft:"
        return value.isEmpty() ? null : ResourceLocation.tryParse(value);
    }
}
