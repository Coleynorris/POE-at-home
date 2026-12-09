package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Double Strike's hits, played from the game's own particle data (spec 105): double_strike_particles.txt, exported by
// export_particles.py from the four impact files of T:miscanimated r2269 DoubleStrikeImpact1 -> metadata/effects/
// spells/double_strike_02/doubleslash_01.ao, r2270 DoubleStrikeImpact2 -> doubleslash_02.ao, and against a bleeding
// target r2271 / r2272 -> bleedslash_01.ao / bleedslash_02.ao; read by ParticleFile, played live by the one
// ParticlePlayer. T:grantedeffects r280 names no animation for the skill: the picking by these ids is unverified.
// Four parts, one per effect file: a block is given to every part whose effect file one of its `start` lines names
// (slash_impact.pet's blocks are started by both doubleslash files, slash_impact_bleeding.pet's by both bleedslash
// files). File 1 plays at the first strike's hit, file 2 at the second's (that 1 is the first strike: unverified); the
// bleedslash files instead of the doubleslash ones when the struck monster bleeds as the strike lands. Each play is at
// the struck monster's feet, its direction the blow's (player to monster): the files' emitters fly along their bone
// group's direction (aux_slash_direction01 / 02 -> aux_slash in doubleslash.ast, not read), read as the blow's
// (unverified). Mesh and distortion emitters are not played (Phase.add lists them with the file's `unread` reason).
// Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the file, scaled only by
// ParticlePlayer.PX_PER_WORLD_UNIT. The pictures are drawn once at loading (warmUp()) so the first hit costs no frame.
public final class DoubleStrikeArt {
    public static final String FOLDER = "poe/skills/double_strike/";
    static final String PARTICLE_FILE = FOLDER + "double_strike_particles.txt";
    // The parts in this order: the first and second strike, then the same against a bleeding target.
    public static final String[] EFFECT_FILES = {"doubleslash_01.ao", "doubleslash_02.ao", "bleedslash_01.ao",
            "bleedslash_02.ao"};
    // The table row that picked each effect file (T:miscanimated), for the notes.
    public static final String[] PICKED_BY = {"T:miscanimated r2269 DoubleStrikeImpact1",
            "T:miscanimated r2270 DoubleStrikeImpact2", "T:miscanimated r2271 DoubleStrikeImpactAgainstBleeding1",
            "T:miscanimated r2272 DoubleStrikeImpactAgainstBleeding2"};

    private static DoubleStrikeArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for the strikes), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    private final ParticlePlayer.Phase[] parts = new ParticlePlayer.Phase[EFFECT_FILES.length];
    // Each block of the file -> the parts it was given, with the start line that gave it, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private double warmUpMillis;

    private DoubleStrikeArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        for (int p = 0; p < parts.length; p++) {
            parts[p] = player.newPhase();
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            List<String> lines = new ArrayList<>();
            given.put(block, lines);
            for (ParticleFile.Start start : block.starts()) {
                String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
                int part = java.util.Arrays.asList(EFFECT_FILES).indexOf(effect);
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                if (part < 0) {
                    lines.add("not played: started by " + effect + ", none of the four impact files: " + line);
                    continue;
                }
                int before = parts[part].getSources().size();
                // `locked_to_bone 1` would carry its particles with the play's point; a hit point never moves.
                boolean follow = block.number("locked_to_bone", 0) != 0;
                parts[part].add(block, EFFECT_FILES[part], 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null,
                        follow);
                boolean played = parts[part].getSources().size() > before;
                lines.add((played ? EFFECT_FILES[part] : "not played in " + EFFECT_FILES[part] + " ("
                        + parts[part].getNotDrawn().get(block) + ")") + ": " + line);
            }
            if (block.starts().isEmpty()) {
                lines.add("not played: no start line");
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Plays each part once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first hit. Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            for (ParticlePlayer.Phase part : parts) {
                if (part.getSources().isEmpty()) {
                    continue;
                }
                ParticlePlayer.Play play = part.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0,
                        0, 1);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    play.update();
                    play.draw(canvas, true);
                    play.draw(canvas, false);
                }
            }
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most (a hit's play lasts under a second: AC3).
    private static final int WARM_UP_LIMIT = 120;

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static DoubleStrikeArt get() {
        if (loaded == null) {
            loaded = new DoubleStrikeArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // The part a strike plays: `strike` 0 for the first, 1 for the second; the bleedslash files on a bleeding target.
    public static int partOf(int strike, boolean bleeding) {
        return (bleeding ? 2 : 0) + Math.max(0, Math.min(1, strike));
    }

    // Whether a strike's hit plays (the file read, a drawn emitter in its part, the effect not off).
    public boolean plays(int part) {
        return shown && parts[part] != null && !parts[part].getSources().isEmpty();
    }

    public ParticlePlayer.Play start(int part, double x, double y, double angle, long seed) {
        return parts[part].play(x, y, angle, seed);
    }

    // Test hooks: the file, the parts, the parts each block was given, what could not be loaded, the warm-up time.
    public ParticleFile getFile() {
        return file;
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
