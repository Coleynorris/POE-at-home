package scenarios;

import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.GameFiles;
import Exile.actors.ActorSprite;
import Exile.actors.Cannibal;
import Exile.actors.Creature;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.Damage;
import Exile.combat.Stat;
import Exile.effects.BreathEffects;
import Exile.effects.FireSprayArt;
import Exile.effects.ParticleFile;
import Exile.effects.SkillEffects;
import Exile.world.PathFinder;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.setStat;
import static scenarios.ScenarioSupport.shownSheet;

// The capture scenarios of spec 153-cannibal-fire-eater-breath: the Cannibal Fire-eater of The Coast breathes fire
// (GTCannibalFlameBreathe with MonsterFlameRedCannibal) at the player, three volleys of four flames drawn with the
// fire spray's particles (FireSprayArt), and swings between breaths. Shown on The Twilight Strand at The Coast's
// level 2. The sheets are listed by spec 146's helper, the strip found by spec 134's finder.
public final class Spec153CannibalFireEaterBreath {
    private static final int COAST_LEVEL = 2;

    private Spec153CannibalFireEaterBreath() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("fireeater_breath_stats", BreathStats::new);
        registry.register("fireeater_breath", Breath::new);
    }

    // AC1 to AC3: the breath's numbers and sheet, every variety's sheets, the hits at level 2 and 200 rolls, the
    // particle file and the fire-spray art.
    static class BreathStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                logNumbers();
                for (Cannibal.Variety variety : Cannibal.Variety.values()) {
                    Cannibal made = new Cannibal(0, 0, 1530 + variety.ordinal(), COAST_LEVEL, variety);
                    FrameCapture.note(String.format(Locale.ROOT, "AC1: %s (\"%s\", normal, level %d): breathes() %b, "
                                    + "breath sheet %s, getBreathsMade() %d", variety, made.getName(), made.getLevel(),
                            variety.breathes(), variety.breathSheet(), made.getBreathsMade()));
                    Spec146CannibalRockThrow.CannibalThrowStats.logSheets(variety);
                }
                logHits();
                logArt();
                FrameCapture.request("fireeater_breath_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        private static void logNumbers() {
            StringBuilder offsets = new StringBuilder();
            for (int i = 0; i < Cannibal.FLAMES_PER_VOLLEY; i++) {
                offsets.append(String.format(Locale.ROOT, " %.2f", Cannibal.flameOffsetDegrees(i)));
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC1: breath distance %.1f px, flame range %.1f px, flame "
                            + "speed %.3f px per update, updates per cast %d, volleys %d, flames per volley %d, offsets "
                            + "(degrees)%s, release update %d, cooldown %d updates, mouth height %.0f px",
                    Cannibal.BREATH_DISTANCE, Cannibal.FLAME_RANGE, Cannibal.FLAME_SPEED, Cannibal.CAST_UPDATES,
                    Cannibal.VOLLEYS, Cannibal.FLAMES_PER_VOLLEY, offsets, Cannibal.RELEASE_UPDATE,
                    Cannibal.BREATH_COOLDOWN, Cannibal.MOUTH_HEIGHT));
            String sheet = Cannibal.Variety.FIRE_EATER.breathSheet();
            Properties settings = ActorSprite.loadSettings(sheet + ".properties");
            FrameCapture.note(String.format(Locale.ROOT, "AC1: breath sheet %s: frame count %d, updates per frame %d, "
                            + "looping %s", sheet.substring(sheet.lastIndexOf('/') + 1),
                    ActorSprite.number(settings, "frameCount"), ActorSprite.number(settings, "updatesPerFrame"),
                    settings.getProperty("looping")));
        }

        private static void logHits() {
            FrameCapture.note(String.format(Locale.ROOT, "AC2: E(2) %.4f, minimum %.0f, maximum %.0f; E(3) %.4f, "
                            + "minimum %.0f, maximum %.0f (T:grantedeffectstatsetsperlevel r22186 BaseResolvedValues [2, 4])",
                    Cannibal.breathEffectiveness(2), Cannibal.breathMinimum(2), Cannibal.breathMaximum(2),
                    Cannibal.breathEffectiveness(3), Cannibal.breathMinimum(3), Cannibal.breathMaximum(3)));
            double multiplier = Exile.actors.MonsterStats.of(Cannibal.Variety.FIRE_EATER.kind(), COAST_LEVEL,
                    Exile.items.Rarity.NORMAL).kind().damagePercent() / 100;
            FrameCapture.note(String.format(Locale.ROOT, "AC2: level 2 normal Fire-eater breath hit range %.1f-%.1f fire "
                            + "(x DamageMultiplier %.2f)", Cannibal.breathMinimum(2) * multiplier,
                    Cannibal.breathMaximum(2) * multiplier, multiplier));
            Cannibal eater = new Cannibal(0, 0, 1536, COAST_LEVEL, Cannibal.Variety.FIRE_EATER);
            int notZero = 0;
            double smallest = Double.MAX_VALUE;
            double largest = 0;
            double total = 0;
            for (int i = 0; i < 200; i++) {
                Damage hit = eater.rollBreathHit();
                notZero += hit.physical() != 0 ? 1 : 0;
                smallest = Math.min(smallest, hit.fire());
                largest = Math.max(largest, hit.fire());
                total += hit.fire();
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC2: 200 rolled breath hits (rollBreathHit) of a normal level 2 "
                            + "Fire-eater: rolls with physical other than 0: %d; fire smallest %.1f, largest %.1f, mean %.3f",
                    notZero, smallest, largest, total / 200));
        }

        private static void logArt() {
            FireSprayArt art = FireSprayArt.get();
            ParticleFile file = art.getFile();
            String from = "-";
            for (String line : GameFiles.readLines(FireSprayArt.PARTICLE_FILE)) {
                if (line.startsWith("from ")) {
                    from = line;
                    break;
                }
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC3: %s: emitters %d, trails %d, distortion %d, textures "
                            + "found %d; `%s`", FireSprayArt.PARTICLE_FILE, file.declaredCount("emitters"),
                    file.declaredCount("trails"), file.declaredCount("distortion"), file.declaredCount("textures_found"),
                    from));
            StringBuilder notDrawn = new StringBuilder();
            for (Map.Entry<ParticleFile.Emitter, String> each : art.getNotDrawn().entrySet()) {
                notDrawn.append(" ").append(each.getKey().label()).append(" (").append(each.getValue()).append(");");
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC3: fire-spray art (animation %s): emitters drawn %d, not "
                            + "drawn %d:%s", FireSprayArt.ANIMATION, art.getPhase().getSources().size(),
                    art.getNotDrawn().size(), notDrawn));
            FrameCapture.note(String.format(Locale.ROOT, "AC3: textures of the drawn emitters loaded %d of %d %s, "
                            + "missing %d %s; nothing else missing: %s", art.loadedTextures().size(),
                    art.getPhase().getSources().size(), art.loadedTextures(), art.missingTextures().size(),
                    art.missingTextures(), art.getMissing()));
        }
    }

    // AC3 to AC8: one Fire-eater walks at the standing Marauder from 450-500 px, breathes, swings, breathes again and
    // swings; then 2 Fire-eaters chase, breathe and swing for 300 updates.
    static class Breath implements CaptureScenario {
        private static final String NAME = "fireeater_breath";
        // After the area's name has faded (AreaBanner.LIFE_UPDATES), so the plate in the shots is not drawn over it.
        private static final int START_AT = Exile.ui.AreaBanner.LIFE_UPDATES + 10;
        private static final double START_DISTANCE = 475;
        private static final double STRIP = 520;
        private static final int SHOT_AFTER_RELEASE = 6;
        private static final int CROWD_UPDATES = 300;

        private enum Phase { FIGHT, CROWD, DONE }

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private SkillEffects effects;
        private BreathEffects breaths;
        private double stripX;
        private double stripY;
        private Phase phase;
        private int phaseUpdates;
        // FIGHT
        private Cannibal fighter;
        private int breathsSeen;
        private int firstStart = -1;
        private int firstEnd = -1;
        private int secondStart = -1;
        private int secondEnd = -1;
        private double[] feetAtStart;
        private double moved;
        private final java.util.TreeSet<String> breathSheets = new java.util.TreeSet<>();
        private int volleysSeen;
        private int hitsSeen;
        private final Map<BreathEffects.Volley, Integer> releasedAt = new HashMap<>();
        private final List<BreathEffects.Volley> firstVolleys = new ArrayList<>();
        private BreathEffects.Flame tracked;
        private final List<double[]> trackedPoints = new ArrayList<>();
        private int mostOneFlame;
        private boolean wasAttacking;
        private int swingsAfterFirst;
        private boolean swingAfterSecond;
        private int blowsSeen;
        private boolean hitShot;
        private int breathShotAt = -1;
        // CROWD
        private final List<Cannibal> crowd = new ArrayList<>();
        private final List<Double> frames = new ArrayList<>();
        private int crowdHitsBefore;
        private int crowdMostParticles;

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
                breaths = effects.getBreaths();
                setUp();
                return;
            }
            phaseUpdates++;
            switch (phase) {
                case FIGHT -> fight();
                case CROWD -> crowd();
                case DONE -> game.stop();
            }
            // Test only: the Marauder never dies.
            player.refillInTown();
        }

        private void setUp() {
            FrameCapture.allowFrames(4000);
            zone.getInstance().removeMonstersNowIf(monster -> true);
            double[] strip = Spec134KelpShoreCrabMonsters.findStrip(zone, player, STRIP, "Fire-eaters");
            stripX = strip[0];
            stripY = strip[1];
            player.placeAt(stripX, stripY);
            player.stop();
            zone.walkTo(stripX, stripY);
            player.face(Engine.Facing.RIGHT);
            paintGroundAround(zone, player);
            game.getMouse().placeAt(160, 900);
            // Test only: no armour and no evasion, so his swing's life lost is its rolled hit (as spec 145's fight).
            setStat(player, Stat.ARMOUR, 0);
            setStat(player, Stat.EVASION, 0);
            FrameCapture.note(String.format(Locale.ROOT, "%s: the player (%s, level %d, maximum life %d) stands at "
                            + "(%.0f, %.0f); armour %.0f and evasion %.0f set for the test; fire resistance %.0f%% "
                            + "(maximum %.0f%%); his life is refilled each update (refillInTown)", NAME,
                    player.getCharacterClass(), player.getLevel(), player.getMaximumLife(), player.getFeetX(),
                    player.getFeetY(), player.getArmour(), player.getEvasion(), fireResistance(),
                    player.getStats().get(Stat.MAXIMUM_FIRE_RESISTANCE)));
            fighter = new Cannibal(stripX + START_DISTANCE, stripY, 1537, COAST_LEVEL, Cannibal.Variety.FIRE_EATER);
            zone.prepare(fighter);
            fighter.face(Engine.Facing.LEFT);
            zone.getInstance().addMonsterNow(fighter);
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 Fire-eater (normal, level %d) placed at (%.0f, %.0f), "
                            + "%.1f px from the Marauder, open ground %b, PathFinder.isClear to him %b", NAME,
                    fighter.getLevel(), fighter.getFeetX(), fighter.getFeetY(), distance(fighter),
                    zone.isOpenGround(fighter.getFeetX(), fighter.getFeetY()),
                    PathFinder.load(zone.getInstance().getMap(), zone.ground).isClear(fighter.getFeetX(),
                            fighter.getFeetY(), player.getFeetX(), player.getFeetY())));
            phase = Phase.FIGHT;
            phaseUpdates = 0;
        }

        private void fight() {
            watchBreaths();
            watchVolleys();
            watchHits();
            watchSwings();
            // Done once his swing after the second breath has ended.
            boolean done = swingAfterSecond && !wasAttacking;
            if (done || phaseUpdates > 1500) {
                if (!done) {
                    FrameCapture.note(String.format(Locale.ROOT, "%s: the fight did not finish (state %s, breaths %d, "
                            + "swings %d)", NAME, fighter.getState(), fighter.getBreathsMade(), swingsAfterFirst));
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC3 most live particles one flame had during the AC4 "
                        + "breath (its flames to their particles' end): %d", NAME, mostOneFlame));
                zone.getInstance().removeMonsterNow(fighter);
                game.getMouse().placeAt(160, 900);
                startCrowd();
            }
        }

        // The breaths' starts and ends, the sheet shown and how far his feet moved during the first.
        private void watchBreaths() {
            if (fighter.getBreathsMade() > breathsSeen) {
                breathsSeen = fighter.getBreathsMade();
                if (breathsSeen == 1) {
                    firstStart = phaseUpdates;
                    feetAtStart = new double[]{fighter.getFeetX(), fighter.getFeetY()};
                    pointAt(game, zone, fighter);
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 breath 1 starts at %.1f px (breath distance "
                                    + "%.1f), sheet %s, facing %s, update %d of the run", NAME, distance(fighter),
                            Cannibal.BREATH_DISTANCE, shownSheet(fighter), fighter.getFacing(), phaseUpdates));
                } else if (breathsSeen == 2) {
                    secondStart = phaseUpdates;
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 breath 2 starts %d updates after breath 1's "
                                    + "start, at %.1f px, sheet %s, getBreathsMade() %d", NAME, secondStart - firstStart,
                            distance(fighter), shownSheet(fighter), fighter.getBreathsMade()));
                }
            }
            if (breathsSeen == 1 && firstEnd < 0) {
                if (fighter.isBreathing()) {
                    breathSheets.add(shownSheet(fighter));
                    moved = Math.max(moved, Math.hypot(fighter.getFeetX() - feetAtStart[0],
                            fighter.getFeetY() - feetAtStart[1]));
                } else {
                    firstEnd = phaseUpdates;
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 breath 1 lasted %d updates; sheets shown "
                                    + "during it %s; his feet moved at most %.2f px over it; state after %s", NAME,
                            firstEnd - firstStart, breathSheets, moved, fighter.getState()));
                }
            }
            if (breathsSeen == 2 && secondEnd < 0 && !fighter.isBreathing()) {
                secondEnd = phaseUpdates;
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 breath 2 lasted %d updates", NAME,
                        secondEnd - secondStart));
            }
            // AC3: the live particles of each flame of the first breath, to their end.
            if (firstStart >= 0 && secondStart < 0) {
                for (List<BreathEffects.Flame> flames : List.of(breaths.getFlying(), breaths.getFading())) {
                    for (BreathEffects.Flame flame : flames) {
                        if (firstVolleys.contains(flame.getVolley())) {
                            mostOneFlame = Math.max(mostOneFlame, flame.countParticles());
                        }
                    }
                }
            }
        }

        // The volleys of the first breath: when each left, its flames' directions, one flame's steps, the shot.
        private void watchVolleys() {
            while (volleysSeen < breaths.getVolleysReleased()) {
                volleysSeen++;
                List<BreathEffects.Volley> kept = breaths.getReleases();
                BreathEffects.Volley volley = kept.get(kept.size() - (breaths.getVolleysReleased() - volleysSeen) - 1);
                releasedAt.put(volley, phaseUpdates);
                if (volley.getShooter() != fighter || secondStart >= 0) {
                    continue;
                }
                firstVolleys.add(volley);
                StringBuilder off = new StringBuilder();
                int count = 0;
                for (BreathEffects.Flame flame : breaths.getFlying()) {
                    if (flame.getVolley() == volley) {
                        count++;
                        off.append(String.format(Locale.ROOT, " %.3f", Math.toDegrees(flame.getAngle() - volley.getAim())));
                        if (tracked == null) {
                            tracked = flame;
                        }
                    }
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 volley %d released %d updates after the breath's "
                                + "start, aim %.2f degrees (at the Marauder's feet), %d flames, each direction minus the "
                                + "aim (degrees):%s", NAME, firstVolleys.size(), phaseUpdates - firstStart,
                        Math.toDegrees(volley.getAim()), count, off));
            }
            if (tracked != null && trackedPoints.size() < 6 && breaths.getFlying().contains(tracked)) {
                trackedPoints.add(tracked.getGroundPoint());
                if (trackedPoints.size() == 6) {
                    StringBuilder steps = new StringBuilder();
                    for (int i = 1; i < 6; i++) {
                        steps.append(String.format(Locale.ROOT, " %.3f", Math.hypot(
                                trackedPoints.get(i)[0] - trackedPoints.get(i - 1)[0],
                                trackedPoints.get(i)[1] - trackedPoints.get(i - 1)[1])));
                    }
                    FrameCapture.note(NAME + ": AC4 one flame's distance along the ground per update over its first 5 "
                            + "updates:" + steps);
                }
            }
            if (firstVolleys.size() >= 2 && breathShotAt < 0
                    && phaseUpdates - releasedAt.get(firstVolleys.get(1)) == SHOT_AFTER_RELEASE) {
                breathShotAt = phaseUpdates;
                FrameCapture.request("fireeater_breath");
                logBreathShot();
            }
        }

        private void logBreathShot() {
            Engine.Camera camera = zone.getCamera();
            StringBuilder points = new StringBuilder();
            int feetX = camera.toScreenX(fighter.getFeetX());
            int marauderX = camera.toScreenX(player.getFeetX());
            int low = Math.min(feetX, marauderX) - 40;
            int high = Math.max(feetX, marauderX) + 40;
            boolean allBetween = true;
            boolean allHeights = true;
            // AC7: 95 world px x the camera's zoom, +-15 screen px.
            double expectedAbove = Cannibal.MOUTH_HEIGHT * camera.getZoom();
            for (BreathEffects.Flame flame : breaths.getFlying()) {
                double[] drawn = flame.getDrawnAt();
                int x = camera.toScreenX(drawn[0]);
                int y = camera.toScreenY(drawn[1]);
                int above = camera.toScreenY(flame.getGroundPoint()[1]) - y;
                allBetween &= x >= low && x <= high;
                allHeights &= Math.abs(above - expectedAbove) <= 15;
                points.append(String.format(Locale.ROOT, " (%d, %d; %d px above its ground point)", x, y, above));
            }
            Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 shot fireeater_breath.png: %d updates after volley 2's "
                            + "release (%d after the breath's start), sheet %s, facing %s; mouse on him %b, plate \"%s\"; "
                            + "his feet's screen x %d, the Marauder's %d; flames in the air %d at screen points:%s; all "
                            + "between the two x (+-40) %b; camera zoom %.3f; all %.0f world px x zoom = %.1f (+-15, "
                            + "%.1f to %.1f) screen px above their ground point %b; live fire-spray particles %d", NAME,
                    SHOT_AFTER_RELEASE, phaseUpdates - firstStart, shownSheet(fighter), fighter.getFacing(),
                    hovered == fighter, hovered == null ? "-" : hovered.getName(), feetX, marauderX,
                    breaths.getFlying().size(), points, allBetween, camera.getZoom(), Cannibal.MOUTH_HEIGHT,
                    expectedAbove, expectedAbove - 15, expectedAbove + 15, allHeights, breaths.countParticles()));
        }

        // The breath hits on the Marauder: one per volley at most.
        private void watchHits() {
            while (hitsSeen < breaths.getHitsMade()) {
                hitsSeen++;
                List<BreathEffects.BreathHit> kept = breaths.getHits();
                BreathEffects.BreathHit hit = kept.get(kept.size() - (breaths.getHitsMade() - hitsSeen) - 1);
                if (hit.volley().getShooter() != fighter) {
                    continue;
                }
                int volley = firstVolleys.indexOf(hit.volley()) + 1;
                Integer released = releasedAt.get(hit.volley());
                double resistance = fireResistance();
                double expected = hit.damage().fire() * (1 - resistance / 100);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 breath hit on the Marauder: volley %s (number %d "
                                + "since the zone began), %s updates after its release, accuracy rolled %b, damage before "
                                + "defences fire %.1f physical %.1f, the Marauder's fire resistance %.0f%%, life lost "
                                + "%.3f (fire x (1 - resistance / 100) = %.3f, difference %.3f)", NAME,
                        volley > 0 ? String.valueOf(volley) : "of breath 2", hit.volley().getNumber(),
                        released == null ? "-" : String.valueOf(phaseUpdates - released), hit.accuracyRolled(),
                        hit.damage().fire(), hit.damage().physical(), resistance, hit.lifeLost(), expected,
                        Math.abs(hit.lifeLost() - expected)));
                if (!hitShot) {
                    hitShot = true;
                    FrameCapture.request("fireeater_breath_hit");
                    Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 shot fireeater_breath_hit.png on the update of "
                                    + "the first hit (%d after the breath's start); flames in the air %d; plate \"%s\"",
                            NAME, phaseUpdates - firstStart, breaths.getFlying().size(),
                            hovered == null ? "-" : hovered.getName()));
                }
            }
            if (firstEnd >= 0 && secondStart < 0 && phaseUpdates == firstEnd + 30) {
                int hits = 0;
                StringBuilder per = new StringBuilder();
                for (BreathEffects.Volley volley : firstVolleys) {
                    hits += volley.hasHit() ? 1 : 0;
                    per.append(String.format(Locale.ROOT, " volley %d hit %b;", firstVolleys.indexOf(volley) + 1,
                            volley.hasHit()));
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 breath 1 hit the Marauder %d times (one per "
                        + "volley at most):%s", NAME, hits, per));
            }
        }

        // The swings after the first breath: the first one, and the one after the second breath.
        private void watchSwings() {
            boolean attacking = fighter.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking && firstStart >= 0) {
                swingsAfterFirst++;
                String which = swingsAfterFirst == 1 ? "first swing" : secondEnd >= 0 ? "swing after breath 2"
                        : "swing " + swingsAfterFirst;
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 %s: sheet %s, at %.1f px (attackReach %.1f), %d "
                                + "updates after breath 1's start%s, getBreathsMade() %d", NAME, which,
                        shownSheet(fighter), distance(fighter), fighter.getAttackReach(), phaseUpdates - firstStart,
                        secondEnd >= 0 ? String.format(Locale.ROOT, ", %d after breath 2 ended", phaseUpdates - secondEnd)
                                : "", fighter.getBreathsMade()));
                if (secondStart >= 0 && secondEnd < 0) {
                    FrameCapture.note(NAME + ": AC6 a swing started during breath 2");
                }
                swingAfterSecond |= secondEnd >= 0;
            }
            wasAttacking = attacking;
            if (fighter.getBlowCount() > blowsSeen) {
                blowsSeen = fighter.getBlowCount();
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 swing %d blow, rolled hit %.1f (life the Marauder "
                        + "lost)", NAME, swingsAfterFirst, player.getLastHitLifeLost()));
            }
        }

        // AC8: 2 Fire-eaters on the sand 250 and 400 px from the Marauder.
        private void startCrowd() {
            phase = Phase.CROWD;
            phaseUpdates = 0;
            crowdHitsBefore = breaths.getHitsMade();
            for (int i = 0; i < 2; i++) {
                Cannibal one = new Cannibal(0, 0, 1540 + i, COAST_LEVEL, Cannibal.Variety.FIRE_EATER);
                placeBeside(zone, player, one, 0, 250 + 150 * i);
                crowd.add(one);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 Fire-eater at %.0f px, open ground %b", NAME,
                        distance(one), zone.isOpenGround(one.getFeetX(), one.getFeetY())));
            }
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            crowdMostParticles = Math.max(crowdMostParticles, breaths.countParticles());
            if (phaseUpdates == CROWD_UPDATES) {
                int started = 0;
                int blows = 0;
                for (Cannibal one : crowd) {
                    started += one.getBreathsMade();
                    blows += one.getBlowCount();
                }
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 2 Fire-eaters for %d updates: breaths started %d, "
                                + "breath hits %d, blows that came down %d, most live fire-spray particles at once %d", NAME,
                        CROWD_UPDATES, started, breaths.getHitsMade() - crowdHitsBefore, blows, crowdMostParticles));
                FrameCapture.note(frameTimeSummary(NAME + ": AC8 2 Fire-eaters", frames));
                FrameCapture.note(frameLimits(NAME + ": AC8", frames));
                phase = Phase.DONE;
            }
        }

        private double fireResistance() {
            return Math.min(player.getStats().get(Stat.FIRE_RESISTANCE),
                    player.getStats().get(Stat.MAXIMUM_FIRE_RESISTANCE));
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }
    }
}
