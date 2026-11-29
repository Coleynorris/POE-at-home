---
id: 070-music-per-area
title: Play the area's music, with a cross-fade when the zone changes
todo_item: S02 Music per area
reference: 070-music-per-area.md
scenarios: music_areas, music_extract_check, music_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The game plays music for the area the player is in, as PoE 1 does: the Strand's beach theme, the town's
encampment theme, a cross-fade of about 2 seconds when the zone changes, silence in no area that has no track.
Today the zone only prints "Music of …: … (not played: no sound yet)" (`ZoneScene.java`, around line 521) and the
Strand has no `music` property. The track files come from the installed game, through the table
T:music (`SoundFile`, `BankFile`). The game has no sound code yet, so this item also adds the small audio engine
that later sound effects (S03) will use.

# Scope
1. **Getting the tracks (outside the repo, first).** Write a script in `C:\Projects\poe-extract\scripts`
   (for example `extract_music.py`; it prints its usage without arguments) that reads the installed game's
   `FMOD\Desktop\<BankFile>` (read-only; game closed) and writes the track named by T:music `SoundFile` for the
   rows in scope: r4 `Act1_TwilightStrand` and r6 `Act1_SandBeach` (both `Audio/Music/Act1_SandBeach/Act1_SandBeach.ogg`,
   `Music1.bank`) and r5 `Act1_Encampment` (`Audio/Music/Act1_Encampment/Act1_Encampment.ogg`, `Music1.bank`).
   The bank is an FMOD sound bank (the audio most likely sits in an FSB5 block with Vorbis data): **unverified**
   that it can be unpacked. Try, in this order: the tool `poe_data_tools.exe` (it does not list `.bank` files, so
   probably not), a small FSB5 reader written in Python, an installed `vgmstream-cli` / `fsb_extractor` if there is
   one. `ffmpeg` is installed (winget, see GAME_DATA.md) for converting. Do not launch or inject into the game.
2. **Format for the game.** Java's own sound library plays WAV, not Ogg. Convert each track to a PCM WAV
   (16-bit, 22 050 Hz or 44 100 Hz, stereo or mono) in `resources/poe/music/` (`act1_twilight_strand.wav`,
   `act1_encampment.wav`; one file for `Act1_SandBeach` shared by the Strand: both rows name the same file).
   Keep the repo small: each file at most 30 MB (use 22 050 Hz and/or mono if needed and say so). The tracks are
   GGG's art in a private school repo, like the sprites (D9, D10).
3. **A data file** `resources/music.txt`: one line per area, `area id;table row id;wav file;loop`, copied from
   T:music: `1_1_1;Act1_TwilightStrand;act1_twilight_strand.wav;true` and
   `1_1_town;Act1_Encampment;act1_encampment.wav;true`, with the other Act 1 areas written as comments with their
   T:music `Id`s (r6–r19, from the TODO's S02 text) so the later zone items only have to un-comment them. The loader
   skips comment lines. An area with no line is silent (the current track fades out).
4. **A class `Music`** (in `src/Exile`; the audio engine itself in a small `AudioPlayer`-style helper, any name):
   `playFor(String areaId)`, `update()` (called once per game update, so fades follow game time, not frame time),
   `stop()`, and test hooks: `getCurrentTrack()`, `getFadingOutTrack()`, `getVolume(track)`, `isDevicePresent()`,
   `getFadeUpdatesLeft()`.
   - Plays through `javax.sound.sampled` on a background thread; the game thread never blocks on audio (opening a
     line, reading the file and writing samples happen on that thread).
   - **Cross-fade:** on a track change the new track starts at volume 0 and rises to 1 while the old one falls to
     0 over 120 updates (2.0 s, **unverified** vs. PoE; the TODO says "about 2 s"), then the old one stops. Going to
     the same track (Strand → Coast would be the same file) does **not** restart it. A change during a fade starts
     a new fade from the current volumes.
   - **Loop:** a looping track starts over at its end without a gap longer than 0.5 s.
   - **No audio device** (the capture machine may have none, or Java may refuse): never throws; `isDevicePresent()`
     is false, the track bookkeeping and the volumes still run, so the logs are the same.
   - A master volume constant (default 0.5) so the music does not drown later effects; not a settings screen.
5. **Hooking in.** `ZoneScene.load` (all arrival kinds, as for the area banner: new game, exit, portal, cached
   instance, "Resurrect in Town") calls `Music.playFor(area id)`; the `Area`'s id decides the track, replacing the
   print. The old "(not played: no sound yet)" line and the Strand/town `music` property comments are updated
   (add `music=Act1_TwilightStrand` to the Strand's `.properties`). The music keeps playing when panels open and
   when the game is paused by the Escape menu it is paused too (volume unchanged, position kept) and resumes on
   closing it. The title screen plays no music in this item (T:music r3 `MainMenu` is out of scope).
6. **Hand-over:** if the bank cannot be unpacked, do not fake the music. Then: write in the item's summary and in
   `notes.txt` exactly which methods were tried and what each returned, keep Scope 3 to 5 working with a
   generated test-tone WAV (two different pitches, 6 seconds, in `resources/test/`, named `test_tone_*.wav`) used only
   by the scenarios, leave `music.txt` pointing at the real names (the missing files are logged as "missing
   track" and the area stays silent), and the extraction scenario below logs `extracted = false`.

# Out of scope
- Sound effects (S03), ambient sound, voices (the NPC lines of T:npctextaudio), the volume settings screen,
  the music of other areas (Z02–Z16, paused), the boss track change (Brutus, Merveil: later items), the title screen
  music, Act 2 and later music, the hideout music.
- Streaming from the bank at run time: the game plays the converted WAV files only.

# Acceptance criteria
- **AC1** `music_extract_check` logs, for each of the three rows in scope (r4, r5, r6): the bank file name, the
  `SoundFile` name from the table, whether the track was found in the bank (`found = true/false`), the converted
  file's path and size in bytes, its length in seconds (at least 20 s for each track) and its sample rate and
  channel count read back from the written WAV header. For the Strand's two rows (r4 and r6) it logs
  `same file = true`. If anything is `found = false` the log names what was tried (see Scope 6).
- **AC2** `music_areas` logs the loaded `music.txt`: the number of active lines (2), each one's area id, track id
  and file, and "files exist = true" for both (or "missing track" for the Scope 6 fallback). It also logs that
  the commented lines are skipped (count of skipped lines at least 14).
- **AC3** `music_areas`, new game in The Twilight Strand: after 30 updates `getCurrentTrack()` is the Strand's
  track, `getFadingOutTrack()` is none, and `getVolume` rises from 0: logged at updates 0, 60, 120 as about 0,
  0.5 and 1.0 (each within 0.1; the first fade is a fade in from silence).
- **AC4** Cross-fade: in the same run the scenario goes through the exit gate to Lioneye's Watch (Hillock killed
  first, as in the zone-exit scenario). Logged at updates 0, 30, 60, 90, 120 and 121 after arrival: the town's
  track volume rises 0 → 1 and the Strand's track volume falls 1 → 0 (both within 0.1 of the straight line),
  the sum of the two volumes stays between 0.9 and 1.1 at every logged point, and at update 121 the old track is
  `none` (stopped) and `getFadeUpdatesLeft()` is 0.
- **AC5** Same track, no restart: the scenario goes back to the Strand (cached instance), then, with a test
  hook that asks `playFor` for the track already playing, the track's play position (seconds from its start) is
  logged before and after and keeps growing (no jump back to 0); `fade started = false` is logged.
- **AC6** A change during a fade: ask for the Strand again 60 updates into the town's fade-in; the log shows the
  volumes at that moment (about 0.5 and 0.5) and then both continuing from there (no jump above 0.1 between two
  consecutive updates).
- **AC7** Loop: the scenario starts a short test clip (the 6 s test tone, or the first 6 s of a real track) and
  logs the position after 7 s of game time: it is less than the clip length (it has wrapped), with
  `loop gap` (time without samples at the wrap) under 0.5 s. A non-looping flag on a test line ends the track and
  logs `finished = true`.
- **AC8** Pause: with the Escape menu open the position stays within 0.1 s over 60 updates; after closing it
  grows again. Opening the inventory does not change the position's growth.
- **AC9** No device: a scenario run with the audio device forced absent (a flag or a system property) still ends
  without an exception, logs `device present = false` and the same volumes as AC3 and AC4. The normal run logs
  the real `device present` value.
- **AC10** Silence: an area id with no line (for example `1_1_2`) makes `playFor` fade the current track out over
  120 updates and then `getCurrentTrack()` is none; logged.
- **AC11** Speed: `music_frame_time` walks 300 updates with a cross-fade running through updates 60 to 180: the
  average frame time stays under 16.7 ms and no frame is over 50 ms (the first load of a WAV happens on the audio
  thread, not on the game thread); average, slowest frame and the time `ZoneScene.load` spent in `playFor` (under
  5 ms) are logged.
- **AC12** Earlier scenarios still run: `zone_exit` (or the nearest existing zone-exit scenario), `area_banner_strand`
  and `town_portal` (the nearest names that exist in `CaptureScenarios`) end without an exception.
- **AC13** No screenshot is required for this item (nothing is drawn); `music_areas` takes one screenshot
  `music_strand` of the Strand after 60 updates only to show the HUD and the zone are unchanged.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `music_extract_check`: no game window needed beyond the harness; reads the converted files and the table copy
  in `music.txt`, logs AC1; stop. (The extraction script itself is run by the implementer and its output is quoted
  in the summary; the scenario checks the files in the repo.)
- `music_areas`: new game; AC2; Strand fade-in (AC3), `music_strand` shot; Hillock killed by the same helper the
  zone-exit scenario uses, through the gate: AC4; back to the Strand: AC5; fade interruption: AC6; short clip loop
  and finish: AC7; Escape menu pause: AC8; the forced-absent device run: AC9; the no-line area: AC10; stop.
- `music_frame_time`: AC11; stop.

# Allowed differences
- The track may be shorter or at a lower sample rate or mono than the game's (file size), as long as it is the
  same piece of music from the game; the cross-fade curve may be linear; the exact fade length and volume
  (**unverified**) may be tuned if footage shows a different one.
- If the bank can't be unpacked, the fallback of Scope 6 stands in and the reviewers judge the engine, the data
  file and the logs only.
