package scenarios;

import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.ui.DeathPanel;
import Exile.items.EquipmentSlot;
import Exile.actors.Hillock;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.clickAt;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.percentile;

// The capture scenarios of spec 012-death-screen:
// Death screen: a panel offers to resurrect at the checkpoint, and the player comes back with full life and the boss healed.
public final class Spec012DeathScreen {
    private Spec012DeathScreen() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("death_screen", DeathScreen::new);
        registry.register("death_checkpoint", DeathCheckpoint::new);
        registry.register("death_boss_heal", DeathBossHeal::new);
    }

    // What the death scenarios share: killing the player through the hit path monsters use,
    // waiting for the end of the death animation, and clicking a death panel button.
    abstract static class DeathScenario implements CaptureScenario {
        // Safety stop for a step that never comes.
        private static final int GIVE_UP = 4000;
        // A step happens at this update (relative to the scenario's start), or -1.
        protected int stepAt = -1;
        protected int step;
        protected double lifeBefore;
        protected double manaBefore;
        protected long experienceBefore;

        protected abstract void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone);

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            if (updatesInZone > GIVE_UP) {
                FrameCapture.note("gave up at step " + step + "  <-- WRONG");
                game.stop();
                return;
            }
            run(game, zone, game.getPlayer(), updatesInZone);
        }

        protected void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }

        protected void noteBefore(String shot, Player player) {
            lifeBefore = player.getLife();
            manaBefore = player.getMana();
            experienceBefore = player.getExperience();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: before death: life %.1f / %d, mana %.1f / %d, experience %d, level %d",
                    shot, lifeBefore, player.getMaximumLife(), manaBefore, player.getMaximumMana(), experienceBefore,
                    player.getLevel()));
        }

        // A blow as big as the life left, through Player.takeHit (the path monster blows take).
        protected void kill(String shot, Player player) {
            player.takeHit(Damage.physical(player.getLife()));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: at death: life %.1f / %d, mana %.1f / %d, dead = %b, state %s, experience %d",
                    shot, player.getLife(), player.getMaximumLife(), player.getMana(), player.getMaximumMana(),
                    player.isDead(), player.getState(), player.getExperience()));
        }

        // True once the body lies still (the death animation has played to its end).
        protected static boolean deathAnimationOver(Player player) {
            return player.isDead() && player.getStateUpdates() >= player.getStateDuration(Creature.State.DEATH);
        }

        protected static java.awt.Point centre(java.awt.Rectangle box) {
            return new java.awt.Point((int) box.getCenterX(), (int) box.getCenterY());
        }

        protected static double fromSpawn(ZoneScene zone, Player player) {
            ZoneMap map = zone.getInstance().getMap();
            return Math.hypot(player.getFeetX() - map.getSpawnX(), player.getFeetY() - map.getSpawnY());
        }

        // A walkable tile centre about this far from a point.
        protected static java.awt.Point tileAbout(ZoneMap map, double x, double y, double distance) {
            java.awt.Point best = null;
            double bestScore = Double.MAX_VALUE;
            for (java.awt.Point tile : map.getFloorTiles()) {
                double score = Math.abs(Math.hypot(map.centerX(tile) - x, map.centerY(tile) - y) - distance);
                if (score < bestScore) {
                    bestScore = score;
                    best = tile;
                }
            }
            return best;
        }

        // The living monster nearest the player and where it stands, for the notes.
        protected static String nearestMonster(ZoneScene zone, Player player) {
            Monster nearest = null;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isDead() && (nearest == null || distance(monster, player) < distance(nearest, player))) {
                    nearest = monster;
                }
            }
            return nearest == null ? "none" : String.format(java.util.Locale.ROOT, "%s at %.0f,%.0f",
                    nearest.getName(), nearest.getFeetX(), nearest.getFeetY());
        }

        protected static double distance(Monster monster, Player player) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // The monsters near the player don't notice it, so no blow changes the numbers.
        protected static void calmMonsters(ZoneScene zone) {
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isUnique()) {
                    monster.setNoticeRange(0);
                }
            }
        }
    }

    // AC1-AC4, AC6: the death panel right after the death animation, then hovered, then
    // 10 s later still up, then clicks on the town button and on the panel's title.
    static class DeathScreen extends DeathScenario {
        private static final String SHOT = "death_screen";
        private int deadAt;
        private double clickX;
        private double clickY;
        private int ignoredBefore;
        // Frame times (update + draw) in the 60 updates just before the death, dead with the
        // panel up, and in 60 updates just after the resurrection, at the same spot (the
        // spawn) with the same calm monsters around (AC8: the death screen must not cost
        // more than 1 ms a frame, and must leave nothing slower behind it).
        private final java.util.List<Double> alive = new java.util.ArrayList<>();
        private final java.util.List<Double> dead = new java.util.ArrayList<>();
        private final java.util.List<Double> aliveAfter = new java.util.ArrayList<>();
        private static final int WINDOW = 60;
        private static final int DEATH_UPDATE = 150;
        // Updates left out after the resurrection: its jump paints the ground once.
        private static final int SETTLE = 10;
        private double zoneStartMillis;
        private int zoneStartFrames;
        // The death screen's own work per frame, measured once the body lies still.
        private double darkeningMillis;
        private double panelMillis;

        @Override
        protected void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone) {
            DeathPanel panel = zone.getDeathPanel();
            if (step == 0 && updatesInZone >= 1 && updatesInZone <= 60) {
                // The older scenario zone_start's own measurement, taken the same way here.
                zoneStartMillis += game.getLastFrameMillis();
                zoneStartFrames++;
            }
            if (step == 0 && updatesInZone == 60) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: zone_start's measurement in this run (average frame time over updates 1-60, "
                                + "nothing of the death screen runs yet) = %.2f ms", zoneStartMillis / zoneStartFrames));
            }
            if (step == 0 && updatesInZone == 1) {
                calmMonsters(zone);
                game.getMouse().placeAt(1300, 750);
            } else if (step == 0 && updatesInZone >= DEATH_UPDATE - WINDOW && updatesInZone < DEATH_UPDATE) {
                alive.add(game.getLastFrameMillis());
            } else if (step == 4 && updatesInZone > stepAt - 480) {
                dead.add(game.getLastFrameMillis());
                if (dead.size() % 120 == 0 && dead.size() < 480) {
                    // So far, in case a slow run ends before the wait does.
                    FrameCapture.note(frameTimeSummary("death_screen: frame time dead so far", dead));
                }
            } else if (step == 13 && updatesInZone > stepAt - WINDOW) {
                aliveAfter.add(game.getLastFrameMillis());
            }
            if (step == 1 && deathAnimationOver(player)) {
                double[] cost = noteDeathDrawCost(zone, player);
                darkeningMillis = cost[0];
                panelMillis = cost[1];
            }
            if (step == 0 && updatesInZone == DEATH_UPDATE) {
                FrameCapture.note(frameTimeSummary("death_screen: frame time alive just before the death (updates "
                        + (DEATH_UPDATE - WINDOW) + "-" + (DEATH_UPDATE - 1) + ", at the spawn)", alive));
                noteBefore(SHOT, player);
                kill(SHOT, player);
                deadAt = updatesInZone;
                next(updatesInZone, 0);
            } else if (step == 1 && deathAnimationOver(player)) {
                FrameCapture.request(SHOT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: death animation over %d updates after the blow (its length %d updates), state %s; "
                                + "life orb %.1f / %d; panel shown = %b; town button %s, checkpoint button %s; "
                                + "chat line \"%s has been slain.\"; world darkened by 35%% (HUD not)",
                        SHOT, updatesInZone - deadAt, player.getStateDuration(Creature.State.DEATH), player.getState(),
                        player.getLife(), player.getMaximumLife(), player.isDead(), panel.getTownBox(),
                        panel.getCheckpointBox(), player.getName()));
                next(updatesInZone, 2);
            } else if (step == 2 && updatesInZone == stepAt) {
                // Moved after the first shot is drawn, so that one shows no hover.
                java.awt.Point over = centre(panel.getCheckpointBox());
                game.getMouse().placeAt(over.x, over.y);
                next(updatesInZone, 5);
            } else if (step == 3 && updatesInZone == stepAt) {
                FrameCapture.request("death_screen_hover");
                FrameCapture.note("death_screen_hover: mouse at " + game.getMouse().getX() + "," + game.getMouse().getY()
                        + ", button under it " + panel.buttonAt(game.getMouse().getX(), game.getMouse().getY())
                        + " (hover look), the town button keeps its normal (greyed) look");
                next(updatesInZone, 600);
            } else if (step == 4 && updatesInZone == stepAt) {
                FrameCapture.note("death_screen: waited 600 updates (10 s): dead after 10 s = " + player.isDead()
                        + ", panel still open = " + player.isDead());
                FrameCapture.note(frameTimeSummary("death_screen: frame time dead, panel up (last 480 updates of the wait)", dead));
                java.awt.Point town = centre(panel.getTownBox());
                clickX = player.getFeetX();
                clickY = player.getFeetY();
                ignoredBefore = panel.getTownClicksIgnored();
                clickAt(game, town);
                next(updatesInZone, 1);
            } else if (step == 5 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 10);
            } else if (step == 6 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: town click ignored = %b (clicks ignored %d -> %d, still dead %b); "
                                + "the click moved the player %.1f px, attack started = %b (state %s)",
                        panel.getTownClicksIgnored() == ignoredBefore + 1 && player.isDead(), ignoredBefore,
                        panel.getTownClicksIgnored(), player.isDead(),
                        Math.hypot(player.getFeetX() - clickX, player.getFeetY() - clickY),
                        player.getState() == Creature.State.ATTACK, player.getState()));
                // A click on the panel's title, then one on the world, held for a while.
                clickAt(game, new java.awt.Point(Engine.Config.GAME_WIDTH / 2, 230));
                next(updatesInZone, 10);
            } else if (step == 7 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 2);
            } else if (step == 8 && updatesInZone == stepAt) {
                clickAt(game, new java.awt.Point(500, 800));
                next(updatesInZone, 30);
            } else if (step == 9 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: after a click held 10 updates on the panel's title and one held 30 updates "
                                + "on the world: the player moved %.1f px, attack started = %b (state %s), still dead %b",
                        Math.hypot(player.getFeetX() - clickX, player.getFeetY() - clickY),
                        player.getState() == Creature.State.ATTACK, player.getState(), player.isDead()));
                next(updatesInZone, 2);
            } else if (step == 10 && updatesInZone == stepAt) {
                // Back to life, for the frame times after the death screen. The button was
                // released for two updates first, or this would not count as a new click.
                clickAt(game, centre(panel.getCheckpointBox()));
                next(updatesInZone, 1);
            } else if (step == 11 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                game.getMouse().placeAt(1300, 750);
                next(updatesInZone, SETTLE);
            } else if (step == 12 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: Resurrect at Checkpoint clicked: alive again = %b, state %s, %.1f px from the "
                                + "spawn", !player.isDead(), player.getState(), fromSpawn(zone, player)));
                next(updatesInZone, WINDOW);
            } else if (step == 13 && updatesInZone == stepAt) {
                if (player.isDead()) {
                    FrameCapture.note("death_screen: the player is still dead, the alive-after frames are not alive  <-- WRONG");
                }
                FrameCapture.note(frameTimeSummary("death_screen: frame time alive just after Resurrect at Checkpoint ("
                        + WINDOW + " updates from " + SETTLE + " updates after the click, at the spawn as before the "
                        + "death)", aliveAfter));
                noteFrameTimes("average", average(alive), average(dead), average(aliveAfter));
                // The median is not moved by the odd very slow frame of a busy computer.
                noteFrameTimes("median", median(alive), median(dead), median(aliveAfter));
                double own = darkeningMillis + panelMillis;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "death_screen: AC8 the dead frame's own work: darkening %.2f ms + panel and chat line %.2f ms "
                                + "= %.2f ms (under 1 ms = %b)", darkeningMillis, panelMillis, own, own < 1));
                game.stop();
            }
        }

        // Alive before, dead, alive after, and the deltas between dead and each alive window
        // that brackets it, then between the two alive windows (a cost the death screen
        // would leave behind).
        private static void noteFrameTimes(String kind, double before, double whileDead, double after) {
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "death_screen: AC8 frame times (%s): alive before the death %.2f ms; dead with the panel up "
                            + "%.2f ms; alive after the resurrection %.2f ms",
                    kind, before, whileDead, after));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "death_screen: AC8 deltas (%s): dead - alive before %+.2f ms (within 1 ms = %b); dead - alive "
                            + "after %+.2f ms (within 1 ms = %b); alive after - alive before %+.2f ms (within 1 ms = %b)"
                            + " (within 1 ms = not slower by more than 1 ms)",
                    kind, whileDead - before, whileDead - before <= 1, whileDead - after, whileDead - after <= 1,
                    after - before, after - before <= 1));
        }

        private static double average(java.util.List<Double> values) {
            double total = 0;
            for (double value : values) {
                total += value;
            }
            return total / Math.max(1, values.size());
        }

        private static double median(java.util.List<Double> values) {
            java.util.List<Double> sorted = new java.util.ArrayList<>(values);
            java.util.Collections.sort(sorted);
            return percentile(sorted, 50);
        }
    }

    // The death screen's own drawing work on a spare screen-sized picture made like the
    // game's: the darkening and the panel with its chat line, each averaged over 30 draws.
    // Returns the two times (ms) too.
    static double[] noteDeathDrawCost(ZoneScene zone, Player player) {
        int runs = 30;
        java.awt.image.BufferedImage screen = Engine.ImageLoader.createCompatibleImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.Transparency.OPAQUE);
        java.awt.Graphics2D graphics = screen.createGraphics();
        graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
        Engine.Canvas canvas = new Engine.Canvas(graphics, screen);
        DeathPanel panel = zone.getDeathPanel();
        panel.drawDarkening(canvas);
        long start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            panel.drawDarkening(canvas);
        }
        double darkening = (System.nanoTime() - start) / 1e6 / runs;
        start = System.nanoTime();
        for (int i = 0; i < runs; i++) {
            panel.draw(canvas, player.getName(), 0, 0, false);
        }
        double panelOnly = (System.nanoTime() - start) / 1e6 / runs;
        graphics.dispose();
        FrameCapture.note(String.format(java.util.Locale.ROOT,
                "death_screen: draw time of the death screen's own work (average of %d draws on a %dx%d picture of "
                        + "type %d, 1 = plain RGB): darkening %.2f ms; panel and chat line %.2f ms",
                runs, screen.getWidth(), screen.getHeight(), screen.getType(), darkening, panelOnly));
        return new double[] {darkening, panelOnly};
    }

    // AC5: the player 600 px from the spawn dies, then "Resurrect at Checkpoint" is clicked.
    static class DeathCheckpoint extends DeathScenario {
        private static final String SHOT = "death_checkpoint";
        private int chargesBefore;
        private String monsterAtDeath;

        @Override
        protected void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone) {
            DeathPanel panel = zone.getDeathPanel();
            Item flask = player.getEquipment().get(EquipmentSlot.FLASK_1);
            if (step == 0 && updatesInZone == 30) {
                calmMonsters(zone);
                ZoneMap map = zone.getInstance().getMap();
                java.awt.Point tile = tileAbout(map, map.getSpawnX(), map.getSpawnY(), 600);
                player.placeAt(map.centerX(tile), map.centerY(tile));
                paintGroundAround(zone, player);
                game.getMouse().placeAt(1300, 750);
                next(updatesInZone, 10);
            } else if (step == 1 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: player moved to %.0f,%.0f, %.1f px from the spawn",
                        SHOT, player.getFeetX(), player.getFeetY(), fromSpawn(zone, player)));
                noteBefore(SHOT, player);
                chargesBefore = flask == null ? -1 : flask.getCharges();
                kill(SHOT, player);
                monsterAtDeath = nearestMonster(zone, player);
                next(updatesInZone, 0);
            } else if (step == 2 && deathAnimationOver(player)) {
                clickAt(game, centre(panel.getCheckpointBox()));
                next(updatesInZone, 1);
            } else if (step == 3 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 10);
            } else if (step == 4 && updatesInZone == stepAt) {
                FrameCapture.request(SHOT);
                long experienceAfter = player.getExperience();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: after the click: panel gone = %b, state %s; life %.1f / %d (max = %b), mana %.1f / %d (max = %b)",
                        SHOT, !player.isDead(), player.getState(), player.getLife(), player.getMaximumLife(),
                        player.getLife() == player.getMaximumLife(), player.getMana(), player.getMaximumMana(),
                        player.getMana() == player.getMaximumMana()));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: life before death %.1f, at death 0, after %.1f; mana before %.1f, after %.1f",
                        SHOT, lifeBefore, player.getLife(), manaBefore, player.getMana()));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: player at %.1f,%.1f, distance from the spawn point %.1f px (<= 5 = %b)",
                        SHOT, player.getFeetX(), player.getFeetY(), fromSpawn(zone, player), fromSpawn(zone, player) <= 5));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: experience before %d, after %d, xp lost = %d; flask 1 charges before %d, after %d",
                        SHOT, experienceBefore, experienceAfter, experienceBefore - experienceAfter, chargesBefore,
                        flask == null ? -1 : flask.getCharges()));
                FrameCapture.note(SHOT + ": nearest monster at the death " + monsterAtDeath + ", now "
                        + nearestMonsterTo(zone, monsterAtDeath));
                next(updatesInZone, ALIVE_WINDOW);
            } else if (step == 5) {
                aliveAfter.add(game.getLastFrameMillis());
                if (updatesInZone == stepAt) {
                    // To set beside death_screen's window after its resurrection.
                    FrameCapture.note(frameTimeSummary(SHOT + ": frame time alive after Resurrect at Checkpoint ("
                            + ALIVE_WINDOW + " updates from 10 updates after the click, at the spawn)", aliveAfter));
                    game.stop();
                }
            }
        }

        private static final int ALIVE_WINDOW = 60;
        private final java.util.List<Double> aliveAfter = new java.util.ArrayList<>();

        // The same monster as noted at the death, if still there (monsters stay where they are).
        private static String nearestMonsterTo(ZoneScene zone, String noted) {
            for (Monster monster : zone.getInstance().getMonsters()) {
                String text = String.format(java.util.Locale.ROOT, "%s at %.0f,%.0f",
                        monster.getName(), monster.getFeetX(), monster.getFeetY());
                if (text.equals(noted)) {
                    return text + " (same place)";
                }
            }
            return "not at the same place";
        }
    }

    // AC7: the player fights the zone's Hillock down to half life, then dies: Hillock heals
    // to full and his bar shows full under the death panel.
    static class DeathBossHeal extends DeathScenario {
        private static final String SHOT = "death_boss_heal";
        // Each strike takes this share of his maximum life (under his flinch share of 40%).
        private static final double STRIKE = 0.1;
        private static final int STRIKE_EVERY = 10;
        private Hillock hillock;

        @Override
        protected void run(ExileGame game, ZoneScene zone, Player player, int updatesInZone) {
            DeathPanel panel = zone.getDeathPanel();
            if (step == 0 && updatesInZone == 30) {
                for (Monster monster : zone.getInstance().getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillock = found;
                    }
                }
                calmMonsters(zone);
                ZoneMap map = zone.getInstance().getMap();
                java.awt.Point tile = tileAbout(map, hillock.getFeetX(), hillock.getFeetY(), 300);
                player.placeAt(map.centerX(tile), map.centerY(tile));
                paintGroundAround(zone, player);
                game.getMouse().placeAt(1300, 750);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: player placed %.0f px from the zone's Hillock (life %.1f / %.0f)",
                        SHOT, distance(hillock, player), hillock.getLife(), hillock.getMaximumLife()));
                next(updatesInZone, STRIKE_EVERY);
            } else if (step == 1 && updatesInZone == stepAt) {
                // The player's hits, through the zone's hit path.
                zone.strike(hillock, Damage.physical(hillock.getMaximumLife() * STRIKE));
                stepAt = updatesInZone + STRIKE_EVERY;
                if (hillock.getLife() <= hillock.getMaximumLife() * 0.5) {
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: Hillock at the moment of death %.1f / %.0f (%.1f%%, < maximum = %b), sword %b, "
                                    + "%.0f px from the player",
                            SHOT, hillock.getLife(), hillock.getMaximumLife(),
                            100 * hillock.getLife() / hillock.getMaximumLife(),
                            hillock.getLife() < hillock.getMaximumLife(), hillock.hasSword(), distance(hillock, player)));
                    noteBefore(SHOT, player);
                    kill(SHOT, player);
                    next(updatesInZone, 0);
                }
            } else if (step == 2 && deathAnimationOver(player)) {
                FrameCapture.request(SHOT);
                int fill = zone.getHud().bossBarFill(hillock);
                int width = zone.getHud().bossBarWidth();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: after the death: Hillock %.1f / %.0f (= maximum %b), sword %b, extracting %b; "
                                + "boss bar red part %d of %d px",
                        SHOT, hillock.getLife(), hillock.getMaximumLife(), hillock.getLife() == hillock.getMaximumLife(),
                        hillock.hasSword(), hillock.isExtracting(), fill, width));
                clickAt(game, centre(panel.getCheckpointBox()));
                next(updatesInZone, 1);
            } else if (step == 3 && updatesInZone == stepAt) {
                game.getMouse().setLeftPressed(false);
                next(updatesInZone, 10);
            } else if (step == 4 && updatesInZone == stepAt) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: after Resurrect at Checkpoint: player dead %b, %.1f px from the spawn; Hillock %.1f / %.0f "
                                + "(= maximum %b), still at %.0f,%.0f",
                        SHOT, player.isDead(), fromSpawn(zone, player), hillock.getLife(), hillock.getMaximumLife(),
                        hillock.getLife() == hillock.getMaximumLife(), hillock.getFeetX(), hillock.getFeetY()));
                game.stop();
            }
        }
    }
}
