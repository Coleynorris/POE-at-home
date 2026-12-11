package scenarios;

import Exile.combat.MovementSkills;
import Exile.combat.GemType;
import Exile.effects.LeapSlamArt;
import Exile.effects.MoltenStrikeArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.SkillEffects;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 090-leap-slam-particle-effect:
// Play Leap Slam's takeoff, flight and landing from the game's particle data.
public final class Spec090LeapSlamParticleEffect {
    private Spec090LeapSlamParticleEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("leap_slam_effect", LeapSlamEffect::new);
        registry.register("leap_slam_effect_frame_time", LeapSlamEffectFrameTime::new);
    }

    // Spec 090: Leap Slam's effect from the game's particle file (LeapSlamArt). The Marauder (level 10, the kit's
    // Driftwood Club, Leap Slam in a Plate Vest) jumps JUMP px on open Strand sand toward a standing Drowned NEAR
    // px aside of the landing point, once with the effect on, once with it off, both from the same seeds.
    static class LeapSlamEffect extends LeapScript {
        private static final long SEED = 90;
        private static final double JUMP = 300;
        private static final double[] NEAR = {JUMP, 60};
        private static final double LIFE = 400;
        // Updates after the press until the jump (30) and every effect (66 at most) are over, and a margin; the
        // Drowned's stun (about 80 updates) is over too before the next run.
        private static final int RUN_UPDATES = 160;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private static final String[] PARTS = {LeapSlamArt.TAKEOFF, LeapSlamArt.FLIGHT, LeapSlamArt.LANDING};
        // The block keys the live player (ParticlePlayer.Source) and LeapSlamArt read; any other is not used.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material");
        private double turn;
        private double standX;
        private double standY;
        private double nearX;
        private double nearY;
        private Monster drowned;
        private int key;
        private int run;
        private int tick;
        private int startedAt = -1;
        private int landedAt = -1;
        private PlayerCombat.Leap seen;
        private PlayerCombat.Leap watched;
        private ParticlePlayer.Play takeoffBefore;
        private ParticlePlayer.Play takeoff;
        private ParticlePlayer.Play landingBefore;
        private ParticlePlayer.Play landing;
        private final java.util.Set<String> taken = new java.util.HashSet<>();
        private final String[] report = new String[3];

        @Override
        protected String name() {
            return "leap_slam_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(10);
                zone.getCombat().forceAttackRolls(true);
                wearVigilant(player, leapGem, null, null);
                key = keyOf(GemType.LEAP_SLAM);
                placeForTheRun();
                double[] at = turned(NEAR, turn);
                nearX = at[0];
                nearY = at[1];
                drowned = addDrowned(nearX, nearY, 9001, LIFE);
                note(f("setup: the Strand, Marauder level %d, %s (%s) in the main hand, %s in a Plate Vest, Leap Slam in "
                                + "skill slot %d (key %s); the player at (%.0f, %.0f) on open sand, the jump %.0f px at %.0f "
                                + "degrees; one standing Drowned (life %.0f) %.0f px aside of the landing point; every attack "
                                + "roll forced to hit; skill effects and damage rolls seeded with %d at the start of each run",
                        player.getLevel(), club.getName(), player.getWeaponClass(), gem(leapGem),
                        slotOf(GemType.LEAP_SLAM), player.getSkillBar().getKeyName(slotOf(GemType.LEAP_SLAM)), standX,
                        standY, JUMP, Math.toDegrees(turn), LIFE, NEAR[1], SEED));
                LeapSlamArt art = zone.getEffects().getMovement().getLeapArt();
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
                    LeapSlamArt.setShown(thisRun == 1);
                    player.respawn(standX, standY);
                    paintGroundAround(zone, player);
                    drowned.placeAt(nearX, nearY);
                    drowned.refillLife();
                    aimAt();
                });
                then(20, this::aimAt);
                then(2, () -> {
                    zone.getCombat().seedSkillEffects(SEED);
                    zone.getCombat().seedDamageRandom(SEED);
                    takeoffBefore = zone.getEffects().getMovement().getLastLeapTakeoff();
                    takeoff = null;
                    landingBefore = zone.getEffects().getMovement().getLastLeapLanding();
                    landing = null;
                    startedAt = -1;
                    landedAt = -1;
                    note(f("run %d: the effect %s (LeapSlamArt.setShown(%b)); seeds reset to %d; the Drowned at (%.1f, "
                                    + "%.1f), life %.2f", thisRun, thisRun == 1 ? "on" : "off: the old flash", thisRun == 1,
                            SEED, drowned.getFeetX(), drowned.getFeetY(), drowned.getLife()));
                    pressKey(game, key, true);
                });
                then(RUN_UPDATES, () -> pressKey(game, key, false));
                then(1, () -> report[thisRun] = runReport(thisRun));
            }
            then(1, () -> {
                LeapSlamArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (landing point, jump updates, monsters hit and "
                        + "pushed, damage, the Drowned's place and life after) = " + report[1].equals(report[2]));
            });
        }

        // A spot of open sand where the jump, the Drowned and its knock back fit, the jump nearly level on screen.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            for (double along = -40; along <= JUMP + 220; along += 30) {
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
            boolean found = false;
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
                        found = true;
                        break search;
                    }
                }
            }
            if (!found) {
                note("setup: no open spot found for the whole set-up  <-- WRONG");
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private void aimAt() {
            double x = player.getFeetX() + Math.cos(turn) * JUMP;
            double y = player.getFeetY() + Math.sin(turn) * JUMP;
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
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
                // Off the Drowned, so no name plate covers the shots (the jump's way is set).
                placeMouse(MOUSE_AWAY);
            }
            if (watched == null || startedAt < 0) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (run == 1) {
                if (takeoff == null && effects.getMovement().getLastLeapTakeoff() != null
                        && effects.getMovement().getLastLeapTakeoff() != takeoffBefore) {
                    takeoff = effects.getMovement().getLastLeapTakeoff();
                }
                // The jump starts in the update the key is read (it has moved one update when drawn): +0 ms.
                if (tick == startedAt) {
                    effectShot("leap_takeoff_a", "+0 ms after the jump starts (its first update)", LeapSlamArt.TAKEOFF);
                }
                if (tick == startedAt + 9) {
                    effectShot("leap_takeoff_b", "+150 ms after the jump starts", LeapSlamArt.TAKEOFF);
                }
                if (!watched.isFinished() && watched.getDash().getUpdates() == MovementSkills.LEAP_UPDATES / 2) {
                    effectShot("leap_flight", "half way (the player highest)", LeapSlamArt.FLIGHT);
                }
                if (watched.isFinished() && landedAt < 0) {
                    landedAt = tick;
                    landing = effects.getMovement().getLastLeapLanding() != landingBefore ? effects.getMovement().getLastLeapLanding() : null;
                }
                if (landedAt >= 0) {
                    if (tick == landedAt) {
                        effectShot("leap_land_a", "+0 ms after the slam lands (its first update)", LeapSlamArt.LANDING);
                    }
                    if (tick == landedAt + 9) {
                        effectShot("leap_land_b", "+150 ms after the slam lands", LeapSlamArt.LANDING);
                    }
                    if (tick == landedAt + 30) {
                        effectShot("leap_land_c", "+500 ms after the slam lands", LeapSlamArt.LANDING);
                    }
                    if (tick == landedAt + 75) {
                        note(f("AC6 after the last effect ended (%d updates after the landing, %d after the takeoff; "
                                        + "the file's effect lasts 66 at most): live Leap Slam particles %d, plays %d: 0 = %b",
                                tick - landedAt, tick - startedAt, effects.getMovement().countLeapParticles(), effects.getMovement().countLeapPlays(),
                                effects.getMovement().countLeapParticles() == 0 && effects.getMovement().countLeapPlays() == 0));
                    }
                }
            } else if (watched.isFinished() && landedAt < 0) {
                landedAt = tick;
                if (taken.add("leap_no_effect")) {
                    FrameCapture.request("leap_no_effect");
                    note(f("AC5 leap_no_effect: the effect off, +0 ms after the slam lands (as leap_land_a): the old "
                                    + "flash (an arc of the slam's radius %.0f px fading over 14 updates) drawn %d; Leap Slam "
                                    + "plays %d, particles %d", MovementSkills.leapRadius(skillOf(GemType.LEAP_SLAM)
                                    .computeStats(player)), effects.countFlashes(), effects.getMovement().countLeapPlays(),
                            effects.getMovement().countLeapParticles()));
                }
            }
        }

        // An AC5 shot: where the player is, what the file gives the `part` (rig.ao: everything to the takeoff and
        // again to the landing), and the lit pixels of the part's play drawn alone (the flight's: the takeoff's,
        // going on at the player's old feet until the landing ends it).
        private void effectShot(String shot, String when, String part) {
            if (!taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            SkillEffects effects = zone.getEffects();
            LeapSlamArt art = effects.getMovement().getLeapArt();
            StringBuilder text = new StringBuilder(f("AC5 %s: %s; the player's old feet (the takeoff) at (%.0f, %.0f), "
                            + "the player now at (%.0f, %.0f), lifted %.1f px (%d of %d jump updates); the file's %s part "
                            + "plays %d emitters", shot, when, standX, standY, player.getFeetX(), player.getFeetY(),
                    player.getLift(), watched.getDash().getUpdates(), MovementSkills.LEAP_UPDATES, part,
                    art.getPhase(part).getSources().size()));
            if (part.equals(LeapSlamArt.FLIGHT)) {
                text.append(" (nothing in the file rides on the caster: the flight shows the takeoff's effect going on)");
            }
            boolean landed = part.equals(LeapSlamArt.LANDING);
            if (landed) {
                text.append(f("; the takeoff's play ended at the landing = %b (no dust left at the old feet); old flashes "
                                + "drawn %d (0: no placeholder at the landing)", takeoff != null
                                && !effects.getMovement().isLeapPlaying(takeoff), effects.countFlashes()));
            }
            ParticlePlayer.Play play = landed ? landing : takeoff;
            if (play == null) {
                text.append("; no " + (landed ? "landing" : "takeoff") + " play  <-- WRONG");
            } else {
                int[] m = MoltenStrikeArt.measure(play, play.getX(), play.getY());
                text.append(f("; the %s's play at (%.0f, %.0f): age %d updates, live particles %d, over %b; lit "
                                + "pixels of it drawn alone %d (farthest %d px from its centre; the slam's radius %.0f px)%s",
                        landed ? "landing" : "takeoff", play.getX(), play.getY(), play.getAge(), play.countParticles(),
                        play.isOver(), m[0], m[1], GemType.LEAP_RADIUS, m[0] == 0 ? (play.isOver()
                                ? ": 0 because the file's effect is over by then"
                                : ": 0 while particles live: their opacity curves are near 0 at this age") : ""));
            }
            text.append(f("; Leap Slam plays %d, live particles %d; the Drowned's feet at (%.0f, %.0f)",
                    effects.getMovement().countLeapPlays(), effects.getMovement().countLeapParticles(), drowned.getFeetX(), drowned.getFeetY()));
            note(text.toString());
        }

        // AC6: what the jump did, the same text for both runs when the gameplay is the same.
        private String runReport(int thisRun) {
            PlayerCombat.Leap done = watched;
            if (done == null || !done.isFinished()) {
                return "run " + thisRun + ": no finished jump  <-- WRONG";
            }
            StringBuilder hits = new StringBuilder();
            for (PlayerCombat.LeapHit hit : done.getHits()) {
                hits.append(f("[%s %.2f px from the landing point, damage %s, stunned %b, knocked from (%.2f, %.2f) to "
                                + "(%.2f, %.2f)]", hit.monster() == drowned ? "the Drowned" : "a monster", hit.distance(),
                        hit.hit() == null ? "missed" : f("%.4f", hit.hit().total()), hit.stunned(), hit.fromX(),
                        hit.fromY(), hit.toX(), hit.toY()));
            }
            return f("landing point (%.3f, %.3f), %.2f px jumped in %d updates (ZoneScene.LEAP_UPDATES %d); monsters "
                            + "pushed out %d; in the slam %d: %s; the Drowned after: at (%.2f, %.2f), life %.4f of %.0f",
                    done.getEndX(), done.getEndY(), done.getDash().getTravelled(), done.getDash().getUpdates(),
                    MovementSkills.LEAP_UPDATES, done.getPushedOut().size(), done.getHits().size(), hits,
                    drowned.getFeetX(), drowned.getFeetY(), drowned.getLife(), drowned.getMaximumLife());
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used.
        private void fileLines(LeapSlamArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            java.util.List<String> notes = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(LeapSlamArt.PARTICLE_FILE)) {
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
                note("AC1 could not read " + LeapSlamArt.PARTICLE_FILE + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d): read = counted %b", file.getPath(), file.getLines(), file.getEmitters().size(),
                    file.getCountedEmitters(), file.getTrails().size(), file.declaredCount("trails"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 the file's note lines: " + String.join(" | ", notes));
            note("AC1 start file: metadata/effects/spells/leapslam/rig.ao (T:miscanimated r437 LeapSlam); it names six "
                    + ".pet files and no other .ao, .epk or .trl: the exporter followed all of them (nothing had to be "
                    + "searched for in the leapslam folder)");
            note("AC1 visited " + visited.size() + ": " + String.join("; ", visited));
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(LeapSlamArt.FOLDER + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s)", textures.size(), present,
                    present == textures.size(), list));
            int played = 0;
            int notPlayed = 0;
            for (String part : PARTS) {
                ParticlePlayer.Phase phase = art.getPhase(part);
                String sharing = sharedWith(art, part);
                if (sharing != null) {
                    note(f("AC1 part %s: plays the same %d emitters as the %s (one phase, counted once): the file does "
                            + "not separate its parts, and its animation's impact events are the slam's (unverified)",
                            part, phase.getSources().size(), sharing));
                    continue;
                }
                StringBuilder playing = new StringBuilder();
                for (ParticlePlayer.Source source : phase.getSources()) {
                    playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
                    played++;
                }
                note(f("AC1 part %s: played %d%s", part, phase.getSources().size(), phase.getSources().isEmpty()
                        ? ": no block of the file starts there" : ": " + playing));
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                    ParticleFile.Emitter block = left.getKey();
                    notPlayed++;
                    note(f("AC1 part %s not played: %s (texture %s, blend %s, face %s, lifetime %.2f s, size %.1f -> "
                                    + "%.1f units = %.0f -> %.0f px): %s", part, block.label(), block.text("texture", "-"),
                            block.text("blend", "-"), block.text("face", "-"), block.lifetime(),
                            block.curve("size", 0).first(0), block.curve("size", 0).last(0),
                            block.curve("size", 0).first(0) * K, block.curve("size", 0).last(0) * K, left.getValue()));
                }
            }
            note(f("AC1 blocks: %d emitters + %d trails read; played %d; not played %d (each with its reason above; "
                            + "distortion emitters flagged by the exporter %d, the others on the Shimmer graph; mesh "
                            + "emitters %d: none); blocks in no part %d", file.getEmitters().size(), file.getTrails().size(),
                    played, notPlayed, countDistortion(file), countMesh(file), art.ungiven().size()));
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String key : block.keys()) {
                    if (!USED.contains(key)) {
                        notUsed.merge(key, block.all(key).size(), Integer::sum);
                    }
                }
            }
            note("AC1 lines of the blocks the code does not use, by name (count): " + notUsed);
            note("AC1 of these: locked_to_parent (0 or 1: whether the particles move with the bone after birth; the "
                    + "landing point does not move, so it changes nothing here), stretch_variance (the player reads "
                    + "stretch without a roll), texture_game (the game path, a name only); the rest are keys no player "
                    + "knows (ParticleFile.getUnknownKeys: " + file.getUnknownKeys() + ")");
            note("AC1 header lines not used by the player, by name (count): " + file.getUnused());
            note("AC1 read as the earlier skills read them: `type CircleEmitter` (sent straight out all round), "
                    + "`type CylinderEmitter` (played as a point emitter, as Molten Strike's: the cylinder's radius "
                    + "comes from the rig's bones cyl / cyl2, not in the file), `blend Multiplicitive` "
                    + "(ParticleBlend.MULTIPLY), `face ZLock` (standing: drawn facing the camera, over the creatures); "
                    + "the graphs Muddle, Ambient and IndirectLightMult are not drawn (the picture is drawn plain); an "
                    + "emitter on the Shimmer graph is left out (a bend, listed above); the rig's bone groups (out, "
                    + "base, cyldust, ring1, ring2) are not placed: rig.ast's bones are not exported, so every emitter "
                    + "starts at the effect's point (the player's feet at the takeoff, the landing point at the "
                    + "landing)");
        }

        // The earlier part whose phase `part` plays (the landing playing the takeoff's), or null.
        private static String sharedWith(LeapSlamArt art, String part) {
            for (String earlier : PARTS) {
                if (earlier.equals(part)) {
                    return null;
                }
                if (art.getPhase(earlier) == art.getPhase(part)) {
                    return earlier;
                }
            }
            return null;
        }

        private static int countDistortion(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isDistortion() ? 1 : 0;
            }
            return count;
        }

        private static int countMesh(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isMesh() ? 1 : 0;
            }
            return count;
        }

        // AC2: each block's part and start line, and each played emitter's numbers.
        private void emitterLines(LeapSlamArt art) {
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 part of " + each.getKey().label() + ": " + each.getValue());
            }
            note(f("AC2 why the takeoff and the landing: the file separates its parts = %b: every block starts at 0 s "
                    + "of rig.ao's one animation, leapslamnova, so nothing tells a takeoff part from a landing part; "
                    + "scope 3's rule for that case plays the whole effect at the takeoff, at the player's feet as the "
                    + "jump starts (unverified reading). The same animation's own events (rig.ao.json, translated by "
                    + "poe_data_tools) are the slam's: SoundEvents impact_$(#).ogg at 0.0154 s and "
                    + "Critical_Rock_$(#).ogg at 0.0308 s, a ScreenShake (300 Hz, amplitude 3, 0.12 s) and an "
                    + "\"Explosion\" WindEvent (0.3 s), so the whole effect plays again at the landing point when the "
                    + "slam lands, in place of the old placeholder flash (unverified as well: no table row says when the "
                    + "skill plays the file). The takeoff's play ends when the slam lands, so its dust is not left at "
                    + "the old feet (the takeoff part lasts the jump's %d updates in play; its full length, headless, "
                    + "is in AC3)", art.isSeparated(), MovementSkills.LEAP_UPDATES));
            for (String part : PARTS) {
                if (sharedWith(art, part) == null) {
                    emitterNumbers(art, part);
                } else {
                    note("AC2 " + part + ": the same emitters and numbers as the " + sharedWith(art, part)
                            + " (lines above), played again at the landing point when the slam lands");
                }
            }
            note("AC2 no emitter is played that the file does not name: the sources are the file's blocks started by "
                    + "rig.ao, minus the distortion ones");
        }

        private void emitterNumbers(LeapSlamArt art, String part) {
            ParticlePlayer.Phase phase = art.getPhase(part);
            ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
            runToEnd(play);
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                ParticleFile.Curve size = block.curve("size", 0);
                ParticleFile.Curve alpha = block.curve("alpha", 1);
                ParticleFile.Curve opacity = block.curve("opacity", 1);
                ParticleFile.Start start = block.starts().isEmpty() ? null : block.starts().get(0);
                String startText = start == null ? "none (0 s)" : f("%.3f s (animation %s, bone group %s, from %s)",
                        start.time(), start.animation(), start.boneGroup(), start.file());
                ParticlePlayer.Measured m = play.measured(source);
                double exact = block.curve("rate", 0).mean() * source.getDuration();
                note(f("AC2 %s: %s, source %s, index %d, texture %s, blend %s%s, type %s, face %s (drawn %s), "
                                + "rotation_lock %s; lifetime %.3f s (lifetime_variance %.3f s); rate %.3f/s x "
                                + "emitter_duration %.3f s = %.3f particles (rounded %d; born in one play %d); size %.3f at "
                                + "0, %.3f at 1 (= %.1f -> %.1f px, size_variance %.2f); alpha %.3f at 0, %.3f at 1 "
                                + "(opacity %.3f at 0, %.3f peak, %.3f at 1); start %s; part %s", part, block.label(),
                        block.source(), block.index(), block.texture(), block.blend(), source.isAdditive()
                                ? " (added light)" : source.isMultiply() ? " (multiplied)" : "", block.type(),
                        block.face(), source.isFlat() ? "flat, under the creatures" : "facing the camera, over the "
                                + "creatures", block.rotationLock(), block.lifetime(), block.lifetimeVariance(),
                        block.curve("rate", 0).mean(), source.getDuration(), exact, Math.round(exact), m.born,
                        size.first(0), size.last(0), size.first(0) * block.emitScale() * K,
                        size.last(0) * block.emitScale() * K, block.sizeVariance(), alpha.first(0), alpha.last(0),
                        opacity.first(0), opacity.largest(0), opacity.last(0), startText, part));
            }
        }

        // Plays a phase headless until it is over; the updates it took.
        private static int runToEnd(ParticlePlayer.Play play) {
            int updates = 0;
            while (!play.isOver() && updates < 2000) {
                play.update();
                updates++;
            }
            return updates;
        }

        // AC3: 400 plays of each part headless: each emitter's mean age at death, and the part's length.
        private void lifetimes(LeapSlamArt art) {
            int runs = 400;
            for (String part : PARTS) {
                ParticlePlayer.Phase phase = art.getPhase(part);
                java.util.List<ParticlePlayer.Source> sources = phase.getSources();
                if (sources.isEmpty()) {
                    note("AC3 " + part + ": no emitter played (none in the file), length 0 updates = the longest start "
                            + "+ emitter_duration + lifetime of its emitters (none: 0)");
                    continue;
                }
                int[] died = new int[sources.size()];
                double[] ageSum = new double[sources.size()];
                int lengthMin = Integer.MAX_VALUE;
                int lengthMax = 0;
                double lengthSum = 0;
                for (int s = 0; s < runs; s++) {
                    // Seeds far apart: java.util.Random's first draws of neighbouring seeds are close together.
                    ParticlePlayer.Play play = phase.play(0, 0, 0, 1000 + s * 7919L);
                    int length = runToEnd(play);
                    lengthMin = Math.min(lengthMin, length);
                    lengthMax = Math.max(lengthMax, length);
                    lengthSum += length;
                    for (int k = 0; k < sources.size(); k++) {
                        ParticlePlayer.Measured m = play.measured(sources.get(k));
                        died[k] += m.died;
                        ageSum[k] += m.ageAtDeathSum;
                    }
                }
                double nominal = 0;
                String longestName = "";
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Source source = sources.get(k);
                    double life = source.getLifetime();
                    double mean = ageSum[k] / Math.max(1, died[k]);
                    double end = source.getStartTime() + source.getDuration() + life;
                    if (end > nominal) {
                        nominal = end;
                        longestName = source.getBlock().label();
                    }
                    note(f("AC3 %s %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f (none: no "
                                    + "clamp, the expected mean is the lifetime); mean age at death %.4f s (%+.1f ms off "
                                    + "the lifetime: within one update, 17 ms = %b)", part, source.getBlock().label(),
                            died[k], runs, life, source.getLifetimeVariance(), mean, (mean - life) * 1000,
                            Math.abs(mean - life) <= 0.017));
                }
                int nominalUpdates = (int) Math.round(nominal / DT);
                note(f("AC3 %s length (updates from the start until its last particle is gone) over %d plays: %d-%d, "
                                + "mean %.1f; the file's longest start + emitter_duration + lifetime = %.3f s (%s) = %d "
                                + "updates; longest measured within 2 updates of it = %b", part, runs, lengthMin, lengthMax,
                        lengthSum / runs, nominal, longestName, nominalUpdates,
                        Math.abs(lengthMax - nominalUpdates) <= 2));
            }
            note(f("AC3 / scope 4 timing: the file's effect has no takeoff-to-landing time (one animation, every block "
                            + "at 0); the project's jump stays %d updates (%.0f ms, read on real footage by spec 124; the tables' cast time %d ms "
                            + "is not used by the jump: %d ms more); the effect plays from the jump's first update on, at "
                            + "the takeoff point, and outlasts the jump",
                    MovementSkills.LEAP_UPDATES, MovementSkills.LEAP_UPDATES * DT * 1000, GemType.LEAP_CAST_TIME_MILLIS,
                    GemType.LEAP_CAST_TIME_MILLIS - Math.round(MovementSkills.LEAP_UPDATES * DT * 1000)));
        }

        // AC4 and scope 6: the constants, the landing's size against the slam's radius.
        private void sizes(LeapSlamArt art) {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none that change the effect. LeapSlamArt: the folder, file and part "
                    + "names; SkillEffects: none (the plays' seeds come from the existing nextPlaySeed); ZoneScene: none. "
                    + "For the drawing speed only (AC8), none of which changes a size, time, colour or blend: "
                    + "Engine.ParticleRaster.SHARED_FROM_PIXELS = 5000 (a picture covering more screen pixels has its "
                    + "rows shared out to the cores) and MAXIMUM_PARTS = 8 (as ScreenDarkener's); "
                    + "ParticlePlayer.Source.cut: a pixel that moves a channel of 255 by less than half a step at the "
                    + "emitter's highest opacity is not drawn (it rounds to no change); ParticleBlend's 16-bit fixed "
                    + "point (65536): its integer sums are within one step of 255 of the float ones");
            ParticleFile.Emitter biggest = null;
            String biggestPart = "";
            for (String part : PARTS) {
                for (ParticlePlayer.Source source : art.getPhase(part).getSources()) {
                    if (source.isFlat() && (biggest == null || largest(source.getBlock()) > largest(biggest))) {
                        biggest = source.getBlock();
                        biggestPart = part;
                    }
                }
            }
            double radius = MovementSkills.leapRadius(skillOf(GemType.LEAP_SLAM).computeStats(player));
            if (biggest == null) {
                note("AC4 scope 6: no flat emitter played  <-- WRONG");
                return;
            }
            double px = largest(biggest) * K;
            note(f("AC4 scope 6 (the file's flat emitters play at the %s and again at the landing point): the biggest flat (XYLock) emitter played, %s (%s): at its largest size %.3f "
                            + "units x emit_scale %.4f x %.4f = %.1f px across, %.1f px from its centre to its edge; the "
                            + "slam's radius for the gem's level 1 (ZoneScene.leapRadius: GemType.LEAP_RADIUS %.0f px = 15 "
                            + "units x %.1f): %.1f px; difference %.1f px (%s, x%.2f); the picture is not resized",
                    biggestPart, biggest.label(), biggest.text("texture", "-"), biggest.curve("size", 0).largest(0),
                    biggest.emitScale(), K, px, px / 2, GemType.LEAP_RADIUS, Player.PIXELS_PER_UNIT, radius,
                    Math.abs(px / 2 - radius), px / 2 > radius ? "larger" : "smaller", px / 2 / radius));
        }

        private static double largest(ParticleFile.Emitter block) {
            return block.curve("size", 0).largest(0) * block.emitScale();
        }

        // AC7: two jumps' effects headless from the same seed, every particle's position 150 ms after the landing.
        private void sameSeed() {
            java.util.List<double[]> one = landHeadless(4242);
            java.util.List<double[]> two = landHeadless(4242);
            java.util.List<double[]> other = landHeadless(4243);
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
            note(f("AC7 two jumps' effects played headless (a new SkillEffects each, seed 4242: addLeapTakeoff at the "
                            + "same point, %d updates of the jump, addLeapSlam at the landing point), 150 ms (9 updates) "
                            + "after the landing: live particles %d and %d; %d of %d "
                            + "sampled values equal (x and y of the first %d particles): all equal %b; a third with seed "
                            + "4243 differs: %b", MovementSkills.LEAP_UPDATES, one.size(), two.size(), equal, sampled, sampled / 2,
                    equal == sampled && sampled == 32, differs));
        }

        private java.util.List<double[]> landHeadless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            ParticlePlayer.Play takeoffPlay = effects.getMovement().addLeapTakeoff(standX, standY, 0);
            for (int i = 0; i < MovementSkills.LEAP_UPDATES + 9; i++) {
                if (i == MovementSkills.LEAP_UPDATES) {
                    effects.getMovement().addLeapSlam(standX + JUMP, standY, GemType.LEAP_RADIUS, 0, takeoffPlay);
                }
                effects.update(java.util.List.of(), player, zone.getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
            }
            return effects.getMovement().leapPositions();
        }
    }

    // Spec 090 AC8: three Leap Slam jumps' effects started in the same update (test set-up, the effect only, no jump
    // and no hit): three takeoffs (SkillEffects.addLeapTakeoff) at three points of one area, and the jump's
    // LEAP_UPDATES later their three landings JUMP_PX on (addLeapSlam, ending the takeoffs). Again as soon as the
    // landings' effect is over (cycle()), so the effect plays all through the 300 measured updates.
    static class LeapSlamEffectFrameTime extends LeapScript {
        private static final double[][] LAYOUT = {{150, -40}, {150, 0}, {150, 40}};
        private static final double JUMP_PX = 300;
        private final java.util.List<ParticlePlayer.Play> takeoffs = new java.util.ArrayList<>();
        private int jumpStartedAt;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int peak;
        private int lastMade;
        private int triples;

        @Override
        protected String name() {
            return "leap_slam_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(10);
                wearVigilant(player, leapGem, null, null);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                zone.getCombat().seedSkillEffects(90);
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: every %d updates (the jump's %d, then the landing's "
                                + "effect) three Leap Slam jumps' effects: three takeoffs in the same update "
                                + "(SkillEffects.addLeapTakeoff) %s px from the player (along, aside), and %d updates later "
                                + "their three landings %.0f px further (addLeapSlam, each ending its takeoff); pictures "
                                + "made by the particle player before %d (prepared at loading: %d)", cycle(),
                        MovementSkills.LEAP_UPDATES, java.util.Arrays.deepToString(LAYOUT), MovementSkills.LEAP_UPDATES, JUMP_PX,
                        lastMade, zone.getEffects().getMovement().getLeapArt().countPictures()));
                costs();
                lastMade = ParticlePlayer.getImagesMade();
                landThree();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
        }

        // Where the drawing time goes: one effect played headless, each emitter drawn alone on a screen-sized
        // picture at every update of its life, timed (ms summed over its life).
        private void costs() {
            ParticlePlayer.Phase phase = zone.getEffects().getMovement().getLeapArt().getPhase(LeapSlamArt.TAKEOFF);
            java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                    Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = screen.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            long[] nanos = new long[phase.getSources().size()];
            for (int warm = 0; warm < 2; warm++) {
                java.util.Arrays.fill(nanos, 0);
                ParticlePlayer.Play play = phase.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0, 0, 7);
                while (!play.isOver()) {
                    play.update();
                    for (int k = 0; k < nanos.length; k++) {
                        ParticlePlayer.Source only = phase.getSources().get(k);
                        long start = System.nanoTime();
                        play.draw(canvas, true, s -> s == only);
                        play.draw(canvas, false, s -> s == only);
                        nanos[k] += System.nanoTime() - start;
                    }
                }
            }
            g.dispose();
            StringBuilder text = new StringBuilder();
            long total = 0;
            for (int k = 0; k < nanos.length; k++) {
                total += nanos[k];
                text.append(String.format(java.util.Locale.ROOT, "%s%s %.1f ms", k == 0 ? "" : "; ",
                        phase.getSources().get(k).getBlock().label(), nanos[k] / 1e6));
            }
            note(String.format(java.util.Locale.ROOT, "AC8 drawing cost of one effect over its whole life (66 updates), "
                    + "each emitter alone, headless: total %.1f ms (%.2f ms per update on average): %s", total / 1e6,
                    total / 1e6 / 66, text));
        }

        // Updates from one batch of jumps to the next: the jump, then the landing's whole effect (the file's longest
        // start + emitter_duration + lifetime).
        private int cycle() {
            ParticlePlayer.Phase landing = zone.getEffects().getMovement().getLeapArt().getPhase(LeapSlamArt.LANDING);
            return MovementSkills.LEAP_UPDATES + (int) Math.ceil(landing.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE
                    - 1e-9);
        }

        // Three jumps' takeoffs at once, and LEAP_UPDATES later their landings (each ending its takeoff), JUMP px on.
        private void landThree() {
            SkillEffects effects = zone.getEffects();
            takeoffs.clear();
            for (double[] offset : LAYOUT) {
                double[] at = turned(offset, 0);
                takeoffs.add(effects.getMovement().addLeapTakeoff(at[0], at[1], 0));
            }
            jumpStartedAt = counted;
            triples++;
        }

        private void landTheJumps() {
            SkillEffects effects = zone.getEffects();
            for (int k = 0; k < LAYOUT.length; k++) {
                double[] at = turned(new double[]{LAYOUT[k][0] + JUMP_PX, LAYOUT[k][1]}, 0);
                effects.getMovement().addLeapSlam(at[0], at[1], GemType.LEAP_RADIUS, 0, takeoffs.get(k));
            }
            takeoffs.clear();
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
            peak = Math.max(peak, effects.getMovement().countLeapParticles());
            counted++;
            if (counted == 18) {
                FrameCapture.request("leap_slam_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC8 shot leap_slam_effect_frame_time at +300 ms after the first "
                        + "three takeoffs: Leap Slam plays %d, live particles %d", effects.getMovement().countLeapPlays(),
                        effects.getMovement().countLeapParticles()));
            }
            if (!takeoffs.isEmpty() && counted - jumpStartedAt == MovementSkills.LEAP_UPDATES) {
                landTheJumps();
            }
            if (counted - jumpStartedAt == cycle() && counted < SAMPLE) {
                landThree();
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
            note(frameTimeSummary("AC8 three Leap Slam effects", measured));
            note(String.format(java.util.Locale.ROOT, "AC8 %d updates measured (the first left out), %d times three "
                            + "effects: average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over 50 = %b); peak "
                            + "live particles %d (under 600 = %b)", measured.size(), triples, average, average < 16.7,
                    worst, worst <= 50, peak, peak < 600));
            note(String.format(java.util.Locale.ROOT, "AC8 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
