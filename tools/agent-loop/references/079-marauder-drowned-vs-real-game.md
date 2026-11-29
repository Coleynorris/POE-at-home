# Reference: the Marauder and the Drowned, size, speed and attack timing (PoE 1)

Status of each fact: **verified** (with the game table or file it came from) or
**unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The Drowned of the Strand is `ZombieDrownedStrand1`: `MovementSpeed` 8, `AttackSpeed` 2400 ms, `MaximumAttackDistance` 8, `ModelSizeMultiplier` 100, model `Metadata/Monsters/ZombieDismember/Zombie.ao` | verified | `python -X utf8 C:/Projects/poe-extract/scripts/lookup.py monstervarieties _row==1219 --cols Id,Name,MovementSpeed,AttackSpeed,MaximumAttackDistance,ModelSizeMultiplier,AOFiles` |
| F2 | Hillock (`ZombieBossHillockNormal`) has `ModelSizeMultiplier` 130 and `MovementSpeed` 16, so he is 30 % taller and twice as fast as the Drowned. Used here only to say the size multiplier is real data; he is a later slice | verified | `lookup.py monstervarieties _row==1193 --cols Id,MovementSpeed,AttackSpeed,ModelSizeMultiplier` |
| F3 | The unarmed Marauder swings in 833 ms (`WeaponSpeed`), damage 2 to 8, reach 8 | verified | `lookup.py characters _row==0 --cols Id,WeaponSpeed,MinDamage,MaxDamage,MaxAttackDistance` (T:characters r0, as in spec 008) |
| F4 | Driftwood Club: 690 ms per swing, reach 11, 6 to 8 damage | verified | T:weapontypes r173 (TODO B03) |
| F5 | A stun lasts 350 ms; the flinch animation plays for that time | wiki, not in the tables | W:Stun (TODO R2) |
| F6 | The player's base movement speed in the real game is 100 % ("movement speed" as a percentage); its value in pixels is not in any table. In this build the player walks 4.5 px/update (270 px/s) and the Drowned at the R1 scale of the table speed (8) | **unverified** (pixel scale); the ratio to the Drowned's `MovementSpeed` is also unverified | `Player.BASE_SPEED`; TODO R1 |
| F7 | The Drowned walks slower than the player and the Drowned's walk looks like a shamble; in videos it takes about as many steps as the player over the same ground, but at a slower pace. Estimate by eye | **unverified** | gameplay video |
| F8 | Sprite sheets: Marauder run 132×202 px frames, 8 frames at 6 updates per frame; Drowned walk 104×174 px, 14 frames at 6 updates per frame; both rendered at 80 px per metre, 45° camera | verified (what the build has) | `resources/poe/marauder/*.properties`, `resources/poe/zombie/*.properties` |
| F9 | The game draws at the user's resolution; this project draws a fixed 1920×1080. For videos scale the frame to 1920×1080 before measuring (and say it was upscaled or downscaled) | verified | TODO "How to read this plan" |

## What to look for in reference pictures
- **Size:** the player's head-to-feet height against the Drowned's. The Drowned stands a
  little shorter than the player when hunched. Compare height in pixels on a 1080p frame; a
  full-screen video at 1080p is best.
- **Walking:** feet in contact with the ground, no sliding; the number of steps per second
  (count frames between two same-foot contacts).
- **Swing:** the moment the weapon or arm lands against how long the whole animation lasts;
  the Marauder's club swing is fast and the Drowned's is slow with a long wind-up.
- **Hit, flinch, death:** a normal hit gives no flinch; a stun makes the monster jerk back for
  a third of a second; on death the zombie falls and stays on the ground.
- Ignore blood, impact flashes, dust, sounds, the player's armour and any league effects.

## Search queries for gameplay screenshots
- `path of exile twilight strand marauder first drowned` (video)
- `path of exile 3.x marauder act 1 twilight strand gameplay 1080p`
- `path of exile act 1 marauder heavy strike drowned`
- `path of exile twilight strand speedrun` (long clean 1080p footage of the beach)
- `poewiki Drowned`, `poewiki Marauder` (pictures of the models)
- then `python -X utf8 tools/agent-loop/video-frames.py search "<query>"` and
  `frames <id> <start> <end> [every]`. The video `7sCFij0umto` (used for the Strand in the
  077 work) may already show the beach start, check it first.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
