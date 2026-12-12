package scenarios;

import Engine.Camera;
import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.ActorSprite;
import Exile.actors.Cannibal;
import Exile.actors.Creature;
import Exile.actors.MonsterStats;
import Exile.actors.Player;
import Exile.combat.Damage;
import Exile.combat.Defences;
import Exile.combat.Stat;
import Exile.effects.FireMortars;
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

// The capture scenarios of spec 152-cannibal-fire-throw: the fire-throwing male and female Cannibals of The Coast
// (T:monstervarieties r2967, r2931) lob burning wood (T:grantedeffects r2278 ScavengerThrowFire) at the spot where the
// player stood, where it bursts. Shown on The Twilight Strand at The Coast's level 2. The rolls' totals are logged by
// spec 134's helper, the sheets by spec 146's, the strip found by spec 134's finder.
public final class Spec152CannibalFireThrow {
    private static final int COAST_LEVEL = 2;
    private static final Cannibal.Variety[] SEXES = {Cannibal.Variety.FIRE_THROWER_MALE,
            Cannibal.Variety.FIRE_THROWER_FEMALE};

    private Spec152CannibalFireThrow() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("fire_throw_stats", FireThrowStats::new);
        registry.register("fire_throw", FireThrow::new);
    }

    // AC1 and AC2: the throw's numbers and sheets of each fire-thrower, the plain kinds unchanged, the hits.
    static class FireThrowStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                for (Cannibal.Variety sex : SEXES) {
                    logThrow(sex, new Cannibal(0, 0, 1520 + sex.ordinal(), COAST_LEVEL, sex));
                    Spec146CannibalRockThrow.CannibalThrowStats.logSheets(sex);
                }
                for (Cannibal.Variety plain : new Cannibal.Variety[]{Cannibal.Variety.MALE, Cannibal.Variety.FEMALE,
                        Cannibal.Variety.FIRE_EATER}) {
                    FrameCapture.note(String.format(Locale.ROOT, "AC1: %s: throwsFire() %b, throwsRocks() %b", plain,
                            plain.throwsFire(), plain.throwsRocks()));
                }
                FrameCapture.note(String.format(Locale.ROOT, "AC1: MALE rock constants: throw distance %.1f px, rock "
                        + "speed %.2f px per update", Cannibal.THROW_DISTANCE, Cannibal.ROCK_SPEED));
                for (Cannibal.Variety sex : SEXES) {
                    logHits(sex);
                }
                FrameCapture.request("fire_throw_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        private static void logThrow(Cannibal.Variety variety, Cannibal made) {
            Properties settings = ActorSprite.loadSettings(variety.throwSheet() + ".properties");
            int frames = ActorSprite.number(settings, "frameCount");
            int length = frames * ActorSprite.number(settings, "updatesPerFrame");
            FrameCapture.note(String.format(Locale.ROOT, "AC1: %s (\"%s\", normal level %d): throwsFire() %b, "
                            + "throwsRocks() %b; throw distance %.1f px, minimum range %.1f px, impact radius %.1f px, "
                            + "speed %.2f px per update, arc %.0f px (launch height %.0f), fire share %.2f, release "
                            + "moment %.3f, throw sheet %s, frame count %d, length %d updates, attack time %d updates",
                    variety, made.getName(), made.getLevel(), variety.throwsFire(), variety.throwsRocks(),
                    Cannibal.FIRE_THROW_DISTANCE, Cannibal.FIRE_MINIMUM_RANGE, Cannibal.FIRE_IMPACT_RADIUS,
                    Cannibal.FIRE_WOOD_SPEED, FireMortars.ARC, FireMortars.LAUNCH_HEIGHT, Cannibal.FIRE_SHARE,
                    variety.throwMoment(), variety.throwSheet().substring(variety.throwSheet().lastIndexOf('/') + 1),
                    frames, length, made.getAttackRestUpdates()));
        }

        // AC2: the table's hit, then 200 rolls: their totals (spec 134's helper), and their fire share and physical
        // part (200 more rolls of the same thrower).
        private static void logHits(Cannibal.Variety sex) {
            MonsterStats stats = MonsterStats.of(sex.kind(), COAST_LEVEL, Rarity.NORMAL);
            FrameCapture.note(String.format(Locale.ROOT, "AC2: %s level 2 normal: base hit %.2f, range %.2f-%.2f",
                    sex.kind(), stats.baseHit(), stats.minHit(), stats.maxHit()));
            Cannibal thrower = new Cannibal(0, 0, 1524 + sex.ordinal(), COAST_LEVEL, sex);
            logRolls("AC2: 200 rolled fire-throw hits' totals (rollFireThrowHit)", sex.kind(), thrower,
                    () -> Damage.physical(thrower.rollFireThrowHit().total()));
            double smallestShare = 1;
            double largestShare = 0;
            double physical = 0;
            for (int i = 0; i < 200; i++) {
                Damage hit = thrower.rollFireThrowHit();
                double share = hit.fire() / hit.total();
                smallestShare = Math.min(smallestShare, share);
                largestShare = Math.max(largestShare, share);
                physical += hit.physical();
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC2: 200 more rolled fire-throw hits of a normal level 2 %s: "
                            + "fire share smallest %.4f, largest %.4f; physical part mean %.3f", sex.kind(), smallestShare,
                    largestShare, physical / 200));
        }
    }

    // AC3 to AC7: the male, then the female, stands 315 px from the standing Marauder, lobs the wood, walks in and
    // swings once; then 8 fire-throwers chase, throw and swing for 300 updates.
    static class FireThrow implements CaptureScenario {
        private static final String NAME = "fire_throw";
        // After the area's name has faded (AreaBanner.LIFE_UPDATES), so the monster's plate is not drawn over it.
        private static final int START_AT = Exile.ui.AreaBanner.LIFE_UPDATES + 10;
        private static final double START_DISTANCE = 315;
        private static final double STRIP = 520;
        private static final int CROWD_UPDATES = 300;

        private enum Phase { MALE, FEMALE, CROWD, DONE }

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private FireMortars mortars;
        private double stripX;
        private double stripY;
        private Phase phase;
        private int phaseUpdates;
        // One fire-thrower's run (MALE, FEMALE).
        private Cannibal fighter;
        private String label;
        private boolean wasAttacking;
        private int throwStart = -1;
        private int releaseAt = -1;
        private final List<double[]> woodPoints = new ArrayList<>();
        private int middleAt = -1;
        private int landAt = -1;
        private int firstSwing = -1;
        // CROWD
        private final List<Cannibal> crowd = new ArrayList<>();
        private final List<Double> frames = new ArrayList<>();
        private int crowdLandings;
        private int crowdHits;
        private double smallestShare = 1;
        private double largestShare = 0;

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
                SkillEffects effects = zone.getEffects();
                mortars = effects.getFireMortars();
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
            double[] strip = Spec134KelpShoreCrabMonsters.findStrip(zone, player, STRIP, "fire-throwers");
            stripX = strip[0];
            stripY = strip[1];
            player.placeAt(stripX, stripY);
            player.stop();
            zone.walkTo(stripX, stripY);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT, "%s: the player (%s, level %d, maximum life %d, evasion %.0f, "
                            + "armour %.0f, fire resistance %.0f%% (maximum %.0f%%)) stands at (%.0f, %.0f); his life is "
                            + "refilled each update (refillInTown)", NAME, player.getCharacterClass(), player.getLevel(),
                    player.getMaximumLife(), player.getEvasion(), player.getArmour(), fireResistance(),
                    player.getStats().get(Stat.MAXIMUM_FIRE_RESISTANCE), player.getFeetX(), player.getFeetY()));
            start(Phase.MALE, Cannibal.Variety.FIRE_THROWER_MALE, 1527);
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
            woodPoints.clear();
            middleAt = -1;
            landAt = -1;
            firstSwing = -1;
            FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s (normal, level %d) placed at (%.0f, %.0f), %.1f px "
                            + "from the Marauder, open ground %b, PathFinder.isClear to him %b", NAME, ac(), label,
                    fighter.getLevel(), fighter.getFeetX(), fighter.getFeetY(), distance(),
                    zone.isOpenGround(fighter.getFeetX(), fighter.getFeetY()),
                    PathFinder.load(zone.getInstance().getMap(), zone.ground).isClear(fighter.getFeetX(),
                            fighter.getFeetY(), player.getFeetX(), player.getFeetY())));
        }

        private boolean male() {
            return phase == Phase.MALE;
        }

        private String ac() {
            return male() ? "AC3" : "AC4";
        }

        // One fire-thrower: its throw, its wood, its first swing; removed once that swing is over.
        private void watch() {
            boolean attacking = fighter.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking) {
                attackStarted();
            }
            watchWood();
            shootLanding();
            boolean swingOver = firstSwing >= 0 && wasAttacking && !attacking;
            wasAttacking = attacking;
            if (swingOver || phaseUpdates > 1200) {
                if (!swingOver) {
                    FrameCapture.note(NAME + ": " + ac() + " " + label + " did not finish (state " + fighter.getState()
                            + ", fire throws " + fighter.getFireThrowsMade() + ")");
                }
                zone.getInstance().removeMonsterNow(fighter);
                game.getMouse().placeAt(160, 900);
                if (male()) {
                    start(Phase.FEMALE, Cannibal.Variety.FIRE_THROWER_FEMALE, 1528);
                } else {
                    startCrowd();
                }
            }
        }

        private void attackStarted() {
            if (fighter.isThrowing()) {
                if (throwStart < 0) {
                    throwStart = phaseUpdates;
                    if (male()) {
                        pointAt(game, zone, fighter);
                    }
                    FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s throw starts at %.1f px (minimum range "
                                    + "%.1f, throw distance %.1f), sheet %s, update %d of the run", NAME, ac(), label,
                            distance(), Cannibal.FIRE_MINIMUM_RANGE, Cannibal.FIRE_THROW_DISTANCE, shownSheet(fighter),
                            phaseUpdates));
                } else {
                    FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s another throw at %.1f px, %d updates after "
                            + "the first", NAME, ac(), label, distance(), phaseUpdates - throwStart));
                }
                return;
            }
            if (firstSwing < 0) {
                firstSwing = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 %s first melee swing: sheet %s, at %.1f px "
                                + "(attackReach %.1f), %s updates after the throw's start, getFireThrowsMade() %d", NAME,
                        label, shownSheet(fighter), distance(), fighter.getAttackReach(),
                        throwStart < 0 ? "-" : String.valueOf(phaseUpdates - throwStart),
                        fighter.getFireThrowsMade()));
            }
        }

        // The wood: its release, its first steps, the middle of its flight, its landing and what it did.
        private void watchWood() {
            if (releaseAt < 0 && fighter.getFireThrowsMade() > 0) {
                releaseAt = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s wood released %d updates after the throw's "
                                + "start (release moment %.3f of the %d-update sheet)", NAME, ac(), label,
                        releaseAt - throwStart, fighter.getVariety().throwMoment(),
                        fighter.getStateDuration(Creature.State.ATTACK)));
                if (male()) {
                    // On the release: the throwing arm forward and the wood just out of his hand.
                    FrameCapture.request("fire_throw_male");
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot fire_throw_male.png: %d updates into "
                                    + "the throw (the release), sheet %s, facing %s, %.1f px from the Marauder", NAME,
                            phaseUpdates - throwStart, shownSheet(fighter), fighter.getFacing(), distance()));
                }
            }
            if (releaseAt < 0 || landAt >= 0) {
                return;
            }
            FireMortars.InAir wood = woodOf(fighter);
            if (wood != null && woodPoints.size() < 6) {
                woodPoints.add(new double[]{wood.groundX(), wood.groundY()});
                if (woodPoints.size() == 1) {
                    // The update nearest the middle: half its way along the ground, in steps of FIRE_WOOD_SPEED.
                    double length = Math.hypot(player.getFeetX() - wood.groundX(), player.getFeetY() - wood.groundY());
                    middleAt = releaseAt + (int) Math.round(length / 2 / Cannibal.FIRE_WOOD_SPEED);
                    FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s wood leaves (%.1f, %.1f), %.1f px from the "
                                    + "%s's feet, for the Marauder's feet %.1f px away", NAME, ac(), label, wood.groundX(),
                            wood.groundY(), Math.hypot(wood.groundX() - fighter.getFeetX(),
                                    wood.groundY() - fighter.getFeetY()), "thrower", length));
                }
                if (woodPoints.size() == 6) {
                    StringBuilder steps = new StringBuilder();
                    for (int i = 1; i < 6; i++) {
                        steps.append(String.format(Locale.ROOT, " %.3f", Math.hypot(
                                woodPoints.get(i)[0] - woodPoints.get(i - 1)[0],
                                woodPoints.get(i)[1] - woodPoints.get(i - 1)[1])));
                    }
                    FrameCapture.note(NAME + ": " + ac() + " " + label + " wood's distance along the ground per update "
                            + "over its first 5 updates:" + steps);
                }
            }
            if (male() && wood != null && phaseUpdates == middleAt) {
                logMiddle(wood);
            }
            for (FireMortars.Landing landing : mortars.getLandings()) {
                if (landing.thrower() == fighter) {
                    landAt = phaseUpdates;
                    logLanding(landing);
                }
            }
        }

        private void logMiddle(FireMortars.InAir wood) {
            Camera camera = zone.getCamera();
            int x = camera.toScreenX(wood.groundX());
            int y = camera.toScreenY(wood.drawnY());
            int shadowY = camera.toScreenY(wood.groundY());
            double share = Math.hypot(wood.groundX() - woodPoints.get(0)[0], wood.groundY() - woodPoints.get(0)[1])
                    / Math.hypot(player.getFeetX() - woodPoints.get(0)[0], player.getFeetY() - woodPoints.get(0)[1]);
            FrameCapture.request("fire_throw_flight");
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot fire_throw_flight.png: %d updates after the "
                            + "release (share %.3f of the flight): the wood's lift %.1f px, ground point (%.0f, %.0f), "
                            + "screen point (%d, %d), its shadow's screen point (%d, %d): %d screen px under the wood = "
                            + "the lift x the camera's zoom (%.1f x %.1f = %.1f; in world px the shadow is %.1f under "
                            + "it); the male at screen (%d, %d), the Marauder at screen (%d, %d)", NAME,
                    phaseUpdates - releaseAt, share, wood.lift(), wood.groundX(), wood.groundY(), x, y, x, shadowY,
                    shadowY - y, wood.lift(), camera.getZoom(), wood.lift() * camera.getZoom(),
                    wood.groundY() - wood.drawnY(),
                    camera.toScreenX(fighter.getFeetX()), camera.toScreenY(fighter.getFeetY()),
                    camera.toScreenX(player.getFeetX()), camera.toScreenY(player.getFeetY())));
        }

        // AC3 / AC4: when and where it landed; AC5: the roll and what it did.
        private void logLanding(FireMortars.Landing landing) {
            FrameCapture.note(String.format(Locale.ROOT, "%s: %s %s wood landed %d updates after the release at "
                            + "(%.1f, %.1f): %.2f px from the Marauder's feet, within the %.1f px radius %b", NAME, ac(),
                    label, landAt - releaseAt, landing.x(), landing.y(), landing.playerDistance(),
                    Cannibal.FIRE_IMPACT_RADIUS, landing.inRadius()));
            double chance = Defences.chanceToHit(fighter.getAccuracy(), player.getEvasion());
            String outcome = !landing.hit() ? "miss (evaded): no damage" : describeHit(landing);
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 %s landing: the Marauder's evasion %.0f, armour %.0f, "
                            + "fire resistance %.0f%%; the Cannibal's accuracy %.0f, chance to hit %.1f%%; %s", NAME, label,
                    player.getEvasion(), player.getArmour(), fireResistance(), fighter.getAccuracy(), 100 * chance,
                    outcome));
        }

        // fire_throw_land.png, 2 updates after the male's landing (the burst on the Marauder).
        private void shootLanding() {
            if (male() && landAt >= 0 && phaseUpdates - landAt == 2) {
                FrameCapture.request("fire_throw_land");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot fire_throw_land.png: 2 updates after the "
                        + "landing; fire bursts showing %d", NAME, zone.getEffects().countBursts()));
            }
        }

        private String describeHit(FireMortars.Landing landing) {
            Damage hit = landing.damage();
            double fireAfter = hit.fire() * (1 - fireResistance() / 100);
            return String.format(Locale.ROOT, "hit: before defences physical %.3f, fire %.3f (total %.2f, fire share "
                            + "%.4f); life lost %.3f (bounds %.3f-%.3f, within %b)", hit.physical(), hit.fire(), hit.total(),
                    hit.fire() / hit.total(), landing.lifeLost(), fireAfter - 0.05, fireAfter + hit.physical() + 0.05,
                    landing.lifeLost() >= fireAfter - 0.05 && landing.lifeLost() <= fireAfter + hit.physical() + 0.05);
        }

        private FireMortars.InAir woodOf(Cannibal thrower) {
            for (FireMortars.InAir wood : mortars.getInAir()) {
                if (wood.thrower() == thrower) {
                    return wood;
                }
            }
            return null;
        }

        // AC7: 8 fire-throwers (the sexes in turn) on the sand 150 to 430 px from the Marauder.
        private void startCrowd() {
            phase = Phase.CROWD;
            phaseUpdates = 0;
            for (int i = 0; i < 8; i++) {
                Cannibal one = new Cannibal(0, 0, 1530 + i, COAST_LEVEL, SEXES[i % 2]);
                placeBeside(zone, player, one, 0, 150 + 40 * i);
                crowd.add(one);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %s at %.0f px, open ground %b", NAME,
                        SEXES[i % 2].kind(), Math.hypot(one.getFeetX() - player.getFeetX(),
                                one.getFeetY() - player.getFeetY()), zone.isOpenGround(one.getFeetX(), one.getFeetY())));
            }
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            for (FireMortars.Landing landing : mortars.getLandings()) {
                crowdLandings++;
                if (landing.hit()) {
                    crowdHits++;
                    double share = landing.damage().fire() / landing.damage().total();
                    smallestShare = Math.min(smallestShare, share);
                    largestShare = Math.max(largestShare, share);
                }
            }
            if (phaseUpdates == CROWD_UPDATES) {
                int throwsMade = 0;
                int blows = 0;
                for (Cannibal one : crowd) {
                    throwsMade += one.getFireThrowsMade();
                    blows += one.getBlowCount();
                }
                FrameCapture.request("fire_throw_crowd");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 8 fire-throwers for %d updates: fire throws in "
                                + "all %d, landings %d, hits %d, hits' fire share smallest %.4f largest %.4f, blows and "
                                + "throws that came down %d", NAME, CROWD_UPDATES, throwsMade, crowdLandings, crowdHits,
                        crowdHits == 0 ? 0 : smallestShare, largestShare, blows));
                FrameCapture.note(frameTimeSummary(NAME + ": AC7 8 fire-throwers", frames));
                FrameCapture.note(frameLimits(NAME + ": AC7", frames));
                phase = Phase.DONE;
            }
        }

        private double fireResistance() {
            return Math.min(player.getStats().get(Stat.FIRE_RESISTANCE),
                    player.getStats().get(Stat.MAXIMUM_FIRE_RESISTANCE));
        }

        private double distance() {
            return Math.hypot(fighter.getFeetX() - player.getFeetX(), fighter.getFeetY() - player.getFeetY());
        }
    }
}
