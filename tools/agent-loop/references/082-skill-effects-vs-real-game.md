# Reference: Heavy Strike and Ground Slam in PoE 1 (effects, timing)

Status of each fact: **verified** (game data table or file list) or **unverified**. Game data wins
over the wiki (`tools/agent-loop/GAME_DATA.md`). The look of the effects is judged from real frames
(`video-frames.py`), because no table gives it.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Heavy Strike: active skill `heavy_strike`, types Attack, MeleeSingleTarget, Multistrikeable, Melee; "Attacks enemies with a forceful blow. Requires a Mace, Sceptre, Axe, Sword or Staff." The Marauder's start gem | verified | T:activeskills r189 (`lookup.py activeskills Id==heavy_strike`), T:grantedeffects r1336 (`HeavyStrike`, cast time 1000) |
| F2 | Heavy Strike's numbers per level (damage +%, attack speed −15 %, mana 7 at level 1) are already in `resources/gem_levels.txt` from T:grantedeffectsperlevel r13218–r13223 and T:grantedeffectstatsetsperlevel r13094–r13099; this item does not change them, only logs them | verified | `resources/gem_levels.txt` line 70 |
| F3 | Ground Slam: active skill `ground_slam`, types Attack, Area, Multistrikeable, Melee, Slam, Totemable. "Slams the ground in front of you, creating a wave that travels forward and damages enemies with an increased chance to stun. The wave deals more damage to closer enemies. Requires an Axe, Mace, Sceptre, Staff or Unarmed." | verified | T:activeskills r6, T:grantedeffects r9887 (`GroundSlam`, cast time 1000) |
| F4 | Ground Slam particle files in the game: `Metadata/Particles/groundslam.pet`, `groundslamdownwards.pet`, `groundslamsteam.pet`, `groundslammiddle.pet`, `groundslammiddle2.pet`, `ground_slam_shocksmoke.pet`; the support version under `Metadata/Particles/slam_support/ground_slam/` (`ground_slam.pet`, `wave.pet`, `particle_burst.pet`, `ground_slam_dust_ring.pet`); the Vaal version under `Metadata/Particles/vaal_skills/ground_slam/` (larger, not the base skill). Which of these the base skill uses is **unverified**: find the skill's `.ao` (look in `Metadata/Effects/Spells/` and the player's animation effects, and in `all_files.txt`) and translate it as the Fireball notes describe | files exist, which are used **unverified** | `C:\Projects\poe-extract\out\all_files.txt` lines 1874363–1874368, 1875706–1875710, 1874836–1874849 |
| F5 | How to unpack: `.ao`/`.pet`/`.trl` → JSON with `poe_data_tools translate`; `.mat` → `extract`, UTF-16 JSON naming the textures and tints; textures → PNG with `dump-art`. It worked for Fireball | verified for Fireball, **unverified** for Ground Slam | `C:\Projects\poe-extract\fireball_effect_notes.md` |
| F6 | Look in the game: Heavy Strike is a single overhead blow with a small white-orange impact flash and a few sparks on the target, no area effect; Ground Slam is a short cone of cracked dust and rock that moves forward from the character with debris and a dust ring at the start | from play and wiki pictures; exact shapes, sizes and times **unverified** | W:Heavy_Strike, W:Ground_Slam (pictures), videos |
| F7 | Stun: a hit's stun chance is 200 × damage / target maximum life; the flinch lasts 350 ms (R2). Ground Slam has an increased chance to stun (value in its stat set; already in the build) | verified (wiki + table) | TODO R2, W:Stun, `resources/gem_levels.txt` |
| F8 | The swing's damage lands when the weapon reaches the ground, about 40–60 % into the animation, not on the first frame | **unverified**: measure it on the video | gameplay |

## What to look for in reference pictures
- **Heavy Strike**: the frame where the arm is highest (wind-up), the frame where the weapon is
  down (hit), and the 3 frames after. What shows on the monster at the hit: a flash, sparks, a
  blood puff (blood shows on flesh monsters like zombies), a short shake. The same swing on a
  Drowned, not on a boss.
- **Ground Slam**: the frame the weapon strikes the ground, then every 100–250 ms: the dust ring
  at the character, the cone moving out, debris pieces flying up and falling, the dust fading.
  Measure the cone's length and width in the character's own heights (the player is about 130 px
  tall in our sprite, see spec 079) so the video's zoom cancels.
- Where the effect sits: on the ground (drawn under characters) or above them; whether it lights
  the sand.
- The ground texture behind it: beach sand, so the dust reads as lighter than the ground.

## Search queries for gameplay screenshots
- `path of exile marauder heavy strike twilight strand`
- `path of exile ground slam marauder act 1`
- `path of exile heavy strike mace gameplay 1080p`
- `path of exile ground slam skill effect close up`
- `poewiki Ground Slam`, `poewiki Heavy Strike` (the skill pages' pictures)
- YouTube: "Path of Exile Marauder league start Ground Slam Twilight Strand". Use
  `tools/agent-loop/video-frames.py search "<query>"`, then `frames <id> <start> <end> [every]`,
  and write down the id and time of every frame used.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
