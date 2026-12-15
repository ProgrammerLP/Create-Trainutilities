package net.adeptstack.utils;

import com.simibubi.create.content.contraptions.Contraption;
import net.adeptstack.Main;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.level.block.DoorBlock;
import net.minecraft.world.level.block.state.BlockState;

/**
 * Implemented on {@link Contraption} via mixin. Collects expensive contraption updates and runs each of them at
 * most once per tick, at the end of {@code AbstractContraptionEntity.tickActors}.
 * <p>
 * Without this, every door that opens or closes rebuilds the collision shape of the whole contraption (server and
 * every client), and our non sliding doors also rebuild the client side render state, once per door half.
 */
public interface DeferredContraptionUpdates {

    void trainutilities$requestColliderUpdate();

    void trainutilities$requestClientReset();

    void trainutilities$flushDeferredUpdates();

    /** Use instead of {@link Contraption#invalidateColliders()} when doors change. */
    static void requestColliderUpdate(Contraption contraption) {
        ((DeferredContraptionUpdates) contraption).trainutilities$requestColliderUpdate();
    }

    /** @return whether a block change to this state may be deferred: only for doors of this mod and its addons */
    static boolean shouldDefer(BlockState state) {
        if (state.getBlock() instanceof TrainSlidingDoorBlock)
            return true;
        return state.getBlock() instanceof DoorBlock
                && Main.MOD_ID.equals(BuiltInRegistries.BLOCK.getKey(state.getBlock()).getNamespace());
    }
}
