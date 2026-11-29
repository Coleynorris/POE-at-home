# Reference: music per area (PoE 1)

Status of each fact: **verified** (game table / file seen on this PC) or **unverified** (with why).
Music has no picture: the reviewers judge it from the logs; footage is only for which track plays where
and for the length of the change between tracks.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Each area has a music row. T:music r4 `Act1_TwilightStrand` ("Twilight Strand"): `SoundFile` `Audio/Music/Act1_SandBeach/Act1_SandBeach.ogg`, `BankFile` `Music1.bank`, categories Act1 | verified | `lookup.py music`, 2026-11-28 |
| F2 | T:music r5 `Act1_Encampment` ("Lioneye's Watch (A1)"): `Audio/Music/Act1_Encampment/Act1_Encampment.ogg`, `Music1.bank`, categories Act1 + Town | verified | `lookup.py music`, 2026-11-28 |
| F3 | T:music r6 `Act1_SandBeach` (named "Coast"), r7 `Act1_TidalIsland`, r8 `Act1_MudFlats` use the same file as the Strand (`Act1_SandBeach.ogg`); r4's file is the same as r6's | verified | `lookup.py music` |
| F4 | Other Act 1 rows (paused scope): r9 Fetid Pool `Act3_Sewers.ogg` (`Music6.bank`); r10/r11 Submerged Passage, Flooded Depths `Act1_Cave.ogg` (`Music1.bank`); r12/r13/r16 Ledge, Climb, Prisoner's Gate `Act1_Cliff.ogg` (`Music2.bank`); r14 Prison `Act6_Prison` (`Music23.bank`, no `.ogg` suffix in the table); r15 Brutus `Act1_Brutus.ogg` (`Music2.bank`, category Boss); r17 Ship Graveyard `Act1_DarkBeach.ogg` (`Music2.bank`); r18 Merveil's Caverns `Act1_CaveVocal.ogg` (`Music1.bank`); r19 Merveil `Act1_Bossfight.ogg` (`Music3.bank`, Boss) | verified | `lookup.py music` r4–r19 |
| F5 | The banks are FMOD sound banks stored loose in the install: `C:\Program Files (x86)\Steam\steamapps\common\Path of Exile\FMOD\Desktop\Music1.bank` exists (seen with a file search). They are **not** in the game's content index (`poe_data_tools.exe list "*.bank"` and `list "audio/*"` return nothing useful), so that tool cannot read them | verified (file exists, tool listing empty) | file search and `poe_data_tools.exe list`, 2026-11-28 |
| F6 | FMOD `.bank` files are RIFF/`FEV` containers with an `FSB5` block holding the sample data (often Vorbis for music). Whether this bank's data can be read with a small FSB5 parser or with an installed extractor is not known; an FSB5 Vorbis stream may also need the setup header table that FMOD keeps outside the stream | **unverified** (general format knowledge, not tested on this file) | the implementer's first task (Scope 1) |
| F7 | Java's `javax.sound.sampled` reads WAV/AIFF/AU; it has no Ogg Vorbis decoder in the JDK, so the tracks are converted to PCM WAV with `ffmpeg` (installed, see GAME_DATA.md) | verified (Java behaviour; ffmpeg path in GAME_DATA.md) | JDK docs; `tools/agent-loop/GAME_DATA.md` |
| F8 | The town's music is set in the repo as `music=Act1_Encampment` in `resources/maps/lioneyes_watch.properties`; the Strand has no `music` line; the code only prints it | verified | `resources/maps/lioneyes_watch.properties:16-17`, `src/Exile/ZoneScene.java:521-523` |
| F9 | PoE 1 changes the area's music with a cross-fade of a couple of seconds when you change zone, not a hard cut; music for an area keeps looping while you stay | **unverified** for the exact length (the TODO says "about 2 s"; no wiki number found); the soundtrack list is on https://www.poewiki.net/wiki/Soundtrack | TODO.md S02; W:Soundtrack |
| F10 | The game runs 60 updates per second, so 2 s = 120 updates; fades count updates | verified (repo) | `src/Exile/ZoneScene.java` |

## What to look for in reference pictures
Nothing to see. If footage is used (only to check which track plays and the fade), take it from a video of
the first minutes of Act 1: the beach theme during the Twilight Strand and the camp theme on arrival in
Lioneye's Watch; note the time the music changes after the loading screen ends. Write the video id and time.

## Search queries
- `path of exile act 1 soundtrack twilight strand lioneye's watch music`
- `path of exile act 1 twilight strand gameplay from start` (the beach music is audible from the first seconds)
- `poewiki soundtrack Act 1 Lioneye's Watch`
- YouTube with `video-frames.py search "<query>"` only gives picture frames; the tool cannot tell the music
  apart, so the reviewers judge the logs.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
