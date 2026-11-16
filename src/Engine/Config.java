package Engine;

public class Config {
    public static boolean DEBUG = true;

    // Internal resolution: everything is drawn at this size, whatever the window size.
    public static int GAME_WIDTH = 1920;
    public static int GAME_HEIGHT = 1080;

    // Size of the window when not in full screen.
    public static int WINDOW_WIDTH = 1280;
    public static int WINDOW_HEIGHT = 720;

    // Smooth (bilinear) scaling of resized sprites and of the game image when the window
    // isn't the game's size. Looks better but costs about 20 ms per frame at 1920x1080,
    // which drops the game under 60 FPS. Set it before the game starts.
    public static boolean SMOOTH_SCALING = false;
}
