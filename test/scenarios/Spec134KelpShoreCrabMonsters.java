package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.ActorSprite;
import Exile.actors.CoastCrab;
import Exile.actors.Creature;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterStats;
import Exile.actors.Npc;
import Exile.actors.Player;
import Exile.actors.SandSpitter;
import Exile.combat.Damage;
import Exile.combat.Stat;
import Exile.items.Rarity;
import Exile.world.PathFinder;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeSet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.setStat;

// The capture scenarios of spec 134-kelp-shore-crab-monsters: the Kelp Crab (T:monstervarieties r6586) and the
// Shore Crab (r6587) of The Coast as monsters with their own numbers, shown on The Twilight Strand at level 2.
public final class Spec134KelpShoreCrabMonsters {
    private static final int COAST_LEVEL = 2;

    private Spec134KelpShoreCrabMonsters() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("kelp_shore_crab_stats", KelpShoreCrabStats::new);
        registry.register("kelp_shore_crab_fight", KelpShoreCrabFight::new);
    }

    // The sheet a creature shows now (its state's), found by the picture its sprite draws from in
    // ActorSprite's shared sheets. Read from the private fields, so the game keeps no getter for it.
    static String shownSheet(Creature creature) {
        try {
            ActorSprite sprite = creature.getSprite(creature.getState());
            java.lang.reflect.Field sheetField = ActorSprite.class.getDeclaredField("sheet");
            sheetField.setAccessible(true);
            Object sheet = sheetField.get(sprite);
            java.lang.reflect.Field sheetsField = ActorSprite.class.getDeclaredField("SHEETS");
            sheetsField.setAccessible(true);
            for (Map.Entry<?, ?> entry : ((Map<?, ?>) sheetsField.get(null)).entrySet()) {
                if (entry.getValue() == sheet) {
                    String key = (String) entry.getKey();
                    int tint = key.indexOf('@');
                    return tint < 0 ? key : key.substring(0, tint);
                }
            }
            return "?";
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("ActorSprite's sheet fields not found", e);
        }
    }

    // AC1 to AC4: the kind lines, the tags, the level 2 numbers, the hits, and one crab of each kind built at level 2.
    static class KelpShoreCrabStats implements CaptureScenario {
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
                FrameCapture.request("kelp_shore_crab_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // AC1: the two new kind lines, their tags, and the Drowned's and the Sand Spitter's lines.
        private void logKinds() {
            for (String key : new String[]{"Kelp Crab", "Shore Crab", Monster.KIND, SandSpitter.KIND}) {
                MonsterStats.Kind kind = MonsterStats.of(key, 1, Rarity.NORMAL).kind();
                FrameCapture.note(String.format(Locale.ROOT, "AC1: kind \"%s\": variety %s, life %.0f, damage %.0f, "
                                + "experience %.0f, attack %d, movement %.0f, reach %.0f, type %s, spread %.0f, accuracy "
                                + "%.0f, armour %.0f, evasion %.0f, shown name \"%s\"",
                        kind.name(), kind.variety(), kind.lifePercent(), kind.damagePercent(), kind.experiencePercent(),
                        kind.attackTime(), kind.movementSpeed(), kind.attackDistance(), kind.type(), kind.damageSpread(),
                        kind.accuracy(), kind.armour(), kind.evasion(), kind.shownName()));
            }
            for (CoastCrab.Crab crab : CoastCrab.Crab.values()) {
                TreeSet<String> tags = new TreeSet<>(MonsterModifiers.tagsOf(crab.kind()));
                FrameCapture.note(String.format(Locale.ROOT, "AC1: MonsterModifiers.tagsOf(\"%s\"): %d tags %s; "
                        + "has not_dex = %b", crab.kind(), tags.size(), tags, tags.contains("not_dex")));
            }
        }

        // AC2: each crab at level 2 per rarity, before modifiers.
        private void logLevelTwo() {
            for (CoastCrab.Crab crab : CoastCrab.Crab.values()) {
                for (Rarity rarity : new Rarity[]{Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE}) {
                    MonsterStats stats = MonsterStats.of(crab.kind(), COAST_LEVEL, rarity);
                    FrameCapture.note(String.format(Locale.ROOT, "AC2: %s level 2 %s: maximum life %.0f, experience "
                                    + "%.0f, attack time %.1f ms = %d updates, accuracy %.1f, armour %.1f, evasion %.1f",
                            crab.kind(), rarity, stats.maximumLife(), stats.experience(), stats.attackTimeMillis(),
                            stats.attackTimeUpdates(), stats.accuracy(), stats.armour(), stats.evasion()));
                }
            }
        }

        // AC3: the base hit and the normal range at level 2.
        private void logHits() {
            for (CoastCrab.Crab crab : CoastCrab.Crab.values()) {
                MonsterStats stats = MonsterStats.of(crab.kind(), COAST_LEVEL, Rarity.NORMAL);
                FrameCapture.note(String.format(Locale.ROOT, "AC3: %s level 2 normal: base hit %.2f, range %.2f-%.2f",
                        crab.kind(), stats.baseHit(), stats.minHit(), stats.maxHit()));
            }
        }

        // AC3: 200 hits of a normal level 2 crab of each kind.
        private void logRolls() {
            for (CoastCrab.Crab crab : CoastCrab.Crab.values()) {
                CoastCrab roller = new CoastCrab(0, 0, 1340 + crab.ordinal(), COAST_LEVEL, crab);
                double smallest = Double.MAX_VALUE;
                double largest = 0;
                double total = 0;
                for (int i = 0; i < 200; i++) {
                    double hit = roller.rollHit().physical();
                    smallest = Math.min(smallest, hit);
                    largest = Math.max(largest, hit);
                    total += hit;
                }
                FrameCapture.note(String.format(Locale.ROOT, "AC3: 200 rolled hits of a normal level 2 %s (kind \"%s\"): "
                                + "smallest %.1f, largest %.1f, mean %.3f", crab.kind(), roller.getKind().name(),
                        smallest, largest, total / 200));
            }
        }

        // AC4: one crab of each kind built at level 2 (not placed).
        private void logObjects() {
            for (CoastCrab.Crab crab : CoastCrab.Crab.values()) {
                CoastCrab made = new CoastCrab(0, 0, 1342 + crab.ordinal(), COAST_LEVEL, crab);
                FrameCapture.note(String.format(Locale.ROOT, "AC4: %s: getName() \"%s\", kind key \"%s\", walk sheet %s, "
                                + "speed %.3f px per update, attackReach %.1f, hitReach %.1f, hitMoment %.3f, evasion %.1f, "
                                + "armour %.1f, accuracy %.1f, maximum life %.0f, experience %.0f, attack time %d updates",
                        crab, made.getName(), made.getKind().name(), crab.sheet(Creature.State.WALK), made.getSpeed(),
                        made.getAttackReach(), made.getHitReach(), made.getHitMoment(), made.getEvasion(),
                        made.getArmour(), made.getAccuracy(), made.getMaximumLife(), made.getExperience(),
                        made.getAttackRestUpdates()));
            }
        }
    }

    // AC5 to AC8 on The Twilight Strand: each crab in turn walks to the standing Marauder, swings three times and is
    // killed; then 8 crabs chase and swing at him for 300 updates.
    static class KelpShoreCrabFight implements CaptureScenario {
        private static final String NAME = "kelp_shore_crab_fight";
        private static final double START_DISTANCE = 470;
        private static final double STRIP = 520;
        private static final int WALK_FROM = 3;
        private static final int WALK_UPDATES = 20;
        private static final int SWINGS = 3;
        private static final int CROWD_UPDATES = 300;

        private enum Phase { WALK, SWING, DEATH, CROWD, DONE }

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private PathFinder paths;
        private double stripX;
        private double stripY;
        private Phase phase;
        private int crabIndex;
        private CoastCrab crab;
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
        private final List<CoastCrab> crowd = new ArrayList<>();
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
            FrameCapture.allowFrames(4000);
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

        private CoastCrab.Crab kind() {
            return CoastCrab.Crab.values()[crabIndex];
        }

        private void startCrab(int index) {
            crabIndex = index;
            crab = new CoastCrab(stripX + START_DISTANCE, stripY, 1344 + index, COAST_LEVEL, kind());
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
                            + "from the Marauder, open ground %b, PathFinder.isClear to him %b", NAME, kind().kind(),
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
                StringBuilder each = new StringBuilder();
                for (double step : steps) {
                    smallest = Math.min(smallest, step);
                    largest = Math.max(largest, step);
                    each.append(String.format(Locale.ROOT, " %.2f", step));
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s walked per update over %d updates from its "
                                + "%drd WALK update:%s; smallest %.2f, largest %.2f (getSpeed %.3f); sheets shown %s", NAME,
                        kind().kind(), steps.size(), WALK_FROM, each, smallest, largest, crab.getSpeed(), walkSheets));
                next(Phase.SWING);
            } else if (phaseUpdates > 600) {
                FrameCapture.note(NAME + ": AC5 " + kind().kind() + " did not walk 20 updates (state "
                        + crab.getState() + ")");
                next(Phase.SWING);
            }
        }

        // AC5: the Shore Crab walking, once on the bare sand in front of the Marauder (160 px from him).
        private void shootWalk() {
            if (!walkShot && kind() == CoastCrab.Crab.SHORE && crab.getState() == Creature.State.WALK
                    && distance() <= 160) {
                walkShot = true;
                FrameCapture.request("kelp_shore_crab_walk");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 shot kelp_shore_crab_walk.png: the Shore Crab "
                                + "%.1f px from the Marauder, state %s, facing %s, sheet %s", NAME, distance(),
                        crab.getState(), crab.getFacing(), shownSheet(crab)));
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
                                + "updates since the last swing start %s, sheet %s", NAME, kind().kind(), swings,
                        distance(), crab.getAttackReach(), between < 0 ? "-" : String.valueOf(between),
                        shownSheet(crab)));
                if (kind() == CoastCrab.Crab.KELP && swings == 2) {
                    pointAt(game, zone, crab);
                }
            }
            wasAttacking = attacking;
            if (crab.getBlowCount() > blowsSeen) {
                blowsSeen = crab.getBlowCount();
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s swing %d blow %d updates after its start "
                                + "(hitMoment %.3f), rolled hit %.1f (life the Marauder lost, %.3f), sheet %s", NAME,
                        kind().kind(), swings, phaseUpdates - swingStart, crab.getHitMoment(),
                        player.getLastHitLifeLost(), player.getLastHitLifeLost(), shownSheet(crab)));
            }
            if (!attackShot && kind() == CoastCrab.Crab.KELP && swings == 2 && attacking
                    && phaseUpdates - swingStart == 30) {
                attackShot = true;
                FrameCapture.request("kelp_shore_crab_attack");
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot kelp_shore_crab_attack.png: the Kelp Crab in "
                                + "swing 2 (%d updates in), %.1f px from the Marauder, sheet %s; mouse at %d,%d on it = %b, "
                                + "plate shows \"%s\"", NAME, phaseUpdates - swingStart, distance(), shownSheet(crab),
                        game.getMouse().getX(), game.getMouse().getY(), hovered == crab,
                        hovered == null ? "-" : hovered.getName()));
            }
            if (swings == SWINGS && blowsSeen >= SWINGS && !attacking) {
                game.getMouse().placeAt(160, 900);
                kill();
            } else if (phaseUpdates > 900) {
                FrameCapture.note(NAME + ": AC6 " + kind().kind() + " made only " + swings + " swings");
                kill();
            }
        }

        // AC7: hits through the player's damage path (ZoneScene.strike) until it dies.
        private void kill() {
            experienceBefore = player.getExperience();
            if (kind() == CoastCrab.Crab.SHORE) {
                // Test only: no loot, so a drop's label doesn't cover its body on kelp_shore_crab_dead.png.
                crab.setDropsNothing(true);
            }
            int hits = 0;
            while (!crab.isDead() && hits < 20) {
                zone.strike(crab, Damage.physical(10));
                hits++;
            }
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s killed by %d hits of 10 (ZoneScene.strike): "
                    + "state %s, sheet %s", NAME, kind().kind(), hits, crab.getState(), shownSheet(crab)));
            next(Phase.DEATH);
        }

        private void death() {
            int end = crab.getStateDuration(Creature.State.DEATH);
            if (phaseUpdates == end + 30) {
                if (kind() == CoastCrab.Crab.SHORE) {
                    FrameCapture.request("kelp_shore_crab_dead");
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s %d updates after its death sheet's end (%d "
                                + "updates): state %s, sheet %s, frame shown %d of %d, still in the zone %b; experience "
                                + "the level %d Marauder gained %d (%d -> %d)", NAME, kind().kind(),
                        phaseUpdates - end, end, crab.getState(), shownSheet(crab), crab.getCurrentFrame(),
                        crab.getFrameCount(Creature.State.DEATH), zone.getInstance().getMonsters().contains(crab),
                        player.getLevel(), player.getExperience() - experienceBefore, experienceBefore,
                        player.getExperience()));
            } else if (phaseUpdates == end + 32) {
                zone.getInstance().removeMonsterNow(crab);
                if (crabIndex + 1 < CoastCrab.Crab.values().length) {
                    startCrab(crabIndex + 1);
                } else {
                    startCrowd();
                }
            }
        }

        // AC8: 8 crabs (4 of each) on the sand 150 to 450 px from the Marauder.
        private void startCrowd() {
            for (int i = 0; i < 8; i++) {
                CoastCrab one = new CoastCrab(0, 0, 1350 + i, COAST_LEVEL, CoastCrab.Crab.values()[i % 2]);
                placeBeside(zone, player, one, 0, 150 + 40 * i);
                crowd.add(one);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 %s at %.0f px, open ground %b", NAME,
                        one.getName(), Math.hypot(one.getFeetX() - player.getFeetX(), one.getFeetY() - player.getFeetY()),
                        zone.isOpenGround(one.getFeetX(), one.getFeetY())));
            }
            next(Phase.CROWD);
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            if (phaseUpdates == CROWD_UPDATES) {
                int swinging = 0;
                for (CoastCrab one : crowd) {
                    swinging += one.getBlowCount() > 0 ? 1 : 0;
                }
                FrameCapture.request("kelp_shore_crab_crowd");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 8 crabs for %d updates: %d of 8 landed a blow",
                        NAME, CROWD_UPDATES, swinging));
                FrameCapture.note(frameTimeSummary(NAME + ": AC8 8 crabs", frames));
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
