package scenarios;

import Exile.actors.Monster;
import Exile.combat.GemType;
import Exile.combat.MovementSkills;
import Exile.effects.EffectRig;
import Exile.effects.MovementEffects;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.effects.ShieldChargeArt;
import Exile.effects.SkillEffects;
import Engine.FrameCapture;
import java.awt.image.BufferedImage;
import java.util.function.Predicate;
import scenarios.Spec056ShieldCharge.ChargeScript;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 127-shield-charge-effect-vs-real-game:
// Match Shield Charge's effect to the real game: the shield dome during the dash and the end burst.
public final class Spec127ShieldChargeEffectVsRealGame {
    private Spec127ShieldChargeEffectVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_skill_shield_charge", QaSkillShieldCharge::new);
        registry.register("qa_skill_charge_frame_time", QaSkillChargeFrameTime::new);
    }

    private static String f(String format, Object... values) {
        return String.format(java.util.Locale.ROOT, format, values);
    }

    // The reference: "Easiest league starter ever? - Tanky Shield Charge Build Act 1-5" (PoE 1, 1080p, frames saved
    // 1568 px wide), the Lower Prison; frame fNNN of 1222-1224-0.1 at 1222.0 + (NNN - 1) x 0.1 s. Read by eye on the
    // 1568 px frame, every size in the video character's own heights H.
    static final class Ref {
        private Ref() {
        }

        static final String VIDEO = "cmK_dLvMswc";
        static final String FOLDER = "1222-1224-0.1/";
        // f010 (1222.9 s), standing: the head's top at y 288, the feet at y 395.
        static final double H = 395 - 288;
        // The dome across the charge (f012, f014, f016), the streaks behind it (f012, f014), the end burst (f018).
        static final double[] DOME_ACROSS = {170, 210, 190};
        static final double[] STREAKS = {200, 265};
        static final double END_BURST = 180;
        // From the impact frame f018 to the first frame with nothing left but the ghost shield (f020).
        static final double GONE_SECONDS = 0.2;
        // The planner's reading (reference F7): dome 1.7 H, streaks 2.3 H, end burst 1.6 H.
        static final double[] PLANNER = {1.7, 2.3, 1.6};

        // {frame, what it shows}
        static final String[][] FRAMES = {
                {"f010", "walking, no effect; H read here: head top y 288, feet y 395 = 107 px"},
                {"f012", "the dash: a translucent orange-red shell round the upper body, brightest at its front rim; "
                        + "dome across the charge 170 px, red streaks behind it 200 px"},
                {"f014", "the dash: dome across 210 px, streaks behind 265 px (the faint ends reach farther)"},
                {"f016", "the dash: dome across 190 px, streaks fading behind"},
                {"f018", "the impact: no dome left; a bright yellow-white flash ahead with red wisps, 180 px wide"},
                {"f019", "the wisps larger and dimmer, spreading forward"},
                {"f020", "nothing of the effect left but the red ghost shield disc where the charge ended: +0.2 s "
                        + "after the impact"},
                {"f023", "nothing left (the ghost shield gone too)"},
        };

        static double seconds(String frame) {
            return 1222.0 + (Integer.parseInt(frame.substring(1)) - 1) * 0.1;
        }

        static double mean(double[] values) {
            double sum = 0;
            for (double value : values) {
                sum += value;
            }
            return sum / values.length;
        }

        // The compare image's rows: our shot, the real frame, the frame's centre of the crop (px on the 1568 px
        // frame: the character and the effect), what it shows.
        static final String[][] COMPARE = {
                {"_b", "f014", "780", "330", "half way through the dash"},
                {"_c", "f018", "830", "320", "the dash's end (the impact)"},
                {"_e", "f023", "800", "330", "+0.6 s (ours) / +0.5 s (video): gone"},
        };

        // AC7: what differs from the video, and what was done about it.
        static final String[][] DIFFERENCES = {
                {"the dome during the dash: the video's character runs inside a glowing orange-red shell; ours showed "
                        + "only brown dust (spec 091: the five shockwave.mat mesh emitters not drawn)",
                        "fixed: ShieldChargeArt draws them (shockwave(), addDome(); AC2 drawn-mesh line, "
                                + "qa_skill_shield_charge_b.png)"},
                {"the dome's place and shape: the video's is a half-shell round the upper body, open behind; ours, "
                        + "painted as the cap seen from above, was a flat ellipse of rings centred ahead of the body "
                        + "(attempt 1: 0.61 H from the H / 2 point)", "fixed: the cap painted from its side, its top "
                        + "forward on the bone aux_midcircle and its depth stretched back round the body "
                        + "(MeshPicture.paintSide, shockwave(); AC3 centre line, qa_skill_shield_charge_b.png)"},
                {"the red streaks behind the dome: video 2.17 H; ours at the file's size 0.13 H (shield_charge_start"
                        + ".pet #1, a narrow shell stretched up to 19.13 times, seen from its side)", "fixed: "
                        + "ShieldChargeArt.START_STREAK_SCALE 1 -> 3 (AC3 streaks line, qa_skill_shield_charge_b.png)"},
                {"the dome's life: the video's still shows on f016 and is gone on the impact frame f018; the file's "
                        + "lifetimes (up to 1 s) would keep it after the dash", "fixed: ShieldChargeArt"
                        + ".DASH_MESH_FADE_SECONDS none -> 0 s, cut when the dash ends (AC4 mesh line, "
                        + "qa_skill_shield_charge_c.png: no dome at the impact)"},
                {"the end burst's life: the video's is gone by +0.5 s; spec 091's still lit 25 % there",
                        "fixed: ShieldChargeArt.END_LIFE_SCALE 1 -> 0.6 (AC4 +500 ms line, "
                                + "qa_skill_shield_charge_e.png)"},
                {"the end burst's width: spec 091's 304 px = 2.47 H in its first 200 ms, the video's 1.68 H",
                        "fixed: ShieldChargeArt.END_SCREEN_SCALE 1 -> 0.8 (AC4 widest-width line, "
                                + "qa_skill_shield_charge_c.png)"},
                {"the dome's light: the video's is a lit 3D shell, brightest at the front rim, under the scene's "
                        + "tone mapping; ours a flat picture of the mesh, solid where the eye grazes the shell and "
                        + "see-through where it faces the eye (shockwave()), its colour clipped by Java2D",
                        "not fixable: Java2D has no 3D shell, additive HDR or tone mapping (allowed differences)"},
                {"the red ghost shield left about 0.2 s where the charge ended (f020)", "left out: it comes from "
                        + "ghost_shield.epk / shield_fade.epk, which spec 091 did not export (out of scope)"},
                {"distortions: the bend of the picture round the dome (shield_charge.pet #1, shimmer.mat) and at the "
                        + "impact (shockwave_base_distortion, fat_shimmer)", "left out: Java2D draws no bend of the "
                        + "picture (out of scope)"},
                {"the two shockwave.trl trails of the impact", "left out: they run through the bones of a rig "
                        + "animation that is not exported (out of scope; ShieldChargeArt.trailReason)"},
                {"the ground: the video's dark prison floor, ours the Strand's sand; the dust shows larger and browner",
                        "not fixable: another zone and light (allowed difference)"},
        };
    }

    // Draws a play alone around (x, y) on a picture of one colour, only the sources `only` accepts; headless.
    static BufferedImage drawn(ParticlePlayer.Play play, Predicate<ParticlePlayer.Source> only, double x, double y,
                               int side, int background) {
        BufferedImage probe = new BufferedImage(side, side, BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = probe.createGraphics();
        g.setColor(new java.awt.Color(background));
        g.fillRect(0, 0, side, side);
        g.translate(side / 2.0 - x, side / 2.0 - y);
        Engine.Canvas canvas = new Engine.Canvas(g, probe);
        play.draw(canvas, true, only);
        play.draw(canvas, false, only);
        g.dispose();
        return probe;
    }

    // A pixel lit: a channel moved more than 25 of 255 from the background (as spec 091 counts them).
    static boolean lit(int rgb, int background) {
        int change = 0;
        for (int c = 0; c < 3; c++) {
            change = Math.max(change, Math.abs(((rgb >> (8 * c)) & 255) - ((background >> (8 * c)) & 255)));
        }
        return change > 25;
    }

    static final int GREY = 0x808080;
    static final int BLACK = 0;

    // The lit pixels drawn on mid-grey: {count, x min, x max, y min, y max} from the centre.
    static int[] litBox(BufferedImage probe) {
        int side = probe.getWidth();
        int[] box = {0, side, -side, side, -side};
        for (int py = 0; py < side; py++) {
            for (int px = 0; px < side; px++) {
                if (lit(probe.getRGB(px, py), GREY)) {
                    box[0]++;
                    box[1] = Math.min(box[1], px - side / 2);
                    box[2] = Math.max(box[2], px - side / 2);
                    box[3] = Math.min(box[3], py - side / 2);
                    box[4] = Math.max(box[4], py - side / 2);
                }
            }
        }
        return box;
    }

    // What is lit on black around the feet, along the charge (screen angle `angle`): {lit count, front, back (px
    // along the charge from the feet), left, right (px across), the lit box's centre x and y from the feet, mean
    // red, green, blue}.
    static double[] litAlong(BufferedImage probe, double angle) {
        int side = probe.getWidth();
        double cos = Math.cos(angle);
        double sin = Math.sin(angle);
        double front = -1e9;
        double back = 1e9;
        double left = 1e9;
        double right = -1e9;
        int count = 0;
        double[] sum = new double[3];
        for (int py = 0; py < side; py++) {
            for (int px = 0; px < side; px++) {
                int rgb = probe.getRGB(px, py);
                if (!lit(rgb, BLACK)) {
                    continue;
                }
                count++;
                sum[0] += (rgb >> 16) & 255;
                sum[1] += (rgb >> 8) & 255;
                sum[2] += rgb & 255;
                double dx = px - side / 2.0;
                double dy = py - side / 2.0;
                double along = dx * cos + dy * sin;
                double across = -dx * sin + dy * cos;
                front = Math.max(front, along);
                back = Math.min(back, along);
                left = Math.min(left, across);
                right = Math.max(right, across);
            }
        }
        if (count == 0) {
            return new double[10];
        }
        double[] box = {1e9, -1e9, 1e9, -1e9};
        for (int py = 0; py < side; py++) {
            for (int px = 0; px < side; px++) {
                if (lit(probe.getRGB(px, py), BLACK)) {
                    box[0] = Math.min(box[0], px - side / 2.0);
                    box[1] = Math.max(box[1], px - side / 2.0);
                    box[2] = Math.min(box[2], py - side / 2.0);
                    box[3] = Math.max(box[3], py - side / 2.0);
                }
            }
        }
        return new double[]{count, front, back, left, right, (box[0] + box[1]) / 2, (box[2] + box[3]) / 2,
                sum[0] / count, sum[1] / count, sum[2] / count};
    }

    // Spec 127: Shield Charge's effect against the video, set up as spec 091's shield_charge_effect (the same
    // Marauder, shield, Drowned, spot, seeds and steps, so its first run's gameplay is repeated): one charge of
    // CHARGE px through a standing Drowned; shots _a to _e; the dash's meshes and the end part drawn alone for the
    // counts; the compare image.
    static class QaSkillShieldCharge extends ChargeScript {
        private static final String SHOT = "qa_skill_shield_charge";
        private static final long SEED = 91;
        private static final double CHARGE = 300;
        private static final double[] IN_PATH = {150, 6};
        private static final double LIFE = 400;
        private static final int RUN_UPDATES = 240;
        // Spec 091's shield_charge_effect, run 1 (attempt 2 notes.txt): what the same set-up gave.
        private static final String SPEC091 = "end (1952, 8456), 300 px in 23 updates, damage 15.5231, life 384.4769 "
                + "of 400, pushed to (1802, 8522)";
        private static final int PROBE = 1300;
        private static final String STREAK_EMITTER = "shield_charge_start.pet #1";
        private double turn;
        private double standX;
        private double standY;
        private double pathX;
        private double pathY;
        private Monster drowned;
        private int key;
        private int tick;
        private int startedAt = -1;
        private int endedAt = -1;
        private boolean midDone;
        private MovementSkills.Charge seen;
        private MovementSkills.Charge watched;
        private ParticlePlayer.Play dashBefore;
        private ParticlePlayer.Play dash;
        private ParticlePlayer.Play endBefore;
        private ParticlePlayer.Play end;
        private int madeAtStart = -1;
        private double ourHeight;
        private int meshAt100 = -1;
        private int meshMid = -1;
        private int meshLast = -1;
        private int meshAfter200 = -1;
        private double endWidest;
        private int endHighest;
        private int endAt500 = -1;
        // Each shot's player's feet on the screen.
        private final java.util.Map<String, double[]> onScreen = new java.util.HashMap<>();
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(4);
                zone.getCombat().forceAttackRolls(true);
                wearVigilant(player, charge, null, null);
                wearShield(true);
                key = keyOf(GemType.SHIELD_CHARGE);
                double found = placeForCharge(CHARGE);
                if (Double.isNaN(found)) {
                    note("setup: no open spot found for the whole set-up  <-- WRONG");
                } else {
                    turn = found;
                }
                standX = player.getFeetX();
                standY = player.getFeetY();
                paintGroundAround(zone, player);
                double[] at = turned(IN_PATH, turn);
                pathX = at[0];
                pathY = at[1];
                drowned = addDrowned(pathX, pathY, 9101, LIFE);
                ourHeight = QaActors.standingHeight(player);
                note(f("setup (as shield_charge_effect): the Strand, Marauder level %d, %s in the off hand, %s in a "
                                + "Plate Vest; the player at (%.0f, %.0f), the charge %.0f px at %.0f degrees; one standing "
                                + "Drowned (life %.0f) %.0f px along the path; attack rolls forced to hit; skill effects and "
                                + "damage seeded with %d", player.getLevel(), shield.getName(), gem(charge), standX, standY,
                        CHARGE, Math.toDegrees(turn), LIFE, IN_PATH[0], SEED));
                reference();
                artLines(zone.getEffects().getMovement().getChargeArt());
            });
            // The area's name banner is gone before the charge (no text over the shots).
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                player.respawn(standX, standY);
                paintGroundAround(zone, player);
                drowned.placeAt(pathX, pathY);
                drowned.refillLife();
                aimAt();
            });
            then(20, this::aimAt);
            then(2, () -> {
                zone.getCombat().seedSkillEffects(SEED);
                zone.getCombat().seedDamageRandom(SEED);
                dashBefore = zone.getEffects().getMovement().getLastChargeDash();
                endBefore = zone.getEffects().getMovement().getLastChargeEnd();
                pressKey(game, key, true);
            });
            then(RUN_UPDATES, () -> pressKey(game, key, false));
            then(1, this::report);
            then(5, this::writeCompare);
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        private void aimAt() {
            double x = player.getFeetX() + Math.cos(turn) * CHARGE;
            double y = player.getFeetY() + Math.sin(turn) * CHARGE;
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
        }

        // AC1: the frames read and the values, in the video character's heights, beside the planner's reading.
        private void reference() {
            for (String[] frame : Ref.FRAMES) {
                note(f("AC1 reference frame: YouTube %s at %.1f s, runs/.web-cache/video/%s/%s%s.jpg - %s", Ref.VIDEO,
                        Ref.seconds(frame[0]), Ref.VIDEO, Ref.FOLDER, frame[0], frame[1]));
            }
            double[] mine = {Ref.mean(Ref.DOME_ACROSS) / Ref.H, Ref.mean(Ref.STREAKS) / Ref.H, Ref.END_BURST / Ref.H};
            String[] what = {"dome across the charge (f012, f014, f016: mean of " + java.util.Arrays.toString(
                    Ref.DOME_ACROSS) + " px)", "red streaks behind the dome (f012, f014: mean of "
                    + java.util.Arrays.toString(Ref.STREAKS) + " px)", "end burst's width (f018: " + Ref.END_BURST
                    + " px)"};
            note(f("AC1 H (the video character's height, f010) = %.0f px on the 1568 px frame", Ref.H));
            for (int i = 0; i < 3; i++) {
                note(f("AC1 %s = %.2f H; the planner's reading %.1f H: %s, within 20 %% = %b", what[i], mine[i],
                        Ref.PLANNER[i], QaActors.pct(mine[i], Ref.PLANNER[i]),
                        Math.abs(mine[i] - Ref.PLANNER[i]) <= 0.2 * Ref.PLANNER[i]));
            }
            note(f("AC1 from the impact frame f018 (%.1f s) to the first frame with no Shield Charge effect but the "
                    + "ghost shield, f020 (%.1f s): +%.1f s (expected +0.2 s)", Ref.seconds("f018"), Ref.seconds("f020"),
                    Ref.GONE_SECONDS));
        }

        // AC2 / AC4: what the art read for the dome, its constants, and where it sits.
        private void artLines(ShieldChargeArt art) {
            ParticlePlayer.Phase phase = art.getPhase(ShieldChargeArt.DASH);
            StringBuilder names = new StringBuilder();
            int meshes = 0;
            for (ParticlePlayer.Source source : phase.getSources()) {
                if (source.isMesh()) {
                    meshes++;
                    double[] drawn = source.getMeshDrawnSize();
                    names.append(names.length() == 0 ? "" : ", ").append(source.getBlock().label());
                    note(f("AC2 drawn mesh emitter %s: %s; picture %.0f x %.0f px at %.3f px per mesh unit; display "
                                    + "scale %.2f; stretched from its front %b; fades %.2f s after the dash; follows the "
                                    + "feet %b; standing %b; placed on %s, path %s", source.getBlock().label(),
                            source.describe(), drawn[0], drawn[1], source.getMeshPxPerUnit(), source.getMeshScale(),
                            source.isMeshStretch(), source.getFadeOnStop(), source.isFollowing(), source.isStanding(),
                            source.getShapeName(), source.getPathName()));
                }
            }
            note(f("AC2 the dash part's drawn mesh emitters: %s (%d; the five of scope 2: 5 = %b)", names, meshes,
                    meshes == 5));
            for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                note("AC2 dash part not drawn: " + left.getKey().label() + ": " + left.getValue());
            }
            for (String line : art.getMeshLog()) {
                note("AC2 dome mesh read: " + line);
            }
            EffectRig rig = art.getDomeRig();
            for (String line : rig.getLog()) {
                note("AC2 dome rig: " + line);
            }
            if (rig.isLoaded() && rig.has("aux_midcircle")) {
                StringBuilder path = new StringBuilder();
                for (double t = 0; t <= 0.5001; t += 0.1) {
                    double[] at = rig.point("aux_midcircle", t);
                    path.append(f("%s%.1f s (%.1f, %.1f, %.1f)", path.length() == 0 ? "" : ", ", t, at[0], at[1],
                            at[2]));
                }
                note("AC3 the dome's bone aux_midcircle on shield_charge.ao's rig (x side, y forward -, z up -; world "
                        + "units): " + path);
            }
            note(f("AC4 constants (spec 127 scope 4; old -> new): START_DOME_SCALE none (1) -> %.2f, "
                            + "START_STREAK_SCALE none (1) -> %.2f, DOME_SCALE none (1) -> %.2f, WIDE_DOME_SCALE none (1) "
                            + "-> %.2f, FAST_DOME_SCALE none (1) -> %.2f, DASH_MESH_FADE_SECONDS none (the file's lifetimes) "
                            + "-> %.2f s, END_LIFE_SCALE none (1) -> %.2f, END_SCREEN_SCALE none (1) -> %.2f (the end "
                            + "part's display scale, all its emitters); DOME_UP_WITHOUT_RIG = %.0f units (hand-set, used "
                            + "only when the rig cannot be read: used now = %b)", ShieldChargeArt.START_DOME_SCALE,
                    ShieldChargeArt.START_STREAK_SCALE, ShieldChargeArt.DOME_SCALE, ShieldChargeArt.WIDE_DOME_SCALE,
                    ShieldChargeArt.FAST_DOME_SCALE, ShieldChargeArt.DASH_MESH_FADE_SECONDS,
                    ShieldChargeArt.END_LIFE_SCALE, ShieldChargeArt.END_SCREEN_SCALE, ShieldChargeArt.DOME_UP_WITHOUT_RIG,
                    !rig.isLoaded() || !rig.has("aux_midcircle")));
            StringBuilder lives = new StringBuilder();
            for (ParticlePlayer.Source source : art.getPhase(ShieldChargeArt.END).getSources()) {
                lives.append(lives.length() == 0 ? "" : ", ").append(f("%s %.3f s (file %.3f)",
                        source.getBlock().label(), source.getLifetime(), source.getBlock().number("lifetime", 1)));
            }
            note("AC4 end part lifetimes now (x END_LIFE_SCALE): " + lives);
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            MovementSkills.Charge now = zone.getCombat().getMovement().getCharge();
            if (now != null && now != seen) {
                seen = now;
                watched = now;
                startedAt = tick;
                madeAtStart = ParticlePlayer.getImagesMade();
                placeMouse(MOUSE_AWAY);
            }
            if (watched == null || startedAt < 0) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (dash == null && effects.getMovement().getLastChargeDash() != dashBefore) {
                dash = effects.getMovement().getLastChargeDash();
            }
            if (watched.isFinished() && endedAt < 0) {
                endedAt = tick;
                if (effects.getMovement().getLastChargeEnd() != endBefore) {
                    end = effects.getMovement().getLastChargeEnd();
                }
            }
            if (endedAt < 0) {
                duringDash();
            } else {
                afterDash(tick - endedAt);
            }
        }

        private int meshLit() {
            if (dash == null) {
                return 0;
            }
            return litBox(drawn(dash, ParticlePlayer.Source::isMesh, player.getFeetX(), player.getFeetY(), PROBE,
                    GREY))[0];
        }

        private void duringDash() {
            int lit = meshLit();
            // The value on the dash's last update is the one before the update that ends it.
            meshLast = lit;
            if (tick == startedAt + 6) {
                meshAt100 = lit;
                shot("_a", "+100 ms into the dash (6 updates)");
            }
            if (!midDone && watched.getDash().getTravelled() >= watched.getDash().getLength() / 2) {
                midDone = true;
                meshMid = lit;
                shot("_b", f("half way (%.1f of %.1f px run)", watched.getDash().getTravelled(),
                        watched.getDash().getLength()));
                halfWay();
            }
        }

        // AC2 and AC3 at half way: the dash's play drawn alone with and without its meshes, the meshes' colour and
        // shape.
        private void halfWay() {
            double x = player.getFeetX();
            double y = player.getFeetY();
            int all = litBox(drawn(dash, null, x, y, PROBE, GREY))[0];
            int without = litBox(drawn(dash, s -> !s.isMesh(), x, y, PROBE, GREY))[0];
            note(f("AC2 half way: the dash's play drawn alone on mid-grey (lit: a channel moved over 25 of 255, as "
                            + "shield_charge_effect counts): with its mesh emitters %d lit pixels, without them %d, the "
                            + "meshes alone %d", all, without, meshMid));
            // The charge's way on the screen (the ground squashed by FLAT), along which the dome is stretched.
            double way = Math.atan2(Math.sin(turn) * ParticlePlayer.FLAT, Math.cos(turn));
            double[] meshes = litAlong(drawn(dash, ParticlePlayer.Source::isMesh, x, y, PROBE, BLACK), way);
            note(f("AC2 the mesh emitters' lit pixels drawn alone on black: %.0f, mean colour %.0f %.0f %.0f; red at "
                            + "least 1.5 x green = %b, green at least blue = %b", meshes[0], meshes[7], meshes[8],
                    meshes[9], meshes[7] >= 1.5 * meshes[8], meshes[8] >= meshes[9]));
            // The dome: the four shell emitters; the streaks: the file's streak emitter (shield_charge_start.pet #1,
            // stretched up to 19.13 times), measured from the dome's back to its own farthest lit pixel behind.
            double[] shell = litAlong(drawn(dash, s -> s.isMesh() && !s.getBlock().label().equals(STREAK_EMITTER), x,
                    y, PROBE, BLACK), way);
            double[] streak = litAlong(drawn(dash, s -> s.getBlock().label().equals(STREAK_EMITTER), x, y, PROBE,
                    BLACK), way);
            double h = ourHeight;
            double domeVideo = Ref.mean(Ref.DOME_ACROSS) / Ref.H;
            double streakVideo = Ref.mean(Ref.STREAKS) / Ref.H;
            double across = shell[4] - shell[3];
            double dome = across / h;
            double behind = streak[0] == 0 ? 0 : Math.max(0, shell[2] - streak[2]);
            double streaks = behind / h;
            note(f("AC3 our H = %.0f px (the Marauder's standing sprite, QaActors.standingHeight)", h));
            note(f("AC3 dome across the charge: ours %.0f px = %.2f H, the video's %.2f H: %s, within 30 %% = %b",
                    across, dome, domeVideo, QaActors.pct(dome, domeVideo), Math.abs(dome - domeVideo)
                            <= 0.3 * domeVideo));
            note(f("AC3 streaks behind the dome along the charge (the dome's lit pixels from %+.0f to %+.0f px along "
                            + "the charge from the feet; the streak emitter's %.0f lit pixels reach %+.0f): ours %.0f px "
                            + "= %.2f H, the video's %.2f H: %s, within 35 %% = %b", shell[1], shell[2], streak[0],
                    streak[2], behind, streaks, streakVideo, QaActors.pct(streaks, streakVideo),
                    Math.abs(streaks - streakVideo) <= 0.35 * streakVideo));
            double off = Math.hypot(shell[5], shell[6] + h / 2);
            note(f("AC3 the dome's lit box centre at (%+.0f, %+.0f) px from the feet; the point H / 2 above the feet "
                            + "(0, %+.0f): %.0f px = %.2f H away, within 0.6 H = %b", shell[5], shell[6], -h / 2, off,
                    off / h, off <= 0.6 * h));
            double[] bone = zone.getEffects().getMovement().getChargeArt().getDomeRig().point("aux_midcircle", 0);
            double ahead = -bone[1] * ParticlePlayer.PX_PER_WORLD_UNIT;
            double up = -bone[2] * ParticlePlayer.PX_PER_WORLD_UNIT;
            double boneOff = Math.hypot(ahead, up - h / 2);
            note(f("AC3 the rig's bone alone (the dome's centre before any drawing): %.0f units ahead = %.0f px, %.0f "
                            + "up = %.0f px: %.0f px from the H / 2 point = %.2f H with our H %.0f px (%.2f H with the "
                            + "spec's 130 px)", -bone[1], ahead, -bone[2], up, boneOff, boneOff / h, h, boneOff / 130));
        }

        private void afterDash(int since) {
            SkillEffects effects = zone.getEffects();
            if (end != null && since <= 36) {
                int[] box = litBox(drawn(end, null, end.getX(), end.getY(), PROBE, GREY));
                endHighest = Math.max(endHighest, box[0]);
                if (since <= 12 && box[0] > 0) {
                    endWidest = Math.max(endWidest, box[2] - box[1] + 1);
                }
                if (since == 30) {
                    endAt500 = box[0];
                }
                if (since % 6 == 0) {
                    note(f("AC4 end part at +%d ms after the dash ends: lit pixels %d, lit width %d px", since * 1000 / 60,
                            box[0], box[0] == 0 ? 0 : box[2] - box[1] + 1));
                }
            }
            if (since == 12) {
                meshAfter200 = meshLit();
            }
            if (since == 0) {
                shot("_c", "+0 ms after the dash ends");
            } else if (since == 15) {
                shot("_d", "+250 ms after the dash ends");
            } else if (since == 36) {
                shot("_e", "+600 ms after the dash ends");
            } else if (since == 120) {
                note(f("AC5 Shield Charge effect playing at +2000 ms = %b (plays %d, live particles %d)",
                        effects.getMovement().countChargePlays() > 0, effects.getMovement().countChargePlays(), effects.getMovement().countChargeParticles()));
            }
        }

        private void shot(String suffix, String when) {
            if (!taken.add(suffix)) {
                return;
            }
            FrameCapture.request(SHOT + suffix);
            double[] feet = {zone.getCamera().toScreenX(player.getFeetX()), zone.getCamera().toScreenY(player.getFeetY())};
            onScreen.put(suffix, feet);
            SkillEffects effects = zone.getEffects();
            note(f("AC5 %s%s: %s; the player's feet at (%.0f, %.0f), on screen (%.0f, %.0f); Shield Charge plays %d, "
                            + "live particles %d; dash play %s, end play %s", SHOT, suffix, when, player.getFeetX(),
                    player.getFeetY(), feet[0], feet[1], effects.getMovement().countChargePlays(),
                    effects.getMovement().countChargeParticles(), dash == null ? "none" : f("%d particles, stopped %b",
                            dash.countParticles(), dash.isStopped()), end == null ? "none"
                            : f("%d particles", end.countParticles())));
        }

        private void report() {
            note(f("AC4 mesh emitters' lit pixels (the dash's play, meshes alone, mid-grey): +100 ms into the dash %d "
                            + "(above 0 = %b); on the dash's last update %d (above 0 = %b); half way %d; +200 ms after the "
                            + "dash ends %d = %.1f %% of half way (at most 10 %% = %b)", meshAt100, meshAt100 > 0, meshLast,
                    meshLast > 0, meshMid, meshAfter200, 100.0 * meshAfter200 / Math.max(1, meshMid),
                    meshAfter200 <= 0.1 * meshMid));
            double endVideo = Ref.END_BURST / Ref.H;
            double endOurs = endWidest / ourHeight;
            note(f("AC4 the end part's widest lit width in its first 200 ms: %.0f px = %.2f H, the video's end burst "
                            + "%.2f H: %s, within 30 %% = %b", endWidest, endOurs, endVideo,
                    QaActors.pct(endOurs, endVideo), Math.abs(endOurs - endVideo) <= 0.3 * endVideo));
            note(f("AC4 the end part's lit pixels at +500 ms after the dash ends: %d of its highest %d = %.1f %% (at most "
                            + "15 %% = %b; spec 091: 3,905 of 15,415 = 25 %%)", endAt500, endHighest,
                    100.0 * endAt500 / Math.max(1, endHighest), endAt500 <= 0.15 * endHighest));
            note(f("AC2 pictures made by ParticlePlayer: %d when the charge started, %d now (made while drawing after "
                            + "the first charge: %d; 0 = %b)", madeAtStart, ParticlePlayer.getImagesMade(),
                    ParticlePlayer.getImagesMade() - madeAtStart, ParticlePlayer.getImagesMade() == madeAtStart));
            behaviour();
            for (int i = 0; i < Ref.DIFFERENCES.length; i++) {
                note("AC7 difference " + (i + 1) + ": " + Ref.DIFFERENCES[i][0] + " -> " + Ref.DIFFERENCES[i][1]);
            }
        }

        // AC6: what the charge did, beside spec 091's values for the same set-up.
        private void behaviour() {
            MovementSkills.Charge done = watched;
            if (done == null || !done.isFinished()) {
                note("AC6 no finished charge  <-- WRONG");
                return;
            }
            StringBuilder hits = new StringBuilder();
            String damage = "none";
            String pushed = "none";
            for (MovementSkills.ChargeHit hit : done.getHits()) {
                hits.append(f("[%s after %.2f px, damage %s, pushed from (%.2f, %.2f) to (%.2f, %.2f)]",
                        hit.monster() == drowned ? "the Drowned" : "a monster", hit.travelled(),
                        hit.hit() == null ? "missed" : f("%.4f", hit.hit().total()), hit.fromX(), hit.fromY(), hit.toX(),
                        hit.toY()));
                if (hit.monster() == drowned) {
                    damage = hit.hit() == null ? "missed" : f("%.4f", hit.hit().total());
                    pushed = f("(%.0f, %.0f)", hit.toX(), hit.toY());
                }
            }
            note(f("AC6 ours: end point (%.3f, %.3f), %.2f px run in %d updates, ended by %s; pushed and hit %d: %s; "
                            + "hit by the slam %d; the Drowned after: at (%.2f, %.2f), life %.4f of %.0f",
                    done.getEndX(), done.getEndY(), done.getDash().getTravelled(), done.getDash().getUpdates(),
                    done.getDash().getEnd(), done.getHits().size(), hits, done.getSlamHits().size(), drowned.getFeetX(),
                    drowned.getFeetY(), drowned.getLife(), drowned.getMaximumLife()));
            String ours = f("end (%.0f, %.0f), %.0f px in %d updates, damage %s, life %.4f of %.0f, pushed to %s",
                    done.getEndX(), done.getEndY(), done.getDash().getTravelled(), done.getDash().getUpdates(), damage,
                    drowned.getLife(), drowned.getMaximumLife(), pushed);
            note("AC6 ours:     " + ours);
            note("AC6 spec 091: " + SPEC091);
            note("AC6 every pair equal = " + ours.equals(SPEC091));
        }

        // AC5: _b beside f014, _c beside f018, _e beside f023, each cropped 5 x 3.5 character heights round the
        // character (ours: our H; the video's: its H), scaled to one panel size, captioned.
        private void writeCompare() {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            int panelW = 900;
            int panelH = 630;
            int caption = 40;
            BufferedImage out = new BufferedImage(panelW * 2, (panelH + caption) * Ref.COMPARE.length,
                    BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = out.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 22));
            StringBuilder said = new StringBuilder();
            for (int row = 0; row < Ref.COMPARE.length; row++) {
                String[] c = Ref.COMPARE[row];
                int top = row * (panelH + caption);
                BufferedImage ours = QaActors.readImage(new java.io.File(folder, SHOT + c[0] + ".png"));
                java.io.File still = QaActors.findStill(folder, Ref.VIDEO, Ref.FOLDER + c[1] + ".jpg");
                BufferedImage real = still == null ? null : QaActors.readImage(still);
                double oursW = 5 * ourHeight;
                double oursH = 3.5 * ourHeight;
                double realW = 5 * Ref.H;
                double realH = 3.5 * Ref.H;
                double[] feet = onScreen.getOrDefault(c[0], new double[]{960, 540});
                int[] oursBox = {(int) Math.round(feet[0] - oursW / 2), (int) Math.round(feet[1] - ourHeight / 2
                        - oursH / 2), (int) Math.round(oursW), (int) Math.round(oursH)};
                int[] realBox = {(int) Math.round(Double.parseDouble(c[2]) - realW / 2),
                        (int) Math.round(Double.parseDouble(c[3]) - realH / 2), (int) Math.round(realW),
                        (int) Math.round(realH)};
                panel(g, ours, oursBox, 0, top, panelW, panelH);
                panel(g, real, realBox, panelW, top, panelW, panelH);
                g.setColor(java.awt.Color.WHITE);
                g.drawString(f("Ours: %s%s.png (%s)", SHOT, c[0], c[4]), 10, top + panelH + 28);
                g.drawString(f("Real: YouTube %s at %.1f s, %s%s.jpg", Ref.VIDEO, Ref.seconds(c[1]), Ref.FOLDER, c[1]),
                        panelW + 10, top + panelH + 28);
                said.append(f("%s%s%s beside %s (ours %s, real %s)", said.length() == 0 ? "" : "; ", SHOT, c[0], c[1],
                        java.util.Arrays.toString(oursBox), java.util.Arrays.toString(realBox)));
            }
            g.setColor(java.awt.Color.WHITE);
            g.drawLine(panelW, 0, panelW, out.getHeight());
            g.dispose();
            FrameCapture.save(SHOT + "_compare", out);
            note("AC5 " + SHOT + "_compare: crops 5 x 3.5 character heights round the character (ours H " + ourHeight
                    + " px, the video's " + Ref.H + " px), each scaled to " + panelW + " x " + panelH + ": " + said);
        }

        private static void panel(java.awt.Graphics2D g, BufferedImage image, int[] box, int x, int y, int w, int h) {
            if (image == null) {
                g.setColor(java.awt.Color.DARK_GRAY);
                g.fillRect(x, y, w, h);
                return;
            }
            int bx = Math.max(0, Math.min(image.getWidth() - 1, box[0]));
            int by = Math.max(0, Math.min(image.getHeight() - 1, box[1]));
            int bw = Math.max(1, Math.min(image.getWidth() - bx, box[2]));
            int bh = Math.max(1, Math.min(image.getHeight() - by, box[3]));
            g.drawImage(image.getSubimage(bx, by, bw, bh), x, y, w, h, null);
        }
    }

    // Spec 127 AC8: the Marauder charges CHARGE px every EVERY updates through the key, out along the line and back,
    // past ten standing Drowned, for SAMPLE updates: frame times, live particles, pictures made.
    static class QaSkillChargeFrameTime extends ChargeScript {
        private static final double CHARGE = 300;
        private static final int EVERY = 40;
        private int key;
        private double turn;
        private int counted = -1;
        private int charges;
        private int lastMade;
        private int madeAfterFirst;
        private int peak;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "qa_skill_charge_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(4);
                wearVigilant(player, charge, null, null);
                wearShield(true);
                key = keyOf(GemType.SHIELD_CHARGE);
                double found = placeForCharge(CHARGE);
                turn = Double.isNaN(found) ? 0 : found;
                paintGroundAround(zone, player);
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(new double[]{30 + i * 27, i % 2 == 0 ? -40 : 40}, turn);
                    pack.add(addDrowned(at[0], at[1], 12700 + i, 100000));
                }
                zone.getCombat().seedSkillEffects(127);
                zone.getCombat().seedDamageRandom(127);
                note(f("setup: Marauder level %d with %s and Shield Charge; ten standing Drowned (life 100000) along "
                                + "the line, 30..273 px out, 40 px to either side; a charge of %.0f px every %d updates, "
                                + "out along %.0f degrees and back, for %d updates (mana refilled before each); spot found "
                                + "= %b", player.getLevel(), shield.getName(), CHARGE, EVERY, Math.toDegrees(turn), SAMPLE,
                        !Double.isNaN(found)));
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                counted = 0;
            });
            then(SAMPLE + 4, () -> pressKey(game, key, false));
            then(1, this::report);
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (counted < 0 || counted >= SAMPLE) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (counted > 0) {
                frames.add(game.getLastFrameMillis());
                int made = ParticlePlayer.getImagesMade();
                if (charges > 0 && counted > 1) {
                    madeAfterFirst += made - lastMade;
                }
                lastMade = made;
            }
            peak = Math.max(peak, effects.getMovement().countChargeParticles());
            if (counted % EVERY == 0) {
                player.setManaForTesting(player.getMaximumMana());
                double angle = charges % 2 == 0 ? turn : turn + Math.PI;
                double x = player.getFeetX() + Math.cos(angle) * CHARGE;
                double y = player.getFeetY() + Math.sin(angle) * CHARGE;
                placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
                pressKey(game, key, true);
                charges++;
            } else if (counted % EVERY == 1) {
                pressKey(game, key, false);
            }
            if (counted == 18) {
                FrameCapture.request("qa_skill_charge_frame_time");
                note(f("AC8 shot qa_skill_charge_frame_time at +300 ms after the first charge's key: Shield Charge plays "
                        + "%d, live particles %d", effects.getMovement().countChargePlays(), effects.getMovement().countChargeParticles()));
            }
            counted++;
        }

        private void report() {
            ParticlePlayer.Budget budget = zone.getEffects().getMovement().getChargeBudget();
            double average = frames.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double worst = frames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            note(frameTimeSummary("AC8 " + frames.size() + " updates, " + charges + " charges", frames));
            note(frameLimits("AC8 " + frames.size() + " updates", frames));
            int hurt = 0;
            for (Monster monster : pack) {
                hurt += monster.getLife() < monster.getMaximumLife() ? 1 : 0;
            }
            note(f("AC8 %d updates, %d charges, Drowned hit %d of %d: average %.2f ms (under 16.7 = %b), slowest %.2f ms "
                            + "(no frame over 50 = %b); live Shield Charge particles peak %d (at most %d = %b); the shared "
                            + "budget's peak %d, particles skipped %d", frames.size(), charges, hurt, pack.size(), average,
                    average < 16.7, worst, worst <= 50, peak, MovementEffects.CHARGE_PARTICLE_BUDGET,
                    peak <= MovementEffects.CHARGE_PARTICLE_BUDGET, budget.getPeak(), budget.getSkipped()));
            note(f("AC8 pictures made by ParticlePlayer while drawing after the first charge: %d (0 = %b)",
                    madeAfterFirst, madeAfterFirst == 0));
        }
    }
}
