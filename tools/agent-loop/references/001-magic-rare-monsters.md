# Reference: monster rarity, modifiers, packs and the target name plate (PoE 1)

Status of each fact: **verified** (with source) or **unverified** (from memory). This file
was written on a PC without the game, so every number here is a starting point only.
**The game data wins** (see `tools/agent-loop/GAME_DATA.md`): the implementer looks each
unverified value up there (tables suggested below), uses the game's value, and names the
table/row in the summary. The reviewers check those values against the same data.

Game data to look up: monster rarity life/XP multipliers (rarity table or the
`monster_rarity` / `rare_monster_life_+%_final`-style stats), `Mods` rows with the monster
domain (modifier names, values, how many magic/rare get), `MonsterPacks` and
`MonsterPackEntries` for the Twilight Strand (pack sizes, magic/rare chances), the rare
name word lists, and the UI atlas pieces for the target name plate and its life bar.

## Facts

| # | Fact | Status | Source to check |
|---|------|--------|-----------------|
| F1 | Monsters have four rarities: normal, magic, rare, unique | verified (the game's UI and the wiki use these terms throughout) | https://www.poewiki.net/wiki/Rarity |
| F2 | Name colours: normal white, magic blue, rare yellow, unique orange-brown. This project's `Rarity` already uses the item colours: magic `#8888FF`, rare `#FFFF77`, normal `#C8C8C8` | colours of items verified in the project; monster names use the same colours (**unverified** that they're exactly equal) | https://www.poewiki.net/wiki/Rarity |
| F3 | Magic monsters have 1–2 modifiers, rare monsters 3–4 (more with some league/map mods) | **unverified** | https://www.poewiki.net/wiki/Monster_modifier |
| F4 | Magic and rare monsters have more life than normal ones. Fallback values if they can't be verified: magic +100% more, rare +400% more (×2 and ×5) | **unverified** (the exact multipliers changed over patches; search the current values) | https://www.poewiki.net/wiki/Monster#Rarity , https://www.poewiki.net/wiki/Rarity |
| F5 | Magic and rare monsters give more experience. Fallback: magic ×1.5? rare ×3? | **unverified**: look it up | https://www.poewiki.net/wiki/Experience |
| F6 | Rare monsters have a generated two-word name (a prefix word + a suffix word, e.g. "Grim Bite", "Corpse Gnaw"), with the monster's type shown under it. The word lists depend on the monster family | **unverified** details. The game file `Data/MonsterRareNames` (or similar) holds the lists | https://www.poewiki.net/wiki/Rare_monster , game data via poe-dat-viewer (https://snosme.github.io/poe-dat-viewer/) |
| F7 | Hovering a monster shows a name plate at the **top centre** of the screen: name in rarity colour, a thin life bar under it, and the modifier list (magic/rare) under the bar. Bosses get the bigger ornate bar instead | verified from gameplay (this is how the game's UI works); check the exact layout against screenshots | gameplay screenshots, see the queries below |
| F8 | Common monster modifier names in early acts: "Hasted", "Extra Fire Damage", "Extra Cold Damage", "Extra Lightning Damage", "Armoured", "Regenerates Life", "Vampiric", "Extra Physical Damage", "Evasive", "Energy Shield" | **unverified**. Check the exact display names and their effects | https://www.poewiki.net/wiki/Monster_modifier , https://www.poewiki.net/wiki/List_of_monster_modifiers |
| F9 | "Hasted": the monster moves, attacks and casts faster (fallback: +30% speed) | **unverified** number | same as F8 |
| F10 | Packs: magic monsters usually come as a whole pack of magic monsters. Rare monsters come with a pack of normal monsters around them. Act 1 zones are mostly normal packs | **unverified** proportions. Fallback: per pack 75% normal, 17% magic, 8% rare-led; pack size 3–7 | https://www.poewiki.net/wiki/Monster_pack (if it exists), https://www.poewiki.net/wiki/Area |
| F11 | Normal Drowned at area level 1: this project uses 22 life, 3–6 damage, 90% experience (MonsterVarieties) | project values (see `src/Exile/Monster.java`) | — |

## What to look for in reference pictures
- Where the name plate sits (top centre, how far from the top edge, its width compared to
  the screen), the font size of the name compared to the modifier lines, the colour of
  each line, and whether the modifiers are one per line.
- The life bar: its thickness, colour (red), background, and frame or ornament.
- A rare monster's plate: name line, then type line (e.g. "Drowned"), then bar, then mods.
- How packs look on the ground: how close the monsters stand, and how many there are.

## Search queries for gameplay screenshots
- `path of exile rare monster name plate screenshot`
- `path of exile hover monster name life bar top of screen`
- `poe 1 magic monster modifiers hasted extra fire damage screenshot`
- `path of exile twilight strand rare zombie`
- `reddit pathofexile rare monster mods ui`
- YouTube: "Path of Exile act 1 league start" (pause on a hovered rare).

## Found references (reviewers add URLs here in their verdict's `references_used`)
- (none yet)
