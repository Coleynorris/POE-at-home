package scenarios;

import Exile.actors.Creature;
import Exile.items.EquipmentSlot;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.effects.ParticleFile;
import Exile.effects.ParticlePlayer;
import Exile.actors.Player;
import Exile.items.SocketColour;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Spec 105: Double Strike's and Viper Strike's effects from the game's particle data. What its three scenarios
// share: the strikes of a use followed, the effect drawn alone round a point, the file notes (AC1, AC2), the
// lifetimes (AC3), the extent against the weapon's reach (scope 4), the particle bound (AC10).
// (Over TemplarScript, a ShadowScript too, so the Templar's helpers serve spec 106's Holy Strike.)
public abstract class StrikeEffectScript extends TemplarScript {
    protected static final long SEED = 105;
    protected static final double DT = ParticlePlayer.SECONDS_PER_UPDATE;
    protected static final double K = ParticlePlayer.PX_PER_WORLD_UNIT;
    protected static final double LIFE = 100000;
    // The block keys the live player (ParticlePlayer.Source, Phase.add) and the two arts read; any other is not
    // used.
    private static final java.util.Set<String> USED = java.util.Set.of("source", "index", "texture", "tint",
            "graph", "unread", "type", "start", "bone", "frames", "blend", "lifetime", "lifetime_variance",
            "infinite", "emitter_duration", "emitter_duration_max", "rate", "speed", "speed_variance", "speed_up",
            "speed_up_variance", "spread", "gravity", "gravity_variance", "size", "size_variance", "rotation_speed",
            "rotation_speed_variance", "rotation_lock", "stretch", "opacity", "colour", "alpha", "emit_alpha",
            "emit_scale", "face", "anim_speed", "gain", "locked_to_bone", "material", "mesh");
    protected int ticks;
    protected Item gloves;
    protected Monster target;

    @Override
    public void update(ExileGame game, int updatesInZone) {
        super.update(game, updatesInZone);
        ticks++;
        if (game.getCurrentZone() != null && target != null) {
            watch();
        }
    }

    // Each update after the scenario's step: what it follows.
    protected void watch() {
    }

    // The gem in the one green socket of gloves he wears, no weapon (a skill comes from a worn item's socket).
    protected void gemInGloves(Item gem) {
        Player player = player();
        gloves = new Item(ItemBase.RAWHIDE_GLOVES);
        gloves.setSockets(java.util.List.of(SocketColour.GREEN), new boolean[0]);
        gloves.getSockets().get(0).setGem(gem);
        // Worn without their level 3 requirement (test set-up; the gloves only carry the socket).
        player.getEquipment().equipUnchecked(EquipmentSlot.GLOVES, gloves);
        player.refreshSkills();
        game.getGamePad().watchSkillKeys(player.getSkillBar().getKeys());
    }

    protected void glovesOff() {
        gloves.getSockets().get(0).setGem(null);
        player().getEquipment().unequip(EquipmentSlot.GLOVES);
    }

    // The plays drawn alone (both layers) on a mid-grey probe centred on (x, y): the pixels changed by more than 25
    // of 255 in a channel (lit, or darkened by a subtracted blend), and the farthest of them from (x, y) in px.
    static int[] litAround(java.util.List<ParticlePlayer.Play> plays, double x, double y) {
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
        double far = 0;
        for (int py = 0; py < side; py++) {
            for (int px = 0; px < side; px++) {
                int rgb = probe.getRGB(px, py);
                int change = Math.max(Math.abs(((rgb >> 16) & 255) - 128), Math.max(Math.abs(((rgb >> 8) & 255)
                        - 128), Math.abs((rgb & 255) - 128)));
                if (change > 25) {
                    count++;
                    far = Math.max(far, Math.hypot(px - side / 2.0, py - side / 2.0));
                }
            }
        }
        return new int[]{count, (int) Math.round(far)};
    }

    static int runToEnd(ParticlePlayer.Play play, int stopAt) {
        int updates = 0;
        while (!play.isOver() && updates < 3000) {
            if (updates == stopAt) {
                play.stop();
            }
            play.update();
            updates++;
        }
        return updates;
    }

    // The most particles of one play of a part alive at once by its file: for each emitter, its rate x the shorter
    // of its emitter_duration and its longest life (lifetime + lifetime_variance), the life for a continuous one,
    // rounded up.
    static double partBound(ParticlePlayer.Phase part) {
        double bound = 0;
        for (ParticlePlayer.Source source : part.getSources()) {
            ParticleFile.Emitter block = source.getBlock();
            double life = source.getLifetime() + source.getLifetimeVariance();
            boolean continuous = block.number("infinite", 0) != 0;
            bound += Math.ceil(block.curve("rate", 0).mean() * (continuous ? life
                    : Math.min(source.getDuration(), life)) - 1e-9);
        }
        return bound;
    }

    // AC1: the file, its visited files, its textures, the blocks played and not (each part), the lines not used.
    protected void fileNotes(String label, ParticleFile file, String folder, String[] parts,
                             ParticlePlayer.Phase[] phases, java.util.Map<ParticleFile.Emitter,
            java.util.List<String>> given) {
        if (file == null) {
            note("AC1 " + label + " particle file not read  <-- WRONG");
            return;
        }
        java.util.List<String> textures = new java.util.ArrayList<>();
        for (ParticleFile.Emitter block : file.getBlocks()) {
            String texture = block.text("texture", "-");
            if (!texture.equals("-") && !textures.contains(texture)) {
                textures.add(texture);
            }
        }
        note(f("AC1 %s: resources/%s exists: %d lines; emitters read %d (header count %d), trails %d (header %d), "
                        + "mesh emitters %d, distortion emitters %d (header counts %d, %d): read = counted %b",
                label, file.getPath(), file.getLines(), file.getEmitters().size(), file.getCountedEmitters(),
                file.getTrails().size(), file.declaredCount("trails"),
                file.getEmitters().stream().filter(ParticleFile.Emitter::isMesh).count(),
                file.getEmitters().stream().filter(ParticleFile.Emitter::isDistortion).count(),
                file.declaredCount("mesh"), file.declaredCount("distortion"),
                file.getEmitters().size() == file.getCountedEmitters()
                        && file.getTrails().size() == file.declaredCount("trails")));
        int kinds = 0;
        StringBuilder visited = new StringBuilder();
        for (String each : file.getVisited()) {
            visited.append(visited.length() == 0 ? "" : "; ").append(each);
            kinds++;
        }
        note("AC1 " + label + " visited " + kinds + " (.ao, .pet, .mat; no .epk or .trl reached): " + visited);
        int present = 0;
        StringBuilder list = new StringBuilder();
        for (String texture : textures) {
            boolean there = ScenarioRegistry.class.getClassLoader().getResource(folder + texture) != null;
            present += there ? 1 : 0;
            list.append(list.length() == 0 ? "" : ", ").append(texture).append(there ? "" : " MISSING");
        }
        note(f("AC1 %s textures named %d, PNG present beside the file %d: all present %b (%s)", label,
                textures.size(), present, present == textures.size(), list));
        for (int p = 0; p < phases.length; p++) {
            StringBuilder playing = new StringBuilder();
            for (ParticlePlayer.Source source : phases[p].getSources()) {
                playing.append(playing.length() == 0 ? "" : ", ").append(source.getBlock().label());
            }
            note(f("AC1 %s part \"%s\": played %d emitters: %s", label, parts[p], phases[p].getSources().size(),
                    playing.length() == 0 ? "none" : playing));
            for (java.util.Map.Entry<ParticleFile.Emitter, String> left : phases[p].getNotDrawn().entrySet()) {
                note("AC1 " + label + " part \"" + parts[p] + "\": not played " + left.getKey().label() + " ("
                        + left.getKey().texture() + "): " + left.getValue());
            }
        }
        for (java.util.Map.Entry<ParticleFile.Emitter, java.util.List<String>> each : given.entrySet()) {
            note("AC1 " + label + " block " + each.getKey().label() + ": " + String.join("; ", each.getValue()));
        }
        java.util.Map<String, Integer> notUsed = new java.util.TreeMap<>();
        java.util.Map<String, Integer> raws = new java.util.TreeMap<>();
        for (ParticleFile.Emitter block : file.getBlocks()) {
            for (String k : block.keys()) {
                if (!USED.contains(k)) {
                    notUsed.merge(k, block.all(k).size(), Integer::sum);
                }
            }
            for (String value : block.all("raw")) {
                raws.merge(value.trim().split("\\s+")[0], 1, Integer::sum);
            }
        }
        note("AC1 " + label + " lines of the blocks the code does not use, by name (count): " + notUsed);
        note("AC1 " + label + " of them the `raw` lines (the exporter's unread fields), by name: " + raws
                + "; of these only blend_mode is read (ParticleFile.blend) and scale_duration_to_parent (the loop "
                + "flag, only for a play given a parent length: none here, so each emitter plays once); "
                + "is_scaled_to_parent (the sparks' scale by the rig, not read), priority, emit_interval, "
                + "use_world_speed, colour_variance, is_locked_movement_to_bone, emit_speed_threshold not read");
        note("AC1 " + label + " header lines not used by the player, by name (count): " + file.getUnused()
                + "; keys no player knows: " + file.getUnknownKeys());
    }

    // AC2: each played emitter's numbers, from one headless play of its part.
    protected void emitterNotes(String label, String[] parts, ParticlePlayer.Phase[] phases, String[] moments) {
        for (int p = 0; p < phases.length; p++) {
            ParticlePlayer.Phase phase = phases[p];
            ParticlePlayer.Play play = phase.play(0, 0, 0, 1);
            runToEnd(play, (int) Math.ceil(phase.longestLife() / DT));
            for (ParticlePlayer.Source source : phase.getSources()) {
                ParticleFile.Emitter block = source.getBlock();
                ParticleFile.Curve size = block.curve("size", 0);
                ParticleFile.Curve alpha = block.curve("alpha", 1);
                boolean continuous = block.number("infinite", 0) != 0;
                ParticlePlayer.Measured m = play.measured(source);
                StringBuilder starts = new StringBuilder();
                for (ParticleFile.Start start : block.starts()) {
                    starts.append(starts.length() == 0 ? "" : " | ").append(f("start %s %s %s %s", start.time(),
                            start.animation(), start.boneGroup(), start.file()));
                }
                note(f("AC2 %s \"%s\" %s: source %s, index %d, texture %s, blend %s%s, type %s, face %s (drawn %s); "
                                + "lifetime %.3f s (variance %.3f s); %s; size %.3f at 0, %.3f at 1 (x emit_scale %.3f "
                                + "x %.4f = %.1f -> %.1f px), alpha %.3f at 0, %.3f at 1; speed %.1f at 0; starts: %s; "
                                + "plays %s", label, parts[p], block.label(), block.source(), block.index(),
                        block.texture(), block.blend(), source.isAdditive() ? " (added light)" : source.isSubtract()
                                ? " (subtracted light)" : "", block.type(), block.face(), source.isFlat()
                                ? "flat, under the creatures" : "facing the camera, over the creatures",
                        block.lifetime(), block.lifetimeVariance(), continuous
                                ? f("rate %.3f/s continuous (infinite 1) while the part plays", source.getRate())
                                : f("rate %.3f/s x emitter_duration %.3f s = %.3f particles (born in one play %d)",
                                block.curve("rate", 0).mean(), source.getDuration(),
                                block.curve("rate", 0).mean() * source.getDuration(), m.born),
                        size.first(0), size.last(0), block.emitScale(), K, size.first(0) * block.emitScale() * K,
                        size.last(0) * block.emitScale() * K, alpha.first(0), alpha.last(0),
                        block.curve("speed", 0).first(0), starts, moments[p]));
            }
        }
    }

    // AC3: 200 plays of each part headless: each emitter's mean age at death against its lifetime (or the mean of
    // its rolled lifetimes clamped to one update), and the play's length against its longest life + 2 updates (a
    // continuous part stopped after `stopAfter` updates, its length then counted from the stop).
    protected void lifetimeNotes(String label, String[] parts, ParticlePlayer.Phase[] phases, int stopAfter) {
        // Enough plays that the sample's own spread (a lifetime_variance of 0.5 s rolls lives over 0.65 s) stays a few
        // ms: 200 plays left 600 particles, a standard error of about 8 ms.
        int runs = 2000;
        for (int p = 0; p < phases.length; p++) {
            ParticlePlayer.Phase phase = phases[p];
            java.util.List<ParticlePlayer.Source> sources = phase.getSources();
            boolean continuous = false;
            for (ParticlePlayer.Source source : sources) {
                continuous |= source.getBlock().number("infinite", 0) != 0;
            }
            int[] died = new int[sources.size()];
            double[] ageSum = new double[sources.size()];
            double[] rolledSum = new double[sources.size()];
            int lengthMax = 0;
            for (int s = 0; s < runs; s++) {
                ParticlePlayer.Play play = phase.play(0, 0, 0, 1000 + s * 7919L);
                int length = runToEnd(play, continuous ? stopAfter : Integer.MAX_VALUE);
                lengthMax = Math.max(lengthMax, continuous ? length - stopAfter : length);
                for (int k = 0; k < sources.size(); k++) {
                    ParticlePlayer.Measured m = play.measured(sources.get(k));
                    died[k] += m.died;
                    ageSum[k] += m.ageAtDeathSum;
                    rolledSum[k] += m.rolledLifetimeSum;
                }
            }
            for (int k = 0; k < sources.size(); k++) {
                ParticlePlayer.Source source = sources.get(k);
                double life = source.getLifetime();
                double variance = source.getLifetimeVariance();
                double expected = 0;
                int points = 10000;
                for (int i = 0; i < points; i++) {
                    double u = -1 + 2 * (i + 0.5) / points;
                    expected += Math.max(DT, life + u * variance);
                }
                expected /= points;
                double mean = ageSum[k] / Math.max(1, died[k]);
                note(f("AC3 %s \"%s\" %s: %d particles died over %d plays; lifetime %.3f s, lifetime_variance %.3f "
                                + "s (seconds either way, uniform, clamped to one update: spec 087's reading, "
                                + "UNVERIFIED); expected mean %.4f s; mean age at death %.4f s (%+.1f ms: within one "
                                + "update, 17 ms = %b); the lives rolled for these particles average %.4f s",
                        label, parts[p], source.getBlock().label(), died[k], runs, life, variance, expected, mean,
                        (mean - expected) * 1000, died[k] > 0 && Math.abs(mean - expected) <= 0.017,
                        rolledSum[k] / Math.max(1, died[k])));
            }
            double longest = continuous ? phase.longestLife() : phase.longestLife();
            note(f("AC3 %s \"%s\": over %d plays the last particle gone at most %d updates after %s; the longest "
                            + "life (start + emitter_duration + lifetime + variance%s) %.3f s = %d updates, + 2 = %d: "
                            + "within = %b", label, parts[p], runs, lengthMax, continuous ? "the stop (the part's "
                            + "emitters are continuous: stopped after " + stopAfter + " updates)" : "the start",
                    continuous ? "; continuous: lifetime + variance" : "", longest,
                    (int) Math.ceil(longest / DT - 1e-9), (int) Math.ceil(longest / DT - 1e-9) + 2,
                    lengthMax <= Math.ceil(longest / DT - 1e-9) + 2));
        }
    }

    // Scope 4: one play of a part headless at (x, y), every update until it ends (a continuous one stopped after
    // `stopAfter`): the farthest lit pixel from the point, against the weapon's reach; the biggest emitter against
    // the Drowned's drawn height.
    protected void sizeNotes(String label, String part, ParticlePlayer.Phase phase, double x, double y,
                             int stopAfter) {
        ParticlePlayer.Play play = phase.play(x, y, 0, 4242);
        int farthest = 0;
        int farthestAt = 0;
        StringBuilder curve = new StringBuilder();
        for (int u = 1; !play.isOver() && u < 400; u++) {
            if (u - 1 == stopAfter) {
                play.stop();
            }
            play.update();
            int[] lit = litAround(java.util.List.of(play), x, y);
            if (lit[1] > farthest) {
                farthest = lit[1];
                farthestAt = u;
            }
            if (u % 6 == 1) {
                curve.append(f("%s+%d ms: %d lit, %d px", curve.length() == 0 ? "" : "; ", (u - 1) * 1000 / 60,
                        lit[0], lit[1]));
            }
        }
        double reach = player().getReach();
        note(f("scope 4 %s \"%s\" headless play (seed 4242) at the monster's feet: lit pixels and the farthest lit "
                + "pixel from the feet by time: %s", label, part, curve));
        note(f("scope 4 %s \"%s\": the lit pixels end %d px from the monster's feet at their largest extent (+%d ms); "
                        + "the weapon's reach (Player.getReach(): %.1f units x Player.PIXELS_PER_UNIT %.1f) = %.1f "
                        + "px; ratio %.2f. Not resized: a mismatch is a FINDING, not fixed", label, part, farthest,
                (farthestAt - 1) * 1000 / 60, reach / Player.PIXELS_PER_UNIT, Player.PIXELS_PER_UNIT, reach,
                farthest / reach));
        ParticleFile.Emitter biggest = null;
        double biggestUnits = 0;
        for (ParticlePlayer.Source source : phase.getSources()) {
            ParticleFile.Emitter block = source.getBlock();
            double units = (block.curve("size", 0).largest(0) + block.sizeVariance()) * block.emitScale();
            if (biggest == null || units > biggestUnits) {
                biggest = block;
                biggestUnits = units;
            }
        }
        if (biggest != null) {
            int height = target.getSprite(Creature.State.IDLE).getShownHeight();
            double stretch = biggest.curve("stretch", 1).largest(0);
            note(f("scope 4 %s \"%s\": the biggest emitter played %s (%s): largest size %.2f units + size_variance "
                            + "%.2f, x emit_scale %.3f x %.4f = %.1f px across (x its largest stretch %.2f = %.1f px "
                            + "long); the Drowned's drawn height %d px: ratio %.2f (length %.2f); not resized",
                    label, part, biggest.label(), biggest.texture(), biggest.curve("size", 0).largest(0),
                    biggest.sizeVariance(), biggest.emitScale(), K, biggestUnits * K, stretch,
                    biggestUnits * K * stretch, height, biggestUnits * K / height, biggestUnits * K * stretch / height));
        }
    }

    protected void constantNotes() {
        note(f("AC4 one scale: ParticlePlayer.PX_PER_WORLD_UNIT = Player.PIXELS_PER_UNIT %.3f / 10.87 = %.4f px per "
                + "world unit (unverified); nothing else scales the files' sizes, speeds, gravity or times",
                Player.PIXELS_PER_UNIT, K));
        note("AC4 constants the change adds: none that change the effect. DoubleStrikeArt / ViperStrikeArt: the "
                + "folder, file, effect file, animation and part names, the table rows' names (text), WARM_UP_LIMIT "
                + "= 120 updates (a warm-up play's longest run at loading); SkillEffects: none (the seeds come from "
                + "the existing nextPlaySeed); ParticlePlayer / ParticleBlend: the SUBTRACT mode (no number), read "
                + "for Viper Strike only (setReadsSubtractive; the other skills, Intimidating Cry's one Subtractive "
                + "block included, keep their look)");
        note("AC4 removed (scope 5): nothing. Before this change neither skill's hit drew a picture of its own or a "
                + "shared one: ZoneScene.release draws HeavyStrikeArt's impact only for Heavy Strike, "
                + "SkillEffects.addStrikeMark only for Ancestral Call's spirit strikes, MoltenStrikeArt's hit only "
                + "for Molten Strike; Double Strike and Viper Strike showed only the damage numbers (and the "
                + "bleed's drops), which stay");
    }
}
