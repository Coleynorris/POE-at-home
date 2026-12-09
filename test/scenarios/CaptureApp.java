package scenarios;

import Engine.FrameCapture;
import Exile.ExileGame;

// Starts the game for one scripted run: capture.ps1 runs this class instead of Exile.App, with
// -Dcapture.dir and -Dcapture.scenario. The game itself knows no scenario: it is handed one.
public final class CaptureApp {
    private CaptureApp() {
    }

    public static void main(String[] args) {
        if (!FrameCapture.isEnabled()) {
            throw new IllegalStateException("Start a capture with -Dcapture.dir=<folder> -Dcapture.scenario=<name>");
        }
        new ExileGame(new ScenarioRegistry().get(FrameCapture.getScenario())).start();
    }
}
