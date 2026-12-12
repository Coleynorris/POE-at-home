# Structure: where code goes

The rules the code follows since the refactor of December 2026. The loop's implementer reads this before
writing code and its reviewers fail a change that breaks it. Keep it short: when a rule changes, change it here.

## Packages

| Package | Holds | Examples |
|---|---|---|
| `Engine` | The course engine (Doctrina). Nothing about this game. | `Game`, `Scene`, `Canvas`, `FrameCapture` |
| `Exile` | Start-up and what every part shares. | `App`, `ExileGame`, `ExileGamePad`, `DevMode`, `GameFiles`, `GameRandom`, `CharacterSave` |
| `Exile.actors` | What lives in a zone and its numbers. | `Creature`, `Player`, `Monster` and its kinds, `Npc`, `PassiveTree` |
| `Exile.combat` | The rules of a fight. | `PlayerCombat` and its helpers (`MovementSkills`, `HolyArmaments`, `ThrownWeapons`, `CombatLog`), `SkillCooldowns` (the player's skill cooldowns, owned by `Player`), `SkillBehaviour` and its classes, `Skill`, `SkillStats`, `Stats`, `Damage`, `Ailment`, `GemType` |
| `Exile.effects` | What a skill looks like. | `ParticleArt` and the `*Art` classes, `ParticlePlayer`, `SkillEffects` and its families of effects (`MoltenEffects`, `MovementEffects`, `CrushEffects`, `ThrowEffects`...) |
| `Exile.items` | Items, the bag, drops, shops' stock. | `Item`, `ItemGenerator`, `Inventory`, `Equipment`, `MonsterDrops` |
| `Exile.ui` | Panels, windows, the HUD, the menus. | `UiPanel`, `Window`, `Hud`, `InventoryPanel`, `TitleScreen` |
| `Exile.world` | Zones: the map, the ground, what stands on it, travel. | `ZoneScene`, `ZoneRenderer`, `ZoneInput`, `Terrain`, `Ground`, `PathFinder` |
| `Exile.audio` | Music and sounds. | `Music`, `SoundEffects` |
| `Exile.tools` | Developer tools. The game never needs them to play. | `TableAudit`, `MusicExtractor`, `SpriteTestScene` |
| `scenarios` (in `test/`) | The capture scenarios, one class per spec. | `Spec058LeapSlam`, `ScenarioRegistry`, `CaptureApp` |
| `unit` (in `test/`) | Unit tests of the rules, no window. | `UnitTests` |

A class stays in the package of the class it extends. A new class goes in the package of what it is, never in
the root `Exile` package unless every part of the game uses it.

## Adding something

| To add | Do this | Not this |
|---|---|---|
| An active skill | A class implementing `SkillBehaviour` (or extending `StrikeBehaviour` / `AreaBehaviour`) in `Exile.combat`, and one line in `SkillBehaviours.of`. | A new `if` on the gem type in `PlayerCombat`. |
| A skill that moves the player, summons or throws something that lives on | Its own class beside `MovementSkills`, `HolyArmaments` and `ThrownWeapons`, owned by `PlayerCombat`. | More fields and update methods in `PlayerCombat`. |
| The plays of a new family of effects (started, updated, drawn, counted) | Its own class in `Exile.effects` beside `BuffEffects`, `CrushEffects`, `MoltenEffects`, `MovementEffects`, `ThrowEffects`..., owned by `SkillEffects`, which calls its update and draw. | More lists and `add…` / `update…` / `get…` methods in `SkillEffects`. |
| A skill's look from a particle file | A class extending `ParticleArt` in `Exile.effects`; warm up with `warmUpOn`. | Copying the fields and the warm-up of another `*Art` class. |
| A damage-over-time ailment | A subclass of `Ailment` (or `StrongestAilment`) and one field in `Monster`, applied by `Monster.sufferFrom`. | New counters and timers written straight into `Monster`. |
| A panel or window | A class extending `UiPanel` or `Window` in `Exile.ui`, built from the `Ui*` controls. | Drawing and hit-testing by hand in `ZoneRenderer` or `ZoneInput`. |
| Something drawn in a zone | A method in `ZoneRenderer` (or in the object's own `draw`). | Drawing from `ZoneScene.update` or from combat code. |
| A key or a click in a zone | `ZoneInput` (and a key in `ExileGamePad`). | Reading the game pad in other classes. |
| A value a scenario must read | Record it in `CombatLog` (fights) or return it from the method the scenario calls. | A `last…`, `count…` or `force…` field added to a game class "for capture scenarios". |
| A capture scenario | One class `test/scenarios/SpecNNN<Name>.java` with `static void register(ScenarioRegistry registry)`, and one line in `ScenarioRegistry`. Shared helpers are in `ScenarioSupport`. | Scenario code under `src/`. |
| A rule with numbers (a formula, a roll, a requirement) | The rule in its class, and checks for it in `test/unit/UnitTests.java`. | A rule only a screenshot can check. |
| A developer tool | `Exile.tools`, started from its own `main` or a dev key (`DevMode`). | A tool the game calls while playing. |
| A random roll | `GameRandom.create("<name>")`. | `new Random()` or a seed from the clock. |

## Not allowed
- A system property or flag left in the game only to bring an old behaviour back (a "before" picture comes from
  the build of the base commit).
- Test keys or debug text outside `DevMode`.
- A class of the game that names a class of `scenarios` or `unit`.
- Making one of these longer instead of adding a class beside it: `ZoneScene`, `PlayerCombat`, `SkillEffects`,
  `Terrain`, `Monster`, `Player`, `InventoryPanel`. A change that adds more than about 60 lines to one of them
  moves the new part into its own class.
- A method longer than about 80 lines, or the same block of code written a third time.

## Refactoring as you go
You may change the structure of the code you touch when it makes the feature fit these rules (extract a class,
move a method, replace a chain of `if` by classes). Keep behaviour the same, say what you moved in the summary,
and run the smoke set: it must pass with no difference in the old scenarios' notes. Don't refactor code the
feature doesn't touch; that is the refactor round's job (TODO.md, item RF01, every 10 features).

## Checking
- `powershell -NoProfile -File tools/agent-loop/unit-tests.ps1` : the unit tests, a few seconds.
- `powershell -NoProfile -File tools/agent-loop/smoke.ps1` : build, unit tests, and the smoke set of old scenarios
  (`-Full` for all of them, `-Baseline <folder>` to compare the notes with an earlier run).
