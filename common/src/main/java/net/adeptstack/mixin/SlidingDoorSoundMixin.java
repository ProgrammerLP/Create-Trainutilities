package net.adeptstack.mixin;

import com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * Create's sliding door plays the iron door sound whenever it is opened by hand or by redstone. Train doors play
 * their own sounds from their block entity, so for them it is skipped, otherwise both would play.
 * <p>
 * Create's private method that plays the sound has different names on Forge and Fabric, so this targets the one
 * call to {@code Level.playSound} inside it instead, which gets remapped like any vanilla method.
 */
@Mixin(SlidingDoorBlock.class)
public abstract class SlidingDoorSoundMixin {

    @Redirect(method = "*", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/Level;playSound(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/core/BlockPos;Lnet/minecraft/sounds/SoundEvent;Lnet/minecraft/sounds/SoundSource;FF)V"))
    private void trainutilities$skipIronDoorSound(Level level, Entity source, BlockPos pos, SoundEvent sound,
                                                   SoundSource category, float volume, float pitch) {
        if ((Object) this instanceof TrainSlidingDoorBlock)
            return;
        level.playSound(source, pos, sound, category, volume, pitch);
    }
}
