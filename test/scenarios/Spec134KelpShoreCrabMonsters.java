package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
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
import java.util.TreeSet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.setStat;
import static scenarios.ScenarioSupport.shownSheet;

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

    // The two crabs of this spec (the Coconut and Spider Crabs are spec 135's).
    private static final CoastCrab.Crab[] CRABS = {CoastCrab.Crab.KELP, CoastCrab.Crab.SHORE};

    // AC1 to AC4: the kind lines, the tags, the level 2 numbers, the hits, and one crab of each kind built at level 2.
    static class KelpShoreCrabStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                String[] keys = {"Kelp Crab", "Shore Crab"};
                logKinds(new String[]{"Kelp Crab", "Shore Crab", Monster.KIND, SandSpitter.KIND});
                logTags(keys);
                logLevelTwo(keys);
                logHits(keys);
                for (CoastCrab.Crab crab : CRABS) {
                    logRolls(crab.kind(), new CoastCrab(0, 0, 1340 + crab.ordinal(), COAST_LEVEL, crab));
                }
                logObjects();
                FrameCapture.request("kelp_shore_crab_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // AC4: one crab of each kind built at level 2 (not placed).
        private void logObjects() {
            for (CoastCrab.Crab crab : CRABS) {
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

    // AC1: kind lines as parsed (each field and the shown name).
    static void logKinds(String[] keys) {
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

    // AC1: the tags MonsterModifiers.tagsOf returns for each kind line, in full.
    static void logTags(String[] keys) {
        for (String key : keys) {
            TreeSet<String> tags = new TreeSet<>(MonsterModifiers.tagsOf(key));
            FrameCapture.note(String.format(Locale.ROOT, "AC1: MonsterModifiers.tagsOf(\"%s\"): %d tags %s; "
                    + "has not_dex = %b", key, tags.size(), tags, tags.contains("not_dex")));
        }
    }

    // AC2: each kind at level 2 per rarity, before modifiers.
    static void logLevelTwo(String[] keys) {
        for (String key : keys) {
            for (Rarity rarity : new Rarity[]{Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE}) {
                MonsterStats stats = MonsterStats.of(key, COAST_LEVEL, rarity);
                FrameCapture.note(String.format(Locale.ROOT, "AC2: %s level 2 %s: maximum life %.0f, experience "
                                + "%.0f, attack time %.1f ms = %d updates, accuracy %.1f, armour %.1f, evasion %.1f",
                        key, rarity, stats.maximumLife(), stats.experience(), stats.attackTimeMillis(),
                        stats.attackTimeUpdates(), stats.accuracy(), stats.armour(), stats.evasion()));
            }
        }
    }

    // AC3: the base hit and the normal range at level 2.
    static void logHits(String[] keys) {
        for (String key : keys) {
            MonsterStats stats = MonsterStats.of(key, COAST_LEVEL, Rarity.NORMAL);
            FrameCapture.note(String.format(Locale.ROOT, "AC3: %s level 2 normal: base hit %.2f, range %.2f-%.2f",
                    key, stats.baseHit(), stats.minHit(), stats.maxHit()));
        }
    }

    // AC3: 200 hits (physical part) of one normal level 2 monster.
    static void logRolls(String label, Monster roller) {
        logRolls("AC3: 200 rolled hits", label, roller, roller::rollHit);
    }

    // 200 rolls (physical part) of one hit of a monster (its melee hit, or another of its attacks: spec 146's rock),
    // under a heading of the notes.
    static void logRolls(String heading, String label, Monster roller, java.util.function.Supplier<Damage> roll) {
        double smallest = Double.MAX_VALUE;
        double largest = 0;
        double total = 0;
        for (int i = 0; i < 200; i++) {
            double hit = roll.get().physical();
            smallest = Math.min(smallest, hit);
            largest = Math.max(largest, hit);
            total += hit;
        }
        FrameCapture.note(String.format(Locale.ROOT, "%s of a normal level 2 %s (kind \"%s\"): "
                        + "smallest %.1f, largest %.1f, mean %.3f", heading, label, roller.getKind().name(),
                smallest, largest, total / 200));
    }

    // AC5 to AC8 on The Twilight Strand: each crab in turn walks to the standing Marauder, swings three times and is
    // killed; then 8 crabs chase and swing at him for 300 updates. Shots: the Shore Crab walking, the Kelp Crab
    // swinging, the dead Shore Crab.
    static class KelpShoreCrabFight extends MonsterFight {
        KelpShoreCrabFight() {
            super("kelp_shore_crab", "crabs", new String[]{"Kelp Crab", "Shore Crab"},
                    (index, x, y, seed) -> new CoastCrab(x, y, seed, COAST_LEVEL, CRABS[index]), 1344, 1350, 1, 0, 1);
        }
    }

    // Makes the monster of one kind of a fight (an index into the fight's labels).
    interface FighterMaker {
        Monster make(int index, double feetX, double feetY, long seed);
    }

    // The fight of the melee monster specs on The Twilight Strand, called by each of them: each kind in turn walks to
    // the standing Marauder, swings three times and is killed; then 8 of them (the kinds in turn) chase and swing at
    // him for 300 updates. Its shots are <prefix>_walk (during one kind's walk, 160 px from him), <prefix>_attack (one
    // kind's second swing, mouse on it), <prefix>_dead (one kind on its last death frame) and <prefix>_crowd.
    static class MonsterFight implements CaptureScenario {
        private static final double START_DISTANCE = 470;
        private static final double STRIP = 520;
        private static final int WALK_FROM = 3;
        private static final int WALK_UPDATES = 20;
        private static final int SWINGS = 3;
        private static final int CROWD_UPDATES = 300;

        private enum Phase { WALK, SWING, DEATH, CROWD, DONE }

        private final String name;
        private final String prefix;
        private final String plural;
        private final String[] labels;
        private final FighterMaker maker;
        private final long fightSeed;
        private final long crowdSeed;
        private final int walkShotKind;
        private final int attackShotKind;
        private final int deadShotKind;

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private PathFinder paths;
        private double stripX;
        private double stripY;
        private Phase phase;
        private int kindIndex;
        private Monster fighter;
        private int phaseUpdates;
        private int refills;
        // WALK
        private double[] lastFeet;
        private final List<Double> steps = new ArrayList<>();
        private final StringBuilder positions = new StringBuilder();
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
        private final List<Monster> crowd = new ArrayList<>();
        private final List<Double> frames = new ArrayList<>();

        // prefix: the scenario's name without "_fight", and its shots'; plural: what the notes call 8 of them;
        // labels: each kind's name in the notes; fightSeed, crowdSeed: the first seeds of the fighters and the crowd;
        // walkShotKind, attackShotKind, deadShotKind: the kind (index into labels) each shot shows.
        MonsterFight(String prefix, String plural, String[] labels, FighterMaker maker, long fightSeed, long crowdSeed,
                     int walkShotKind, int attackShotKind, int deadShotKind) {
            this.name = prefix + "_fight";
            this.prefix = prefix;
            this.plural = plural;
            this.labels = labels;
            this.maker = maker;
            this.fightSeed = fightSeed;
            this.crowdSeed = crowdSeed;
            this.walkShotKind = walkShotKind;
            this.attackShotKind = attackShotKind;
            this.deadShotKind = deadShotKind;
        }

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
                            + "life lost is the rolled hit; his life is refilled each update (refillInTown)", name,
                    player.getCharacterClass(), player.getLevel(), player.getMaximumLife(), player.getFeetX(),
                    player.getFeetY(), player.getArmour(), player.getEvasion()));
            startFighter(0);
        }

        private String label() {
            return labels[kindIndex];
        }

        private void startFighter(int index) {
            kindIndex = index;
            fighter = maker.make(index, stripX + START_DISTANCE, stripY, fightSeed + index);
            zone.prepare(fighter);
            fighter.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(fighter);
            lastFeet = null;
            steps.clear();
            positions.setLength(0);
            walkSheets.clear();
            wasAttacking = false;
            swings = 0;
            swingStart = -1;
            blowsSeen = 0;
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s (normal, level %d) placed at (%.0f, %.0f), %.1f px "
                            + "from the Marauder, open ground %b, PathFinder.isClear to him %b", name, label(),
                    fighter.getLevel(), fighter.getFeetX(), fighter.getFeetY(), distance(),
                    zone.isOpenGround(fighter.getFeetX(), fighter.getFeetY()), paths.isClear(fighter.getFeetX(),
                            fighter.getFeetY(), player.getFeetX(), player.getFeetY())));
            next(Phase.WALK);
        }

        private void next(Phase to) {
            phase = to;
            phaseUpdates = 0;
        }

        // AC5: 20 steps (21 positions) from its 3rd update in the WALK state.
        private void walk() {
            if (fighter.getState() == Creature.State.WALK && fighter.getStateUpdates() >= WALK_FROM
                    && steps.size() < WALK_UPDATES) {
                double[] feet = {fighter.getFeetX(), fighter.getFeetY()};
                positions.append(String.format(Locale.ROOT, " (%.1f, %.1f)", feet[0], feet[1]));
                if (lastFeet != null) {
                    steps.add(Math.hypot(feet[0] - lastFeet[0], feet[1] - lastFeet[1]));
                    walkSheets.add(shownSheet(fighter));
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
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s positions from its %drd WALK update (%d):%s",
                        name, label(), WALK_FROM, WALK_UPDATES + 1, positions));
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s walked per update over %d updates from its "
                                + "%drd WALK update:%s; smallest %.2f, largest %.2f (getSpeed %.3f); sheets shown %s", name,
                        label(), steps.size(), WALK_FROM, each, smallest, largest, fighter.getSpeed(), walkSheets));
                next(Phase.SWING);
            } else if (phaseUpdates > 600) {
                FrameCapture.note(name + ": AC5 " + label() + " did not walk 20 updates (state "
                        + fighter.getState() + ")");
                next(Phase.SWING);
            }
        }

        // AC5: the walk shot's kind walking, once on the bare sand in front of the Marauder (160 px from him).
        private void shootWalk() {
            if (!walkShot && kindIndex == walkShotKind && fighter.getState() == Creature.State.WALK
                    && distance() <= 160) {
                walkShot = true;
                FrameCapture.request(prefix + "_walk");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 shot %s_walk.png: the %s %.1f px from the "
                                + "Marauder, state %s, facing %s, sheet %s", name, prefix, label(), distance(),
                        fighter.getState(), fighter.getFacing(), shownSheet(fighter)));
            }
        }

        // AC6: three swings: the distance at each start, the updates to its blow and between starts, its hit.
        private void swing() {
            shootWalk();
            boolean attacking = fighter.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking && swings < SWINGS) {
                swings++;
                int between = swingStart < 0 ? -1 : phaseUpdates - swingStart;
                swingStart = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s swing %d starts at %.1f px (attackReach %.1f), "
                                + "updates since the last swing start %s, sheet %s", name, label(), swings,
                        distance(), fighter.getAttackReach(), between < 0 ? "-" : String.valueOf(between),
                        shownSheet(fighter)));
                if (kindIndex == attackShotKind && swings == 2) {
                    pointAt(game, zone, fighter);
                }
            }
            wasAttacking = attacking;
            if (fighter.getBlowCount() > blowsSeen) {
                blowsSeen = fighter.getBlowCount();
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s swing %d blow %d updates after its start "
                                + "(hitMoment %.3f), rolled hit %.1f (life the Marauder lost, %.3f), sheet %s", name,
                        label(), swings, phaseUpdates - swingStart, fighter.getHitMoment(),
                        player.getLastHitLifeLost(), player.getLastHitLifeLost(), shownSheet(fighter)));
            }
            if (!attackShot && kindIndex == attackShotKind && swings == 2 && attacking
                    && phaseUpdates - swingStart == 30) {
                attackShot = true;
                FrameCapture.request(prefix + "_attack");
                Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot %s_attack.png: the %s in swing 2 (%d "
                                + "updates in), %.1f px from the Marauder, sheet %s; mouse at %d,%d on it = %b, plate "
                                + "shows \"%s\"", name, prefix, label(), phaseUpdates - swingStart, distance(),
                        shownSheet(fighter), game.getMouse().getX(), game.getMouse().getY(), hovered == fighter,
                        hovered == null ? "-" : hovered.getName()));
            }
            if (swings == SWINGS && blowsSeen >= SWINGS && !attacking) {
                game.getMouse().placeAt(160, 900);
                kill();
            } else if (phaseUpdates > 900) {
                FrameCapture.note(name + ": AC6 " + label() + " made only " + swings + " swings");
                kill();
            }
        }

        // AC7: hits through the player's damage path (ZoneScene.strike) until it dies.
        private void kill() {
            experienceBefore = player.getExperience();
            if (kindIndex == deadShotKind) {
                // Test only: no loot, so a drop's label doesn't cover its body on the dead shot.
                fighter.setDropsNothing(true);
            }
            int hits = 0;
            while (!fighter.isDead() && hits < 20) {
                zone.strike(fighter, Damage.physical(10));
                hits++;
            }
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s killed by %d hits of 10 (ZoneScene.strike): "
                    + "state %s, sheet %s", name, label(), hits, fighter.getState(), shownSheet(fighter)));
            next(Phase.DEATH);
        }

        private void death() {
            int end = fighter.getStateDuration(Creature.State.DEATH);
            if (phaseUpdates == end + 30) {
                if (kindIndex == deadShotKind) {
                    FrameCapture.request(prefix + "_dead");
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s %d updates after its death sheet's end (%d "
                                + "updates): state %s, sheet %s, frame shown %d of %d, still in the zone %b; experience "
                                + "the level %d Marauder gained %d (%d -> %d)", name, label(),
                        phaseUpdates - end, end, fighter.getState(), shownSheet(fighter), fighter.getCurrentFrame(),
                        fighter.getFrameCount(Creature.State.DEATH), zone.getInstance().getMonsters().contains(fighter),
                        player.getLevel(), player.getExperience() - experienceBefore, experienceBefore,
                        player.getExperience()));
            } else if (phaseUpdates == end + 32) {
                zone.getInstance().removeMonsterNow(fighter);
                if (kindIndex + 1 < labels.length) {
                    startFighter(kindIndex + 1);
                } else {
                    startCrowd();
                }
            }
        }

        // AC8: 8 of them (the kinds in turn) on the sand 150 to 450 px from the Marauder.
        private void startCrowd() {
            for (int i = 0; i < 8; i++) {
                Monster one = maker.make(i % labels.length, 0, 0, crowdSeed + i);
                placeBeside(zone, player, one, 0, 150 + 40 * i);
                crowd.add(one);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 %s at %.0f px, open ground %b", name,
                        labels[i % labels.length], Math.hypot(one.getFeetX() - player.getFeetX(),
                                one.getFeetY() - player.getFeetY()), zone.isOpenGround(one.getFeetX(), one.getFeetY())));
            }
            next(Phase.CROWD);
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            if (phaseUpdates == CROWD_UPDATES) {
                int swinging = 0;
                for (Monster one : crowd) {
                    swinging += one.getBlowCount() > 0 ? 1 : 0;
                }
                FrameCapture.request(prefix + "_crowd");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 8 %s for %d updates: %d of 8 landed a blow",
                        name, plural, CROWD_UPDATES, swinging));
                FrameCapture.note(frameTimeSummary(name + ": AC8 8 " + plural, frames));
                FrameCapture.note(frameLimits(name + ": AC8", frames));
                FrameCapture.note(name + ": AC6 the Marauder's life was refilled each update; updates it was below "
                        + "its maximum before the refill: " + refills);
                next(Phase.DONE);
            }
        }

        private double distance() {
            return Math.hypot(fighter.getFeetX() - player.getFeetX(), fighter.getFeetY() - player.getFeetY());
        }

        private void findStrip() {
            double[] at = Spec134KelpShoreCrabMonsters.findStrip(zone, player, STRIP, plural);
            stripX = at[0];
            stripY = at[1];
        }
    }

    // Open ground for the player and `strip` px to his right (a band 60 px high), away from the NPCs: the nearest
    // such spot around his start, as {x, y}. Spec 146 calls it too.
    static double[] findStrip(ZoneScene zone, Player player, double strip, String plural) {
        double x0 = player.getFeetX();
        double y0 = player.getFeetY();
        for (int ring = 0; ring <= 3000; ring += 40) {
            for (int step = 0; step < Math.max(1, ring / 10); step++) {
                double angle = 2 * Math.PI * step / Math.max(1, ring / 10);
                double x = x0 + Math.cos(angle) * ring;
                double y = y0 + Math.sin(angle) * ring;
                if (stripIsOpen(zone, x, y, strip)) {
                    return new double[]{x, y};
                }
            }
        }
        throw new IllegalStateException("No open strip for the " + plural);
    }

    private static boolean stripIsOpen(ZoneScene zone, double x, double y, double strip) {
        for (Npc npc : zone.getNpcs()) {
            if (Math.hypot(npc.getFeetX() - (x + strip / 2), npc.getFeetY() - y) < strip / 2 + 300) {
                return false;
            }
        }
        for (double dx = -40; dx <= strip; dx += 20) {
            for (double dy = -60; dy <= 60; dy += 30) {
                if (!zone.isOpenGround(x + dx, y + dy)) {
                    return false;
                }
            }
        }
        return true;
    }
}
