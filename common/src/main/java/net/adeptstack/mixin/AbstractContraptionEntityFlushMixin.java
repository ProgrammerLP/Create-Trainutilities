package net.adeptstack.mixin;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import net.adeptstack.utils.DeferredContraptionUpdates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Runs the updates collected by {@link DeferredContraptionUpdates} once all actors, our doors included, have ticked.
 * tickActors runs every tick on both sides for trains, elevators, pistons and bearings.
 */
@Mixin(value = AbstractContraptionEntity.class, remap = false)
public abstract class AbstractContraptionEntityFlushMixin {

    @Inject(method = "tickActors", at = @At("RETURN"))
    private void trainutilities$flushDeferredUpdates(CallbackInfo ci) {
        Contraption contraption = ((AbstractContraptionEntity) (Object) this).getContraption();
        if (contraption != null)
            ((DeferredContraptionUpdates) contraption).trainutilities$flushDeferredUpdates();
    }
}
