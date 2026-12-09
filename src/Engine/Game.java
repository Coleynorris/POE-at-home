package Engine;

import java.awt.event.KeyListener;

public abstract class Game {

    private boolean playing = true;
    private RenderingEngine engine;
    private GameTime gameTime;

    public Game() {
        engine = new RenderingEngine();
    }

    public abstract void initialize();
    public abstract void update();
    public abstract void drawOnBuffer(Canvas canvas);

    public final void start() {
        engine.start();
        initialize();

        run();
    }

    private void run() {
        // The frame loop goes before the background work (loading, painting ahead) and other
        // programs: a thread taken off the processor for a while makes a frame that hitches.
        Thread.currentThread().setPriority(Thread.MAX_PRIORITY);
        gameTime = new GameTime();
        while (playing) {
            long updateStart = FrameCapture.isEnabled() ? System.nanoTime() : 0;
            update();
            if (FrameCapture.isEnabled()) {
                FrameCapture.setLastUpdateNanos(System.nanoTime() - updateStart);
            }
            // A frame that took too long is made up for by updating again without drawing,
            // so the game keeps its speed and drops pictures instead (GameTime.takeLateUpdates).
            // Not in scripted runs: they count one update per frame.
            int lateUpdates = gameTime.takeLateUpdates();
            if (!FrameCapture.isEnabled()) {
                for (int late = lateUpdates; late > 0 && playing; late--) {
                    update();
                }
            }
            if (!FrameCapture.isEnabled() || FrameCapture.drawsFrame()) {
                drawOnBuffer(engine.buildCanvas());
                if (FrameCapture.isEnabled()) {
                    FrameCapture.afterDraw(engine.getFrameImage());
                }
                engine.drawOnScreen();
            }
            if (FrameCapture.isEnabled() && FrameCapture.isOverTime()) {
                if (playing) {
                    System.out.println("Capture stopped by the frame limit (the scenario did not stop the game itself)");
                }
                stop();
            }
            if (FrameCapture.isUnpaced()) {
                // A capture run that must fit a long scripted walk in its time limit.
                gameTime.countFrame();
            } else {
                gameTime.synchronize();
            }
        }
        engine.stop();
    }

    public void stop() {
        playing = false;
    }

    public void addKeyListener(KeyListener keyListener) {
        engine.addKeyListener(keyListener);
    }

    public void addMouseController(MouseController mouseController) {
        engine.addMouseController(mouseController);
    }

    public int getWidth() {
        return engine.getWidth();
    }

    public int getHeight() {
        return engine.getHeight();
    }

    public String getElapsedTime() {
        return gameTime.getElapsedFormattedTime();
    }

    public int getFps() {
        return gameTime.getCurrentFps();
    }

    public void fullScreen() {
        engine.fullScreen();
    }

    public void windowed() {
        engine.windowed();
    }

    public boolean isFullScreen() {
        return engine.isFullScreen();
    }
}
