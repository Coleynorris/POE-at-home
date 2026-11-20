# Reference: chests, barrels and Ruthless Support (The Twilight Strand, PoE 1)

Status per row: **verified** (game data on this PC) or **unverified**. The game data wins over the wiki.

## Facts
| # | Fact | Status | Source |
|---|------|--------|--------|
| F1 | The beach barrel is `Metadata/Chests/Barrel1old`, `Name` "Barrel", model `Metadata/Chests/Barrels/Barrel1old.ao`, with the mod `ChestBarrelExplosion` | verified | `lookup.py chests Id=Barrel1old` (T:chests r8) |
| F2 | Barrels are rows 0–12 of T:chests, boulders r20–25, cairns r26–34, urns r86–90 | verified | `lookup.py chests Name=Barrel` |
| F3 | The Large Chest = `Metadata/Chests/CopperChestEpic3`, `Name` "Large Chest", levels 0–100 | verified | `lookup.py chests Name=Chest` (T:chests r39) |
| F4 | That the Strand's Large Chest is exactly r39, and where it lies on the beach | **unverified** | W:The_Twilight_Strand_(Act_1) says half way along the beach |
| F5 | The Marauder's start support gem is Ruthless Support (T:characters r0 `StartSupportGem` → T:skillgems r340, granted effect `SupportRuthless`, red / Strength, allowed types MeleeSingleTarget and Slam, excluded Channel, NoRuthless, Triggered) | verified | `lookup.py grantedeffects Id==SupportRuthless` (T:grantedeffects r8769) |
| F6 | Level 1: cost multiplier 120 %, player level requirement 1 | verified | `lookup.py grantedeffectsperlevel GrantedEffect==SupportRuthless` (r51130) |
| F7 | Every third melee attack is a ruthless blow: more damage, less bleed and stun effect. The level 1 numbers are in the `SupportRuthless` rows of T:grantedeffectstatsetsperlevel | numbers **unverified** here; the implementer looks them up and writes them in this file | W:Ruthless_Support |
| F8 | A barrel breaks in one hit and drops an item only sometimes (about 15 % in the spec) | exact chance **unverified** | W:Barrel |
| F9 | A mana cost of 8.4 is shown as 8 | rounding rule **unverified** | gameplay |

## What to look for in reference pictures
- Barrels: a wooden barrel on the sand; once hit it is broken planks and a hoop, and no longer blocks.
- The Large Chest: a big chest on the beach; its name over it on mouse-over; open lid after the click; a red
  gem label lying next to it.
- The tooltip or skill bar of Heavy Strike with Ruthless linked: the cost is higher than 7.

## Search queries for gameplay screenshots
- `path of exile twilight strand large chest ruthless support marauder`
- `poe 1 act 1 beach barrel breaking drops`
- `poewiki Ruthless Support level 1 every third attack`
- `path of exile heavy strike ruthless support mana cost tooltip`
