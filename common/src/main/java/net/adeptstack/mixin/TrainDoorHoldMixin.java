package net.adeptstack.mixin;

import com.simibubi.create.content.trains.entity.Train;
import net.adeptstack.utils.TrainDoorHelper;
import net.adeptstack.utils.TrainDoorHold;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Holds a train in place until all Train Utilities sliding doors have finished closing.
 * This mixin covers manually driven trains, scheduled ones are handled in
 * {@link NavigationDoorHoldMixin}.
 */
@Mixin(value = Train.class, remap = false)
public abstract class TrainDoorHoldMixin implements TrainDoorHold {

    @Unique
    private int trainutilities$closeRequestTicks;
    @Unique
    private int trainutilities$holdTicks;

    @Unique
    private Train trainutilities$self() {
        return (Train) (Object) this;
    }

    @Override
    public void trainutilities$requestDoorClose() {
        trainutilities$closeRequestTicks = TrainDoorHelper.REQUEST_LINGER_TICKS;
    }

    @Override
    public boolean trainutilities$isDoorCloseRequested() {
        return trainutilities$closeRequestTicks > 0;
    }

    @Override
    public boolean trainutilities$shouldHoldForDoors() {
        Train train = trainutilities$self();

        // already rolling, closing the doors is Create's job from here on
        if (Math.abs(train.speed) > TrainDoorHelper.MOVING_THRESHOLD) {
            trainutilities$holdTicks = 0;
            return false;
        }

        trainutilities$requestDoorClose();

        if (!TrainDoorHelper.hasUnclosedDoors(train)) {
            trainutilities$holdTicks = 0;
            return false;
        }

        // failsafe, so a stuck door can never strand a train forever
        if (trainutilities$holdTicks >= TrainDoorHelper.MAX_HOLD_TICKS)
            return false;

        trainutilities$holdTicks++;
        return true;
    }

    @Inject(method = "tick", at = @At("HEAD"))
    private void trainutilities$tickDoorHold(Level level, CallbackInfo ci) {
        if (trainutilities$closeRequestTicks > 0)
            trainutilities$closeRequestTicks--;
        if (Math.abs(trainutilities$self().speed) > TrainDoorHelper.MOVING_THRESHOLD)
            trainutilities$holdTicks = 0;
    }

    @Inject(method = "approachTargetSpeed", at = @At("HEAD"), cancellable = true)
    private void trainutilities$holdManualDeparture(float accelerationMod, CallbackInfo ci) {
        Train train = trainutilities$self();

        // scheduled trains are stopped before they leave the station instead
        if (!train.manualTick)
            return;
        // braking and standing still is always allowed
        if (train.targetSpeed == 0)
            return;
        if (Math.abs(train.speed) > TrainDoorHelper.MOVING_THRESHOLD)
            return;
        if (!trainutilities$shouldHoldForDoors())
            return;

        train.speed = 0;
        ci.cancel();
    }
}
