package scenarios;

import Exile.world.AreaDefinition;
import Exile.ui.QuestJournalPanel;
import Exile.world.QuestLog;
import Exile.ui.UiPanel;
import Exile.ui.UiText;
import Exile.world.WaypointState;
import Exile.ui.WorldPanel;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 042-world-panel:
// World panel with the Act 1 map, area pins and waypoint travel.
public final class Spec042WorldPanel {
    private Spec042WorldPanel() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("world_panel_view", WorldPanelView::new);
        registry.register("world_panel_pins", WorldPanelPins::new);
        registry.register("world_panel_travel", WorldPanelTravel::new);
    }

    // Spec 042: the world panel (U), its pins and the waypoint travel. A new game on the
    // Strand (its other monsters gone, Hillock not noticing), as the town scenarios start.
    abstract static class WorldPanelScript extends TownNpcScript {
        protected static final String COAST = "1_1_2";
        protected static final String SUBMERGED_PASSAGE = "1_1_4_1";

        protected WorldPanel panel() {
            return zone.getWorldPanel();
        }

        protected WaypointState waypoints() {
            return game.getWaypoints();
        }

        protected java.awt.Point pinCentre(String areaId) {
            for (WorldPanel.PinView pin : panel().getPins()) {
                if (pin.areaId().equals(areaId)) {
                    return new java.awt.Point(pin.x(), pin.y());
                }
            }
            throw new IllegalStateException("No pin for " + areaId);
        }

        protected void key(int keyCode) {
            then(1, () -> pressKey(game, keyCode, true));
            then(3, () -> pressKey(game, keyCode, false));
        }

        // A left click on a pin of the open panel (the mouse stays there).
        protected void clickPin(String areaId) {
            then(1, () -> {
                java.awt.Point at = pinCentre(areaId);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(1, () -> {
                travelsAtClick = game.getWaypointTravels();
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
        }

        // Waypoint travels counted when the last click began (the counter is the game's total).
        protected int travelsAtClick;

        protected String walkTarget() {
            java.awt.geom.Point2D target = zone.getWalkTarget();
            return target == null ? "none" : "(" + Math.round(target.getX()) + ", " + Math.round(target.getY()) + ")";
        }

        protected String sets() {
            return "activated " + waypoints().getActivated() + ", entered " + waypoints().getEntered();
        }

        // Every pin with its state and place, and the count of each state.
        protected void notePins(String label) {
            java.util.Map<WorldPanel.PinState, Integer> counts = new java.util.EnumMap<>(WorldPanel.PinState.class);
            for (WorldPanel.PinView pin : panel().getPins()) {
                counts.merge(pin.state(), 1, Integer::sum);
                note(String.format(java.util.Locale.ROOT, "%s pin %-9s %-24s %-19s centre (%d, %d)", label, pin.areaId(),
                        "\"" + pin.name() + "\"", pin.state(), pin.x(), pin.y()));
            }
            note(label + " " + panel().getPins().size() + " pins: " + counts + " (activated pins counted with the "
                    + "town: " + (counts.getOrDefault(WorldPanel.PinState.TOWN, 0)
                    + counts.getOrDefault(WorldPanel.PinState.ACTIVATED_WAYPOINT, 0)) + ")");
        }

        // Where the hover label was drawn and the pins it covers (only the hovered one should be).
        protected void noteLabel(String label) {
            java.awt.Rectangle box = panel().getLastLabelBox();
            if (box == null) {
                note(label + " no hover label drawn");
                return;
            }
            note(label + " hover label at (" + box.x + ", " + box.y + ") " + box.width + " x " + box.height
                    + ", pin icons under it: " + panel().pinsUnder(box) + " (the hovered pin's own icon may touch it)");
        }

        protected void noteClick(String what) {
            note("AC3 " + what + ": travels = " + (game.getWaypointTravels() - travelsAtClick) + " (game total "
                    + game.getWaypointTravels() + "), message "
                    + (panel().getMessage() == null ? "none" : "\"" + panel().getMessage() + "\"") + ", panel open = "
                    + panel().isOpen() + ", travel mode = " + panel().isTravelMode() + ", walk target " + walkTarget()
                    + ", last hit " + (panel().getLastHit() == null ? "none" : panel().getLastHit().describe()));
        }
    }

    // AC1, AC6, AC7: the panel opened with U in the town, its pins and quest list; the same
    // quests and texts as the old journal; U closes it.
    static class WorldPanelView extends WorldPanelScript {
        private final java.util.List<Double> openFrames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "world_panel_view";
        }

        @Override
        protected void script() {
            // Hillock killed first, so the quest list has Enemy at the Gate in the town.
            then(5, this::killHillock);
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                note("in " + zone.getArea().getName() + ": " + sets() + "; panel open = " + panel().isOpen()
                        + "; kit pictures made so far " + UiPanel.getPicturesMade());
                game.getMouse().placeAt(1500, 900);
            });
            then(1, () -> {
                openFrames.clear();
                gathering = openFrames;
            });
            key(KeyEvent.VK_U);
            then(10, () -> note("AC3 U pressed: open = " + panel().isOpen() + ", travel mode = " + panel().isTravelMode()));
            then(1, () -> {
                gathering = null;
                FrameCapture.request("world_panel_view");
                WorldPanel world = panel();
                note(String.format(java.util.Locale.ROOT, "AC1 panel \"%s\" at (%d, %d) size %d x %d (docked to the left "
                                + "edge = %b); map picture at %s (WorldPanelMapAct1 903 x 571 at %.0f %%)", world.getTitle(),
                        world.getLeft(), world.getTop(), world.getWidth(), world.getHeight(), world.getLeft() == 0,
                        rect(world.mapBounds()), WorldPanel.PICTURE_SCALE * 100));
                notePins("AC1");
                checkPins(world);
                note("AC7 " + frameTimeSummary("frames from the U press to 10 updates after (the opening one included)",
                        openFrames) + "; over 50 ms: " + slowFrames(openFrames, 50));
                noteQuests(world);
            });
            key(KeyEvent.VK_U);
            then(1, () -> note("AC3 U pressed again: open = " + panel().isOpen()));
            // The character panel shares the left edge: opening one closes the other.
            key(KeyEvent.VK_C);
            then(1, () -> note("C pressed: character panel open = " + zone.getCharacterPanel().isOpen()));
            key(KeyEvent.VK_U);
            then(1, () -> note("U pressed with the character panel open: world panel open = " + panel().isOpen()
                    + ", character panel open = " + zone.getCharacterPanel().isOpen()));
            key(KeyEvent.VK_C);
            then(1, () -> note("C pressed with the world panel open: character panel open = "
                    + zone.getCharacterPanel().isOpen() + ", world panel open = " + panel().isOpen()));
            key(KeyEvent.VK_C);
        }

        // Every pin inside the map picture, and the closest two pins' distance.
        private void checkPins(WorldPanel world) {
            java.awt.Rectangle map = world.mapBounds();
            java.util.List<WorldPanel.PinView> pins = world.getPins();
            int pinSize = (int) Math.round(48 * WorldPanel.PICTURE_SCALE);
            boolean inside = true;
            double closest = Double.MAX_VALUE;
            String pair = "";
            for (int i = 0; i < pins.size(); i++) {
                WorldPanel.PinView a = pins.get(i);
                inside &= map.contains(a.x() - pinSize / 2, a.y() - pinSize / 2)
                        && map.contains(a.x() + pinSize / 2, a.y() + pinSize / 2);
                for (int j = i + 1; j < pins.size(); j++) {
                    WorldPanel.PinView b = pins.get(j);
                    double distance = Math.hypot(a.x() - b.x(), a.y() - b.y());
                    if (distance < closest) {
                        closest = distance;
                        pair = a.areaId() + " / " + b.areaId();
                    }
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC1 every pin's icon (%d px) inside the map picture = %b; closest two"
                            + " pins %s, %.1f px apart (at least 60 %% of a pin = %.1f px: %b; more than a whole pin, no "
                            + "overlap at all: %b)", pinSize, inside, pair, closest, pinSize * 0.6, closest >= pinSize * 0.6,
                    closest > pinSize));
            java.util.List<String> links = world.describeLinks();
            int shortest = Integer.MAX_VALUE;
            for (String link : links) {
                note("AC1 link " + link);
                shortest = Math.min(shortest, Integer.parseInt(link.replaceAll(".*, (\\d+) dashes", "$1")));
            }
            note("AC1 links drawn between Act 1 areas: " + links.size() + " (the links to 1_2_9 and 1_2_1 of Act 2 are "
                    + "left out); fewest dashes on one link = " + shortest + " (every link visible = " + (shortest >= 1)
                    + ")");
        }

        // The quest list of the world panel next to the old journal's for the same flags.
        private void noteQuests(WorldPanel world) {
            QuestJournalPanel journal = new QuestJournalPanel(game.getQuestFlags());
            journal.toggle();
            note("AC1 quest list on the strip: lines " + world.getListLines() + ", text size " + UiText.TEXT_SIZE
                    + " px, label size " + UiText.TEXT_SIZE + " px");
            note("AC6 world panel: quests " + ids(world.getListed()) + ", selected "
                    + (world.getSelected() == null ? "none" : "\"" + world.getSelected().getName() + "\"") + ", text \""
                    + (world.selectedState() == null ? "" : world.selectedState().text()) + "\"");
            note("AC6 old journal: quests " + ids(journal.getListed()) + ", selected "
                    + (journal.getSelected() == null ? "none" : "\"" + journal.getSelected().getName() + "\"") + ", text \""
                    + (journal.selectedState() == null ? "" : journal.selectedState().text()) + "\"");
            boolean same = world.getListLines().equals(journal.getListLines())
                    && java.util.Objects.equals(world.selectedState(), journal.selectedState());
            note("AC6 same quests, names and state text = " + same);
        }

        private static String ids(java.util.List<QuestLog.Quest> quests) {
            StringBuilder text = new StringBuilder();
            for (QuestLog.Quest quest : quests) {
                text.append(text.length() == 0 ? "" : ", ").append(quest.getId()).append(" \"").append(quest.getName())
                        .append('"');
            }
            return "[" + text + "]";
        }

        private static String rect(java.awt.Rectangle box) {
            return "(" + box.x + ", " + box.y + ") " + box.width + " x " + box.height;
        }
    }

    // AC2, AC3: the pins with the town, the Coast activated by the test hook and the Strand
    // entered; the Coast pin under the mouse; the three refused clicks; Escape.
    static class WorldPanelPins extends WorldPanelScript {
        @Override
        protected String name() {
            return "world_panel_pins";
        }

        @Override
        protected void script() {
            then(5, this::killHillock);
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                waypoints().activate(COAST);
                note("in the town, The Coast activated by the test hook: " + sets());
            });
            then(1, () -> game.travelTo(STRAND));
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 30, () ->
                    note("entered The Twilight Strand again: " + sets()));
            key(KeyEvent.VK_U);
            then(5, () -> {
                java.awt.Point coast = pinCentre(COAST);
                game.getMouse().placeAt(coast.x, coast.y);
            });
            then(1, () -> {
                FrameCapture.request("world_panel_pins");
                WorldPanel world = panel();
                notePins("AC2");
                int mx = game.getMouse().getX();
                int my = game.getMouse().getY();
                WorldPanel.PinView under = world.pinViewAt(mx, my);
                AreaDefinition area = game.getAct1().get(under.areaId());
                note("AC2 mouse at (" + mx + ", " + my + ") on the pin of " + under.areaId() + " (" + under.state()
                        + ", drawn highlighted); label \"" + String.join(" / ", WorldPanel.labelOf(area)) + "\"");
                noteLabel("AC2");
                note("AC2 player figure over the current area's pin: " + game.getCurrentAreaId() + " ("
                        + world.stateOf(game.getAct1().get(game.getCurrentAreaId())) + ")");
                note("AC3 view mode (opened with U): travel mode = " + world.isTravelMode() + ", walk target " + walkTarget());
            });
            clickPin(COAST);
            then(5, () -> noteClick("view mode, click on The Coast's pin (activated)"));
            then(1, () -> panel().openForTravel());
            clickPin(SUBMERGED_PASSAGE);
            then(5, () -> noteClick("openForTravel, click on The Submerged Passage's pin (a waypoint, not activated)"));
            clickPin(STRAND);
            then(5, () -> noteClick("openForTravel, click on the current area's pin (The Twilight Strand)"));
            key(KeyEvent.VK_ESCAPE);
            then(1, () -> note("AC3 Escape pressed: open = " + panel().isOpen() + " (the game goes on)"));
            // The current-area rule on an activated waypoint: the town's pin clicked in the town.
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> panel().openForTravel());
            clickPin(TOWN);
            then(5, () -> noteClick("in the town, openForTravel, click on the town's own pin (activated, current)"));
            key(KeyEvent.VK_ESCAPE);
            then(1, () -> note("AC3 Escape pressed: open = " + panel().isOpen()));
        }
    }

    // AC4, AC5, AC7: from the Strand with the town activated, a click on the town's pin travels
    // through the loading screen; in the town the Submerged Passage's pin (activated, no map; The
    // Coast has its map since spec 148) is refused with its line; the sets after the zone change;
    // frame times with the panel open.
    static class WorldPanelTravel extends WorldPanelScript {
        private final java.util.List<Double> openFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> openPanelFrames = new java.util.ArrayList<>();
        private java.util.Set<String> activatedBefore;
        private java.util.Set<String> activatedObject;
        private java.util.Set<String> enteredObject;
        private WorldPanel strandPanel;

        @Override
        protected String name() {
            return "world_panel_travel";
        }

        @Override
        protected void script() {
            then(1, () -> {
                waypoints().activate(TOWN);
                waypoints().activate(SUBMERGED_PASSAGE);
                activatedBefore = new java.util.LinkedHashSet<>(waypoints().getActivated());
                activatedObject = waypoints().getActivated();
                enteredObject = waypoints().getEntered();
                note("AC4 start in " + game.getCurrentAreaId() + ", the town and The Submerged Passage activated by the test hook: "
                        + sets());
                game.getMouse().placeAt(1500, 900);
                openFrames.clear();
                gathering = openFrames;
                strandPanel = panel();
                strandPanel.openForTravel();
            });
            then(10, () -> {
            });
            then(1, () -> {
                gathering = null;
                note("AC4 openForTravel(): open = " + strandPanel.isOpen() + ", travel mode = " + strandPanel.isTravelMode());
                note("AC7 " + frameTimeSummary("frames from openForTravel() to 10 updates after (the first open of the "
                        + "game; the map and icons were read once, under the zone's loading screen)", openFrames) + "; over 50 ms: " + slowFrames(openFrames, 50));
            });
            clickPin(TOWN);
            thenWhen(() -> zone == null, 1, () -> {
                FrameCapture.request("world_panel_travel_loading");
                note("AC4 the click on the town's pin: travelled to " + game.getLastWaypointTravel() + ", travels = "
                        + game.getWaypointTravels() + ", the Strand's panel open = " + strandPanel.isOpen()
                        + "; loading screen picture " + game.getLastLoadingScreen().getPictureName());
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 30, () -> {
                note("AC4 after the load: area " + game.getCurrentAreaId() + " (" + zone.getArea().getName()
                        + "), the loading screen showed " + game.getLastLoadingScreen().getUpdates() + " updates with "
                        + game.getLastLoadingScreen().getPictureName());
                note("AC5 " + sets() + "; entered has 1_1_1 = " + waypoints().hasEntered(STRAND) + ", 1_1_town = "
                        + waypoints().hasEntered(TOWN) + "; activated unchanged by the travel = "
                        + activatedBefore.equals(waypoints().getActivated()));
                note("AC5 state kept = " + (activatedObject == waypoints().getActivated()
                        && enteredObject == waypoints().getEntered()) + " (the same two set objects after the zone change)");
                panel().openForTravel();
            });
            clickPin(SUBMERGED_PASSAGE);
            then(10, () -> {
                FrameCapture.request("world_panel_travel");
                noteClick("in the town, openForTravel, click on The Submerged Passage's pin (activated, no map yet)");
                noteLabel("AC4");
                note("AC4 area still " + game.getCurrentAreaId() + "; line shown \"" + panel().getMessage()
                        + "\" right of the panel (x " + (panel().getLeft() + panel().getWidth()) + "+)");
                openPanelFrames.clear();
                gathering = openPanelFrames;
            });
            then(300, () -> {
            });
            then(1, () -> {
                gathering = null;
                note("AC7 " + frameLimits("300 updates with the panel open", openPanelFrames.subList(0,
                        Math.min(300, openPanelFrames.size()))) + " (panel open = " + panel().isOpen() + ")");
                note("AC4 the line after 2 s: " + (panel().getMessage() == null ? "gone" : panel().getMessage()));
            });
            key(KeyEvent.VK_ESCAPE);
            then(1, () -> note("Escape pressed: open = " + panel().isOpen()));
        }
    }
}
