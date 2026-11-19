---
id: 003-key-binding-screen
title: Key binding screen for the five skill slots
todo_item: Key binding screen (change the key of each skill slot; the game pad must bind the new key)
reference: 003-key-binding-screen.md
scenarios: keybind_open, keybind_rebind, keybind_conflict
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
The player can change the key of each of the five skill slots (Q W E R T by default) from a
key binding screen styled like PoE 1's options panels. The new key is used for casting and
is shown on the skill bar in the HUD. This is the first slice of the TODO item: the three
top mouse-button slots are not part of it.

# Scope
1. **Screen.** A `Window` subclass (`KeyBindingPanel`) opened and closed with the `O` key
   (or Escape to close). It uses the game's own panel art already in `resources/poe/ui/inventory`
   (`PanelTitleBar`, `PanelFrameBottom`, `PanelFiller`) and the golden close button, like the
   other windows. Title "Key Bindings" (text at 28 px or more).
2. **Rows.** One row per skill slot: the slot's skill icon (or an empty slot if no skill),
   the skill name ("Empty slot" if none), and a key box showing the current key name
   (`SkillBar.getKeyName`). Rows are in slot order 1–5. A "Reset to default" button restores
   Q W E R T.
3. **Rebinding.** Click a key box: it shows "Press a key…". The next key pressed becomes that
   slot's key; Escape cancels; clicking elsewhere cancels. Keys that other game functions use
   (the flask keys 1–5, and C, I, P, N, O, F, G, L, H, K, Space, Escape) are refused with a
   short red message ("Key already used by …"). A key used by another skill slot is **swapped**
   (the two slots exchange keys), see reference F3.
4. **Applying.** `SkillBar.setKey` is called, `ExileGamePad` watches the new key (the pad's
   watched-key list is built from `SkillBar.getKeys` in `ExileGame`; it must be rebuilt or made
   dynamic so a rebound key actually works and the old key stops working), and the HUD skill
   slots show the new letter.
5. **No clicks through.** Clicks on the panel don't send the player walking (same rule as the
   inventory and character panels). While waiting for a key, skills don't fire.
6. **Hard-coded overlaps.** `T` (test item) and `R` (revive) are fixed game pad keys that
   overlap the default skill keys. Leave their behaviour alone, and don't put them in the
   refused list (the five defaults must stay bindable).

# Out of scope
- The three mouse-button slots, assigning other skills to slots, binding keys for flasks,
  inventory or other windows, saving bindings to disk (save/load is its own TODO item),
  gamepad support, an Escape menu.

# Acceptance criteria
- **AC1** `keybind_open.png`: the panel is open in the zone with five rows, each showing slot
  number, skill icon and name (per the starting kit's gems, "Empty slot" for the rest) and the
  default key (Q, W, E, R, T). Title, rows and buttons don't overlap, text is readable at
  1920×1080, and the panel uses the game's frame art and close button.
- **AC2** `keybind_rebind.png`: slot 1 was rebound to `Z`. The screenshot shows `Z` in the
  slot 1 key box, and the HUD skill bar's first slot shows `Z`. `notes.txt` logs "slot1 key
  before = Q, after = Z", "pad watches Z = true", "pad watches Q = false" and "cast on Z =
  true, cast on Q = false" (mana spent only by the Z press).
- **AC3** `keybind_conflict.png`: pressing `I` while waiting for a key is refused: the panel
  shows a red message that names the use, and the slot keeps its key. `notes.txt` logs
  "refused I -> key kept = true". A second note logs the swap: slot 2 (W) bound to the key of
  slot 3 (E) gives "swap: slot2 = E, slot3 = W".
- **AC4** `notes.txt` logs that Escape while waiting cancels without a change, and that
  "Reset to default" gives Q W E R T.
- **AC5** While the panel waits for a key, a click on a key box does not move the player
  (logged player position unchanged) and no skill fires (mana unchanged).
- **AC6** Normal play is unchanged in other screenshots: HUD, inventory (I), character (C),
  flasks 1–5 and the tree (P) all still work and nothing throws in the capture logs.

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `keybind_open`: wait for the zone, press `O`, wait ~5 updates, shoot `keybind_open`, stop.
- `keybind_rebind`: open the panel, click slot 1's key box, press `Z`, wait 3 updates, shoot
  `keybind_rebind`, close the panel, log the notes of AC2 (one press of Z and one of Q with
  mana logged before and after each), stop.
- `keybind_conflict`: open, click slot 1's key box, press `I`, shoot `keybind_conflict` while
  the message shows; then click again and press Escape (AC4 note); bind slot 2 to slot 3's key
  (swap, AC3 note); click "Reset to default" and log the five keys (AC4); stop.
  Scenarios send key and mouse input the way existing scenarios do (`pointAt`, key helpers in
  `CaptureScenarios`); add a helper for a key press if none exists.

# Allowed differences
- Layout and spacing differ from PoE's options window as long as it is recognisably the same
  style (dark panel, golden title and close button, key boxes).
- The font is the project's font, not Fontin.
- Only five slots (PoE has eight, three being mouse buttons).
- Only skill-slot bindings are listed, not PoE's long list of actions.
