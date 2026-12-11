package net.adeptstack.registry;

import com.simibubi.create.AllBlocks;
import com.simibubi.create.AllTags;
import com.simibubi.create.content.decoration.palettes.GlassPaneBlock;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;
import net.adeptstack.Main;
import net.adeptstack.behaviour.doorBlock.DoorBlockMovementBehaviour;
import net.adeptstack.behaviour.doorBlock.DoorBlockMovingInteraction;
import net.adeptstack.behaviour.slidingDoor.TrainSlidingDoorMovementBehaviour;
import net.adeptstack.behaviour.slidingDoor.TrainSlidingDoorMovingInteraction;
import net.adeptstack.blocks.panelBlocks.IsoWallBlock;
import net.adeptstack.blocks.panelBlocks.platformBlocks.PlatformBlockCH;
import net.adeptstack.utils.DoorSettings;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.blocks.LineBlock;
import net.adeptstack.blocks.panelBlocks.platformBlocks.PlatformBlockDE;
import net.adeptstack.blocks.panelBlocks.platformBlocks.PlatformBlockNL;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.material.MapColor;

import static com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.interactionBehaviour;
import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.content.decoration.slidingDoor.SlidingDoorBlock.GLASS_SET_TYPE;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;
import static net.adeptstack.Main.REGISTRATE;
import static net.adeptstack.registry.ModTabs.TRAINUTILS_TAB;

@SuppressWarnings({"unused","removal"})
public class TrainUtilitiesBuilderTransformers {

    public static BlockEntry<PlatformBlockDE> DEPlatformBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, PlatformBlockDE::new)
                .initialProperties(() -> Blocks.IRON_BARS)
                .properties(p -> p.mapColor(color)
                        .sound(SoundType.METAL))
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.PLATFORM_BLOCKS.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tag(ModTags.AllItemTags.PLATFORM_BLOCKS.tag)
                .build()
                .register();
    }

    public static BlockEntry<PlatformBlockNL> NLPlatformBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, PlatformBlockNL::new)
                .initialProperties(() -> Blocks.IRON_BARS)
                .properties(p -> p.mapColor(color)
                        .sound(SoundType.METAL))
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.PLATFORM_BLOCKS.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tag(ModTags.AllItemTags.PLATFORM_BLOCKS.tag)
                .build()
                .register();
    }

    public static BlockEntry<PlatformBlockCH> CHPlatformBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, PlatformBlockCH::new)
                .initialProperties(() -> Blocks.IRON_BARS)
                .properties(p -> p.mapColor(color)
                        .sound(SoundType.METAL))
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.PLATFORM_BLOCKS.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tag(ModTags.AllItemTags.PLATFORM_BLOCKS.tag)
                .build()
                .register();
    }

    public static BlockEntry<GlassBlock> GlassBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, GlassBlock::new)
                .initialProperties(() -> Blocks.GLASS)
                .properties(p -> p.sound(SoundType.GLASS).mapColor(color).noOcclusion().isViewBlocking((s, w, b) -> false))
                ///.addLayer(() -> RenderType::translucent)
                .transform(pickaxeOnly())
                .tag(ModTags.AllBlockTags.FRAMEABLE.tag)
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
                .tab(TRAINUTILS_TAB.getKey())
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
                .tab(TRAINUTILS_TAB.getKey())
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
                .tab(TRAINUTILS_TAB.getKey())
                .build()
                .register();
    }

    public static BlockEntry<IsoWallBlock> IsoWallBlock(String id, MapColor color) {
        return REGISTRATE
                .block(id, IsoWallBlock::new)
                .initialProperties(() -> Blocks.IRON_BARS)
                .properties(p -> p.mapColor(MapColor.WOOL)
                        .sound(SoundType.METAL))
                .transform(pickaxeOnly())
                .loot((lr, block) -> lr.add(block, lr.createSingleItemTable(block)))
                .item()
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
                .tab(TRAINUTILS_TAB.getKey())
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

    public static BlockEntry<DoorBlock> DefaultMinecraftDoor(String type, MapColor colour) {
        return REGISTRATE.block("door_" + type, p -> new DoorBlock(p, BlockSetType.SPRUCE))
                .initialProperties(AllBlocks.FRAMED_GLASS_DOOR)
                .properties(p -> p.sound(SoundType.METAL).mapColor(colour))
                .transform(TrainUtilitiesBuilderTransformers.defaultDoor(type))
                .properties(BlockBehaviour.Properties::noOcclusion)
                .register();
    }

    public static <B extends TrainSlidingDoorBlock, P> NonNullUnaryOperator<BlockBuilder<B, P>> slidingDoor(String type) {
        return b -> b.initialProperties(() -> Blocks.OAK_DOOR) // for villager AI..
                .properties(p -> p.strength(3.0F, 6.0F))
                .transform(pickaxeOnly())
                .onRegister(interactionBehaviour(new TrainSlidingDoorMovingInteraction()))
                .onRegister(movementBehaviour(new TrainSlidingDoorMovementBehaviour(type)))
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

    public static BlockEntry<TrainSlidingDoorBlock> TrainSlidingDoor(String type, boolean folds, MapColor colour) {
        return REGISTRATE.block("door_" + type, p -> new TrainSlidingDoorBlock(p, GLASS_SET_TYPE.get(), folds, false, GetDefaultDoorSettings(type)))
                .initialProperties(AllBlocks.FRAMED_GLASS_DOOR)
                .properties(p -> p.sound(SoundType.METAL).mapColor(colour))
                .addLayer(() -> RenderType::cutoutMipped)
                .transform(TrainUtilitiesBuilderTransformers.slidingDoor(type))
                .properties(BlockBehaviour.Properties::noOcclusion)
                .register();
    }

    public static BlockEntry<TrainSlidingDoorBlock> TintedTrainSlidingDoor(String type, boolean folds, MapColor colour) {
        return REGISTRATE.block("door_" + type, p -> new TrainSlidingDoorBlock(p, GLASS_SET_TYPE.get(), folds, true, GetDefaultDoorSettings(type)))
                .initialProperties(AllBlocks.FRAMED_GLASS_DOOR)
                .properties(p -> p.sound(SoundType.METAL).mapColor(colour))
                // semi transparent glass needs the translucent layer, cutout drops every pixel below 50 % alpha
                // and the glass would be fully clear (the renderer draws these doors translucent as well)
                .addLayer(() -> RenderType::translucent)
                .transform(TrainUtilitiesBuilderTransformers.slidingDoor(type))
                .properties(BlockBehaviour.Properties::noOcclusion)
                .register();
    }

    /**
     * Sounds and animation durations a door of the given type starts with. The sounds are keys of the definitions
     * in {@code assets/trainutilities/train_door_sounds}, the durations are the lengths of those sound files in ticks
     * (the server cannot measure them itself).
     */
    public static DoorSettings GetDefaultDoorSettings(String type) {
        return switch (type) {
            case "ice", "ice_top" -> soundDefaults("ice", 39, 60);
            case "ic2" -> soundDefaults("ic2", 45, 41);
            case "rrx", "goahead_desiro" -> soundDefaults("rrx", 43, 41);
            case "flirt", "flirt_vias", "ungarian_flirt" -> soundDefaults("flirt", 44, 59);
            case "sw_nyc" -> soundDefaults("sw_nyc", 42, 44);
            case "pkp_ic_white", "pkp_ic_blue" -> soundDefaults("pkp_ic", 44, 45);
            case "ic" -> soundDefaults("ic", 40, 46);
            case "elev_glass", "elev_metal" -> soundDefaults("elevator", 35, 30);
            case "london_1973_stock" -> soundDefaults("london_1973_stock", 38, 40);
            case "london_s7_stock" -> soundDefaults("london_s7_stock", 40, 42);
            case "london_overground", "london_el" -> soundDefaults("london_overground", 43, 41);
            case "railjet" -> soundDefaults("railjet", 41, 46);
            case "sbahn_cologne", "sbahn_vrr" -> soundDefaults("sbahn", 52, 41);
            case "talent1", "talent2", "talent3" -> soundDefaults("talent", 49, 47);
            case "caf_urbos_3" -> soundDefaults("caf_urbos_3", 41, 42);
            case "warsaw_tram" -> soundDefaults("subway", 32, 33);
            case "ice_modern", "ice_modern_top" -> soundDefaults("ice_modern", 47, 40);
            case "class_350" -> soundDefaults("class_350", 41, 41);
            case "class_390" -> soundDefaults("class_390", 50, 40);
            case "class_450" -> soundDefaults("class_450", 40, 40);
            case "1996_stock" -> soundDefaults("1996_stock", 40, 41);
            default -> soundDefaults("standard", 7, 7);
        };
    }

    private static DoorSettings soundDefaults(String sound, int openDuration, int closeDuration) {
        return new DoorSettings(Main.asResource(sound), openDuration, closeDuration);
    }
}
