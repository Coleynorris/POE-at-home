package Engine;

import java.util.concurrent.TimeUnit;

public class GameTime {
    private static final int FPS_TARGET = 60;
    private static final long FRAME_NANOS = 1_000_000_000L / FPS_TARGET;
    // Updates played without drawing, at most, after a slow frame (see takeLateUpdates).
    private static final int MAX_CATCH_UP = 2;
    private static final long MINIMUM_SLEEP_NANOS = 1_000_000;
    private static final long CAPTURE_MINIMUM_SLEEP_NANOS = 4_000_000;
    // When the next frame is due (System.nanoTime).
    private long nextFrameNanos;
    private final long gameStartTime;
    private int currentFps;
    private int fpsCount;
    private long lastSecond;

    public GameTime() {
        nextFrameNanos = System.nanoTime();
        gameStartTime = getCurrentTime();
    }

    public long getCurrentTime() {
        return System.currentTimeMillis();
    }

    public long getElapsedTime() {
        return getCurrentTime() - gameStartTime;
    }

    public String getElapsedFormattedTime() {
        long time = getElapsedTime();
        long hours = TimeUnit.MILLISECONDS.toHours(time);
        time -= TimeUnit.HOURS.toMillis(hours);
        long minutes = TimeUnit.MILLISECONDS.toMinutes(time);
        time -= TimeUnit.MINUTES.toMillis(minutes);
        long seconds = TimeUnit.MILLISECONDS.toSeconds(time);
        return String.format("%02d:%02d:%02d", hours, minutes, seconds);
    }

    // Waits until the next frame is due. The frames are due every 1/60 s on a fixed
    // schedule (nextFrameNanos), so a slow frame is followed by shorter waits instead of a
    // full one: the game keeps 60 updates per second while a frame fits in its time.
    private void sleep() {
        nextFrameNanos += FRAME_NANOS;
        // Always a short sleep, even when late: the background threads (zone loading, ground
        // painting) get their turn at what the frame loop shares with them. Scripted runs keep
        // the 4 ms they always had, so several can play at once without starving their loaders.
        long minimum = FrameCapture.isEnabled() ? CAPTURE_MINIMUM_SLEEP_NANOS : MINIMUM_SLEEP_NANOS;
        long wait = Math.max(nextFrameNanos - System.nanoTime(), minimum);
        try {
            Thread.sleep(wait / 1_000_000, (int) (wait % 1_000_000));
        } catch (InterruptedException e) {
            throw new RuntimeException(e);
        }
    }

    public void synchronize() {
        update();
        sleep();
    }

    // Counts the frame for the FPS without waiting for the next one.
    public void countFrame() {
        update();
        nextFrameNanos = System.nanoTime();
    }

    // How many more updates the game must play now to stay at 60 per second, when drawing
    // made it late: 0 when on time, at most MAX_CATCH_UP. Time lost beyond that is given up
    // (the game slows down for a moment rather than racing to catch up after a long stall).
    public int takeLateUpdates() {
        long late = System.nanoTime() - nextFrameNanos;
        if (late < FRAME_NANOS) {
            return 0;
        }
        int updates = (int) Math.min(late / FRAME_NANOS, MAX_CATCH_UP);
        nextFrameNanos += updates * FRAME_NANOS;
        if (System.nanoTime() - nextFrameNanos > FRAME_NANOS) {
            nextFrameNanos = System.nanoTime() - FRAME_NANOS;
        }
        return updates;
    }

    private void update() {
        fpsCount++;
        long currentSecond = TimeUnit.MILLISECONDS.toSeconds(getElapsedTime());

        if (currentSecond != lastSecond) {
            currentFps = fpsCount;
            fpsCount = 0;
        }
        lastSecond = currentSecond;
    }

    public int getCurrentFps() {
        return (currentFps > 0) ? currentFps : fpsCount;
    }
}
