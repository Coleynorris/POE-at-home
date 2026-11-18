package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.FrameCapture;
import Engine.Game;
import Engine.LoadingScene;
import Engine.MouseController;
import Engine.SceneManager;

import java.awt.*;

public class ExileGame extends Game {
    private static final int TEXT_SIZE = 28;

    private static final String FIRST_AREA = "1_1_1";

    private final SceneManager scenes = new SceneManager();
    private final InstanceCache instances = new InstanceCache();
    private AreaGraph act1;
    // The character, made once and carried from zone to zone.
    private Player player;
    private ExileGamePad gamePad;
    private MouseController mouse;
    private boolean fullScreenWasPressed;
    private boolean debugWasPressed;
    private boolean reloadWasPressed;
    // Scripted screenshot run (only with -Dcapture.dir, see Engine.FrameCapture).
    private CaptureScenario captureScenario;
    private int updatesInZone = -1;

    @Override
    public void initialize() {
        gamePad = new ExileGamePad();
        addKeyListener(gamePad);
        mouse = new MouseController();
        addMouseController(mouse);
        act1 = AreaGraph.load("areas/act1.areas");
        player = new Player(CharacterClass.MARAUDER, 0, 0);
        StartingKit.give(player);
        for (int key : player.getSkillBar().getKeys()) {
            gamePad.bindKey(key);
        }
        if (FrameCapture.isEnabled()) {
            Config.DEBUG = false;
            captureScenario = CaptureScenarios.get(FrameCapture.getScenario());
        }
        enter(FIRST_AREA);
    }

    @Override
    public void update() {
        if (gamePad.isQuitPressed()) {
            stop();
        }
        updateToggles();
        scenes.update();
        if (captureScenario != null) {
            updatesInZone = getCurrentZone() == null ? -1 : updatesInZone + 1;
            captureScenario.update(this, updatesInZone);
        }
    }

    // The zone being played, or null while the loading screen shows.
    public ZoneScene getCurrentZone() {
        return !scenes.isLoading() && scenes.getCurrent() instanceof ZoneScene zone ? zone : null;
    }

    public Player getPlayer() {
        return player;
    }

    public MouseController getMouse() {
        return mouse;
    }

    public ExileGamePad getGamePad() {
        return gamePad;
    }

    // Travels to another area through the loading screen (for capture scenarios).
    public void travelTo(String areaId) {
        enter(areaId);
    }

    @Override
    public void drawOnBuffer(Canvas canvas) {
        scenes.draw(canvas);
        canvas.setFontSize(TEXT_SIZE);
        canvas.drawString(getWidth() - 140, 40, "FPS " + getFps(), Color.WHITE);
    }

    // Goes to an area through the loading screen. The instance cache decides whether
    // the player finds the area as it was left or a fresh one.
    private void enter(String areaId) {
        AreaDefinition area = act1.get(areaId);
        scenes.changeTo(new ZoneScene(act1, area, instances, gamePad, mouse, player),
                new LoadingScene("Travelling to " + area.getName()));
    }

    // Keys that switch something on or off act once per press, not on every update.
    private void updateToggles() {
        boolean fullScreenPressed = gamePad.isFullScreenPressed();
        if (fullScreenPressed && !fullScreenWasPressed) {
            if (isFullScreen()) {
                windowed();
            } else {
                fullScreen();
            }
        }
        fullScreenWasPressed = fullScreenPressed;

        boolean debugPressed = gamePad.isDebugPressed();
        if (debugPressed && !debugWasPressed) {
            Config.DEBUG = !Config.DEBUG;
        }
        debugWasPressed = debugPressed;

        boolean reloadPressed = gamePad.isReloadPressed();
        if (reloadPressed && !reloadWasPressed && !scenes.isLoading()) {
            enter(FIRST_AREA);
        }
        reloadWasPressed = reloadPressed;
    }
}
