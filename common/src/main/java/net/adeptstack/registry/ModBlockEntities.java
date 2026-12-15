package net.adeptstack.registry;

import com.tterrag.registrate.util.entry.BlockEntityEntry;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockEntity;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlockRenderer;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorVisual;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorUpperBlockEntity;

import static net.adeptstack.Main.REGISTRATE;

public class ModBlockEntities {

    // the valid blocks are filled in by DoorBlockEntityTypes: every sliding door, ours and those of addons

    public static final BlockEntityEntry<TrainSlidingDoorBlockEntity> SLIDING_DOOR =
            REGISTRATE.blockEntity("sliding_door", TrainSlidingDoorBlockEntity::new)
                    // with Flywheel active the visual draws moving doors and the renderer is skipped, except for
                    // tinted doors; without Flywheel (or with a backend that is off) the renderer does it
                    .visual(() -> TrainSlidingDoorVisual::new, TrainSlidingDoorVisual::renderedNormally)
                    .renderer(() -> TrainSlidingDoorBlockRenderer::new)
                    .onRegister(DoorBlockEntityTypes::addType)
                    .register();

    /** Upper half of the same doors, only there so Create's clipboard also works on it. */
    public static final BlockEntityEntry<TrainSlidingDoorUpperBlockEntity> SLIDING_DOOR_UPPER =
            REGISTRATE.blockEntity("sliding_door_upper", TrainSlidingDoorUpperBlockEntity::new)
                    .onRegister(DoorBlockEntityTypes::addType)
                    .register();

    public static void register() {}
}
