# Reference: the Decoy Totem's own model (PoE 1)

Status: **verified** (game table row or file list entry) or **unverified**. Game data wins over the wiki.
`all_files.txt` = `C:\Projects\poe-extract\out\all_files.txt`, the list of the install's files (a name
in the list proves the file exists, not what is inside it). The data tool was not run while writing this
reference, so nothing below was read from inside a file.

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Decoy Totem's totem is the monster `Metadata/Monsters/Totems/TauntTotem`, name "Totem", `LifeMultiplier` 120, `MovementSpeed` 0, `ModelSizeMultiplier` 100, tags `construct, immobile, is_unarmed, large_model, mud_blood, non_attacking, not_dex, not_int, small_height, stone_armour`, type `TauntTotem` | verified | T:monstervarieties r2344 (`lookup.py monstervarieties Id=TauntTotem`) |
| F2 | Its `AOFiles` is `Metadata/Monsters/Totems/generic_totem/red.ao` (siblings `blue.ao`, `green.ao`; the `.act` files `totem_strength/dexterity/intelligence.act` sit beside them) | verified (row) and file exists | T:monstervarieties r2344; `all_files.txt` lines 1896155–1896163 |
| F3 | A model folder exists at `art/models/effects/totems/generic_totem/red/` with `totem_red_effect.sm`, `rig_692cfc67.smd` (+ `.header`), `rig.amd`, `rig.ast`; the same for `green` and `blue` | files exist. **Unverified** that `red.ao` points to it (the `.ao` was not read); it is the only generic totem model in the list | `all_files.txt` lines 2866525–2866539 |
| F4 | Animation names in `rig.ast` | **unverified**: not read. Expect something like spawn / idle / death for a totem; the implementer logs the real names. The `.act` files (`totem_strength.act`) say which animation plays for which event | `rig.ast` via `ast_tracks.py` |
| F5 | The skill's own effect files (ground circle and line) are `metadata/effects/spells/warcry_new/decoytotem.ao` and the particles `metadata/particles/warcry_new/decoytotem_circ.pet` and `decoytotem_midline.pet` (the TODO writes the `.pet` folder as `effects/spells/warcry_new`; the list has them under `metadata/particles/warcry_new`). They are item F20, not this one | verified (files exist) | `all_files.txt` lines 1874666, 1874667, 1942143 |
| F6 | How big the totem looks next to a player, and its colours and pose | **unverified**: no table gives it. Measure it from a real picture or a video frame: a character standing next to a Decoy Totem (poewiki page `Decoy_Totem`, YouTube frames through `video-frames.py`); take the totem's height in pixels divided by the character's height in pixels | gameplay pictures |
| F7 | A totem rises out of the ground when it appears and sinks when it expires or is destroyed | known from play, **unverified** in writing: check the video frames and write the rise's length in updates if it can be seen | gameplay video |
| F8 | Decoy Totem's skill numbers (life, duration 8 s, range 60, cooldown 4 s, mana 9) are in spec 055 and are not changed | verified in spec 055 | T:grantedeffects r2197 `DecoyTotem`, `grantedeffectsperlevel` r20118–r20121 |
| F9 | Pipeline: the same as the zombie / Hillock / Sand Spitter: `smd_to_gltf.py` (mesh + skeleton + texture to glTF), `ast_tracks.py` (animations; skeleton versions 11 and 12 are handled, the Sand Spitter and Witch worked), `make_sprites.py` + `render_frames.py` (headless Blender, 8 directions, 80 px per metre, 1 frame of 3). Effect models (`art/models/effects/...`) were not yet put through it: the Fireball effect art of spec 062 came from textures. Expect the mesh to hold more than one part (a glow) | verified for monsters; effect models **unverified** | `GAME_DATA.md`, TODO "Rigged monster test", "Animation test" |

## What to look for in reference pictures
- The totem's shape: a carved column or face-pole, its head, arms, base, and whether the base is a stone
  block. The colour tint (the red `generic_totem` has a red glow in its effect model).
- Its height against the player's: in screenshots with a character beside it. Write the ratio down.
- The rise: does the whole totem slide up from the ground, or does something burst out? How long (frames at
  30 or 60 per second)?
- The sink at the end of the 8 seconds or on death: a slide down, a crumble, or a fade.
- The name plate "Totem" over its head and its small life bar.

## Search queries for gameplay screenshots
- `path of exile decoy totem screenshot`
- `poewiki Decoy Totem`
- `path of exile decoy totem taunt monsters gameplay`
- `path of exile act 1 decoy totem breaking some eggs` (YouTube; frames with `video-frames.py`)
- `poe totem rise animation placing totem close up`

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
