package Engine;

// One screen of the game: a zone, a menu, a loading screen...
// A SceneManager calls these methods; only one scene is active at a time.
public abstract class Scene {

    // Loads what the scene needs (images, map, actors). Called once, before the first
    // update. It can run on a background thread while a loading scene is shown,
    // so it must not draw or read the keyboard and mouse.
    public abstract void load();

    public abstract void update();

    public abstract void draw(Canvas canvas);

    // A loading screen may ask to stay a little longer once the next scene is ready.
    public boolean isFinished() {
        return true;
    }

    // Called once when the scene is replaced by another one.
    public void unload() {
    }
}
