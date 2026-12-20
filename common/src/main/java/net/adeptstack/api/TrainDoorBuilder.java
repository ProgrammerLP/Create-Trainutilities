package net.adeptstack.api;

import com.simibubi.create.AllTags;
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.builders.BlockBuilder;
import com.tterrag.registrate.builders.ItemBuilder;
import com.tterrag.registrate.util.entry.BlockEntry;
import com.tterrag.registrate.util.nullness.NonNullUnaryOperator;
import net.adeptstack.behaviour.slidingDoor.TrainSlidingDoorMovementBehaviour;
import net.adeptstack.behaviour.slidingDoor.TrainSlidingDoorMovingInteraction;
import net.adeptstack.blocks.doors.slidingDoor.TrainDoorType;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.adeptstack.registry.ModTags;
import net.adeptstack.utils.DoorSettings;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.block.state.properties.BlockSetType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import org.jetbrains.annotations.Nullable;

import static com.simibubi.create.api.behaviour.interaction.MovingInteractionBehaviour.interactionBehaviour;
import static com.simibubi.create.api.behaviour.movement.MovementBehaviour.movementBehaviour;
import static com.simibubi.create.foundation.data.TagGen.pickaxeOnly;

/**
 * Builds a sliding train door, see {@link TrainDoorsAPI#slidingDoor}. Every setting is optional.
 */
public final class TrainDoorBuilder {

    private final CreateRegistrate registrate;
    private final String name;
    private DoorSettings defaultSettings = DoorSettings.FALLBACK;
    private TrainDoorType doorType = TrainDoorType.SLIDING;
    private boolean tintedGlass;
    private MapColor color = MapColor.METAL;
    private SoundType soundType = SoundType.METAL;
    @Nullable
    private ResourceKey<CreativeModeTab> tab;
    private NonNullUnaryOperator<BlockBuilder<TrainSlidingDoorBlock, CreateRegistrate>> customization = builder -> builder;

    TrainDoorBuilder(CreateRegistrate registrate, String name) {
        this.registrate = registrate;
        this.name = name;
    }

    /**
     * Sound and animation durations a placed door starts with, until a player changes them.
     *
     * @param sound         key of a door sound definition, {@code assets/<namespace>/train_door_sounds/<name>.json}
     * @param openDuration  length of the opening animation in ticks, best the length of the opening sound
     * @param closeDuration length of the closing animation in ticks, best the length of the closing sound
     */
    public TrainDoorBuilder defaultSound(ResourceLocation sound, int openDuration, int closeDuration) {
        return defaultSettings(new DoorSettings(sound, openDuration, closeDuration));
    }

    /**
     * Like {@link #defaultSound(ResourceLocation, int, int)}, for a sound whose definition has a {@code warning}:
     * trains beep for {@code warningDuration} ticks before the doors close, best the length of the warning sound.
     */
    public TrainDoorBuilder defaultSound(ResourceLocation sound, int openDuration, int closeDuration, int warningDuration) {
        return defaultSettings(new DoorSettings(sound, sound, openDuration, closeDuration, true, warningDuration));
    }

    /** Like {@link #defaultSound}, with different sounds for opening and closing. */
    public TrainDoorBuilder defaultSettings(DoorSettings settings) {
        this.defaultSettings = settings;
        return this;
    }

    /** A folding door instead of a sliding one. Its models have to be registered with {@link TrainDoorsAPI#registerFoldingDoorModels}. */
    public TrainDoorBuilder folding() {
        this.doorType = TrainDoorType.FOLDING;
        return this;
    }

    /**
     * A door of two halves that slide apart from the middle, one to each side, instead of sliding as a whole. Its
     * models have to be registered with {@link TrainDoorsAPI#registerSplitDoorModels}.
     */
    public TrainDoorBuilder split() {
        this.doorType = TrainDoorType.SPLIT;
        return this;
    }

    /** For doors with semi transparent glass: renders them translucent instead of cutout. */
    public TrainDoorBuilder tintedGlass() {
        this.tintedGlass = true;
        return this;
    }

    /**
     * Sound of placing, breaking and walking on the door, {@link SoundType#METAL} by default, e.g.
     * {@link SoundType#WOOD} for a wooden door. Not the opening and closing sound, those are door sounds.
     */
    public TrainDoorBuilder sound(SoundType soundType) {
        this.soundType = soundType;
        return this;
    }

    /** Color on maps, {@link MapColor#METAL} by default. */
    public TrainDoorBuilder color(MapColor color) {
        this.color = color;
        return this;
    }

    /** Creative tab of the door item. Without one the item is in no tab. */
    public TrainDoorBuilder tab(ResourceKey<CreativeModeTab> tab) {
        this.tab = tab;
        return this;
    }

    /** Further changes to the registrate builder, applied right before it is registered (lang, blockstate, ...). */
    public TrainDoorBuilder transform(NonNullUnaryOperator<BlockBuilder<TrainSlidingDoorBlock, CreateRegistrate>> customization) {
        NonNullUnaryOperator<BlockBuilder<TrainSlidingDoorBlock, CreateRegistrate>> previous = this.customization;
        this.customization = builder -> customization.apply(previous.apply(builder));
        return this;
    }

    /**
     * Train doors play their own opening and closing sounds, the door sounds of the set type are never heard.
     * Only its block sound matters: placing, breaking, stepping.
     */
    private static BlockSetType blockSetType(SoundType soundType) {
        return new BlockSetType("trainutilities:train_door", true, false, false,
                BlockSetType.PressurePlateSensitivity.MOBS, soundType, SoundEvents.IRON_DOOR_CLOSE,
                SoundEvents.IRON_DOOR_OPEN, SoundEvents.IRON_TRAPDOOR_CLOSE, SoundEvents.IRON_TRAPDOOR_OPEN,
                SoundEvents.METAL_PRESSURE_PLATE_CLICK_OFF, SoundEvents.METAL_PRESSURE_PLATE_CLICK_ON,
                SoundEvents.STONE_BUTTON_CLICK_OFF, SoundEvents.STONE_BUTTON_CLICK_ON);
    }

    public BlockEntry<TrainSlidingDoorBlock> register() {
        DoorSettings settings = defaultSettings;
        TrainDoorType type = doorType;
        boolean tinted = tintedGlass;
        MapColor mapColor = color;
        // DoorBlock takes the block sound from its BlockSetType, not from the block properties
        BlockSetType setType = blockSetType(soundType);

        BlockBuilder<TrainSlidingDoorBlock, CreateRegistrate> block = registrate
                .block(name, properties -> new TrainSlidingDoorBlock(properties, setType, type, tinted, settings))
                // based on the oak door for villager AI
                .initialProperties(() -> Blocks.OAK_DOOR)
                .properties(properties -> properties.mapColor(mapColor))
                .properties(properties -> properties.strength(3.0F, 6.0F))
                .properties(BlockBehaviour.Properties::noOcclusion)
                // semi transparent glass needs the translucent layer, cutout drops every pixel below 50 % alpha
                .addLayer(() -> tinted ? RenderType::translucent : RenderType::cutoutMipped)
                .transform(pickaxeOnly())
                .onRegister(interactionBehaviour(new TrainSlidingDoorMovingInteraction()))
                .onRegister(movementBehaviour(new TrainSlidingDoorMovementBehaviour(name)))
                .tag(BlockTags.DOORS)
                .tag(ModTags.AllBlockTags.DOORS.tag)
                .tag(AllTags.AllBlockTags.NON_DOUBLE_DOOR.tag)
                .loot((loot, door) -> loot.add(door, loot.createDoorTable(door)));

        ItemBuilder<BlockItem, BlockBuilder<TrainSlidingDoorBlock, CreateRegistrate>> item = block.item()
                .tag(ItemTags.DOORS)
                .tag(ModTags.AllItemTags.DOORS.tag)
                .tag(AllTags.AllItemTags.CONTRAPTION_CONTROLLED.tag);
        if (tab != null) {
            // in the search tab through this tab already, Registrate's default would add it a second time and
            // NeoForge crashes on that
            item = item.removeTab(CreativeModeTabs.SEARCH).tab(tab);
        }

        return customization.apply(item.build()).register();
    }
}
