package scenarios;

import Exile.effects.CrushEffects;
import Exile.actors.ActorSprite;
import Exile.actors.Creature;
import Exile.effects.EffectRig;
import Exile.combat.GemType;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.effects.ShieldCrushArt;
import Exile.effects.SkillEffects;
import Exile.combat.SkillStats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec030ShieldCrush.ShieldCrushScript;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 095-shield-crush-particle-effect:
// Play Shield Crush's swipe and waves from the game's particle data.
public final class Spec095ShieldCrushParticleEffect {
    private Spec095ShieldCrushParticleEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("shield_crush_effect", ShieldCrushEffect::new);
        registry.register("shield_crush_effect_frame_time", ShieldCrushEffectFrameTime::new);
    }

    // Spec 095: Shield Crush's effect from the game's particle file (ShieldCrushArt). The Marauder with the kit's
    // Splintered Tower Shield (as shield_crush_use) on open Strand sand uses Shield Crush aimed to the right at three
    // standing Drowned in the waves' bands (80, 140 and 200 px in front), once with the effect on, once with it off,
    // both from the same seeds.
    static class ShieldCrushEffect extends ShieldCrushScript {
        private static final long SEED = 95;
        private static final double[][] LAYOUT = {{80, 0}, {140, 0}, {200, 0}};
        private static final String[] NAMES = {"the Drowned at 80 px", "the Drowned at 140 px", "the Drowned at 200 px"};
        private static final double LIFE = 400;
        // Updates after the press until the use (about 30), the three waves and every effect (about 180) are over,
        // and a margin.
        private static final int RUN_UPDATES = 300;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private static final String[] PARTS = {ShieldCrushArt.SWIPE, ShieldCrushArt.WAVE};
        // AC5's pictures: updates after the use (0, 150, 300, 600 ms and 1 s).
        private static final int[] SHOT_AT = {0, 9, 18, 36, 60};
        private static final String[] SHOTS = {"shield_crush_a", "shield_crush_b", "shield_crush_c", "shield_crush_d",
                "shield_crush_e"};
        // The block keys the live player (ParticlePlayer.Source, Phase.add, GameMaterial) and ShieldCrushArt read;
        // any other is not used.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material", "mesh");
        private final Monster[] drowned = new Monster[3];
        private double standX;
        private double standY;
        private int run;
        private int tick;
        private int useTick = -1;
        private java.util.List<SkillEffects.Wave> seenWaves;
        private java.util.List<SkillEffects.Wave> watched;
        private final int[] hitTick = new int[3];
        private final int[] playStartTick = new int[3];
        private int lastGoneTick = -1;
        private double manaBefore;
        private double manaAfter;
        private final String[] report = new String[3];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "shield_crush_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                hitsAndMana();
                zone.getCombat().forceAttackRolls(true);
                wearShield(true);
                socketCrush(null);
                placeForTheUse();
                for (int i = 0; i < 3; i++) {
                    drowned[i] = addDrowned(standX + LAYOUT[i][0], standY + LAYOUT[i][1], 9501 + i, LIFE);
                }
                note(f("setup: the Strand, the Marauder, %s (armour %d) in the off hand, club sockets %s, Shield Crush in "
                                + "skill slot %d (key %s); the player at (%.0f, %.0f) on open sand, aimed to the right "
                                + "(0 degrees); three standing Drowned (life %.0f) at 80, 140 and 200 px in front (in "
                                + "wave bands 1+2, 2+3 and 3); every attack roll forced to hit; skill effects and damage "
                                + "rolls seeded with %d at the start of each run", shield.getName(), shield.getArmour(),
                        gemsOf(club), slotOf(GemType.SHIELD_CRUSH),
                        player.getSkillBar().getKeyName(slotOf(GemType.SHIELD_CRUSH)), standX, standY, LIFE, SEED));
                ShieldCrushArt art = zone.getEffects().getCrush().getCrushArt();
                fileLines(art);
                emitterLines(art);
                lifetimes(art);
                sizes(art);
                reachLines(art);
                threeUses();
                sameSeed();
            });
            for (int r = 1; r <= 2; r++) {
                int thisRun = r;
                then(1, () -> {
                    run = thisRun;
                    ShieldCrushArt.setShown(thisRun == 1);
                    player.respawn(standX, standY);
                    paintGroundAround(zone, player);
                    for (int i = 0; i < 3; i++) {
                        drowned[i].placeAt(standX + LAYOUT[i][0], standY + LAYOUT[i][1]);
                        drowned[i].refillLife();
                    }
                    aimRight();
                });
                then(20, this::aimRight);
                then(2, () -> {
                    zone.getCombat().seedSkillEffects(SEED);
                    zone.getCombat().seedDamageRandom(SEED);
                    seenWaves = zone.getCombat().getLog().getLastWaves();
                    watched = null;
                    useTick = -1;
                    lastGoneTick = -1;
                    java.util.Arrays.fill(hitTick, -1);
                    java.util.Arrays.fill(playStartTick, -1);
                    manaBefore = player.getMana();
                    note(f("run %d: the effect %s (ShieldCrushArt.setShown(%b)); seeds reset to %d; lives %s",
                            thisRun, thisRun == 1 ? "on" : "off", thisRun == 1, SEED, lives()));
                    pressKey(game, keyOf(GemType.SHIELD_CRUSH), true);
                });
                then(2, () -> pressKey(game, keyOf(GemType.SHIELD_CRUSH), false));
                then(RUN_UPDATES, () -> {
                });
                then(1, () -> report[thisRun] = runReport(thisRun));
            }
            then(1, () -> {
                ShieldCrushArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (the monsters each wave hit, each hit's damage, the "
                        + "hit updates, the mana, the lives after) = " + report[1].equals(report[2]));
                placeMouse(MOUSE_AWAY);
            });
        }

        // A spot of open sand where the player, the three Drowned and the waves' reach fit, aimed to the right.
        private void placeForTheUse() {
            double[][] starts = {{250, 250}, {0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150},
                    {500, 300}, {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            boolean found = false;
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
                    found = true;
                    break;
                }
            }
            if (!found) {
                note("setup: no open spot found for the whole set-up  <-- WRONG");
            }
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        // The cursor on the middle Drowned's line, to the right of the player.
        private void aimRight() {
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(standX + 140), zone.getCamera().toScreenY(standY)));
        }

        private String lives() {
            return f("%.2f, %.2f, %.2f of %.0f", drowned[0].getLife(), drowned[1].getLife(), drowned[2].getLife(), LIFE);
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (seenWaves == null) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (watched == null && zone.getCombat().getLog().getLastWaves() != seenWaves) {
                watched = zone.getCombat().getLog().getLastWaves();
                useTick = tick;
                manaAfter = player.getMana();
                // Off the Drowned, so no name plate covers the shots (the use is aimed already).
                placeMouse(MOUSE_AWAY);
            }
            if (watched == null) {
                return;
            }
            int since = tick - useTick;
            for (int w = 0; w < watched.size(); w++) {
                SkillEffects.Wave wave = watched.get(w);
                if (hitTick[w] < 0 && wave.hasHit()) {
                    hitTick[w] = since;
                }
                if (playStartTick[w] < 0 && wave.getPlay() != null) {
                    playStartTick[w] = since;
                }
            }
            if (run == 1) {
                for (int s = 0; s < SHOT_AT.length; s++) {
                    if (since == SHOT_AT[s]) {
                        effectShot(SHOTS[s], f("+%d ms after the use (%d updates)", SHOT_AT[s] * 1000 / 60,
                                SHOT_AT[s]));
                    }
                }
                for (int w = 0; w < watched.size(); w++) {
                    ParticlePlayer.Play play = watched.get(w).getPlay();
                    if (play != null && playStartTick[w] >= 0 && (since == playStartTick[w] + 9
                            || since == playStartTick[w] + 18)) {
                        int[] lit = lit(java.util.List.of(play), standX, standY, 0);
                        note(f("scope 4 wave %d at +%d ms after its start (age %d updates): its own effect drawn alone: "
                                        + "lit pixels %d, the farthest lit pixel along the aim line %d px from the player; "
                                        + "its band %.1f-%.1f px: ratio farthest / reach %.2f; its rig scaled x %.3f",
                                w + 1, (since - playStartTick[w]) * 1000 / 60, play.getAge(), lit[0], lit[1],
                                watched.get(w).getInner(), watched.get(w).getReach(),
                                lit[1] / watched.get(w).getReach(), play.getPathScale()));
                    }
                }
                if (lastGoneTick < 0 && playStartTick[2] >= 0 && effects.getCrush().countCrushPlays() == 0
                        && effects.getCrush().countCrushParticles() == 0) {
                    lastGoneTick = since;
                    double longest = effects.getCrush().getCrushArt().getPhase(ShieldCrushArt.WAVE).longestLife();
                    int limit = (int) Math.ceil(longest / DT - 1e-9) + 2;
                    note(f("AC3 the use's last particle gone %d updates after the use, %d after the last wave's start "
                                    + "(update %d); the wave part's longest life (start + emitter_duration + lifetime + "
                                    + "lifetime_variance) %.3f s = %d updates, + 2 = %d: within = %b", since,
                            since - playStartTick[2], playStartTick[2], longest, limit - 2, limit,
                            since - playStartTick[2] <= limit));
                    int[] lit = lit(effects.getCrush().getCrushPlays(), standX, standY, 0);
                    note(f("AC6 after the last effect ended: live Shield Crush particles %d, plays %d, lit pixels %d: "
                                    + "0 = %b; waves still listed %d", effects.getCrush().countCrushParticles(),
                            effects.getCrush().countCrushPlays(), lit[0], effects.getCrush().countCrushParticles() == 0 && lit[0] == 0,
                            zone.getCombat().countWaves()));
                }
                if (since == 60 + (int) Math.ceil(effects.getCrush().getCrushArt().getPhase(ShieldCrushArt.WAVE).longestLife()
                        / DT)) {
                    int[] lit = lit(effects.getCrush().getCrushPlays(), standX, standY, 0);
                    note(f("AC5 at 1 s + the longest life (%d updates after the use): lit pixels of the effect %d, live "
                            + "particles %d (0 expected = %b)", since, lit[0], effects.getCrush().countCrushParticles(), lit[0] == 0));
                }
            } else if (since == 9 && taken.add("shield_crush_no_effect")) {
                FrameCapture.request("shield_crush_no_effect");
                int[] lit = lit(effects.getCrush().getCrushPlays(), standX, standY, 0);
                note(f("AC5 shield_crush_no_effect: the effect off, +150 ms after the use (as shield_crush_b): Shield "
                                + "Crush plays %d, particles %d, lit pixels %d; waves hit so far %d; lives %s",
                        effects.getCrush().countCrushPlays(), effects.getCrush().countCrushParticles(), lit[0], countHit(), lives()));
            }
        }

        private int countHit() {
            int count = 0;
            for (SkillEffects.Wave wave : watched) {
                count += wave.hasHit() ? 1 : 0;
            }
            return count;
        }

        // An AC5 shot: the plays going on and the lit pixels of all of them drawn alone around the player.
        private void effectShot(String shot, String when) {
            if (!taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            SkillEffects effects = zone.getEffects();
            int[] lit = lit(effects.getCrush().getCrushPlays(), standX, standY, 0);
            StringBuilder plays = new StringBuilder();
            for (int w = 0; w < watched.size(); w++) {
                ParticlePlayer.Play play = watched.get(w).getPlay();
                plays.append(f("; wave %d %s", w + 1, play == null ? (watched.get(w).hasHit() ? "hit, no play"
                        : "not out yet") : f("playing, age %d updates, live particles %d, over %b", play.getAge(),
                        play.countParticles(), play.isOver())));
            }
            note(f("AC5 %s: %s; the player at (%.0f, %.0f); swipe plays started %d (its part plays %d emitters), wave "
                            + "plays started %d%s; Shield Crush plays going on %d, live particles %d; lit pixels of the "
                            + "effect drawn alone around the player %d (farthest along the aim %d px)%s; lives %s", shot,
                    when, player.getFeetX(), player.getFeetY(), effects.getCrush().countCrushSwipesStarted(),
                    effects.getCrush().getCrushArt().getPhase(ShieldCrushArt.SWIPE).getSources().size(),
                    effects.getCrush().countCrushWavesStarted(), plays, effects.getCrush().countCrushPlays(), effects.getCrush().countCrushParticles(),
                    lit[0], lit[1], lit[0] == 0 && effects.getCrush().countCrushParticles() > 0
                            ? " (0 while particles live: their alpha curves are near 0 at this age)" : "", lives()));
        }

        // The plays drawn alone (both layers) on a mid-grey probe centred on (x, y): the pixels changed by more than 25
        // of 255 in a channel, and the farthest of them along the line from (x, y) toward `angle` (within 2 px of it).
        static int[] lit(java.util.List<ParticlePlayer.Play> plays, double x, double y, double angle) {
            int side = 900;
            java.awt.image.BufferedImage probe = new java.awt.image.BufferedImage(side, side,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = probe.createGraphics();
            g.setColor(new java.awt.Color(128, 128, 128));
            g.fillRect(0, 0, side, side);
            g.translate(side / 2.0 - x, side / 2.0 - y);
            Engine.Canvas canvas = new Engine.Canvas(g, probe);
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, true);
            }
            for (ParticlePlayer.Play play : plays) {
                play.draw(canvas, false);
            }
            g.dispose();
            int count = 0;
            for (int py = 0; py < side; py++) {
                for (int px = 0; px < side; px++) {
                    count += isLit(probe.getRGB(px, py)) ? 1 : 0;
                }
            }
            int far = 0;
            for (int d = 0; d < side / 2; d++) {
                for (int across = -2; across <= 2; across++) {
                    int px = (int) Math.round(side / 2.0 + d * Math.cos(angle) - across * Math.sin(angle));
                    int py = (int) Math.round(side / 2.0 + d * Math.sin(angle) + across * Math.cos(angle));
                    if (px >= 0 && py >= 0 && px < side && py < side && isLit(probe.getRGB(px, py))) {
                        far = d;
                    }
                }
            }
            return new int[]{count, far};
        }

        static boolean isLit(int rgb) {
            int change = Math.max(Math.abs(((rgb >> 16) & 255) - 128), Math.max(Math.abs(((rgb >> 8) & 255) - 128),
                    Math.abs((rgb & 255) - 128)));
            return change > 25;
        }

        // AC6: what the use did, the same text for both runs when the gameplay is the same.
        private String runReport(int thisRun) {
            if (watched == null) {
                return "run " + thisRun + ": no use  <-- WRONG";
            }
            StringBuilder text = new StringBuilder(f("mana %.4f before the press, %.4f on the use's update",
                    manaBefore, manaAfter));
            for (int w = 0; w < watched.size(); w++) {
                SkillEffects.Wave wave = watched.get(w);
                text.append(f("; wave %d (band %.1f-%.1f px) hit on update +%d of the use, hurt", wave.getNumber(),
                        wave.getInner(), wave.getReach(), hitTick[w]));
                if (wave.getHurt().isEmpty()) {
                    text.append(" none");
                }
                for (int k = 0; k < wave.getHurt().size(); k++) {
                    Monster monster = wave.getHurt().get(k);
                    int which = java.util.Arrays.asList(drowned).indexOf(monster);
                    text.append(f(" [%s: %.4f physical]", which < 0 ? "a monster" : NAMES[which],
                            wave.getHits().get(k).total()));
                }
            }
            text.append("; lives after ").append(lives());
            return text.toString();
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used.
        private void fileLines(ShieldCrushArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            java.util.List<String> notes = new java.util.ArrayList<>();
            java.util.List<String> starts = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(ShieldCrushArt.PARTICLE_FILE)) {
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
                    } else if (line.startsWith("from ")) {
                        starts.add(line.substring("from ".length()));
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 could not read " + ShieldCrushArt.PARTICLE_FILE + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d): read = counted %b", file.getPath(), file.getLines(), file.getEmitters().size(),
                    file.getCountedEmitters(), file.getTrails().size(), file.declaredCount("trails"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 start files: " + String.join(", ", starts) + "; shield_swipe.epk is given as a start file too: "
                    + "shield_swipe.ao does not name it, and the .epk names only shield_swipe.ao (nothing new); there is "
                    + "no wave.epk (the tool finds no such file)");
            note("AC1 the file's note lines: " + String.join(" | ", notes));
            note("AC1 left out (fire variants of shield_crush_alt_x, T:activeskills r1748): "
                    + "metadata/effects/spells/shield_waves/fire_shield_swipe.ao (T:miscanimated r5704 ShieldWaveSwipeFire) "
                    + "and fire_wave.ao (r5699 ShieldWaveConeFire), with their pet/fire_shield_swipe/ and pet/fire_wave/ "
                    + "emitters: not exported");
            note("AC1 visited " + visited.size() + ": " + String.join("; ", visited));
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(ShieldCrushArt.FOLDER + texture)
                        != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s)", textures.size(), present,
                    present == textures.size(), list));
            int played = 0;
            int notPlayed = 0;
            for (String part : PARTS) {
                ParticlePlayer.Phase phase = art.getPhase(part);
                StringBuilder playing = new StringBuilder();
                for (ParticlePlayer.Source source : phase.getSources()) {
                    playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
                    played++;
                }
                note(f("AC1 part %s: played %d%s", part, phase.getSources().size(), phase.getSources().isEmpty()
                        ? ": no flat or camera-facing emitter of the file starts there" : ": " + playing));
                for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                    ParticleFile.Emitter block = left.getKey();
                    notPlayed++;
                    note(f("AC1 part %s not played: %s (%s, texture %s, material %s, mesh %s, face %s, lifetime %.2f s, "
                                    + "size %.2f -> %.2f units): %s", part, block.label(),
                            block.isTrail() ? "trail" : "emitter", block.text("texture", "-"),
                            block.text("material", "-"), block.text("mesh", "-"), block.text("face", "-"),
                            block.lifetime(), block.curve("size", 0).first(0), block.curve("size", 0).last(0),
                            left.getValue()));
                }
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                if (each.getValue().startsWith("not played")) {
                    notPlayed++;
                    note("AC1 not played (no part): " + each.getKey().label() + ": " + each.getValue());
                }
            }
            java.util.List<String> meshes = new java.util.ArrayList<>();
            java.util.List<String> distortions = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : file.getEmitters()) {
                if (block.isMesh()) {
                    meshes.add(block.label() + " (" + block.text("mesh", "-") + ")");
                }
                if (block.isDistortion()) {
                    distortions.add(block.label() + " (" + block.text("material", "-") + ")");
                }
            }
            note(f("AC1 blocks: %d emitters + %d trails read; played %d; not played %d (each with its reason above); "
                            + "mesh emitters %d: %s; distortion emitters %d: %s; trails %d; blocks in no part %d",
                    file.getEmitters().size(), file.getTrails().size(), played, notPlayed, meshes.size(),
                    String.join(", ", meshes), distortions.size(), String.join(", ", distortions),
                    file.getTrails().size(), art.ungiven().size()));
            note("AC1 the swipe: shield_swipe.ao's only emitters (midline.pet #0-2) are meshes: two on "
                    + "cleaveGeo01.fmt (swipe.mat, a Basic_Slash arc tinted 1 / 0.43 / 0.33, and swipe_distort.mat, its "
                    + "Shimmer bend) and one on halfsphere01.fmt (sphere_shimmer.mat, a Shimmer bend). The slash "
                    + "(midline #0) is drawn as its mesh seen from above (MeshPicture, ShieldCrushArt.slash: the kept "
                    + "copies cleavegeo01.fmt.json, poe_data_tools translate, and swipe.mat, game bytes); the two "
                    + "Shimmer bends are distortions, not drawn");
            note("AC1 the wave's ground band (grd_fwdline.pet #0, grd_cone_scratch.mat): a mesh, 60_cone.fmt, drawn as "
                    + "its mesh seen from above, flat under the creatures (ShieldCrushArt.cone: the kept copies "
                    + "60_cone.fmt.json, grd_cone_scratch.mat and its own graph grd_cone_scratch.fxgraph, game bytes, and "
                    + "the graph's two pictures grd_scratch_colour_dxt5.png / grd_scratch_masks_dxt5.png, poe_data_tools "
                    + "dump-art)");
            for (String line : art.getMeshLog()) {
                note("AC1 mesh read: " + line);
            }
            note("AC1 mesh texture coordinates: the translation's `uv` values of both meshes do not read (they rise "
                    + "by 0.00002 from one vertex to the next: 0.00052, 0.00054, ... on cleaveGeo01, -0.0092, -0.0094, "
                    + "... on 60_cone, whatever the vertex's place), so each mesh is mapped by its own shape round the "
                    + "origin: the ring's angle and width (slash), the fan's distance and angle (band); unverified");
            for (String line : art.getWaveRig().getLog()) {
                note("AC1 rig read: " + line);
            }
            note(f("AC1 the wave's rig: wave.ao.json (poe_data_tools translate of wave.ao), wave.ast.json (translate of "
                    + "wave.ast), wave.ast.tracks.bin (wave.ast's keyframes unpacked by "
                    + "C:/Projects/poe-extract/scripts/ast_tracks.py, game bytes) and wave.amd.json (translate of "
                    + "wave.amd), kept beside the file; the ground band's end %s at %.1f units, which each wave's rig is "
                    + "scaled to (its reach)", art.getRigReachBone(), art.getRigReach()));
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String k : block.keys()) {
                    if (!USED.contains(k)) {
                        notUsed.merge(k, block.all(k).size(), Integer::sum);
                    }
                }
            }
            note("AC1 lines of the blocks the code does not use, by name (count): " + notUsed);
            note("AC1 of these: texture_game (the game path, a name only), stretch_variance (stretch is read without a "
                    + "roll), offset (the emitter's offset from its bone: only the swipe's halfsphere, not drawn, has one), "
                    + "and keys no player knows (ParticleFile.getUnknownKeys: " + file.getUnknownKeys()
                    + "); of the `raw` lines (the exporter's unread fields) only `raw blend_mode` is used (below), the "
                    + "rest (lock_mode, emit_interval, priority, colour_variance, ...) are not");
            note("AC1 header lines not used by the player, by name (count): " + file.getUnused());
            note("AC1 added to the reader, generically (spec 095 scope 2): (1) ParticleFile.blend(): a block with no "
                    + "`blend` line reads its `raw blend_mode` (this file's blocks name their blend only there; "
                    + "`Additive` read as the older `AdditiveBlend`): the ring is added light, the sparks AlphaTest, "
                    + "the smoke DownScaledAlphaBlend; in the other skills' files only four Shield Charge mesh blocks "
                    + "(not played) carry it; (2) GameMaterial.flipbookGrid / playsFlipbookOnce / albedoChannel and "
                    + "the graph Mask_AlbedoLuminance_ByAlphaFix: the smoke's material smoke_flipbook_ipct.mat (copy "
                    + "kept beside the file, game bytes) sets `03. Number of Frames X & Y` = 5, 5 where the file says "
                    + "`frames 1 1`; its graph Basic_FlipbookSmoke.fxgraph (copy kept, game bytes) samples it with "
                    + "SampleFlipbookOnce2 (first frame to last over the life) and links the picture's green channel "
                    + "(`rgba` swizzle y) to AlbedoColor xyz (a grey smoke); Mask_AlbedoLuminance_ByAlphaFix makes the "
                    + "alpha from that brightness (drawn as LuminanceAlphaSmoothStep; its `Luminance Smoothstep` 0.5 / "
                    + "0.2 not read); (3) LuminanceAlphaSmoothStep2 (the ring's and the sparks' graph) read as "
                    + "LuminanceAlphaSmoothStep: the picture's brightness is its see-through (the spark picture is a "
                    + "white dot on black: without it the black square was drawn, a dark streak). No other skill's "
                    + "file names these graphs; (4) ParticleFile.PET_BLENDS: the .pet blend names the player reads "
                    + "(Additive -> AdditiveBlend; the others keep their name); (5) EffectRig, Source.setPath and "
                    + "Play.setPathScale: an emitter born on its effect's rig; (6) MeshPicture and Phase.addMesh: a mesh "
                    + "emitter drawn as its mesh seen from above; (7) Source.setAtLeastOne (below); (8) "
                    + "GameMaterial.finalMaskPicture: the end glow's beam_grad.mat (copy kept, game bytes) multiplies "
                    + "its picture by AddMask_TexFinal's `Mask_tex` gradient_radial_06 (red channel, `Use_R_channel` "
                    + "1; PNG by poe_data_tools dump-art): without it the glow's dim square edge, x 25 HDR, drew a "
                    + "bright square. No other skill's file names AddMask_TexFinal");
            note("AC1 read as the earlier skills read them: `DownScaledAlphaBlend` and `AlphaTest` drawn as see-through "
                    + "pictures (AlphaTest cut at alpha 0.5), `face NoLock` / `XZLock` / `FaceCamera` (standing: drawn "
                    + "facing the camera, over the creatures); not drawn (the picture is drawn plain): the smoke's "
                    + "normal map, SSS, scene lighting and its `Final Intensity` 0.1 / 0.22 (a lit material; the "
                    + "game's lighting is out of scope), the graphs SoftAlphaParticle, WorldSpace_MuddleTex, "
                    + "HeightMapProject, the band's lighting (SpecGlossPbrMaterial) and the slash's scroll and emissive");
        }

        // AC2: each block's part and start line, and each played emitter's numbers.
        private void emitterLines(ShieldCrushArt art) {
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 part of " + each.getKey().label() + ": " + each.getValue());
            }
            note("AC2 why the swipe and the wave: by effect file (T:miscanimated r5703 ShieldWaveSwipe = shield_swipe.ao, "
                    + "r5698 ShieldWaveCone = wave.ao). Every start line names the effect's own animation `once` (both "
                    + ".ao files' default_animation) and a bone group of its own rig (midline; grd_fwdline, "
                    + "mid_movegrdline, L_movegrdline, R_movegrdline, end_fwdline): each block plays at its start time "
                    + "(0 s for the swipe; 0.1125 s for the ground parts, 0.2993 s for the end burst) from the point "
                    + "the skill was used, facing the aim; a wave block is born on the first bone of its bone group on "
                    + "wave.ao's rig (EffectRig), the swipe's on its rig's root (shield_swipe.ao's only bone, still: "
                    + "swipe.ast holds one root track, scale 1, no move), the point of the use");
            EffectRig rig = art.getWaveRig();
            for (ParticlePlayer.Source source : art.getPhase(ShieldCrushArt.WAVE).getSources()) {
                if (source.getPath() == null) {
                    note("AC2 rig: " + source.getBlock().label() + " not placed on the rig (at the play's point)");
                    continue;
                }
                double t0 = source.getStartTime();
                double t1 = t0 + source.getDuration();
                double[] a = source.getPath().at(t0);
                double[] b = source.getPath().at(t1);
                StringBuilder bands = new StringBuilder();
                for (int w = 0; w < CrushEffects.WAVE_REACH.length; w++) {
                    double scale = art.pathScale(CrushEffects.WAVE_REACH[w]);
                    bands.append(f("%swave %d (reach %.0f px) x %.3f: %.1f -> %.1f px", w == 0 ? "" : "; ", w + 1,
                            CrushEffects.WAVE_REACH[w], scale, -a[1] * scale * K, -b[1] * scale * K));
                }
                note(f("AC2 rig: %s born on %s: at %.4f s (its start) %.1f units ahead, at %.4f s (start + "
                                + "emitter_duration) %.1f units ahead (%.1f -> %.1f px unscaled); scaled to the bands: %s",
                        source.getBlock().label(), source.getPathName(), t0, -a[1], t1, -b[1], -a[1] * K, -b[1] * K,
                        bands));
            }
            if (rig.isLoaded()) {
                StringBuilder path = new StringBuilder();
                for (int frame = 0; frame <= 30; frame += 5) {
                    double[] p = rig.point("aux_move_midpt", frame / 60.0);
                    path.append(f("%sframe %d (%.3f s) y %.2f", frame == 0 ? "" : ", ", frame, frame / 60.0, p[1]));
                }
                note("AC2 rig keyframes read: aux_move_midpt " + path + "; aux_end_midpt y "
                        + f("%.1f", rig.point("aux_end_midpt", 0)[1]) + ", aux_end_fwdpt y "
                        + f("%.1f", rig.point("aux_end_fwdpt", 0)[1]) + ", aux_move_midfwdpt y at the end "
                        + f("%.2f", rig.point("aux_move_midfwdpt", rig.getLengthSeconds())[1]));
            }
            for (String part : PARTS) {
                for (ParticlePlayer.Source source : art.getPhase(part).getSources()) {
                    if (source.isAtLeastOne()) {
                        note(f("AC2 %s %s: rate %.3f/s x emitter_duration %.3f s = %.3f particle: born one at its "
                                        + "start (Source.setAtLeastOne, this skill's own rule, UNVERIFIED: the game's rule "
                                        + "for a 0.1-particle count is not read; the file's single-shot pattern, 10/s over "
                                        + "0.01 s, is the swipe's only drawn emitter, which would otherwise never show; the "
                                        + "player's rounding would give none; other skills unchanged)", part,
                                source.getBlock().label(), source.getRate(), source.getDuration(),
                                source.getRate() * source.getDuration()));
                    }
                }
            }
            for (String part : PARTS) {
                emitterNumbers(art, part);
            }
            note("AC2 no emitter is played that the file does not name: the sources are the file's blocks started by "
                    + "the two .ao files, minus the mesh and distortion ones");
        }

        private void emitterNumbers(ShieldCrushArt art, String part) {
            ParticlePlayer.Phase phase = art.getPhase(part);
            ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
            runToEnd(play);
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                ParticleFile.Curve size = block.curve("size", 0);
                ParticleFile.Curve alpha = block.curve("alpha", 1);
                ParticleFile.Start start = block.starts().get(0);
                ParticlePlayer.Measured m = play.measured(source);
                double exact = block.curve("rate", 0).mean() * source.getDuration();
                note(f("AC2 %s: %s, source %s, index %d, texture %s, blend %s%s, type %s, face %s (drawn %s); lifetime "
                                + "%.3f s (lifetime_variance %.3f s); rate %.3f/s x emitter_duration %.3f s = %.3f "
                                + "particles (born in one play %d)%s; size %.3f at 0, %.3f at 1 (x emit_scale %.3f = %.1f "
                                + "-> %.1f px, size_variance %.2f); alpha %.3f at 0, %.3f at 1; start `%s %s %s %s`; part %s",
                        part, block.label(), block.source(), block.index(), block.texture(), block.blend(),
                        source.isAdditive() ? " (added light)" : source.isMultiply() ? " (multiplied)" : "",
                        block.type(), block.face(), source.isFlat() ? "flat, under the creatures"
                                : "facing the camera, over the creatures", block.lifetime(), block.lifetimeVariance(),
                        block.curve("rate", 0).mean(), source.getDuration(), exact, m.born,
                        block.number("infinite", 0) != 0 ? " (continuous)" : "", size.first(0), size.last(0),
                        block.emitScale(), size.first(0) * block.emitScale() * K, size.last(0) * block.emitScale() * K,
                        block.sizeVariance(), alpha.first(0), alpha.last(0), start.time(), start.animation(),
                        start.boneGroup(), start.file(), part));
            }
        }

        private static int runToEnd(ParticlePlayer.Play play) {
            int updates = 0;
            while (!play.isOver() && updates < 2000) {
                play.update();
                updates++;
            }
            return updates;
        }

        // AC3: 400 plays of each part headless: each emitter's mean age at death against its lifetime (or the mean of
        // its rolled lifetimes clamped to one update), and the part's length.
        private void lifetimes(ShieldCrushArt art) {
            for (String part : PARTS) {
                ParticlePlayer.Phase phase = art.getPhase(part);
                java.util.List<ParticlePlayer.Source> sources = phase.getSources();
                if (sources.isEmpty()) {
                    note("AC3 " + part + ": no emitter played, nothing to time");
                    continue;
                }
                int runs = 400;
                int[] died = new int[sources.size()];
                double[] ageSum = new double[sources.size()];
                int lengthMax = 0;
                double lengthSum = 0;
                for (int s = 0; s < runs; s++) {
                    // Seeds far apart: java.util.Random's first draws of neighbouring seeds are close together.
                    ParticlePlayer.Play play = phase.play(0, 0, 0, 1000 + s * 7919L);
                    int length = runToEnd(play);
                    lengthMax = Math.max(lengthMax, length);
                    lengthSum += length;
                    for (int k = 0; k < sources.size(); k++) {
                        ParticlePlayer.Measured m = play.measured(sources.get(k));
                        died[k] += m.died;
                        ageSum[k] += m.ageAtDeathSum;
                    }
                }
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Source source = sources.get(k);
                    double life = source.getLifetime();
                    double variance = source.getLifetimeVariance();
                    // The expected mean of the rolls max(one update, lifetime + u x variance), u uniform in -1..1.
                    double expected = 0;
                    int points = 10000;
                    for (int i = 0; i < points; i++) {
                        double u = -1 + 2 * (i + 0.5) / points;
                        expected += Math.max(DT, life + u * variance);
                    }
                    expected /= points;
                    double mean = ageSum[k] / Math.max(1, died[k]);
                    note(f("AC3 %s %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f s (read as "
                                    + "seconds either way, uniform, as spec 087's player; the shortest roll %.3f s, %s); "
                                    + "expected mean %.4f s; mean age at death %.4f s (%+.1f ms off the expected mean: "
                                    + "within one update, 17 ms = %b)", part, source.getBlock().label(), died[k], runs,
                            life, variance, life - variance, life - variance >= DT ? "over one update: no clamp"
                                    : "under one update: clamped to one", expected, mean, (mean - expected) * 1000,
                            Math.abs(mean - expected) <= 0.017));
                }
                double longest = phase.longestLife();
                note(f("AC3 %s length (updates from the start until its last particle is gone) over %d plays: mean "
                                + "%.1f, longest %d; the file's longest start + emitter_duration + lifetime + variance = "
                                + "%.3f s = %d updates: the longest within 2 updates of it = %b", part, runs,
                        lengthSum / runs, lengthMax, longest, (int) Math.round(longest / DT),
                        Math.abs(lengthMax - Math.round(longest / DT)) <= 2));
            }
        }

        // AC4 and scope 7: the constants, the biggest emitter of each part against the player's height.
        private void sizes(ShieldCrushArt art) {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note(f("AC4 constants the change adds: none that change the effect. ShieldCrushArt: the folder, file and "
                    + "part names, the effect file names that pick the part (shield_swipe.ao / .epk: swipe; wave.ao: "
                    + "wave), WARM_UP_LIMIT = 220 updates (a warm-up play's longest run at loading; the wave part lasts "
                    + "%d updates: AC3; warm-up took %.0f ms); SkillEffects: none (the seeds come from the existing "
                    + "nextPlaySeed; each wave's rig scale is its band's reach over the rig's own, ShieldCrushArt."
                    + "pathScale, both read); the mesh and rig readers type in no number (the graph's constants, the "
                    + "sockets, keyframes and lengths are read from the kept files)",
                    (int) Math.round(art.getPhase(ShieldCrushArt.WAVE).longestLife() / DT), art.getWarmUpMillis()));
            note("AC4 constants removed with the old arc drawing: SkillEffects.WAVE_GROW_UPDATES (6) and WAVE_UPDATES "
                    + "(18), with the Wave's `shown` counter and the arc's two colours (240, 220, 170 / 255, 250, 225); "
                    + "a wave leaves SkillEffects' list on the update it hits (its play goes on in the plays' list). "
                    + "WAVE_REACH, WAVE_INNER, WAVE_ANGLE_DEGREES and WAVE_GAP_UPDATES (spec 030's rules) stay");
            ActorSprite sprite = player.getSprite(Creature.State.IDLE);
            int frameHeight = sprite.getFrameHeight();
            for (String part : PARTS) {
                ParticleFile.Emitter biggest = null;
                double biggestPx = 0;
                for (ParticlePlayer.Source source : art.getPhase(part).getSources()) {
                    double[] mesh = source.getMeshDrawnSize();
                    double across = mesh != null ? Math.max(mesh[0], mesh[1]) : largest(source.getBlock()) * K;
                    if (mesh != null) {
                        // A mesh emitter's `size` is a scale of its mesh: its drawn size is the mesh's extent x size
                        // x emit_scale x PX_PER_WORLD_UNIT, the picture MeshPicture paints at its largest size.
                        note(f("AC4 scope 7 %s mesh %s (%s): size %.3f (a scale of the mesh) x emit_scale %.3f x %.4f "
                                        + "= %.4f px per mesh unit; drawn from above as a picture %.0f x %.0f px (%.1f px "
                                        + "from the mesh origin to its farthest corner; before the ground's squash "
                                        + "ParticlePlayer.FLAT %.2f): %.0f px across, ratio to the player's sprite "
                                        + "frame height %d px %.2f", part, source.getBlock().label(),
                                source.getBlock().text("mesh", "-"), source.getBlock().curve("size", 0).largest(0),
                                source.getBlock().emitScale(), K, source.getMeshPxPerUnit(), mesh[0], mesh[1], mesh[2],
                                ParticlePlayer.FLAT, across, frameHeight, across / frameHeight));
                    }
                    if (biggest == null || across > biggestPx) {
                        biggest = source.getBlock();
                        biggestPx = across;
                    }
                }
                if (biggest == null) {
                    note(f("AC4 scope 7 %s: no emitter played in this part; the player's sprite frame is %d px high",
                            part, frameHeight));
                    continue;
                }
                if (biggest.text("mesh", null) != null) {
                    note(f("AC4 scope 7 %s: the biggest emitter played, %s, a mesh drawn from above: %.0f px across "
                                    + "(line above); the player's sprite frame height %d px: ratio %.2f; the picture is "
                                    + "not resized", part, biggest.label(), biggestPx, frameHeight,
                            biggestPx / frameHeight));
                    continue;
                }
                double px = largest(biggest) * K;
                double withRoll = (biggest.curve("size", 0).largest(0) + biggest.sizeVariance()) * biggest.emitScale()
                        * K;
                note(f("AC4 scope 7 %s: the biggest emitter played, %s (%s, face %s): its largest size %.3f units x "
                                + "emit_scale %.3f x %.4f = %.1f px across (%.1f px with the largest size roll +%.2f "
                                + "units); the player's sprite frame height %d px: ratio %.2f; the picture is not resized",
                        part, biggest.label(), biggest.text("texture", "-"), biggest.face(),
                        biggest.curve("size", 0).largest(0), biggest.emitScale(), K, px, withRoll,
                        biggest.sizeVariance(), frameHeight, px / frameHeight));
            }
        }

        private static double largest(ParticleFile.Emitter block) {
            return block.curve("size", 0).largest(0) * block.emitScale();
        }

        // Scope 4, headless: one wave play from the player's point, aimed to the right, at +150 ms after its start;
        // the live run's waves are logged the same way (`scope 4 wave N`).
        private void reachLines(ShieldCrushArt art) {
            ParticlePlayer.Phase phase = art.getPhase(ShieldCrushArt.WAVE);
            if (phase.getSources().isEmpty()) {
                note("scope 4: no wave emitter played  <-- WRONG");
                return;
            }
            for (int w = 0; w < CrushEffects.WAVE_REACH.length; w++) {
                ParticlePlayer.Play play = phase.play(standX, standY, 0, 4242);
                double scale = art.pathScale(CrushEffects.WAVE_REACH[w]);
                play.setPathScale(scale);
                StringBuilder at = new StringBuilder();
                // Its first update on the frame it starts (as SkillEffects.updateWaves), then 150, 300 and 500 ms.
                int done = 0;
                for (int mark : new int[]{10, 19, 31}) {
                    while (done < mark) {
                        play.update();
                        done++;
                    }
                    int[] lit = lit(java.util.List.of(play), standX, standY, 0);
                    at.append(f("%s+%d ms: lit pixels %d, farthest along the aim %d px (ratio to the reach %.2f)",
                            at.length() == 0 ? "" : "; ", (mark - 1) * 1000 / 60, lit[0], lit[1],
                            lit[1] / CrushEffects.WAVE_REACH[w]));
                }
                note(f("scope 4 headless (seed 4242) wave %d, band %.0f-%.0f px, rig scaled x %.3f (%.0f px / (%.1f "
                                + "units x %.4f)): %s", w + 1, CrushEffects.WAVE_INNER[w], CrushEffects.WAVE_REACH[w],
                        scale, CrushEffects.WAVE_REACH[w], art.getRigReach(), K, at));
            }
        }

        // AC7: three uses in a row, one every 400 ms (24 updates), headless (a new SkillEffects, no monster): the
        // updates the swipes and the nine waves start, against their hits.
        private void threeUses() {
            SkillEffects effects = new SkillEffects();
            effects.seed(SEED);
            SkillStats stats = skillOf(GemType.SHIELD_CRUSH).computeStats(player);
            java.util.List<SkillEffects.Wave> all = new java.util.ArrayList<>();
            java.util.Map<SkillEffects.Wave, Integer> hitAt = new java.util.HashMap<>();
            java.util.Map<SkillEffects.Wave, Integer> playAt = new java.util.HashMap<>();
            StringBuilder events = new StringBuilder();
            for (int u = 0; u < 48 + 400; u++) {
                if (u % 24 == 0 && u / 24 < 3) {
                    int swipesBefore = effects.getCrush().countCrushSwipesStarted();
                    all.addAll(effects.getCrush().sendWaves(standX, standY, 0, stats));
                    events.append(f("%suse %d on update %d: swipe plays started %d", events.length() == 0 ? "" : "; ",
                            u / 24 + 1, u, effects.getCrush().countCrushSwipesStarted() - swipesBefore));
                }
                // As ZoneScene's update: the use (above, in updateAttack), the plays, then the waves.
                effects.update(java.util.List.of(), player, zone.getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
                effects.getCrush().updateWaves(java.util.List.of(), (monster, hit, s) -> false);
                for (SkillEffects.Wave wave : all) {
                    if (!hitAt.containsKey(wave) && wave.hasHit()) {
                        hitAt.put(wave, u);
                    }
                    if (!playAt.containsKey(wave) && wave.getPlay() != null) {
                        playAt.put(wave, u);
                        events.append(f("; use %d wave %d play started on update %d (live plays after it %d)",
                                all.indexOf(wave) / 3 + 1, wave.getNumber(), u, effects.getCrush().countCrushPlays()));
                    }
                }
            }
            int same = 0;
            for (SkillEffects.Wave wave : all) {
                same += playAt.containsKey(wave) && playAt.get(wave).equals(hitAt.get(wave)) ? 1 : 0;
            }
            note("AC7 three uses 400 ms apart (headless, sendWaves every 24 updates): " + events);
            note(f("AC7 uses %d; swipe plays started %d of 3 (the swipe part plays %d emitter: the slash mesh); wave "
                            + "plays started %d of 9; each wave's play "
                            + "started on the update of its own hit: %d of %d = %b; live plays at the end %d",
                    effects.getCrush().countCrushUses(), effects.getCrush().countCrushSwipesStarted(),
                    effects.getCrush().getCrushArt().getPhase(ShieldCrushArt.SWIPE).getSources().size(),
                    effects.getCrush().countCrushWavesStarted(), same, all.size(), same == all.size() && all.size() == 9,
                    effects.getCrush().countCrushPlays()));
        }

        // AC8: two uses' effects headless from the same seed, every particle's position 300 ms after the use.
        private void sameSeed() {
            java.util.List<double[]> one = useHeadless(4242);
            java.util.List<double[]> two = useHeadless(4242);
            java.util.List<double[]> other = useHeadless(4243);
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
            note(f("AC8 two uses' effects played headless (a new SkillEffects each, seed 4242, sendWaves at the same "
                            + "point), 300 ms (18 updates) after the use: live particles %d and %d; %d of %d sampled "
                            + "values equal (x and y of the first %d particles): all equal %b; a third with seed 4243 "
                            + "differs: %b", one.size(), two.size(), equal, sampled, sampled / 2,
                    equal == sampled && sampled == 32, differs));
        }

        private java.util.List<double[]> useHeadless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            SkillStats stats = skillOf(GemType.SHIELD_CRUSH).computeStats(player);
            effects.getCrush().sendWaves(standX, standY, 0, stats);
            for (int i = 0; i <= 18; i++) {
                effects.update(java.util.List.of(), player, zone.getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
                effects.getCrush().updateWaves(java.util.List.of(), (monster, hit, s) -> false);
            }
            return effects.getCrush().crushPositions();
        }
    }

    // Spec 095 AC9: three Shield Crushes in the same update (test set-up, the effect only: SkillEffects.sendWaves
    // from the player's feet, aimed in three directions, no monster), again as soon as the last wave's effect is over,
    // so the effect plays all through the 300 measured updates.
    static class ShieldCrushEffectFrameTime extends ShieldCrushScript {
        private static final double[] AIMS = {0, 2 * Math.PI / 3, 4 * Math.PI / 3};
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int startedAt;
        private int peak;
        private int lastMade;
        private int triples;

        @Override
        protected String name() {
            return "shield_crush_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                hitsAndMana();
                wearShield(true);
                socketCrush(null);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                zone.getCombat().seedSkillEffects(95);
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: every %d updates (the three waves and the last wave's "
                                + "effect) three Shield Crushes in the same update (SkillEffects.sendWaves from the "
                                + "player's feet, aimed at 0, 120 and 240 degrees); pictures made by the particle player "
                                + "before %d (prepared at loading: %d)", cycle(), lastMade,
                        zone.getEffects().getCrush().getCrushArt().countPictures()));
                lastMade = ParticlePlayer.getImagesMade();
                startThree();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
        }

        // Updates from one batch of uses to the next: the last wave's gap, then its effect's whole life.
        private int cycle() {
            ParticlePlayer.Phase wave = zone.getEffects().getCrush().getCrushArt().getPhase(ShieldCrushArt.WAVE);
            return 2 * CrushEffects.WAVE_GAP_UPDATES + (int) Math.ceil(wave.longestLife()
                    / ParticlePlayer.SECONDS_PER_UPDATE - 1e-9) + 1;
        }

        private void startThree() {
            SkillStats stats = skillOf(GemType.SHIELD_CRUSH).computeStats(player);
            for (double aim : AIMS) {
                zone.getEffects().getCrush().sendWaves(player.getFeetX(), player.getFeetY(), aim, stats);
            }
            startedAt = counted;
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
            peak = Math.max(peak, effects.getCrush().countCrushParticles());
            if (game.getLastFrameMillis() > 33) {
                slow.add(String.format(java.util.Locale.ROOT, "update %d (%d after its uses): %.1f ms, %d live",
                        counted, counted - startedAt, game.getLastFrameMillis(), effects.getCrush().countCrushParticles()));
            }
            counted++;
            if (counted == 18) {
                FrameCapture.request("shield_crush_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC9 shot shield_crush_effect_frame_time at +300 ms after the "
                                + "first three uses: Shield Crush plays %d, live particles %d",
                        effects.getCrush().countCrushPlays(), effects.getCrush().countCrushParticles()));
            }
            if (counted - startedAt == cycle() && counted < SAMPLE) {
                startThree();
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
            note(frameTimeSummary("AC9 three Shield Crush effects", measured));
            note("AC9 frames over 33 ms: " + (slow.isEmpty() ? "none" : String.join("; ", slow)));
            note(String.format(java.util.Locale.ROOT, "AC9 %d updates measured (the first left out), %d times three "
                            + "uses: average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over 50 = %b); peak "
                            + "live particles %d (under 600 = %b); warm-up at loading %.0f ms", measured.size(), triples,
                    average, average < 16.7, worst, worst <= 50, peak, peak < 600,
                    zone.getEffects().getCrush().getCrushArt().getWarmUpMillis()));
            note(String.format(java.util.Locale.ROOT, "AC9 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
