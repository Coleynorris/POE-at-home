package Exile;

import Engine.FrameCapture;

// What only the developer sees and uses: the test keys (level up, hurt, test items, testing
// kit, UI kit panel, debug boxes, leave and come back) and the information text on the HUD
// (area and monster lines, FPS counter, key help). Both are off in normal play.
// Start the game with -Ddev=true to switch the test keys on; scripted runs (capture
// scenarios) always have them, since they press them. F3 shows or hides the text at any time.
public final class DevMode {
    // Set to true to have the test keys on and the debug boxes (hitboxes, blocking shapes) shown
    // every time you start the game; false hides the boxes and turns the keys off. Put it back to
    // false before handing the game in. G still shows or hides the boxes while it is true.
    private static final boolean DEV = false;
    private static final boolean ON = DEV || Boolean.getBoolean("dev") || FrameCapture.isEnabled();
    private static boolean infoShown = ON;

    private DevMode() {
    }

    // True when the game was started as the developer's (DEV above, or -Ddev=true): the debug
    // boxes show from the start. Scripted runs have the test keys but not the boxes.
    public static boolean showsBoxes() {
        return DEV || Boolean.getBoolean("dev");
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
