package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

// Melee Splash's look, played from the game's own particle data (spec 096): melee_splash_particles.txt, exported by
// export_particles.py from T:miscanimated r3368 MeleeSplash -> metadata/effects/spells/supports/melee_splash/
// melee_splash.ao, read by ParticleFile and played live by the one ParticlePlayer.
// One part, the splash: one play per splash centre (each monster a supported strike hit), at that monster's feet,
// started on the update the splash hits happen (ZoneScene.splash). A block is given to it when its `start` line names
// melee_splash.ao (all three: melee_splash.pet's two shock waves and splash_circle.pet's ring). Every number
// (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the file, scaled only by
// ParticlePlayer.PX_PER_WORLD_UNIT.
// Where the ring is born comes from the effect's own rig (EffectRig: melee_splash.ao's skeleton meleesplash.ast with
// its keyframes and meleesplash.amd's length, kept beside the file): splash_circle.pet is a CircleEmitter on bone
// group `circle` (aux_circle1 aux_midcircle aux_circle2), read as a circle centred on the middle bone, its two axes
// the first and last bones (175 units each in the rest pose; unverified reading). The shock waves' bone group `line`
// (aux_midcircle aux_line) only rises from the ground: on the ground they sit at the centre.
// The shock waves' count is 10 per second over 0.01 s (0.1 particle), which the player's rounding gives none: as
// Shield Crush's single-shot emitters (spec 095), such an emitter births one at its start (unverified rule). Their
// flip-books play once from the first frame, as their `anim_play_once 1` says (Source.setPlayOnce; this skill only).
// The pictures are drawn once at loading (warmUp()) so the first splash costs no frame.
public final class MeleeSplashArt {
    public static final String FOLDER = "poe/skills/melee_splash/";
    public static final String PARTICLE_FILE = FOLDER + "melee_splash_particles.txt";
    public static final String EFFECT_FILE = "melee_splash.ao";
    public static final String SPLASH = "splash";

    private static MeleeSplashArt loaded;
    // Test hook: false switches the effect off (nothing is drawn for the splash), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    private ParticlePlayer.Phase splash;
    private EffectRig rig;
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private final List<String> rigLog = new ArrayList<>();

    private MeleeSplashArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        splash = player.newPhase();
        rig = new EffectRig(FOLDER, EFFECT_FILE);
        rigLog.addAll(rig.getLog());
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (!effect.equals(EFFECT_FILE)) {
                given.put(block, "not played: started by " + effect + ", not " + EFFECT_FILE + ": " + line);
                continue;
            }
            given.put(block, SPLASH + ": " + line + " (" + EFFECT_FILE + " plays at each splash centre)");
            int before = splash.getSources().size();
            // `locked_to_bone 1` would carry its particles with the play's point; a splash centre never moves.
            boolean follow = block.number("locked_to_bone", 0) != 0;
            splash.add(block, SPLASH, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
            if (splash.getSources().size() == before) {
                continue;
            }
            ParticlePlayer.Source source = splash.getSources().get(before);
            double count = block.curve("rate", 0).mean()
                    * block.number("emitter_duration", block.number("emitter_duration_max", 1));
            if (block.number("infinite", 0) == 0 && Math.floor(count + 0.5) == 0) {
                source.setAtLeastOne(true);
            }
            // `anim_play_once 1` on the shock waves' 8x8 flip-books (a ring that widens over its 64 frames, then
            // fades): played once from the first frame, not from a random one.
            source.setPlayOnce(block.number("anim_play_once", 0) != 0);
            placeOnRig(source, block);
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // A circle emitter's circle: centred on the middle bone of its bone group, its axes the first and last bones
    // (each minus the centre, on the ground: the rig's x and y). Other emitters are born at the play's point; their
    // bone group's ground offset is logged.
    private void placeOnRig(ParticlePlayer.Source source, ParticleFile.Emitter block) {
        String[] words = block.text("bone", "").trim().split("\\s+");
        String label = block.label();
        if (!rig.isLoaded() || words.length < 2) {
            rigLog.add(label + ": born at the splash centre (rig not read or no bone line)");
            return;
        }
        for (int b = 1; b < words.length; b++) {
            if (!rig.has(words[b])) {
                rigLog.add(label + ": born at the splash centre (bone " + words[b] + " not in the rig)");
                return;
            }
        }
        if ("CircleEmitter".equals(block.type()) && words.length == 4) {
            String first = words[1];
            String centre = words[2];
            String last = words[3];
            EffectRig r = rig;
            source.setRing((seconds, around) -> {
                double[] c = r.point(centre, seconds);
                double[] a = r.point(first, seconds);
                double[] b = r.point(last, seconds);
                double cos = Math.cos(around);
                double sin = Math.sin(around);
                return new double[]{c[0] + (a[0] - c[0]) * cos + (b[0] - c[0]) * sin,
                        c[1] + (a[1] - c[1]) * cos + (b[1] - c[1]) * sin};
            }, words[0] + ": centre " + centre + ", axes " + first + " and " + last);
            for (double seconds : new double[]{ParticlePlayer.SECONDS_PER_UPDATE, rig.getLengthSeconds()}) {
                double[] c = rig.point(centre, seconds);
                double[] a = rig.point(first, seconds);
                double[] b = rig.point(last, seconds);
                rigLog.add(String.format(Locale.ROOT, "%s: ring at %.3f s: centre %s (%.1f, %.1f), axis %s (%.1f, %.1f) "
                                + "= %.1f units, axis %s (%.1f, %.1f) = %.1f units", label, seconds, centre, c[0], c[1],
                        first, a[0] - c[0], a[1] - c[1], Math.hypot(a[0] - c[0], a[1] - c[1]), last, b[0] - c[0],
                        b[1] - c[1], Math.hypot(b[0] - c[0], b[1] - c[1])));
            }
            return;
        }
        StringBuilder offsets = new StringBuilder();
        for (int b = 1; b < words.length; b++) {
            double[] at = rig.point(words[b], ParticlePlayer.SECONDS_PER_UPDATE);
            offsets.append(String.format(Locale.ROOT, " %s (%.1f, %.1f, height %.1f)", words[b], at[0], at[1], at[2]));
        }
        rigLog.add(label + ": " + block.type() + " on bone group " + words[0] + ", born at the splash centre; its "
                + "bones on the ground at the start:" + offsets);
    }

    // Plays the splash once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first splash. Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        if (splash.getSources().isEmpty()) {
            return;
        }
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            ParticlePlayer.Play play = splash.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0, 0, 1);
            for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                play.update();
                play.draw(canvas, true);
                play.draw(canvas, false);
            }
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // Updates a warm-up play runs at most (a splash lasts under a second: AC3).
    private static final int WARM_UP_LIMIT = 120;
    private double warmUpMillis;

    // Test hook: how long the warm-up took at loading.
    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static MeleeSplashArt get() {
        if (loaded == null) {
            loaded = new MeleeSplashArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether the splash plays (the file read, its pictures loaded, a drawn emitter, the effect not off).
    public boolean playsSplash() {
        return shown && splash != null && !splash.getSources().isEmpty();
    }

    public ParticlePlayer.Play start(double x, double y, long seed) {
        return splash.play(x, y, 0, seed);
    }

    // Test hooks: the file, the phase, the part each block was given, what could not be loaded, the rig and what
    // was read from it.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getSplash() {
        return splash;
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public EffectRig getRig() {
        return rig;
    }

    public List<String> getRigLog() {
        return rigLog;
    }

    public int countPictures() {
        return splash == null ? 0 : splash.countPictures();
    }

    // The blocks of the file in no part (none expected: listed by the scenario).
    public List<ParticleFile.Emitter> ungiven() {
        List<ParticleFile.Emitter> left = new ArrayList<>();
        if (file != null) {
            for (ParticleFile.Emitter block : file.getBlocks()) {
                if (!given.containsKey(block)) {
                    left.add(block);
                }
            }
        }
        return left;
    }
}
