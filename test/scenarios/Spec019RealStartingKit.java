package scenarios;

import Exile.world.AreaInstance;
import Exile.items.EquipmentSlot;
import Exile.items.GroundItem;
import Exile.world.InstanceCache;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Player;
import Exile.combat.Skill;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.clickAt;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.gemsAnywhere;
import static scenarios.ScenarioSupport.kitAttack;
import static scenarios.ScenarioSupport.kitBag;
import static scenarios.ScenarioSupport.kitEquipment;
import static scenarios.ScenarioSupport.kitSockets;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 019-real-starting-kit:
// A new character starts with 3 Scrolls of Wisdom, flasks in slots 1, 2 and 5, no weapon, and a Driftwood Club on the ground.
public final class Spec019RealStartingKit {
    private Spec019RealStartingKit() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("starting_kit_new_game", StartingKitNewGame::new);
        registry.register("starting_kit_pickup", StartingKitPickup::new);
        registry.register("starting_kit_testing", StartingKitTesting::new);
    }

    static int countClubs(Player player) {
        int clubs = 0;
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            clubs += placed.item().getBase() == ItemBase.DRIFTWOOD_CLUB ? 1 : 0;
        }
        return clubs;
    }

    // A new game with the real kit: the inventory open (AC1, AC2), then closed with the club
    // on the ground (AC3), then 300 updates timed (AC7).
    static class StartingKitNewGame implements CaptureScenario {
        private static final int TIMED_FROM = 61;
        private static final int TIMED_UPDATES = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            int inventory = java.awt.event.KeyEvent.VK_I;
            if (updatesInZone >= TIMED_FROM && updatesInZone < TIMED_FROM + TIMED_UPDATES) {
                frames.add(game.getLastFrameMillis());
            }
            switch (updatesInZone) {
                // The mouse away from the windows, the labels and the HUD.
                case 5 -> game.getMouse().placeAt(1100, 250);
                case 20 -> pressKey(game, inventory, true);
                case 22 -> pressKey(game, inventory, false);
                case 28 -> {
                    FrameCapture.request("starting_kit_new_game");
                    FrameCapture.note("starting_kit_new_game: inventory open = " + zone.isInventoryOpen());
                    FrameCapture.note("equipment: " + kitEquipment(player));
                    FrameCapture.note("bag = " + kitBag(player) + " (" + player.getInventory().getItems().size()
                            + " item); a Scroll of Wisdom stack holds up to " + ItemBase.SCROLL_OF_WISDOM.getMaxStack());
                    FrameCapture.note("gems anywhere = " + gemsAnywhere(player) + ", skills = " + player.getSkills().size()
                            + ", skill bar slot 1 = " + player.getSkillBar().skillIn(0, player.getSkills()));
                    for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                            EquipmentSlot.FLASK_5}) {
                        Item flask = player.getEquipment().get(slot);
                        FrameCapture.note(slot + " charges " + flask.getCharges() + " (full = "
                                + (flask.getCharges() == flask.getBase().getMaxCharges()) + ")");
                    }
                    FrameCapture.note("bare hands: " + kitAttack(player) + " (B03 / Characters row 0: 2-8, 833 ms)");
                }
                case 32 -> pressKey(game, inventory, true);
                case 34 -> pressKey(game, inventory, false);
                case 40 -> {
                    FrameCapture.request("starting_kit_ground");
                    java.util.List<GroundItem> items = zone.getInstance().getGroundItems();
                    FrameCapture.note("starting_kit_ground: inventory open = " + zone.isInventoryOpen()
                            + ", ground items = " + items.size());
                    for (GroundItem item : items) {
                        ZoneMap map = zone.getInstance().getMap();
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "ground: %s at %.0f,%.0f, distance = %.0f px from the player's feet (%.0f,%.0f),"
                                        + " %.0f px from the spawn point, open ground = %b",
                                item.item().getName(), item.x(), item.y(),
                                Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY()),
                                player.getFeetX(), player.getFeetY(),
                                Math.hypot(item.x() - map.getSpawnX(), item.y() - map.getSpawnY()),
                                zone.isOpenGround(item.x(), item.y())));
                    }
                }
                case TIMED_FROM + TIMED_UPDATES -> {
                    FrameCapture.note(frameTimeSummary("frame time over updates " + TIMED_FROM + "-"
                            + (TIMED_FROM + TIMED_UPDATES - 1), frames));
                    game.stop();
                }
                default -> { }
            }
        }
    }

    // The club on the ground: its sockets, a click on its label (the real click path) that
    // walks to it and picks it up, equipping it (AC4); then leaving and coming back through
    // the cache (AC5): picked up -> 0 items; a new game whose club stays -> 1 item; a zone
    // built again as a new game on the kept instance -> still 1.
    static class StartingKitPickup implements CaptureScenario {
        private static final long MINUTE = 60 * 1000;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private int phase;
        private int wait;
        private GroundItem club;
        private AreaInstance first;
        private double startX;
        private double startY;

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            Player player = game.getPlayer();
            switch (phase) {
                case 0 -> {
                    if (zone == null || updatesInZone < 20) {
                        return;
                    }
                    first = zone.getInstance();
                    club = first.getGroundItems().get(0);
                    FrameCapture.note("ground items = " + first.getGroundItems().size() + ": " + club.item().getName()
                            + ", " + kitSockets(club.item()));
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    // The label is drawn from 34 to 4 px above the item's spot.
                    int x = zone.getCamera().toScreenX(club.x());
                    int y = zone.getCamera().toScreenY(club.y()) - 19;
                    clickAt(game, new java.awt.Point(x, y));
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "click on the label at screen %d,%d; player at %.0f,%.0f, %.0f px from the club",
                            x, y, startX, startY, Math.hypot(club.x() - startX, club.y() - startY)));
                    phase = 1;
                }
                case 1 -> {
                    if (++wait == 3) {
                        game.getMouse().setLeftPressed(false);
                        game.getMouse().placeAt(1100, 250);
                    }
                    if (wait == 6) {
                        FrameCapture.request("starting_kit_pickup_walk");
                    }
                    if (!first.getGroundItems().isEmpty() && wait < 300) {
                        return;
                    }
                    boolean inBag = player.getInventory().getItems().stream().anyMatch(p -> p.item() == club.item());
                    boolean onCursor = zone.getInventoryPanel().getHeld() == club.item();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "after %d updates: ground items = %d, player walked %.0f px (now %.0f px from where the club"
                                    + " lay), club in the bag = %b, on the cursor = %b",
                            wait, first.getGroundItems().size(), Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY),
                            Math.hypot(player.getFeetX() - club.x(), player.getFeetY() - club.y()), inBag, onCursor));
                    FrameCapture.note("before equipping: " + kitAttack(player));
                    wait = 0;
                    phase = 2;
                }
                case 2 -> {
                    // Equipped through the inventory window, as a player does it: open it,
                    // click the club in the bag (it goes on the cursor), click the weapon slot.
                    InventoryPanel panel = zone.getInventoryPanel();
                    ++wait;
                    if (wait == 1 || wait == 3) {
                        pressKey(game, java.awt.event.KeyEvent.VK_I, wait == 1);
                    } else if (wait == 6) {
                        Inventory.Placed placed = player.getInventory().getItems().stream()
                                .filter(p -> p.item() == club.item()).findFirst().orElse(null);
                        if (placed == null) {
                            FrameCapture.note("the club is not in the bag: cannot equip it");
                            game.stop();
                            return;
                        }
                        clickAt(game, panel.cellCentre(placed.column(), placed.row()));
                    } else if (wait == 8 || wait == 12) {
                        game.getMouse().setLeftPressed(false);
                    } else if (wait == 10) {
                        FrameCapture.note("clicked the club in the bag: on the cursor = " + (panel.getHeld() == club.item()));
                        clickAt(game, panel.slotCentre(EquipmentSlot.MAIN_HAND));
                    } else if (wait == 14) {
                        game.getMouse().placeAt(1100, 250);
                        Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
                        FrameCapture.note("clicked the weapon slot: MAIN_HAND = " + (hand == null ? "empty" : hand.getName())
                                + " (the picked-up club = " + (hand == club.item()) + "), cursor empty = "
                                + (panel.getHeld() == null) + ", bag = " + kitBag(player));
                        FrameCapture.note("club equipped in MAIN_HAND: " + kitAttack(player)
                                + " (WeaponTypes row 173: 6-8, 690 ms)");
                    } else if (wait == 18) {
                        FrameCapture.request("starting_kit_pickup");
                    } else if (wait == 20) {
                        // Run 1: the club was picked up; out and back within 10 minutes.
                        game.leaveToBlankScreen();
                        now[0] += 2 * MINUTE;
                        phase = 3;
                    }
                }
                case 3 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        game.travelTo("1_1_1");
                        phase = 4;
                    }
                }
                case 4 -> {
                    // The shot is written after the next drawn frame: the zone is left 10
                    // updates later, so the picture shows the Strand and not the blank screen.
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    if (updatesInZone == 5) {
                        FrameCapture.note("run 1 (club picked up), back after 2 min: same instance = "
                                + (zone.getInstance() == first) + ", ground items = " + zone.getInstance().getGroundItems().size());
                        FrameCapture.request("starting_kit_return_picked_up");
                    }
                    if (updatesInZone < 15) {
                        return;
                    }
                    // Run 2 needs a new game whose club stays on the ground: the kept instance
                    // expires (clock +11 min) and the Strand is entered as a new game.
                    game.leaveToBlankScreen();
                    now[0] += 11 * MINUTE;
                    phase = 5;
                }
                case 5 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        game.travelToAsNewGame("1_1_1");
                        phase = 6;
                    }
                }
                case 6 -> {
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    FrameCapture.note("run 2, entered as a new game after the old instance expired: fresh instance = "
                            + (zone.getInstance() != first) + ", ground items = "
                            + zone.getInstance().getGroundItems().size() + " (this club is not picked up)");
                    first = zone.getInstance();
                    game.leaveToBlankScreen();
                    now[0] += 2 * MINUTE;
                    phase = 7;
                }
                case 7 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        game.travelTo("1_1_1");
                        phase = 8;
                    }
                }
                case 8 -> {
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    if (updatesInZone == 5) {
                        GroundItem lying = zone.getInstance().getGroundItems().isEmpty() ? null
                                : zone.getInstance().getGroundItems().get(0);
                        FrameCapture.note("run 2 (club left on the ground), back after 2 min: same instance = "
                                + (zone.getInstance() == first) + ", ground items = " + zone.getInstance().getGroundItems().size()
                                + (lying == null ? "" : String.format(java.util.Locale.ROOT,
                                " (%s %.0f px from the player's feet)", lying.item().getName(),
                                Math.hypot(lying.x() - player.getFeetX(), lying.y() - player.getFeetY()))));
                        FrameCapture.request("starting_kit_return");
                    }
                    if (updatesInZone < 15) {
                        return;
                    }
                    game.leaveToBlankScreen();
                    now[0] += MINUTE;
                    phase = 9;
                }
                case 9 -> {
                    if (zone == null && wait++ > 10) {
                        wait = 0;
                        // A second new ZoneScene asking for the starting items, on the kept instance.
                        game.travelToAsNewGame("1_1_1");
                        phase = 10;
                    }
                }
                case 10 -> {
                    if (zone == null || updatesInZone < 5) {
                        return;
                    }
                    FrameCapture.note("a second new ZoneScene built as a new game on the same instance = "
                            + (zone.getInstance() == first) + ": ground items = " + zone.getInstance().getGroundItems().size()
                            + ", clubs on the ground = " + zone.getInstance().getGroundItems().stream()
                            .filter(g -> g.item().getBase() == ItemBase.DRIFTWOOD_CLUB).count());
                    game.stop();
                }
                default -> { }
            }
        }
    }

    // The testing key (J) once: inventory shot and the gear (AC6); then once more: one club
    // equipped, the second in the bag.
    static class StartingKitTesting implements CaptureScenario {
        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            int testing = java.awt.event.KeyEvent.VK_J;
            int inventory = java.awt.event.KeyEvent.VK_I;
            switch (updatesInZone) {
                case 5 -> game.getMouse().placeAt(1100, 250);
                case 10 -> FrameCapture.note("before the key: " + kitEquipment(player) + "; bag = " + kitBag(player));
                case 20 -> pressKey(game, testing, true);
                case 22 -> pressKey(game, testing, false);
                case 24 -> pressKey(game, inventory, true);
                case 26 -> pressKey(game, inventory, false);
                case 32 -> {
                    FrameCapture.request("starting_kit_testing");
                    Item club = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
                    Item vest = null;
                    int bagGems = 0;
                    for (Inventory.Placed placed : player.getInventory().getItems()) {
                        if (placed.item().getBase() == ItemBase.PLATE_VEST) {
                            vest = placed.item();
                        }
                        bagGems += placed.item().getBase().getGem() != null ? 1 : 0;
                    }
                    FrameCapture.note("after the testing key once: " + kitEquipment(player));
                    FrameCapture.note("MAIN_HAND " + (club == null ? "empty" : club.getName() + ", " + kitSockets(club)));
                    FrameCapture.note("bag = " + kitBag(player) + "; Plate Vest sockets = "
                            + (vest == null ? "none" : vest.getSockets().size()) + ", gems in the bag = " + bagGems);
                    StringBuilder skills = new StringBuilder();
                    for (Skill skill : player.getSkills()) {
                        skills.append(skills.length() == 0 ? "" : ", ").append(skill.getGem().getName())
                                .append(" supported by ").append(skill.describeSupports());
                    }
                    FrameCapture.note("skills = [" + skills + "], " + kitAttack(player));
                }
                case 36 -> pressKey(game, testing, true);
                case 38 -> pressKey(game, testing, false);
                case 42 -> {
                    Item club = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
                    FrameCapture.note("after the testing key twice: equipped clubs = "
                            + (club != null && club.getBase() == ItemBase.DRIFTWOOD_CLUB ? 1 : 0)
                            + ", bag clubs = " + countClubs(player) + "; " + kitEquipment(player));
                    FrameCapture.note("bag = " + kitBag(player));
                    FrameCapture.request("starting_kit_testing_twice");
                }
                case 46 -> game.stop();
                default -> { }
            }
        }
    }
}
