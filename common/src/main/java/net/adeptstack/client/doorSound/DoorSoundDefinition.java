package net.adeptstack.client.doorSound;

import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

/**
 * One door sound, loaded from {@code assets/<namespace>/train_door_sounds/<name>.json}.
 *
 * @param id         {@code <namespace>:<name>}, the key stored on the doors
 * @param name       shown in the door settings screen
 * @param icon       texture shown on the button, null for the generic one
 * @param openSound  sound event played while opening, null if this definition has none
 * @param closeSound sound event played while closing, null if this definition has none
 * @param openDuration  fixed length of the opening animation in ticks, null to use the length of the sound
 * @param closeDuration fixed length of the closing animation in ticks, null to use the length of the sound
 * @param warningSound    sound event trains play before the doors close, belongs to the closing sound, null for none
 * @param warningDuration fixed length of the warning in ticks, null to use the length of the warning sound
 * @param sort       position in the screen, lower comes first
 */
public record DoorSoundDefinition(ResourceLocation id, Component name, @Nullable ResourceLocation icon,
                                  @Nullable ResourceLocation openSound, @Nullable ResourceLocation closeSound,
                                  @Nullable Integer openDuration, @Nullable Integer closeDuration,
                                  @Nullable ResourceLocation warningSound, @Nullable Integer warningDuration, int sort) {

    /** A definition without any sound means "no sound" and can be picked for both directions. */
    public boolean isSilent() {
        return openSound == null && closeSound == null;
    }

    /** @return whether this definition can be picked for the given direction */
    public boolean supports(boolean open) {
        return isSilent() || sound(open) != null;
    }

    @Nullable
    public ResourceLocation sound(boolean open) {
        return open ? openSound : closeSound;
    }

    @Nullable
    public Integer duration(boolean open) {
        return open ? openDuration : closeDuration;
    }
}
