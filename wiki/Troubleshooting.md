English | [中文](Troubleshooting-zh)

# Troubleshooting

## How to confirm a file was loaded

Start the game with the log visible and search for these messages from `TinkersGadgets`:

| Message | Meaning |
|---|---|
| `Applied <stat> stats from <file> to <material>` | The file was loaded and the material can now use that part. |
| `Deferring <stat> stats for <material> from <file>` | The material was not registered yet. It is retried once during initialization. If you never see an `Applied` message for it afterwards, the material does not exist. |
| `Overrode <stat> stats from <file> to <material>` | The material already had that stat type; the fields you wrote replaced the old values. |
| `Could not read material JSON <file>: <reason>` | Invalid JSON, missing or out-of-range field, or an unreadable file. No stats from this file were applied. |
| `Invalid material id in file name: <file>` | The file name is not a valid material ID. Use the lowercase Tinkers' ID, e.g. `manyullyn.json`. |
| `Unknown trait id: <id>` | The trait ID in the `traits` array is not registered. The stats were still applied. |
| `Material <id> from <file> is still unknown, skipping` | The material ID does not match any registered material. |

Normal startup with no config files produces none of these messages.

## Common mistakes

**Nothing happened after adding a file.** Restart the game. Files are read at startup only.

**The part still cannot be crafted with that material.** Check that the file is in the correct folder, that the file name is the exact material ID, and that the log says `Applied` (new stats added) or `Overrode` (existing stats overwritten, with only the written fields replaced). If the log says `is still unknown, skipping`, the material ID is not registered.

**A trait from my file does not show up.** Confirm the trait ID is valid (see the list in [Material JSON](Material-JSON)) and not disabled in `disabledTraits`. Traits in a valid file are added even when it overwrites existing stats, as long as that part type does not already have them.

**Modifier overlays are not visible.** They are off by default. Set `enableModifierOverlays = true` under `[client]` in `tinkersgadgets.cfg` and restart. This is a client-side visual option.

**A tool or modifier is missing.** Check the `general` section of `tinkersgadgets.cfg`. Disabling a tool also removes its parts, recipes and guide book entries.

## Reporting a problem

Include the Minecraft version, the mod version, the relevant `tinkersgadgets.cfg`, any JSON files you added, and the full startup log with the messages above.
