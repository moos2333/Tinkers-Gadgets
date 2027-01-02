# Changelog

All notable changes to this mod are documented here.
This project adheres to the [KeepAChangelog Convention](https://keepachangelog.com/en/1.1.0/).

## [0.7.45] - Unreleased

### Changed
- Changed the glass heat ray emitter trait from Focus to Diffraction, while the glass fuel tank keeps Focus.
- Changed the redstone fuel tank trait from Resonance to Pulse, while Resonance remains on the redstone gun barrel.
- Cobalt heat ray emitters now grant Recirculate instead of Diffraction, refunding half of the shot's fuel cost when a shot misses every target.
- Fuel reloading now picks the fuel source that best fits the remaining tank capacity instead of always consuming the first burnable stack in the inventory.
- Wildfire now only triggers when a ray damages a target that was already on fire, spreading twice to nearby enemies with diminishing damage and never hitting the same target twice in one attack.
- Streamlined guide book tool pages so detail pages cover only key mechanics and limits beyond the overview summaries, omitting pages with no further practical information.

### Fixed
- Chain blade stat tooltips now use localized labels with proper value placeholders, fixing doubled signs on negative values and missing color resets.

## [0.7.44] - 2027-01-01

### Changed
- Heat ray beams now originate from the held gun position toward the crosshair target point instead of the shooter's eyes, keeping aim aligned while clearing the crosshair line in first person and third person.
- Shortened heat ray muzzle fade and removed segment start offsets so beams and bounce segments connect cleanly from their origins.
- Rewrote tool descriptions in the Tool Station and guide book to accurately explain charge and release rules, reload behavior, sweep costs, and melee ammo gathering with consistent input terms.
- Expanded the guide book pistol sword entry with ammo color names and the melee and ranged effects of each ammo type.
- Added concise overview summaries to the guide book tool introduction pages and kept full descriptions on the following detail pages.

### Fixed
- Boomerang throwing now respects its own cooldown tracker, matching the cooldown indicator shown on the item.
- Auto-targeting attacks (pistol sword shots and bursts, chain blade throws, sweeps, and bounces) no longer target or damage the owner's tamed mobs, and now ignore non-attackable targets.
- Chain blade charge rewards on return now also apply when the throwing weapon is held in the off hand.
- Fixed heat ray guns and throwing knives occasionally firing an unintended extra shot after auto-release when right-click is released around the charge boundary.
- Scatter rays on heat ray guns now originate from the shooter instead of the last bounce point when combined with bounce rays.
- Corrected trait descriptions for Rebound, Conduction, Condensation, Pulse, and Temper, and unified italic taglines and line-ending punctuation across trait and guide book pages.
- Fixed guide book material examples to use the correct material names, updated the referenced TiC book title, and removed duplicate part-name keys from book language files.
- Guide book tool pages now paginate their full descriptions onto following text pages instead of silently cutting off text beyond the overview box.

## [0.7.43] - 2027-01-01

### Changed
- Heat ray beams now render through the vanilla particle pipeline instead of a world-last overlay hook, keeping the same shape, colors and timing while remaining visible with OptiFine shader packs enabled.

## [0.7.42] - 2026-12-31

### Changed
- Heat ray beams now brighten smoothly over a short distance from the muzzle instead of starting at full brightness, reducing first-person crosshair glare without dimming reflected or linked segments.
- Diffraction now expands only the hit area without widening the rendered beam.
- Shortened the maximum fuel capacity label in material stats, and simplified the Steady trait description.

### Fixed
- Heat rays no longer set targets on fire or play hit sounds when their attack is blocked, and main beams now ignore tamed animals owned by the shooter and entities that cannot be attacked with items.
- Guide book pages now accurately describe pistol sword reload materials and modifier scaling, with clearer chain blade sweep instructions.
- Overheated heat ray guns now display full heat and remaining cooldown time on tooltips instead of zero heat, stat percentages match part stat pages without rounding errors, and capacity and rapid modifier tooltips match their actual effects.
- Boomerang split targeting and bounce auto-targeting now ignore armor stands and entities that cannot be attacked with items, and only auto-target players allowed by spectator and PvP rules.

## [0.7.41] - 2026-12-31

### Changed
- Heat ray gun beams now render as continuous glowing rays with an incandescent core and warm halo instead of flame particle trails, and muzzle and impact flame particles have been removed.
- Converge beams deal reduced damage per segment, so hitting a target on multiple beams at crossing points no longer spikes burst damage excessively.

### Fixed
- Refraction rays now stop when absorbed by a hit target instead of continuing behind it to bounce off a wall.

## [0.7.40] - 2026-12-30

### Added
- Iron fuel tanks grant the Steady trait: the heat ray gun's overheat lockout is shortened.
- Iron heat ray emitters grant the Converge trait: heat rays weave into two interleaved beams that repeatedly cross ahead of the crosshair.
- Cobalt fuel tanks grant the Reclaim trait: killing a target with the heat ray gun recovers fuel based on its maximum health, without exceeding the fuel cost of that shot.
- Cobalt heat ray emitters grant the Diffraction trait: continuous firing widens the beam and expands its hit area, which gradually narrows after firing stops.

### Fixed
- Pistol sword piercing rounds, dragon's breath ignition, and chain blade sweeps now respect PvP settings, team friendly-fire rules, and spectator status.
- Pistol sword melee no longer consumes loaded ammo effects or triggers lifesteal, splash damage, or effects when the main hit is blocked.
- Split boomerang shards no longer count against the maximum number of active boomerangs, so throwing another boomerang is not blocked after a split.
- The Temper trait's empowered shot after overheating is no longer lost when a shot misses or fails to fire due to lack of fuel.
- A chain blade now properly receives charge from hits even when the player moves it from their hand to their inventory before it finishes flying.

## [0.7.39] - 2026-12-29

### Changed
- Loading furnace fuel into the heat ray gun now returns the emptied container, such as an empty bucket for a lava bucket.
- The heat ray gun's description text has been streamlined.
- Chinese wording, punctuation, and operation wording have been polished, and the Rapid and Efficiency modifiers received new Chinese names.

### Fixed
- Ray splash and homing effects no longer hit spectators or other players when PvP is disabled.

## [0.7.38] - 2026-12-28

### Added
- Blue slime emitters grant the Refraction trait: heat rays bounce off blocks once.
- Green slime emitters grant the Scatter trait: each shot fans out into several rays, with reduced damage per ray.
- Magma slime emitters grant the Wildfire trait: rays additionally strike the nearest nearby target after a hit.

### Fixed
- Passive target selection no longer attacks the shooter's own tamed animals.

## [0.7.37] - 2026-12-27

### Added
- Brick chain links grant the Reap trait: chain blade sweeps restore some charge for each target killed.

## [0.7.36] - 2026-12-26

### Added
- Nether brick chain links grant the Execute trait: sweeping attacks deal more damage, far more against low-health targets.
- Brick chain links can now be used for the chain blade.

## [0.7.35] - 2026-12-25

### Added
- Iron chain links grant the Swift Sweep trait, and chain blade sweeps recover faster with it.

### Changed
- Pistol sword and chain blade damage now fully matches their attack stat panel.

## [0.7.34] - 2026-12-24

### Added
- Iron gun barrels grant the Improved trait, and pistol sword normal shots deal extra base damage with it.

### Changed
- The Capacity modifier now grants two extra pistol sword ammo per level.
- Chain blade sweeps now happen twice as often.

## [0.7.33] - 2026-12-23

### Added
- The pistol sword gains frost bullets and dragon breath bullets, reloaded with snowballs and fire charges alongside gunpowder. Frost bullets deal extra damage to fire-immune targets and chill the next melee attack, while dragon breath bullets pierce and ignite every target along the shot path and set the next melee attack on fire.
- The pistol sword now emits muzzle flash and impact particles that match the loaded bullet type.

### Changed
- The ender pearl gun barrel now grants a smaller ranged damage bonus.

### Fixed
- Pistol sword shots now hit enemies in the order they actually stand along the aim.

## [0.7.32] - 2026-12-22

### Added
- The boomerang, chain blade, and heat ray gun now show the knockback modifier overlay.
- The chain blade now shows the webbed modifier overlay.
- The throwing knife now shows the smite modifier overlay.

## [0.7.31] - 2026-12-21

### Added
- Ender pearls can now be used for the gun barrel, with Enderference and Resonance.
- More modifier overlays are now adapted: the throwing knife shows knockback and spiderbane, the heat ray gun, boomerang, and chain blade show spiderbane, and the pistol sword shows knockback.

## [0.7.30] - 2026-12-20

### Added
- Ender pearls can now be used for the heat ray emitter, with Enderference.
- Ender pearls can now be used for the fuel tank, with Resonance.
- The pistol sword now shows the spiderbane and webbed modifier overlays from Tinkers' Construct.

## [0.7.29] - 2026-12-19

### Changed
- Swapped the cobalt and magma slime chain link traits: cobalt chain links now grant Kinetic, while magma slime chain links grant Ebb.

### Added
- Ender pearls can now be used for the chain link, with Enderference and the Resonance trait that splashes damage to nearby enemies on every hit.

## [0.7.28] - 2026-12-18

### Added
- Glass can now be used for the heat ray emitter, a fast-charging alternative to iron with the Focus trait.
- Prismarine crystals can now be used for the chain link. Its Vortex trait pulls nearby enemies toward every hit.

## [0.7.27] - 2026-12-17

### Fixed
- Chain blades no longer lose their charged hits when the world unloads them, such as on logout or chunk transitions.

## [0.7.26] - 2026-12-16

### Added
- The Pistol Sword can now be reloaded manually: sneak-right-click loads bullets, consuming gunpowder plus iron nuggets, spider eyes, or prismarine shards (one pair per bullet).

### Changed
- Polished the tool descriptions in the guide book.

### Fixed
- The heat ray gun no longer puffs smoke at the muzzle when firing normally.

## [0.7.25] - 2026-12-15

### Changed
- The magma slime heat ray emitter now charges 25% faster, with its power bonus reduced from +50% to +40%.

### Added
- Nether quartz can now be used for the heat ray emitter. It inherits the slow, hard-hitting role the magma slime emitter gave up, and its Trauma trait rewards consecutive hits on the same target.

## [0.7.24] - 2026-12-15

### Changed
- The magma slime fuel tank now has the Conduction trait again.

## [0.7.23] - 2026-12-14

### Changed
- The Bouncy modifier now grants the boomerang 3 wall bounces per level (3/6/9), instead of a base bounce plus 2 per level.
- The Conduction trait is now a general-purpose trait: it no longer adds extra heat to the heat ray gun, and its max damage bonus is +50% on all tools.

### Removed
- Removed the Enduring trait. Existing tools that had it simply lose it, with no side effects.

## [0.7.22] - 2026-12-14

### Changed
- The heat ray beam now ends at the last enemy it hits instead of continuing behind them.

## [0.7.21] - 2026-12-13

### Changed
- The piercing trait now works on the heat ray gun, piercing through up to three extra enemies with each hit dealing less damage.
- The popped chorus heat ray emitter now uses the piercing trait, and the echo trait has moved to the new popped chorus fuel tank part.
- Redrew the slime series heat ray emitter part textures.

## [0.7.20] - 2026-12-12

### Changed
- Green and blue slime can now be used for the heat ray emitter, adding two early-game emitter options with distinct stat trade-offs.
- Prismarine crystal and nether brick gun barrels deal more damage than before.

### Fixed
- The guide book's first page now counts all five modifiers instead of four.

## [0.7.19] - 2026-12-12

### Changed
- Custom fuel tank materials now accept efficiencies from 1% to 300%, up from 10% to 200%.
- Chain link materials can now use negative ammo bonuses down to -999, lowering a tool's durability to a minimum of 1.

### Fixed
- Custom chain materials now apply their exact configured combo bonus, including negative values, instead of having large penalties reduced.

## [0.7.18] - 2026-12-11

### Fixed
- The heat ray gun no longer loses its damage when a dead body is in its path, it now hits the first living target beyond the corpse.

## [0.7.17] - 2026-12-11

### Fixed
- Material JSON files now accept the exact lowest value of a field, such as an efficiency of 0.1, which was refused before.
- Material JSON values outside the range the game can actually use are now reported in the log instead of being silently adjusted to something else.
- The heat ray gun now shows its real fire rate, so a Rapid upgrade that the gun cannot fully use is no longer counted as if it were always active.

## [0.7.16] - 2026-12-09

### Fixed
- Boomerangs and chain blades left in unloaded chunks count towards the limit on how many can be in flight at once again, so that limit no longer resets when you travel away and come back.

## [0.7.15] - 2026-12-08

### Fixed
- Chain blades now follow their bounce path on screen, so the blade you see tracks the enemies it is actually hitting.
- Boomerangs now show the correct flight path when the Piercing, Fracture or Bouncy trait activates, instead of appearing to turn back early.

## [0.7.14] - 2026-12-07

### Fixed
- Knives spawned by the Rebound trait no longer deal damage again after a chunk reload.
- Chain blades no longer vanish visually after a chunk reload while they are still in flight.
- The Deflect trait's ricochet is now decided by the server, so a deflected projectile no longer bounces twice or drifts off course.

## [0.7.13] - 2026-12-07

### Changed
- JSON material files can now override stats already assigned to a material. Omitted fields keep the material's current values, or the code defaults when the material has none.

## [0.7.12] - 2026-12-06

### Added
- Existing Tinkers' Construct materials can now be used for this mod's parts through JSON files in `config/tinkersgadgets/materials/`. The folder picks the part (`clasp`, `grip`, `fuel_tank`, `heat_ray_emitter`, `chain`, `barrel`) and the file name picks the material, for example `fuel_tank/manyullyn.json`:
  ```json
  {"maxFuel": 15000, "heatCapacity": 20, "efficiency": 1.4}
  ```
  Materials already supported by this mod are never overwritten, and with no files present the game is unchanged. Restart after adding files.

## [0.7.11] - 2026-12-06

### Changed
- The magma slime fuel tank no longer grants the Conduction trait, and its fuel efficiency has been raised slightly.

## [0.7.10] - 2026-12-05

### Added
- Modifier overlay textures (diamond, sharpness, fiery and more) can now be rendered on the tools. Disabled by default; enable the client config option "enableModifierOverlays" (requires a restart) to turn them on.
- A new Bouncy modifier (slime balls) can be applied to Boomerangs and Chain Blades. On the Boomerang it grants wall ricochets, +1 for every 10 slime balls up to 7; on the Chain Blade it increases bounce range by 0.5 per level, with +1 max bounce at the third level.
- Magma slime can now be used for the heat ray gun's fuel tank, granting high fuel efficiency and heat tolerance.

## [0.7.9] - 2026-12-05

### Changed
- The Burst trait's splash damage has been increased from 25% to 33% of the original hit.
- Boomerangs now return to their owner immediately upon touching them in flight.

### Fixed
- The Burst splash no longer damages the shooter's own pets or armor stands, and now respects PvP settings and spectator players.
- The Vortex pull no longer drags the shooter's own pets into the fight.

## [0.7.8] - 2026-12-04

### Fixed
- Boomerangs with the Bouncing trait no longer repeatedly strike an entity they are merely overlapping with; only the entity a bounce was actively redirected toward can be hit again.
- Guided throwing knives no longer home in on targets they cannot damage, such as other players with PvP disabled or their owner's pets.
- The heat ray gun's ray now always hits the entity closest along the beam instead of the one closest to the shooter, and its overheat state no longer gets stuck when changing dimensions.
- Chain blades no longer bounce toward their owner's tamed pets.
- Projectile hit sounds are no longer played twice for everyone nearby.
- Fully charging a throwing knife now reliably releases the throw on screen as well.
- The pistol sword's follow-up melee bonus is no longer applied to shots fired from the offhand, where it could never be consumed; pierce ammo now deals its full damage when the target is still invulnerable from a recent hit, matching the melee path.
- Shatter respects block protection events, and the heat ray gun no longer consumes fuel items in creative mode.
- Thrown boomerangs, shards and chain blades keep their shooter identity through a chunk save/reload, so shards now fly back instead of disappearing.

### Changed
- The heat ray gun's ray damage formula has been corrected: the beam now deals twice the tool's listed attack damage, and the damage bonus from attack modifiers such as quartz and diamond is now scaled at the gun's normal damage potential instead of the previous inflated value.
- The guide book's crafting page now shows the connector part with its correct iron tint.
- Kinetic stacks now build up for offhand throws as well.

## [0.7.7] - 2026-12-03

### Fixed
- Fuel tank and heat ray emitter stat percentages now round correctly instead of truncating, so displayed values match the actual bonus (a glass fuel tank now reads -20% instead of -19%, a stone emitter -100% instead of -99%).

### Changed
- The disabledMaterials config option now also applies to patched materials (slime, blueslime, magma slime), matching its documented behavior.
- Reduced redundant processing for Shatter tools and chain blade rendering.

## [0.7.6] - Unreleased

### Fixed
- Boomerangs, shards, chain blades and guided throwing knives now simulate their flight on the client as well as the server, so they visibly turn back at max range and curve onto their target on screen instead of flying straight while the server decides otherwise. Bouncing chain blades also sync each bounce direction to the client.
- Thrown projectiles now survive a chunk save/reload: flight state, the weapon stack, hit counters and combo charge are persisted, and the shooter is re-resolved on load, so a boomerang that outlives a reload still comes home and can refund its ammo.
- Returning projectiles no longer chase a shooter who changed dimensions; they give up after a short grace period instead of flying at stale coordinates forever.
- Conduction's offhand support actually works now. The offhand slot was misidentified (the inventory ticks pass slot 0 for it, never 40), so heat stacks only ever accumulated while the tool was held in the main hand.
- The Heat Ray Gun no longer stays stuck in its use animation after an auto-fired full charge; the use is now released on both sides.
- Reload particles no longer render twice for the reloading player (server broadcast + local spawn).
- Projectiles thrown in another dimension no longer count against (or get pruned from) a tool's active-projectile limit by the wrong world.

### Changed
- The guide book is now craftable with a slime block instead of a tool part when the connector is disabled in the config.
- Entity network IDs moved to a distinctive block (4711+) so they cannot collide with other addons that hardcode low IDs.
- Defensive clamps against malformed material JSON: fuel efficiency, attack speed and throw speed can no longer produce zero, infinite or negative fuel costs and cooldowns.

## [0.7.5] - Unreleased

### Fixed
- The redstone connector again grants both the Interact and Pulse traits as intended. A cleanup mistake in 0.7.4 dropped Interact from it.
- Deflect no longer re-deflects the same projectile every tick while it lingers nearby, which caused erratic motion. Incoming projectiles are now deflected exactly once.
- Vortex no longer pulls dead entities or armor stands.
- Boomerangs with Interact now respect block-protection events from other mods, and no longer consume their single block interaction on blocks that don't react.
- Kinetic stacks earned mid-flight now contribute to the damage of the current throw instead of only taking effect on the next one.
- Temper no longer loses its stored bonus when an attack fails to connect (invulnerability frames, invulnerable or creative targets); the bonus is kept until an attack actually lands.

## [0.7.4] - 2026-11-29

### Changed
- Internal cleanup. No gameplay changes.

## [0.7.3] - 2026-11-27

### Changed
- Stat tooltips no longer tint their label text gray; labels use the standard text color while value colors are unchanged.

### Fixed
- A boomerang shard or chain blade whose way back was permanently blocked (wall, piston, sealed room) could linger forever, silently blocking that tool's next throw. Returning projectiles now give up after a generous grace period; chain blades refund their accumulated combo charge on despawn and the weapon itself never leaves the player's inventory.

## [0.7.2] - 2026-11-27

### Changed
- When another Tinkers' addon already registers a material with the same ID, its material is now adopted instead of being dropped: the mod's part stats and traits are grafted onto the existing material, so this mod's parts stay available alongside it.
- The `disabledTraits` config option now prevents the listed traits from being registered at all instead of merely withholding them from materials. Behavior for worlds and existing tools is unchanged.

## [0.7.1] - 2026-11-25

### Changed
- Material registration was consolidated into a single declarative table. All part stats now go through `TinkerRegistry.addMaterialStats` (fires `StatRegisterEvent`, refuses to silently overwrite registrations from other mods, and patches to existing Tinkers' materials only fill in missing stats). Part items no longer carry their own material whitelists - acceptance now derives from the registered stats alone. Gameplay data is unchanged.

### Fixed
- A boomerang thrown into water without the Fins modifier stalled a few blocks in and hung motionless, then despawned after half a minute and was lost together with the ammo it consumed. The boomerang now turns back the moment it loses way, crawling back to its owner. With Fins it still cruises through water at full speed.

## [0.7.0] - 2026-11-24

### Added
- `Gadgets & Gizmos` / `奇械图鉴`, the addon's own guide book. Crafted shapelessly from a book and a Connector of any material (NBT-insensitive, so every material works with a single recipe), it covers the mod's tools, modifiers and per-part material tables, with bilingual `en_us` and `zh_cn` text.
- Four chapters in the book, all generated from the live Tinkers' registries at open time rather than duplicated as JSON: an introduction, tools (part lists derived from each tool's build components), modifiers, and material tables laid out like the vanilla arrow shaft pages - one icon overview (split across pages when needed) plus three materials per page, with each material's traits hoverable for their description.

### Changed
- The whole book now follows the voice of Materials and You: two-sentence tool blurbs that state what the tool is and which part decides what, modifier pages that pair a one-line summary with a bare-numbers Effects list, and an introduction written as a preface instead of a feature list.
- Copy is sized to the boxes Mantle actually draws - tool blurb 172x50, modifier prose 162x50, effect bullets 96px wide - so nothing is cut off mid-sentence. Chinese pages keep Latin names and ASCII spaces out of running text: the book's line wrapper restarts at every space, which is why "Tinkers' Gadgets" used to break over three lines in the middle of a sentence.
- Introduction paragraphs are separated with the `paragraph` flag instead of empty lines, so they read as paragraphs rather than one block.
- Book-only copy lives in the book's own language files and falls back to the modifier tooltip for locales that have not been written yet.
- The book is a completely separate `BookData` with its own resource repository, so Materials and You is never touched, extended or re-transformed.
- Nothing is parsed until the book is first opened: registering it only adds a reload-aware registry entry, keeping constant overhead at zero.

### Fixed
- Every part had its material overview page twice. `ContentPageIconList.getPagesNeededForItemCount` already creates and appends the pages it returns, so adding them again duplicated each one; the transformer now links the pages the helper made.

## [0.6.61] - 2026-11-22

### Fixed
- A boomerang restored from NBT without a live shooter could crash the server when Fracture triggered its split. The split now aborts safely when no shooter is present.

## [0.6.60] - 2026-11-21

### Fixed
- The per-item throw limit never actually held. Active projectiles were keyed by an object-identity string inside a weak map, so every entry could be reclaimed by any garbage collection and the limit silently stopped applying. Tools now carry a persistent id, so a boomerang holds 1 active projectile per capacity level and a chain blade exactly 1, independently of any other copy of the same tool.
- Boomerangs and chain blades left behind in another dimension, unloaded together with their chunk, or lost across a save reload could keep occupying their per-tool active projectile slot and block further throws. Active slots are now checked against the world's live entity registry, so stale entries are discarded.
- The chain blade's chain line left a doubled line width behind in the GL state, affecting every line rendered afterwards. It is now reset.

### Removed
- Leftover `Return Damage` localisation entries. The effect has long been part of the boomerang entity itself.
- Unused imports and the empty, never-enabled Mixin configuration file.

## [0.6.59] - 2026-11-20

### Fixed
- Chain blade sweep cooldown was persisted as an absolute wall-clock timestamp, so a clock adjustment or a client/server clock mismatch could leave the weapon locked out for an arbitrary amount of time. It is now stored as a world-tick deadline, consistent with every other cooldown in the mod. Legacy epoch values are tolerated.
- Boomerangs and chain blades left behind in another dimension, or lost across a save reload, could keep occupying their per-tool active projectile slot and block further throws. Entries belonging to a different world are now discarded.
- Heat ray gun overheat smoke was never visible to any client: it was emitted on the server through an API that only notifies client-side world listeners. It is now dispatched as a server particle broadcast, collapsing eight per-particle calls into a single packet.

### Changed
- Nearest-target selection for boomerang bounces and chain blade re-targeting now uses a single pass instead of two full stream traversals or a full list sort. Behaviour is unchanged.
