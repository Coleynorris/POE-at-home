package scenarios;

import Exile.items.EquipmentSlot;
import Exile.items.GroundItem;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec012DeathScreen.DeathScreen;
import scenarios.Spec013FlaskChargesByRarity.FlaskChargesByRarity;
import scenarios.Spec013FlaskChargesByRarity.FlaskList;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.speedNote;

// The capture scenarios of spec 014-buff-icons:
// Buff icons at the top left, and the Quicksilver Flask's movement speed.
public final class Spec014BuffIcons {
    private Spec014BuffIcons() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("buff_icons", Spec014BuffIcons::buffIconsThenOlder);
        registry.register("buff_speed", BuffSpeed::new);
    }

    // buff_icons, then the older flask and death scenarios in the same run, so the notes show
    // each still reaches its stop without an exception (Sequence notes "done: exceptions = 0").
    static CaptureScenario buffIconsThenOlder() {
        return new Sequence(java.util.List.of("buff_icons", "flask_charges", "flask_list", "close_windows",
                        "death_screen"),
                java.util.List.of(BuffIcons::new, FlaskChargesByRarity::new, FlaskList::new, CloseWindows::new,
                        DeathScreen::new));
    }

    // Between two scenarios of a sequence: closes the inventory a scenario left open (flask_list
    // does), takes the earlier kills' loot off the ground and moves the mouse onto open ground,
    // so the next one starts as in a run of its own.
    static class CloseWindows implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            if (updatesInZone == 1) {
                game.getMouse().placeAt(300, 300);
                // The loot of the earlier parts' kills: a run of its own has none on the ground.
                for (GroundItem item : new java.util.ArrayList<>(zone.getInstance().getGroundItems())) {
                    zone.getInstance().removeGroundItemNow(item);
                }
                if (zone.isInventoryOpen()) {
                    game.getGamePad().press(KeyEvent.VK_I);
                }
            } else if (updatesInZone == 2) {
                game.getGamePad().release(KeyEvent.VK_I);
            } else if (updatesInZone == 4) {
                FrameCapture.note("close_windows: inventory open = " + zone.isInventoryOpen() + ", mouse at "
                        + game.getMouse().getX() + "," + game.getMouse().getY() + ", items on the ground "
                        + zone.getInstance().getGroundItems().size());
                game.stop();
            }
        }
    }

    // The Quicksilver Flask's speed on the ground: the same straight walk of WALK updates on
    // open ground before, during and after the buff, from the same start point.
    static class BuffSpeed implements CaptureScenario {
        private static final int WALK = 60;
        // How far ahead the straight line must be open (more than the fastest walk covers).
        private static final int LINE = 600;
        private static final int FIRST_WALK = 40;
        private static final int DRINK = 110;
        private static final int SECOND_WALK = 115;
        private static final int THIRD_WALK = DRINK + 370;
        private double startX;
        private double startY;
        private double directionX;
        private double directionY;
        private int walkStart = -1;
        private final double[] distances = new double[3];
        private int walks;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                zone.getInstance().removeMonstersNowIf(monster -> !monster.isUnique());
                for (Monster monster : zone.getInstance().getMonsters()) {
                    monster.setNoticeRange(0);
                }
                game.getMouse().placeAt(Engine.Config.GAME_WIDTH / 2, Engine.Config.GAME_HEIGHT / 2 - 200);
                Item quicksilver = new Item(ItemBase.QUICKSILVER_FLASK);
                quicksilver.setCharges(ItemBase.QUICKSILVER_FLASK.getMaxCharges());
                player.getEquipment().equip(EquipmentSlot.FLASK_3, quicksilver);
                if (!findOpenLine(zone, player.getFeetX(), player.getFeetY())) {
                    FrameCapture.note("buff_speed: no open straight line found near the spawn");
                    game.stop();
                    return;
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_speed: monsters cleared; open straight line of %d px from %.0f,%.0f towards (%.2f, %.2f)",
                        LINE, startX, startY, directionX, directionY));
                backToStart(zone, player);
            } else if (updatesInZone == FIRST_WALK || updatesInZone == SECOND_WALK || updatesInZone == THIRD_WALK) {
                FrameCapture.note("buff_speed: walk " + (walks + 1) + " starts, buffs " + player.getBuffs().size() + ", "
                        + speedNote(player));
                zone.walkTo(startX + directionX * LINE, startY + directionY * LINE);
                walkStart = updatesInZone;
            } else if (walkStart >= 0 && updatesInZone == walkStart + WALK) {
                double distance = Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY);
                distances[walks] = distance;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "buff_speed: walk %d (%s): %.1f px in %d updates (%.4f px per update, getSpeed %.4f), buffs %d",
                        walks + 1, walks == 0 ? "before" : walks == 1 ? "during the buff" : "after the buff",
                        distance, WALK, distance / WALK, player.getSpeed(), player.getBuffs().size()));
                walks++;
                walkStart = -1;
                // Stops where it is (a target at its own feet), then goes back to the start.
                zone.walkTo(player.getFeetX(), player.getFeetY());
                if (walks == 3) {
                    double during = distances[1] / distances[0];
                    double after = distances[2] / distances[0];
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "buff_speed: during/before %.4f (expected 1.40 +- 0.04) -> %b; after/before %.4f "
                                    + "(expected 1.00 +- 0.02) -> %b",
                            during, Math.abs(during - 1.4) <= 0.04, after, Math.abs(after - 1) <= 0.02));
                    FrameCapture.request("buff_speed");
                }
            } else if (updatesInZone == FIRST_WALK + WALK + 5) {
                backToStart(zone, player);
            } else if (updatesInZone == DRINK) {
                boolean drunk = player.useFlask(EquipmentSlot.FLASK_3);
                FrameCapture.note("buff_speed: Quicksilver drunk at update " + updatesInZone + " = " + drunk + ", "
                        + speedNote(player));
            } else if (updatesInZone == SECOND_WALK + WALK + 5) {
                backToStart(zone, player);
            } else if (updatesInZone == THIRD_WALK - 1) {
                FrameCapture.note("buff_speed: before the third walk, buffs " + player.getBuffs().size()
                        + " (the buff ended at update " + (DRINK + 360) + "), " + speedNote(player));
            } else if (updatesInZone == THIRD_WALK + WALK + 3) {
                game.stop();
            }
        }

        // Puts the player back at the start, with the ground there painted.
        private void backToStart(ZoneScene zone, Player player) {
            player.placeAt(startX, startY);
            paintGroundAround(zone, player);
        }

        // A start near (x, y) and one of eight directions with LINE pixels of open ground
        // ahead (the player's body fits all along, and a little to each side).
        private boolean findOpenLine(ZoneScene zone, double x, double y) {
            for (int ring = 0; ring <= 15; ring++) {
                for (int dx = -ring; dx <= ring; dx++) {
                    for (int dy = -ring; dy <= ring; dy++) {
                        if (Math.max(Math.abs(dx), Math.abs(dy)) != ring) {
                            continue;
                        }
                        double sx = x + dx * 100;
                        double sy = y + dy * 100;
                        for (int direction = 0; direction < 8; direction++) {
                            double angle = direction * Math.PI / 4;
                            double ux = Math.cos(angle);
                            double uy = Math.sin(angle);
                            if (isOpen(zone, sx, sy, ux, uy)) {
                                startX = sx;
                                startY = sy;
                                directionX = ux;
                                directionY = uy;
                                return true;
                            }
                        }
                    }
                }
            }
            return false;
        }

        private static boolean isOpen(ZoneScene zone, double sx, double sy, double ux, double uy) {
            for (int step = 0; step <= LINE; step += 6) {
                for (int side = -10; side <= 10; side += 10) {
                    if (!zone.isOpenGround(sx + ux * step - uy * side, sy + uy * step + ux * side)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }
}
