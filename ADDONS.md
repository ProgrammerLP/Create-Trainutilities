# Adding doors with an addon

Create: Train Doors (mod id `trainutilities`) has a small Java API for addons that add their own train doors.
A door registered through it behaves exactly like the built-in ones:

- opens and closes at stations and elevators, controlled by the station's door controls
- door settings screen (shift + right click) with opening and closing sounds
- copying settings with Create's clipboard
- trains wait until the doors have finished closing before they depart
- Steam 'n' Rails door modes, if Steam 'n' Rails is installed

## 1. Depend on Create: Train Doors

Add the Create: Train Doors jar to your build like any other mod dependency and declare the dependency on
`trainutilities` in your `mods.toml` / `fabric.mod.json`. The API lives in `net.adeptstack.api`.

## 2. Register the door

Use your addon's own `CreateRegistrate`:

```java
public static final BlockEntry<TrainSlidingDoorBlock> DOOR_MY_TRAIN =
        TrainDoorsAPI.slidingDoor(REGISTRATE, "door_my_train")
                // a sound definition, see step 4, and the animation lengths in ticks (20 ticks = 1 second)
                .defaultSound(new ResourceLocation("myaddon", "my_train"), 40, 45)
                .color(MapColor.COLOR_RED)
                .tab(MY_CREATIVE_TAB.getKey())
                .register();
```

Optional settings:

| Method | Effect |
| --- | --- |
| `defaultSettings(DoorSettings)` | different default sounds for opening and closing |
| `tintedGlass()` | for doors with semi transparent glass, renders them translucent instead of cutout |
| `folding()` | a folding door, needs its leaf models registered (step 5) |
| `color(MapColor)` | map color, `MapColor.METAL` by default |
| `tab(ResourceKey<CreativeModeTab>)` | creative tab of the item, none by default |
| `transform(...)` | any further changes to the registrate block builder, e.g. lang or blockstate datagen |

The builder already sets up the block entity, the contraption behaviour, the block and item tags and a door loot
table (generated when you run datagen).

## 3. Assets

Doors use two block halves with the properties `facing`, `half`, `hinge`, `open` and `visible`.
The easiest start is to copy a built-in door and change the namespace:

- `assets/myaddon/blockstates/door_my_train.json`, copied from `assets/trainutilities/blockstates/door_ice.json`
  (64 variants, `open` and `visible` do not change the model)
- `assets/myaddon/models/block/door_my_train/left/block_bottom.json`, `left/block_top.json`,
  `right/block_bottom.json` and `right/block_top.json`, with your textures
- `assets/myaddon/models/item/door_my_train.json` and its texture
- `block.myaddon.door_my_train` in your lang files
- the loot table, if you do not run datagen: `data/myaddon/loot_tables/blocks/door_my_train.json` like a vanilla door

## 4. Sounds

Door sounds are JSON definitions, in mods and in resource packs alike:
`assets/myaddon/train_door_sounds/my_train.json` becomes the sound `myaddon:my_train`.

```json
{
  "name": "sound.myaddon.my_train",
  "icon": "myaddon:textures/item/door_my_train.png",
  "open": "myaddon:door_my_train_open",
  "close": "myaddon:door_my_train_close",
  "sort": 100
}
```

- `open` and `close` are sound events from your `assets/myaddon/sounds.json`
- `name` is a translation key, plain text works as well
- every field but one of the sounds is optional; a definition without any sound means "no sound"
- `open_duration` / `close_duration` (in ticks) fix the animation length; without them the game uses the length of
  the sound file, so the door moves exactly as long as its sound plays

The animation lengths passed to `defaultSound` in step 2 are what a placed door starts with. Use the lengths of
your sound files there, the server cannot measure them on its own.

## 5. Folding doors

Folding doors are rendered as two swinging leaves. Register their models in your client setup, before models
are baked:

```java
TrainDoorsAPI.registerFoldingDoorModels(new ResourceLocation("myaddon", "door_my_train"),
        new ResourceLocation("myaddon", "block/door_my_train/fold_left"),
        new ResourceLocation("myaddon", "block/door_my_train/fold_right"));
```
