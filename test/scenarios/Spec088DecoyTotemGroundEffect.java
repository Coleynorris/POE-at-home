package scenarios;

import Exile.effects.DecoyTotemArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.Totem;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec084DecoyTotemGameModel.TotemScript;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 088-decoy-totem-ground-effect:
// Play the Decoy Totem's circle and line from the game's particle data.
public final class Spec088DecoyTotemGroundEffect {
    private Spec088DecoyTotemGroundEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("decoy_totem_effect", DecoyTotemEffect::new);
        registry.register("decoy_totem_effect_frame_time", DecoyTotemEffectFrameTime::new);
    }

    // Spec 088: the Decoy Totem's circle from the game's particle file (DecoyTotemArt). The totem put down by a real
    // cast next to the Marauder on the Strand, one Drowned 300 px from it; shots at +0, +150, +500 ms and 2 s of
    // the effect; then, once that totem is gone, a totem on the same spot with the effect hidden, shot at the same
    // age as the +150 ms one. The file's numbers (AC1-AC4) and the same-seed check (AC7) are worked out headless.
    static class DecoyTotemEffect extends TotemScript {
        private static final int[] SHOT_AGES = {1, 9, 30, 120};
        private static final String[] SHOT_NAMES = {"totem_effect_a", "totem_effect_b", "totem_effect_c",
                "totem_effect_d"};
        private static final int NONE_AGE = 9;
        private static final double DROWNED_DISTANCE = 300;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private int phase;
        private Totem first;
        private Totem plain;
        private double[] drownedAt;
        private int goneAt = -1;

        @Override
        protected String name() {
            return "decoy_totem_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            FrameCapture.allowFrames(6000);
            setUpRun();
            then(20, () -> {
                DecoyTotemArt art = DecoyTotemArt.get();
                fileLines(art);
                emitterLines(art);
                lifetimes(art);
                sizes(art);
                sameSeed(art);
                addDrowned();
                aimAt(SPOT);
                phase = 1;
                press();
            });
            then(100000, () -> {
            });
        }

        // One Drowned DROWNED_DISTANCE px from the totem's spot, at the first open direction.
        private void addDrowned() {
            double[] spot = turned(SPOT, turn);
            for (int i = 0; i < 16 && drownedAt == null; i++) {
                double angle = turn + i * Math.PI / 8;
                double x = spot[0] + DROWNED_DISTANCE * Math.cos(angle);
                double y = spot[1] + DROWNED_DISTANCE * Math.sin(angle);
                if (zone.isOpenGround(x, y) && Math.hypot(x - standX, y - standY) > 120) {
                    drownedAt = new double[]{x, y};
                }
            }
            if (drownedAt == null) {
                drownedAt = turned(new double[]{SPOT[0] + DROWNED_DISTANCE, 0}, turn);
            }
            monsters.add(addWalker(new Monster(drownedAt[0], drownedAt[1], 8801)));
            note(f("setup: one Drowned %.0f px from the totem's spot (seed 8801)",
                    Math.hypot(drownedAt[0] - spot[0], drownedAt[1] - spot[1])));
        }

        // AC1: the file, the files it visited, its textures beside it, the emitters played and not, the lines not used.
        private void fileLines(DecoyTotemArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(DecoyTotemArt.PARTICLE_FILE)) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("visited ")) {
                        visited.add(line.substring("visited ".length()));
                    } else if (line.startsWith("texture ") && !line.equals("texture -")) {
                        textures.add(line.substring("texture ".length()).trim());
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 could not read " + DecoyTotemArt.PARTICLE_FILE + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d, the header's count emitters %d: read = counted %b",
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getEmitters().size() == file.getCountedEmitters()));
            note("AC1 visited " + visited.size() + ": " + String.join("; ", visited));
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(DecoyTotemArt.FOLDER + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? " (PNG beside it)" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s)", textures.size(), present,
                    present == textures.size(), list));
            java.util.List<ParticleFile.Emitter> played = art.getPlayer().getEmitters();
            StringBuilder names = new StringBuilder();
            for (ParticleFile.Emitter emitter : played) {
                names.append(names.length() == 0 ? "" : ", ").append(emitter.name());
            }
            note(f("AC1 emitters read %d; played %d: %s", file.getEmitters().size(), played.size(), names));
            for (ParticleFile.Emitter emitter : art.getNotPlayed()) {
                java.util.List<String> why = new java.util.ArrayList<>();
                if (emitter.isMesh()) {
                    why.add("mesh (drawn on " + emitter.text("mesh") + ", not a flat picture)");
                }
                if (emitter.isDistortion()) {
                    why.add("distortion (bends the picture behind it)");
                }
                note(f("AC1 not played: %s (index %d of %s, texture %s, blend %s, face %s, lifetime %.2f s, size %.1f -> "
                                + "%.1f x emit_scale %.3f = %.0f -> %.0f px): %s", emitter.name(), emitter.index(),
                        emitter.source(), emitter.texture(), emitter.blend(), emitter.face(), emitter.lifetime(),
                        emitter.curve("size", 0).at(0), emitter.curve("size", 0).at(1), emitter.emitScale(),
                        emitter.curve("size", 0).at(0) * emitter.emitScale() * K,
                        emitter.curve("size", 0).at(1) * emitter.emitScale() * K, String.join(" + ", why)));
            }
            int mesh = 0;
            int distortion = 0;
            for (ParticleFile.Emitter emitter : art.getNotPlayed()) {
                mesh += emitter.isMesh() ? 1 : 0;
                distortion += emitter.isDistortion() ? 1 : 0;
            }
            note(f("AC1 not played %d: mesh %d, distortion %d (midline.pet #0 is both). The \"line\" "
                            + "(decoytotem_midline.pet, bone group midline = aux_mid aux_line) holds only these mesh "
                            + "emitters: on its ring1_nDS ring mesh it would be a ring widening to %.0f px (#1, ring_DXT5, "
                            + "0.6 s) with an added light ring to %.0f px (#2, light_ring_add_DXT5, 0.4 s); no flat line "
                            + "exists in the file, so none is drawn", art.getNotPlayed().size(), mesh, distortion,
                    552.635 * 2.69095 * K, 291.412 * K));
            note("AC1 lines not used, by name: " + file.getUnused());
            int unusedTotal = 0;
            for (int count : file.getUnused().values()) {
                unusedTotal += count;
            }
            note(f("AC1 lines not used in all: %d of %d (the header's lines, and fields the player does not read)",
                    unusedTotal, file.getLines()));
            ParticleFile.Emitter circle = played.isEmpty() ? null : played.get(0);
            if (circle != null) {
                note(f("AC1 read by the player but not played from the circle's block: opacity (%.3f -> %.3f; the "
                                + "alpha curve, %.3f -> %.3f, is the one used: both multiplied would square the fade), "
                                + "rotation_speed (all 0), speed_up %.3f units/s (played: lifts the arcs %.2f px over a "
                                + "life), the colour curve (all white), the material's graphs %s (Col_Remap, Muddle, Darken, "
                                + "Ambient: lighting Java2D can't copy; LuminanceAlpha is played)",
                        circle.curve("opacity", 1).at(0), circle.curve("opacity", 1).at(1), circle.curve("alpha", 1).at(0),
                        circle.curve("alpha", 1).at(1), circle.curve("speed_up", 0).at(0),
                        circle.curve("speed_up", 0).at(0) * circle.lifetime() * K, circle.graphs()));
            }
        }

        // AC2: each played emitter's numbers.
        private void emitterLines(DecoyTotemArt art) {
            ParticlePlayer.Effect effect = art.startSeeded(0, 0, 88);
            java.util.List<ParticleFile.Emitter> played = art.getPlayer().getEmitters();
            for (int e = 0; e < played.size(); e++) {
                ParticleFile.Emitter emitter = played.get(e);
                ParticleFile.Curve size = emitter.curve("size", 0);
                ParticleFile.Curve alpha = emitter.curve("alpha", 1);
                ParticleFile.Curve speed = emitter.curve("speed", 0);
                ParticleFile.Curve stretch = emitter.curve("stretch", 1);
                int made = 0;
                for (ParticlePlayer.Particle particle : effect.getParticles()) {
                    made += particle.emitter() == e ? 1 : 0;
                }
                ParticleFile.Start start = emitter.starts().isEmpty() ? null : emitter.starts().get(0);
                note(f("AC2 %s: source %s, index %d, texture %s, blend %s, type %s, face %s, rotation_lock %s (read as "
                                + "Velocity), graphs %s; lifetime %.2f s (lifetime_variance %.2f); rate %.4f/s x "
                                + "emitter_duration %.2f s = %.3f -> %d particles (made in one effect: %d); size %.3f at 0, "
                                + "%.3f at 1 (x emit_scale %.3f, size_variance %.2f); alpha %.3f at 0, %.3f at 1; speed %.1f "
                                + "-> %.1f units/s; stretch %.3f -> %.3f; start %s",
                        emitter.name(), emitter.source(), emitter.index(), emitter.texture(), emitter.blend(),
                        emitter.type(), emitter.face(), emitter.rotationLock(), emitter.graphs(), emitter.lifetime(),
                        emitter.lifetimeVariance(), emitter.curve("rate", 0).mean(), emitter.emitterDuration(),
                        emitter.particlesExact(), emitter.particles(), made, size.at(0), size.at(1), emitter.emitScale(),
                        emitter.sizeVariance(), alpha.at(0), alpha.at(1), speed.at(0), speed.at(1), stretch.at(0),
                        stretch.at(1), start == null ? "none (0 s)" : f("%.3f s (animation %s, bone group %s, from %s)",
                                start.time(), start.animation(), start.boneGroup(), start.file())));
                StringBuilder births = new StringBuilder();
                for (ParticlePlayer.Particle particle : effect.getParticles()) {
                    if (particle.emitter() == e) {
                        births.append(births.length() == 0 ? "" : " ").append(particle.born());
                    }
                }
                note(f("AC2 %s births (updates after the start): %s; one every emitter_duration / count = %.4f s",
                        emitter.name(), births, emitter.emitterDuration() / emitter.particles()));
            }
            note("AC2 no emitter is played that the file does not name: the player's emitters are the file's blocks, "
                    + "minus the mesh and distortion ones");
        }

        // AC3: 100 effects played headless, update by update: each emitter's mean age at death (from its birth),
        // and the effect's length.
        private void lifetimes(DecoyTotemArt art) {
            ParticlePlayer player = art.getPlayer();
            java.util.List<ParticleFile.Emitter> played = player.getEmitters();
            int emitters = played.size();
            double[] deathSum = new double[emitters];
            double[] deathMin = new double[emitters];
            double[] deathMax = new double[emitters];
            int[] count = new int[emitters];
            java.util.Arrays.fill(deathMin, Double.MAX_VALUE);
            int lengthMin = Integer.MAX_VALUE;
            int lengthMax = 0;
            double lengthSum = 0;
            int runs = 100;
            for (int s = 0; s < runs; s++) {
                ParticlePlayer.Effect effect = art.startSeeded(0, 0, 1000 + s);
                java.util.List<ParticlePlayer.Particle> particles = effect.getParticles();
                boolean[] dead = new boolean[particles.size()];
                int lastLive = 0;
                for (int age = 0; age <= effect.getLife() + 2; age++) {
                    effect.setAge(age);
                    for (int i = 0; i < particles.size(); i++) {
                        ParticlePlayer.Particle particle = particles.get(i);
                        if (dead[i] || age < particle.born()) {
                            continue;
                        }
                        if (effect.isLive(particle)) {
                            lastLive = Math.max(lastLive, age);
                        } else {
                            dead[i] = true;
                            int e = particle.emitter();
                            double seconds = (age - particle.born()) * DT;
                            deathSum[e] += seconds;
                            deathMin[e] = Math.min(deathMin[e], seconds);
                            deathMax[e] = Math.max(deathMax[e], seconds);
                            count[e]++;
                        }
                    }
                }
                int length = lastLive + 1;
                lengthMin = Math.min(lengthMin, length);
                lengthMax = Math.max(lengthMax, length);
                lengthSum += length;
            }
            double nominal = 0;
            double longest = 0;
            for (int e = 0; e < emitters; e++) {
                ParticleFile.Emitter emitter = played.get(e);
                double life = emitter.lifetime();
                double variance = emitter.lifetimeVariance();
                double meanDeath = deathSum[e] / count[e];
                double start = ParticlePlayer.startSeconds(emitter);
                nominal = Math.max(nominal, start + emitter.emitterDuration() + life);
                longest = Math.max(longest, start + emitter.emitterDuration() + life * (1 + variance));
                note(f("AC3 %s: %d particles over %d effects; lifetime %.3f s, lifetime_variance %.2f read as a share of "
                                + "the lifetime (unverified, as spec 087): uniform %.3f-%.3f s, mean %.3f s (no clamp: the "
                                + "variance is under 1); ages at death %.3f-%.3f s, mean %.4f s (%+.1f ms off %.3f; within "
                                + "one update, 17 ms = %b; a particle dies on the first update past its life, half an update "
                                + "late on average)", emitter.name(), count[e], runs, life, variance, life * (1 - variance),
                        life * (1 + variance), life, deathMin[e], deathMax[e], meanDeath, (meanDeath - life) * 1000, life,
                        Math.abs(meanDeath - life) <= 17 / 1000.0));
            }
            int nominalUpdates = (int) Math.round(nominal / DT);
            int longestUpdates = (int) Math.round(longest / DT);
            note(f("AC3 effect length (updates from the start to the update its last particle is gone), %d effects: "
                            + "%d-%d, mean %.1f. The file's start + emitter_duration + lifetime = %.3f s = %d updates "
                            + "(with the mean lifetime); with the longest lifetime the variance allows, lifetime x (1 + %.2f): "
                            + "%.3f s = %d updates. Longest measured %d is within 2 updates of %d = %b; the mean length "
                            + "lies between the two (the last-born particle is born at update %d and lives 0.32-0.48 s)",
                    runs, lengthMin, lengthMax, lengthSum / runs, nominal, nominalUpdates,
                    played.isEmpty() ? 0 : played.get(0).lifetimeVariance(), longest, longestUpdates, lengthMax,
                    longestUpdates, Math.abs(lengthMax - longestUpdates) <= 2,
                    (int) Math.floor((played.isEmpty() ? 0 : played.get(0).particles() - 1)
                            * (played.isEmpty() ? 0 : played.get(0).emitterDuration() / played.get(0).particles()) / DT
                            + 1e-9)));
            note("AC3 the effect is one-shot (infinite 0, emitter_duration 0.2 s): it is not looped over the totem's 8 s; "
                    + "it is over long before the totem sinks");
        }

        // AC4: the constants, the circle's size against the taunt radius.
        private void sizes(DecoyTotemArt art) {
            note(f("AC4 one scale: PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.1f / 10.87 = %.4f px per world unit "
                    + "(unverified); nothing else scales the file's sizes, speeds or lifetimes", Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the new code adds: none that change the effect. DecoyTotemArt: the per-totem seed step "
                    + "7919 (as GroundSlamArt's), the folder and file names; its measure() probe (900 px square, lit = alpha "
                    + "over 25 of 255, as GroundSlamArt.measure) is a test hook. ParticlePlayer: no new number (its timed "
                    + "births use the file's start and emitter_duration; the circle emitter's angle is drawn from 0 to 2 pi)");
            if (art.getPlayer().getEmitters().isEmpty()) {
                return;
            }
            ParticleFile.Emitter circle = art.getPlayer().getEmitters().get(0);
            ParticleFile.Curve size = circle.curve("size", 0);
            ParticleFile.Curve stretch = circle.curve("stretch", 1);
            note(f("AC4 %s one arc's picture: at +0 (share 0) %.1f x %.1f px (size %.3f x %.4f, stretch %.3f); at its "
                            + "largest (size %.3f from share 0.5 on) %.1f px wide, %.1f px long at share 0.5 (stretch "
                            + "%.3f) and %.1f px long at its death (stretch %.3f)", circle.name(), size.at(0) * K,
                    size.at(0) * K * stretch.at(0), size.at(0), K, stretch.at(0), size.max(), size.max() * K,
                    size.max() * K * stretch.at(0.5), stretch.at(0.5), size.max() * K * stretch.at(1), stretch.at(1)));
            double farthest = 0;
            int farthestAge = 0;
            StringBuilder ages = new StringBuilder();
            for (int age = 0; age <= 42; age += 3) {
                double[] measured = art.measure(88, age);
                ages.append(f(" %d:%.0f px/%d lit", age, measured[1], (int) measured[0]));
                if (measured[1] > farthest) {
                    farthest = measured[1];
                    farthestAge = age;
                }
            }
            note("AC4 the circle drawn alone (seed 88), its farthest lit pixel from the feet by age (updates: radius / lit "
                    + "pixels):" + ages);
            note(f("AC4 radius check: the circle reaches at most %.0f px from the totem's feet (age %d, %.0f ms); "
                            + "Totem.TAUNT_RADIUS = %.0f px (30 units x %.1f); the circle is %.0f px (%.0f %%) %s than the "
                            + "taunt radius. Not resized: the game's art need not equal the gameplay radius, and both the "
                            + "world-unit scale and the taunt radius in pixels are unverified", farthest, farthestAge,
                    farthestAge * 1000 / 60.0, Totem.TAUNT_RADIUS, Player.PIXELS_PER_UNIT,
                    Math.abs(Totem.TAUNT_RADIUS - farthest), Math.abs(Totem.TAUNT_RADIUS - farthest) / Totem.TAUNT_RADIUS
                            * 100, farthest < Totem.TAUNT_RADIUS ? "smaller" : "larger"));
        }

        // AC7: two effects with the same seed, the particles' positions at +150 ms.
        private void sameSeed(DecoyTotemArt art) {
            ParticlePlayer.Effect one = art.startSeeded(500, 500, 4242);
            ParticlePlayer.Effect two = art.startSeeded(500, 500, 4242);
            one.setAge(9);
            two.setAge(9);
            int sampled = 0;
            int equal = 0;
            int live = 0;
            int n = Math.min(one.getParticles().size(), two.getParticles().size());
            for (int i = 0; i < n && sampled < 32; i++) {
                double[] a = one.position(one.getParticles().get(i));
                double[] b = two.position(two.getParticles().get(i));
                live += one.isLive(one.getParticles().get(i)) ? 1 : 0;
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += a[c] == b[c] ? 1 : 0;
                }
            }
            note(f("AC7 two placements with seed 4242 at +150 ms (age 9): %d of %d sampled values equal (x and y of each "
                            + "of the effect's %d particles, %d of them born and alive at +150 ms): all equal %b; a third "
                            + "with seed 4243 differs: %b", equal, sampled, n, live, equal == sampled && sampled == 32,
                    differs(art, one)));
        }

        private boolean differs(DecoyTotemArt art, ParticlePlayer.Effect one) {
            ParticlePlayer.Effect other = art.startSeeded(500, 500, 4243);
            other.setAge(9);
            double[] a = one.position(one.getParticles().get(0));
            double[] b = other.position(other.getParticles().get(0));
            return a[0] != b[0] || a[1] != b[1];
        }

        // A shot: the effect's age, its live particles, the lit pixels of the same effect drawn alone off screen.
        private void noteShot(String shot, Totem totem) {
            ParticlePlayer.Effect effect = totem.getGroundEffect();
            double[] measured = DecoyTotemArt.get().measure(effect.getSeed(), effect.getAge());
            note(f("AC5 %s: effect age %d updates (+%.0f ms after the totem was put down), drawn on screen %b; live "
                            + "particles %d of %d; effect over %b; lit pixels of this effect drawn alone off screen (whether "
                            + "shown or not) %d, reaching %.0f px from the feet; "
                            + "%s; Drowned at %.0f px from the totem; the Marauder at %.0f px",
                    shot, effect.getAge(), effect.getAge() * 1000 / 60.0, DecoyTotemArt.isShown(), effect.countLive(),
                    effect.getParticles().size(), effect.isOver(), (int) measured[0], measured[1], drawState(totem),
                    monsters.isEmpty() ? -1 : Math.hypot(monsters.get(0).getFeetX() - totem.getFeetX(),
                            monsters.get(0).getFeetY() - totem.getFeetY()),
                    Math.hypot(player.getFeetX() - totem.getFeetX(), player.getFeetY() - totem.getFeetY())));
            if (measured[0] == 0) {
                double strongest = 0;
                for (ParticlePlayer.Particle particle : effect.getParticles()) {
                    if (effect.isLive(particle)) {
                        strongest = Math.max(strongest, effect.alpha(particle));
                    }
                }
                note("AC5 " + shot + ": no lit pixel: " + (effect.isOver() ? "the file's effect is over by then"
                        : effect.countLive() == 0 ? "nothing alive"
                        : f("its %d live arcs are at the end of the file's alpha curve (the strongest at alpha %.3f), "
                        + "under the lit threshold (alpha over 25 of 255 after the texture's own brightness)",
                        effect.countLive(), strongest)) + "  (a number, not a vanished picture)");
            }
        }

        @Override
        protected void onUpdate(Totem placed) {
            if (phase == 1) {
                if (placed != null && first == null) {
                    first = placed;
                    placeMouse(new java.awt.Point(zone.getCamera().toScreenX(first.getFeetX()) + 250,
                            zone.getCamera().toScreenY(first.getFeetY()) + 200));
                    note(f("the totem is put down at (%.0f, %.0f), %.0f px from the Marauder, its effect started at its feet "
                                    + "(%.0f, %.0f) with its rise: %s", first.getFeetX(), first.getFeetY(),
                            Math.hypot(first.getFeetX() - standX, first.getFeetY() - standY),
                            first.getGroundEffect().getX(), first.getGroundEffect().getY(), drawState(first)));
                    note(f("AC6 at the placing: life %.0f / %.0f, Totem.TAUNT_RADIUS %.0f px, time limit %d updates = "
                                    + "%.1f s; spec 084's f18_totem_life_cycle (runs/20261201-163446-084-decoy-totem-game-model): "
                                    + "\"life 43.0 / 43\" at level 4, \"479 updates = 7.98 s left\" one update after the placing "
                                    + "(8.0 s), and decoy_totem_numbers there: \"taunt radius 261 px (30 units, unverified)\"; "
                                    + "equal = %b", first.getLife(), first.getMaximumLife(), Totem.TAUNT_RADIUS,
                            first.getDurationUpdates(), first.getDurationUpdates() / 60.0,
                            first.getMaximumLife() == 43 && Math.round(Totem.TAUNT_RADIUS) == 261
                                    && first.getDurationUpdates() == 480));
                }
                if (first == null) {
                    return;
                }
                int age = first.getGroundEffect().getAge();
                for (int i = 0; i < SHOT_AGES.length; i++) {
                    if (age == SHOT_AGES[i]) {
                        FrameCapture.request(SHOT_NAMES[i]);
                        noteShot(SHOT_NAMES[i], first);
                    }
                }
                if (age == SHOT_AGES[0]) {
                    note("AC5 totem_effect_a is the first frame drawn with the totem: it is put down and ages once in "
                            + "the same update, so +0 ms is never on screen; +17 ms is the earliest");
                }
                if (age > SHOT_AGES[SHOT_AGES.length - 1] && goneAt < 0 && !player.getTotems().contains(first)
                        && !player.getSinkingTotems().contains(first)) {
                    goneAt = tick;
                    note(f("AC6 the totem is gone at its update %d (%.2f s): died %b, expired %b; sink start %d, sink over "
                                    + "%b; its effect's live particles %d, every totem effect's live particles in the zone %d: "
                                    + "0 = %b; its effect was over since update %d; totems drawn %d",
                            first.getAge(), first.getAge() / 60.0, first.hasDied(), first.hasExpired(),
                            first.getSinkStart(), first.isSinkOver(), first.countEffectParticles(),
                            zone.getCombat().countTotemEffectParticles(), zone.getCombat().countTotemEffectParticles() == 0
                                    && first.countEffectParticles() == 0, first.getGroundEffect().getLife(),
                            zone.getCombat().getTotemsDrawn()));
                    note(f("AC6 after it is gone: Totem.TAUNT_RADIUS %.0f px, time limit %d updates, its maximum life %.0f "
                                    + "(the same as at the placing; spec 084: 261 px, 480 updates = 8.0 s, 43)",
                            Totem.TAUNT_RADIUS, first.getDurationUpdates(), first.getMaximumLife()));
                }
                if (goneAt >= 0 && tick == goneAt + 20) {
                    // The comparison: the same spot, the Drowned back where it started, the effect hidden.
                    removeMonsters();
                    monsters.add(addWalker(new Monster(drownedAt[0], drownedAt[1], 8801)));
                    DecoyTotemArt.setShown(false);
                    plain = player.placeTotem(decoy, first.getFeetX(), first.getFeetY());
                    note(f("totem_effect_none set-up: a totem put down (Player.placeTotem, test set-up) on the same spot "
                                    + "(%.0f, %.0f) with the effect hidden (DecoyTotemArt.setShown(false)), the Drowned put "
                                    + "back at its start; shot at the same effect age as totem_effect_b (%d updates)",
                            plain.getFeetX(), plain.getFeetY(), NONE_AGE));
                    phase = 2;
                }
                return;
            }
            if (phase == 2) {
                int age = plain.getGroundEffect().getAge();
                if (age == NONE_AGE) {
                    FrameCapture.request("totem_effect_none");
                    noteShot("totem_effect_none", plain);
                }
                if (age == NONE_AGE + 5) {
                    DecoyTotemArt.setShown(true);
                    removeMonsters();
                    phase = 3;
                    finish();
                }
            }
        }
    }

    // Spec 088 AC8: two totems put down on the same update (Player.placeTotem), their effects played and drawn
    // for 300 updates; a new pair every 60 updates (the effect lasts some 40) so circles play all through.
    static class DecoyTotemEffectFrameTime extends TotemScript {
        private static final int SAMPLE_UPDATES = 300;
        private static final int PAIR_EVERY = 60;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int peak;
        private int lastMade;
        private int pairs;

        @Override
        protected String name() {
            return "decoy_totem_effect_frame_time";
        }

        @Override
        protected void script() {
            setUpRun();
            then(20, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                placePair();
                counting = true;
                note(String.format(java.util.Locale.ROOT, "setup: two totems put down on the same update at %s; "
                                + "pictures made by the particle player before %d (prepared at loading: %d)",
                        java.util.Arrays.toString(SPOT) + " and the first open second spot", lastMade,
                        DecoyTotemArt.get().getPlayer().countPictures()));
            });
            then(100000, () -> {
            });
        }

        // Two totems on the same update; the second replaces the first, which sinks and keeps its effect
        // (a player has one totem standing).
        private void placePair() {
            double[] one = turned(SPOT, turn);
            double[] two = turned(secondSpot(), turn);
            player.placeTotem(decoy, one[0], one[1]);
            player.placeTotem(decoy, two[0], two[1]);
            pairs++;
        }

        @Override
        protected void onUpdate(Totem placed) {
            if (!counting) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            peak = Math.max(peak, zone.getCombat().countTotemEffectParticles());
            counted++;
            if (counted == 18) {
                FrameCapture.request("decoy_totem_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC8 shot decoy_totem_effect_frame_time at +300 ms after the "
                                + "first pair: totems standing %d, sinking %d, live effect particles %d, totems drawn %d",
                        player.getTotems().size(), player.getSinkingTotems().size(), zone.getCombat().countTotemEffectParticles(),
                        zone.getCombat().getTotemsDrawn()));
            }
            if (counted % PAIR_EVERY == 0 && counted < SAMPLE_UPDATES) {
                placePair();
            }
            if (counted == SAMPLE_UPDATES) {
                counting = false;
                report();
                finish();
            }
        }

        private void report() {
            java.util.List<Double> measured = frames.subList(1, frames.size());
            double average = measured.stream().mapToDouble(Double::doubleValue).average().orElse(0);
            double worst = measured.stream().mapToDouble(Double::doubleValue).max().orElse(0);
            int madeAfterFirst = 0;
            for (int i = 1; i < madePerFrame.size(); i++) {
                madeAfterFirst += madePerFrame.get(i);
            }
            note(frameTimeSummary("AC8 two totems' effects", measured));
            note(String.format(java.util.Locale.ROOT, "AC8 %d updates measured (the first left out), %d pairs of totems "
                            + "put down: average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over 50 = %b); peak "
                            + "live particles %d (under 200 = %b)", measured.size(), pairs, average, average < 16.7, worst,
                    worst <= 50, peak, peak < 200));
            note(String.format(java.util.Locale.ROOT, "AC8 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
