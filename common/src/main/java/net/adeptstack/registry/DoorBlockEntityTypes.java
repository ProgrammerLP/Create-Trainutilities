package net.adeptstack.registry;

import net.adeptstack.mixin.BlockEntityTypeAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntityType;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Keeps the valid blocks of the door block entity types up to date. Minecraft only ticks a block entity if its block
 * is listed as valid for the type, and doors from addons are created after (Fabric: maybe also before) our types.
 * <p>
 * Every {@link net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock} adds itself when it is constructed,
 * every door block entity type when it is registered. Whatever comes second completes the list, so the order in
 * which mods register their content does not matter.
 */
public final class DoorBlockEntityTypes {

    private static final Set<Block> DOORS = new LinkedHashSet<>();
    private static final List<BlockEntityType<?>> TYPES = new ArrayList<>();

    private DoorBlockEntityTypes() {}

    public static synchronized void addDoor(Block door) {
        if (DOORS.add(door))
            TYPES.forEach(type -> addValidBlock(type, door));
    }

    public static synchronized void addType(BlockEntityType<?> type) {
        TYPES.add(type);
        DOORS.forEach(door -> addValidBlock(type, door));
    }

    private static void addValidBlock(BlockEntityType<?> type, Block door) {
        BlockEntityTypeAccessor accessor = (BlockEntityTypeAccessor) type;
        Set<Block> valid = accessor.trainutilities$getValidBlocks();
        if (valid.contains(door))
            return;
        // vanilla's set is immutable
        Set<Block> extended = new HashSet<>(valid);
        extended.add(door);
        accessor.trainutilities$setValidBlocks(extended);
    }
}
