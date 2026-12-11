package net.adeptstack.api;

import com.simibubi.create.foundation.data.CreateRegistrate;
import net.adeptstack.registry.ModPartialModels;
import net.minecraft.resources.ResourceLocation;

/**
 * Entry point for addons that add their own train doors. ADDONS.md in the repository has a complete example.
 * <p>
 * Doors registered here are full train doors: opening and closing at stations, the door settings screen with
 * sounds from {@code assets/<namespace>/train_door_sounds}, copying settings with Create's clipboard, trains waiting
 * for them to close and the Steam 'n' Rails door modes.
 */
public final class TrainDoorsAPI {

    private TrainDoorsAPI() {}

    /**
     * Starts a new sliding train door, registered through the addon's own registrate.
     *
     * @param registrate the addon's registrate
     * @param name       registry name of the door block, e.g. {@code "door_my_train"}
     */
    public static TrainDoorBuilder slidingDoor(CreateRegistrate registrate, String name) {
        return new TrainDoorBuilder(registrate, name);
    }

    /**
     * Registers the models of a folding door, which are rendered as two swinging leaves.
     * <p>
     * Client only: call it in the addon's client setup or earlier, before models are baked.
     *
     * @param door       registry name of the door block
     * @param leftModel  model of the left leaf, e.g. {@code myaddon:block/door_my_train/fold_left}
     * @param rightModel model of the right leaf
     */
    public static void registerFoldingDoorModels(ResourceLocation door, ResourceLocation leftModel, ResourceLocation rightModel) {
        ModPartialModels.registerFoldingDoor(door, leftModel, rightModel);
    }
}
