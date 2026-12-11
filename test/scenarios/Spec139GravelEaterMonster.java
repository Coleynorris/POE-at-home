package scenarios;

import Engine.Facing;
import Engine.FrameCapture;
import Exile.CaptureScenario;
import Exile.ExileGame;
import Exile.actors.Creature;
import Exile.actors.GravelEater;
import Exile.actors.Monster;
import Exile.actors.MonsterStats;
import Exile.actors.Player;
import Exile.actors.SandSpitter;
import Exile.combat.Damage;
import Exile.items.Rarity;
import Exile.world.AreaInstance;
import Exile.world.PathFinder;
import Exile.world.ZoneScene;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.pointAtWorld;
import static scenarios.ScenarioSupport.shownSheet;

// The capture scenarios of spec 139-gravel-eater-monster: the Gravel Eater of The Coast (T:monstervarieties r531)
// hides in the sand, rises when the player comes near and spits from further away than the Strand's Sand Spitter.
// Shown on The Twilight Strand at The Coast's level (2). sand_spitter_shoots and sand_spitter_packs (spec 038) are
// the Strand spitter's baseline.
public final class Spec139GravelEaterMonster {
    private static final int COAST_LEVEL = 2;

    private Spec139GravelEaterMonster() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("gravel_eater_stats", GravelEaterStats::new);
        registry.register("gravel_eater_wake", GravelEaterWake::new);
    }

    // AC1 to AC3: the kind lines, the level 2 numbers and hits, and a Gravel Eater and a Strand spitter built.
    static class GravelEaterStats implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (game.getCurrentZone() == null) {
                return;
            }
            if (updatesInZone == 30) {
                logKinds();
                logLevelTwo();
                logRolls();
                logObjects(game.getCurrentZone());
                FrameCapture.request("gravel_eater_stats");
            } else if (updatesInZone == 32) {
                game.stop();
            }
        }

        // AC1: the new kind line and the Strand spitter's.
        private void logKinds() {
            for (String key : new String[]{GravelEater.KIND, SandSpitter.KIND}) {
                MonsterStats.Kind kind = MonsterStats.of(key, 1, Rarity.NORMAL).kind();
                FrameCapture.note(String.format(Locale.ROOT, "AC1: kind \"%s\": variety %s, life %.0f, damage %.0f, "
                                + "experience %.0f, attack %d, movement %.0f, reach %.0f, type %s, spread %.0f, accuracy "
                                + "%.0f, armour %.0f, evasion %.0f, shown name \"%s\"",
                        kind.name(), kind.variety(), kind.lifePercent(), kind.damagePercent(), kind.experiencePercent(),
                        kind.attackTime(), kind.movementSpeed(), kind.attackDistance(), kind.type(), kind.damageSpread(),
                        kind.accuracy(), kind.armour(), kind.evasion(), kind.shownName()));
            }
        }

        // AC2: level 2 per rarity, before modifiers, and the normal hit range.
        private void logLevelTwo() {
            for (Rarity rarity : new Rarity[]{Rarity.NORMAL, Rarity.MAGIC, Rarity.RARE}) {
                MonsterStats stats = MonsterStats.of(GravelEater.KIND, COAST_LEVEL, rarity);
                FrameCapture.note(String.format(Locale.ROOT, "AC2: Gravel Eater level 2 %s: maximum life %.0f, "
                                + "experience %.1f, attack time %.1f ms = %d updates, accuracy %.1f, armour %.1f, evasion %.1f",
                        rarity, stats.maximumLife(), stats.experience(), stats.attackTimeMillis(),
                        stats.attackTimeUpdates(), stats.accuracy(), stats.armour(), stats.evasion()));
            }
            MonsterStats normal = MonsterStats.of(GravelEater.KIND, COAST_LEVEL, Rarity.NORMAL);
            FrameCapture.note(String.format(Locale.ROOT, "AC2: Gravel Eater level 2 normal: base hit %.3f, range %.3f-%.3f",
                    normal.baseHit(), normal.minHit(), normal.maxHit()));
        }

        // AC2: 200 hits of a normal level 2 Gravel Eater.
        private void logRolls() {
            GravelEater roller = new GravelEater(0, 0, 1390, COAST_LEVEL);
            double smallest = Double.MAX_VALUE;
            double largest = 0;
            double total = 0;
            for (int i = 0; i < 200; i++) {
                double hit = roller.rollHit().physical();
                smallest = Math.min(smallest, hit);
                largest = Math.max(largest, hit);
                total += hit;
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC2: 200 rolled hits of a normal level 2 Gravel Eater "
                            + "(rollHit, physical): smallest %.1f (at least 5.3: %b), largest %.1f (at most 8.05: %b), "
                            + "mean %.3f (6.35..7.00: %b)", smallest, smallest >= 5.3 - 1e-9, largest, largest <= 8.05,
                    total / 200, total / 200 >= 6.35 && total / 200 <= 7.0));
        }

        // AC3: a normal level 2 Gravel Eater and a normal level 1 Strand spitter, built and loaded (not placed).
        private void logObjects(ZoneScene zone) {
            SandSpitter[] made = {new GravelEater(0, 0, 1391, COAST_LEVEL), new SandSpitter(0, 0, 1392, 1)};
            for (SandSpitter spitter : made) {
                zone.prepare(spitter);
                StringBuilder sheets = new StringBuilder();
                for (Creature.State state : Creature.State.values()) {
                    sheets.append(sheets.length() == 0 ? "" : ", ").append(state).append('=')
                            .append(spitter.getSprite(state).getPath());
                }
                FrameCapture.note(String.format(Locale.ROOT, "AC3: %s level %d: getName() \"%s\", kind key \"%s\", "
                                + "sheets %s; minimum distance %.1f, maximum distance %.1f, shot range %.1f px, shot speed "
                                + "%.0f px per update, hitMoment %.4f, walking speed %.4f px per update "
                                + "(Creature.WALK_SPEED %.4f: %b), evasion %.0f",
                        spitter.getClass().getSimpleName(), spitter.getLevel(), spitter.getName(),
                        spitter.getKind().name(), sheets, spitter.getMinDistance(), spitter.getMaxDistance(),
                        spitter.getShotRange(), SandSpitter.SHOT_SPEED, spitter.getHitMoment(), spitter.getSpeed(),
                        Creature.WALK_SPEED, spitter.getSpeed() == Creature.WALK_SPEED, spitter.getEvasion()));
            }
        }
    }

    // AC4 to AC8 on The Twilight Strand: a hidden Gravel Eater 600 px from the standing Marauder; he walks at it, it
    // rises and spits from about 400 px; it is killed; a Strand spitter placed at 400 px walks in first; then 8
    // hidden and 8 woken Gravel Eaters for 300 updates.
    static class GravelEaterWake implements CaptureScenario {
        private static final String NAME = "gravel_eater_wake";
        private static final double START_DISTANCE = 600;
        private static final double STOP_DISTANCE = 400;
        private static final int HIDDEN_UPDATES = 120;
        private static final int SPITS = 5;
        private static final int CROWD_SIZE = 8;
        private static final int CROWD_UPDATES = 300;
        // Open sand (no weeds or driftwood drawn) {left, up, right, down} of the Gravel Eater's spot.
        private static final int[] CLEAR_MARGIN = {100, 100, 100, 30};

        private enum Phase { HIDDEN, WALK, SPIT, DEATH, STRAND, CROWD, DONE }

        private ExileGame game;
        private ZoneScene zone;
        private AreaInstance instance;
        private Player player;
        private PathFinder paths;
        private Phase phase;
        private int phaseUpdates;
        private int refills;
        private GravelEater eater;
        // HIDDEN
        private int hiddenAll;
        private int outOfMonstersAll;
        private int notHoveredAll;
        private int lifeKeptAll;
        private int noShotsAll;
        private int idleAll;
        // WALK
        // instance.getHiddenMonsters().contains(eater) as read on the previous update.
        private boolean wasHidden;
        private int wokeAt = -1;
        private int lastFrame = -1;
        private boolean frameWentBack;
        private boolean facedHimAll = true;
        private boolean risingShot;
        // SPIT
        private int riseEndAt;
        private double[] riseEndFeet;
        private int shotsSeen;
        private int lastSpitAt;
        private boolean spitShot;
        // DEATH
        private long experienceBefore;
        // STRAND
        private SandSpitter strand;
        // CROWD
        private final List<Double> frames = new ArrayList<>();

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            // After the area's name has faded: the hidden shot must show no text at the top of the screen.
            if (current == null || updatesInZone < 30 || zone == null && current.getAreaBanner().isVisible()) {
                return;
            }
            if (zone == null) {
                this.game = game;
                zone = current;
                instance = zone.getInstance();
                player = game.getPlayer();
                paths = PathFinder.load(instance.getMap(), zone.ground);
                setUp();
                return;
            }
            phaseUpdates++;
            switch (phase) {
                case HIDDEN -> hidden();
                case WALK -> walk();
                case SPIT -> spit();
                case DEATH -> death();
                case STRAND -> strand();
                case CROWD -> crowd();
                case DONE -> game.stop();
            }
            // Test only: the Marauder never dies.
            if (player.getLife() < player.getMaximumLife()) {
                refills++;
            }
            player.refillInTown();
        }

        private void next(Phase to) {
            phase = to;
            phaseUpdates = 0;
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        // The monster under the screen point of a world point.
        private Monster monsterAtWorld(double x, double y) {
            return zone.monsterAt(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y));
        }

        // The Marauder on open sand, the hidden Gravel Eater 600 px right of him on one line.
        private void setUp() {
            FrameCapture.allowFrames(5000);
            instance.removeMonstersNowIf(monster -> true);
            // The second place is the Marauder's own spot (just beside his feet): OpenSand keeps the NPCs 500 px from
            // the place nearest him, so none stands by him.
            CrabSpriteCaptures.OpenSand sand = new CrabSpriteCaptures.OpenSand(zone,
                    new double[][]{{START_DISTANCE, 0}, {20, 0}}, CLEAR_MARGIN);
            double[] place = sand.near(player.getFeetX(), player.getFeetY());
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            player.face(Facing.RIGHT);
            paintGroundAround(zone, player);
            eater = new GravelEater(place[0] + START_DISTANCE, place[1], 1393, COAST_LEVEL);
            zone.prepare(eater);
            eater.face(Facing.LEFT);
            instance.addHiddenMonsterNow(eater);
            // The mouse on its spot (its body's height above its feet), as over a monster standing there.
            pointAtWorld(game, zone, eater.getFeetX(), eater.getFeetY() - 50);
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 the Marauder (level %d) stands at (%.0f, %.0f); a "
                            + "hidden normal level %d Gravel Eater at (%.0f, %.0f), %.1f px away on one line (same y), open "
                            + "ground %b, open sand around it %b, PathFinder.isClear between them %b; wake distance %.1f px; "
                            + "his life is refilled each update (refillInTown, test only)", NAME, player.getLevel(),
                    player.getFeetX(), player.getFeetY(), eater.getLevel(), eater.getFeetX(), eater.getFeetY(),
                    distance(eater), zone.isOpenGround(eater.getFeetX(), eater.getFeetY()),
                    sand.isOpen(place[0], place[1]), paths.isClear(player.getFeetX(), player.getFeetY(), eater.getFeetX(),
                            eater.getFeetY()), eater.getWakeDistance()));
            next(Phase.HIDDEN);
        }

        // AC4: 120 updates with the Marauder standing 600 px away.
        private void hidden() {
            wasHidden = instance.getHiddenMonsters().contains(eater);
            int hiddenCount = instance.getHiddenMonsters().size();
            boolean inMonsters = instance.getMonsters().contains(eater);
            Monster atFeet = monsterAtWorld(eater.getFeetX(), eater.getFeetY());
            Monster underMouse = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
            hiddenAll += hiddenCount == 1 ? 1 : 0;
            outOfMonstersAll += inMonsters ? 0 : 1;
            notHoveredAll += atFeet == null && underMouse == null ? 1 : 0;
            lifeKeptAll += eater.getLife() == 18 ? 1 : 0;
            noShotsAll += eater.getShotsFired() == 0 ? 1 : 0;
            idleAll += eater.getState() == Creature.State.IDLE ? 1 : 0;
            if (phaseUpdates == 1 || phaseUpdates % 20 == 0) {
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 update %d hidden: hidden count %d, in getMonsters() "
                                + "%b, monsterAt its feet' screen point %s, under the mouse %s, life %.0f, shots fired %d, "
                                + "state %s, distance %.1f px", NAME, phaseUpdates, hiddenCount, inMonsters,
                        atFeet == null ? "null" : atFeet.getName(), underMouse == null ? "null" : underMouse.getName(),
                        eater.getLife(), eater.getShotsFired(), eater.getState(), distance(eater)));
            }
            if (phaseUpdates == HIDDEN_UPDATES) {
                FrameCapture.request("gravel_eater_hidden");
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC4 over all %d updates: hidden count 1 on %d, not in "
                                + "getMonsters() on %d, monsterAt null (feet and mouse) on %d, life 18 on %d, no shot on %d, "
                                + "state IDLE on %d; shot gravel_eater_hidden.png with the mouse at %d,%d on its spot",
                        NAME, HIDDEN_UPDATES, hiddenAll, outOfMonstersAll, notHoveredAll, lifeKeptAll, noShotsAll, idleAll,
                        game.getMouse().getX(), game.getMouse().getY()));
            } else if (phaseUpdates == HIDDEN_UPDATES + 1) {
                double toX = eater.getFeetX() - STOP_DISTANCE;
                zone.walkTo(toX, eater.getFeetY());
                game.getMouse().placeAt(160, 900);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 move order to (%.0f, %.0f), %.0f px from the "
                        + "Gravel Eater", NAME, toX, eater.getFeetY(), STOP_DISTANCE));
                next(Phase.WALK);
            }
        }

        // AC5: the Marauder walks at it; it wakes and rises.
        private void walk() {
            boolean hiddenNow = instance.getHiddenMonsters().contains(eater);
            boolean hiddenBefore = wasHidden;
            wasHidden = hiddenNow;
            if (wokeAt < 0) {
                if (!hiddenNow) {
                    wokeAt = phaseUpdates;
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 woke on walk update %d: distance %.1f px "
                                    + "(425..435: %b), hidden on the update before %b, in getMonsters() now %b, hidden count "
                                    + "%d", NAME, phaseUpdates, distance(eater),
                            distance(eater) >= 425 && distance(eater) <= 435, hiddenBefore,
                            instance.getMonsters().contains(eater), instance.getHiddenMonsters().size()));
                } else {
                    if (phaseUpdates > 300) {
                        FrameCapture.note(NAME + ": AC5 it never woke  <-- WRONG");
                        next(Phase.DONE);
                    }
                    return;
                }
            }
            int risen = phaseUpdates - wokeAt + 1;
            if (eater.getState() == Creature.State.SPECIAL) {
                int frame = eater.getCurrentFrame();
                frameWentBack |= frame < lastFrame;
                lastFrame = frame;
                Facing toward = Facing.fromVector(player.getFeetX() - eater.getFeetX(),
                        player.getFeetY() - eater.getFeetY());
                facedHimAll &= eater.getFacing() == toward;
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 rise update %d: state %s, sheet %s, frame %d, "
                                + "facing %s (toward the Marauder %s), shots %d, distance %.1f", NAME, risen,
                        eater.getState(), shownSheet(eater), frame, eater.getFacing(), toward, eater.getShotsFired(),
                        distance(eater)));
                if (frame == 4 && !risingShot) {
                    // The mouse on it a frame ahead, so the plate is up when the shot is taken.
                    pointAt(game, zone, eater);
                } else if (frame == 5 && !risingShot) {
                    risingShot = true;
                    FrameCapture.request("gravel_eater_rising");
                    Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 shot gravel_eater_rising.png on emerge frame "
                                    + "%d (rise update %d); mouse at %d,%d: monsterAt returns the Gravel Eater %b, plate "
                                    + "reads \"%s\"", NAME, frame, risen, game.getMouse().getX(), game.getMouse().getY(),
                            hovered == eater, hovered == null ? "-" : hovered.getName()));
                }
                return;
            }
            riseEndAt = phaseUpdates;
            riseEndFeet = new double[]{eater.getFeetX(), eater.getFeetY()};
            game.getMouse().placeAt(160, 900);
            // risen counts the wake update and this one, on which the sheet's last frame ran out.
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC5 rise over: it lasted %d updates from the wake to the "
                            + "end of its sheet (60..72: %b; 11 frames x 6 = %d), last frame shown %d, a frame went back "
                            + "%b, faced the Marauder on every rise update %b; state now %s, sheet %s; the Marauder %.1f "
                            + "px away, standing %b",
                    NAME, risen, risen >= 60 && risen <= 72, eater.getStateDuration(Creature.State.SPECIAL),
                    lastFrame, frameWentBack, facedHimAll, eater.getState(), shownSheet(eater), distance(eater),
                    player.getState() == Creature.State.IDLE));
            lastSpitAt = 0;
            next(Phase.SPIT);
        }

        // AC6: its first five spits at the standing Marauder.
        private void spit() {
            if (eater.getShotsFired() > shotsSeen) {
                shotsSeen = eater.getShotsFired();
                double moved = Math.hypot(eater.getFeetX() - riseEndFeet[0], eater.getFeetY() - riseEndFeet[1]);
                String since = shotsSeen == 1
                        ? String.format(Locale.ROOT, "%d updates after the rise ended (at most 35: %b), moved %.2f px since "
                        + "(under 1: %b)", phaseUpdates, phaseUpdates <= 35, moved, moved < 1)
                        : String.format(Locale.ROOT, "%d updates after spit %d (55..70: %b)", phaseUpdates - lastSpitAt,
                        shotsSeen - 1, phaseUpdates - lastSpitAt >= 55 && phaseUpdates - lastSpitAt <= 70);
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 spit %d at %.1f px (52.2..435: %b), %s; refills so "
                                + "far %d", NAME, shotsSeen, distance(eater),
                        distance(eater) >= 52.2 && distance(eater) <= 435, since, refills));
                lastSpitAt = phaseUpdates;
            }
            if (!spitShot && shotsSeen == 3 && phaseUpdates - lastSpitAt == 12) {
                List<double[]> shots = zone.getEffects().getProjectilePositions();
                if (!shots.isEmpty()) {
                    spitShot = true;
                    double[] shot = shots.get(shots.size() - 1);
                    boolean between = shot[0] > player.getFeetX() && shot[0] < eater.getFeetX();
                    FrameCapture.request("gravel_eater_spit");
                    FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 shot gravel_eater_spit.png %d updates after spit "
                                    + "3: the spit at (%.0f, %.0f), the Marauder's feet x %.0f, the Gravel Eater's %.0f "
                                    + "(between them: %b)", NAME, phaseUpdates - lastSpitAt, shot[0], shot[1],
                            player.getFeetX(), eater.getFeetX(), between));
                }
            }
            if (shotsSeen >= SPITS) {
                kill();
            } else if (phaseUpdates > 900) {
                FrameCapture.note(NAME + ": AC6 only " + shotsSeen + " spits  <-- WRONG");
                kill();
            }
        }

        // AC7: hits through the player's damage path (ZoneScene.strike) until it dies.
        private void kill() {
            experienceBefore = player.getExperience();
            // Test only: no loot, so a drop's label doesn't cover the next steps.
            eater.setDropsNothing(true);
            int hits = 0;
            while (!eater.isDead() && hits < 40) {
                zone.strike(eater, Damage.physical(10));
                hits++;
            }
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 Gravel Eater killed by %d hits of 10 (ZoneScene.strike): "
                    + "state %s, sheet %s", NAME, hits, eater.getState(), shownSheet(eater)));
            next(Phase.DEATH);
        }

        private void death() {
            int end = eater.getStateDuration(Creature.State.DEATH);
            if (phaseUpdates == end + 30) {
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC7 %d updates after its death sheet's end (%d updates): "
                                + "state %s, sheet %s, frame shown %d of %d; experience the level %d Marauder gained %d "
                                + "(%d -> %d)", NAME, phaseUpdates - end, end, eater.getState(), shownSheet(eater),
                        eater.getCurrentFrame(), eater.getFrameCount(Creature.State.DEATH), player.getLevel(),
                        player.getExperience() - experienceBefore, experienceBefore, player.getExperience()));
                startStrand();
            }
        }

        // AC6: a normal level 2 Strand spitter placed awake where the Gravel Eater stood, 400 px away.
        private void startStrand() {
            double x = eater.getFeetX();
            double y = eater.getFeetY();
            instance.removeMonsterNow(eater);
            strand = new SandSpitter(x, y, 1394, COAST_LEVEL);
            zone.prepare(strand);
            strand.face(Facing.LEFT);
            instance.addMonsterNow(strand);
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 the dead Gravel Eater removed (in getMonsters() %b); a "
                            + "normal level %d Strand Sand Spitter placed awake at (%.0f, %.0f), %.1f px from the standing "
                            + "Marauder on the same line; its maximum distance %.1f px", NAME,
                    instance.getMonsters().contains(eater), strand.getLevel(), x, y, distance(strand),
                    strand.getMaxDistance()));
            next(Phase.STRAND);
        }

        private void strand() {
            if (strand.getShotsFired() > 0) {
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC6 the Strand spitter's first spit %d updates after it "
                                + "was placed, at %.1f px (at most 261: %b)", NAME, phaseUpdates, distance(strand),
                        distance(strand) <= 261));
                startCrowd();
            } else if (phaseUpdates > 900) {
                FrameCapture.note(NAME + ": AC6 the Strand spitter never spat  <-- WRONG");
                startCrowd();
            }
        }

        // AC8: 8 hidden Gravel Eaters 600 to 900 px away, 8 awake ones 200 to 400 px away.
        private void startCrowd() {
            instance.removeMonstersNowIf(monster -> true);
            for (int i = 0; i < CROWD_SIZE; i++) {
                double angle = 2 * Math.PI * i / CROWD_SIZE;
                // placeBeside finds the open spot and adds the monster; a hidden one is moved to the hidden list.
                GravelEater hidden = placeBeside(zone, player, new GravelEater(0, 0, 1400 + i, COAST_LEVEL), angle,
                        600 + 300.0 * i / (CROWD_SIZE - 1));
                instance.removeMonsterNow(hidden);
                instance.addHiddenMonsterNow(hidden);
                GravelEater awake = placeBeside(zone, player, new GravelEater(0, 0, 1410 + i, COAST_LEVEL),
                        angle + Math.PI / CROWD_SIZE, 200 + 200.0 * i / (CROWD_SIZE - 1));
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 hidden Gravel Eater %d at %.0f px, awake one at "
                        + "%.0f px", NAME, i + 1, distance(hidden), distance(awake)));
            }
            next(Phase.CROWD);
        }

        private void crowd() {
            frames.add(game.getLastFrameMillis());
            if (phaseUpdates == CROWD_UPDATES) {
                int shots = 0;
                for (Monster monster : instance.getMonsters()) {
                    shots += ((SandSpitter) monster).getShotsFired();
                }
                FrameCapture.note(frameTimeSummary(NAME + ": AC8 8 hidden and 8 woken Gravel Eaters spitting at the "
                        + "standing Marauder for " + CROWD_UPDATES + " updates", frames));
                FrameCapture.note(frameLimits(NAME + ": AC8", frames));
                FrameCapture.note(String.format(Locale.ROOT, "%s: AC8 at the end: hidden %d (8: %b), in getMonsters() %d, "
                                + "spits fired by the woken ones %d; refills of the Marauder's life in the whole run %d",
                        NAME, instance.getHiddenMonsters().size(), instance.getHiddenMonsters().size() == CROWD_SIZE,
                        instance.getMonsters().size(), shots, refills));
                next(Phase.DONE);
            }
        }
    }
}
