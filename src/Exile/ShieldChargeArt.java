package Exile;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Shield Charge's look, played from the game's own particle data (spec 091): shieldcharge_particles.txt, exported by
// export_particles.py from the five effect files of metadata/effects/spells/shield_charge_003/ (no table names
// Shield Charge's effect; the folder is the newest of three generations, unverified), read by ParticleFile and played
// live by the one ParticlePlayer.
// The charge has two parts an emitter can be given, decided by the effect file its `start` line names (spec 091,
// scope 3): the dash (shield_charge.ao, started with the charge, and kickup.ao, the dust at the feet), which follows
// the player's feet from the charge's first update to its last (ZoneScene.startCharge, updateCharge), and the end
// (shield_impact.ao, impact_aoe.ao, circle_aoe.ao), at the player's final place when the charge ends with its slam
// (ZoneScene.finishCharge). Every number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the
// file, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT.
// Mesh and distortion emitters are listed as not drawn (Phase.add, the file's `unread` reason); so are the two trails
// (trailReason()). The pictures are drawn once at loading (warmUp()) so their first use costs no frame.
public final class ShieldChargeArt {
    public static final String FOLDER = "poe/skills/shieldcharge/";
    public static final String PARTICLE_FILE = FOLDER + "shieldcharge_particles.txt";
    public static final String DASH = "dash";
    public static final String END = "end";
    // The effect files whose emitters play along the dash, and at its end.
    public static final List<String> DASH_FILES = List.of("shield_charge.ao", "kickup.ao");
    public static final List<String> END_FILES = List.of("shield_impact.ao", "impact_aoe.ao", "circle_aoe.ao");

    private static ShieldChargeArt loaded;
    // Test hook: false switches the effect off (the old flash comes back), for a picture without it.
    private static boolean shown = true;

    private ParticleFile file;
    private ParticlePlayer player;
    // Part of the charge -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private final Map<String, String> missing = new LinkedHashMap<>();

    private ShieldChargeArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        phases.put(DASH, player.newPhase());
        phases.put(END, player.newPhase());
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty()) {
                given.put(block, "not played: no start line");
                continue;
            }
            ParticleFile.Start start = block.starts().get(0);
            String effect = start.file().substring(start.file().lastIndexOf('/') + 1);
            String part = DASH_FILES.contains(effect) ? DASH : END_FILES.contains(effect) ? END : null;
            String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                    + start.file() + "`";
            if (part == null) {
                given.put(block, "not played: started by " + effect + ", neither a dash nor an end file: " + line);
                continue;
            }
            given.put(block, part + ": " + line + " (" + effect + (part.equals(DASH)
                    ? " plays along the charge" : " plays where the charge ends") + ")");
            String trail = block.isTrail() ? trailReason(block) : null;
            if (trail != null) {
                phases.get(part).leaveOut(block, trail);
            } else {
                // `locked_to_bone 1` would carry its particles with the player; every block here says 0, so the
                // dust stays where it was kicked up.
                boolean follow = block.number("locked_to_bone", 0) != 0;
                phases.get(part).add(block, effect, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT, null, follow);
            }
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Plays each part once at loading, headless, drawn on an off-screen picture of the screen's size: the first
    // draw of its pictures and blends (and the drawing code's first runs) cost tens of milliseconds, which would
    // otherwise land in the frame the first charge starts or ends (spec 091 AC8). Changes nothing that is shown.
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
                ParticlePlayer.Play play = phase.play(Engine.Config.GAME_WIDTH / 2.0,
                        Engine.Config.GAME_HEIGHT / 2.0, 0, 1);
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

    // Updates a warm-up play runs at most (a part lasts 89 at most: AC3).
    private static final int WARM_UP_LIMIT = 200;
    private double warmUpMillis;

    // Test hook: how long the warm-up took at loading.
    public double getWarmUpMillis() {
        return warmUpMillis;
    }

    // Why a trail of the file is not played. shockwave.trl's two trails run through twelve bones of impact_aoe.ao's
    // `angle_aoe_02` animation (aux_trailpt1..6, 31..36), a sweep the rig moves in an arc; that rig's bones are not
    // exported, and a trail whose head stands still (the charge's end point) draws nothing. The second one is also a
    // bend of the picture (its material's Shimmer graph), not a colour.
    private static String trailReason(ParticleFile.Emitter block) {
        String bones = block.text("bone", "-");
        String why = "a trail through the bones of " + bones + " of the effect's rig (an arc the rig's animation "
                + "sweeps; the rig's bones are not exported, and a trail whose head stands still at the end point draws "
                + "nothing)";
        if (block.graphs().contains("Shimmer")) {
            why += "; its material " + block.text("material", "-") + " is also a bend of the picture behind it "
                    + "(Shimmer graph), not a colour";
        }
        return why;
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static ShieldChargeArt get() {
        if (loaded == null) {
            loaded = new ShieldChargeArt();
        }
        return loaded;
    }

    public static void setShown(boolean show) {
        shown = show;
    }

    public static boolean isShown() {
        return shown;
    }

    private boolean has(String part) {
        ParticlePlayer.Phase phase = phases.get(part);
        return phase != null && !phase.getSources().isEmpty();
    }

    // Whether each part plays (the file read, its pictures loaded, the part has emitters, the effect not off).
    public boolean playsDash() {
        return shown && has(DASH);
    }

    public boolean playsEnd() {
        return shown && has(END);
    }

    public ParticlePlayer.Play start(String part, double x, double y, double angle, long seed) {
        return phases.get(part).play(x, y, angle, seed);
    }

    // Test hooks: the file, the phases (by part), the part each block was given, what could not be loaded.
    public ParticleFile getFile() {
        return file;
    }

    public ParticlePlayer.Phase getPhase(String part) {
        return phases.get(part);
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
