package net.adeptstack.mixin;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.Contraption;
import net.adeptstack.utils.DeferredContraptionUpdates;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.BlockState;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Create handles every block change packet of a contraption right away: it rebuilds the collision shape of the
 * whole contraption and, for anything but sliding doors, the complete client side render state. A door sends one
 * packet per half, so a train with a few doors did that many times per stop. For doors of this mod both are
 * deferred and run once per tick instead, see {@link DeferredContraptionUpdates}.
 */
@Mixin(value = AbstractContraptionEntity.class, remap = false)
public abstract class ContraptionBlockChangeClientMixin {

    @Unique
    private boolean trainutilities$deferBlockChange;

    @Inject(method = "handleBlockChange", at = @At("HEAD"))
    private void trainutilities$checkBlockChange(BlockPos localPos, BlockState newState, CallbackInfo ci) {
        trainutilities$deferBlockChange = DeferredContraptionUpdates.shouldDefer(newState);
    }

    @Redirect(method = "handleBlockChange", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/Contraption;resetClientContraption()V"))
    private void trainutilities$deferClientReset(Contraption contraption) {
        if (trainutilities$deferBlockChange)
            ((DeferredContraptionUpdates) contraption).trainutilities$requestClientReset();
        else
            contraption.resetClientContraption();
    }

    @Redirect(method = "handleBlockChange", at = @At(value = "INVOKE",
            target = "Lcom/simibubi/create/content/contraptions/Contraption;invalidateColliders()V"))
    private void trainutilities$deferColliderUpdate(Contraption contraption) {
        if (trainutilities$deferBlockChange)
            ((DeferredContraptionUpdates) contraption).trainutilities$requestColliderUpdate();
        else
            contraption.invalidateColliders();
    }
}
