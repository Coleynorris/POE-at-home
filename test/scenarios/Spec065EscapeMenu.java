package scenarios;

import Exile.actors.Creature;
import Exile.ui.EscapeMenu;
import Exile.actors.Monster;
import Exile.combat.SkillBar;
import Exile.ui.UiButton;
import Exile.ui.UiText;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec002Minimap.MinimapExplored;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.clickAt;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 065-escape-menu:
// Escape closes the open panel, or opens a menu with Resume, Options and Exit.
public final class Spec065EscapeMenu {
    private Spec065EscapeMenu() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("escape_menu_open", EscapeMenuOpen::new);
        registry.register("escape_menu_options", EscapeMenuOptions::new);
        registry.register("escape_menu_panels", EscapeMenuPanels::new);
        registry.register("escape_menu_frame_time", EscapeMenuFrameTime::new);
    }

    // G03 (spec 065): Escape closes the open panel or opens the menu. The scripts start on the
    // Strand (its monsters gone but Hillock, idle) and press Escape as the keyboard would.
    abstract static class EscapeMenuScript extends VendorSellScript {
        protected EscapeMenu menu() {
            return zone.getEscapeMenu();
        }

        // Steps: one Escape press and its release.
        protected void escape() {
            tap(java.awt.event.KeyEvent.VK_ESCAPE);
        }

        protected void tap(int key) {
            then(2, () -> pressKey(game, key, true));
            then(2, () -> pressKey(game, key, false));
        }

        // Steps: a click on a menu button (pressed on its middle, let go there), then the mouse away.
        protected void clickButton(String label) {
            clickOn(() -> centre(menu().button(label).bounds()));
            then(2, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
        }

        // Which panels are open now.
        protected String panels() {
            return "inventory " + zone.isInventoryOpen() + ", character " + zone.isCharacterOpen() + ", tree "
                    + zone.isTreeOpen() + ", talk " + zone.getTalkPanel().isOpen() + ", key bindings "
                    + zone.getKeyBindingPanel().isOpen() + ", world panel " + zone.getWorldPanel().isOpen()
                    + ", sell window " + zone.getVendorPanel().isOpen() + ", menu " + menu().isOpen();
        }

        // The names of the open panels, for the order test.
        protected java.util.List<String> openNames() {
            java.util.List<String> names = new java.util.ArrayList<>();
            if (menu().isOpen()) {
                names.add("menu");
            }
            if (zone.getVendorPanel().isOpen()) {
                names.add("sell window");
            }
            if (zone.getTalkPanel().isOpen()) {
                names.add("talk panel");
            }
            if (zone.getKeyBindingPanel().isOpen()) {
                names.add("key bindings");
            }
            if (zone.getWorldPanel().isOpen()) {
                names.add("world panel");
            }
            if (zone.isTreeOpen()) {
                names.add("passive tree");
            }
            if (zone.isCharacterOpen()) {
                names.add("character panel");
            }
            if (zone.isInventoryOpen()) {
                names.add("inventory");
            }
            return names;
        }

        // The panel, its centre, and each button's label, box and enabled flag (AC1).
        protected void noteButtons(String label) {
            java.awt.Rectangle panel = menu().bounds();
            note(String.format(java.util.Locale.ROOT, "%s: menu open = %b, title \"%s\", panel %s; centre (%.1f, %.1f):"
                            + " within 6 px of x 960 = %b, within 6 px of y 540 = %b; covers the whole screen = %b",
                    label, menu().isOpen(), menu().getTitle(), AreaBannerScript.box(panel), panel.getCenterX(),
                    panel.getCenterY(), Math.abs(panel.getCenterX() - 960) <= 6, Math.abs(panel.getCenterY() - 540) <= 6,
                    panel.width >= Engine.Config.GAME_WIDTH && panel.height >= Engine.Config.GAME_HEIGHT));
            java.util.List<UiButton> buttons = menu().getButtons();
            boolean overlap = false;
            boolean inside = true;
            boolean whole = true;
            java.util.List<String> labels = new java.util.ArrayList<>();
            java.util.List<Boolean> enabled = new java.util.ArrayList<>();
            for (int i = 0; i < buttons.size(); i++) {
                UiButton button = buttons.get(i);
                java.awt.Rectangle box = button.bounds();
                inside &= panel.contains(box);
                whole &= button.getLabel().equals(button.getShownLabel());
                for (int j = 0; j < i; j++) {
                    overlap |= box.intersects(buttons.get(j).bounds());
                }
                labels.add(button.getLabel());
                enabled.add(button.isEnabled());
                note(String.format(java.util.Locale.ROOT, "%s: button %d \"%s\" drawn \"%s\" (whole = %b), label %d px,"
                                + " box %s, enabled = %b, look %s", label, i + 1, button.getLabel(), button.getShownLabel(),
                        button.getLabel().equals(button.getShownLabel()), UiText.TEXT_SIZE, AreaBannerScript.box(box),
                        button.isEnabled(), button.getLook()));
            }
            // Exit to Character Selection is enabled since the title screen exists (spec 067).
            note(label + ": labels in order " + labels + "; enabled " + enabled + " (all four enabled = "
                    + enabled.equals(java.util.List.of(true, true, true, true)) + "); no two boxes overlap = " + !overlap
                    + ", all inside the panel = " + inside + ", no label cut = " + whole);
        }

        // An idle Drowned on open ground about that far from the player.
        protected Monster placeDrowned(double distance) {
            for (int degrees = 0; degrees < 360; degrees += 10) {
                double x = player.getFeetX() + Math.cos(Math.toRadians(degrees)) * distance;
                double y = player.getFeetY() + Math.sin(Math.toRadians(degrees)) * distance;
                if (zone.isOpenGround(x, y) && zone.routeShortfall(x, y, player.getFeetX(), player.getFeetY()) < 60) {
                    Monster monster = new Monster(x, y, 11);
                    monster.setNoticeRange(0);
                    zone.prepare(monster);
                    zone.getInstance().addMonsterNow(monster);
                    return monster;
                }
            }
            throw new IllegalStateException("No open ground " + distance + " px from the player");
        }

        protected double distanceTo(Monster monster) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // A screen point on open ground left of the menu, clear of the windows and the HUD.
        protected java.awt.Point groundBesideMenu() {
            for (int x = 600; x >= 200; x -= 20) {
                for (int y = 540; y >= 300; y -= 20) {
                    double worldX = zone.getCamera().getX() + x;
                    double worldY = zone.getCamera().getY() + y;
                    if (zone.isOpenGround(worldX, worldY) && !zone.isOverWindow(x, y)
                            && zone.monsterAt(x, y) == null && zone.npcAt(x, y) == null) {
                        return new java.awt.Point(x, y);
                    }
                }
            }
            return new java.awt.Point(400, 450);
        }

        // Steps: a blow taking all the life, then the wait for the body to lie still.
        protected void killPlayer() {
            then(1, () -> player.takeDamage(player.getLife() + 1));
            thenWhen(() -> player.isDead() && player.getStateUpdates() >= player.getStateDuration(Creature.State.DEATH),
                    5, () -> {
                    });
        }
    }

    // AC1, AC2, AC8: the menu over the running Strand, a Drowned walking at the player while it
    // stays open, Escape closing it, and Escape doing nothing while the player is dead.
    static class EscapeMenuOpen extends EscapeMenuScript {
        private Monster drowned;
        private int countBefore;
        private double distanceBefore;
        private double lifeBefore;

        @Override
        protected String name() {
            return "escape_menu_open";
        }

        @Override
        protected void script() {
            then(1, () -> {
                drowned = placeDrowned(300);
                note(String.format(java.util.Locale.ROOT, "in %s; an idle Drowned placed %.1f px from the player; open"
                        + " before Escape: %s", zone.getArea().getName(), distanceTo(drowned), panels()));
            });
            then(20, () -> {
            });
            escape();
            then(5, () -> {
            });
            then(1, () -> {
                FrameCapture.request("escape_menu");
                noteButtons("AC1 escape_menu");
                note("AC1 after one Escape: " + panels() + "; the world and the HUD are drawn first, the menu over them");
            });
            // AC2: the Drowned wakes and walks at the player for 120 updates, the menu open.
            then(1, () -> {
                drowned.setNoticeRange(2000);
                distanceBefore = distanceTo(drowned);
                lifeBefore = player.getLife();
            });
            then(120, () -> {
                countBefore = zone.getUpdateCount();
                note(String.format(java.util.Locale.ROOT, "AC2 before: zone update counter %d, Drowned %.1f px away,"
                        + " menu open = %b", countBefore, distanceTo(drowned), menu().isOpen()));
            });
            then(1, () -> {
                int rise = zone.getUpdateCount() - countBefore;
                double distance = distanceTo(drowned);
                note(String.format(java.util.Locale.ROOT, "AC2 120 updates later: zone update counter %d -> %d (rose by"
                                + " %d, 120 +- 2 = %b); menu open all along = %b; Drowned %.1f px -> %.1f px (shrank by %.1f,"
                                + " at least 40 = %b); player life %.1f -> %.1f; game stopped = %b", countBefore,
                        zone.getUpdateCount(), rise, Math.abs(rise - 120) <= 2, menu().isOpen(), distanceBefore, distance,
                        distanceBefore - distance, distanceBefore - distance >= 40, lifeBefore, player.getLife(),
                        game.isStopped()));
                zone.getInstance().removeMonsterNow(drowned);
            });
            escape();
            then(1, () -> note("Escape again: menu open = " + menu().isOpen() + "; " + panels()));
            // AC8: dead, Escape does nothing.
            killPlayer();
            then(1, () -> note("AC8 before Escape: player dead = " + player.isDead() + ", menu open = " + menu().isOpen()));
            escape();
            then(3, () -> {
            });
            then(1, () -> {
                note("AC8 one Escape while dead: menu open = " + menu().isOpen() + ", death panel shown = "
                        + player.isDead() + "; game stopped = " + game.isStopped());
                FrameCapture.request("escape_menu_dead");
            });
        }
    }

    // AC3, AC4: in Lioneye's Watch, each panel opened alone and closed by one Escape, the
    // vendor's sell window, then three panels closed in order, then the menu opened and closed.
    static class EscapeMenuPanels extends EscapeMenuScript {
        private boolean openBefore;
        private java.util.List<String> namesBefore;
        private final java.util.List<String> closedOrder = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "escape_menu_panels";
        }

        @Override
        protected void script() {
            toTarkleigh();
            then(5, () -> note("nothing open: " + panels()));
            closeTest("inventory", () -> tap(java.awt.event.KeyEvent.VK_I), () -> zone.isInventoryOpen());
            closeTest("character panel", () -> tap(java.awt.event.KeyEvent.VK_C), () -> zone.isCharacterOpen());
            closeTest("passive tree", () -> tap(java.awt.event.KeyEvent.VK_P), () -> zone.isTreeOpen());
            closeTest("key bindings", () -> tap(java.awt.event.KeyEvent.VK_O), () -> zone.getKeyBindingPanel().isOpen());
            closeTest("world panel", () -> then(1, () -> zone.getWorldPanel().openForTravel()),
                    () -> zone.getWorldPanel().isOpen());
            closeTest("sell window", () -> openSellWindow("AC3"), () -> zone.getVendorPanel().isOpen());
            // The sell window closes with the inventory beside it; any panel left is closed by
            // hand so the next test starts with nothing open.
            then(1, () -> {
                note("AC3 after the sell window's Escape: " + panels());
                if (zone.isInventoryOpen()) {
                    zone.getInventoryPanel().toggle();
                }
            });
            // AC4: the inventory, the character panel and a talk panel open together (the talk
            // panel last: opening the others closes it).
            tap(java.awt.event.KeyEvent.VK_I);
            tap(java.awt.event.KeyEvent.VK_C);
            then(1, () -> {
                placeNear(npc(TARKLEIGH).getFeetX() + 100, npc(TARKLEIGH).getFeetY());
                zone.getTalkPanel().open(npc(TARKLEIGH));
            });
            then(3, () -> {
                note("AC4 open before the presses: " + openNames());
                FrameCapture.request("escape_menu_three_panels");
            });
            for (int press = 1; press <= 4; press++) {
                int number = press;
                then(1, () -> namesBefore = openNames());
                escape();
                then(1, () -> {
                    java.util.List<String> after = openNames();
                    java.util.List<String> closed = new java.util.ArrayList<>(namesBefore);
                    closed.removeAll(after);
                    java.util.List<String> opened = new java.util.ArrayList<>(after);
                    opened.removeAll(namesBefore);
                    closedOrder.addAll(closed);
                    note("AC4 press " + number + ": closed " + closed + ", opened " + opened + "; open now " + after);
                });
            }
            then(1, () -> note("AC4 order closed: " + closedOrder + " (talk panel, character panel, inventory = "
                    + closedOrder.equals(java.util.List.of("talk panel", "character panel", "inventory"))
                    + "); the next press opened the menu: menu open = " + menu().isOpen()));
            then(1, () -> FrameCapture.request("escape_menu_town"));
            escape();
            then(1, () -> note("AC3 one more Escape: menu open = " + menu().isOpen() + "; " + panels()));
            escape();
            then(1, () -> note("AC3 a press with nothing open: menu open = " + menu().isOpen()));
            escape();
            then(1, () -> note("AC3 one more press: menu open = " + menu().isOpen() + "; game stopped = "
                    + game.isStopped()));
        }

        // Steps: the panel opened alone, one Escape, its state and the menu's logged.
        private void closeTest(String panel, Runnable openSteps, java.util.function.BooleanSupplier isOpen) {
            openSteps.run();
            then(3, () -> {
            });
            then(1, () -> openBefore = isOpen.getAsBoolean());
            escape();
            then(1, () -> note("AC3 " + panel + " open before/after = " + openBefore + "/" + isOpen.getAsBoolean()
                    + ", menu open = " + menu().isOpen() + "; " + panels()));
        }
    }

    // AC5-AC7: Options opens the key binding screen, Escape closes it and the next opens the
    // menu; Resume; the greyed button; a click on the ground beside the menu; Exit Game last.
    static class EscapeMenuOptions extends EscapeMenuScript {
        private double xBefore;
        private double yBefore;
        private double manaBefore;
        private java.awt.Point ground;

        @Override
        protected String name() {
            return "escape_menu_options";
        }

        @Override
        protected void script() {
            escape();
            then(5, () -> note("menu open = " + menu().isOpen()));
            clickButton(EscapeMenu.OPTIONS);
            then(5, () -> {
            });
            then(1, () -> {
                FrameCapture.request("escape_menu_options");
                note("AC5 after the click on Options: menu open = " + menu().isOpen() + ", key bindings open = "
                        + zone.getKeyBindingPanel().isOpen() + " (the panel's title \"Key Bindings\", "
                        + SkillBar.SLOTS + " skill rows)");
            });
            escape();
            then(1, () -> note("AC5 Escape: key bindings open = " + zone.getKeyBindingPanel().isOpen() + ", menu open = "
                    + menu().isOpen()));
            escape();
            then(1, () -> note("AC5 next Escape: menu open = " + menu().isOpen()));
            // AC6: Resume.
            then(1, () -> {
                xBefore = player.getFeetX();
                yBefore = player.getFeetY();
                manaBefore = player.getMana();
            });
            clickButton(EscapeMenu.RESUME);
            then(1, () -> note(String.format(java.util.Locale.ROOT, "AC6 after a click on Resume: menu open = %b; player"
                            + " at (%.1f, %.1f) -> (%.1f, %.1f), unchanged = %b; mana %.2f -> %.2f, unchanged = %b; walk"
                            + " target %s", menu().isOpen(), xBefore, yBefore, player.getFeetX(), player.getFeetY(),
                    xBefore == player.getFeetX() && yBefore == player.getFeetY(), manaBefore, player.getMana(),
                    manaBefore == player.getMana(), zone.getWalkTarget())));
            // AC6: "Exit to Character Selection" (enabled since spec 067: a click goes back to the
            // title screen, which title_screen_flow tests, so it is not clicked here), then the
            // ground beside the menu.
            escape();
            then(1, () -> note("AC6 menu opened again: menu open = " + menu().isOpen()));
            then(1, () -> note("AC6 \"" + EscapeMenu.CHARACTER_SELECTION + "\" enabled = "
                    + menu().button(EscapeMenu.CHARACTER_SELECTION).isEnabled() + " (greyed before spec 067; not clicked:"
                    + " title_screen_flow clicks it), exit requests = " + menu().getExitRequests() + ", game stopped = "
                    + game.isStopped()));
            then(1, () -> {
                ground = groundBesideMenu();
                note("AC6 click on the ground at screen " + ground.x + "," + ground.y + " (over a window = "
                        + zone.isOverWindow(ground.x, ground.y) + "); walk target before = " + zone.getWalkTarget());
                clickAt(game, ground);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(1, () -> {
                java.awt.geom.Point2D target = zone.getWalkTarget();
                note("AC6 after the ground click: walk target = " + (target == null ? "none" : String.format(
                        java.util.Locale.ROOT, "(%.1f, %.1f)", target.getX(), target.getY())) + ", a normal world move = "
                        + (target != null) + "; menu open = " + menu().isOpen());
            });
            // AC7: Exit Game ends the run: the step after it must never run.
            then(1, () -> {
                java.awt.Point at = centre(menu().button(EscapeMenu.EXIT_GAME).bounds());
                note("AC7 clicking Exit Game at " + at.x + "," + at.y);
                clickAt(game, at);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(5, () -> note("AC7 the game is still running after Exit Game  <-- WRONG"));
        }
    }

    // AC9: frame times of 300 updates walking along the beach with the menu open.
    static class EscapeMenuFrameTime extends EscapeMenuScript {
        private static final int WALK_UPDATES = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private java.util.List<java.awt.Point> way;
        private int progress;
        private int walkLeft;
        private double startX;
        private double startY;
        private boolean menuClosedOnce;

        @Override
        protected String name() {
            return "escape_menu_frame_time";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current != null && walkLeft > 0) {
                menuClosedOnce |= !current.getEscapeMenu().isOpen();
                progress = MinimapExplored.followWay(current, game.getPlayer(), way, progress);
                if (--walkLeft == 0) {
                    game.getPlayer().stop();
                    current.walkTo(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
                }
            }
            super.update(game, updatesInZone);
        }

        @Override
        protected void script() {
            escape();
            then(5, () -> {
            });
            then(1, () -> {
                way = MinimapExplored.wayToExit(zone.getInstance().getMap(), player.getFeetX(), player.getFeetY());
                progress = 0;
                startX = player.getFeetX();
                startY = player.getFeetY();
                note("menu open = " + menu().isOpen() + "; walking " + WALK_UPDATES + " updates toward the exit");
                frames.clear();
                gathering = frames;
                walkLeft = WALK_UPDATES;
            });
            thenWhen(() -> walkLeft == 0, 1, () -> {
                gathering = null;
                note(String.format(java.util.Locale.ROOT, "AC9 walked %.0f px in %d updates, menu open all along = %b",
                        Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY), WALK_UPDATES,
                        !menuClosedOnce && menu().isOpen()));
                note(frameTimeSummary("AC9 frames with the menu open", frames));
                note(frameLimits("AC9 menu open", frames));
                FrameCapture.request("escape_menu_frame_time");
            });
        }
    }
}
