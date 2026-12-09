package scenarios;

import Exile.actors.CharacterClass;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.Damageable;
import Exile.combat.Defences;
import Exile.combat.Modifier;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Stat;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.COMBAT_SOURCE;
import static scenarios.ScenarioSupport.clearForCombat;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 015-damage-path-hit-armour-stun:
// Monster attacks can miss the player, armour lowers physical hits, stun depends on the hit's share of life.
public final class Spec015DamagePathHitArmourStun {
    private Spec015DamagePathHitArmourStun() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("combat_hit_chance", CombatHitChance::new);
        registry.register("combat_armour", CombatArmour::new);
        registry.register("combat_stun", CombatStun::new);
    }

    // A Drowned that counts its blows: how many reached the player and rolled to hit, how
    // many landed, and the damage of those that landed (landBlow rolls the damage only then).
    static class CountingMonster extends Monster {
        private int swung;
        int landed;
        int missed;
        private double dealt;

        CountingMonster(long seed) {
            super(0, 0, seed);
        }

        @Override
        public boolean rollsToHit(Damageable target) {
            boolean hit = super.rollsToHit(target);
            swung++;
            if (hit) {
                landed++;
            } else {
                missed++;
            }
            return hit;
        }

        @Override
        public Damage rollHit() {
            Damage hit = super.rollHit();
            dealt += hit.physical() + hit.fire() + hit.cold() + hit.lightning();
            return hit;
        }
    }

    // AC1-AC3, AC6, AC7: the chance to hit from Defences.chanceToHit against the worked
    // values; 1 000 rolls of a real Drowned's attack (Monster.rollsToHit) on the player
    // with 200 evasion, and 1 000 rolls of the player's attack on a Drowned as ZoneScene
    // rolls it; then six Drowned fight the player (evasion 5000) for 300 updates. The shot
    // is the frame right after the first missed blow.
    static class CombatHitChance implements CaptureScenario {
        private static final String SHOT = "combat_hit_chance";
        private static final int SETUP = 30;
        private static final int RUN = 300;
        private final java.util.List<CountingMonster> drowned = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private double lifeStart;
        private double lifeLastUpdate;
        private int missesSeen;
        private int landedSeen;
        private int missesWithFlinch;
        private boolean shot;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == SETUP) {
                clearForCombat(zone);
                noteFormula(14, 15, 100);
                noteFormula(14, 67, 71.9);
                noteFormula(14, 200, 42.0);
                noteFormula(1, 5000, 5);
                simulate(player);
                setStat(player, Stat.EVASION, 5000);
                for (int i = 0; i < 6; i++) {
                    drowned.add(placeBeside(zone, player, new CountingMonster(100 + i), i * Math.PI / 3, 55));
                }
                lifeStart = player.getLife();
                lifeLastUpdate = lifeStart;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: six Drowned placed beside the player (accuracy %.0f each); player evasion %.0f, life %.1f / %d",
                        SHOT, drowned.get(0).getAccuracy(), player.getEvasion(), lifeStart, player.getMaximumLife()));
            } else if (updatesInZone > SETUP && updatesInZone <= SETUP + RUN) {
                // The time of the frame before this update (its update and draw).
                if (updatesInZone > SETUP + 1) {
                    frames.add(game.getLastFrameMillis());
                }
                int misses = 0;
                int landed = 0;
                for (CountingMonster monster : drowned) {
                    misses += monster.missed;
                    landed += monster.landed;
                }
                if (misses > missesSeen) {
                    boolean flinching = player.getState() == Creature.State.FLINCH;
                    if (flinching) {
                        missesWithFlinch++;
                    }
                    // The shot shows an update with misses only (no other blow landing too).
                    if (!shot && landed == landedSeen) {
                        shot = true;
                        FrameCapture.request(SHOT);
                        FrameCapture.note(String.format(java.util.Locale.ROOT,
                                "%s: miss = true at update %d: life %.1f before this update, %.1f after (unchanged = %b), "
                                        + "player state %s (flinch = %b)",
                                SHOT, updatesInZone, lifeLastUpdate, player.getLife(),
                                Math.abs(lifeLastUpdate - player.getLife()) < 1e-9, player.getState(), flinching));
                    }
                    missesSeen = misses;
                }
                landedSeen = landed;
                lifeLastUpdate = player.getLife();
            } else if (updatesInZone == SETUP + RUN + 1) {
                frames.add(game.getLastFrameMillis());
                noteRun(player);
                for (Monster monster : drowned) {
                    zone.getInstance().removeMonsterNow(monster);
                }
                player.getStats().removeSource(COMBAT_SOURCE);
            } else if (updatesInZone == SETUP + RUN + 3) {
                game.stop();
            }
        }

        private static void noteFormula(double accuracy, double evasion, double expectedPercent) {
            double chance = 100 * Defences.chanceToHit(accuracy, evasion);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "chanceToHit(accuracy %.0f, evasion %.0f) = %.2f %%, worked value %.1f %% -> equal = %b",
                    accuracy, evasion, chance, expectedPercent, Math.abs(chance - expectedPercent) <= 0.1));
        }

        private static void simulate(Player player) {
            setStat(player, Stat.EVASION, 200);
            Monster attacker = new Monster(0, 0, 41);
            int landed = 0;
            for (int i = 0; i < 1000; i++) {
                if (attacker.rollsToHit(player)) {
                    landed++;
                }
            }
            noteRate("1000 Drowned blows (Monster.rollsToHit, accuracy " + fmt(attacker.getAccuracy())
                    + ") on the player with evasion " + fmt(player.getEvasion()), landed,
                    Defences.chanceToHit(attacker.getAccuracy(), player.getEvasion()));
            player.getStats().removeSource(COMBAT_SOURCE);

            // The player's attack as ZoneScene.hits rolls it, with the player's real accuracy.
            Monster target = new Monster(0, 0, 12);
            double accuracy = player.getStats().get(Stat.ACCURACY);
            java.util.Random random = new java.util.Random(13);
            landed = 0;
            for (int i = 0; i < 1000; i++) {
                if (Defences.rolls(Defences.chanceToHit(accuracy, target.getEvasion()), random)) {
                    landed++;
                }
            }
            noteRate("1000 player attacks (accuracy " + fmt(accuracy) + ") on a level 1 Drowned (evasion "
                    + fmt(target.getEvasion()) + ")", landed, target.chanceToBeHit(accuracy));
        }

        // Also gives the spread a 1 000-roll rate has by chance alone (one standard deviation).
        private static void noteRate(String what, int landed, double chance) {
            double rate = landed / 10.0;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: rate = %.1f %%, formula = %.1f %%, within 2 = %b (one standard deviation of 1000 rolls: %.1f points)",
                    what, rate, 100 * chance, Math.abs(rate - 100 * chance) <= 2,
                    100 * Math.sqrt(chance * (1 - chance) / 1000)));
        }

        private static String fmt(double value) {
            return String.format(java.util.Locale.ROOT, "%.0f", value);
        }

        private void noteRun(Player player) {
            int swung = 0;
            int landed = 0;
            double dealt = 0;
            for (CountingMonster monster : drowned) {
                swung += monster.swung;
                landed += monster.landed;
                dealt += monster.dealt;
            }
            double lost = lifeStart - player.getLife();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: %d updates, evasion %.0f: blows swung (in reach, rolled) %d, landed %d (%.1f %% of swings, "
                            + "formula %.1f %%), landed <= swung = %b, at least one miss = %b%s",
                    SHOT, RUN, player.getEvasion(), swung, landed, swung == 0 ? 0 : 100.0 * landed / swung,
                    100 * Defences.chanceToHit(drowned.get(0).getAccuracy(), player.getEvasion()),
                    landed <= swung, landed < swung, swung >= 20 ? "" : " (fewer than 20 swung)"));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: life %.2f -> %.2f, lost %.2f; damage of the landed blows %.2f -> equal (within 0.01) = %b; "
                            + "misses while the player flinched %d (no flinch on a miss = %b)",
                    SHOT, lifeStart, player.getLife(), lost, dealt, Math.abs(lost - dealt) <= 0.01, missesWithFlinch,
                    missesWithFlinch == 0));
            double total = 0;
            double slowest = 0;
            for (double millis : frames) {
                total += millis;
                slowest = Math.max(slowest, millis);
            }
            double average = total / Math.max(1, frames.size());
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: frame time over %d frames: average %.2f ms (under 16.7 = %b), slowest %.2f ms (under 50 = %b)",
                    SHOT, frames.size(), average, average < 16.7, slowest, slowest < 50));
            FrameCapture.note(frameTimeSummary(SHOT + " frame time (update + draw)", frames));
        }
    }

    // AC4, AC6: armour from Defences.armourReduction, then a 10-damage physical hit and a
    // 10-damage fire hit on the player with 27 armour, through Player.takeHit. The shot is
    // right after the reduced hit, with a Drowned in reach and the life orb in view.
    static class CombatArmour implements CaptureScenario {
        private static final String SHOT = "combat_armour";
        private Monster drowned;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            java.util.Random random = new java.util.Random(21);
            if (updatesInZone == 30) {
                clearForCombat(zone);
                drowned = placeBeside(zone, player, new StandingMonster(0, 0, 22), 0, 60);
                noteReduction(27, 10, 35.1);
                noteReduction(0, 10, 0);
                noteReduction(1000, 5, 97.6);
                setStat(player, Stat.ARMOUR, 27);
                double before = player.getLife();
                player.takeHit(Damage.physical(10), random);
                double lost = before - player.getLife();
                FrameCapture.request(SHOT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: armour %.0f, 10 physical through Player.takeHit: life %.2f -> %.2f, reduced hit = %.2f "
                                + "(expected 6.49 -> %b), player state %s",
                        SHOT, player.getArmour(), before, player.getLife(), lost, Math.abs(lost - 6.49) <= 0.01,
                        player.getState()));
            } else if (updatesInZone == 32) {
                double resistance = Math.min(player.getStats().get(Stat.FIRE_RESISTANCE),
                        player.getStats().get(Stat.MAXIMUM_FIRE_RESISTANCE));
                double expected = 10 * (1 - resistance / 100);
                double before = player.getLife();
                player.takeHit(new Damage(0, 10, 0, 0), random);
                double lost = before - player.getLife();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: armour %.0f, 10 fire through Player.takeHit: life %.2f -> %.2f, lost %.2f = 10 x (1 - %.0f %% "
                                + "fire resistance) = %.2f, unchanged by armour = %b",
                        SHOT, player.getArmour(), before, player.getLife(), lost, resistance, expected,
                        Math.abs(lost - expected) <= 0.01));
            } else if (updatesInZone == 34) {
                player.getStats().removeSource(COMBAT_SOURCE);
                zone.getInstance().removeMonsterNow(drowned);
                game.stop();
            }
        }

        private static void noteReduction(double armour, double damage, double expectedPercent) {
            double reduction = 100 * Defences.armourReduction(armour, damage);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "armourReduction(armour %.0f, damage %.0f) = %.2f %%, expected %.1f %% -> equal = %b",
                    armour, damage, reduction, expectedPercent, Math.abs(reduction - expectedPercent) <= 0.1));
        }
    }

    // AC5, AC6: stun counts of 1 000 hits of each size on a fresh Player and a fresh Drowned,
    // both with 100 maximum life (life and pose reset after each hit), through their own
    // takeHit. Then a Drowned in reach takes half its life through ZoneScene's hit path and
    // is shot in its flinch pose.
    static class CombatStun implements CaptureScenario {
        private static final String SHOT = "combat_stun";
        private static final double[] HITS = {5, 15, 50, 10, 20};
        private Monster drowned;
        private int shotAt = -1;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == 30) {
                clearForCombat(zone);
                Player fresh = new Player(CharacterClass.MARAUDER, 0, 0);
                // Its sheets (the flinch's too) are the game's player's, already loaded.
                fresh.load(player.getLight());
                fresh.getStats().add(Modifier.flat(Stat.MAXIMUM_LIFE, 100 - fresh.getMaximumLife(), COMBAT_SOURCE));
                fresh.respawn(0, 0);
                Monster monster = new Monster(0, 0, 31);
                zone.prepare(monster);
                monster.setMaximumLife(100);
                monster.refillLife();
                java.util.Random random = new java.util.Random(32);
                boolean holds = true;
                for (double hit : HITS) {
                    int playerStuns = 0;
                    int monsterStuns = 0;
                    for (int i = 0; i < 1000; i++) {
                        fresh.takeHit(Damage.physical(hit), random);
                        if (fresh.getState() == Creature.State.FLINCH) {
                            playerStuns++;
                        }
                        fresh.setState(Creature.State.IDLE);
                        fresh.respawn(0, 0);
                        monster.takeHit(Damage.physical(hit), random);
                        if (monster.getState() == Creature.State.FLINCH) {
                            monsterStuns++;
                        }
                        monster.setState(Creature.State.IDLE);
                        monster.refillLife();
                    }
                    boolean expected = expected(hit, playerStuns) && expected(hit, monsterStuns);
                    holds &= expected;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: 1000 hits of %.0f life on 100 maximum life (stunChance %.0f %%): player stunned %d, "
                                    + "monster stunned %d -> as expected (%s) = %b",
                            SHOT, hit, 100 * Defences.stunChance(hit, 100), playerStuns, monsterStuns, rule(hit), expected));
                }
                FrameCapture.note(SHOT + ": player maximum life " + fresh.getMaximumLife() + ", monster maximum life "
                        + fmt(monster.getMaximumLife()) + "; old fixed shares removed = " + holds);

                drowned = placeBeside(zone, player, new StandingMonster(0, 0, 33), 0, 60);
                drowned.face(Engine.Facing.LEFT);
            } else if (updatesInZone == 34) {
                double before = drowned.getLife();
                double hit = drowned.getMaximumLife() / 2;
                zone.strike(drowned, Damage.physical(hit));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: Drowned (maximum life %.0f) hit for %.1f through ZoneScene's hit path: life %.1f -> %.1f, "
                                + "stunChance %.0f %%, state %s",
                        SHOT, drowned.getMaximumLife(), hit, before, drowned.getLife(),
                        100 * Defences.stunChance(drowned.afterDefences(Damage.physical(hit)), drowned.getMaximumLife()),
                        drowned.getState()));
                shotAt = updatesInZone + 8;
            } else if (updatesInZone == shotAt) {
                FrameCapture.request(SHOT);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: stunned = %b (state %s, update %d of a %d-update flinch)",
                        SHOT, drowned.getState() == Creature.State.FLINCH, drowned.getState(), drowned.getStateUpdates(),
                        drowned.getStateDuration(Creature.State.FLINCH)));
            } else if (shotAt > 0 && updatesInZone == shotAt + 2) {
                zone.getInstance().removeMonsterNow(drowned);
                game.stop();
            }
        }

        // 5 life (10 %) never stuns, 15 (30 %) stuns 240 to 360 times, 50 (100 %) always;
        // 10 (20 %) never, 20 (40 %) some but not every time.
        private static boolean expected(double hit, int stuns) {
            if (hit == 5 || hit == 10) {
                return stuns == 0;
            }
            if (hit == 15) {
                return stuns >= 240 && stuns <= 360;
            }
            if (hit == 50) {
                return stuns == 1000;
            }
            return stuns > 0 && stuns < 1000;
        }

        private static String rule(double hit) {
            if (hit == 5 || hit == 10) {
                return "0";
            }
            if (hit == 15) {
                return "240 to 360";
            }
            if (hit == 50) {
                return "1000";
            }
            return "between 1 and 999";
        }

        private static String fmt(double value) {
            return String.format(java.util.Locale.ROOT, "%.0f", value);
        }
    }
}
