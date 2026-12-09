package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.clearForCombat;
import static scenarios.ScenarioSupport.f1;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.placeBeside;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.speedNote;
import static scenarios.ScenarioSupport.standingAt;
import static scenarios.Spec016AttackByClicking.feetDistance;
import static scenarios.Spec016AttackByClicking.placeForLine;

// The capture scenarios of spec 079-marauder-drowned-vs-real-game:
// Match the Marauder's and the Drowned's size, speed and attack timing to the real game.
public final class Spec079MarauderDrownedVsRealGame {
    private Spec079MarauderDrownedVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_actors_size", QaActorsSize::new);
        registry.register("qa_actors_walk", QaActorsWalk::new);
        registry.register("qa_actors_attack", QaActorsAttack::new);
        registry.register("qa_actors_hit_death", QaActorsHitDeath::new);
    }

    // AC1: the player and a Drowned 300 px apart on open ground, facing each other; their drawn
    // heights against the real still's.
    static class QaActorsSize implements CaptureScenario {
        private static final String NAME = "qa_actors_size";
        private static final String STILL = "38-48-0.5/f010.png";
        private static final double STILL_TIMER = 26.98;
        // The Marauder (880-1040, 330-510) and the two Drowned (1050-1380, 520-740) on the still.
        private static final int[] STILL_BOX = {860, 320, 540, 430};
        private StandingMonster drowned;
        private int[] oursBox;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (updatesInZone == QaActors.START) {
                clearForCombat(zone);
                double angle = placeForLine(zone, player, 340);
                if (Double.isNaN(angle)) {
                    FrameCapture.note(NAME + ": no open straight line of 340 px found near the spawn");
                    game.stop();
                    return;
                }
                zone.walkTo(player.getFeetX(), player.getFeetY());
                drowned = standingAt(zone, player, angle, 300, 791);
                player.face(Engine.Facing.fromVector(drowned.getFeetX() - player.getFeetX(),
                        drowned.getFeetY() - player.getFeetY()));
            } else if (updatesInZone == QaActors.START + 10) {
                FrameCapture.request(NAME);
                oursBox = QaActors.screenBox(zone, player, drowned);
                int playerHeight = QaActors.drawnHeight(player);
                int drownedHeight = QaActors.drawnHeight(drowned);
                int[] playerRows = QaActors.drawnRows(player);
                int[] drownedRows = QaActors.drawnRows(drowned);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: player %s facing %s (frame %d), Drowned %s facing %s (frame %d), %s px apart (feet)",
                        NAME, player.getState(), player.getFacing(), player.getCurrentFrame(), drowned.getState(),
                        drowned.getFacing(), drowned.getCurrentFrame(), f1(feetDistance(player, drowned))));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "AC1 ours: player standing height %d px (opaque rows %d-%d of the %dx%d frame, feet at row %d); "
                                + "Drowned standing height %d px (rows %d-%d of %dx%d, feet at row %d); "
                                + "Drowned/player %.3f",
                        playerHeight, playerRows[0], playerRows[1], player.getSprite(Creature.State.IDLE).getFrameWidth(),
                        player.getSprite(Creature.State.IDLE).getFrameHeight(), player.getSprite(Creature.State.IDLE).getAnchorY(),
                        drownedHeight, drownedRows[0], drownedRows[1], drowned.getSprite(Creature.State.IDLE).getFrameWidth(),
                        drowned.getSprite(Creature.State.IDLE).getFrameHeight(), drowned.getSprite(Creature.State.IDLE).getAnchorY(),
                        drownedHeight / (double) playerHeight));
                double refRatio = QaActors.REF_DROWNED_HEIGHT / QaActors.REF_PLAYER_HEIGHT;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "AC1 real (%s, native 1920x1080, not scaled): player %.0f px (head y 352 to feet y 477), "
                                + "Drowned %.1f px (two standing: 117 and 124), Drowned/player %.3f",
                        QaActors.reference(STILL, STILL_TIMER), QaActors.REF_PLAYER_HEIGHT, QaActors.REF_DROWNED_HEIGHT,
                        refRatio));
                double ratio = drownedHeight / (double) playerHeight;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "AC1 check: player height %d vs %.0f = %s (within 20 %% = %b); ratio %.3f vs %.3f = %s "
                                + "(within 15 %% = %b); no sheet re-rendered (frame sizes and feet anchors unchanged: "
                                + "marauder idle 140x198 feet 70,147, run 132x202 feet 66,154; zombie idle 74x152 "
                                + "feet 37,124, walk 104x174 feet 52,136; ModelSizeMultiplier 100, T:monstervarieties r1219)",
                        playerHeight, QaActors.REF_PLAYER_HEIGHT, QaActors.pct(playerHeight, QaActors.REF_PLAYER_HEIGHT),
                        Math.abs(playerHeight - QaActors.REF_PLAYER_HEIGHT) <= 0.2 * QaActors.REF_PLAYER_HEIGHT,
                        ratio, refRatio, QaActors.pct(ratio, refRatio), Math.abs(ratio - refRatio) <= 0.15 * refRatio));
            } else if (updatesInZone == QaActors.START + 13) {
                QaActors.writeCompare(NAME, NAME, oursBox, QaActors.still(STILL, STILL_TIMER, STILL_BOX), null);
                zone.getInstance().removeMonsterNow(drowned);
                game.stop();
            }
        }
    }

    // AC2, AC3, AC9: the player walks 120 updates along an open straight line (its body armour
    // taken off, so it walks at 100 % movement speed as the level 1 Marauder of the video), then
    // a Drowned walks 120 updates toward the player standing at the start. Speeds from the
    // positions, the feet's travel per animation cycle against the sheet's stride, and the
    // frame times of 300 updates of it.
    static class QaActorsWalk implements CaptureScenario {
        private static final String NAME = "qa_actors_walk";
        private static final String STILL = "42-45-0.2/f006.png";
        private static final double STILL_TIMER = 27.32;
        // The Marauder (x 960, feet y 440) and the two Drowned in the surf (x 980-1180, y 620-780).
        private static final int[] STILL_BOX = {820, 300, 460, 520};
        private static final int WALK = 120;
        private int[] oursBox;
        private static final int FRAMES = 300;
        // The walk sheets' updatesPerFrame before spec 079 (resources/poe/.../*.properties).
        private static final int OLD_RUN_UPDATES_PER_FRAME = 6;
        private static final int OLD_DROWNED_WALK_UPDATES_PER_FRAME = 6;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private boolean recording;
        private int step;
        private int stepAt;
        private int count;
        private double angle;
        private double lineX;
        private double lineY;
        private double startX;
        private double startY;
        private double playerPxPerSecond;
        private Item armour;
        private Monster drowned;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (recording && frames.size() < FRAMES) {
                frames.add(game.getLastFrameMillis());
            }
            switch (step) {
                case 0 -> {
                    if (updatesInZone != QaActors.START) {
                        return;
                    }
                    clearForCombat(zone);
                    angle = placeForLine(zone, player, 1200);
                    if (Double.isNaN(angle)) {
                        FrameCapture.note(NAME + ": no open straight line of 1200 px found near the spawn");
                        game.stop();
                        return;
                    }
                    lineX = player.getFeetX();
                    lineY = player.getFeetY();
                    armour = player.getEquipment().unequip(EquipmentSlot.BODY_ARMOUR);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "%s: open line from %.0f,%.0f towards %.0f degrees; body armour taken off (%s); %s; "
                                    + "Player.BASE_SPEED %.3f px per update (%.1f px/s)", NAME, lineX, lineY,
                            Math.toDegrees(angle), armour == null ? "none worn" : armour.getName(), speedNote(player),
                            Player.BASE_SPEED, Player.BASE_SPEED * 60));
                    zone.walkTo(lineX + Math.cos(angle) * 1200, lineY + Math.sin(angle) * 1200);
                    startX = player.getFeetX();
                    startY = player.getFeetY();
                    count = 0;
                    recording = true;
                    FrameCapture.request(NAME + "_start");
                    step = 1;
                }
                case 1 -> {
                    if (++count < WALK) {
                        return;
                    }
                    FrameCapture.request(NAME);
                    double walked = Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY);
                    playerPxPerSecond = walked / WALK * 60;
                    noteSpeed("player", player, walked, QaActors.REF_PLAYER_PX_PER_SECOND,
                            "a weed clump beside the player 426 px in 1.00 s (" + QaActors.reference("42-45-0.2/f001.png", 26.32)
                                    + " -> f006, timer 27.32); cross-check the wreck's torch 455 px/s (38-48-0.5/f011 -> "
                                    + "f014, timer 27.48 -> 28.97)");
                    noteStride("player", player, walked, OLD_RUN_UPDATES_PER_FRAME);
                    zone.walkTo(player.getFeetX(), player.getFeetY());
                    step = 2;
                    stepAt = updatesInZone + 20;
                }
                case 2 -> {
                    if (updatesInZone < stepAt) {
                        return;
                    }
                    player.placeAt(lineX, lineY);
                    zone.walkTo(lineX, lineY);
                    paintGroundAround(zone, player);
                    drowned = new Monster(lineX + Math.cos(angle) * 560, lineY + Math.sin(angle) * 560, 792);
                    drowned.setNoticeRange(2000);
                    zone.prepare(drowned);
                    drowned.face(Engine.Facing.fromVector(-Math.cos(angle), -Math.sin(angle)));
                    zone.getInstance().addMonsterNow(drowned);
                    startX = drowned.getFeetX();
                    startY = drowned.getFeetY();
                    count = 0;
                    FrameCapture.request(NAME + "_drowned_start");
                    step = 3;
                }
                case 3 -> {
                    if (++count < WALK) {
                        return;
                    }
                    FrameCapture.request(NAME + "_drowned_end");
                    oursBox = QaActors.screenBox(zone, player, drowned);
                    double walked = Math.hypot(drowned.getFeetX() - startX, drowned.getFeetY() - startY);
                    noteSpeed("Drowned", player, walked, QaActors.REF_DROWNED_PX_PER_SECOND,
                            "a Drowned in the surf over the same second, 77 px of its own (low confidence)");
                    noteStride("Drowned", drowned, walked, OLD_DROWNED_WALK_UPDATES_PER_FRAME);
                    double ours = walked / WALK * 60 / playerPxPerSecond;
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "AC2 ratio Drowned/player: ours %.3f (%s / %s px per update); table %d / %d = %.3f "
                                    + "(T:monstervarieties r1219 MovementSpeed %d; metadata/characters/character.ot "
                                    + "Pathfinding base_speed %d) -> %s; video %.3f",
                            ours, QaActors.f2(drowned.getSpeed()), QaActors.f2(Player.BASE_SPEED),
                            Creature.DROWNED_SPEED_UNITS, Player.BASE_SPEED_UNITS,
                            Creature.DROWNED_SPEED_UNITS / (double) Player.BASE_SPEED_UNITS, Creature.DROWNED_SPEED_UNITS,
                            Player.BASE_SPEED_UNITS,
                            QaActors.pct(ours, Creature.DROWNED_SPEED_UNITS / (double) Player.BASE_SPEED_UNITS),
                            QaActors.REF_DROWNED_PX_PER_SECOND / QaActors.REF_PLAYER_PX_PER_SECOND));
                    step = 4;
                }
                case 4 -> {
                    if (frames.size() < FRAMES) {
                        return;
                    }
                    FrameCapture.note(frameTimeSummary("AC9 " + NAME + ": frame time over 300 updates of walking", frames));
                    FrameCapture.note(frameLimits("AC9 " + NAME + " 300 updates", frames));
                    zone.getInstance().removeMonsterNow(drowned);
                    if (armour != null) {
                        player.getEquipment().equip(EquipmentSlot.BODY_ARMOUR, armour);
                    }
                    step = 5;
                    stepAt = updatesInZone + 2;
                }
                default -> {
                    if (updatesInZone >= stepAt) {
                        QaActors.writeCompare(NAME, NAME + "_drowned_end", oursBox,
                                QaActors.still(STILL, STILL_TIMER, STILL_BOX), null);
                        game.stop();
                    }
                }
            }
        }

        // AC2: px/s and player heights per second, ours and the video's.
        private void noteSpeed(String who, Player player, double walked, double realPxPerSecond, String source) {
            double pxPerSecond = walked / WALK * 60;
            int height = QaActors.standingHeight(player);
            double ours = pxPerSecond / height;
            double real = realPxPerSecond / QaActors.REF_PLAYER_HEIGHT;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC2 %s ours: %.1f px in %d updates of straight walking = %.1f px/s = %.2f player heights/s "
                            + "(player standing height %d px)", who, walked, WALK, pxPerSecond, ours, height));
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC2 %s video: %.1f px/s / player height %.0f px = %.2f player heights/s (%s); ours %s "
                            + "(within 25 %% = %b)", who, realPxPerSecond, QaActors.REF_PLAYER_HEIGHT, real, source,
                    QaActors.pct(ours, real), Math.abs(ours - real) <= 0.25 * real));
        }

        // AC3: the distance the feet travelled per cycle of the walk animation, against the
        // stride one cycle of the sheet shows (two steps).
        private void noteStride(String who, Creature walker, double walked, int oldUpdatesPerFrame) {
            ActorSprite walk = walker.getSprite(Creature.State.WALK);
            int cycle = walk.getDuration();
            double perCycle = walked / ((double) WALK / cycle);
            double stride = 2 * QaActors.stepLength(walk);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC3 %s: walk sheet %d frames x %d updates (was %d) = %d updates per cycle; feet travelled %.1f px "
                            + "per cycle; the sheet's stride (2 x the widest feet spacing seen from the side, %.1f px) "
                            + "= %.1f px per cycle; difference %s (within 25 %% = %b)",
                    who, walk.getFrameCount(), walk.getUpdatesPerFrame(), oldUpdatesPerFrame, cycle, perCycle,
                    stride / 2, stride, QaActors.pct(perCycle, stride), Math.abs(perCycle - stride) <= 0.25 * stride));
        }
    }

    // AC4: the player swings (held click) at a Drowned held still, bare-handed then with the
    // Driftwood Club; then a Drowned swings at the player. For each, per swing: the updates the
    // animation plays, the update the blow comes down (from the swing's first update) and the
    // updates between two swings.
    static class QaActorsAttack implements CaptureScenario {
        private static final String NAME = "qa_actors_attack";
        private static final String STILL = "39-41-0.1/f007.png";
        private static final double STILL_TIMER = 23.88;
        // The Marauder punching a Drowned on the still (too dark and blurred to see the arm).
        private static final int[] STILL_BOX = {820, 280, 340, 300};
        // A Drowned swinging at a player: YouTube AvpS5iyn9mw (a level 1 Witch on the Twilight
        // Strand, 1080p, no commentary), frames 80-84-0.1 (one every 0.1 s from 1:20). f023 -> f026
        // the Drowned steps in with its arm going up and forward (the start of its swing, f025
        // shown); at f027 the Witch's blade kills it, before the slam comes down.
        private static final QaActors.Still DROWNED_STILL = new QaActors.Still("AvpS5iyn9mw", "80-84-0.1/f025.png",
                "at about 1:22 (no timer in this video)", new int[]{720, 200, 360, 320});
        private static final int SWINGS = 4;
        private int[] unarmedBox;
        private int[] drownedBox;
        private int phase;
        private int phaseAt;
        private double angle;
        private Item club;
        private StandingMonster target;
        private Monster attacker;
        private final java.util.List<int[]> swings = new java.util.ArrayList<>();
        private int[] current;
        private int lastSwings;
        private int lastBlows;
        private boolean wasAttacking;
        private boolean shot;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (phase == 0) {
                if (updatesInZone != QaActors.START) {
                    return;
                }
                clearForCombat(zone);
                angle = placeForLine(zone, player, 200);
                if (Double.isNaN(angle)) {
                    FrameCapture.note(NAME + ": no open straight line of 200 px found near the spawn");
                    game.stop();
                    return;
                }
                zone.walkTo(player.getFeetX(), player.getFeetY());
                club = player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
                target = standingAt(zone, player, angle, 60, 793);
                // Plenty of life, so it stands through every swing.
                target.setMaximumLife(1e7);
                target.refillLife();
                startHolding(game, zone);
                phase = 1;
                return;
            }
            if (phase == 1 || phase == 2) {
                trackPlayer(zone, player, updatesInZone);
                if (swings.size() > SWINGS) {
                    String weapon = phase == 1 ? "unarmed" : "Driftwood Club";
                    noteSwings("player " + weapon, (int) Math.round(player.getExactAttackTimeMillis() * 60 / 1000),
                            String.format(java.util.Locale.ROOT, "%.0f ms (%s)", player.getExactAttackTimeMillis(),
                                    phase == 1 ? "T:characters r0 WeaponSpeed 833" : "T:weapontypes r173 Speed 690"),
                            player.getStateDuration(Creature.State.ATTACK), "played over the attack time",
                            PlayerCombat.HIT_MOMENT);
                    game.getMouse().setLeftPressed(false);
                    phaseAt = updatesInZone + 60;
                    phase += 10;
                }
                return;
            }
            if (phase == 11 && updatesInZone >= phaseAt) {
                player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
                startHolding(game, zone);
                phase = 2;
                return;
            }
            if (phase == 12 && updatesInZone >= phaseAt) {
                game.getMouse().release();
                zone.walkTo(player.getFeetX(), player.getFeetY());
                zone.getInstance().removeMonsterNow(target);
                attacker = placeBeside(zone, player, new Monster(0, 0, 794), angle, 55);
                swings.clear();
                current = null;
                shot = false;
                wasAttacking = false;
                lastBlows = attacker.getBlowCount();
                phase = 3;
                return;
            }
            if (phase == 3) {
                trackDrowned(zone, player, updatesInZone);
                if (swings.size() > SWINGS - 1) {
                    noteSwings("Drowned", (int) Math.round(2400 * 60 / 1000.0),
                            "2400 ms (T:monstervarieties r1219 AttackSpeed)", attacker.getStateDuration(Creature.State.ATTACK),
                            "played at its own length (the game's clip, 12 frames of 0.1 s = 1.2 s), then a rest "
                                    + "to the attack time", attacker.getHitMoment());
                    FrameCapture.note("AC4 Drowned real: " + DROWNED_STILL.reference() + ": f023 -> f026 the Drowned "
                            + "steps in with its arm going up and forward, then the Witch kills it (f027) before the "
                            + "slam lands, so the real swing's length and its blow are not timed (UNVERIFIED); ours "
                            + "plays the game's 1.2 s clip, the length it was rendered at, not stretched");
                    zone.getInstance().removeMonsterNow(attacker);
                    phaseAt = updatesInZone + 2;
                    phase = 4;
                }
                return;
            }
            if (phase == 4 && updatesInZone >= phaseAt) {
                QaActors.writeCompare(NAME, NAME + "_drowned", drownedBox, DROWNED_STILL,
                        "the real frame shows the start of a Drowned's swing (it lunges, arm going up), but the "
                                + "Witch kills it before the slam, so the swing's length and the blow's moment are "
                                + "not timed from footage; ours plays the game's own 1.2 s clip, blow at 0.55 of it");
                QaActors.writeCompare(NAME + "_player", NAME + "_unarmed", unarmedBox,
                        QaActors.still(STILL, STILL_TIMER, STILL_BOX),
                        "no usable frame of the Marauder's swing: the punch frames are too dark and blurred to "
                                + "see the arm, so the blow's moment comes from our own sheet (fist down at frame 7 "
                                + "of 9) and the 833 ms from the tables; the Driftwood Club swing (" + NAME
                                + "_club.png) has no real frame either and uses the bare-handed sheet, nothing in "
                                + "the hand");
                game.stop();
            }
        }

        private void startHolding(ExileGame game, ZoneScene zone) {
            swings.clear();
            current = null;
            shot = false;
            lastSwings = zone.getCombat().getLog().getSwingCount();
            lastBlows = zone.getCombat().getLog().getPlainBlowCount();
            pointAt(game, zone, target);
            game.getMouse().setLeftPressed(true);
        }

        // A swing starts when the zone counts one; its blow when the zone counts a blow; it ends
        // when the player is no longer attacking, or when the next swing starts.
        private void trackPlayer(ZoneScene zone, Player player, int updatesInZone) {
            if (zone.getCombat().getLog().getSwingCount() > lastSwings) {
                lastSwings = zone.getCombat().getLog().getSwingCount();
                if (current != null && current[2] < 0) {
                    current[2] = updatesInZone;
                }
                current = new int[]{updatesInZone, -1, -1};
                swings.add(current);
            }
            if (zone.getCombat().getLog().getPlainBlowCount() > lastBlows) {
                lastBlows = zone.getCombat().getLog().getPlainBlowCount();
                if (current != null && current[1] < 0) {
                    current[1] = updatesInZone;
                }
            }
            if (current != null && current[2] < 0 && player.getState() != Creature.State.ATTACK) {
                current[2] = updatesInZone;
            }
            if (swings.size() == 2 && !shot && player.getState() == Creature.State.ATTACK
                    && player.getStateProgress() >= 0.5) {
                shot = true;
                String name = NAME + (phase == 1 ? "_unarmed" : "_club");
                FrameCapture.request(name);
                if (phase == 1) {
                    unarmedBox = QaActors.screenBox(zone, player, target);
                }
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s: the middle of the second swing (update %d of it, frame %d of %d)", name,
                        updatesInZone - current[0], player.getCurrentFrame(), player.getFrameCount(Creature.State.ATTACK)));
            }
        }

        private void trackDrowned(ZoneScene zone, Player player, int updatesInZone) {
            boolean attacking = attacker.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking) {
                current = new int[]{updatesInZone, -1, -1};
                swings.add(current);
            }
            if (attacker.getBlowCount() > lastBlows) {
                lastBlows = attacker.getBlowCount();
                if (current != null && current[1] < 0) {
                    current[1] = updatesInZone;
                }
            }
            if (current != null && current[2] < 0 && !attacking) {
                current[2] = updatesInZone;
            }
            wasAttacking = attacking;
            if (swings.size() == 2 && !shot && attacking && attacker.getStateProgress() >= 0.5) {
                shot = true;
                FrameCapture.request(NAME + "_drowned");
                drownedBox = QaActors.screenBox(zone, player, attacker);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "%s_drowned: the middle of the Drowned's second swing (update %d of it, frame %d of %d)", NAME,
                        updatesInZone - current[0], attacker.getCurrentFrame(), attacker.getFrameCount(Creature.State.ATTACK)));
            }
        }

        // AC4 lines for the measured swings (the last one only gives the start of the one before).
        private void noteSwings(String who, int expectedBetween, String table, int sheetUpdates, String playback,
                                double moment) {
            boolean betweenOk = true;
            boolean secondHalf = true;
            StringBuilder line = new StringBuilder();
            for (int i = 0; i + 1 < swings.size(); i++) {
                int[] swing = swings.get(i);
                int length = swing[2] - swing[0];
                int toBlow = swing[1] < 0 ? -1 : swing[1] - swing[0];
                int between = swings.get(i + 1)[0] - swing[0];
                line.append(String.format(java.util.Locale.ROOT, " swing %d: animation %d updates, blow at update %d "
                        + "(%.2f of it), next swing %d updates later;", i + 1, length, toBlow,
                        toBlow / (double) Math.max(1, length), between));
                // The first swing of the player can wait for the click's walk; the rest must keep time.
                if (i > 0 || who.equals("Drowned")) {
                    betweenOk &= Math.abs(between - expectedBetween) <= 2;
                }
                secondHalf &= toBlow * 2 > length;
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC4 %s: attack time %s = %d updates at 60 per second; sheet %d updates as rendered, %s; blow "
                            + "at %.3f of the swing;%s between swings within 2 of %d = %b; blow in "
                            + "the second half of the animation = %b",
                    who, table, expectedBetween, sheetUpdates, playback, moment, line, expectedBetween, betweenOk,
                    secondHalf));
        }
    }

    // AC5, AC7: on a Drowned held still, then on the player: a hit too small to stun, a hit
    // that stuns (more than half the maximum life is a sure stun, TODO R2), and a killing hit.
    // Logs whether the flinch played, how long it lasted, and whether the death sheet played
    // once and stayed on its last frame. Then the list of differences found against the video.
    static class QaActorsHitDeath implements CaptureScenario {
        private static final String NAME = "qa_actors_hit_death";
        private static final String STILL = "39-41-0.1/f010.png";
        private static final double STILL_TIMER = 24.18;
        // The Marauder standing (910-1010, 340-460) over the Drowned he just killed, flat on the
        // sand at his feet (930-1060, 480-620, under the item's blue outline).
        private static final int[] STILL_BOX = {840, 300, 300, 340};
        private static final int WATCH = 30;
        private int[] oursBox;
        private int step;
        private int stepAt;
        private StandingMonster drowned;
        // What is watched now: the creature, since when, whether it flinched, the flinch's
        // first and last update, the death frames.
        private Creature watched;
        private String who;
        private int since;
        private boolean flinched;
        private int flinchStart;
        private int flinchEnd;
        private int lastFrame;
        private boolean looped;
        private int framesSeen;
        private boolean deathShot;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            Player player = game.getPlayer();
            if (step == 0) {
                if (updatesInZone != QaActors.START) {
                    return;
                }
                clearForCombat(zone);
                double angle = placeForLine(zone, player, 200);
                if (Double.isNaN(angle)) {
                    FrameCapture.note(NAME + ": no open straight line of 200 px found near the spawn");
                    game.stop();
                    return;
                }
                zone.walkTo(player.getFeetX(), player.getFeetY());
                // Away from the line's side, where the Dying Exile's body and label lie near the spawn.
                drowned = placeBeside(zone, player, new StandingMonster(0, 0, 795), angle + Math.PI, 150);
                next(updatesInZone, 10);
                return;
            }
            if (updatesInZone < stepAt) {
                watch(updatesInZone);
                return;
            }
            switch (step) {
                case 1 -> {
                    watchFrom(drowned, "Drowned", updatesInZone);
                    zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 0.05));
                    shootLater(NAME + "_drowned_hit");
                    next(updatesInZone, WATCH);
                }
                case 2 -> {
                    noteHit("non-stunning hit (5 % of its life)", false);
                    watchFrom(drowned, "Drowned", updatesInZone);
                    zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 0.6));
                    shootLater(NAME + "_drowned_stun");
                    next(updatesInZone, WATCH + 20);
                }
                case 3 -> {
                    noteHit("stunning hit (60 % of its life)", true);
                    watchFrom(drowned, "Drowned", updatesInZone);
                    zone.strike(drowned, Damage.physical(drowned.getMaximumLife() * 10));
                    next(updatesInZone, drowned.getStateDuration(Creature.State.DEATH) + 60);
                }
                case 4 -> {
                    noteDeath();
                    FrameCapture.request(NAME + "_drowned_dead");
                    oursBox = QaActors.screenBox(zone, player, drowned);
                    watchFrom(player, "player", updatesInZone);
                    player.takeDamage(player.getMaximumLife() * 0.05);
                    shootLater(NAME + "_player_hit");
                    next(updatesInZone, WATCH);
                }
                case 5 -> {
                    noteHit("non-stunning hit (5 % of its life)", false);
                    watchFrom(player, "player", updatesInZone);
                    player.takeDamage(player.getMaximumLife() * 0.6);
                    shootLater(NAME + "_player_stun");
                    next(updatesInZone, WATCH + 20);
                }
                case 6 -> {
                    noteHit("stunning hit (60 % of its life)", true);
                    watchFrom(player, "player", updatesInZone);
                    player.takeDamage(player.getMaximumLife() * 10);
                    next(updatesInZone, player.getStateDuration(Creature.State.DEATH) + 60);
                }
                case 7 -> {
                    noteDeath();
                    FrameCapture.request(NAME + "_player_dead");
                    noteDifferences();
                    next(updatesInZone, 2);
                }
                case 8 -> {
                    QaActors.writeCompare(NAME, NAME + "_drowned_dead", oursBox,
                            QaActors.still(STILL, STILL_TIMER, STILL_BOX),
                            "the look of the real corpse: it lies at the Marauder's feet under the blue outline of "
                                    + "the item it dropped and stays hard to make out even enlarged; only the timing "
                                    + "of the fall is read from the frames (39-41-0.1/f007 standing at 23.88, f008 "
                                    + "falling at 23.98, f010 down at 24.18)");
                    next(updatesInZone, 1);
                }
                default -> game.stop();
            }
        }

        private String pendingShot;
        private int shootAt;

        // A shot a few updates into what was just started (mid-flinch for the stun).
        private void shootLater(String name) {
            pendingShot = name;
            shootAt = since + 8;
        }

        private void watchFrom(Creature creature, String name, int updatesInZone) {
            watched = creature;
            who = name;
            since = updatesInZone;
            flinched = false;
            flinchStart = -1;
            flinchEnd = -1;
            lastFrame = -1;
            looped = false;
            framesSeen = 0;
            deathShot = false;
        }

        private void watch(int updatesInZone) {
            if (watched == null) {
                return;
            }
            if (pendingShot != null && updatesInZone >= shootAt) {
                FrameCapture.request(pendingShot);
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s state %s, frame %d", pendingShot, who,
                        watched.getState(), watched.getCurrentFrame()));
                pendingShot = null;
            }
            Creature.State state = watched.getState();
            if (state == Creature.State.FLINCH) {
                flinched = true;
                if (flinchStart < 0) {
                    flinchStart = updatesInZone;
                }
            } else if (flinchStart >= 0 && flinchEnd < 0) {
                flinchEnd = updatesInZone;
            }
            if (state == Creature.State.DEATH) {
                int frame = watched.getCurrentFrame();
                if (frame < lastFrame) {
                    looped = true;
                }
                lastFrame = frame;
                framesSeen++;
                if (!deathShot && frame >= watched.getFrameCount(Creature.State.DEATH) / 2) {
                    deathShot = true;
                    String name = NAME + "_" + (watched instanceof Player ? "player" : "drowned") + "_dying";
                    FrameCapture.request(name);
                    FrameCapture.note(name + ": " + who + " falling, death frame " + frame + " of "
                            + watched.getFrameCount(Creature.State.DEATH));
                }
            }
        }

        private void noteHit(String hit, boolean stun) {
            int length = flinchStart < 0 ? 0 : (flinchEnd < 0 ? -1 : flinchEnd - flinchStart);
            if (!stun) {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "AC5 %s, %s: flinch played = %b (state after %d updates: %s); expected false -> %b",
                        who, hit, flinched, WATCH, watched.getState(), !flinched));
            } else {
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "AC5 %s, %s: flinch played = %b, for %d updates = %.0f ms (sheet %d frames, %d updates as "
                                + "rendered); expected 21 updates (350 ms, TODO R2) +- 3 -> %b",
                        who, hit, flinched, length, length * 1000 / 60.0, watched.getFrameCount(Creature.State.FLINCH),
                        watched.getStateDuration(Creature.State.FLINCH), flinched && Math.abs(length - Creature.STUN_UPDATES) <= 3));
            }
        }

        private void noteDeath() {
            int last = watched.getFrameCount(Creature.State.DEATH) - 1;
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "AC5 %s, killing hit: dead = %b, death sheet %d frames (%d updates), watched %d updates: death "
                            + "looped = %b, stopped on its last frame = %b (frame %d) -> %b",
                    who, watched.isDead(), last + 1, watched.getStateDuration(Creature.State.DEATH), framesSeen, looped,
                    lastFrame == last, lastFrame, watched.isDead() && !looped && lastFrame == last));
        }

        private void next(int updatesInZone, int wait) {
            step++;
            stepAt = updatesInZone + wait;
        }

        // AC7: what a player would see differ from the video, and what became of it.
        private static void noteDifferences() {
            double playerPx = Player.BASE_SPEED * 60;
            String[] differences = {
                    "Walking speed (everywhere): the Marauder walked 270 px/s, about 2.0 of his heights a second; in "
                            + "the video he covers about 3.5 (440 px/s at 125 px tall). Fixed: Player.BASE_SPEED "
                            + QaActors.f2(Player.BASE_SPEED) + " px per update (" + f1(playerPx) + " px/s), see AC2",
                    "Drowned walking speed: was a fixed 1.0 px per update, chosen by hand. Fixed: tied to the game "
                            + "files' speeds, 8 (T:monstervarieties r1219 MovementSpeed) against the player's 37 "
                            + "(metadata/characters/character.ot Pathfinding base_speed): " + QaActors.f2(Creature.WALK_SPEED)
                            + " px per update, so it keeps the same share of the player's speed now he walks faster",
                    "Player's swing (attacking anything): the blow landed at 45 % of the swing, on frame 4 of 9 while "
                            + "the fist was still going up. Fixed: it lands at the start of frame 7 (7/9 of the swing), "
                            + "when the fist comes down on the target, see AC4",
                    "Drowned's swing: it plays the game's 1.2 s clip (72 updates), the blow lands at 0.55 of it "
                            + "(update 40, frame 6.6 of 12, the arm down), then it rests until 2400 ms (144 updates) "
                            + "after the swing began (T:monstervarieties r1219 AttackSpeed). The video AvpS5iyn9mw "
                            + "(80-84-0.1/f023-f026) shows a Drowned starting its swing at a Witch, who kills it before "
                            + "the slam, so the real swing's length is not timed. Left out (UNVERIFIED): kept at the "
                            + "clip's own length, not stretched over the attack time, see AC4",
                    "Stun (any big hit): the flinch lasted as long as its sheet, 500 ms for the Marauder (5 frames) and "
                            + "1.1 s for the Drowned (11 frames); a stun lasts 350 ms (TODO R2). Fixed: the flinch plays "
                            + "at the speed that fits it in 21 updates, see AC5",
                    "Feet sliding while walking: at the new speed the Marauder's feet would travel 336 px per run "
                            + "cycle against the 177 px stride the sheet shows (+90 %), the Drowned's 127 px against 79 "
                            + "(+61 %). Fixed: marauder_run_unarmed updatesPerFrame 6 -> 3 and zombie_walk1 6 -> 4, "
                            + "see AC3",
                    "Drowned's death: the video's Drowned is flat on the sand about 0.3 s after it starts to fall "
                            + "(timer 23.88 standing, 23.98 falling, 24.18 flat) and stays there; ours is flat by frame "
                            + "4-5 of 14 (0.4-0.5 s) and stays on its last frame. Left out: within the video's 0.1 s "
                            + "frame steps and the start of the fall can't be timed closer",
                    "Size on screen: the Marauder and the Drowned match the video within the limits (AC1), no sheet "
                            + "re-rendered. Left out: no change needed",
                    "Hit effects: the video shows blood and a flash on each punch; ours shows the damage number "
                            + "(and plays the swing sound) only. Left out: blood and impact particles are not in the files we extract "
                            + "(out of scope, spec 079)",
                    "Hillock still walks at his own hand-set 0.85 px per update, now further below the player's speed "
                            + "than the files' 16 against 37 say. Left out: Hillock is a later slice of QA04",
                    "Swing with the Driftwood Club: the Marauder swings his bare-handed sheet with nothing in his hand "
                            + "(the stills are too dark and blurred to tell what the video's Marauder holds). Not fixable: there is no armed Marauder sheet; "
                            + "new animations are out of scope"};
            for (int i = 0; i < differences.length; i++) {
                FrameCapture.note("AC7 difference " + (i + 1) + ": " + differences[i]);
            }
        }
    }
}
