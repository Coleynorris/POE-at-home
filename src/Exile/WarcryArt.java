package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// A warcry's look, played from the game's own particle data (spec 092): Enduring Cry's enduringcry_particles.txt
// (T:miscanimated r12 EnduringCryEffect -> enduring_cry.ao) and Intimidating Cry's intimidatingcry_particles.txt
// (r1873 IntimidatingCry -> intimidating_cry.ao), exported by export_particles.py, read by ParticleFile and played
// live by the one ParticlePlayer.
// One part, the cast: it starts at the player's feet on the update the cast lets the warcry out
// (ZoneScene.finishCast) and plays to the end of its emitters. A block is given to it when its `start` line names
// the effect's own animation `warcry_instant`, the default_animation of both .ao files' AnimationController (read
// in the exporter's translation of the .ao). intimidating_cry.ao has a second animation, `weapon_buff`, that
// starts weapon_buff.pet: not part of the cast (by its name, the look of the empowered attacks on the weapon after
// it), so its blocks are listed as not played. Every number (lifetimes, rates, speeds, sizes, colours, alpha,
// blends) comes from the file, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
// Mesh and distortion emitters are listed as not drawn (Phase.add, the file's `unread` reason). The pictures are
// drawn once at loading (warmUp()) so the first cast costs no frame.
public final class WarcryArt {
    public static final String CAST = "cast";
    // The effect files' default animation (the cast's own); a start line naming another is not the cast.
    public static final String CAST_ANIMATION = "warcry_instant";

    private static final Map<GemType, WarcryArt> loaded = new LinkedHashMap<>();
    // Test hook: false switches both effects off (the old ring comes back), for a picture without them.
    private static boolean shown = true;

    private final GemType type;
    private final String folder;
    private final String particleFile;
    private ParticleFile file;
    private ParticlePlayer player;
    private ParticlePlayer.Phase cast;
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();

    private WarcryArt(GemType type) {
        this.type = type;
        String skill = type == GemType.INTIMIDATING_CRY ? "intimidatingcry" : "enduringcry";
        folder = "poe/skills/" + skill + "/";
        particleFile = folder + skill + "_particles.txt";
        try {
            file = ParticleFile.load(particleFile);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(folder);
        cast = player.newPhase();
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (!start.animation().equals(CAST_ANIMATION)) {
                given.put(block, "not played: " + line + " names the effect's animation `" + start.animation()
                        + "`, not its default " + CAST_ANIMATION + " (the cast): it plays apart from the cast, on the "
                        + "player after it (listed, as an aura would be)");
                continue;
            }
            given.put(block, CAST + ": " + line + " (the effect's default animation, played when the cry is let out)");
            // `locked_to_bone 1` would carry its particles with the player; the cast's blocks all say 0, so the
            // shock wave stays where the cry was let out.
            boolean follow = block.number("locked_to_bone", 0) != 0;
            cast.add(block, CAST, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Plays the cast once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first cry (spec 092 AC8). Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        if (cast.getSources().isEmpty()) {
            return;
        }
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            ParticlePlayer.Play play = cast.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0, 0, 1);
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

    // Updates a warm-up play runs at most (the cast lasts under a second: AC3).
    private static final int WARM_UP_LIMIT = 200;
    private double warmUpMillis;

    // Test hook: how long the warm-up took at loading.
    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // The art of a warcry (Enduring Cry or Intimidating Cry), loaded the first time it is asked for (with the
    // zone's skill effects) and kept.
    public static WarcryArt get(GemType type) {
        return loaded.computeIfAbsent(type, WarcryArt::new);
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether the cast plays (the file read, its pictures loaded, the cast has a flat or standing emitter, the
    // effect not off); when not, the old ring is drawn.
    public boolean playsCast() {
        return shown && cast != null && !cast.getSources().isEmpty();
    }

    public ParticlePlayer.Play start(double x, double y, long seed) {
        return cast.play(x, y, 0, seed);
    }

    // Test hooks: the warcry, its file and folder, the cast phase, the part each block was given, what could not
    // be loaded.
    public GemType getType() {
        return type;
    }

    public String getParticleFile() {
        return particleFile;
    }

    public String getFolder() {
        return folder;
    }

    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getCast() {
        return cast;
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public int countPictures() {
        return cast == null ? 0 : cast.countPictures();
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
