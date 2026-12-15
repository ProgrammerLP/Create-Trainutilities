package net.adeptstack.mixin;

import com.simibubi.create.content.contraptions.elevator.ElevatorContraption;
import net.adeptstack.utils.ElevatorDoorHold;
import net.adeptstack.utils.TrainDoorHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;

/**
 * Stores when an elevator last asked its doors to close, see {@link ElevatorPulleyDoorHoldMixin}.
 * Only ever set on the server.
 */
@Mixin(value = ElevatorContraption.class, remap = false)
public abstract class ElevatorContraptionDoorHoldMixin implements ElevatorDoorHold {

    @Unique
    private long trainutilities$closeRequestedAt = Long.MIN_VALUE;

    @Override
    public void trainutilities$requestDoorClose(long gameTime) {
        trainutilities$closeRequestedAt = gameTime;
    }

    @Override
    public boolean trainutilities$isDoorCloseRequested(long gameTime) {
        return trainutilities$closeRequestedAt != Long.MIN_VALUE
                && gameTime - trainutilities$closeRequestedAt <= TrainDoorHelper.REQUEST_LINGER_TICKS;
    }
}
