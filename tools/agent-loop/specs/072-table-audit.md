---
id: 072-table-audit
title: Check the game's numbers against the game tables in one audit scenario
todo_item: S04 Check every number against the tables
reference: 072-table-audit.md
scenarios: table_audit, table_audit_frame_time
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Every number the game uses should come from a row of PoE 1's tables, not from the code. Many items checked their
own numbers when they were built, but nothing checks them all together, and a later change could have broken an
early one. This item adds one audit that reads the values **as the running game holds them** (the loaded objects,
not only the text files in `resources/`), reads the same values from the dumped tables, prints both side by side
and ends with a mismatch count. Anything that differs on purpose is listed as a named exception with its reason,
not hidden and not counted as a pass.

# Scope
1. **A table snapshot, written at build time, outside the game.** A Python script in `tools/` (for example
   `tools/export_table_snapshot.py`, usage printed without arguments) reads the dumped tables in
   `C:\Projects\poe-extract\out\tables\data` (the same files `lookup.py` reads; do not touch the game folder) and
   writes one text file, `resources/test/table_snapshot.txt`, one line per checked value:
   `group;key;field;value;table;row`. The game never reads this file except in the audit scenario. The snapshot is
   committed; the script is what refreshes it. Fields the audit does not need are not exported.
2. **The audit class** (`src/Exile/TableAudit.java`, test code only; the game does not load it): loads the
   snapshot, asks the game's own classes for each value, compares, and returns a list of result lines
   `group;key;field;game value;table value;table;row;result` where `result` is `ok`, `MISMATCH` or
   `exception: <reason>`. Numbers compare with a tolerance of 0.001 (or exactly, for integers and text). No
   catching of exceptions to turn them into `ok`: a value the game cannot give is a `MISMATCH` with `game = missing`.
3. **Groups to check** (each group reads the game's loaded objects through its public getters; add a small getter
   if one is missing, without changing behaviour):
   - `monster_level`: for levels 1–13, Damage, MonsterLife, Experience, Evasion, Accuracy, Armour
     (T:defaultmonsterstats r0–12), from `MonsterStats`.
   - `monster_kind`: every monster kind the game can spawn today (Drowned, Sand Spitter, Hungry Corpse,
     Hillock, plus any kind in `monster_stats.txt`): LifeMultiplier, DamageMultiplier, ExperienceMultiplier,
     AttackSpeed, MovementSpeed, MaximumAttackDistance (T:monstervarieties), DamageSpread (T:monstertypes).
   - `rarity`: magic and rare life, experience and damage multipliers (T:mods `MonsterMagic1/2/5`,
     `MonsterRare1/2/5`, `MonsterUnique1/2/5`), min/max mods per rarity (T:rarity r1, r2).
   - `monster_mod`: every monster modifier in `monster_mods.txt`: name, prefix/suffix, level, weight, the stat
     values (T:mods rows).
   - `player_class`: the seven classes' life, mana, Str/Dex/Int, unarmed damage range and speed (T:characters r0–6).
   - `experience`: player experience to reach levels 2–14 (T:experiencelevels r1–13); gem experience per level for
     every progression type in `gem_levels.txt` (T:itemexperienceperlevel).
   - `flask`: the seven flask bases: life, mana, recovery seconds, max charges, charges per use, Quicksilver's
     movement speed (T:flasks r0–2, r15–17, r38; T:componentcharges).
   - `flask_charges`: the charges a kill gives by rarity (normal 1, magic 3.5, rare 6, unique 11): these come
     from the wiki, not from a table, so each is an `exception: wiki value (B08)`, see Allowed differences.
   - `item_base`: for every base in `item_bases.txt` (T:baseitemtypes, weapontypes, armourtypes, shieldtypes,
     componentattributerequirements): drop level, size, damage, speed, critical, range, armour / evasion / energy
     shield, block, requirements. Compare the game's `BaseData` and the enum bases (`ItemBase`) that the game
     really uses, not only the file with itself.
   - `item_mod`: every modifier of `item_mods.txt` (T:mods): name, generation type, required level, stat ranges,
     spawn weights.
   - `currency`: stack sizes of the currencies in `currency.txt` (T:currencyitems, T:stackables).
   - `gem`: for every gem the player can get (the gems of `gem_levels.txt`): the gem's tags, per-level mana cost,
     cooldown, required player level and the numbers the skill really uses at level 1 and level 5 (damage
     effectiveness, added damage, duration, radius, whatever the gem's `Skill` takes from the table)
     (T:skillgems, T:grantedeffectsperlevel, T:grantedeffectstatsetsperlevel). Attribute requirements of gems are a
     listed exception (they are a project guess: see `gem_requirements.txt`).
   - `quest`: all 9 Act 1 quests and all 73 journal states, word for word (T:quest r0–8, T:queststates r0–72), and
     every quest reward row in `quest_rewards.txt` (T:questrewards).
   - `npc_talk`: every dialogue option in `npc_talk.txt` (T:npctalk rows used): option text, category, flags.
   - `vendor`: gold prices by item level (T:goldpricefromitemlevel r0–12), the project's rule is listed as an
     exception.
   - `drops`: monster drop numbers in `monster_drops.txt` against their source rows, where a row is named.
   - `music_sfx`: every line of `music.txt` and `sfx.txt` against T:music / T:soundeffects / T:impactsounddata /
     T:footstepaudio (the row id and the file name).
   - `area`: area level, waypoint flag and connections of the two areas in scope (Twilight Strand r5, Lioneye's
     Watch r4; T:worldareas) as the game's `AreaDefinition` holds them.
   - `passive`: the node and edge counts of the loaded passive tree against the table (T:passiveskills), and the
     stats of 20 nodes picked by a fixed seed.
4. **The exceptions list.** One file, `resources/test/table_audit_exceptions.txt`: `group;key;field;reason`, where
   each reason is one line. It holds only values that are meant to differ or that no table gives (the wiki's flask
   charges per rarity, the gold price rule, the gem attribute guess, the 1 unit = 8.7 px scale, Hillock's 20 %
   faster sword phase, the Driftwood-Club-based test items, anything the earlier specs marked **UNVERIFIED**).
   Every exception names the earlier item or spec that introduced it. A line in this file with no matching audit
   line is reported as `unused exception` (it counts as a mismatch, so the list cannot rot).
5. **Fix what the audit finds.** When a value differs and nothing in the exceptions list or the earlier specs says
   it should, change the game to the table value (the game data wins over the wiki; `GAME_DATA.md`). If a fix would
   change a number that an earlier accepted spec fixed on purpose, add it to the exceptions list with the reason
   instead, and say so in the summary. The summary lists each value changed, with the table row.
6. **Output.** The scenario writes every audit line that is not `ok` (all mismatches and all exceptions) to
   `notes.txt`, a count per group (`group: checked N, ok N, exceptions N, mismatches N`), and ends with
   `table audit: checked N values, ok N, exceptions N, mismatches M`. The full list of lines (including `ok`) is
   written to `table_audit.txt` next to the notes.

# Out of scope
- Any zone, art, sound or gameplay change that is not a number of one of the groups above.
- The paused areas (The Coast to Merveil's Lair): their monster rows, packs and quests are not checked, except the
  quest and dialogue texts, which are already in the game.
- Checking the layout of screens, positions in pixels or timings (these are not in the tables).
- Dumping new tables. Use the ones in `C:\Projects\poe-extract\out\tables\data`; if one a group needs is not
  dumped, the group reports `not checked: <table> missing` and the summary names it.
- Reading the tables at run time in the shipped game. Only the test code and the snapshot use them.

# Acceptance criteria
- **AC1** `table_audit` runs to the end without an exception and `notes.txt` ends with
  `table audit: checked N values, ok N, exceptions N, mismatches 0`, with N (checked) at least 2 500. The
  scenario also logs `snapshot lines = N` and the snapshot's creation by the script (the script's command line
  is quoted in the summary).
- **AC2** The count per group is logged for all 18 groups of Scope 3 (`group: checked N, ok N, exceptions N,
  mismatches N`), each with `checked` above 0, except a group reported as `not checked: <table> missing`, which is
  named in the summary (at most 2 such groups).
- **AC3** Spot values are shown with both sides, each equal, in `notes.txt`: Drowned life multiplier 108 (T:monstervarieties
  r1219), level 1 monster life 22 (T:defaultmonsterstats r0), Marauder strength 32 (T:characters r0), Medium Life
  Flask 150 life / 3.5 s (T:flasks r1), experience to level 2 = 525 (T:experiencelevels r1), the first journal text
  of `a1q1` (T:queststates r0), and the Driftwood Club's 6–8 damage and 690 ms (T:weapontypes r173).
- **AC4** The exceptions list is complete and honest: `notes.txt` prints every exception with its reason (each one
  names the earlier item that introduced it), and the line `unused exceptions = 0`. The flask charges per rarity
  (1, 3.5, 6, 11) are among the exceptions with the reason "wiki value, B08".
- **AC5** The audit can fail: a self-test inside the scenario changes one value in a copy of the snapshot (monster
  life at level 3 from 31 to 32) and one exception line (removes it), runs the compare again and logs
  `self-test: mismatches = 1` and `self-test: unused exceptions = 1` (or the same with the real counts of the two
  cases separately). The real run's counts above are not affected by the self-test.
- **AC6** Fixes are listed: `notes.txt` prints `values fixed by this item = N` (N may be 0) followed by one line per
  fix (`group;key;field;old;new;table;row`). If N is 0 the summary says so. No fix may silently change an earlier
  scenario's logged numbers: the earlier scenarios named in AC8 still log `equal = true` where they logged it before.
- **AC7** Speed: the audit itself finishes in under 15 s of wall time (logged), and `table_audit_frame_time` runs
  300 updates of the Strand right after the audit class ran: the average frame time stays under 16.7 ms and no
  frame is over 50 ms (the audit holds no memory afterwards: the class keeps no static reference to the snapshot,
  and the used heap after a forced collection is within 5 % of the heap before the audit, both logged).
- **AC8** Earlier scenarios still run without an exception: `monster_values` (or the nearest existing scenario that
  logs monster values by level), `flask_list`, `item_bases_data` (or the nearest item-base scenario), `quest_states`
  (or the nearest quest scenario), `save_triggers`, `music_areas`, `sfx_extract_check`.
- **AC9** One screenshot, `table_audit.png`, of the Strand at the start of the scenario with the HUD, taken to show
  that the game still looks the same (nothing new is drawn). No other screenshot is required.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `table_audit`: new game with the normal kit, Twilight Strand, wait for the zone; time the audit; run it on the
  committed snapshot and exceptions list; log the lines of AC1–AC4 and AC6; run the self-test of AC5; write
  `table_audit.txt`; shoot `table_audit` once; stop.
- `table_audit_frame_time`: run `TableAudit` once, force a collection, log the heap, run 300 updates in the Strand
  and log the average and the slowest frame (AC7); stop.

# Allowed differences
- The snapshot may be built from the dumped JSON tables of 2026-11-19 / 2026-11-20 (not from a fresh dump), as long as
  its lines name the table and row.
- A value the tables do not give (marked **UNVERIFIED** in an earlier item) may stay as it is, listed as an
  exception, so long as the reason is written. The audit is not allowed to invent a table value for it.
- The audit may skip a value that is only displayed text built from other checked numbers (for example a tooltip
  line made of a checked life and a checked recovery time).
- Rounding: a game value stored as an integer against a table value with decimals is `ok` when it equals the
  table value rounded to the nearest integer, and the group says which rounding the game uses.
- The count N of checked values may be higher than 2 500; the groups may be split into more groups than listed.
