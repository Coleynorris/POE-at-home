package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Holy Strike's look, played from the game's own particle data (spec 106). Two sources, both read from the game's
// files kept in poe/skills/holy_strike/:
// - holy_strike_particles.txt, exported by export_particles.py from three effect files of
//   metadata/effects/spells/holy_strike/: holystrike_onehand.ao (the strike's own file: T:grantedeffects r11443 names
//   none, the one-hand file is picked by the sceptre's slot, unverified), holy_mace.ao (T:miscanimated r7995
//   HolyStrikeWeaponSubstitute, the armament) and holy_mace_refresh.ao (r7994 HolyStrikeRefresh). It holds the
//   strike's three trails (holy_trail.trl); the armament files' one emitter file, mace_fadein.pet, has GPU emitters
//   only, which the exporter does not write;
// - those GPU emitters, read by GpuEmitterReader from the .pet's and the two .ao files' translated copies and their
//   update / render materials.
// Three parts, one per effect file: a block is given to every part whose effect file one of its `start` lines names.
// - The strike: the trails ride the effect's own rig (smiteweapon.ast, read by EffectRig), spanned between the two
//   bones of their bone group (oneh_sword: aux_onehand_sword, aux_slash_onehand02). The rig stands still (its one
//   animation keeps the bones in place): it is the weapon's shape, carried by the character's hand, whose swing the
//   project does not have. So the head is read as going straight from the player's feet to the struck monster's over
//   the swing's time up to the hit (startStrike, unverified), at the height of the bones' middle and with their
//   distance as the trail's span. The trails are drawn from the update the hit lands (a miss draws none).
// - The armament (holy_mace.ao): mace_fadein.pet's burst on it at its `fadein` (the summon) and its `fadeout` (its fade).
// - The summon (holy_mace_refresh.ao): the same burst at the armament's feet at `teleport_in`, read as its summon.
// Every number comes from the files, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
public final class HolyStrikeArt {
    public static final String FOLDER = "poe/skills/holy_strike/";
    static final String PARTICLE_FILE = FOLDER + "holy_strike_particles.txt";
    public static final int STRIKE = 0;
    public static final int ARMAMENT = 1;
    public static final int SUMMON = 2;
    // The parts in this order: the strike's hit, the armament's fade-in and fade-out, its summon.
    public static final String[] EFFECT_FILES = {"holystrike_onehand.ao", "holy_mace.ao", "holy_mace_refresh.ao"};
    public static final String[] EFFECT_PATHS = {"metadata/effects/spells/holy_strike/holystrike_onehand.ao",
            "metadata/effects/spells/holy_strike/holy_mace.ao", "metadata/effects/spells/holy_strike/holy_mace_refresh.ao"};
    public static final String[] PARTS = {"strike hit", "armament fade-in and fade-out", "armament summon"};
    // The table row that picked each effect file, for the notes.
    public static final String[] PICKED_BY = {"T:grantedeffects r11443 HolyStrike names no effect file (Animation "
            + "Melee): the one-hand file picked by the slot's name (unverified)",
            "T:miscanimated r7995 HolyStrikeWeaponSubstitute", "T:miscanimated r7994 HolyStrikeRefresh"};

    private static HolyStrikeArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for it), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticleFile gpuFile;
    private GpuEmitterReader gpu;
    private EffectRig rig;
    private ParticlePlayer player;
    private final ParticlePlayer.Phase[] parts = new ParticlePlayer.Phase[EFFECT_FILES.length];
    // Each block of the files -> the parts it was given, with the start line that gave it, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> rigNotes = new ArrayList<>();
    // The trails' height above the ground (px) and span (world units), from the rig.
    private double trailHeight;
    private double trailSpan;
    private double warmUpMillis;

    private HolyStrikeArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        gpu = new GpuEmitterReader(FOLDER, EFFECT_PATHS[ARMAMENT], EFFECT_PATHS[SUMMON]);
        gpuFile = ParticleFile.parse(FOLDER + "mace_fadein.pet.json (GpuEmitterReader)", gpu.getLines());
        readRig();
        player = new ParticlePlayer(FOLDER);
        for (int p = 0; p < parts.length; p++) {
            parts[p] = player.newPhase();
        }
        List<ParticleFile.Emitter> blocks = new ArrayList<>(file.getBlocks());
        blocks.addAll(gpuFile.getBlocks());
        for (ParticleFile.Emitter block : blocks) {
            List<String> lines = new ArrayList<>();
            given.put(block, lines);
            for (ParticleFile.Start start : block.starts()) {
                String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
                int part = java.util.Arrays.asList(EFFECT_FILES).indexOf(effect);
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                if (part < 0) {
                    lines.add("not played: started by " + effect + ", none of the three files: " + line);
                    continue;
                }
                if (parts[part].getSources().stream().anyMatch(s -> s.getBlock() == block)
                        || parts[part].getNotDrawn().containsKey(block)) {
                    lines.add("also " + EFFECT_FILES[part] + ": " + line + playsWhen(part, start.animation()));
                    continue;
                }
                add(part, block);
                boolean played = parts[part].getSources().stream().anyMatch(source -> source.getBlock() == block);
                lines.add((played ? EFFECT_FILES[part] : "not played in " + EFFECT_FILES[part] + " ("
                        + parts[part].getNotDrawn().get(block) + ")") + ": " + line + playsWhen(part, start.animation()));
            }
            if (block.starts().isEmpty()) {
                lines.add("not played: no start line");
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // When a part's start line plays in the game here.
    private static String playsWhen(int part, String animation) {
        if (part == STRIKE) {
            return " -> drawn from the hit, swept along the swing";
        }
        if (part == ARMAMENT) {
            return animation.equals("fadein") ? " -> on the armament at its summon"
                    : animation.equals("fadeout") ? " -> on the armament when its fade begins"
                    : " -> not played (no such moment)";
        }
        return animation.equals("teleport_in") ? " -> at the armament's feet at its summon (UNVERIFIED reading)"
                : " -> not played: an armament is never moved or renewed in spec 103 (teleport_out)";
    }

    private void add(int part, ParticleFile.Emitter block) {
        ParticlePlayer.Phase phase = parts[part];
        if (block.isTrail()) {
            if (block.graphs().contains("POSTFX_TrailPhase_Blur")) {
                // A screen blur, not a picture: a distortion the player can't draw.
                phase.leaveOut(block, "its material " + GameMaterial.fileName(block.text("material", "-"))
                        + " is POSTFX_TrailPhase_Blur: it blurs the screen behind the trail (a distortion), "
                        + "draws no colour");
                return;
            }
            // Its colour: the material's Channel_LookUpColor at the picture's full brightness, times its Final Color
            // Multiplier (the lookup read as straight from black, unverified).
            GameMaterial material = GameMaterial.load(FOLDER, block.text("material", null));
            double[] tint = material == null ? null
                    : material.colourAt("Channel_LookUpColor", "Color Look Up RGB", 1);
            double[] multiplier = material == null ? null
                    : material.value("Channel_LookUpColor", "Final Color Multiplier");
            double gain = multiplier == null ? block.gain() : multiplier[0];
            phase.add(block, EFFECT_FILES[part], trailHeight, gain, ParticlePlayer.PX_PER_WORLD_UNIT, null, false, tint);
            ParticlePlayer.Source source = phase.find(block.label());
            if (source != null && trailSpan > 0) {
                source.setSpan(trailSpan);
            }
            if (source != null && material != null) {
                // Its shape from its material (the file's own scale and colour curves are flat 1): VTX_TrailPhase_Scale's
                // curve as its width and ALPHA_TrailPhase_Mask's as its alpha along it (the trail's phase read as its
                // points' share of life, head 0 to tail 1), ALPHA_TrailGradient_Mask's across its width (UNVERIFIED
                // readings of the graphs' names).
                double[][] width = material.points("VTX_TrailPhase_Scale", "00. Scale Curve");
                double[][] along = material.points("ALPHA_TrailPhase_Mask", "00. Alpha Curve");
                double[][] across = material.points("ALPHA_TrailGradient_Mask", "00. Alpha Curve");
                source.setTrailShape(width == null ? null : ParticleFile.Curve.of(width),
                        along == null ? null : ParticleFile.Curve.of(along),
                        across == null ? null : ParticleFile.Curve.of(across));
            }
            return;
        }
        // `locked_to_bone 1` carries its particles with the play's point (the armament as it walks).
        boolean follow = block.number("locked_to_bone", 0) != 0;
        int before = phase.getSources().size();
        phase.add(block, EFFECT_FILES[part], 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
        if (phase.getSources().size() > before) {
            ParticlePlayer.Source source = phase.getSources().get(before);
            double radius = block.rawNumber("circle_radius", 0);
            if (radius > 0) {
                // Born on its circle round the play's point (the GPU CircleEmitter's Radius), sent out through it.
                source.setRing((seconds, around) -> new double[]{radius * Math.cos(around),
                        radius * Math.sin(around)}, "CircleEmitter Radius " + radius);
            }
        }
    }

    // The trails' rig: the bones of their bone group, where they stand, how far apart.
    private void readRig() {
        rig = new EffectRig(FOLDER, EFFECT_FILES[STRIKE]);
        rigNotes.addAll(rig.getLog());
        String[] bones = file.getTrails().isEmpty() ? new String[0]
                : file.getTrails().get(0).text("bone", "").trim().split("\\s+");
        if (!rig.isLoaded() || bones.length < 3 || !rig.has(bones[1]) || !rig.has(bones[2])) {
            rigNotes.add("trail bones not on the rig: the trails keep the player's TRAIL_SPAN and the ground");
            return;
        }
        double[] a = rig.point(bones[1], 0);
        double[] b = rig.point(bones[2], 0);
        double moved = 0;
        for (int step = 1; step <= 10; step++) {
            double t = rig.getLengthSeconds() * step / 10;
            double[] a2 = rig.point(bones[1], t);
            double[] b2 = rig.point(bones[2], t);
            moved = Math.max(moved, Math.max(Math.hypot(Math.hypot(a2[0] - a[0], a2[1] - a[1]), a2[2] - a[2]),
                    Math.hypot(Math.hypot(b2[0] - b[0], b2[1] - b[1]), b2[2] - b[2])));
        }
        trailSpan = Math.hypot(Math.hypot(a[0] - b[0], a[1] - b[1]), a[2] - b[2]);
        // The game's z points down: the bones' middle is -z above the rig's root.
        trailHeight = -(a[2] + b[2]) / 2 * ParticlePlayer.PX_PER_WORLD_UNIT;
        rigNotes.add(String.format(java.util.Locale.ROOT, "bone group %s: %s at (%.1f, %.1f, %.1f), %s at (%.1f, %.1f, "
                        + "%.1f) world units; the most either moves over the animation's %.2f s: %.3f units (the rig "
                        + "stands still: the swing is the character's hand); span %.1f units, the middle %.1f units "
                        + "above the root -> %.1f px", bones[0], bones[1], a[0], a[1], a[2], bones[2], b[0], b[1], b[2],
                rig.getLengthSeconds(), moved, trailSpan, -(a[2] + b[2]) / 2, trailHeight));
    }

    // Plays each part once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first hit. Changes nothing that is shown (a part with nothing to play is skipped).
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = null;
        java.awt.Graphics2D g = null;
        try {
            for (int p = 0; p < parts.length; p++) {
                if (parts[p].getSources().isEmpty()) {
                    continue;
                }
                if (screen == null) {
                    screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH, Engine.Config.GAME_HEIGHT,
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    g = screen.createGraphics();
                }
                Engine.Canvas canvas = new Engine.Canvas(g, screen);
                double x = Engine.Config.GAME_WIDTH / 2.0;
                double y = Engine.Config.GAME_HEIGHT / 2.0;
                ParticlePlayer.Play play = p == STRIKE ? startStrike(x - 80, y, x, y, 0, 0.3, 1)
                        : parts[p].play(x, y, 0, 1);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    play.update();
                    play.draw(canvas, true);
                    play.draw(canvas, false);
                }
            }
        } finally {
            if (g != null) {
                g.dispose();
            }
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most.
    private static final int WARM_UP_LIMIT = 120;

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static HolyStrikeArt get() {
        if (loaded == null) {
            loaded = new HolyStrikeArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether a part plays (the files read, a drawn emitter in it, the effect not off).
    public boolean plays(int part) {
        return shown && parts[part] != null && !parts[part].getSources().isEmpty();
    }

    public ParticlePlayer.Play start(int part, double x, double y, double angle, long seed) {
        return parts[part].play(x, y, angle, seed);
    }

    // The strike: its play at the struck monster's feet (toX, toY), its trails given the points of the swing that came
    // straight from (fromX, fromY) over `swingSeconds`; the head stops there (no point after the hit), so the trails
    // fade out over their lifetime.
    public ParticlePlayer.Play startStrike(double fromX, double fromY, double toX, double toY, double angle,
                                           double swingSeconds, long seed) {
        ParticlePlayer.Play play = parts[STRIKE].play(toX, toY, angle, seed);
        play.sweep(fromX, fromY, swingSeconds);
        play.stop();
        return play;
    }

    // The visited emitter and trail files (.pet, .trl) no block of either file comes from.
    public List<String> visitedWithoutBlocks() {
        List<String> empty = new ArrayList<>();
        if (file == null) {
            return empty;
        }
        List<ParticleFile.Emitter> blocks = new ArrayList<>(file.getBlocks());
        blocks.addAll(gpuFile.getBlocks());
        for (String visit : file.getVisited()) {
            String[] words = visit.trim().split("\\s+");
            String path = words[words.length - 1];
            if (!path.endsWith(".pet") && !path.endsWith(".trl")) {
                continue;
            }
            boolean used = blocks.stream().anyMatch(block -> block.source().equalsIgnoreCase(path));
            if (!used) {
                empty.add(path);
            }
        }
        return empty;
    }

    // Test hooks: the files, the reader of the GPU emitters, the rig, the parts, the parts each block was given, what
    // could not be loaded, the warm-up time.
    public ParticleFile getFile() {
        return file;
    }

    public ParticleFile getGpuFile() {
        return gpuFile;
    }

    public GpuEmitterReader getGpuReader() {
        return gpu;
    }

    public List<String> getRigNotes() {
        return rigNotes;
    }

    public double getTrailHeight() {
        return trailHeight;
    }

    public double getTrailSpan() {
        return trailSpan;
    }

    public ParticlePlayer.Phase getPart(int part) {
        return parts[part];
    }

    public Map<ParticleFile.Emitter, List<String>> getGiven() {
        return given;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    public int countPictures() {
        int count = 0;
        for (ParticlePlayer.Phase part : parts) {
            count += part == null ? 0 : part.countPictures();
        }
        return count;
    }
}
