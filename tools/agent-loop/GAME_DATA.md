# Game data on this PC (fill in on the PC that runs the loop)

Every agent in the loop reads this file. **Exact numbers come from the game's own files
first.** The web (poewiki, screenshots) is for what the UI looks like and for checking.
A value taken from the game data beats a wiki value; when they disagree, note both.

## Where things are
| What | Path / command |
|------|----------------|
| PoE 1 install folder | `TODO: e.g. C:\Program Files (x86)\Grinding Gear Games\Path of Exile` |
| Extracted game files (bundles already unpacked) | `TODO` |
| Our extraction / conversion scripts | `TODO: folder + one line per script: what it does, how to run it` |
| PoE data tool (exact stats and numbers) | `TODO: name, path, how to query it (example command)` |
| Data tables (.datc64) exported as JSON/CSV, if any | `TODO` |

## Useful tables for Act 1 (check the names in your tool)
- `MonsterVarieties`, `MonsterTypes`: monster life, damage, speed, experience
- `Mods` (domain = monster), `ModType`, `Stats`: monster modifiers and their values
- `MonsterRarity` / rarity life and XP multipliers (name may differ)
- `WorldAreas`: area levels, connections, monster packs per area
- `MonsterPacks`, `MonsterPackEntries`: pack composition and sizes
- `ActiveSkills`, `GrantedEffects`, `GrantedEffectsPerLevel`: skill gems
- `BaseItemTypes`, `Mods` (domain = item): items and affixes

## Rules for agents
- Run the tools read-only. Don't write into the game folder, and don't launch or
  inject into the running game client (no memory reading, no input automation).
- Copy only the values you need into `resources/` data files, and name the source table
  and row in a comment or in your summary.
- If a tool or path above still says TODO, say so in your summary/verdict and fall back to
  the web, marking the values **unverified**.
