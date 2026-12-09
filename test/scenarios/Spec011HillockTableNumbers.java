package scenarios;

import Exile.world.AreaInstance;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.actors.Hillock;
import Exile.actors.Monster;
import Exile.actors.MonsterStats;
import Exile.actors.Player;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// The capture scenarios of spec 011-hillock-table-numbers:
// Hillock's life, damage, experience and attack time come from the game tables, and the sword pull-out refills his life.
public final class Spec011HillockTableNumbers {
    private Spec011HillockTableNumbers() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("hillock_values", HillockValues::new);
    }

    // Hillock's numbers from the tables and his sword phase. Hillocks of level 1 and 3 are
    // built outside the zone's list and logged, 1000 hits rolled. Then the zone's own Hillock
    // and the monsters near the player are taken away and a new Hillock is put 300 px right
    // of the player (who stands still and gets his life back after each blow) at 55% life:
    // 6 swings timed, life to 45% (the extract), 3 test hits in its first second, the end of
    // the extract, 6 sword swings timed, below half life again (no second extract), the kill.
    static class HillockValues implements CaptureScenario {
        private static final int SET_UP = 30;
        private static final int SWINGS = 6;
        private static final double CLEAR_AROUND = 1300;
        private static final double TEST_HIT = 20;
        private static final int HITS_FROM = 15;
        private static final int GIVE_UP = 3000;

        private enum Phase { BEFORE, SWINGS_BEFORE, WAIT_EXTRACT, EXTRACT, WAIT_SWORD, SWINGS_AFTER, AGAIN, KILL, DONE }

        private Phase phase = Phase.BEFORE;
        private Hillock hillock;
        private int phaseStart;
        private Creature.State lastState;
        private int lastStateUpdates;
        private final java.util.List<Integer> swingStarts = new java.util.ArrayList<>();
        private double lifeBeforeHits;
        private int ignoredBeforeHits;
        private int extractStart;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone < SET_UP) {
                return;
            }
            if (updatesInZone == SET_UP) {
                noteBuilt(1, 316, 8.57, 165);
                noteBuilt(3, 445, 10.58, -1);
                noteRolls();
                setUp(zone, player);
                phaseStart = updatesInZone;
                return;
            }
            // The player stands still and can't die: his life comes back after each blow.
            if (player.getLife() < player.getMaximumLife()) {
                player.respawn(player.getFeetX(), player.getFeetY());
            }
            boolean swingStarted = hillock.getState() == Creature.State.ATTACK
                    && (lastState != Creature.State.ATTACK || hillock.getStateUpdates() < lastStateUpdates);
            lastState = hillock.getState();
            lastStateUpdates = hillock.getStateUpdates();
            int inPhase = updatesInZone - phaseStart;
            if (updatesInZone > GIVE_UP && phase != Phase.DONE) {
                FrameCapture.note("hillock_values: gave up in phase " + phase + " at update " + updatesInZone + "  <-- WRONG");
                phase = Phase.DONE;
                game.stop();
                return;
            }
            switch (phase) {
                case BEFORE -> {
                    if (inPhase == 10) {
                        FrameCapture.request("hillock_before");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_before: life %.1f / %.0f (%.1f%%), %.0f px from the player, state %s, sword %b",
                                hillock.getLife(), hillock.getMaximumLife(), 100 * hillock.getLife() / hillock.getMaximumLife(),
                                distance(hillock, player), hillock.getState(), hillock.hasSword()));
                        noteBar(zone, "hillock_before");
                        next(Phase.SWINGS_BEFORE, updatesInZone);
                    }
                }
                case SWINGS_BEFORE -> {
                    if (swingStarted) {
                        swingStarts.add(updatesInZone);
                    }
                    // 7 starts give 6 intervals; his life is lowered between two swings.
                    if (swingStarts.size() > SWINGS && hillock.getState() != Creature.State.ATTACK) {
                        noteIntervals("before the sword (unarmed)", 1650);
                        setLife(hillock, hillock.getMaximumLife() * 0.45);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_values: life lowered to %.1f / %.0f (45%%)", hillock.getLife(), hillock.getMaximumLife()));
                        next(Phase.WAIT_EXTRACT, updatesInZone);
                    }
                }
                case WAIT_EXTRACT -> {
                    if (hillock.isExtracting()) {
                        extractStart = updatesInZone;
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_values: extract started %d updates after the life was lowered; life when it starts "
                                        + "%.1f / %.0f (%.1f%%, <= 50%% = %b)", inPhase, hillock.getLife(), hillock.getMaximumLife(),
                                100 * hillock.getLife() / hillock.getMaximumLife(),
                                hillock.getLife() <= hillock.getMaximumLife() * 0.5));
                        lifeBeforeHits = hillock.getLife();
                        ignoredBeforeHits = hillock.getHitsIgnored();
                        next(Phase.EXTRACT, updatesInZone);
                    }
                }
                case EXTRACT -> {
                    if (inPhase >= HITS_FROM && inPhase < HITS_FROM + 3) {
                        zone.strike(hillock, Damage.physical(TEST_HIT));
                    }
                    if (inPhase == HITS_FROM + 2) {
                        double taken = lifeBeforeHits - hillock.getLife();
                        int ignored = hillock.getHitsIgnored() - ignoredBeforeHits;
                        FrameCapture.request("hillock_extract");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_extract: 3 test hits of %.0f at updates %d-%d of the extract (first %d updates = 1 s"
                                        + " unhurtable): damage taken during the first second of the extract = %.1f; hits ignored = %d;"
                                        + " life %.1f / %.0f; still extracting %b, state %s (the game draws no damage numbers)",
                                TEST_HIT, HITS_FROM, HITS_FROM + 2, 60, taken, ignored, hillock.getLife(),
                                hillock.getMaximumLife(), hillock.isExtracting(), hillock.getState()));
                        noteBar(zone, "hillock_extract");
                        next(Phase.WAIT_SWORD, updatesInZone);
                    }
                }
                case WAIT_SWORD -> {
                    if (hillock.getStateUpdates() == 61 && hillock.isExtracting()) {
                        FrameCapture.note("hillock_values: 1 s into the extract, unhurtable now = " + hillock.isUnhurtable());
                    }
                    if (hillock.hasSword()) {
                        FrameCapture.request("hillock_after");
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_after: extract over after %d updates (%.0f ms, CastTime 3000); life right after the "
                                        + "extract = %.1f / %.0f (%.0f%%), sword %b, state %s",
                                updatesInZone - extractStart, (updatesInZone - extractStart) * 1000.0 / 60, hillock.getLife(),
                                hillock.getMaximumLife(), 100 * hillock.getLife() / hillock.getMaximumLife(),
                                hillock.hasSword(), hillock.getState()));
                        noteBar(zone, "hillock_after");
                        swingStarts.clear();
                        next(Phase.SWINGS_AFTER, updatesInZone);
                    }
                }
                case SWINGS_AFTER -> {
                    if (swingStarted) {
                        swingStarts.add(updatesInZone);
                    }
                    if (swingStarts.size() > SWINGS && hillock.getState() != Creature.State.ATTACK) {
                        noteIntervals("with the sword", 1320);
                        setLife(hillock, hillock.getMaximumLife() * 0.4);
                        next(Phase.AGAIN, updatesInZone);
                    }
                }
                case AGAIN -> {
                    if (inPhase == 60) {
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "hillock_values: life lowered to %.1f / %.0f (40%%) after the sword, 60 updates later: "
                                        + "extracts = %d (expected 1), extracting now %b, state %s",
                                hillock.getLife(), hillock.getMaximumLife(), hillock.getExtracts(), hillock.isExtracting(),
                                hillock.getState()));
                        next(Phase.KILL, updatesInZone);
                    }
                }
                case KILL -> {
                    long before = player.getExperience();
                    zone.strike(hillock, Damage.physical(1e6));
                    long gained = player.getExperience() - before;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "hillock_values: killed through the player's hit path, dead = %b; experience gained = %d "
                                    + "(player level %d before; Hillock's experience %.0f, expected 165)",
                            hillock.isDead(), gained, player.getLevel(), hillock.getExperience()));
                    phase = Phase.DONE;
                    game.stop();
                }
                default -> {
                }
            }
        }

        private void next(Phase phase, int updatesInZone) {
            this.phase = phase;
            phaseStart = updatesInZone;
        }

        // The zone's Hillock and the monsters near the player go; a new Hillock comes in view.
        private void setUp(ZoneScene zone, Player player) {
            AreaInstance instance = zone.getInstance();
            java.util.List<Monster> setAside = new java.util.ArrayList<>();
            for (Monster monster : instance.getMonsters()) {
                if (monster.isUnique() || distance(monster, player) < CLEAR_AROUND) {
                    setAside.add(monster);
                }
            }
            for (Monster monster : setAside) {
                instance.removeMonsterNow(monster);
            }
            hillock = new Hillock(player.getFeetX() + 300, player.getFeetY(), 7, instance.getArea().getLevel());
            zone.prepare(hillock);
            hillock.face(Engine.Facing.LEFT);
            instance.addMonsterNow(hillock);
            setLife(hillock, hillock.getMaximumLife() * 0.55);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock_values set-up: area %s level %d, %d monsters set aside (the zone's Hillock among them); "
                            + "Hillock placed 300 px right of the player, life set to %.1f / %.0f (55%%)",
                    instance.getArea().getName(), instance.getArea().getLevel(), setAside.size(), hillock.getLife(),
                    hillock.getMaximumLife()));
        }

        // AC1 / AC2: a Hillock of a level against the numbers the spec works out by hand.
        private void noteBuilt(int level, double expectedLife, double expectedMean, double expectedExperience) {
            Hillock built = new Hillock(0, 0, 1, level);
            MonsterStats stats = MonsterStats.unique("Hillock", level);
            MonsterStats.Level row = MonsterStats.level(level);
            MonsterStats.UniqueBonus bonus = MonsterStats.uniqueBonus();
            double mean = stats.meanHitAfterRarity();
            String experience = expectedExperience < 0 ? String.format(java.util.Locale.ROOT, "experience %.0f",
                    built.getExperience()) : String.format(java.util.Locale.ROOT, "experience %.0f (expected %.0f = 20 x 1.5 x 5.5) -> %b",
                    built.getExperience(), expectedExperience, built.getExperience() == expectedExperience);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock level %d: maximum life %.0f = round(%.0f x %.2f x %.2f = %.2f) (expected %.0f) -> %b; "
                            + "hit range %.3f to %.3f (rolled to a tenth %.1f to %.1f), mean %.3f = %.2f x %.2f x %.2f"
                            + " (expected %.2f) -> %b, spread +/- %.0f%%; %s; attack time %.0f ms (%d updates)",
                    level, built.getMaximumLife(), row.life(), stats.kind().lifePercent() / 100, 1 + bonus.lifeFinal() / 100,
                    stats.baseLife() * stats.lifeFactor(), expectedLife, built.getMaximumLife() == expectedLife,
                    stats.minHitAfterRarity(), stats.maxHitAfterRarity(),
                    MonsterStats.roundHit(stats.minHitAfterRarity()), MonsterStats.roundHit(stats.maxHitAfterRarity()),
                    mean, row.damage(), stats.kind().damagePercent() / 100, 1 + bonus.damageFinal() / 100,
                    expectedMean, Math.abs(mean - expectedMean) < 0.005, stats.kind().damageSpread(), experience,
                    built.getAttackRestUpdates() * 1000.0 / 60, built.getAttackRestUpdates()));
        }

        // AC3: 1000 hits of a level 1 Hillock, through the same roll as his blows.
        private void noteRolls() {
            Hillock built = new Hillock(0, 0, 11, 1);
            MonsterStats stats = MonsterStats.unique("Hillock", 1);
            double low = MonsterStats.roundHit(stats.minHitAfterRarity());
            double high = MonsterStats.roundHit(stats.maxHitAfterRarity());
            double lowest = Double.MAX_VALUE;
            double highest = 0;
            double total = 0;
            for (int i = 0; i < 1000; i++) {
                double hit = built.rollHit().physical();
                lowest = Math.min(lowest, hit);
                highest = Math.max(highest, hit);
                total += hit;
            }
            double mean = total / 1000;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock level 1, 1000 rolled hits: lowest %.1f (>= low end %.1f) -> %b; highest %.1f (<= high end %.1f) -> %b;"
                            + " mean %.3f (within 0.15 of 8.57) -> %b",
                    lowest, low, lowest >= low, highest, high, highest <= high, mean, Math.abs(mean - 8.57) <= 0.15));
        }

        // AC5: the time from one swing start to the next.
        private void noteIntervals(String when, double expectedMillis) {
            StringBuilder list = new StringBuilder();
            double total = 0;
            for (int i = 1; i < swingStarts.size(); i++) {
                double millis = (swingStarts.get(i) - swingStarts.get(i - 1)) * 1000.0 / 60;
                total += millis;
                list.append(i == 1 ? "" : ", ").append(Math.round(millis));
            }
            double average = total / (swingStarts.size() - 1);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "hillock swings %s: %d intervals [%s] ms, average %.1f ms (expected %.0f +/- 100) -> %b",
                    when, swingStarts.size() - 1, list, average, expectedMillis, Math.abs(average - expectedMillis) <= 100));
        }

        // How much of the boss bar is red in the shot.
        private void noteBar(ZoneScene zone, String shot) {
            int fill = zone.getHud().bossBarFill(hillock);
            int width = zone.getHud().bossBarWidth();
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: boss bar red part %d of %d px (%.1f%%)",
                    shot, fill, width, 100.0 * fill / width));
        }

        private static double distance(Monster monster, Player player) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // Takes life away down to a value, without the flinch a big hit plays.
        private static void setLife(Monster monster, double life) {
            monster.takeDamage(monster.getLife() - life);
            monster.setState(Creature.State.IDLE);
        }
    }
}
