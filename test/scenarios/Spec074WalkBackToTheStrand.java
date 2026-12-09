package scenarios;

import Exile.world.AreaInstance;
import Exile.world.Container;
import Exile.items.GroundItem;
import Exile.actors.Hillock;
import Exile.actors.Monster;
import Exile.world.ZoneExits;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.frameLimits;

// The capture scenarios of spec 074-walk-back-to-the-strand:
// Walk back from Lioneye's Watch to The Twilight Strand.
public final class Spec074WalkBackToTheStrand {
    private Spec074WalkBackToTheStrand() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("strand_town_round_trip", StrandTownRoundTrip::new);
    }

    // Spec 074: Strand -> town -> Strand -> town through the exits, the Strand's kept instance on
    // the way back (Hillock dead, gate open, loot and chests as left), then the Coast still closed.
    static class StrandTownRoundTrip extends TownScript {
        private static final int SAMPLE = 300;
        private static final int SETTLE = 30;
        private AreaInstance strand;
        private java.util.Set<GroundItem> groundBefore;
        private java.util.Map<Container, Container.State> chestsBefore;
        private int moves;
        private String areaBefore;
        // Frame times: per arrival the updates 1-300 after it; outside the 30 updates after
        // each load, the slowest and the ones over 100 ms.
        private final java.util.List<java.util.List<Double>> arrivals = new java.util.ArrayList<>();
        private final java.util.List<String> arrivalNames = new java.util.ArrayList<>();
        private int sinceLoad = -1;
        private boolean wasLoading;
        private double slowestOutside;
        private String slowestWhere = "none";
        private final java.util.List<String> overHundred = new java.util.ArrayList<>();
        private static final int JUMP_FRAMES = 3;
        private int jumpedAt = -1;
        private final java.util.List<String> jumpFrames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "strand_town_round_trip";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (this.game == null) {
                return;
            }
            if (game.getCurrentZone() == null) {
                wasLoading = true;
                return;
            }
            if (wasLoading) {
                wasLoading = false;
                sinceLoad = 0;
                jumpedAt = -1;
                arrivals.add(new java.util.ArrayList<>());
                arrivalNames.add(game.getCurrentAreaId());
                return;
            }
            if (sinceLoad < 0) {
                return;
            }
            sinceLoad++;
            double millis = game.getLastFrameMillis();
            java.util.List<Double> sample = arrivals.get(arrivals.size() - 1);
            if (sample.size() < SAMPLE) {
                sample.add(millis);
            }
            if (sinceLoad > SETTLE) {
                String where = String.format(java.util.Locale.ROOT, "%s update %d after arrival %d",
                        game.getCurrentAreaId(), sinceLoad, arrivals.size());
                if (jumpedAt >= 0 && sinceLoad - jumpedAt <= JUMP_FRAMES) {
                    jumpFrames.add(String.format(java.util.Locale.ROOT, "%.1f ms at %s", millis, where));
                    return;
                }
                if (millis > slowestOutside) {
                    slowestOutside = millis;
                    slowestWhere = where;
                }
                if (millis > 100) {
                    overHundred.add(String.format(java.util.Locale.ROOT, "%.1f ms at %s", millis, where));
                }
            }
        }

        private boolean sampled() {
            return !arrivals.isEmpty() && arrivals.get(arrivals.size() - 1).size() >= SAMPLE;
        }

        // The scenario's jumps next to an exit paint the new view's ground at once (a test set-up,
        // not play): the frames right after one are left out of the slowest frame, and noted.
        @Override
        protected void standFromExit(double distance) {
            super.standFromExit(distance);
            jumpedAt = sinceLoad;
        }

        private void noteMove(String how) {
            moves++;
            note("AC4 move " + moves + " (" + how + "): area before = " + areaBefore + ", after = "
                    + game.getCurrentAreaId() + " (" + zone.getArea().getName() + ")");
        }

        // The exit clicked (the mouse on it one update, then pressed and let go): the player
        // walks to it and the game travels when he is on it.
        private void clickExit(java.util.function.BooleanSupplier when, int hover) {
            thenWhen(when, hover, () -> {
                areaBefore = game.getCurrentAreaId();
                pointAtExit(exit);
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
        }

        private String nearestMonster() {
            double best = Double.MAX_VALUE;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isDead()) {
                    best = Math.min(best, Math.hypot(monster.getFeetX() - player.getFeetX(),
                            monster.getFeetY() - player.getFeetY()));
                }
            }
            return best == Double.MAX_VALUE ? "none living" : String.format(java.util.Locale.ROOT, "%.0f px", best);
        }

        @Override
        protected void script() {
            then(1, () -> {
                note("AC4 move 0 (new game): area = " + game.getCurrentAreaId() + " (the Strand's first visit)");
                killHillock();
            });
            // The Large Chest opened too, so "the chests as left" has something to check.
            then(5, () -> {
                strand = zone.getInstance();
                for (Container container : strand.getContainers()) {
                    if (container.getKind() == Container.Kind.CHEST) {
                        zone.openChest(container);
                    }
                }
            });
            then(5, () -> {
                groundBefore = new java.util.HashSet<>(strand.getGroundItems());
                chestsBefore = new java.util.HashMap<>();
                for (Container container : strand.getContainers()) {
                    chestsBefore.put(container, container.getState());
                }
                note("on the Strand before leaving: Hillock dead = " + hillock.isDead() + ", a1q1-KilledHillock = "
                        + game.getQuestFlags().has("a1q1-KilledHillock") + ", ground items " + groundBefore.size()
                        + ", containers " + chestsBefore.size() + ", gate open = " + zone.getExits().describeExitOpen(exit));
                standFromExit(300);
            });
            clickExit(null, 1);
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 1, () -> noteMove("Strand gate"));
            // Move 2: the town's beach exit, hovered for the shot, then clicked.
            thenWhen(this::sampled, 1, () -> {
                exit = exitTo(STRAND);
                standFromExit(150);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC1 town's beach exit hover");
                String label = zone.getExits().getLastExitLabel();
                note("AC1 label is \"The Twilight Strand\" without \"" + ZoneExits.NOT_BUILT + "\" or \""
                        + ZoneExits.NO_RETURN + "\" = " + "The Twilight Strand".equals(label));
                note("AC4 exit open (town -> Strand) = " + (zone.getExits().exitClosedReason(exit) == null)
                        + ", exitClosedReason == null = " + (zone.getExits().exitClosedReason(exit) == null) + ", no return mark = "
                        + exit.isNoReturn());
                FrameCapture.request("strand_to_town");
            });
            clickExit(null, 1);
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), SETTLE, () -> {
                noteMove("town's beach exit");
                note("arrival loading picture = " + game.getLastLoadingScreen().getPictureName());
            });
            then(1, () -> {
                AreaInstance now = zone.getInstance();
                ZoneMap map = now.getMap();
                exit = exitTo(TOWN);
                boolean hillockAlive = false;
                double hillockDistance = 0;
                for (Monster monster : now.getMonsters()) {
                    if (monster instanceof Hillock found) {
                        hillockAlive = !found.isDead();
                        hillockDistance = Math.hypot(found.getFeetX() - player.getFeetX(),
                                found.getFeetY() - player.getFeetY());
                    }
                }
                boolean chestsSame = true;
                for (Container container : now.getContainers()) {
                    chestsSame &= chestsBefore.get(container) == container.getState();
                }
                chestsSame &= now.getContainers().size() == chestsBefore.size();
                boolean flag = game.getQuestFlags().has("a1q1-KilledHillock");
                note("AC5 same instance = " + (now == strand));
                note("AC5 gate open on return = " + (zone.getExits().exitClosedReason(exit) == null && flag)
                        + " (exitClosedReason = " + zone.getExits().exitClosedReason(exit) + ", a1q1-KilledHillock = " + flag + ")");
                note("AC5 Hillock alive = " + hillockAlive + ", his body " + Math.round(hillockDistance) + " px away");
                note("AC5 ground items as left = " + new java.util.HashSet<>(now.getGroundItems()).equals(groundBefore)
                        + " (" + now.getGroundItems().size() + "), chests as left = " + chestsSame);
                double gateDistance = Math.hypot(player.getFeetX() - exit.getCentreX(), player.getFeetY() - exit.getCentreY());
                double[] entrance = map.entranceFrom(TOWN);
                note(String.format(java.util.Locale.ROOT, "AC2 feet (%.0f, %.0f), tile %d,%d '%c'; the gate's E tiles'"
                                + " centre (%.0f, %.0f) is %.0f px away (within 160 = %b), on an E tile = %b;"
                                + " entrance.1_1_town (%.0f, %.0f); nearest living monster %s",
                        player.getFeetX(), player.getFeetY(), (int) (player.getFeetX() / map.getTileSize()),
                        (int) (player.getFeetY() / map.getTileSize()), map.tileAt(player.getFeetX(), player.getFeetY()),
                        exit.getCentreX(), exit.getCentreY(), gateDistance, gateDistance <= 160,
                        map.isExit(player.getFeetX(), player.getFeetY()), entrance[0], entrance[1], nearestMonster()));
                FrameCapture.request("town_to_strand");
            });
            // Move 3: back through the gate from where he stands.
            clickExit(this::sampled, 1);
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), SETTLE, () -> noteMove("Strand gate again"));
            then(1, () -> {
                double[] spawn = zone.getInstance().getMap().entranceFrom(STRAND);
                double away = Math.hypot(player.getFeetX() - spawn[0], player.getFeetY() - spawn[1]);
                note(String.format(java.util.Locale.ROOT, "AC3 feet (%.0f, %.0f), the town's beach spawn (entrance.1_1_1=P)"
                        + " (%.0f, %.0f) is %.0f px away (at it = %b)", player.getFeetX(), player.getFeetY(), spawn[0],
                        spawn[1], away, away <= 48));
                FrameCapture.request("strand_back_in_town");
            });
            // AC6: the Coast exit still has no map.
            thenWhen(this::sampled, 1, () -> {
                exit = exitTo("1_1_2");
                standFromExit(300);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            then(20, () -> {
            });
            then(1, () -> {
                note("AC6 click on the Coast exit: line \"" + zone.getClosedLine() + "\" (the \"" + ZoneExits.NOT_BUILT
                        + "\" refusal = " + ZoneExits.NOT_BUILT.equals(zone.getClosedLine()) + "), exitClosedReason = "
                        + zone.getExits().exitClosedReason(exit) + ", area " + game.getCurrentAreaId() + " (stays 1_1_town = "
                        + TOWN.equals(game.getCurrentAreaId()) + ")");
                for (int i = 0; i < arrivals.size(); i++) {
                    java.util.List<Double> sample = arrivals.get(i);
                    note("AC9 arrival " + (i + 1) + " in " + arrivalNames.get(i) + ": "
                            + frameLimits(sample.size() + " updates after it", sample));
                }
                note(String.format(java.util.Locale.ROOT, "AC9 slowest frame outside the %d updates after each load:"
                        + " %.2f ms (%s); frames over 100 ms there: %s", SETTLE, slowestOutside, slowestWhere,
                        overHundred.isEmpty() ? "none" : String.join(", ", overHundred)));
                note("AC9 left out: the " + JUMP_FRAMES + " frames after each of the scenario's jumps next to an exit"
                        + " (test set-up, not play): " + (jumpFrames.isEmpty() ? "none" : String.join(", ", jumpFrames)));
                note("AC7 wiki (fetched through tools/agent-loop/web-cache.py): W:Lioneye's_Watch_(Act_1) says \"Lioneye's"
                        + " Watch is the town for Act 1 and is connected to The Twilight Strand and The Coast\";"
                        + " W:The_Twilight_Strand_(Act_1) says \"The Twilight Strand is the first area of Act 1 and is"
                        + " connected to Lioneye's Watch\". Neither says the Strand can't be entered again; both agree with"
                        + " T:worldareas (r4 1_1_town Connections = [1_1_1, 1_1_2], r5 1_1_1 Connections = [1_1_town]),"
                        + " so there is no \"wiki disagrees\" line (the old \"no return\" reading was not in the wiki)");
            });
        }
    }
}
