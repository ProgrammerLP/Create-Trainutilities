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
     * Client only, and early: during mod construction on Forge, in the client initializer on Fabric. The models
     * have to be known before Minecraft loads models, client setup on Forge can already be too late.
     *
     * @param door       registry name of the door block
     * @param leftModel  model of the left leaf, e.g. {@code myaddon:block/door_my_train/fold_left}
     * @param rightModel model of the right leaf
     */
    public static void registerFoldingDoorModels(ResourceLocation door, ResourceLocation leftModel, ResourceLocation rightModel) {
        ModPartialModels.registerLeaves(door, leftModel, rightModel);
    }

    /**
     * Registers the models of a split door, see {@link TrainDoorBuilder#split}. The same kind of models as for a
     * folding door, and just as early, see {@link #registerFoldingDoorModels}.
     */
    public static void registerSplitDoorModels(ResourceLocation door, ResourceLocation leftModel, ResourceLocation rightModel) {
        ModPartialModels.registerLeaves(door, leftModel, rightModel);
    }
}
