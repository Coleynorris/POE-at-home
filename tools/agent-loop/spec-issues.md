# Spec issues (for the user: the loop cannot fix a spec)

The loop appends a section per feature: criteria a reviewer waived (with the numbers that prove the
criterion can't be met as written), problems reviewers found in the spec, and specs the lint blocked.

## Audit of the QA items (2026-12-08)
- QA06 and QA07 were ticked after one slice each (specs 081 and 082). They are unticked in TODO.md, with
  what is left listed under each.
- Specs 078 (QA03, the town), 079 (QA04, actors) and 080 (QA05, the HUD) also call part of their item a
  "later slice" in their own text. Their items are still ticked: read each spec's "Out of scope" and
  untick the item if what it left out still matters to you.
- Specs 113 and 114 ("compare a whole run with a video") cost the most and produced lists of differences
  for items already ticked. The planner is now told not to write that kind of spec.

## 116-vendor-windows-vs-real-game (2026-12-09)
- claude-code: AC8 and AC7 cannot be met without a 1080p video frame; the spec allows UNVERIFIED, but the Sell window is therefore still unchecked against the real game.
- claude-code: AC1 'our box' and 'reference box' for the 2x3 item are compared after moving our item to the real item's cell, so only its size is really compared.
- claude-data: AC1's 'one 2x3 item' is compared as if our item sat at the real one's cell, because the stock differs. The spec could say so.
- claude-data: The real boxes are measured by the scenario on the same picture the implementer read the constants from, so AC1 checks consistency more than independent accuracy.
- claude-look: AC7 and AC8 allow UNVERIFIED with no frame, so the Sell window's look and the tooltip price line are not checked against the real game. A reference frame of each should be added to poe-extract.

## 117-vendor-sell-window-look (2026-12-09)
- claude-code: AC4 'keep them only if they sit flush with the cells' is always true for pieces placed as InventoryPanel places them; the real criterion is whether they fit the field.
- claude-code: AC6 asks for 'whether a coin piece is drawn and its name' but there is no way to measure it when the tooltip code has none.
- claude-data: The spec's AC3 does not say whether a field means the near-black inside or the thin grey line around it. The implementer chose the near-black inside and logged the line 'for the record', so this is ambiguous.
- claude-data: AC7 asks for 'the number of times the backing image was rebuilt'. The implementer used the existing UiPanel.getPicturesMade counter, which also counts other kit pictures. This works here, but the criterion could say so.
- claude-look: AC8 can only be checked by grepping the scenario source, and a read-only reviewer cannot always run that.
- claude-look: The spec gave no criterion for the lower field's grid or for the labels, although they are the most visible remaining differences from the real window.

## 118-vendor-sell-window-offers (2026-12-09)
- claude-code: AC2 says distances to the field are 0 to 6 px, but the bag's 53.29 px cell makes 12 cells 640 px, wider than the 637 px field. The implementer worked around it with a Sell-window cell of 53.08 px, which F2 of the reference supports.
- claude-code: AC3 asks the cell centre to be within 25 of near-black and the edge to differ by at least 6; the edge differs by exactly 25 here, so the test is weak at telling cell art from plain field.
- claude-data: AC3's 'at least 6' cell-line test and 'at most 25' centre test are loose: the logged line contrast is exactly 25, so the real window's stronger brown-gold lines are not enforced.
- claude-data: The spec's Cancel-enabled-only-with-items rule contradicts the real frame (F4 shows an orange CANCEL on an empty window).
- claude-data: The 53.1 px cell size cannot be reached with the bag's 53.29 px cell; the implementer used a Sell-window-specific cell of 53.08 px, which fits the spec's own number.
- claude-look: The spec makes Cancel enabled only with items, but the real frame shows it orange with nothing offered. The spec and the frame disagree (F4).
- claude-look: The enabled Accept colour and what the real Cancel does are still UNVERIFIED.

## 119-character-panel-vs-real-game (2026-12-09)
- claude-code: AC4 says the charpanel_values notes 'stay the same', but scope 3 allows a new Defence order. Armour now comes first, so the notes differ in order only.
- claude-data: AC4 says the charpanel_values notes stay the same, but the spec's own goal (Armour first, as in the real game) changes the Defence line order, so the notes cannot stay identical.
- claude-look: AC1 'last line' cannot be met by place while the project leaves out 7 real Defence lines; it should be judged by label.

## 120-stash-and-escape-menu-vs-real-game (2026-12-10)
- claude-code: AC2 says 'the same limits' but does not repeat AC1's 'or listed in AC6 as not fixable' escape clause, so the menu's height and last-two-button positions are literally outside the limits. The 'Allowed differences' line (buttons with no screen: left out) covers it; state the escape clause in AC2.
- claude-code: AC1/AC2 'measured +-3 px by eye' with hard-coded real boxes in the scenario cannot be re-checked automatically; the spec could ask for the crops to be kept next to the notes.
- claude-data: AC2 asks for the menu height within 8 % of the frame's and the buttons' places by label. This cannot be met while the project has no shop and no log-in screen. The spec should say to compare buttons by place only, or to expect the 4-button menu.
- claude-look: AC2's height and position limits cannot hold when the project has fewer buttons than the real menu; the spec should say that the height is judged per button, or list it under Allowed differences.

## 121-world-panel-vs-real-game (2026-12-10)
- claude-code: AC1 asks every element within 10 px / 8 % while Allowed differences accept Dialog text widths; the text box and title letters are text-dependent and the spec does not say how to measure them.
- claude-data: AC1's 'first quest line' does not apply to the real strip, which shows quest frames and no names. The implementer compared the text box's heading instead.
- claude-data: AC3 asks for a 'Quest Complete' suffix, but the real strip shows none.
- claude-look: AC1 lets a gap stay when it is listed 'not fixable', so a text-size gap can pass although it was a choice (the kit's 28 px text). The spec should say whether the project's text-size rule beats the real game's size.
- claude-look: The title letters' box depends on a darkness threshold that picks up the plate's grain; the spec should say how to measure it. The new first-unbroken-run measure works but is the implementer's choice.

## 122-npc-talk-window-vs-real-game (2026-12-10)
- claude-code: The spec lists npc_speech_scrolled as a capture scenario but only registers qa_npc_look as new. The scenario was an existing shot inside npc_speech, so attempt 1 failed with 'Unknown capture scenario'.
- claude-data: The spec lists a 'Goodbye' row in the speech window; the real frames show only 'Continue', so the build follows the frames.
- claude-look: No English frame of Nessa's list was found; the layout comes from a Portuguese client frame, which is fine for sizes.

## 123-passive-tree-screen-vs-real-game (2026-12-10)
- claude-code: AC7 'Behaviour unchanged' conflicts with the game's 'Click to unallocate' wording; the spec should say which wins (the implementer kept behaviour and added 'Right ').
- claude-data: The spec and the reference name HUDPassivePoint(s) for the points bar, but the game's tree bar uses PassiveTreePointLeft/PointsLeft (r135/r136), as the frame shows.
- claude-data: AC7 is titled 'behaviour unchanged', but the game's footer wording ('Click to unallocate') implies a left click refund. The spec does not say which wins. The implementer kept the project's right click refund.
- claude-look: AC1 asks for centres and sizes for the popup, but its width depends on the text; the spec already allows judging it by the title line and the line pitch.
- claude-look: The spec requires Thick Skin and Resolute Technique to be hovered, but neither is near the Marauder's start, so the capture re-centres the view; the two popups are therefore not shown at the start position.

## 125-map-exit-and-waypoint-icons (2026-12-10)
- claude-code: AC1 asks for one minimap shot with both doors and the waypoint (qa_map_icons_town_minimap.png). The town's two exits are 104 tiles apart and the minimap shows 67 tiles across, so that is impossible. The Capture scenarios section already allows _a/_b shots; the AC1 text should say so.
- claude-code: The Strand scenario says 'travel to The Twilight Strand', but scenarios start there.
- claude-code: The spec's reference line points to a reference file, but the Reference section says '(no reference file)'.
- claude-data: AC1 names one qa_map_icons_town_minimap.png with both doors, but the two town exits are 104 tiles apart and the minimap shows only 67 tiles across, so both can never fit; the scope text's _minimap_a/_minimap_b fallback is needed.
- claude-data: The spec says the reference is 'no reference file' while the front matter points to references/125-map-exit-and-waypoint-icons.md.
- claude-look: AC1 asks for one minimap shot, but the two town doors are 104 tiles apart and the panel shows 67 tiles, so one shot per door is the only possibility. The spec could say so.
- claude-look: The Capture scenarios section says to travel to The Twilight Strand, but every scenario already starts there.

## 124-melee-skill-effects-vs-real-game (2026-12-10)
- WAIVED AC6 (claude-code): Leap Slam and Shield Crush replays are equal (notes 'AC6 ... replayed' equal = true). For Molten Strike the strike's own damage is equal (9.992 vs 9.992), as are the ball count (4) and the hit. The balls' damage on the struck Drowned cannot stay equal because scope 5 moves the landing range. Video mean 1.77 heights x 123 px / 8.70 px per unit = 25 units, and the 20 % limit gives at least 20 units. The balls are rolled at random positions in 17.5-32.5 units, so their landings differ from the 5-20 range's. The earlier 4.966 came from balls landing inside the 9-unit burst of the struck monster, and the new ones land outside it. Spec scope 5 itself allows the change, so AC6's 'pairs are equal' contradicts it for this one share.
- claude-code: AC6 asks for equal damage pairs for Molten Strike while Scope 5 allows moving the ball landing range, which changes the balls' hits on the struck monster by construction. State which share must stay equal.
- claude-code: AC3 asks for the landing width beside the video's value but gives it no limit, while Scope 5 says to fix sizes. Say whether the landing size must match.
- claude-code: AC4 requires the biggest wave within 25 % of the video while AC1 lets an UNVERIFIED skill be judged by the game files. Link the two.
- WAIVED AC6 (claude-data): Scope 5 lets Molten Strike's ball landing range move so the mean lands within 20 % of the video's 1.77 heights = 25 units. Any range whose mean is 20-30 units and that keeps the wiki's 15-unit spread starts at 12.5 units or more; the balls' burst radius is 9 units (BALL_RADIUS), so no ball can hit the struck Drowned. Its old 4.966 ball roll in molten_strike_effect's set-up (seeds 89) therefore has to become 0; AC2 and AC6 cannot both hold for the balls' share. The parts the range does not touch are equal: the strike's own damage 9.992 (= 14.9583 - 4.966), ball count 4, strike landing. Leap Slam and Shield Crush are equal.
- claude-data: AC6 asks for equal damage on the same seeds while Scope 5 lets Molten Strike's ball range move to a mean of about 20-30 units. That puts every ball outside its 9-unit burst around the struck monster, so the balls' share of the damage cannot stay equal. The spec should say AC6 compares only the strike's own damage for Molten Strike.
- claude-data: AC4 cannot be checked without footage showing the player; the spec could name a video.
- claude-look: AC6 asks for equal damage and also lets Molten Strike's ball landing distance change by Scope 5. The balls' damage to the struck Drowned can therefore not stay equal. The spec should say that only the strike's own share must match.
- claude-look: The only Shield Crush footage found hides the player, so AC4's 25 % size match could not be measured. The spec should name a usable clip or accept UNVERIFIED.

## 126-refactor-molten-effects (2026-12-10)
- claude-code: Scope 4 lists Spec057MeleeSplashLifetap among the callers to change, but it names none of the moved members; the implementer built it unchanged. The reference already hints at this, so the list could be corrected.

## 127-shield-charge-effect-vs-real-game (2026-12-11)
- claude-code: AC3 says H = 130 px 'logged as measured on our sprite', but the sprite measures 123 px; state which H applies.
- claude-code: Scope 4 says 'one display scale per drawn emitter' for the end part too, while the build uses one shared END_SCREEN_SCALE for all end emitters.
- claude-code: Scope 2 says the dome is 'seen from above' (as Shield Crush); the build paints it from its side, which the video supports. The spec wording is outdated.
- claude-data: AC3 says H = 130 px but our Marauder measures 123 px; the AC3 centre limit now passes by a wide margin (0.23 H), but the spec's number should be the measured one.
- claude-data: Scope 4 says one display scale per drawn emitter, but END_SCREEN_SCALE is one scale for the whole end part; the wording should say whether that is allowed.
- claude-data: AC3's 'streaks' measurement is not defined in the spec (here: emitter #1's lit pixels behind the dome's back edge); the spec should say how it is measured.
- claude-look: AC3 says H = 130 px but the Marauder sprite measures 123 px. The spec could say 'as measured' without a number.
- claude-look: Scope 3's rig bone alone puts the dome 0.57-0.60 H from the H/2 point. That is only just within AC3's 0.6 H. The build now meets it through the dome's orientation, not the bone.
- claude-look: No video pixel measurement was done by me; AC1's values are the implementer's readings.

## 128-savage-crab-sprites (2026-12-11)
- SPEC LINT: acceptance criteria numbered twice: AC3

## 129-kelp-shore-crab-sprites (2026-12-11)
- SPEC REPAIRED by the loop (after attempt 2, criteria the reviewers found impossible as written). Why: AC3: claude-code (not_met): Sheets unchanged. notes.txt 'AC3 Shore Crab' lines: 42.6, 49.5, 59.8, 41.5, 35.1, 32.1, 36.1, 52.8 % near-black (limit 30 %), all false; Kelp 8 figures <= 0.6 % and anchor inside the box true for all 16. New 'AC3 colour' lines: the Shore texture's mean brightness is 62.8 and the render keeps 0.61 of it (Kelp 0.60), so the same Sand Spitter light darkens both alike; 0.61 x ~63 lands under the 40 black line. Scope 2 'with the Sand Spitter's settings' and AC3 '<= 30 %' cannot both hold for this dark texture with the shared render script, and the reference's 'Limits worked out' assumed a lighter shell. Still not met as written; flagged as a spec fault (the build uses the game's own texture), not waived because the implementer never tried a brighter render of the Shore Crab. || claude-data (not_met): notes.txt lines 23-30: the Shore Crab's grey share is 32.1-59.8 % for all 8 figures (limit 30 %), each logged '<= 30 %: false'. The Kelp Crab's 8 figures are 0.0-0.6 % and the anchor lies inside the box for all 16 (lines 15-30). Lines 35-37 show the cause. The game's Nimblespraycrab_colour.dds averages 76,64,48 (brightness 62.8), and the shared render keeps 0.61 of that brightness (0.60 for the Kelp Crab), so the Shore Crab's render averages 44,39,33 and 43.1 % of its pixels pass the 'near black' rule. The texture is the game's own and is applied correctly, and the criterion's 30 % assumes a lighter shell. The implementer has not changed anything for this criterion since attempt 1. The criterion is literally not met, so it stays not_met. I flag it as a spec fault because the spec requires the Sand Spitter's settings and the shared render darkens this texture.
  Changed lines:
      +   (all three channels within 12 of each other, and all below 40 or all above 215): at most 30 % for each of the 8
      +   Kelp Crab figures and at most 75 % for each of the 8 Shore Crab figures (its game texture is a dark brown:
      +   reference "Limits worked out"); and whether the anchor point lies inside the figure's opaque box (true for all 16).
      + 
      + ## Spec changes
      + - 2026-12-11: AC3: near white/grey/black share "at most 30 % for each of the 16 figures" -> "at most 30 % for each of the 8 Kelp Crab figures, at most 75 % for each of the 8 Shore Crab figures". Why: the Shore Crab's own texture (`Nimblespraycrab_colour.dds`) averages 76,64,48 (brightness 62.8) and Scope 2's shared Sand Spitter render keeps about 0.61 of it, so the render averages 44,39,33, at the 40 "near black" line, and the 8 figures measured 32.1-59.8 % (about 50 % expected); 50 % with about 50 % room is 75 %, still well under the near 100 % of an untextured or black render.
      -   (all three channels within 12 of each other, and all below 40 or all above 215): at most 30 % for each of the 16
      -   figures; and whether the anchor point lies inside the figure's opaque box (true for all 16).

## 129-kelp-shore-crab-sprites (2026-12-11)
- claude-code: AC3's near-black rule counts genuine dark texture pixels as grey; the 75 % limit for the Shore Crab is a loose bound (measured max 59.8 %).
- claude-data: AC5 says crabs 'about 250 px' from the player; the build puts them at 200 and 295 px (within a reasonable reading of 'about', but loose).
- claude-look: AC3's original 30 % limit for the Shore Crab was set without checking its dark texture; the repaired 75 % limit fits. A texture-based measure would be a more robust check than a render-based one for dark creatures.

## 130-coconut-spider-crab-sprites (2026-12-11)
- claude-code: AC6 says the dead Spider Crab's opaque pixel count is 'logged' from the shot, but a sheet-frame count satisfies it; the spec could say which of the two is meant.
- claude-look: AC5's 'facing the player' is met by LEFT-facing sheets, while the player faces RIGHT. This is fine, but the spec could say which facing is meant.
- claude-look: The reference F9 says no real picture was usable. Wiki pictures File:Coconut_Crab.jpg and File:Spider_Crab.jpg exist and can serve as the reference.

## 131-coast-drowned (2026-12-11)
- claude-code: AC8 depends on a base-commit run, which a read-only reviewer cannot make. The implementer's saved base notes made it checkable this time; the loop should keep a stored base notes.txt for monster_packs.
- claude-look: AC5 asks that the plate be shown for 'the mouse on' the Coast Drowned but sets no criterion that makes the hovered monster visible in the picture; the hover bar over the upper zombie does it here.
- claude-look: The spec says that no real picture is to be compared. The reviewer charter still caps fidelity at 6 without one; I found one wiki picture (File:Drowned.jpg) and judged the look from it.

## 132-savage-crab-sprites (2026-12-11)
- claude-code: AC3 says 'painted pixels' but the Savage Crab texture has flat black gutters, not white ones; the measuring rule had to be widened (this changed the Coconut Crab's spec 130 ratio from 0.78 to 0.77).
- claude-code: AC5 says 'placed around the player', which the Strand's narrow open band of sand cannot give; a line through the player was used.
- claude-data: AC3: the colour texture CrabParasite_colour_DXT1 has flat-black gutters (only 75 % of its pixels are painted), not white ones like the small crabs' textures. Counting them gave a ratio of about 1.00, outside 0.40-0.90. The implementer excluded black gutters (all channels 8 or below) from 'painted pixels', which also moved the Coconut Crab's ratio from 0.78 to 0.77. The spec should define 'painted' for black gutters.
- claude-data: AC5 says 'placed around the player', but the Strand's open sand is a narrow band, so the crabs stand on one line through the player. All distance and overlap limits are met.
- claude-look: AC5 says the crabs are 'placed around the player', but the criterion itself only checks distance and overlap; the Strand's open sand is narrow, so 'around' could not be a ring. Say 'on open sand within 200-450 px'.

## 133-savage-crab-monster (2026-12-11)
- SPEC LINT: acceptance criteria numbered twice: AC8

## 134-kelp-shore-crab-monsters (2026-12-11)
- claude-look: AC5/AC6 use screenshots at fixed points; the Shore Crab walk shot shows no name plate, which the spec did not require.

## 133-savage-crab-monster (2026-12-11)
- claude-code: AC6 says swings are 60 to 70 updates apart and the allowed differences explain 66; fine, but AC7 and AC5 wording 'its 3rd update in the WALK state' leaves the first counted step ambiguous (21 positions are needed for 20 steps); the scenario's reading is reasonable.
- claude-look: AC5 says savage_crab_walk.png shows the medium crab walking but does not say whether its plate should show; the capture has none, which is fine.

## 135-coconut-spider-crab-monsters (2026-12-11)
- claude-code: AC1 says any other 'not ok:' line in notes.txt must be the old gem;ARCANE_SURGE one, but the audit's notes print about 100 'not ok:' lines that are all listed exceptions (flasks, gems, drops, music); none is ARCANE_SURGE. Read literally it cannot be met; the implementer's reading (no non-exception mismatch, none naming the crabs) was used and the audit reports mismatches 0.
- claude-look: AC1 asks for 28 ok lines in table_audit.txt but notes.txt only carries the totals (0 mismatches); a reviewer who can't open table_audit.txt must rely on the totals.
- claude-look: The reference has no real picture of the Spider Crab or of the Coast crabs' motion, so the speed and animation can't be compared with the real game.

## 136-coast-crab-packs (2026-12-11)
- claude-code: AC3 says 'extras placed' only in the notes, while AC2 counts extra rolled; the spec does not say what to do when the extra finds no room (the build skips it).
- claude-data: AC8 says 'at least 3 members placed' and 'plate reads Savage Crab' but the scenario chose a rare-led pack whose rare small crab stands at the centre; fine, but the spec does not say which pack kind to prefer.
- claude-look: AC8 asks that the large crab be 'clearly larger' but the picture does not state a size ratio; ModelSizeMultiplier 110 against 60/80 (reference F5) was used as the yardstick.

## 137-gravel-eater-sprites (2026-12-11)
- claude-code: Scope 3 asks for Blender's holdout shader, which the workbench renderer used by the export scripts does not honour; the spec should say 'holdout or an equivalent mask'.
- claude-code: AC1 asks for 'the --step' as a logged value, but the render .json only stores updatesPerFrame, so the scenario derives step = updatesPerFrame / 2. It would be clearer to write the step into the .json.
- claude-look: The spec says to use Blender's holdout shader, but the workbench renderer ignores it; the implementer used a second mask pass with the same result. The spec could allow this.

## 138-refactor-movement-effects (2026-12-11)
- claude-code: The AC1 regex also matches the class comment's comment lines (32-33). The spec already excludes comment lines, so this is only a note.

## 139-gravel-eater-monster (2026-12-11)
- claude-code: AC5 'hidden on the update before (true)' can only be true by construction in this loop; the spec does not say how to check it independently.
- claude-data: AC5 'stops there' at 400 px: the walk ends at about 404 px; the spec says 'about 400' elsewhere, so it can be judged, but the wording could say 'about'.
- claude-look: AC1 asks a reviewer to read monster_stats.txt, but with the tools of this seat only the notes can be checked; harmless for a visual reviewer.

## 140-gravel-eater-packs (2026-12-11)
- claude-code: Scope 5 says nothing else in Spec139GravelEaterMonster.java changes, which stops CLEAR_MARGIN and COAST_LEVEL from being made package-visible for reuse; Scope 6 says to reuse spec 139's helpers by calling them, so the two instructions pull against each other. The copy in Spec140 is a minor duplication.
- claude-data: The reference says pack members are 50-95 px from the centre, but the first member sits at the centre (0.0 px, notes line 498). Harmless to the criteria.

## 141-male-cannibal-sprites (2026-12-11)
- claude-code: AC6 does not say which walk frame the 108 px height is read on; the walking sheet's height changes per frame.
- claude-data: Reference expects 31 idle frames (floor(90/3)+1) but the render gave 30; harmless, AC2's range is 25..35.

## 142-female-cannibal-sprites (2026-12-11)
- claude-code: AC1 asks for the clip 'death' = soul_suck while the reference F7 lists a separate 'death' clip (1666 ms); the spec is clear enough that it is not blocking.

## 143-cannibal-fire-eater-sprites (2026-12-11)
- WAIVED AC5 (claude-code): Idle ratio 1.260 (1.05..1.27) holds, so the body is at 115 %. The walk ratio is 1.576 (limit 1.40) because the game's own run_torch clip (the spec mandates it) carries the torch raised above the head: male walk 132 px x 1.15 = ~152 px body, plus the torch, 62.1 units long (scavthrowtourch.fmt.json bbox z -47.6..14.5) at 92 px/m = ~57 px, gives ~209 px, and the measured tallest walk frame is 208 px (facings_png row 2, UP / UP_LEFT / UP_RIGHT show the arm and torch above the head). The spec reference assumed the torch 'changes the top little'. No build with run_torch and the torch on L_Weapon can come under 1.40 x 132 = 185 px without cutting the torch or changing the clip, both against the spec. The Drowned ratio 1.564 vs limit 1.55 is 0.9 % over, under the 2 % rounding rule. The build follows the game data on this point.
- claude-code: AC5 walk limits (0.90..1.40 vs the male, 0.90..1.55 vs the Drowned) ignore that run_torch holds the torch above the head in the UP facings: measured 1.576 and 1.564 with the body at the right scale (idle 1.260).
- claude-code: AC3 asks 'the club is in one hand and the torch in the other' for all eight facings but the torch is a small pale stick that is hard to see in some facings of row 2; this is read from the picture only.
- WAIVED AC5 (claude-data): Idle ratio 1.260 (1.05..1.27) holds. The two walk ratios miss: Fire-eater walk 208 px tall against male 132 (1.576, limit 1.40) and Drowned 133 (1.564, limit 1.55). The spec fixes the game's own clip run_torch (act Run, F6), the torch (62.1 units, F4) on L_Weapon and 92 px/m; in cannibal_fireeater_facings.png row 2 (UP, UP_LEFT, UP_RIGHT) the clip carries the torch raised over the head, adding about 57 px (62.1 units x 0.92) above the body, which the reference's 'changes the top little' assumption did not allow for. Any build following the spec's clip, item and scale gives this height. On that point the build matches the game files: body ratio in the idle (1.260) and AC6 walk frame 0 LEFT (1.206, 0.90..1.40) are in range, so the 115 % scale is right.
- claude-data: AC5 walk ratios (0.90..1.40 against the male, 0.90..1.55 against the Drowned) cannot hold with run_torch: it carries the 62-unit torch overhead, so the tallest walk frame is 208 px (1.576 and 1.564). The reference's 'the torch changes the top little' was wrong for this clip. Measure walk frame 0 facing LEFT (as AC6 does) or widen the limits.
- WAIVED AC5 (claude-look): Only the two walk-frame ratios miss; idle ratio 1.260 is within 1.05..1.27. Spec Scope 4 fixes walk = run_torch and Scope 3 fixes the 62.1-unit torch on L_Weapon, while AC5 wants walk/male walk <= 1.40 and walk/Drowned <= 1.55. Arithmetic: the male walk is 132 px, so 1.40 allows 184.8 px. Body at 115 % of the male = 132 x 1.15 = 152 px, and a raised torch adds 62.1 units x 0.92 px/unit = 57 px, giving about 209 px against the logged 208 px (ratios 1.576 and 1.564). No build using the spec's clip and held item can come under 184.8 px. The build follows the game data: run_torch carries the torch raised, visible in row 2 UP, UP_LEFT, UP_RIGHT of cannibal_fireeater_facings.png. The AC6 walk-frame-0 LEFT ratio is 1.206 (in range).
- claude-look: AC5 walk ratios (0.90..1.40 against the male, 0.90..1.55 against the Drowned) assumed the torch changes the top little; with run_torch the torch adds about 57 px, so the real values are 1.576 and 1.564. The reference's 'Limits worked out' is wrong on this point.

## 146-cannibal-rock-throw (2026-12-11)
- claude-code: AC7 asks only for at least 1 rock; it does not say how often a held-off Cannibal may throw again.
- claude-look: AC1 asks the reviewer to check the unit test, which the look seat cannot run; it was judged from the summary only.

## 147-cannibal-firethrower-male-sprites (2026-12-11)
- claude-code: The reference expected a 'short brown wooden torch', but the game's own woodburn_colour_dxt1 texture is grey-blue, so the build cannot be brown without inventing a colour.
- claude-code: The reference's 1.38 size ratio is not seen (the walk ratio is 1.07 and the AC6 ratio 1.000), but the 0.90..1.60 range holds.
- claude-look: The reference and the earlier review described the torch as 'brown wooden'; the game's own texture (woodburn_colour_dxt1) is charred grey-blue. The spec text should say 'charred grey wood'.
- claude-look: AC3 does not say how visible the torch must be in each facing; the added orange-marked rows are what make it checkable.

## 148-coast-map (2026-12-12)
- claude-code: Scope 1 gives --crop as 'x y w h' but overlay_to_map.py takes X0 Y0 X1 Y1.
- claude-code: overlay_1.png has a gap in its outline under the Tidal Island door icon, so the script leaks unless that icon is patched; the spec does not mention it.
- claude-data: Scope 1 gives --crop as 'x y w h' but overlay_to_map.py takes X0 Y0 X1 Y1.
- claude-data: overlay_1.png has a gap under the Tidal Island door icon, so the script leaks unless that icon is patched; the spec does not say so.
- claude-look: Scope 1 gives --crop as 'x y w h' but overlay_to_map.py takes X0 Y0 X1 Y1 (the implementer noted this).
- claude-look: overlay_1.png needs a small patch over the Tidal Island door icon for the script not to leak; the spec does not say so.

## 150-cannibal-firethrower-female-sprites (2026-12-12)
- claude-code: The spec's capture-scenario text numbers AC1, AC2, AC4, AC5, AC6 but the shared code keeps the older AC labels; the implementer's summary documents the mapping.
- claude-code: AC4 requires 'No MISSING line' but gives no way to exercise the new MISSING path.
- claude-data: The notes lines still use the older specs' AC numbers (code AC3 = spec AC3/AC4, etc.); the summary maps them.
- claude-look: The reference says no real picture of the female fire-thrower exists, but her pack's women (same body, dagger and death pose) can be seen in video Aa77oOxjd2I; the spec could point to it. No real frame shows the torch itself, so the torch can only be judged from the game files.
- claude-look: The in-zone picture cannot show the torch at its size, so AC7 proves only position, scale and distances; the torch itself is proven by the facings picture and the notes.

## 151-cannibal-firethrower-monsters (2026-12-12)
- claude-code: Scope 4 says to regenerate the whole table_snapshot.txt with the exporter, but AC2 requires exactly 28 added lines and 'mismatches 0'. The generator's full output adds 237 lines (28 + 202 gem + 7 music_sfx) and 6 audit mismatches, so no build can meet both as written. The implementer committed the generator's lines in the generator's order with the 209 older-drift lines filtered out by a line filter, not typed by hand; that meets AC2 and the spirit of Scope 4 and I judged it so. The spec should say 'regenerate, keeping only the lines the snapshot already holds plus the 28'.
- claude-code: Spec 134's logLevelTwo helper labels its level 2 lines 'AC2:' while the spec calls them AC3 (the summary notes it).
- claude-data: Scope 4 asks to regenerate the whole snapshot with the exporter, but the full output adds 237 lines (not 28) and gives 6 audit mismatches. AC2 needs exactly 28 added lines and mismatches 0, so the implementer filtered the output. Scope 4 and AC2 should say the filtering is expected.
- claude-look: Scope 4 asks to regenerate the whole table_snapshot.txt, but the generator also adds 209 gem and music_sfx lines that AC2 (exactly 28 added, mismatches 0) rejects; the implementer filtered them out. The spec should say how to handle that older drift.
- claude-look: The reference has no picture of a fire-thrower, so the look, walk and swing cannot be compared with the real game (the spec admits this).

## 153-cannibal-fire-eater-breath (2026-12-12)
- SPEC REPAIRED by the loop (after attempt 1, criteria the reviewers found impossible as written). Why: AC7: claude-code (waived): The screen-height clause (flames 80 to 110 screen px above their ground point) contradicts the spec's own fixed number. AC1 and Scope 2/3 say 'mouth height 95' world px, and the notes log camera zoom 1.200 (notes frame 633: 'the flames fly 95 world px up, x the camera's zoom 1.200 = 114.0 screen px'): 95 x 1.2 = 114 > 110, and 80-110 / 1.2 = 66.7-91.7 world px excludes 95. No build can satisfy both. The build uses 95 world px as the reference F12 and AC1 set (MOUTH_HEIGHT = 95); logged value 114 px. The other parts hold: screenshot fireeater_breath.png shows the Fire-eater on the breath sheet facing the Marauder with orange-yellow flames, bright core, sparks and dark smoke between them; all four flame screen x within +-40 of the two feet x (notes: true); fireeater_breath_hit.png shows the blaze on the Marauder with the number 3 over him; both plates read 'Cannibal Fire-eater'. || claude-data (waived): Two lines of the spec contradict: Scope 3 / AC1 'drawn 95 px above its ground point' / 'mouth height 95' and AC7 'flames ... 80 to 110 px above its ground point's screen y'. The notes log the zone camera zoom 1.200, so 95 world px = 114.0 screen px, above 110; both limits hold only for zoom <= 1.157 (110/95). On that point the build does what the reference says (F12: 95 px mouth height, logged 95 world px, 114.0 screen px). Other AC7 parts met: notes line frame 633 (sheet breath, facing LEFT, mouse on him true, plate 'Cannibal Fire-eater', all flame x between feet x 1111 and Marauder x 960 +-40 true, 4 flames); hit picture on update of first hit with plate. Pictures were not opened by me (claude-look's seat); this waiver rests on the notes and the arithmetic. || claude-look (not_met): fireeater_breath.png (area x700-920, y280-390) shows the Fire-eater on the breath sheet facing the Marauder and orange flames with dark smoke between them, mouse on him, plate 'Cannibal Fire-eater'; fireeater_breath_hit.png (area x790-890, y300-370) shows a bright white-yellow fireball with sparks on the Marauder and the '3' over him. But the notes line (frame 633) logs the flames at 114 px above their ground point and 'all 80 to 110 screen px false'. AC1 and Scope 3 fix 95 world px; the camera zoom is 1.200, so 95 x 1.2 = 114 screen px. Both limits cannot hold at once (ground-to-screen ratio 1.2 means 80-110 screen = 67-92 world px, not 95). The build follows AC1, so the spec contradicts itself.
  Changed lines:
      +   white-yellow cores and sparks between his head and the Marauder (compare with V1); `notes.txt` logs the camera's
      +   zoom and the screen points of the flames in the air in that update, each between his feet's and the Marauder's x
      +   (±40 px) and 95 world px × the logged zoom (±15) screen px above its ground point's screen y (at The Twilight
      +   Strand's zoom 1.200: **99 to 129** px). `fireeater_breath_hit.png`, on the update of the first hit, shows the flames
      + 
      + ## Spec changes
      + - 2026-12-12: AC7: flames "80 to 110 px above its ground point's screen y" -> "95 world px × the logged camera zoom (±15) screen px above it (99 to 129 at zoom 1.200)", with the zoom now logged. Why: AC1, Scope 2/3 and reference F12 fix the mouth height at 95 world px and the zone's camera zoom is 1.200, so the flames sit 95 × 1.2 = 114 screen px up, outside 80-110; the band now follows the 95 px height, keeping the old ±15 px room.
      -   white-yellow cores and sparks between his head and the Marauder (compare with V1); `notes.txt` logs the screen
      -   points of the flames in the air in that update, each between his feet's and the Marauder's x (±40 px) and 80 to 110
      -   px above its ground point's screen y. `fireeater_breath_hit.png`, on the update of the first hit, shows the flames

## 153-cannibal-fire-eater-breath (2026-12-12)
- claude-data: AC7's flame-height limit was repaired between attempts to 95 world px x zoom +-15. It now agrees with Scope 2/3 and AC1 and needs no further change.
- claude-look: The AC7 contradiction (80-110 screen px against 95 world px at zoom 1.2) was repaired by the 2026-12-12 spec change. No open issue remains.

## 154-tidal-island-map (2026-12-12)
- WAIVED AC7 (claude-code): Spec asks for 300 updates of walking from P 'round the island's west side'. notes.txt walk line: the goal by the west side (overlay 1090, 560) is 3270 px from P (2032,1872) -> (2640,5085); 300 updates of walking covered 2049 px in a straight line (P to (2611,3838), 1248 px left). Even a straight line to the goal is 3270 px > 2049 px, so no build walking at the game's speed can do the route as written from P in 300 updates, let alone round the side. On the measured part the build is right: 300 frames, average 6.52 ms (< 16.7), slowest 27.71 ms (< 60), packs 22 and monsters 81 present; 236 decoration pieces (>= 40), 0 within 150 px of marks (nearest 211 px), 0 on non-walkable tiles. The label now says exactly what was walked (walk toward the island's west side, end point, distance left, reached = false).
- claude-code: AC7 asks for 300 updates of walking from P round the island's west side; the west side is about 3270 px from P and 300 updates cover about 2050 px, so the route cannot be walked as written. Shorten the route or start nearer the island.
- claude-code: AC4 asks for the exit's own drawing (spec 075's default look) whole on screen, but the default exit draws nothing except its hover label; the spec should say so.
- claude-data: AC7 asks for a walk 'down into the body and round the island's west side' in 300 updates; 300 updates cover about 2050 px while the goal is 3270 px from P, so the walk only reaches the island's north-west end. The criterion's measurable part is the frame times, so it was judged on those.
- claude-data: overlay_to_map.py cannot read overlay_1.png as it is (open sand passes its grey cliff test), so the implementer prepared a warmed copy with the new OverlayWarmCopy tool. The spec's recipe should say so.
- WAIVED AC7 (claude-look): The spec asks for 300 updates of walking from P and round the island's west side, but the west side is out of reach in 300 updates from P: notes.txt tidal_travel AC7 walk line: the goal (overlay 1090, 560) at (2640,5085) is 3270 px from P (2032,1872), while 300 updates walked 2049 px (about 6.8 px per update), leaving 1248 px; no build with P as start and 300 updates can cover 3270 px. On that point the build does what is possible: it walks from P down the neck toward that goal with the packs present (81 monsters, 22 packs) and logs the numbers; average 6.52 ms (< 16.7), slowest 27.71 ms (< 60). The other parts of AC7 are met: 236 decoration pieces (>= 40), 0 within 150 px of the exit or arrival (nearest 211 px), 0 on non-walkable tiles.
- claude-look: AC4 asks for 'the exit's own drawing (spec 075's default look) whole on screen', but the default look in this build is no object at all, only the hover label; the wording should ask for the label and the exit's position.
- claude-look: AC7 asks for 300 updates of walking from P 'round the island's west side', but that side is 3270 px from P and 300 updates cover about 2050 px; the route cannot be walked in the sample as written.
