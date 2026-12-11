package net.adeptstack.utils;

/**
 * Implemented on {@link com.simibubi.create.content.trains.entity.Train} via mixin.
 * Keeps track of whether a train is currently waiting for its doors to finish closing
 * before it is allowed to depart.
 */
public interface TrainDoorHold {

    /**
     * Signals the doors of this train that it wants to depart, causing them to close.
     * Expires on its own a moment after the last request.
     */
    void trainutilities$requestDoorClose();

    /**
     * @return whether departure has been requested recently, i.e. doors should stay shut
     */
    boolean trainutilities$isDoorCloseRequested();

    /**
     * Requests the doors to close and reports whether the train still has to wait for them.
     * Also drives the safety timeout, so this should only be called on ticks where the train
     * actually wants to start moving.
     *
     * @return true if departure has to be delayed this tick
     */
    boolean trainutilities$shouldHoldForDoors();
}
