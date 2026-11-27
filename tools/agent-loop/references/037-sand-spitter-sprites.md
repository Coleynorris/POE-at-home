# Reference: the Sand Spitter of The Twilight Strand in PoE 1

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Strand's Sand Spitter is `Metadata/Monsters/SandSpitters/SandSpitter12`, name "Sand Spitter", type `SandSpitterTwilightStrand`, `ModelSizeMultiplier` 100, speed 20, attack 990 ms, attack distance 6 to 30 | verified | `lookup.py monstervarieties Id==Metadata/Monsters/SandSpitters/SandSpitter12` (T:monstervarieties r508) |
| F2 | Its `AOFiles` entry is `Metadata/Monsters/SandSpitters/SandSpitter1.ao` | verified | same row |
| F3 | The game files hold `metadata/monsters/sandspitters/sandspitter1.ao`, `sandspitter1.act` (animation list) and `sandspitter1slow.act`; models in `art/models/monsters/sandspitter/` (`sandspitter1.sm`, `rig.ast`, `rig.amd`, `rig_*.smd`) | verified (file names) | `poe_data_tools.exe ... list "metadata/monsters/sandspitters/*"` and `list "art/models/monsters/sandspitter/*"` |
| F4 | That `sandspitter1.sm` is the model used by `SandSpitter1.ao`, which skeleton goes with it, and the exact clip names (idle, walk, spit, flinch, death) | **unverified** | to be read from the `.ao` / `.act` by the implementer |
| F5 | Look: a sandy-brown, crab-like creature, low and wide, with a shell, legs and claws, that spits a ball of sand; it often rises out of the sand ("Emerge" packs on the Coast) | **unverified** (from memory and the wiki name; check against pictures) | poewiki.net `Sand_Spitter` |
| F6 | It appears in The Twilight Strand in packs of 1 to 3 (`Act1-SandspitterStrand`, T:monsterpacks r1) | verified | TODO C02 and R4 |
| F7 | Pipeline settings that already work: 8 directions in `Facing` order (DOWN first), camera 45° above the ground, 80 px per metre, 1 frame kept of 3; skinned models via `smd_to_gltf.py` + `ast_tracks.py`; sheet properties keys as in `resources/poe/zombie/zombie_walk1.properties` (`frameWidth` 104, `frameHeight` 174, `frameCount` 14, `anchorX` 52, `anchorY` 136, `updatesPerFrame` 6) | verified | `resources/poe/zombie/`, TODO Open decisions |
| F8 | The Drowned (`resources/poe/zombie`) stands about 130 px tall at this scale; the Sand Spitter is smaller than a man | verified (Drowned height), **unverified** (spitter's) | TODO Open decisions |

## What to look for in reference pictures
- A low creature, wider than tall, standing on several legs with front claws; sand-coloured shell with
  darker marks; a mouth or pouch at the front for the spit.
- The attack: the body rears or pulls back, then the mouth opens and a ball is thrown; the head
  returns.
- Death: it collapses onto its belly or flips; it stays on the ground.
- Size against the player: clearly shorter than the Marauder, roughly knee to hip high.

## Search queries for gameplay screenshots
- `path of exile twilight strand sand spitter screenshot`
- `poewiki Sand Spitter`
- `poe 1 sand spitter model render`
- `path of exile act 1 beach crab spits sand`
