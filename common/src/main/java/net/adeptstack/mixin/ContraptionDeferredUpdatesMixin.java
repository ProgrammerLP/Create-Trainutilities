package net.adeptstack.mixin;

import com.simibubi.create.content.contraptions.Contraption;
import net.adeptstack.utils.DeferredContraptionUpdates;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

@Mixin(value = Contraption.class, remap = false)
public abstract class ContraptionDeferredUpdatesMixin implements DeferredContraptionUpdates {

    @Unique
    private boolean trainutilities$colliderUpdate;
    @Unique
    private boolean trainutilities$clientReset;

    @Override
    public void trainutilities$requestColliderUpdate() {
        trainutilities$colliderUpdate = true;
    }

    @Override
    public void trainutilities$requestClientReset() {
        trainutilities$clientReset = true;
    }

    @Override
    public void trainutilities$flushDeferredUpdates() {
        Contraption self = (Contraption) (Object) this;
        if (trainutilities$clientReset) {
            trainutilities$clientReset = false;
            self.resetClientContraption();
        }
        if (trainutilities$colliderUpdate) {
            trainutilities$colliderUpdate = false;
            self.invalidateColliders();
        }
    }
}
