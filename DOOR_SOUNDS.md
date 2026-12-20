# Door sounds

Every train door has an **opening sound** and a **closing sound**. Players pick them in the door settings screen
(sneak and right click a door, placed or on a train or elevator), or copy them from one door to others with Create's clipboard.

| | Placed door | Door on a train or elevator |
| --- | --- | --- |
| Open the settings | sneak + right click with a wrench or an empty hand | sneak + right click, doors in Steam 'n' Rails' special mode need a wrench |
| Clipboard: copy | right click | right click |
| Clipboard: paste | left click | left click |

Door sounds are defined in small JSON files. They come with Create Train Doors, and **resource packs can add their
own** next to them, without any code. Mods can ship them the same way (see [ADDONS.md](ADDONS.md)).

The door animation always takes as long as its sound plays: picking a sound also sets how long the door takes to
open and to close. A closing sound can also come with a **warning**, the beeping trains play before their doors
close.

- [Quick start: a sound in a resource pack](#quick-start-a-sound-in-a-resource-pack)
- [Definition file reference](#definition-file-reference)
- [How long the animation takes](#how-long-the-animation-takes)
- [Warning before closing](#warning-before-closing)
- [Sound files](#sound-files)
- [Adding versus replacing](#adding-versus-replacing)
- [Multiplayer](#multiplayer)
- [Built-in sounds](#built-in-sounds)
- [Troubleshooting](#troubleshooting)

## Quick start: a sound in a resource pack

This adds a sound called "My train" with its own opening and closing recording. `mypack` is the namespace of your
pack, use any lowercase name without spaces.

### 1. Folder structure

```
My Door Sounds/
├── pack.mcmeta
└── assets/
    └── mypack/
        ├── sounds.json
        ├── sounds/
        │   ├── my_train_open.ogg
        │   └── my_train_close.ogg
        ├── train_door_sounds/
        │   └── my_train.json
        ├── textures/
        │   └── door_sound/
        │       └── my_train.png        (optional, the icon)
        └── lang/
            └── en_us.json              (optional, the name)
```

### 2. `pack.mcmeta`

```json
{
  "pack": {
    "pack_format": 15,
    "description": "My door sounds"
  }
}
```

`15` is the resource pack format of Minecraft 1.20.1.

### 3. `assets/mypack/sounds.json`

This is Minecraft's normal way to declare sound events. Each recording becomes one event:

```json
{
  "my_train_open": {
    "subtitle": "sound.mypack.my_train_open",
    "sounds": [ "mypack:my_train_open" ]
  },
  "my_train_close": {
    "subtitle": "sound.mypack.my_train_close",
    "sounds": [ "mypack:my_train_close" ]
  }
}
```

`"mypack:my_train_open"` in `sounds` points to `assets/mypack/sounds/my_train_open.ogg`. The subtitle is optional.

### 4. `assets/mypack/train_door_sounds/my_train.json`

This is the door sound itself. The file name becomes its key: `mypack:my_train`.

```json
{
  "name": "door_sound.mypack.my_train",
  "icon": "mypack:textures/door_sound/my_train.png",
  "open": "mypack:my_train_open",
  "close": "mypack:my_train_close"
}
```

`open` and `close` are the sound events from step 3.

### 5. Name and icon (optional)

`assets/mypack/lang/en_us.json`:

```json
{
  "door_sound.mypack.my_train": "My train",
  "sound.mypack.my_train_open": "Train door opens",
  "sound.mypack.my_train_close": "Train door closes"
}
```

The icon is a 16 × 16 PNG at the path given in `icon`. Without one the screen shows a bell.

### 6. Try it

Put the pack into the `resourcepacks` folder and enable it. If the game is already running, `F3 + T` reloads all
resource packs. Sneak and right click a door: your sound is in both lists. Clicking it plays it as a preview.

## Definition file reference

A definition is a JSON file at `assets/<namespace>/train_door_sounds/<path>.json`. Its key is `<namespace>:<path>`.
Subfolders are allowed: `train_door_sounds/trams/old.json` becomes `<namespace>:trams/old`.

| Field | Type | Default | Meaning |
| --- | --- | --- | --- |
| `open` | sound event id | none | Played when the door starts opening. |
| `close` | sound event id | none | Played when the door starts closing. |
| `name` | text | the key | Shown in the screen. A translation key, or plain text if there is no translation for it. |
| `icon` | texture path | a bell | Full path of a texture, e.g. `mypack:textures/door_sound/my_train.png`. Missing textures also show the bell. |
| `open_duration` | ticks | length of the `open` sound | Fixes how long opening takes, see below. 20 ticks are 1 second. |
| `close_duration` | ticks | length of the `close` sound | Fixes how long closing takes. |
| `warning` | sound event id | none | Played by trains before their doors close, see [Warning before closing](#warning-before-closing). Belongs to the `close` sound. |
| `warning_duration` | ticks | length of the `warning` sound | Fixes how long the warning lasts. |
| `sort` | number | `1000` | Position in the screen, lower comes first. The built-in sounds use 0 to 24. Same numbers are sorted by key. |

Which list a sound appears in depends on what it defines:

- `open` and `close`: in both lists
- only `open`: only in the opening list, the same for `close`
- neither: a silent sound, in both lists (like the built-in "No sound")

A definition with a JSON error is skipped and logged as `Skipping invalid door sound definition <key>: <reason>`.

## How long the animation takes

When a player picks a sound, the game measures **the length of the sound file that is actually loaded** and uses it
as the length of the animation. This happens separately for opening and closing, so a door can open in 2 seconds
and close in 3.

- The client measures the file and sends the result to the server along with the choice. The server needs the
  closing time, because trains wait until all their doors have finished closing before they depart.
- Sound events with several variants are measured by one of them, so give all variants about the same length.
- `open_duration` / `close_duration` override the measurement. Use them when a recording has a long echo after the
  door has stopped, or when it is not an Ogg Vorbis file the game can measure.
- Durations are limited to 5 to 100 ticks (0.25 to 5 seconds).
- The screen shows the duration next to the selected sound, e.g. "My train · 2.10 s".
- If a sound cannot be measured and has no fixed duration, the door type's default duration is used.

## Warning before closing

Real trains beep before their doors close. A definition gets that with `warning`:

```json
{
  "name": "door_sound.mypack.my_train",
  "open": "mypack:my_train_open",
  "close": "mypack:my_train_close",
  "warning": "mypack:my_train_warning"
}
```

`mypack:my_train_warning` is a sound event in `sounds.json`, like the other two.

What happens when a train wants to depart:

1. Doors whose closing sound has a warning stay open and play it.
2. As soon as the warning is over, the doors close. The warning stops at that moment, even if the file is longer.
3. The train departs once all doors are closed.

- The warning belongs to the closing sound. Picking a closing sound picks its warning as well.
- Players can turn the warning off per door in the settings screen ("Beep before closing"). The checkbox is greyed
  out when the selected closing sound has no warning.
- The warning lasts as long as its sound file, measured when the closing sound is picked, like the animation
  durations. `warning_duration` fixes it instead. Without either, for example because the file cannot be measured,
  it lasts 2 seconds.
- Placed doors, that are not part of a train, warn too: when their **redstone signal** goes off or a player
  **closes them by hand**, they stay open while the warning plays and close afterwards. If the signal comes back
  during the warning, they stay open. Clicking the door again during the warning closes it right away.
- Elevators warn too, when they are called to another floor: they wait until the warning is over and the
  doors are closed.

## Sound files

- **Ogg Vorbis** (`.ogg`), as for every Minecraft sound.
- **Mono.** Minecraft only plays mono sounds at the position of the door, quieter with distance. A stereo file
  sounds the same everywhere, as if it played inside the player's head. All built-in door sounds are mono.
- **Start right away.** The sound starts at the same moment as the animation, silence at the start makes it lag.
- **Keep the tail short.** The animation lasts as long as the whole file, a long silent or echoing end makes the
  door slow. Cut it, or fix the duration with `open_duration` / `close_duration`.
- **Typical length**: the built-in sounds are 1.5 to 3 seconds long, a few up to 6. Warnings of about 2 seconds work well, the
  train waits that long before the doors start to close.

## Adding versus replacing

**Adding** a sound under your own namespace, as in the quick start, never interferes with anything. This is the
recommended way.

**Replacing** works too, with Minecraft's normal resource pack rules:

- A pack with `assets/trainutilities/sounds/door_ice_close.ogg` replaces the closing sound of the ICE door.
- A pack with `assets/trainutilities/train_door_sounds/ice.json` replaces the whole ICE definition.

Keep in mind when replacing sound files: a door stores its durations when the sound is picked. Doors that already
use the sound keep the old length until the sound is picked again in the screen. Doors that were never configured
use the door type's built-in default durations, which are fixed numbers and do not follow replaced files either.

## Multiplayer

- The server only stores which sound a door uses. It does not need the resource pack.
- Players who have the pack hear the sound.
- Players without it hear the door type's default sound instead. In their settings screen the sound shows up as a
  question mark with the text "Unknown sound: <key>", and stays selected unless they pick a different one.
- So for a server it is best to distribute the pack as a server resource pack.

## Built-in sounds

These come with Create Train Doors. Their files are in `assets/trainutilities/sounds/`.

| Key | Name | Opening | Closing | Warning |
| --- | --- | --- | --- | --- |
| `trainutilities:standard` | default door sound (vanilla iron door) | 0.35 s (fixed) | 0.35 s (fixed) | – |
| `trainutilities:none` | no sound | – | – | – |
| `trainutilities:ice` | DB ICE door sound | 1.96 s | 2.98 s | 2.55 s |
| `trainutilities:ic2` | DB IC2 door sound | 2.95 s | 3.18 s | 1.81 s |
| `trainutilities:rrx` | Desiro HC door sound | 3.00 s | 3.27 s (animation fixed to 2.75 s) | 2.44 s |
| `trainutilities:flirt` | Stadler Flirt door sound | 2.19 s | 2.94 s | 2.95 s |
| `trainutilities:sw_nyc` | NYC subway door sound | 2.09 s | 2.20 s | – |
| `trainutilities:pkp_ic` | PKP IC door sound | 2.22 s | 2.15 s | 2.00 s |
| `trainutilities:ic` | DB IC door sound | 2.01 s | 2.28 s | 3.22 s |
| `trainutilities:elevator` | elevator door sound | 1.75 s | 1.50 s | – |
| `trainutilities:london_1973_stock` | London 1973 stock door sound | 3.10 s | 3.81 s (animation fixed to 2.8 s) | 2.24 s |
| `trainutilities:london_s7_stock` | London S7 stock door sound | 1.98 s | 2.39 s | 1.86 s |
| `trainutilities:london_overground` | London Overground door sound | 2.16 s | 3.29 s | 2.33 s |
| `trainutilities:railjet` | ÖBB Railjet door sound | 2.06 s | 2.28 s | 3.92 s |
| `trainutilities:sbahn` | S-Bahn door sound | 2.62 s | 2.03 s | 2.88 s |
| `trainutilities:talent` | Talent door sound | 2.46 s | 2.37 s | 2.75 s |
| `trainutilities:caf_urbos_3` | CAF Urbos door sound | 4.00 s | 4.00 s | 3.32 s |
| `trainutilities:subway` | subway door sound | 1.62 s | 1.64 s | – |
| `trainutilities:ice_modern` | modern DB ICE door sound | 2.35 s | 4.04 s | 2.90 s |
| `trainutilities:class_350` | Class 350 door sound | 2.04 s | 3.55 s (animation fixed to 1.8 s) | 3.06 s |
| `trainutilities:class_390` | Class 390 door sound | 2.49 s | 5.54 s (animation fixed to 5 s) | 3.38 s |
| `trainutilities:class_450` | Class 450 door sound | 2.00 s | 1.60 s (animation fixed to 1.0 s) | 3.00 s |
| `trainutilities:1996_stock` | 1996 Stock door sound | 2.15 s | 2.16 s | 1.67 s |
| `trainutilities:integral` | Integral door sound | 4.17 s | 6.13 s (animation fixed to 3 s) | – |
| `trainutilities:br425` | BR 425 door sound | 2.51 s | 3.52 s | 2.54 s |

## Troubleshooting

**The sound is not in the list.** Check the game log for `Skipping invalid door sound definition`. Otherwise check
the path: the file has to be in `assets/<namespace>/train_door_sounds/`, with the folder name exactly like this,
and define at least `open` or `close` to appear in that list (or neither, for a silent sound).

**The preview is silent, and the door plays its default sound instead of mine.** The sound event in `open` /
`close` is not declared in the pack's `sounds.json`, or the `.ogg` file is not where `sounds` points to. Events
the game does not know are skipped on purpose (the door falls back to its default sound rather than staying
silent). A missing file shows up in the log while resources load, as `File ... does not exist, cannot add it to
event ...`.

**It plays, but not from the door.** The file is stereo, convert it to mono.

**The door moves too long or too short.** The animation follows the length of the file, cut silence at its end.
After changing a file, reload the pack (`F3 + T`) and pick the sound again, doors keep the length they had when
the sound was picked.

**The checkbox "Beep before closing" is greyed out.** The selected closing sound has no `warning`, or the warning
was added after the sound was picked: pick the closing sound again.

**No beeping when the train departs.** The warning is turned off for this door, or the closing sound has none. Only
players within 32 blocks of a door get its warning.

**A bell instead of my icon.** The `icon` path is wrong. It is the full texture path including `textures/` and
`.png`.

**"No sound" plays nothing at all.** That is intended, it is the silent sound.
