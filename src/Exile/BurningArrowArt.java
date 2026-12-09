package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Burning Arrow's look, played from the game's own particle data (spec 100): burningarrow_particles.txt, exported by
// export_particles.py from four effect files, read by ParticleFile and played live by the one ParticlePlayer. The
// effect file that starts a block (its `start` line) says when it plays:
// - the flight, firearrow_02/burning_arrow.ao (T:projectiles r64 Metadata/Projectiles/BurningArrow, AOFiles): its
//   flame, sparkles and trail ride on the arrow from the release to its end;
// - the impact, firearrow/rig.ao (T:miscanimated r111 BurningArrow; its emitters sit on the bone group `sparks`, the
//   bones `spin impact`): the sparks and burst where the arrow strikes a monster, a barrel or a wall. The spec named
//   rig.ao for the arrow; T:projectiles r64 names burning_arrow.ao for it, and rig.ao holds only an impact (its
//   bones), so it is read as the impact (reference F6: which file the arrow plays was unverified);
// - the flash, base_arrow_surges/fire/fire_flash.ao (T:miscanimated r3661 BurningArrowMuzzleFlash, r64's
//   MiscAnimatedFlash): at the bow on the update the arrow leaves;
// - the burn, firearrow_02/burning_debuff.ao (T:miscanimated r3633 BurningArrowAttachedArrow): on a monster while it
//   is ignited. Its emitter lasts emitter_duration (3 s) on the effect's `continuous` animation, read as a loop: it
//   starts again while the ignite burns (burnCycleUpdates; unverified).
// Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the file, scaled only by
// ParticlePlayer.PX_PER_WORLD_UNIT. Mesh and distortion emitters are listed as not drawn (Phase.add keeps the file's
// `unread` reason). The pictures are drawn once at loading (warmUp()) so the first arrow costs no frame.
public final class BurningArrowArt {
    static final String FOLDER = "poe/skills/burningarrow/";
    public static final String PARTICLE_FILE = FOLDER + "burningarrow_particles.txt";
    public static final String FLIGHT = "flight";
    public static final String IMPACT = "impact";
    public static final String FLASH = "flash";
    public static final String BURN = "burn";
    // Effect file -> the moment it plays.
    private static final Map<String, String> MOMENTS = Map.of("burning_arrow.ao", FLIGHT, "rig.ao", IMPACT,
            "fire_flash.ao", FLASH, "burning_debuff.ao", BURN);

    private static BurningArrowArt loaded;
    // Test hook: false switches the effect off (the arrow is drawn as a plain orange streak), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    // Moment -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the moment it was given and why (its start line), or why it is not played.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();
    private int burnCycleUpdates;
    private int impactUpdates;

    private BurningArrowArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        for (String moment : List.of(FLIGHT, IMPACT, FLASH, BURN)) {
            phases.put(moment, player.newPhase());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String moment = MOMENTS.get(effect);
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (moment == null) {
                given.put(block, "not played: started by " + effect + ", none of the four files: " + line);
                continue;
            }
            ParticlePlayer.Phase phase = phases.get(moment);
            int before = phase.getSources().size();
            // `locked_to_bone 1` would carry its particles with the arrow (or the monster); every block here says 0,
            // so they stay where they were born (the trail follows the head as trails do).
            boolean follow = block.number("locked_to_bone", 0) != 0;
            phase.add(block, moment, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
            if (phase.getSources().size() == before) {
                given.put(block, "not played (" + moment + "): " + phase.getNotDrawn().get(block) + "; " + line);
                continue;
            }
            given.put(block, moment + ": " + line + " (" + effect + " plays " + where(moment) + ")");
        }
        missing.putAll(player.getMissingTextures());
        // The burn's round: its emitters' longest start + emitter_duration, in updates.
        double longest = 0;
        for (ParticlePlayer.Source source : phases.get(BURN).getSources()) {
            longest = Math.max(longest, source.getStartTime() + source.getDuration());
        }
        burnCycleUpdates = (int) Math.round(longest / ParticlePlayer.SECONDS_PER_UPDATE);
        // The impact's length: its emitters' longest start + emitter_duration. Its sparks say `infinite 1` (they emit
        // while the effect lives), so the play is stopped at that age and its particles live out their lives.
        longest = 0;
        for (ParticlePlayer.Source source : phases.get(IMPACT).getSources()) {
            longest = Math.max(longest, source.getStartTime() + source.getDuration());
        }
        impactUpdates = (int) Math.round(longest / ParticlePlayer.SECONDS_PER_UPDATE);
        warmUp();
    }

    private static String where(String moment) {
        return switch (moment) {
            case FLIGHT -> "riding on the arrow from the release to its end";
            case IMPACT -> "where the arrow strikes";
            case FLASH -> "at the bow on the update the arrow leaves";
            default -> "on an ignited monster while it burns";
        };
    }

    // Plays each moment once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends costs tens of milliseconds, which would otherwise land in the frame of the
    // first arrow. Changes nothing that is shown.
    private void warmUp() {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            Engine.Canvas canvas = new Engine.Canvas(g, screen);
            for (ParticlePlayer.Phase phase : phases.values()) {
                if (phase.getSources().isEmpty()) {
                    continue;
                }
                ParticlePlayer.Play play = phase.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0,
                        0, 1);
                for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                    if (update == WARM_UP_FLIGHT) {
                        play.stop();
                    }
                    play.moveTo(Engine.Config.GAME_WIDTH / 2.0 + update, Engine.Config.GAME_HEIGHT / 2.0);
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

    // Updates a warm-up play runs at most, and when its emitters are stopped (a moving flight emits until then).
    private static final int WARM_UP_LIMIT = 240;
    private static final int WARM_UP_FLIGHT = 30;
    private double warmUpMillis;

    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static BurningArrowArt get() {
        if (loaded == null) {
            loaded = new BurningArrowArt();
        }
        return loaded;
    }

    // Test hook: how many times the particle file was read (1 once loaded: it is kept for the whole game).
    public static int countLoads() {
        return loaded == null ? 0 : 1;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    // Whether a moment plays (the file read, its pictures loaded, a drawn emitter, the effect not off).
    public boolean plays(String moment) {
        ParticlePlayer.Phase phase = phases.get(moment);
        return shown && phase != null && !phase.getSources().isEmpty();
    }

    // A play of a moment at (x, y) on the screen's plane (the caller lifts it to its height), aimed at `angle`.
    public ParticlePlayer.Play start(String moment, double x, double y, double angle, long seed) {
        return phases.get(moment).play(x, y, angle, seed);
    }

    // Updates a burn play emits before it is started again while the ignite burns.
    public int getBurnCycleUpdates() {
        return burnCycleUpdates;
    }

    // Updates an impact play emits before it is stopped (its emitters' longest emitter_duration).
    public int getImpactUpdates() {
        return impactUpdates;
    }

    // Test hooks: the file, the phases (by moment), the part each block was given, what could not be loaded, the
    // pictures held.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPhase(String moment) {
        return phases.get(moment);
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public int countPictures() {
        int count = 0;
        for (ParticlePlayer.Phase phase : phases.values()) {
            count += phase.countPictures();
        }
        return count;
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
