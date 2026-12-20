# Adding doors with an addon

Create Train Doors (mod id `trainutilities`) has a Java API for addons that add their own train doors.
A door registered through it is a full train door, exactly like the built-in ones:

- opens and closes at stations and elevators, controlled by the station's door controls
- door settings screen (sneak and right click, also on trains and elevators) with opening and closing sounds
- the animation takes as long as the chosen sound plays
- copying settings from door to door with Create's clipboard
- trains wait until their doors have finished closing before they depart
- Steam 'n' Rails door modes, when Steam 'n' Rails is installed

Sounds are not code: they are JSON definitions in your assets, explained in [DOOR_SOUNDS.md](DOOR_SOUNDS.md).
The same files work in resource packs.

- [Requirements](#requirements)
- [Depending on Create Train Doors](#depending-on-create-train-doors)
- [Registering a door](#registering-a-door)
- [Builder reference](#builder-reference)
- [What the builder sets up](#what-the-builder-sets-up)
- [Assets](#assets)
- [Default sound](#default-sound)
- [Tinted glass](#tinted-glass)
- [Folding doors](#folding-doors)
- [Checklist](#checklist)
- [Troubleshooting](#troubleshooting)

## Requirements

- Minecraft 1.20.1 with Forge or Fabric
- Create 6
- Create Train Doors 4 or newer
- Your addon registers its content with Create's `CreateRegistrate`

## Depending on Create Train Doors

Add the Create Train Doors jar for your loader to your build like any other mod dependency, for example as a local
file with Loom:

```groovy
dependencies {
    modImplementation files("libs/create-train-doors-forge-4.0.0-beta.2-C6.jar")
}
```

Then declare the dependency, so players get a clear message if it is missing.

Forge, `META-INF/mods.toml`:

```toml
[[dependencies.myaddon]]
modId = "trainutilities"
mandatory = true
versionRange = "[4,)"
ordering = "AFTER"
side = "BOTH"
```

Fabric, `fabric.mod.json`:

```json
"depends": {
  "trainutilities": "*"
}
```

Everything you need is in the package `net.adeptstack.api`, plus `TrainSlidingDoorBlock` and `DoorSettings`
for the types.

## Registering a door

Doors are registered through **your addon's** registrate. Put them into static fields of a class and make sure that
class is loaded while your mod initializes, before the registrate registers its content.

```java
import com.simibubi.create.foundation.data.CreateRegistrate;
import com.tterrag.registrate.util.entry.BlockEntry;
import net.adeptstack.api.TrainDoorsAPI;
import net.adeptstack.blocks.doors.slidingDoor.TrainSlidingDoorBlock;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.material.MapColor;

public class MyDoors {

    public static final BlockEntry<TrainSlidingDoorBlock> MY_TRAIN =
            TrainDoorsAPI.slidingDoor(MyAddon.REGISTRATE, "door_my_train")
                    .defaultSound(new ResourceLocation("myaddon", "my_train"), 42, 45)
                    .color(MapColor.COLOR_RED)
                    .tab(MyCreativeTabs.MAIN.getKey())
                    .register();

    public static final BlockEntry<TrainSlidingDoorBlock> MY_TRAIN_GLASS =
            TrainDoorsAPI.slidingDoor(MyAddon.REGISTRATE, "door_my_train_glass")
                    .defaultSound(new ResourceLocation("myaddon", "my_train"), 42, 45)
                    .tintedGlass()
                    .tab(MyCreativeTabs.MAIN.getKey())
                    .register();

    /** Called during mod initialization, it only makes sure this class is loaded. */
    public static void register() {}
}
```

Forge:

```java
@Mod(MyAddon.ID)
public class MyAddon {
    public static final String ID = "myaddon";
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID);

    public MyAddon() {
        REGISTRATE.registerEventListeners(FMLJavaModLoadingContext.get().getModEventBus());
        MyDoors.register();
    }
}
```

Fabric:

```java
public class MyAddon implements ModInitializer {
    public static final String ID = "myaddon";
    public static final CreateRegistrate REGISTRATE = CreateRegistrate.create(ID);

    @Override
    public void onInitialize() {
        MyDoors.register();
        REGISTRATE.register();
    }
}
```

It does not matter whether your mod is loaded before or after Create Train Doors. Every train door registers itself
with the block entity it needs, in either order.

## Builder reference

`TrainDoorsAPI.slidingDoor(CreateRegistrate registrate, String name)` starts a door. `name` is the registry name of
the block and its item, e.g. `door_my_train` becomes `myaddon:door_my_train`. Every method below is optional,
`register()` finishes the door and returns its `BlockEntry`.

| Method | Default | Effect |
| --- | --- | --- |
| `defaultSound(ResourceLocation sound, int openDuration, int closeDuration)` | the vanilla iron door sound, 7 ticks | The sound a placed door starts with, and how long it opens and closes, in ticks (20 ticks = 1 second). See [Default sound](#default-sound). |
| `defaultSound(ResourceLocation sound, int openDuration, int closeDuration, int warningDuration)` | as above, no warning | Like above, for a sound with a warning: trains beep for `warningDuration` ticks before the doors close. |
| `defaultSettings(DoorSettings settings)` | as above | Like `defaultSound`, with different sounds for opening and closing. |
| `tintedGlass()` | off | For semi transparent glass, see [Tinted glass](#tinted-glass). |
| `folding()` | off | A folding door instead of a sliding one, see [Folding doors](#folding-doors). |
| `sound(SoundType soundType)` | `SoundType.METAL` | Sound of placing, breaking and stepping on the door, e.g. `SoundType.WOOD` for a wooden door. The opening and closing sounds are door sounds, see [DOOR_SOUNDS.md](DOOR_SOUNDS.md). |
| `color(MapColor color)` | `MapColor.METAL` | Color of the block on maps. |
| `tab(ResourceKey<CreativeModeTab> tab)` | no tab | Creative tab of the door item. Without one the item is in no tab. |
| `transform(NonNullUnaryOperator<BlockBuilder<TrainSlidingDoorBlock, CreateRegistrate>> change)` | none | Any further change to the Registrate builder, applied right before it registers, e.g. `.lang(...)` or blockstate datagen. Can be called several times, the changes add up. |

A placed door keeps its default settings until a player changes them. They are not written to the door, so if you
change a default in a later version of your addon, doors that were never configured follow it.

## What the builder sets up

You do not need to do any of this yourself:

- **Block**: a `TrainSlidingDoorBlock`. Its properties are based on the oak door (villagers handle it like a door),
  with metal block sounds (or the ones set with `sound(...)`), hardness 3, blast resistance 6, and no occlusion.
- **Render layer**: cutout, or translucent with `tintedGlass()`.
- **Block entities**: the lower half gets the door's block entity (animation, settings), the upper half a small
  one that forwards clipboard actions to the lower half. Both are shared with Create Train Doors.
- **Contraption behaviour**: opening and closing on trains and elevators, and players opening the door by hand.
- **Tags and loot, for datagen**: if your addon runs Registrate's datagen, it generates the door's tags
  (`minecraft:doors`, `minecraft:mineable/pickaxe`, `quark:non_double_door` and `trainutilities:doors` on the block;
  `minecraft:doors`, `trainutilities:doors` and `create:contraption_controlled` on the item) and a loot table that
  drops the item from the lower half, like a vanilla door. Tags and loot tables are data files: **without datagen
  they do not exist**, add the important ones by hand (see [Tags](#tags-without-datagen) and
  [Loot table](#loot-table-without-datagen) below).
- **Item**: a block item with the same registry name.

## Assets

All paths below are in your own namespace. The simplest start is to copy a built-in door, e.g. the ICE door, and
replace the namespace and textures.

### Blockstate

`assets/myaddon/blockstates/door_my_train.json`, copied from `assets/trainutilities/blockstates/door_ice.json`.

The door has the properties `facing`, `half`, `hinge`, `open` and `visible`, which makes 64 variants. Only
`facing`, `half` and `hinge` change the model, `open` and `visible` don't (an open door is drawn by the door's
renderer, not by its block model). The built-in doors use:

| `half` | `hinge` | Model |
| --- | --- | --- |
| `lower` | `left` | `myaddon:block/door_my_train/left/block_bottom` |
| `upper` | `left` | `myaddon:block/door_my_train/left/block_top` |
| `lower` | `right` | `myaddon:block/door_my_train/right/block_bottom` |
| `upper` | `right` | `myaddon:block/door_my_train/right/block_top` |

rotated by `y` per `facing`: `east` 0, `south` 90, `west` 180, `north` 270.

### Models

The four block models from the table above. Draw the **closed** door: while it opens and closes, and while it is part
of a train, the door is drawn by sliding exactly these models to the side. Folding doors are different, see
[Folding doors](#folding-doors).

### Item

`assets/myaddon/models/item/door_my_train.json` with a 16 × 16 texture, like a vanilla door item:

```json
{
  "parent": "minecraft:item/generated",
  "textures": {
    "layer0": "myaddon:item/door_my_train"
  }
}
```

### Name

In your lang files:

```json
{
  "block.myaddon.door_my_train": "My Train Door"
}
```

### Tags, without datagen

These are the tags that matter in game. Add your door to them with tag files (`"replace": false` keeps the entries of
other mods):

| File | Why |
| --- | --- |
| `data/minecraft/tags/blocks/doors.json` | **required**: without it the door breaks when a train or elevator is disassembled. Also treated as a door, e.g. by villagers |
| `data/minecraft/tags/blocks/mineable/pickaxe.json` | broken quickly with a pickaxe |
| `data/minecraft/tags/items/doors.json` | the item counts as a door |
| `data/quark/tags/blocks/non_double_door.json` | Quark does not try to open it as a double door (only matters with Quark) |
| `data/create/tags/items/contraption_controlled.json` | Create's contraption controls can filter for it |

For example `data/minecraft/tags/blocks/doors.json`:

```json
{
  "replace": false,
  "values": [
    "myaddon:door_my_train"
  ]
}
```

`trainutilities:doors` is optional, nothing in game depends on it.

### Loot table, without datagen

`data/myaddon/loot_tables/blocks/door_my_train.json`:

```json
{
  "type": "minecraft:block",
  "pools": [
    {
      "rolls": 1.0,
      "bonus_rolls": 0.0,
      "conditions": [ { "condition": "minecraft:survives_explosion" } ],
      "entries": [
        {
          "type": "minecraft:item",
          "name": "myaddon:door_my_train",
          "conditions": [
            {
              "condition": "minecraft:block_state_property",
              "block": "myaddon:door_my_train",
              "properties": { "half": "lower" }
            }
          ]
        }
      ]
    }
  ]
}
```

## Default sound

`defaultSound` takes the key of a door sound definition and the opening and closing duration in ticks.

```java
.defaultSound(new ResourceLocation("myaddon", "my_train"), 42, 45)
```

1. Create the sound definition `assets/myaddon/train_door_sounds/my_train.json` with its sound events and files, as
   described in [DOOR_SOUNDS.md](DOOR_SOUNDS.md). It also shows up for every other door in the settings screen.
2. Pass the **lengths of your sound files** as durations: seconds × 20, rounded. The server cannot measure sound
   files, so it relies on these numbers until a player picks a sound in the screen. An easy way to get them: pick
   the sound in the settings screen in game, the screen shows the measured length next to it.

Different sounds for opening and closing:

```java
.defaultSettings(new DoorSettings(
        new ResourceLocation("myaddon", "my_train_open"),
        new ResourceLocation("myaddon", "my_train_close"),
        42, 45))
```

If the sound definition has a `warning` (trains beep before the doors close, see
[DOOR_SOUNDS.md](DOOR_SOUNDS.md#warning-before-closing)), pass its length as well, otherwise doors that were never
configured do not warn:

```java
.defaultSound(new ResourceLocation("myaddon", "my_train"), 42, 45, 40)
```

With `DoorSettings` that is `new DoorSettings(openSound, closeSound, 42, 45, true, 40)`.

Doors opened by hand close on their own after 9 seconds, players can turn that off in the settings screen. For a door
that starts with it turned off, add `.withAutoClose(false)` to its `DoorSettings`.

You can also use a built-in sound, e.g. `new ResourceLocation("trainutilities", "ice")` with 39 and 60 ticks.
All built-in sounds and their lengths are listed in [DOOR_SOUNDS.md](DOOR_SOUNDS.md#built-in-sounds).

## Tinted glass

Doors are rendered **cutout** by default: every pixel is either drawn fully or not at all, and pixels below 50 %
alpha are dropped. That is right for doors with clear windows (alpha 0) or opaque parts.

For glass that is **semi transparent**, e.g. a tinted window with 30 % alpha, call `tintedGlass()`. The door is then
rendered translucent, in the world and while it moves, in every graphics mode including Fabulous. Without it, such
glass looks completely clear.

## Folding doors

`folding()` makes a door fold open in two leaves instead of sliding. It needs two more models besides the closed
ones, one per leaf, and they have to be registered on the client:

```java
TrainDoorsAPI.registerFoldingDoorModels(
        new ResourceLocation("myaddon", "door_my_folding"),
        new ResourceLocation("myaddon", "block/door_my_folding/fold_left"),
        new ResourceLocation("myaddon", "block/door_my_folding/fold_right"));
```

Call this **early**, because the models have to be known before Minecraft loads models:

- Forge: in your mod's constructor, on the client only (e.g. inside
  `if (FMLEnvironment.dist == Dist.CLIENT)`, from a separate client class).
- Fabric: in your `ClientModInitializer`.

The built-in folding doors (`door_industrial_iron`) are a good template. Their closed models are
`block/<door>/block_bottom` and `block_top`, without the `left` / `right` folders, and the leaves are
`block/<door>/fold_left` and `fold_right`.

## Checklist

- [ ] Create Train Doors on the build classpath and declared as a dependency
- [ ] door registered with `TrainDoorsAPI.slidingDoor(...)` in a class that is loaded during mod initialization
- [ ] blockstate, the four block models and the item model
- [ ] lang entry
- [ ] loot table and tags (datagen or by hand)
- [ ] sound definition, sound events and `.ogg` files, if the door has its own sound ([DOOR_SOUNDS.md](DOOR_SOUNDS.md))
- [ ] `tintedGlass()` for semi transparent glass
- [ ] folding doors: `folding()` and `registerFoldingDoorModels(...)` on the client

## Troubleshooting

**The door is purple and black.** The blockstate or a model path is wrong.

**The door is invisible while it opens, or on a train.** The block models are missing or empty: the animation is
drawn from the closed block models.

**A placed door does not animate and plays no sound.** Its block entity does not tick. Look for
`Block entity ... invalid for ticking` in the log, and make sure the door is a `TrainSlidingDoorBlock` created by
the builder. Please report it if it is.

**Semi transparent glass is completely clear.** Add `tintedGlass()`.

**A folding door does not animate.** Its leaf models are not registered, or registered too late.

**The door does not open at a station.** That is controlled by the station: check its door controls (Create's
station screen) and, with Steam 'n' Rails, the door mode set on the door with a wrench.

**The item is not in a creative tab.** Pass one with `tab(...)`.

**My sound does not show up, or plays the wrong sound.** See the troubleshooting section of
[DOOR_SOUNDS.md](DOOR_SOUNDS.md#troubleshooting).
