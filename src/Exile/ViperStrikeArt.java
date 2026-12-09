package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Viper Strike's look, played from the game's own particle data (spec 105): viper_strike_particles.txt, exported by
// export_particles.py from T:miscanimated r28 ViperStrikeEffect -> metadata/effects/spells/viper_strike/rig.ao and
// r27 ViperStrikeOrb -> metadata/effects/spells/orbs/rig_poisonstrikes.ao (r2615 ViperStrikeEffectQuiet, rig_quiet.ao,
// is the quiet copy: not played). T:grantedeffects r1096 names no animation for the skill: the picking is unverified.
// Three parts, by the effect file and the animation each `start` line names:
// - the hit: rig.ao's `viperstrike_impact` (its default animation): played at the struck monster's feet on the hit's
//   update, its direction the blow's (player to monster);
// - the orb: rig_poisonstrikes.ao's `orb_idle` (its default animation; every emitter `infinite 1`): the charge-orb
//   rig (Art/Models/Effects/orbs/rig.ast, the frenzy and endurance orbs' too) named "poison strikes", read as a mark of
//   the poison the strike put on the monster (unverified): played at the poisoned monster's feet from the hit that
//   poisons it while its poison ticks, its emitters stopped when the poison ends;
// - the orb's end: the same file's `orb_finish` (counter_orbs/frenzy/discharge.pet), played where the orb was as the
//   poison ends.
// A block started on several bone groups (spinners.pet: four `start` lines) is played once per line, all at the play's
// point (the bones' places in rig.ast are not read). Mesh and distortion emitters are not played (Phase.add lists
// them). The file's `Subtractive` blends are drawn as subtracted light (ParticlePlayer.setReadsSubtractive). Every
// number comes from the file, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT. The pictures are drawn once at loading
// (warmUp()) so the first hit costs no frame.
public final class ViperStrikeArt {
    public static final String FOLDER = "poe/skills/viper_strike/";
    static final String PARTICLE_FILE = FOLDER + "viper_strike_particles.txt";
    public static final String HIT = "hit";
    public static final String ORB = "orb";
    public static final String ORB_END = "orb end";
    // Each part's effect file and animation, in the order of the parts above.
    public static final String[] PARTS = {HIT, ORB, ORB_END};
    public static final String[] EFFECT_FILES = {"rig.ao", "rig_poisonstrikes.ao", "rig_poisonstrikes.ao"};
    public static final String[] ANIMATIONS = {"viperstrike_impact", "orb_idle", "orb_finish"};
    public static final String[] PICKED_BY = {"T:miscanimated r28 ViperStrikeEffect", "T:miscanimated r27 ViperStrikeOrb",
            "T:miscanimated r27 ViperStrikeOrb"};

    private static ViperStrikeArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for the strike), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    private final ParticlePlayer.Phase[] parts = new ParticlePlayer.Phase[PARTS.length];
    // Each block of the file -> the parts it was given, with the start line that gave it, for the notes.
    private final Map<ParticleFile.Emitter, List<String>> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private double warmUpMillis;

    private ViperStrikeArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        player.setReadsSubtractive(true);
        for (int p = 0; p < parts.length; p++) {
            parts[p] = player.newPhase();
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            List<String> lines = new ArrayList<>();
            given.put(block, lines);
            for (ParticleFile.Start start : block.starts()) {
                String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
                int part = -1;
                for (int p = 0; p < PARTS.length; p++) {
                    if (EFFECT_FILES[p].equals(effect) && ANIMATIONS[p].equals(start.animation())) {
                        part = p;
                    }
                }
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                if (part < 0) {
                    lines.add("not played: " + effect + " / " + start.animation() + " is none of the parts: " + line);
                    continue;
                }
                int before = parts[part].getSources().size();
                boolean follow = block.number("locked_to_bone", 0) != 0;
                parts[part].add(block, PARTS[part], 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
                boolean played = parts[part].getSources().size() > before;
                lines.add((played ? PARTS[part] : "not played in " + PARTS[part] + " ("
                        + parts[part].getNotDrawn().get(block) + ")") + ": " + line);
            }
            if (block.starts().isEmpty()) {
                lines.add("not played: no start line");
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Plays each part once at loading, headless, on an off-screen picture of the screen's size (the orb stopped after
    // its longest life): the first draw of its pictures and blends would otherwise land in the frame of the first hit.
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
                int stopAt = (int) Math.ceil(part.longestLife() / ParticlePlayer.SECONDS_PER_UPDATE);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    if (update == stopAt) {
                        play.stop();
                    }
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

    // Updates a warm-up play runs at most.
    private static final int WARM_UP_LIMIT = 120;

    public static ViperStrikeArt get() {
        if (loaded == null) {
            loaded = new ViperStrikeArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether a part plays (the file read, a drawn emitter in it, the effect not off).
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
