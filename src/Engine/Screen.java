package Engine;

import javax.swing.*;
import java.awt.*;

public class Screen {
    private JFrame mainFrame;
    private DisplayMode fullScreenDisplayMode;
    private GraphicsDevice device;
    private boolean isFullScreen;


    public Screen() {
        initializeFrame();
        initializeDevice();
    }

    private void initializeDevice() {
        device = chooseDevice();
        fullScreenDisplayMode = device.getDisplayMode();

    }

    // -Dscreen.monitor=<n> opens the window on another monitor: 0 = the main one (default),
    // 1 = the first other one, and so on. Used for captures, so the game's window doesn't
    // cover the screen you're working on. An unknown number falls back to the main monitor.
    private static GraphicsDevice chooseDevice() {
        GraphicsEnvironment environment = GraphicsEnvironment.getLocalGraphicsEnvironment();
        GraphicsDevice main = environment.getDefaultScreenDevice();
        int wanted = Integer.getInteger("screen.monitor", 0);
        if (wanted <= 0) {
            return main;
        }
        int index = 0;
        for (GraphicsDevice other : environment.getScreenDevices()) {
            if (other != main && ++index == wanted) {
                return other;
            }
        }
        return main;
    }

    // Centres the window on the chosen monitor (setLocationRelativeTo(null) always uses the main one).
    private void centre() {
        if (device == null) {
            mainFrame.setLocationRelativeTo(null);
            return;
        }
        Rectangle bounds = device.getDefaultConfiguration().getBounds();
        mainFrame.setLocation(bounds.x + (bounds.width - mainFrame.getWidth()) / 2,
                bounds.y + (bounds.height - mainFrame.getHeight()) / 2);
    }

    // A capture run (tools/agent-loop) never opens a window: the screenshots come from the game's
    // own image, and a window popping up would pull the user out of a full-screen program.
    // -Dcapture.window=true shows it anyway (to watch a scenario play).
    private static boolean isHidden() {
        return FrameCapture.isEnabled() && !Boolean.getBoolean("capture.window");
    }

    public void fullScreen() {
        if (device.isFullScreenSupported() && !isHidden()) {
            device.setFullScreenWindow(mainFrame);
        }
        centre();
        isFullScreen = true;
    }

    public void windowed() {
        if (device.isFullScreenSupported() && !isHidden()) {
            device.setFullScreenWindow(null);
        }
        centre();
        isFullScreen = false;
    }

    private void initializeFrame() {
        mainFrame = new JFrame();
        mainFrame.setLocationRelativeTo(null);
        mainFrame.setResizable(false);
        mainFrame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        mainFrame.setState(JFrame.NORMAL);
        mainFrame.setUndecorated(true);
        // A capture run shouldn't take the keyboard from whatever you're typing in.
        mainFrame.setAutoRequestFocus(!FrameCapture.isEnabled());
    }

    public void start() {
        if (!isHidden()) {
            mainFrame.setVisible(true);
        }
    }

    public void stop() {
        mainFrame.setVisible(false);
        mainFrame.dispose();
    }

    public void setPanel(JPanel panel) {
        mainFrame.add(panel);
    }

    public void setSize(int width, int height) {
        mainFrame.setSize(width, height);
        centre();
    }

    public int getWidth() {
        return mainFrame.getWidth();
    }

    public int getHeight() {
        return mainFrame.getHeight();
    }

    public boolean isFullScreen() {
        return isFullScreen;
    }
}
