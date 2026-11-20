package Engine;

// Holds the active scene and switches between scenes.
// The game calls update() and draw() once per frame.
public class SceneManager {
    private Scene current;
    private Scene next;
    private Thread loader;
    private volatile RuntimeException loadError;

    // Switches right away: the game freezes while the next scene loads.
    public void changeTo(Scene scene) {
        waitForLoader();
        if (current != null) {
            current.unload();
        }
        scene.load();
        current = scene;
    }

    // Shows loadingScene while the next scene loads on a background thread,
    // then switches to it on the first update after loading is done.
    public void changeTo(Scene scene, Scene loadingScene) {
        waitForLoader();
        // The old scene is over as soon as the loading screen shows: it is unloaded
        // before the next one starts loading, so the two never overlap.
        if (current != null) {
            current.unload();
        }
        loadingScene.load();
        current = loadingScene;
        next = scene;
        loadError = null;
        loader = new Thread(() -> {
            try {
                scene.load();
            } catch (RuntimeException e) {
                loadError = e;
            }
        }, "scene-loader");
        loader.setDaemon(true);
        // Below the frame loop's priority (which it would inherit): the loading screen keeps its pace.
        loader.setPriority(Thread.NORM_PRIORITY);
        loader.start();
    }

    public void update() {
        if (next != null && !loader.isAlive() && current.isFinished()) {
            finishLoading();
        }
        if (current != null) {
            current.update();
        }
    }

    public void draw(Canvas canvas) {
        if (current != null) {
            current.draw(canvas);
        }
    }

    public boolean isLoading() {
        return next != null;
    }

    public Scene getCurrent() {
        return current;
    }

    private void finishLoading() {
        Scene loaded = next;
        Scene loadingScene = current;
        next = null;
        loader = null;
        if (loadError != null) {
            // Report the problem on the game's own thread instead of losing it.
            throw loadError;
        }
        loadingScene.unload();
        current = loaded;
    }

    // A new change requested while a scene is still loading waits for that load first.
    private void waitForLoader() {
        if (loader == null) {
            return;
        }
        try {
            loader.join();
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
        finishLoading();
    }
}
