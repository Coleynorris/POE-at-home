package scenarios;

import Exile.combat.MovementSkills;
import Exile.combat.GemType;
import Exile.effects.MoltenStrikeArt;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.combat.PlayerCombat;
import Exile.effects.ShieldChargeArt;
import Exile.effects.SkillEffects;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec056ShieldCharge.ChargeScript;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 091-shield-charge-particle-effect:
// Play Shield Charge's dash, impact and ground kick-up from the game's particle data.
public final class Spec091ShieldChargeParticleEffect {
    private Spec091ShieldChargeParticleEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("shield_charge_effect", ShieldChargeEffect::new);
        registry.register("shield_charge_effect_frame_time", ShieldChargeEffectFrameTime::new);
    }

    // Spec 091: Shield Charge's effect from the game's particle file (ShieldChargeArt). The Marauder (level 4, a
    // Splintered Tower Shield, Shield Charge in a Plate Vest, as shield_charge_use) charges CHARGE px on open Strand
    // sand through a standing Drowned in the path, once with the effect on, once with it off, both from the same seeds.
    static class ShieldChargeEffect extends ChargeScript {
        private static final long SEED = 91;
        private static final double CHARGE = 300;
        // A little to one side of the line: a monster right on it is pushed to each side in turn (ZoneScene.pushAside),
        // which would differ between the two runs.
        private static final double[] IN_PATH = {150, 6};
        private static final double LIFE = 400;
        // Updates after the press until the charge (about 25) and every effect (90 at most) are over, and a margin;
        // the Drowned's stun is over too before the next run.
        private static final int RUN_UPDATES = 240;
        // After the charge ends: the effect's last particles are gone (its longest life is under 100 updates).
        private static final int ALL_GONE_AFTER = 110;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        private static final String[] PARTS = {ShieldChargeArt.DASH, ShieldChargeArt.END};
        // The block keys the live player (ParticlePlayer.Source, Phase.add, GameMaterial) and ShieldChargeArt read;
        // any other is not used.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material", "mesh");
        private double turn;
        private double standX;
        private double standY;
        private double pathX;
        private double pathY;
        private Monster drowned;
        private int key;
        private int run;
        private int tick;
        private int startedAt = -1;
        private int endedAt = -1;
        private boolean midShot;
        private MovementSkills.Charge seen;
        private MovementSkills.Charge watched;
        private ParticlePlayer.Play dashBefore;
        private ParticlePlayer.Play dash;
        private ParticlePlayer.Play endBefore;
        private ParticlePlayer.Play end;
        private final java.util.Set<String> taken = new java.util.HashSet<>();
        private final String[] report = new String[3];

        @Override
        protected String name() {
            return "shield_charge_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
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
                placeForTheRun();
                double[] at = turned(IN_PATH, turn);
                pathX = at[0];
                pathY = at[1];
                drowned = addDrowned(pathX, pathY, 9101, LIFE);
                note(f("setup: the Strand, Marauder level %d, %s (armour %d) in the off hand, %s in a Plate Vest, Shield "
                                + "Charge in skill slot %d (key %s); the player at (%.0f, %.0f) on open sand, the cursor "
                                + "%.0f px away at %.0f degrees (the charge's length); one standing Drowned (life %.0f) in "
                                + "the path %.0f px along; every attack roll forced to hit; skill effects and damage rolls "
                                + "seeded with %d at the start of each run", player.getLevel(), shield.getName(),
                        shield.getArmour(), gem(charge), slotOf(GemType.SHIELD_CHARGE),
                        player.getSkillBar().getKeyName(slotOf(GemType.SHIELD_CHARGE)), standX, standY, CHARGE,
                        Math.toDegrees(turn), LIFE, IN_PATH[0], SEED));
                ShieldChargeArt art = zone.getEffects().getChargeArt();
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
                    ShieldChargeArt.setShown(thisRun == 1);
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
                    dashBefore = zone.getEffects().getLastChargeDash();
                    dash = null;
                    endBefore = zone.getEffects().getLastChargeEnd();
                    end = null;
                    startedAt = -1;
                    endedAt = -1;
                    midShot = false;
                    watched = null;
                    note(f("run %d: the effect %s (ShieldChargeArt.setShown(%b)); seeds reset to %d; the Drowned at "
                                    + "(%.1f, %.1f), life %.2f", thisRun, thisRun == 1 ? "on" : "off: the old flash",
                            thisRun == 1, SEED, drowned.getFeetX(), drowned.getFeetY(), drowned.getLife()));
                    pressKey(game, key, true);
                });
                // The key is held one update (it is read in the next), then the charge and every effect run out.
                then(RUN_UPDATES, () -> pressKey(game, key, false));
                then(1, () -> report[thisRun] = runReport(thisRun));
            }
            then(1, () -> {
                ShieldChargeArt.setShown(true);
                note("AC6 effect on:  " + report[1]);
                note("AC6 effect off: " + report[2]);
                note("AC6 gameplay equal with the effect on and off (end point, dash updates, monsters hit and pushed, "
                        + "damage, the Drowned's place and life after) = " + report[1].equals(report[2]));
            });
        }

        // A spot of open sand where the charge, the Drowned and its push fit, the charge nearly level on screen.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            for (double along = -40; along <= CHARGE + 160; along += 30) {
                for (double side : new double[]{-160, -80, 0, 80, 160}) {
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
            double x = player.getFeetX() + Math.cos(turn) * CHARGE;
            double y = player.getFeetY() + Math.sin(turn) * CHARGE;
            placeMouse(new java.awt.Point(zone.getCamera().toScreenX(x), zone.getCamera().toScreenY(y)));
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
                // Off the Drowned, so no name plate covers the shots (the charge's way is set).
                placeMouse(MOUSE_AWAY);
            }
            if (watched == null || startedAt < 0) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (watched.isFinished() && endedAt < 0) {
                endedAt = tick;
            }
            if (run == 1) {
                if (dash == null && effects.getLastChargeDash() != null && effects.getLastChargeDash() != dashBefore) {
                    dash = effects.getLastChargeDash();
                }
                if (endedAt == tick && effects.getLastChargeEnd() != endBefore) {
                    end = effects.getLastChargeEnd();
                }
                // The charge starts in the update the key is read (it has run one step when drawn).
                if (tick == startedAt + 6 && !watched.isFinished()) {
                    effectShot("charge_start", "+100 ms into the dash (6 updates)", ShieldChargeArt.DASH);
                }
                if (!midShot && !watched.isFinished()
                        && watched.getDash().getTravelled() >= watched.getDash().getLength() / 2) {
                    midShot = true;
                    effectShot("charge_mid", f("half way (%.1f of %.1f px run)", watched.getDash().getTravelled(),
                            watched.getDash().getLength()), ShieldChargeArt.DASH);
                }
                if (endedAt >= 0) {
                    if (tick == endedAt) {
                        effectShot("charge_end_a", "+0 ms after the dash ends (the end's first update)",
                                ShieldChargeArt.END);
                    }
                    if (tick == endedAt + 9) {
                        effectShot("charge_end_b", "+150 ms after the dash ends", ShieldChargeArt.END);
                    }
                    if (tick == endedAt + 30) {
                        effectShot("charge_end_c", "+500 ms after the dash ends", ShieldChargeArt.END);
                    }
                    if (tick == endedAt + ALL_GONE_AFTER) {
                        note(f("AC6 after the last effect ended (%d updates after the dash ended, %d after it started; "
                                        + "the end part lasts %d updates at most, AC3): live Shield Charge particles %d, "
                                        + "plays %d: 0 = %b; the shared particle budget (%d): peak %d live, particles skipped "
                                + "%d (0: one charge plays every particle the file gives)", tick - endedAt,
                                tick - startedAt,
                                (int) Math.ceil(effects.getChargeArt().getPhase(ShieldChargeArt.END).longestLife() / DT),
                                effects.countChargeParticles(), effects.countChargePlays(),
                                effects.countChargeParticles() == 0 && effects.countChargePlays() == 0,
                                effects.getChargeBudget().getMost(), effects.getChargeBudget().getPeak(),
                                effects.getChargeBudget().getSkipped()));
                    }
                }
            } else if (endedAt == tick && taken.add("charge_no_effect")) {
                FrameCapture.request("charge_no_effect");
                note(f("AC5 charge_no_effect: the effect off, +0 ms after the dash ends (as charge_end_a): the old flash "
                                + "(a disc of the slam's radius %.0f px fading over 14 updates) drawn %d; Shield Charge plays "
                                + "%d, particles %d", GemType.CHARGE_SLAM_RADIUS, effects.countFlashes(),
                        effects.countChargePlays(), effects.countChargeParticles()));
            }
        }

        // An AC5 shot: where the player is, what the file gives the part, and the lit pixels of the part's play drawn
        // alone.
        private void effectShot(String shot, String when, String part) {
            if (!taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            SkillEffects effects = zone.getEffects();
            ShieldChargeArt art = effects.getChargeArt();
            StringBuilder text = new StringBuilder(f("AC5 %s: %s; the charge's start at (%.0f, %.0f), the player now at "
                            + "(%.0f, %.0f) (%d dash updates, %.1f px run); the file's %s part plays %d emitters", shot,
                    when, standX, standY, player.getFeetX(), player.getFeetY(), watched.getDash().getUpdates(),
                    watched.getDash().getTravelled(), part, art.getPhase(part).getSources().size()));
            boolean atEnd = part.equals(ShieldChargeArt.END);
            if (atEnd) {
                text.append(f("; the dash's play stopped at the end = %b (what it kicked up lives out its life); old "
                        + "flashes drawn %d (0: no placeholder at the end)", dash != null && dash.isStopped(),
                        effects.countFlashes()));
            }
            ParticlePlayer.Play play = atEnd ? end : dash;
            if (play == null) {
                text.append("; no " + part + " play  <-- WRONG");
            } else {
                int[] m = MoltenStrikeArt.measure(play, play.getX(), play.getY());
                text.append(f("; the %s's play at (%.0f, %.0f): age %d updates, live particles %d, over %b; lit pixels of "
                                + "it drawn alone %d (farthest %d px from its point; the slam's radius %.0f px)%s", part,
                        play.getX(), play.getY(), play.getAge(), play.countParticles(), play.isOver(), m[0], m[1],
                        GemType.CHARGE_SLAM_RADIUS, m[0] == 0 ? (play.isOver()
                                ? ": 0 because the file's effect is over by then"
                                : ": 0 while particles live: their opacity curves are near 0 at this age") : ""));
                if (!atEnd && end == null) {
                    // The dash's dust stays where it was kicked up: how far behind the feet it lies.
                    text.append(f("; the dash play's emitters at the feet (%.0f, %.0f)", play.getX(), play.getY()));
                }
            }
            text.append(f("; Shield Charge plays %d, live particles %d; the Drowned's feet at (%.0f, %.0f)",
                    effects.countChargePlays(), effects.countChargeParticles(), drowned.getFeetX(), drowned.getFeetY()));
            note(text.toString());
        }

        // AC6: what the charge did, the same text for both runs when the gameplay is the same.
        private String runReport(int thisRun) {
            MovementSkills.Charge done = watched;
            if (done == null || !done.isFinished()) {
                return "run " + thisRun + ": no finished charge  <-- WRONG";
            }
            StringBuilder hits = new StringBuilder();
            for (MovementSkills.ChargeHit hit : done.getHits()) {
                hits.append(hitText(hit));
            }
            StringBuilder slamHits = new StringBuilder();
            for (MovementSkills.ChargeHit hit : done.getSlamHits()) {
                slamHits.append(hitText(hit));
            }
            return f("end point (%.3f, %.3f), %.2f px run in %d updates, ended by %s; pushed and hit %d: %s; hit by the "
                            + "slam %d: %s; the Drowned after: at (%.2f, %.2f), life %.4f of %.0f",
                    done.getEndX(), done.getEndY(), done.getDash().getTravelled(), done.getDash().getUpdates(),
                    done.getDash().getEnd(), done.getHits().size(), hits, done.getSlamHits().size(), slamHits,
                    drowned.getFeetX(), drowned.getFeetY(), drowned.getLife(), drowned.getMaximumLife());
        }

        private String hitText(MovementSkills.ChargeHit hit) {
            return f("[%s after %.2f px, x%.3f, damage %s, pushed from (%.2f, %.2f) to (%.2f, %.2f)]",
                    hit.monster() == drowned ? "the Drowned" : "a monster", hit.travelled(), hit.multiplier(),
                    hit.hit() == null ? "missed" : f("%.4f", hit.hit().total()), hit.fromX(), hit.fromY(), hit.toX(),
                    hit.toY());
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used, and
        // the two older folders.
        private void fileLines(ShieldChargeArt art) {
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            java.util.List<String> notes = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(ShieldChargeArt.PARTICLE_FILE)) {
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
                note("AC1 could not read " + ShieldChargeArt.PARTICLE_FILE + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d): read = counted %b", file.getPath(), file.getLines(), file.getEmitters().size(),
                    file.getCountedEmitters(), file.getTrails().size(), file.declaredCount("trails"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 the file's note lines: " + String.join(" | ", notes));
            note("AC1 the tables do name the effect files (the spec's `lookup.py miscanimated Id~=harge` is not a valid "
                    + "filter; `lookup.py miscanimated AOFile=(?i)shield_charge_003` finds them): T:miscanimated r3333 "
                    + "NewNewShieldChargeImpact = impact_aoe.ao, r3334 NewNewShieldChargeCharge = shield_charge.ao, "
                    + "r3335 NewNewShieldChargeKickup = kickup.ao, r3336 NewNewShieldChargeShieldImpact = "
                    + "shield_impact.ao, r3875 NewNewShieldChargeFinalNova = circle_aoe.ao, r3388 "
                    + "NewNewShieldChargeNoChargeAudio = shield_charge_impact_audio.ao (sound, out of scope). The skins "
                    + "copy this set file for file (Valkyrie r8128-r8131, Deepwater r5929-r5934, Burrowing "
                    + "r7383-r7388: impact_aoe, shield_charge, kickup, shield_impact, circle_aoe), which supports 003 "
                    + "as the set the game plays (still unverified: no row links the gem to them)");
            note("AC1 start files (scope 1): metadata/effects/spells/shield_charge_003/ shield_charge.ao, "
                    + "shield_impact.ao, impact_aoe.ao, circle_aoe.ao, kickup.ao. They name eight .pet / .trl files and "
                    + "no .epk: the exporter followed all of them. The folder's five .epk files (charge_dash, "
                    + "ghost_shield, shield_hit_flash, shield_fade, shield_fade_in) are named by none of the start files "
                    + "(and by no buffvisuals row found), so they are not reached; exported apart (out/t02/"
                    + "shieldcharge_epk, not committed) they hold one trail (shield_charge_dash.trl, material dash.mat) "
                    + "and no emitter: nothing flat to play");
            note("AC1 visited " + visited.size() + ": " + String.join("; ", visited));
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(ShieldChargeArt.FOLDER + texture)
                        != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 textures named %d, PNG present beside the file %d: all present %b (%s)", textures.size(), present,
                    present == textures.size(), list));
            note("AC1 three blocks name no texture (`texture -`): their material's own shader graph names its colour "
                    + "picture (base_color_texture). Their .mat and .fxgraph are kept beside the file, as Molten Strike's "
                    + "(poe_data_tools extract), with the picture (dump-art): Dirt_Charge_06_flipbook.mat -> "
                    + "dirt_charge_06_flipbook_dxt4.png, wisp_smoke_base.mat -> wisp_smoke_base_dxt4.png, "
                    + "shockwave_trail.mat -> shockwave_trail_dxt5.png (GameMaterial.basePicture reads them): present = "
                    + (ScenarioRegistry.class.getClassLoader().getResource(ShieldChargeArt.FOLDER
                    + "dirt_charge_06_flipbook_dxt4.png") != null && ScenarioRegistry.class.getClassLoader()
                    .getResource(ShieldChargeArt.FOLDER + "wisp_smoke_base_dxt4.png") != null
                    && ScenarioRegistry.class.getClassLoader().getResource(ShieldChargeArt.FOLDER
                    + "shockwave_trail_dxt5.png") != null));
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
                    note(f("AC1 part %s not played: %s (%s, texture %s, mesh %s, blend %s, face %s, lifetime %.2f s, size "
                                    + "%.1f -> %.1f units = %.0f -> %.0f px): %s", part, block.label(),
                            block.isTrail() ? "trail" : "emitter", block.text("texture", "-"), block.text("mesh", "-"),
                            block.text("blend", "-"), block.text("face", "-"), block.lifetime(),
                            block.curve("size", 0).first(0), block.curve("size", 0).last(0),
                            block.curve("size", 0).first(0) * K, block.curve("size", 0).last(0) * K, left.getValue()));
                }
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                if (each.getValue().startsWith("not played")) {
                    notPlayed++;
                    note("AC1 not played (no part): " + each.getKey().label() + ": " + each.getValue());
                }
            }
            java.util.List<String> meshes = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : file.getEmitters()) {
                if (block.isMesh()) {
                    meshes.add(block.label() + " (" + block.text("mesh", "-") + ")");
                }
            }
            note(f("AC1 blocks: %d emitters + %d trails read; played %d; not played %d (each with its reason above); "
                            + "mesh emitters %d, not played (3D models, not flat pictures): %s; distortion emitters %d; "
                            + "trails %d; blocks in no part %d", file.getEmitters().size(), file.getTrails().size(),
                    played, notPlayed, meshes.size(), String.join(", ", meshes), countDistortion(file),
                    file.getTrails().size(), art.ungiven().size()));
            note("AC1 the ghost shield: shield_charge.ao's six emitters (shield_charge_start.pet #0-1, shield_charge.pet "
                    + "#0-3) are all meshes on Art/Models/Effects/shield_charge_003/shieldbarrier.fmt, the shield shape "
                    + "riding before the charger; ghost_shield.epk is not reached (above). Not drawn: a 3D model, out of "
                    + "scope; in the game it would be a faint orange shield-shaped glow before the Marauder for the "
                    + "whole run");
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
                    + "roll), offset (the bone's offset; the rig's bones are not exported, every emitter starts at the "
                    + "effect's point), the trails' own keys (the two trails are not played); the rest are keys no "
                    + "player knows (ParticleFile.getUnknownKeys: " + file.getUnknownKeys() + ")");
            note("AC1 header lines not used by the player, by name (count): " + file.getUnused());
            note("AC1 read as the earlier skills read them: `type LineEmitter` (impact_dust.pet: played from the "
                    + "effect's point, the line's bones not exported), `blend Multiplicitive` (ParticleBlend.MULTIPLY), "
                    + "`blend DownScaledAlphaBlend` and `AlphaTestNoGI` (drawn as plain see-through pictures), `face "
                    + "NoLock` / `YZLock` (standing: drawn facing the camera, over the creatures); the graphs Muddle, "
                    + "Ambient, SoftAlphaParticle and MuddleTex_WS are not drawn (the picture is drawn plain)");
            note("AC1 the other two folders (scope 1, not exported): metadata/effects/spells/shield_charge/ holds 1 file "
                    + "(rig.ao); metadata/effects/spells/shield_charge_002/ holds 3 files (shield_charge/shield_charge.ao, "
                    + "shockwave_charge/shockwave_charge.ao, impact/impact.ao) (poe_data_tools list); their tables rows: "
                    + "r18 ShieldChargeEnd (rig.ao), r922 NewShieldChargeShield, r923 NewShieldChargeGround, r924 "
                    + "NewShieldChargeImpact. shield_charge_003 was taken: the highest number, its rows are the "
                    + "\"NewNew\" ones, and the skins copy its five files (above). The skins also carry a "
                    + "shockwave_charge.ao (their \"Ground\" row), so the 002 ground file (r923) may still play with "
                    + "003; exported apart (out/t02/shieldcharge_ground, not committed) it is a dirt burst (box.pet: "
                    + "six emitters, 177-368 units; midline.pet: a ground crack; one trail), not a dust along the path. "
                    + "Not added: the spec takes 003's five files only (unverified)");
        }

        private static int countDistortion(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isDistortion() ? 1 : 0;
            }
            return count;
        }

        // AC2: each block's part and start line, and each played emitter's numbers.
        private void emitterLines(ShieldChargeArt art) {
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 part of " + each.getKey().label() + ": " + each.getValue());
            }
            note("AC2 why the dash and the end: the file separates them by effect file. kickup.ao (kickup_dust.pet on "
                    + "bone group circle, travel_dust.pet on travel = aux_front root) and shield_charge.ao start with "
                    + "the charge: the dash, at the player's feet, its emitters moved with the feet each update; "
                    + "shield_impact.ao (impact_core), impact_aoe.ao (angle_aoe) and circle_aoe.ao (midline) are the "
                    + "impact: the end, where the charge stops. Every start line is at 0 s of its own file's animation. "
                    + "No emitter the dash plays is `infinite`: they emit for their emitter_duration (0.03 s, 0.08 s) "
                    + "from the charge's start and their dust stays where it was kicked up; the dash's play is stopped "
                    + "when the charge ends, and its particles live out their lifetime");
            note("AC2 does the dust repeat along the run? The only reading the data supports is no: kickup.ao's "
                    + "animation (Art/Models/Effects/shield_charge_003/kickup.amd, poe_data_tools translate) is "
                    + "`\"name\": \"animate\", \"animation_type\": \"once\", \"animation_time\": 300` and has no loop "
                    + "event; kickup.ao names its two .pet files once, at 0 s; shieldbarrier.amd (shield_charge.ao) is "
                    + "`once` too (500), and its `loop` event at 0.0951 s re-runs only the mesh shield_charge.pet. No "
                    + "table row or character animation (str.ao) found replays kickup.ao (T:miscanimated r3335 names "
                    + "it once). So the dash part kicks its dust up once, where the charge starts; whether the server "
                    + "plays kickup.ao again during the run is not in the files read (unverified)");
            note("AC2 the end flash's colour: shield_impact.pet #4 flash_mid's material gives `tint 25 2 1` (red x25, "
                    + "green x2, blue x1, HDR) on a white flash picture, so it is drawn red-orange with a white core; the "
                    + "game's tone mapping would turn more of it gold-white. Kept as the file gives it (allowed "
                    + "difference: Java2D blends)");
            for (String part : PARTS) {
                emitterNumbers(art, part);
            }
            note("AC2 no emitter is played that the file does not name: the sources are the file's blocks started by "
                    + "the five start files, minus the mesh and distortion ones and the trails");
        }

        private void emitterNumbers(ShieldChargeArt art, String part) {
            ParticlePlayer.Phase phase = art.getPhase(part);
            ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
            runToEnd(play);
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                ParticleFile.Curve size = block.curve("size", 0);
                ParticleFile.Curve alpha = block.curve("alpha", 1);
                ParticleFile.Curve opacity = block.curve("opacity", 1);
                ParticleFile.Start start = block.starts().get(0);
                ParticlePlayer.Measured m = play.measured(source);
                double exact = block.curve("rate", 0).mean() * source.getDuration();
                note(f("AC2 %s: %s, source %s, index %d, texture %s%s, blend %s%s, type %s, face %s (drawn %s); "
                                + "lifetime %.3f s (lifetime_variance %.3f s); rate %.3f/s x emitter_duration %.3f s = "
                                + "%.3f particles (rounded %d; born in one play %d); size %.3f at 0, %.3f at 1 (x emit_scale "
                                + "%.3f = %.1f -> %.1f px, size_variance %.2f); alpha %.3f at 0, %.3f at 1 (opacity %.3f at "
                                + "0, %.3f at 1); start `%s %s %s %s`; part %s", part, block.label(), block.source(),
                        block.index(), block.texture(), source.getBasePicture() == null ? ""
                                : " (its material's own picture: " + source.getBasePicture() + ")", block.blend(),
                        source.isAdditive() ? " (added light)" : source.isMultiply() ? " (multiplied)" : "",
                        block.type(), block.face(), source.isFlat() ? "flat, under the creatures"
                                : "facing the camera, over the creatures", block.lifetime(), block.lifetimeVariance(),
                        block.curve("rate", 0).mean(), source.getDuration(), exact, Math.round(exact), m.born,
                        size.first(0), size.last(0), block.emitScale(), size.first(0) * block.emitScale() * K,
                        size.last(0) * block.emitScale() * K, block.sizeVariance(), alpha.first(0), alpha.last(0),
                        opacity.first(0), opacity.last(0), start.time(), start.animation(), start.boneGroup(),
                        start.file(), part));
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
        private void lifetimes(ShieldChargeArt art) {
            int runs = 400;
            for (String part : PARTS) {
                ParticlePlayer.Phase phase = art.getPhase(part);
                java.util.List<ParticlePlayer.Source> sources = phase.getSources();
                if (sources.isEmpty()) {
                    note("AC3 " + part + ": no emitter played, length 0 updates");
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
                double longest = 0;
                String longestName = "";
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Source source = sources.get(k);
                    double life = source.getLifetime();
                    double variance = source.getLifetimeVariance();
                    double mean = ageSum[k] / Math.max(1, died[k]);
                    double end = source.getStartTime() + source.getDuration() + life;
                    if (end > nominal) {
                        nominal = end;
                        longestName = source.getBlock().label();
                    }
                    longest = Math.max(longest, end + variance);
                    note(f("AC3 %s %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f s (read as "
                                    + "seconds either way, uniform, as spec 087's player; the shortest roll %.3f s is over "
                                    + "one update: no clamp, so the expected mean is the lifetime); mean age at death "
                                    + "%.4f s (%+.1f ms off the lifetime: within one update, 17 ms = %b)", part,
                            source.getBlock().label(), died[k], runs, life, variance, life - variance, mean,
                            (mean - life) * 1000, Math.abs(mean - life) <= 0.017));
                }
                int nominalUpdates = (int) Math.round(nominal / DT);
                int longestUpdates = (int) Math.round(longest / DT);
                note(f("AC3 %s length (updates from the start until its last particle is gone) over %d plays: %d-%d, "
                                + "mean %.1f; the file's longest start + emitter_duration + lifetime = %.3f s (%s) = %d "
                                + "updates (with its lifetime_variance at most %d); longest measured within 2 updates of "
                                + "the longest it can last = %b", part, runs, lengthMin, lengthMax, lengthSum / runs,
                        nominal, longestName, nominalUpdates, longestUpdates,
                        Math.abs(lengthMax - longestUpdates) <= 2));
            }
            double millis = 300 / (player.getSpeed() * 1.9) * DT * 1000;
            note(f("AC3 / scope 4 timing: the file has no charge time (each effect file one animation, every block at "
                            + "0 s); the project's charge stays as spec 056 made it: as long as its run takes, %.0f px at "
                            + "%.2f px per update (the movement speed x 1.90) = about %.0f ms for this %.0f px charge; the "
                            + "table's attack time %d ms is not used by the charge (%.0f ms longer than this run)",
                    CHARGE, player.getSpeed() * 1.9, millis, CHARGE, GemType.CHARGE_ATTACK_TIME_MILLIS,
                    GemType.CHARGE_ATTACK_TIME_MILLIS - millis));
        }

        // AC4 and scope 6: the constants, the end's size against the slam's radius.
        private void sizes(ShieldChargeArt art) {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note("AC4 constants the change adds: none that change the effect. ShieldChargeArt: the folder, file and "
                    + "part names, and the effect file names that pick the part (shield_charge.ao, kickup.ao: dash; "
                    + "shield_impact.ao, impact_aoe.ao, circle_aoe.ao: end); SkillEffects: none (the plays' seeds come "
                    + "from the existing nextPlaySeed); ZoneScene: none (the end's radius is the slam's existing one, "
                    + "only for the old flash)");
            note(f("AC4 two constants for drawing speed only (AC8), neither a number of the effect: "
                            + "SkillEffects.CHARGE_PARTICLE_BUDGET = %d (spec 091 AC8's \"under 600\"): the most live "
                            + "particles Shield Charge's plays hold together (ParticlePlayer.Budget); one charge peaks far "
                            + "under it (its peak and 0 skipped are in the AC6 line below), so a single charge plays every particle of the file, and only several "
                            + "charges at once are capped; ShieldChargeArt.WARM_UP_LIMIT = 200 updates (a warm-up play's "
                            + "longest run at loading, over the end part's 89: AC3). Warm-up at loading took %.0f ms",
                    SkillEffects.CHARGE_PARTICLE_BUDGET, art.getWarmUpMillis()));
            ParticleFile.Emitter biggest = null;
            for (ParticlePlayer.Source source : art.getPhase(ShieldChargeArt.END).getSources()) {
                if (source.isFlat() && (biggest == null || largest(source.getBlock()) > largest(biggest))) {
                    biggest = source.getBlock();
                }
            }
            double radius = GemType.CHARGE_SLAM_RADIUS * Math.sqrt(skillOf(GemType.SHIELD_CHARGE).computeStats(player)
                    .areaMultiplier);
            if (biggest == null) {
                note("AC4 scope 6: no flat emitter played at the end  <-- WRONG");
                return;
            }
            double px = largest(biggest) * K;
            note(f("AC4 scope 6: the biggest flat (XYLock) emitter of the end part, %s (%s): at its largest size %.3f "
                            + "units x emit_scale %.4f x %.4f = %.1f px across, %.1f px from its centre to its edge; the "
                            + "charge's end-area radius in the project (ZoneScene.finishCharge: GemType.CHARGE_SLAM_RADIUS "
                            + "%.0f px x sqrt(area multiplier)) = %.1f px (%.2f units at %.1f px per unit); difference "
                            + "%.1f px (%s, x%.2f); the picture is not resized", biggest.label(),
                    biggest.text("texture", "-"), biggest.curve("size", 0).largest(0), biggest.emitScale(), K, px,
                    px / 2, GemType.CHARGE_SLAM_RADIUS, radius, radius / Player.PIXELS_PER_UNIT,
                    Player.PIXELS_PER_UNIT, Math.abs(px / 2 - radius), px / 2 > radius ? "larger" : "smaller",
                    px / 2 / radius));
        }

        private static double largest(ParticleFile.Emitter block) {
            return block.curve("size", 0).largest(0) * block.emitScale();
        }

        // AC7: two charges' effects headless from the same seed, every particle's position 150 ms after the end.
        private void sameSeed() {
            java.util.List<double[]> one = chargeHeadless(4242);
            java.util.List<double[]> two = chargeHeadless(4242);
            java.util.List<double[]> other = chargeHeadless(4243);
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
            note(f("AC7 two charges' effects played headless (a new SkillEffects each, seed 4242: addChargeDash at the "
                            + "same point, %d updates moving %.0f px, addChargeEnd at the end point), 150 ms (9 updates) "
                            + "after the end: live particles %d and %d; %d of %d sampled values equal (x and y of the "
                            + "first %d particles): all equal %b; a third with seed 4243 differs: %b", HEADLESS_UPDATES,
                    CHARGE, one.size(), two.size(), equal, sampled, sampled / 2, equal == sampled && sampled == 32,
                    differs));
        }

        // The charge's run in updates (run 1 logs the real one: 23).
        private static final int HEADLESS_UPDATES = 23;

        private java.util.List<double[]> chargeHeadless(long seed) {
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            ParticlePlayer.Play dashPlay = effects.addChargeDash(standX, standY, 0);
            for (int i = 0; i < HEADLESS_UPDATES + 9; i++) {
                if (i < HEADLESS_UPDATES && dashPlay != null) {
                    dashPlay.moveTo(standX + CHARGE * (i + 1) / HEADLESS_UPDATES, standY);
                }
                if (i == HEADLESS_UPDATES) {
                    effects.addChargeEnd(standX + CHARGE, standY, GemType.CHARGE_SLAM_RADIUS, 0, true, dashPlay);
                }
                effects.update(java.util.List.of(), player, zone.getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
            }
            return effects.chargePositions();
        }
    }

    // Spec 091 AC8: three Shield Charge effects started in the same update (test set-up, the effect only, no charge
    // and no hit): three dashes (SkillEffects.addChargeDash) at three points of one area, moved CHARGE_PX over
    // DASH_UPDATES, then their three ends (addChargeEnd, stopping the dashes). Again as soon as the ends' effect is
    // over (cycle()), so the effect plays all through the 300 measured updates.
    static class ShieldChargeEffectFrameTime extends ChargeScript {
        private static final double[][] LAYOUT = {{100, -40}, {100, 0}, {100, 40}};
        private static final double CHARGE_PX = 300;
        // The run of a level 4 Marauder's 300 px charge (shield_charge_effect: 23 updates at 13.3 px per update).
        private static final int DASH_UPDATES = 23;
        private final java.util.List<ParticlePlayer.Play> dashes = new java.util.ArrayList<>();
        private int startedAt;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int peak;
        private int lastMade;
        private int triples;
        private double baseX;
        private double baseY;

        @Override
        protected String name() {
            return "shield_charge_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(4);
                wearVigilant(player, charge, null, null);
                wearShield(true);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                zone.getCombat().seedSkillEffects(91);
            });
            then(5, () -> {
                baseX = player.getFeetX() - CHARGE_PX / 2 - LAYOUT[0][0];
                baseY = player.getFeetY();
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: every %d updates (a dash of %d updates, then the end's "
                                + "effect) three Shield Charge effects: three dashes in the same update "
                                + "(SkillEffects.addChargeDash) at %s px (along, aside) from a point %.0f px behind the "
                                + "player, moved %.0f px along over %d updates, then their three ends (addChargeEnd, "
                                + "stopping the dashes); pictures made by the particle player before %d (prepared at "
                                + "loading: %d)", cycle(), DASH_UPDATES, java.util.Arrays.deepToString(LAYOUT),
                        CHARGE_PX / 2 + LAYOUT[0][0], CHARGE_PX, DASH_UPDATES, lastMade,
                        zone.getEffects().getChargeArt().countPictures()));
                lastMade = ParticlePlayer.getImagesMade();
                startThree();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
        }

        // Updates from one batch of charges to the next: the dash, then the end's whole effect.
        private int cycle() {
            ParticlePlayer.Phase end = zone.getEffects().getChargeArt().getPhase(ShieldChargeArt.END);
            return DASH_UPDATES + (int) Math.ceil(end.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE - 1e-9);
        }

        private double[] at(int k, double along) {
            return new double[]{baseX + LAYOUT[k][0] + along, baseY + LAYOUT[k][1]};
        }

        private void startThree() {
            SkillEffects effects = zone.getEffects();
            dashes.clear();
            for (int k = 0; k < LAYOUT.length; k++) {
                double[] p = at(k, 0);
                dashes.add(effects.addChargeDash(p[0], p[1], 0));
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
            peak = Math.max(peak, effects.countChargeParticles());
            if (game.getLastFrameMillis() > 33) {
                slow.add(String.format(java.util.Locale.ROOT, "update %d (%d after its dashes started): %.1f ms, %d live",
                        counted, counted - startedAt, game.getLastFrameMillis(), effects.countChargeParticles()));
            }
            counted++;
            int age = counted - startedAt;
            if (!dashes.isEmpty() && age <= DASH_UPDATES) {
                for (int k = 0; k < dashes.size(); k++) {
                    double[] p = at(k, CHARGE_PX * age / DASH_UPDATES);
                    if (dashes.get(k) != null) {
                        dashes.get(k).moveTo(p[0], p[1]);
                    }
                }
            }
            if (!dashes.isEmpty() && age == DASH_UPDATES) {
                for (int k = 0; k < dashes.size(); k++) {
                    double[] p = at(k, CHARGE_PX);
                    effects.addChargeEnd(p[0], p[1], GemType.CHARGE_SLAM_RADIUS, 0, true, dashes.get(k));
                }
                dashes.clear();
            }
            if (counted == 18) {
                FrameCapture.request("shield_charge_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC8 shot shield_charge_effect_frame_time at +300 ms after the "
                        + "first three dashes started: Shield Charge plays %d, live particles %d",
                        effects.countChargePlays(), effects.countChargeParticles()));
            }
            if (age == cycle() && counted < SAMPLE) {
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
            note(frameTimeSummary("AC8 three Shield Charge effects", measured));
            note("AC8 frames over 33 ms: " + (slow.isEmpty() ? "none" : String.join("; ", slow)));
            ParticlePlayer.Budget budget = zone.getEffects().getChargeBudget();
            note(String.format(java.util.Locale.ROOT, "AC8 the shared particle budget (SkillEffects.CHARGE_PARTICLE_BUDGET "
                            + "%d): the file gives 360 particles per dash, 1080 for three at once; peak live %d, particles "
                            + "not born because the budget was full %d; the pictures and drawing were warmed up at "
                            + "loading (ShieldChargeArt, %.0f ms)", budget.getMost(), budget.getPeak(),
                    budget.getSkipped(), zone.getEffects().getChargeArt().getWarmUpMillis()));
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
