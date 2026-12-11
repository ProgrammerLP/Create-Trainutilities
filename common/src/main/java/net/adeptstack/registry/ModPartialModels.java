package net.adeptstack.registry;

import dev.engine_room.flywheel.lib.model.baked.PartialModel;
import net.adeptstack.Main;
import net.createmod.catnip.data.Couple;
import net.minecraft.resources.ResourceLocation;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public class ModPartialModels {

    /** Left and right leaf of every folding door, by registry name of the door. Concurrent: Forge loads mods in parallel. */
    public static final Map<ResourceLocation, Couple<PartialModel>> FOLDING_DOORS = new ConcurrentHashMap<>();

    static {
        putFoldingDoor("door_industrial_iron");
        putFoldingDoor("door_industrial_iron_window");
    }

    private static void putFoldingDoor(String path) {
        registerFoldingDoor(Main.asResource(path),
                Main.asResource("block/" + path + "/fold_left"), Main.asResource("block/" + path + "/fold_right"));
    }

    /** Also used by addons, see {@link net.adeptstack.api.TrainDoorsAPI#registerFoldingDoorModels}. */
    public static void registerFoldingDoor(ResourceLocation door, ResourceLocation leftModel, ResourceLocation rightModel) {
        FOLDING_DOORS.put(door, Couple.create(PartialModel.of(leftModel), PartialModel.of(rightModel)));
    }

    public static void init() {
    }
}
