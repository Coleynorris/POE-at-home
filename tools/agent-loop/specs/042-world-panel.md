---
id: 042-world-panel
title: World panel with the Act 1 map, area pins and waypoint travel
todo_item: D08 Waypoints and the world panel
reference: 042-world-panel.md
scenarios: world_panel_view, world_panel_pins, world_panel_travel
min_fidelity: 6
status: todo   # todo | skip   (done / blocked is kept in state.json by the loop)
---

# Goal
Key U opens the game's **world panel** instead of the plain quest journal: the Act 1 map picture with a pin for
each area, lines between connected areas, a marker on the area the player is in, and the quest list under the
map. Pins show whether an area is the town, an activated waypoint, a visited area or a not yet visited one.
When the panel is opened in **travel mode**, clicking the pin of an activated waypoint travels there through the
loading screen. This is the first slice of D08: the panel, the pins, the activated-waypoint set and the travel
rules. The waypoint stone in the world and the activation click come in a later slice (only Lioneye's Watch has
a waypoint among the maps built so far, and it has no stone yet).

# Scope
1. **Panel.** A new `WorldPanel` built on the UI kit (D01, `UiPanel`), docked to the left edge at 68 %, opened and
   closed with U (and Escape closes it, as for the other panels). It replaces the journal on U: the quest list
   moves into the lower part of the world panel (reuse `QuestLog` / the journal's list and text, keep the
   journal's rules: names white, "(Optional)", gold "Quest Complete", text of the selected quest). The old
   `QuestJournalPanel` class may stay as the lower part or be folded in; the scenarios that use it
   (`quest_journal*`) must still run, adjusted if the class moves. Title: "World" (**unverified**).
2. **Art, from the UI atlas** (cut with `cut_ui_piece.py` into `resources/poe/ui/world/`; names in the
   reference): `WorldPanelMapAct1` as the map, the five pin icons and their `Highlighted` twins that exist
   (`TownPinIcon`, `ActivatedWaypointPinIcon`, `VisitedWaypointPinIcon`, `VisitedPinIcon`, `RevealedPinIcon`),
   `WorldPanelPlayerIcon`, `WorldPanelConnection` (+ `Highlighted`), `WorldPanelQuestListBackground`,
   `WorldPanelQuestFrame` and `WorldPanelOptionalQuestFrame`. A missing twin may be replaced by a 20 % brighter
   copy; say so in the summary.
3. **Area data.** The pins are the 17 Act 1 areas of `resources/areas/act1.areas` (`AreaGraph`): name, level,
   town, waypoint, connections already there. Add a small data file `resources/areas/act1_pins.txt` with each
   pin's position on the map picture (fractions or pixels of the 902×570 art). Positions are **unverified**: the
   implementer places them by eye on the map picture (rivers, caves, the prison tower, the sea), each pin on the
   place that carries its area's name or the region it belongs to, and says so in the summary. No two pins may
   overlap (distance between centres at least 60 % of a pin's width). Connection lines are drawn between
   connected areas of Act 1 only (the links to Act 2 `1_2_9` and `1_2_1` are not drawn).
4. **Pin states.** Per pin: the town is `TownPin`; an area whose waypoint is activated is `ActivatedWaypointPin`;
   a waypoint area the player entered but has not activated is `VisitedWaypointPin`; any other entered area is
   `VisitedPin`; an area never entered is `RevealedPin` (mapping of names **unverified**, reference F5). Hovering
   a pin draws its `Highlighted` twin and, next to the cursor, a label with the area's name and level
   ("The Coast", "Area level 2"). The current area carries the `WorldPanelPlayerIcon` above its pin.
5. **Character state.** A `WaypointState` kept with the character (the same place as the quest flags): the set of
   activated waypoint area ids and the set of entered area ids. Lioneye's Watch is activated when the player
   first enters it (W:Waypoint, **unverified**); every other waypoint needs an activation call
   (`activate(areaId)`, used by the test hooks now and by the stone in the next slice). Entering an area (through
   `ExileGame.enter`) adds it to the entered set. The state survives a zone change (same object).
6. **Travel mode.** `openForTravel()` opens the panel so that clicks on pins travel; plain U opens it in view
   mode where clicks on pins do nothing. In travel mode a left click on a pin:
   - of an **activated** waypoint that is not the current area and whose map exists: goes there with
     `ExileGame.enter` (the loading screen of C08 plays, the instance cache of D13 decides between a kept and a
     new instance), and the panel closes;
   - of an activated waypoint **without a map yet**: shows the line "(not built yet)" for 2 s next to the panel,
     no travel;
   - of an inactive area, of the current area, or of an area that is not a waypoint: no travel, no message.
   A click on the panel never moves the player (the UI kit rule).
7. **Test hooks:** the panel's open / travel-mode flags; the list of pins with their state and position; the
   state of the pin under a given point; the activated and entered sets; the area id travelled to and the number
   of travels; the line shown after a refused click.

# Out of scope
- The waypoint stone (the ring on the ground), its click and its activation sound; opening the panel by walking
  to a stone (next slice of D08).
- Maps for any area except The Twilight Strand and Lioneye's Watch; the travel to an area without a map is
  refused with a message.
- Portals (D09), quest locations icons on the map (`WorldPanelRevealedQuestLocationIcon`), the difficulty tab, the
  legend, the Act 2 map and the Act 2 exit links.
- Saving the activated set to the JSON save (S01 will do it; the state object just has to be easy to save).
- Keyboard binding changes: U stays the key; nothing new in the key binding screen.

# Acceptance criteria
- **AC1** `world_panel_view.png`: the panel is open in view mode in the town, docked left. It shows the Act 1
  map picture from the game's art, the 17 pins (none hidden behind another one or outside the picture), the
  connection lines between connected areas, and under the map the quest list on the game's list background with
  the quest names. Text is at least 28 px (the project's rule) or, for the pin labels, the same size as other
  panels' tooltips.
- **AC2** `world_panel_pins.png` (hover) and its notes: with Lioneye's Watch activated, The Coast activated by
  the test hook, and The Twilight Strand entered, the picture shows the town pin, an activated pin, a visited
  pin and revealed pins with visibly different icons, the player icon over the current area, and the highlighted
  pin with a label "The Coast / Area level 2" while the mouse is on it. `notes.txt` lists the 17 pins with their
  state: town 1, activated 2 (town + Coast), visited 1 (The Twilight Strand), revealed the other 13 (the
  Strand's pin is `VisitedPin`, not a waypoint).
- **AC3** `notes.txt` (logic): U toggles the panel (open true, then false); Escape closes it; in view mode a click
  on the Coast pin logs "travels = 0"; opened with `openForTravel()` a click on an inactive waypoint pin (The
  Submerged Passage) logs "travels = 0" and no message; a click on the current area's pin logs "travels = 0".
- **AC4** `world_panel_travel.png` and notes: the player starts in The Twilight Strand's instance with Lioneye's
  Watch activated, the panel is opened for travel, a click on the town pin logs "travelled to 1_1_town, travels
  = 1", the panel closed, the loading screen showed its picture (`LionEyesWatch`) and the area after the load is
  `1_1_town`. A second panel opened in the town for travel and a click on the Coast pin (activated, no map)
  logs "travels = 0" and the shown line "(not built yet)"; a screenshot shows that line next to the panel.
- **AC5** The entered set contains `1_1_1` and `1_1_town` after the travel; the activated set is unchanged by the
  travel; the same two sets are the same objects (identity logged as "state kept = true") after going through a
  zone change.
- **AC6** Earlier panels still work: the inventory, the quest reward window, the NPC talk panel, the UI kit test
  panel (Y), and the former journal scenarios end without an exception; the quest list in the world panel shows
  the same quests and texts as the old journal for the same flags (one quest "Enemy at the Gate" with its state
  text, logged side by side).
- **AC7** Speed: with the panel open, the average frame time over 300 updates stays under 16.7 ms, and no frame
  takes over 50 ms in the update where it opens (the map picture and the icons are loaded on first open, not
  every frame).

# Capture scenarios (add them to `src/Exile/CaptureScenarios.java`)
- `world_panel_view`: new game in Lioneye's Watch (as the town scenarios do), press U, wait 10 updates, shoot
  `world_panel_view`, log the pins and the panel's size and position, close with U, log open = false.
- `world_panel_pins`: from the same start, mark The Coast as activated, enter The Twilight Strand (so it counts as
  visited) and open the panel again, put the mouse on the Coast pin, wait 5 updates, shoot `world_panel_pins`, log
  the pin states and the label text, then the three refused clicks of AC3 (view mode click, inactive pin, current
  area), Escape.
- `world_panel_travel`: start in The Twilight Strand with the town activated, `openForTravel()`, click the town
  pin, log the travel, the loading picture name and the new area id; then in the town `openForTravel()`, shoot
  `world_panel_travel` with the Coast pin clicked and the message showing, log the refusal and the sets (AC5),
  and the frame times of AC7 over 300 updates with the panel open.

# Allowed differences
- Pin positions on the map are placed by eye (unverified) and the panel's exact size and position may differ
  from the game's, as long as the proportions of the art are kept and nothing overlaps the life or mana globes.
- The panel title and the "(not built yet)" line are the project's wording.
- The lower quest list may look simpler than the game's (the game shows quest frames with icons per quest); the
  list background art must be the game's.
- The font is the project's font, not PoE's Fontin.
