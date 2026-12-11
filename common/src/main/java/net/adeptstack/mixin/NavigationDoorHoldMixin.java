package net.adeptstack.mixin;

import com.simibubi.create.content.trains.entity.Navigation;
import com.simibubi.create.content.trains.entity.Train;
import net.adeptstack.utils.TrainDoorHold;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps a scheduled train at its station until all Train Utilities sliding doors have finished
 * closing. Cancelling the navigation tick right before {@code leaveStation()} is the same thing
 * Create does while a train is waiting for a red signal, so the train simply stays put.
 */
@Mixin(value = Navigation.class, remap = false)
public abstract class NavigationDoorHoldMixin {

    @Inject(
            method = "tick",
            at = @At(
                    value = "INVOKE",
                    target = "Lcom/simibubi/create/content/trains/entity/Train;leaveStation()V"),
            cancellable = true)
    private void trainutilities$holdDepartureForDoors(Level level, CallbackInfo ci) {
        Train train = ((Navigation) (Object) this).train;
        if (train instanceof TrainDoorHold hold && hold.trainutilities$shouldHoldForDoors())
            ci.cancel();
    }
}
