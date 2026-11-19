# TP final POO 2 — Path of Exile–style ARPG (Act 1)

A 2D, PoE 1–inspired action RPG built on the Doctrina engine (`src/Engine`).
Scope: core PoE mechanics + Act 1 only.

---

## Decisions (agreed)

| # | Decision | Date |
|---|----------|------|
| D1 | Make a PoE 1–inspired game: inventory, sockets, skill gems (+ supports), classes, skill tree, Act 1 only | 2026-11-16 |
| D2 | Each zone is a separate map; moving between zones goes through a loading screen | 2026-11-16 |
| D3 | **Preset maps**: every zone has one hand-made layout, identical every time you enter it (no procedural generation) | 2026-11-16 |
| D4 | **Instance cache**: zone instances (monsters, loot, chests) are saved to a cache, so returning to a recent zone shows it as you left it | 2026-11-16 |
| D5 | Removed the engine's test games (AlphaViking, AmazingFootprint, BouncingBall, MovingRectangle, UltraTank) and their assets; only `src/Engine` remains | 2026-11-16 |
| D6 | Zone layouts are **1:1 copies of real PoE 1 layouts**: one layout per zone, taken from an actual in-game playthrough. Personal use only, not for sale or distribution | 2026-11-16 |
| D7 | Engine rendering upgrades: 1920×1080 internal resolution, sprite sheets and animations in 8 directions, depth-sorted drawing. Smooth scaling is off by default (`Config.SMOOTH_SCALING`) because it measured ~20 ms per frame on the dev laptop | 2026-11-16 |
| D8 | Movement: **mouse**. A left click sends the character to that point; holding the button keeps it following the cursor. No WASD movement | 2026-11-16 |
| D9 | Teacher's answer on using GGG's models and art: fine as long as nothing is published or sold and it is only used for education | 2026-11-16 |
| D10 | The GitHub repo is private, so the sprites rendered from GGG's models are committed (`resources/poe/`) | 2026-11-16 |
| D11 | No running/sprinting: PoE has none. One movement speed | 2026-11-16 |
| D12 | Map file format: simple text grid, one character per tile (`.` floor, `#` rock, `~` water, `P` spawn, `E` exit), plus a small terrain picture used to paint the ground | 2026-11-16 |
| D13 | Instance cache: keep the last 5 areas, each expires 10 minutes after the player leaves it; towns never reset | 2026-11-16 |
| D14 | Use PoE's real area and monster names (private, education only) | 2026-11-16 |
| D15 | Zones must be textured and decorated (ground textures, objects, debris), not plain | 2026-11-16 |
| D17 | Passive tree = PoE 1's whole main tree from the game files (every node, real names, icons and description text, game art); masteries, ascendancies and jewels left out for now; refunds are free until quests give refund points | 2026-11-17 |
| D16 | Layouts come from one screenshot of the full-screen map overlay per zone; the game's 2D world keeps the overlay's diagonal view (no 45° un-rotation), stretched vertically to match the sprites' camera | 2026-11-16 |

## Open decisions (to settle)

- [ ] How to capture layouts from the game: screenshots of the fully explored map overlay → Python script turns them into a walkable grid (proposed; no memory reading, no input automation)
- [ ] How to capture objects (chests, trees, rocks, decorations): screen-record a full run → script stitches frames into one top-down image of the zone → objects placed on it (template matching for repeated objects + manual placing in Tiled) (proposed)
- [ ] Alternative source for maps and objects (proposed): read the installed game's data files offline (`.arm` / `.tgt` / `.tgr` via a community extractor) to get exact per-tile walkability and object placements, and use one overlay screenshot per zone only to know which tile goes where. Needs a feasibility test on one zone first; PoE 1 must be reinstalled (only a `logs` folder is left on disk)
  - **Feasibility test done 2026-11-16 on Twilight Strand** (second machine, PoE 1 installed via Steam, game closed, read-only, tool: `poe_data_tools` CLI v2.2.1 in `C:\Projects\poe-extract`, outside the repo):
    - Works: file listing, `WorldAreas` / `Topologies` tables (every Act 1 area: name, level, town, waypoint, connections, topology ids), zone graphs (`.tgr`: zone size in tiles, node positions, which edge is cliff / shoreline / stream), room pieces (`.arm`: object and NPC placements with x, y, rotation)
    - Does not give: one finished layout. Twilight Strand has 3 graph variants, and room cells only hold rules (edge and ground types) that the game fills with tiles at generation time. Per-tile walkability sits in binary `.tgm` tile meshes, not converted by the tool
    - Conclusion: use the files for the area graph, zone sizes, room pieces and object placement; the exact walkable shape of one layout still needs an overlay screenshot (or hand drawing over the graph)
- [ ] Whether to use ExileApi + ExileApiMcp (`get_map_image`) to export the walkable grid: works technically, but it reads game memory, which GGG staff say is not allowed (account ban risk; no warning in the tool's README). Gives layout + entities, not decorations or any art. Its own maintainers call it "against the ToS, use at your own risk"; ban reports are mixed (some bans for "Third party software", mostly tied to botting)
- [ ] Character sprites (player classes, monsters): pre-render 3D models to 8-direction sprite sheets (Mixamo + Blender script), or free sprite sets (LPC generator, FLARE art), or captures from the game (proposed: pre-render)
- [ ] Object art from the game's own models (proposed): extract a model + texture from the game files → `.obj` + PNG → Blender → render to 2D sprites from the game's camera angle
  - **Test done 2026-11-16 on one static decoration** (`beach_driftwood_pile_03`): mesh, texture coordinates and colour texture all come out right (checked with a rendered preview, and imported in Blender by the user with the texture showing correctly). Scripts and output in `C:\Projects\poe-extract` (`scripts/fmt_to_obj.py`, `scripts/preview_obj.py`, `models/`), outside the repo
  - **Chest test done 2026-11-16** (`barrel1old`, the old barrel from Twilight Strand): the animated mesh format converts with the same script, as a closed barrel in its rest pose (33 pieces, no skeleton or animation). Checked with a rendered preview only
  - Barrel also imported in Blender by the user, loads correctly
  - Animations (proposed 2026-11-16): skip them for props (closed frame + one hand-made opened/broken frame). For monsters and the player they do matter (walk/attack frames for the sprite sheets): test extracting one monster's skeleton + animation when Phase 4 starts, and compare with the Mixamo route
  - **Decided 2026-11-16: try PoE's own monsters and animations** (user's choice over Mixamo)
  - **Rigged monster test done 2026-11-16** (the Twilight Strand "Drowned" zombie): mesh + 50-bone skeleton + skin weights + texture export to glTF (`scripts/smd_to_gltf.py`, output in `models/zombie`) and import in Blender with a working armature (checked by a headless Blender import + render). The mesh holds 3 variants of every body part on top of each other (`_zombie01/02/03`): keep one of each, hide the rest
  - **Animation test done 2026-11-16**: all 63 zombie animations (walk1–3, run1, attack1–2, idle, flinch, death…, emerge…) unpack and export into the glTF (`scripts/ast_tracks.py`, needs `pyooz` in `C:\Projects\poe-extract\pylibs`). `walk1` and `attack1` checked by rendering frames in headless Blender: poses are right, no broken limbs. `models/zombie/zombie_variant1.gltf` = one variant of each body part; `zombie.gltf` = all three
  - Not checked: the other 61 animations, other monsters (newer skeleton file versions have extra fields), the user opening it in Blender
  - Fixes after the user's first look in Blender (2026-11-16): the export no longer writes the file's packed normals (they decode badly and made the lighting blotchy); `scripts/make_blend.py` builds ready-to-open `.blend` files (one per animation, skeleton hidden, human size, texture packed) in `models/zombie/blend`. User confirmed all animations play correctly
  - **Sprite sheets done 2026-11-16**: `scripts/make_sprites.py` (+ `render_frames.py`) renders an animation from 8 directions in headless Blender into one PNG per animation: 8 rows in `Facing` order (DOWN first), one column per frame, transparent background, plus a `.json` with frame size, frame count, feet position inside a frame and `updatesPerFrame`. Made for the zombie: idle, walk1, run1 (looping), attack1, flinch, death (play once), in `C:\Projects\poe-extract\models\zombie\sprites`
  - Sprite settings are guesses to tune once seen in game: camera 45° above the ground, 80 pixels per metre (zombie about 130 px tall), 1 frame kept out of 3 (10 per second)
  - **Shown in the engine 2026-11-16**: the zombie sheets (idle, walk1, attack1, flinch, death) are in `resources/poe/zombie/` and committed (D10). `run1` was rendered too but is not used (D11); it stays in `C:\Projects\poe-extract\models\zombie\sprites`
  - To tune once seen on screen: zombie size, camera angle, animation speed, walk speed vs. foot sliding
  - Not tested yet: trees, anything that is part of a terrain tile
  - **Player class test done 2026-11-16 (Marauder)**: every class has its own folder in `art/models/characters/` (warrior, hunter, witch, swordsman, templar, trickster, adventurer) with a bare body mesh (`<class>.sm`, no armour), a 50-bone skeleton and 481 animations split by weapon type. The class skeletons are version 12: each animation track head has 4 more bytes (33 instead of 29); `ast_tracks.py` now handles both. Exported to `models/warrior/warrior.gltf`, sheets rendered (idle_unarmed, run_unarmed, attack1_unarmed, flinch_unarmed, death) and copied to `resources/poe/marauder/`. The player in the zone now uses them. The other 6 classes should be the same steps with their own folder and texture
  - These are GGG's art assets: check with the teacher before sprites rendered from them go into the school repo, or keep them out of git
- [ ] Visual style: own 2D sprites placed where PoE's objects are, or the stitched game image itself as the map background

- [ ] Save format for character data

---

## Steps

### Phase 0 — Cleanup
- [x] Remove test games and their assets (D5)
- [x] Commit the cleanup (on `master`, pushed)
- [x] Create the game package `src/Exile/` with `App` + `ExileGame` (extends `Game`). For now it runs `SpriteTestScene`: one zombie moved with the mouse per D8 (Space attack toward the cursor, H flinch, K die, R revive, F full screen, G debug boxes, L reload through the loading screen), on a 4800×3600 ground with the camera following, and eight zombies walking on the spot, one per `Facing`. Classes: `ExileGamePad`, `ActorSprite` (sheet + `.properties` settings, drawn from the feet), `Zombie` (free-angle movement with `double` position, simple states)

### Phase 1 — Engine additions
- [x] `Scene` abstract class: `load()`, `update()`, `draw(Canvas)`, `unload()`
- [x] `SceneManager`: holds the current scene, switches scenes (directly, or through a loading scene with the load on a background thread)
- [x] `LoadingScene`: black screen + message + moving dots, shown while the next scene loads; extend it for a picture or progress bar
- [x] `Camera`: `centerOn`, `setWorldSize` (stops at the world's edges), `apply`/`reset` around world drawing, screen↔world conversion; `Canvas.translate()`
- [x] Mouse wheel (`MouseController.takeWheelRotation`) and `Canvas.drawLine` / `drawArcOutline` (2026-11-17, for the tree screen)
- [x] `MouseController` (`MouseListener` + `MouseMotionListener`), registered with `Game.addMouseController`; position given in game pixels (window scaling and black bars undone by `RenderingEngine.toGamePoint`), then `Camera.toWorldX/Y` for the world position
- [x] Check on screen (user, 2026-11-16): mouse movement in the window and in full screen, camera following and the loading screen all work
- [ ] Free-angle movement / velocity (`double vx, vy`) — `Direction` only has 4 directions. Done in the game's own `Zombie` class (double position, any angle, `Facing.fromVector`); the engine's `MovableActor` is still 4 directions
- [ ] Fix diagonal movement (`ControllableActor.moveWithController` uses `else if`)
- [ ] Collision layers: walls vs. monsters vs. projectiles (today everything in `CollidableRepository` blocks everything)
- [x] Rendering quality: internal resolution 1920×1080 (`Config.GAME_WIDTH/HEIGHT`), window 1280×720 (`Config.WINDOW_WIDTH/HEIGHT`), aspect ratio kept with black bars. `Game.getWidth()/getHeight()` now return the game resolution, not the window size
- [x] Rendering speed: frame buffer created once and reused; `ImageLoader` converts images to the screen's format
- [x] `Canvas` additions: resized drawing, drawing one part of an image, `setOpacity`/`resetOpacity`. Tint is done at load time with `ImageLoader.tint` / `SpriteSheet.tinted`
- [x] `SpriteSheet`, `Animation`, `DirectionalAnimation` + `Facing` (8 directions, one sheet row per direction, DOWN first)
- [x] Depth sorting: `DrawQueue` + `StaticActor.getDepth()` (bottom edge; override if needed)
- [x] Check on screen (user, 2026-11-16, with the zombie test scene): full screen looks right and every key works. In the 1280×720 window the default-size text was unreadable, so `Canvas.setFontSize` was added and the test scene's text is now 28 px. Rule for later UI: text must be about 28 px or more in game pixels to survive the shrink to the window
- [ ] Load sprites per zone (during the loading screen) to keep memory low — scene system is there now. `ActorSprite` loads each sheet once and shares it between monsters, but never frees it yet
- [x] Reusable `Cooldown` class (agent loop, test branch, 2026-11-19)
- [ ] Safe add/remove of actors during the update loop (avoid `ConcurrentModificationException`)

### Phase 2 — Zones: preset maps + instance cache (D2, D3, D4)
- [x] `AreaDefinition` (data): id, name, area level, isTown, hasWaypoint, map name, connections (monster types not yet)
- [x] Act 1 data file `resources/areas/act1.areas` (17 areas, exported from the game's `WorldAreas` table by `export_areas.py`) + `AreaGraph`
- [x] Map file format + loader: `ZoneMap` reads `resources/maps/<name>.map` + `.properties` (walkable test on the tile grid instead of `Blockade`s, exits, player spawn; no monster spawn zones yet)
- [x] Cache parsed map layouts (`ZoneMap.load`, `Terrain.load`, `ZoneObjects.load` each read a zone's files once)
- [x] `AreaInstance`: one live copy of a zone (45 placeholder zombies at random floor tiles, new roll per instance; remembers where the player stood). Loot and chests not yet
- [x] `InstanceCache` per D13 (tested off-screen with a fake clock: same instance after 1 min, new one after 10 min away, 5 kept out of 7 visited, town kept)
- [ ] Zone transitions: exit → loading screen → target area, player placed at the matching entrance. For now standing on the exit only shows "Exit to Lioneye's Watch (not built yet)"; L leaves and re-enters the zone through the cache
- [x] `ZoneScene`: the playable zone (terrain, decorations, monsters, mouse movement with sliding along walls, Space kills monsters in reach toward the cursor, HUD with area name and level). The game now starts in The Twilight Strand
- [x] Textured ground (D15): `Terrain` paints sand / rock / sea from the terrain picture with the game's own textures (`resources/poe/terrain`), in 256 px pieces, only where the camera looks; wet sand near water, dark cliff sides, shallow-to-deep sea
- [x] Decorations (D15): real Twilight Strand objects (planks, driftwood, barrels, boat wreckage, fish, seagulls, nests…) rendered from 6 angles to 152 sprites (`resources/poe/doodads/beach`, `make_doodad_sprites.py` + `render_doodads.py`). Placed by `C:\Projects\poe-extract\scripts\place_doodads.py` (fixed seed) into `resources/maps/twilight_strand.objects`: the game's own hand-made arrangements from the room files (`washed_up3` at the spawn, `town_entrance_exclude` at the exit, cliff/wall arrangements near cliffs; a room used twice is turned half around so it doesn't look copied), plus a light scatter of loose debris with the game's weights (mostly along the shore) and planks in the shallows: 258 objects (was 717 scattered at random, which looked spammed). Arrangement scale and angle (`PIXELS_PER_UNIT = 8.7`, diagonal mapping) are estimates; off-screen renders look natural (no stretching, no piles on top of each other)
- [x] Collision, depth and facing fixes (2026-11-16, after the user's first play):
  - Walls: `Terrain.isSand()` follows the smooth terrain outline instead of 32 px tiles; `ZoneScene.stepToward` glides along walls and objects (tries directions up to 88° off, remembers the side it slid on) and gives up on a clicked point after 45 updates without getting closer. Stops only in real dead ends (V-shaped pockets of the shoreline)
  - Objects: `sprites.txt` has 8 fields (`name;anchorX;anchorY;flat;footX;footY;footRadiusX;footRadiusY`). Solid objects (barrel, boat hulls, boat door) block movement with an ellipse footprint (`Decoration.blocks`, shown with G) and are depth-sorted by the footprint's centre; everything else is flat and always drawn under characters. Monsters don't spawn inside solid objects
  - Facing: `Zombie` turns toward a smoothed heading (`TURN_RATE` 0.15) and only switches facing once the heading is 12° past the middle between two facings (`TURN_MARGIN`), so it no longer flips back and forth along walls or around objects
  - Ambient evening tint (`ambient=14,24,60,70` in the map's `.properties`) is baked into the ground, object and character pictures when they load, not drawn over the screen each frame (the overlay cost ~6.5 ms per frame)
  - Checked off-screen with a harness driving `ZoneScene` with simulated mouse events: spawn walkable, exit reachable from the spawn, glides along walls/around objects, no quick facing reversals, 1.3 ms average per frame (update + draw, a few frames up to ~18 ms when new ground is painted). Not yet checked by the user in the real window
- [ ] Check on screen (user): the Hillock fight (size on screen, speed, damage, when he pulls the sword, the boss bar)
- [ ] Check on screen (user): level up, XP bar, points button, the tree screen (look, zoom steps, dragging, allocating, refunding)
- [ ] Check on screen (user): the zone in the real window (only off-screen renders so far): look, zone size, walking speed, frame rate, and the collision/depth/facing fixes above
- [ ] Known gaps: player uses the Marauder sprites but is still driven by the `Zombie` class (no `Player` class yet); cliffs are painted flat (no height); obstacles inside the zone are painted as rock, not as the real objects; weeds left out (their sprites render white); exits don't lead anywhere yet; zone scale (8 × 11.3 game pixels per overlay pixel) is an estimate
- [x] Pathfinding (2026-11-16): `PathFinder` builds a walkable grid of 24 px cells per zone during loading (a 12 px body fits at the cell centre: terrain + solid objects; ~0.1 s for the Strand) and runs A* (8 directions, no corner cutting, routes straightened). The player follows a route whenever the target is not in a straight line (`Route`); while the button is held the route's end follows the cursor and the way around is kept. Monsters route around obstacles too (searches every 0.5 s, max 3000 cells, at most 2 monster searches per update). Monsters spawn only where their whole body fits. Checked off-screen: 25/25 clicks behind walls reached (0.4 ms per search), 48/48 monsters reached a player behind an obstacle over 6 instances
- [ ] Frame time: update (AI + pathfinding) is ~0.02 ms; the slow frames (p95 ~11 ms, a few 20+ ms) are drawing newly painted ground (one 256 px piece costs ~8–10 ms). Paint ground pieces on a background thread
- [ ] Test with 2–3 zones (strand → town → coast): needs the town and coast maps (two more overlay screenshots)

### Phase 2b — Capture real PoE 1 layouts (D6)
- [x] Capture method settled (D16): overlay screenshot for the layout, game files for area data, textures and object models
- [x] Conversion script `C:\Projects\poe-extract\scripts\overlay_to_map.py`: screenshot → outline + cliffs + obstacles → walkable area, rock, sea → text grid + terrain picture + preview (no un-rotation, D16)
- [ ] Stitching for zones too big for one screenshot
- [x] Test on The Twilight Strand (screenshot `C:\Projects\poe-extract\map_screenshot.png`): 455×300 tiles, spawn and town exit found; checked in the engine off-screen
- [ ] Capture every Act 1 zone; mark exits, waypoint and spawns by hand
- [ ] (proposed) Frame stitcher: video of a run → one full-zone image (feature matching, median blend to erase player/monsters/effects)
- [ ] (proposed) Un-skew the isometric view to top-down and align it with the overlay grid
- [ ] (proposed) Object placement: template matching for repeated objects (chests, urns, barrels), manual placing for the rest, in a Tiled object layer
- [ ] (proposed) Object mapping table: PoE object type → our 2D sprite + behaviour (chest = lootable, tree = blocks, decoration = visual only)

### Phase 3 — Player & combat core
- [x] `Stats` (2026-11-16): every stat in the `Stat` enum (attributes, life/mana/ES and regen, defences, resistances and their caps, damage types, speeds, crit, leech, utility; add more as the tree needs them). Changed only through `Modifier`s (FLAT / INCREASED / MORE, each tagged with a source such as `class`, `level`, `tree:<node>`, `item:<slot>`, removable by source). Totals follow PoE: flat × (1 + sum increased) × each more; attribute bonuses built in (2 Str = 1 life, 5 Str = 1% melee phys, 1 Dex = 2 accuracy, 5 Dex = 1% evasion, 2 Int = 1 mana, 5 Int = 1% ES). Ready for importing every skill tree node as modifiers
- [x] `Player` (extends `Creature`, the renamed `Zombie`) + `CharacterClass` (7 classes with PoE starting attributes; all use the Marauder sprites for now): level, life 38 + 12/level, mana 34 + 6/level, 1.75%/s mana regen, movement speed from the stat. Marauder level 1: 66 life, 47 mana (checked off-screen)
- [x] Experience and levels (2026-11-17): `Experience` reads the game's `ExperienceLevels` table (`resources/tree/experience.txt`, 525 to reach level 2) and `DefaultMonsterStats` (`monster_experience.txt`, 20 for a level 1 monster). A kill gives base x the monster's multiplier (Drowned 90%, from `MonsterVarieties`) x PoE's level difference penalty (safe range 3 + level/16, then ((L+5)/(L+5+d^2.5))^1.5). Each level gives 1 passive point and fills life and mana; "You have reached level N!" shows for 4 s. Checked off-screen: 30 Drowned kills to level 2
- [ ] `Damageable` interface for monsters too. Done for the player: `takeDamage`, death animation, back at the zone's spawn with full life after 3 s ("You have died"); H hurts the player by 20% for testing. Respawn in town once towns exist
- [ ] Player movement and aiming per open decision
- [x] Flasks (life/mana) (2026-11-16): values from the game tables (`Flasks`, `ComponentCharges`): Small Life Flask 70 life over 3 s, 7 of 21 charges; Small Mana Flask 50 mana over 3 s, 6 of 24 charges. Keys 1-5 drink the flask in that slot (not again while it is working); every equipped flask gains 3 charges per kill (estimate). HUD: flasks drawn in the arches of the left frame (empty picture + full picture up to the charge level, glow while working, key number); tooltip shows recovery, charges per use, current charges. Not yet: flask modifiers, utility flasks, instant recovery

### Phase 4 — Monsters
- [x] `Monster` (extends `Creature`) with simple AI (2026-11-16): idle → chase when the player is within 520 px → attack in reach (70 px); the blow lands 55% into the swing and only hits if the player is still within 95 px and in front; 50-update rest between swings; gives up beyond 1100 px. 22 life, 3–6 damage (estimates for a level 1 Drowned). Stunned (flinch, swing interrupted) only by hits of 25%+ of its life; the player only by hits of 20%+. Movement shared with the player through `Ground` (glides along walls/objects; creatures keep 40–46 px apart, no walking through monsters). Player hits land 45% into the swing for 2–6 unarmed damage × melee physical modifiers (`Stats.multiplier`). Checked off-screen: a zombie 400 px away walks up in ~5 s and hits about every 1.7 s; the player kills it in ~6 hits. Only monsters near the screen think
- [x] Hillock, boss of The Twilight Strand (2026-11-17), with his own model and animations from the game files (`art/models/monsters/zombieboss`: 37-bone skeleton, 14 animations; not a scaled zombie). His fight follows the game's `ZombieBoss.act` / `.ot`: he starts unarmed with a sword stuck in his shoulder (a mesh piece), alternates his two punches (attack1 then attack2), pulls the sword out ("extract": the shoulder sword is hidden and `OneHandSwordZombieHeld` is attached to the `R_Weapon` bone) and then uses the sword set (idle, run, 2 sword attacks, death). Blow moments from the game's "contact" events. Table values (`ZombieBossHillockNormal`): 180% life, 101% damage, 1.65 s per attack, 150% experience, 30% bigger. Estimates: 160 life and 5-9 damage (with a guessed unique bonus), pulls the sword at half life (when is not in the files), no flinch while pulling it. Stands 800 px before the town exit (`boss=hillock` in the map's `.properties`), normal monsters keep 700 px away. Drops 4 items. The game's act boss life bar (`ActBossFrame*`, `ActBossHealthBarFill`, `ActBossOrnament`) with his name shows when the player is within 1400 px. Checked off-screen: a level 5 Marauder fight runs walk → 5 punches → extract → 5 sword swings → sword death in 23 s. Not used: his leap slam (only map versions have it), the extract particle effects, music
  - Pipeline additions (in `C:\Projects\poe-extract\scripts`): `smd_to_gltf.py --part-texture` (a part with its own texture) and `--attach` (a held item fixed to a bone), reading of the newer "V3" mesh format (the held sword); `splice_sheets.py` (first frames from one render, the rest from another: the extract with the sword going from shoulder to hand at frame 6); `trim_sheet.py` (crop sheets to what is drawn, keep 1 frame out of N: deaths at 13 frames). Sheets saved with a 256-colour palette (38 MB → 6 MB, no visible change)
  - Memory: a tinted sprite sheet no longer keeps its untinted copy too (halves sprite memory for the Drowned as well); Hillock's sword sheets load on a background thread when the fight starts
- [ ] 3–4 monster types for the first zones
- [x] Packs + rare monsters with modifiers (agent loop, test branch, 2026-11-18)
- [ ] Monster spawning from the map's spawn zones, stored in the `AreaInstance`

### Phase 5 — Skills & gems
- [x] Skill gems (2026-11-16): gems are 1 x 1 items (`ItemBase` gem entries, `GemType` with level 1 values from the game tables SkillGems/GemEffects/GrantedEffects/GrantedEffectsPerLevel/GrantedEffectStatSetsPerLevel; icons from `Art/2DItems/Gems`, skill icons from `Art/2DArt/SkillIcons`). Actives: Heavy Strike (7 mana, 224.3% of base attack damage, 15% less attack speed), Ground Slam (6 mana, 132.3%, 10% less; wedge in front), Fireball (5 mana, 9-14 fire, 0.75 s cast; projectile). Attacks use the main hand weapon (`WeaponTypes` damage and speed; bare hands 2-6 at 1.2/s) and the player's physical/melee/attack speed stats; spells use spell/fire/elemental damage and cast speed. The animation plays at the skill's speed; the effect lands part-way through. Gem level, experience and requirements not yet
- [x] Support gems, Decorator pattern: `Skill` interface, `ActiveSkill`, `SupportedSkill` (abstract decorator, multiplies the mana cost, one subclass per support). Added Fire Damage (x120% cost, 25% of physical as extra fire), Faster Attacks (x110%, 20% more attack speed, attacks only), Multiple Projectiles (x130%, +2 projectiles, 15% less damage, projectiles only), Increased Area of Effect (x130% estimated, 30% increased area, area skills only). A support only applies to active gems linked to it whose tags it supports (`Player.refreshSkills`)
- [ ] More gems: 3 actives + 4 supports so far (add gems = a `GemType` entry + icons; new kinds of skill need a branch in `ZoneScene.release`)
- [x] Skill bar: `SkillBar` with 5 slots (Q W E R T) drawn in the HUD squares of the right frame (game skill icons, key letters, dimmed when mana is short); a socketed active gem goes to the first free slot by itself and leaves when unsocketed. `setKey` / `assign` ready for a key binding screen (not built). Mana is spent per use; holding the key repeats
- [x] Key binding screen (change the key of each skill slot; the game pad must bind the new key) and the 3 top slots (mouse buttons) (agent loop, test branch, 2026-11-19)

- [x] The player is made once (`ExileGame`) and carried between zones; `StartingKit`: Driftwood Club (R-R linked: Heavy Strike + Added Fire Damage), 2 life + 1 mana flask, Plate Vest (R-G-B linked + B) and 5 gems in the bag
- [ ] Skill effects art: projectiles and the slam are placeholder shapes (extract the game's effect textures later)
- [x] Fixes after the user's play test (2026-11-16): active gem icons are now the coloured stone under the gold setting (the game stores them as separate frames: setting / unused / stone); a gem held over a socket highlights that socket green or red by colour; flasks are the liquid under the glass bottle (frames: bottle / cork highlight / liquid), in the HUD the liquid is cut to the charges and the bottle drawn over it
- [x] Repository: `docs/ARCHITECTURE.md` (local guide with Mermaid diagrams: pipeline, engine, game classes, skills Decorator, frame order) is in `.gitignore` like this file. Commits carry no Claude signature (history cleaned and force-pushed on 2026-11-16; saved in the global Claude preferences). A fresh clone was checked to compile (Java 17+) and run; the extraction workspace `C:\Projects\poe-extract` (scripts, tool, extracted data) is not in git: copy `scripts/` into the repo as `tools/` (proposed)

### Phase 6 — Items & loot
- [x] `Item` (base, rarity, name, affixes) + `ItemBase` (14 Act 1 bases with real names, sizes and icons from the `BaseItemTypes`/`ItemVisualIdentity` tables, art from `Art/2DItems`) + `Rarity` (normal/magic/rare, game colours). Uniques not yet
- [ ] Affix tables: `ItemGenerator` has 12 lowest-tier PoE affixes (real names: Hale, Beryl, Heavy, Runner's, of the Brute/Mongoose/Pupil/Whelpling/Inuit/Cloud, of Skill, of Calm) with kinds they roll on; magic 1-2 (one prefix, one suffix, PoE-style name), rare 3-4 (random two-word name). Still to do: tiers by item level, local vs global modifiers (weapon/armour local mods count as global for now), implicits, base stats (damage, armour)
- [x] Item generator + monster drops: 40% chance per killed monster (60% normal, 30% magic, 10% rare)
- [x] Ground labels + pickup: `GroundItem` kept in the `AreaInstance`; PoE-style labels in the rarity colour, tooltip on hover; click a label to walk there and pick it up; clicking the world while holding an item drops it at the feet. PoE-style tooltips (`ItemTooltip`: game header pictures per rarity, kind line, separator, modifiers in blue)

### Phase 7 — UI kit + inventory
- [ ] Basic UI kit: `Panel`, `Button`, `Tooltip`, hover/click hit-testing
- [x] Inventory grid (2026-11-16): `Inventory` (12 × 5 cells, multi-cell items, fills column by column like PoE, `fits`/`place`/`overlapping`), `InventoryPanel` on I with the game's own art (title bar, equipment area, 12x5 grid pieces from `art/uiimages1.txt`: `InventoryPanelUpperBackground`, `InventorySquare`, `12x5_InventoryBorder*`, `PanelTitleBar`, `PanelFrameBottom`) built once into two pictures. PoE-style mouse: click picks up onto the cursor, click puts down (item centred on the cursor, swaps with the one item in the way), green/red preview, name tooltip on hover. Clicks the panel uses don't make the player walk. Items are coloured placeholder boxes with initials until item art exists; T adds a random test item (real PoE base names and sizes, `TestItems`)
- [x] Equipment slots: `EquipmentSlot` (main hand, off hand, helmet, body armour, amulet, 2 rings, gloves, boots, belt, 5 flasks) with each slot frame measured from the game picture; `Equipment` holds one item per slot, adds the item modifiers to the player `Stats` on equip (source `item:<slot>`) and removes them on unequip; a two-handed weapon blocks the off hand (both ways). Double click: bag item to the right slot (what was there goes back to the bag), equipped item back to the bag
- [x] Windows (2026-11-16): `Window` base for panels with the game golden close button (`ButtonCloseNormal/Hover`). Character (C): movable by its title bar, X at the top left. Inventory (I): as in the game (checked against a screenshot), docked to the right side from top to bottom at 0.68 scale with the panel bottom piece (`PanelBottom`) under the grid, not movable, X at the top right, drawn under the HUD. No golden panel border exists in the game files (searched all UI atlases; the user confirmed with a screenshot)
- [x] Character screen (C): `CharacterPanel` from the game pictures (`PanelTitleBar`, `CharacterPanelBackdrop` with name/level bars and the Str/Dex/Int orbs, `PanelFrameBottom`); shows class, level, Str/Dex/Int, life, mana only
- [x] Sockets, colours and links (2026-11-16): `Item.Socket` (colour + gem), links between consecutive sockets, link groups. Gear rolls 1-5 sockets (up to its cell count, max 6; none on jewellery/flasks), colours weighted to Strength (70% red), 40% chance per link. Drawn on items with the game art (`ItemsSocket*`, `ItemsSocketConnection`) in the game layout (zigzag on 2-wide items). Click a socket with a gem to put it in (colour must match, white takes any; swaps), right click to take a gem out; hovering a socketed gem shows its tooltip. Gems drop from monsters (25% of drops)

### Phase 8 — Classes & skill tree
- [ ] 2–3 classes (different base stats, start node, starting gem)
- [x] Skill tree data (2026-11-17, D17): `C:\Projects\poe-extract\scripts\export_passive_tree.py` decodes the game's `passiveskillgraph.psg` (version 3; the extractor's own `dump-trees` fails on it) + `PassiveSkills`/`Stats`/`Characters` tables + the stat description files into `resources/tree/passive_tree.txt`: 2006 nodes (1476 normal, 454 notables, 48 keystones, 21 jewel sockets, 7 class starts), 609 groups, 2335 links. Only nodes connected to a class start are kept (drops league/cluster nodes). Every node has its real English text; 52 common stat ids are turned into `Modifier`s (attributes, life, mana, ES, regen, defences, resistances, damage types, speeds, crit, leech, area, movement, flasks, rarity...). The rest (minions, weapon-specific damage, block, ailments, keystone rules...) show on the node but do nothing yet: the script prints the most common unmapped ones
- [x] Node icons: `export_tree_icons.py` makes 664 icons (32/48/66 px for normal/notable/keystone) in `resources/poe/tree/icons`; `export_tree_art.py` cuts frames, group backgrounds, class start medallions, points bar and tooltip separator from the UI atlas into `resources/poe/ui/tree` (half size)
- [x] `PassiveTree` (data), `PassiveAllocation` (per player: start node, points, taken nodes; a node must touch a taken one; refund only if the rest stays connected; modifiers with source `tree:<id>`), `PassiveTreeScreen` (P or the HUD button): full screen, drag to move, mouse wheel zooms toward the cursor (8 steps, pictures scaled once per step), arcs for links on the same ring like the game, frames in 3 states, unallocated icons darkened. Hovering a far node shows the shortest way to it (blue) and its cost; a click takes the whole way if there are enough points. Tooltip: name, description lines, cost / refund hint. Checked off-screen: Marauder level 12 takes "Born to Fight" (5 points) in 0.2 ms, Strength 32 to 82, life 198 to 239
- [x] Tree screen speed (2026-11-17, after the user saw lag when opening and zooming out): every picture and icon is loaded and scaled to all 8 zoom steps once per game during the zone's loading screen (~1.9 s, `PassiveTreeScreen.preload`), the opening view is drawn then too (`prepare`); the tree is drawn into 512 px tiles kept per zoom step (up to 160) and redrawn only when nodes are taken or refunded; the hovered way is drawn over them; the zone is no longer drawn under the open tree. Measured off-screen: 1-3 ms per frame while moving or zoomed out (was ~9 ms, more when zoomed out), 10-20 ms once the first time a zoom step is seen
- [x] Testing key N: +1 level (with its passive point)
- [ ] Not done: masteries (left out: they need the choice popup), ascendancy trees (Labyrinth is after Act 1), jewels in sockets, refund points, the skill tree line textures (links are plain coloured lines), class start "inactive" art per class (all other classes show the same grey medallion)

### Phase 9 — Act 1 content
- [ ] Build every Act 1 zone map (see `AreaGraph` / wiki reference)
- [ ] Town with NPCs + vendor (reuses inventory UI)
- [ ] Waypoints
- [ ] Simple quests (flags)
- [ ] Bosses (3 main) with attack patterns

### Phase 10 — Persistence & polish
- [ ] Save/load character (stats, items, gems, tree, progress)
- [x] HUD: life/mana globes done (`Hud`) with the game's own art (bottom frame with statues, flask and skill slots, 3-layer orbs) cut from the UI atlas (`art/uiimages1.txt` → `InGame/7,8,9,12.dds`, pieces `MainLeft`, `MainRight`, `OrbLife*`, `OrbMana*`) into `resources/poe/ui/hud`, scaled to 62.5% at load like the real 1080p HUD. Slots are empty art for now; experience bar not added, character menu on C (class, level, Str/Dex/Int, life, mana; the other stats stay internal). Skill bar done. Experience bar (2026-11-17) between the frames with the game's bar art (`ExperienceBarBackground/Fill/Marker`), tooltip with experience and percent on hover; the passive points button (the game's gold "+" button) shows in the square slot left of the flasks with the count while points are unspent and opens the tree. Minimap still to do (agent loop, test branch, 2026-11-19)
- [ ] Sounds + music
- [ ] Balancing pass

---

## Reference
- Act 1 zones & connections: https://www.poewiki.net/wiki/Act_1
- Instances: https://pathofexile.fandom.com/wiki/Instance
- Zone layout thumbnails (110×60 px, by Engineering Eternity; reference only, too small to build maps from): https://github.com/JusKillmeQik/LevelingGuide
- Web search on 2026-11-16 found no full-zone renders or stitched maps of PoE 1 Act 1 zones online
- Game file extractor: https://github.com/adamthedash/poe_data_tools (run with `--patch 1 --steam "<game folder>"` so it reads the local install; game closed)
- Map editor (if we pick Tiled): https://www.mapeditor.org/
