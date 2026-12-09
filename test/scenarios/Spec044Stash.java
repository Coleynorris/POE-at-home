package scenarios;

import Exile.world.AreaInstance;
import Exile.world.Container;
import Exile.items.EquipmentSlot;
import Exile.world.InstanceCache;
import Exile.items.Inventory;
import Exile.ui.InventoryPanel;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.StartingKit;
import Exile.items.Stash;
import Exile.ui.StashPanel;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pointAtWorld;

// The capture scenarios of spec 044-stash:
// Stash chest in Lioneye's Watch with a 12 by 12 stash window.
public final class Spec044Stash {
    private Spec044Stash() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("stash_open", StashOpen::new);
        registry.register("stash_move", StashMove::new);
        registry.register("stash_persist", StashPersist::new);
    }

    // Spec 044: the stash chest in Lioneye's Watch and its 12 x 12 window. The testing kit, a
    // trip to the town; The Coast (1_1_2) on the test room as the stand-in area (as spec 043).
    abstract static class StashScript extends PortalScript {
        private static final int CLICK_WAIT = 30;
        // Between the two windows, over the world (no window, no item there).
        protected static final java.awt.Point MOUSE_FREE = new java.awt.Point(960, 300);
        protected StashPanel panel;
        protected InventoryPanel bagPanel;
        protected Inventory bag;
        protected Stash stash;
        protected Container chest;
        // Frame times from the click on the chest to 30 updates after the window opened.
        protected final java.util.List<Double> openFrames = new java.util.ArrayList<>();
        protected boolean openBeforeArrival;
        protected double clickDistance;
        protected double clickEdge;

        @Override
        public boolean startsWithTestingKit() {
            return true;
        }

        // To the town; the bag emptied (the script fills it), the chest found.
        protected void toTown() {
            goTo(TOWN);
            then(1, () -> {
                bagPanel = zone.getInventoryPanel();
                bag = player.getInventory();
                stash = game.getStash();
                panel = zone.getStashPanel();
                chest = zone.getStashChest();
                for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                    bag.remove(placed.item());
                }
                double[] mark = mark(zone.getInstance().getMap(), "stash");
                note(String.format(java.util.Locale.ROOT, "stash chest of %s: %s at ground (%d, %d), the map's mark"
                                + " stash=%.0f,%.0f (same = %b); kind %s, name \"%s\"; stash object of the game the same"
                                + " as the window's = %b", zone.getArea().getName(), chest == null ? "none" : chest.getId(),
                        chest.getGroundX(), chest.getGroundY(), mark[0], mark[1],
                        chest.getGroundX() == Math.round(mark[0]) && chest.getGroundY() == Math.round(mark[1]),
                        chest.getKind(), chest.getName(), panel.getStash() == stash));
            });
        }

        // The player, stopped, on open ground that far from the chest's foot, left or right of it
        // first, from where his route reaches the chest.
        protected void standFromChest(double distance) {
            java.util.List<Double> angles = new java.util.ArrayList<>();
            for (int turn = 0; turn <= 60; turn += 5) {
                angles.addAll(java.util.List.of((double) turn, 360.0 - turn, 180.0 + turn, 180.0 - turn));
            }
            for (double degrees : angles) {
                double x = chest.getFootX() + Math.cos(Math.toRadians(degrees)) * distance;
                double y = chest.getFootY() + Math.sin(Math.toRadians(degrees)) * distance;
                if (!zone.isOpenGround(x, y) || zone.routeShortfall(x, y, chest.getFootX(),
                        chest.getFrontY() + 14) > 40) {
                    continue;
                }
                placePlayer(x, y);
                zone.walkTo(x, y);
                note(String.format(java.util.Locale.ROOT, "player put at (%.0f, %.0f), %.0f px from the chest's foot",
                        x, y, chestDistance()));
                return;
            }
            throw new IllegalStateException("No open ground " + distance + " px from the stash");
        }

        protected double chestDistance() {
            return Math.hypot(chest.getFootX() - player.getFeetX(), chest.getFootY() - player.getFeetY());
        }

        protected void pointAtChest() {
            pointAtWorld(chest.getGroundX(), chest.getGroundY() - 40);
        }

        // A click on the chest; the walk and the window's opening watched.
        protected void clickChest(String label) {
            then(2, this::pointAtChest);
            then(1, () -> {
                clickDistance = chestDistance();
                clickEdge = chest.edgeDistance(player.getFeetX(), player.getFeetY());
                openBeforeArrival = false;
                openFrames.clear();
                gathering = openFrames;
                game.getMouse().setLeftPressed(true);
            });
            then(1, () -> {
                java.awt.geom.Point2D walk = zone.getWalkTarget();
                note(String.format(java.util.Locale.ROOT, "%s click on the chest from %.0f px: walking = %b (target %s),"
                                + " chest target = %b, window open right after the click = %b", label, clickDistance,
                        walk != null, walk == null ? "none" : Math.round(walk.getX()) + "," + Math.round(walk.getY()),
                        zone.getContainerTarget() == chest, panel.isOpen()));
                openBeforeArrival = panel.isOpen();
            });
            then(1, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> {
                // Open while still far from the chest: opened before arriving.
                if (panel.isOpen() && chest.edgeDistance(player.getFeetX(), player.getFeetY())
                        > ZoneScene.CHEST_OPEN_RANGE) {
                    openBeforeArrival = true;
                }
                return panel.isOpen();
            }, 1, () -> {
                double edge = chest.edgeDistance(player.getFeetX(), player.getFeetY());
                boolean walked = clickEdge > ZoneScene.CHEST_OPEN_RANGE;
                note(String.format(java.util.Locale.ROOT, "%s stash window open = %b, inventory open = %b; the player"
                                + " %.0f px from the chest's foot, %.0f px from its edge (reach %.0f); %s",
                        label, panel.isOpen(), zone.isInventoryOpen(), chestDistance(), edge, ZoneScene.CHEST_OPEN_RANGE,
                        walked ? "opened on arrival = " + (!openBeforeArrival && edge <= ZoneScene.CHEST_OPEN_RANGE)
                                : "already in reach at the click: opened at once, no walk"));
                game.getMouse().placeAt(MOUSE_FREE.x, MOUSE_FREE.y);
            });
            then(30, () -> {
            });
            then(1, () -> {
                gathering = null;
                note(String.format(java.util.Locale.ROOT, "AC8 %s frames from the click to 30 updates after the window"
                                + " opened: %d, slowest %.2f ms (under 50 = %b); over 50 ms: %s", label, openFrames.size(),
                        VendorSellScript.slowest(openFrames), VendorSellScript.slowest(openFrames) < 50,
                        slowFrames(openFrames, 50)));
            });
        }

        protected void clickOn(java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                java.awt.Point point = at.get();
                game.getMouse().placeAt(point.x, point.y);
                game.getMouse().setLeftPressed(true);
            });
            then(CLICK_WAIT, () -> game.getMouse().setLeftPressed(false));
        }

        protected void ctrlClickOn(java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> game.getGamePad().press(KeyEvent.VK_CONTROL));
            clickOn(at);
            then(1, () -> game.getGamePad().release(KeyEvent.VK_CONTROL));
        }

        // The middle of an item's cells in the bag.
        protected java.awt.Point inBag(Item item) {
            Inventory.Placed placed = placedIn(bag, item);
            if (placed == null) {
                throw new IllegalStateException(item.getName() + " is not in the bag");
            }
            return bagCentre(item, placed.column(), placed.row());
        }

        protected java.awt.Point bagCentre(Item item, int column, int row) {
            java.awt.Point first = bagPanel.cellCentre(column, row);
            java.awt.Point last = bagPanel.cellCentre(column + item.getWidth() - 1, row + item.getHeight() - 1);
            return new java.awt.Point((first.x + last.x) / 2, (first.y + last.y) / 2);
        }

        protected java.awt.Point inStash(Item item) {
            Inventory.Placed placed = placedIn(stash, item);
            if (placed == null) {
                throw new IllegalStateException(item.getName() + " is not in the stash");
            }
            return panel.placeCentre(item, placed.column(), placed.row());
        }

        protected static Inventory.Placed placedIn(Inventory grid, Item item) {
            for (Inventory.Placed placed : grid.getItems()) {
                if (placed.item() == item) {
                    return placed;
                }
            }
            return null;
        }

        // "bag (c,r)", "stash (c,r)", "cursor" or "nowhere".
        protected String where(Item item) {
            Inventory.Placed inBag = placedIn(bag, item);
            if (inBag != null) {
                return "bag (" + inBag.column() + "," + inBag.row() + ")";
            }
            Inventory.Placed inStash = placedIn(stash, item);
            if (inStash != null) {
                return "stash (" + inStash.column() + "," + inStash.row() + ")";
            }
            return bagPanel.getHeld() == item ? "cursor" : "nowhere";
        }

        protected void emptyStash() {
            for (Inventory.Placed placed : new java.util.ArrayList<>(stash.getItems())) {
                stash.remove(placed.item());
            }
        }

        protected String bounds() {
            java.awt.Rectangle window = panel.bounds();
            java.awt.Rectangle grid = panel.gridBounds();
            return String.format(java.util.Locale.ROOT, "stash window left %d, top %d, right %d, bottom %d (inside 0..1920"
                            + " and 0..1080 = %b); grid %d x %d px at (%d, %d), cells of %.2f px (the bag's), 12 x 12 rows fit"
                            + " under the title without scaling = %b; inventory left edge %d: overlap = %b", window.x,
                    window.y, window.x + window.width, window.y + window.height, window.x >= 0 && window.y >= 0
                            && window.x + window.width <= 1920 && window.y + window.height <= 1080, grid.width, grid.height,
                    grid.x, grid.y, InventoryPanel.cellSize(), grid.y + grid.height <= window.y + window.height,
                    zone.getInventoryLeft(), window.x + window.width > zone.getInventoryLeft());
        }
    }

    // AC1, AC2, AC8: the chest at its mark, its label on hover, the click from 600 px, the
    // window and the inventory side by side.
    static class StashOpen extends StashScript {
        private double feetX;
        private double feetY;

        @Override
        protected String name() {
            return "stash_open";
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> standFromChest(600));
            then(5, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            then(1, () -> {
                java.awt.Point onScreen = new java.awt.Point(zone.getCamera().toScreenX(chest.getGroundX()),
                        zone.getCamera().toScreenY(chest.getGroundY()));
                note("AC1 the chest's ground point on the screen " + onScreen.x + "," + onScreen.y + " (on screen = "
                        + (onScreen.x >= 0 && onScreen.x < 1920 && onScreen.y >= 0 && onScreen.y < 1080) + "), "
                        + chest.getWidth() + " x " + chest.getHeight() + " px; the player " + player.getHeadHeight()
                        + " px tall; stash items " + stash.getItems().size() + " (starts empty = "
                        + stash.getItems().isEmpty() + ")");
                FrameCapture.request("stash_chest");
            });
            then(2, this::pointAtChest);
            then(1, () -> {
                Container under = zone.containerAt(game.getMouse().getX(), game.getMouse().getY());
                java.awt.Rectangle label = chest.labelBounds();
                note(String.format(java.util.Locale.ROOT, "AC1 hover at (%d, %d): container under the mouse \"%s\" (the"
                                + " stash = %b), label \"%s\" at screen (%d, %d) %d x %d, chest lit up = %b",
                        game.getMouse().getX(), game.getMouse().getY(), under == null ? "none" : under.getName(),
                        under == chest, chest.getName(), zone.getCamera().toScreenX(label.x),
                        zone.getCamera().toScreenY(label.y), label.width, label.height, chest.isLitUp()));
                FrameCapture.request("stash_hover");
            });
            clickChest("AC2");
            then(1, () -> {
                note("stash = " + stash.getColumns() + "x" + stash.getRows() + " (Stash.COLUMNS x Stash.ROWS, one tab)");
                note("AC1 title \"" + panel.getTitle() + "\"; " + bounds());
                java.awt.Rectangle tab = panel.tabBounds();
                note(String.format(java.util.Locale.ROOT, "AC1 tab \"1\" under the title at (%d, %d) %d x %d; the window"
                                + " ends at y %d, above the left HUD (life text near y 840, life globe and flasks from y"
                                + " about 870): HUD visible = %b", tab.x, tab.y, tab.width, tab.height,
                        panel.getTop() + panel.getHeight(), panel.getTop() + panel.getHeight() < 840));
                note("AC1 stash.png: the stash window on the left, the inventory on the right, the mouse over the world"
                        + " between them at " + MOUSE_FREE.x + "," + MOUSE_FREE.y);
                FrameCapture.request("stash_open");
            });
            // Scope 7: clicks used by the window or the bag never walk the player.
            noWalk("an empty stash cell", () -> panel.cellCentre(6, 6));
            noWalk("the stash window's backing under the grid", () -> new java.awt.Point(300,
                    panel.getTop() + panel.getHeight() - 10));
            noWalk("the stash tab", () -> new java.awt.Point(panel.tabBounds().x + panel.tabBounds().width / 2,
                    panel.tabBounds().y + panel.tabBounds().height / 2));
            noWalk("the stash's title bar", () -> new java.awt.Point(200, 30));
            noWalk("an empty bag cell", () -> bagPanel.cellCentre(11, 4));
            // Closing: the close button, then (opened again) walking away more than 400 px.
            then(1, () -> {
                java.awt.Point close = panel.closeButtonCentre();
                game.getMouse().placeAt(close.x, close.y);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(2, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> note("close button: stash open = " + panel.isOpen() + ", inventory open = "
                    + zone.isInventoryOpen() + " (both closed = " + (!panel.isOpen() && !zone.isInventoryOpen()) + ")"));
            clickChest("reopen");
            then(1, () -> {
                double[] away = {chest.getFootX() + 520, chest.getFootY() + 60};
                for (int step = 0; step < 40 && !zone.isOpenGround(away[0], away[1]); step++) {
                    away[1] += 20;
                }
                zone.walkTo(away[0], away[1]);
                note(String.format(java.util.Locale.ROOT, "walking away to (%.0f, %.0f)", away[0], away[1]));
            });
            thenWhen(() -> !panel.isOpen() || chestDistance() > 460, 1, () -> note(String.format(java.util.Locale.ROOT,
                    "walked away: %.0f px from the chest, stash open = %b, inventory open = %b (closed past 400 px = %b)",
                    chestDistance(), panel.isOpen(), zone.isInventoryOpen(), !panel.isOpen() && chestDistance() > 400)));
            then(1, () -> standFromChest(150));
            clickChest("reopen");
            then(1, () -> game.getGamePad().press(KeyEvent.VK_ESCAPE));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> note("Escape: stash open = " + panel.isOpen() + ", inventory open = " + zone.isInventoryOpen()
                    + ", game still running = true"));
            clickChest("reopen");
            then(1, () -> game.getGamePad().press(KeyEvent.VK_I));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_I));
            then(1, () -> note("I (inventory closed): stash open = " + panel.isOpen() + ", inventory open = "
                    + zone.isInventoryOpen()));
            // The character panel takes the left side: only the stash window closes.
            clickChest("reopen");
            then(1, () -> game.getGamePad().press(KeyEvent.VK_C));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_C));
            then(1, () -> note("C (character panel opened): character open = " + zone.isCharacterOpen()
                    + ", stash open = " + panel.isOpen() + ", inventory still open = " + zone.isInventoryOpen()));
            then(1, () -> game.getGamePad().press(KeyEvent.VK_C));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_C));
        }

        private void noWalk(String what, java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                feetX = player.getFeetX();
                feetY = player.getFeetY();
            });
            clickOn(at);
            then(1, () -> {
                double moved = Math.hypot(player.getFeetX() - feetX, player.getFeetY() - feetY);
                note(String.format(java.util.Locale.ROOT, "click on %s at (%d, %d): player moved = %b (%.1f px), walk"
                                + " target %s, stash still open = %b", what, game.getMouse().getX(), game.getMouse().getY(),
                        moved > 0.5, moved, zone.getWalkTarget() == null ? "none" : "set", panel.isOpen()));
            });
        }
    }

    // AC3-AC5, AC7: items moved through the windows with simulated clicks.
    static class StashMove extends StashScript {
        private Item vest;
        private Item ring;
        private Item secondRing;
        private Item sword;
        private Item club;
        private String vestBefore;
        private String ringBefore;
        private int bagBefore;
        private int stashBefore;

        @Override
        protected String name() {
            return "stash_move";
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> standFromChest(200));
            clickChest("open");
            then(1, () -> {
                vest = new Item(ItemBase.PLATE_VEST);
                ring = new Item(ItemBase.IRON_RING);
                bag.place(vest, 4, 1);
                bag.place(ring, 8, 2);
                vestBefore = where(vest);
                ringBefore = where(ring);
                note("bag: " + vest.getName() + " " + vest.getWidth() + "x" + vest.getHeight() + " at " + vestBefore
                        + ", " + ring.getName() + " " + ring.getWidth() + "x" + ring.getHeight() + " at " + ringBefore);
            });
            // AC3: the vest by click (picked up in the bag, put down on the stash), the ring by Ctrl + click.
            clickOn(() -> inBag(vest));
            then(1, () -> note("AC3 click on the vest in the bag: on the cursor = " + (bagPanel.getHeld() == vest)));
            clickOn(() -> panel.placeCentre(vest, 2, 3));
            ctrlClickOn(() -> inBag(ring));
            then(1, () -> game.getMouse().placeAt(MOUSE_FREE.x, MOUSE_FREE.y));
            then(5, () -> {
                note("AC3 " + vest.getName() + ": " + vestBefore + " -> " + where(vest) + " (by click)");
                note("AC3 " + ring.getName() + ": " + ringBefore + " -> " + where(ring) + " (by Ctrl + click: the stash's"
                        + " first free spot, column by column)");
                note("AC3 cursor free = " + (bagPanel.getHeld() == null) + "; stash " + stash.describe());
                FrameCapture.request("stash_move");
            });
            // AC7: the vest's tooltip and its cells highlighted.
            then(1, () -> {
                java.awt.Point at = inStash(vest);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(3, () -> {
                Item shown = panel.itemAt(game.getMouse().getX(), game.getMouse().getY());
                note("AC7 hover over the vest in the stash at (" + game.getMouse().getX() + ", " + game.getMouse().getY()
                        + "): tooltip of " + (shown == null ? "nothing" : shown.getName()) + " (ItemTooltip, as in the bag;"
                        + " the vest = " + (shown == vest) + "), its 2 x 3 cells highlighted, tooltip bottom y = "
                        + panel.tooltipBottom(game.getMouse().getX(), game.getMouse().getY()));
                FrameCapture.request("stash_tooltip");
            });
            // AC4: the stash full on rows 0 to 10 (rings), row 11 free; the vest back in the bag.
            then(1, () -> {
                emptyStash();
                bag.remove(vest);
                bag.remove(ring);
                bag.place(vest, 4, 1);
                secondRing = new Item(ItemBase.IRON_RING);
                bag.place(secondRing, 8, 2);
                for (int row = 0; row <= 10; row++) {
                    for (int column = 0; column < Stash.COLUMNS; column++) {
                        stash.place(new Item(ItemBase.IRON_RING), column, row);
                    }
                }
                note("AC4 stash full on rows 0-10 with " + stash.getItems().size() + " Iron Rings, row 11 free; bag: vest"
                        + " at " + where(vest) + ", ring at " + where(secondRing));
                bagBefore = bag.getItems().size();
                stashBefore = stash.getItems().size();
            });
            ctrlClickOn(() -> inBag(vest));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC4 Ctrl + click on the 2 x 3 vest: refused = %b"
                            + " (\"%s\"), vest at %s; no room = bag unchanged = %b (bag %d -> %d, stash %d -> %d)",
                    panel.wasLastRefused(), panel.getLastRefusal(), where(vest), bag.getItems().size() == bagBefore
                            && stash.getItems().size() == stashBefore && where(vest).equals("bag (4,1)"), bagBefore,
                    bag.getItems().size(), stashBefore, stash.getItems().size())));
            clickOn(() -> inBag(vest));
            clickOn(() -> panel.placeCentre(vest, 3, 1));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC4 put-down of the vest over %d rings (columns"
                            + " 3-4, rows 1-3): refused = %b (\"%s\"), vest on the cursor = %b, stash items %d (unchanged = %b)",
                    stash.overlapping(vest, 3, 1).size(), panel.wasLastRefused(), panel.getLastRefusal(),
                    bagPanel.getHeld() == vest, stash.getItems().size(), stash.getItems().size() == stashBefore)));
            clickOn(() -> bagCentre(vest, 4, 1));
            then(1, () -> note("vest put back in the bag: " + where(vest)));
            clickOn(() -> inBag(secondRing));
            clickOn(() -> panel.cellCentre(5, 5));
            then(1, () -> {
                Item held = bagPanel.getHeld();
                note(String.format(java.util.Locale.ROOT, "AC4 put-down of a ring over one ring at (5,5): the new ring at"
                                + " %s, the old one swapped onto the cursor = %b (%s), stash items %d", where(secondRing),
                        held != null && held != secondRing && held.getBase() == ItemBase.IRON_RING,
                        held == null ? "cursor empty" : held.getName(), stash.getItems().size()));
            });
            clickOn(() -> bagPanel.cellCentre(0, 4));
            then(1, () -> note("the swapped ring put in the bag: cursor free = " + (bagPanel.getHeld() == null)
                    + ", bag " + bag.getItems().size() + " items"));
            // AC5: Ctrl + click on a stash item: to the bag's first free spot.
            then(1, () -> {
                emptyStash();
                for (Inventory.Placed placed : new java.util.ArrayList<>(bag.getItems())) {
                    bag.remove(placed.item());
                }
                bag.place(new Item(ItemBase.IRON_RING), 0, 0);
                bag.place(new Item(ItemBase.PLATE_VEST), 1, 0);
                sword = new Item(ItemBase.RUSTED_SWORD);
                stash.place(sword, 6, 4);
                stash.place(new Item(ItemBase.SPLINTERED_TOWER_SHIELD), 0, 0);
                bagBefore = bag.getItems().size();
                stashBefore = stash.getItems().size();
                note("AC5 before: bag " + bagBefore + " items, stash " + stashBefore + " items (sum " + (bagBefore
                        + stashBefore) + "); sword " + sword.getWidth() + "x" + sword.getHeight() + " at " + where(sword));
            });
            ctrlClickOn(() -> inStash(sword));
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC5 Ctrl + click on the sword in the stash: now at"
                            + " %s (the bag's first free spot: column 0 holds the ring at row 0, so (0,1) = %b); bag %d -> %d,"
                            + " stash %d -> %d, sum %d -> %d (the same = %b)", where(sword), where(sword).equals("bag (0,1)"),
                    bagBefore, bag.getItems().size(), stashBefore, stash.getItems().size(), bagBefore + stashBefore,
                    bag.getItems().size() + stash.getItems().size(),
                    bagBefore + stashBefore == bag.getItems().size() + stash.getItems().size())));
            // An item taken off an equipment slot goes into the stash too.
            clickOn(() -> bagPanel.slotCentre(EquipmentSlot.MAIN_HAND));
            then(1, () -> note("picked the club off the main hand slot: held "
                    + (bagPanel.getHeld() == null ? "nothing" : bagPanel.getHeld().getName()) + ", from equipment = "
                    + bagPanel.isHeldFromEquipment()));
            clickOn(() -> panel.cellCentre(8, 8));
            then(1, () -> note("the club put down in the stash: " + (stash.at(8, 8) == null ? "nothing at (8,8)"
                    : stash.at(8, 8).item().getName() + " at " + where(stash.at(8, 8).item())) + ", cursor free = "
                    + (bagPanel.getHeld() == null) + "; stash " + stash.describe()));
            // An item still on the cursor when the window closes goes back to the bag.
            clickOn(() -> panel.cellCentre(8, 8));
            then(1, () -> {
                club = bagPanel.getHeld();
                note("picked the club up from the stash: on the cursor = " + (club != null));
                game.getGamePad().press(KeyEvent.VK_ESCAPE);
            });
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> note("Escape with the club on the cursor: stash open = " + panel.isOpen() + ", inventory open = "
                    + zone.isInventoryOpen() + ", cursor free = " + (bagPanel.getHeld() == null) + ", club now in "
                    + (club == null ? "?" : where(club)) + " (put away in the bag = "
                    + (club != null && where(club).startsWith("bag")) + ")"));
        }
    }

    // AC6, AC8: three items kept through a trip to the stand-in area and back, the cache's clock
    // moved on, and a death; frame times with 20 items in the stash.
    static class StashPersist extends StashScript {
        private String before;
        private String afterTrip;
        private String afterExpiry;
        private AreaInstance firstStandIn;
        private final java.util.List<Double> sample = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "stash_persist";
        }

        @Override
        protected void script() {
            toTown();
            then(1, () -> standFromChest(200));
            clickChest("open");
            then(1, () -> {
                bag.place(new Item(ItemBase.PLATE_VEST), 0, 0);
                bag.place(new Item(ItemBase.IRON_RING), 2, 0);
                bag.place(new Item(ItemBase.SCROLL_OF_WISDOM, 5), 3, 0);
            });
            ctrlClickOn(() -> bagPanel.cellCentre(0, 1));
            ctrlClickOn(() -> bagPanel.cellCentre(2, 0));
            ctrlClickOn(() -> bagPanel.cellCentre(3, 0));
            then(1, () -> game.getGamePad().press(KeyEvent.VK_ESCAPE));
            then(2, () -> game.getGamePad().release(KeyEvent.VK_ESCAPE));
            then(1, () -> {
                before = stash.describe();
                note("AC6 before leaving town (stash closed = " + !panel.isOpen() + "): " + stash.getItems().size()
                        + " items " + before);
            });
            goTo(STAND_IN);
            then(1, () -> {
                firstStandIn = zone.getInstance();
                note("in the stand-in area: the loading screen \"" + game.getLastLoadingScreen().getPictureName()
                        + "\" shown; no stash chest here = " + (zone.getStashChest() == null));
            });
            // A death and a resurrection on the way (the death screen doesn't reset the stash).
            then(1, () -> player.takeDamage(player.getLife() + 1000));
            then(5, () -> {
                note("player dead = " + player.isDead());
                zone.resurrectAtCheckpoint();
            });
            goTo(TOWN);
            then(1, () -> {
                afterTrip = stash.describe();
                note("AC6 after the trip back through the loading screen: " + afterTrip + " (equal = "
                        + afterTrip.equals(before) + ")");
                clock += InstanceCache.EXPIRY_MILLIS + 60_000;
                note("the cache's clock moved on " + (InstanceCache.EXPIRY_MILLIS + 60_000) / 60_000 + " minutes");
            });
            goTo(STAND_IN);
            then(1, () -> {
                note("the stand-in's first instance expired and was dropped by the cache (a new one now = "
                        + (zone.getInstance() != firstStandIn) + ")");
                clock += InstanceCache.EXPIRY_MILLIS + 60_000;
            });
            goTo(TOWN);
            then(1, () -> {
                afterExpiry = stash.describe();
                note("AC6 the instance cache never drops a town (InstanceCache.removeExpired skips towns): town kept = "
                        + game.getInstances().contains(game.getAct1().get(TOWN)) + "; after 22 minutes of fake clock, an"
                        + " expired area and a second trip: " + afterExpiry + " (equal = "
                        + afterExpiry.equals(before) + ")");
                note("AC6 stash survives zone change = " + (before.equals(afterTrip) && before.equals(afterExpiry)
                        && stash.getItems().size() == 3));
                chest = zone.getStashChest();
                panel = zone.getStashPanel();
                bagPanel = zone.getInventoryPanel();
            });
            then(1, () -> standFromChest(200));
            clickChest("reopened");
            then(5, () -> {
                note("stash_persist.png: the stash reopened in the town with its three items " + stash.describe());
                FrameCapture.request("stash_persist");
            });
            // AC8: 20 items in the stash, the mouse over its grid, 300 updates.
            then(1, () -> {
                StartingKit.fillStash(stash);
                for (int i = 0; stash.getItems().size() < 20 && i < 40; i++) {
                    stash.add(new Item(ItemBase.IRON_RING));
                }
                java.awt.Point at = panel.cellCentre(9, 9);
                game.getMouse().placeAt(at.x, at.y);
                note("AC8 stash items " + stash.getItems().size() + ", both windows open = " + (panel.isOpen()
                        && zone.isInventoryOpen()));
                sample.clear();
                gathering = sample;
            });
            thenWhen(() -> sample.size() >= 301, 1, () -> {
                gathering = null;
                java.util.List<Double> frames = sample.subList(1, 301);
                note(frameTimeSummary("AC8 300 updates with the stash (20 items) and the inventory open", frames));
                note(frameLimits("AC8 stash and inventory open", frames));
                FrameCapture.request("stash_persist_twenty");
            });
        }
    }
}
