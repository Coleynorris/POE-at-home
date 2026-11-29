---
id: 071-sound-effects
title: Play sound effects for hits, swings, footsteps, item pick-up and UI clicks
todo_item: S03 Sound effects for hits, skills, pick-up and UI
reference: 071-sound-effects.md
scenarios: sfx_extract_check, sfx_events_fight, sfx_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The game makes the small sounds PoE 1 makes: a swing when the player attacks, an impact when a hit lands, a
footstep while walking, a drop sound when an item falls and a pick-up sound when it is taken, a flask gulp,
a click on buttons. S02 added the audio engine (`AudioPlayer`, `Music`) and the way to unpack a track from the
game's FMOD `.bank` files (`C:\Projects\poe-extract\scripts\extract_music.py`). This item reuses both for short
effects and adds a small event layer, so that every sound event fired in a fight can be read from `notes.txt`.

# Scope
1. **Getting the clips (outside the repo, first).** Extend `extract_music.py` (or add `extract_sfx.py` next to it;
   usage printed without arguments) so a bank's samples can be listed and a batch of named samples written as
   short WAV files (16-bit PCM, 22 050 Hz, mono, ffmpeg conversion is fine). Read-only on the game folder, game
   closed. The banks to try, from the names in the install's `FMOD\Desktop` folder: `WeaponImpacts.bank`,
   `WeaponSwinging.bank`, `Footstep.bank`, `UI_General.bank`, and the bank that holds `Audio/Sound Effects/ItemSounds/`
   (T:soundeffects `SoundFile`; find it by listing banks whose sample names contain `item_drop_small`). Which
   sample sits in which bank is **unverified**: log what each `list` returned. A sample that is not found is
   reported, never faked.
2. **Clips in the repo** (`resources/poe/sfx/`, WAV, each under 300 KB, whole folder under 6 MB), at least one
   variant for each of these events (the table rows are the source):
   - `hit_flesh`: T:impactsounddata r0 `CritFlesh` family, the normal-hit flesh sound of the same folder
     `WeaponImpacts/` (the table lists the folder with `$(#)` for the variant number); `hit_crit` from `CritFlesh`.
   - `swing`: a melee swing from `WeaponSwinging` (a blunt/mace-like one for the Driftwood Club and the unarmed hit).
   - `footstep`: from `Footstep` (T:footstepaudio r0 `Default`, r1 `StonePath`, r2 `WetMud`; the Strand's sand uses
     `Default` unless a sand-like row exists: say which).
   - `item_drop_small` (T:soundeffects r13), `item_drop_large` (r12), `gem` (r30), `scroll` (r27), `flask` (r9),
     `gold_drop` (r10).
   - `ui_click`: a button or panel click from `UI_General`.
   The two or three variants of a family (`_1`, `_2`, …) are all copied when they exist; the game picks one at
   random without repeating the last one.
3. **A data file** `resources/sfx.txt`: one line per event: `event id;table;row id;file(s);gain`, with the table
   and row copied from the tables above, so S04 can compare them. Comment lines start with `#`; the loader skips them.
4. **A class `SoundEffects`** (`src/Exile`, using `AudioPlayer`): `play(String eventId)`, `play(String eventId,
   double worldX, double worldY)` (volume falls with the distance to the player: full inside 400 px, 0 at 1 400 px,
   **unverified** vs. PoE), `update()` (once per game update), and test hooks `getEventLog()` (list of
   `update number;event id;file;gain`), `getFiredCount(eventId)`, `isDevicePresent()`.
   - Never blocks the game thread: files are read and decoded once on the audio thread and kept in memory.
   - At most 8 effects play at once; a ninth drops the quietest and logs `dropped`. The same event does not
     start twice in the same update (so 20 hits in one update fire one `hit_flesh`, logged with `count = 20`).
   - No audio device or a missing file: never throws; the event is still logged (`played = false`, reason).
   - Master volume constant for effects (default 0.7) separate from the music's 0.5; no settings screen.
5. **Hooking in** (each event fires from the code that already does the thing, once):
   - the player's attack animation reaching its hit frame → `swing`; the weapon is a club or unarmed;
   - a player or monster hit that lands (not a miss) → `hit_flesh`, or `hit_crit` when it is a critical strike;
     a hit on the player also fires it;
   - a footstep each time the player's walk animation touches the ground (two per cycle, taken from the walk
     sheet's frame count), only while moving;
   - an item landing on the ground → `item_drop_small`; a gem → `gem`; a currency stack → `scroll`/`gold_drop`
     by type; picking an item up → the item's own sound (`flask`, `gem`, `scroll`, …) from `sfx.txt`; falling back
     to `item_drop_small`;
   - drinking a flask → `flask`;
   - a click on a button of the UI kit, or opening/closing a panel → `ui_click`.
   Skill-specific sounds (Heavy Strike, Molten Strike, Fireball, warcries, auras) are not in this slice.
6. **Pause and death:** nothing fires while the Escape menu is open or the game is paused. Effects keep the music
   running unchanged.
7. **Hand-over:** if no sample can be found for an event, keep the event, the log line and the hook, write
   `missing sample` for it in `notes.txt` and in the summary with the banks tried, and use a generated test click
   (a 0.1 s sine burst in `resources/test/`) only in the scenarios. Do not claim an event works without a clip.

# Out of scope
- Skill, spell, aura and warcry sounds, monster voices and death cries, NPC speech (T:npctextaudio), ambient sound,
  the volume settings screen, 3D panning or reverb, the hideout and league sounds, the title screen's sounds,
  the music (already done).
- Streaming from banks at run time: the game plays the converted WAV files only.

# Acceptance criteria
- **AC1** `sfx_extract_check` logs, for every event in `sfx.txt`: its table and row, the bank it came from, the
  sample name, `found = true/false`, the file path, size in bytes, length in seconds and sample rate read back from
  the WAV header. At least 8 events (of the 11 families listed in Scope 2) have `found = true`; each clip is under
  3 s long (`footstep`, `ui_click`, `swing`, `hit_*` under 1.5 s). The total size of `resources/poe/sfx/` is logged
  and is under 6 MB.
- **AC2** `sfx_extract_check` logs the loaded `sfx.txt`: the number of active lines and of skipped comment lines,
  and "files exist = true" for each found event, "missing sample" for the others (with their reason).
- **AC3** `sfx_events_fight`: a 60-second fight in The Twilight Strand (about 3 600 updates) against at least six
  monsters (Drowned and a Sand Spitter) logs every fired event as `update;event;file;gain`, followed by a summary
  table: for each event id, how often it fired. In that run `swing` fires at least 10 times, `hit_flesh` at least 8,
  `footstep` at least 20, and `item_drop_small` or `gem` at least once from a drop.
- **AC4** No spam: in the same run `hit_flesh` fires no more than once per update (logged as the maximum count of
  one event in one update, ≤ 1), and a forced burst of 20 hits in one update logs a single `hit_flesh` with
  `count = 20`.
- **AC5** Every hit that the damage log (`notes.txt` of the fight) counts as landed has a matching `hit_*` event
  in the same update; a missed attack has none. The numbers are logged: hits landed, misses, `hit_*` events fired
  (equal for landed hits when merged per update).
- **AC6** Crit: a forced critical hit fires `hit_crit` and a normal hit fires `hit_flesh` (two separate events
  logged in the same capture).
- **AC7** Distance: a hit on a monster 200 px from the player logs gain at full effect volume (±0.05 of the table
  gain × master); the same event 1 000 px away logs a gain between 0.2 and 0.6 of it; 1 500 px logs 0.
- **AC8** Footsteps only while moving: standing still for 120 updates logs 0 `footstep`; walking 120 updates in a
  straight line logs between 4 and 12 `footstep` events, and the intervals between them are within 30 % of each
  other.
- **AC9** Voices cap: a forced burst of 12 different events in one update plays at most 8 at once, logs
  `dropped = 4`, and the quietest ones are the dropped ones.
- **AC10** Pause: with the Escape menu open for 120 updates, no event is logged; after closing it, the next attack
  logs a `swing` again.
- **AC11** No device: a scenario run with the audio device forced absent (the flag S02 added) still ends without an
  exception, logs `device present = false`, and the same event log as the normal run for the same seeded actions.
- **AC12** UI and items: one click on an inventory button logs `ui_click`; picking up a flask logs the flask's
  sound; picking up a gem logs `gem`; dropping a Scroll logs the scroll event.
- **AC13** Speed: `sfx_frame_time` runs 300 updates with a burst of 6 events every 10 updates: the average frame
  time stays under 16.7 ms and no frame is over 50 ms; the time of one `play` call on the game thread stays under
  1 ms on average (logged, the 95th percentile under 3 ms); the first load of each clip happens on the audio thread.
- **AC14** Earlier scenarios still run without an exception: `music_areas`, `zone_exit` (or the nearest existing
  zone-exit scenario), `area_banner_strand`, and one combat scenario that already exists.
- **AC15** No screenshot is required (nothing is drawn); `sfx_events_fight` takes one shot `sfx_fight` only to show
  the HUD and the zone are unchanged.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `sfx_extract_check`: reads `sfx.txt` and the files in `resources/poe/sfx/`, logs AC1 and AC2; stop. (The
  extraction script is run by the implementer and its output is quoted in the summary.)
- `sfx_events_fight`: new game with the testing kit behind its key, Twilight Strand, a seeded spawn of six monsters
  around the player; the helper that auto-attacks runs for 3 600 updates while walking in a square; logs AC3, AC4,
  AC5; then the forced cases of AC6, AC7, AC8, AC9, AC10, AC12, then the no-device run (AC11); shot `sfx_fight`;
  stop.
- `sfx_frame_time`: AC13; stop.

# Allowed differences
- Clips may be mono, 22 050 Hz and cut short; the picking between variants and the distance curve are simpler than
  the game's (**unverified** values).
- Which exact sample the game uses for a normal hit on a Drowned (its impact sound set is chosen per monster type
  in the game files) may differ, as long as the clip is a flesh/zombie impact from the game's own `WeaponImpacts`
  bank and the choice is written in the log.
- If the banks cannot give a sample for some events, the Scope 7 hand-over stands in for those and the reviewers
  judge the event layer, the data file and the logs only.
