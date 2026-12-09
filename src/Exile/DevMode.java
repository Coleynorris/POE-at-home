package Exile;

import Engine.FrameCapture;

// What only the developer sees and uses: the test keys (level up, hurt, test items, testing
// kit, UI kit panel, debug boxes, leave and come back) and the information text on the HUD
// (area and monster lines, FPS counter, key help). Both are off in normal play.
// Start the game with -Ddev=true to switch the test keys on; scripted runs (capture
// scenarios) always have them, since they press them. F3 shows or hides the text at any time.
public final class DevMode {
    private static final boolean ON = Boolean.getBoolean("dev") || FrameCapture.isEnabled();
    private static boolean infoShown = ON;

    private DevMode() {
    }

    // True when the test keys work.
    public static boolean isOn() {
        return ON;
    }

    // True while the HUD shows its information text.
    public static boolean isInfoShown() {
        return infoShown;
    }

    public static void toggleInfo() {
        infoShown = !infoShown;
    }
}
