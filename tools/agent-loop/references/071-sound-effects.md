# Reference: sound effects (PoE 1)

Status of each fact: **verified** (game table / file seen on this PC) or **unverified** (with why).
Sound has no picture: the reviewers judge it from the logs. Footage is only for which event makes a sound and how often.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Item sounds: T:soundeffects rows list `SoundFile` per item kind, e.g. r12 `ItemDropLarge` `Audio/Sound Effects/ItemSounds/item_drop_large.ogg`, r13 `ItemDropSmall` `…/item_drop_small.ogg`, r9 `Flask` `…/flask.ogg`, r10 `GoldDrop` `…/PCoin.ogg`, r27 `Scroll` `…/scroll.ogg`, r30 `Gem` `…/gem.ogg`, r33 `Orb` `…/orb.ogg`, r36 `SmallWoodenWeapon` `…/small_wooden_weapon.ogg`, r28 `UseFlask` has an empty `SoundFile` | verified | `lookup.py soundeffects Id=.` (table dumped 2026-11-29) |
| F2 | Weapon impact sounds: T:impactsounddata `Sound` holds a folder pattern with `$(#)` for the variant number, e.g. r0 `CritFlesh` `WeaponImpacts/Critical/Critical_Flesh_$(#).oggSG`, r1 `CritGhost`, r2 `CritRock`, r3 `CritSkele`, r4 `CritWater`, r5 `CritMetal`, r12 `Fire` `Elemental/Fire$(#).oggSG`, r13 `Ice`, r14 `Lightning`; r6 `GoreHit` `WeaponImpacts/ExtraGoreMicro/Hit_$(#).oggSG`; r18 `PlayerCritLayer` `WeaponImpacts/Critical_Layer/Critical_Stereo_$(#).oggSG`. The suffix `.oggSG` means a sound group: one of several numbered variants. The table has no plain "normal hit" row, so the normal-hit sample comes from the same bank | verified (table); the normal-hit file is **unverified** | `lookup.py impactsounddata Id=.` |
| F3 | Footstep surfaces: T:footstepaudio r0 `Default` (index 0), r1 `StonePath`, r2 `WetMud`; more rows follow. Which surface the Strand's sand maps to is not in the table | verified (rows) / **unverified** (sand mapping) | `lookup.py footstepaudio Id=.` |
| F4 | The sounds live in FMOD banks stored loose in `C:\Program Files (x86)\Steam\steamapps\common\Path of Exile\FMOD\Desktop`: the folder holds thousands of `.bank` files, among them `WeaponImpacts.bank`, `WeaponSwinging.bank`, `Footstep.bank`, `UI_General.bank`, `ImpactingSteel.bank`, `PlayerStash.bank`, `WeaponArmourRack.bank`. The bank of the item sounds (F1) was not identified | verified (file names seen with a file search); the contents of each bank **unverified** | file search 2026-11-29 |
| F5 | Banks can be unpacked by `C:\Projects\poe-extract\scripts\extract_music.py` (`list <bank>`, `extract <bank> <sample> <out.wav>`): it rebuilds the Vorbis stream of FSB5 blocks and decodes through ffmpeg. It worked on `Music1.bank` for S02 (the two tracks in `resources/poe/music/`). Sound effect banks may use other codecs (the script's table lists PCM, FADPCM, Vorbis, …) or several FSB5 blocks | verified for the music bank; **unverified** for the effect banks | spec 070, `resources/poe/music/`, the script's docstring |
| F6 | PoE 1 plays a swing sound when an attack starts to move, an impact sound when a hit lands (a different set per hit target material: flesh, ghost, rock, skeleton, water, metal, matching the `Crit…` ids of F2), a footstep per step on the surface under the character, a drop thud when loot falls, a pick-up sound taken from the item type, and a click on interface buttons | **unverified** (general game knowledge; no wiki number) | gameplay videos; poewiki pages on items/sounds have no numbers |
| F7 | Several hits in one frame play one impact sound, not one per hit, and far-away sounds are quieter. The exact distance curve is not published | **unverified** | gameplay video check |
| F8 | The game runs at 60 updates per second (so 3 600 updates = 60 s) | verified (repo) | `src/Exile/ZoneScene.java`, spec 070 F10 |
| F9 | The audio side in this repo exists: `AudioPlayer` (`start(resourcePath, loop)`, `Track.setGain/stop/getPositionSeconds`, `isDevicePresent`) and `Music` (S02) | verified | `src/Exile/AudioPlayer.java`, `src/Exile/Music.java` |

## What to look for in reference pictures
Nothing to see. If footage is used, take a video of the first minutes of The Twilight Strand with sound: count
how often swings, hits and footsteps sound during a fight against Drowned, whether a hit sounds on a miss (it
does not), and what the first pick-up of a Scroll of Wisdom or a gem sounds like. Write the video id and time.

## Search queries
- `path of exile twilight strand marauder first fight gameplay`
- `path of exile heavy strike sound effect`
- `path of exile item drop sound scroll of wisdom pick up`
- `poewiki sounds footsteps impact`
- `video-frames.py search "path of exile act 1 twilight strand gameplay"` gives picture frames only: judge sound
  from the logs.

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
