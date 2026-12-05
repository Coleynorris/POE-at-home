# Reference: the first run along The Twilight Strand (PoE 1)

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Twilight Strand is `1_1_1`, area level 1, no waypoint, connects to the town `1_1_town`; the area mod `MapNoPortals` is on it | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py worldareas Id==1_1_1` (T:worldareas r5; TODO R4) |
| F2 | The Strand's packs are `Act1-ZombieDrownedStrand` (T:monsterpacks r0, 1–3 monsters) and `Act1-SandspitterStrand` (r1, 1–3 monsters); Drowned packs are twice as common as Sand Spitter packs (weights 100 and 50) | verified (counts from `lookup.py monsterpacks WorldAreasKeys==1_1_1 --cols Id,MinCount,MaxCount`); weights as written in TODO C02 | T:monsterpacks r0, r1; TODO C02 |
| F3 | The unique of the area is Hillock (`ZombieBossHillockNormal`, T:monstervarieties r1193); he stands before the gate to town and the gate opens when he dies (flag `a1q1-KilledHillock`) | verified | TODO B07, C08; `resources/maps/twilight_strand.properties` |
| F4 | Monsters at area level 1 are normal rarity unless a pack rolls magic or rare; the build keeps its present rarity rule (spec 001), unchanged here | verified (what the build does) | spec 001, TODO R1 |
| F5 | A new character wakes with no weapon, three Scrolls of Wisdom, flasks in slots 1, 2 and 5; the Dying Exile lies about 200 px away, a Hungry Corpse rises when his last line is read and drops the class gem, and the class weapon lies on the ground nearby | verified (T:characters r0 start fields, T:npctalk r174–176), the corpse drop from the wiki | TODO C03, C04; W:The_Twilight_Strand_(Act_1) |
| F6 | The Large Chest half way along the beach holds the class's first support gem (Marauder: Ruthless Support) | verified (support gem row), the chest's place **unverified** | TODO C05; T:skillgems r340 |
| F7 | The beach plays the music `Act1_TwilightStrand` (file `Act1_SandBeach.ogg`), the town `Act1_Encampment` | verified | T:music r4, r5 (`resources/music.txt`, TODO S02) |
| F8 | In the real game the whole leg from waking to the town gate takes a new player about 3 to 6 minutes; speedrunners take about 1 to 2 minutes | **unverified** (from memory of gameplay videos; measure from the chosen video) | gameplay video |
| F9 | The real game's gate opens with the gatekeeper's shout "You finally got the biggun!" after Hillock dies | wiki, not in the tables | W:Hillock; TODO C08 (**unverified** in the files) |
| F10 | Hillock pulls the sword out at about half life, is invulnerable for about one second and his boss bar refills to full | from the user's play, not in the tables | TODO B07 |
| F11 | Flask charges: 1 per normal kill, 3.5 magic, 6 rare, 11 unique; entering a town refills the flasks | wiki | W:Flask, TODO B08 |
| F12 | Kill and drop rules the build uses (what a level 1 Drowned drops) | verified (what the build has) | spec 049, TODO E04 |
| F13 | The scripted run in this build uses the same code as a player's clicks (B04 click-to-attack); movement speed and attack timing are those compared in spec 079 | verified (what the build has) | specs 016, 079 |

## What to look for in reference pictures
- **Run time:** start the clock at the first frame where the character can move (after the
  loading screen and the waking animation). Frames every 20 s must come from one unbroken video
  of one run; skip videos that cut, speed up or skip the beach.
- **Monsters in view:** how many Drowned and Sand Spitters are on screen at once, how far they
  stand from the character in body heights, whether they come in groups of 1–3, and when
  the first Sand Spitter spits.
- **Opening:** the exile on the sand, the zombie rising and killing him, the gem it drops on
  the ground, the club lying nearby.
- **Drops:** what lies on the ground (currency, flasks, gems, weapons) and how many labels are
  on screen; whether labels are highlighted. Count kinds only.
- **Pace:** the times the video reaches the exile's death, the gem pick-up, the chest, the
  first Sand Spitter, Hillock's arena, his death and the gate. Many players skip packs: count the
  monsters the player actually fights.
- **Cues:** the beach's music from the first second, the sword pull of Hillock, the chest
  opening, the gate opening, the shout, the town's music after the load.
- Ignore the player's gear, the UI scale, the side bars and any league content or map mod.

## Search queries for gameplay videos
- `path of exile twilight strand full run marauder act 1 start`
- `path of exile 3.x new character twilight strand Hillock gameplay no commentary`
- `path of exile act 1 beginner walkthrough twilight strand to lioneye's watch`
- `path of exile twilight strand speedrun hillock` (fast, so the pace marks are the low end)
- then `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and
  `frames <id> <start> <end> [every]`. The video `7sCFij0umto` (used for the Strand look in
  spec 077) may already show most of the beach; check whether it is one unbroken run before
  using it.

## Arithmetic for the limits in the spec
- AC3 "factor of 2": the tables give 1–3 monsters per pack, so a pack count differing by
  one pack or one monster per pack is inside it. Expected packs on the beach: the build's
  `AreaInstance` count, logged by the first run (no table gives the number of packs per
  area; only the pack sizes and weights above). **Unverified**; the spec limits only the
  sizes (1–3) and the ratio to the video's count.
- AC4: the beach is 14 560 × 9 600 px (`twilight_strand.properties`); the player walks 270 px/s
  (`Player.BASE_SPEED` 4.5 px/update, spec 079 F6), so one straight crossing of 14 000 px
  takes about 52 s, and the winding route about 2 to 3 times that; add the fights (Hillock's
  fight a few tens of seconds, about 20 fights of 2–5 s). 60 s is the floor and 480 s the
  ceiling, which holds a human's slower pace; the video bound 0.4–2.0 allows for a scripted
  run being faster than a person.
- AC10: 16.7 ms is one update at 60 updates/s; the earlier QA specs measured the beach
  under that.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
