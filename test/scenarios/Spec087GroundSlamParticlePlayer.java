package scenarios;

import Exile.actors.Creature;
import Exile.combat.GemType;
import Exile.effects.GroundSlamArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.combat.SkillStats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 087-ground-slam-particle-player:
// Play Ground Slam's dust, wave and ring from the game's particle data.
public final class Spec087GroundSlamParticlePlayer {
    private Spec087GroundSlamParticlePlayer() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("particle_player_ground_slam", ParticlePlayerGroundSlam::new);
    }

    // Spec 087: Ground Slam's four flat emitters played from groundslam_particles.txt by ParticlePlayer. What the
    // file holds and what is played (AC1, AC2, AC4), lifetimes and sizes over 100 slams played headless (AC3),
    // the same seed twice (AC6), then one slam at a Drowned 220 px ahead shot at +0, +67, +150, +250 and +600 ms
    // (AC5) with its damage (AC7), and the effect alone on the sand at +150 ms.
    static class ParticlePlayerGroundSlam extends GroundSlamScript {
        private static final String NAME = "particle_player_ground_slam";
        private static final int[] SHOT_UPDATES = {0, 4, 9, 15, 36};
        private static final String[] SHOT_NAMES = {"slam_a", "slam_b", "slam_c", "slam_d", "slam_e"};
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private Monster drowned;
        private double standX;
        private double standY;
        private boolean watching;
        private java.util.List<PlayerCombat.Slammed> seen;
        private int updates;
        private int slamAt = -1;
        private GroundSlamArt.Slam effect;
        private boolean flinched;
        private GroundSlamArt.Slam alone;
        private int aloneAt = -1;

        @Override
        protected String name() {
            return NAME;
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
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
                flinched = drowned.getState() == Creature.State.FLINCH;
            }
            if (slamAt >= 0 && effect != null) {
                int after = updates - slamAt;
                for (int i = 0; i < SHOT_UPDATES.length; i++) {
                    if (after == SHOT_UPDATES[i]) {
                        FrameCapture.request(SHOT_NAMES[i]);
                        noteShot(SHOT_NAMES[i], after, effect);
                    }
                }
            }
            if (aloneAt >= 0 && updates - aloneAt == 9 && alone != null) {
                FrameCapture.request("slam_alone");
                noteShot("slam_alone", 9, alone);
            }
        }

        // A shot's time, the effect's age, the live particles of each played emitter, and the lit pixels of the
        // effect drawn alone off screen at that age (alpha over a tenth: a vanished effect is a number).
        private void noteShot(String shot, int after, GroundSlamArt.Slam slam) {
            ParticlePlayer.Effect impact = slam.getImpact();
            StringBuilder live = new StringBuilder();
            java.util.List<ParticleFile.Emitter> played = GroundSlamArt.get().getPlayer().getEmitters();
            for (int e = 0; e < played.size(); e++) {
                live.append(e == 0 ? "" : ", ").append(played.get(e).name()).append(' ').append(impact.countLive(e));
            }
            double[] measured = GroundSlamArt.get().measure(slam, slam.getAge());
            double[] particles = GroundSlamArt.get().measure(slam, slam.getAge(), false);
            note(f("AC5 %s: +%.0f ms (%d updates) after the slam landed; effect age %d updates; live particles %d "
                            + "(%s); lit pixels of the effect drawn alone: the four emitters %d (reach %.0f px from the "
                            + "feet, %.0f px across), with the spines and their dust %d (reach %.0f px, %.0f px across)",
                    shot, after * 1000 / 60.0, after, slam.getAge(), impact.countLive(), live, (int) particles[3],
                    particles[0], particles[1], (int) measured[3], measured[0], measured[1]));
        }

        @Override
        protected void script() {
            double[] lifeBefore = new double[1];
            then(1, () -> {
                fileLines();
                emitterLines();
                lifetimes();
                sameSeed();
                layerSheet();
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
                double[][] layout = {{220, 0}};
                double turn = openTurn(layout);
                double[] at = turned(layout[0], turn);
                drowned = addDrowned(at[0], at[1], 120, drownedLife());
                seen = zone.getCombat().getLog().getLastSlammed();
                note(f("setup (as ground_slam_use): %s in the main hand, a Plate Vest holding %s; one standing Drowned "
                                + "(%.0f life) %.1f px in front; attack rolls forced to hit; damage seed 52; wedge radius "
                                + "%.0f px", club.getName(), gem(slam), drownedLife(),
                        Math.hypot(drowned.getFeetX() - standX, drowned.getFeetY() - standY),
                        PlayerCombat.slamRadius(slamStats())));
            });
            then(1, () -> {
                lifeBefore[0] = drowned.getLife();
                zone.getCombat().seedDamageRandom(52);
                pointAtMonster(drowned);
                watching = true;
                pressKey(game, keyOf(GemType.GROUND_SLAM), true);
            });
            then(2, () -> {
                pressKey(game, keyOf(GemType.GROUND_SLAM), false);
                placeMouse(MOUSE_AWAY);
            });
            then(130, () -> {
            });
            then(1, () -> damage(lifeBefore[0]));
            then(1, () -> {
                zone.getInstance().removeMonstersNowIf(monster -> monster == drowned);
                player.respawn(standX, standY);
                FrameCapture.request("sand_before");
            });
            then(3, this::startAlone);
            then(20, () -> {
            });
            then(1, () -> zone.getCombat().forceAttackRolls(null));
        }

        // AC1: what the reader found, what is played, what is not and why, the lines it did not use.
        private void fileLines() {
            GroundSlamArt art = GroundSlamArt.get();
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<ParticleFile.Emitter> played = art.getPlayer().getEmitters();
            note(f("AC1 %s: %d lines; emitters read %d, the header's count emitters %d: read = counted %b",
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getEmitters().size() == file.getCountedEmitters()));
            StringBuilder names = new StringBuilder();
            for (ParticleFile.Emitter emitter : played) {
                names.append(names.length() == 0 ? "" : ", ").append(emitter.name());
            }
            note(f("AC1 emitters played %d: %s", played.size(), names));
            int mesh = 0;
            int distortion = 0;
            int old = 0;
            int notPlayed = 0;
            for (ParticleFile.Emitter emitter : file.getEmitters()) {
                if (played.contains(emitter)) {
                    continue;
                }
                notPlayed++;
                java.util.List<String> why = new java.util.ArrayList<>();
                if (emitter.isMesh()) {
                    mesh++;
                    why.add("mesh");
                }
                if (emitter.isDistortion()) {
                    distortion++;
                    why.add("distortion");
                }
                boolean current = false;
                for (ParticleFile.Start start : emitter.starts()) {
                    current |= start.file().endsWith("ground_slam_02/groundslam_impact.ao");
                }
                if (!current) {
                    old++;
                    why.add("old effect (" + (emitter.starts().isEmpty() ? "no start line"
                            : "started by " + emitter.starts().get(0).file()) + ")");
                }
                note(f("AC1 not played: %s (index %d of %s): %s", emitter.name(), emitter.index(), emitter.source(),
                        String.join(" + ", why)));
            }
            note(f("AC1 not played %d: mesh %d, distortion %d, old effect %d (an emitter can be both mesh and "
                            + "distortion: ground_slam.pet #0 #1; ground_slam_shocksmoke.pet #1 is both old and distortion)",
                    notPlayed, mesh, distortion, old));
            note("AC1 lines not used, by name: " + file.getUnused());
            int unusedTotal = 0;
            for (int count : file.getUnused().values()) {
                unusedTotal += count;
            }
            note(f("AC1 lines not used in all: %d of %d", unusedTotal, file.getLines()));
        }

        // AC2 and AC4: each played emitter's numbers, its particle count, the eye-chosen colours kept.
        private void emitterLines() {
            ParticlePlayer player = GroundSlamArt.get().getPlayer();
            java.util.List<ParticleFile.Emitter> played = player.getEmitters();
            GroundSlamArt.Slam slam = GroundSlamArt.get().startSeeded(0, 0, 0, 230, 87);
            ParticlePlayer.Effect impact = slam.getImpact();
            int total = 0;
            for (int e = 0; e < played.size(); e++) {
                ParticleFile.Emitter emitter = played.get(e);
                ParticleFile.Curve size = emitter.curve("size", 0);
                ParticleFile.Curve alpha = emitter.curve("alpha", 1);
                ParticleFile.Curve speed = emitter.curve("speed", 0);
                ParticleFile.Curve stretch = emitter.curve("stretch", 1);
                total += emitter.particles();
                note(f("AC2 %s (%s index %d): texture %s, blend %s, type %s, rotation_lock %s, face %s; lifetime %.2f s "
                                + "(variance %.2f); rate %.4g/s x emitter_duration %.2f s = %.2f -> %d particles; size %.1f -> "
                                + "%.1f (x emit_scale %.4f, +-%.2f); alpha %.3f -> %.3f; speed %.1f -> %.1f (+-%.2f); "
                                + "stretch %.3f -> %.3f; spread %.4f rad; tint %s, gain line in the file %.4f (1: none); "
                                + "live at +0 ms %d",
                        emitter.name(), emitter.source(), emitter.index(), emitter.texture(), emitter.blend(),
                        emitter.type(), emitter.rotationLock(), emitter.face(), emitter.lifetime(),
                        emitter.lifetimeVariance(), emitter.curve("rate", 0).mean(), emitter.emitterDuration(),
                        emitter.particlesExact(), emitter.particles(), size.at(0), size.at(1), emitter.emitScale(),
                        emitter.sizeVariance(), alpha.at(0), alpha.at(1), speed.at(0), speed.at(1),
                        emitter.speedVariance(), stretch.at(0), stretch.at(1), emitter.spread(),
                        emitter.tint() == null ? "none" : java.util.Arrays.toString(emitter.tint()), emitter.gain(),
                        impact.countLive(e)));
            }
            note(f("AC2 particles in all %d; live at +0 ms %d: equal %b", total, impact.countLive(),
                    total == impact.countLive()));
            // AC4: the one scale, and one dust puff's drawn width at +0 and +100 ms.
            note(f("AC4 one scale: PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.1f / 10.87 = %.4f px per world unit "
                    + "(unverified); nothing else scales the file's sizes, speeds or lifetimes", Player.PIXELS_PER_UNIT, K));
            int dust = 1;
            ParticleFile.Emitter dustEmitter = played.get(dust);
            ParticlePlayer.Particle puff = null;
            for (ParticlePlayer.Particle particle : impact.getParticles()) {
                if (particle.emitter() == dust && puff == null) {
                    puff = particle;
                }
            }
            if (puff != null) {
                impact.setAge(0);
                double at0 = impact.size(puff);
                impact.setAge(6);
                double at100 = impact.size(puff);
                double curve100 = dustEmitter.curve("size", 0).at(6 * DT / puff.life());
                note(f("AC4 one dust puff (ground_slam.pet #3, its own size offset %+.2f units, life %.3f s): at +0 ms "
                                + "%.1f px = (%.3f + %.2f) x %.4f; at +100 ms %.1f px = (%.3f + %.2f) x %.4f (the curve at "
                                + "share %.3f); without the offset: %.1f and %.1f px", puff.sizeOffset(), puff.life(), at0,
                        dustEmitter.curve("size", 0).at(0), puff.sizeOffset(), K, at100, curve100, puff.sizeOffset(), K,
                        6 * DT / puff.life(), dustEmitter.curve("size", 0).at(0) * K, curve100 * K));
                impact.setAge(0);
            }
            note("AC4 removed from GroundSlamArt: EFFECT_SCALE 1.4 (for the particles), DUST_LIFE_SCALE 1.8, "
                    + "RING_LIFE_SCALE 1.4, DUST_HOLD {1, 0.97, 0.9, 0.72, 0.45, 0.2, 0}, WAVE_GLOW 1.2, "
                    + "RING_PUFFS 8, BURST_PUFFS 8, SPECK_SHEETS 5, RING_EMIT_UPDATES 6, SPINE_BURST_SECONDS 0.25, "
                    + "WAVE_UPDATES 12, STRETCH_STEPS, DUST_BASE 96, DIRECTIONS (now ParticlePlayer's), and the arrays "
                    + "now read from the file: WAVE_ALPHA, WAVE_SIZE, WAVE_STRETCH, WAVE_TINT (its x 0.2919 is now "
                    + "WAVE_GAIN, flash1.mat's Multiplier), DUST_SPEED, SPECK_ALPHA, SPECK_SPEED, SPECK_SIZE, SPECK_CONE, SPECK_SECONDS, "
                    + "SPECK_EMIT_SCALE, SPECK_TINT, BURST_CONE, BURST_SIZE, BURST_SIZE_VARIANCE, BURST_STRETCH, "
                    + "BURST_SECONDS, RING_SIZE, RING_SIZE_VARIANCE, RING_SECONDS, RING_SPEED; the speck picture's "
                    + "x2.5 colour and x2 alpha");
            ParticleFile.Emitter wave = played.get(0);
            note(f("AC4 the wave (wave.pet #0, AdditiveBlend): the file's tint %s x WAVE_GAIN %.4f (flash1.mat's "
                            + "Col_RGB_Mult \"Multiplier\", read from C:/Projects/poe-extract/out/t02/groundslam/raw/art/"
                            + "particles/ground_slam_2/flash1.mat; the exporter does not read it, so it is a logged constant "
                            + "and the exported file is untouched) = light (%.3f, %.3f, %.3f) x the texture, added to the "
                            + "ground: drawn as a picture worked out over WAVE_GROUND (%d, %d, %d), the sand measured on "
                            + "screen (see the sand line below), so over the sand it gives min(1, sand + light), the game's "
                            + "sum. WAVE_COLOUR and WAVE_OPACITY are gone (no colour chosen by eye for the wave any more)",
                    java.util.Arrays.toString(wave.tint()), GroundSlamArt.WAVE_GAIN,
                    wave.tint()[0] * GroundSlamArt.WAVE_GAIN, wave.tint()[1] * GroundSlamArt.WAVE_GAIN,
                    wave.tint()[2] * GroundSlamArt.WAVE_GAIN, GroundSlamArt.WAVE_GROUND.getRed(),
                    GroundSlamArt.WAVE_GROUND.getGreen(), GroundSlamArt.WAVE_GROUND.getBlue()));
            note(f("AC4 kept, eye-tuned colour: DUST_TINT = %s on Dirt_Charge (ground_slam.pet #3 and the ring), from "
                            + "YouTube EQYAeIBkVTA 3:43.3 (f044: about (125, 95, 65) on the texture's grey of 200); the file "
                            + "gives Dirt_Charge.mat no tint (%s): the game lights it from the scene", java.util.Arrays
                            .toString(GroundSlamArt.DUST_TINT),
                    played.get(1).tint() == null ? "none read" : java.util.Arrays.toString(played.get(1).tint())));
            note(f("AC4 kept, eye-tuned opacity: DUST_GAIN = %.1f on ground_slam.pet #3's Dirt_Charge pictures only (their "
                            + "alpha x %.1f, up to full; the ring keeps the texture's alpha): on f044 (+100 ms) the game's dust hides the ground; with the texture's own alpha "
                            + "times the file's alpha curve (1, 0.68, 0.45, 0.29, ...) the cone was all but gone on the "
                            + "sand at +150 ms (tried in this attempt: dropping it makes the slam unreadable); the file's "
                            + "Dirt_Charge.mat has SmoothStep (steepness 0.174), MuddleTex and Emissive_Mult 0.1 graphs "
                            + "that thicken and light it, which the player does not copy",
                    GroundSlamArt.DUST_GAIN, GroundSlamArt.DUST_GAIN));
            note(f("AC4 the specks (ground_slam.pet #4) use the file's tint %s as it is, brightness as alpha",
                    java.util.Arrays.toString(played.get(2).tint())));
            note("AC4 drawing choices of the player (not numbers of the effect): a particle's picture is centred on it "
                    + "(the file's offset 0 0; flash2's fan of rays starts at the texture's centre), except "
                    + "ground_slam.pet #3's Dirt_Charge, hung from its foot (the plume rises from the texture's bottom "
                    + "edge, so turned along its flight it starts at the particle and goes forward; unverified); flip_y "
                    + "is not applied to pictures turned along their flight (rotation_lock Velocity: it pointed half the "
                    + "dust cone backward), flip_x is; rotation_lock Random picks one of 24 turns (8 made the ring a "
                    + "regular star); a flat size curve (the ring) is drawn from prepared sizes 4 % apart (within 2 %); "
                    + "in a layer the additive emitters (the wave) are drawn over the others; the dust thrown along the "
                    + "spines is #3 (FaceCamera), so it is drawn over the creatures like #3 at the impact");
            note(f("AC4 the spines stay the project's drawing: SPINE_REACH %.2f (they end at %.2f x the wedge's radius, "
                            + "the hit area; before it was 1.4, matched to the old dust drawn x1.4: without that factor "
                            + "the spines outgrew the dust and hid it; the file's dust is thrown past them, see AC5), "
                            + "SPINE_WIDTH (32 px x SPINE_REACH), SPINE_SPREAD_DEGREES 42, FRONT_UPDATES 4, "
                            + "RUBBLE_UPDATES 45 and their colours; drawn under the ring and the wave, and the thrown dust "
                            + "over them; the dust along them is ground_slam.pet #3 played at each spine "
                            + "(Particle_burst.pet is not in the exported file)", GroundSlamArt.SPINE_REACH,
                    GroundSlamArt.SPINE_REACH));
        }

        // AC3: 100 slams played headless, update by update: each emitter's mean age at death against its
        // lifetime, and its mean size at birth and on its last live update against the size curve.
        private void lifetimes() {
            ParticlePlayer player = GroundSlamArt.get().getPlayer();
            java.util.List<ParticleFile.Emitter> played = player.getEmitters();
            int emitters = played.size();
            double[] deathSum = new double[emitters];
            double[] deathMin = new double[emitters];
            double[] deathMax = new double[emitters];
            double[] birthSize = new double[emitters];
            double[] lastSize = new double[emitters];
            double[] lastShare = new double[emitters];
            int[] count = new int[emitters];
            java.util.Arrays.fill(deathMin, Double.MAX_VALUE);
            for (int s = 0; s < 100; s++) {
                ParticlePlayer.Effect impact = GroundSlamArt.get().startSeeded(0, 0, 0, 230, 1000 + s).getImpact();
                java.util.List<ParticlePlayer.Particle> particles = impact.getParticles();
                double[] last = new double[particles.size()];
                double[] lastAt = new double[particles.size()];
                boolean[] dead = new boolean[particles.size()];
                for (int age = 0; age <= impact.getLife() + 1; age++) {
                    impact.setAge(age);
                    for (int i = 0; i < particles.size(); i++) {
                        ParticlePlayer.Particle particle = particles.get(i);
                        int e = particle.emitter();
                        if (dead[i]) {
                            continue;
                        }
                        if (impact.isLive(particle)) {
                            if (age == 0) {
                                birthSize[e] += impact.size(particle) / K;
                            }
                            last[i] = impact.size(particle) / K;
                            lastAt[i] = impact.share(particle);
                        } else {
                            dead[i] = true;
                            double seconds = age * DT;
                            deathSum[e] += seconds;
                            deathMin[e] = Math.min(deathMin[e], seconds);
                            deathMax[e] = Math.max(deathMax[e], seconds);
                            lastSize[e] += last[i];
                            lastShare[e] += lastAt[i];
                            count[e]++;
                        }
                    }
                }
            }
            for (int e = 0; e < emitters; e++) {
                ParticleFile.Emitter emitter = played.get(e);
                double meanDeath = deathSum[e] / count[e];
                double life = emitter.lifetime();
                double variance = emitter.lifetimeVariance();
                ParticleFile.Curve size = emitter.curve("size", 0);
                double born = birthSize[e] / count[e];
                double end = lastSize[e] / count[e];
                double endShare = lastShare[e] / count[e];
                double wantBorn = size.at(0) * emitter.emitScale();
                double wantEnd = size.at(1) * emitter.emitScale();
                note(f("AC3 %s: %d particles over 100 slams; lifetime %.3f s, lifetime_variance %.2f read as a share of "
                                + "the lifetime (unverified): uniform %.3f-%.3f s, mean %.3f s; ages at death %.3f-%.3f s, mean "
                                + "%.4f s (%+.1f ms off %.3f; within one update, 16.7 ms = %b; a particle dies on the first "
                                + "update past its life, half an update late on average)",
                        emitter.name(), count[e], life, variance, life * (1 - variance), life * (1 + variance), life,
                        deathMin[e], deathMax[e], meanDeath, (meanDeath - life) * 1000, life,
                        Math.abs(meanDeath - life) <= DT));
                note(f("AC3 %s sizes (world units): mean at birth %.2f, curve x emit_scale %.2f (%.2f %%, within 5 %% = %b); "
                                + "mean on the last live update %.2f at share %.3f, curve at 1 x emit_scale %.2f (%.2f %%, "
                                + "within 5 %% = %b); size_variance +-%.2f averages out", emitter.name(), born, wantBorn,
                        pct(born, wantBorn), Math.abs(pct(born, wantBorn)) <= 5, end, endShare, wantEnd,
                        pct(end, wantEnd), Math.abs(pct(end, wantEnd)) <= 5, emitter.sizeVariance()));
            }
        }

        private static double pct(double ours, double want) {
            return want == 0 ? 0 : (ours - want) / want * 100;
        }

        // For the reviewers: each played emitter drawn alone (and the four together) on plain sand colour at +0, +67,
        // +150 and +250 ms, the feet at the left of each cell, aimed right; no spines. Saved as slam_layers.png.
        private void layerSheet() {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            ParticlePlayer player = GroundSlamArt.get().getPlayer();
            int emitters = player.getEmitters().size();
            int cell = 420;
            int[] ages = {0, 4, 9, 15};
            java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(cell * (emitters + 1), cell * ages.length
                    + 30, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = sheet.createGraphics();
            g.setColor(GroundSlamArt.WAVE_GROUND);
            g.fillRect(0, 0, sheet.getWidth(), sheet.getHeight());
            Engine.Canvas canvas = new Engine.Canvas(g, sheet);
            g.setColor(java.awt.Color.BLACK);
            for (int e = 0; e <= emitters; e++) {
                g.drawString(e < emitters ? player.getEmitters().get(e).name() : "all four", e * cell + 8, 18);
            }
            for (int row = 0; row < ages.length; row++) {
                for (int e = 0; e <= emitters; e++) {
                    int x0 = e * cell;
                    int y0 = 30 + row * cell;
                    ParticlePlayer.Effect effect = GroundSlamArt.get().startSeeded(x0 + 120 - GroundSlamArt.IMPACT_AHEAD,
                            y0 + cell / 2.0, 0, 230, 87).getImpact();
                    effect.setAge(ages[row]);
                    g.setClip(x0, y0, cell, cell);
                    if (e < emitters) {
                        player.drawEmitter(canvas, effect, e);
                    } else {
                        player.drawGround(canvas, effect);
                        player.drawAir(canvas, effect);
                    }
                    g.setClip(null);
                    g.setColor(java.awt.Color.BLACK);
                    g.drawRect(x0, y0, cell - 1, cell - 1);
                    g.drawString(f("+%.0f ms", ages[row] * 1000 / 60.0), x0 + 8, y0 + 16);
                    g.fillOval(x0 + 120 - 3, y0 + cell / 2 - 3, 6, 6);
                }
            }
            g.dispose();
            try {
                javax.imageio.ImageIO.write(sheet, "png", new java.io.File(folder, "slam_layers.png"));
                note("slam_layers.png: each played emitter alone and the four together on a sand colour at +0, +67, +150 "
                        + "and +250 ms (rows), the impact point dotted, aimed right, seed 87, no spines");
            } catch (java.io.IOException ex) {
                note("slam_layers.png not written: " + ex.getMessage() + "  <-- WRONG");
            }
        }

        // AC6: two slams with the same seed, particle positions at +100 ms.
        private void sameSeed() {
            ParticlePlayer.Effect first = GroundSlamArt.get().startSeeded(500, 500, 0.4, 230, 4242).getImpact();
            ParticlePlayer.Effect second = GroundSlamArt.get().startSeeded(500, 500, 0.4, 230, 4242).getImpact();
            first.setAge(6);
            second.setAge(6);
            int sampled = Math.min(32, Math.min(first.getParticles().size(), second.getParticles().size()));
            int equal = 0;
            for (int i = 0; i < sampled; i++) {
                double[] a = first.position(first.getParticles().get(i));
                double[] b = second.position(second.getParticles().get(i));
                equal += a[0] == b[0] && a[1] == b[1] && first.size(first.getParticles().get(i))
                        == second.size(second.getParticles().get(i)) ? 1 : 0;
            }
            double[] p0 = first.position(first.getParticles().get(1));
            note(f("AC6 two slams with seed 4242 at +100 ms: %d of %d sampled particles at the same position and size "
                    + "(e.g. the first dust puff at %.3f, %.3f): all equal = %b", equal, sampled, p0[0], p0[1],
                    equal == sampled));
        }

        // AC7: the damage path is the one of spec 082.
        private void damage(double lifeBefore) {
            PlayerCombat.Slammed entry = null;
            if (seen != null) {
                for (PlayerCombat.Slammed slammed : seen) {
                    if (slammed.monster() == drowned) {
                        entry = slammed;
                    }
                }
            }
            SkillStats stats = slamStats();
            double radius = PlayerCombat.slamRadius(stats);
            note(f("AC7 wedge radius %.0f px (spec 082: 230 px), half angle 40 degrees; Drowned %.1f px in front: hit = "
                            + "%b%s, damage taken %.2f (life %.2f -> %.2f), stunned (flinching) at the slam = %b",
                    radius, entry == null ? 0 : entry.distance(), entry != null && entry.hit() != null,
                    entry == null || entry.hit() == null ? "" : f(" (rolled %.2f x %.3f close-target multiplier = %.2f)",
                            entry.rolled().total(), stats.closeTargetMultiplier(entry.distance(), radius),
                            entry.hit().total()), lifeBefore - drowned.getLife(), lifeBefore, drowned.getLife(), flinched));
        }

        // The effect alone on the sand: the Drowned taken away, a slam started on open ground beside the player,
        // aimed away from it, shot 9 updates (+150 ms) later.
        private void startAlone() {
            zone.getInstance().removeMonstersNowIf(monster -> monster == drowned);
            player.respawn(standX, standY);
            // Above and right of the player, aimed up: open sand on this part of the Strand, away from the Dying
            // Exile (up-left) and the water (right).
            double[][] spots = {{180, -200, -Math.PI / 2}, {-180, -200, -Math.PI / 2}, {250, -180, -Math.PI / 4},
                    {-250, 180, 3 * Math.PI / 4}, {-450, 0, -Math.PI / 2}, {450, 0, -Math.PI / 2}};
            double[] chosen = spots[0];
            for (double[] spot : spots) {
                double x = standX + spot[0];
                double y = standY + spot[1];
                if (zone.isOpenGround(x, y) && zone.isOpenGround(x + Math.cos(spot[2]) * 250, y + Math.sin(spot[2]) * 250)) {
                    chosen = spot;
                    break;
                }
            }
            double radius = PlayerCombat.slamRadius(slamStats());
            zone.getEffects().addSlam(standX + chosen[0], standY + chosen[1], radius, chosen[2], Math.toRadians(40));
            alone = zone.getEffects().getLastSlam();
            aloneAt = updates;
            note(f("slam_alone: a slam effect started %.0f, %.0f px from the player's feet, aimed at %.0f degrees, no "
                    + "monster near; shot at +150 ms", chosen[0], chosen[1], Math.toDegrees(chosen[2])));
            sandColour(chosen);
        }

        // The sand's colour on screen where the lone slam lands, from sand_before.png (the same view a few updates
        // before, nothing there yet): the ground the wave's added light is worked out over
        // (GroundSlamArt.WAVE_GROUND). The camera keeps the feet at the screen's centre.
        private void sandColour(double[] spot) {
            String folder = System.getProperty("capture.dir");
            java.io.File file = folder == null ? null : new java.io.File(folder, "sand_before.png");
            if (file == null || !file.isFile()) {
                note("sand_before.png not found: the sand's colour not measured");
                return;
            }
            try {
                java.awt.image.BufferedImage shot = javax.imageio.ImageIO.read(file);
                int cx = (int) Math.round(shot.getWidth() / 2.0 + spot[0]);
                int cy = (int) Math.round(shot.getHeight() / 2.0 + spot[1]);
                long r = 0;
                long g = 0;
                long b = 0;
                int n = 0;
                for (int y = cy - 60; y < cy + 60; y++) {
                    for (int x = cx - 60; x < cx + 60; x++) {
                        if (x < 0 || y < 0 || x >= shot.getWidth() || y >= shot.getHeight()) {
                            continue;
                        }
                        int rgb = shot.getRGB(x, y);
                        r += (rgb >> 16) & 255;
                        g += (rgb >> 8) & 255;
                        b += rgb & 255;
                        n++;
                    }
                }
                java.awt.Color used = GroundSlamArt.WAVE_GROUND;
                note(f("AC4 the sand's colour on screen round the lone slam's spot (sand_before.png, %d x %d px box at "
                                + "%d, %d): mean (%.0f, %.0f, %.0f); WAVE_GROUND used (%d, %d, %d)", 120, 120, cx, cy,
                        r / (double) n, g / (double) n, b / (double) n, used.getRed(), used.getGreen(), used.getBlue()));
            } catch (java.io.IOException ex) {
                note("sand_before.png not read: " + ex.getMessage());
            }
        }
    }
}
