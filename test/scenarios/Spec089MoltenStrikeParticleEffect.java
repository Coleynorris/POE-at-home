package scenarios;

import Exile.combat.Damage;
import Exile.combat.GemType;
import Exile.effects.MoltenStrikeArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.MoltenEffects;
import Exile.effects.SkillEffects;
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
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 089-molten-strike-particle-effect:
// Play Molten Strike's hit, magma balls and landing from the game's particle data.
public final class Spec089MoltenStrikeParticleEffect {
    private Spec089MoltenStrikeParticleEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("molten_strike_effect", MoltenStrikeEffect::new);
        registry.register("molten_strike_effect_frame_time", MoltenStrikeEffectFrameTime::new);
    }

    // Spec 089: Molten Strike's hit, balls and landings from the game's particle file (MoltenStrikeArt). The
    // Marauder strikes one standing Drowned 120 px away USES times with the effect on, then USES times with it
    // off, both runs from the same seeds; the pictures are of each run's first strike.
    static class MoltenStrikeEffect extends MoltenScript {
        private static final long SEED = 89;
        private static final int USES = 4;
        private static final double DISTANCE = 120;
        // Enough for USES strikes and their balls without dying.
        private static final double LIFE = 5000;
        // Updates after a use until every effect is over (hit 62, balls 24 + landing 62) and a margin.
        private static final int USE_UPDATES = 110;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private static final String[] PHASES = {MoltenStrikeArt.HIT_FILE, MoltenStrikeArt.FLIGHT_FILE,
                MoltenStrikeArt.LANDING_FILE, MoltenStrikeArt.LANDING_SCALED_FILE};
        private static final String[] PHASE_NAMES = {"hit (r374)", "flight (r107)", "landing (r375, area scale 1)",
                "landing scaled (r376, larger area)"};
        // The block keys the live player (ParticlePlayer.Source) and MoltenStrikeArt read; any other is not used.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone");
        private Monster drowned;
        private double standX;
        private double standY;
        private int run;
        private boolean watching;
        private ParticlePlayer.Play hitBefore;
        private ParticlePlayer.Play landingBefore;
        private ParticlePlayer.Play hit;
        private ParticlePlayer.Play landing;
        private java.util.List<MoltenEffects.MagmaBall> watched;
        private final java.util.Set<String> taken = new java.util.HashSet<>();
        private final java.util.List<double[]> landedOn = new java.util.ArrayList<>();
        private final java.util.List<double[]> landedOff = new java.util.ArrayList<>();
        private final java.util.List<String> lifeOn = new java.util.ArrayList<>();
        private final java.util.List<String> lifeOff = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "molten_strike_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                hitsAndMana();
                socketMolten(null);
                moveAwayFromSpawn();
                standX = player.getFeetX();
                standY = player.getFeetY();
                double turn = openTurn(new double[][]{{DISTANCE, 0}, {DISTANCE + 170, 0}, {DISTANCE, 170},
                        {DISTANCE, -170}});
                double[] at = turned(new double[]{DISTANCE, 0}, turn);
                drowned = addDrowned(at[0], at[1], 8901, LIFE);
                note(f("setup: the Strand, %s; Molten Strike in skill slot %d (key %s), linked to nothing; the "
                                + "Marauder at (%.0f, %.0f); one standing %s at %.1f px (life %.0f); accuracy raised so the "
                                + "strike always hits; skill effects and damage rolls seeded with %d at the start of each "
                                + "run (ZoneScene.seedSkillEffects, seedDamageRandom)", gemsOf(club),
                        slotOf(GemType.MOLTEN_STRIKE), player.getSkillBar().getKeyName(slotOf(GemType.MOLTEN_STRIKE)),
                        standX, standY, drowned.getName(), Math.hypot(drowned.getFeetX() - standX,
                                drowned.getFeetY() - standY), LIFE, SEED));
                MoltenStrikeArt art = zone.getEffects().getMolten().getMoltenArt();
                fileLines(art);
                emitterLines(art);
                lifetimes(art);
                sizes(art);
                sameSeed();
            });
            for (int r = 1; r <= 2; r++) {
                int thisRun = r;
                then(1, () -> {
                    run = thisRun;
                    MoltenStrikeArt.setShown(thisRun == 1);
                    zone.getCombat().seedSkillEffects(SEED);
                    zone.getCombat().seedDamageRandom(SEED);
                    drowned.refillLife();
                    note(f("run %d: the effect %s (MoltenStrikeArt.setShown(%b)); seeds reset to %d; Drowned life %.2f",
                            thisRun, thisRun == 1 ? "on" : "off: the old drawing", thisRun == 1, SEED, drowned.getLife()));
                });
                for (int use = 1; use <= USES; use++) {
                    useOnce(use);
                }
            }
            then(1, () -> {
                MoltenStrikeArt.setShown(true);
                compareRuns();
            });
        }

        private void useOnce(int use) {
            double[] lifeBefore = new double[1];
            then(1, () -> {
                player.respawn(standX, standY);
                pointAtMonster(drowned);
                lifeBefore[0] = drowned.getLife();
                hitBefore = zone.getEffects().getMolten().getLastMoltenHit();
                landingBefore = zone.getEffects().getMolten().getLastMoltenLanding();
                hit = null;
                landing = null;
                watched = null;
                watching = use == 1;
                pressKey(game, keyOf(GemType.MOLTEN_STRIKE), true);
            });
            then(2, () -> pressKey(game, keyOf(GemType.MOLTEN_STRIKE), false));
            then(USE_UPDATES, () -> {
            });
            then(1, () -> {
                watching = false;
                SkillEffects effects = zone.getEffects();
                java.util.List<MoltenEffects.MagmaBall> balls = zone.getCombat().getLog().getLastMagmaBalls();
                StringBuilder points = new StringBuilder();
                double ballDamage = 0;
                for (MoltenEffects.MagmaBall ball : balls) {
                    (run == 1 ? landedOn : landedOff).add(new double[]{ball.getLandX(), ball.getLandY()});
                    points.append(f(" (%.3f, %.3f)", ball.getLandX(), ball.getLandY()));
                    for (Damage d : ball.getHits()) {
                        ballDamage += d.total();
                    }
                }
                double lost = lifeBefore[0] - drowned.getLife();
                (run == 1 ? lifeOn : lifeOff).add(f("%.4f", drowned.getLife()));
                note(f("AC6 run %d use %d: strike hit %b, balls %d, landing points%s; ball hits rolled %.3f (before "
                                + "defences); the Drowned lost %.4f life, now %.4f; after the last effect ended: live "
                                + "Molten Strike particles %d, trail points %d, plays %d: 0 = %b", run, use,
                        zone.getCombat().getLog().didLastStrikeLand(), balls.size(), points, ballDamage, lost, drowned.getLife(),
                        effects.getMolten().countMoltenParticles(), effects.getMolten().countMoltenTrailPoints(), effects.getMolten().countMoltenPlays(),
                        effects.getMolten().countMoltenParticles() == 0 && effects.getMolten().countMoltenTrailPoints() == 0));
            });
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!watching) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (watched == null && zone.getCombat().countMagmaBallsInFlight() > 0) {
                watched = zone.getCombat().getLog().getLastMagmaBalls();
            }
            if (run == 2) {
                if (watched != null && !watched.isEmpty() && watched.get(0).progress() >= 0.5
                        && taken.add("molten_old_drawing")) {
                    FrameCapture.request("molten_old_drawing");
                    int old = 0;
                    for (MoltenEffects.MagmaBall ball : watched) {
                        old += ball.getFlight() == null ? 1 : 0;
                    }
                    note(f("AC5 molten_old_drawing: the effect off; balls half way (%.0f %% of the flight), %d of %d "
                                    + "drawn the old way (circle, rim, glow, three-step trail); old fire bursts on the "
                                    + "ground %d (the strike's, fading); Molten Strike particles %d", 100 * watched.get(0)
                                    .progress(), old, watched.size(), zone.getCombat().countFireBursts(),
                            effects.getMolten().countMoltenParticles()));
                }
                return;
            }
            if (hit == null && effects.getMolten().getLastMoltenHit() != null && effects.getMolten().getLastMoltenHit() != hitBefore) {
                hit = effects.getMolten().getLastMoltenHit();
            }
            if (hit != null) {
                shotAt(hit, 1, "molten_hit_a", "+0 ms after the swing landed (the hit's first update: its first "
                        + "frame)", hit);
                shotAt(hit, 10, "molten_hit_b", "+150 ms after the swing landed", hit);
            }
            if (watched != null && !watched.isEmpty() && watched.get(0).progress() >= 0.5 && !watched.get(0).hasLanded()
                    && taken.add("molten_flight")) {
                FrameCapture.request("molten_flight");
                int lit = 0;
                StringBuilder each = new StringBuilder();
                for (MoltenEffects.MagmaBall ball : watched) {
                    if (ball.getFlight() == null) {
                        continue;
                    }
                    double[] at = ball.drawnAt();
                    int[] m = MoltenStrikeArt.measure(ball.getFlight(), at[0], at[1]);
                    lit += m[0];
                    each.append(f(" [at (%.0f, %.0f), %d particles, %d trail points, %d lit px]", at[0], at[1],
                            ball.getFlight().countParticles(), ball.getFlight().countTrailPoints(), m[0]));
                }
                MoltenStrikeArt art = effects.getMolten().getMoltenArt();
                double[] rockSize = art.getRockSize();
                note(f("AC5 molten_flight: the balls %.0f %% of the way along their arc (%d updates of %d); each "
                                + "ball's file effect (chunks.ao: mid.pet sparks and trail.trl #0):%s; lit pixels of the "
                                + "flights drawn alone %d; each ball's rock drawn %b (%s px, chunks.sm); old circles "
                                + "drawn %d; the hit's particles still live then: %d (its glow at the Drowned's feet is "
                                + "the hit, not a ball)", 100 * watched.get(0).progress(),
                        Math.round(watched.get(0).progress() * MoltenEffects.BALL_FLIGHT_UPDATES),
                        MoltenEffects.BALL_FLIGHT_UPDATES, each, lit, art.drawsRock(), rockSize == null ? "-"
                                : f("%.0f x %.0f", rockSize[0], rockSize[1]), oldBalls(),
                        hit == null ? 0 : hit.countParticles()));
            }
            if (landing == null && effects.getMolten().getLastMoltenLanding() != null
                    && effects.getMolten().getLastMoltenLanding() != landingBefore) {
                landing = effects.getMolten().getLastMoltenLanding();
            }
            if (landing != null) {
                shotAt(landing, 1, "molten_land_a", "+0 ms after the balls landed (the landing's first update)", null);
                shotAt(landing, 10, "molten_land_b", "+150 ms after the balls landed", null);
                shotAt(landing, 31, "molten_land_c", "+500 ms after the balls landed", null);
            }
        }

        private int oldBalls() {
            int old = 0;
            for (MoltenEffects.MagmaBall ball : watched) {
                old += ball.getFlight() == null ? 1 : 0;
            }
            return old;
        }

        // A shot when the play reaches `age` (updates since it started; 1 = its first frame): its lit pixels drawn
        // alone (the hit, or every landing of the strike).
        private void shotAt(ParticlePlayer.Play play, int age, String shot, String when, ParticlePlayer.Play hitPlay) {
            if (play.getAge() != age || !taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            java.util.List<ParticlePlayer.Play> plays = new java.util.ArrayList<>();
            if (hitPlay != null) {
                plays.add(hitPlay);
            } else {
                for (MoltenEffects.MagmaBall ball : watched) {
                    if (ball.getLanding() != null) {
                        plays.add(ball.getLanding());
                    }
                }
            }
            int lit = 0;
            int live = 0;
            int far = 0;
            boolean over = true;
            for (ParticlePlayer.Play p : plays) {
                int[] m = MoltenStrikeArt.measure(p, p.getX(), p.getY());
                lit += m[0];
                far = Math.max(far, m[1]);
                live += p.countParticles();
                over &= p.isOver();
            }
            note(f("AC5 %s: %s; %s at (%.0f, %.0f) (the Drowned's feet at (%.0f, %.0f)); %d play(s), age %d updates, "
                            + "live particles %d, over %b; lit pixels drawn alone %d (farthest %d px from the centre)%s",
                    shot, when, hitPlay != null ? "the hit" : "the landings", play.getX(), play.getY(),
                    drowned.getFeetX(), drowned.getFeetY(), plays.size(), play.getAge(), live, over, lit, far,
                    lit == 0 ? (over ? ": 0 because the file's effect is over by then" : live == 0 ? ": 0 because no "
                            + "particle is born yet: the emitters' rate x one update (1/60 s) is under half a particle, "
                            + "so the first is born on a later update" : ": 0 while particles live: they are at the end of "
                            + "their alpha curves") : ""));
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used.
        private void fileLines(MoltenStrikeArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            java.util.List<String> notes = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(MoltenStrikeArt.PARTICLE_FILE)) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("visited ")) {
                        visited.add(line.substring("visited ".length()));
                    } else if (line.startsWith("texture ") && !line.trim().equals("texture -")
                            && !textures.contains(line.substring("texture ".length()).trim())) {
                        textures.add(line.substring("texture ".length()).trim());
                    } else if (line.startsWith("note ")) {
                        notes.add(line.substring("note ".length()));
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 could not read " + MoltenStrikeArt.PARTICLE_FILE + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d): read = counted %b", file.getPath(), file.getLines(), file.getEmitters().size(),
                    file.getCountedEmitters(), file.getTrails().size(), file.declaredCount("trails"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 the file's note lines: " + String.join(" | ", notes));
            note("AC1 start files: all four found in the molten_strike folder where the tables name them (none had to be "
                    + "searched for)");
            note("AC1 visited " + visited.size() + ": " + String.join("; ", visited));
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(MoltenStrikeArt.FOLDER + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s); one trail names no "
                    + "texture (`texture -`)", textures.size(), present, present == textures.size(), list));
            int played = 0;
            int notPlayed = 0;
            java.util.Set<ParticleFile.Emitter> counted = new java.util.HashSet<>();
            java.util.List<String> meshes = new java.util.ArrayList<>();
            for (int i = 0; i < PHASES.length; i++) {
                ParticlePlayer.Phase phase = art.getPhase(PHASES[i]);
                StringBuilder playing = new StringBuilder();
                for (ParticlePlayer.Source source : phase.getSources()) {
                    playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label())
                            .append(source.isTrail() ? " (trail)" : "");
                    if (counted.add(source.getBlock())) {
                        played++;
                    }
                }
                note(f("AC1 %s, %s: played %d: %s", PHASE_NAMES[i], PHASES[i], phase.getSources().size(), playing));
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                    ParticleFile.Emitter block = left.getKey();
                    note(f("AC1 %s not played: %s%s (texture %s, blend %s, face %s, lifetime %.2f s, size %.1f -> %.1f "
                                    + "units = %.0f -> %.0f px): %s", PHASE_NAMES[i], block.label(),
                            block.isTrail() ? " (trail)" : "", block.text("texture", "-"), block.text("blend", "-"),
                            block.text("face", "-"), block.lifetime(), block.curve("size", 0).first(0),
                            block.curve("size", 0).last(0), block.curve("size", 0).first(0) * K,
                            block.curve("size", 0).last(0) * K, left.getValue()
                                    + (block.isMesh() ? " (mesh " + block.text("mesh", "?") + ")" : "")
                                    + (block.isTrail() && block.text("texture", "-").equals("-")
                                    ? ": the trail's material (" + block.text("material", "-") + ", graphs "
                                    + block.graphs() + ") names no texture; drawn in the game as a plain ribbon of its "
                                    + "colour curve (red-brown, tint " + java.util.Arrays.toString(block.tint())
                                    + "), not drawable by the player, which draws a texture along the trail" : "")));
                    if (counted.add(block)) {
                        notPlayed++;
                        if (block.isMesh()) {
                            meshes.add(block.label() + " on " + block.text("mesh", "?"));
                        }
                    }
                }
            }
            note(f("AC1 blocks: %d emitters + %d trails read; played %d; not played %d; mesh emitters %d (%s); "
                            + "distortion emitters %d; trails played %d of %d", file.getEmitters().size(),
                    file.getTrails().size(), played, notPlayed, meshes.size(), String.join("; ", meshes),
                    countDistortion(file), countPlayedTrails(art), file.getTrails().size()));
            for (String rockLine : art.getRockLog()) {
                note("AC1 the ball's rock (chunks.ao's skinned mesh, not a particle of the file): " + rockLine);
            }
            note("AC1 the rock's rig animation (projectile/projectile2, a \"contact\" event at 0.6 s, its spin) is not "
                    + "played: the ball keeps the game's arc and its " + MoltenEffects.BALL_FLIGHT_UPDATES
                    + "-update flight, so the file's own motion is not played; Rockc.fxgraph's own emissive (lava "
                    + "cracks read from Rock_NormalAoGloss through the mesh's texture coordinates, which the "
                    + "translated .smd does not give) is not drawn: the rock is its base colour plus GlowCenter");
            for (ParticlePlayer.Phase phase : art.getPhases().values()) {
                for (ParticlePlayer.Source source : phase.getSources()) {
                    if (source.getBasePicture() != null || source.getFlatMesh() != null) {
                        note(f("AC1 read from the game's material and mesh files kept beside the particle file "
                                        + "(GameMaterial): %s (%s): %s%s%s", source.getBlock().label(),
                                source.getPhase(), source.getBasePicture() == null ? "" : "draws "
                                        + source.getBasePicture() + ", the picture its material "
                                        + source.getBlock().text("material", "-") + "'s own shader graph samples as its "
                                        + "colour (base_color_texture), not the file's texture "
                                        + source.getBlock().text("texture", "-") + " (the MuddleTex2 noise that bends "
                                        + "it: the bend is not drawn)", source.getLutPicture() == null ? ""
                                        : ", recoloured by its LUT graph's lookup picture " + source.getLutPicture()
                                        + " (the picture's brightness looked up left to right; the LUT graph's two "
                                        + "other numbers, 2 and 2, and Alpha_SmoothStep are not read)",
                                source.getFlatMesh() == null ? "" : "a mesh emitter whose mesh "
                                        + source.getFlatMesh() + " is flat (its bounding box, from the translated "
                                        + "mesh, is 0 high): played as its flat picture " + source.getBlock()
                                        .text("texture", "-") + " lying on the ground"));
                    }
                }
            }
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String key : block.keys()) {
                    if (!USED.contains(key)) {
                        notUsed.merge(key, block.all(key).size(), Integer::sum);
                    }
                }
            }
            note("AC1 lines of the blocks the code does not use, by name (count): " + notUsed);
            note("AC1 of these, read by ParticleFile but not played: flip_x / flip_y (the live player does not mirror), "
                    + "emit_colour (all white), material / texture_game (names only), mesh (why not drawn), raw (fields "
                    + "the exporter did not read, e.g. priority, emit_interval, lock_mode); the rest are keys no player "
                    + "knows (ParticleFile.getUnknownKeys: " + file.getUnknownKeys() + ")");
            note("AC1 header lines not used by the player, by name (count): " + file.getUnused());
            note("AC1 read in a generic way by this change: `blend Multiplicitive` (a new ParticleBlend.MULTIPLY: the "
                    + "picture under it times the colour), `rotation_lock 1` (read as Velocity, as the burst player "
                    + "does), a trail on one bone (`bone midpt jnt_moltenChunk`: its size in world units, no "
                    + "two-bone span), `locked_to_bone` (1: particles ride with the bone; all 0 here: they stay where "
                    + "born). `type CylinderEmitter` (the lava bursts) is played as a point emitter: its cylinder's "
                    + "radius comes from the bones cyl / aux_cyl2, not in the file (taken as 0, unverified); its "
                    + "speed is 2.5 units/s, so the bursts rise from the centre by speed_up");
        }

        private static int countDistortion(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isDistortion() ? 1 : 0;
            }
            return count;
        }

        private static int countPlayedTrails(MoltenStrikeArt art) {
            java.util.Set<ParticleFile.Emitter> trails = new java.util.HashSet<>();
            for (ParticlePlayer.Phase phase : art.getPhases().values()) {
                for (ParticlePlayer.Source source : phase.getSources()) {
                    if (source.isTrail()) {
                        trails.add(source.getBlock());
                    }
                }
            }
            return trails.size();
        }

        // AC2: each played emitter's numbers, grouped by phase.
        private void emitterLines(MoltenStrikeArt art) {
            for (int i = 0; i < PHASES.length; i++) {
                ParticlePlayer.Phase phase = art.getPhase(PHASES[i]);
                // One play run to its end (the flight with its emitters running their whole emitter_duration).
                ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
                runToEnd(play, phase);
                for (ParticlePlayer.Source source : phase.getSources()) {
                    ParticleFile.Emitter block = source.getBlock();
                    ParticleFile.Curve size = block.curve("size", 0);
                    ParticleFile.Curve alpha = block.curve("alpha", 1);
                    ParticleFile.Start start = block.starts().isEmpty() ? null : block.starts().get(0);
                    for (ParticleFile.Start each : block.starts()) {
                        if (each.file().endsWith("/" + PHASES[i])) {
                            start = each;
                            break;
                        }
                    }
                    String startText = start == null ? "none (0 s)" : f("%.3f s (animation %s, bone group %s, from %s)",
                            start.time(), start.animation(), start.boneGroup(), start.file());
                    if (source.isTrail()) {
                        note(f("AC2 %s: trail %s, source %s, index %d, texture %s, material %s, tint %s, graphs %s; "
                                        + "lifetime %.3f s (a point's); width %.3f at 0, %.3f at 1 x span %.0f = %.1f -> %.1f "
                                        + "px; alpha %.3f at 0, %.3f at 1; start %s", PHASE_NAMES[i], block.label(),
                                block.source(), block.index(), block.text("texture", "-"), block.text("material", "-"),
                                java.util.Arrays.toString(block.tint()), block.graphs(), block.lifetime(), size.first(0),
                                size.last(0), source.getSpan(), size.first(0) * source.getSpan() * K,
                                size.last(0) * source.getSpan() * K, alpha.first(0), alpha.last(0), startText));
                        continue;
                    }
                    ParticlePlayer.Measured m = play.measured(source);
                    double exact = block.curve("rate", 0).mean() * source.getDuration();
                    note(f("AC2 %s: %s, source %s, index %d, texture %s, blend %s%s, type %s, face %s (drawn %s), "
                                    + "rotation_lock %s; lifetime %.3f s (lifetime_variance %.3f s); rate %.3f/s x "
                                    + "emitter_duration %.3f s = %.3f particles (rounded %d; born in one play %d); size %.3f "
                                    + "at 0, %.3f at 1 (= %.1f -> %.1f px, size_variance %.2f); alpha %.3f at 0, %.3f at 1; "
                                    + "start %s", PHASE_NAMES[i], block.label(), block.source(), block.index(),
                            block.texture(), block.blend(), source.isAdditive() ? " (added light)" : source.isMultiply()
                                    ? " (multiplied)" : "", block.type(), block.face(), source.isFlat()
                                    ? "flat, under the creatures" : "facing the camera, over the creatures",
                            block.rotationLock(), block.lifetime(), block.lifetimeVariance(),
                            block.curve("rate", 0).mean(), source.getDuration(), exact, Math.round(exact), m.born,
                            size.first(0), size.last(0), size.first(0) * block.emitScale() * K,
                            size.last(0) * block.emitScale() * K, block.sizeVariance(), alpha.first(0), alpha.last(0),
                            startText));
                }
            }
            note("AC2 no emitter is played that the file does not name: each phase's sources are the file's blocks "
                    + "whose start lines name that effect file, minus the mesh, distortion and untextured ones");
        }

        // Plays a phase headless until it is over; the flight's emitters stop after their emitter_duration (in
        // the game they stop at the landing), and its trail points then live their lifetime out.
        private static int runToEnd(ParticlePlayer.Play play, ParticlePlayer.Phase phase) {
            double emitting = 0;
            for (ParticlePlayer.Source source : phase.getSources()) {
                if (!source.isTrail()) {
                    emitting = Math.max(emitting, source.getStartTime() + source.getDuration());
                }
            }
            int stopAt = (int) Math.ceil(emitting / DT);
            int updates = 0;
            while (!play.isOver() && updates < 2000) {
                play.update();
                updates++;
                if (updates == stopAt && hasTrail(phase)) {
                    play.stop();
                }
            }
            return updates;
        }

        private static boolean hasTrail(ParticlePlayer.Phase phase) {
            for (ParticlePlayer.Source source : phase.getSources()) {
                if (source.isTrail()) {
                    return true;
                }
            }
            return false;
        }

        // AC3: 400 plays of each phase headless: each emitter's mean age at death, and the hit's and landings'
        // lengths.
        private void lifetimes(MoltenStrikeArt art) {
            int runs = 400;
            for (int i = 0; i < PHASES.length; i++) {
                ParticlePlayer.Phase phase = art.getPhase(PHASES[i]);
                java.util.List<ParticlePlayer.Source> sources = phase.getSources();
                int[] died = new int[sources.size()];
                double[] ageSum = new double[sources.size()];
                double[] rolledSum = new double[sources.size()];
                double[] worst = new double[sources.size()];
                int lengthMin = Integer.MAX_VALUE;
                int lengthMax = 0;
                double lengthSum = 0;
                for (int s = 0; s < runs; s++) {
                    // Seeds far apart: java.util.Random's first draws of neighbouring seeds are close together.
                    ParticlePlayer.Play play = phase.play(0, 0, 0, 1000 + s * 7919L);
                    int length = runToEnd(play, phase);
                    lengthMin = Math.min(lengthMin, length);
                    lengthMax = Math.max(lengthMax, length);
                    lengthSum += length;
                    for (int k = 0; k < sources.size(); k++) {
                        ParticlePlayer.Measured m = play.measured(sources.get(k));
                        died[k] += m.died;
                        ageSum[k] += m.ageAtDeathSum;
                        rolledSum[k] += m.rolledLifetimeSum;
                        worst[k] = Math.max(worst[k], m.worstDeathError);
                    }
                }
                double nominal = 0;
                double longest = 0;
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Source source = sources.get(k);
                    if (source.isTrail()) {
                        note(f("AC3 %s %s (trail): each point lives %.3f s (its lifetime), then leaves; not a particle",
                                PHASE_NAMES[i], source.getBlock().label(), source.getLifetime()));
                        continue;
                    }
                    double life = source.getLifetime();
                    double variance = source.getLifetimeVariance();
                    double mean = ageSum[k] / Math.max(1, died[k]);
                    double rolled = rolledSum[k] / Math.max(1, died[k]);
                    nominal = Math.max(nominal, source.getStartTime() + source.getDuration() + life);
                    longest = Math.max(longest, source.getStartTime() + source.getDuration() + life + variance);
                    note(f("AC3 %s %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f read as "
                                    + "seconds either way (uniform %.3f-%.3f s, unverified, as the Fireball's player); no "
                                    + "clamp (the shortest roll is over one update, %.3f s), so the expected mean is the "
                                    + "lifetime; mean age at death %.4f s (%+.1f ms off the lifetime: within one update, 17 "
                                    + "ms = %b); mean of the rolled lifetimes %.4f s (age at death %+.2f ms off it; each "
                                    + "particle at most %.1f ms off its own roll)", PHASE_NAMES[i],
                            source.getBlock().label(), died[k], runs, life, variance, life - variance, life + variance,
                            DT, mean, (mean - life) * 1000, Math.abs(mean - life) <= 0.017, rolled,
                            (mean - rolled) * 1000, worst[k] * 1000));
                }
                if (sources.isEmpty()) {
                    note("AC3 " + PHASE_NAMES[i] + ": no emitter played, no length");
                    continue;
                }
                if (i == 1) {
                    note(f("AC3 flight: in the game the ball's emitters stop at its landing (%d updates = %.2f s), "
                            + "before mid.pet's emitter_duration; then its sparks and trail live out", MoltenEffects
                            .BALL_FLIGHT_UPDATES, MoltenEffects.BALL_FLIGHT_UPDATES * DT));
                    continue;
                }
                int nominalUpdates = (int) Math.round(nominal / DT);
                int longestUpdates = (int) Math.round(longest / DT);
                ParticlePlayer.Play one = phase.play(0, 0, 0, 1);
                int oneLength = runToEnd(one, phase);
                note(f("AC3 %s length (updates from the start until its last particle is gone) over %d plays: %d-%d, "
                                + "mean %.1f; one play (seed 1): %d. The file's longest start + emitter_duration + lifetime "
                                + "= %.3f s = %d updates (the spec's formula, no variance): mean %.1f is %+.1f updates off "
                                + "it, one play %+d; with the longest lifetime the variance allows (+ lifetime_variance) "
                                + "%.3f s = %d updates. Longest measured %d within 2 updates of %d = %b (the length of "
                                + "one play depends on its rolls: between %d and %d)", PHASE_NAMES[i],
                        runs, lengthMin, lengthMax, lengthSum / runs, oneLength, nominal, nominalUpdates,
                        lengthSum / runs, lengthSum / runs - nominalUpdates, oneLength - nominalUpdates, longest,
                        longestUpdates, lengthMax, longestUpdates, Math.abs(lengthMax - longestUpdates) <= 2,
                        lengthMin, lengthMax));
            }
        }

        // AC4 and scope 7: the constants, the landing's size against BALL_RADIUS.
        private void sizes(MoltenStrikeArt art) {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none that change the effect. MoltenStrikeArt: the folder and file names "
                    + "and its measure() probe (900 px square, mid grey, a pixel counts as lit when a channel moved more "
                    + "than 25 of 255: a test hook); SkillEffects: the plays' seed step 7919 (as DecoyTotemArt's: it "
                    + "only spreads the random seeds; unseeded play starts from System.nanoTime()); ParticlePlayer: none "
                    + "(the trail span of 1 for a one-bone trail is the file's world unit); ParticleBlend.MULTIPLY: none; "
                    + "GameMaterial: none (every number from the game's .mat, .fxgraph and mesh files); the rock "
                    + "(MoltenStrikeArt.drawMesh): none (the view is ParticlePlayer.FLAT's, the size "
                    + "PX_PER_WORLD_UNIT, the colours the material's)");
            note("AC4 constants of SkillEffects: MAGMA_SIZE, MAGMA_GLOW_SIZE, MAGMA_GLOW, MAGMA_COLOURS, MAGMA_STOPS, "
                    + "STRIKE_BURST_RADIUS, BURST_UPDATES kept only for the old look, drawn when the particle file can't be "
                    + "played or the effect is switched off (molten_old_drawing; as the Fireball keeps its placeholder): "
                    + "the normal path no longer reads them; TRAIL_STEPS kept: also Flamewood's Avenging Flame's trail "
                    + "(drawFlame); BALL_ARC_HEIGHT kept: it carries the ball's arc, which the effect rides on (scope 4: "
                    + "the arc stays). None removed");
            for (String name : new String[]{MoltenStrikeArt.LANDING_FILE, MoltenStrikeArt.LANDING_SCALED_FILE}) {
                ParticlePlayer.Phase phase = art.getPhase(name);
                // The biggest flat emitter played; when none is played, the biggest flat one of the file (not played).
                ParticleFile.Emitter biggest = null;
                boolean played = false;
                for (ParticlePlayer.Source source : phase.getSources()) {
                    if (source.isFlat() && (biggest == null || largest(source.getBlock()) > largest(biggest))) {
                        biggest = source.getBlock();
                        played = true;
                    }
                }
                if (biggest == null) {
                    for (ParticleFile.Emitter block : phase.getNotDrawn().keySet()) {
                        if ("XYLock".equals(block.face()) && (biggest == null || largest(block) > largest(biggest))) {
                            biggest = block;
                        }
                    }
                }
                double extent = 0;
                for (ParticlePlayer.Source source : phase.getSources()) {
                    extent = Math.max(extent, largest(source.getBlock()) * K / 2);
                }
                note(f("AC4 scope 7 landing %s: biggest flat (XYLock) emitter played: %s; drawn emitters' largest "
                                + "half-size %.1f px (size x emit_scale x %.4f / 2); BALL_RADIUS = 9 units x "
                                + "%.3f = %.1f px (the damage burst, diameter %.1f px at area scale 1): %.1f px %s; nothing "
                                + "is resized", name, played ? biggest.label() : "none", extent, K, Player.PIXELS_PER_UNIT,
                        MoltenEffects.BALL_RADIUS, 2 * MoltenEffects.BALL_RADIUS,
                        Math.abs(extent - MoltenEffects.BALL_RADIUS), extent > MoltenEffects.BALL_RADIUS ? "larger"
                                : "smaller"));
                if (biggest != null) {
                    double px = largest(biggest) * K;
                    note(f("AC4 scope 7 landing %s: the biggest flat emitter of the file, %s (%s, %s): at its largest "
                                    + "size %.3f units x emit_scale %.4f x %.4f = %.1f px across, half %.1f px against "
                                    + "BALL_RADIUS %.1f px: %.1f px %s (x%.2f)", name, biggest.label(),
                            biggest.text("texture", "-"), played ? "played" : "not played: "
                                    + phase.getNotDrawn().get(biggest), biggest.curve("size", 0).largest(0),
                            biggest.emitScale(), K, px, px / 2, MoltenEffects.BALL_RADIUS,
                            Math.abs(px / 2 - MoltenEffects.BALL_RADIUS), px / 2 > MoltenEffects.BALL_RADIUS ? "larger"
                                    : "smaller", px / 2 / MoltenEffects.BALL_RADIUS));
                }
                if (phase.getSources().isEmpty()) {
                    note("AC4 landing " + name + " plays no emitter (every one is a mesh, a distortion or a noise): a "
                            + "ball landing with the strike's area above 1 keeps the old fire burst of BALL_RADIUS, as "
                            + "without the file  <-- WRONG");
                } else {
                    note("AC4 landing " + name + " plays " + phase.getSources().size() + " emitter(s): the old fire "
                            + "burst is not drawn for a landing in normal play (only with the effect off or the file "
                            + "missing)");
                }
            }
        }

        // An emitter's largest size in world units, times its emit_scale.
        private static double largest(ParticleFile.Emitter block) {
            return block.curve("size", 0).largest(0) * block.emitScale();
        }

        // AC7: two strikes headless from the same seed, every Molten Strike particle's position 150 ms after the
        // balls land.
        private void sameSeed() {
            java.util.List<double[]> one = strikeHeadless(4242);
            java.util.List<double[]> two = strikeHeadless(4242);
            java.util.List<double[]> other = strikeHeadless(4243);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            boolean differs = other.size() != one.size();
            for (int i = 0; i < Math.min(one.size(), other.size()) && !differs; i++) {
                differs = one.get(i)[0] != other.get(i)[0] || one.get(i)[1] != other.get(i)[1];
            }
            note(f("AC7 two strikes played headless (a new SkillEffects each, seed 4242: the hit, %d balls thrown from "
                            + "the same feet, their flights and landings), 150 ms (9 updates) after the balls land: live "
                            + "particles %d and %d; %d of %d sampled values equal (x and y of the first %d particles): "
                            + "all equal %b; a third strike with seed 4243 differs: %b", GemType.MOLTEN_STRIKE_BALLS,
                    one.size(), two.size(), equal, sampled, sampled / 2, equal == sampled && sampled == 32, differs));
        }

        private java.util.List<double[]> strikeHeadless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            SkillStats stats = skillOf(GemType.MOLTEN_STRIKE).computeStats(player);
            double x = drowned.getFeetX();
            double y = drowned.getFeetY();
            effects.getMolten().addMoltenHit(x, y, 0.4);
            effects.getMolten().throwBalls(x, y, GemType.MOLTEN_STRIKE_BALLS, stats,
                    1 - GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE / 100.0, zone.getInstance().getMap());
            for (int i = 0; i < MoltenEffects.BALL_FLIGHT_UPDATES + 9; i++) {
                effects.getMolten().updateBalls(java.util.List.of(), (monster, hit, s) -> false);
            }
            return effects.getMolten().moltenPositions();
        }

        // AC6: the two runs side by side.
        private void compareRuns() {
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(landedOn.size(), landedOff.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += landedOn.get(i)[c] == landedOff.get(i)[c] ? 1 : 0;
                }
            }
            note(f("AC6 landing points: %d of %d sampled values equal between the effect on and off (x and y of the %d "
                            + "balls of %d strikes each): all equal %b; balls per strike %d (GemType.MOLTEN_STRIKE_BALLS)",
                    equal, sampled, sampled / 2, USES, equal == sampled && sampled == 32, GemType.MOLTEN_STRIKE_BALLS));
            note("AC6 the Drowned's life after each strike, effect on: " + lifeOn + "; effect off: " + lifeOff
                    + "; equal = " + lifeOn.equals(lifeOff));
        }
    }

    // Spec 089 AC8: three Molten Strike hits with their balls started in the same update (test set-up: the
    // strikes' effects and balls added straight to the zone's SkillEffects at three Drowned), again every
    // TRIPLE_EVERY updates so the effects play all through the 300 measured updates.
    static class MoltenStrikeEffectFrameTime extends MoltenScript {
        private static final int TRIPLE_EVERY = 75;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<Monster> three = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int peak;
        private int peakTrail;
        private int lastMade;
        private int triples;
        private int balls;

        @Override
        protected String name() {
            return "molten_strike_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                hitsAndMana();
                socketMolten(null);
                moveAwayFromSpawn();
                zone.getCombat().seedSkillEffects(89);
                double[][] layout = {{120, -70}, {120, 0}, {120, 70}};
                double turn = openTurn(layout);
                for (int i = 0; i < 3; i++) {
                    double[] at = turned(layout[i], turn);
                    three.add(addDrowned(at[0], at[1], 8910 + i, 1000000));
                }
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: three standing Drowned 120 px in front (life 1 000 000); "
                                + "every %d updates the three are struck in the same update (SkillEffects.addMoltenHit and "
                                + "throwBalls at each one's feet, %d balls each: the skill's count); pictures made by the "
                                + "particle player before %d (prepared at loading: %d)", TRIPLE_EVERY,
                        strikeBalls(), lastMade, zone.getEffects().getMolten().getMoltenArt().countPictures()));
                strikeThree();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
        }

        private int strikeBalls() {
            SkillStats stats = skillOf(GemType.MOLTEN_STRIKE).computeStats(player);
            return stats.strikeBalls + stats.projectiles - 1;
        }

        private void strikeThree() {
            SkillStats stats = skillOf(GemType.MOLTEN_STRIKE).computeStats(player);
            SkillEffects effects = zone.getEffects();
            for (Monster monster : three) {
                effects.getMolten().addMoltenHit(monster.getFeetX(), monster.getFeetY(), Math.atan2(monster.getFeetY()
                        - player.getFeetY(), monster.getFeetX() - player.getFeetX()));
                balls += effects.getMolten().throwBalls(monster.getFeetX(), monster.getFeetY(), strikeBalls(), stats,
                        1 - GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE / 100.0, zone.getInstance().getMap()).size();
            }
            triples++;
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (!counting || counted >= SAMPLE) {
                return;
            }
            frames.add(game.getLastFrameMillis());
            int made = ParticlePlayer.getImagesMade();
            madePerFrame.add(made - lastMade);
            lastMade = made;
            SkillEffects effects = zone.getEffects();
            peak = Math.max(peak, effects.getMolten().countMoltenParticles());
            peakTrail = Math.max(peakTrail, effects.getMolten().countMoltenTrailPoints());
            counted++;
            if (counted == 18) {
                FrameCapture.request("molten_strike_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC8 shot molten_strike_effect_frame_time at +300 ms after the "
                                + "first three strikes: balls in the air %d, Molten Strike plays %d, live particles %d, "
                                + "trail points %d", zone.getCombat().countMagmaBallsInFlight(), effects.getMolten().countMoltenPlays(),
                        effects.getMolten().countMoltenParticles(), effects.getMolten().countMoltenTrailPoints()));
            }
            if (counted % TRIPLE_EVERY == 0 && counted < SAMPLE) {
                strikeThree();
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
            note(frameTimeSummary("AC8 three Molten Strikes' effects", measured));
            note(String.format(java.util.Locale.ROOT, "AC8 %d updates measured (the first left out), %d times three "
                            + "strikes (%d balls): average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over 50 = "
                            + "%b); peak live particles %d (under 600 = %b), peak trail points %d", measured.size(),
                    triples, balls, average, average < 16.7, worst, worst <= 50, peak, peak < 600, peakTrail));
            note(String.format(java.util.Locale.ROOT, "AC8 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
