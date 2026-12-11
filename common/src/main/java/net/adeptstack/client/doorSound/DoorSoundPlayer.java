package net.adeptstack.client.doorSound;

import net.adeptstack.utils.DoorSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * Plays door sounds on the client. Only call this from client side code, it touches client only classes.
 */
public class DoorSoundPlayer {

    public static void playDoorSound(Level level, Vec3 position, DoorSettings settings, DoorSettings defaults, boolean open) {
        ResourceLocation sound = resolve(settings.sound(open), defaults.sound(open), open);
        if (sound == null)
            return;
        level.playLocalSound(position.x, position.y, position.z, SoundEvent.createVariableRangeEvent(sound),
                SoundSource.BLOCKS, 1f, 1f, false);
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

    @Nullable
    private static ResourceLocation playable(@Nullable DoorSoundDefinition definition, boolean open) {
        if (definition == null)
            return null;
        ResourceLocation sound = definition.sound(open);
        // skip sound events no sounds.json defines, Minecraft would log a warning every time they are played
        if (sound == null || Minecraft.getInstance().getSoundManager().getSoundEvent(sound) == null)
            return null;
        return sound;
    }
}
