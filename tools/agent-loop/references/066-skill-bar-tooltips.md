# Reference: skill tooltips on the skill bar (PoE 1)

Status of each fact: **verified** (game table and row) or **unverified**. The game data wins over
the wiki (GAME_DATA.md). Tables read with
`python -X utf8 C:/Projects/poe-extract/scripts/lookup.py activeskills "DisplayedName=^Heavy Strike$" --cols DisplayedName,Description`.

## Facts

| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | Hovering a skill in the skill bar shows the same box as the gem: name in the header, tags line, level, requirements, then cost, attack or cast time, damage, then the description and the support-modified lines. The numbers include the weapon and linked supports | from play; layout **unverified** in writing: check pictures | gameplay screenshots |
| F2 | Description texts (`DisplayedName`: `Description`): Heavy Strike r189: "Attacks enemies with a forceful blow. Requires a Mace, Sceptre, Axe, Sword or Staff." | verified | `activeskills` r189 |
| F3 | Ground Slam r6: "Slams the ground in front of you, creating a wave that travels forward and damages enemies with an increased chance to stun. The wave deals more damage to closer enemies. Requires an Axe, Mace, Sceptre, Staff or Unarmed." (r4 is the older minion/character variant: use r6, the one matching the gem in the project; **unverified** which row the gem uses, compare its `GrantedEffect`) | verified text | `activeskills` r4, r6 |
| F4 | Molten Strike r453: "Infuses your melee weapon with molten energies to attack with physical and fire damage. This attack causes balls of molten magma to launch forth from the enemies you hit, divided amongst all enemies hit by the strike. These will deal area attack damage to enemies where they land." | verified | `activeskills` r453 |
| F5 | Vigilant Strike r618: "Attacks enemies with a powerful melee strike which grants Fortification, reducing damage you take from hits. The cooldown can be bypassed by expending an Endurance Charge. Requires a Melee Weapon." | verified | `activeskills` r618 |
| F6 | Steelskin r1491 / r1701 (same text): "Applies a buff which can take some of the damage from hits for you before being depleted. Shares a cooldown with other Guard skills." | verified | `activeskills` r1491, r1701 |
| F7 | Shield Crush r1747: "Swipe your shield, dealing area damage in three waves in front of you. Enemies can be hit by two of the waves where they overlap." | verified | `activeskills` r1747 |
| F8 | Fireball r84: "Unleashes a ball of fire towards a target which explodes, damaging nearby foes." | verified | `activeskills` r84 |
| F9 | Already in `GemType` constants (do not show twice): Decoy Totem r281, Shield Charge r15, Leap Slam r24/r27/r633, Vitality r241, Enduring Cry r20, Intimidating Cry r1278/r1279 | verified rows; check the constants equal them | `activeskills` |
| F10 | Heavy Strike level 1 mana cost 7, Ruthless Support cost multiplier 120 %: 7 x 1.2 = 8.4, shown as 8 | cost from the TODO (C04, C05) and `grantedeffectsperlevel` r13218 / r51130; the rounding rule is **unverified** | T:grantedeffectsperlevel |
| F11 | The wiki's gem boxes (W:Heavy_Strike, W:Fireball) list "Cost", "Attack Time" or "Cast Time", damage effectiveness, then the stat lines, then the description in grey/white. Order of the description relative to the stat lines: **unverified** in the installed version | wiki | W:Heavy_Strike |

## What to look for in reference pictures
- Where the description sits: under the stat lines, in a separate paragraph, in white or grey.
- That the box for a skill on the bar uses the gem's colour (teal) for the name and shows the
  supported numbers (damage and attack speed change when a support is linked).
- Where the box appears: above-left of the cursor when the bar is at the bottom right.
- Supported-by lines and their colour (blue).

## Search queries for gameplay screenshots
- `path of exile skill bar tooltip heavy strike`
- `path of exile hover skill hotbar tooltip mana cost`
- `poe 1 skill tooltip supported by ruthless`
- `path of exile act 1 marauder skill bar screenshot`
- YouTube: "Path of Exile Marauder act 1 Heavy Strike Ruthless" (pause on the bar tooltip).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
