package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.GameFiles;
import Exile.actors.ActorSprite;
import Exile.actors.Cannibal;
import Exile.actors.Creature;
import Exile.actors.MonsterStats;
import Exile.actors.Player;
import Exile.combat.Defences;
import Exile.effects.SkillEffects;
import Exile.items.Rarity;
import Exile.world.PathFinder;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.shownSheet;
import static scenarios.Spec134KelpShoreCrabMonsters.logRolls;

// The capture scenarios of spec 146-cannibal-rock-throw: the male and female Cannibals of The Coast throw a rock
// (T:grantedeffects r803 ScavengerThrow) at the player before they close in; the Fire-eater does not. Shown on The
// Twilight Strand at The Coast's level 2. The rolls are logged by spec 134's helper, the strip found by its finder.
public final class Spec146CannibalRockThrow {
    private static final int COAST_LEVEL = 2;
    private static final Cannibal.Variety[] SEXES = {Cannibal.Variety.MALE, Cannibal.Variety.FEMALE};

    private Spec146CannibalRockThrow() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_throw_stats", CannibalThrowStats::new);
        registry.register("cannibal_throw", CannibalThrow::new);
    }

    // AC1 and AC2: the throw's numbers, every sheet of each variety found, the rock's hits and 200 rolls per sex.
    static class CannibalThrowStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                for (Cannibal.Variety variety : Cannibal.Variety.values()) {
                    logThrow(variety, new Cannibal(0, 0, 1460 + variety.ordinal(), COAST_LEVEL, variety));
                    logSheets(variety);
                }
                for (Cannibal.Variety sex : SEXES) {
                    MonsterStats stats = MonsterStats.of(sex.kind(), COAST_LEVEL, Rarity.NORMAL);
                    double factor = Cannibal.ROCK_DAMAGE_FACTOR;
                    FrameCapture.note(String.format(Locale.ROOT, "AC2: %s level 2 normal rock: base hit %.2f (%.2f x "
                                    + "%.2f), range %.2f-%.2f", sex.kind(), stats.baseHit() * factor, stats.baseHit(),
                            factor, stats.minHit() * factor, stats.maxHit() * factor));
                    Cannibal thrower = new Cannibal(0, 0, 1464 + sex.ordinal(), COAST_LEVEL, sex);
                    logRolls("AC2: 200 rolled rock hits (rollThrowHit)", sex.kind(), thrower, thrower::rollThrowHit);
                }
                FrameCapture.request("cannibal_throw_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        private static void logThrow(Cannibal.Variety variety, Cannibal made) {
            if (!variety.throwsRocks()) {
                FrameCapture.note(String.format(Locale.ROOT, "AC1: %s (\"%s\"): throws rocks %b (no ScavengerThrow), "
                        + "throw sheet %s, throws made %d", variety, made.getName(), variety.throwsRocks(),
                        variety.throwSheet(), made.getThrowsMade()));
                return;
            }
            Properties settings = ActorSprite.loadSettings(variety.throwSheet() + ".properties");
            int frames = ActorSprite.number(settings, "frameCount");
            int length = frames * ActorSprite.number(settings, "updatesPerFrame");
            FrameCapture.note(String.format(Locale.ROOT, "AC1: %s (\"%s\"): throws rocks %b; throw distance %.1f px "
                            + "(attackReach %.1f), rock speed %.2f px per update, rock range %.1f px, release moment "
                            + "%.3f, damage factor %.2f, throw sheet %s, frame count %d, length %d updates, attack time "
                            + "%d updates", variety, made.getName(), variety.throwsRocks(), Cannibal.THROW_DISTANCE,
                    made.getAttackReach(), Cannibal.ROCK_SPEED, Cannibal.ROCK_RANGE, variety.throwMoment(),
                    Cannibal.ROCK_DAMAGE_FACTOR, variety.throwSheet().substring(variety.throwSheet().lastIndexOf('/') + 1),
                    frames, length, made.getAttackRestUpdates()));
        }

        // Specs 152 and 153 call it too.
        static void logSheets(Cannibal.Variety variety) {
            String[] sheets = variety.allSheets();
            StringBuilder found = new StringBuilder();
            boolean all = true;
            for (String sheet : sheets) {
                boolean properties = GameFiles.exists(sheet + ".properties");
                boolean png = GameFiles.exists(sheet + ".png");
                all &= properties && png;
                found.append(String.format(Locale.ROOT, " %s (.properties %b, .png %b);", sheet, properties, png));
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC1: %s uses %d sheets, all found %b:%s", variety,
                    sheets.length, all, found));
        }
    }

    // AC3 to AC7: the male, then the female, walks at the standing Marauder from 450-500 px, throws once and closes in
    // to swing; then 8 Cannibals chase, throw and swing for 300 updates.
    static class CannibalThrow implements CaptureScenario {
        private static final String NAME = "cannibal_throw";
        // After the area's name has faded (AreaBanner.LIFE_UPDATES), so the monster's plate in the shots is not
        // drawn over it.
        private static final int START_AT = Exile.ui.AreaBanner.LIFE_UPDATES + 10;
        private static final double START_DISTANCE = 475;
        private static final double STRIP = 520;
        private static final int AFTER_SWING = 260;
        private static final int CROWD_UPDATES = 300;

        private enum Phase { MALE, FEMALE, CROWD, DONE }

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private SkillEffects effects;
        private double stripX;
        private double stripY;
        private Phase phase;
        private int phaseUpdates;
        // One Cannibal's run (MALE, FEMALE).
        private Cannibal fighter;
        private String label;
        private boolean wasAttacking;
        private int throwStart = -1;
        private int releaseAt = -1;
        private final List<double[]> rockPositions = new ArrayList<>();
        private int rockEnd = -1;
        private SkillEffects.MonsterShot shotBefore;
        private int terrainBefore;
        private int firstSwing = -1;
        private int swingsAfter;
        private final StringBuilder swingSheets = new StringBuilder();
        // CROWD
        private final List<Cannibal> crowd = new ArrayList<>();
        private final List<Double> frames = new ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null || updatesInZone < START_AT) {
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
            switch (phase) {
                case MALE, FEMALE -> watch();
                case CROWD -> crowd();
                case DONE -> game.stop();
            }
            // Test only: the Marauder never dies.
            player.refillInTown();
        }

        private void setUp() {
            FrameCapture.allowFrames(4000);
            zone.getInstance().removeMonstersNowIf(monster -> true);
            double[] strip = Spec134KelpShoreCrabMonsters.findStrip(zone, player, STRIP, "Cannibals");
            stripX = strip[0];
            stripY = strip[1];
            player.placeAt(stripX, stripY);
            player.stop();
            zone.walkTo(stripX, stripY);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT, "%s: the player (%s, level %d, maximum life %d, evasion %.0f, "
                            + "armour %.0f) stands at (%.0f, %.0f); his life is refilled each update (refillInTown)", NAME,
                    player.getCharacterClass(), player.getLevel(), player.getMaximumLife(), player.getEvasion(),
                    player.getArmour(), player.getFeetX(), player.getFeetY()));
            start(Phase.MALE, Cannibal.Variety.MALE, 1466);
        }

        private void start(Phase to, Cannibal.Variety sex, long seed) {
            phase = to;
            phaseUpdates = 0;
            label = sex.kind();
            fighter = new Cannibal(stripX + START_DISTANCE, stripY, seed, COAST_LEVEL, sex);
            zone.prepare(fighter);
            fighter.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(fighter);
            wasAttacking = false;
            throwStart = -1;
            releaseAt = -1;
            rockPositions.clear();
            rockEnd = -1;
            firstSwing = -1;
            swingsAfter = 0;
            swingSheets.setLength(0);
            String ac = to == Phase.MALE ? "AC3" : "AC5";
            FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s (normal, level %d) placed at (%.0f, %.0f), %.1f px "
                            + "from the Marauder, open ground %b, PathFinder.isClear to him %b", NAME, ac, label,
                    fighter.getLevel(), fighter.getFeetX(), fighter.getFeetY(), distance(),
                    zone.isOpenGround(fighter.getFeetX(), fighter.getFeetY()),
                    PathFinder.load(zone.getInstance().getMap(), zone.ground).isClear(fighter.getFeetX(),
                            fighter.getFeetY(), player.getFeetX(), player.getFeetY())));
        }

        // One Cannibal: its throw, its rock, its first swing (and for the male the swings of the next 260 updates).
        private void watch() {
            boolean male = phase == Phase.MALE;
            String ac = male ? "AC3" : "AC5";
            boolean attacking = fighter.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking) {
                attackStarted(male, ac);
            }
            wasAttacking = attacking;
            if (throwStart >= 0 && phaseUpdates - throwStart == 20) {
                FrameCapture.request(male ? "cannibal_throw_male" : "cannibal_throw_female");
                FrameCapture.note(String.format(Locale.ROOT, "%s: %s shot cannibal_throw_%s.png: %d updates into the "
                                + "throw, sheet %s, facing %s, %.1f px from the Marauder", NAME, ac, male ? "male" : "female",
                        phaseUpdates - throwStart, shownSheet(fighter), fighter.getFacing(), distance()));
            }
            watchRock(male, ac);
            boolean done = male ? firstSwing >= 0 && phaseUpdates - firstSwing >= AFTER_SWING : firstSwing >= 0;
            if (done || phaseUpdates > 1200) {
                if (male) {
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 %s over the %d updates after the first swing: "
                                    + "getThrowsMade() %d, more swings %d, their sheets%s", NAME, label, AFTER_SWING,
                            fighter.getThrowsMade(), swingsAfter, swingSheets));
                }
                if (!done) {
                    FrameCapture.note(NAME + ": " + ac + " " + label + " did not finish (state " + fighter.getState()
                            + ", throws " + fighter.getThrowsMade() + ")");
                }
                zone.getInstance().removeMonsterNow(fighter);
                game.getMouse().placeAt(160, 900);
                if (male) {
                    start(Phase.FEMALE, Cannibal.Variety.FEMALE, 1467);
                } else {
                    startCrowd();
                }
            }
        }

        private void attackStarted(boolean male, String ac) {
            if (fighter.isThrowing()) {
                if (throwStart < 0) {
                    throwStart = phaseUpdates;
                    shotBefore = effects.getLastMonsterShot();
                    terrainBefore = effects.getStoppedByTerrain();
                    pointAt(game, zone, fighter);
                    FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s throw starts at %.1f px (throw distance "
                                    + "%.1f, attackReach %.1f), sheet %s, update %d of the run", NAME, ac, label,
                            distance(), Cannibal.THROW_DISTANCE, fighter.getAttackReach(), shownSheet(fighter),
                            phaseUpdates));
                } else {
                    FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s another throw at %.1f px, %d updates after "
                            + "the first", NAME, ac, label, distance(), phaseUpdates - throwStart));
                }
                return;
            }
            if (firstSwing < 0) {
                firstSwing = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s first melee swing: sheet %s, at %.1f px "
                                + "(attackReach %.1f), %s updates after the throw's start", NAME, male ? "AC4" : "AC5",
                        label, shownSheet(fighter), distance(), fighter.getAttackReach(),
                        throwStart < 0 ? "-" : String.valueOf(phaseUpdates - throwStart)));
            } else if (phaseUpdates - firstSwing <= AFTER_SWING) {
                swingsAfter++;
                swingSheets.append(String.format(Locale.ROOT, " %s (%d updates after the first)", shownSheet(fighter),
                        phaseUpdates - firstSwing));
            }
        }

        // The rock: its release, its first steps, the shot 8 updates after the release, its end and what it did.
        private void watchRock(boolean male, String ac) {
            if (releaseAt < 0 && fighter.getThrowsMade() > 0) {
                releaseAt = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s rock released %d updates after the throw's start "
                                + "(release moment %.3f of the %d-update sheet), rock speed %.2f, range %.1f", NAME, ac,
                        label, releaseAt - throwStart, fighter.getVariety().throwMoment(),
                        fighter.getStateDuration(Creature.State.ATTACK), Cannibal.ROCK_SPEED, Cannibal.ROCK_RANGE));
            }
            if (releaseAt < 0 || rockEnd >= 0) {
                return;
            }
            List<double[]> flying = effects.getProjectilePositions();
            if (!flying.isEmpty() && rockPositions.size() < 6) {
                rockPositions.add(flying.get(0));
                if (rockPositions.size() == 6) {
                    StringBuilder steps = new StringBuilder();
                    for (int i = 1; i < 6; i++) {
                        steps.append(String.format(Locale.ROOT, " %.2f", Math.hypot(
                                rockPositions.get(i)[0] - rockPositions.get(i - 1)[0],
                                rockPositions.get(i)[1] - rockPositions.get(i - 1)[1])));
                    }
                    FrameCapture.note(NAME + ": " + ac + " " + label + " rock's distance per update over its first 5 "
                            + "updates:" + steps);
                }
            }
            if (male && phaseUpdates - releaseAt == 8) {
                FrameCapture.request("cannibal_rock");
                double[] rock = flying.isEmpty() ? null : flying.get(0);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC3 shot cannibal_rock.png: 8 updates after the "
                                + "release; the rock %s; the male %.1f px from the Marauder, sheet %s", NAME,
                        rock == null ? "no longer in flight" : String.format(Locale.ROOT, "at (%.0f, %.0f), %.1f px from "
                                        + "the male and %.1f px from the Marauder", rock[0], rock[1],
                                Math.hypot(rock[0] - fighter.getFeetX(), rock[1] - fighter.getFeetY()),
                                Math.hypot(rock[0] - player.getFeetX(), rock[1] - player.getFeetY())),
                        distance(), shownSheet(fighter)));
            }
            if (flying.isEmpty()) {
                rockEnd = phaseUpdates;
                logRockEnd(male, ac);
            }
        }

        private void logRockEnd(boolean male, String ac) {
            SkillEffects.MonsterShot shot = effects.getLastMonsterShot();
            boolean onMarauder = shot != null && shot != shotBefore && shot.shooter() == fighter;
            boolean terrain = effects.getStoppedByTerrain() > terrainBefore;
            FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s rock ended %d updates after the release, on the "
                            + "Marauder %b, stopped by terrain %b", NAME, ac, label, rockEnd - releaseAt, onMarauder,
                    terrain));
            double chance = Defences.chanceToHit(fighter.getAccuracy(), player.getEvasion());
            String outcome = !onMarauder ? "no shot record"
                    : shot.hit() ? String.format(Locale.ROOT, "hit: damage before armour %.1f (MonsterShot), life lost "
                    + "%.2f", shot.damage().physical(), shot.lifeLost()) : "miss (evaded): no damage";
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s rock: the Marauder's evasion %.0f, the Cannibal's "
                            + "accuracy %.0f, chance to hit %.1f%%; %s", NAME, label, player.getEvasion(),
                    fighter.getAccuracy(), 100 * chance, outcome));
        }

        // AC7: 8 Cannibals (the sexes in turn) on the sand 150 to 430 px from the Marauder.
        private void startCrowd() {
            phase = Phase.CROWD;
            phaseUpdates = 0;
            for (int i = 0; i < 8; i++) {
                Cannibal one = new Cannibal(0, 0, 1470 + i, COAST_LEVEL, SEXES[i % 2]);
                placeBeside(zone, player, one, 0, 150 + 40 * i);
                crowd.add(one);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s at %.0f px, open ground %b", NAME,
                        SEXES[i % 2].kind(), Math.hypot(one.getFeetX() - player.getFeetX(),
                                one.getFeetY() - player.getFeetY()), zone.isOpenGround(one.getFeetX(), one.getFeetY())));
            }
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            if (phaseUpdates == CROWD_UPDATES) {
                int rocks = 0;
                int blows = 0;
                for (Cannibal one : crowd) {
                    rocks += one.getThrowsMade();
                    blows += one.getBlowCount();
                }
                FrameCapture.request("cannibal_throw_crowd");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 8 Cannibals for %d updates: rocks thrown in all "
                        + "%d, blows and throws that came down %d", NAME, CROWD_UPDATES, rocks, blows));
                FrameCapture.note(frameTimeSummary(NAME + ": AC7 8 Cannibals", frames));
                FrameCapture.note(frameLimits(NAME + ": AC7", frames));
                phase = Phase.DONE;
            }
        }

        private double distance() {
            return Math.hypot(fighter.getFeetX() - player.getFeetX(), fighter.getFeetY() - player.getFeetY());
        }
    }
}
