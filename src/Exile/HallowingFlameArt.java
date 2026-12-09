package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Hallowing Flame's look on a flamed monster, played from the game's own particle data (spec 108). The debuff's visual
// T:buffvisuals r2344 hallowing_flame_debuff_visual has BuffVisualOrbs HallowingFlame (T:buffvisualorbs r204, a
// `Charge` orb, art HallowingFlameOrb), whose file is T:miscanimated r7997 HallowingFlameOrb ->
// metadata/effects/spells/supports/hallowing_flame/holy_flame_charge.ao. Two sources, kept in poe/skills/hallowing_flame/:
// - hallowing_flame_particles.txt, exported by export_particles.py from that file: it visits the .ao and its one
//   emitter file, fx/holy_flame_orb.pet, which has GPU emitters only (no block written);
// - those GPU emitters, read by GpuEmitterReader (extended reading) from the .pet's and the .ao's translated copies and
//   their update / render materials. The .ao names the .pet as its `continuous_effect` on bone group `mid`
//   (spinny_joiner, up), so each emitter that is itself continuous emits for as long as the flame lasts.
// One part: every block the .ao starts. Mesh emitters (the orb's core ball, its motion-blur sphere, the ignite flames'
// ribbons) are listed, not played. The played ones are born at the height of the bone group's first bone on the
// orb's own rig (Art/Models/Effects/counter_orbs/purple/rig.ast, read by EffectRig), above the play's point: the
// flamed monster's feet (where the game hangs the orb on the monster is not in the files read: UNVERIFIED).
// Every number comes from the files, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
public final class HallowingFlameArt {
    public static final String FOLDER = "poe/skills/hallowing_flame/";
    public static final String PARTICLE_FILE = FOLDER + "hallowing_flame_particles.txt";
    public static final String EFFECT_FILE = "holy_flame_charge.ao";
    public static final String EFFECT_PATH = "metadata/effects/spells/supports/hallowing_flame/" + EFFECT_FILE;
    public static final String PICKED_BY = "T:buffvisuals r2344 hallowing_flame_debuff_visual BuffVisualOrbs "
            + "HallowingFlame -> T:buffvisualorbs r204 HallowingFlame (type Charge, art HallowingFlameOrb) -> "
            + "T:miscanimated r7997 HallowingFlameOrb";

    private static HallowingFlameArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for it), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticleFile gpuFile;
    private GpuEmitterReader gpu;
    private ParticlePlayer player;
    private ParticlePlayer.Phase part;
    // Each block -> how it was given to the part (or why not), with its start line, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> rigNotes = new ArrayList<>();
    private double warmUpMillis;

    private HallowingFlameArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        gpu = new GpuEmitterReader(FOLDER, true, EFFECT_PATH);
        gpuFile = ParticleFile.parse(FOLDER + "holy_flame_orb.pet.json (GpuEmitterReader)", gpu.getLines());
        EffectRig rig = new EffectRig(FOLDER, EFFECT_FILE);
        rigNotes.addAll(rig.getLog());
        player = new ParticlePlayer(FOLDER);
        part = player.newPhase();
        List<ParticleFile.Emitter> blocks = new ArrayList<>(file.getBlocks());
        blocks.addAll(gpuFile.getBlocks());
        for (ParticleFile.Emitter block : blocks) {
            List<String> lines = new ArrayList<>();
            given.put(block, lines);
            for (ParticleFile.Start start : block.starts()) {
                String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                if (!effect.equals(EFFECT_FILE)) {
                    lines.add("not played: started by " + effect + ", not " + EFFECT_FILE + ": " + line);
                    continue;
                }
                if (part.getSources().stream().anyMatch(s -> s.getBlock() == block)
                        || part.getNotDrawn().containsKey(block)) {
                    lines.add("also: " + line);
                    continue;
                }
                int before = part.getSources().size();
                part.add(block, EFFECT_FILE, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null,
                        block.number("locked_to_bone", 0) != 0);
                boolean played = part.getSources().size() > before;
                if (played) {
                    placeOnRig(part.getSources().get(before), block, rig, start.time());
                }
                lines.add((played ? "played" : "not played (" + part.getNotDrawn().get(block) + ")") + ": " + line
                        + (played ? " -> on the flamed monster from the update the flame is inflicted until it ends"
                        : ""));
            }
            if (block.starts().isEmpty()) {
                lines.add("not played: no start line");
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Born at its bone group's first bone on the orb's rig, at the emitter's start time: that bone's height above the
    // rig's root (the play's point). Nothing when the rig or the bone is missing (born at the point).
    private void placeOnRig(ParticlePlayer.Source source, ParticleFile.Emitter block, EffectRig rig, double seconds) {
        String[] bones = block.text("bone", "").trim().split("\\s+");
        if (!rig.isLoaded() || bones.length < 2 || !rig.has(bones[1])) {
            rigNotes.add(block.label() + ": its bone group's bones not on the rig: born at the play's point");
            return;
        }
        double[] at = rig.point(bones[1], seconds);
        // The game's z points down: the bone is -z above the rig's root.
        double up = -at[2];
        String name = String.format(Locale.ROOT, "%s at %s (%.2f, %.2f, %.2f) of bone group %s, %.2f units up, at %.2f s%s",
                block.type(), bones[1], at[0], at[1], at[2], bones[0], up, seconds,
                bones.length > 2 ? " (the group's other bones " + String.join(", ", java.util.Arrays.asList(bones)
                        .subList(2, bones.length)) + ": the line to them not read)" : "");
        source.setShape(0, up, name);
        rigNotes.add(block.label() + ": " + name);
    }

    // Plays the part once at loading, headless, on an off-screen picture of the screen's size (the emitters stopped
    // after their longest life): the first draw of its pictures and blends would otherwise land in the frame of the
    // first flame.
    private void warmUp() {
        long start = System.nanoTime();
        if (part.getSources().isEmpty()) {
            return;
        }
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            ParticlePlayer.Play play = part.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0, 0, 1);
            int stopAt = (int) Math.ceil(part.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE);
            for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                if (update == stopAt) {
                    play.stop();
                }
                play.update();
                play.draw(canvas, true);
                play.draw(canvas, false);
            }
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most (the other arts' value).
    private static final int WARM_UP_LIMIT = 120;

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static HallowingFlameArt get() {
        if (loaded == null) {
            loaded = new HallowingFlameArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether the effect plays (the files read, a drawn emitter in it, the effect not off).
    public boolean plays() {
        return shown && part != null && !part.getSources().isEmpty();
    }

    // The flame's play at the monster's feet (x, y): its emitters run until it is stopped.
    public ParticlePlayer.Play start(double x, double y, long seed) {
        return part.play(x, y, 0, seed);
    }

    // The visited emitter files (.pet) no block of either file comes from.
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
            if (blocks.stream().noneMatch(block -> block.source().equalsIgnoreCase(path))) {
                empty.add(path);
            }
        }
        return empty;
    }

    // Test hooks: the files, the GPU reader, the part, how each block was given, the rig's notes, what could not be
    // loaded, the warm-up time.
    public ParticleFile getFile() {
        return file;
    }

    public ParticleFile getGpuFile() {
        return gpuFile;
    }

    public GpuEmitterReader getGpuReader() {
        return gpu;
    }

    public ParticlePlayer.Phase getPart() {
        return part;
    }

    public Map<ParticleFile.Emitter, List<String>> getGiven() {
        return given;
    }

    public List<String> getRigNotes() {
        return rigNotes;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    public int countPictures() {
        return part == null ? 0 : part.countPictures();
    }
}
