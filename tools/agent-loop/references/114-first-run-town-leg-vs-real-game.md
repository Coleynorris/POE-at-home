# Reference: arriving in Lioneye's Watch and Nessa's first talk (PoE 1)

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Lioneye's Watch is `1_1_town`, a town with a waypoint; it connects to `1_1_1` (The Twilight Strand) and `1_1_2` (The Coast) | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py worldareas Id==1_1_town` (T:worldareas r4) |
| F2 | The town plays `Act1_Encampment` (`Audio/Music/Act1_Encampment/Act1_Encampment.ogg`, bank `Music1.bank`, name "Lioneye's Watch (A1)", categories Act1 and Town) | verified | `lookup.py music Id==Act1_Encampment` (T:music r5); the build's `resources/music.txt` line 7 |
| F3 | The Strand's music is `Act1_TwilightStrand`, file `Act1_SandBeach.ogg`; tracks cross-fade over about 2 s on a zone change | file verified; the 2 s is the build's S02 note, **unverified** against the real game | T:music r4; TODO S02 |
| F4 | Nessa is `Metadata/NPC/Act1/Nessa`; her first option "Introduction" lists seven texts, one per class (`NessaIntro1..7`); the Marauder's is `NessaIntro2` | verified | T:npcs r1; T:npctalk r0; `resources/npc_talk.txt` line 26 |
| F5 | The Marauder's text, T:npctextaudio r1 `NessaIntro2`: "Tala moana, Marauder of Ngamakanui. No need to be surprised, Karui. My father and I were amongst those who tried to save your people from ignorance and damnation. My father paid for his arrogance with his life. I'm still paying for mine. / I'm Nessa. And I suppose I should thank you ridding us of Hillock, that putrid giant you felled out there. / Be careful in the days to come. Karui savagery is nothing when compared to the ferocity that is Wraeclast." Voice file `Audio/Dialogue/NPC/Nessa/Ne01d.ogg` | verified (text); whether the voice file can be unpacked **unverified** | `lookup.py npctextaudio Id==NessaIntro2` (r1) |
| F6 | Entering a town refills all flasks | wiki | W:Town; TODO B08 |
| F7 | Quest `a1q1` after Hillock's death reads "Enter town for your reward", then (with flag `Visited-1_town`) the Tarkleigh line | verified | T:queststates r2, r3 (TODO C06) |
| F8 | In the town, Nessa and Bestel stand near the top of the island by the chimney fire, Tarkleigh to the right by the Coast road, the waypoint and stash in the middle. Their marks in this build: Nessa (2440, 333), Bestel (2749, 435), Tarkleigh (3440, 740), waypoint (2509, 2000), stash (2109, 589); the arrival point (1040, 2160) | the build's own layout, read from the overlay screenshot (D16); the real distances **unverified** | `resources/maps/lioneyes_watch.properties` |
| F9 | The player arrives at the beach end of the island, in front of the broken palisade gate and the ramp down to the Strand | from the user's screenshot, not in the tables | `poe-extract/doorway_town_to_twilightstrand.png`; `lioneyes_watch.properties` |
| F10 | A new player usually walks up to Nessa first (she stands near the start of the town) and clicks her; the whole walk takes about 10 to 30 s | **unverified** (from memory of gameplay videos; measure from the video) | gameplay video |
| F11 | The scripted run uses the same click paths as a player (B04, the NPC click) and walks at 270 px/s (4.5 px/update) | verified (what the build has) | specs 016, 079, 113 |
| F12 | Spec 113's video `X2ePDOD67mo` (a Templar, patch 2.x) ends on the loading screen into the town (its frames at 700 s and 710 s are the loading screen and an end card): it cannot give the town leg | verified (frames `runs/.web-cache/video/X2ePDOD67mo/600-720-10`, f012 is the end card) | spec 113 |
| F13 | Beach leg length of the reference video: "gate passed" at run time 575 s (spec 113's video mark); the beach leg of this build is logged by spec 113's scenario | verified (spec 113) | spec 113 `VIDEO_MARKS` |

## What to look for in reference pictures
- **Arrival:** the character stands at the beach end of the town, torches and the palisade
  behind, the area name banner "Lioneye's Watch" over the screen, the town's music starting.
- **NPCs in view:** at arrival, which NPCs are on screen (usually none or only Nessa's
  fire in the distance), then Nessa and Bestel near the chimney, later Tarkleigh. Count by name.
- **Distances:** player heights from the character to the nearest NPC (the character is about
  150 px high on the 1080p screen in this build).
- **Path:** how the way to Nessa bends (the ramp, the waypoint on the left, the walls).
- **Nessa's panel:** her name, the options on the left, her paragraphs; the voice line
  playing while the text is open; whether the text scrolls.
- **Monsters:** the real town has none; any in view is a mistake of ours.
- **Ignore:** player gear, UI scale, side bars, league content, other NPCs' dialogue.

## Search queries for gameplay videos
- `path of exile 3.x act 1 lioneye's watch arrival nessa first talk`
- `path of exile new character after hillock nessa tarkleigh lioneye's watch`
- `path of exile act 1 walkthrough twilight strand to lioneye's watch full`
- `path of exile hillock to town loading screen nessa quest`
- then `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and
  `frames <id> <start> <end> [every]`. Reddit and wiki screenshots (poewiki Lioneye's_Watch) can
  show the town's layout and NPC places through `tools/agent-loop/web-cache.py`, but not time.
  Spec 077/078's town videos (`Vu88XNjYXPQ`, 140-270 s, the town at night) may already
  cover the town walk; check whether it contains a real arrival and Nessa's first click.

## Arithmetic for the limits in the spec
- Walk distance: the spawn (1040, 2160) to Nessa's mark (2440, 333) = sqrt(1400² + 1827²) =
  2 302 px in a straight line. The walk goes round walls and ruins; AC7's 2 300–4 000 px
  allows for about 1.7 times the straight line. The player stops at click range of Nessa
  (not at her mark), so a straight walk can be slightly shorter than 2 302 px: the lower limit
  is the straight line less the click range (see `Npc`'s range) and is **2 300 px less that
  range; the implementer logs the range and uses the smaller value if it is below 2 300**.
- Walk time: 2 300 px at 270 px/s = 8.5 s straight; 4 000 px = 14.8 s. Add the click, the
  panel opening and the first line's read (about 1.5 s with `READ_UPDATES` 90): about 10 to 20 s.
  AC3's 6 s floor and 90 s ceiling hold a person's slower pace; 0.3–3.0 times the video allows
  for the video's walker stopping to look around.
- AC2: shots at multiples of 20 s of run time inside a leg of about 10–25 s long: zero or one
  periodic shot is expected, which is why the arrival and talk shots always exist.
- AC10: 16.7 ms = one update at 60 updates/s; earlier town specs measured the town under that.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
