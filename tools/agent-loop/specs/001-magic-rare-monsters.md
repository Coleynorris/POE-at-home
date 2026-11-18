---
id: 001-magic-rare-monsters
title: Magic and rare monsters, monster packs and the target name plate
todo_item: Packs + rare monsters with modifiers
reference: 001-magic-rare-monsters.md
scenarios: target_normal, target_magic, target_rare, monster_packs
min_fidelity: 7
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Act 1 monsters come in three rarities, as in PoE 1: **normal**, **magic** and **rare**.
Magic and rare monsters have modifiers that change how they fight, more life, and give
more experience. Monsters spawn in **packs**. Hovering any monster shows its **name plate**
at the top middle of the screen, as in the game.

# Scope
1. **Rarity on monsters.** `Monster` gets a rarity (reuse `Exile.Rarity` NORMAL / MAGIC /
   RARE; uniques such as Hillock keep their current boss bar and are not changed).
2. **Monster modifiers.** A small table of real PoE 1 monster modifiers (at least 6, see
   the reference), each with a display name and a real effect in code (e.g. faster
   movement and attacks, added fire damage, life regeneration, more armour). Magic gets
   1–2 modifiers, rare 3–4 (or the numbers the reference verifies). No modifier twice on
   one monster.
3. **Rarity bonuses.** More life and more experience for magic and rare monsters, using
   the multipliers in the reference (verified values; if a value can't be verified, use
   the reference's fallback and log it in a comment and in the summary).
4. **Rare names.** Rare monsters get a generated two-word name as in PoE 1 (e.g.
   "Grim Bite"), from word lists in a data file under `resources/`, not hard-coded in Java.
   The monster type ("Drowned") still shows under it.
5. **Name plate on hover.** When the mouse is over a living monster (normal, magic or
   rare), draw at the top middle of the screen: the name in its rarity colour, a life bar
   under it, and for magic/rare the modifier names under the bar. Normal = white,
   magic = blue, rare = yellow (the colours in `Rarity`, or the reference's verified
   values). Nothing is shown when no monster is hovered. Hillock keeps his boss bar.
6. **Packs.** Monster spawning in `AreaInstance` groups monsters into packs: a pack is
   several monsters placed close together. Some packs are all magic. Some are normal
   monsters led by one rare. Most are plain normal packs. Pack sizes and how often each
   kind appears follow the reference. Packs are part of the cached instance, as monsters
   already are (D4).

# Out of scope
- Uniques other than Hillock, rare monster minions, item drops depending on rarity
  (just leave a TODO comment), monster auras or visual effects for modifiers, and
  the in-world life bars over monsters' heads.

# Acceptance criteria
- **AC1** `target_normal.png`: a normal Drowned is hovered; the name plate shows "Drowned"
  in white with a life bar, centred at the top of the screen, not overlapping the zone
  name, the help text or the FPS counter.
- **AC2** `target_magic.png`: a magic monster is hovered; its name is blue and its 1–2
  modifier names are listed under the life bar.
- **AC3** `target_rare.png`: a rare monster is hovered; it shows a two-word generated name
  in yellow, the monster type, a life bar and 3–4 modifier names.
- **AC4** The life bars are drawn with the game's own UI art from the atlas when it is
  available in `resources/poe`, like the boss bar; a plain bar is acceptable only if the
  summary says which art is missing.
- **AC5** `notes.txt` (from the capture scenarios) logs, for each hovered monster:
  rarity, name, modifiers, maximum life, and experience value. The magic and rare
  numbers match the reference multipliers applied to the normal monster's values.
- **AC6** At least one modifier has an effect that can be checked in the notes, e.g.
  "Hasted" logs a higher movement speed than a normal Drowned.
- **AC7** `monster_packs.png` + notes: the Twilight Strand shows several packs. The notes
  list every pack (kind, size, centre position). There is at least one magic pack and one
  rare-led pack, and the totals are close to the reference's frequencies.
- **AC8** Leaving and coming back (instance cache) keeps the same rarities, names and
  modifiers. Checked in a scenario note: "after reload: same packs = true".
- **AC9** Normal play still works: Hillock's boss bar, ground item labels, the inventory
  and the HUD are unchanged in the screenshots, and nothing new throws exceptions in the
  capture logs.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `target_normal`, `target_magic`, `target_rare`: wait for the zone. Place one monster of
  that rarity about 250 px from the player, in view and idle (it must not attack during
  the shot). Move the mouse onto it, wait ~10 updates, shoot `target_<rarity>`, log its
  values, stop.
- `monster_packs`: log every pack in the zone, take one shot with the camera on a magic
  pack and one on a rare-led pack (`monster_packs.png`, `monster_packs_rare.png`), leave
  and come back (as the L key does), log whether the packs are identical, stop.

# Allowed differences
- Monster sprites aren't tinted by rarity (PoE doesn't tint them either).
- The font is the project's font, not PoE's Fontin.
- Modifier effects may be simplified as long as each one changes a real value.
- Pack placement uses our map's spawn points, not PoE's.
