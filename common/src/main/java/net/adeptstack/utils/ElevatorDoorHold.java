package net.adeptstack.utils;

/**
 * Implemented on Create's {@link com.simibubi.create.content.contraptions.elevator.ElevatorContraption} via mixin.
 * An elevator that has been called to another floor first asks its doors to close and only starts moving once they
 * have, like trains do at stations.
 */
public interface ElevatorDoorHold {

    /**
     * Signals the doors of this elevator that it wants to move, causing them to close.
     * Expires on its own a moment after the last request.
     */
    void trainutilities$requestDoorClose(long gameTime);

    /** @return whether the elevator asked its doors to close recently */
    boolean trainutilities$isDoorCloseRequested(long gameTime);
}
