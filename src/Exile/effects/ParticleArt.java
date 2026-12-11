package Exile.effects;

import java.util.LinkedHashMap;
import java.util.Map;

// The base of a skill's art played from one of the game's particle files (FireballArt, ShieldCrushArt...):
// the file and its player, what could not be loaded, and the warm-up every such art runs at loading.
// A new effect's art extends this class: it reads its file and builds its parts in its constructor,
// and warms up with warmUpOn.
public abstract class ParticleArt {

    protected ParticleFile file;
    protected ParticlePlayer player;
    // What could not be loaded (a name -> why), for the notes.
    protected final Map<String, String> missing = new LinkedHashMap<>();
    protected double warmUpMillis;

    // The frame of a warm-up: `plays` draws the art's parts once, headless, on an off-screen picture of
    // the screen's size, so that the first draw of its pictures and blends does not land in the frame of
    // the first use. Changes nothing that is shown; the time it took is kept (getWarmUpMillis).
    protected final void warmUpOn(java.util.function.Consumer<Engine.Canvas> plays) {
        long start = System.nanoTime();
        java.awt.image.BufferedImage screen = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D g = screen.createGraphics();
        try {
            plays.accept(new Engine.Canvas(g, screen));
        } finally {
            g.dispose();
        }
        warmUpMillis = (System.nanoTime() - start) / 1e6;
    }

    // A picture kept beside a skill's particle file (`folder` + `name`), or null when it is not there (a mesh
    // painter's own texture).
    protected static java.awt.image.BufferedImage picture(String folder, String name) {
        if (name == null || name.equals("-")) {
            return null;
        }
        try {
            return Engine.ImageLoader.load(folder + name);
        } catch (RuntimeException e) {
            return null;
        }
    }

    // Test hooks: the file, what could not be loaded, the warm-up time.
    public ParticleFile getFile() {
        return file;
    }

    public Map<String, String> getMissing() {
        return missing;
    }

    public double getWarmUpMillis() {
        return warmUpMillis;
    }
}
