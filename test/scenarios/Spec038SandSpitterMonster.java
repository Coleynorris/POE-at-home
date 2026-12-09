package scenarios;

import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.CollisionRules;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.Defences;
import Exile.world.InstanceCache;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.MonsterPack;
import Exile.actors.MonsterStats;
import Exile.actors.Npc;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.actors.SandSpitter;
import Exile.effects.SkillEffects;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describe;
import static scenarios.ScenarioSupport.findRun;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.xy;

// The capture scenarios of spec 038-sand-spitter-monster:
// Sand Spitters keep their distance and spit at the player, in packs on the Twilight Strand.
public final class Spec038SandSpitterMonster {
    private Spec038SandSpitterMonster() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("sand_spitter_shoots", SandSpitterShoots::new);
        registry.register("sand_spitter_packs", SandSpitterPacks::new);
    }

    // Spec 038, AC1-AC5, AC8, AC9 in the Twilight Strand, one phase after the other:
    //   CLOSING  a normal Sand Spitter 600 px from the standing player walks into its band and
    //            spits (distance and shots every 30 updates; the shot sand_spitter_shoots);
    //   PRESSING the player walks at it until 30 px away: it backs off past 52 px;
    //   FIVE     five spits at the standing player from 240 px (each hit or miss, its speed);
    //   ROCK     a spit fired with rock between the spitter and the player;
    //   BLOCKER  a Drowned standing in the line of fire;
    //   BODY     a stunned hit (flinch), then its death and body (sand_spitter_dead);
    //   CROWD    ten spitters firing for 300 updates (frame times).
    // The player's life is filled again whenever it falls under half, so the run never ends
    // in a death (each refill is logged); the shots' own records keep the life each one took.
    static class SandSpitterShoots implements CaptureScenario {
        private static final String NAME = "sand_spitter_shoots";
        private static final int SETUP_AT = 30;
        private static final double START_DISTANCE = 600;
        private static final double STRIP = 640;
        private static final int BAND_UPDATES = 300;

        private enum Phase { CLOSING, PRESSING, FIVE, ROCK, BLOCKER, BODY, CROWD, DONE }

        private Phase phase = Phase.CLOSING;
        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private SkillEffects effects;
        private SandSpitter spitter;
        private double stripX;
        private double stripY;
        private int phaseUpdates;
        private SkillEffects.MonsterShot lastSeenShot;
        private double lifeBefore;
        private int refills;
        // CLOSING
        private int bandStart = -1;
        private int shotsAtBand;
        private boolean leftBand;
        private double bandMin = Double.MAX_VALUE;
        private double bandMax;
        private int meleeHits;
        private boolean shotTaken;
        // PRESSING
        private boolean playerStopped;
        private int stoppedAt;
        private double closest = Double.MAX_VALUE;
        private int backedAt = -1;
        // FIVE
        private int shotsAtStart;
        private int reached;
        private int hitsInRange;
        private int hitsMatchingLife;
        private int misses;
        private double[] speedFrom;
        private int speedFromUpdate;
        private double measuredSpeed = -1;
        // ROCK
        private int stoppedBefore;
        private double rockLife;
        // BLOCKER
        private Monster blocker;
        private double blockerLife;
        // BODY
        private int deathAt = -1;
        // CROWD
        private final java.util.List<SandSpitter> crowd = new java.util.ArrayList<>();
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private int crowdShotsBefore;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null || updatesInZone < SETUP_AT) {
                return;
            }
            if (zone == null) {
                this.game = game;
                zone = current;
                player = game.getPlayer();
                effects = zone.getEffects();
                setUp();
                return;
            }
            phaseUpdates++;
            watchShots();
            switch (phase) {
                case CLOSING -> closing();
                case PRESSING -> pressing();
                case FIVE -> five();
                case ROCK -> rock();
                case BLOCKER -> blocker();
                case BODY -> body();
                case CROWD -> crowd();
                case DONE -> game.stop();
            }
            if (phase != Phase.CROWD && player.getLife() < player.getMaximumLife() / 2) {
                refills++;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: player life %.1f / %.0f under half in phase %s: filled again (refill %d, test only)",
                        NAME, player.getLife(), (double) player.getMaximumLife(), phase, refills));
                player.refillInTown();
            }
            lifeBefore = player.getLife();
        }

        private void next(Phase to) {
            phase = to;
            phaseUpdates = 0;
        }

        // A new shot record of SkillEffects (a spit that reached the player): logged, and
        // counted for the phase that waits for it.
        private void watchShots() {
            SkillEffects.MonsterShot shot = effects.getLastMonsterShot();
            boolean arrived = shot != null && shot != lastSeenShot;
            lastSeenShot = shot;
            double lost = lifeBefore - player.getLife();
            if (!arrived) {
                // Life lost with no spit arriving would be a melee blow (the scene has no other monster).
                if (lost > 0.001 && (phase == Phase.CLOSING || phase == Phase.PRESSING)) {
                    meleeHits++;
                }
                return;
            }
            String text;
            if (shot.hit()) {
                double physical = shot.damage().physical();
                double expected = player.afterDefences(shot.damage());
                boolean inRange = physical >= 4.8 - 1e-9 && physical <= 7.2 + 1e-9;
                boolean matches = Math.abs(shot.lifeLost() - expected) <= 0.01 || player.getLife() == 0;
                text = String.format(java.util.Locale.ROOT,
                        "hit: damage %.1f physical (before armour; inside 4.8..7.2 = %b), %.2f after the player's armour "
                                + "%.0f; player life %.2f -> %.2f (lost %.2f = damage after armour: %b)",
                        physical, inRange, expected, player.getArmour(), lifeBefore, player.getLife(), shot.lifeLost(),
                        matches);
                if (phase == Phase.FIVE) {
                    hitsInRange += inRange ? 1 : 0;
                    hitsMatchingLife += matches ? 1 : 0;
                }
            } else {
                text = String.format(java.util.Locale.ROOT,
                        "miss (evaded): no damage, no number; player life %.2f -> %.2f (unchanged = %b)",
                        lifeBefore, player.getLife(), Math.abs(lost) < 1e-9);
                if (phase == Phase.FIVE) {
                    misses++;
                }
            }
            if (phase == Phase.FIVE) {
                reached++;
            }
            // Ten spitters land several spits an update: only their count is logged (AC9).
            if (phase != Phase.CROWD) {
                FrameCapture.note(NAME + ": " + phase + " spit reached the player: " + text);
            }
        }

        private void setUp() {
            zone.getInstance().removeMonstersNowIf(monster -> true);
            FrameCapture.allowFrames(4000);
            findStrip();
            placePlayer(stripX, stripY);
            logValues();
            spitter = new SandSpitter(stripX + START_DISTANCE, stripY, 3801, 1);
            // Test only: in play a spitter notices the player at the Drowned's 520 px; this one
            // is woken from 600 px so its walk in can be followed from the spec's distance.
            spitter.setNoticeRange(650);
            zone.prepare(spitter);
            spitter.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(spitter);
            player.refillInTown();
            lifeBefore = player.getLife();
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC3 player (Marauder, level %d, life %.0f, evasion %.0f, armour %.0f) standing at (%.0f, %.0f); "
                            + "a normal Sand Spitter at (%.0f, %.0f), %.0f px away on open ground; its band %.1f..%.1f px "
                            + "(6..30 units x %.1f px); chance it hits the player %.1f%% (accuracy %.0f)",
                    NAME, player.getLevel(), player.getLife(), player.getEvasion(), player.getArmour(), player.getFeetX(),
                    player.getFeetY(), spitter.getFeetX(), spitter.getFeetY(), distance(), SandSpitter.MIN_DISTANCE,
                    SandSpitter.MAX_DISTANCE, Player.PIXELS_PER_UNIT,
                    100 * Defences.chanceToHit(spitter.getAccuracy(), player.getEvasion()), spitter.getAccuracy()));
        }

        // AC2: a normal level 1 spitter's numbers from the tables, and a magic and a rare one.
        private void logValues() {
            MonsterStats stats = MonsterStats.of(SandSpitter.KIND, 1, Rarity.NORMAL);
            SandSpitter normal = new SandSpitter(0, 0, 1, 1);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC2 normal level 1 Sand Spitter (%s, type %s): maximum life %.0f (22 x %.0f%% = %.2f), hit range "
                            + "%.2f to %.2f (mean %.2f = 4.99 x %.0f%%, spread %.0f%%), attack time %d ms (%d updates), "
                            + "experience %.0f (20 x %.0f%%), evasion %.0f, armour %.0f, accuracy %.0f, movement %.2f px/update",
                    NAME, stats.kind().variety(), stats.kind().type(), normal.getMaximumLife(), stats.kind().lifePercent(),
                    stats.baseLife(), normal.getMinDamage(), normal.getMaxDamage(), stats.baseHit(),
                    stats.kind().damagePercent(), stats.kind().damageSpread(), stats.kind().attackTime(),
                    normal.getAttackTime(), normal.getExperience(), stats.kind().experiencePercent(), normal.getEvasion(),
                    normal.getArmour(), normal.getAccuracy(), normal.getSpeed()));
            java.util.Random random = new java.util.Random(38);
            for (Rarity rarity : new Rarity[]{Rarity.MAGIC, Rarity.RARE}) {
                SandSpitter made = new SandSpitter(0, 0, 2, 1);
                MonsterModifiers.give(made, rarity, random);
                MonsterStats rated = MonsterStats.of(SandSpitter.KIND, 1, rarity);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC2 %s Sand Spitter: maximum life with the rarity bonus alone %.0f (15.4 x %.2f = %.2f); "
                                + "this one, \"%s\" (MonsterModifiers.give), modifiers %s: maximum life %.0f (%.2f with "
                                + "its life modifiers, x%.2f); hit %.2f to %.2f after the rarity "
                                + "(x%.3f); attack time %d updates; experience %.0f; evasion %.0f",
                        NAME, rarity, rated.maximumLife(), rated.lifeFactor(), rated.baseLife() * rated.lifeFactor(),
                        made.getName(), made.getModifierNames(), made.getMaximumLife(), made.getLifeBeforeRarity(),
                        rated.lifeFactor(),
                        rated.minHitAfterRarity(), rated.maxHitAfterRarity(), rated.damageFactor(),
                        made.getAttackRestUpdates(), made.getExperience(), made.getEvasion()));
            }
        }

        private void closing() {
            double d = distance();
            if (phaseUpdates % 30 == 0) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC3 update %d: distance %.1f px, state %s, shots %d, projectiles in flight %d",
                        NAME, phaseUpdates, d, spitter.getState(), spitter.getShotsFired(), effects.countProjectiles()));
            }
            if (bandStart < 0 && d <= SandSpitter.MAX_DISTANCE && d >= SandSpitter.MIN_DISTANCE) {
                bandStart = phaseUpdates;
                shotsAtBand = spitter.getShotsFired();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC3 in its band from update %d at %.1f px", NAME, phaseUpdates, d));
            }
            if (bandStart >= 0 && phaseUpdates <= bandStart + BAND_UPDATES) {
                bandMin = Math.min(bandMin, d);
                bandMax = Math.max(bandMax, d);
                leftBand |= d > SandSpitter.MAX_DISTANCE || d < SandSpitter.MIN_DISTANCE;
            }
            double[] inFlight = effects.countProjectiles() == 0 ? null : effects.getProjectilePositions().get(0);
            // The ball about half way, so it shows clearly between the two.
            boolean halfWay = inFlight != null
                    && Math.hypot(inFlight[0] - spitter.getFeetX(), inFlight[1] - spitter.getFeetY()) >= 90
                    && Math.hypot(inFlight[0] - player.getFeetX(), inFlight[1] - player.getFeetY()) >= 80;
            if (!shotTaken && halfWay && d >= 220 && d <= 270 && spitter.getState() == Creature.State.ATTACK) {
                shotTaken = true;
                FrameCapture.request(NAME);
                double[] ball = effects.getProjectilePositions().get(0);
                Engine.Facing toPlayer = Engine.Facing.fromVector(player.getFeetX() - spitter.getFeetX(),
                        player.getFeetY() - spitter.getFeetY());
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC1 shot %s.png: spitter at %.1f px from the Marauder (inside 52..261: %b), sheet %s "
                                + "(attack = %b), facing %s (toward the player: %b); ball at (%.0f, %.0f), %.0f px from "
                                + "the spitter, %.0f px from the player (between them: %b)",
                        NAME, NAME, d, d >= 52 && d <= 261, spitter.getState(), spitter.getState() == Creature.State.ATTACK,
                        spitter.getFacing(), spitter.getFacing() == toPlayer, ball[0], ball[1],
                        Math.hypot(ball[0] - spitter.getFeetX(), ball[1] - spitter.getFeetY()),
                        Math.hypot(ball[0] - player.getFeetX(), ball[1] - player.getFeetY()),
                        Math.min(spitter.getFeetX(), player.getFeetX()) <= ball[0]
                                && ball[0] <= Math.max(spitter.getFeetX(), player.getFeetX())));
            }
            boolean bandDone = bandStart >= 0 && phaseUpdates >= bandStart + BAND_UPDATES;
            if (bandDone && shotTaken || phaseUpdates > 2000) {
                int shots = spitter.getShotsFired() - shotsAtBand;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC3 closed from %.0f px to its band at update %d; then %d updates in the band: distance "
                                + "%.1f..%.1f px, stayed inside 52..261 = %b; shots in those %d updates = %d (5 or 6: %b; "
                                + "attack time %d updates); melee attacks = %d",
                        NAME, START_DISTANCE, bandStart, BAND_UPDATES, bandMin, bandMax, !leftBand && bandStart >= 0,
                        BAND_UPDATES, shots, shots == 5 || shots == 6, spitter.getAttackRestUpdates(), meleeHits));
                FrameCapture.note(NAME + ": AC3 shot taken = " + shotTaken);
                next(Phase.PRESSING);
            }
        }

        // The player walks at the spitter until 30 px away, then stands.
        private void pressing() {
            double d = distance();
            closest = Math.min(closest, d);
            if (!playerStopped) {
                // The player can't walk closer than 40 px to a monster (ZoneScene.MONSTER_SPACING):
                // from there the last 10 px are a step put in by hand (test only).
                if (d <= 41 || phaseUpdates > 400) {
                    playerStopped = true;
                    stoppedAt = phaseUpdates;
                    double walked = d;
                    double ux = (spitter.getFeetX() - player.getFeetX()) / Math.max(1, d);
                    double uy = (spitter.getFeetY() - player.getFeetY()) / Math.max(1, d);
                    player.placeAt(spitter.getFeetX() - ux * 30, spitter.getFeetY() - uy * 30);
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    closest = Math.min(closest, distance());
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: AC4 the player walked at the spitter up to %.1f px in %d updates (the closest a walk "
                                    + "gets to a monster: 40), was put at %.1f px and stands",
                            NAME, walked, phaseUpdates, distance()));
                } else {
                    // Straight at it (it backs off as the player comes): stopped once 30 px away.
                    zone.walkTo(spitter.getFeetX(), spitter.getFeetY());
                }
                return;
            }
            if (backedAt < 0 && d > SandSpitter.MIN_DISTANCE) {
                backedAt = phaseUpdates - stoppedAt;
            }
            if (phaseUpdates - stoppedAt >= 150) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC4 closest %.1f px; distance back above 52 px %d updates after the player stopped; "
                                + "backs away = %b (within 120 updates); distance now %.1f px; melee attacks so far "
                                + "(life lost with no spit arriving, the player next to it) = %d",
                        NAME, closest, backedAt, backedAt >= 0 && backedAt <= 120, d, meleeHits));
                startFive();
            }
        }

        private void startFive() {
            placePlayer(stripX, stripY);
            spitter.placeAt(stripX + 240, stripY);
            shotsAtStart = spitter.getShotsFired();
            next(Phase.FIVE);
            FrameCapture.note(NAME + ": AC5 player standing; the spitter moved to 240 px for five spits");
        }

        private void five() {
            java.util.List<double[]> balls = effects.getProjectilePositions();
            if (measuredSpeed < 0 && !balls.isEmpty()) {
                if (speedFrom == null) {
                    speedFrom = balls.get(0);
                    speedFromUpdate = phaseUpdates;
                } else if (phaseUpdates - speedFromUpdate == 10) {
                    double moved = Math.hypot(balls.get(0)[0] - speedFrom[0], balls.get(0)[1] - speedFrom[1]);
                    measuredSpeed = moved / 10 * 60;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: AC5 speed: %.1f px in 10 updates = %.0f px/s (700..1100: %b; set to %.0f px/s, "
                                    + "UNVERIFIED guess); range %.0f px (1.2 x %.0f)", NAME, moved, measuredSpeed,
                            measuredSpeed >= 700 && measuredSpeed <= 1100, SandSpitter.SHOT_SPEED * 60,
                            SandSpitter.SHOT_RANGE, SandSpitter.MAX_DISTANCE));
                }
            } else if (measuredSpeed < 0 && speedFrom != null) {
                // The first ball ended before 10 updates: measure the next one.
                speedFrom = null;
            }
            int fired = spitter.getShotsFired() - shotsAtStart;
            if (fired >= 5 && balls.isEmpty() || phaseUpdates > 900) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC5 five spits at the standing player: fired %d, shots that reached the player %d of 5 "
                                + "(>= 4: %b): hits %d (damage inside 4.8..7.2: %d, life lost = damage after armour: %d), "
                                + "misses %d", NAME, fired, reached, reached >= 4, reached - misses, hitsInRange,
                        hitsMatchingLife, misses));
                startRock();
            }
        }

        // A spit fired straight at the player across a run of rock (test only: the spitter's own
        // AI fires only with a clear line, so the shot is put in by hand from its mouth).
        private void startRock() {
            ZoneMap map = zone.getInstance().getMap();
            TileRun run = findRun(map, ZoneMap.ROCK, 2, 8, 3, 3);
            zone.getInstance().removeMonsterNow(spitter);
            next(Phase.ROCK);
            if (run == null) {
                FrameCapture.note(NAME + ": AC5 no run of rock between floor on this map: terrain case skipped");
                return;
            }
            int size = map.getTileSize();
            double y = (run.row() + 0.5) * size;
            double fromX = run.column() * size - 2.5 * size;
            double toX = (run.column() + run.length()) * size + 2.5 * size;
            placePlayer(toX, y);
            SandSpitter shooter = new SandSpitter(fromX, y, 3802, 1);
            shooter.setNoticeRange(0);
            zone.prepare(shooter);
            shooter.face(Engine.Facing.RIGHT);
            zone.getInstance().addMonsterNow(shooter);
            stoppedBefore = effects.getStoppedByTerrain();
            rockLife = player.getLife();
            effects.addProjectileNow(fromX + 22, y, 0, shooter, SandSpitter.SHOT_SPEED, SandSpitter.SHOT_RANGE);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC5 terrain: spitter at (%.0f, %.0f), player at (%.0f, %.0f), %d rock tiles between (from "
                            + "x %.0f to %.0f); spit fired at the player", NAME, fromX, y, toX, y, run.length(),
                    run.column() * (double) size, (run.column() + run.length()) * (double) size));
        }

        private void rock() {
            if (effects.countProjectiles() > 0 && phaseUpdates < 120) {
                return;
            }
            double[] end = effects.getLastEnd();
            boolean stopped = effects.getStoppedByTerrain() > stoppedBefore;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC5 terrain: %s at %s (tile %s); player life %.2f -> %.2f (no damage = %b)",
                    NAME, stopped ? "stopped by terrain" : "NOT stopped by terrain", xy(end),
                    end == null ? "none" : CollisionRules.kindName(CollisionRules.kindAt(zone.getInstance().getMap(),
                            end[0], end[1])), rockLife, player.getLife(), player.getLife() >= rockLife));
            zone.getInstance().removeMonstersNowIf(monster -> true);
            startBlocker();
        }

        // A Drowned standing halfway between a spitter (200 px) and the player.
        private void startBlocker() {
            placePlayer(stripX, stripY);
            spitter = new SandSpitter(stripX + 200, stripY, 3803, 1);
            zone.prepare(spitter);
            spitter.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(spitter);
            // Test only: no loot from this one, so the label of a drop doesn't cover its body (AC8).
            spitter.setDropsNothing(true);
            blocker = new StandingMonster(stripX + 100, stripY, 3804);
            zone.prepare(blocker);
            zone.getInstance().addMonsterNow(blocker);
            blockerLife = blocker.getLife();
            shotsAtStart = spitter.getShotsFired();
            next(Phase.BLOCKER);
        }

        private void blocker() {
            int fired = spitter.getShotsFired() - shotsAtStart;
            if (fired >= 2 && effects.countProjectiles() == 0 || phaseUpdates > 400) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC5 a Drowned in the line of fire (100 px from both): %d spits fired through it; its life "
                                + "%.2f -> %.2f: monster hit by spitter shot = %b",
                        NAME, fired, blockerLife, blocker.getLife(), blocker.getLife() < blockerLife));
                zone.getInstance().removeMonsterNow(blocker);
                // AC8: a hit of 8 on its 15 life (stun chance 2 x 8 / 15, over 1): it flinches.
                spitter.setNoticeRange(0);
                spitter.takeHit(Damage.physical(8));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC8 a stunning hit of 8 on the spitter (life now %.1f / %.0f): sheet %s (flinch = %b)",
                        NAME, spitter.getLife(), spitter.getMaximumLife(), spitter.getState(),
                        spitter.getState() == Creature.State.FLINCH));
                next(Phase.BODY);
            }
        }

        private void body() {
            if (phaseUpdates == 20) {
                zone.strike(spitter, Damage.physical(100));
                deathAt = phaseUpdates;
                FrameCapture.note(NAME + ": AC8 killed by a hit of 100: sheet " + spitter.getState());
            }
            if (deathAt >= 0 && phaseUpdates == deathAt + spitter.getStateDuration(Creature.State.DEATH) + 20) {
                FrameCapture.request("sand_spitter_dead");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC8 %d updates after the kill: sheet = %s, last frame = %b (death sheet %d updates); the "
                                + "body stays in the zone = %b; shot sand_spitter_dead.png", NAME,
                        phaseUpdates - deathAt, spitter.getState() == Creature.State.DEATH ? "death" : spitter.getState(),
                        spitter.getStateProgress() >= 1, spitter.getStateDuration(Creature.State.DEATH),
                        zone.getInstance().getMonsters().contains(spitter)));
            }
            if (deathAt >= 0 && phaseUpdates == deathAt + spitter.getStateDuration(Creature.State.DEATH) + 25) {
                zone.getInstance().removeMonstersNowIf(monster -> true);
                startCrowd();
            }
        }

        // Ten spitters around the player, all awake and spitting (AC9).
        private void startCrowd() {
            placePlayer(stripX + 200, stripY);
            for (int i = 0; i < 10; i++) {
                SandSpitter one = new SandSpitter(player.getFeetX(), player.getFeetY(), 3810 + i, 1);
                placeBeside(zone, player, one, Math.PI * 2 * i / 10, 150 + 10 * i);
                crowd.add(one);
            }
            next(Phase.CROWD);
        }

        private void crowd() {
            // Test only: the player is kept alive under ten spitters.
            player.refillInTown();
            if (phaseUpdates == 60) {
                crowdShotsBefore = 0;
                for (SandSpitter one : crowd) {
                    crowdShotsBefore += one.getShotsFired();
                }
            }
            if (phaseUpdates > 60) {
                frames.add(game.getLastFrameMillis());
            }
            if (phaseUpdates == 60 + 300) {
                int shots = -crowdShotsBefore;
                int inBand = 0;
                for (SandSpitter one : crowd) {
                    shots += one.getShotsFired();
                    double d = Math.hypot(one.getFeetX() - player.getFeetX(), one.getFeetY() - player.getFeetY());
                    inBand += d >= SandSpitter.MIN_DISTANCE && d <= SandSpitter.MAX_DISTANCE ? 1 : 0;
                }
                FrameCapture.request("sand_spitter_crowd");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: AC9 ten Sand Spitters awake around the player: %d spits in 300 updates, %d of 10 in their "
                                + "band at the end", NAME, shots, inBand));
                FrameCapture.note(frameTimeSummary(NAME + ": AC9 ten spitters firing", frames));
                FrameCapture.note(frameLimits(NAME + ": AC9", frames));
                FrameCapture.note(NAME + ": player life refills (test only) outside the crowd phase: " + refills);
                next(Phase.DONE);
            }
        }

        private double distance() {
            return Math.hypot(spitter.getFeetX() - player.getFeetX(), spitter.getFeetY() - player.getFeetY());
        }

        private void placePlayer(double x, double y) {
            player.placeAt(x, y);
            player.stop();
            zone.walkTo(x, y);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            game.getMouse().placeAt(160, 900);
        }

        // Open ground for the player and STRIP px to its right (a band 60 px high), away from the
        // NPCs: the nearest such spot around the player's start.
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
            throw new IllegalStateException("No open strip for the Sand Spitter");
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

    // Spec 038, AC6-AC7: the packs of 20 new instances of the Strand (kind, size, rarity kind of
    // each), the share of Sand Spitter packs; a spitter pack on screen and its name plate on
    // hover; then the Strand left and entered again within 10 minutes (the cache's clock moved
    // by hand), the packs compared.
    static class SandSpitterPacks implements CaptureScenario {
        private static final String NAME = "sand_spitter_packs";
        private static final long MINUTE = 60 * 1000;
        private static final int INSTANCES = 20;
        private final long[] now = {0};
        private final InstanceCache cache = new InstanceCache(() -> now[0]);
        private AreaInstance before;
        private String packsBefore;
        private MonsterPack shown;
        private int trip;
        private int wait;

        @Override
        public InstanceCache makeInstanceCache() {
            return cache;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (trip == 1) {
                if (zone == null && wait++ > 10) {
                    now[0] += 5 * MINUTE;
                    game.travelTo("1_1_1");
                    trip = 2;
                }
                return;
            }
            if (zone == null) {
                return;
            }
            AreaInstance instance = zone.getInstance();
            if (trip == 2) {
                if (updatesInZone == 10) {
                    String after = packsText(instance);
                    FrameCapture.note(NAME + ": AC7 back after 5 minutes (fake clock): same instance = "
                            + (instance == before) + ", packs " + instance.getPacks().size());
                    FrameCapture.note(NAME + ": AC7 after reload: same packs = " + after.equals(packsBefore)
                            + " (each pack's monster kind, size, rarity kind and every member's kind, rarity, name, "
                            + "modifiers and spawn point compared)");
                } else if (updatesInZone == 12) {
                    game.stop();
                }
                return;
            }
            // The 20 test instances are made after the shots, and the shots wait a second after
            // the jump to the pack, so neither cost shows in the FPS counter of the pictures.
            switch (updatesInZone) {
                case 31 -> {
                    logPacks("the instance played", instance);
                    shown = spitterPack(instance);
                    goTo(game, zone, shown);
                }
                case 100 -> {
                    FrameCapture.request(NAME);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: AC6 shot %s.png: the camera on a %s Sand Spitter pack of %d at (%.0f, %.0f): %s",
                            NAME, NAME, shown.kind(), shown.members().size(), shown.centreX(), shown.centreY(),
                            shown.describe()));
                }
                case 102 -> pointAt(game, zone, shown.members().get(0));
                case 108 -> {
                    FrameCapture.request("sand_spitter_plate");
                    Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                    FrameCapture.note(NAME + ": AC6 shot sand_spitter_plate.png: hovered "
                            + (hovered == null ? "nothing" : "\"" + hovered.getName() + "\" (" + hovered.getTypeName()
                            + ", " + hovered.getRarity() + "), the pack's first member = "
                            + (hovered == shown.members().get(0))));
                }
                case 110 -> logInstances(instance.getArea());
                case 112 -> {
                    game.getMouse().release();
                    before = instance;
                    packsBefore = packsText(instance);
                    trip = 1;
                    game.leaveToBlankScreen();
                    FrameCapture.note(NAME + ": AC7 left the Strand (kept by the cache); the clock moves 5 minutes");
                }
                default -> { }
            }
        }

        // AC6: 20 new instances (seeds 1 to 20), every pack listed; the totals over all of them.
        private void logInstances(AreaDefinition area) {
            int packs = 0;
            int spitterPacks = 0;
            boolean sizesRight = true;
            boolean everyHasMagicAndRare = true;
            boolean onePackOneKind = true;
            long start = System.nanoTime();
            for (int seed = 1; seed <= INSTANCES; seed++) {
                AreaInstance made = new AreaInstance(area, seed);
                int[] counts = logPacks("instance " + seed, made);
                packs += counts[0];
                spitterPacks += counts[1];
                everyHasMagicAndRare &= counts[2] > 0 && counts[3] > 0;
                sizesRight &= counts[4] == 0;
                onePackOneKind &= counts[5] == 0;
            }
            double share = 100.0 * spitterPacks / Math.max(1, packs);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC6 over %d instances: %d packs, %d Sand Spitter packs = %.1f%% (20..47: %b, expected 50/150 = "
                            + "33%%); every pack 1..3 monsters (rare-led 2..4) = %b; every pack one kind of monster = %b; "
                            + "every instance has a magic and a rare-led pack = %b (%.0f ms to make them)",
                    NAME, INSTANCES, packs, spitterPacks, share, share >= 20 && share <= 47, sizesRight, onePackOneKind,
                    everyHasMagicAndRare, (System.nanoTime() - start) / 1e6));
        }

        // One line per pack; returns {packs, spitter packs, magic packs, rare-led packs, packs of
        // a wrong size, packs mixing two kinds}.
        private int[] logPacks(String label, AreaInstance instance) {
            int[] counts = new int[6];
            StringBuilder line = new StringBuilder();
            for (MonsterPack pack : instance.getPacks()) {
                counts[0]++;
                boolean spitters = pack.monsterKind().equals(SandSpitter.KIND);
                counts[1] += spitters ? 1 : 0;
                counts[2] += pack.kind() == MonsterPack.Kind.MAGIC ? 1 : 0;
                counts[3] += pack.kind() == MonsterPack.Kind.RARE_LED ? 1 : 0;
                int extra = pack.kind() == MonsterPack.Kind.RARE_LED ? 1 : 0;
                int size = pack.members().size();
                counts[4] += size < 1 + extra || size > 3 + extra ? 1 : 0;
                for (Monster member : pack.members()) {
                    if (!member.getTypeName().equals(pack.monsterKind())) {
                        counts[5]++;
                        break;
                    }
                }
                line.append(line.length() == 0 ? "" : "; ").append(spitters ? "Sand Spitter" : "Drowned").append(' ')
                        .append(size).append(' ').append(pack.kind());
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "%s: AC6 %s: %d packs (%d Sand Spitter, %d magic, %d rare-led): %s",
                    NAME, label, counts[0], counts[1], counts[2], counts[3], line));
            return counts;
        }

        // A spitter pack for the shot: two or more together, away from Hillock, if there is one.
        private static MonsterPack spitterPack(AreaInstance instance) {
            MonsterPack fallback = null;
            for (MonsterPack pack : instance.getPacks()) {
                if (!pack.monsterKind().equals(SandSpitter.KIND)) {
                    continue;
                }
                if (fallback == null) {
                    fallback = pack;
                }
                if (pack.members().size() >= 2 && pack.kind() != MonsterPack.Kind.RARE_LED && farFromBoss(instance, pack)) {
                    return pack;
                }
            }
            if (fallback == null) {
                throw new IllegalStateException("No Sand Spitter pack in this instance");
            }
            return fallback;
        }

        private static boolean farFromBoss(AreaInstance instance, MonsterPack pack) {
            for (Monster monster : instance.getMonsters()) {
                if (monster.isUnique() && Math.hypot(monster.getFeetX() - pack.centreX(),
                        monster.getFeetY() - pack.centreY()) < 1600) {
                    return false;
                }
            }
            return true;
        }

        // The player left of the pack, the pack right of the screen's middle (clear of the
        // name plate); its members don't notice the player, so they stay put for the shots.
        private static void goTo(ExileGame game, ZoneScene zone, MonsterPack pack) {
            for (Monster monster : pack.members()) {
                monster.setNoticeRange(0);
            }
            game.getPlayer().placeAt(pack.centreX() - 330, pack.centreY() + 40);
            game.getPlayer().stop();
            zone.walkTo(pack.centreX() - 330, pack.centreY() + 40);
            paintGroundAround(zone, game.getPlayer());
            game.getMouse().placeAt(160, 900);
        }

        private static String packsText(AreaInstance instance) {
            StringBuilder text = new StringBuilder();
            for (MonsterPack pack : instance.getPacks()) {
                text.append(pack.describe()).append('\n');
            }
            return text.toString();
        }
    }
}
