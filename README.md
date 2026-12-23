# Display Tracker

[Русский](README.ru.md)

A client-side Fabric mod for recording `Item Display` (Display Entity) animations in Minecraft and exporting them to JSON. It is not tied to any specific server, resource pack, or weapon pack: it records standard transform data from any `item_display` in the loaded world.

- Minecraft: **1.21.11**
- Loader: **Fabric**
- Java: **21**
- Mappings: **Yarn**
- Build: **Gradle (Loom)**
- Mod ID: `displaytracker`
- Configuration: **Mod Menu** (optional) + `config/displaytracker.json`

## Features

- Client-side `/displayrec ...` commands
- Track the nearest `item_display`, all `item_display` entities within a radius, or a specific entity by UUID
- Sample every client tick (20 TPS):
  - `translation` (x, y, z)
  - `left_rotation` (x, y, z, w)
  - `scale` (x, y, z)
  - `right_rotation` (x, y, z, w)
- Extra fields: `entity_pos`, `entity_yaw`, `entity_pitch`, plus item/model metadata
- Optional camera data in every sample: `camera_pos`, `camera_rel`, `camera_yaw`, `camera_pitch`
- Optional deduplication of unchanged frames
- JSON export to a configurable output folder (default: `<game>/display-recordings`)
- Handles unloaded/missing entities safely: recording continues and metadata marks when the entity went missing
- Update check against GitHub Releases with an in-game chat notice and a Mod Menu update badge

## Configuration

Open **Mod Menu → Display Tracker → Configure** if Mod Menu is installed. Settings are saved to `config/displaytracker.json`.

| Setting | Default | Description |
| --- | --- | --- |
| Save folder | `display-recordings` | Output folder for recordings and camera reports. Relative paths are resolved against the game directory; absolute paths and `~` are supported. |
| Mod language | `English` | Language for mod messages and the config screen (`English` / `Русский`). |
| Default radius | `6.0` | Default search radius for commands that do not specify one. Range: `0.5`–`256`. |
| Skip unchanged frames | `ON` | Default deduplication state (`dedupe`). |
| Record camera data | `ON` | Include camera fields in recorded samples. |
| Check for updates | `ON` | Check GitHub Releases for a newer mod version on startup and in Mod Menu. |

Mod Menu is optional — without it the mod still works using defaults and its config file is created automatically.

## Commands

- `/displayrec start [name] [radius]` — start recording (default: nearest `item_display`, configured default radius)
- `/displayrec stop` — stop recording and save JSON
- `/displayrec status` — current status, duration, ticks, entities, samples
- `/displayrec list [radius]` — list nearby `item_display` entities
- `/displayrec track nearest [radius]` — track the nearest `item_display`
- `/displayrec track all [radius]` — track all `item_display` entities in radius
- `/displayrec track uuid <uuid>` — track an `item_display` by UUID
- `/displayrec cam nearest [radius]` — show camera position relative to the nearest Item Display
- `/displayrec cam all [radius]` — show camera position relative to all Item Displays in radius
- `/displayrec cam uuid <uuid>` — show camera position relative to a specific Item Display
- `/displayrec cam tracked` — show camera position relative to all tracked displays
- `/displayrec dedupe on|off` — enable/disable deduplication at runtime

The mod is client-side only; no server installation is required.

## Update Check

On startup (and through Mod Menu's update checker when Mod Menu is installed), the mod requests `https://github.com/raizor000/DisplayTracker/releases/latest` and compares the latest release tag with the installed version. If a newer release exists, a one-time chat message with the download link is shown after joining a world; Mod Menu also displays an update badge. No personal data is sent. You can disable the check in the mod settings (`checkForUpdates` in `config/displaytracker.json`).

## Export Format

File: `<save folder>/<name>-<yyyyMMdd-HHmmss>.json` (default folder: `display-recordings/`). Camera reports are saved as `camera-relative-<yyyyMMdd-HHmmss>.txt` in the same output folder.

```json
{
  "format": "display-rec-v1",
  "mc_version": "1.21.11",
  "loader": "fabric",
  "recording_name": "sword_swing",
  "created_at_iso": "2026-12-16T12:34:56Z",
  "tps_assumed": 20,
  "deduplicate_transforms": true,
  "entities": [
    {
      "uuid": "123e4567-e89b-12d3-a456-426614174000",
      "type": "minecraft:item_display",
      "custom_name": "weapon_anim",
      "metadata": {
        "billboard": "FIXED",
        "interpolation_duration": 0,
        "teleport_duration": 0,
        "displayed_item": "minecraft:diamond_sword",
        "item_model": "minecraft:diamond_sword"
      },
      "initial": {
        "tick": 0,
        "time_ms": 0,
        "translation": [0.0, 0.0, 0.0],
        "left_rotation": [0.0, 0.0, 0.0, 1.0],
        "scale": [1.0, 1.0, 1.0],
        "right_rotation": [0.0, 0.0, 0.0, 1.0],
        "entity_pos": [10.5, 65.0, -3.5],
        "entity_yaw": 0.0,
        "entity_pitch": 0.0,
        "camera_pos": [10.5, 66.62, -3.5],
        "camera_rel": [0.0, 1.62, 0.0],
        "camera_yaw": 0.0,
        "camera_pitch": 0.0
      },
      "samples": [
        {
          "tick": 0,
          "time_ms": 0,
          "translation": [0.0, 0.0, 0.0],
          "left_rotation": [0.0, 0.0, 0.0, 1.0],
          "scale": [1.0, 1.0, 1.0],
          "right_rotation": [0.0, 0.0, 0.0, 1.0],
          "entity_pos": [10.5, 65.0, -3.5],
          "entity_yaw": 0.0,
          "entity_pitch": 0.0,
          "camera_pos": [10.5, 66.62, -3.5],
          "camera_rel": [0.0, 1.62, 0.0],
          "camera_yaw": 0.0,
          "camera_pitch": 0.0
        }
      ]
    }
  ]
}
```

## Building

Requirements:
- JDK 21+
- Network access to Fabric/Terraformers Maven repositories

```bash
./gradlew build
```

Output jar: `build/libs/displaytracker-<version>.jar`

## Installation

1. Install Fabric Loader for Minecraft 1.21.11.
2. Install Fabric API.
3. (Optional) Install Mod Menu to configure the mod in-game.
4. Put `displaytracker-<version>.jar` into the `mods` folder.
5. Launch the client.

## Testing In-Game

1. Join a world and summon an `item_display`:
   `/summon minecraft:item_display ~ ~1 ~ {item:{id:"minecraft:diamond_sword",count:1}}`
2. Start recording: `/displayrec start test 8`
3. Play the animation.
4. Stop recording: `/displayrec stop`
5. The JSON file appears in the configured output folder (default: `display-recordings/` inside the game directory).

## glTF / GLB Conversion Notes

- Minecraft axes: +X east, +Y up, +Z south. Axis conversion is usually needed for glTF.
- 1 Minecraft block = 1 meter (1:1 is convenient).
- Sampling rate is 20 ticks/second; time in seconds is `tick / 20.0` or `time_ms / 1000.0`.
- Quaternions use the `[x, y, z, w]` order.
- `translation / left_rotation / scale / right_rotation` are the native Display entity transform.
- `entity_pos / entity_yaw / entity_pitch` are the entity's world position and orientation.
- `camera_pos` is the camera world position; `camera_rel` is `camera_pos - entity_pos`.
- With deduplication enabled, `samples` includes the initial sample and changed frames only.

## Code Structure

- `client/DisplayTrackerClient.java` — client mod entrypoint
- `client/command/DisplayRecCommands.java` — `/displayrec` command registration
- `client/recording/RecordingManager.java` — recording state, sampling, saving
- `client/recording/TrackedEntity.java` — tracked entity state
- `client/model/*` — JSON export models
- `client/util/TransformUtil.java` — transform/metadata reading utilities
- `client/config/*` — config file and language enum
- `client/i18n/Localization.java` — English/Russian mod messages
- `client/gui/DisplayTrackerConfigScreen.java` — in-game config screen
- `client/integration/DisplayTrackerModMenuIntegration.java` — Mod Menu entrypoint and update checker
- `client/update/VersionChecker.java` — GitHub release version check and notification

## License

MIT License. See [LICENSE](LICENSE).
