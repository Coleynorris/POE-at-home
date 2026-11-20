package Exile;

import Engine.Canvas;
import Engine.Config;
import Engine.FrameCapture;
import Engine.Game;
import Engine.ImageLoader;
import Engine.LoadingScene;
import Engine.MouseController;
import Engine.SceneManager;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;

public class ExileGame extends Game {
    private static final int TEXT_SIZE = 28;

    private static final String FIRST_AREA = "1_1_1";
    // The plain map that stands in for areas not built yet (Lioneye's Watch for now).
    private static final String TEST_MAP = "test_room";
    // The loading screen shows at least half a second (spec 026), longer if the zone needs it.
    public static final int LOADING_MIN_UPDATES = 30;

    private final java.util.Map<String, BufferedImage> loadingPictures = new java.util.HashMap<>();
    private LoadingScene loading;

    private final SceneManager scenes = new SceneManager();
    private InstanceCache instances = new InstanceCache();
    private AreaGraph act1;
    // The character, made once and carried from zone to zone.
    private Player player;
    private ExileGamePad gamePad;
    private MouseController mouse;
    private boolean fullScreenWasPressed;
    private boolean debugWasPressed;
    private boolean reloadWasPressed;
    private boolean minimapWasPressed;
    // One minimap for the whole game, so hiding it lasts from zone to zone.
    private Minimap minimap;
    private boolean quitWasPressed;
    // Scripted screenshot run (only with -Dcapture.dir, see Engine.FrameCapture).
    private CaptureScenario captureScenario;
    private int updatesInZone = -1;
    // Time the last frame took to update and draw (not counting the wait for the next
    // frame or the copy to the window), for capture scenarios that compare frame times.
    private long frameStart;
    private long lastFrameNanos;

    @Override
    public void initialize() {
        gamePad = new ExileGamePad();
        addKeyListener(gamePad);
        mouse = new MouseController();
        addMouseController(mouse);
        act1 = AreaGraph.load("areas/act1.areas");
        minimap = new Minimap();
        player = new Player(CharacterClass.MARAUDER, 0, 0);
        if (FrameCapture.isEnabled()) {
            Config.DEBUG = false;
            captureScenario = CaptureScenarios.get(FrameCapture.getScenario());
            InstanceCache own = captureScenario.makeInstanceCache();
            if (own != null) {
                instances = own;
            }
        }
        // Scenarios written for the old kit (an equipped club with gems, a vest) start with
        // the testing kit instead of the real one, and no weapon on the ground.
        boolean testingStart = captureScenario != null && captureScenario.startsWithTestingKit();
        if (testingStart) {
            StartingKit.giveTesting(player);
        } else {
            StartingKit.give(player);
        }
        // The key binding screen calls this again when a skill key changes.
        gamePad.watchSkillKeys(player.getSkillBar().getKeys());
        enter(FIRST_AREA, !testingStart);
    }

    @Override
    public void update() {
        frameStart = System.nanoTime();
        // Escape quits, unless it closes the key binding screen. Once per press, so the
        // press that closed the screen doesn't quit on the next update.
        boolean quitPressed = gamePad.isQuitPressed();
        if (quitPressed && !quitWasPressed) {
            ZoneScene zone = getCurrentZone();
            if (zone == null || !zone.takeEscape()) {
                stop();
            }
        }
        quitWasPressed = quitPressed;
        updateToggles();
        scenes.update();
        // A zone exit the player reached: on to the area behind it, at its entrance back.
        ZoneScene zone = getCurrentZone();
        String travel = zone == null ? null : zone.takeTravelRequest();
        if (travel != null) {
            enter(travel, false, zone.getArea().getId());
        }
        if (captureScenario != null) {
            updatesInZone = getCurrentZone() == null ? -1 : updatesInZone + 1;
            captureScenario.update(this, updatesInZone);
        }
    }

    // In a capture run, a scenario made of several (CaptureScenario.takeStop) goes on to
    // its next part instead of ending the game.
    @Override
    public void stop() {
        if (captureScenario != null && captureScenario.takeStop()) {
            return;
        }
        super.stop();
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

    // The character's quest flags (test hook: scenarios set and clear them).
    public QuestFlags getQuestFlags() {
        return instances.getQuestFlags();
    }

    // Test hook: the titles of the options of an NPC the character's flags show now, in the
    // list's order, without opening the talk window.
    public List<String> visibleOptionTitles(String npcId) {
        List<String> titles = new ArrayList<>();
        for (NpcTalk.Option option : NpcTalk.get().optionsOf(npcId, getQuestFlags())) {
            titles.add(option.title());
        }
        return titles;
    }

    public Minimap getMinimap() {
        return minimap;
    }

    // Travels to another area through the loading screen (for capture scenarios).
    public void travelTo(String areaId) {
        enter(areaId);
    }

    // Leaves the current zone for a black screen, entering no other area (for capture
    // scenarios that need the player out of every zone).
    public void leaveToBlankScreen() {
        scenes.changeTo(new LoadingScene(""));
    }

    @Override
    public void drawOnBuffer(Canvas canvas) {
        scenes.draw(canvas);
        canvas.setFontSize(TEXT_SIZE);
        // Right-aligned under the zone's name (the zone decides where, clear of the minimap
        // and the windows); in the top right corner on the loading screen.
        ZoneScene zone = getCurrentZone();
        Point place = zone == null ? new Point(Config.GAME_WIDTH - Minimap.MARGIN, 40) : zone.fpsPlace();
        if (place != null) {
            String fps = "FPS " + getFps();
            canvas.drawString(place.x - canvas.getTextWidth(fps), place.y, fps, Color.WHITE);
        }
        lastFrameNanos = System.nanoTime() - frameStart;
    }

    // Milliseconds the previous frame spent in update and draw.
    public double getLastFrameMillis() {
        return lastFrameNanos / 1e6;
    }

    // Goes to an area through the loading screen. The instance cache decides whether
    // the player finds the area as it was left or a fresh one.
    private void enter(String areaId) {
        enter(areaId, false);
    }

    // newGame: the zone is the first one of a new game, and gets the start's ground items
    // (its instance takes them only once, see AreaInstance.placeStartingItems).
    private void enter(String areaId, boolean newGame) {
        enter(areaId, newGame, null);
    }

    // from: the area whose exit the player took (he arrives at the entrance back to it), or
    // null to find him where he left the area (or at its spawn).
    private void enter(String areaId, boolean newGame, String from) {
        AreaDefinition area = act1.get(areaId);
        ZoneScene zone = new ZoneScene(act1, area, instances, gamePad, mouse, player, minimap);
        if (newGame) {
            zone.placeStartingItems();
        }
        if (from != null) {
            zone.arriveFrom(from);
            System.out.println("Travelling from " + from + " to " + areaId + " (" + area.getName() + ")");
        }
        if (TEST_MAP.equals(area.getMapName())) {
            System.out.println(area.getName() + " uses the test map " + TEST_MAP + " until its real map (Z01-MAP) is built");
        }
        loading = new LoadingScene("Travelling to " + area.getName(), loadingPicture(area),
                area.getLoadingPicture(), LOADING_MIN_UPDATES);
        scenes.changeTo(zone, loading);
    }

    // The area's loading picture (resources/poe/ui/loading), read once, or null for a black screen.
    private BufferedImage loadingPicture(AreaDefinition area) {
        String name = area.getLoadingPicture();
        if (name == null) {
            return null;
        }
        return loadingPictures.computeIfAbsent(name, key -> ImageLoader.load("poe/ui/loading/" + key + ".png"));
    }

    // The last loading screen shown (capture scenarios: its picture and how long it showed).
    public LoadingScene getLastLoadingScreen() {
        return loading;
    }

    // The area being played, or null while loading.
    public String getCurrentAreaId() {
        ZoneScene zone = getCurrentZone();
        return zone == null ? null : zone.getArea().getId();
    }

    // Builds the zone of an area again as if a new game started in it (for capture
    // scenarios: a kept instance must not get a second starting weapon).
    public void travelToAsNewGame(String areaId) {
        enter(areaId, true);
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

        boolean minimapPressed = gamePad.isMinimapPressed();
        if (minimapPressed && !minimapWasPressed) {
            minimap.toggle();
        }
        minimapWasPressed = minimapPressed;
    }
}
