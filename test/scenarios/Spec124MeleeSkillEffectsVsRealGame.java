package scenarios;

import Exile.actors.Creature;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.GemType;
import Exile.combat.MovementSkills;
import Exile.combat.PlayerCombat;
import Exile.effects.CrushEffects;
import Exile.effects.LeapSlamArt;
import Exile.effects.MoltenStrikeArt;
import Exile.effects.ParticlePlayer;
import Exile.effects.ShieldCrushArt;
import Exile.effects.MoltenEffects;
import Exile.effects.SkillEffects;
import Engine.FrameCapture;
import scenarios.Spec030ShieldCrush.ShieldCrushScript;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 124-melee-skill-effects-vs-real-game:
// Match Molten Strike, Leap Slam and Shield Crush effects to the real game.
public final class Spec124MeleeSkillEffectsVsRealGame {
    private Spec124MeleeSkillEffectsVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_skill_molten_strike", QaSkillMoltenStrike::new);
        registry.register("qa_skill_leap_slam", QaSkillLeapSlam::new);
        registry.register("qa_skill_shield_crush", QaSkillShieldCrush::new);
        registry.register("qa_skill_melee_frame_time", QaSkillMeleeFrameTime::new);
    }

    private static String f(String format, Object... values) {
        return String.format(java.util.Locale.ROOT, format, values);
    }

    // Shots after the effect starts: +0, +250 and +600 ms (updates at 60 a second), and the check that it is gone.
    static final int[] SHOT_UPDATES = {0, 15, 36};
    static final String[] SHOT_SUFFIX = {"_a", "_b", "_c"};
    static final int GONE_UPDATES = 120;

    // The reference: real PoE 1 footage, stills cached under runs/.web-cache/video/<id>/<folder>/, each read by
    // eye on the 1920x1080 frame, every size in the character's own heights (the video's zoom cancels out).
    static final class Ref {
        private Ref() {
        }

        // Molten Strike: "Fresh Ruthless SSF Run With Marauder Molten Strike" (3.24, 1080p PC), the Twilight Strand,
        // character level 3, against the Fecund Cannibal pack; the player's character about 120 px high.
        static final String MOLTEN_VIDEO = "lmklxPbpfRw";
        // Leap Slam: the Sunder Marauder league start of spec 082 (1080p PC), the Chamber of Sins (Act 2: no Act 1
        // use was found), character about 150 px high, a dark scene with the map overlay on.
        static final String LEAP_VIDEO = "EQYAeIBkVTA";
        // Shield Crush: a Shield Crush Slayer campaign run (1080p PC), the Brutus fight in the Upper Prison; the
        // player stands hidden behind Brutus and several uses overlap: only the look is read, no size.
        static final String CRUSH_VIDEO = "SCamLlsTanY";

        // {still, video time, what it shows}
        static final String[][] MOLTEN_FRAMES = {
                {"255-258-0.1/f014.png", "4:16.3", "wind-up: weapon raised, the head glows orange"},
                {"255-258-0.1/f016.png", "4:16.5", "downswing: orange swoosh"},
                {"255-258-0.1/f017.png", "4:16.6", "the hit: a yellow-orange flash on the target on the same frame "
                        + "(core about 255 220 120, edge 240 120 30), about 70-80 px across"},
                {"255-258-0.1/f018.png", "4:16.7", "+100 ms: the flash wider, the balls leave the target"},
                {"255-258-0.1/f020.png", "4:16.9", "+300 ms (nearest to +250): two balls in flight, a bright head "
                        + "about 25 px (0.2 character heights) with an orange comet tail 60-90 px"},
                {"255-258-0.1/f022.png", "4:17.1", "+500 ms: the landings, two fire rings 170 and 148 px across "
                        + "(1.32 character heights) centred 187 and 237 px from the hit (1.77 character heights), a "
                        + "yellow molten pool in one; flight about 400 ms"},
                {"255-258-0.1/f023.png", "4:17.2", "+600 ms: the rings redder and darker"},
                {"255-258-0.1/f024.png", "4:17.3", "+700 ms: the rings gone, a small magma blob and flames"},
                {"255-258-0.1/f025.png", "4:17.4", "+800 ms: only embers: gone"},
        };
        static final String[][] LEAP_FRAMES = {
                {"1481-1484-0.1/f010.png", "24:42.9", "standing before the leap"},
                {"1481-1484-0.1/f011.png", "24:43.0", "take-off: the axe overhead, still on the ground; no dust seen"},
                {"1481-1484-0.1/f012.png", "24:43.1", "+100 ms: in the air, pink-red streaks behind the body"},
                {"1481-1484-0.1/f013.png", "24:43.2", "+200 ms (nearest to +250): near the top, the body about 0.8-1.2 "
                        + "character heights above where it stood"},
                {"1481-1484-0.1/f014.png", "24:43.3", "+300 ms: coming down"},
                {"1481-1484-0.1/f015.png", "24:43.4", "+400 ms: landed (about 0.35 s in the air), a red burst at the "
                        + "feet 110-150 px across (0.7-1.0 character heights; it may be partly blood)"},
                {"1481-1484-0.1/f017.png", "24:43.6", "+600 ms: red wisps fading"},
                {"1481-1484-0.1/f020.png", "24:43.9", "+900 ms: gone"},
        };
        static final String[][] CRUSH_FRAMES = {
                {"279-285-0.1/f026.png", "4:41.5", "before: the player in red against Brutus"},
                {"279-285-0.1/f027.png", "4:41.6", "the swipe: a pale orange-white crescent about 230 px tall in front "
                        + "of the player"},
                {"279-285-0.1/f028.png", "4:41.7", "+100 ms: pale arcs and a red streak"},
                {"279-285-0.1/f029.png", "4:41.8", "+200 ms: brown smoke going out up-right"},
                {"279-285-0.1/f030.png", "4:41.9", "+300 ms (nearest to +250): grey-white crescents one beyond the "
                        + "other, brown smoke, sparks and a white burst at the far end about 230 px ahead"},
                {"279-285-0.1/f031.png", "4:42.0", "+400 ms: the farthest crescent about 330 px ahead; arcs of another "
                        + "use start up-left (the uses overlap)"},
        };

        // Molten Strike, read on the stills (see MOLTEN_FRAMES; ±5 % by eye, the character's height ±10 px).
        static final double MOLTEN_HIT_GAP_SECONDS = 0;
        static final double MOLTEN_LANDING_DISTANCE_HEIGHTS = (187 + 237) / 2.0 / 120;
        static final double MOLTEN_LANDING_WIDTH_HEIGHTS = (170 + 148) / 2.0 / 120;
        static final double MOLTEN_LANDING_SECONDS = 0.45;
        // Leap Slam (LEAP_FRAMES).
        static final double LEAP_AIR_SECONDS = 0.35;
        static final double LEAP_ARC_HEIGHTS = 0.95;
        static final double LEAP_LANDING_WIDTH_HEIGHTS = (110 + 150) / 2.0 / 150;
        static final String LEAP_KNOCKBACK = "UNVERIFIED (too dark, the monsters hidden by a fence)";
        // Shield Crush (CRUSH_FRAMES): the player is hidden, so no size in character heights is read.
        static final String CRUSH_SWIPE = "f027 (4:41.6) the swipe's crescent, the waves follow over f028-f031 "
                + "(about 100 ms apart); sizes UNVERIFIED";

        // The still each compare image shows, and the rectangle around the character and the effect.
        static final QaActors.Still MOLTEN_STILL = new QaActors.Still(MOLTEN_VIDEO, "255-258-0.1/f022.png",
                "at 4:17.1 (Molten Strike's landings, +500 ms after the hit)", new int[]{660, 280, 600, 440});
        static final QaActors.Still LEAP_STILL = new QaActors.Still(LEAP_VIDEO, "1481-1484-0.1/f013.png",
                "at 24:43.2 (Leap Slam near the top of its arc, +200 ms)", new int[]{760, 60, 560, 520});
        static final QaActors.Still CRUSH_STILL = new QaActors.Still(CRUSH_VIDEO, "279-285-0.1/f030.png",
                "at 4:41.9 (Shield Crush's waves, +300 ms after the swipe)", new int[]{650, 100, 700, 550});

        // AC7: what differs from the video, and what was done about it.
        static final String[][] DIFFERENCES = {
                {"Molten Strike, the landings: ours 1.71 character heights across, the video's fire rings 1.32",
                        "fixed: MoltenStrikeArt.LANDING_SCREEN_SCALE 0.77 (qa_skill_molten_strike AC2 landing line, "
                                + "qa_skill_molten_strike_c.png)"},
                {"Leap Slam, time in the air: ours 500 ms, the video's about 350 ms",
                        "fixed: GemType.LEAP_MILLIS 500 -> 350 (qa_skill_leap_slam AC3 time in the air line)"},
                {"Leap Slam, the arc: ours rose 60 px (0.49 character heights), the video's about 0.95",
                        "fixed: GemType.LEAP_ARC 60 -> 117 px (qa_skill_leap_slam AC3 arc line, qa_skill_leap_slam_b.png)"},
                {"Molten Strike, where the balls land: ours 5-20 units from the target (0.35-1.41 character heights, "
                        + "mean 0.88), the video's about 1.77", "fixed: SkillEffects.BALL_MIN/MAX_DISTANCE 5-20 -> "
                        + "17.5-32.5 units (mean 25 units = 1.77 character heights; qa_skill_molten_strike AC2 ball "
                        + "landing line, qa_skill_molten_strike_c.png)"},
                {"Molten Strike, colours: the video's landing is a fiery orange ring with a yellow molten pool, ours a "
                        + "paler red-orange ring", "not fixable: the game adds light (additive HDR blending); Java2D "
                        + "draws the brightness as alpha, paler over the sand"},
                {"Molten Strike, the ball: the video's has a glowing head and an orange comet tail 0.5-0.75 character "
                        + "heights long; ours a small rock with sparks", "left out: the ball's trail has no texture "
                        + "in the file (spec 089), its rock is drawn from its mesh"},
                {"Molten Strike, the landing's life: the video's bright ring about 200 ms, embers gone by about 450 ms; "
                        + "ours lit longer (AC2 landing line)", "left out: the file's lifetimes are kept"},
                {"Leap Slam, the landing: ours the file's dust rings, 2.62 character heights across; the video's burst "
                        + "0.7-1.0 across", "fixed: LeapSlamArt.LANDING_SCREEN_SCALE 0.33 on the landing's play only, "
                        + "the takeoff keeps the file's size (qa_skill_leap_slam AC3 landing line, "
                        + "qa_skill_leap_slam_c.png)"},
                {"Leap Slam, the take-off: no dust seen on the video's take-off; ours plays rig.ao at the feet (spec "
                        + "090's reading)", "left out: unverified either way (the video's feet are in the dark)"},
                {"Leap Slam, the video's pink-red streaks behind the body in the air", "left out: the player's body "
                        + "and weapon trails are not drawn (allowed difference)"},
                {"Shield Crush, the waves: the video's are grey-white crescents one beyond the other with brown smoke, "
                        + "sparks and a white burst at the far end; ours the same parts", "matches by look; sizes "
                        + "UNVERIFIED (the player is hidden and uses overlap on the only footage found)"},
                {"Shield Crush, the ground band (grd_fwdline.pet #0) lives 3.0 s in the file but its alpha is 0 well "
                        + "before; its play is still counted after 2 s", "left as the file says: nothing is drawn by "
                        + "then (qa_skill_shield_crush AC5 line: lit pixels 0)"},
                {"all three: screen shake and distortion (the bends of Leap Slam's rings and Shield Crush's swipe)",
                        "left out: the camera has no shake, Java2D no distortion"},
        };

        static void noteFrames(String scenario, String skill, String video, String[][] frames) {
            if (frames.length == 0) {
                FrameCapture.note(scenario + ": AC1 " + skill + ": UNVERIFIED, no usable frame");
            }
            for (String[] frame : frames) {
                FrameCapture.note(scenario + ": AC1 " + skill + " reference frame: YouTube " + video + " at " + frame[1]
                        + ", still " + video + "/" + frame[0] + " - " + frame[2]);
            }
        }

        static void noteDifferences(String scenario) {
            for (int i = 0; i < DIFFERENCES.length; i++) {
                FrameCapture.note(scenario + ": AC7 difference " + (i + 1) + ": " + DIFFERENCES[i][0] + " -> "
                        + DIFFERENCES[i][1]);
            }
        }

        // Ours against the video's value: the gap in percent and whether it is within `limit` (0.2 = 20 %).
        static String against(double ours, double video, double limit) {
            return f("%s, within %.0f %% = %b", QaActors.pct(ours, video), limit * 100,
                    Math.abs(ours - video) <= limit * Math.abs(video));
        }
    }

    // Measures of effects drawn alone on a mid-grey picture (a pixel is lit when a channel moved more than 25 of 255,
    // as spec 095's probe): headless, once, at report time.
    static final class Probe {
        private static final int SIDE = 900;

        private Probe() {
        }

        // The lit pixels of the plays drawn around (x, y): {count, x min, x max, y min, y max} in px from (x, y).
        static int[] extent(java.util.List<ParticlePlayer.Play> plays, double x, double y) {
            java.awt.image.BufferedImage probe = new java.awt.image.BufferedImage(SIDE, SIDE,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = probe.createGraphics();
            g.setColor(new java.awt.Color(128, 128, 128));
            g.fillRect(0, 0, SIDE, SIDE);
            g.translate(SIDE / 2.0 - x, SIDE / 2.0 - y);
            Engine.Canvas canvas = new Engine.Canvas(g, probe);
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, true);
            }
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, false);
            }
            g.dispose();
            int count = 0;
            int[] box = {0, SIDE, -1, SIDE, -1};
            for (int py = 0; py < SIDE; py++) {
                for (int px = 0; px < SIDE; px++) {
                    if (Spec095ShieldCrushParticleEffect.ShieldCrushEffect.isLit(probe.getRGB(px, py))) {
                        count++;
                        box[1] = Math.min(box[1], px);
                        box[2] = Math.max(box[2], px);
                        box[3] = Math.min(box[3], py);
                        box[4] = Math.max(box[4], py);
                    }
                }
            }
            if (count == 0) {
                return new int[]{0, 0, 0, 0, 0};
            }
            return new int[]{count, box[1] - SIDE / 2, box[2] - SIDE / 2, box[3] - SIDE / 2, box[4] - SIDE / 2};
        }

        // One play of a phase from (0, 0) aimed right (rig scaled by `pathScale` when above 0), run headless to its
        // end: {updates until over, widest lit width (x) px, its age, farthest lit point ahead (x) px, tallest lit
        // height (y) px, last age with lit pixels}.
        static double[] life(ParticlePlayer.Phase phase, double pathScale, long seed) {
            ParticlePlayer.Play play = phase.play(0, 0, 0, seed);
            if (pathScale > 0) {
                play.setPathScale(pathScale);
            }
            double widest = 0;
            int widestAge = 0;
            double ahead = 0;
            double tallest = 0;
            int lastLit = 0;
            int updates = 0;
            while (!play.isOver() && updates < 600) {
                play.update();
                updates++;
                if (updates % 2 != 1) {
                    continue;
                }
                int[] e = extent(java.util.List.of(play), 0, 0);
                if (e[0] == 0) {
                    continue;
                }
                lastLit = updates;
                if (e[2] - e[1] > widest) {
                    widest = e[2] - e[1];
                    widestAge = updates;
                }
                ahead = Math.max(ahead, e[2]);
                tallest = Math.max(tallest, e[4] - e[3]);
            }
            return new double[]{updates, widest, widestAge, ahead, tallest, lastLit};
        }
    }

    // AC2, AC5, AC6: one Molten Strike at the middle of three Drowned within reach, timed and sized against the video.
    static class QaSkillMoltenStrike extends MoltenScript {
        private static final String SHOT = "qa_skill_molten_strike";
        // molten_strike_effect's first use (spec 089), the base build's notes (scratch/before/molten/notes.txt,
        // frame 598): the Drowned lost 14.9583 life, of which the balls' hits rolled 4.966; 4 balls; the strike hit.
        private static final double BEFORE_LOST = 14.9583;
        private static final double BEFORE_BALLS_ROLLED = 4.966;
        private static final int BEFORE_BALLS = 4;
        private final Monster[] pack = new Monster[3];
        private int tick;
        private boolean watching;
        private int pressTick = -1;
        private int swingStart = -1;
        private int damageTick = -1;
        private int effectTick = -1;
        private java.util.List<PlayerCombat.Struck> seenStruck;
        private ParticlePlayer.Play hitBefore;
        private ParticlePlayer.Play hit;
        private java.util.List<MoltenEffects.MagmaBall> balls;
        private boolean stunned;
        private double struckFor;
        private final double[] lifeBefore = new double[3];
        private int[] box;
        private boolean playingLate;

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (!watching) {
                return;
            }
            if (swingStart < 0 && player.getState() == Creature.State.ATTACK) {
                swingStart = tick;
            }
            if (damageTick < 0 && zone.getCombat().getLog().getLastStruck() != seenStruck) {
                damageTick = tick;
                java.util.List<PlayerCombat.Struck> struck = zone.getCombat().getLog().getLastStruck();
                struckFor = struck.isEmpty() || struck.get(0).hit() == null ? 0 : struck.get(0).hit().total();
                stunned = pack[1].getState() == Creature.State.FLINCH;
                balls = zone.getCombat().getLog().getLastMagmaBalls();
            }
            if (effectTick < 0 && zone.getEffects().getMolten().getLastMoltenHit() != hitBefore) {
                effectTick = tick;
                hit = zone.getEffects().getMolten().getLastMoltenHit();
                box = new int[]{Math.max(0, zone.getCamera().toScreenX(pack[1].getFeetX()) - 400),
                        Math.max(0, zone.getCamera().toScreenY(pack[1].getFeetY()) - 330), 800, 560};
            }
            if (effectTick < 0) {
                return;
            }
            int after = tick - effectTick;
            for (int s = 0; s < SHOT_UPDATES.length; s++) {
                if (after == SHOT_UPDATES[s]) {
                    FrameCapture.request(SHOT + SHOT_SUFFIX[s]);
                    note(f("%s%s: +%.0f ms (%d updates) after the hit effect started; hit play age %d, balls in the "
                                    + "air %d, Molten Strike plays %d, live particles %d", SHOT, SHOT_SUFFIX[s],
                            after * 1000 / 60.0, after, hit.getAge(), zone.getCombat().countMagmaBallsInFlight(),
                            zone.getEffects().getMolten().countMoltenPlays(), zone.getEffects().getMolten().countMoltenParticles()));
                }
            }
            if (after == GONE_UPDATES) {
                playingLate = zone.getEffects().getMolten().countMoltenPlays() > 0;
                note(f("AC5 Molten Strike effect playing at +2000 ms = %b (plays %d, live particles %d)", playingLate,
                        zone.getEffects().getMolten().countMoltenPlays(), zone.getEffects().getMolten().countMoltenParticles()));
                watching = false;
            }
        }

        @Override
        protected void script() {
            double[] replay = new double[3];
            // AC6 first: molten_strike_effect's first use replayed in its own set-up (the same steps and seeds).
            then(1, () -> {
                hitsAndMana();
                socketMolten(null);
                moveAwayFromSpawn();
                double standX = player.getFeetX();
                double standY = player.getFeetY();
                double turn = openTurn(new double[][]{{120, 0}, {290, 0}, {120, 170}, {120, -170}});
                double[] at = turned(new double[]{120, 0}, turn);
                pack[0] = addDrowned(at[0], at[1], 8901, 5000);
                replay[1] = standX;
                replay[2] = standY;
            });
            then(1, () -> {
                zone.getCombat().seedSkillEffects(89);
                zone.getCombat().seedDamageRandom(89);
                pack[0].refillLife();
            });
            then(1, () -> {
                player.respawn(replay[1], replay[2]);
                pointAtMonster(pack[0]);
                replay[0] = pack[0].getLife();
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false));
            then(110, () -> {
            });
            then(1, () -> {
                java.util.List<MoltenEffects.MagmaBall> thrown = zone.getCombat().getLog().getLastMagmaBalls();
                double rolled = 0;
                for (MoltenEffects.MagmaBall ball : thrown) {
                    for (Exile.combat.Damage d : ball.getHits()) {
                        rolled += d.total();
                    }
                }
                double lost = replay[0] - pack[0].getLife();
                // The strike's own share: what the Drowned lost less what the balls' hits on it rolled.
                double strikeLost = lost - rolled;
                double strikeBefore = BEFORE_LOST - BEFORE_BALLS_ROLLED;
                note(f("AC6 Molten Strike, molten_strike_effect's set-up replayed (one Drowned 120 px away, life 5000, "
                                + "seeds 89): strike hit %b, balls %d (before %d), the strike's own damage %.3f (before %.3f "
                                + "= 14.9583 - 4.966, the balls' roll logged to 3 decimals; spec 089 logs no stun); equal = "
                                + "%b. The balls' hits on the struck Drowned rolled %.3f "
                                + "(before %.3f), the Drowned lost %.4f life in all (before %.4f): these change with the balls' "
                                + "landing distance (scope 5: %.1f-%.1f units, was 5-20), now outside their %.0f px burst "
                                + "around the struck Drowned; the earlier scenario molten_strike_effect runs with the same "
                                + "range in this build",
                        zone.getCombat().getLog().didLastStrikeLand(), thrown.size(), BEFORE_BALLS, strikeLost,
                        strikeBefore, thrown.size() == BEFORE_BALLS && Math.abs(strikeLost - strikeBefore) < 0.0006,
                        rolled, BEFORE_BALLS_ROLLED, lost, BEFORE_LOST,
                        MoltenEffects.BALL_MIN_DISTANCE / Player.PIXELS_PER_UNIT,
                        MoltenEffects.BALL_MAX_DISTANCE / Player.PIXELS_PER_UNIT, MoltenEffects.BALL_RADIUS));
                zone.getInstance().removeMonster(pack[0]);
            });
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                zone.getCombat().forceAttackRolls(true);
                double[][] layout = {{70, -50}, {80, 0}, {70, 50}};
                double turn = openTurn(layout);
                for (int i = 0; i < 3; i++) {
                    double[] at = turned(layout[i], turn);
                    pack[i] = addDrowned(at[0], at[1], 12401 + i, 400);
                }
                note(f("setup: a new %s (level %d), %s in the main hand holding %s (skill slot %d, key %s); three "
                                + "standing Drowned (life 400) %.0f, %.0f and %.0f px away, the strike aimed at the middle "
                                + "one (reach %.0f px); attack rolls forced to hit; seeds 124",
                        player.getCharacterClass(), player.getLevel(), club.getName(), gem(molten),
                        slotOf(GemType.MOLTEN_STRIKE), player.getSkillBar().getKeyName(slotOf(GemType.MOLTEN_STRIKE)),
                        distance(pack[0]), distance(pack[1]), distance(pack[2]), player.getReach()));
            });
            then(5, () -> {
                for (int i = 0; i < 3; i++) {
                    lifeBefore[i] = pack[i].getLife();
                }
                zone.getCombat().seedSkillEffects(124);
                zone.getCombat().seedDamageRandom(124);
                pointAtMonster(pack[1]);
                seenStruck = zone.getCombat().getLog().getLastStruck();
                hitBefore = zone.getEffects().getMolten().getLastMoltenHit();
                watching = true;
                pressTick = tick;
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false);
                placeMouse(MOUSE_AWAY);
            });
            then(GONE_UPDATES + 40, () -> {
            });
            then(1, this::report);
            then(5, () -> QaActors.writeCompare(SHOT, SHOT + "_c", box, Ref.MOLTEN_STILL,
                    "the video's targets and light differ (see AC7); sizes are compared in character heights"));
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
        }

        private void report() {
            Ref.noteFrames(SHOT, "Molten Strike", Ref.MOLTEN_VIDEO, Ref.MOLTEN_FRAMES);
            int height = QaActors.standingHeight(player);
            int gap = effectTick - damageTick;
            note(f("AC2 timing: the swing started on update %d after the press, the damage landed on update %d, the hit "
                            + "effect started on update %d: effect minus damage = %d updates (%.3f s); video: %.3f s (the "
                            + "flash on the frame the weapon lands); %s", swingStart - pressTick, damageTick - pressTick,
                    effectTick - pressTick, gap, gap / 60.0, Ref.MOLTEN_HIT_GAP_SECONDS,
                    Math.abs(gap / 60.0 - Ref.MOLTEN_HIT_GAP_SECONDS) <= 1 / 30.0 ? "the same frame of the video (one "
                            + "video frame is 1/30 s): match" : "not the same frame  <-- WRONG"));
            double sum = 0;
            StringBuilder each = new StringBuilder();
            for (MoltenEffects.MagmaBall ball : balls) {
                double d = Math.hypot(ball.getLandX() - ball.fromX, ball.getLandY() - ball.fromY);
                sum += d;
                each.append(f("%s%.1f", each.length() == 0 ? "" : ", ", d));
            }
            double mean = balls.isEmpty() ? 0 : sum / balls.size();
            note(f("AC2 balls launched %d from the struck Drowned (the gem's count %d: GemType.MOLTEN_STRIKE_BALLS = "
                            + "T:grantedeffectstatsets r3773 MoltenStrike base_number_of_projectiles 4; "
                            + "resources/gem_levels.txt holds no ball column, its MOLTEN_STRIKE rows give level, mana and "
                            + "effectiveness only): equal = %b", balls.size(), GemType.MOLTEN_STRIKE_BALLS,
                    balls.size() == GemType.MOLTEN_STRIKE_BALLS));
            note(f("AC2 ball landing distances from the struck Drowned's feet: %s px; mean %.1f px = %.2f units (px / "
                            + "Player.PIXELS_PER_UNIT %.2f) = %.2f character heights (ours %d px high); video: %.2f "
                            + "character heights; %s; the range (SkillEffects.BALL_MIN/MAX_DISTANCE): old 5-20 units "
                            + "(43.5-174.0 px, mean 12.5 units), new %.1f-%.1f units (%.1f-%.1f px, mean %.1f units)",
                    each, mean, mean / Player.PIXELS_PER_UNIT, Player.PIXELS_PER_UNIT, mean / height, height,
                    Ref.MOLTEN_LANDING_DISTANCE_HEIGHTS, Ref.against(mean / height, Ref.MOLTEN_LANDING_DISTANCE_HEIGHTS,
                            0.2), MoltenEffects.BALL_MIN_DISTANCE / Player.PIXELS_PER_UNIT,
                    MoltenEffects.BALL_MAX_DISTANCE / Player.PIXELS_PER_UNIT, MoltenEffects.BALL_MIN_DISTANCE,
                    MoltenEffects.BALL_MAX_DISTANCE, (MoltenEffects.BALL_MIN_DISTANCE + MoltenEffects.BALL_MAX_DISTANCE)
                            / 2 / Player.PIXELS_PER_UNIT));
            MoltenStrikeArt art = zone.getEffects().getMolten().getMoltenArt();
            double[] landing = Probe.life(art.getPhase(MoltenStrikeArt.LANDING_FILE), 0, 4242);
            note(f("AC2 landing effect (moltenchunk_impact.ao alone, headless, seed 4242): widest lit width %.0f px at age "
                            + "%.0f updates = %.2f character heights; video %.2f: %s; lit for %.0f updates (%.0f ms), over "
                            + "after %.0f updates; video: visible about %.0f ms", landing[1], landing[2],
                    landing[1] / height, Ref.MOLTEN_LANDING_WIDTH_HEIGHTS,
                    Ref.against(landing[1] / height, Ref.MOLTEN_LANDING_WIDTH_HEIGHTS, 0.2), landing[5],
                    landing[5] * 1000 / 60, landing[0], Ref.MOLTEN_LANDING_SECONDS * 1000));
            double[] hitLife = Probe.life(art.getPhase(MoltenStrikeArt.HIT_FILE), 0, 4242);
            double[] rock = art.getRockSize();
            note(f("AC2 hit effect (heavy_molten_strike_hit.ao alone): widest %.0f px (%.2f character heights), lit for "
                            + "%.0f updates; the ball's rock %s px (%.2f character heights across); arc top %.0f px "
                            + "(SkillEffects.BALL_ARC_HEIGHT, %.2f character heights), flight %d updates (%.0f ms)",
                    hitLife[1], hitLife[1] / height, hitLife[5], rock == null ? "-" : f("%.0f x %.0f", rock[0], rock[1]),
                    rock == null ? 0 : rock[0] / height, MoltenEffects.BALL_ARC_HEIGHT,
                    MoltenEffects.BALL_ARC_HEIGHT / height, MoltenEffects.BALL_FLIGHT_UPDATES,
                    MoltenEffects.BALL_FLIGHT_UPDATES * 1000 / 60.0));
            note(f("AC5 effect playing at +2000 ms: %b (expected false)", playingLate));
            StringBuilder hurt = new StringBuilder();
            String[] names = {"left", "middle (struck)", "right"};
            for (int i = 0; i < 3; i++) {
                int hits = (i == 1 && struckFor > 0) ? 1 : 0;
                for (MoltenEffects.MagmaBall ball : balls) {
                    hits += ball.getHurt().contains(pack[i]) ? 1 : 0;
                }
                hurt.append(f("%s[%s Drowned: damage %.4f, hits %d%s]", hurt.length() == 0 ? "" : " ", names[i],
                        lifeBefore[i] - pack[i].getLife(), hits, i == 1 ? ", stunned " + stunned : ""));
            }
            note("AC6 this set-up (three Drowned, seeds 124; log only, no earlier scenario has it): " + hurt
                    + "; the strike rolled " + f("%.4f", struckFor));
        }
    }

    // AC3, AC5, AC6: one Leap Slam about 250 px on open sand, two Drowned near the landing point.
    static class QaSkillLeapSlam extends LeapScript {
        private static final String SHOT = "qa_skill_leap_slam";
        private static final double JUMP = 250;
        // leap_slam_effect's run 1 (spec 090), the base build's notes (scratch/before/leap/notes.txt, frame 772): the
        // Drowned 59.98 px from the landing point, damage 10.7748, stunned true, knocked from (1954.43, 8409.78) to
        // (1985.59, 8494.23); one monster in the slam; 299.74 px jumped.
        private static final double BEFORE_DAMAGE = 10.7748;
        private static final boolean BEFORE_STUNNED = true;
        private static final int BEFORE_HITS = 1;
        private static final double BEFORE_JUMPED = 299.74;
        private static final double REPLAY_JUMP = 300;
        private double turn;
        private double standX;
        private double standY;
        private final Monster[] near = new Monster[2];
        private int tick;
        private PlayerCombat.Leap seen;
        private PlayerCombat.Leap watched;
        private boolean main;
        private int startedAt = -1;
        private int landedAt = -1;
        private int[] box;

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            PlayerCombat.Leap now = zone.getCombat().getMovement().getLeap();
            if (now != null && now != seen) {
                seen = now;
                watched = now;
                startedAt = tick;
                landedAt = -1;
                if (main) {
                    placeMouse(MOUSE_AWAY);
                    // The take-off point and the landing point, with room above for the arc.
                    int fromX = zone.getCamera().toScreenX(standX);
                    int fromY = zone.getCamera().toScreenY(standY);
                    int toX = zone.getCamera().toScreenX(standX + Math.cos(turn) * JUMP);
                    int toY = zone.getCamera().toScreenY(standY + Math.sin(turn) * JUMP);
                    int left = Math.max(0, Math.min(fromX, toX) - 160);
                    int top = Math.max(0, Math.min(fromY, toY) - 280);
                    box = new int[]{left, top, Math.min(1920 - left, Math.abs(toX - fromX) + 320),
                            Math.min(1080 - top, Math.abs(toY - fromY) + 380)};
                }
            }
            if (watched == null || startedAt < 0) {
                return;
            }
            if (watched.isFinished() && landedAt < 0) {
                landedAt = tick;
            }
            if (!main) {
                return;
            }
            int after = tick - startedAt;
            for (int s = 0; s < SHOT_UPDATES.length; s++) {
                if (after == SHOT_UPDATES[s]) {
                    FrameCapture.request(SHOT + SHOT_SUFFIX[s]);
                    note(f("%s%s: +%.0f ms (%d updates) after the takeoff effect started; the player lifted %.1f px, "
                                    + "jump update %d of %d, landed %b; Leap Slam plays %d, live particles %d", SHOT,
                            SHOT_SUFFIX[s], after * 1000 / 60.0, after, player.getLift(), watched.getDash().getUpdates(),
                            MovementSkills.LEAP_UPDATES, watched.isFinished(), zone.getEffects().getMovement().countLeapPlays(),
                            zone.getEffects().getMovement().countLeapParticles()));
                }
            }
            if (after == GONE_UPDATES) {
                note(f("AC5 Leap Slam effect playing at +2000 ms = %b (plays %d, live particles %d)",
                        zone.getEffects().getMovement().countLeapPlays() > 0, zone.getEffects().getMovement().countLeapPlays(),
                        zone.getEffects().getMovement().countLeapParticles()));
            }
        }

        @Override
        protected void script() {
            double[] replayAt = new double[2];
            Monster[] replayed = new Monster[1];
            // AC6 first: leap_slam_effect's run 1 replayed in its own set-up (the same steps and seeds).
            then(1, () -> {
                player.setLevel(10);
                zone.getCombat().forceAttackRolls(true);
                wearVigilant(player, leapGem, null, null);
                placeForTheRun();
                double[] at = turned(new double[]{REPLAY_JUMP, 60}, turn);
                replayAt[0] = at[0];
                replayAt[1] = at[1];
                replayed[0] = addDrowned(at[0], at[1], 9001, 400);
            });
            then(1, () -> {
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                aimAt(REPLAY_JUMP);
            });
            then(20, () -> aimAt(REPLAY_JUMP));
            then(2, () -> {
                zone.getCombat().seedSkillEffects(90);
                zone.getCombat().seedDamageRandom(90);
                pressKey(game, keyOf(GemType.LEAP_SLAM), true);
            });
            then(160, () -> pressKey(game, keyOf(GemType.LEAP_SLAM), false));
            then(1, () -> {
                PlayerCombat.Leap done = watched;
                if (done == null || !done.isFinished()) {
                    note("AC6 Leap Slam replay: no finished jump  <-- WRONG");
                } else {
                    PlayerCombat.LeapHit hit = done.getHits().isEmpty() ? null : done.getHits().get(0);
                    double damage = hit == null || hit.hit() == null ? 0 : hit.hit().total();
                    boolean equal = done.getHits().size() == BEFORE_HITS && Math.abs(damage - BEFORE_DAMAGE) < 0.00006
                            && hit.stunned() == BEFORE_STUNNED;
                    note(f("AC6 Leap Slam, leap_slam_effect's set-up replayed (level 10, a %.0f px jump, one Drowned "
                                    + "60 px aside of the landing point, life 400, seeds 90): %.2f px jumped (before %.2f); "
                                    + "monsters in the slam %d (before %d); the Drowned's damage %.4f (before %.4f), stunned "
                                    + "%b (before %b), knocked from (%.2f, %.2f) to (%.2f, %.2f); equal = %b", REPLAY_JUMP,
                            done.getDash().getTravelled(), BEFORE_JUMPED, done.getHits().size(), BEFORE_HITS, damage,
                            BEFORE_DAMAGE, hit != null && hit.stunned(), BEFORE_STUNNED, hit == null ? 0 : hit.fromX(),
                            hit == null ? 0 : hit.fromY(), hit == null ? 0 : hit.toX(), hit == null ? 0 : hit.toY(),
                            equal));
                }
                zone.getInstance().removeMonster(replayed[0]);
            });
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                double[][] layout = {{JUMP - 20, 75}, {JUMP + 25, -70}};
                for (int i = 0; i < 2; i++) {
                    double[] at = turned(layout[i], turn);
                    near[i] = addDrowned(at[0], at[1], 12411 + i, 400);
                }
                note(f("setup: the Marauder level %d, %s in the main hand, %s in a Plate Vest (skill slot %d, key %s), "
                                + "at (%.0f, %.0f) on open sand; the jump %.0f px at %.0f degrees; two standing Drowned (life "
                                + "400) %.0f and %.0f px from the landing point; attack rolls forced to hit; seeds 124",
                        player.getLevel(), club.getName(), gem(leapGem), slotOf(GemType.LEAP_SLAM),
                        player.getSkillBar().getKeyName(slotOf(GemType.LEAP_SLAM)), standX, standY, JUMP,
                        Math.toDegrees(turn), fromLanding(near[0]), fromLanding(near[1])));
                aimAt(JUMP);
            });
            then(20, () -> aimAt(JUMP));
            then(2, () -> {
                zone.getCombat().seedSkillEffects(124);
                zone.getCombat().seedDamageRandom(124);
                main = true;
                pressKey(game, keyOf(GemType.LEAP_SLAM), true);
            });
            then(GONE_UPDATES + 40, () -> pressKey(game, keyOf(GemType.LEAP_SLAM), false));
            then(1, this::report);
            then(5, () -> QaActors.writeCompare(SHOT, SHOT + "_b", box, Ref.LEAP_STILL,
                    "the video's ground, light and monsters differ (see AC7); sizes are compared in character heights"));
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        private double fromLanding(Monster monster) {
            double x = standX + Math.cos(turn) * JUMP;
            double y = standY + Math.sin(turn) * JUMP;
            return Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
        }

        private void aimAt(double length) {
            double x = player.getFeetX() + Math.cos(turn) * length;
            double y = player.getFeetY() + Math.sin(turn) * length;
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
        }

        // As leap_slam_effect: a spot of open sand where the jump, the Drowned and the knock back fit.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            for (double along = -40; along <= REPLAY_JUMP + 220; along += 30) {
                for (double side : new double[]{-200, -100, 0, 100, 200}) {
                    offsets.add(new double[]{along, side});
                }
            }
            double[][] starts = {{0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150}, {500, 300},
                    {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double[] turns = {0, Math.PI, Math.PI / 18, -Math.PI / 18, Math.PI - Math.PI / 18, Math.PI + Math.PI / 18,
                    Math.PI / 9, -Math.PI / 9};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            search:
            for (double[] start : starts) {
                if (!zone.isOpenGround(startX + start[0], startY + start[1])) {
                    continue;
                }
                player.respawn(startX + start[0], startY + start[1]);
                for (double candidate : turns) {
                    boolean open = true;
                    for (double[] offset : offsets) {
                        double[] at = turned(offset, candidate);
                        open &= zone.isOpenGround(at[0], at[1]);
                    }
                    if (open) {
                        turn = candidate;
                        break search;
                    }
                }
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void report() {
            Ref.noteFrames(SHOT, "Leap Slam", Ref.LEAP_VIDEO, Ref.LEAP_FRAMES);
            int height = QaActors.standingHeight(player);
            if (watched == null || !watched.isFinished()) {
                note("AC3 no finished jump  <-- WRONG");
                return;
            }
            double air = (landedAt - startedAt) * 1000 / 60.0;
            note(f("AC3 time in the air: %d updates = %.0f ms (MovementSkills.LEAP_UPDATES %d); video %.0f ms: %s",
                    landedAt - startedAt, air, MovementSkills.LEAP_UPDATES, Ref.LEAP_AIR_SECONDS * 1000,
                    Ref.against(air / 1000, Ref.LEAP_AIR_SECONDS, 0.25)));
            double arc = watched.getHighestLift() / height;
            note(f("AC3 arc peak: the feet lifted %.1f px at most (GemType.LEAP_ARC %.0f) / the character's %d px = %.2f "
                            + "character heights; video %.2f: %s", watched.getHighestLift(), GemType.LEAP_ARC, height, arc,
                    Ref.LEAP_ARC_HEIGHTS, Ref.against(arc, Ref.LEAP_ARC_HEIGHTS, 0.25)));
            note(f("AC3 distance jumped %.1f px = %.1f units (px / %.2f), log only (the cursor %.0f px away; "
                            + "leap_slam_effect's jump, before this spec: %.2f px for a %.0f px cursor)",
                    watched.getDash().getTravelled(), watched.getDash().getTravelled() / Player.PIXELS_PER_UNIT,
                    Player.PIXELS_PER_UNIT, JUMP, BEFORE_JUMPED, REPLAY_JUMP));
            double[] landing = Probe.life(zone.getEffects().getMovement().getLeapArt().getPhase(LeapSlamArt.LANDING), 0, 4242);
            note(f("AC3 landing effect (rig.ao alone, headless, seed 4242): widest lit width %.0f px at age %.0f updates "
                            + "= %.2f character heights; video %.2f: %s; lit for %.0f updates (%.0f ms)", landing[1],
                    landing[2], landing[1] / height, Ref.LEAP_LANDING_WIDTH_HEIGHTS,
                    Ref.against(landing[1] / height, Ref.LEAP_LANDING_WIDTH_HEIGHTS, 0.25), landing[5],
                    landing[5] * 1000 / 60));
            StringBuilder hits = new StringBuilder();
            for (PlayerCombat.LeapHit hit : watched.getHits()) {
                hits.append(f(" [%s Drowned %.1f px from the landing point: damage %s, stunned %b, knocked back %.1f px]",
                        hit.monster() == near[0] ? "first" : hit.monster() == near[1] ? "second" : "a",
                        hit.distance(), hit.hit() == null ? "missed" : f("%.4f", hit.hit().total()), hit.stunned(),
                        Math.hypot(hit.toX() - hit.fromX(), hit.toY() - hit.fromY())));
            }
            note("AC3 knock back (log only, unchanged): monsters in the slam " + watched.getHits().size() + ":" + hits
                    + "; video: " + Ref.LEAP_KNOCKBACK);
        }
    }

    // AC4, AC5, AC6: one Shield Crush aimed right at Drowned near, in the middle, far and in an overlap.
    static class QaSkillShieldCrush extends ShieldCrushScript {
        private static final String SHOT = "qa_skill_shield_crush";
        // shield_crush_effect's run 1 (spec 095), the base build's notes (scratch/before/crush/notes.txt, frame 1056):
        // {Drowned at 80 px, 140 px, 200 px} x {wave 1, 2, 3} damage (0 = not hit).
        private static final double[][] BEFORE = {{5.7784, 4.8441, 0}, {0, 5.1727, 5.3373}, {0, 0, 6.1309}};
        private static final double[][] REPLAY = {{80, 0}, {140, 0}, {200, 0}};
        // Near (wave 1 only), middle (wave 2 only), far (wave 3 only), and one where waves 2 and 3 overlap.
        private static final double[][] LAYOUT = {{40, 0}, {100, -45}, {185, 10}, {135, 50}};
        private static final String[] NAMES = {"near", "middle", "far", "overlap"};
        private double standX;
        private double standY;
        private final Monster[] drowned = new Monster[4];
        private int tick;
        private java.util.List<SkillEffects.Wave> seenWaves;
        private java.util.List<SkillEffects.Wave> watched;
        private boolean main;
        private int useTick = -1;
        private final int[] waveStart = {-1, -1, -1};
        private int[] box;

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (seenWaves == null) {
                return;
            }
            if (watched == null && zone.getCombat().getLog().getLastWaves() != seenWaves) {
                watched = zone.getCombat().getLog().getLastWaves();
                useTick = tick;
                placeMouse(MOUSE_AWAY);
                if (main) {
                    box = new int[]{Math.max(0, zone.getCamera().toScreenX(standX) - 200),
                            Math.max(0, zone.getCamera().toScreenY(standY) - 330), 760, 560};
                }
            }
            if (watched == null) {
                return;
            }
            int after = tick - useTick;
            for (int w = 0; w < watched.size(); w++) {
                if (waveStart[w] < 0 && watched.get(w).getPlay() != null) {
                    waveStart[w] = after;
                }
            }
            if (!main) {
                return;
            }
            for (int s = 0; s < SHOT_UPDATES.length; s++) {
                if (after == SHOT_UPDATES[s]) {
                    FrameCapture.request(SHOT + SHOT_SUFFIX[s]);
                    note(f("%s%s: +%.0f ms (%d updates) after the swipe started; waves out %d; Shield Crush plays %d, "
                                    + "live particles %d", SHOT, SHOT_SUFFIX[s], after * 1000 / 60.0, after, countOut(),
                            zone.getEffects().getCrush().countCrushPlays(),
                            zone.getEffects().getCrush().countCrushParticles()));
                }
            }
            if (after == GONE_UPDATES) {
                // What is drawn: the plays drawn alone around the player (the ground band's particles live on, at
                // alpha 0, for the file's 3.0 s).
                int[] lit = Probe.extent(zone.getEffects().getCrush().getCrushPlays(), standX, standY);
                note(f("AC5 Shield Crush effect playing at +2000 ms = %b (lit pixels of its plays drawn alone %d; plays "
                                + "still counted %d with %d live particles: grd_fwdline.pet #0's 3.0 s lifetime, drawn at "
                                + "alpha 0 by then)", lit[0] > 0, lit[0], zone.getEffects().getCrush().countCrushPlays(),
                        zone.getEffects().getCrush().countCrushParticles()));
            }
        }

        private int countOut() {
            int out = 0;
            for (SkillEffects.Wave wave : watched) {
                out += wave.getPlay() != null ? 1 : 0;
            }
            return out;
        }

        @Override
        protected void script() {
            // AC6 first: shield_crush_effect's run 1 replayed in its own set-up (the same steps and seeds).
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                wearShield(true);
                socketCrush(null);
                placeForTheUse();
                for (int i = 0; i < 3; i++) {
                    drowned[i] = addDrowned(standX + REPLAY[i][0], standY + REPLAY[i][1], 9501 + i, 400);
                }
            });
            then(1, () -> {
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                aimRight();
            });
            then(20, this::aimRight);
            then(2, () -> {
                zone.getCombat().seedSkillEffects(95);
                zone.getCombat().seedDamageRandom(95);
                seenWaves = zone.getCombat().getLog().getLastWaves();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.SHIELD_CRUSH), false));
            then(120, () -> {
            });
            then(1, () -> {
                replayReport();
                for (int i = 0; i < 3; i++) {
                    zone.getInstance().removeMonster(drowned[i]);
                }
                watched = null;
                seenWaves = null;
                java.util.Arrays.fill(waveStart, -1);
            });
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                for (int i = 0; i < 4; i++) {
                    drowned[i] = addDrowned(standX + LAYOUT[i][0], standY + LAYOUT[i][1], 12421 + i, 400);
                }
                note(f("setup: the Marauder, %s in the off hand, Shield Crush in skill slot %d (key %s), at (%.0f, %.0f) "
                                + "on open sand, aimed right; standing Drowned (life 400): near %.0f px, middle %.0f px, far "
                                + "%.0f px and one in the overlap of waves 2 and 3 at %.0f px; bands %s-%s px; attack rolls "
                                + "forced to hit; seeds 124", shield.getName(), slotOf(GemType.SHIELD_CRUSH),
                        player.getSkillBar().getKeyName(slotOf(GemType.SHIELD_CRUSH)), standX, standY, from(0), from(1),
                        from(2), from(3), java.util.Arrays.toString(CrushEffects.WAVE_INNER),
                        java.util.Arrays.toString(CrushEffects.WAVE_REACH)));
                aimRight();
            });
            then(20, this::aimRight);
            then(2, () -> {
                zone.getCombat().seedSkillEffects(124);
                zone.getCombat().seedDamageRandom(124);
                main = true;
                seenWaves = zone.getCombat().getLog().getLastWaves();
                pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.SHIELD_CRUSH), false));
            then(GONE_UPDATES + 20, () -> {
            });
            then(1, this::report);
            then(5, () -> QaActors.writeCompare(SHOT, SHOT + "_b", box, Ref.CRUSH_STILL,
                    "the video's ground, light and monsters differ (see AC7); sizes are compared in character heights"));
            then(1, () -> Ref.noteDifferences(SHOT));
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        private double from(int i) {
            return Math.hypot(drowned[i].getFeetX() - standX, drowned[i].getFeetY() - standY);
        }

        // As shield_crush_effect: open sand for the player, the Drowned and the waves' reach.
        private void placeForTheUse() {
            double[][] starts = {{250, 250}, {0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150},
                    {500, 300}, {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                boolean open = true;
                for (double along = -60; along <= 320 && open; along += 20) {
                    for (double side = -160; side <= 160 && open; side += 40) {
                        open = zone.isOpenGround(x + along, y + side);
                    }
                }
                if (open) {
                    player.respawn(x, y);
                    break;
                }
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void aimRight() {
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(standX + 140), zone.getCamera().toScreenY(standY)));
        }

        // The damage each wave dealt to each Drowned (0 = not hit), in wave order.
        private double[][] damageTable(int monsters) {
            double[][] table = new double[monsters][3];
            for (int w = 0; w < watched.size(); w++) {
                SkillEffects.Wave wave = watched.get(w);
                for (int k = 0; k < wave.getHurt().size(); k++) {
                    int which = java.util.Arrays.asList(drowned).indexOf(wave.getHurt().get(k));
                    if (which >= 0 && which < monsters) {
                        table[which][w] = wave.getHits().get(k).total();
                    }
                }
            }
            return table;
        }

        private void replayReport() {
            if (watched == null) {
                note("AC6 Shield Crush replay: no use  <-- WRONG");
                return;
            }
            double[][] table = damageTable(3);
            boolean equal = true;
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < 3; i++) {
                int hits = 0;
                for (int w = 0; w < 3; w++) {
                    hits += table[i][w] > 0 ? 1 : 0;
                    equal &= Math.abs(table[i][w] - BEFORE[i][w]) < 0.00006;
                }
                text.append(f(" [the Drowned at %.0f px: damage by wave %.4f / %.4f / %.4f (before %.4f / %.4f / %.4f), "
                                + "hits %d, stunned %b]", REPLAY[i][0], table[i][0], table[i][1], table[i][2], BEFORE[i][0],
                        BEFORE[i][1], BEFORE[i][2], hits, drowned[i].getState() == Creature.State.FLINCH));
            }
            note("AC6 Shield Crush, shield_crush_effect's set-up replayed (Drowned at 80, 140, 200 px, life 400, seeds "
                    + "95; spec 095 logs no stun):" + text + "; wave hit updates " + java.util.Arrays.toString(waveStart)
                    + " (before [0, 9, 18]); equal = " + (equal && waveStart[0] == 0 && waveStart[1] == 9
                    && waveStart[2] == 18));
        }

        private void report() {
            Ref.noteFrames(SHOT, "Shield Crush", Ref.CRUSH_VIDEO, Ref.CRUSH_FRAMES);
            if (watched == null) {
                note("AC4 no use  <-- WRONG");
                return;
            }
            int height = QaActors.standingHeight(player);
            ShieldCrushArt art = zone.getEffects().getCrush().getCrushArt();
            double[] swipe = Probe.life(art.getPhase(ShieldCrushArt.SWIPE), 0, 4242);
            note(f("AC4 swipe (shield_swipe.ao alone, headless): starts on the use's update (+0), lit for %.0f updates "
                            + "(%.0f ms), widest %.0f px (%.2f character heights); video: %s", swipe[5], swipe[5] * 1000 / 60,
                    swipe[1], swipe[1] / height, Ref.CRUSH_SWIPE));
            int biggest = 0;
            double[][] sizes = new double[3][];
            for (int w = 0; w < 3; w++) {
                SkillEffects.Wave wave = watched.get(w);
                sizes[w] = Probe.life(art.getPhase(ShieldCrushArt.WAVE), art.pathScale(wave.getReach()), 4242 + w);
                double length = sizes[w][3] / height;
                double width = sizes[w][4] / height;
                note(f("AC4 wave %d: starts %d updates (%.0f ms) after the swipe; band %.0f-%.0f px; its effect alone "
                                + "(headless): reaches %.0f px ahead of the feet = %.2f character heights, %.0f px across = "
                                + "%.2f character heights, lit for %.0f updates (%.0f ms); video: the crescents follow one "
                                + "another about 100 ms apart, length and width UNVERIFIED (the player is hidden)", w + 1,
                        waveStart[w], waveStart[w] * 1000 / 60.0, wave.getInner(), wave.getReach(), sizes[w][3], length,
                        sizes[w][4], width, sizes[w][5], sizes[w][5] * 1000 / 60));
                if (sizes[w][3] > sizes[biggest][3]) {
                    biggest = w;
                }
            }
            boolean ordered = waveStart[0] < waveStart[1] && waveStart[1] < waveStart[2];
            note(f("AC4 wave count %d (3 = %b); order nearest first, out one after the other = %b (video: the same)",
                    watched.size(), watched.size() == 3, ordered));
            int b = biggest;
            note(f("AC4 the biggest wave (wave %d): length %.2f, width %.2f character heights; video UNVERIFIED (no use "
                            + "with the player visible was found: judged by the game files, the sizes the file's rig "
                            + "and emitters give, unchanged)", b + 1, sizes[b][3] / height, sizes[b][4] / height));
            double last = waveStart[2] + sizes[2][5];
            note(f("AC4 the use's effect lit until %.0f updates (%.0f ms) after the swipe; video: UNVERIFIED (the next "
                    + "use starts before this one ends)", last, last * 1000 / 60));
            double[][] table = damageTable(4);
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < 4; i++) {
                int hits = 0;
                for (int w = 0; w < 3; w++) {
                    hits += table[i][w] > 0 ? 1 : 0;
                }
                text.append(f(" [%s Drowned %.0f px: damage by wave %.4f / %.4f / %.4f, hits %d%s]", NAMES[i], from(i),
                        table[i][0], table[i][1], table[i][2], hits, i == 3 ? " (2 expected = " + (hits == 2) + ")"
                                : ""));
            }
            note("AC4 / AC6 this set-up:" + text);
        }
    }

    // AC8: Molten Strike, Leap Slam and Shield Crush in turn every 40 updates at ten Drowned for 300 updates.
    static class QaSkillMeleeFrameTime extends ShieldCrushScript {
        private static final String SHOT = "qa_skill_melee_frame_time";
        private static final int EVERY = 40;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int peak;
        private int peakMolten;
        private int peakLeap;
        private int peakCrush;
        private int uses;
        private boolean wasBusy;

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting || counted >= SAMPLE) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            SkillEffects effects = zone.getEffects();
            int molten = effects.getMolten().countMoltenParticles();
            int leap = effects.getMovement().countLeapParticles();
            int crush = effects.getCrush().countCrushParticles();
            peak = Math.max(peak, molten + leap + crush);
            peakMolten = Math.max(peakMolten, molten);
            peakLeap = Math.max(peakLeap, leap);
            peakCrush = Math.max(peakCrush, crush);
            boolean busy = player.getState() == Creature.State.ATTACK || zone.getCombat().getMovement().getLeap() != null
                    && !zone.getCombat().getMovement().getLeap().isFinished();
            if (busy && !wasBusy) {
                uses++;
            }
            wasBusy = busy;
            counted++;
            if (counted == 18) {
                FrameCapture.request(SHOT);
                note(f("AC8 shot %s at +300 ms after the first use: live particles Molten Strike %d, Leap Slam %d, Shield "
                        + "Crush %d", SHOT, molten, leap, crush));
            }
        }

        @Override
        protected void script() {
            GemType[] turns = {GemType.MOLTEN_STRIKE, GemType.LEAP_SLAM, GemType.SHIELD_CRUSH};
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                // Level 10: the Leap Slam gem's level 1 needs it (as leap_slam_effect).
                player.setLevel(10);
                hitsAndMana();
                wearShield(true);
                club.getSockets().get(0).setGem(molten);
                club.getSockets().get(1).setGem(crush);
                wearVigilantLeap();
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{70 + (i / 5) * 70, (i % 5 - 2) * 40};
                }
                double turn = openTurn(layout);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    pack.add(addDrowned(at[0], at[1], 12430 + i, 100000));
                }
                pointAtMonster(pack.get(2));
                note(f("setup: ten standing Drowned (life 100 000) in two rows of five, 70 and 140 px in front; Molten "
                                + "Strike (key %s), Leap Slam (key %s) and Shield Crush (key %s) pressed in turn, one every %d "
                                + "updates (held 20), the mouse on the middle Drowned of the first row",
                        player.getSkillBar().getKeyName(slotOf(GemType.MOLTEN_STRIKE)),
                        player.getSkillBar().getKeyName(slotOf(GemType.LEAP_SLAM)),
                        player.getSkillBar().getKeyName(slotOf(GemType.SHIELD_CRUSH)), EVERY));
            });
            then(5, () -> counting = true);
            for (int i = 0; i < SAMPLE / EVERY + 1; i++) {
                GemType type = turns[i % 3];
                then(i == 0 ? 1 : 20, () -> {
                    pointAtMonster(pack.get(2));
                    pressKey(game, keyOf(type), true);
                });
                then(20, () -> pressKey(game, keyOf(type), false));
            }
            then(1, () -> {
                counting = false;
                java.util.List<Double> measured = frames.subList(1, Math.min(frames.size(), SAMPLE + 1));
                double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(frameTimeSummary("AC8 the three skills in turn at ten Drowned", measured));
                note(frameLimits("AC8 the three skills in turn at ten Drowned", measured));
                note(f("AC8 %d updates measured, uses started %d; average %.2f ms (under 16.7 = %b), slowest %.2f ms (under "
                                + "50 = %b); peak live particles of the three together %d (under 600 = %b); each alone: "
                                + "Molten Strike %d, Leap Slam %d, Shield Crush %d", measured.size(), uses, average,
                        average < 16.7, worst, worst < 50, peak, peak < 600, peakMolten, peakLeap, peakCrush));
            });
        }

        // Leap Slam in a Plate Vest (as leap_slam_effect), beside the club's two gems.
        private void wearVigilantLeap() {
            VigilantScript.wearVigilant(player, Exile.items.ItemGenerator.gem(GemType.LEAP_SLAM), null, null);
        }
    }
}
