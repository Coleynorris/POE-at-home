package Exile.effects;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// The look of the Cannibal Fire-eater's flames (spec 153), played from the game's own particle data:
// fire_spray_particles.txt, exported by export_particles.py from the fire spray's firespray.ao (T:projectiles r53
// TotemFireSpray's AOFiles: the planner's link for MonsterFlameRedCannibal, reference F7), read by ParticleFile and
// played live by one ParticlePlayer. Every emitter the file starts on the animation `firespray_shoot` rides on a
// flame while it flies (BreathEffects); the distortion emitter (it bends the picture behind it) is listed as not
// drawn (Phase.add keeps the file's `unread` reason). Every number of the particles (rates, lifetimes, speeds, sizes,
// colours, alpha, blends) comes from the file, scaled only by ParticlePlayer.PX_PER_WORLD_UNIT; each material's gain
// is the file's and the scene's light falls on the lit ones as on the Fireball's (FireballArt.litByScene). The
// pictures are drawn once at loading (warmUp) so the first breath costs no frame.
public final class FireSprayArt extends ParticleArt {
    static final String FOLDER = "poe/skills/fire_spray/";
    public static final String PARTICLE_FILE = FOLDER + "fire_spray_particles.txt";
    public static final String ANIMATION = "firespray_shoot";

    private static FireSprayArt loaded;

    private ParticlePlayer.Phase shoot;

    private FireSprayArt() {
        try {
            file = ParticleFile.load(PARTICLE_FILE);
        } catch (RuntimeException e) {
            missing.put("all", e.getMessage());
            return;
        }
        player = new ParticlePlayer(FOLDER);
        shoot = player.newPhase();
        for (ParticleFile.Emitter block : file.getBlocks()) {
            if (block.starts().isEmpty() || !block.starts().get(0).animation().equals(ANIMATION)) {
                shoot.leaveOut(block, "not started on " + ANIMATION);
                continue;
            }
            // `locked_to_bone 1` would carry its particles with the flame; otherwise they stay where they were born.
            boolean follow = block.number("locked_to_bone", 0) != 0;
            shoot.add(block, ANIMATION, 0, block.gain(), ParticlePlayer.PX_PER_WORLD_UNIT,
                    FireballArt.litByScene(block) ? FireballArt.SCENE_LIGHT : null, follow);
        }
        missing.putAll(player.getMissingTextures());
        warmUp();
    }

    // Plays a flame once at loading, headless, on an off-screen picture of the screen's size: the first draw of its
    // pictures and blends would otherwise land in the frame of the first breath. Changes nothing that is shown.
    private void warmUp() {
        if (shoot.getSources().isEmpty()) {
            return;
        }
        warmUpOn(canvas -> {
            ParticlePlayer.Play play = shoot.play(Engine.Config.GAME_WIDTH / 2.0, Engine.Config.GAME_HEIGHT / 2.0, 0, 1);
            for (int update = 0; update < WARM_UP_LIMIT && !play.isOver(); update++) {
                if (update == WARM_UP_FLIGHT) {
                    play.stop();
                }
                play.moveTo(Engine.Config.GAME_WIDTH / 2.0 + update * 9, Engine.Config.GAME_HEIGHT / 2.0);
                play.update();
                play.draw(canvas, true);
                play.draw(canvas, false);
            }
        });
    }

    // Updates a warm-up play runs at most, and when it is stopped (a flame flies about 17 updates).
    private static final int WARM_UP_LIMIT = 120;
    private static final int WARM_UP_FLIGHT = 17;

    // The art, loaded the first time it is asked for (with the zone's skill effects) and kept.
    public static FireSprayArt get() {
        if (loaded == null) {
            loaded = new FireSprayArt();
        }
        return loaded;
    }

    // Whether a flame has anything to draw (the file read, a drawn emitter with its picture).
    public boolean plays() {
        return shoot != null && !shoot.getSources().isEmpty();
    }

    // A flame's play at (x, y) on the screen's plane (the caller lifts it to the mouth), turned to `angle`.
    public ParticlePlayer.Play start(double x, double y, double angle, long seed) {
        return shoot.play(x, y, angle, seed);
    }

    // Test hooks: the phase (its drawn sources and the blocks not drawn with their reason), the textures loaded.
    public ParticlePlayer.Phase getPhase() {
        return shoot;
    }

    public Map<ParticleFile.Emitter, String> getNotDrawn() {
        return shoot == null ? Map.of() : shoot.getNotDrawn();
    }

    // The textures of the drawn emitters that are loaded, and those that are not.
    public List<String> loadedTextures() {
        return textures(true);
    }

    public List<String> missingTextures() {
        return textures(false);
    }

    private List<String> textures(boolean wanted) {
        List<String> names = new ArrayList<>();
        if (shoot != null) {
            for (ParticlePlayer.Source source : shoot.getSources()) {
                if (source.isLoaded() == wanted) {
                    names.add(source.getBlock().text("texture", "-"));
                }
            }
        }
        return names;
    }
}
