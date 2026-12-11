package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Creature;
import Exile.actors.Monster;
import Exile.actors.MonsterStats;
import Exile.actors.Npc;
import Exile.actors.Player;
import Exile.actors.SavageCrab;
import Exile.combat.Damage;
import Exile.combat.Stat;
import Exile.items.Rarity;
import Exile.world.PathFinder;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.TreeSet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.setStat;
import static scenarios.Spec134KelpShoreCrabMonsters.shownSheet;

// The capture scenarios of spec 133-savage-crab-monster: the Savage Crab of The Coast (T:monstervarieties r4607
// small, r4614 medium, r4621 large) as a monster with its own numbers per size, shown on The Twilight Strand at
// level 2.
public final class Spec133SavageCrabMonster {
    private static final int COAST_LEVEL = 2;

    private Spec133SavageCrabMonster() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("savage_crab_stats", SavageCrabStats::new);
        registry.register("savage_crab_fight", SavageCrabFight::new);
    }

    // AC1 to AC4: the kind lines, the level 2 numbers, the hits, and one crab of each size built at level 2.
    static class SavageCrabStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                logKinds();
                logLevelTwo();
                logHits();
                logRolls();
                logObjects();
                FrameCapture.request("savage_crab_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // AC1: the three new kind lines, and the two Drowned lines.
        private void logKinds() {
            List<String> keys = new ArrayList<>();
            for (SavageCrab.Size size : SavageCrab.Size.values()) {
                keys.add(size.kind());
            }
            keys.add(Monster.KIND);
            keys.add("Drowned of the Coast");
            for (String key : keys) {
                MonsterStats.Kind kind = MonsterStats.of(key, 1, Rarity.NORMAL).kind();
                FrameCapture.note(String.format(Locale.ROOT, "AC1: kind \"%s\": variety %s, life %.0f, damage %.0f, "
                                + "experience %.0f, attack %d, movement %.0f, reach %.0f, type %s, spread %.0f, accuracy "
                                + "%.0f, armour %.0f, evasion %.0f, shown name \"%s\"",
                        kind.name(), kind.variety(), kind.lifePercent(), kind.damagePercent(), kind.experiencePercent(),
                        kind.attackTime(), kind.movementSpeed(), kind.attackDistance(), kind.type(), kind.damageSpread(),
                        kind.accuracy(), kind.armour(), kind.evasion(), kind.shownName()));
            }
        }

        // AC2: each size at level 2 per rarity, before modifiers.
        private void logLevelTwo() {
            for (SavageCrab.Size size : SavageCrab.Size.values()) {
                for (Rarity rarity : new Rarity[]{Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE}) {
                    MonsterStats stats = MonsterStats.of(size.kind(), COAST_LEVEL, rarity);
                    FrameCapture.note(String.format(Locale.ROOT, "AC2: %s level 2 %s: maximum life %.0f, experience "
                                    + "%.0f, attack time %.1f ms = %d updates, accuracy %.1f, armour %.1f, evasion %.1f",
                            size.kind(), rarity, stats.maximumLife(), stats.experience(), stats.attackTimeMillis(),
                            stats.attackTimeUpdates(), stats.accuracy(), stats.armour(), stats.evasion()));
                }
            }
        }

        // AC3: the base hit and the normal range at level 2.
        private void logHits() {
            for (SavageCrab.Size size : SavageCrab.Size.values()) {
                MonsterStats stats = MonsterStats.of(size.kind(), COAST_LEVEL, Rarity.NORMAL);
                FrameCapture.note(String.format(Locale.ROOT, "AC3: %s level 2 normal: base hit %.2f, range %.2f-%.2f",
                        size.kind(), stats.baseHit(), stats.minHit(), stats.maxHit()));
            }
        }

        // AC3: 200 hits of a normal level 2 medium crab.
        private void logRolls() {
            SavageCrab roller = new SavageCrab(0, 0, 1330, COAST_LEVEL, SavageCrab.Size.MEDIUM);
            double smallest = Double.MAX_VALUE;
            double largest = 0;
            double total = 0;
            for (int i = 0; i < 200; i++) {
                double hit = roller.rollHit().physical();
                smallest = Math.min(smallest, hit);
                largest = Math.max(largest, hit);
                total += hit;
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC3: 200 rolled hits of a normal level 2 medium crab (kind "
                    + "\"%s\"): smallest %.1f, largest %.1f, mean %.3f", roller.getKind().name(), smallest, largest,
                    total / 200));
        }

        // AC4: one crab of each size built at level 2 (not placed).
        private void logObjects() {
            for (SavageCrab.Size size : SavageCrab.Size.values()) {
                SavageCrab made = new SavageCrab(0, 0, 1331 + size.ordinal(), COAST_LEVEL, size);
                FrameCapture.note(String.format(Locale.ROOT, "AC4: %s: getName() \"%s\", kind key \"%s\", walk sheet %s, "
                                + "speed %.3f px per update, attackReach %.1f, hitReach %.1f, hitMoment %.3f, evasion %.1f, "
                                + "armour %.1f, accuracy %.1f, maximum life %.0f, experience %.0f, attack time %d updates",
                        size, made.getName(), made.getKind().name(), size.sheet(Creature.State.WALK), made.getSpeed(),
                        made.getAttackReach(), made.getHitReach(), made.getHitMoment(), made.getEvasion(),
                        made.getArmour(), made.getAccuracy(), made.getMaximumLife(), made.getExperience(),
                        made.getAttackRestUpdates()));
            }
        }
    }

    // AC5 to AC8 on The Twilight Strand: each size in turn walks to the standing Marauder, swings three times and is
    // killed; then 9 crabs (3 of each size) chase and swing at him for 300 updates.
    static class SavageCrabFight implements CaptureScenario {
        private static final String NAME = "savage_crab_fight";
        private static final double START_DISTANCE = 475;
        private static final double STRIP = 520;
        private static final int WALK_FROM = 3;
        private static final int WALK_UPDATES = 20;
        private static final int SWINGS = 3;
        private static final int CROWD_SIZE = 9;
        private static final int CROWD_UPDATES = 300;

        private enum Phase { WALK, SWING, DEATH, CROWD, DONE }

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private PathFinder paths;
        private double stripX;
        private double stripY;
        private Phase phase;
        private int sizeIndex;
        private SavageCrab crab;
        private int phaseUpdates;
        private int refills;
        // WALK
        private double[] lastFeet;
        private final List<Double> steps = new ArrayList<>();
        private final TreeSet<String> walkSheets = new TreeSet<>();
        private boolean walkShot;
        // SWING
        private boolean wasAttacking;
        private int swings;
        private int swingStart = -1;
        private int blowsSeen;
        private boolean attackShot;
        // DEATH
        private long experienceBefore;
        // CROWD
        private final List<SavageCrab> crowd = new ArrayList<>();
        private final List<Double> frames = new ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null || updatesInZone < 30) {
                return;
            }
            if (zone == null) {
                this.game = game;
                zone = current;
                player = game.getPlayer();
                paths = PathFinder.load(zone.getInstance().getMap(), zone.ground);
                setUp();
                return;
            }
            phaseUpdates++;
            switch (phase) {
                case WALK -> walk();
                case SWING -> swing();
                case DEATH -> death();
                case CROWD -> crowd();
                case DONE -> game.stop();
            }
            // Test only: the Marauder never dies.
            if (player.getLife() < player.getMaximumLife()) {
                refills++;
            }
            player.refillInTown();
        }

        private void setUp() {
            FrameCapture.allowFrames(5000);
            zone.getInstance().removeMonstersNowIf(monster -> true);
            findStrip();
            player.placeAt(stripX, stripY);
            player.stop();
            zone.walkTo(stripX, stripY);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            game.getMouse().placeAt(160, 900);
            // Test only: no armour and no evasion, so every blow lands and the life it takes is its rolled hit.
            setStat(player, Stat.ARMOUR, 0);
            setStat(player, Stat.EVASION, 0);
            FrameCapture.note(String.format(Locale.ROOT, "%s: the player (%s, level %d, maximum life %d) stands at "
                            + "(%.0f, %.0f); armour %.0f and evasion %.0f set for the test so every blow lands and its "
                            + "life lost is the rolled hit; his life is refilled each update (refillInTown)", NAME,
                    player.getCharacterClass(), player.getLevel(), player.getMaximumLife(), player.getFeetX(),
                    player.getFeetY(), player.getArmour(), player.getEvasion()));
            startCrab(0);
        }

        private SavageCrab.Size size() {
            return SavageCrab.Size.values()[sizeIndex];
        }

        private String label() {
            return size().kind();
        }

        private void startCrab(int index) {
            sizeIndex = index;
            crab = new SavageCrab(stripX + START_DISTANCE, stripY, 1334 + index, COAST_LEVEL, size());
            zone.prepare(crab);
            crab.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(crab);
            lastFeet = null;
            steps.clear();
            walkSheets.clear();
            wasAttacking = false;
            swings = 0;
            swingStart = -1;
            blowsSeen = 0;
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s (normal, level %d) placed at (%.0f, %.0f), %.1f px "
                            + "from the Marauder, open ground %b, PathFinder.isClear to him %b", NAME, label(),
                    crab.getLevel(), crab.getFeetX(), crab.getFeetY(), distance(), zone.isOpenGround(crab.getFeetX(),
                            crab.getFeetY()), paths.isClear(crab.getFeetX(), crab.getFeetY(), player.getFeetX(),
                            player.getFeetY())));
            next(Phase.WALK);
        }

        private void next(Phase to) {
            phase = to;
            phaseUpdates = 0;
        }

        // AC5: 20 steps from its 3rd update in the WALK state.
        private void walk() {
            if (crab.getState() == Creature.State.WALK && crab.getStateUpdates() >= WALK_FROM
                    && steps.size() < WALK_UPDATES) {
                double[] feet = {crab.getFeetX(), crab.getFeetY()};
                if (lastFeet != null) {
                    steps.add(Math.hypot(feet[0] - lastFeet[0], feet[1] - lastFeet[1]));
                    walkSheets.add(shownSheet(crab));
                }
                lastFeet = feet;
            }
            shootWalk();
            if (steps.size() == WALK_UPDATES) {
                double smallest = Double.MAX_VALUE;
                double largest = 0;
                double total = 0;
                StringBuilder each = new StringBuilder();
                for (double step : steps) {
                    smallest = Math.min(smallest, step);
                    largest = Math.max(largest, step);
                    total += step;
                    each.append(String.format(Locale.ROOT, " %.2f", step));
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s walked per update over %d updates from its "
                                + "%drd WALK update:%s; smallest %.2f, largest %.2f, mean %.2f (getSpeed %.3f); sheets "
                                + "shown %s", NAME, label(), steps.size(), WALK_FROM, each, smallest, largest,
                        total / steps.size(), crab.getSpeed(), walkSheets));
                next(Phase.SWING);
            } else if (phaseUpdates > 600) {
                FrameCapture.note(NAME + ": AC5 " + label() + " did not walk 20 updates (state " + crab.getState() + ")");
                next(Phase.SWING);
            }
        }

        // AC5: the medium crab walking, once on the bare sand in front of the Marauder (200 px from him).
        private void shootWalk() {
            if (!walkShot && size() == SavageCrab.Size.MEDIUM && crab.getState() == Creature.State.WALK
                    && distance() <= 200) {
                walkShot = true;
                FrameCapture.request("savage_crab_walk");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 shot savage_crab_walk.png: the medium crab %.1f px "
                                + "from the Marauder, state %s, facing %s, sheet %s", NAME, distance(), crab.getState(),
                        crab.getFacing(), shownSheet(crab)));
            }
        }

        // AC6: three swings: the distance at each start, the updates to its blow and between starts, its hit.
        private void swing() {
            shootWalk();
            boolean attacking = crab.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking && swings < SWINGS) {
                swings++;
                int between = swingStart < 0 ? -1 : phaseUpdates - swingStart;
                swingStart = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s swing %d starts at %.1f px (attackReach %.1f), "
                                + "updates since the last swing start %s, sheet %s", NAME, label(), swings, distance(),
                        crab.getAttackReach(), between < 0 ? "-" : String.valueOf(between), shownSheet(crab)));
                if (size() == SavageCrab.Size.LARGE && swings == 2) {
                    pointAt(game, zone, crab);
                }
            }
            wasAttacking = attacking;
            if (crab.getBlowCount() > blowsSeen) {
                blowsSeen = crab.getBlowCount();
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s swing %d blow %d updates after its start "
                                + "(hitMoment %.3f), rolled hit %.1f (life the Marauder lost, %.3f), sheet %s", NAME,
                        label(), swings, phaseUpdates - swingStart, crab.getHitMoment(), player.getLastHitLifeLost(),
                        player.getLastHitLifeLost(), shownSheet(crab)));
            }
            if (!attackShot && size() == SavageCrab.Size.LARGE && swings == 2 && attacking
                    && phaseUpdates - swingStart == 30) {
                attackShot = true;
                FrameCapture.request("savage_crab_attack");
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot savage_crab_attack.png: the large crab in "
                                + "swing 2 (%d updates in), %.1f px from the Marauder, sheet %s; mouse at %d,%d on it = %b, "
                                + "plate shows \"%s\"", NAME, phaseUpdates - swingStart, distance(), shownSheet(crab),
                        game.getMouse().getX(), game.getMouse().getY(), hovered == crab,
                        hovered == null ? "-" : hovered.getName()));
            }
            if (swings == SWINGS && blowsSeen >= SWINGS && !attacking) {
                game.getMouse().placeAt(160, 900);
                kill();
            } else if (phaseUpdates > 900) {
                FrameCapture.note(NAME + ": AC6 " + label() + " made only " + swings + " swings");
                kill();
            }
        }

        // AC7: hits through the player's damage path (ZoneScene.strike) until it dies.
        private void kill() {
            experienceBefore = player.getExperience();
            if (size() == SavageCrab.Size.MEDIUM) {
                // Test only: no loot, so a drop's label doesn't cover its body on savage_crab_dead.png.
                crab.setDropsNothing(true);
            }
            int hits = 0;
            while (!crab.isDead() && hits < 40) {
                zone.strike(crab, Damage.physical(10));
                hits++;
            }
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s killed by %d hits of 10 (ZoneScene.strike): "
                    + "state %s, sheet %s", NAME, label(), hits, crab.getState(), shownSheet(crab)));
            next(Phase.DEATH);
        }

        private void death() {
            int end = crab.getStateDuration(Creature.State.DEATH);
            if (phaseUpdates == end + 30) {
                if (size() == SavageCrab.Size.MEDIUM) {
                    FrameCapture.request("savage_crab_dead");
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s %d updates after its death sheet's end (%d "
                                + "updates): state %s, sheet %s, frame shown %d of %d, still in the zone %b; experience "
                                + "the level %d Marauder gained %d (%d -> %d)", NAME, label(), phaseUpdates - end, end,
                        crab.getState(), shownSheet(crab), crab.getCurrentFrame(),
                        crab.getFrameCount(Creature.State.DEATH), zone.getInstance().getMonsters().contains(crab),
                        player.getLevel(), player.getExperience() - experienceBefore, experienceBefore,
                        player.getExperience()));
            } else if (phaseUpdates == end + 32) {
                zone.getInstance().removeMonsterNow(crab);
                if (sizeIndex + 1 < SavageCrab.Size.values().length) {
                    startCrab(sizeIndex + 1);
                } else {
                    startCrowd();
                }
            }
        }

        // AC8: 9 crabs (3 of each size) on the sand 150 to 470 px from the Marauder.
        private void startCrowd() {
            for (int i = 0; i < CROWD_SIZE; i++) {
                SavageCrab.Size size = SavageCrab.Size.values()[i % 3];
                SavageCrab one = new SavageCrab(0, 0, 1340 + i, COAST_LEVEL, size);
                placeBeside(zone, player, one, 0, 150 + 40 * i);
                crowd.add(one);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 %s at %.0f px, open ground %b", NAME, size.kind(),
                        Math.hypot(one.getFeetX() - player.getFeetX(), one.getFeetY() - player.getFeetY()),
                        zone.isOpenGround(one.getFeetX(), one.getFeetY())));
            }
            next(Phase.CROWD);
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            if (phaseUpdates == CROWD_UPDATES) {
                int swinging = 0;
                for (SavageCrab one : crowd) {
                    swinging += one.getBlowCount() > 0 ? 1 : 0;
                }
                FrameCapture.request("savage_crab_crowd");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 %d crabs for %d updates: %d of %d landed a blow",
                        NAME, CROWD_SIZE, CROWD_UPDATES, swinging, CROWD_SIZE));
                FrameCapture.note(frameTimeSummary(NAME + ": AC8 9 crabs", frames));
                FrameCapture.note(frameLimits(NAME + ": AC8", frames));
                FrameCapture.note(NAME + ": AC6 the Marauder's life was refilled each update; updates it was below "
                        + "its maximum before the refill: " + refills);
                next(Phase.DONE);
            }
        }

        private double distance() {
            return Math.hypot(crab.getFeetX() - player.getFeetX(), crab.getFeetY() - player.getFeetY());
        }

        // Open ground for the player and STRIP px to his right (a band 60 px high), away from the NPCs: the nearest
        // such spot around his start.
        private void findStrip() {
            double x0 = player.getFeetX();
            double y0 = player.getFeetY();
            for (int ring = 0; ring <= 3000; ring += 40) {
                for (int step = 0; step < Math.max(1, ring / 10); step++) {
                    double angle = 2 * Math.PI * step / Math.max(1, ring / 10);
                    double x = x0 + Math.cos(angle) * ring;
                    double y = y0 + Math.sin(angle) * ring;
                    if (stripIsOpen(x, y)) {
                        stripX = x;
                        stripY = y;
                        return;
                    }
                }
            }
            throw new IllegalStateException("No open strip for the crabs");
        }

        private boolean stripIsOpen(double x, double y) {
            for (Npc npc : zone.getNpcs()) {
                if (Math.hypot(npc.getFeetX() - (x + STRIP / 2), npc.getFeetY() - y) < STRIP / 2 + 300) {
                    return false;
                }
            }
            for (double dx = -40; dx <= STRIP; dx += 20) {
                for (double dy = -60; dy <= 60; dy += 30) {
                    if (!zone.isOpenGround(x + dx, y + dy)) {
                        return false;
                    }
                }
            }
            return true;
        }
    }
}
