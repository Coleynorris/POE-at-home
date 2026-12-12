# Reference: the Cannibal Fire-eater's flame breath (GTCannibalFlameBreathe / MonsterFlameRedCannibal)

Each fact is **verified** (game data on this PC, looked up with `lookup.py` / `export_particles.py` by the planner on
2026-12-12, or the project's own files) or **unverified**. Game data wins over the wiki (`tools/agent-loop/GAME_DATA.md`).
Where the data does not say how the game does something, the planner decided, and the fact says "decision".

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | T:monstervarieties r2992 `Metadata/Monsters/Cannibal/CannibalMaleChampion` "Cannibal Fire-eater": GrantedEffectsKeys `MeleeAtAnimationSpeed`, `MonsterFlameRedCannibal`, `GTCannibalFlameBreathe`; DamageMultiplier **120**, AttackSpeed 1995, MovementSpeed 44, MaximumAttackDistance 12; AISFile `CannibalFireBreather.ais` (not extracted). r2994 `CannibalMaleChampionLedge` is the same for The Ledge | verified | `lookup.py monstervarieties Id=CannibalMaleChampion --cols Id,Name,GrantedEffectsKeys,AttackSpeed,MovementSpeed,MinimumAttackDistance,MaximumAttackDistance,AOFiles`; `lookup.py monstervarieties Id==Metadata/Monsters/Cannibal/CannibalMaleChampion` (DamageMultiplier, AISFile) |
| F2 | T:grantedeffects r10566 `GTCannibalFlameBreathe`: ActiveSkill `geometry_trigger`, **CastTime 330** ms, Animation `SpellProjectile`. Stat set T:grantedeffectstatsets r10548: `skill_repeat_count` **2**. Per level T:grantedeffectsperlevel r59053: **Cooldown 2000** ms, StoredUses 1 | verified | `lookup.py grantedeffects Id=GTCannibalFlameBreathe`; `lookup.py grantedeffectstatsets Id==GTCannibalFlameBreathe`; `lookup.py grantedeffectsperlevel GrantedEffect==GTCannibalFlameBreathe` |
| F3 | T:grantedeffects r2382 `MonsterFlameRedCannibal`: ActiveSkill `totem_fire_spray_triggerable`, CastTime 333. Stat set r2391: implicit `base_is_projectile`, `projectile_uses_contact_position`, `always_pierce`; constant `skill_repeat_count` 2, `spell_maximum_action_distance_+%` **−75**, `number_of_additional_projectiles` **3** (so 4 projectiles), BaseEffectiveness **1.4**, IncrementalEffectiveness **0.037** | verified | `lookup.py grantedeffects Id==MonsterFlameRedCannibal`; `lookup.py grantedeffectstatsets Id==MonsterFlameRedCannibal` |
| F4 | T:grantedeffectstatsetsperlevel r22186 (`MonsterFlameRedCannibal`, the only row): GemLevel 1, PlayerLevelReq **3**, FloatStats `spell_minimum_base_fire_damage` **0.3** / `spell_maximum_base_fire_damage` **0.6**, interpolation `EXPONENTIAL` on `DamageValue`, **BaseResolvedValues [2, 4]**, DamageEffectiveness −7500, SpellCritChance 0 | verified | `lookup.py grantedeffectstatsetsperlevel StatSet==MonsterFlameRedCannibal` |
| F5 | T:gameconstants r11 `SkillDamageBaseEffectiveness` 3885209 / 1000000 = **3.885209**; r12 `SkillDamageIncrementalEffectiveness` 360246 / 1000000 = **0.360246**; T:effectivenesscostconstants r0 `DamageValue` Multiplier **1.0** (dumped this session with `lookup.py --dump effectivenesscostconstants`) | verified | `lookup.py gameconstants Id=Effectiveness`; `lookup.py effectivenesscostconstants Id=Damage` |
| F6 | The spell's base fire damage at monster level L: E(L) = (3.885209 + 0.360246 × (L − 1)) × 1.4 × 1.037^(L − 1); minimum = round(0.3 × E), maximum = round(0.6 × E). Check against F4: at level 3 (the row's PlayerLevelReq) E = 4.605701 × 1.505517 = 6.934 → 2.08 / 4.16 → **2 / 4**, the row's BaseResolvedValues. DamageEffectiveness −7500 is not applied (with it the row would read 0.5 / 1) | **unverified** formula (it reproduces F4's resolved values) | F4, F5 |
| F7 | Projectile: no table row links `totem_fire_spray_triggerable` to a projectile; the planner takes T:projectiles r53 `Metadata/Projectiles/TotemFireSpray` (the old fire-spray totem's), **ProjectileSpeed 750**, AOFiles `Metadata/Effects/Spells/totems/spells/firespray.ao` | verified row; the link is a **decision** (by the skill's name) | `lookup.py projectiles "Id=[Ff]lame\|[Cc]annibal\|[Ff]ire[Ss]pray" --cols Id,AOFiles,ProjectileSpeed` |
| F8 | `export_particles.py --skill fire_spray metadata/effects/spells/totems/spells/firespray.ao <out>` (run by the planner into the scratch folder `C:\Projects\poe-extract\out\t02\fire_spray_probe\out\fire_spray_particles.txt`, 1102 lines): visits firespray.ao → `metadata/particles/totems/spells/firespray/mid.pet`; **11 emitters, 0 trails, 1 distortion** (`#5` poison_shimmer), textures named 11, **found 11**; every emitter starts at 0 s on animation `firespray_shoot`, bone group `mid`. Rates (per s) × lifetimes (s) × emitter_duration (s): #0 spark2 50.43 × 0.3 × 0.38; #1 spark3 50.43 × 0.2 × 0.38; #2 fireball_flame 62.61 × 0.2 × 0.38 (size 62.6 → 0); #3 fireball_flame2 36.52 × 0.25 × 0.38 (97.9 → 0); #4 light_glare_mid 24.35 × 0.11 × 0.38; #5 distortion; #6 frenzytrail_suckin 48.70 × 0.28 × 0.40; #7 white_sparks 243.85 × 0.07 × 0.42; #8 light_gradient 13.91 × 0.28 × 0.42 (352.7 → 162.8); #9 smoke6frey 26.09 × 0.6 × 0.42; #10 smoketest 33.04 × 0.45 × 0.40. All additive except the two smokes (DownScaledAlphaBlend) | verified (planner's run) | the scratch file named |
| F9 | `MaleCannibalChampion.act`: `SpellProjectile = "channel"` (the breath clip, 333 ms, `contact` at 33 ms). Spec 143's sheet `cannibal_fireeater_breath`: **10 frames × 2 updates**, looping, frame 154 × 165, anchor (77, 124) | verified | reference 143 F6; `resources/poe/cannibal/cannibal_fireeater_breath.properties` |
| F10 | The project: monster notice range **520 px** (`Monster.noticeRange`); spec 146's throw distance = 520 × (1 − 0.30) for `spell_maximum_action_distance_+%` −30, and a shot's range = 1.2 × its throw distance; projectile scale 13 px per update for ProjectileSpeed 1040 (`SkillEffects.PROJECTILE_SPEED`); a monster shot hits the player when within **34 px** (`SkillEffects.PROJECTILE_HIT`); `ParticlePlayer.PX_PER_WORLD_UNIT` = 8.7 / 10.87 = **0.80** | verified (code) | `src/Exile/actors/Cannibal.java` lines 105-118; `src/Exile/effects/SkillEffects.java` lines 54-58; `src/Exile/effects/ParticlePlayer.java` line 61 |
| F11 | Spells cannot be evaded: evasion only works against attacks (W:Evasion). The breath is a spell (`spell_..._fire_damage`), so no accuracy roll | wiki | W:Evasion |
| F12 | Decisions (**unverified**, no data says): one breath = **3 volleys** (the first use and `skill_repeat_count` 2 of F2), one per 330 ms cast; each volley is **4 flames** (F3) fanned over 20° (−10°, −3.33°, +3.33°, +10° from the aim at the player's feet at the release); the fire spray's own `skill_repeat_count` is not applied again; a volley hits the player **at most once** (its first flame to reach him; the others fly on, `always_pierce`); the flames fly at the mouth's height, **95 px** above their ground point (the head on the breath sheet is about 100-110 px above the anchor, read by eye from `tools/agent-loop/runs/.small/cannibal_fireeater_breath-76fb5a1a15.jpg`); DamageMultiplier 120 and the rarity's damage factor apply to the spell as to the swing | **decision** | — |

## Pictures
PoE 1 footage of the breath: video `u6hGjcnwU4M` ("POE Cannibal-Fire eater Spectre"), a player's raised Fire-eater
spectres. The frames are on disk (opened this session):
- **V1** `tools/agent-loop/runs/.web-cache/video/u6hGjcnwU4M/42-50-1/f002.jpg` (t = 43 s): from the spectres at the
  top left, **streaks of fire** fly across toward a boss on the right: each a bright **yellow-orange** flame with a
  white-yellow core and a tail of **yellow sparks** and embers, several side by side, a little apart.
- **V2** `tools/agent-loop/runs/.web-cache/video/u6hGjcnwU4M/42-50-1/f006.jpg` (t = 47 s; the same picture as
  `0-99-5/f010.jpg`): many flames meeting on one spot make a **big billowing orange-yellow blaze**, bright
  yellow-white in the middle, darker orange at the edges, with dark smoke.
- What to compare: the colour (orange-yellow, bright core, sparks, some dark smoke) and the shape (flames flying out
  from the Fire-eater toward his target, a few side by side). **Not** their number or size: the spectres are buffed by
  the player's gems (more projectiles, more area, several spectres at once), so the real Act 1 breath is smaller and
  fewer. No frame shows a Fire-eater's breath at The Coast (none found, below).

In the captures: the Fire-eater (spec 143's sheets) on his `breath` sheet facing the Marauder, flames played from
`fire_spray_particles.txt` flying from his head toward him, and the damage number on him.

## Worked out (the criteria's numbers)
- **Breath distance** (AC1, AC4): 520 × (1 − 0.75) = **130.0** px. **Flame range** = 1.2 × 130 = **156.0** px.
- **Flame speed** (AC1, AC4): 750 × 13 / 1040 = **9.375** px per update; the range lasts 156 / 9.375 = 16.6 updates.
- **Casts** (AC1, AC4): 330 ms × 60 / 1000 = 19.8 → **20** updates per cast = one loop of the breath sheet (10 × 2);
  3 casts = **60** updates. Release at the clip's contact: 33 / 333 = 0.099 of a cast → the first update ≥ 0.099 × 20 =
  1.98, update **2** of each cast: volleys at updates **2, 22, 42** after the breath's start (limits 1-4, 21-24, 41-44).
- **Cooldown** (AC1, AC6): 2000 ms → **120** updates from a breath's start.
- **Start distance** (AC4): walking in at 7 × 44 / 37 = 8.324 px per update, he starts the breath on the first update
  at 130 px or less: between 130 − 8.3 = 121.7 and **130**; limits 121-130.1.
- **Flight to the Marauder** (AC5): the flame leaves 22 px in front of his feet, so it has about 126 − 22 = 104 px to
  go and hits when within 34 px: (104 − 34) / 9.375 = 7.5 → about **8** updates after its release (limits 5-12). The
  outer flames pass 126 × tan 10° = 22 px from his feet, inside the 34 px: all four would reach him, so the "once per
  volley" rule (F12) gives **3 hits** per breath on a standing Marauder.
- **Damage** (AC2, AC5): E(2) = (3.885209 + 0.360246) × 1.4 × 1.037 = 4.245455 × 1.4518 = **6.1636**; 0.3 × E = 1.849 →
  **2**; 0.6 × E = 3.698 → **4**. × DamageMultiplier 1.20 → **2.4-4.8** fire, physical 0. Rolled uniformly and kept
  to a tenth: limits 2.35-4.85. Mean of 200: one roll's spread 2.4 / √12 = 0.693, the mean's 0.049; **3.35-3.85** is
  about ±5 of those around 3.6.
- **After the breath** (AC6): the breath ends at update 60 at about 126 px, more than his reach 12 × 8.7 = **104.4**,
  so he walks about 3 updates and swings: first swing **60-70** updates after the breath's start. The swing (84
  updates, spec 145) ends about 63 + 84 = 147; the cooldown was over at 120, so the second breath starts on the first
  update with no swing going on: about **147** (limits 140-156), and the next swing right after it (its rest of 120
  from 63 is over at 183, before the breath ends at about 207).
- **Particles of one flame** (AC3): the most alive at once while it emits = Σ rate × min(lifetime, emitter_duration)
  over the 10 drawn emitters = 15.1 + 10.1 + 12.5 + 9.1 + 2.7 + 13.6 + 17.1 + 3.9 + 11.0 + 13.2 = **108**; limit
  **165** (≈ 50 % room).
- **Two Fire-eaters** (AC8): the flames of one breath live at most 0.42 s of emission + 0.6 s of smoke ≈ 1 s and the
  three volleys come 0.33 s apart, so at most the 12 flames of a breath at 108 each = 1 296 per Fire-eater, **2 592**
  for two; limit **4 000** (≈ 50 % room). In the game's pack (`1_1_2-cannibalfire`, weight 4 of 100 for the
  Fire-eater, 2-4 monsters) more than one Fire-eater together is rare.

## Search queries used
- `video-frames.py search "path of exile the coast cannibal fire"`, `"path of exile act 1 coast walkthrough"`,
  `"path of exile cannibal fire-eater spectre"` (found `u6hGjcnwU4M`, used), `"path of exile the ledge act 1"`
  (Ledge walkthroughs: `Go7VDTgU_1M`, `7HbESmdodrw`, `rCfoZDLY5jA`; not downloaded, 6-26 min).
