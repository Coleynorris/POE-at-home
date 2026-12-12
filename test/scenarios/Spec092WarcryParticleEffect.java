package scenarios;

import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.effects.MoltenStrikeArt;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.effects.SkillEffects;
import Exile.combat.Warcry;
import Exile.effects.WarcryArt;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec060Warcries.WarcryUse;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 092-warcry-particle-effect:
// Play Enduring Cry and Intimidating Cry's cast effects from the game's particle data.
public final class Spec092WarcryParticleEffect {
    private Spec092WarcryParticleEffect() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("warcry_effect", WarcryEffect::new);
        registry.register("warcry_effect_frame_time", WarcryEffectFrameTime::new);
    }

    // Spec 092: the warcries' cast effects from the game's particle files (WarcryArt). The Marauder (level 10,
    // Enduring Cry and Intimidating Cry in a Plate Vest, as warcry_use) on open Strand sand with four Drowned inside
    // the radius casts Enduring Cry, then Intimidating Cry, with the effect on; then both again, from the same seeds
    // and the same set-up, with the effect off (the old ring).
    static class WarcryEffect extends WarcryScript {
        private static final long SEED = 92;
        private static final double[][] FOUR = {{200, 0}, {-190, 50}, {60, 200}, {-70, -190}};
        private static final double MONSTER_LIFE = 3000;
        private static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
        private static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
        // The shots after the cast ends (AC5): +0, +150, +400, +900 ms, in updates.
        private static final int[] SHOT_UPDATES = {0, 9, 24, 54};
        private static final String[] SHOT_LETTERS = {"a", "b", "c", "d"};
        // Updates the key is held (the 800 ms cast is 48), then until the effect is over (55 at most: AC3).
        private static final int HOLD_UPDATES = 70;
        private static final int AFTER_UPDATES = 70;
        // Between the two pairs of casts: both warcries' cooldowns are over.
        private static final int COOLDOWN_WAIT = 600;
        private static final int TITLE_WAIT = 360;
        // The block keys the live player (ParticlePlayer.Source, Phase.add, GameMaterial) and WarcryArt read.
        private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
                "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
                "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
                "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
                "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
                "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material", "mesh");
        // The runs: the warcry, and whether the effect is on.
        private static final GemType[] RUN_TYPES = {GemType.ENDURING_CRY, GemType.INTIMIDATING_CRY,
                GemType.ENDURING_CRY, GemType.INTIMIDATING_CRY};
        private static final boolean[] RUN_SHOWN = {true, true, false, false};
        private final java.util.List<Monster> pack = new java.util.ArrayList<>();
        private double turn;
        private double standX;
        private double standY;
        private int run = -1;
        private int tick;
        private int castsSeen;
        private int endedAt = -1;
        private ParticlePlayer.Play castBefore;
        private ParticlePlayer.Play cast;
        private final String[] report = new String[4];
        private final java.util.Set<String> taken = new java.util.HashSet<>();

        @Override
        protected String name() {
            return "warcry_effect";
        }

        private static String f(String format, Object... values) {
            return String.format(java.util.Locale.ROOT, format, values);
        }

        private static String cry(GemType type) {
            return type == GemType.INTIMIDATING_CRY ? "intimidating" : "enduring";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                player.setLevel(10);
                wearVigilant(player, enduring, null, null);
                player.getEquipment().get(EquipmentSlot.BODY_ARMOUR).getSockets().get(2).setGem(intimidating);
                player.refreshSkills();
                placeForTheRun();
                for (int i = 0; i < FOUR.length; i++) {
                    pack.add(addDrowned(FOUR[i], 9200 + i, i == 0 ? Rarity.MAGIC : Rarity.NORMAL));
                }
                placeMouse(MOUSE_AWAY);
                note(f("setup: the Strand, Marauder level %d (life %.0f, mana %.0f), %s and %s in a Plate Vest (skill "
                                + "slots %d and %d); the player at (%.0f, %.0f) on open sand; four Drowned (life %.0f; the "
                                + "first magic, power 2 + 3 x 1 = 5: one endurance charge, +3 %% movement speed) at "
                                + "%s px (turned %.0f degrees), inside the radius %.0f px; skill effects and damage rolls "
                                + "seeded with %d before each cast; each cast starts from a respawned player (full life "
                                + "and mana, no buff) and the Drowned put back", player.getLevel(), player.getLife(),
                        player.getMana(), gem(enduring), gem(intimidating), slotOf(GemType.ENDURING_CRY),
                        slotOf(GemType.INTIMIDATING_CRY), standX, standY, MONSTER_LIFE,
                        java.util.Arrays.deepToString(FOUR), Math.toDegrees(turn), Warcry.RADIUS, SEED));
                for (GemType type : new GemType[]{GemType.ENDURING_CRY, GemType.INTIMIDATING_CRY}) {
                    WarcryArt art = zone.getEffects().warcryArt(type);
                    fileLines(art);
                    emitterLines(art);
                    lifetimes(art);
                    sizes(art);
                }
                constants();
                sameSeed();
            });
            // The zone's name over the screen fades out first (the shots are taken after it).
            then(TITLE_WAIT, () -> { });
            for (int r = 0; r < RUN_TYPES.length; r++) {
                int thisRun = r;
                if (r == 2) {
                    then(COOLDOWN_WAIT, () -> { });
                }
                then(1, () -> {
                    run = thisRun;
                    WarcryArt.setShown(RUN_SHOWN[thisRun]);
                    player.respawn(standX, standY);
                    paintGroundAround(zone, player);
                    placePackAgain();
                    placeMouse(MOUSE_AWAY);
                });
                then(2, () -> {
                    zone.getCombat().seedSkillEffects(SEED);
                    zone.getCombat().seedDamageRandom(SEED);
                    castBefore = zone.getEffects().getLastWarcryCast();
                    cast = null;
                    endedAt = -1;
                    GemType type = RUN_TYPES[thisRun];
                    note(f("run %d: %s, the effect %s (WarcryArt.setShown(%b)); on cooldown before the press: %b (false "
                                    + "expected); seeds reset to %d", thisRun + 1, type.getDisplayName(),
                            RUN_SHOWN[thisRun] ? "on" : "off: the old ring", RUN_SHOWN[thisRun],
                            player.getCooldowns().isOnCooldown(type == GemType.INTIMIDATING_CRY ? intimidating : enduring), SEED));
                    pressKey(game, keyOf(type), true);
                });
                then(HOLD_UPDATES, () -> pressKey(game, keyOf(RUN_TYPES[thisRun]), false));
                then(AFTER_UPDATES, () -> report[thisRun] = runReport(thisRun));
            }
            then(1, () -> {
                WarcryArt.setShown(true);
                for (int k = 0; k < 2; k++) {
                    String name = RUN_TYPES[k].getDisplayName();
                    note("AC6 " + name + ", effect on:  " + report[k]);
                    note("AC6 " + name + ", effect off: " + report[k + 2]);
                    note("AC6 " + name + ": gameplay equal with the effect on and off (taunted monsters, taunt time, "
                            + "power, endurance charges / movement speed, empowered attacks, mana) = "
                            + report[k].equals(report[k + 2]));
                }
            });
            then(1, () -> game.stop());
        }

        // A spot of open sand where the player, the four Drowned and the whole radius fit.
        private void placeForTheRun() {
            java.util.List<double[]> offsets = new java.util.ArrayList<>();
            java.util.Collections.addAll(offsets, FOUR);
            for (int a = 0; a < 16; a++) {
                offsets.add(new double[]{Math.cos(a * Math.PI / 8) * 380, Math.sin(a * Math.PI / 8) * 380});
            }
            double[][] starts = {{0, 0}, {260, 120}, {-300, 200}, {300, -200}, {0, 400}, {-500, -150}, {500, 300},
                    {-700, 300}, {700, -100}, {0, -400}, {900, 200}, {-900, 0}};
            double startX = player.getFeetX();
            double startY = player.getFeetY();
            boolean found = false;
            for (double[] start : starts) {
                double x = startX + start[0];
                double y = startY + start[1];
                if (!zone.isOpenGround(x, y)) {
                    continue;
                }
                player.respawn(x, y);
                boolean open = true;
                for (double[] offset : offsets) {
                    double[] at = turned(offset, 0);
                    open &= zone.isOpenGround(at[0], at[1]);
                }
                if (open) {
                    found = true;
                    break;
                }
            }
            if (!found) {
                note("setup: no open spot found for the whole set-up  <-- WRONG");
            }
            turn = 0;
            standX = player.getFeetX();
            standY = player.getFeetY();
            paintGroundAround(zone, player);
        }

        private Monster addDrowned(double[] offset, long seed, Rarity rarity) {
            double[] at = turned(offset, turn);
            Monster monster = new Monster(at[0], at[1], seed);
            if (rarity != Rarity.NORMAL) {
                MonsterModifiers.give(monster, rarity, new java.util.Random(seed));
            }
            zone.prepare(monster);
            monster.face(Engine.Facing.fromVector(player.getFeetX() - at[0], player.getFeetY() - at[1]));
            zone.getInstance().addMonsterNow(monster);
            monster.setMaximumLife(MONSTER_LIFE);
            monster.refillLife();
            return monster;
        }

        // Every Drowned back at its first place round the stand, full life, facing the player (test set-up).
        private void placePackAgain() {
            for (int i = 0; i < pack.size(); i++) {
                double[] at = {standX + FOUR[i][0], standY + FOUR[i][1]};
                Monster monster = pack.get(i);
                monster.placeAt(at[0], at[1]);
                monster.refillLife();
                monster.face(Engine.Facing.fromVector(standX - at[0], standY - at[1]));
            }
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            tick++;
            if (zone == null || run < 0) {
                return;
            }
            SkillEffects effects = zone.getEffects();
            if (zone.getCombat().getLog().getWarcriesCast() > castsSeen) {
                castsSeen = zone.getCombat().getLog().getWarcriesCast();
                endedAt = tick;
                if (effects.getLastWarcryCast() != castBefore) {
                    cast = effects.getLastWarcryCast();
                }
            }
            if (endedAt < 0) {
                return;
            }
            GemType type = RUN_TYPES[run];
            if (RUN_SHOWN[run]) {
                for (int s = 0; s < SHOT_UPDATES.length; s++) {
                    if (tick == endedAt + SHOT_UPDATES[s]) {
                        effectShot(cry(type) + "_cast_" + SHOT_LETTERS[s], SHOT_UPDATES[s], type);
                    }
                }
                if (run == 1 && tick == endedAt + AFTER_UPDATES - 2) {
                    note(f("AC6 after the last effect ended (%d updates after Intimidating Cry's cast ended; the cast "
                                    + "part lasts %d updates at most, AC3): live warcry particles %d, plays %d: 0 = %b",
                            tick - endedAt, (int) Math.ceil(effects.warcryArt(type).getCast().longestLife() / DT),
                            effects.countWarcryParticles(), effects.countWarcryPlays(),
                            effects.countWarcryParticles() == 0 && effects.countWarcryPlays() == 0));
                }
            } else if (run == 2 && tick == endedAt && taken.add("warcry_no_effect")) {
                FrameCapture.request("warcry_no_effect");
                note(f("AC5 warcry_no_effect: Enduring Cry with the effect off, +0 ms after the cast ends (as "
                                + "enduring_cast_a): the old ring (a disc of %.0f px radius in the hand-set warm colour, "
                                + "fading over %d updates) drawn %d; warcry plays %d, particles %d", Warcry.RADIUS,
                        SkillEffects.WARCRY_RING_UPDATES, effects.countWarcryRings(), effects.countWarcryPlays(),
                        effects.countWarcryParticles()));
            }
        }

        // An AC5 shot: where the play is, the lit pixels of it drawn alone, and the old rings drawn (none).
        private void effectShot(String shot, int after, GemType type) {
            if (!taken.add(shot)) {
                return;
            }
            FrameCapture.request(shot);
            SkillEffects effects = zone.getEffects();
            StringBuilder text = new StringBuilder(f("AC5 %s: +%d ms after %s's cast ends (%d updates); the player at "
                            + "(%.0f, %.0f); old rings drawn %d (0: no placeholder)", shot, Math.round(after * DT * 1000),
                    type.getDisplayName(), after, player.getFeetX(), player.getFeetY(), effects.countWarcryRings()));
            if (cast == null) {
                text.append("; no cast play  <-- WRONG");
            } else {
                int[] m = MoltenStrikeArt.measure(cast, cast.getX(), cast.getY());
                text.append(f("; the cast's play at (%.0f, %.0f): age %d updates, live particles %d, over %b; lit pixels "
                                + "of it drawn alone %d (farthest %d px from its point; the warcry's radius %.0f px)%s",
                        cast.getX(), cast.getY(), cast.getAge(), cast.countParticles(), cast.isOver(), m[0], m[1],
                        Warcry.RADIUS, m[0] == 0 ? (cast.isOver()
                                ? ": 0 because the file's effect is over by then (its particles live 0.40-0.90 s: AC3)"
                                : ": 0 while particles live: their alpha is near 0 at this age") : ""));
                for (ParticlePlayer.Source source : cast.getPhase().getSources()) {
                    text.append("; ").append(source.getBlock().label()).append(": ").append(cast.describeAlive(source));
                }
            }
            text.append(f("; taunted Drowned %d of %d", countTaunted(), pack.size()));
            note(text.toString());
        }

        private int countTaunted() {
            int count = 0;
            for (Monster monster : pack) {
                count += monster.isTauntedByWarcry() ? 1 : 0;
            }
            return count;
        }

        // AC6: what the cast did, the same text with the effect on and off when the gameplay is the same.
        private String runReport(int thisRun) {
            Player.WarcryUse use = zone.getCombat().getLog().getLastWarcry();
            if (use == null || use.type() != RUN_TYPES[thisRun]) {
                return "run " + (thisRun + 1) + ": no " + RUN_TYPES[thisRun].getDisplayName() + " cast ended  <-- WRONG";
            }
            StringBuilder taunted = new StringBuilder();
            for (Monster monster : use.taunted()) {
                taunted.append("Drowned ").append(pack.indexOf(monster) + 1).append(' ');
            }
            return f("%s level %d: power %d, taunted %d (%s), taunt %d updates (Warcry.TAUNT_MILLIS %d ms), endurance "
                            + "charges gained %d, life regeneration %.2f %% a second, movement speed +%d %%, buff %d "
                            + "updates; now: %s", use.type().getDisplayName(), use.level(), use.power(),
                    use.taunted().size(), taunted.toString().trim(), TAUNT_UPDATES, Warcry.TAUNT_MILLIS, use.charges(),
                    use.regenerationPercent(), use.speedPercent(), use.buffUpdates(), cryStateAtCast());
        }

        // The player's warcry state AC6 compares (the buffs' times count down the same in both runs).
        private String cryStateAtCast() {
            return f("endurance charges %d, empowered attacks %d, mana %.4f", player.getEnduranceCharges(),
                    player.getEmpoweredAttacks(), player.getMana());
        }

        // AC1: the file, the files it visited, its textures, the blocks read, played and not, the lines not used.
        private void fileLines(WarcryArt art) {
            String name = art.getType().getDisplayName();
            ParticleFile file = art.getFile();
            if (file == null) {
                note("AC1 " + name + ": particle file not read: " + art.getMissing() + "  <-- WRONG");
                return;
            }
            java.util.List<String> visited = new java.util.ArrayList<>();
            java.util.List<String> textures = new java.util.ArrayList<>();
            java.util.List<String> notes = new java.util.ArrayList<>();
            try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader()
                    .getResourceAsStream(art.getParticleFile())) {
                java.io.BufferedReader reader = new java.io.BufferedReader(new java.io.InputStreamReader(stream,
                        java.nio.charset.StandardCharsets.UTF_8));
                String line;
                while ((line = reader.readLine()) != null) {
                    if (line.startsWith("visited ")) {
                        visited.add(line.substring("visited ".length()));
                    } else if (line.startsWith("texture ") && !line.trim().equals("texture -")
                            && !textures.contains(line.substring("texture ".length()).trim())) {
                        textures.add(line.substring("texture ".length()).trim());
                    } else if (line.startsWith("note ") || line.startsWith("from ")) {
                        notes.add(line);
                    }
                }
            } catch (java.io.IOException | RuntimeException e) {
                note("AC1 " + name + ": could not read " + art.getParticleFile() + ": " + e.getMessage() + "  <-- WRONG");
            }
            note(f("AC1 %s: resources/%s exists: %d lines; emitters read %d (header count %d), trails read %d (header "
                            + "count %d), meshes %d (header %d), distortion %d (header %d): read = counted %b", name,
                    file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                    file.getTrails().size(), file.declaredCount("trails"), countMeshes(file), file.declaredCount("mesh"),
                    countDistortion(file), file.declaredCount("distortion"),
                    file.getEmitters().size() == file.getCountedEmitters()
                            && file.getTrails().size() == file.declaredCount("trails")));
            note("AC1 " + name + ": the file's start and note lines: " + String.join(" | ", notes));
            note("AC1 " + name + ": visited " + visited.size() + ": " + String.join("; ", visited)
                    + " (no sibling shared warcry effect is named: the .ao names only its own .pet files, no .epk and "
                    + "no .trl)");
            int present = 0;
            StringBuilder list = new StringBuilder();
            for (String texture : textures) {
                boolean there = ScenarioRegistry.class.getClassLoader().getResource(art.getFolder() + texture) != null;
                present += there ? 1 : 0;
                list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
            }
            note(f("AC1 %s: textures named %d, PNG present beside the file %d: all present %b (%s)", name,
                    textures.size(), present, present == textures.size(), list));
            ParticlePlayer.Phase phase = art.getCast();
            StringBuilder playing = new StringBuilder();
            for (ParticlePlayer.Source source : phase.getSources()) {
                playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
            }
            note(f("AC1 %s: part cast: played %d%s", name, phase.getSources().size(),
                    phase.getSources().isEmpty() ? ": no flat or camera-facing emitter: the old ring stays" : ": "
                            + playing));
            int notPlayed = 0;
            for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phase.getNotDrawn().entrySet()) {
                ParticleFile.Emitter block = left.getKey();
                notPlayed++;
                note(f("AC1 %s: cast not played: %s (texture %s, mesh %s, blend %s, face %s, lifetime %.2f s, size %.2f "
                                + "-> %.2f units x emit_scale %.3f = %.1f -> %.1f px): %s", name, block.label(),
                        block.text("texture", "-"), block.text("mesh", "-"), block.text("blend", "-"),
                        block.text("face", "-"), block.lifetime(), block.curve("size", 0).first(0),
                        block.curve("size", 0).last(0), block.emitScale(),
                        block.curve("size", 0).first(0) * block.emitScale() * K,
                        block.curve("size", 0).last(0) * block.emitScale() * K, left.getValue()));
            }
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                if (each.getValue().startsWith("not played")) {
                    notPlayed++;
                    ParticleFile.Emitter block = each.getKey();
                    note(f("AC1 %s: not played (no part): %s (type %s, texture %s, blend %s, face %s, lifetime %.2f s, "
                                    + "emitter_duration %.2f s, locked_to_bone %s, offset %s): %s; its curves are "
                                    + "written as `raw <name>_V2 <values> <points> ...` lines the reader does not read "
                                    + "(%d raw lines: %s)", name, block.label(), block.type(), block.text("texture", "-"),
                            block.blend(), block.face(), block.lifetime(), block.emitterDuration(),
                            block.text("locked_to_bone", "-"), block.text("offset", "-"), each.getValue(),
                            block.all("raw").size(), String.join(" | ", block.all("raw"))));
                }
            }
            java.util.List<String> meshes = new java.util.ArrayList<>();
            for (ParticleFile.Emitter block : file.getEmitters()) {
                if (block.isMesh()) {
                    meshes.add(block.label() + " (" + block.text("mesh", "-") + (block.isDistortion()
                            ? ", distortion" : "") + ")");
                }
            }
            note(f("AC1 %s: blocks: %d emitters + %d trails read; played %d; not played %d (each with its reason "
                            + "above); mesh emitters %d, not played (drawn on 3D models, not flat pictures): %s; "
                            + "distortion emitters %d; trails %d; blocks in no part %d", name, file.getEmitters().size(),
                    file.getTrails().size(), phase.getSources().size(), notPlayed, meshes.size(),
                    String.join(", ", meshes), countDistortion(file), file.getTrails().size(), art.ungiven().size()));
            java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String k : block.keys()) {
                    if (!USED.contains(k)) {
                        notUsed.merge(k, block.all(k).size(), Integer::sum);
                    }
                }
            }
            note("AC1 " + name + ": lines of the blocks the code does not use, by name (count): " + notUsed
                    + "; of these: texture_game (the game path, a name only), stretch_variance (stretch read without a "
                    + "roll), offset (the bone's offset; the rig's bones are not exported, every emitter starts at the "
                    + "player's feet), rotation_direction, anim_play_once, `raw` (fields the exporter writes raw: "
                    + "is_locked_movement_to_bone, lock_mode, scale_duration_to_parent, emit_speed_threshold, flip_mode"
                    + (hasV2(file) ? ", and weapon_buff.pet's _V2 curves and its other raw fields, listed above" : "")
                    + "); unknown to every player: " + file.getUnknownKeys());
            note("AC1 " + name + ": header lines not used by the player, by name (count): " + file.getUnused());
        }

        private static int countDistortion(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isDistortion() ? 1 : 0;
            }
            return count;
        }

        // Whether a block writes a curve as a `raw <name>_V2 ...` line.
        private static boolean hasV2(ParticleFile file) {
            for (ParticleFile.Emitter block : file.getBlocks()) {
                for (String raw : block.all("raw")) {
                    if (raw.split("\\s+")[0].endsWith("_V2")) {
                        return true;
                    }
                }
            }
            return false;
        }

        private static int countMeshes(ParticleFile file) {
            int count = 0;
            for (ParticleFile.Emitter block : file.getEmitters()) {
                count += block.isMesh() ? 1 : 0;
            }
            return count;
        }

        // AC2: each block's part and start line, and each played emitter's numbers.
        private void emitterLines(WarcryArt art) {
            String name = art.getType().getDisplayName();
            for (java.util.Map.Entry<ParticleFile.Emitter, String> each : art.getGiven().entrySet()) {
                note("AC2 " + name + ": part of " + each.getKey().label() + ": " + each.getValue());
            }
            ParticlePlayer.Phase phase = art.getCast();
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
                double[] tint = block.tint();
                note(f("AC2 %s: %s, source %s, index %d, texture %s, tint %s, blend %s%s (graphs %s), type %s, face %s "
                                + "(drawn %s); lifetime %.3f s (lifetime_variance %.3f s); rate %.3f/s x emitter_duration "
                                + "%.3f s = %.3f particles (born in one play %d: the live player rounds the rate added up "
                                + "over the emitter's time); size %.3f at 0, %.3f at 1 (x emit_scale %.5f x %.4f px per "
                                + "unit = %.1f -> %.1f px across, size_variance %.2f units); alpha %.3f at 0, %.3f at 1 "
                                + "(opacity %.3f at 0, %.3f at 1); colour 1 1 1 all its life; start `%s %s %s %s`; part %s",
                        name, block.label(), block.source(), block.index(), block.texture(),
                        tint == null ? "-" : f("%s %s %s", tint[0], tint[1], tint[2]), block.blend(),
                        source.isAdditive() ? " (added light)" : source.isMultiply() ? " (multiplied)" : "",
                        block.graphs(), block.type(), block.face(), source.isFlat() ? "flat, under the creatures"
                                : "facing the camera, over the creatures", block.lifetime(), block.lifetimeVariance(),
                        block.curve("rate", 0).mean(), source.getDuration(), exact, m.born, size.first(0),
                        size.last(0), block.emitScale(), K, size.first(0) * block.emitScale() * K,
                        size.last(0) * block.emitScale() * K, block.sizeVariance(), alpha.first(0), alpha.last(0),
                        opacity.first(0), opacity.last(0), start.time(), start.animation(), start.boneGroup(),
                        start.file(), WarcryArt.CAST));
            }
            note("AC2 " + name + ": no emitter is played that the file does not name: the sources are the file's blocks "
                    + "started by the `warcry_instant` animation, minus the mesh and distortion ones");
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

        // AC3: 400 plays of the cast headless: each emitter's mean age at death, and the part's length.
        private void lifetimes(WarcryArt art) {
            String name = art.getType().getDisplayName();
            int runs = 400;
            ParticlePlayer.Phase phase = art.getCast();
            java.util.List<ParticlePlayer.Source> sources = phase.getSources();
            if (sources.isEmpty()) {
                note("AC3 " + name + ": no emitter played, length 0 updates");
                return;
            }
            int[] died = new int[sources.size()];
            double[] ageSum = new double[sources.size()];
            double[] rolledSum = new double[sources.size()];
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
                    rolledSum[k] += m.rolledLifetimeSum;
                }
            }
            double nominal = 0;
            double longest = 0;
            for (int k = 0; k < sources.size(); k++) {
                ParticlePlayer.Source source = sources.get(k);
                double life = source.getLifetime();
                double variance = source.getLifetimeVariance();
                double mean = ageSum[k] / Math.max(1, died[k]);
                nominal = Math.max(nominal, source.getStartTime() + source.getDuration() + life);
                longest = Math.max(longest, source.getStartTime() + source.getDuration() + life + variance);
                note(f("AC3 %s %s: %d particles over %d plays; lifetime %.3f s, lifetime_variance %.3f s (read as "
                                + "seconds either way, uniform, as spec 087's player; the shortest roll %.3f s is over one "
                                + "update: no clamp, so the expected mean is the lifetime); mean rolled lifetime %.4f s; "
                                + "mean age at death %.4f s (%+.1f ms off the lifetime: within one update, 17 ms = %b)",
                        name, source.getBlock().label(), died[k], runs, life, variance, life - variance,
                        rolledSum[k] / Math.max(1, died[k]), mean, (mean - life) * 1000,
                        Math.abs(mean - life) <= 0.017));
            }
            int nominalUpdates = (int) Math.round(nominal / DT);
            int longestUpdates = (int) Math.round(longest / DT);
            note(f("AC3 %s cast length (updates from the start until its last particle is gone) over %d plays: %d-%d, "
                            + "mean %.1f; the file's longest start + emitter_duration + lifetime = %.3f s = %d updates; with "
                            + "lifetime_variance at most %.3f s = %d updates; each play's length is its longest-lived "
                            + "particle's rolled life, so it spreads between the two; the longest measured within 2 "
                            + "updates of the longest it can last = %b", name, runs, lengthMin, lengthMax,
                    lengthSum / runs, nominal, nominalUpdates, longest, longestUpdates,
                    Math.abs(lengthMax - longestUpdates) <= 2));
            note(f("AC3 / scope 5 %s timing: the effect plays after the cast, from its end; it lasts %.3f s (%.3f s at "
                            + "most with the lifetime roll); the project's cast stays %d ms (Warcry.CAST_MILLIS, "
                            + "T:grantedeffects): the effect's nominal length is %.0f ms shorter than the cast, and its "
                            + "longest possible play %.0f ms longer; the file holds no cast time of its own", name,
                    nominal, longest, Warcry.CAST_MILLIS, Warcry.CAST_MILLIS - nominal * 1000,
                    longest * 1000 - Warcry.CAST_MILLIS));
        }

        // AC4 / scope 7: the biggest flat emitter's largest size against the warcry's radius.
        private void sizes(WarcryArt art) {
            String name = art.getType().getDisplayName();
            ParticleFile.Emitter biggest = null;
            for (ParticlePlayer.Source source : art.getCast().getSources()) {
                if (source.isFlat() && (biggest == null || largest(source.getBlock()) > largest(biggest))) {
                    biggest = source.getBlock();
                }
            }
            if (biggest == null) {
                note("AC4 scope 7 " + name + ": no flat emitter played  <-- WRONG");
                return;
            }
            double px = largest(biggest) * K;
            double withRoll = (biggest.curve("size", 0).largest(0) + biggest.sizeVariance()) * biggest.emitScale() * K;
            note(f("AC4 scope 7 %s: the biggest flat (XYLock) emitter, %s (%s): at its largest size %.3f units x "
                            + "emit_scale %.5f x %.4f = %.1f px across, %.1f px from its centre to its edge (%.1f px with "
                            + "the largest size roll +%.2f units); Warcry.RADIUS %.0f px; difference %.1f px (%s, x%.3f); "
                            + "drawn flat it is squashed to half its height (ParticlePlayer.FLAT), as the ring was not; the "
                            + "picture is not resized", name, biggest.label(), biggest.text("texture", "-"),
                    biggest.curve("size", 0).largest(0), biggest.emitScale(), K, px, px / 2, withRoll / 2,
                    biggest.sizeVariance(), Warcry.RADIUS, Math.abs(px / 2 - Warcry.RADIUS),
                    px / 2 > Warcry.RADIUS ? "larger" : "smaller", px / 2 / Warcry.RADIUS));
        }

        private static double largest(ParticleFile.Emitter block) {
            return block.curve("size", 0).largest(0) * block.emitScale();
        }

        // AC4: the constants the change adds, and the ring's look that is no longer drawn with the effect on.
        private void constants() {
            note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                    + "world unit (unverified); nothing else scales the file's sizes, speeds, gravity or times",
                    Player.PIXELS_PER_UNIT, K));
            note(f("AC4 constants the change adds: none that change the effect. WarcryArt: the part's name (`cast`), the "
                            + "animation that picks it (CAST_ANIMATION = `warcry_instant`, the default_animation of "
                            + "enduring_cry.ao and intimidating_cry.ao, a name read from the game's file), and "
                            + "WARM_UP_LIMIT = 200 updates (a warm-up play's longest run at loading, over the cast's 55 "
                            + "at most: AC3; for drawing speed only). Warm-up at loading took %.0f ms (Enduring Cry) and "
                            + "%.0f ms (Intimidating Cry). SkillEffects: none (the plays' seeds come from the existing "
                            + "nextPlaySeed); ZoneScene: none",
                    zone.getEffects().warcryArt(GemType.ENDURING_CRY).getWarmUpMillis(),
                    zone.getEffects().warcryArt(GemType.INTIMIDATING_CRY).getWarmUpMillis()));
            note(f("AC4 no longer drawn with the effect on (kept only for the switch WarcryArt.setShown(false), "
                            + "scope 4): the placeholder ring of SkillEffects.addWarcryRing (a disc of alpha 45, a 14 px "
                            + "rim of alpha 150 and a 5 px bright rim of alpha 235 at Warcry.RADIUS %.0f px, full for the "
                            + "first half of WARCRY_RING_UPDATES %d updates, then fading), in ZoneScene's hand-set colours "
                            + "ENDURING_RING (255, 190, 90) and INTIMIDATING_RING (225, 45, 35). With the effect on, both "
                            + "warcries are drawn by the file: the same scream_shockwave block in both files, tint 5 0.4 "
                            + "0.25 (an HDR red-orange), so both cries look alike on the ground; they differ only in "
                            + "their mesh emitters (not drawn)", Warcry.RADIUS, SkillEffects.WARCRY_RING_UPDATES));
        }

        // AC7: casts' effects headless from the same seed, every particle's position 150 ms after the cast. The
        // file gives two particles a cast (scream_shockwave.pet's 245 per second for 0.01 s), so 32 values need
        // eight casts: four of each warcry at eight points, in one new SkillEffects.
        private void sameSeed() {
            java.util.List<double[]> one = castsHeadless(4242);
            java.util.List<double[]> two = castsHeadless(4242);
            java.util.List<double[]> other = castsHeadless(4243);
            int sampled = 0;
            int equal = 0;
            for (int i = 0; i < Math.min(one.size(), two.size()) && sampled < 32; i++) {
                for (int c = 0; c < 2 && sampled < 32; c++) {
                    sampled++;
                    equal += one.get(i)[c] == two.get(i)[c] ? 1 : 0;
                }
            }
            String rollsOne = rollsHeadless(4242);
            String rollsTwo = rollsHeadless(4242);
            String rollsOther = rollsHeadless(4243);
            note(f("AC7 eight casts played headless (a new SkillEffects each time, seeded: addWarcryCast of Enduring Cry "
                            + "and Intimidating Cry in turn at eight points 100 px apart, all in one update), 150 ms (9 "
                            + "updates) after: live particles %d and %d; %d of %d sampled values equal (x and y of the "
                            + "first %d particles): all equal %b. The positions alone do not show the seed (the emitter's "
                            + "spread and speed_variance are 0: every particle leaves along the aim at 0.087 units a "
                            + "second); the seeded rolls are the sizes and lifetimes: the same seed gives the same "
                            + "(%b), seed 4243 differs (%b): seed 4242: %s", one.size(), two.size(), equal, sampled,
                    sampled / 2, equal == sampled && sampled == 32, rollsOne.equals(rollsTwo),
                    !rollsOne.equals(rollsOther), rollsOne));
            note("AC7 seed 4243 for comparison: " + rollsOther + "; positions of seed 4243 equal to seed 4242's = "
                    + samePositions(one, other));
        }

        private static boolean samePositions(java.util.List<double[]> a, java.util.List<double[]> b) {
            if (a.size() != b.size()) {
                return false;
            }
            for (int i = 0; i < a.size(); i++) {
                if (a.get(i)[0] != b.get(i)[0] || a.get(i)[1] != b.get(i)[1]) {
                    return false;
                }
            }
            return true;
        }

        private SkillEffects headless(long seed) {
            WarcryArt.setShown(true);
            SkillEffects effects = new SkillEffects();
            effects.seed(seed);
            for (int i = 0; i < 8; i++) {
                effects.addWarcryCast(i % 2 == 0 ? GemType.ENDURING_CRY : GemType.INTIMIDATING_CRY,
                        standX + 100 * i, standY, Warcry.RADIUS, java.awt.Color.WHITE);
            }
            for (int i = 0; i < 9; i++) {
                effects.update(java.util.List.of(), player, zone.getInstance().getMap(), (monster, hit) -> { },
                        hit -> { });
            }
            return effects;
        }

        private java.util.List<double[]> castsHeadless(long seed) {
            return headless(seed).warcryPositions();
        }

        // The newest cast's particles (its size and lifetime rolls), as text.
        private String rollsHeadless(long seed) {
            ParticlePlayer.Play play = headless(seed).getLastWarcryCast();
            StringBuilder text = new StringBuilder();
            for (ParticlePlayer.Source source : play.getPhase().getSources()) {
                text.append(play.describeAlive(source));
            }
            return text.toString();
        }
    }

    // Spec 092 AC8: both warcries' cast effects started in the same update (test set-up, the effect only, no cast,
    // no taunt and no buff: SkillEffects.addWarcryCast twice at the player's feet), again as soon as they are over,
    // so the effect plays all through the 300 measured updates.
    static class WarcryEffectFrameTime extends WarcryScript {
        private static final int SAMPLE = 300;
        private final java.util.List<Double> frames = new java.util.ArrayList<>();
        private final java.util.List<Integer> madePerFrame = new java.util.ArrayList<>();
        private final java.util.List<String> slow = new java.util.ArrayList<>();
        private boolean counting;
        private int counted;
        private int startedAt;
        private int peak;
        private int lastMade;
        private int pairs;

        @Override
        protected String name() {
            return "warcry_effect_frame_time";
        }

        @Override
        protected void script() {
            then(1, () -> {
                FrameCapture.allowFrames(6000);
                WarcryArt.setShown(true);
                player.setLevel(10);
                wearVigilant(player, enduring, null, null);
                moveAwayFromSpawn();
                paintGroundAround(zone, player);
                zone.getCombat().seedSkillEffects(92);
            });
            then(5, () -> {
                lastMade = ParticlePlayer.getImagesMade();
                note(String.format(java.util.Locale.ROOT, "setup: every %d updates (the cast effect's longest life) "
                                + "Enduring Cry's and Intimidating Cry's cast effects started in the same update at the "
                                + "player's feet (SkillEffects.addWarcryCast: two records, the effect only); pictures "
                                + "made by the particle player before %d (prepared at loading: %d and %d)", cycle(),
                        lastMade, zone.getEffects().warcryArt(GemType.ENDURING_CRY).countPictures(),
                        zone.getEffects().warcryArt(GemType.INTIMIDATING_CRY).countPictures()));
                startBoth();
                counting = true;
            });
            then(SAMPLE + 2, () -> {
            });
            then(1, this::report);
            then(1, () -> game.stop());
        }

        // Updates from one pair of casts to the next: the longer cast effect's longest life.
        private int cycle() {
            double longest = Math.max(zone.getEffects().warcryArt(GemType.ENDURING_CRY).getCast().longestLife(),
                    zone.getEffects().warcryArt(GemType.INTIMIDATING_CRY).getCast().longestLife());
            return (int) Math.ceil(longest / ParticlePlayer.SECONDS_PER_UPDATE - 1e-9);
        }

        private void startBoth() {
            SkillEffects effects = zone.getEffects();
            effects.addWarcryCast(GemType.ENDURING_CRY, player.getFeetX(), player.getFeetY(), Warcry.RADIUS,
                    java.awt.Color.WHITE);
            effects.addWarcryCast(GemType.INTIMIDATING_CRY, player.getFeetX(), player.getFeetY(), Warcry.RADIUS,
                    java.awt.Color.WHITE);
            startedAt = counted;
            pairs++;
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
            peak = Math.max(peak, effects.countWarcryParticles());
            if (game.getLastFrameMillis() > 33) {
                slow.add(String.format(java.util.Locale.ROOT, "update %d (%d after its casts started): %.1f ms, %d live",
                        counted, counted - startedAt, game.getLastFrameMillis(), effects.countWarcryParticles()));
            }
            counted++;
            if (counted == 18) {
                FrameCapture.request("warcry_effect_frame_time");
                note(String.format(java.util.Locale.ROOT, "AC8 shot warcry_effect_frame_time at +300 ms after the first "
                                + "two casts' effects started: warcry plays %d, live particles %d, old rings %d",
                        effects.countWarcryPlays(), effects.countWarcryParticles(), effects.countWarcryRings()));
            }
            if (counted - startedAt == cycle() && counted < SAMPLE) {
                startBoth();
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
            note(frameTimeSummary("AC8 both warcries' cast effects", measured));
            note("AC8 frames over 33 ms: " + (slow.isEmpty() ? "none" : String.join("; ", slow)));
            note(String.format(java.util.Locale.ROOT, "AC8 %d updates measured (the first left out), %d times both "
                            + "effects: average %.2f ms (under 16.7 = %b), slowest %.2f ms (no frame over 50 = %b); peak "
                            + "live particles %d (under 600 = %b); warm-up at loading %.0f ms and %.0f ms",
                    measured.size(), pairs, average, average < 16.7, worst, worst <= 50, peak, peak < 600,
                    zone.getEffects().warcryArt(GemType.ENDURING_CRY).getWarmUpMillis(),
                    zone.getEffects().warcryArt(GemType.INTIMIDATING_CRY).getWarmUpMillis()));
            note(String.format(java.util.Locale.ROOT, "AC8 new BufferedImages made by the particle player: %d on the first "
                            + "frame, %d on the %d frames after it: 0 per frame after the first = %b", madePerFrame.get(0),
                    madeAfterFirst, madePerFrame.size() - 1, madeAfterFirst == 0));
        }
    }
}
