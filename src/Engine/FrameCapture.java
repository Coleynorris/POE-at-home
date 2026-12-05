package Engine;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;
import java.util.ArrayList;
import java.util.List;

// Screenshots for automatic checks (tools/agent-loop). Off unless the game is started with
//   -Dcapture.dir=<folder>          where to write the screenshots and notes
//   -Dcapture.scenario=<name>       which scripted run the game plays (the game decides)
//   -Dcapture.maxFrames=<n>         safety stop (default 3600 frames = 60 s: a scenario can
//                                   play several others after it in the same run; a long
//                                   scenario may raise it with allowFrames)
// The game asks for a screenshot with request(name); the next finished frame is saved as
// <folder>/<name>.png at the game's internal resolution. note(text) adds a line to
// <folder>/notes.txt, for values a reviewer can't read from a picture.
public final class FrameCapture {
    private static final String DIRECTORY = System.getProperty("capture.dir");
    private static int maxFrames = Integer.getInteger("capture.maxFrames", 3600);
    private static final List<String> pending = new ArrayList<>();
    private static int frame;
    private static volatile boolean unpaced;
    private static int drawEvery = 1;
    private static int drawn;
    private static long lastUpdateNanos;

    private FrameCapture() {
    }

    public static boolean isEnabled() {
        return DIRECTORY != null;
    }

    public static String getScenario() {
        return System.getProperty("capture.scenario", "zone_start");
    }

    // Frames drawn since the game started.
    public static int getFrame() {
        return frame;
    }

    public static void request(String name) {
        if (isEnabled()) {
            pending.add(name);
        }
    }

    public static void note(String text) {
        if (!isEnabled()) {
            return;
        }
        try (PrintWriter writer = new PrintWriter(new FileWriter(new File(folder(), "notes.txt"), true))) {
            writer.println("[frame " + frame + "] " + text);
        } catch (IOException e) {
            System.err.println("Unable to write capture note: " + e.getMessage());
        }
    }

    // Saves a picture a scenario drew itself (not the screen) as <folder>/<name>.png.
    public static void save(String name, BufferedImage image) {
        if (!isEnabled()) {
            return;
        }
        try {
            ImageIO.write(image, "png", new File(folder(), name + ".png"));
        } catch (IOException e) {
            System.err.println("Unable to save capture " + name + ": " + e.getMessage());
        }
    }

    static void afterDraw(BufferedImage image) {
        frame++;
        drawn++;
        for (String name : pending) {
            try {
                ImageIO.write(image, "png", new File(folder(), name + ".png"));
            } catch (IOException e) {
                System.err.println("Unable to save capture " + name + ": " + e.getMessage());
            }
        }
        pending.clear();
    }

    static boolean isOverTime() {
        return frame >= maxFrames;
    }

    // For a scenario longer than the safety stop (the capture script's time limit still holds).
    public static void allowFrames(int frames) {
        maxFrames = Math.max(maxFrames, frames);
    }

    // While on, the game runs its frames one after the other without waiting for the next
    // sixtieth of a second: every update still moves the world by the same amount, the run
    // just takes less time. Only for capture runs.
    public static void setUnpaced(boolean on) {
        unpaced = on && isEnabled();
    }

    public static boolean isUnpaced() {
        return unpaced;
    }

    // While above 1, only every n-th frame (and every frame a shot was asked for) is drawn; the
    // others only update the world. Only for capture runs whose scripted play is too long for
    // the capture's time limit even unpaced: the drawn frames still take their full time.
    public static void setDrawEvery(int frames) {
        drawEvery = isEnabled() ? Math.max(1, frames) : 1;
    }

    // Asked by the frame loop after each update: draw this frame? A frame not drawn still counts.
    static boolean drawsFrame() {
        if (drawEvery <= 1 || !pending.isEmpty() || frame % drawEvery == 0) {
            return true;
        }
        frame++;
        return false;
    }

    // Frames drawn so far (a scenario tells a drawn frame's time from an update-only one).
    public static int getDrawnFrames() {
        return drawn;
    }

    // The last frame's update alone (no drawing), in nanoseconds: what an update-only frame
    // costs (setDrawEvery). Only kept during a capture.
    static void setLastUpdateNanos(long nanos) {
        lastUpdateNanos = nanos;
    }

    public static long getLastUpdateNanos() {
        return lastUpdateNanos;
    }

    private static File folder() {
        File folder = new File(DIRECTORY);
        folder.mkdirs();
        return folder;
    }
}
