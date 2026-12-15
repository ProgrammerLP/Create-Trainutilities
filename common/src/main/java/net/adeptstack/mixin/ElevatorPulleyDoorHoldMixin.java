package net.adeptstack.mixin;

import com.simibubi.create.content.contraptions.AbstractContraptionEntity;
import com.simibubi.create.content.contraptions.elevator.ElevatorContraption;
import com.simibubi.create.content.contraptions.elevator.ElevatorPulleyBlockEntity;
import net.adeptstack.utils.ElevatorDoorHold;
import net.adeptstack.utils.TrainDoorHelper;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keeps an elevator at its floor until its train sliding doors have finished closing.
 * <p>
 * The elevator pulley works out its speed towards the target floor in {@code getMovementSpeed}, which is also where
 * it tells the clients about a new target. Returning 0 there while the elevator stands at a floor keeps it in place
 * on the server and on the clients, and leaves it "arrived", so the doors still see it standing at its floor.
 */
@Mixin(value = ElevatorPulleyBlockEntity.class, remap = false)
public abstract class ElevatorPulleyDoorHoldMixin {

    @Shadow
    private boolean arrived;

    @Shadow
    private int getTargetOffset() {
        throw new AssertionError();
    }

    /** Game time the current hold started, for the failsafe. */
    @Unique
    private long trainutilities$holdStart;
    /** Game time of the last tick the elevator was held. */
    @Unique
    private long trainutilities$lastHold = Long.MIN_VALUE;

    @Inject(method = "getMovementSpeed", at = @At("HEAD"), cancellable = true)
    private void trainutilities$holdForDoors(CallbackInfoReturnable<Float> cir) {
        ElevatorPulleyBlockEntity self = (ElevatorPulleyBlockEntity) (Object) this;
        Level level = self.getLevel();
        // only an elevator that stands at a floor waits, one that is already moving goes on
        if (level == null || level.isClientSide() || !arrived)
            return;
        AbstractContraptionEntity entity = self.movedContraption;
        if (entity == null || !(entity.getContraption() instanceof ElevatorContraption contraption))
            return;
        // not called to another floor. Within half a block of the target, like Create's own "arrived": while the
        // elevator covers that last bit it is arrived already, and cutting the offset off made it look like a call
        // to the floor below, so the doors opened, closed and opened again.
        if (Math.abs(getTargetOffset() - self.offset) < 0.5f)
            return;

        long now = level.getGameTime();
        ((ElevatorDoorHold) contraption).trainutilities$requestDoorClose(now);
        if (!TrainDoorHelper.hasUnclosedDoors(contraption))
            return;

        // getMovementSpeed runs several times per tick, a hold that was interrupted starts over
        // (the first hold after loading has no last hold, now - Long.MIN_VALUE would overflow)
        if (trainutilities$lastHold == Long.MIN_VALUE || now - trainutilities$lastHold > 1)
            trainutilities$holdStart = now;
        trainutilities$lastHold = now;
        // failsafe, so a stuck door can never keep an elevator in place forever
        if (now - trainutilities$holdStart >= TrainDoorHelper.MAX_HOLD_TICKS)
            return;

        cir.setReturnValue(0f);
    }
}
