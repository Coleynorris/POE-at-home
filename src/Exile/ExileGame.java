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
    // The plain map for tests; an area that names it in the area file says so when entered.
    private static final String TEST_MAP = "test_room";
    // The loading screen shows at least half a second (spec 026), longer if the zone needs it.
    public static final int LOADING_MIN_UPDATES = 30;

    private final java.util.Map<String, BufferedImage> loadingPictures = new java.util.HashMap<>();
    private LoadingScene loading;

    private final SceneManager scenes = new SceneManager();
    private InstanceCache instances = new InstanceCache();
    private AreaGraph act1;
    // Travels taken through the world panel's pins, and the last area reached that way.
    private int waypointTravels;
    private String lastWaypointTravel;
    // The character, made once and carried from zone to zone.
    private Player player;
    // The characters the title screen lists (name, class, level: S01 saves the rest).
    private CharacterList characters;
    // The stash (D10), kept by the game for the whole session: no zone, death or instance
    // cache resets it. The one place the save file (S01) will read it from.
    private final Stash stash = new Stash();
    private ExileGamePad gamePad;
    private MouseController mouse;
    private boolean fullScreenWasPressed;
    private boolean debugWasPressed;
    private boolean reloadWasPressed;
    private boolean minimapWasPressed;
    // One minimap for the whole game, so hiding it lasts from zone to zone.
    private Minimap minimap;
    // The overlay map (Tab), one for the whole game too.
    private OverlayMap overlayMap;
    private boolean overlayWasPressed;
    private boolean quitWasPressed;
    private boolean stopped;
    // Scripted screenshot run (only with -Dcapture.dir, see Engine.FrameCapture).
    private CaptureScenario captureScenario;
    private int updatesInZone = -1;
    // Time the last frame took to update and draw (not counting the wait for the next
    // frame or the copy to the window), for capture scenarios that compare frame times.
    private long frameStart;
    private long lastFrameNanos;
    private long lastGcMillis;
    private long scenarioStart;
    private long drawStart;
    private static final long SLOW_FRAME_NANOS = 50_000_000;

    @Override
    public void initialize() {
        gamePad = new ExileGamePad();
        addKeyListener(gamePad);
        mouse = new MouseController();
        addMouseController(mouse);
        act1 = AreaGraph.load("areas/act1.areas");
        // The loading pictures of the areas that can be entered are read now: read when an
        // exit is taken, the picture held that frame for about 100 ms.
        for (AreaDefinition area : act1.getAreas()) {
            if (area.hasMap()) {
                loadingPicture(area);
            }
        }
        minimap = new Minimap();
        overlayMap = new OverlayMap();
        if (FrameCapture.isEnabled()) {
            Config.DEBUG = false;
            captureScenario = CaptureScenarios.get(FrameCapture.getScenario());
            InstanceCache own = captureScenario.makeInstanceCache();
            if (own != null) {
                instances = own;
            }
            for (AreaDefinition area : List.copyOf(act1.getAreas())) {
                String map = captureScenario.testMapFor(area.getId());
                if (map != null) {
                    act1.replace(area.withMap(map));
                    System.out.println(area.getName() + " (" + area.getId() + ") is played on the map " + map
                            + " in this capture scenario");
                }
            }
            // A capture run never writes characters in the real home folder.
            if (System.getProperty(CharacterList.FOLDER_PROPERTY) == null) {
                try {
                    System.setProperty(CharacterList.FOLDER_PROPERTY,
                            java.nio.file.Files.createTempDirectory("exile-characters").toString());
                } catch (java.io.IOException e) {
                    throw new IllegalStateException("No temporary folder for the characters", e);
                }
            }
        }
        characters = new CharacterList();
        // The game opens on the character list; a capture run starts straight in the first zone
        // with a character made for it, unless its scenario is about the title screen.
        if (captureScenario != null && !captureScenario.startsOnTitleScreen()) {
            startCharacter(CharacterClass.MARAUDER, null);
        } else {
            showTitle(null);
        }
    }

    // A new game with that character: a fresh player with the starting kit, in the first area.
    // name: null keeps the player's default name (capture runs that skip the title screen).
    private void startCharacter(CharacterClass characterClass, String name) {
        player = new Player(characterClass, 0, 0);
        if (name != null) {
            player.setName(name);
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
        System.out.println("New game: " + player.getName() + ", level " + player.getLevel() + " "
                + characterClass.getDisplayName());
        enter(FIRST_AREA, !testingStart);
    }

    // The character list, its row of that character selected (or the first one).
    private void showTitle(String selected) {
        TitleScreen title = new TitleScreen(characters, mouse, gamePad);
        if (selected != null) {
            title.select(selected);
        }
        scenes.changeTo(title);
    }

    private void showCreation() {
        scenes.changeTo(new CharacterCreationScreen(characters, mouse, gamePad));
    }

    // Exit to Character Selection: the list entry gets the character's level (if higher), the zone and its
    // instances and the player are dropped (loading the saved character is S01: Play starts a
    // fresh game of it).
    private void backToTitle() {
        String name = player.getName();
        characters.setLevel(name, player.getLevel());
        System.out.println("Back to the character list: " + name + " level " + player.getLevel()
                + " (the game is not saved yet, S01)");
        showTitle(name);
        player = null;
        instances = new InstanceCache();
        waypointTravels = 0;
        lastWaypointTravel = null;
    }

    // The menu screen showing (title or creation), or null.
    private MenuScreen getCurrentMenu() {
        return !scenes.isLoading() && scenes.getCurrent() instanceof MenuScreen menu ? menu : null;
    }

    // The scene showing now (test hook: its class name).
    public Engine.Scene getCurrentScene() {
        return scenes.getCurrent();
    }

    public TitleScreen getTitleScreen() {
        return getCurrentMenu() instanceof TitleScreen title ? title : null;
    }

    public CharacterCreationScreen getCreationScreen() {
        return getCurrentMenu() instanceof CharacterCreationScreen creation ? creation : null;
    }

    public CharacterList getCharacters() {
        return characters;
    }

    @Override
    public void update() {
        frameStart = System.nanoTime();
        // Escape closes the open panel or opens the menu (ZoneScene.takeEscape); it never
        // quits. Once per press, so a held key doesn't close one panel after another.
        boolean quitPressed = gamePad.isQuitPressed();
        MenuScreen menu = getCurrentMenu();
        if (quitPressed && !quitWasPressed) {
            if (getCurrentZone() != null) {
                getCurrentZone().takeEscape();
            } else if (menu != null) {
                menu.takeEscape();
            }
        }
        quitWasPressed = quitPressed;
        // On the menu screens the letter keys type a name: they switch nothing on or off.
        updateToggles(menu == null);
        if (menu == null) {
            gamePad.takeTyped();
        }
        scenes.update();
        if (menu instanceof TitleScreen title) {
            if (title.takeExitRequest()) {
                System.out.println("Exit Game chosen on the title screen: the game stops");
                FrameCapture.note("exit requested");
                stop();
                return;
            }
            CharacterList.Entry play = title.takePlayRequest();
            if (title.takeCreateRequest()) {
                showCreation();
            } else if (play != null) {
                startCharacter(play.characterClass(), play.name());
            }
        } else if (menu instanceof CharacterCreationScreen creation) {
            CharacterList.Entry created = creation.takeCreated();
            if (created != null) {
                characters.add(created);
                startCharacter(created.characterClass(), created.name());
            } else if (creation.takeBackRequest()) {
                showTitle(null);
            }
        }
        ZoneScene zone = getCurrentZone();
        if (zone != null && zone.takeCharacterSelectionRequest()) {
            backToTitle();
            zone = null;
        }
        // The menu's Exit Game: nothing is saved yet (S01).
        if (zone != null && zone.takeExitRequest()) {
            System.out.println("Exit Game chosen in the menu: the game stops");
            FrameCapture.note("exit requested");
            stop();
            return;
        }
        // A zone exit the player reached: on to the area behind it, at its entrance back.
        String travel = zone == null ? null : zone.takeTravelRequest();
        if (travel != null) {
            enter(travel, false, zone.getArea().getId());
        }
        // A waypoint chosen on the world panel: the player arrives where he left that area
        // (or at its spawn), not at an entrance.
        String waypoint = zone == null || travel != null ? null : zone.takeWaypointRequest();
        if (waypoint != null) {
            waypointTravels++;
            lastWaypointTravel = waypoint;
            enter(waypoint);
        }
        // A town portal the player walked into: to the area of its twin, beside it.
        TownPortal portal = zone == null || travel != null || waypoint != null ? null : zone.takePortalRequest();
        if (portal != null) {
            enter(portal.getTargetAreaId(), false, null, portal);
        }
        scenarioStart = System.nanoTime();
        if (captureScenario != null) {
            updatesInZone = getCurrentZone() == null ? -1 : updatesInZone + 1;
            captureScenario.update(this, updatesInZone);
        }
        drawStart = System.nanoTime();
    }

    // In a capture run, a scenario made of several (CaptureScenario.takeStop) goes on to
    // its next part instead of ending the game.
    @Override
    public void stop() {
        if (captureScenario != null && captureScenario.takeStop()) {
            return;
        }
        stopped = true;
        super.stop();
    }

    // True once the game was told to stop (capture runs check Escape no longer quits).
    public boolean isStopped() {
        return stopped;
    }

    // The zone being played, or null while the loading screen shows.
    public ZoneScene getCurrentZone() {
        return !scenes.isLoading() && scenes.getCurrent() instanceof ZoneScene zone ? zone : null;
    }

    public Player getPlayer() {
        return player;
    }

    public Stash getStash() {
        return stash;
    }

    public MouseController getMouse() {
        return mouse;
    }

    public ExileGamePad getGamePad() {
        return gamePad;
    }

    // The instance cache (test hook: the player's portal, the kept instances).
    public InstanceCache getInstances() {
        return instances;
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

    public OverlayMap getOverlayMap() {
        return overlayMap;
    }

    // The character's activated waypoints and entered areas (test hook).
    public WaypointState getWaypoints() {
        return instances.getWaypoints();
    }

    // The number of waypoint travels so far and the last area travelled to, or null (test hooks).
    public int getWaypointTravels() {
        return waypointTravels;
    }

    public String getLastWaypointTravel() {
        return lastWaypointTravel;
    }

    public AreaGraph getAct1() {
        return act1;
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
        // Not on the title and creation screens.
        if (place != null && getCurrentMenu() == null) {
            String fps = "FPS " + getFps();
            canvas.drawString(place.x - canvas.getTextWidth(fps), place.y, fps, Color.WHITE);
        }
        lastFrameNanos = System.nanoTime() - frameStart;
        // A frame over the limit: where its time went, and the garbage collector's share.
        long gcMillis = gcMillis();
        if ((zone != null || getCurrentMenu() != null) && lastFrameNanos > SLOW_FRAME_NANOS) {
            System.out.printf(java.util.Locale.ROOT, "Slow frame %.1f ms (game update %.1f, scenario %.1f, draw %.1f):"
                            + " %s, gc %d ms%n", lastFrameNanos / 1e6, (scenarioStart - frameStart) / 1e6,
                    (drawStart - scenarioStart) / 1e6, (System.nanoTime() - drawStart) / 1e6,
                    zone != null ? zone.describeStages() : getCurrentMenu().getClass().getSimpleName(),
                    gcMillis - lastGcMillis);
        }
        lastGcMillis = gcMillis;
    }

    private static long gcMillis() {
        long total = 0;
        for (java.lang.management.GarbageCollectorMXBean collector
                : java.lang.management.ManagementFactory.getGarbageCollectorMXBeans()) {
            total += Math.max(0, collector.getCollectionTime());
        }
        return total;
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
        enter(areaId, newGame, from, null);
    }

    // through: the town portal the player walked into (he arrives beside its twin), or null.
    private void enter(String areaId, boolean newGame, String from, TownPortal through) {
        AreaDefinition area = act1.get(areaId);
        // The area counts as entered (and a town's waypoint as activated) from now on.
        instances.getWaypoints().enter(area);
        ZoneScene zone = new ZoneScene(act1, area, instances, gamePad, mouse, player, stash, minimap, overlayMap);
        if (newGame) {
            zone.placeStartingItems();
        }
        if (captureScenario != null) {
            zone.addTestNpcs(captureScenario.extraNpcs(areaId));
        }
        if (from != null) {
            zone.arriveFrom(from);
            System.out.println("Travelling from " + from + " to " + areaId + " (" + area.getName() + ")");
        }
        if (through != null) {
            zone.arriveThroughPortal(through);
            System.out.println("Travelling through a portal from " + through.getAreaId() + " to " + areaId + " ("
                    + area.getName() + ")");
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
    // act false: only remember the keys' states (a key held when a menu screen closes doesn't act).
    private void updateToggles(boolean act) {
        boolean fullScreenPressed = gamePad.isFullScreenPressed();
        if (!act) {
            fullScreenWasPressed = fullScreenPressed;
            debugWasPressed = gamePad.isDebugPressed();
            reloadWasPressed = gamePad.isReloadPressed();
            minimapWasPressed = gamePad.isMinimapPressed();
            overlayWasPressed = gamePad.isOverlayMapPressed();
            return;
        }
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

        boolean overlayPressed = gamePad.isOverlayMapPressed();
        if (overlayPressed && !overlayWasPressed) {
            overlayMap.toggle();
        }
        overlayWasPressed = overlayPressed;
    }
}
