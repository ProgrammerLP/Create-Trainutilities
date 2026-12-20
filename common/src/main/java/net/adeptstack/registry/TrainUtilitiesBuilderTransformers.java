package net.adeptstack.registry;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;
import com.simibubi.create.content.decoration.palettes.GlassPaneBlock;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;
import net.adeptstack.Main;
import net.adeptstack.api.TrainDoorBuilder;
import net.adeptstack.api.TrainDoorsAPI;
import net.adeptstack.behaviour.doorBlock.DoorBlockMovementBehaviour;
import net.adeptstack.behaviour.doorBlock.DoorBlockMovingInteraction;
import net.adeptstack.utils.DoorSettings;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.LineBlock;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;

import static com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.interactionBehaviour;
import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;
import static net.adeptstack.Main.REGISTRATE;

@SuppressWarnings({"unused","removal"})
public class TrainUtilitiesBuilderTransformers {

    public static BlockEntry<TransparentBlock> GlassBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, TransparentBlock::new)
                .initialProperties(() -> Blocks.GLASS)
                .properties(p -> p.sound(SoundType.GLASS).mapColor(color).noOcclusion().isViewBlocking((s, w, b) -> false))
                ///.addLayer(() -> RenderType::translucent)
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.FRAMEABLE.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tab(ModTabs.DOORS_TAB.getKey())
                .build()
                .register();
    }

    public static BlockEntry<GlassPaneBlock> GlassPaneBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, GlassPaneBlock::new)
                .initialProperties(() -> Blocks.GLASS_PANE)
                .properties(p -> p.sound(SoundType.GLASS).mapColor(color))
                .addLayer(() -> RenderType::translucent)
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.FRAMEABLE.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tab(ModTabs.DOORS_TAB.getKey())
                .build()
                .register();
    }

    public static BlockEntry<Block> DefaultBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, Block::new)
                .initialProperties(() -> Blocks.GLASS)
                .properties(p -> p.sound(SoundType.STONE).mapColor(color))
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.FRAMEABLE.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tab(ModTabs.DOORS_TAB.getKey())
                .build()
                .register();
    }

    public static BlockEntry<LineBlock> LineBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, LineBlock::new)
                .initialProperties(() -> Blocks.WHITE_CONCRETE)
                .properties(p -> p.mapColor(color))
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.FRAMEABLE.tag)
                .tag(ModTags.AllBlockTags.LINE_BLOCKS.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tag(ModTags.AllItemTags.LINE_BLOCKS.tag)
                .tab(ModTabs.DOORS_TAB.getKey())
                .build()
                .register();
    }

    public static <B extends DoorBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> defaultDoor(String type) {
        return b -> b.initialProperties(() -> Blocks.OAK_DOOR) // for villager AI..
                .properties(p -> p.strength(3.0F, 6.0F))
                .addLayer(() -> RenderType::cutout)
                .transform(pickaxeOnly())
                .onRegister(interactionBehaviour(new DoorBlockMovingInteraction()))
                .onRegister(movementBehaviour(new DoorBlockMovementBehaviour()))
                .tag(BlockTags.DOORS)
                .tag(ModTags.AllBlockTags.DOORS.tag)
                .tag(AllTags.AllBlockTags.NON_DOUBLE_DOOR.tag)
                .loot((lr, block) -> lr.add(block, lr.createDoorTable(block)))
                .item()
                .tag(ItemTags.DOORS)
                .tag(ModTags.AllItemTags.DOORS.tag)
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag)
                .tab(ModTabs.DOORS_TAB.getKey())
                .build();
    }

    /**
     * For the plain doors (CIS): metal block sounds (placing, breaking, stepping), but opened by hand and with the
     * opening and closing sounds of the spruce door they had before. DoorBlock takes its block sound from the set type.
     */
    private static final BlockSetType METAL_HAND_DOOR = new BlockSetType("trainutilities:metal_hand_door", true, true, true,
            BlockSetType.PressurePlateSensitivity.EVERYTHING, SoundType.METAL, SoundEvents.WOODEN_DOOR_CLOSE, SoundEvents.WOODEN_DOOR_OPEN,
            SoundEvents.WOODEN_TRAPDOOR_CLOSE, SoundEvents.WOODEN_TRAPDOOR_OPEN,
            SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_OFF, SoundEvents.WOODEN_PRESSURE_PLATE_CLICK_ON,
            SoundEvents.WOODEN_BUTTON_CLICK_OFF, SoundEvents.WOODEN_BUTTON_CLICK_ON);

    public static BlockEntry<DoorBlock> DefaultMinecraftDoor(String type, MapColor colour) {
        return REGISTRATE.block("door_" + type, p -> new DoorBlock(METAL_HAND_DOOR, p))
                .initialProperties(AllBlocks.FRAMED_GLASS_DOOR)
                .properties(p -> p.sound(SoundType.METAL).mapColor(colour))
                .transform(TrainUtilitiesBuilderTransformers.defaultDoor(type))
                .properties(BlockBehaviour.Properties::noOcclusion)
                .register();
    }

    public static BlockEntry<TrainSlidingDoorBlock> TrainSlidingDoor(String type, boolean folds, MapColor colour) {
        return trainDoor(type, folds, colour).register();
    }

    public static BlockEntry<TrainSlidingDoorBlock> TintedTrainSlidingDoor(String type, boolean folds, MapColor colour) {
        return trainDoor(type, folds, colour).tintedGlass().register();
    }

    /** Two halves that slide apart from the middle. Also needs its leaves in ModPartialModels, like a folding door. */
    public static BlockEntry<TrainSlidingDoorBlock> SplitTrainDoor(String type, MapColor colour) {
        return trainDoor(type, false, colour).split().register();
    }

    /** Our own doors go through the same builder as the doors of addons. */
    private static TrainDoorBuilder trainDoor(String type, boolean folds, MapColor colour) {
        TrainDoorBuilder builder = TrainDoorsAPI.slidingDoor(REGISTRATE, "door_" + type)
                .defaultSettings(GetDefaultDoorSettings(type))
                .color(colour)
                .tab(ModTabs.DOORS_TAB.getKey());
        if (type.equals("stripped_spruce"))
            builder.sound(SoundType.WOOD);
        return folds ? builder.folding() : builder;
    }

    /**
     * Sounds and animation durations a door of the given type starts with. The sounds are keys of the definitions
     * in {@code assets/trainutilities/train_door_sounds}, the durations are the lengths of those sound files in ticks
     * (the server cannot measure them itself).
     */
    public static DoorSettings GetDefaultDoorSettings(String type) {
        return switch (type) {
            case "ice", "ice_top" -> soundDefaults("ice", 39, 60, 51);
            case "ic2" -> soundDefaults("ic2", 59, 64, 36);
            case "rrx", "goahead_desiro" -> soundDefaults("rrx", 60, 55, 49);
            case "flirt", "flirt_vias", "ungarian_flirt" -> soundDefaults("flirt", 44, 59, 59);
            case "sw_nyc" -> soundDefaults("sw_nyc", 42, 44);
            case "pkp_ic_white", "pkp_ic_blue" -> soundDefaults("pkp_ic", 44, 43, 40);
            case "ic" -> soundDefaults("ic", 40, 46, 64);
            case "elev_glass", "elev_metal" -> soundDefaults("elevator", 35, 30);
            case "london_1973_stock" -> soundDefaults("london_1973_stock", 62, 56, 45);
            case "london_s7_stock" -> soundDefaults("london_s7_stock", 40, 48, 37);
            case "london_overground", "london_el" -> soundDefaults("london_overground", 43, 66, 47);
            case "railjet" -> soundDefaults("railjet", 41, 46, 78);
            case "sbahn_cologne", "sbahn_vrr" -> soundDefaults("sbahn", 52, 41, 58);
            case "talent1", "talent2", "talent3" -> soundDefaults("talent", 49, 47, 55);
            case "caf_urbos_3" -> soundDefaults("caf_urbos_3", 80, 80, 66);
            case "warsaw_tram" -> soundDefaults("subway", 32, 33);
            case "ice_modern", "ice_modern_top" -> soundDefaults("ice_modern", 47, 81, 58);
            case "class_350" -> soundDefaults("class_350", 41, 36, 61);
            case "class_390" -> soundDefaults("class_390", 50, 100, 68);
            case "class_450" -> soundDefaults("class_450", 40, 20, 60);
            case "1996_stock" -> soundDefaults("1996_stock", 43, 43, 33);
            default -> soundDefaults("standard", 7, 7);
        };
    }

    private static DoorSettings soundDefaults(String sound, int openDuration, int closeDuration) {
        return soundDefaults(sound, openDuration, closeDuration, 0);
    }

    /** @param warningDuration ticks trains beep before closing, the length of the sound's warning, 0 for none */
    private static DoorSettings soundDefaults(String sound, int openDuration, int closeDuration, int warningDuration) {
        return new DoorSettings(Main.asResource(sound), Main.asResource(sound), openDuration, closeDuration, true, warningDuration);
    }
}
