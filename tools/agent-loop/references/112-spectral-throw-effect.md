# Reference: Spectral Throw's effect (PoE 1)

Status of each fact: **verified** (read on this PC, source named) or **unverified**. The game data wins over the wiki.
The contents of the effect files were not read when this was written (the planner listed file names and table rows only). The
implementer's export (`spectral_throw_particles.txt`) is the source for every emitter number, so no particle-count limit was
worked out in advance: AC9 asks for the bound from the exported file and sets the limit at 1.5 times it. The flight length
below is worked out from the project's own numbers (spec 104). The time limits (16.7 ms average, 50 ms worst frame) are those of
specs 105 to 111, which passed with similar effects.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Spectral Throw: granted effect `SpectralThrow`, active skill `spectral_throw` "Throws a spectral copy of your melee weapon. It flies out and then returns to you, in a spinning attack that damages enemies in its path." Action type `ThrownWeaponProjectile`, projectile skill, 13 melee weapon classes | verified | T:grantedeffects r2881; T:activeskills r367 |
| F2 | Hits are forgotten after 225 ms, so a monster in the path can be hit going out and coming back | verified | T:grantedeffectstatsets r2889 (`spectral_throw_forget_hit_list_time_override` 225) |
| F3 | The files that look like the player's effect: `metadata/effects/spells/spectral_weapon_throw/rig.ao`, `spectralweaponthrow_impact.ao`, `pet/wind_blast.pet`; particles in `metadata/particles/spectral_weapon_throw/` (`cyl.pet`, `mid.pet`, `mid_mini_impact.pet`, `weapon_throw_small_mid.pet`, `weapon_effects/small_weapon.epk`, `large_weapon.epk`, `small_weapons.pet`, `large_weapons.pet`); textures `art/particles/spectral_weapon_throw/` (`wind_spiral`, `wind_ada`, `base_wind`, `weapon_overlay`, `runes`, `middle_detail`, `light_gradient`, `flash`); models `art/models/effects/spectral_weapon_throw/spectral_weapon_throw.sm`, `spectral_weapon_throw_impacts/main/spectralweaponthrow.sm` | names verified | `C:\Projects\poe-extract\out\all_files.txt` (grep `spectral_weapon_throw`) |
| F4 | That these files are the gem's own effect is **unverified**: the tables name no `.ao` for `spectral_throw`; only the folder name matches. A second candidate, `metadata/effects/spells/spectral_spinning_weapon/rig.ao` + `spinningweapon.ot`, exists. Files with `fairgraves_`, `kitava_red`, `blacksmithgolem`, `breach`, `zana` in the path are other owners' copies | unverified | all_files.txt |
| F5 | Same-named `small_weapon` / `large_weapon` epk files: one is for small weapons (one-hand), one for large (two-hand); which one the Scion's Rusted Sword takes is **unverified** (it is a one-hand sword: use `small_weapon`, and log the choice) | unverified | file names |
| F6 | The project's throw: 500 px out, 18 px an update, same speed back: about 28 + 28 = 56 updates, 0.93 s at 60 updates a second; it pierces; hit radius 34 px | verified (project) | `SpectralThrow.java` (`RANGE`, `SPEED`, `HIT_RADIUS`); spec 104 |
| F7 | Range, speed and return rule of the real skill are not in the tables; the project's values are kept | unverified | spec 104 reference F5 |
| F8 | A pet's curves run over the particle's life (0 to 1); sizes and speeds are in world units; `ParticlePlayer.PX_PER_WORLD_UNIT` = `Player.PIXELS_PER_UNIT / 10.87` | format verified; scale **unverified** | GAME_DATA.md; spec 087 |
| F9 | Look in play, from memory: a ghostly copy of the weapon spinning through the air, pale blue-white, a wind swirl behind it, runes or a light flicker on the weapon, and a small burst where it hits | **unverified** | W:Spectral_Throw picture or video |
| F10 | The 3D parts (the weapon model of the effect) are not drawn here; the project's own weapon picture stands in | verified (decision of this spec) | spec scope 4 |

## What to look for in reference pictures
- The shape and colour of the thrown weapon's glow and trail (pale blue, white); whether the trail is a wind swirl or a line.
- Whether the weapon turns flat to the ground (spinning like a boomerang seen from above) or stands on edge; the project keeps
  its own spin.
- The size of the burst at a hit against the monster (a small flash, not an explosion).
- Whether the effect shows on the way back as well as out.

## Search queries for gameplay screenshots
- `path of exile spectral throw gameplay` / `path of exile spectral throw effect`
- `poewiki Spectral Throw`
- `python -X utf8 tools/agent-loop/video-frames.py search "path of exile spectral throw gameplay"`, then
  `frames <id> <start> <end> [every]`; write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
