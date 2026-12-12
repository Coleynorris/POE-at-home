# TP final POO 2 — Path of Exile–style ARPG (Act 1)

A 2D, PoE 1–inspired action RPG built on the Doctrina engine (`src/Engine`).
Scope: core PoE mechanics + Act 1 only.

---

## How to read this plan (rewritten 2026-11-19)

- **One to-do = one line** `- [ ] <ID> <title>` followed by indented lines: **Game** (what PoE 1 does),
  **Values** (exact numbers with their source), **Matches when** (what the reviewers check in screenshots
  and in `notes.txt`), **Needs** (items that must be done first). One item = one agent-loop run.
  The loop ticks a line by the text at its start, so never rename an ID.
- **Tags in the title.** `[USER]` = needs the user (a screenshot from the real game, or a look at the real
  window): the planner skips it. `[ART]` = needs the Blender pipeline in `C:\Projects\poe-extract\scripts`
  (allowed; GAME_DATA.md lists the scripts). `[BLOCKED: ODn]` = waits for that open decision.
- **Sources.** `T:<table> r<N>` = row index `_row` printed by `lookup.py` for
  `C:\Projects\poe-extract\out\tables\data\<table>` (tools/agent-loop/GAME_DATA.md). `W:<Page>` =
  `https://www.poewiki.net/wiki/<Page>` (same page name on `https://pathofexile.fandom.com/wiki/`; the
  Fandom API was the one read on 2026-11-19). `UI:<Piece> WxH` = a piece of the UI atlas
  (`out\ui\uiimages1.txt`), size in atlas pixels; the project draws HUD art at 62.5 % and side panels at 68 %.
- **UNVERIFIED** = not found in the tables and not checked against a real screenshot. The spec's reference
  file must repeat the mark, and the reviewers judge it from gameplay pictures. Game data beats the wiki.
- **Screen positions** are in game pixels on 1920×1080, origin at the top left. No table gives UI layout, so
  every position is UNVERIFIED unless it says "measured"; real pictures on this PC:
  `C:\Projects\poe-extract\HUD screenshot.png`, `C:\Projects\poe-extract\inventory.png`.
- **Playable classes: Marauder and Witch** (the ones with sprites; the other five are G09-G13). Class-dependent
  values are given for the Marauder, with the row range for the other classes.
- Tables added to the dump on 2026-11-19 (so `lookup.py` reads them): quest, queststates, questrewards,
  questrewardoffers, questitems, queststaticrewards, questflags, miniqueststates, npcs, npctalk,
  npctextaudio, npcshop, npcshopsets, monsterresistances, gameconstants, currencyitems, itemclasses,
  armourtypes, shieldtypes, componentattributerequirements, characterstartstates, characterstartstateset,
  itemexperienceperlevel, itemexperiencetypes, gemtags, buffdefinitions, music, areatransitioninfo, stackables.

### Shared rules (many items use them)

**R1 Monster numbers.** For a monster of `monstervarieties` row V in an area of level L
(`defaultmonsterstats` row L−1):
- life = `MonsterLife[L]` × `LifeMultiplier`/100 × rarity (magic ×2.48, rare ×4.90, unique ×7.98:
  T:mods `MonsterMagic2` / `MonsterRare2` / `MonsterUnique2` r4121);
- damage of one hit = `Damage[L]` × `DamageMultiplier`/100 × rarity (magic ×1.30, rare ×1.50, unique ×1.70:
  `MonsterMagic5` / `MonsterRare5` / `MonsterUnique5` r4124), rolled ± `DamageSpread` % (T:monstertypes);
- one attack lasts `AttackSpeed` ms; experience = `Experience[L]` × `ExperienceMultiplier`/100 × rarity
  (magic ×3.5, rare ×8.5, unique ×5.5: `MonsterUnique1` r4120);
- reach = `MaximumAttackDistance` game units. 1 unit ≈ 8.7 px (the project's `PIXELS_PER_UNIT`; the Drowned's
  8 units = the 70 px reach already in `Monster`). **UNVERIFIED** scale;
- `MovementSpeed`: unit unknown. Keep the Drowned (8) at its present px/s and scale the others by
  `MovementSpeed`/8. **UNVERIFIED**, check walking speed against gameplay video;
- armour and evasion: `monstertypes.Armour` / `.Evasion` read as a percentage of the level's `Armour` /
  `Evasion` column. **UNVERIFIED** reading.

| L | Damage | Evasion | Accuracy | Life | XP | Armour |
|---|---|---|---|---|---|---|
| 1 | 4.99 | 67 | 14 | 22 | 20 | 16 |
| 2 | 5.56 | 86 | 15 | 26 | 20 | 23 |
| 3 | 6.16 | 104 | 15 | 31 | 25 | 30 |
| 4 | 6.81 | 124 | 16 | 36 | 38 | 39 |
| 5 | 7.5 | 144 | 17 | 42 | 51 | 48 |
| 6 | 8.23 | 166 | 18 | 48 | 67 | 59 |
| 7 | 9.0 | 188 | 19 | 55 | 88 | 71 |
| 8 | 9.82 | 211 | 20 | 62 | 113 | 84 |
| 9 | 10.7 | 234 | 21 | 70 | 141 | 99 |
| 10 | 11.62 | 259 | 23 | 78 | 173 | 115 |
| 11 | 12.6 | 285 | 24 | 87 | 211 | 133 |
| 12 | 13.64 | 311 | 25 | 97 | 250 | 152 |
| 13 | 14.74 | 339 | 26 | 107 | 297 | 174 |

(T:defaultmonsterstats rows 0–12.) Total experience to reach a level (T:experiencelevels rows 1–13):
2: 525, 3: 1 760, 4: 3 781, 5: 7 184, 6: 12 186, 7: 19 324, 8: 29 377, 9: 43 181, 10: 61 693, 11: 85 990,
12: 117 506, 13: 157 384, 14: 207 736.

**R2 Combat formulas** (wiki, not in the tables):
- chance to hit = clamp(1.25 × accuracy / (accuracy + (evasion / 5)^0.9), 5 %, 100 %) (W:Accuracy);
- armour: physical hit reduced by armour / (armour + 5 × raw damage) (W:Armour); cap 90 % **UNVERIFIED**;
- stun: chance % = 200 × damage / target's maximum life; 20 % or less = no stun; 100 % at half the life in one
  hit; melee physical damage counts ×1.25; a stun lasts 350 ms (W:Stun);
- player: +2 accuracy per level and per Dexterity point (W:Accuracy); life 38 + 12/level, mana 34 + 6/level
  (T:characters r0: `BaseMaxLife` 38, `BaseMaxMana` 34; per-level values W:Life, W:Mana).

**R3 Capture rule for every item.** Each item adds its capture scenario(s) to `CaptureScenarios`; the
scenario writes the checked numbers to `notes.txt`; the older scenarios still run without a new exception and
the average frame time does not get worse by more than 1 ms.

**R4 Act 1 areas** (T:worldareas rows 4–20; pack ids are T:monsterpacks `Id`, row in brackets):

| Area (id, row) | Level | Waypoint | Leads to | Packs (min–max monsters) | Unique monsters (T:monstervarieties row) |
|---|---|---|---|---|---|
| The Twilight Strand (`1_1_1`, r5) | 1 | no | town | `Act1-ZombieDrownedStrand` [0] 1–3; `Act1-SandspitterStrand` [1] 1–3 | Hillock r1193 |
| Lioneye's Watch (`1_1_town`, r4) | town | yes | Strand, Coast | none | none |
| The Coast (`1_1_2`, r6) | 2 | yes | town, Mud Flats, Tidal Island | `Act1-CoastCrabs` [2] 2–4 (+ 80 % one large crab); `Act1-ZombieDrowned` [3] 3–4; `Act1-SandspitterEmerge` [4] 3–4; placed: `1_1_2-cannibalfire` [637] 2–4, `1_1_2-bosspack` [638] 6–8 | Fire Fury r2927 |
| The Tidal Island (`1_1_2a`, r7) | 3 | no | Coast | [2], [3]; `Act1-WaterElementalTidalCoast` [6] 1–3; `Act1-Cannibal` [8] 3–4; placed: [635] 1–3, [636] 4–7 | Hailrake r2969 |
| The Mud Flats (`1_1_3`, r8) | 4 | no | Coast, Submerged Passage, Fetid Pool | `Act1-WaterElementalTidal` [5] 1–3; `Act1-ZombieMiredEmerge` [7] 2–4; `Act1-Rhoa` [9] 2–4; `Act1-RhoaBig` [10] 1–2; `Act1-ZombieMired` [11] 3–5; placed: nest pack [640] 3–4, [641] 3–6 | Oozeback Bloom r484 |
| The Fetid Pool (`1_1_3a`, r9) | 5 | no | Mud Flats | [11]; `Act1-RhoaSkeleton` [12] 3–4; `Act1-SkeletonMelee` [13] 2–6; `Act1-SkeletonBow` [14] 2–5; placed [639] 6–8 | Kadavrus the Defiler r448 |
| The Submerged Passage (`1_1_4_1`, r11) | 5 | yes | Mud Flats, Ledge, Flooded Depths | [5], [11], [13]; `Act1-Spawn` [19] 3–8; `Act1-ShieldCrab2` [20] 2–4; `Act1-SpawnTiny` [21] 5–14; `Act1-WaterElementalSubmerged` [22] 2–4 | Brood Princess r544 |
| The Flooded Depths (`1_1_4_0`, r10) | 6 | no | Submerged Passage | [5], [11], [13]; `Act1-Spawn4` [16] 3–8; `Act1-ShieldCrabTempestShieldCharge` [17] 2–4; `Act1-Squid2` [18] 2–4; placed [642] 6 | The Dweller of the Deep r521 + r560 |
| The Ledge (`1_1_5`, r12) | 6 | yes | Submerged Passage, Climb | `Act1-SkeletonBowLedge` [15] 2–4; `Act1-SkeletonMelee4` [23] 2–4; `Act1-CannibalLedge` [24] 1–3; `Act1-GoatmanLeapSlamLedge` [25] 2–4; `Act1-KiwethSeagull` [27] 2–4; each 10 % + one Grinning Totem; placed [643], [644] | Kuduku, the False God r1083; (The Faun r281: league content, left out) |
| The Climb (`1_1_6`, r13) | 7 | yes | Ledge, Lower Prison | `Act1-GoatmanLeapSlamClimb` [26] 2–4; `Act1-GoatmanShamanFireball` [28] 2–3; `Act1-SkeletonBowBurningArrow` [29] 2–4; `Act1-CorpseWheel` [30] / `…Emerge` [31] 2–4; placed [645], [646] | Ironpoint the Forsaken r580 |
| The Lower Prison (`1_1_7_1`, r14) | 8 | yes | Climb, Upper Prison | `Act1-SkeletonMelee3Lower` [32] 2–4; `Act1-SkeletonBowLightning` [34] 2–3; `Act1-PrisonStalker` [35] 3–4; `Act1-ZombiePrisonLower` [36] 2–4; `Act1-PrisonSpider` [38] 2–5; [32], [34], [36] each + one Diabolist; placed [647] | Chatters r577 |
| The Upper Prison (`1_1_7_2`, r15), with The Warden's Quarters and The Warden's Chambers | 9 | no | Lower Prison, Prisoner's Gate | `Act1-SkeletonMelee3Upper` [33] 2–3; [35]; `Act1-ZombiePrisonUpper` [37] 2–4; [38]; `Act1-SkeletonBowPuncture` [39] 2–4; `Act1-SkeletonCasterCold` [40] 2–4; `Act1-SkeletonCasterLightning` [41] 2–4; placed [648], [649] | Sawbones r450; Brutus, Lord Incarcerator r156 |
| Prisoner's Gate (`1_1_8`, r16) | 10 | yes | Upper Prison, Ship Graveyard, (Act 2 `1_2_9`, blocked) | `Act1-Hellion2` [42] 2–6; `Act1-GoatmanLightningLeapSlam` [43] 2–5; `Act1-GoatmanShamanLightning` [44] 2–3; `Act1-SandspitterEmergeClimb` [45] 3–4; placed [650], [651] | Ungulath r308; The Burning Menace r376 |
| The Ship Graveyard (`1_1_9`, r17) | 11 | yes | Prisoner's Gate, Cave, Cavern of Wrath | `Act1-RhoaBigPale` [46] 2–4; `Act1-ZombieTar` [47] 3–7; `Act1-GhostPirateChampion` [48] 2–5; `Act1-WaterElementalColdSnap` [49] 2–5; `Act1-SpawnEmerge` [50] 5–12 | Captain Fairgraves r571 |
| The Ship Graveyard Cave (`1_1_9a`, r18) | 12 | no | Ship Graveyard | [47]; `Act1-GhostPirateBlackFlickerStrike` [51] 3–6; `Act1-WaterElementalWaterNova` [52] 2–4; `Act1-GhostPirateBlackBow` [53] 3–5; `Act1-Spawn2` [54] 6–12; `Act1-ShieldCrab1VulnerabilityCurse` [55] 3–6 | Stranglecharm r1132 |
| The Cavern of Wrath (`1_1_11_1`, r19) | 12 | yes | Ship Graveyard, Cavern of Anger | [18], [19], [53], [55]; `Act1-GhostPirateBlackManaBurn` [56] 3–6; `Act1-SeaWitchScreech` [57] 3–5; `Act1-CrabCoastCavern` [58] 5–12; placed [652] | Amarissa, Daughter of Merveil r538 |
| The Cavern of Anger (`1_1_11_2`, r20), with Merveil's Lair | 13 | no | Cavern of Wrath, (Act 2 `1_2_1`) | [57]; `Act1-SeaWitchSpawn` [59] 3–5; `Act1-SpawnCavern` [60] 6–11; `Act1-SeaWitchSpawnExploding` [61] 3–5; `Act1-SpawnKamikaze` [62] 6–11; `Act1-SandSpitterLightningCavern` [63] 3–6; `Act1-ParasiticSquid` [64] 3–6; placed [653], [654] | Ambrosia r536; Merveil, the Siren r169; Merveil, the Twisted r171 |

"Placed" packs have spawn weight 0 in the table: the game puts them at fixed spots (boss rooms, nests). Left
out on purpose: the `Augury_…` and `…_Deepwater` layouts, `1_1_4_1-JellyPack` [3003] (Atlas invaders) and the
`MapBossTrappedInEssence` area mod of the Flooded Depths: league content. The project is the base game only, no
league content (user, 2026-11-19).

**R5 Act 1 quests** (T:quest rows 0–8; the journal texts are T:queststates rows 0–72, in table order):

| Quest (id) | Type | Given / finished | Reward (T:questrewards rows; Marauder = `Metadata/Characters/Str/Str`) |
|---|---|---|---|
| Enemy at the Gate (`a1q1`) | main | kill Hillock / Tarkleigh | 1 of Ground Slam, Molten Strike, Shield Crush (r13–15; all classes r0–35) |
| Mercy Mission (`a1q5`) | optional | Nessa, then Bestel / Nessa | 1 of Medium Life Flask, Medium Mana Flask, Quicksilver Flask, item level 4 (r535–537), then 1 of Chance to Bleed, Momentum, Ancestral Call Support (`a1q5b`, r550–552; all classes r538–581) |
| Breaking Some Eggs (`a1q4`) | main | Mud Flats glyph wall / Tarkleigh | 1 of Decoy Totem, Steelskin, Vigilant Strike, Crushing Fist (r47–50; all r36–69), then Shield Charge (`a1q4b`, r73; all r70–81) |
| A Dirty Job (`a1q8`) | optional | Tarkleigh / Tarkleigh | Book of Regrets = 2 passive refund points (r686; T:baseitemtypes r1511) |
| The Dweller of the Deep (`a1q7`) | optional | Tarkleigh (after `a1q4`) / Tarkleigh | Book of Skill = 1 passive point (r675; T:baseitemtypes r1510) |
| The Caged Brute (`a1q2`) | main | entering the Lower Prison / Nessa, then Tarkleigh | Nessa on finding the prison (`a1q2b`): 1 of Faster Attacks, Melee Splash, Added Fire Damage, Lifetap, Flamewood Support (r95–99; all r82–125). Tarkleigh after Brutus (`a1q2`): 1 of Leap Slam, Vitality, Enduring Cry, Intimidating Cry (r158–161; all r148–188) |
| The Marooned Mariner (`a1q6`) | optional | Captain Fairgraves / Bestel | Book of Skill = 1 passive point (r682; T:baseitemtypes r1509) |
| The Siren's Cadence (`a1q3`) | main | Nessa / Nessa | on finding the caverns: 1 of Infernal Blow, Static Strike, Holy Sweep, Sunder, Chain Hook, Earthshatter, Volcanic Fissure (r209–215; all r189–245) |
| The Way Forward (`a1q9`) | main | Tarkleigh / Bestel | Book of Skill (r683). It is finished in Act 2 (the Western Forest), so it stays open in an Act 1 only game |

`a1q2b` also lists body armours of item level 8 (rows 127–147, e.g. Plate Vest for the Marauder) with other
flags than the gems: league content, left out (base game only, user 2026-11-19). "Prisoner of Fate"
(Navali, W:Act_1) and "The Lord's Labyrinth" are not part of this plan.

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
| D18 | Item sockets always show in the inventory and equipment slots, not only on hover (a deliberate change from the game; reviewers must not flag it). The HUD text uses Java's Dialog font, not the serif stand-in for Fontin (user found it closer) | 2026-11-30 |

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

### Status of the open decisions above, with a recommendation (added 2026-11-19)

| # | Decision | Status | Recommendation |
|---|----------|--------|----------------|
| OD1 | Layouts from overlay screenshots | settled in practice by D16 and the Phase 2b conversion script | close it: it is D16 |
| OD2 | Objects from a screen recording, stitched | open; not needed so far (Twilight Strand objects came from the game's room files) | drop it; keep `place_doodads.py` from the room files |
| OD3 | Game files as the source for maps and objects | tested; the conclusion in the text is the method in use | close it with that conclusion |
| OD4 | ExileApi (memory reading) | open | no: GAME_DATA.md already forbids reading the running game |
| OD5 | Character sprites | the text says "Decided 2026-11-16: try PoE's own monsters and animations" and it works (Drowned, Hillock, Marauder) | record it as a decision; every `[ART]` item below assumes it |
| OD6 | Object art from the game's models | works for props (driftwood, barrel) | record it as a decision |
| OD7 | Visual style | in practice: own rendered sprites on a painted ground (D15) | close it that way |
| OD8 | Save format for character data | **decided 2026-11-20 (user): a very basic JSON file** | one basic JSON file per character in the user's home folder, written when entering the town and on exit |

### New open decisions (found while checking the plan against the real Act 1)

- [ ] OD9 Zones without a layout. Only The Twilight Strand has a map. D6/D16 need one overlay screenshot per
  zone from the real game, which only the user can take (16 captures, items `Z..-CAP`). Recommendation:
  capture in play order, the town and The Coast first; meanwhile the loop builds everything that can be
  shown in The Twilight Strand or in a panel (phases A to G).
- [x] OD10 Vendor prices: gold or barter. **Decided 2026-11-19: gold.** The installed game has Gold (T:currencyitems r1730, stack 50 000),
  gold price tables (`goldbasetypeprices`, `goldpricefromitemlevel`, `goldmodprices`, not dumped yet) and
  Bestel's menu has "Gamble for Items" and "Respecialisation" (T:npctalk r77, r79). The wiki's vendor page
  still shows the older barter prices (W:Vendor: a Scroll of Wisdom for a normal item of level 0–6…).
  **UNVERIFIED** which one Nessa and Tarkleigh use in the installed version. Recommendation: follow the
  installed game (gold) if the user confirms it with one screenshot of Tarkleigh's shop; else barter.
  Settled by the user's screenshot (`C:\Projects\poe-extract\tarkleigh_shop.png`, 2560x1440): the inventory shows a gold
  count (coin icon, "70") under the equipment, and the shop has no barter prices on its items. Use the gold
  price tables (dump `goldbasetypeprices`, `goldpricefromitemlevel`, `goldmodprices` first).
- [x] OD11 Which classes can be played. **Decided 2026-11-19 (user): Marauder only until Act 1 is finished.** **Changed 2026-11-29 (user): all seven classes, item G07, now first after the playtest bugs.** All 7 exist in `CharacterClass` but only the Marauder has sprites.
  The real game has a class choice screen. Recommendation: Marauder only until Act 1 is complete, then one
  `[ART]` item per extra class (the pipeline is known to work for all 7 folders).
- [ ] OD12 The end of the act. In the real game the exit of Merveil's Lair leads to The Southern Forest
  (Act 2, `1_2_1`). Recommendation: an "Act 1 complete" screen, then back to Lioneye's Watch; the road from
  Prisoner's Gate to Act 2 (`1_2_9`) stays blocked, as it is in the real game until Act 2.
- [ ] OD13 Wiki or installed version when they differ. Examples: the Marauder's first quest gems (table:
  Ground Slam, Molten Strike, Shield Crush), flask values, the 3.15 Act 1 monster changes. GAME_DATA.md says
  the game data wins. Recommendation: keep that rule and note the wiki value in the reference file.

---

## Priority order (the planner follows it; scope set by the user 2026-11-20, widened 2026-12-09)

**Current scope: all of Act 1** (user, 2026-12-09; until then it was The Twilight Strand and Lioneye's
Watch only). The Coast to Merveil's Lair (Z02-Z16 with their `Mxx`, `Bxx` and `Qxx` items), T01 and the
Siren's Cadence gems (F14, F15) are in the list below (step 11). The planner stops (writes no spec) when
nothing below is left that it can start.

A zone's `Zxx-CAP` item waits for the user (the overlay screenshot). Until it is done, the zone's
`Zxx-MAP` can't start, but its `[ART]` and monster items that don't need the map can (art comes from
the game files, and a monster can be shown in The Twilight Strand first).

The planner takes the first unchecked item of this list that doesn't wait for the user. If that item
**Needs** something not done yet, the needed item comes first, wherever it is in the steps, unless it is
paused.

**Refactor round (added 2026-12-08).** After every 10 accepted features the loop tells the planner that a
refactor round is due, and the planner writes a refactor spec for RF01 (under "Steps", Phase RF) before
the next feature of this list. RF01 is not in the list below on purpose: it is never finished, and the
loop still stops when the list is done.

First of all, before every item below (user, 2026-12-05): QA09 (invisible walls), even though the
QA items otherwise wait for 1–9.
0. Playtest bugs first (user, 2026-11-29): C11, C10, C12.
1. The other classes (user, 2026-11-29; 2026-12-03): G08, G09, G10, G11, G12, G13, before everything
   below; only each class's start gems (rule above G08).
2. Real game art for totems and skill effects (user, 2026-12-01): F18, T02, F19, F20.
3. The town: M01, Z01-MAP (from `C:\Projects\poe-extract\captures\1_1_town\overlay_1.png`), Z01-NPC.
4. The Strand: C01, C02, C09.
5. Town systems: D06, D07, D08, D09, D10, D11, D12.
6. Items: E02, E03, E04, E05, E06.
7. Gems from the act's quests and Nessa's shop: F04, F06, F07, F08, F09, F10, F11, F12, F13, F16, F17.
8. Screens: G01, G02, G03, G04, G05, G06.
9. Saving, sound and checks: S01 (a basic JSON file, OD8), S02, S03, S04.
10. QA against the real game, only once 1–9 are all done (user, 2026-11-27): QA01, QA02, QA03, QA04,
    QA05, QA06, QA07, QA08.
11. The rest of Act 1 (user, 2026-12-09), zone by zone in play order: T01, G14 (doors and waypoint on both maps), then
    The Coast: Z02-CAP, Z02-MAP, M02, M03, M04, M05, M06, B10;
    The Tidal Island: Z03-CAP, Z03-MAP, M07, M08, B11;
    The Mud Flats: Z04-CAP, Z04-MAP, M09, M10, B12, Q01;
    The Fetid Pool: Z05-CAP, Z05-MAP, M11, M12, M13, B13;
    The Submerged Passage: Z06-CAP, Z06-MAP, M14, M15;
    The Flooded Depths: Z07-CAP, Z07-MAP, B14;
    The Ledge: Z08-CAP, Z08-MAP, M16, M17, B15;
    The Climb: Z09-CAP, Z09-MAP, M18, M19;
    The Lower Prison: Z10-CAP, Z10-MAP, M20, M21;
    The Upper Prison: Z11-CAP, Z11-MAP, M22, B16;
    Prisoner's Gate: Z12-CAP, Z12-MAP, M23, M24;
    The Ship Graveyard: Z13-CAP, Z13-MAP, M25, M26;
    The Ship Graveyard Cave: Z14-CAP, Z14-MAP, B17;
    The Cavern of Wrath: Z15-CAP, Z15-MAP, M27, M28;
    The Cavern of Anger and Merveil's Lair: Z16-CAP, Z16-MAP, B18, B19;
    the Siren's Cadence gems: F14, F15.
    When these are done the loop stops.

## Steps (to do)

Build order: A → B → C → D → E → F → G can all be done now (The Twilight Strand, or a panel opened by a
capture scenario). Phase Z needs the user's captures (OD9) and the `[ART]` items.

### Phase RF — Keeping the code clean (one round every 10 features)

- [ ] RF01 Refactor round: one clear clean-up of the code after every 10 accepted features (never ticked:
  each round adds a "Done so far" line)
  - Rules: `docs/STRUCTURE.md` (where each kind of code goes, what is not allowed).
  - Pick from: the longest of the classes that file lists as not to grow; code written twice or more since
    the last round; the open code-quality lines of `tools/agent-loop/BACKLOG.md`. One round is one move
    ("split X out of Y", "one base class for A, B and C"), small enough for one session.
  - Matches when: the old scenarios of the touched area give the same notes (`smoke.ps1 -Baseline`), the
    unit tests pass, the named class is shorter or the repeated code exists once, and nothing plays or
    looks different.
  - Done so far (2026-12-08, by hand, branch `refactor/fable`): capture scenarios out of the game into
    `test/scenarios`; `ZoneScene` split (`PlayerCombat`, `ZoneRenderer`, `ZoneInput`, `ZonePortals`,
    `ZoneExits`, `GroundLabels`); `PlayerCombat` split (`MovementSkills`, `HolyArmaments`, `ThrownWeapons`);
    `SkillEffects` split by family (`AilmentLooks`, `BuffEffects`, `CrushEffects`, `FlamewoodEffects`,
    `HallowEffects`, `HolyStrikeEffects`, `StrikeHitEffects`, `ThrowEffects`);
    one `SkillBehaviour` class per kind of skill; `CombatLog`; `Ailment` classes; `ParticleArt`;
    sub-packages; unit tests.
  - Next candidates (2026-12-08): the rest of `SkillEffects` (2,250 lines: projectiles and arrows, molten
    balls, leap / charge / warcry plays, marks and numbers; then one small interface for a family, so its
    `update` and `draw` loop over them);
    `PlayerCombat.useSkillFromBar` (its refusals and its per-skill starts into the `SkillBehaviour` classes);
    removing the old-look switches `exile.flatCliffs` and `exile.invisibleWalls` with the "before" halves of
    the scenarios of specs 039 and 115;
    `Terrain` (painting apart from the walkable ground); `InventoryPanel`; `BuffArt`; the `*Art` classes
    not yet on `ParticleArt` (`GroundSlamArt`, `DecoyTotemArt`, `HeavyStrikeArt`, `AilmentArt`); the NPC
    and container code still in `ZoneScene`.
  - Done so far (agent loop, 2026-12-10): spec 126-refactor-molten-effects, Move Molten Strike's balls, hits and landings out of SkillEffects into MoltenEffects.
  - Done so far (agent loop, 2026-12-11): spec 138-refactor-movement-effects, Move Leap Slam's and Shield Charge's plays out of SkillEffects into MovementEffects.
  - Done so far (agent loop, 2026-12-12): spec 149-refactor-skill-cooldowns, Move the skills' cooldowns out of Player into SkillCooldowns.

### Phase A — Engine upkeep

- [x] A01 Safe add and remove of actors during the update loop (agent loop, test branch, 2026-11-19)
  - Game: nothing visible; it stops `ConcurrentModificationException` when a monster dies, a projectile ends
    or an item drops while lists are being walked.
  - Values: adds and removes asked during an update are applied once, after the update, in the order asked.
  - Matches when: a scenario kills 20 monsters and spawns 20 projectiles and 20 ground items inside single
    updates for 600 updates; `notes.txt` logs "exceptions = 0" and the three counts before and after.
  - Needs: nothing.
- [x] A02 Free a zone's sprite sheets and ground pieces when its instance leaves the cache (agent loop, test branch, 2026-11-19)
  - Game: nothing visible; memory stays level when walking through many zones.
  - Values: an instance dropped by `InstanceCache` (D13: 5 areas, 10 min) releases the sheets that only it
    used; sheets used by the player and the HUD stay.
  - Matches when: a scenario enters the Strand, leaves, makes the cache drop it (fake clock, as in the D13
    test) and logs the number of loaded sheets and used heap before, inside and after: "after" is within 5 %
    of "before".
  - Needs: nothing.
- [x] A03 Paint new ground pieces off the game thread (agent loop, test branch, 2026-11-19)
  - Game: no hitch while walking (today a new 256 px piece costs 8–10 ms on the game thread).
  - Values: pieces are painted on a background thread; an unpainted piece shows the terrain picture's flat
    colour until it is ready; p95 frame time while walking the whole beach ≤ 4 ms and no frame over 16 ms.
  - Matches when: the walking scenario logs average, p95 and the slowest frame; a screenshot taken while
    walking shows no black hole in the ground.
  - Needs: nothing.
- [x] A04 Collision layers: walls, creatures, projectiles (agent loop, test branch, 2026-11-19)
  - Game: projectiles fly over water and low debris, stop at cliffs and walls, hit the first enemy they
    touch, and pass through allies; creatures block each other.
  - Values: three layers (terrain, creature, projectile) with a rule table; today every solid thing blocks
    everything.
  - Matches when: a scenario fires Fireball (1) over shallow water at a monster: hit logged; (2) into a
    cliff: "stopped by terrain" logged, no hit; (3) through the player's own position: no self hit.
  - Needs: A01.

### Phase B — Combat rules from the game tables (The Twilight Strand, art already there)

- [x] B01 Monster values come from the game tables, by area level (agent loop, test branch, 2026-11-19)
  - Game: rule R1. Today the Drowned has 22 life and 3–6 damage typed in by hand.
  - Values: a data file under `resources/` with, per monster, the columns of rule R1 copied from
    T:monstervarieties (Drowned of the Strand = `ZombieDrownedStrand1` r1219: life 108, damage 90,
    experience 90, attack 2400 ms, reach 8, speed 8; type `ZombieStrand` T:monstertypes r97, spread 30) and
    the level table of R1. At level 1 the Drowned has 22 × 1.08 = 23.76 → 24 life and 4.99 × 0.90 = 4.49
    damage ± 30 % = 3.1 to 5.8 per hit.
  - Matches when: `notes.txt` logs, for a normal, a magic and a rare Drowned at level 1, life 24 / 59 / 116
    (rounded from 23.76 × 2.48 and × 4.90), the hit range and the attack time, and the same monster built at
    level 5 logs 42 × 1.08 = 45 life. Screenshots of the name plate show the same life totals.
  - Needs: nothing.
- [x] B02 One damage path for the player and monsters: hit chance, armour, stun (agent loop, test branch, 2026-11-19)
  - Game: rule R2. Attacks can miss; armour lowers physical hits; a hit stuns by its share of the target's
    life. Spells always hit.
  - Values: a `Damageable` interface used by `Player` and `Monster`; formulas of R2; monster accuracy and
    evasion from the level table (level 1: accuracy 14, evasion 67); a miss shows no number and plays no
    flinch. The old fixed stun rules (25 % for monsters, 20 % for the player) are removed.
  - Matches when: `notes.txt` logs 1 000 simulated player attacks on a level 1 Drowned with the measured hit
    rate within 2 points of the formula, 1 000 Drowned attacks on the player the same way, the reduction for
    a 10 damage hit on 27 armour (27 / (27 + 50) = 35 %), and stun results for hits of 5 %, 15 % and 50 % of
    life (never, sometimes at 30 %, always).
  - Needs: B01.
- [x] B03 Player base values checked against the tables (agent loop, test branch, 2026-11-19)
  - Game: an unarmed Marauder hits for 2–8 every 833 ms; the plan had 2–6.
  - Values: T:characters r0 (Marauder): `MinDamage` 2, `MaxDamage` 8, `WeaponSpeed` 833 ms, strength 32,
    dexterity 14, intelligence 14, life 38, mana 34; the other classes rows 1–6. Mana regeneration 1.8 % of
    maximum mana per second (W:Mana, **UNVERIFIED**; the code has 1.75 %). Driftwood Club: 6–8 damage,
    690 ms, critical 5 %, reach 11 (T:weapontypes r173; implicit `StunThresholdReductionImplicitMace1`).
  - Matches when: `notes.txt` logs the seven classes' values next to the table values with "equal = true",
    and the Marauder's unarmed and Driftwood Club damage ranges and attack times.
  - Needs: nothing.
- [x] B04 Attack by clicking: move into reach, then attack; Shift attacks in place (agent loop, 2026-11-19)
  - Game: a left click on a monster walks the character into the skill's reach and then uses the skill bound
    to that button; holding the button keeps attacking the same monster while the cursor stays on it or
    moves away with the button held ("name lock"); holding Shift attacks toward the cursor without moving.
    Ranged skills fire as soon as the target is in sight. (Behaviour from play; **UNVERIFIED** in writing.)
  - Values: melee reach = the weapon's `RangeMax` (Driftwood Club 11 units, unarmed 8: T:characters
    `MaxAttackDistance`) by R1's unit scale.
  - Matches when: screenshots show (1) a click on a monster 400 px away: the player stands at reach and
    swings; (2) Shift + click on empty ground: the player swings without moving; `notes.txt` logs the
    distance at the first swing (≤ reach) and "moved = false" for the Shift case.
  - Needs: nothing.
- [x] B05 Life bars over monsters (agent loop, test branch, 2026-11-19)
  - Game: a monster that has been hurt, or is under the cursor, shows a small red bar over its head.
  - Values: UI:`MiniHealthBarBackground` 108×14, `MiniHealthBarFillEnemy` 8×14 (stretched to the life
    share); centred above the sprite. **UNVERIFIED**: whether full-life monsters show a bar by default.
  - Matches when: a screenshot shows three Drowned: untouched (no bar), half life (bar half full), hovered
    (bar + the name plate at the top). The bar uses the game art.
  - Needs: nothing.
- [x] B06 Death screen and resurrection (agent loop, test branch, 2026-11-19)
  - Game: on death the screen darkens and a panel offers "Resurrect at Checkpoint" and "Resurrect in Town";
    no experience is lost in Acts 1 to 5 (W:Experience, section Death). A checkpoint is the last zone
    entrance or boss door passed. Act bosses heal to full when the player dies (`BossHealOnPlayerDeath`,
    T:mods r4167).
  - From the user's screenshot `C:\Projects\poe-extract\death_screen.png` (2560x1440, scaled here to 1920x1080): the
    panel sits at the top centre, about x 795-1125, y 209-363, skull-framed, title "You have died!" in
    dim gold, then two stacked buttons "RESURRECT IN TOWN" (top) and "RESURRECT AT CHECKPOINT"
    (bottom), gold small caps. The world keeps drawing behind it, darkened; the body lies on the ground,
    the life orb is empty and the chat area at the left shows "<name> has been slain." in white (about
    x 60, y 588). The HUD stays visible.
  - Values: that panel, two buttons built from UI:`ButtonGeneric…` pieces (31×57 parts); "Resurrect in Town" is greyed out until the town exists (D-phase), then leads there.
  - Matches when: screenshots show the panel after the player dies, then the player standing at the zone
    entrance with full life; `notes.txt` logs experience before and after (equal) and Hillock's life back
    to full after a death during his fight.
  - Needs: nothing (town part: Z01-MAP).
- [x] B07 Hillock's numbers from the table (agent loop, test branch, 2026-11-19)
  - Game: Hillock is the unique `ZombieBossHillockNormal` (T:monstervarieties r1193): life 180, damage 101,
    experience 150, attack 1650 ms, reach 10, speed 16, skills `Melee` and `ZombieBossExtract` (extract
    takes 3000 ms, T:grantedeffects r2632). At about half life he pulls the sword out, which speeds his
    attacks and gives back part of his life (W:Hillock).
  - Values: by R1 at level 1: life 22 × 1.80 × 7.98 = 316 (today 160), hit 4.99 × 1.01 × 1.70 = 8.6 ± 30 %,
    experience 20 × 1.5 × 5.5 = 165. **UNVERIFIED**: that act bosses get the standard unique bonuses; how
    much faster he attacks with the sword (not in the tables: use 20 % faster and say so).
  - Sword phase (user, from play, 2026-11-19): at half life Hillock becomes invulnerable for about one
    second while he pulls the sword out; his boss bar then fills back up to 100 %, and the fight goes on.
    So the extract gives back all his life, not a part.
  - Boss bar, from the user's screenshot `C:\Projects\poe-extract\hillock_bossbar.png` (2560x1440, scaled here to
    1920x1080): an ornate gold-framed bar at the top centre, about x 521-1399, y 14-88; the fill is dark red,
    about x 552-1368, y 36-64, empty part black; the name "HILLOCK" in gold small caps in the middle of
    the bar. Hillock stands about twice the player's height on screen.
  - Matches when: `notes.txt` logs his life, hit range, experience, the life at which he extracts (50 %),
    that hits during the extract do no damage (about 1 s), and his life back at 100 % after it; the boss
    bar screenshots before, during and after the sword show the bar refilling to full.
  - Needs: B01.
- [x] B08 Flask charges by monster rarity and the Act 1 flask list (agent loop, test branch, 2026-11-19)
  - Game: a kill gives every flask 1 charge for a normal monster, 3.5 for a magic one, 6 for a rare one and
    11 for a unique one (W:Flask); parts of a charge are kept but not shown. Entering a town refills all
    flasks (W:Town).
  - Values: T:flasks + T:componentcharges: Small Life r0 70 life / 3.0 s / 21 charges / 7 per use; Medium
    Life r1 150 / 3.5 s / 28 / 8; Large Life r2 250 / 3.5 s / 30 / 9; Small Mana r15 50 / 3.0 s / 24 / 6;
    Medium Mana r16 70 / 3.5 s / 30 / 7; Large Mana r17 90 / 4.0 s / 35 / 8; Quicksilver r38: 40 % more
    movement speed for 6.0 s, 60 charges, 30 per use (drop level 4). Rows 12–14 are a second copy with other
    values (hard mode): ignore them.
  - Matches when: `notes.txt` logs charges after killing one normal, one magic, one rare monster and Hillock
    (1, 3.5, 6, 11 added), and each flask's values; a screenshot shows a Quicksilver Flask in slot 3 with
    its tooltip.
  - Needs: nothing.
- [x] B09 Buff icons at the top left (agent loop, test branch, 2026-11-19)
  - Game: every timed effect on the player (flask, guard skill, aura, curse, chill) shows an icon at the top
    left with the time left under it; harmful effects have a red frame.
  - Values: UI:`Buff` 97×95 and `Debuff` 97×95 frames at 62.5 %, first icon at about (10, 10), next ones to
    the right; time in seconds below. **UNVERIFIED** position and spacing.
  - Matches when: a screenshot taken 2 s after drinking the Quicksilver Flask shows one icon with "4" under
    it; `notes.txt` logs the movement speed before, during (+40 %) and after.
  - Needs: B08.

### Phase C — The opening as in the game (The Twilight Strand)

- [x] C01 [ART] Sand Spitter sprite sheets (agent loop, 2026-11-27)
  - Game: the crab-like ranged monster of the beach (`Metadata/Monsters/SandSpitters/SandSpitter12`,
    T:monstervarieties r508; its model path is in the row's `AOFiles`).
  - Values: sheets idle, walk, attack (the spit), flinch, death in `resources/poe/sandspitter/`, made with
    the scripts used for the Drowned (8 directions, 80 px per metre, 1 frame out of 3).
  - Matches when: a scenario shows eight Sand Spitters, one per facing, walking on the spot next to a
    Drowned for scale, with no missing limb and the feet on the ground.
  - Needs: nothing.
- [x] C02 Sand Spitter: a monster that shoots (agent loop, 2026-11-27)
  - Game: stays at a distance and spits a projectile at the player; in The Twilight Strand it comes in
    packs of 1 to 3 (`Act1-SandspitterStrand`, T:monsterpacks r1) that are half as common as Drowned packs
    (weights 50 and 100).
  - Values: r508: life 70, damage 120, experience 65, attack 990 ms, speed 20, reach 6 to 30 units; skill
    `MMASandSpitterProjectile` (T:grantedeffects r623). Level 1: 22 × 0.70 = 15 life, hit 4.99 × 1.20 = 6.0
    ± 20 %. Projectile speed **UNVERIFIED** (use about 900 px/s and say so).
  - Matches when: screenshots show a spitter 250 px from the player with a projectile in the air;
    `notes.txt` logs its life, hit range, attack time, the distance it keeps, and over 20 new instances the
    share of Sand Spitter packs (about one third).
  - Needs: C01, A04, B01.
- [x] C03 The real starting kit (agent loop, 2026-11-20)
  - Game: a new character wakes on the beach with 3 Scrolls of Wisdom, a Small Life Flask in flask slots 1
    and 2 and a Small Mana Flask in slot 5, no weapon and no gem; the class weapon lies on the ground next
    to the start with two linked sockets (W:The_Twilight_Strand_(Act_1)).
  - Values: Marauder: Driftwood Club (T:characters r0 `StartWeapons` → T:baseitemtypes r561), two linked red
    sockets. Scroll of Wisdom: T:currencyitems r2, stack of 40. The present `StartingKit` (Plate Vest, five
    gems, a club with gems in it) becomes a testing kit behind a key.
  - Matches when: the first screenshot of a new game shows the inventory with one stack "3" of scrolls,
    flasks in slots 1, 2 and 5 only, empty weapon slot, and the club's label on the ground within 300 px.
  - Needs: D05.
- [x] C04 The Dying Exile and the Hungry Corpse (agent loop, 2026-11-20)
  - Game: next to the start lies the Dying Exile (T:npcs r6). Clicking him plays his line: with no weapon
    T:npctalk r174 (text T:npctextaudio r156), with a weapon r175 (text r154), then r176 (text r155) which
    is cut short when a Hungry Corpse rises next to him and kills him. That zombie drops the class skill gem
    (W:The_Twilight_Strand_(Act_1)).
  - Values: Marauder gem: Heavy Strike (T:characters r0 `StartSkillGem` → T:skillgems r101; level 1: 7
    mana, attack speed −15 %, T:grantedeffectsperlevel r13218). The corpse uses the Drowned's sheets and
    values (**UNVERIFIED**: its own variety row was not looked up).
  - Matches when: screenshots show the exile with his text panel, then the corpse standing over him, then a
    gem label "Heavy Strike" on the ground after the kill.
  - Needs: D02 (speech panel).
- [x] C05 Chests and barrels, and the Large Chest with the first support gem (agent loop, 2026-11-20)
  - Game: clicking a chest opens it (once) and drops its items; barrels and boulders break. Half way along
    the beach a Large Chest holds the class's first support gem (W:The_Twilight_Strand_(Act_1)).
  - Values: T:chests r0–12 "Barrel", r20–25 "Boulder", r26–34 "Cairn", r86–90 "Urn"; the Twilight Strand barrel
    is `Barrel1old` r8 (its sprite exists). Marauder support: Ruthless Support (T:characters r0
    `StartSupportGem` → T:skillgems r340; T:grantedeffectsperlevel r51130: level 1, mana cost ×120 %).
    Ruthless: every third melee attack is a ruthless blow (numbers from T:grantedeffectstatsetsperlevel for
    `SupportRuthless`).
  - Matches when: screenshots show the chest closed, then open with a "Ruthless Support" label; barrels
    before and after a hit; `notes.txt` logs "chest opened twice = no second drop" and Heavy Strike's mana
    cost with Ruthless linked (7 × 1.2 = 8.4, shown as 8; the rounding rule is **UNVERIFIED**).
  - Needs: A01.
- [x] C06 Quest states and the journal, with "Enemy at the Gate" (agent loop, 2026-11-20)
  - Game: quests are sets of flags; the journal shows the text of the first state whose flags fit
    (T:queststates: `FlagsPresent`, `FlagsMissing`, `Text`, `Message`).
  - Values: quest `a1q1` (T:quest r0), states T:queststates r0–4 in that order: flag `a1q1-SeenHillock` →
    "Kill Hillock"; `a1q1-KilledHillock` → "Enter town for your reward"; + `Visited-1_town` → talk to
    Tarkleigh; `a1q1-QuestRewardTaken` → "Quest Complete". A data file under `resources/` holds the states
    of all nine Act 1 quests (r0–72) copied from the table. The journal is the quest list of the world
    panel (D08); until then a plain list on key U.
  - Matches when: `notes.txt` logs the flag set and the shown text after: seeing Hillock (within 1400 px),
    killing him; the texts equal the table rows word for word.
  - Needs: nothing.
- [x] C07 Quest tracker on the HUD (agent loop, 2026-11-20)
  - Game: the right side of the screen, under the minimap, lists each active quest: its name and the short
    objective (the state's `Message`), and flashes when it changes; a banner in the middle of the screen
    shows the new objective for a few seconds.
  - Values: UI:`QuestMessageBackgroundHalf` 583×107 (banner), `QuestTrackerGlow` 48×48,
    `QuestUpdateButtonNormal` 85×82. Tracker text right-aligned at x ≈ 1900, from y ≈ 300; banner centred at
    about (960, 200) for 4 s. **UNVERIFIED** positions and timing.
  - Matches when: screenshots show "Enemy at the Gate / Kill Hillock" in the tracker and the banner right
    after Hillock is first seen, then "Enter town for your reward" after his death; the minimap is not
    covered.
  - Needs: C06.
- [x] C08 Zone exits: walk into the next zone, arrive at the matching entrance (agent loop, 2026-11-20)
  - Game: an exit shows the next area's name when hovered; clicking it walks there and loads the next area;
    the player arrives at the door that leads back. The gate from The Twilight Strand to the town is closed
    until Hillock is dead, and the Strand cannot be entered again from the town (reversed by C11).
  - Values: `E` tiles get a target area id in the map's `.properties`; loading screen picture per area:
    T:worldareas `LoadingScreens` (`Act1.dds`, town `LionEyesWatch.dds`); the Strand has the area mod
    `MapNoPortals` (r5). When the gate opens the gatekeeper calls "You finally got the biggun!" (W:Hillock).
    Until other maps exist, a small test map `resources/maps/test_room.map` stands in as the target.
  - Matches when: screenshots show the exit label, the loading screen with the picture, and the player at
    the far entrance; `notes.txt` logs the area ids before and after, "gate locked while Hillock alive =
    true", and that coming back within 10 minutes gives the same instance (D13).
  - Needs: nothing.
- [x] C09 The Twilight Strand's look: cliffs, inner obstacles, weeds (agent loop, 2026-11-27)
  - Game: the beach is bounded by cliffs with height, has rocks and wreck pieces inside it, and weeds.
  - Values: today cliffs are painted flat, inner obstacles are painted as rock, weed sprites render white
    (old "Known gaps"). Fix the weed material in `make_doodad_sprites.py`, place real rock and wreck
    sprites on the inner obstacles from the room files, shade cliff sides by height.
  - Matches when: before and after screenshots of the same three places (start, mid beach, Hillock's gate)
    show weeds in colour, obstacles as objects, cliffs with a lit top and dark side.
  - Needs: nothing.
- [x] C10 [ART] Zone exits drawn in the world (playtest bug, user 2026-11-29) (agent loop, 2026-12-01)
  - Game: every area transition is a visible object on the ground: the Strand's gate past Hillock, and in
    Lioneye's Watch the way down to the beach and the path up to The Coast. The player sees where an exit is
    without hovering. Today an exit is only invisible `E` tiles: a label on hover and a diamond on the
    overlay map (C08), nothing in the world.
  - Values: the transition objects and their art from the game files (T:areatransitioninfo, the area's
    `.tgr`/doodad data, rendered with the Blender pipeline as for C09); where no game art is found, say so
    in the spec and mark it **UNVERIFIED**. Each object stands on its exit's tiles (ZoneMap.Exit centre) and
    is drawn in the world layer, sorted by depth like other objects. A closed exit (the Strand's gate while
    Hillock lives) looks closed, and open after.
  - Matches when: screenshots, without hovering, show the Strand's gate closed and then open after Hillock,
    and both of the town's exits; `notes.txt` logs each exit's area, position and the art used.
  - Needs: C08, C09.
- [x] C11 Walk back from Lioneye's Watch to The Twilight Strand (playtest bug, user 2026-11-29) (agent loop, 2026-11-29)
  - Game: the town's beach exit leads back to The Twilight Strand. Today `lioneyes_watch.properties` sets
    `exitNoReturn.1_1_1=true` (from a wiki reading marked unverified in C08), and The Coast has no map yet,
    so a player who enters the town is stuck there with no usable exit.
  - Values: T:worldareas r4 (1_1_town) `Connections` lists 1_1_1, as `resources/areas/act1.areas` does;
    game data beats the wiki. Remove the no-return mark; the player arrives at the Strand's gate (the
    entrance that leads back to town), in the same instance within 10 minutes (D13). Hillock stays dead and
    the gate stays open on return. Check W:Lioneye's_Watch / W:The_Twilight_Strand through web-cache.py and
    note what they say; if they contradict the table, keep the table and log it.
  - Matches when: a scenario walks from the town's beach exit to the Strand and back to town; screenshots
    show the player at the Strand's gate and back in town; `notes.txt` logs the area ids each way, "same
    instance = true" and "gate open on return = true".
  - Needs: C08, Z01-MAP.
- [x] C12 [ART] The waypoint in Lioneye's Watch (playtest bug, user 2026-11-29) (agent loop, 2026-11-29)
  - Game: a stone ring stands in the town at the waypoint; stepping to it and clicking it opens the world
    panel (D08 "Game" line). Today `lioneyes_watch.properties` has `waypoint=2509,2000` with the comment
    "nothing is drawn or made there yet": only the overlay map shows its icon, the town's waypoint is
    activated just by entering, and the panel opens only with the U key.
  - Values: the waypoint object and its art from the game files (rendered with the Blender pipeline, as
    for C09), placed at the map's `waypoint=` mark; hover shows "Waypoint"; a click walks the player to it
    and opens the world panel; it blocks walking like other solid objects. Any value not in the tables
    (ring size on screen, glow) is **UNVERIFIED**. The same object is used later by every area that has a
    waypoint (Z02-MAP onward).
  - Matches when: screenshots show the ring in town, the hover label, and the world panel opened by
    clicking it; `notes.txt` logs the ring's position equal to the `waypoint=` mark and "panel opened by
    click = true".
  - Needs: D08, Z01-MAP.

### Phase D — Town systems (each can be shown by a scenario that opens the panel)

- [x] D01 UI kit: panel, button, scroll list, text block, hit-testing (agent loop, 2026-11-20)
  - Game: every later window uses the same parts: stone panel, gold-edged title, generic button with normal,
    hover and pressed looks.
  - Values: UI:`ButtonGenericNormal/Hover/Pressed` Left 31×57, Middle 31×57, Right 30×57;
    `WindowTitlebarLeft` 124×63, `…Middle` 99×63, `…Right` 124×63; built on the existing `Window`. Text at
    least 28 px (the Phase 1 rule). A click used by a panel never moves the player.
  - Matches when: a scenario shows a test panel with a title, three buttons (one hovered, one pressed), a
    scrolling list of 30 lines and a wrapped paragraph; `notes.txt` logs which control each of five
    simulated clicks hit.
  - Needs: nothing.
- [x] D02 NPC talk: name plate, option list and speech text (agent loop, 2026-11-20)
  - Game: clicking an NPC walks to them and opens a list of options under their name; quest options are
    marked and come first; an option shows the NPC's text in a panel; "Goodbye" or Escape closes it.
  - Values: UI:`NPCMenuBar` 395×70 (one option row), `NPCMenuBarWide` 641×70, `NPCSpeechBar` 750×70,
    `NPCDivider` 256×3, `NPCTextFade` 687×63; the list is centred at x = 960 with its top at about y = 150.
    **UNVERIFIED** position and scale. Options and their order come from T:npctalk (`DialogueOption`,
    `Category`: QuestReward, Quests, Gossip, BuyItems, SellItems).
  - Matches when: screenshots show Tarkleigh's list ("Introduction", …, "Purchase Items", "Sell Items",
    "Goodbye") and the "Introduction" text (T:npctextaudio r20) wrapped in the speech panel.
  - Needs: D01.
- [x] D03 Act 1 dialogue data and the flags that show or hide each option (agent loop, 2026-11-20)
  - Game: an option appears when its flags fit and usually sets a flag when read (for example
    `TarkleighIntroduced`), which unlocks other NPCs' gossip about him.
  - Values: T:npctalk r0–22 Nessa, r23–57 Tarkleigh, r58–79 Bestel, r164–172 Captain Fairgraves, r173–176
    Dying Exile, with texts by `NPCTextAudioKeys` (T:npctextaudio r0–67, r145–156; several texts per row =
    one per class, in the `Characters` column). Copied into a data file under `resources/`, not typed in
    Java. The meaning of the five `QuestFlag` columns (needed, hides, sets) is **UNVERIFIED**: work it out
    on Tarkleigh's "Introduction" (r23) and "Hillock Reward" (r25) and write it in the reference.
  - Matches when: `notes.txt` lists Nessa's, Tarkleigh's and Bestel's visible options for three flag sets
    (new character in town; after `a1q5-ReceivedQuest`; after `a1q2-KilledBrutus`), and the Marauder's
    introduction texts equal the table's Marauder texts.
  - Needs: D02, C06.
- [x] D04 Quest reward window: pick one item (agent loop, 2026-11-20)
  - Game: a reward option opens a window with the offered items; hovering shows the tooltip; a click takes
    one into the inventory and closes the offer for good.
  - Values: UI:`GenericRewardBackground` 848×392, centred. `a1q1` for the Marauder: Ground Slam, Molten
    Strike, Shield Crush (T:questrewards r13–15); the offer sets `a1q1-QuestRewardTaken` (T:questrewardoffers
    r0). The same window serves every reward of rule R5; gems not built yet are shown but greyed out.
  - Matches when: screenshots show the three gems in the window with Ground Slam's tooltip, then the gem in
    the inventory; `notes.txt` logs "second take refused = true" and the quest text "Quest Complete…"
    (T:queststates r0).
  - Needs: D03.
- [x] D05 Stackable currency and how it is used (agent loop, 2026-11-19)
  - Game: currency stacks in one cell with its count; Shift + click splits; right click then left click on
    an item applies it; shards join into the full item.
  - Values: T:currencyitems: Scroll of Wisdom r2 (stack 40), Portal Scroll r17 (40), Orb of Transmutation
    r9 (40: normal → magic), Orb of Augmentation r12 (30: adds a modifier to a magic item with one), Orb of
    Alteration r13 (20: rerolls a magic item), Orb of Alchemy r10 (20: normal → rare), Orb of Scouring r14
    (30), Blacksmith's Whetstone r11 and Armourer's Scrap r0 (quality, up to 20 %), Scroll Fragment r32 (5
    make a scroll), Transmutation Shard r33 (20 make an orb). Texts from `Description` and `Directions`.
  - Matches when: screenshots show stacks with counts and a tooltip; `notes.txt` logs a normal Rusted Sword
    turned magic (1–2 modifiers) by a transmutation, rerolled by an alteration, and 5 fragments becoming 1
    scroll.
  - Needs: nothing.
- [x] D06 Unidentified items and the Scroll of Wisdom (agent loop, 2026-11-27)
  - Game: magic and rare items drop unidentified: the tooltip shows the base name and "Unidentified" in
    red and no modifiers; a Scroll of Wisdom reveals the name and modifiers.
  - Values: T:currencyitems r2 "Identifies an item". Normal items are never unidentified.
  - Matches when: screenshots show the same rare item before (base name, "Unidentified") and after
    (generated name, modifiers); `notes.txt` logs the scroll count going from 3 to 2.
  - Needs: D05.
- [x] D07 Selling to a vendor (agent loop, 2026-11-27)
  - Game: "Sell Items" opens a two-part window; items moved from the inventory to the upper part produce an
    offer in the lower part; "Accept" trades. A normal item sells for Scroll Fragments, a magic one for
    Transmutation Shards, a rare one for Alteration Shards; an unidentified item gives more
    (W:Vendor_recipe_system; exact amounts **UNVERIFIED**: copy the wiki's sell-price table into the
    reference).
  - Values: UI:`VendorSell` 1047×1083 at 68 %, docked to the left edge from y = 0, with the inventory open
    on the right; `BuySellTab…` 82×60 tabs.
  - Matches when: screenshots show the window with a normal and a magic item offered and the shards below;
    `notes.txt` logs the inventory before and after "Accept".
  - Needs: D02, D05.
- [x] D08 Waypoints and the world panel (agent loop, 2026-11-27)
  - Game: a waypoint is a stone ring on the ground; stepping to it and clicking activates it for good and
    opens the world panel: the act's map picture with a pin per area, lines between areas, and the quest
    list under it. Clicking an area with an active waypoint travels there through the loading screen. Key U
    opens the panel anywhere, without travel (W:Waypoint).
  - Values: nine Act 1 waypoints: Lioneye's Watch, The Coast, The Submerged Passage, The Ledge, The Climb,
    The Lower Prison, Prisoner's Gate, The Ship Graveyard, The Cavern of Wrath (T:worldareas `HasWaypoint`;
    same list W:Waypoint). UI:`WorldPanelMapAct1` 902×570, pins 47×47 (`WorldPanelTownPinIcon`,
    `…ActivatedWaypointPinIcon`, `…VisitedWaypointPinIcon`, `…VisitedPinIcon`, `…RevealedPinIcon`, each
    with a `Highlighted` twin), `WorldPanelPlayerIcon` 25×44, `WorldPanelConnection` 23×12,
    `WorldPanelQuestListBackground` 945×130, `WorldPanelQuestFrame` 103×106 (main quest),
    `WorldPanelOptionalQuestFrame` 103×106. Panel at 68 % docked left. Pin positions on the picture are not
    in the dumped tables (try the `mappins` table, not dumped): **UNVERIFIED**, place them by eye from
    W:Act_1's map picture.
  - Matches when: screenshots show the panel with the town pin, the current area marked, an inactive and an
    active waypoint pin, and the quest list; `notes.txt` logs a travel from the Strand's test waypoint to a
    second area and back, and "click on inactive area = no travel".
  - Needs: D01, C06, C08.
- [x] D09 Portal Scroll and the town portal (agent loop, 2026-11-27)
  - Game: right-clicking a Portal Scroll opens a blue portal beside the player after a short cast; it leads
    to the act's town and a matching portal there leads back; it closes when its maker goes back through it
    from the town side, or when the instance expires (W:Portal). Not allowed in The Twilight Strand
    (`MapNoPortals`).
  - Values: T:currencyitems r17 "Creates a portal to town", drop level 2. Cast time about 1.5 s
    **UNVERIFIED**. Instance life follows D13 (10 min), not the game's 8 or 15 min.
  - Matches when: screenshots show the portal next to the player and the twin portal in the target area;
    `notes.txt` logs scroll count −1, the two travels, "portal gone after return = true", and "refused in
    1_1_1 = true".
  - Needs: C08, D05.
- [x] D10 The stash (agent loop, 2026-11-27)
  - Game: a chest in every town; clicking it opens a 12×12 grid on the left with the inventory on the
    right; items move by click as in the inventory; Ctrl + click sends an item across; it is shared by all
    of the player's characters and kept forever (W:Stash).
  - Values: one tab of 12×12 cells for now (the game gives 4). Stash art: find the pieces with
    `cut_ui_piece.py --find "Stash"` (`StashTabBackingPiece…` 996×91 were seen; the grid frame was not
    looked for: **UNVERIFIED**). Panel at 68 %, docked left.
  - Matches when: screenshots show stash and inventory side by side with a 2×3 item moved across;
    `notes.txt` logs the item's place before and after, and that the stash content survives a zone change.
  - Needs: D01.
- [x] D11 Buying from a vendor (paid in gold, OD10) (agent loop, 2026-11-27)
  - Game: "Purchase Items" opens the vendor's stock on the left; hovering shows the price; a click buys if
    the player can pay. Nessa (shop `A1_Magic`, T:npcs r1) sells flasks, jewellery, caster gear and gems;
    Tarkleigh (`A1_Weapons`, r0) weapons and armour; stock is rolled per character and changes with level.
    The user's screenshot `C:\Projects\poe-extract\tarkleigh_shop.png` (2560x1440; positions below are scaled to
    1920x1080): a "Purchase" panel left of centre at about x 283-970, y 173-888 with the header "Purchase",
    the line "Select Items To Buy", three tabs "-1-" "-2-" "-3-", a grid of item cells 12 wide (red cells =
    the player does not meet the requirements, blue = normal), and "Highlight Items" with a search box at the bottom; the
    inventory opens at the same time on the right (x 1258-1920); the gold count sits under the equipment.
  - Values: UI:`VendorBuy` 1054×1097 at 68 % docked left, `VendorHeaderGeneric` 601×123. Stock size and
    prices: the gold price tables (OD10); dump them first.
  - Matches when: screenshots show Tarkleigh's stock of Act 1 bases with a price in the tooltip;
    `notes.txt` logs a purchase (currency before and after) and a refused one.
  - Needs: D07, E01.
- [x] D12 Books of Skill and of Regrets (agent loop, 2026-11-27)
  - Game: quest books are 2×2 items; right-clicking one uses it up. A Book of Skill gives 1 passive point; a
    Book of Regrets gives 2 refund points. Refund points let the player take back allocated passives.
  - Values: T:baseitemtypes r1509, r1510, r1512 "Book of Skill", r1511 "Book of Regrets" (2×2). D17's "free
    refunds" ends here: a refund costs 1 refund point. The tree screen shows both counts in its points bar.
  - Matches when: screenshots show the book's tooltip and the tree's points bar before and after;
    `notes.txt` logs passive points +1, refund points +2, and "refund with 0 points refused = true".
  - Needs: nothing.

### Phase E — Items

- [x] E01 All Act 1 item bases with their real numbers (agent loop, 2026-11-20)
  - Game: every base has its own damage, speed, critical chance, armour, evasion, energy shield, implicit
    modifier and requirements; armour rolls between a minimum and a maximum.
  - Values: every base with `DropLevel` 1–13 (T:baseitemtypes; counted 2026-11-19: 14 helmets, 13 each of
    body armours, gloves, boots and shields, 8 belts, 12 rings, 10 quivers, 47 weapons of 15 classes; the 57
    "amulets" are mostly talismans: keep only real amulets). Weapons: T:weapontypes (`DamageMin/Max`,
    `Speed` ms, `Critical` /100 %, `RangeMax`); armour: T:armourtypes (Plate Vest r1109 of baseitemtypes:
    armour 19–27, movement speed −3 %); requirements: T:componentattributerequirements; implicits:
    `Implicit_ModsKeys` → T:mods. Kept in a data file made by a small export script, not typed in Java;
    icons through T:itemvisualidentity as the 14 existing bases.
  - Matches when: `notes.txt` logs the base count per class equal to the table count, and five sample bases
    with every number; screenshots show tooltips of a Driftwood Club (6–8 damage, 1.45 attacks per second,
    5 % critical) and a Plate Vest with its armour.
  - Needs: nothing.
- [x] E02 Modifier tiers by item level, from the game's mod table (agent loop, 2026-11-27)
  - Game: an item can only roll modifiers whose level is at most its item level, on bases whose tags allow
    them, by spawn weight; magic 1–2 (at most 1 prefix + 1 suffix), rare 4–6 (at most 3 + 3) (T:rarity
    r1, r2). The plan's old "rare 3-4" is wrong.
  - Values: T:mods with `Domain` ITEM, `GenerationType` PREFIX or SUFFIX, `Level` ≤ 13 (443 rows, before
    removing those whose spawn weights never fit a base); names from `Name`; values from `Stat1Min/Max`…;
    weights from `SpawnWeight_TagsKeys` / `SpawnWeight_Values` against the base's `TagsKeys`. Rare names:
    T:words lists ITEM_PREFIX / ITEM_SUFFIX (check the list names). Data file by export script.
  - Matches when: `notes.txt` logs, for 2 000 rolls each of an item level 1 and an item level 13 Plate Vest,
    that no modifier above the item level and none with weight 0 appeared, the modifier count spread for
    magic and rare, and ten sample names; screenshots show one magic and one rare tooltip.
  - Needs: E01.
- [x] E03 Local modifiers and item quality (agent loop, 2026-11-27)
  - Game: modifiers on a weapon or armour piece that change its own numbers (added damage, % physical
    damage, attack speed, armour) change the item's shown values and the tooltip shows them in blue;
    quality adds 1 % physical damage or armour per point.
  - Values: local modifiers are those whose stat ids start with `local_` (T:mods `StatsKey…` → T:stats).
    Order: (base + added) × (1 + increased + quality).
  - Matches when: `notes.txt` logs a Driftwood Club with "+2–4 physical damage" and "20 % increased physical
    damage": damage (6+2)–(8+4) × 1.2 = 9.6–14.4; the tooltip screenshot shows the changed values in blue.
  - Needs: E02.
- [x] E04 What monsters drop (agent loop, 2026-11-27)
  - Game: a normal monster drops an item about 16 % of the time (W:Drop_rate); magic, rare and unique
    monsters drop more and better; the item level is the area level (+1 from magic, +2 from rare and unique
    monsters, **UNVERIFIED**); a base can drop only if its `DropLevel` ≤ item level; act bosses always drop
    a rare (`unique_monster_guarantee_one_rare`, T:mods r4130, r4141). Currency drops too.
  - Values: today: 40 % per monster, 60/30/10 % rarity, gems 25 % of drops. Real rarity and currency
    chances are not in the dumped tables: **UNVERIFIED**; keep the rarity split, lower the chance to 16 %,
    drop currency at 1 in 5 drops (scrolls most often), no random gem drops in Act 1 (gems come from
    quests; **UNVERIFIED**). Write every guessed number in the reference.
  - Matches when: `notes.txt` logs 5 000 simulated kills at area level 1 and at level 10: drop rate, rarity
    split, currency share, "no base above the item level", and that Hillock dropped at least one rare.
  - Needs: E01, D05.
- [x] E05 Requirements to equip items and gems (agent loop, 2026-11-27)
  - Game: an item or gem needs a level and attributes; a tooltip shows "Requires Level N, X Str" and unmet
    parts are red; an unmet item cannot be equipped; an unmet gem in a socket is switched off.
  - Values: items: E01's data. Gems: `PlayerLevelReq` of the gem level row and the attribute shares of
    T:skillgems (`StrengthRequirementPercent`…). The formula from share to attribute points is not in the
    tables: **UNVERIFIED**, take it from W:Skill_gem.
  - Matches when: screenshots show a tooltip with one red requirement and the refused equip; `notes.txt`
    logs the equip result at a level below and at the required level.
  - Needs: E01.
- [x] E06 Character panel with the full stat lists (agent loop, 2026-11-27)
  - Game: the character panel (C) shows class, level and attributes at the top and, under tabs, offence
    (main skill damage per second, hit chance, attack speed, critical chance) and defence (life, mana,
    armour with its estimated reduction, evasion with its chance, resistances out of 75 %).
  - Values: every number already lives in `Stats`; the panel only shows them. Tab names from the
    `characterpaneltabs` and `characterpanelstats` tables (not dumped: dump them first).
  - Matches when: screenshots show both tabs for a level 5 Marauder with a club; `notes.txt` logs each
    shown value next to the `Stats` value.
  - Needs: B02.

### Phase F — Gems

Rule for every gem item: numbers come from T:grantedeffectsperlevel (level row: `PlayerLevelReq`,
`CostAmounts`, `Cooldown` ms, `AttackSpeedMultiplier`) and the stat rows of
T:grantedeffectstatsetsperlevel for the same effect; `CastTime` from T:grantedeffects; the icon is cut as
for the existing gems. **Matches when** (all of them): a screenshot of the gem's tooltip, a screenshot of
the skill in use on Drowned, and `notes.txt` with mana cost, cooldown, damage of one use against a fixed
target and the same use with one fitting support linked.

- [x] F01 Gem level, experience and the level-up button (agent loop, 2026-11-20)
  - Game: socketed gems get experience with the player and level up when the player presses the "+" button
    that appears at the right side of the screen; each gem level has its own requirement and numbers.
  - Values: T:itemexperienceperlevel for the gem's `ItemExperienceType` (T:skillgems): `GemProgression1`
    needs 70 total for level 2, 378 for 3, 1 932 for 4, 8 599 for 5, 34 646 for 6. A gem gets 10 % of the
    experience the player earns (W:Skill_gem, **UNVERIFIED**). UI:`GemLevelupBackground` 59×99,
    `GemLevelupButtonNormal/Hover` 45×44, stacked upward from about (1850, 760). **UNVERIFIED** position.
  - Matches when: screenshots show the "+" entry for Heavy Strike and its tooltip at level 2; `notes.txt`
    logs gem experience after 700 player experience (70) and the level 1 and 2 values of the gem.
  - Needs: nothing.
- [x] F02 Molten Strike (first quest gem) (agent loop, 2026-11-20)
  - Values: T:skillgems r242, effect `MoltenStrike` T:grantedeffects r3765, level 1 row
    T:grantedeffectsperlevel r15128: level 1, 6 mana. Strikes, then fires balls of magma that land around
    the target; part of the physical damage becomes fire.
  - Needs: A04.
- [x] F03 Shield Crush (first quest gem) (agent loop, 2026-11-20)
  - Values: T:skillgems r687, effect `ShieldCrush` r12392, level row r72027: level 1, 7 mana. Needs a
    shield; a wave in front of the player whose damage comes from the shield's armour.
  - Needs: E01.
- [x] F04 Ground Slam checked against its rows (agent loop, 2026-11-27)
  - Values: T:skillgems r13, effect `GroundSlam` r9887, level row r55846: level 1, 6 mana, attack speed
    −10 % (already in the game: only check and fix the numbers).
  - Needs: nothing.
- [x] F05 Three attack supports: Chance to Bleed, Momentum, Ancestral Call (agent loop, 2026-11-20)
  - Values: Chance to Bleed T:skillgems r329, effect r6972, level row r48564, cost ×120 %; Momentum r341,
    r8770, r51170, ×110 %; Ancestral Call r351, r9351, r53084, ×130 %, requires level 4. Bleeding: physical
    damage over time, more while the target moves (numbers from the stat rows).
  - Needs: B09 (bleed and momentum show as effects).
- [x] F06 Skills with a cooldown, and Steelskin (agent loop, 2026-11-27)
  - Game: some skills cannot be used again for a time; the skill-bar icon shows a clockwise sweep.
  - Values: Steelskin T:skillgems r395, effect `QuickGuard` r10973, level row r61260: level 4, 4 mana,
    cooldown 3000 ms, instant. A guard that absorbs damage for a short time. Uses the `Cooldown` class.
  - Needs: B09.
- [x] F07 Vigilant Strike and Crushing Fist (agent loop, 2026-11-27)
  - Values: Vigilant Strike T:skillgems r280, effect r5087, level row r38752: level 4, 7 mana, cooldown
    4000 ms, attack speed −15 %; grants Fortify. Crushing Fist r268, r12875, r79431: level 4, 8 mana,
    cooldown 4000 ms, attack speed −30 %; a retaliation skill, usable after being stunned or after blocking.
  - Needs: F06.
- [x] F08 Totems, and Decoy Totem (agent loop, 2026-11-27)
  - Game: a totem is placed at the cursor, has its own life and a time limit, and monsters attack it.
  - Values: Decoy Totem T:skillgems r161, effect r2197, level row r20118: level 4, 9 mana, cooldown 4000 ms.
  - Needs: F06.
- [x] F09 Movement skills, and Shield Charge (agent loop, 2026-11-27)
  - Game: the player charges to the clicked point, damaging what is hit; it needs a shield.
  - Values: Shield Charge T:skillgems r16, effect r216, level row r2562: level 4, 6 mana.
  - Needs: E01.
- [x] F10 Melee Splash and Lifetap supports (agent loop, 2026-11-27)
  - Values: Melee Splash T:skillgems r191, effect r2614, level row r24823: level 8, cost ×130 %; Lifetap
    r520, r12274, r70523: level 8, cost ×300 %, the skill is paid with life instead of mana. Faster Attacks
    (r33, level row r4858, ×110 %) and Added Fire Damage (r32, r4818, ×120 %) exist: both need level 8.
  - Needs: nothing.
- [x] F11 Leap Slam (agent loop, 2026-11-27)
  - Values: T:skillgems r5, effect `LeapSlam` r113 (attack time 1400 ms), level row r1592: level 10, 6
    mana. Jumps to the clicked point over obstacles and slams the ground there.
  - Needs: F09.
- [x] F12 Auras with mana reservation, and Vitality (agent loop, 2026-11-28)
  - Game: an aura is switched on and off; while on it reserves mana (the reserved part of the mana globe
    is greyed out) and gives its bonus.
  - Values: Vitality T:skillgems r130, effect r1990, level row r17223: level 10, reserves 28 mana (flat),
    cooldown 1200 ms; life regeneration per second from the stat rows.
  - Needs: B09.
- [x] F13 Warcries: Enduring Cry and Intimidating Cry (agent loop, 2026-11-28)
  - Values: Enduring Cry T:skillgems r17, effect r268 (cast 800 ms), level row r2876: level 10, 13 mana,
    cooldown 8000 ms. Intimidating Cry r487, r9692, r53891: the same cost and cooldown. Both taunt nearby
    monsters; the bonuses come from the stat rows.
  - Needs: F06.
- [ ] F14 The Siren's Cadence gems, first two: Sunder and Infernal Blow
  - Values: Sunder T:skillgems r316, effect r11643, level row r44011: level 12, 8 mana, attack speed −25 %.
    Infernal Blow r72, r9893, r56056: level 12, 6 mana.
  - Needs: nothing.
- [ ] F15 The Siren's Cadence gems, the rest: Static Strike, Holy Sweep, Earthshatter, Volcanic Fissure, Chain Hook
  - Values: Static Strike r266 / r4791 / r35959 (6 mana); Holy Sweep r9 / r121 / r2004 (9 mana, −30 %,
    attack time 1150 ms); Earthshatter r492 / r11632 / r67472 (8 mana, −20 %); Volcanic Fissure r714 /
    r12622 / r74971 (8 mana, −20 %); Chain Hook r404 / r11001 / r61985 (5 mana, +20 %); all need level 12.
    The player reaches level 12–13 at the end of the act, so these are low priority: one spec may cover
    two of them; leave the others greyed out in the reward window.
  - Needs: F14.
- [x] F16 Flamewood Support (low priority) (agent loop, 2026-11-28)
  - Values: T:skillgems r751, effect r12638, level row r77276: level 8, cost ×140 %, supports totem skills.
  - Needs: F08.
- [x] F17 [ART] Skill effect art from the game (agent loop, 2026-11-28)
  - Game: skills have their own effect pictures; today projectiles and the slam are plain shapes.
  - Values: effect textures and sprite sheets of Fireball, Ground Slam, Heavy Strike, Molten Strike from
    the game files (the paths are in each skill's `.ao` / effect files; **UNVERIFIED** how they unpack:
    test on Fireball first and report).
  - Matches when: before and after screenshots of Fireball in flight and on impact.
  - Needs: nothing.
- [x] F18 [ART] The Decoy Totem's own model from the game files (user, 2026-12-01) (agent loop, 2026-12-01)
  - Game: the totem is a 3D model that rises out of the ground when placed, idles, and sinks back when its
    time runs out or it dies. Today `Totem.java` draws its own carved pole (the project's drawing).
  - Values: the totem monster is T:monstervarieties r2344 `Metadata/Monsters/Totems/TauntTotem`; follow its
    `.ao` / `.aoc` to the model (`.sm` / `.smd`) and rig (`.ast`) under `art/models/...` and its animations
    (**UNVERIFIED** paths: log the ones found). Render it with the Blender pipeline as Hillock was
    (`make_sprites.py` / `render_frames.py`, same camera and scale as the monsters), every animation it has
    (rise, idle, sink or death), in the directions the game shows. The skill's own ground effects
    (`metadata/effects/spells/warcry_new/decoytotem.ao`, `decoytotem_circ.pet`, `decoytotem_midline.pet`)
    come with F20. Keep its life, time limit and taunt as they are. The Grinning Totem (M16) can reuse the
    script later.
  - Matches when: screenshots of the totem rising, standing and sinking next to the Marauder, beside the
    old drawing; its height against the player matches the real game (W:Decoy_Totem picture or video,
    measured and logged in `notes.txt`); the frame time stays under the limit with two totems up.
  - Needs: F08.
- [x] F19 Skill effects played from the game's particle data: Fireball, Heavy Strike, Ground Slam (user, 2026-12-01) (agent loop, 2026-12-01)
  - Game: each skill's effect is a set of particle emitters (`.pet`), trails (`.trl`) and models, joined by
    the skill's effect file (`.ao` / `.epk`). Today the project uses the game's textures (F17) but moves,
    sizes and colours them with numbers tuned by eye (`GroundSlamArt` and the others).
  - Values: the emitter data T02 exports for each of the three skills (e.g. `metadata/particles/groundslam.pet`,
    `groundslammiddle.pet`, `ground_slam_shocksmoke.pet`; Fireball's and Heavy Strike's from their `.ao`).
    One Java particle player reads `resources/poe/skills/<skill>/<skill>_particles.txt` and plays every
    emitter as the file says (count, rate, lifetime, speed, direction, gravity, size and colour over life,
    rotation, blending, texture and its frames); the eye-tuned numbers go away. Anything the game does that
    the player can't do yet (3D models in the effect, a curve type it doesn't read) is listed in `notes.txt`.
  - Matches when: before and after screenshots of each skill at the same moments (Fireball in flight and on
    impact; Heavy Strike's hit; Ground Slam at +0, +250 and +600 ms) next to the real game's (videos already
    used by spec 082 and F17); `notes.txt` lists each emitter with the values read; the frame time stays
    under the limit with three Ground Slams at once.
  - Needs: T02, F17.
  - Done so far (agent loop, 2026-12-01): spec 087, Play Ground Slam's dust, wave and ring from the game's particle data.
  - Fireball: spec 086, blocked after 3 rejections, retried with notes (user, 2026-12-01); don't write a new
    Fireball spec. Next new slice: Heavy Strike, using the particle player spec 087 added.
- [x] F20 The other skills' effects from the game's particle data (user, 2026-12-01) (user, 2026-12-04)
  - Done: specs 088–112 cover every skill and ailment that has game effect files. No game effect files exist
    for the remaining supports (Momentum, Lifetap, Ancestral Call, Faster Attacks, Ruthless, Added Fire
    Damage, Multiple Projectiles, Increased Area of Effect, Chance to Bleed); ticked by the user.
  - Game: as F19, for every other skill the player can use in scope: Molten Strike, Leap Slam, Shield Charge,
    Enduring Cry, Intimidating Cry, Decoy Totem (its circle and line), Steelskin, Vigilant Strike, Shield
    Crush, Vitality's aura, and the supports that change the look (Melee Splash, Added Fire Damage,
    Flamewood). One spec may cover a few skills; split it if a run gets too large.
  - Values: each skill's `.ao` / `.epk` and the `.pet` / `.trl` files it names, exported by T02. Effect parts
    that are 3D models (`art/models/effects/...`, e.g. spikes or rocks) are rendered with the Blender
    pipeline into sprite sheets, as `[ART]` work, and played at the time the effect file gives.
  - Matches when: one screenshot per skill at its main moment next to the real game's (W:<Skill> video or
    picture), and `notes.txt` lists the files and emitters used per skill.
  - Needs: the particle player (spec 087, done); not the Fireball slice of F19.
  - Done so far (agent loop, 2026-12-01): spec 088, Play the Decoy Totem's circle and line from the game's particle data.
  - Done so far (agent loop, 2026-12-01): spec 089-molten-strike-particle-effect, Play Molten Strike's hit, magma balls and landing from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 090-leap-slam-particle-effect, Play Leap Slam's takeoff, flight and landing from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 091-shield-charge-particle-effect, Play Shield Charge's dash, impact and ground kick-up from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 092-warcry-particle-effect, Play Enduring Cry and Intimidating Cry's cast effects from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 093-steelskin-fortify-buff-effect, Play Steelskin's and Fortify's buff effects from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 095-shield-crush-particle-effect, Play Shield Crush's swipe and waves from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 096-melee-splash-particle-effect, Play Melee Splash's area effect from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 097-flamewood-infernal-bolt-effect, Play Flamewood's fire bolt effects from the game's particle data.
  - Done so far (agent loop, 2026-12-02): spec 094-vitality-aura-effect, Play Vitality's aura effect from the game's particle data.
  - Done so far (agent loop, 2026-12-03): spec 105-double-viper-strike-effects, Play Double Strike's slashes and Viper Strike's poison strike from the game's particle data.
  - Done so far (agent loop, 2026-12-03): spec 106-holy-strike-effects, Play Holy Strike's hit and its Holy Armament's summon from the game's particle data.
  - Done so far (agent loop, 2026-12-04): spec 107-prismatic-burst-effects, Play Prismatic Burst's fire, cold and lightning bursts from the game's particle data.
  - Done so far (agent loop, 2026-12-04): spec 108-hallowing-flame-effect, Play Hallowing Flame's burning orbs on a flamed monster from the game's particle data.
  - Done so far (agent loop, 2026-12-04): spec 109-bleed-poison-ailment-effects, Play the bleeding and poisoned looks on a monster from the game's particle data.
  - Done so far (agent loop, 2026-12-04): spec 110-arcane-surge-buff-effect, Play Arcane Surge's buff effect on the player from the game's particle data.
  - Done so far (agent loop, 2026-12-04): spec 111-ignited-ailment-effect, Play the burning look on an ignited monster from the game's particle data.
  - Done so far (agent loop, 2026-12-04): spec 112-spectral-throw-effect, Play Spectral Throw's weapon trail, wind and impact from the game's particle data.

### Phase G — Screens and HUD parts the player sees in Act 1

- [x] G01 The overlay map (Tab) (agent loop, 2026-11-28)
  - Game: Tab draws the explored map large over the middle of the screen, see-through, the player at the
    centre, with icons for exits, the waypoint, NPCs and quest objects; the corner minimap stays (W:Minimap).
  - Values: uses `ExploredArea`; same colours as the minimap at about 40 % opacity, scale 6 px per tile.
    Waypoint icon UI:`WorldPanelWaypointIcon` 31×36. **UNVERIFIED** scale and opacity.
  - Matches when: screenshots with the overlay on (the beach's explored strip across the screen, HUD still
    readable) and off; `notes.txt` logs the toggle.
  - Needs: nothing.
- [x] G02 Area name and level when entering a zone (agent loop, 2026-11-28)
  - Game: on arrival the area's name shows in large letters for a few seconds; the top right shows the
    area name and, with the overlay map, "Monster Level: N". **UNVERIFIED** placement and timing (about
    3 s, upper middle).
  - Matches when: a screenshot 1 s after loading shows "The Twilight Strand"; one 6 s later does not.
  - Needs: C08.
- [x] G03 Escape menu (agent loop, 2026-11-28)
  - Game: Escape closes the open panel; with none open it shows a menu: Resume, Options, Exit to
    character selection, Exit game.
  - Values: buttons from D01; "Options" opens the existing key binding screen.
  - Matches when: screenshots of the menu and of the key binding screen reached from it; `notes.txt` logs
    that the game is not paused (the real game never pauses) while the menu is open.
  - Needs: D01.
- [x] G04 Skill tooltips on the skill bar (agent loop, 2026-11-28)
  - Game: hovering a skill slot shows the skill's name, tags, mana cost, cast or attack time, damage with
    the present weapon and supports, and the description.
  - Values: the same texts and numbers as the gem tooltip, with supports applied.
  - Matches when: a screenshot of Heavy Strike's bar tooltip with Ruthless linked; `notes.txt` logs the
    shown mana cost (8).
  - Needs: nothing.
- [x] G05 Title screen and character creation (Marauder only, OD11) (agent loop, 2026-11-28)
  - Game: the game opens on a character list; "Create" shows the seven classes on the deck of a ship with
    their description; the player picks one and types a name.
  - Values: class texts from T:characters `Description` and `TraitDescription`; start values rows 0–6.
  - Only the Marauder can be picked until Act 1 is finished (OD11); the other six are shown greyed out.
  - Matches when: screenshots of the list and the creation screen with the Marauder picked.
  - Needs: D01.
- [x] G06 Passive tree: link line art and class start art (agent loop, 2026-11-28)
  - Game: links between nodes are drawn with line textures in three states (not taken, can be taken,
    taken); each class start shows its own medallion when it is the player's class. In the middle of the
    start, the three coloured bubbles (red, green, blue) show the player's current Strength, Dexterity
    and Intelligence (user, from play, 2026-11-19): they change when gear or passives change them.
  - Values: line and medallion pieces from the UI atlas (`cut_ui_piece.py --find "PassiveSkillScreen"`);
    names **UNVERIFIED**, list them first.
  - Matches when: before and after screenshots of the Marauder's start area at two zoom steps; the
    bubbles show the same Strength, Dexterity and Intelligence as the character panel, and a second
    screenshot after taking a +10 Strength node shows the red bubble 10 higher.
  - Needs: nothing.

- [x] G07 [ART] The other six classes playable (user, 2026-11-29) (agent loop, 2026-12-01)
  - Game: Duelist, Ranger, Shadow, Witch, Templar and Scion can be picked on the creation screen (G05). Each
    starts in its own place on the passive tree, with its own start medallion and its own first links
    (Marauder bottom left, Duelist bottom, Ranger bottom right, Shadow right, Witch top, Templar top left,
    Scion in the centre), its own starting weapon and its own first skill gem.
  - Values: T:characters rows 0–6 (start Strength / Dexterity / Intelligence, life, mana); the start node
    of each class from the passive tree data (`PassiveTree` already looks one up per class: check every
    class finds its own); start weapons and gems from T:characterstartitems (or the `Characters` row's
    start items); sprites per class from the Blender pipeline as for the Marauder (one `[ART]` step per class).
  - Matches when: one screenshot per class of the passive tree opened on its start (zoomed out, so its place
    on the tree shows) and one in The Twilight Strand with its weapon; `notes.txt` logs each class's start
    node id, attributes and start items.
  - Needs: G05, G06. Changes OD11 (Marauder only until Act 1 is finished).
  - Done (agent loop, 2026-12-01): only the Witch, spec 083 (sprites, start kit, Fireball, Arcane Surge
    Support without its effect). The five other classes are G09-G13 below (user, 2026-12-03).

Rule for G08-G13 (user, 2026-12-03): **only the gems the class needs to start**: its `StartSkillGem` (dropped
by the Hungry Corpse, C04) and its `StartSupportGem` (in the Large Chest, C05), from T:characters and the
start-items data file spec 083 made. No quest reward gems of the class yet (T:questrewards `a1q1` r0-35 stay for
later). Each gem works in play (numbers from the Phase F rule) and its tooltip shows its level 1 numbers. The
class's sprites come from `art/models/characters/<folder>/` with the Witch's pipeline and settings (spec 083,
Scope 2): idle, run, attack1, flinch and death; plus a sheet for the start skill's own attack motion when the
unarmed attack does not fit it (a bow shot for the Ranger, a throw for the Scion). Skill effects from the
game's particle data as in F19/F20. One spec may be split (sprites + kit, then the gems) if a run gets too large.
**Matches when** (each of them): screenshots of the creation screen with the class picked, the class in The
Twilight Strand with its start weapon, the start gem in use on Drowned with the support linked, and the passive
tree on its start; `notes.txt` logs the class's start node, attributes, start items, and the gem numbers (mana
cost, damage of one use against a fixed target, with and without the support).

- [x] G08 The Witch's Arcane Surge Support effect (user, 2026-12-03) (agent loop, 2026-12-03)
  - Game: after the linked spells have spent enough mana, the player gets Arcane Surge for 4 s: more spell
    damage, 20 % increased cast speed and 30 % increased mana regeneration (buff icon shown).
  - Values: T:skillgems r342 `SupportGemArcaneSurge`; constant stats T:grantedeffectstatsets r8759
    `[4000, 20, 30]`; level 1 mana threshold and spell damage from T:grantedeffectstatsetsperlevel (`GemType`
    comments name the rows). The buff icon from the game's buff definitions.
  - Matches when: a screenshot of the Witch casting Fireball with the buff icon up; `notes.txt` logs the mana
    spent until the buff, its duration, cast time and Fireball damage with and without the buff.
  - Needs: G07 (spec 083).
- [x] G09 [ART] The Ranger playable (user, 2026-12-03) (agent loop, 2026-12-03)
  - Values: T:characters r3; model `art/models/characters/hunter/`; start weapon Crude Bow (T:baseitemtypes
    r617, two-handed, sockets green); start gem **Burning Arrow** (T:skillgems r139, new) and support
    **Momentum Support** (r341, already in `GemType`). Needs a bow attack sheet and arrows: Burning Arrow is a
    bow projectile attack (firing an arrow; an unarmed Ranger cannot use it, as in the game).
  - Needs: G07 (spec 083).
  - Done so far (agent loop, 2026-12-03): spec 099-ranger-playable, Make the Ranger playable with her own sprites, start bow, and her two start gems.
- [x] G10 [ART] The Duelist playable (user, 2026-12-03) (agent loop, 2026-12-03)
  - Values: T:characters r4; model `art/models/characters/swordsman/`; start weapon Rusted Sword
    (T:baseitemtypes r507); start gem **Double Strike** (T:skillgems r18, new) and support **Chance to Bleed
    Support** (r329, already in `GemType`).
  - Needs: G07 (spec 083).
- [x] G11 [ART] The Shadow playable (user, 2026-12-03) (agent loop, 2026-12-03)
  - Values: T:characters r5; model `art/models/characters/trickster/`; start weapon Glass Shank
    (T:baseitemtypes r418); start gem **Viper Strike** (T:skillgems r80, new: hits that poison) and support
    **Chance to Poison Support** (r330, new). Poison as a damage over time on the target (number shown in
    `notes.txt`).
  - Needs: G07 (spec 083).
- [x] G12 [ART] The Templar playable (user, 2026-12-03) (agent loop, 2026-12-03)
  - Values: T:characters r6; model `art/models/characters/templar/`; start weapon Driftwood Sceptre
    (T:baseitemtypes r589); start gem **Holy Strike** (T:skillgems r744, new) and support **Hallow Support**
    (r854, new), both as the installed game's data gives them (game data beats the wiki, OD13).
  - Needs: G07 (spec 083).
- [x] G13 [ART] The Scion playable (user, 2026-12-03) (agent loop, 2026-12-03)
  - Values: T:characters r2; model `art/models/characters/adventurer/`; start weapon Rusted Sword
    (T:baseitemtypes r507); start gem **Spectral Throw** (T:skillgems r209, new: throws a copy of the weapon
    that flies out and back) and support **Prismatic Burst Support** (r735, new). The Scion is unlocked from
    the start in this game (no Act 3 rescue).
  - Needs: G07 (spec 083).
- [x] G14 Every exit and the waypoint on the minimap and the Tab map, as in the base game (user, 2026-12-09) (agent loop, 2026-12-10)
  - Game: the minimap and the Tab overlay map show each area transition of the zone with the game's
    orange door icon, and the waypoint with its waypoint icon, once the player has explored that spot;
    both maps show all of them at once (The Coast has three doors, the Mud Flats three, the Submerged
    Passage three). Today `ExploredArea` and `Minimap`/`OverlayMap` know one exit only and draw it as a
    gold diamond, and the minimap has no waypoint icon (W:Minimap).
  - Values: the door and waypoint icons from the game's UI art (look for the minimap icon sheet, e.g.
    `MinimapIcons`, area transition and waypoint entries); if they are not found, cut the door icon from
    the user's captures (orange arch, about 16x22 px at 2560x1440, e.g.
    `C:\Projects\poe-extract\captures\1_1_2\overlay_1.png` at 629,727; the doors of every capture are
    listed in its `doors.txt`) and say so. The icon keeps the same size on screen whatever the map's
    zoom. **UNVERIFIED** icon sizes beyond what the captures show.
  - Matches when: in Lioneye's Watch (two exits and a waypoint) screenshots of the minimap and of the Tab
    map show both doors and the waypoint with the game's icons, next to the matching part of
    `captures\1_1_town\overlay_1.png`; `notes.txt` logs each drawn icon (kind, tile, target area) and
    that an unexplored exit is not drawn; the Strand still shows its one exit.
  - Needs: nothing.

### Phase Z — The zones of Act 1, in play order

Rules for every item of this phase:
- `Zxx-CAP [USER]`: the user plays to the zone in the real game, opens the full map overlay with the zone
  fully explored and saves one screenshot per screen-full to `C:\Projects\poe-extract\captures\<area id>\`.
  Then mark exits, waypoint, quest objects and boss room on a copy. Done when the files exist.
- **Captures (2026-12-09):** every Act 1 zone is captured. `C:\Projects\poe-extract\captures\ACT1_ZONES.md`
  lists each zone's folder, its doors (screenshot pixel and target), the links between zones, which
  zones are sections of one area (Upper Prison: Quarters and Chambers; Cavern of Anger: Merveil's Lair)
  and what is out of scope (league mechanics, lore, Labyrinth, Act 2). Use `overlay_N*.png` as the map
  input, never the `_marked` copies.
- `Zxx-MAP`: run `overlay_to_map.py` (T-item `T01` first if the zone needs several screenshots), write the
  `.map`, `.properties` and `.objects`, set `map=` in `resources/areas/act1.areas`, wire the exits (C08),
  the waypoint (D08) and the packs of rule R4. Monsters whose sprites do not exist yet are left out and
  listed in the summary. **Matches when**: an overview screenshot and three play screenshots; `notes.txt`
  logs area id, name and level equal to T:worldareas, each exit's target and arrival point, the waypoint
  state, and over 5 new instances: pack ids used ⊆ rule R4's list, pack sizes inside min–max, one sample
  monster's life equal to rule R1; frame time as R3. Every
  door of the zone's `doors.txt` (the ones not marked `-`) is an exit in the map, and the minimap and
  the Tab map show each one, and the waypoint where there is one, with the game's icons (G14);
  `notes.txt` lists them.
- `Mxx [ART]`: sprite sheets (idle, walk, attack, cast if it has a spell, flinch, death) for one model
  family, as C01 (same "Matches when"). The model is the `AOFiles` path of the T:monstervarieties row
  given. Needs nothing unless it says so.
- `Mxx` (no tag): the monster's behaviour. Numbers by rule R1 from the row given; its skills are the row's
  `GrantedEffectsKeys` (cast time in T:grantedeffects). **Matches when**: screenshots of each skill in
  use; `notes.txt` logs life, hit range, attack time and each skill's use count over a 60 s fight.
- `Bxx`: a unique monster or act boss; as `Mxx`, plus the boss bar where the game shows one.

**Lioneye's Watch**
- [x] Z01-CAP [USER] Capture Lioneye's Watch (`1_1_town`) (2026-11-20: one full-map overlay screenshot,
  2560x1440, `C:\Projects\poe-extract\captures\1_1_town\overlay_1.png`; Nessa, Bestel, Tarkleigh, the
  waypoint and the exits are marked on it)
- [x] Z01-MAP Build Lioneye's Watch (agent loop, 2026-11-20)
  - Game: the town. No monsters; skills and damage are off; life, mana and flasks are refilled on entry
    (W:Town); it never resets (D13). Stash, waypoint, noticeboard. Arriving from the Strand sets
    `Visited-1_town`. Music `Act1_Encampment` (T:music r5).
  - Matches when (besides the phase rule): `notes.txt` logs life, mana and flask charges full on entry and
    "skill use in town = refused".
  - Needs: Z01-CAP, C08.
- [x] M01 [ART] Town NPC sprites: Nessa, Tarkleigh, Bestel (agent loop, 2026-11-20)
  - Values: T:npcs r1, r0, r2 (models under `Metadata/NPC/Act1/`); idle sheet only, 8 directions.
  - Needs: nothing.
- [x] Z01-NPC Nessa, Tarkleigh and Bestel stand in town and can be talked to (agent loop, 2026-11-27)
  - Game: Nessa stands next to the stash; Tarkleigh on the raised ground right of the gate to The Coast
    (W:Vendor); Bestel near the noticeboard (**UNVERIFIED**). Hovering shows the name; a click opens D02.
  - Matches when: screenshots of each NPC with the name label and of Tarkleigh's menu opened by a click;
    the full "Enemy at the Gate" run logs: kill Hillock → enter town → reward (D04) → "Quest Complete".
  - Needs: Z01-MAP, M01, D03, D04.

**The Coast and The Tidal Island**
- [x] Z02-CAP [USER] Capture The Coast (`1_1_2`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_2\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [x] Z02-MAP Build The Coast (level 2, waypoint, exits to town, Mud Flats, Tidal Island) (agent loop, 2026-12-12)
  - Needs: Z02-CAP, Z01-MAP, G14.
- [x] M02 [ART] Crabs: Savage Crab (three sizes) and the four small crabs (agent loop, 2026-12-11)
  - Values: T:monstervarieties r4607, r4614, r4621 (`CrabParasite…`), r6586–6589 (Kelp, Shore, Coconut,
    Spider Crab).
  - Done so far (agent loop, 2026-12-11): spec 129-kelp-shore-crab-sprites, Sprites for the Kelp Crab and the Shore Crab of The Coast.
  - Done so far (agent loop, 2026-12-11): spec 130-coconut-spider-crab-sprites, Sprites for the Coconut Crab and the Spider Crab of The Coast.
- [x] M03 Coast crabs (agent loop, 2026-12-11)
  - Values: Savage Crab small r4607: life 55, damage 70, experience 50, 1005 ms, speed 25; medium r4614:
    83 / 158 / 75, speed 34; large r4621: 120 / 216 / 120, speed 47 (80 % of crab packs have one). Kelp
    Crab r6586 85 / 60 / 50, Shore Crab r6587 78 / 65, Coconut Crab r6588 90 / 50, Spider Crab r6589 83 /
    75; all 1500 ms. Plain melee. Level 2 base: life 26, damage 5.56.
  - Needs: M02, B01.
  - Done so far (agent loop, 2026-12-11): spec 134-kelp-shore-crab-monsters, The Kelp Crab and the Shore Crab of The Coast fight with their own numbers.
  - Done so far (agent loop, 2026-12-11): spec 133-savage-crab-monster, The Savage Crab of The Coast fights with its own numbers in three sizes.
  - Done so far (agent loop, 2026-12-11): spec 135-coconut-spider-crab-monsters, The Coconut Crab and the Spider Crab of The Coast fight with their own numbers.
- [x] M04 Coast Drowned and Gravel Eaters (agent loop, 2026-12-11)
  - Values: Drowned of the Coast `ZombieDrowned1–3` r1207–1211: damage 180 (twice the Strand's 90), the
    rest as the Strand's. Gravel Eater r531: as the Sand Spitter but hidden in the sand until the player
    comes near (emerge animation), reach up to 50 units.
  - Needs: C02.
  - Done so far (agent loop, 2026-12-11): spec 131-coast-drowned, The Drowned of The Coast, with their own numbers and packs.
  - Done so far (agent loop, 2026-12-11): spec 137-gravel-eater-sprites, Sprites for the Gravel Eater of The Coast, with its rise out of the sand.
  - Done so far (agent loop, 2026-12-11): spec 139-gravel-eater-monster, The Gravel Eater of The Coast hides in the sand, rises when the player comes near and spits from further away.
- [x] M05 [ART] Cannibals (male, female, Fire-eater) (agent loop, 2026-12-11)
  - Values: T:monstervarieties r2964, r2924, r2992.
  - Done so far (agent loop, 2026-12-11): spec 141-male-cannibal-sprites, Sprites for the male Cannibal of The Coast, with his club.
  - Done so far (agent loop, 2026-12-11): spec 142-female-cannibal-sprites, Sprites for the female Cannibal of The Coast, with her dagger.
- [ ] M06 Cannibals
  - Values: Cannibal r2964 / r2924: life 100, damage 100, experience 100, attack 1995 ms, speed 38; skills
    melee and `ScavengerThrow` (a thrown weapon); the "ThrowFire" kinds r2967 / r2931 throw fire that burns
    on the ground. Cannibal Fire-eater r2992: 144 / 120 / 120, speed 44, breathes fire
    (`GTCannibalFlameBreathe`).
  - Needs: M05, A04.
  - Done so far (agent loop, 2026-12-11): spec 144-cannibal-monsters, The male and female Cannibals of The Coast fight in melee with their own numbers.
  - Done so far (agent loop, 2026-12-11): spec 145-cannibal-fire-eater-monster, The Cannibal Fire-eater of The Coast fights in melee with his own numbers.
  - Done so far (agent loop, 2026-12-11): spec 146-cannibal-rock-throw, The male and female Cannibals throw a rock at the player before they close in.
  - Done so far (agent loop, 2026-12-11): spec 147-cannibal-firethrower-male-sprites, Sprites for the fire-throwing male Cannibal of The Coast, with his club and torch.
  - Done so far (agent loop, 2026-12-12): spec 150-cannibal-firethrower-female-sprites, Sprites for the fire-throwing female Cannibal of The Coast, with her dagger and torch.
  - Done so far (agent loop, 2026-12-12): spec 151-cannibal-firethrower-monsters, The fire-throwing male and female Cannibals of The Coast fight in melee with their own numbers.
  - Done so far (agent loop, 2026-12-12): spec 153-cannibal-fire-eater-breath, The Cannibal Fire-eater breathes fire at the player, drawn with the game's own fire-spray particles.
- [ ] B10 Fire Fury (The Coast's unique)
  - Values: r2927 `CannibalFemaleBossWitch`: life 180, damage 126, experience 180, speed 44; skills
    `FemaleCannibalBossFireStorm`, `FireFuryFlameWhip`, `FireFurySummonExplodingSkeletons`,
    `FemaleCannibalBossFlameDash`; comes with pack [638] (6–8 cannibals). Level 2: life 26 × 1.8 × 7.98 =
    373.
  - Needs: M06.
- [x] Z03-CAP [USER] Capture The Tidal Island (`1_1_2a`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_2a\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [x] Z03-MAP Build The Tidal Island (level 3, no waypoint, exit to The Coast) (agent loop, 2026-12-12)
  - Needs: Z03-CAP, Z02-MAP.
- [ ] M07 [ART] Water elementals
  - Values: T:monstervarieties r1144 (Tide Strider); the same model serves r1161, r1135, r1151.
- [ ] M08 Tide Strider
  - Values: r1144: life 108, damage 113, experience 135, 1500 ms, speed 20; cold melee, a cleave
    (`WaterElementalCleave`) and a lobbed water ball (`WaterElementalMortar`). It rises out of water.
  - Needs: M07, A04.
- [ ] B11 Hailrake and "Mercy Mission"
  - Game: Nessa asks for a medicine chest (T:npctalk r5), Bestel says where (r62); on The Tidal Island
    Hailrake guards it; the Medicine Chest (2×3 quest item, T:baseitemtypes r1539) goes to Nessa (r1),
    who gives the two rewards of rule R5. Journal texts T:queststates r29–34. **UNVERIFIED**: whether the
    chest drops from Hailrake or lies in a container beside him.
  - Values: Hailrake r2969: life 180, damage 126, experience 180, attack 1995 ms, speed 38; skills
    `HailrakeGlacialCascade` (cast 1330 ms, T:grantedeffects r3363), `HailrakeArcticArmour`,
    `HailrakeGlacialHammer`; cold damage (`MonsterImplicitColdHailrake1`). Level 3: life 31 × 1.8 × 7.98 =
    445. Chill and freeze on the player: slower actions, shown as a debuff (B09).
  - Matches when (besides the phase rule): the whole quest logs its flags and journal texts in order and
    the two reward windows show the flasks, then the three supports.
  - Needs: Z03-MAP, M06, Z01-NPC, B08.

**The Mud Flats, The Fetid Pool**
- [x] Z04-CAP [USER] Capture The Mud Flats (`1_1_3`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_3\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z04-MAP Build The Mud Flats (level 4, no waypoint, exits to Coast, Fetid Pool, Submerged Passage)
  - Needs: Z04-CAP, Z02-MAP.
- [ ] M09 [ART] Rhoas
  - Values: T:monstervarieties r469 (Rhoa Mare), r479 (Tercel Rhoa); also used by r480, r484, r487.
- [ ] M10 Rhoas and Dripping Dead
  - Values: Rhoa Mare r469: life 70, damage 100, experience 120, 1395 ms, speed 26; Tercel Rhoa r479: 128
    / 160 / 160, speed 30; both charge from afar (`RhoaShieldCharge`, T:grantedeffects r222). Dripping Dead
    r1238–1250: the Drowned's sheets and numbers with damage 180; the "GraspEmerge" kinds rise from the
    mud. Tide Strider packs [5].
  - Needs: M09, M08.
- [ ] B12 Oozeback Bloom (the Mud Flats' unique)
  - Values: r484: life 126, damage 154, experience 140, speed 34; charge with taunt, an enrage screech, a
    stomp (`GARhoaBossChargeStomp`); a life-draining aura (`MonsterAuraEnemyLifeDegen2_`); with pack [641].
  - Needs: M10.
- [ ] Q01 "Breaking Some Eggs": the glyphs, the wall and the Submerged Passage
  - Game: three Rhoa Nests (T:chests r184–186) each hold one glyph: Haliotis (1×1, T:baseitemtypes
    r1536), Ammonite (1×1, r1537), Roseus (1×2, r1538); each nest is guarded by pack [640]. Putting the
    three in the Strange Glyph Wall lowers the water and opens the way to The Submerged Passage. Rewards
    from Tarkleigh (rule R5). Journal texts T:queststates r20–28; Tarkleigh's lines T:npctalk r32, r37, r38.
  - Matches when: screenshots of a nest, the wall with 0 and 3 glyphs, the open passage; `notes.txt` logs
    the flags (`a1q4-HaveGlyph1..3`, `a1q4-PlacedGlyphs`) and that the exit is locked before.
  - Needs: Z04-MAP, C05, Z01-NPC.
- [x] Z05-CAP [USER] Capture The Fetid Pool (`1_1_3a`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_3a\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z05-MAP Build The Fetid Pool (level 5, no waypoint, exit to The Mud Flats)
  - Needs: Z05-CAP, Z04-MAP.
- [ ] M11 [ART] Skeletons (melee, archer, caster) and the Bone Rhoa
  - Values: T:monstervarieties r714, r584, r649, r487.
- [ ] M12 Skeletons and Bone Rhoas of the pool
  - Values: Ancient Bonestalker r714: life 90, damage 160, experience 100, attack 975 ms, speed 11.
    Ancient Archer r584: 96 / 120 / 120, 1290 ms, reach 40 units, `MonsterSplitArrow`. Bone Rhoa r487: 112
    / 161 / 140, speed 28. All can be raised again by a necromancer (`MonsterNecromancerRaisable`).
  - Needs: M11, A04.
- [ ] M13 [ART] Necromancer
  - Values: T:monstervarieties r448 (also Sawbones r450 and the Diabolist r455).
- [ ] B13 Kadavrus the Defiler and "A Dirty Job"
  - Game: Tarkleigh asks to clear the pool (T:npctalk r44–46); the quest ends when Kadavrus and every
    other monster of the area are dead (`a1q8-Cleared`); reward a Book of Regrets (D12). Journal texts
    T:queststates r54–64.
  - Values: Kadavrus r448: life 320, damage 180, experience 200, attack 1170 ms, speed 14; raises dead
    skeletons (`NecromancerReviveSkeleton`) and summons Bone Rhoas (`SummonBoneRhoa`); pack [639].
  - Matches when: `notes.txt` logs the monsters left counter reaching 0 and the flags; a screenshot shows
    a skeleton being raised.
  - Needs: Z05-MAP, M12, M13, D12, Z01-NPC.

**The Submerged Passage, The Flooded Depths**
- [x] Z06-CAP [USER] Capture The Submerged Passage (`1_1_4_1`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_4_1\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z06-MAP Build The Submerged Passage (level 5, waypoint, exits to Mud Flats, Flooded Depths, Ledge)
  - Game: a cave: dark, with a light around the player (**UNVERIFIED** radius; use the ambient tint).
  - Needs: Z06-CAP, Q01.
- [ ] M14 [ART] Cave monsters: spawn, shield crab, squid
  - Values: T:monstervarieties r970 (Cursed Spawn; r1000 Broodling is the small one), r555 (Cave
    Crustacean), r3327 (Drifting Eye).
- [ ] M15 Cave monsters
  - Values: Cursed Spawn r970: life 55, damage 83, experience 55, 1005 ms, speed 38, packs of 3–8.
    Broodling r1000: 35 / 53 / 35, speed 23, packs of 5–14. Cave Crustacean r555: 140 / 130 / 100, 930 ms,
    speed 20, armour 25 (T:monstertypes r390). Cavern Strider r1161: 165 / 95 / 150, speed 26 (the water
    elemental's skills). Brood Princess r544 (unique): 208 / 96 / 160; summons sirens and exploding spawn.
  - Needs: M14, M08.
- [x] Z07-CAP [USER] Capture The Flooded Depths (`1_1_4_0`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_4_0\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z07-MAP Build The Flooded Depths (level 6, no waypoint, exit to The Submerged Passage)
  - Values: Siren's Spawn r973 (as Cursed Spawn), Deep Crustacean r558 (cold melee), Drifting Eye r3327:
    life 100, damage 150, experience 100, speed 36, a blinding gaze (`GSBlindingGaze`).
  - Needs: Z07-CAP, Z06-MAP, M15.
- [ ] B14 The Dweller of the Deep and its quest
  - Game: Tarkleigh warns about it after the passage is open (T:npctalk r39); it waits at the end of the
    Flooded Depths; reward a Book of Skill (D12). Journal texts T:queststates r48–53.
  - Values: two rows carry the name: r521 (`SandSpitterBoss`: life 120, damage 255, experience 150,
    990 ms, reach 50 units, cold spit and a barrage) and r560 (`ShieldCrabBoss`: life 375, damage 255,
    speed 29, cold melee, a ground slam, summons crabs: pack [642]). **UNVERIFIED** how the two forms
    follow each other: check W:The_Dweller_of_the_Deep_(monster). Level 6: 48 × 3.75 × 7.98 = 1 436 life
    for the crab form.
  - Needs: Z07-MAP, D12, Z01-NPC.

**The Ledge, The Climb**
- [x] Z08-CAP [USER] Capture The Ledge (`1_1_5`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_5\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z08-MAP Build The Ledge (level 6, waypoint, exits to Submerged Passage and Climb)
  - Game: a long path along a cliff; three stones by the waypoint point to the exit (W:Instance).
  - Needs: Z08-CAP, Z06-MAP.
- [ ] M16 [ART] Goatman, Goatman Shaman, Gluttonous Gull, Grinning Totem
  - Values: T:monstervarieties r237, r284, r1672, r1094.
- [ ] M17 Ledge monsters
  - Values: Rattling Bones r725 and Ancient Archer r584 (as M12). Cannibals of the Ledge r2965, r2925,
    r2994 (as M06). Goatman r237: life 110, damage 165, experience 110, 1200 ms, speed 25, leaps onto the
    player (`GoatmanLeapSlam`, 1230 ms, T:grantedeffects r822). Gluttonous Gull r1672: 130 / 156 / 130,
    1110 ms, speed 27, lobs blood, eats corpses. Grinning Totem r1094–1097 (10 % of packs have one): life
    400, does not move, one aura each: slows the player, heals monsters, more monster damage, more monster
    speed (T:mods `MonsterTotemAura…`).
  - Needs: M16, M12, M06.
- [ ] B15 Kuduku, the False God
  - Values: r1083: life 360, damage 120, experience 200, cannot move; casts `KudukuShockNova` and
    `KudukuSparkExtraProj`; stands near the end of The Ledge (W:Kuduku,_the_False_God). The Faun (r281) is
    league content and left out (base game only).
  - Needs: M17.
- [x] Z09-CAP [USER] Capture The Climb (`1_1_6`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_6\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z09-MAP Build The Climb (level 7, waypoint, exits to Ledge and Lower Prison)
  - Needs: Z09-CAP, Z08-MAP.
- [ ] M18 [ART] Dreadwheel
  - Values: T:monstervarieties r5715.
- [ ] M19 Climb monsters and Ironpoint the Forsaken
  - Values: Goatman r237; Goatman Shaman r284: life 100, damage 150, experience 100, 1125 ms, speed 23,
    casts fireballs (`MonsterFireballContactPos`) and Molten Shell. Burning Bowman r598: as the Ancient
    Archer with `MonsterBurningArrow`. Dreadwheel r5715 / r5721: 128 / 101 / 150, 1500 ms, speed 30, rolls
    at the player (`CorpseWheelCharge`). Unique Ironpoint the Forsaken r580: 198 / 126 / 180, 1995 ms,
    reach 40 units, `SkeletonForsakenRainOfArrows` and `SkeletonForsakenSplitArrow`, with pack [646].
  - Needs: M18, M17.

**The Prison**
- [x] Z10-CAP [USER] Capture The Lower Prison (`1_1_7_1`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_7_1\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z10-MAP Build The Lower Prison (level 8, waypoint, exits to Climb and Upper Prison)
  - Game: indoors, corridors and cells. Entering it starts "The Caged Brute" (`Visited-1_7`); Nessa then
    offers the `a1q2b` supports (T:npctalk r10, r11).
  - Needs: Z10-CAP, Z09-MAP.
- [ ] M20 [ART] Prison monsters: Ghoul, Cell Crawler
  - Values: T:monstervarieties r9527, r9528.
- [ ] M21 Lower Prison monsters and Chatters
  - Values: Brittle Thief r723: life 90, damage 100, 1605 ms, speed 11. Brittle Poacher r607: archer with
    lightning arrows. Ghoul r9527: 115 / 173 / 115, 1005 ms, speed 52, `PrisonGhoulBloodRage`. Rotting
    Damned r1312–1316: as the Drowned, damage 180. Cell Crawler r9528: 100 / 133 / 100, 1200 ms, speed 31,
    maims on hit. Diabolist r455 (one with each skeleton or zombie pack): 240 / 135 / 150, speed 13, raises
    skeletons and casts Enfeeble. Unique Chatters r577: 200 / 200 / 100, 1605 ms, `ChattersIceCrash`,
    throws his shield, blocks 40 % of attacks, cold damage aura; pack [647].
  - Needs: M20, M12, M13.
- [x] Z11-CAP [USER] Capture The Upper Prison with the Warden's Quarters and Chambers (`1_1_7_2`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_7_2\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z11-MAP Build The Upper Prison (level 9, no waypoint, exits to Lower Prison and Prisoner's Gate)
  - Game: holds the Warden's Quarters (Piety speaks and vanishes: set `SeenPietyPrison`) and, after a trail
    of blood, the Warden's Chambers (Brutus). The door to Prisoner's Gate opens when Brutus dies; after
    leaving that way the player cannot come back through it (W:The_Upper_Prison).
  - Values: Brittle Bleeder r615 (archer, `MonsterPuncture`: bleeding), Axiom Frostguard r649 and Axiom
    Thunderguard r695: life 84, damage 60, experience 120, 1605 ms, speed 9, reach 46 units, cold or
    lightning bolts. Unique Sawbones r450: 320 / 180 / 200, raises skeletons, casts Vulnerability, pack
    [649] (6–8 Brittle Thieves r752 that cause bleeding).
  - Needs: Z11-CAP, Z10-MAP, M21.
- [ ] M22 [ART] Brutus
  - Values: T:monstervarieties r156 (`Metadata/Monsters/Brute/BossBrute`), with his hook chain.
- [ ] B16 Brutus, Lord Incarcerator, and "The Caged Brute"
  - Game: the arena door locks behind the player. Brutus hits slowly and hard: a ground slam to dodge, a
    hook that pulls the player to him, later a multi-slam and spikes rising from the ground, and skeletons
    called down from hanging cages (W:Brutus,_Lord_Incarcerator). He explodes shortly after dying. Then
    Tarkleigh gives the `a1q2` reward. Journal texts T:queststates r5–11; music `Act1_Brutus` (T:music r15).
  - Values: r156: life 720, damage 350, experience 200, attack 1650 ms, speed 44, reach 11 units; skills
    `BrutusHook` (800 ms, T:grantedeffects r2415), `BrutusGroundSlam` (1000 ms, r4060), `BrutusMeleeAttack`,
    `EmptyActionAttackBrutusMultiSlam` + `BrutusMultiSlamImpact`, `BrutusSpikedGround` (1000 ms, r4028);
    mods `MonsterQuestBossAct1_` (T:mods r4130: +250 % experience, one rare drop for sure),
    `StunRepeatImmunityActBoss` (r23705: no stun for 2000 ms after a stun), `BossHealOnPlayerDeath`; armour
    50, evasion 20 (T:monstertypes r484). Level 9: life 70 × 7.2 × 7.98 = 4 022; hit 10.7 × 3.5 × 1.7 =
    63.7 ± 15 %. At which life each phase starts is not in the tables: **UNVERIFIED** (use 66 % and 33 %).
  - Matches when: screenshots of each attack, the boss bar, the locked door and the open exit;
    `notes.txt` logs his life, hit range, each skill's use count and the quest flags.
  - Needs: Z11-MAP, M22, B06, Z01-NPC.

**Prisoner's Gate, The Ship Graveyard and its cave**
- [x] Z12-CAP [USER] Capture Prisoner's Gate (`1_1_8`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_8\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z12-MAP Build Prisoner's Gate (level 10, waypoint, exits to Upper Prison and Ship Graveyard)
  - Game: the road inland is closed by Piety's barrier (`a1q9-SeenBlockage`, journal T:queststates r69–72;
    Tarkleigh T:npctalk r49–51); it stays closed in Act 1 (OD12). The waypoint is switched on when Brutus
    dies.
  - Needs: Z12-CAP, B16.
- [ ] M23 [ART] Flame Hellion
  - Values: T:monstervarieties r354.
- [ ] M24 Prisoner's Gate monsters and its two uniques
  - Values: Flame Hellion r354: life 100, damage 185, experience 100, 1500 ms, speed 43. Bearded Devil
    r256: goatman with lightning damage, 110 / 110 / 110. Bearded Shaman r300: 100 / 150 / 100, 1125 ms,
    casts `MonsterShockNova` and `MonsterSpark`. Gravel Eater r531. Ungulath r308: 350 / 200 / 200, plants
    fireball totems, Molten Shell, pack [650]. The Burning Menace r376: 320 / 200 / 200, speed 52, leaves
    burning ground, pack [651].
  - Needs: M23, M17.
- [x] Z13-CAP [USER] Capture The Ship Graveyard (`1_1_9`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_9\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z13-MAP Build The Ship Graveyard (level 11, waypoint, exits to Prisoner's Gate, the cave, Cavern of Wrath)
  - Game: entering it lets Nessa give "The Siren's Cadence" (`Visited-1_9`, T:npctalk r15).
  - Needs: Z13-CAP, Z12-MAP.
- [ ] M25 [ART] Ghost pirates and Captain Fairgraves
  - Values: T:monstervarieties r184, r188, r195, r571; the NPC form T:npcs r4.
- [ ] M26 Ship Graveyard monsters
  - Values: Murk Runner r480 (as the Tercel Rhoa). Fetid Shambler r1321 (as the Drowned, damage 180,
    packs of 3–7). Spectral Swashbuckler r184: life 144, damage 126, experience 120, 1500 ms, speed 46,
    Spectral Throw, blocks 20 %. Seething Brine r1135: water elemental with `MonsterColdSnap`. Slimy
    Bloodsucker r990: spawn that rises from the ground, packs of 5–12.
  - Needs: M25, M10, M15.
- [x] Z14-CAP [USER] Capture The Ship Graveyard Cave (`1_1_9a`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_9a\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z14-MAP Build The Ship Graveyard Cave (level 12, no waypoint, exit to The Ship Graveyard)
  - Values: Cursed Mariner r188: life 100, damage 165, 1500 ms, speed 42, Flicker Strike (teleports to the
    player). Spectral Bowman r195: 96 / 120 / 120, reach 40 units, Puncture and Lightning Arrow. Seething
    Brine r1151 (ice nova). Fathom Screamer r971 (spawn). Scrabbling Menace r554 (shield crab; curses with
    Vulnerability on hit). Unique Stranglecharm r1132: 252 / 113 / 180, ice nova, cleave, cold snap, a
    chilling aura.
  - Needs: Z14-CAP, Z13-MAP, M26.
- [ ] B17 Captain Fairgraves and "The Marooned Mariner"
  - Game: Fairgraves stands by his wreck in The Ship Graveyard as an NPC (T:npctalk r164–172) and asks
    for the Allflame (1×2 quest item, T:baseitemtypes r1540), held by the slave girl's corpse at the deep
    end of the cave. Giving it to him (r170) turns him hostile; when he dies Bestel gives a Book of Skill
    (r68, r70). Journal texts T:queststates r35–44.
  - Values: monster r571: life 225, damage 204, experience 150, attack 1605 ms, speed 17, armour 25;
    skills `FairgravesThrownWeapon` (1000 ms, T:grantedeffects r2896), `SummonRagingSpiritFairgraves`;
    resists fire (W:Captain_Fairgraves_(monster)); mod `MonsterQuestBossAct1_`. Level 11: life 87 × 2.25 ×
    7.98 = 1 562.
  - Matches when: screenshots of the NPC talk, the corpse with the Allflame label, the fight;
    `notes.txt` logs the flags (`a1q6-HaveAllFlame`, `-DeliveredAllFlame`, `-FairgravesAggro`,
    `-KilledFairgraves`) and the passive point gained.
  - Needs: Z14-MAP, D12, Z01-NPC.

**Merveil's Caverns**
- [x] Z15-CAP [USER] Capture The Cavern of Wrath (`1_1_11_1`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_11_1\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z15-MAP Build The Cavern of Wrath (level 12, waypoint, exits to Ship Graveyard and Cavern of Anger)
  - Game: entering it lets Nessa give the `a1q3` reward (`Visited-1_11`, T:npctalk r16, r17). Music
    `Act1_CaveVocal` (T:music r18).
  - Needs: Z15-CAP, Z13-MAP.
- [ ] M27 [ART] Sirens and Merveil's two forms
  - Values: T:monstervarieties r549 (Singing Siren; also r540, r541, r536, r538, r544), r169 (Merveil,
    the Siren), r171 (Merveil, the Twisted), r3773 (Resplendent Construct), r5219 (Brine Vassal).
- [ ] M28 Cavern monsters
  - Values: Singing Siren r549: life 102, damage 152, experience 120, 1005 ms, speed 21, a screech
    (`SeaWitchScreech`) and a wave. Merveil's Daughter r540 (summons spawn), Merveil's Attendant r541
    (summons exploding spawn). Unstable Larva r994: spawn that runs up and explodes
    (`SpawnSuicideExplosion`). Ashen Buccaneer r192 (ghost, burns mana). Obsidian Eater r519 (lightning
    spitter). Brine Vassal r5219: 115 / 130 / 100, 1755 ms, leaves tar. Uniques Amarissa r538 (lightning)
    and Ambrosia r536 (fire, inside a treasure chest: W:The_Cavern_of_Anger): 208 / 96 / 160.
  - Needs: M27, M26.
- [x] Z16-CAP [USER] Capture The Cavern of Anger with Merveil's Lair (`1_1_11_2`) (2026-12-09: `C:\Projects\poe-extract\captures\1_1_11_2\`, one screenshot per section, doors in `doors.txt`; read `captures\ACT1_ZONES.md` first)
- [ ] Z16-MAP Build The Cavern of Anger (level 13, no waypoint, exits to Cavern of Wrath and the act's end)
  - Game: a maze; piles of gold show the way to Merveil's Lair in the upper right (W:The_Cavern_of_Anger).
  - Needs: Z16-CAP, Z15-MAP, M28.
- [ ] B18 Merveil, the Siren (first form)
  - Game: fought in her lair among gold. She walks, hits in melee, fires a barrage of ice spears, calls an
    ice storm that leaves chilled ground, summons spinning animated weapons and brings statues to life
    (W:Merveil,_the_Siren). When her life is gone the gold turns to bones and the second form begins.
    Music `Act1_BossFight` (T:music r19).
  - Values: r169: life 650, damage 240, experience 200, attack 1455 ms, speed 36; skills `Melee`,
    `MerveilIceSpear` (1770 ms, T:grantedeffects r3813), `MerveilTeleport`, `MerveilAnimateWeapon`,
    `MerveilIcestorm` (900 ms, r1434), `MerveilSummonStatue` (statues r3773 / r3774: life 650, damage 260,
    speed 12, no drops, pack [654]); mods `MonsterActBossAct1` (T:mods r4141), `StunRepeatImmunityActBoss`,
    `BossHealOnPlayerDeath`. Level 13: life 107 × 6.5 × 7.98 = 5 550; hit 14.74 × 2.4 × 1.7 = 60 ± 30 %.
  - Needs: Z16-MAP, B06.
- [ ] B19 Merveil, the Twisted (second form) and the end of "The Siren's Cadence"
  - Game: the sea-monster form: geysers under the player that hit fast for cold damage, summoned larvae and
    daughters, a screech, a cold wave and lobbed water (W:Merveil,_the_Siren). Her death opens the lair's
    exit; journal T:queststates r12–19; Nessa r18, Tarkleigh r35, Bestel r59. Then OD12's ending.
  - Values: r171: life 560, damage 314, experience 200, attack 1005 ms, speed 27; skills `MerveilGeyser`
    (1000 ms, r3816), `MerveilMultiGeyser`, `MerveilTeleport`, `MerveilSummonDaughters`,
    `MerveilSummonSpawn` (pack [653]), `MerveilSeaWitchScreech`, `MerveilSeaWitchGlacialCascade`,
    `MerveilMortar`, `SeawitchWaveGeometrySpellMerveil`. Level 13: life 107 × 5.6 × 7.98 = 4 782.
  - Matches when: screenshots of both forms and of each attack, the boss bar refilled for the second
    form; `notes.txt` logs both life totals, the skill use counts, the flags (`a1q3-KilledSeaWitch`) and
    the act-end screen.
  - Needs: B18.

### Phase T — Tools

- [x] T01 Join several overlay screenshots of one zone into one picture (not needed, 2026-12-09: every Act 1 zone fits in one overlay screenshot)
  - Game: zones larger than one screen (The Coast, The Ledge, the prisons) need several screenshots.
  - Values: a script next to `overlay_to_map.py` that lines up overlapping screenshots (the overlay is
    drawn at a fixed scale) and writes one PNG; no un-rotation (D16).
  - Matches when: two overlapping halves cut from `C:\Projects\poe-extract\map_screenshot.png` join back to
    a picture equal to the original within 2 px, and `overlay_to_map.py` gives the same 455×300 grid.
  - Needs: nothing.
- [x] T02 Read the game's particle effect files (`.pet`, `.trl`, `.ao` / `.epk`) (user, 2026-12-01) (agent loop, 2026-12-01)
  - Game: about 40,000 `.pet` files (`C:\Projects\poe-extract\outll_files.txt`) describe the particle
    emitters of every effect; `.trl` the trails; a skill's `.ao` / `.epk` says which of them it plays,
    where (bone or point) and when.
  - Values: extract the raw files with `poe_data_tools.exe` (PoE closed) and write a script
    `C:\Projects\poe-extract\scripts\export_particles.py <effect .ao or .pet> <out file>` that writes a plain
    text file the Java code reads: per emitter its texture (and flip-book frames), blending, count / rate,
    lifetime, speed, direction / spread, gravity, size, rotation and colour / alpha over life (the curves as
    key points), and its start time and position from the `.ao` / `.epk`. **UNVERIFIED** how the files are
    stored (believed to be UTF-16 text with a version line, curves as key lists): test on
    `metadata/particles/groundslam.pet` first and log the format found in GAME_DATA.md. Fields not
    understood are kept by name in the output, not dropped. The textures it names are dumped to PNG as
    `export_effect_art.py` does.
  - Matches when: the script runs on Fireball's, Heavy Strike's and Ground Slam's effects and `notes.txt`
    shows each emitter's values next to the raw file lines they came from; GAME_DATA.md documents the format.
  - Needs: nothing.

### Phase S — Saving, sound, last checks

- [x] S01 Save and load the character (one basic JSON file per character, OD8) (agent loop, 2026-11-28)
  - Game: everything about the character is kept between sessions: class, name, level, experience, passive
    tree, items with sockets and gems (level and experience), flasks, stash, quest flags, waypoints.
    Zone instances are not kept. A character that logs in appears in the town.
  - Matches when: a scenario saves, restarts the game and loads; `notes.txt` logs a checksum of the listed
    state before and after (equal), and the inventory screenshots match.
  - Needs: the systems to save (at least C06, D08, D10, D12).
- [x] S02 Music per area (agent loop, 2026-11-28)
  - Values: T:music r4–19, one row per area, column `SoundFile` (file names without the folder): Strand,
    Coast, Tidal Island, Mud Flats = `Act1_SandBeach`; town = `Act1_Encampment`; Fetid Pool =
    `Act3_Sewers`; Submerged Passage, Flooded Depths = `Act1_Cave`; Ledge, Climb, Prisoner's Gate =
    `Act1_Cliff`; prisons = `Act6_Prison`; Brutus = `Act1_Brutus`; Ship Graveyard = `Act1_DarkBeach`;
    caverns = `Act1_CaveVocal`; Merveil = `Act1_BossFight`. The files are in the game's
    FMOD `.bank` files (`BankFile` column): **UNVERIFIED** that they can be unpacked; test one first.
    Tracks cross-fade over about 2 s on a zone change.
  - Matches when: `notes.txt` logs the track playing in each built area and the change at a boss.
  - Needs: nothing.
- [x] S03 Sound effects for hits, skills, pick-up and UI (agent loop, 2026-11-29)
  - Values: tables `soundeffects`, `impactsounddata`, `footstepaudio` (not dumped); same `.bank` question
    as S02.
  - Matches when: `notes.txt` logs each sound event fired in a 60 s fight.
  - Needs: S02.
- [x] S04 Check every number against the tables (replaces the old "balancing pass") (agent loop, 2026-11-29)
  - Game: there is nothing to balance by hand: every value comes from a table row.
  - Values: one scenario that walks the data files (monsters, gems, flasks, item bases, quests) and prints
    each value next to the table value read at build time.
  - Matches when: `notes.txt` ends with "mismatches = 0", or lists them.
  - Needs: everything built so far.

### Phase QA — Look and feel against the real game (after every feature above, user 2026-11-27)

Shared rule for every QA item: capture our game in the same place and moment, find the same view in
the real PoE 1 (references in this order: the game's own files and art, then still frames from
gameplay videos with `tools/agent-loop/video-frames.py`, then wiki pictures and Reddit screenshots
through `web-cache.py`), and fix everything that differs and can be fixed. A difference is anything
a player would notice: wrong or placeholder art (drawn shapes instead of the game's texture), size on
screen, colour and lighting, position, font, timing, speed, missing effects. The spec lists each
difference found as one AC. Drawn placeholders are replaced by the game's own art
(`export_doodads.py` / `smd_to_gltf.py` → `make_sprites.py` / `make_doodad_sprites.py`, as was
done for `barrel1old`). A difference that needs something not available (a model that can't be
exported, a sound bank that can't be unpacked) is written in the item's notes, not faked.
`notes.txt` names the video id and time of every reference frame used. Matches when: each capture is
shown next to its reference frame, and the reviewers find no difference left that the spec didn't
list as allowed.

- [x] QA01 Chests and the stash with the game's own art (agent loop, 2026-11-29)
  - Game: the Large Chest on the Strand and the town stash are drawn rectangles
    (`Container.chestPicture`), not the game's models. Take their meshes and textures from the game
    files (T:chests row of the Strand's Large Chest; the town stash's object) and render them like the
    barrel, closed and open, from the game's camera angle and lighting.
  - Matches when: screenshots of the chest closed, open with its label, and the stash, each next to a
    video frame of the same object.
  - Needs: nothing.
- [x] QA02 The Twilight Strand: ground, water, cliffs, decorations, darkness and light, camera zoom (agent loop, 2026-12-01)
  - Matches when: five or more spots along the beach (start, the exile, the Large Chest, Hillock, the
    town exit) next to frames of the same spots.
- [x] QA03 Lioneye's Watch: buildings, walls, NPC places and poses, waypoint, stash, lighting (agent loop, 2026-11-29)
  - Matches when: the town's entrance, each NPC, the waypoint and the stash next to frames.
- [x] QA04 The Marauder and the monsters: size on screen, animations, walking and attack speed, hit and (agent loop, 2026-11-29)
  death effects, name plates and life bars (Zombies, Drowned, Sand Spitter, Hillock, magic and rare packs)
  - Matches when: frame sequences of walking, attacking, a kill and the Hillock fight next to frames of
    the same moments; speeds measured in both (pixels per second, attacks per second).
- [x] QA05 The HUD: life and mana globes, flasks, skill bar, XP bar, minimap, buff icons, ground labels (agent loop, 2026-11-29)
  of items and currency (colours, fonts, sizes)
  - Matches when: the full HUD at the same resolution next to a frame, and a ground full of labelled
    drops next to one.
- [x] QA06 Every panel: inventory, character panel, passive tree, stash, vendors, world panel, quest (agent loop, 2026-12-10)
  journal, Escape menu, tooltips, speech panels
  - Matches when: each panel open next to a frame of the same panel.
  - Done so far (agent loop, 2026-11-29): spec 081, the inventory panel and the item tooltips.
  - Still to do (unticked 2026-12-08: spec 081 was only the first slice): character panel, passive tree,
    stash, vendors (buy and sell), world panel, quest journal, Escape menu, speech panels. One or two
    panels per spec, `completes_item: no` until the last one.
  - Done so far (agent loop, 2026-12-09): spec 116-vendor-windows-vs-real-game, Match the vendor purchase and sell windows to the real game.
  - Done so far (agent loop, 2026-12-09): spec 117-vendor-sell-window-look, Give the vendor sell window the header and grid border of the real game.
  - Done so far (agent loop, 2026-12-09): spec 118-vendor-sell-window-offers, Lay out the vendor sell window like the real one: vendor's offer on top, your offer below, Cancel button.
  - Done so far (agent loop, 2026-12-09): spec 119-character-panel-vs-real-game, Match the character panel to the real game: sheet header, attribute orbs, tabs and stat lines.
  - Done so far (agent loop, 2026-12-10): spec 120-stash-and-escape-menu-vs-real-game, Match the stash window and the Escape menu to the real game: plates, tab, grid frame, button names.
  - Done so far (agent loop, 2026-12-10): spec 121-world-panel-vs-real-game, Match the world panel to the real game: title, pin hover label, map, quest strip and frames.
  - Done so far (agent loop, 2026-12-10): spec 122-npc-talk-window-vs-real-game, Match the NPC talk window to the real game: option bars, speech window, dividers and text.
- [ ] QA07 Skill and support effects: every gem the player can use in scope, on hit and while casting
  - Matches when: each skill's frames next to frames of the same skill in a video.
  - Done so far (agent loop, 2026-11-29): spec 082, Heavy Strike and Ground Slam.
  - Still to do (unticked 2026-12-08: spec 082 was only the first slice): Molten Strike, Shield Crush,
    Leap Slam, Shield Charge, Steelskin, the warcry, Vitality, Fireball, Decoy Totem, the supports, and the
    other classes' start gems (Burning Arrow, Double Strike, Viper Strike, Holy Strike, Spectral Throw,
    Arcane Surge). Two or three skills per spec, `completes_item: no` until the last one.
  - Done so far (agent loop, 2026-12-10): spec 124-melee-skill-effects-vs-real-game, Match Molten Strike, Leap Slam and Shield Crush effects to the real game.
  - Done so far (agent loop, 2026-12-11): spec 127-shield-charge-effect-vs-real-game, Match Shield Charge's effect to the real game: the shield dome during the dash and the end burst.
- [x] QA08 The first ten minutes as one run: from waking on the beach to talking to Nessa, compared (agent loop, 2026-12-04)
  with one full video of the same run (monster count and spacing, drops, pace, sounds and music cues)
  - Matches when: frames every 20 s of both runs side by side; `notes.txt` gives both run times.
  - Needs: QA01–QA07.
  - Done so far (agent loop, 2026-12-04): spec 113-first-run-strand-leg-vs-real-game, Compare a scripted run along The Twilight Strand with a real run, every 20 seconds.
- [x] QA09 Invisible walls: places that block walking but show no wall (user, 2026-12-05) (agent loop, 2026-12-08)
  - Game: every place the player can't walk into shows why: a cliff, rock wall, building or deep water.
    Ours has blocked areas that only look like a dark shadow with the ground still visible through it:
    at the start of The Twilight Strand, the wall on the right of the spawn is see-through and only looks
    dark, but the player bumps into it as if it were solid. Find every such spot in each built zone
    (blocked cells of the walkable grid with no wall, cliff or decoration drawn over them) and either
    draw the game's own wall or cliff art there, or make the cell walkable where the real game lets
    the player walk.
  - Matches when: screenshots of the Strand's spawn and each other spot found, next to frames of the
    same spots in the real game; `notes.txt` lists every spot found and what was done to it.
  - Needs: nothing.

### Checks by the user (the planner skips these)

- [ ] U01 [USER] Check on screen: the Hillock fight (size on screen, speed, damage, when he pulls the sword, the boss bar)
- [ ] U02 [USER] Check on screen: level up, XP bar, points button, the tree screen (look, zoom steps, dragging, allocating, refunding)
- [x] U03 [USER] Check on screen: the zone in the real window (only off-screen renders so far): look, zone size (the scale of 8 × 11.3 game pixels per overlay pixel is an estimate), walking speed, frame rate, and the collision/depth/facing fixes
- [x] U04 [USER] Check on screen what the agent loop built on the test branch: monster packs and name plates, minimap, key binding screen
- [x] U05 [USER] One screenshot of Tarkleigh's shop and of a death screen in the installed game (settles OD10 and B06's texts)
  (2026-11-19: `C:\Projects\poe-extract\tarkleigh_shop.png`, `death_screen.png`, plus `hillock_bossbar.png` for the boss bar
  and the HUD; all 2560x1440. U03 and U04: the user checked, all correct.)

### Old items that are no longer separate to-dos

| Old item | What happened to it |
|----------|---------------------|
| Free-angle movement / velocity in the engine's `MovableActor` | removed: the game moves through its own `Creature` class and does not use `MovableActor` |
| Fix diagonal movement (`ControllableActor.moveWithController`) | removed: no keyboard movement (D8) |
| Collision layers | rewritten as A04 |
| Load sprites per zone | rewritten as A02 |
| Safe add/remove of actors | rewritten as A01 |
| Zone transitions | rewritten as C08 |
| Known gaps (Phase 2) | "no `Player` class" is done (see Phase 3 in Done); cliffs, obstacles, weeds → C09; exits → C08; zone scale → U03 |
| Frame time: paint ground on a background thread | rewritten as A03 |
| Test with 2–3 zones | merged into Z01-MAP and Z02-MAP |
| Stitching for zones too big for one screenshot | rewritten as T01 |
| Capture every Act 1 zone | split into Z01-CAP … Z16-CAP |
| (proposed) Frame stitcher from a video | removed: objects come from the game's room files (OD2) |
| (proposed) Un-skew the isometric view | removed: D16 keeps the overlay's diagonal view |
| (proposed) Object placement by template matching, Tiled layer | removed: `place_doodads.py` places objects from the room files |
| (proposed) Object mapping table | merged into C05 (chest kinds from T:chests) and each Zxx-MAP |
| `Damageable` interface for monsters; respawn in town | rewritten as B02 and B06 |
| Player movement and aiming per open decision | rewritten as B04 (D8 settled the movement) |
| 3–4 monster types for the first zones | split into C01, C02 and the M items |
| Monster spawning from the map's spawn zones | merged into each Zxx-MAP (packs of rule R4) |
| More gems | split into F02 … F16 |
| Skill effects art | rewritten as F17 |
| Affix tables | split into E01, E02, E03 |
| Basic UI kit | rewritten as D01 |
| 2–3 classes | became OD11 and G05 |
| Phase 8 "Not done" list | refund points → D12; link textures and class start art → G06; masteries, ascendancy and jewels stay out (D17) |
| Build every Act 1 zone map | split into Z01-MAP … Z16-MAP |
| Town with NPCs + vendor | split into D02, D03, D07, D11, Z01-MAP, Z01-NPC |
| Waypoints | rewritten as D08 |
| Simple quests (flags) | split into C06, C07, D04, Q01, B11, B13, B14, B16, B17, B19 |
| Bosses (3 main) with attack patterns | split into B07, B10 … B19 |
| Save/load character | rewritten as S01 |
| Sounds + music | split into S02, S03 |
| Balancing pass | replaced by S04 |

### Not planned (in the real Act 1, left out on purpose)

Party play, chat, trade, PvP, leagues and league content (Navali and "Prisoner of Fate", The Faun, Atlas
invaders, the Augury and Deepwater layouts), Vaal side areas, strongboxes, shrines, unique items, the
Labyrinth trial, hideouts, microtransactions, tutorial pop-ups, loot filters, the Act 2 half of "The Way
Forward", the other three stash tabs, Kingsmarch, masteries, ascendancy
and jewels (D17).

---

## Done (text unchanged from the old plan; the unchecked lines moved to "Steps (to do)")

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
- [x] Rendering quality: internal resolution 1920×1080 (`Config.GAME_WIDTH/HEIGHT`), window 1280×720 (`Config.WINDOW_WIDTH/HEIGHT`), aspect ratio kept with black bars. `Game.getWidth()/getHeight()` now return the game resolution, not the window size
- [x] Rendering speed: frame buffer created once and reused; `ImageLoader` converts images to the screen's format
- [x] `Canvas` additions: resized drawing, drawing one part of an image, `setOpacity`/`resetOpacity`. Tint is done at load time with `ImageLoader.tint` / `SpriteSheet.tinted`
- [x] `SpriteSheet`, `Animation`, `DirectionalAnimation` + `Facing` (8 directions, one sheet row per direction, DOWN first)
- [x] Depth sorting: `DrawQueue` + `StaticActor.getDepth()` (bottom edge; override if needed)
- [x] Check on screen (user, 2026-11-16, with the zombie test scene): full screen looks right and every key works. In the 1280×720 window the default-size text was unreadable, so `Canvas.setFontSize` was added and the test scene's text is now 28 px. Rule for later UI: text must be about 28 px or more in game pixels to survive the shrink to the window
- [x] Reusable `Cooldown` class (agent loop, test branch, 2026-11-19)

### Phase 2 — Zones: preset maps + instance cache (D2, D3, D4)
- [x] `AreaDefinition` (data): id, name, area level, isTown, hasWaypoint, map name, connections (monster types not yet)
- [x] Act 1 data file `resources/areas/act1.areas` (17 areas, exported from the game's `WorldAreas` table by `export_areas.py`) + `AreaGraph`
- [x] Map file format + loader: `ZoneMap` reads `resources/maps/<name>.map` + `.properties` (walkable test on the tile grid instead of `Blockade`s, exits, player spawn; no monster spawn zones yet)
- [x] Cache parsed map layouts (`ZoneMap.load`, `Terrain.load`, `ZoneObjects.load` each read a zone's files once)
- [x] `AreaInstance`: one live copy of a zone (45 placeholder zombies at random floor tiles, new roll per instance; remembers where the player stood). Loot and chests not yet
- [x] `InstanceCache` per D13 (tested off-screen with a fake clock: same instance after 1 min, new one after 10 min away, 5 kept out of 7 visited, town kept)
- [x] `ZoneScene`: the playable zone (terrain, decorations, monsters, mouse movement with sliding along walls, Space kills monsters in reach toward the cursor, HUD with area name and level). The game now starts in The Twilight Strand
- [x] Textured ground (D15): `Terrain` paints sand / rock / sea from the terrain picture with the game's own textures (`resources/poe/terrain`), in 256 px pieces, only where the camera looks; wet sand near water, dark cliff sides, shallow-to-deep sea
- [x] Decorations (D15): real Twilight Strand objects (planks, driftwood, barrels, boat wreckage, fish, seagulls, nests…) rendered from 6 angles to 152 sprites (`resources/poe/doodads/beach`, `make_doodad_sprites.py` + `render_doodads.py`). Placed by `C:\Projects\poe-extract\scripts\place_doodads.py` (fixed seed) into `resources/maps/twilight_strand.objects`: the game's own hand-made arrangements from the room files (`washed_up3` at the spawn, `town_entrance_exclude` at the exit, cliff/wall arrangements near cliffs; a room used twice is turned half around so it doesn't look copied), plus a light scatter of loose debris with the game's weights (mostly along the shore) and planks in the shallows: 258 objects (was 717 scattered at random, which looked spammed). Arrangement scale and angle (`PIXELS_PER_UNIT = 8.7`, diagonal mapping) are estimates; off-screen renders look natural (no stretching, no piles on top of each other)
- [x] Collision, depth and facing fixes (2026-11-16, after the user's first play):
  - Walls: `Terrain.isSand()` follows the smooth terrain outline instead of 32 px tiles; `ZoneScene.stepToward` glides along walls and objects (tries directions up to 88° off, remembers the side it slid on) and gives up on a clicked point after 45 updates without getting closer. Stops only in real dead ends (V-shaped pockets of the shoreline)
  - Objects: `sprites.txt` has 8 fields (`name;anchorX;anchorY;flat;footX;footY;footRadiusX;footRadiusY`). Solid objects (barrel, boat hulls, boat door) block movement with an ellipse footprint (`Decoration.blocks`, shown with G) and are depth-sorted by the footprint's centre; everything else is flat and always drawn under characters. Monsters don't spawn inside solid objects
  - Facing: `Zombie` turns toward a smoothed heading (`TURN_RATE` 0.15) and only switches facing once the heading is 12° past the middle between two facings (`TURN_MARGIN`), so it no longer flips back and forth along walls or around objects
  - Ambient evening tint (`ambient=14,24,60,70` in the map's `.properties`) is baked into the ground, object and character pictures when they load, not drawn over the screen each frame (the overlay cost ~6.5 ms per frame)
  - Checked off-screen with a harness driving `ZoneScene` with simulated mouse events: spawn walkable, exit reachable from the spawn, glides along walls/around objects, no quick facing reversals, 1.3 ms average per frame (update + draw, a few frames up to ~18 ms when new ground is painted). Not yet checked by the user in the real window
- [x] Pathfinding (2026-11-16): `PathFinder` builds a walkable grid of 24 px cells per zone during loading (a 12 px body fits at the cell centre: terrain + solid objects; ~0.1 s for the Strand) and runs A* (8 directions, no corner cutting, routes straightened). The player follows a route whenever the target is not in a straight line (`Route`); while the button is held the route's end follows the cursor and the way around is kept. Monsters route around obstacles too (searches every 0.5 s, max 3000 cells, at most 2 monster searches per update). Monsters spawn only where their whole body fits. Checked off-screen: 25/25 clicks behind walls reached (0.4 ms per search), 48/48 monsters reached a player behind an obstacle over 6 instances

### Phase 2b — Capture real PoE 1 layouts (D6)
- [x] Capture method settled (D16): overlay screenshot for the layout, game files for area data, textures and object models
- [x] Conversion script `C:\Projects\poe-extract\scripts\overlay_to_map.py`: screenshot → outline + cliffs + obstacles → walkable area, rock, sea → text grid + terrain picture + preview (no un-rotation, D16)
- [x] Test on The Twilight Strand (screenshot `C:\Projects\poe-extract\map_screenshot.png`): 455×300 tiles, spawn and town exit found; checked in the engine off-screen

### Phase 3 — Player & combat core
- [x] `Stats` (2026-11-16): every stat in the `Stat` enum (attributes, life/mana/ES and regen, defences, resistances and their caps, damage types, speeds, crit, leech, utility; add more as the tree needs them). Changed only through `Modifier`s (FLAT / INCREASED / MORE, each tagged with a source such as `class`, `level`, `tree:<node>`, `item:<slot>`, removable by source). Totals follow PoE: flat × (1 + sum increased) × each more; attribute bonuses built in (2 Str = 1 life, 5 Str = 1% melee phys, 1 Dex = 2 accuracy, 5 Dex = 1% evasion, 2 Int = 1 mana, 5 Int = 1% ES). Ready for importing every skill tree node as modifiers
- [x] `Player` (extends `Creature`, the renamed `Zombie`) + `CharacterClass` (7 classes with PoE starting attributes; all use the Marauder sprites for now): level, life 38 + 12/level, mana 34 + 6/level, 1.75%/s mana regen, movement speed from the stat. Marauder level 1: 66 life, 47 mana (checked off-screen)
- [x] Experience and levels (2026-11-17): `Experience` reads the game's `ExperienceLevels` table (`resources/tree/experience.txt`, 525 to reach level 2) and `DefaultMonsterStats` (`monster_experience.txt`, 20 for a level 1 monster). A kill gives base x the monster's multiplier (Drowned 90%, from `MonsterVarieties`) x PoE's level difference penalty (safe range 3 + level/16, then ((L+5)/(L+5+d^2.5))^1.5). Each level gives 1 passive point and fills life and mana; "You have reached level N!" shows for 4 s. Checked off-screen: 30 Drowned kills to level 2
- [x] Flasks (life/mana) (2026-11-16): values from the game tables (`Flasks`, `ComponentCharges`): Small Life Flask 70 life over 3 s, 7 of 21 charges; Small Mana Flask 50 mana over 3 s, 6 of 24 charges. Keys 1-5 drink the flask in that slot (not again while it is working); every equipped flask gains 3 charges per kill (estimate). HUD: flasks drawn in the arches of the left frame (empty picture + full picture up to the charge level, glow while working, key number); tooltip shows recovery, charges per use, current charges. Not yet: flask modifiers, utility flasks, instant recovery

### Phase 4 — Monsters
- [x] `Monster` (extends `Creature`) with simple AI (2026-11-16): idle → chase when the player is within 520 px → attack in reach (70 px); the blow lands 55% into the swing and only hits if the player is still within 95 px and in front; 50-update rest between swings; gives up beyond 1100 px. 22 life, 3–6 damage (estimates for a level 1 Drowned). Stunned (flinch, swing interrupted) only by hits of 25%+ of its life; the player only by hits of 20%+. Movement shared with the player through `Ground` (glides along walls/objects; creatures keep 40–46 px apart, no walking through monsters). Player hits land 45% into the swing for 2–6 unarmed damage × melee physical modifiers (`Stats.multiplier`). Checked off-screen: a zombie 400 px away walks up in ~5 s and hits about every 1.7 s; the player kills it in ~6 hits. Only monsters near the screen think
- [x] Hillock, boss of The Twilight Strand (2026-11-17), with his own model and animations from the game files (`art/models/monsters/zombieboss`: 37-bone skeleton, 14 animations; not a scaled zombie). His fight follows the game's `ZombieBoss.act` / `.ot`: he starts unarmed with a sword stuck in his shoulder (a mesh piece), alternates his two punches (attack1 then attack2), pulls the sword out ("extract": the shoulder sword is hidden and `OneHandSwordZombieHeld` is attached to the `R_Weapon` bone) and then uses the sword set (idle, run, 2 sword attacks, death). Blow moments from the game's "contact" events. Table values (`ZombieBossHillockNormal`): 180% life, 101% damage, 1.65 s per attack, 150% experience, 30% bigger. Estimates: 160 life and 5-9 damage (with a guessed unique bonus), pulls the sword at half life (when is not in the files), no flinch while pulling it. Stands 800 px before the town exit (`boss=hillock` in the map's `.properties`), normal monsters keep 700 px away. Drops 4 items. The game's act boss life bar (`ActBossFrame*`, `ActBossHealthBarFill`, `ActBossOrnament`) with his name shows when the player is within 1400 px. Checked off-screen: a level 5 Marauder fight runs walk → 5 punches → extract → 5 sword swings → sword death in 23 s. Not used: his leap slam (only map versions have it), the extract particle effects, music
  - Pipeline additions (in `C:\Projects\poe-extract\scripts`): `smd_to_gltf.py --part-texture` (a part with its own texture) and `--attach` (a held item fixed to a bone), reading of the newer "V3" mesh format (the held sword); `splice_sheets.py` (first frames from one render, the rest from another: the extract with the sword going from shoulder to hand at frame 6); `trim_sheet.py` (crop sheets to what is drawn, keep 1 frame out of N: deaths at 13 frames). Sheets saved with a 256-colour palette (38 MB → 6 MB, no visible change)
  - Memory: a tinted sprite sheet no longer keeps its untinted copy too (halves sprite memory for the Drowned as well); Hillock's sword sheets load on a background thread when the fight starts
- [x] Packs + rare monsters with modifiers (agent loop, test branch, 2026-11-18)

### Phase 5 — Skills & gems
- [x] Skill gems (2026-11-16): gems are 1 x 1 items (`ItemBase` gem entries, `GemType` with level 1 values from the game tables SkillGems/GemEffects/GrantedEffects/GrantedEffectsPerLevel/GrantedEffectStatSetsPerLevel; icons from `Art/2DItems/Gems`, skill icons from `Art/2DArt/SkillIcons`). Actives: Heavy Strike (7 mana, 224.3% of base attack damage, 15% less attack speed), Ground Slam (6 mana, 132.3%, 10% less; wedge in front), Fireball (5 mana, 9-14 fire, 0.75 s cast; projectile). Attacks use the main hand weapon (`WeaponTypes` damage and speed; bare hands 2-6 at 1.2/s) and the player's physical/melee/attack speed stats; spells use spell/fire/elemental damage and cast speed. The animation plays at the skill's speed; the effect lands part-way through. Gem level, experience and requirements not yet
- [x] Support gems, Decorator pattern: `Skill` interface, `ActiveSkill`, `SupportedSkill` (abstract decorator, multiplies the mana cost, one subclass per support). Added Fire Damage (x120% cost, 25% of physical as extra fire), Faster Attacks (x110%, 20% more attack speed, attacks only), Multiple Projectiles (x130%, +2 projectiles, 15% less damage, projectiles only), Increased Area of Effect (x130% estimated, 30% increased area, area skills only). A support only applies to active gems linked to it whose tags it supports (`Player.refreshSkills`)
- [x] Skill bar: `SkillBar` with 5 slots (Q W E R T) drawn in the HUD squares of the right frame (game skill icons, key letters, dimmed when mana is short); a socketed active gem goes to the first free slot by itself and leaves when unsocketed. `setKey` / `assign` ready for a key binding screen (not built). Mana is spent per use; holding the key repeats
- [x] Key binding screen (change the key of each skill slot; the game pad must bind the new key) and the 3 top slots (mouse buttons) (agent loop, test branch, 2026-11-19)
- [x] The player is made once (`ExileGame`) and carried between zones; `StartingKit`: Driftwood Club (R-R linked: Heavy Strike + Added Fire Damage), 2 life + 1 mana flask, Plate Vest (R-G-B linked + B) and 5 gems in the bag
- [x] Fixes after the user's play test (2026-11-16): active gem icons are now the coloured stone under the gold setting (the game stores them as separate frames: setting / unused / stone); a gem held over a socket highlights that socket green or red by colour; flasks are the liquid under the glass bottle (frames: bottle / cork highlight / liquid), in the HUD the liquid is cut to the charges and the bottle drawn over it
- [x] Repository: `docs/ARCHITECTURE.md` (local guide with Mermaid diagrams: pipeline, engine, game classes, skills Decorator, frame order) is in `.gitignore` like this file. Commits carry no Claude signature (history cleaned and force-pushed on 2026-11-16; saved in the global Claude preferences). A fresh clone was checked to compile (Java 17+) and run; the extraction workspace `C:\Projects\poe-extract` (scripts, tool, extracted data) is not in git: copy `scripts/` into the repo as `tools/` (proposed)

### Phase 6 — Items & loot
- [x] `Item` (base, rarity, name, affixes) + `ItemBase` (14 Act 1 bases with real names, sizes and icons from the `BaseItemTypes`/`ItemVisualIdentity` tables, art from `Art/2DItems`) + `Rarity` (normal/magic/rare, game colours). Uniques not yet
- [x] Item generator + monster drops: 40% chance per killed monster (60% normal, 30% magic, 10% rare)
- [x] Ground labels + pickup: `GroundItem` kept in the `AreaInstance`; PoE-style labels in the rarity colour, tooltip on hover; click a label to walk there and pick it up; clicking the world while holding an item drops it at the feet. PoE-style tooltips (`ItemTooltip`: game header pictures per rarity, kind line, separator, modifiers in blue)

### Phase 7 — UI kit + inventory
- [x] Inventory grid (2026-11-16): `Inventory` (12 × 5 cells, multi-cell items, fills column by column like PoE, `fits`/`place`/`overlapping`), `InventoryPanel` on I with the game's own art (title bar, equipment area, 12x5 grid pieces from `art/uiimages1.txt`: `InventoryPanelUpperBackground`, `InventorySquare`, `12x5_InventoryBorder*`, `PanelTitleBar`, `PanelFrameBottom`) built once into two pictures. PoE-style mouse: click picks up onto the cursor, click puts down (item centred on the cursor, swaps with the one item in the way), green/red preview, name tooltip on hover. Clicks the panel uses don't make the player walk. Items are coloured placeholder boxes with initials until item art exists; T adds a random test item (real PoE base names and sizes, `TestItems`)
- [x] Equipment slots: `EquipmentSlot` (main hand, off hand, helmet, body armour, amulet, 2 rings, gloves, boots, belt, 5 flasks) with each slot frame measured from the game picture; `Equipment` holds one item per slot, adds the item modifiers to the player `Stats` on equip (source `item:<slot>`) and removes them on unequip; a two-handed weapon blocks the off hand (both ways). Double click: bag item to the right slot (what was there goes back to the bag), equipped item back to the bag
- [x] Windows (2026-11-16): `Window` base for panels with the game golden close button (`ButtonCloseNormal/Hover`). Character (C): movable by its title bar, X at the top left. Inventory (I): as in the game (checked against a screenshot), docked to the right side from top to bottom at 0.68 scale with the panel bottom piece (`PanelBottom`) under the grid, not movable, X at the top right, drawn under the HUD. No golden panel border exists in the game files (searched all UI atlases; the user confirmed with a screenshot)
- [x] Character screen (C): `CharacterPanel` from the game pictures (`PanelTitleBar`, `CharacterPanelBackdrop` with name/level bars and the Str/Dex/Int orbs, `PanelFrameBottom`); shows class, level, Str/Dex/Int, life, mana only
- [x] Sockets, colours and links (2026-11-16): `Item.Socket` (colour + gem), links between consecutive sockets, link groups. Gear rolls 1-5 sockets (up to its cell count, max 6; none on jewellery/flasks), colours weighted to Strength (70% red), 40% chance per link. Drawn on items with the game art (`ItemsSocket*`, `ItemsSocketConnection`) in the game layout (zigzag on 2-wide items). Click a socket with a gem to put it in (colour must match, white takes any; swaps), right click to take a gem out; hovering a socketed gem shows its tooltip. Gems drop from monsters (25% of drops)

### Phase 8 — Classes & skill tree
- [x] Skill tree data (2026-11-17, D17): `C:\Projects\poe-extract\scripts\export_passive_tree.py` decodes the game's `passiveskillgraph.psg` (version 3; the extractor's own `dump-trees` fails on it) + `PassiveSkills`/`Stats`/`Characters` tables + the stat description files into `resources/tree/passive_tree.txt`: 2006 nodes (1476 normal, 454 notables, 48 keystones, 21 jewel sockets, 7 class starts), 609 groups, 2335 links. Only nodes connected to a class start are kept (drops league/cluster nodes). Every node has its real English text; 52 common stat ids are turned into `Modifier`s (attributes, life, mana, ES, regen, defences, resistances, damage types, speeds, crit, leech, area, movement, flasks, rarity...). The rest (minions, weapon-specific damage, block, ailments, keystone rules...) show on the node but do nothing yet: the script prints the most common unmapped ones
- [x] Node icons: `export_tree_icons.py` makes 664 icons (32/48/66 px for normal/notable/keystone) in `resources/poe/tree/icons`; `export_tree_art.py` cuts frames, group backgrounds, class start medallions, points bar and tooltip separator from the UI atlas into `resources/poe/ui/tree` (half size)
- [x] `PassiveTree` (data), `PassiveAllocation` (per player: start node, points, taken nodes; a node must touch a taken one; refund only if the rest stays connected; modifiers with source `tree:<id>`), `PassiveTreeScreen` (P or the HUD button): full screen, drag to move, mouse wheel zooms toward the cursor (8 steps, pictures scaled once per step), arcs for links on the same ring like the game, frames in 3 states, unallocated icons darkened. Hovering a far node shows the shortest way to it (blue) and its cost; a click takes the whole way if there are enough points. Tooltip: name, description lines, cost / refund hint. Checked off-screen: Marauder level 12 takes "Born to Fight" (5 points) in 0.2 ms, Strength 32 to 82, life 198 to 239
- [x] Tree screen speed (2026-11-17, after the user saw lag when opening and zooming out): every picture and icon is loaded and scaled to all 8 zoom steps once per game during the zone's loading screen (~1.9 s, `PassiveTreeScreen.preload`), the opening view is drawn then too (`prepare`); the tree is drawn into 512 px tiles kept per zoom step (up to 160) and redrawn only when nodes are taken or refunded; the hovered way is drawn over them; the zone is no longer drawn under the open tree. Measured off-screen: 1-3 ms per frame while moving or zoomed out (was ~9 ms, more when zoomed out), 10-20 ms once the first time a zoom step is seen
- [x] Testing key N: +1 level (with its passive point)

### Phase 10 — Persistence & polish
- [x] HUD: life/mana globes done (`Hud`) with the game's own art (bottom frame with statues, flask and skill slots, 3-layer orbs) cut from the UI atlas (`art/uiimages1.txt` → `InGame/7,8,9,12.dds`, pieces `MainLeft`, `MainRight`, `OrbLife*`, `OrbMana*`) into `resources/poe/ui/hud`, scaled to 62.5% at load like the real 1080p HUD. Slots are empty art for now; experience bar not added, character menu on C (class, level, Str/Dex/Int, life, mana; the other stats stay internal). Skill bar done. Experience bar (2026-11-17) between the frames with the game's bar art (`ExperienceBarBackground/Fill/Marker`), tooltip with experience and percent on hover; the passive points button (the game's gold "+" button) shows in the square slot left of the flasks with the count while points are unspent and opens the tree. Minimap still to do (agent loop, test branch, 2026-11-19)

---

## Reference
- Act 1 zones & connections: https://www.poewiki.net/wiki/Act_1
- Instances: https://pathofexile.fandom.com/wiki/Instance
- Zone layout thumbnails (110×60 px, by Engineering Eternity; reference only, too small to build maps from): https://github.com/JusKillmeQik/LevelingGuide
- Web search on 2026-11-16 found no full-zone renders or stitched maps of PoE 1 Act 1 zones online
- Game file extractor: https://github.com/adamthedash/poe_data_tools (run with `--patch 1 --steam "<game folder>"` so it reads the local install; game closed)
- Map editor (if we pick Tiled): https://www.mapeditor.org/
- Real game data on this PC and how to query it: `tools/agent-loop/GAME_DATA.md` (tables in `C:\Projects\poe-extract\out\tables\data`)
- Act 1 pages read on 2026-11-19 through `https://pathofexile.fandom.com/api.php` (poewiki.net has the same page names): Act_1, Waypoint, Portal, Town, Instance, Stash, Vendor, Vendor_recipe_system, Experience, Accuracy, Armour, Stun, Flask, Drop_rate, Rarity, Skill_gem, Hillock, Hailrake, Brutus,_Lord_Incarcerator, Captain_Fairgraves_(monster), Merveil,_the_Siren, Kuduku,_the_False_God, The_Twilight_Strand_(Act_1), The_Upper_Prison, The_Cavern_of_Anger, and the nine quest pages
