package net.adeptstack.blocks.doors.slidingDoor;

/** How a train door moves. */
public enum TrainDoorType {
    /** The whole door slides to the side of its hinge. */
    SLIDING,
    /** Two leaves, they fold up at the side of the hinge. */
    FOLDING,
    /** Two leaves, they slide apart from the middle, one to each side. Both to the hinge side in a double door. */
    SPLIT
}
