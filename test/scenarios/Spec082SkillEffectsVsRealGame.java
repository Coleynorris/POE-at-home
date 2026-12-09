package scenarios;

import Exile.combat.ActiveSkill;
import Exile.actors.Creature;
import Exile.combat.Damage;
import Exile.combat.GemType;
import Exile.effects.GroundSlamArt;
import Exile.effects.HeavyStrikeArt;
import Exile.actors.Monster;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.combat.SkillStats;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.percentile;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 082-skill-effects-vs-real-game:
// Match Heavy Strike and Ground Slam effects to the real game.
public final class Spec082SkillEffectsVsRealGame {
    private Spec082SkillEffectsVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_skill_heavy_strike", QaSkillHeavyStrike::new);
        registry.register("qa_skill_ground_slam", QaSkillGroundSlam::new);
        registry.register("qa_skill_frame_time", QaSkillFrameTime::new);
    }

    // Spec 082: Heavy Strike's and Ground Slam's effects against the real game. The reference is
    // YouTube EQYAeIBkVTA (3.25 Sunder Marauder league start, 1080p), stills in
    // runs/.web-cache/video/EQYAeIBkVTA/66-72-0.1 (Heavy Strike on Hillock, 1:06.0-1:12.0 every 0.1 s, f001 =
    // 1:06.0) and 219-226-0.1 (Ground Slam in the Mud Flats, 3:39.0-3:46.0, f001 = 3:39.0).
    static final class SkillFx {
        static final String VIDEO = QaActors.VIDEO;
        // Heavy Strike, 66-72-0.1: standing f014 (1:07.3), arms start f015 (1:07.4), club up f017 (1:07.6),
        // downswing f018 (1:07.7), hit f019 (1:07.8), fading f020 (1:07.9), gone f021 (1:08.0). Hits before it
        // at f003 (1:06.2) and f010 (1:06.9): 0.7 and 0.9 s apart, so a swing of about 0.8 s from the first arm
        // movement to the next; the blow lands 0.4 s in = 0.50 of it (read to the 0.1 s frame: 0.50 to 0.75).
        static final double VIDEO_SWING_SECONDS = 0.8;
        static final double VIDEO_HIT_SECONDS = 0.4;
        static final double VIDEO_HIT_SHARE = VIDEO_HIT_SECONDS / VIDEO_SWING_SECONDS;
        // Ground Slam, 219-226-0.1: wind-up f041 (3:43.0), downswing f042 (3:43.1), landing f043 (3:43.2), dust
        // cone f044 (3:43.3), haze and rock streaks f046 (3:43.5), haze f047 (3:43.6), almost gone f050 (3:43.9).
        // On f044 (full frame, read by eye): the player's feet about (970, 460); the brown cone reaches about
        // 500 px up-left from them, about 500 px wide at its far end, about 60 degrees across.
        static final double VIDEO_SLAM_LENGTH = 500;
        static final double VIDEO_SLAM_WIDTH = 500;
        static final double VIDEO_SLAM_ANGLE = 60;
        // ground_slam_use before this spec (run 20261127-205121-052-ground-slam-rows, attempt 1, frame 407):
        // damage taken by the Drowned 60, 140 and 210 px in front, the same seed (52), all three stunned.
        static final double[] SLAM_DAMAGE_BEFORE = {13.55, 9.87, 8.71};
        static final int SLAM_HITS_BEFORE = 3;

        // AC7: what still differs from the video, and what was done about it.
        static final String[][] DIFFERENCES = {
                {"Heavy Strike's blow landed at 0.78 of the swing; the video's at about 0.50",
                        "fixed: HIT_MOMENT 0.5, the sheet retimed so its fist-down frame 7 shows on the hit update"},
                {"Heavy Strike's hit showed no effect of its own (only the damage number and blood); the video's is an "
                        + "orange-red glow, a white flash, a spray of white chips out of the back of the target and sparks",
                        "fixed: heavy_strike_02 core_impact.pet + impact_back.pet layers from the game's textures"},
                {"Ground Slam was a flat beige wedge; the video's is a brown dust cone with rock spines and a pale haze",
                        "fixed: ground_slam_2 wave.pet, ground_slam_dust_ring.pet and the spike clusters' Particle_burst "
                                + "dust from the game's textures"},
                {"the video's rock spines are 3D meshes (ground_slam_02/clusterspines1-4 .sm)",
                        "drawn by hand: jagged strips filled with the game's rubble_01 texture"},
                {"the game's debris rocks (debris_rock meshes) fly out of the spines",
                        "left out (no meshes); dust_particles specks are drawn instead"},
                {"both skills shake the screen (Heavy Strike 0.02 s, Ground Slam 0.1 s) and bend it (warp/distortion "
                        + "materials)", "left out: the camera has no shake, Java2D no distortion"},
                {"the game adds its light (additive blending); Java2D cannot",
                        "brightness made alpha (FireballArt.toGlow): reads the same over dark ground, paler over bright sand"},
                {"the video's Heavy Strike target is Hillock (a big unique) at night, the Ground Slam's targets Rhoa in "
                        + "daylight", "ours hits Drowned on the beach: sizes compared by the effect, not the target"},
                {"the game plays Heavy_Strike/NewImpact + Layer + Impact sounds on the hit, GroundSlamV2/Impact on the slam",
                        "unchanged: ours plays its swing sound at the hit (logged only, sounds are a later item)"},
        };

        private SkillFx() {
        }

        // AC1: the video's frames used, per skill (folder under runs/.web-cache/video/EQYAeIBkVTA/, file, time).
        static final String[][] HEAVY_STRIKE_FRAMES = {
                {"66-72-0.1/f014.png", "1:07.3", "standing before the swing"},
                {"66-72-0.1/f015.png", "1:07.4", "wind-up: the arms start to move (swing start)"},
                {"66-72-0.1/f017.png", "1:07.6", "wind-up: club raised"},
                {"66-72-0.1/f018.png", "1:07.7", "downswing with the weapon trail"},
                {"66-72-0.1/f019.png", "1:07.8", "hit: orange-red glow, white spikes, sparks"},
                {"66-72-0.1/f020.png", "1:07.9", "+100 ms: glow dimmer, spikes gone"},
                {"66-72-0.1/f021.png", "1:08.0", "+200 ms: gone"},
                {"66-72-0.1/f022.png", "1:08.1", "+300 ms: gone"},
                {"66-72-0.1/f024.png", "1:08.3", "+500 ms: gone"},
                {"66-72-0.1/f010.png", "1:06.9", "the hit before (0.9 s earlier); f003 (1:06.2) the one before that"},
        };
        static final String[][] GROUND_SLAM_FRAMES = {
                {"219-226-0.1/f041.png", "3:43.0", "wind-up"},
                {"219-226-0.1/f042.png", "3:43.1", "downswing"},
                {"219-226-0.1/f043.png", "3:43.2", "landing (+0 ms)"},
                {"219-226-0.1/f044.png", "3:43.3", "+100 ms: brown dust cone with dark rock streaks (measured)"},
                {"219-226-0.1/f045.png", "3:43.4", "+200 ms: thick dust over the cone, dark rock spines along it"},
                {"219-226-0.1/f046.png", "3:43.5", "+300 ms (nearest to +250): pale haze and rock streaks"},
                {"219-226-0.1/f047.png", "3:43.6", "+400 ms: thin haze, the last frame of this slam alone"},
                {"219-226-0.1/f048.png", "3:43.7", "+500 ms: this slam's dust settled to a faint haze; the player "
                        + "swings again (the next slam's dust starts at its feet)"},
                {"219-226-0.1/f049.png", "3:43.8", "+600 ms: the next slam's dust cone and rock spines (this one's "
                        + "end is hidden by it)"},
        };

        static void noteFrames(String scenario, String skill, String[][] frames) {
            for (String[] frame : frames) {
                FrameCapture.note(scenario + ": AC1 " + skill + " reference frame: YouTube " + VIDEO + " at " + frame[1]
                        + ", still " + frame[0] + " - " + frame[2]);
            }
        }

        static void noteDifferences(String scenario) {
            for (int i = 0; i < DIFFERENCES.length; i++) {
                FrameCapture.note(scenario + ": AC7 difference " + (i + 1) + ": " + DIFFERENCES[i][0] + " -> "
                        + DIFFERENCES[i][1]);
            }
        }
    }

    // AC2, AC3, AC6, AC8: one Heavy Strike swing at a Drowned within reach, timed against the video.
    static class QaSkillHeavyStrike extends GroundSlamScript {
        private static final String SHOT = "qa_skill_heavy_strike";
        private Monster target;
        private boolean watching;
        private boolean wasAttacking;
        private int swingStart = -1;
        private int updates;
        private int hitUpdate = -1;
        private int hitFrame = -1;
        private double hitProgress;
        private int swingUpdates = -1;
        private boolean windUpShot;
        private java.util.List<PlayerCombat.Struck> seen;
        private Damage hit;
        private double lifeBefore;
        private boolean flinched;
        private int[] box;
        private final java.util.List<String> frames = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            updates++;
            if (!watching) {
                return;
            }
            boolean attacking = player.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking && swingStart < 0) {
                swingStart = updates;
            }
            if (swingStart >= 0 && swingUpdates < 0) {
                frames.add((updates - swingStart) + ":" + player.getCurrentFrame());
            }
            if (attacking && !windUpShot && player.getStateProgress() >= 0.3) {
                windUpShot = true;
                FrameCapture.request(SHOT + "_windup");
                note(String.format(java.util.Locale.ROOT, "%s_windup: swing update %d, progress %.2f, sheet frame %d of %d",
                        SHOT, updates - swingStart, player.getStateProgress(), player.getCurrentFrame(),
                        player.getSprite(Creature.State.ATTACK).getFrameCount()));
            }
            if (zone.getCombat().getLog().getLastStruck() != seen && hitUpdate < 0) {
                seen = zone.getCombat().getLog().getLastStruck();
                hitUpdate = updates - swingStart;
                hitFrame = player.getCurrentFrame();
                hitProgress = player.getStateProgress();
                hit = seen.isEmpty() ? null : seen.get(0).hit();
                flinched = target.getState() == Creature.State.FLINCH;
                box = QaActors.screenBox(zone, player, target);
                FrameCapture.request(SHOT + "_hit");
            }
            if (hitUpdate >= 0 && updates - swingStart == hitUpdate + 9) {
                FrameCapture.request(SHOT + "_hit_b");
                HeavyStrikeArt.Impact impact = zone.getEffects().getLastImpact();
                note(String.format(java.util.Locale.ROOT, "%s_hit_b: %d updates (150 ms) after the hit; impact age %d, "
                                + "playing = %b", SHOT, 9, impact == null ? -1 : impact.getAge(),
                        zone.getEffects().isStrikeImpactPlaying()));
            }
            if (swingStart >= 0 && !attacking && wasAttacking && swingUpdates < 0) {
                swingUpdates = updates - swingStart;
            }
            wasAttacking = attacking;
        }

        @Override
        protected void script() {
            // After the area's name banner is gone, so nothing is drawn over the shots.
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                moveAwayFromSpawn();
                double[][] layout = {{80, 0}};
                double[] at = turned(layout[0], openTurn(layout));
                target = addDrowned(at[0], at[1], 150, drownedLife());
                note(String.format(java.util.Locale.ROOT, "setup: a new %s (level %d), %s in the main hand holding %s "
                                + "(skill slot %d, key %s); one standing Drowned (%.0f life, never attacks) %.1f px away "
                                + "(reach %.0f px); attack rolls forced to hit",
                        player.getCharacterClass(), player.getLevel(), club.getName(), gem(heavyStrike),
                        slotOf(GemType.HEAVY_STRIKE), player.getSkillBar().getKeyName(slotOf(GemType.HEAVY_STRIKE)),
                        target.getMaximumLife(), distance(), player.getReach()));
                gemNumbers();
            });
            then(5, () -> {
                lifeBefore = target.getLife();
                zone.getCombat().seedDamageRandom(52);
                pointAtMonster(target);
                seen = zone.getCombat().getLog().getLastStruck();
                watching = true;
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.HEAVY_STRIKE), false);
                placeMouse(MOUSE_AWAY);
            });
            then(80, () -> {
            });
            then(1, this::report);
            then(5, () -> QaActors.writeCompare(SHOT, SHOT + "_hit", box,
                    new QaActors.Still(SkillFx.VIDEO, "66-72-0.1/f019.png", "at 1:07.8 (Heavy Strike's hit on Hillock)",
                            new int[]{640, 260, 520, 340}),
                    "the video's target is Hillock at night, ours a Drowned in daylight; the hit is compared by its "
                            + "glow, flash and spray, not the target"));
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        // AC2: the gem's numbers next to their table rows (unchanged by this spec).
        private void gemNumbers() {
            GemType type = GemType.HEAVY_STRIKE;
            long table = Math.round((type.getEffectiveness(1) - 100) * 100);
            boolean equal = type.getManaCost(1) == 7 && type.getAttackSpeedChange(1) == -15
                    && type.getPlayerLevelFor(1) == 1 && table == 12430;
            note(String.format(java.util.Locale.ROOT, "AC2 gem numbers, level 1: mana %d (T:grantedeffectsperlevel r13218 "
                            + "CostAmounts 7), attack speed %.0f%% (r13218 AttackSpeedMultiplier -15), player level %d "
                            + "(r13218 PlayerLevelReq 1), damage effectiveness %d = %.1f%% of base "
                            + "(T:grantedeffectstatsetsperlevel r13094 DamageEffectiveness 12430); equal = %b",
                    type.getManaCost(1), type.getAttackSpeedChange(1), type.getPlayerLevelFor(1), table,
                    type.getEffectiveness(1), equal));
        }

        private void report() {
            SkillFx.noteFrames(SHOT, "Heavy Strike", SkillFx.HEAVY_STRIKE_FRAMES);
            double share = swingUpdates > 0 ? hitUpdate / (double) swingUpdates : -1;
            note(String.format(java.util.Locale.ROOT, "AC2 swing: %d updates (%.0f ms; video about %.0f ms); the blow "
                            + "landed on swing update %d (progress %.3f), sheet frame on that update %d of %d (fist down = "
                            + "frame %d); hit share ours %.3f, video %.2f (%.1f s of %.1f s): %.1f percentage points apart, "
                            + "within 15 = %b",
                    swingUpdates, swingUpdates * 1000 / 60.0, SkillFx.VIDEO_SWING_SECONDS * 1000, hitUpdate, hitProgress,
                    hitFrame, player.getSprite(Creature.State.ATTACK).getFrameCount(), ZoneScene.HIT_FRAME, share,
                    SkillFx.VIDEO_HIT_SHARE, SkillFx.VIDEO_HIT_SECONDS, SkillFx.VIDEO_SWING_SECONDS,
                    Math.abs(share - SkillFx.VIDEO_HIT_SHARE) * 100,
                    Math.abs(share - SkillFx.VIDEO_HIT_SHARE) * 100 <= 15));
            note("AC2 sheet frame shown per swing update (update:frame): " + frames);
            note("AC2 sound (log only): the game plays Audio/Sound Effects/Skills/Heavy_Strike/NewImpact, Layer_$(#).ogg "
                    + "and Impact_$(#).ogg on the hit (heavy_strike_hit.ao, T:miscanimated r66); ours plays its \"swing\" "
                    + "sound on the hit update (unchanged)");
            note(String.format(java.util.Locale.ROOT, "AC2 flinch: the Drowned flinching on the hit update = %b (a "
                            + "monster flinches only when the hit stuns it; hit %.2f of %.0f life)", flinched,
                    hit == null ? 0 : hit.total(), target.getMaximumLife()));
            HeavyStrikeArt art = HeavyStrikeArt.get();
            double[] at0 = art.sizesAt(0);
            double[] at9 = art.sizesAt(9);
            note(String.format(java.util.Locale.ROOT, "AC3 ours: glow %.0f px wide on the hit, %.0f px at +150 ms, gone "
                            + "after %d updates (%.0f ms); flash %.0f px for %d updates; %d white chips all round and %d out "
                            + "of the back turning yellow-orange-red over %d updates; %d sparks; drawn %.2f of the Drowned's "
                            + "height above its feet", at0[0], at9[0], HeavyStrikeArt.GLOW_UPDATES,
                    HeavyStrikeArt.GLOW_UPDATES * 1000 / 60.0, at0[1], HeavyStrikeArt.FLASH_UPDATES,
                    HeavyStrikeArt.CORE_CHIPS, HeavyStrikeArt.BACK_CHIPS, HeavyStrikeArt.CHIP_UPDATES,
                    HeavyStrikeArt.SPARKS, HeavyStrikeArt.BODY_SHARE));
            note("AC3 video (66-72-0.1): f019 (1:07.8, the hit) an orange-red glow about 200 px across on the target's "
                    + "body, white spikes sprayed out of it to one side about 120 px long, small white-orange sparks; "
                    + "f020 (1:07.9, +100 ms) the glow dimmer, the spikes gone; f021 (1:08.0, +200 ms) nothing left; "
                    + "f012 (1:07.1) after the 1:06.9 hit: gone by +200 ms; no blood spray");
            for (String part : art.describeParts()) {
                note("AC3 texture " + part);
            }
            note("AC3 pictures missing: " + art.getMissing());
            double taken = lifeBefore - target.getLife();
            SkillStats stats = new ActiveSkill(heavyStrike).computeStats(player);
            // Before this spec: molten_strike_numbers AC2, run 20261127-205121-052-ground-slam-rows attempt 1
            // (frame 529): "Heavy Strike level 1 14.265-19.021, average 16.643, 1.232 uses/s".
            double[] was = {14.265, 19.021, 1.232};
            boolean equal = Math.abs(stats.minPhysical - was[0]) < 0.0006 && Math.abs(stats.maxPhysical - was[1]) < 0.0006
                    && Math.abs(stats.usesPerSecond - was[2]) < 0.0006;
            note(String.format(java.util.Locale.ROOT, "AC6 Heavy Strike: reach %.0f px (unchanged), damage %.3f-%.3f, "
                            + "%.3f uses/s (before: %.3f-%.3f, %.3f uses/s, molten_strike_numbers AC2 of spec 052's run): "
                            + "equal = %b; this hit (seed 52) %.2f, life %.2f -> %.2f",
                    player.getReach(), stats.minPhysical, stats.maxPhysical, stats.usesPerSecond, was[0], was[1], was[2],
                    equal, hit == null ? 0 : hit.total(), lifeBefore, target.getLife()));
            note(String.format(java.util.Locale.ROOT, "AC6 damage taken %.2f = the rolled hit %.2f: %b", taken,
                    hit == null ? 0 : hit.total(), hit != null && Math.abs(taken - hit.total()) < 0.01));
        }

        private double distance() {
            return Math.hypot(target.getFeetX() - player.getFeetX(), target.getFeetY() - player.getFeetY());
        }
    }

    // AC4-AC8: one Ground Slam at three Drowned (near, middle, far) and one behind, as ground_slam_use.
    static class QaSkillGroundSlam extends GroundSlamScript {
        private static final String SHOT = "qa_skill_ground_slam";
        private java.util.List<Monster> line;
        private double standX;
        private double standY;
        private boolean watching;
        private java.util.List<PlayerCombat.Slammed> seen;
        private int slamAt = -1;
        private int updates;
        private GroundSlamArt.Slam effect;
        private final java.util.Set<Monster> flinched = new java.util.HashSet<>();
        private int[] box;
        private boolean playingLate;

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            updates++;
            if (watching && zone.getCombat().getLog().getLastSlammed() != seen) {
                watching = false;
                seen = zone.getCombat().getLog().getLastSlammed();
                slamAt = updates;
                effect = zone.getEffects().getLastSlam();
                for (Monster monster : line) {
                    if (monster.getState() == Creature.State.FLINCH) {
                        flinched.add(monster);
                    }
                }
                box = new int[]{Math.max(0, zone.getCamera().toScreenX(player.getFeetX()) - 450),
                        Math.max(0, zone.getCamera().toScreenY(player.getFeetY()) - 400), 900, 650};
                FrameCapture.request(SHOT + "_a");
                note(shotLine("_a", 0));
            }
            if (slamAt < 0) {
                return;
            }
            int after = updates - slamAt;
            if (after == 6) {
                FrameCapture.request(SHOT + "_100");
                note(shotLine("_100", after));
            } else if (after == 15) {
                FrameCapture.request(SHOT + "_b");
                note(shotLine("_b", after));
            } else if (after == 36) {
                FrameCapture.request(SHOT + "_c");
                note(shotLine("_c", after));
            } else if (after == 90) {
                playingLate = zone.getEffects().isSlamPlaying();
                note("AC5 slam effect playing at +1500 ms = " + playingLate + " (its life "
                        + (effect == null ? "-" : effect.getLife() + " updates") + ")");
            }
        }

        private String shotLine(String suffix, int after) {
            return String.format(java.util.Locale.ROOT, "%s%s: +%.0f ms (%d updates) after the slam; effect age %d, "
                            + "playing = %b", SHOT, suffix, after * 1000 / 60.0, after, effect == null ? -1 : effect.getAge(),
                    zone.getEffects().isSlamPlaying());
        }

        @Override
        protected void script() {
            double[] before = new double[4];
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                wearSlamVest();
                moveAwayFromSpawn();
                if (zone.isOpenGround(player.getFeetX() + 250, player.getFeetY() + 250)) {
                    player.respawn(player.getFeetX() + 250, player.getFeetY() + 250);
                }
                standX = player.getFeetX();
                standY = player.getFeetY();
                double[][] layout = {{60, 0}, {140, 0}, {210, 0}, {-140, 0}};
                double turn = openTurn(layout);
                line = new java.util.ArrayList<>();
                for (int i = 0; i < 4; i++) {
                    double[] at = turned(layout[i], turn);
                    line.add(addDrowned(at[0], at[1], 120 + i, drownedLife()));
                }
                seen = zone.getCombat().getLog().getLastSlammed();
                note(String.format(java.util.Locale.ROOT, "setup (as ground_slam_use): %s in the main hand, a Plate Vest "
                                + "holding %s; standing Drowned (%.0f life) at %.1f, %.1f, %.1f px in front and %.1f px behind; "
                                + "attack rolls forced to hit; wedge radius %.0f px",
                        club.getName(), gem(slam), drownedLife(), distance(line.get(0)), distance(line.get(1)),
                        distance(line.get(2)), distance(line.get(3)), PlayerCombat.slamRadius(slamStats())));
            });
            // The same view without the effect, for measuring what the slam changes on screen (AC4).
            then(1, () -> {
                // The mouse where it will be in the effect's shots, so the pointer adds no difference.
                placeMouse(MOUSE_AWAY);
                FrameCapture.request(SHOT + "_before");
            });
            then(1, () -> {
                for (int i = 0; i < 4; i++) {
                    before[i] = line.get(i).getLife();
                }
                zone.getCombat().seedDamageRandom(52);
                pointAtMonster(line.get(1));
                watching = true;
                pressKey(game, keyOf(GemType.GROUND_SLAM), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.GROUND_SLAM), false);
                placeMouse(MOUSE_AWAY);
            });
            then(130, () -> {
            });
            then(1, () -> {
                SkillFx.noteFrames(SHOT, "Ground Slam", SkillFx.GROUND_SLAM_FRAMES);
                onScreen();
                size();
                textures();
                damage(before);
                SkillFx.noteDifferences(SHOT);
            });
            then(5, () -> QaActors.writeCompare(SHOT, SHOT + "_100", box,
                    new QaActors.Still(SkillFx.VIDEO, "219-226-0.1/f044.png",
                            "at 3:43.3 (Ground Slam, +100 ms after it lands)", new int[]{360, 120, 1000, 700}),
                    "the video's gem level is unknown (the gem is ready to level up) and its targets are Rhoa; the "
                            + "video's cone was measured by eye on the still"));
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        // AC4: the effect's lit length, width and angle against the video's.
        private void size() {
            if (effect == null) {
                note("AC4 no slam effect started  <-- WRONG");
                return;
            }
            // Cross-check: the effect drawn alone off screen at the age of the _100 shot (+100 ms, as the video's
            // f044 is 0.1 s after the landing), lit parts only.
            int age = 7;
            double[] render = GroundSlamArt.get().measure(effect, age);
            note(String.format(java.util.Locale.ROOT, "AC4 cross-check, the effect alone drawn off screen at age %d: "
                    + "length %.0f px, width %.0f px, spine angle %.0f degrees", age, render[0], render[1], render[2]));
            if (seenAt100 == null) {
                note("AC4 no on-screen measure of the _100 shot  <-- WRONG");
                return;
            }
            // The comparison: what the player sees on the _100 shot.
            double length = seenAt100[0];
            double width = seenAt100[1];
            double angle = seenAt100[2];
            double longest = 0;
            int longestAge = 0;
            for (int a = 0; a < effect.getLife(); a += 2) {
                double reach = GroundSlamArt.get().measure(effect, a)[0];
                if (reach > longest) {
                    longest = reach;
                    longestAge = a;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC4 cross-check, longest lit reach of the effect alone over its "
                    + "life: %.0f px at age %d (%.0f ms)", longest, longestAge, longestAge * 1000 / 60.0));
            note(String.format(java.util.Locale.ROOT, "AC4 ours on screen (_100 shot, +%.0f ms): length %.0f px (%.1f units = px / %.1f), width %.0f "
                            + "px, angle %.0f degrees; video (f044): length %.0f px (%.1f units), width %.0f px, angle %.0f "
                            + "degrees; length %s, width %s, angle %s; all within 20 %% = %b",
                    age * 1000 / 60.0, length, length / Player.PIXELS_PER_UNIT, Player.PIXELS_PER_UNIT, width, angle,
                    SkillFx.VIDEO_SLAM_LENGTH, SkillFx.VIDEO_SLAM_LENGTH / Player.PIXELS_PER_UNIT,
                    SkillFx.VIDEO_SLAM_WIDTH, SkillFx.VIDEO_SLAM_ANGLE,
                    QaActors.pct(length, SkillFx.VIDEO_SLAM_LENGTH), QaActors.pct(width, SkillFx.VIDEO_SLAM_WIDTH),
                    QaActors.pct(angle, SkillFx.VIDEO_SLAM_ANGLE),
                    within(length, SkillFx.VIDEO_SLAM_LENGTH) && within(width, SkillFx.VIDEO_SLAM_WIDTH)
                            && within(angle, SkillFx.VIDEO_SLAM_ANGLE)));
            note(String.format(java.util.Locale.ROOT, "AC4 the damage wedge is unchanged: radius %.0f px, %d degrees "
                            + "across (the dust reaches past it, as the video's does past the monsters it hits)",
                    effect.getRadius(), 2 * 40));
        }

        private static boolean within(double ours, double real) {
            return Math.abs(ours - real) <= 0.2 * real;
        }

        // AC4 on what the player sees: each shot of the effect against _before (the same view a moment before the
        // slam), the pixels changed by more than CHANGED (sum of the three colour differences) within 60 degrees
        // of the aim. Length: the farthest 10 px step along the aim still holding 20 changed pixels; width: the
        // 2nd to 98th percentile across the aim; angle: twice the 95th percentile of the angle off the aim, past
        // 40 % of the length (the cone's sides, as read on the video). The swing pose, the hit Drowned's flinch and their numbers change pixels too, all within about
        // 150 px of the feet.
        private static final int CHANGED = 60;
        private double[] seenAt100;

        private void onScreen() {
            String folder = System.getProperty("capture.dir");
            java.awt.image.BufferedImage plain = folder == null ? null : read(folder, SHOT + "_before");
            if (plain == null || effect == null) {
                note("AC4 on screen: no _before shot to compare with  <-- WRONG");
                return;
            }
            double feetX = zone.getCamera().toScreenX(effect.getX());
            double feetY = zone.getCamera().toScreenY(effect.getY());
            String[][] shots = {{"_a", "+0 ms"}, {"_100", "+100 ms"}, {"_b", "+250 ms"}, {"_c", "+600 ms"}};
            for (String[] shot : shots) {
                java.awt.image.BufferedImage seen = read(folder, SHOT + shot[0]);
                if (seen == null) {
                    note("AC4 on screen " + shot[0] + ": shot not found  <-- WRONG");
                    continue;
                }
                double[] m = changed(plain, seen, feetX, feetY, effect.getAngle());
                if (shot[0].equals("_100")) {
                    seenAt100 = m;
                }
                note(String.format(java.util.Locale.ROOT, "AC4 on screen %s%s (%s): %d pixels changed; length %.0f px "
                                + "(%.1f units), width %.0f px, angle %.0f degrees", SHOT, shot[0], shot[1], (int) m[3],
                        m[0], m[0] / Player.PIXELS_PER_UNIT, m[1], m[2]));
            }
        }

        private static java.awt.image.BufferedImage read(String folder, String shot) {
            try {
                java.io.File file = new java.io.File(folder, shot + ".png");
                return file.isFile() ? javax.imageio.ImageIO.read(file) : null;
            } catch (java.io.IOException e) {
                return null;
            }
        }

        // {length, width, angle, changed pixels} of the change between two shots, from the feet along `aim`.
        private static double[] changed(java.awt.image.BufferedImage plain, java.awt.image.BufferedImage seen,
                                        double feetX, double feetY, double aim) {
            int[] steps = new int[120];
            java.util.List<Double> across = new java.util.ArrayList<>();
            java.util.List<Double> off = new java.util.ArrayList<>();
            double cos = Math.cos(aim);
            double sin = Math.sin(aim);
            int count = 0;
            int width = Math.min(plain.getWidth(), seen.getWidth());
            int height = Math.min(plain.getHeight(), seen.getHeight());
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    double dx = x - feetX;
                    double dy = y - feetY;
                    double along = dx * cos + dy * sin;
                    double side = -dx * sin + dy * cos;
                    if (along <= 0 || Math.abs(Math.atan2(side, along)) > Math.toRadians(60)) {
                        continue;
                    }
                    int a = plain.getRGB(x, y);
                    int b = seen.getRGB(x, y);
                    int diff = Math.abs(((a >> 16) & 255) - ((b >> 16) & 255)) + Math.abs(((a >> 8) & 255) - ((b >> 8) & 255))
                            + Math.abs((a & 255) - (b & 255));
                    if (diff <= CHANGED) {
                        continue;
                    }
                    count++;
                    int step = (int) (along / 10);
                    if (step < steps.length) {
                        steps[step]++;
                    }
                    across.add(side);
                    off.add(along);
                    off.add(Math.abs(Math.toDegrees(Math.atan2(side, along))));
                }
            }
            int far = 0;
            for (int i = 0; i < steps.length; i++) {
                if (steps[i] >= 20) {
                    far = i + 1;
                }
            }
            // The cone's sides past 40 % of its length: nearer the feet the round dust ring widens it.
            java.util.List<Double> sides = new java.util.ArrayList<>();
            for (int i = 0; i < off.size(); i += 2) {
                if (off.get(i) > 0.4 * far * 10) {
                    sides.add(off.get(i + 1));
                }
            }
            java.util.Collections.sort(across);
            java.util.Collections.sort(sides);
            double spread = across.isEmpty() ? 0
                    : across.get((int) (across.size() * 0.98)) - across.get((int) (across.size() * 0.02));
            double angle = sides.isEmpty() ? 0 : 2 * sides.get((int) (sides.size() * 0.95));
            return new double[]{far * 10, spread, angle, count};
        }

        // AC5: the textures used and where they come from.
        private void textures() {
            for (String part : GroundSlamArt.get().describeParts()) {
                note("AC5 texture " + part);
            }
            note("AC5 pictures missing: " + GroundSlamArt.get().getMissing() + "; pictures held "
                    + GroundSlamArt.get().countPictures());
        }

        // AC6: the damage, stun and hit count are the ones ground_slam_use logged before this spec.
        private void damage(double[] before) {
            String[] names = {"60 px in front", "140 px in front", "210 px in front", "140 px behind"};
            int hits = 0;
            boolean same = true;
            for (int i = 0; i < 4; i++) {
                double taken = before[i] - line.get(i).getLife();
                hits += taken > 0 ? 1 : 0;
                String was = i < 3 ? String.format(java.util.Locale.ROOT, "%.2f", SkillFx.SLAM_DAMAGE_BEFORE[i]) : "0.00";
                boolean equal = Math.abs(taken - (i < 3 ? SkillFx.SLAM_DAMAGE_BEFORE[i] : 0)) < 0.006;
                same &= equal && flinched.contains(line.get(i)) == (i < 3);
                note(String.format(java.util.Locale.ROOT, "AC6 Drowned %s: damage %.2f (before %s), stunned %b (before %b): "
                                + "same = %b", names[i], taken, was, flinched.contains(line.get(i)), i < 3,
                        equal && flinched.contains(line.get(i)) == (i < 3)));
            }
            note("AC6 hits " + hits + " (before " + SkillFx.SLAM_HITS_BEFORE + "); all the same as before = "
                    + (same && hits == SkillFx.SLAM_HITS_BEFORE));
        }

        private double distance(Monster monster) {
            return Math.hypot(monster.getFeetX() - standX, monster.getFeetY() - standY);
        }
    }

    // AC10: Ground Slam every 40 updates at ten Drowned for 300 updates; frame times, and the effect pictures
    // held before and after (none made per use).
    static class QaSkillFrameTime extends GroundSlamScript {
        private static final String SHOT = "qa_skill_frame_time";
        private java.util.List<Double> frames;
        private boolean counting;
        private boolean wasAttacking;
        private int uses;
        private int slamsStarted;
        private GroundSlamArt.Slam lastSlam;

        @Override
        protected String name() {
            return SHOT;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            boolean attacking = player.getState() == Creature.State.ATTACK;
            if (attacking && !wasAttacking) {
                uses++;
            }
            wasAttacking = attacking;
            if (zone.getEffects().getLastSlam() != lastSlam) {
                lastSlam = zone.getEffects().getLastSlam();
                slamsStarted++;
            }
        }

        @Override
        protected void script() {
            int[] pictures = new int[2];
            then(QaActors.START, () -> {
            });
            then(1, () -> {
                hitsAndMana();
                wearSlamVest();
                moveAwayFromSpawn();
                double[][] layout = new double[10][];
                for (int i = 0; i < 10; i++) {
                    layout[i] = new double[]{70 + (i / 5) * 70, (i % 5 - 2) * 40};
                }
                double turn = openTurn(layout);
                java.util.List<Monster> drowned = new java.util.ArrayList<>();
                for (int i = 0; i < 10; i++) {
                    double[] at = turned(layout[i], turn);
                    drowned.add(addDrowned(at[0], at[1], 160 + i, 100000));
                }
                pointAtMonster(drowned.get(2));
                note("setup: ten standing Drowned (life 100 000) in two rows of five, 70 and 140 px in front");
            });
            then(5, () -> {
                pictures[0] = zone.getEffects().countSkillPictures();
                frames = new java.util.ArrayList<>();
                lastSlam = zone.getEffects().getLastSlam();
                counting = true;
            });
            // A press every 40 updates (held 20, so a press during a swing still goes off after it).
            for (int i = 0; i < 300 / 40 + 1; i++) {
                boolean shot = i == 3;
                then(20, () -> pressKey(game, keyOf(GemType.GROUND_SLAM), true));
                then(20, () -> {
                    pressKey(game, keyOf(GemType.GROUND_SLAM), false);
                    if (shot) {
                        FrameCapture.request(SHOT);
                        note(SHOT + ": the fourth press, slam effects playing = " + zone.getEffects().isSlamPlaying());
                    }
                });
            }
            then(1, () -> {
                counting = false;
                pictures[1] = zone.getEffects().countSkillPictures();
                java.util.List<Double> measured = frames.subList(1, Math.min(frames.size(), 301));
                note(String.format(java.util.Locale.ROOT, "AC10 %d updates measured: uses started %d, slam effects "
                        + "started %d", measured.size(), uses, slamsStarted));
                note(frameTimeSummary("AC10 Ground Slam every 40 updates at ten Drowned", measured));
                note(frameLimits("AC10 Ground Slam every 40 updates at ten Drowned", measured));
                double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
                double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC10 average %.2f ms (under 16.7 = %b), longest %.2f ms (under "
                                + "50 = %b); effect pictures before %d, after %d: equal = %b", average, average < 16.7,
                        worst, worst < 50, pictures[0], pictures[1], pictures[0] == pictures[1]));
            });
        }
    }
}
