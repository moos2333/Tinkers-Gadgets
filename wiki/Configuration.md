English | [中文](Configuration-zh)

# Configuration

All options live in `config/tinkersgadgets.cfg`. The file is created on first launch. Changes are read at startup, so restart the game after editing.

## General

| Option | Default | Effect |
|---|---|---|
| `enableBoomerang` | `true` | Boomerang tool and the Clasp part. |
| `enableThrowingKnife` | `true` | Throwing Knife tool and the Grip part. |
| `enableHeatRayGun` | `true` | Heat Ray Gun tool, Fuel Tank and Heat Ray Emitter parts. |
| `enableChainBlade` | `true` | Chain Blade tool and the Chain Link part. |
| `enablePistolSword` | `true` | Pistol Sword tool and the Gun Barrel part. |
| `enableCapacity` | `true` | Capacity modifier. |
| `enableRapid` | `true` | Rapid modifier. |
| `enablePower` | `true` | Power modifier. |
| `enableEfficiency` | `true` | Efficiency modifier. |
| `enableBouncy` | `true` | Bouncy modifier. |

Disabling a tool or modifier also removes its parts or recipes from the guide book, since the book is generated from the live registries.

## Materials

| Option | Default | Effect |
|---|---|---|
| `disabledMaterials` | empty | Material IDs that are not registered at all. Works for both this mod's own materials and patches to existing Tinkers' materials. The guide book lists all valid IDs. |

Example:

```
disabledMaterials = <
    glass,
    nether_quartz
>
```

## Traits

| Option | Default | Effect |
|---|---|---|
| `disabledTraits` | empty | Trait IDs that are never registered, so no material can receive them. The guide book lists all valid IDs. |

Example:

```
disabledTraits = <
    fracture_boomerang,
    bouncing_boomerang
>
```

## Client

| Option | Default | Effect |
|---|---|---|
| `enableModifierOverlays` | `false` | Render the vanilla modifier overlay textures (diamond, sharpness, reinforced, emerald, haste, luck, fiery, beheading, necrotic) on tools. Purely visual and off by default. Requires a restart. |

Overlay textures are drawn from this mod's own assets and do not replace or alter the original Tinkers' Construct textures on other tools.
