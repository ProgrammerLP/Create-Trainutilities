# 4.0.0-beta.2
This is a beta, please back up your world before updating. Server and players both need this version.

## New Features
- Placed doors opened by hand close on their own after 9 seconds, like doors on trains already did.
- Doors on trains and elevators can be configured without disassembling, sneak and right click them like placed doors.
- Create's clipboard copies and pastes door settings on trains and elevators too.
- Sneak and right click with Create's wrench opens the door settings everywhere, also on trains for doors in Steam 'n' Rails' special mode.
- Automatic closing can be turned off per door in its settings screen, for placed doors, trains and elevators.

## Changes
- Doors on trains and elevators beep before they close on their own.
- Create's wrench no longer picks up placed train doors when sneaking, it opens their settings instead.
- The door settings screen shows fewer sounds at once if it would not fit on the screen.
- API: extended `TrainDoorBuilder` and the partial model registration.

## Fixes
- 1.21.1: The addon documentation named the wrong folders for tags and loot tables.

# 4.0.0-beta.1
This is a beta, please back up your world before updating.

- The platform blocks and noise walls were removed and disappear from existing worlds. If you use them, also install Create: Station Essentials, which has them.
- The API for addons may still change during the beta.

## New Features
- Every door has its own opening and closing sound, chosen in a new settings screen (sneak and right click a door).
- The door animation takes exactly as long as its sound.
- Doors beep before they close, on trains, elevators and placed doors, also when closed by hand, and this can be turned off per door.
- Trains and elevators wait until all their doors are closed before they leave.
- Door settings can be copied to other doors with Create's clipboard.
- Resource packs can add their own door sounds, see DOOR_SOUNDS.md on GitHub.
- Other mods can add their own train doors with the new API, see ADDONS.md on GitHub.
- New door sounds for the BR 425 and the Integral, and many existing sounds were re-recorded.
- Moving doors are rendered with Flywheel, which removes the lag spikes of trains with many doors.
- 1.21.1: Platform screen doors right in front of a stopping train door open and close with it.

## Changes
- The mod is now called Create Train Doors, the mod id stays the same so worlds keep working.
- Existing doors start with the default sound of their door type.
- The platform blocks and noise walls were removed, they live on in Create: Station Essentials.
- Both creative tabs were merged into one.
- Doors sound like metal when placed or broken, the spruce door like wood.
- 1.21.1: DragonLib is no longer needed.

## Fixes
- Trains no longer leave before their doors are closed.
- Elevator doors no longer open and close again when the elevator turns around or arrives.
- Placed doors no longer play the vanilla iron door sound as well.
- The S-Bahn Cologne door drops its item again when it is broken.
- The selection outline no longer cuts through the middle of a door.
- 1.21.1: Doors with tinted glass no longer hide water and ice behind them.
