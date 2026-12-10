package Exile.effects;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Leap Slam's look, played from the game's own particle data (spec 090): leapslam_particles.txt, exported by
// export_particles.py from the effect file the tables name (T:miscanimated r437 LeapSlam =
// Metadata/Effects/Spells/leapslam/rig.ao; that the Marauder's skill plays it is unverified), read by ParticleFile
// and played live by the one ParticlePlayer.
// The jump has three parts an emitter can be given: the takeoff (at the player's old feet, when the jump starts:
// ZoneScene.startLeap), the flight (riding on the player) and the landing (at the landing point, when the slam
// lands: ZoneScene.landLeap). Each emitter's `start` line says which (spec 090, scope 3): a part starting with the
// effect (time 0) is the takeoff, a part the file times later in its animation is the landing. When the file does
// not separate them (every block starts at 0 of the same animation, as rig.ao's `leapslamnova` does), the whole
// effect plays at the takeoff, the spec's reading, and the same whole effect plays again at the landing: the
// animation's own events (an "impact" sound at 0.015 s, a screen shake, an "Explosion" wind) are the slam's, and
// without it the landing would only have the old placeholder flash. Both readings are unverified. The takeoff's
// play ends when the slam lands (SkillEffects.addLeapSlam), so its dust is not left behind at the old feet. Nothing
// in the file rides on the caster, so the flight plays nothing. Every
// number (lifetimes, rates, speeds, sizes, colours, alpha, blends) comes from the file, scaled only by
// ParticlePlayer.PX_PER_WORLD_UNIT.
// Distortion emitters are listed as not drawn (Phase.add, the file's `unread` reason), and so are the two whose
// material bends the picture the same way through the Shimmer graph (shimmer()).
public final class LeapSlamArt extends ParticleArt {
    public static final String FOLDER = "poe/skills/leapslam/";
    public static final String PARTICLE_FILE = FOLDER + "leapslam_particles.txt";
    // The effect file the tables name for the skill.
    public static final String RIG_FILE = "rig.ao";
    public static final String TAKEOFF = "takeoff";
    public static final String FLIGHT = "flight";
    public static final String LANDING = "landing";
    // The landing drawn smaller than the file's world units give at PX_PER_WORLD_UNIT (whose scale is unverified):
    // real footage (spec 124, YouTube EQYAeIBkVTA 24:43.4, still 1481-1484-0.1/f015) shows the slam's burst 110 to
    // 150 px across for a character about 150 px high, 0.87 heights; rig.ao's rings drew 322 px across our 123 px
    // Marauder, 2.62 heights: 0.87 / 2.62 = 0.33. Only the landing's size on screen changes, not its times; the
    // takeoff keeps the file's size.
    public static final double LANDING_SCREEN_SCALE = 0.33;

    private static LeapSlamArt loaded;
    // Test hook: false switches the effect off (the old flash comes back), for a picture without it.
    private static boolean shown = true;

    // Part of the jump -> its phase.
    private final Map<String, ParticlePlayer.Phase> phases = new LinkedHashMap<>();
    // Each block of the file -> the part it was given and why (its start line), for the notes.
    private final Map<ParticleFile.Emitter, String> given = new LinkedHashMap<>();
    private boolean separated;

    private LeapSlamArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        separated = separates(file);
        for (String part : List.of(TAKEOFF, FLIGHT, LANDING)) {
            phases.put(part, player.newPhase());
        }
        for (ParticleFile.Emitter block : file.getBlocks()) {
            for (ParticleFile.Start start : block.starts()) {
                if (!isRig(start)) {
                    given.put(block, "not played: started by " + start.file() + ", not by the leap's " + RIG_FILE);
                    continue;
                }
                String part = !separated || start.time() <= 0 ? TAKEOFF : LANDING;
                String line = "`start " + start.time() + " " + start.animation() + " " + start.boneGroup() + " "
                        + start.file() + "`";
                given.put(block, (separated ? part : TAKEOFF + " and " + LANDING) + ": " + line + (separated
                        ? (part.equals(TAKEOFF) ? " (starts with the effect)" : " (timed later in the animation)")
                        : " (the file does not separate its parts: every block starts at 0 of " + start.animation()
                        + "; the spec's reading plays the whole effect at the takeoff, and the animation's impact "
                        + "events play it again at the landing; both unverified)"));
                String inputOnly = MoltenStrikeArt.inputOnly(block);
                if (inputOnly == null && block.unread().isEmpty() && block.graphs().contains("Shimmer")) {
                    inputOnly = shimmer(block);
                }
                // When the file does not separate its parts, the landing plays the takeoff's emitters again, in a
                // phase of its own so that it can be drawn at the landing's size.
                List<String> parts = separated ? List.of(part) : List.of(TAKEOFF, LANDING);
                for (String each : parts) {
                    if (inputOnly != null) {
                        phases.get(each).leaveOut(block, inputOnly);
                    } else {
                        // `locked_to_bone 1`: its particles ride with the bone; the effect's point does not move, so
                        // the same.
                        boolean follow = block.number("locked_to_bone", 0) != 0;
                        double scale = ParticlePlayer.PX_PER_WORLD_UNIT
                                * (each.equals(LANDING) ? LANDING_SCREEN_SCALE : 1);
                        phases.get(each).add(block, RIG_FILE, 0, block.gain(), scale, null, follow);
                    }
                }
                break;
            }
        }
        missing.putAll(player.getMissingTextures());
    }

    private static boolean isRig(ParticleFile.Start start) {
        return start.file().substring(start.file().lastIndexOf('/') + 1).equals(RIG_FILE);
    }

    // Whether the file's blocks start at more than one moment or animation of the rig (scope 3): if not, nothing
    // tells the takeoff from the landing.
    private static boolean separates(ParticleFile file) {
        String first = null;
        for (ParticleFile.Emitter block : file.getBlocks()) {
            for (ParticleFile.Start start : block.starts()) {
                if (!isRig(start)) {
                    continue;
                }
                String moment = start.time() + " " + start.animation();
                if (first == null) {
                    first = moment;
                } else if (!first.equals(moment)) {
                    return true;
                }
                break;
            }
        }
        return false;
    }

    // Whether the file tells its takeoff from its landing (false for rig.ao: the whole effect at the takeoff).
    public boolean isSeparated() {
        return separated;
    }

    // Why a block on the Shimmer graph is not a picture: its material (the game's .mat, read by the exporter) gives
    // its texture to BasicColour with `"srgb": false` and adds Shimmer, the graph the file's distortion emitters
    // (base.pet #1, #2, leapslam_rings.pet #4, #6) use too: the texture is an offset map that bends the picture
    // behind it, not a colour. Drawn plain, warp_cirlce and water_ripple_test are green rings the game never shows.
    private static String shimmer(ParticleFile.Emitter block) {
        return "distortion through its material: " + block.text("material", "-") + " puts its texture "
                + block.text("texture_game", "-") + " (linear, \"srgb\": false) in BasicColour and adds the Shimmer "
                + "graph (graphs " + block.graphs() + "), as the file's distortion emitters do: an offset map that bends "
                + "the picture behind it; drawn as a picture it is a green ring the game does not show";
    }

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static LeapSlamArt get() {
        if (loaded == null) {
            loaded = new LeapSlamArt();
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
    public boolean playsTakeoff() {
        return shown && has(TAKEOFF);
    }

    public boolean playsFlight() {
        return shown && has(FLIGHT);
    }

    public boolean playsLanding() {
        return shown && has(LANDING);
    }

    public ParticlePlayer.Play start(String part, double x, double y, double angle, long seed) {
        return phases.get(part).play(x, y, angle, seed);
    }

    // Test hooks: the file, the phases (by part), the part each block was given, what could not be loaded.
    public ParticlePlayer.Phase getPhase(String part) {
        return phases.get(part);
    }

    public Map<String, ParticlePlayer.Phase> getPhases() {
        return phases;
    }

    public Map<ParticleFile.Emitter, String> getGiven() {
        return given;
    }

    public int countPictures() {
        int count = 0;
        // Each phase counted once.
        for (ParticlePlayer.Phase phase : new java.util.LinkedHashSet<>(phases.values())) {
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
