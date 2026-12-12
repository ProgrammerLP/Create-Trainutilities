package net.adeptstack.client.doorSound;

import net.adeptstack.utils.DoorSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * Plays door sounds on the client. Only call this from client side code, it touches client only classes.
 */
public class DoorSoundPlayer {

    /** Warning sounds that are playing right now, by the block entity of the door they belong to. */
    private static final Map<Object, SoundInstance> WARNINGS = new WeakHashMap<>();

    public static void playDoorSound(Level level, Vec3 position, DoorSettings settings, DoorSettings defaults, boolean open) {
        ResourceLocation sound = resolve(settings.sound(open), defaults.sound(open), open);
        if (sound == null)
            return;
        level.playLocalSound(position.x, position.y, position.z, SoundEvent.createVariableRangeEvent(sound),
                SoundSource.BLOCKS, 1f, 1f, false);
    }

    /**
     * Starts the warning a train door plays before it closes. It belongs to the closing sound.
     *
     * @param door identifies the door, to stop the warning again with {@link #stopWarning}
     */
    public static void startWarning(Object door, Vec3 position, DoorSettings settings, DoorSettings defaults) {
        stopWarning(door);
        ResourceLocation sound = resolveWarning(settings.closeSound(), defaults.closeSound());
        if (sound == null)
            return;
        SoundInstance instance = new SimpleSoundInstance(SoundEvent.createVariableRangeEvent(sound), SoundSource.BLOCKS,
                1f, 1f, RandomSource.create(), position.x, position.y, position.z);
        Minecraft.getInstance().getSoundManager().play(instance);
        WARNINGS.put(door, instance);
    }

    /** Stops the warning of a door, if it plays one. The warning ends as soon as the door starts closing. */
    public static void stopWarning(Object door) {
        SoundInstance instance = WARNINGS.remove(door);
        if (instance != null)
            Minecraft.getInstance().getSoundManager().stop(instance);
    }

    /** Plays a door sound as a UI sound, for the preview in the settings screen. */
    public static void playPreview(@Nullable DoorSoundDefinition definition, boolean open) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getSoundManager().stop();
        ResourceLocation sound = playable(definition, open);
        if (sound != null)
            // forUI without a volume plays at 25 %
            minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvent.createVariableRangeEvent(sound), 1f, 1f));
    }

    /**
     * @return the sound event to play. Falls back to the door type's default if this client does not know the
     *         selected sound, e.g. because the resource pack providing it is missing. Null means silence.
     */
    @Nullable
    private static ResourceLocation resolve(ResourceLocation selected, ResourceLocation fallback, boolean open) {
        DoorSoundDefinition definition = DoorSoundRegistry.INSTANCE.get(selected);
        if (definition != null && definition.isSilent())
            return null;
        ResourceLocation sound = playable(definition, open);
        return sound != null ? sound : playable(DoorSoundRegistry.INSTANCE.get(fallback), open);
    }

    /** Like {@link #resolve}, for the warning that belongs to a closing sound. */
    @Nullable
    private static ResourceLocation resolveWarning(ResourceLocation selected, ResourceLocation fallback) {
        DoorSoundDefinition definition = DoorSoundRegistry.INSTANCE.get(selected);
        if (definition == null)
            definition = DoorSoundRegistry.INSTANCE.get(fallback);
        if (definition == null || definition.warningSound() == null)
            return null;
        return isKnown(definition.warningSound()) ? definition.warningSound() : null;
    }

    private static boolean isKnown(ResourceLocation sound) {
        // skip sound events no sounds.json defines, Minecraft would log a warning every time they are played
        return Minecraft.getInstance().getSoundManager().getSoundEvent(sound) != null;
    }

    @Nullable
    private static ResourceLocation playable(@Nullable DoorSoundDefinition definition, boolean open) {
        if (definition == null)
            return null;
        ResourceLocation sound = definition.sound(open);
        return sound != null && isKnown(sound) ? sound : null;
    }
}
