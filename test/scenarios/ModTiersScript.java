package scenarios;

import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;

// Shared by the modifier tier scenarios: notes named after the scenario, seeded rolls.
public abstract class ModTiersScript extends ItemBaseScript {
    protected static final long SEED = 47;
    protected static final int ROLLS = 2000;

    // The capture folder (null outside a capture run).
    protected static java.nio.file.Path captureFile(String name) {
        String folder = System.getProperty("capture.dir");
        return folder == null ? null : java.nio.file.Path.of(folder, name);
    }

    protected static String share(int count, int total) {
        return String.format(java.util.Locale.ROOT, "%.1f %%", 100.0 * count / Math.max(1, total));
    }

    protected static boolean between(int count, int total, double low, double high) {
        double percent = 100.0 * count / Math.max(1, total);
        return percent >= low && percent <= high;
    }
}
