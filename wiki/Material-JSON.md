English | [中文](Material-JSON-zh)

# Material JSON

This mod's six custom parts normally only accept the materials defined by the mod. You can give **any existing Tinkers' Construct material** access to one or more of these parts by dropping a JSON file into the config folder. No new material is created - the existing material simply gains the extra stat type.

No files means no change at all. This also works for materials already supported by the mod. Files are read once at startup; restarting is required after adding, editing or removing them.

## Folder layout

```
config/tinkersgadgets/materials/
├── clasp/<material_id>.json
├── grip/<material_id>.json
├── fuel_tank/<material_id>.json
├── heat_ray_emitter/<material_id>.json
├── chain/<material_id>.json
└── barrel/<material_id>.json
```

The **folder name decides which part** is adapted. The **file name (without `.json`) is the material ID**, for example `manyullyn.json`. Only `.json` files are read; other files in these folders are ignored.

You only need the folders and files for the parts you want to change. Nothing is generated or overwritten.

## File contents

Each file contains the stat values for that one part, plus an optional `traits` list. Fields are specific to the folder and can be omitted to keep the material's current value (or the code default if it has none):

| Folder | Part | Fields |
|---|---|---|
| `clasp` | Clasp | none (use `{}` or only `traits`) |
| `grip` | Grip | none (use `{}` or only `traits`) |
| `fuel_tank` | Fuel Tank | `maxFuel`, `heatCapacity`, `efficiency` |
| `heat_ray_emitter` | Heat Ray Emitter | `chargeTime`, `power` |
| `chain` | Chain Link | `maxBounces`, `bounceRange`, `ammoBonus`, `speedRate`, `comboBonus` |
| `barrel` | Gun Barrel | `ammoBonus`, `rangedDamage`, `durabilityBonus` |

Values are validated. Unknown fields are ignored; an out-of-range value makes that file fail with a log warning, and no stats from it are applied. All fields are optional.

| Folder | Field | Valid range |
|---|---|---|
| `fuel_tank` | `maxFuel` | 1 to 1000000 |
| `fuel_tank` | `heatCapacity` | 1 to 100000 |
| `fuel_tank` | `efficiency` | 0.01 to 3.0 |
| `heat_ray_emitter` | `chargeTime` | 0.5 to 3600.0 |
| `heat_ray_emitter` | `power` | 0.001 to 100.0 |
| `chain` | `maxBounces` | 1 to 10 |
| `chain` | `bounceRange` | 1.0 to 6.0 |
| `chain` | `ammoBonus` | -999 to 999 |
| `chain` | `speedRate` | -0.99 to 1.0 |
| `chain` | `comboBonus` | -0.09 to 0.1 |
| `barrel` | `ammoBonus` | -5 to 10 |
| `barrel` | `rangedDamage` | 0.01 to 10.0 |
| `barrel` | `durabilityBonus` | 0 to 9999 |

A value inside its range is always used exactly as written.

Examples:

```json
// config/tinkersgadgets/materials/fuel_tank/manyullyn.json
{
  "maxFuel": 15000,
  "heatCapacity": 20,
  "efficiency": 1.4
}
```

A material that already has that stat type can be tuned by writing only the fields to change. Here only the efficiency is replaced; capacity and heat tolerance keep their current values:

```json
// config/tinkersgadgets/materials/fuel_tank/iron.json
{
  "efficiency": 1.4
}
```

```json
// config/tinkersgadgets/materials/clasp/manyullyn.json
{
  "traits": ["inertia_throwingknife"]
}
```

```json
// config/tinkersgadgets/materials/grip/manyullyn.json
{}
```

Every folder accepts an optional `traits` array alongside its stat fields. Use the trait's registered ID, for example `inertia_throwingknife` from this mod or `superheat` from Tinkers' Construct. The guide book shows trait display names rather than IDs; all trait IDs registered by this mod are listed below. A wrong ID is reported in the log without affecting the stats:

```json
// config/tinkersgadgets/materials/chain/cobalt.json
{
  "maxBounces": 5,
  "traits": ["kinetic_boomerang", "superheat"]
}
```

Unknown IDs are skipped with a warning, duplicates are removed, and a trait already present on that part type is not added again. Disabled traits from the config are ignored. To add traits without changing stats, use an empty object with a `traits` array, or `{}` by itself to only grant the part.

Trait IDs registered by this mod (Tinkers' Construct trait IDs such as `superheat` also work):

| Trait ID | Name |
|---|---|
| `boomerang_piercing` | Piercing |
| `bouncing_boomerang` | Bouncing |
| `fracture_boomerang` | Fracture |
| `collection_boomerang` | Collection |
| `interact_boomerang` | Interactive |
| `deflect_boomerang` | Deflect |
| `shatter_boomerang` | Shatter |
| `kinetic_boomerang` | Kinetic |
| `rebound_throwingknife` | Rebound |
| `echo_throwingknife` | Echo |
| `pulse_throwingknife` | Pulse |
| `guidance_throwingknife` | Guidance |
| `trauma_throwingknife` | Trauma |
| `inertia_throwingknife` | Inertia |
| `sniping_throwingknife` | Sniping |
| `vortex_throwingknife` | Vortex |
| `ebb_chainblade` | Ebb |
| `swift_sweep_chainblade` | Swift Sweep |
| `execute_chainblade` | Execute |
| `reap_chainblade` | Reap |
| `improved_pistol_sword` | Improved |
| `pressurized_heatraygun` | Pressurized |
| `temper_heatraygun` | Temper |
| `condensation_heatraygun` | Condensation |
| `focus_heatraygun` | Focus |
| `burst_heatraygun` | Resonance |
| `refraction_heatraygun` | Refraction |
| `scatter_heatraygun` | Scatter |
| `wildfire_heatraygun` | Wildfire |
| `steady_heatraygun` | Steady |
| `converge_heatraygun` | Converge |
| `reclaim_heatraygun` | Reclaim |
| `diffraction_heatraygun` | Diffraction |
| `recirculate_heatraygun` | Recirculate |
| `conduction` | Conduction |

## Rules

- **Override.** If the material already has stats for that part, only the fields you write are replaced; omitted fields keep their current values. Traits are still added where missing.
- **The material must already exist.** A material ID that is not registered yet is retried once during initialization; if still unknown, the file is skipped with a warning. This covers addons that register materials late.
- **Config wins.** Material and trait IDs listed in `disabledMaterials` / `disabledTraits` are ignored.
- **No hot reload.** Adding or changing a file needs a game restart.

See [Troubleshooting](Troubleshooting) for how to confirm a file was applied.
