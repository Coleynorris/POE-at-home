package Exile;

import Engine.Camera;
import Engine.Canvas;
import Engine.Config;
import Engine.Cooldown;
import Engine.DrawQueue;
import Engine.Facing;
import Engine.MouseController;
import Engine.Scene;

import java.awt.*;
import java.util.List;
import java.util.Set;

// A zone the player walks in: its ground, its monsters, and the player moved with the
// mouse (a left click sets where to go; holding the button keeps following the cursor; a
// click on a monster walks into reach and attacks it; with Shift held a click attacks in place).
public class ZoneScene extends Scene {
    private static final double ARRIVAL_DISTANCE = 6;
    // The player's feet need this much room from a wall.
    static final double BODY_RADIUS = 12;
    // A click this close to a monster's feet also counts as a click on it (besides its body box).
    private static final double FEET_CLICK_RADIUS = 30;
    public static final int HIT_FRAME = 7;
    // The player can't walk closer than this to a monster.
    static final double MONSTER_SPACING = 40;
    // Largest search for the player's path (cells), and how often it is found again
    // while the target moves with the cursor.
    private static final int PLAYER_SEARCH_CELLS = 6000;
    private static final int REPATH_UPDATES = 10;
    private static final int MONSTER_SEARCHES_PER_UPDATE = 2;
    static final double UPDATES_PER_SECOND = 60;
    // The player walks up next to a clicked item before picking it up.
    private static final double PICK_UP_REACH = 30;
    // Updates without getting closer to a clicked point before the player gives up.
    private static final int GIVE_UP_AFTER = 45;
    // Actors further than this outside the screen are not drawn.
    private static final int DRAW_MARGIN = 300;
    // The part of the screen over a monster that counts as pointing at it (world pixels
    // around its feet: about the size of a Drowned's body).
    private static final double HOVER_HALF_WIDTH = 32;
    private static final double HOVER_HEIGHT = 120;
    private static final double HOVER_BELOW_FEET = 15;
    // Zone exits (spec 026): the mouse on an exit's tiles, or this close to them, points at
    // it and shows the area behind it in a label next to the cursor (ground label style).
    public static final double EXIT_HOVER_REACH = 40;
    // A click on a closed exit says why for 2 s in the middle of the screen (above the
    // player's head); a lock opening shows its line at the top middle for 4 s, above the
    // objective banner (BANNER_TOP).
    public static final int CLOSED_LINE_UPDATES = 120;
    public static final int OPEN_LINE_UPDATES = 240;
    public static final String GATE_CLOSED = "The gate is closed";
    public static final String NO_RETURN = "You cannot go back there";
    public static final String NOT_BUILT = "(not built yet)";
    // The objective banner's top, the same in every frame (spec 025: about 150; 170 keeps it
    // under the boss bar at the top edge and under the FPS line drawn at y 160 beside an open
    // inventory).
    public static final int BANNER_TOP = 170;
    // A click on an NPC walks the player until its feet are this close, then opens the talk
    // window; walking further than CLOSE_DISTANCE away closes it (spec 021, both unverified:
    // they match how near and how far it feels in the game).
    public static final double TALK_RANGE = 150;
    public static final double TALK_CLOSE_DISTANCE = 400;
    // How far from the spot its map settings give an NPC may be moved to find open ground.
    private static final int NPC_PLACE_SEARCH = 400;
    // The map settings' keys of NPC marks: "npc.<name>=x,y" (world pixels).
    private static final String NPC_MARK = "npc.";
    // A click on a chest walks the player until its feet are this close to the chest's edge,
    // then opens it; its items fall within CHEST_DROP_REACH of it, in front (spec 023).
    public static final double CHEST_OPEN_RANGE = 60;
    // A clicked waypoint opens the world panel once the player stands at its ring's edge: his
    // body (BODY_RADIUS) touches the blocked ring there, this leaves a little slack.
    public static final double WAYPOINT_USE_RANGE = 30;
    public static final double CHEST_DROP_REACH = 80;
    // A chest is placed where this much ground around it is open (its size and room to walk up).
    private static final double CHEST_ROOM = 75;
    // The route from the spawn to the exit is searched over at most this many path cells (the
    // whole Strand is 606 x 400).
    private static final int ROUTE_SEARCH_CELLS = 300000;
    // Quest flags set on The Twilight Strand (spec 024): Hillock seen within this distance of
    // the player's feet, and Hillock killed.
    public static final double SEEN_HILLOCK_RANGE = 1400;
    public static final String SEEN_HILLOCK = "a1q1-SeenHillock";
    // Portal Scroll (spec 043): the portal opens this far from the player's feet, toward the
    // cursor, on open ground with this much room; a click on it walks the player until his feet
    // are this close, then he goes through. He arrives this far below the portal on the other side
    // (reference F6: 80-120 px, unverified). The refusal's line (wording unverified) shows in red
    // for 2 s where the closed exit's line goes.
    public static final double PORTAL_DISTANCE = 60;
    static final double PORTAL_ROOM = BODY_RADIUS * 2;
    public static final double PORTAL_ENTER_REACH = 40;
    public static final double PORTAL_ARRIVAL_DISTANCE = 100;
    public static final String NO_PORTALS = "You cannot use portals here";
    // In the town the twin stands this far from the waypoint (not in the game data: unverified).
    private static final double TWIN_FROM_WAYPOINT_X = -220;
    private static final double TWIN_FROM_WAYPOINT_Y = 80;
    // How often the zone asks the cache to drop the instances that expired (updates).
    private static final int EXPIRY_CHECK_UPDATES = 60;
    String lastExitLabel;
    // The exit a click is walking the player to (it travels on reaching one of its tiles), or null.
    private ZoneMap.Exit exitTarget;
    // The area to travel to, asked by reaching an exit, for the game to take (takeTravelRequest).
    private String travelRequest;
    // The area the player comes from through an exit (he arrives at its entrance), or null.
    private String arrivalFrom;
    // Whether each exit was open at the last update (to catch a lock opening).
    private boolean[] exitWasOpen = new boolean[0];
    // The objects drawn on the exits whose map names one (exitArt), sorted with the characters.
    List<ExitArt> exitArts = List.of();
    // Where a capture holds the camera (holdCameraOn), or null: on the player.
    private double[] cameraFocus;
    // Nanoseconds load spent making the exits' objects (test hook).
    private long exitArtNanos;
    // The closed exit's line and the opened lock's line, with the updates they still show.
    String closedLine;
    int closedLineLeft;
    String openLine;
    private int openLineLeft;
    private final AreaGraph graph;
    final AreaDefinition area;
    private final InstanceCache cache;
    final ExileGamePad gamePad;
    final MouseController mouse;
    final Camera camera = new Camera();
    // Standing pictures sorted with the characters but outside play: art shown before its
    // monster exists (a capture of new sprite sheets). Empty in normal play.
    final List<Engine.StaticActor> figures = new java.util.ArrayList<>();
    AreaInstance instance;
    ZoneMap map;
    Terrain terrain;
    ZoneObjects objects;
    // The light of the zone's torches (the town), or null: the scene draws their flames.
    TorchLight torchLight;
    Player player;
    // Made in load, under the loading screen: they read and scale their pictures, which held
    // the frame that takes an exit for about 100 ms when they were made with the zone.
    Hud hud;
    DeathPanel deathPanel;
    // The player was dead at the last update (to catch the moment of death).
    private boolean wasDead;
    final Minimap minimap;
    // The overlay map (Tab), one for the whole game like the minimap.
    final OverlayMap overlayMap;
    // Where the map's waypoint stands (world px), or NaN where the map has none.
    double waypointX = Double.NaN;
    double waypointY = Double.NaN;
    // Clicks on the waypoint stone that reached it (useWaypoint), for the capture notes.
    private int waypointUses;
    private double lastWaypointUseDistance = Double.NaN;
    private boolean menuWasPressed;
    private boolean hurtWasPressed;
    private boolean inventoryWasPressed;
    private boolean testItemWasPressed;
    private boolean testingKitWasPressed;
    private boolean placeStartingItems;
    private final boolean[] flaskWasPressed = new boolean[5];
    private static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
    private boolean leftWasPressed;
    private boolean rightWasPressed;
    // True from a click the inventory used until the button is released: no walking.
    boolean clickTaken;
    InventoryPanel inventoryPanel;
    CharacterPanel characterPanel;
    KeyBindingPanel keyBindingPanel;
    private boolean keyBindingWasPressed;
    // The UI kit's test panel (Y), drawn over the other windows.
    UiKitTestPanel uiKitPanel;
    private boolean uiKitWasPressed;
    // The menu Escape opens when nothing else is open (Resume, Options, Exit...).
    EscapeMenu escapeMenu;
    // Updates of this zone so far (capture runs check the world keeps running under the menu).
    int updateCount;
    // Test hooks: zones made, zones loaded and not unloaded (a zone loads on the loader thread),
    // and monster updates of all zones.
    private static final java.util.concurrent.atomic.AtomicInteger ZONES_MADE = new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.concurrent.atomic.AtomicInteger ZONES_ALIVE = new java.util.concurrent.atomic.AtomicInteger();
    private static long monsterUpdates;
    // The world panel (U): the act's map with the quest journal under it, and the character's
    // quest flags it reads.
    final QuestFlags questFlags;
    WorldPanel worldPanel;
    // The waypoint a click on the world panel chose, for the game to take (takeWaypointRequest).
    private String waypointRequest;
    private boolean journalWasPressed;
    // The quest tracker and objective banner (kept by the game session), and its switch (V).
    final QuestTracker questTracker;
    private boolean questTrackerWasPressed;
    // The area's name shown large for a few seconds on every arrival (each arrival is a new
    // ZoneScene loaded): not again on a panel opening or a checkpoint resurrection.
    final AreaBanner areaBanner = new AreaBanner();
    // Updates until the next look for a living Hillock near the player.
    private int questCheckIn;
    PassiveTreeScreen treeScreen;
    private boolean treeWasPressed;
    // The zone's NPCs (its map settings place them, the instance keeps them), and the talk window.
    List<Npc> npcs = new java.util.ArrayList<>();
    // NPCs a capture scenario adds to the zone (CaptureScenario.extraNpcs), "" for none.
    private String testNpcs = "";
    NpcTalkPanel talkPanel;
    // A vendor's sell window (left), opened from the talk list's "Sell Items" with the inventory.
    VendorSellPanel vendorPanel;
    // Tarkleigh's purchase window (spec 045), docked left like the sell window.
    VendorBuyPanel buyPanel;
    // The game's stash, and its window (left), opened by a click on the town's stash chest with
    // the inventory on the right.
    private final Stash stash;
    StashPanel stashPanel;
    // The NPC a click is walking the player to (its window opens on arrival), or null.
    private Npc talkTarget;
    // The barrel or chest a click is walking the player to (a barrel is attacked once in
    // reach, a chest opened), or null.
    private Container containerTarget;
    // Barrels broken in this zone, for capture scenarios.
    private int barrelsBroken;
    private boolean levelUpWasPressed;
    // The barrels' and chests' rolls.
    final java.util.Random itemRandom = GameRandom.create("test items");
    final ItemGenerator itemGenerator = new ItemGenerator(itemRandom);
    // Labels of the items on the ground, as last drawn (screen rectangles), for clicks.
    final List<Object[]> labels = new java.util.ArrayList<>();
    // The ground item the player is walking to, to pick it up on arrival.
    GroundItem pickingUp;
    // The monster a left click is attacking, or null. While the button is held it stays the
    // target wherever the cursor goes (PoE's name lock); after a quick click it stays until
    // the first swing at it has started, so a click still walks up and hits once.
    Monster attackTarget;
    boolean swungAtTarget;
    boolean hasTarget;
    double targetX;
    double targetY;
    Ground ground;
    final SkillEffects effects = new SkillEffects();
    final PlayerCombat combat = new PlayerCombat(this);
    // The drawing of the zone, and the name labels of the items on the ground.
    final ZoneRenderer renderer = new ZoneRenderer(this);
    final GroundLabels groundLabels = new GroundLabels(this);

    {
        // An arrow reaching a monster is an attack's hit (hitByArrow).
        effects.setArrowHit(combat::hitByArrow);
        // A spell's projectile (Fireball) lands always, with its skill's numbers (a linked Chance to Poison rolls).
        effects.setSpellHit((monster, hit, stats) -> {
            combat.hitMonster(monster, hit, stats);
            return true;
        });
    }
    private PathFinder pathFinder;
    // The way to the target when it can't be walked to in a straight line, or null.
    Route route;
    // Updates before a route that no longer fits may be searched again.
    private final Cooldown repath = new Cooldown();
    final java.util.Random damageRandom = GameRandom.create("damage");
    double aimX;
    double aimY;
    // The player's walk frame at the last update (-1: not walking), for the footsteps.
    private int lastWalkFrame = -1;
    int clicksDuringCharge;
    // Holy Strike's armaments (spec 103), oldest first: the standing ones and those still fading out. The monster
    // the player last hit with Holy Strike (their target) and where it stood then (a dead one's replacement is
    // looked for around it). Test hooks: the armaments made since the zone began, the most standing at once, their
    // attacks and misses, and the last hit an armament rolled.
    final java.util.List<HolyArmament> armaments = new java.util.ArrayList<>();
    Monster holyStrikeTarget;
    // Spectral Throw's weapons in flight (spec 104), oldest first. Test hooks: the throws made since the zone began,
    // the most in the air at once, each roll a thrown weapon made on a monster (hit or miss), and each weapon that came
    // back (its id and its updates of flight).
    final java.util.List<SpectralThrow> thrownWeapons = new java.util.ArrayList<>();
    private double bestDistance;
    private int updatesWithoutProgress;
    // The Portal cast: updates left (0: none running), its length, the stack right-clicked
    // (one scroll is taken from it when the portal opens) and where the cursor was.
    int portalCastLeft;
    private int portalCastUpdates;
    private Item castScroll;
    private double castAimX;
    private double castAimY;
    // The refusal's red line and the updates it still shows, and why the last cast was refused.
    String portalMessage;
    private int portalMessageLeft;
    private String lastPortalRefusal;
    // The portal a click is walking the player to, and the one he reached (the game takes him
    // through it, takePortalRequest).
    private TownPortal portalTarget;
    private TownPortal portalRequest;
    // The portal the player arrives beside (call before load), and whether the pair closes then
    // (its owner came back through the town's twin).
    private TownPortal arrivalPortal;
    private boolean closeOnArrival;
    // The player's portals standing in this zone, found again each update.
    List<TownPortal> portals = List.of();
    String lastPortalLabel;
    private int expiryCheckIn = EXPIRY_CHECK_UPDATES;
    // The game's music (null: none), and the time load spent asking it for the area's track.
    private Music music;
    private long musicNanos;
    // The spawn-to-exit route found when the chests were placed (getLoadRoute), or null.
    private List<double[]> loadRoute;

    // The player is made once by the game and carried from zone to zone (gear, gems, life).
    public ZoneScene(AreaGraph graph, AreaDefinition area, InstanceCache cache,
                     ExileGamePad gamePad, MouseController mouse, Player player, Stash stash, Minimap minimap,
                     OverlayMap overlayMap) {
        ZONES_MADE.incrementAndGet();
        this.player = player;
        this.stash = stash;
        this.minimap = minimap;
        this.overlayMap = overlayMap;
        this.graph = graph;
        this.area = area;
        // Drops here roll their modifiers at the area's level.
        itemGenerator.setAreaLevel(area.getLevel());
        this.cache = cache;
        this.gamePad = gamePad;
        this.mouse = mouse;
        questFlags = cache.getQuestFlags();
        questTracker = cache.getQuestTracker();
    }

    // This zone is the first area of a new game: its instance gets the class weapon on the
    // ground next to the spawn (StartingKit.groundWeapon), unless it already had it.
    public void placeStartingItems() {
        placeStartingItems = true;
    }

    // The music the zone asks for its area's track on loading (call before load).
    public void setMusic(Music music) {
        this.music = music;
    }

    // Nanoseconds load spent in Music.playFor (test hook).
    public long getMusicNanos() {
        return musicNanos;
    }

    @Override
    public void load() {
        hud = new Hud();
        deathPanel = new DeathPanel();
        instance = cache.enter(area);
        map = instance.getMap();
        // The area's waypoint (the map's waypoint= mark): the overlay map's icon and the
        // waypoint stone (makeContainers) stand there.
        String waypointMark = map.getSettings().getProperty("waypoint");
        if (waypointMark != null && !waypointMark.isBlank()) {
            String[] parts = waypointMark.split(",");
            waypointX = Double.parseDouble(parts[0].trim());
            waypointY = Double.parseDouble(parts[1].trim());
        }
        terrain = Terrain.load(map);
        objects = ZoneObjects.load(map);
        torchLight = objects.getTorchLight();
        ground = new Ground(terrain, objects);
        pathFinder = PathFinder.load(map, ground);
        if (placeStartingItems) {
            instance.placeStartingItems(() -> StartingKit.groundWeapon(player.getCharacterClass(), map, ground));
        }
        // The route a new instance's chest is placed on ignores containers (another instance's
        // may still be on the shared grid).
        pathFinder.setContainers(List.of());
        instance.placeContainers(this::makeContainers);
        ground.setContainers(instance.getContainers());
        pathFinder.setContainers(instance.getContainers());
        camera.setWorldSize(map.getWorldWidth(), map.getWorldHeight());

        // Through an exit, the player arrives at the entrance that leads back where he came
        // from (the spawn when the map lists none), on open ground.
        if (arrivalFrom != null) {
            double[] entrance = map.entranceFrom(arrivalFrom);
            double[] spot = openGroundNear(entrance[0], entrance[1]);
            instance.rememberPlayer(spot[0], spot[1]);
            System.out.println("Arrived in " + area.getName() + " from " + arrivalFrom + " at (" + Math.round(spot[0])
                    + ", " + Math.round(spot[1]) + ")" + (map.hasEntranceFrom(arrivalFrom) ? "" : " (the spawn: no entrance listed)"));
        }
        List<ZoneMap.Exit> exits = map.getExits();
        exitWasOpen = new boolean[exits.size()];
        long artStart = System.nanoTime();
        List<ExitArt> arts = new java.util.ArrayList<>();
        for (int i = 0; i < exits.size(); i++) {
            exitWasOpen[i] = isLockOpen(exits.get(i));
            ExitArt art = ExitArt.forExit(exits.get(i), map.getAmbient(), torchLight);
            if (art != null) {
                arts.add(art);
            }
        }
        exitArts = List.copyOf(arts);
        exitArtNanos = System.nanoTime() - artStart;
        player.placeAt(instance.getPlayerX(), instance.getPlayerY());
        player.load(map.getAmbient());
        player.refreshSkills();
        // The portals' pictures, drawn once (their height follows the player's), then the
        // player's portals that stand in this area, and the arrival beside one.
        TownPortal.prepare(player.getHeadHeight());
        placePortals();
        arriveAtPortal();
        if (area.isTown()) {
            // Every visit to a town refills life, mana and the flasks; a town never resets
            // (InstanceCache) and has no monsters (AreaInstance).
            player.refillInTown();
            System.out.println("Entered the town " + area.getName() + ": life, mana and flasks full, "
                    + instance.countLivingMonsters() + " monsters, the instance never expires");
        }
        // Every arrival (new game, exit, portal, waypoint, cached instance) asks for the area's
        // track: the area id picks it in music.txt; the map's music= line only names it for the log.
        if (music != null) {
            long musicStart = System.nanoTime();
            music.playFor(area.getId());
            musicNanos = System.nanoTime() - musicStart;
            String named = map.getSettings().getProperty("music");
            MusicTable.Line line = music.getTable().lineFor(area.getId());
            System.out.println("Music of " + area.getName() + ": " + (line == null ? "none" : line.trackId())
                    + (named == null || named.isBlank() ? "" : " (map names " + named.trim() + ")"));
        }
        inventoryPanel = new InventoryPanel(player.getInventory(), player.getEquipment());
        inventoryPanel.setPortalUse(this::startPortalCast);
        inventoryPanel.setPassives(player.getPassives());
        characterPanel = new CharacterPanel(player, area.getLevel());
        keyBindingPanel = new KeyBindingPanel(player, gamePad);
        uiKitPanel = new UiKitTestPanel();
        // Options opens the key binding screen (the game's options window, here).
        escapeMenu = new EscapeMenu(() -> {
            if (!keyBindingPanel.isOpen()) {
                keyBindingPanel.toggle();
            }
        });
        worldPanel = new WorldPanel(questFlags, graph, cache.getWaypoints(), area.getId());
        // Its map and icons are read now, under the loading screen (once per game).
        worldPanel.prepare();
        talkPanel = new NpcTalkPanel(questFlags, player.getCharacterClass(), player);
        // An offered item the bag has no room for when the sell window closes falls at the feet.
        vendorPanel = new VendorSellPanel(player.getInventory(), inventoryPanel, this::dropAtFeet);
        talkPanel.setSellItems(this::openSellWindow);
        // Its picture is made now, under the loading screen.
        buyPanel = new VendorBuyPanel(player, inventoryPanel);
        talkPanel.setBuyItems(this::openBuyWindow);
        inventoryPanel.setGold(player::getGold);
        // Its backing and grid pictures are made now, under the loading screen.
        stashPanel = new StashPanel(stash, player.getInventory(), inventoryPanel, this::dropAtFeet);
        // Every area entered sets its "Visited-" flag (Visited-1_town for Lioneye's Watch).
        questFlags.visited(area.getId());
        placeNpcs();
        // Loads and scales the tree pictures now, under the loading screen (once per game).
        treeScreen = new PassiveTreeScreen(player);
        treeScreen.prepare();
        // The items' pictures too (once per game): the sell window and the inventory beside it
        // open on the same frame.
        ItemArt.prepareAll();
        // The totem's sheets too, in the zone's light, so the first Decoy Totem doesn't stutter.
        Totem.prepare(map.getAmbient());
        camera.centerOn(player.getFeetX(), player.getFeetY());
        terrain.prepareAround(player.getFeetX(), player.getFeetY());
        instance.getExplored().revealAround(player.getFeetX(), player.getFeetY());
        // Its picture is made now, under the loading screen.
        areaBanner.show(area.getName());
        ZONES_ALIVE.incrementAndGet();
    }

    @Override
    public void unload() {
        ZONES_ALIVE.decrementAndGet();
        // Stops a key box waiting for a key: the next zone makes its own screen.
        keyBindingPanel.close();
        minimap.forget();
        overlayMap.forget();
        // A totem stays in the area it was put in: leaving takes it away. The Holy Armaments too (they are not
        // kept or saved).
        player.removeTotems();
        armaments.clear();
        effects.clearArmamentPlays();
        holyStrikeTarget = null;
        // Spectral Throw's weapons in flight and Prismatic Burst's effects end with the area; the burst's cooldown is
        // the zone's own (neither is saved).
        thrownWeapons.clear();
        effects.clearThrowPlays();
        effects.clearBurstPlays();
        effects.clearHallowingFlames();
        effects.clearAilments();
        instance.rememberPlayer(player.getFeetX(), player.getFeetY());
        cache.leave(instance);
    }

    // How long the last frame spent in each stage, so a slow frame can be told apart
    // (ExileGame prints them for a frame over its limit).
    static final String[] STAGES = {"update", "movement", "explored", "terrain", "world", "minimap", "hud"};
    private final long[] stageNanos = new long[STAGES.length];
    long stageStart;

    void endStage(int stage) {
        long now = System.nanoTime();
        stageNanos[stage] = now - stageStart;
        stageStart = now;
    }

    // The stages of the last frame, in milliseconds, e.g. "update 0.4, terrain 1.2, ...".
    public String describeStages() {
        StringBuilder text = new StringBuilder();
        for (int i = 0; i < STAGES.length; i++) {
            text.append(i == 0 ? "" : ", ").append(STAGES[i]).append(' ')
                    .append(String.format(java.util.Locale.ROOT, "%.1f", stageNanos[i] / 1e6));
        }
        return text.toString();
    }

    @Override
    public void draw(Canvas canvas) {
        renderer.draw(canvas);
    }

    @Override
    public void update() {
        java.util.Arrays.fill(stageNanos, 0);
        stageStart = System.nanoTime();
        updateCount++;
        boolean treePressed = gamePad.isPassiveTreePressed();
        if (treePressed && !treeWasPressed) {
            treeScreen.toggle();
            // The tree covers the whole screen: the menu would wait hidden under it.
            escapeMenu.close();
        }
        treeWasPressed = treePressed;
        boolean levelUpPressed = gamePad.isLevelUpPressed();
        if (levelUpPressed && !levelUpWasPressed) {
            player.gainLevel();
        }
        levelUpWasPressed = levelUpPressed;
        int wheel = mouse.takeWheelRotation();
        if (treeScreen.isOpen()) {
            // The tree takes the mouse; the world keeps going behind it (as in PoE).
            treeScreen.update(mouse.getX(), mouse.getY(), mouse.isLeftPressed(), mouse.isRightPressed(), wheel);
            leftWasPressed = mouse.isLeftPressed();
            rightWasPressed = mouse.isRightPressed();
            clickTaken = true;
            hasTarget = false;
            attackTarget = null;
        } else {
            updateKeys(wheel);
        }
        catchDeath();
        player.refreshSkillsIfChanged();
        combat.updateAttack();
        // The player's totems stand in the way of the monsters' shots.
        effects.setTotems(player.getTotems());
        // Projectiles test the map's tiles (CollisionRules), not the terrain picture's sand,
        // so a Fireball crosses water and stops at rock.
        effects.update(instance.getMonsters(), instance.getContainers(), player, map, combat::damage,
                hit -> player.takeHit(hit, damageRandom), this::hitContainer);
        // Molten Strike's balls are attack hits: each monster under one rolls to be hit.
        effects.updateBalls(instance.getMonsters(), (monster, hit, stats) -> {
            if (!combat.hits(monster, Set.of(SkillTag.ATTACK))) {
                return false;
            }
            combat.hitMonster(monster, hit, stats);
            return true;
        });
        // Shield Crush's waves too: each hit rolls on its own, also for a monster in two waves.
        effects.updateWaves(instance.getMonsters(), (monster, hit, stats) -> {
            if (!combat.hits(monster, Set.of(SkillTag.ATTACK))) {
                return false;
            }
            combat.hitMonster(monster, hit, stats);
            return true;
        });
        // Flamewood's Avenging Flames: a spell's hit, it never misses; a kill is the player's.
        effects.updateFlames(instance.getMonsters(), combat::damage);
        // Spectral Throw's weapons fly out and back, hitting what they touch; then Prismatic Burst's effects take their
        // update, those its bursts placed on this update included (spec 107).
        combat.updateThrownWeapons();
        // Their effect follows them, the impacts of this update's hits included (spec 112).
        effects.updateThrowPlays(thrownWeapons);
        effects.updateBurstPlays();
        updatePortalCast();
        endStage(0);
        updateMovement();
        endStage(1);
        updatePickUp();
        updateTalk();
        updateContainerTarget();
        updateExitTarget();
        updatePortalTarget();
        updatePortals();
        // The Dying Exile's scene: the corpse rising after his weapon speech, his death, the gem.
        instance.getExileScene().update(exileNpc(), talkPanel, instance, ground, map.getAmbient(),
                player.getCharacterClass());
        player.update();
        updateFootsteps();
        for (Npc npc : npcs) {
            npc.update();
        }
        // A buff with a picture not seen yet: loaded here, never while drawing.
        hud.prepareBuffPictures(player);
        pathFinder.startUpdate(MONSTER_SEARCHES_PER_UPDATE);
        List<Totem> totems = player.getTotems();
        for (Monster monster : instance.getMonsters()) {
            if (isNearScreen(monster)) {
                // A standing totem taunts the monsters near it: they attack it instead of the player.
                for (Totem totem : totems) {
                    if (totem.taunts(monster)) {
                        monster.taunt(totem);
                    }
                }
                monster.think(player, ground, pathFinder, instance.getMonsters());
                // A Sand Spitter's spit leaves at its attack's hit moment; it flies from the next update.
                monster.releaseShots(effects);
                monster.update();
                monsterUpdates++;
            }
        }
        // Holy Strike's armaments walk to their target and attack it (after the monsters have moved).
        combat.updateArmaments();
        // Their effect follows them, and stops once one has faded (spec 106).
        effects.updateArmamentPlays();
        // After the monsters have moved: a bleeding one that moved this update bleeds more.
        combat.updateBleeding();
        // The bleeding, poisoned and ignited looks (specs 109, 111): after the ailments have ticked, so a look starts on
        // the update of its ailment's hit, takes the walking posture on an update the monster moved, and stops on the
        // ailment's last.
        effects.updateAilments(instance.getMonsters());
        // Viper Strike's poison orbs (spec 105): after the poison has ticked, so an orb ends on its poison's last update.
        effects.updateViperOrbs();
        // Hallowing Flame's look (spec 108): after the flames' time has run down, so a play stops on its flame's last
        // update.
        effects.updateHallowingFlames(instance.getMonsters());
        // The burn effect plays on each ignited monster, following it (SkillEffects.updateBurns).
        effects.updateBurns(instance.getMonsters());
        combat.showGuardedHits();
        // After the player's buffs have ticked and the monsters' blows landed: Steelskin's and Fortify's looks
        // start, stop or flash on this update (spec 093); the look only.
        effects.updateBuffEffects(player);
        effects.updateMarks();
        // Again after the monsters' blows, so a boss heals before he thinks next.
        catchDeath();
        checkQuestSightings();
        updateExitLocks();
        // After every flag this update may have set: the tracker sees them this frame.
        questTracker.update(1 / UPDATES_PER_SECOND);
        areaBanner.update();
        if (cameraFocus != null) {
            camera.centerOn(cameraFocus[0], cameraFocus[1]);
        } else {
            camera.centerOn(player.getFeetX(), player.getFeetY());
        }
        // Monsters, projectiles and ground items added or removed during this update join or
        // leave now, once, after every loop over them is done.
        instance.applyChanges();
        effects.applyChanges();
        stageNanos[0] += System.nanoTime() - stageStart;
        stageStart = System.nanoTime();
        // The ground around the player is explored, whether the minimap shows or not.
        instance.getExplored().revealAround(player.getFeetX(), player.getFeetY());
        endStage(2);
    }

    // Once a second: a living Hillock within SEEN_HILLOCK_RANGE of the player sets
    // a1q1-SeenHillock ("Enemy at the Gate" starts).
    private void checkQuestSightings() {
        if (--questCheckIn > 0) {
            return;
        }
        questCheckIn = (int) UPDATES_PER_SECOND;
        if (questFlags.has(SEEN_HILLOCK)) {
            return;
        }
        for (Monster monster : instance.getMonsters()) {
            if (monster instanceof Hillock && !monster.isDead() && Math.hypot(monster.getFeetX() - player.getFeetX(),
                    monster.getFeetY() - player.getFeetY()) <= SEEN_HILLOCK_RANGE) {
                questFlags.set(SEEN_HILLOCK);
                System.out.println("Quest flag set: " + SEEN_HILLOCK);
                return;
            }
        }
    }

    public QuestFlags getQuestFlags() {
        return questFlags;
    }

    // The player comes from that area through an exit: he arrives at its entrance (call before load).
    public void arriveFrom(String areaId) {
        arrivalFrom = areaId;
    }

    // The player comes through a portal: he arrives beside its twin, which stands in this area
    // (call before load). Coming back through the town's twin closes both portals.
    public void arriveThroughPortal(TownPortal used) {
        arrivalPortal = used.getTwin();
        closeOnArrival = used.isTownSide();
    }

    // The player's portals of this area: one standing in an instance built since it opened (a
    // twin whose town wasn't entered yet, or a town built again) moves into this one, and one
    // without a spot gets one (a twin: near the town's waypoint, or its spawn).
    private void placePortals() {
        TownPortal open = cache.getPlayerPortal();
        if (open == null) {
            return;
        }
        for (TownPortal portal : List.of(open, open.getTwin())) {
            if (!portal.getAreaId().equals(area.getId())) {
                continue;
            }
            if (portal.getHome() != instance) {
                portal.moveInto(instance);
            }
            if (!portal.isPlaced()) {
                String mark = map.getSettings().getProperty("waypoint");
                double x = map.getSpawnX();
                double y = map.getSpawnY();
                if (mark != null && !mark.isBlank()) {
                    String[] parts = mark.split(",");
                    x = Double.parseDouble(parts[0].trim()) + TWIN_FROM_WAYPOINT_X;
                    y = Double.parseDouble(parts[1].trim()) + TWIN_FROM_WAYPOINT_Y;
                }
                double[] spot = openGroundNear(x, y, PORTAL_ROOM);
                portal.placeAt(spot[0], spot[1]);
                System.out.printf(java.util.Locale.ROOT, "Portal to %s placed in %s at (%.0f, %.0f)%n",
                        portal.getTargetAreaId(), area.getId(), spot[0], spot[1]);
            }
        }
        portals = cache.portalsIn(instance);
    }

    // Through a portal: the player stands on open ground just below its twin. Its owner coming
    // back from the town closes the pair (reference F5: a portal is a return trip, unverified).
    private void arriveAtPortal() {
        if (arrivalPortal == null) {
            return;
        }
        if (!arrivalPortal.isIn(instance)) {
            System.out.println("The portal to " + arrivalPortal.getTargetAreaId() + " closed meanwhile: the player"
                    + " arrives where he left " + area.getId());
            return;
        }
        double[] spot = openGroundNear(arrivalPortal.getFeetX(), arrivalPortal.getFeetY() + PORTAL_ARRIVAL_DISTANCE);
        instance.rememberPlayer(spot[0], spot[1]);
        player.placeAt(spot[0], spot[1]);
        System.out.printf(java.util.Locale.ROOT, "Arrived in %s through a portal at (%.0f, %.0f), %.0f px from it%n",
                area.getId(), spot[0], spot[1], Math.hypot(spot[0] - arrivalPortal.getFeetX(),
                        spot[1] - arrivalPortal.getFeetY()));
        if (closeOnArrival) {
            cache.closePortal("its owner came back through it");
            portals = cache.portalsIn(instance);
        }
    }

    // The portal the player reached after clicking it, once (the game takes him through), or null.
    public TownPortal takePortalRequest() {
        TownPortal request = portalRequest;
        portalRequest = null;
        return request;
    }

    // A right click on a Portal Scroll (or a capture scenario): starts the Portal cast, or
    // refuses it with the red line. True if the cast started.
    public boolean startPortalCast() {
        return startPortalCast(null);
    }

    private boolean startPortalCast(Item scroll) {
        String refused = portalRefusal();
        if (refused != null) {
            lastPortalRefusal = refused;
            portalMessage = NO_PORTALS;
            portalMessageLeft = CLOSED_LINE_UPDATES;
            System.out.println("Portal Scroll refused in " + area.getId() + " (" + refused + "): \"" + NO_PORTALS + "\"");
            return false;
        }
        lastPortalRefusal = null;
        castScroll = scroll;
        portalCastUpdates = (int) Math.round(TownPortal.CAST_TIME_MILLIS * UPDATES_PER_SECOND / 1000);
        portalCastLeft = portalCastUpdates;
        castAimX = camera.toWorldX(mouse.getX()) - player.getFeetX();
        castAimY = camera.toWorldY(mouse.getY()) - player.getFeetY();
        // The player stops where he is; a move order given while casting waits for its end.
        hasTarget = false;
        route = null;
        attackTarget = null;
        pickingUp = null;
        talkTarget = null;
        containerTarget = null;
        exitTarget = null;
        portalTarget = null;
        player.stop();
        player.face(Facing.fromVector(castAimX, castAimY));
        playCastAnimation();
        System.out.println("Portal cast started in " + area.getId() + ": " + TownPortal.CAST_TIME_MILLIS + " ms ("
                + portalCastUpdates + " updates, T:grantedeffects r773), " + countPortalScrolls() + " Portal Scrolls");
        return true;
    }

    // Why a Portal cast can't start here now, or null.
    private String portalRefusal() {
        if (player.isDead()) {
            return "dead";
        }
        if (portalCastLeft > 0) {
            return "a cast is already running";
        }
        if (area.isTown()) {
            return "a town";
        }
        if (area.hasNoPortals()) {
            return "the area mod MapNoPortals";
        }
        if (graph.parentTownOf(area) == null) {
            return "no town with a map";
        }
        if (countPortalScrolls() == 0) {
            return "no Portal Scroll";
        }
        return null;
    }

    // The spell's animation (the one other spells play), stretched over the cast when it fits.
    private void playCastAnimation() {
        player.useBowShot(false);
        int duration = player.getStateDuration(Creature.State.ATTACK);
        player.playAttack((double) duration / Math.max(1, portalCastLeft));
    }

    // The cast runs on; it isn't broken by a hit or a click (unverified, spec 043). At its end
    // the portal opens and one scroll is taken.
    private void updatePortalCast() {
        if (portalCastLeft <= 0) {
            return;
        }
        if (player.isDead()) {
            portalCastLeft = 0;
            return;
        }
        if (player.canAct() && portalCastLeft > 1) {
            playCastAnimation();
        }
        if (--portalCastLeft == 0) {
            openPortal();
        }
    }

    private void openPortal() {
        Item scroll = castScroll != null && isInBag(castScroll) ? castScroll : findPortalScroll();
        castScroll = null;
        if (scroll == null) {
            System.out.println("Portal cast ended with no Portal Scroll left in the bag: no portal");
            return;
        }
        scroll.setStackSize(scroll.getStackSize() - 1);
        if (scroll.getStackSize() == 0) {
            player.getInventory().remove(scroll);
        }
        double angle = Math.atan2(castAimY, castAimX);
        double[] spot = openGroundNear(player.getFeetX() + Math.cos(angle) * PORTAL_DISTANCE,
                player.getFeetY() + Math.sin(angle) * PORTAL_DISTANCE, PORTAL_ROOM);
        AreaDefinition town = graph.parentTownOf(area);
        TownPortal portal = TownPortal.openPair(instance, spot[0], spot[1], town.getId(), player.getName());
        cache.openPortal(portal);
        portals = cache.portalsIn(instance);
        System.out.printf(java.util.Locale.ROOT, "Portal opened in %s at (%.0f, %.0f), %.0f px from the player, to %s;"
                        + " %d Portal Scrolls left%n", area.getId(), spot[0], spot[1],
                Math.hypot(spot[0] - player.getFeetX(), spot[1] - player.getFeetY()), town.getId(), countPortalScrolls());
    }

    private boolean isInBag(Item item) {
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            if (placed.item() == item) {
                return item.getStackSize() > 0;
            }
        }
        return false;
    }

    private Item findPortalScroll() {
        for (Inventory.Placed placed : player.getInventory().getItems()) {
            if (placed.item().getBase() == ItemBase.PORTAL_SCROLL && placed.item().getStackSize() > 0) {
                return placed.item();
            }
        }
        return null;
    }

    public int countPortalScrolls() {
        return player.getInventory().count(ItemBase.PORTAL_SCROLL);
    }

    public boolean isCastingPortal() {
        return portalCastLeft > 0;
    }

    // How far the Portal cast has gone (0 to 1), or 0 with none running.
    public double getPortalCastProgress() {
        return portalCastLeft <= 0 ? 0 : 1 - (double) portalCastLeft / portalCastUpdates;
    }

    public int getPortalCastUpdates() {
        return portalCastUpdates;
    }

    // The refusal's line now shown (or null), and why the last cast was refused (null: it started).
    public String getPortalMessage() {
        return portalMessage;
    }

    public String getLastPortalRefusal() {
        return lastPortalRefusal;
    }

    // The player's portals standing in this zone.
    public List<TownPortal> getPortals() {
        return portals;
    }

    // The portal under a screen point (the front one), or null; none over a window.
    public TownPortal portalAt(int screenX, int screenY) {
        if (portals.isEmpty() || isOverWindow(screenX, screenY)) {
            return null;
        }
        double x = camera.toWorldX(screenX);
        double y = camera.toWorldY(screenY);
        TownPortal found = null;
        for (TownPortal portal : portals) {
            if (portal.isUnder(x, y) && (found == null || portal.getDepth() > found.getDepth())) {
                found = portal;
            }
        }
        return found;
    }

    public TownPortal getPortalTarget() {
        return portalTarget;
    }

    // The label a portal shows on hover: the area it leads to.
    public String portalLabel(TownPortal portal) {
        return graph.contains(portal.getTargetAreaId()) ? graph.get(portal.getTargetAreaId()).getName()
                : portal.getTargetAreaId();
    }

    // The portal label last drawn, or null (capture scenarios).
    public String getLastPortalLabel() {
        return lastPortalLabel;
    }

    // A click on a portal walks the player up to it, as a click on an exit does.
    private void clickPortal(TownPortal portal) {
        portalTarget = portal;
        walkTo(portal.getFeetX(), portal.getFeetY());
        route = null;
    }

    // Walking to a clicked portal: close enough, the game takes the player through. A walk that
    // ended short, or a portal that closed meanwhile, forgets it.
    private void updatePortalTarget() {
        if (portalTarget == null) {
            return;
        }
        if (player.isDead() || !portalTarget.isIn(instance)) {
            portalTarget = null;
            return;
        }
        if (Math.hypot(portalTarget.getFeetX() - player.getFeetX(), portalTarget.getFeetY() - player.getFeetY())
                <= PORTAL_ENTER_REACH) {
            portalRequest = portalTarget;
            portalTarget = null;
            hasTarget = false;
            route = null;
            player.stop();
            System.out.println("Through the portal in " + area.getId() + " to " + portalRequest.getTargetAreaId());
        } else if (!hasTarget && !isCastingPortal()) {
            portalTarget = null;
        }
    }

    // Once a second the cache drops what expired (a portal in a dropped area closes with its
    // twin here), then the portals of this zone are found again; their pulse moves on.
    private void updatePortals() {
        if (--expiryCheckIn <= 0) {
            expiryCheckIn = EXPIRY_CHECK_UPDATES;
            cache.dropExpired();
        }
        portals = cache.portalsIn(instance);
        for (TownPortal portal : portals) {
            portal.update();
        }
        if (portalMessageLeft > 0 && --portalMessageLeft == 0) {
            portalMessage = null;
        }
    }

    // The area an exit sent the player to, once (the game travels there), or null.
    public String takeTravelRequest() {
        String request = travelRequest;
        travelRequest = null;
        return request;
    }

    public AreaDefinition getArea() {
        return area;
    }

    // The exit under a screen point (on its tiles or within EXIT_HOVER_REACH of them), or
    // null; none over a window.
    public ZoneMap.Exit exitAt(int screenX, int screenY) {
        if (isOverWindow(screenX, screenY)) {
            return null;
        }
        return map.exitNear(camera.toWorldX(screenX), camera.toWorldY(screenY), EXIT_HOVER_REACH);
    }

    // The exit's label: the name of the area behind it (from the area file), and "(not built
    // yet)" when that area has no map.
    public String exitLabel(ZoneMap.Exit exit) {
        String target = exit.getTarget();
        if (target == null || !graph.contains(target)) {
            return NOT_BUILT;
        }
        AreaDefinition behind = graph.get(target);
        return behind.hasMap() ? behind.getName() : behind.getName() + " " + NOT_BUILT;
    }

    // Why an exit can't be used now ("no map", "no return", "locked: <flag>"), or null when open.
    public String exitClosedReason(ZoneMap.Exit exit) {
        String target = exit.getTarget();
        if (target == null || !graph.contains(target) || !graph.get(target).hasMap()) {
            return "no map";
        }
        if (exit.isNoReturn()) {
            return "no return";
        }
        if (!isLockOpen(exit)) {
            return "locked: " + exit.getLock();
        }
        return null;
    }

    // "true", or "false (why)", for the notes.
    public String describeExitOpen(ZoneMap.Exit exit) {
        String closed = exitClosedReason(exit);
        return closed == null ? "true" : "false (" + closed + ")";
    }

    private boolean isLockOpen(ZoneMap.Exit exit) {
        return exit.getLock() == null || questFlags.has(exit.getLock());
    }

    // The line a click on a closed exit shows.
    private static String closedLineFor(String reason) {
        if (reason.startsWith("locked")) {
            return GATE_CLOSED;
        }
        return reason.equals("no return") ? NO_RETURN : NOT_BUILT;
    }

    // A click on an exit: an open one walks the player to its tile nearest the click; a closed
    // one leaves him where he is and says why.
    private void clickExit(ZoneMap.Exit exit, int screenX, int screenY) {
        String closed = exitClosedReason(exit);
        if (closed != null) {
            hasTarget = false;
            route = null;
            player.stop();
            closedLine = closedLineFor(closed);
            closedLineLeft = CLOSED_LINE_UPDATES;
            System.out.println("Exit to " + exitLabel(exit) + " closed (" + closed + "): \"" + closedLine + "\"");
            return;
        }
        exitTarget = exit;
        double[] tile = map.nearestTileCentre(exit, camera.toWorldX(screenX), camera.toWorldY(screenY));
        walkTo(tile[0], tile[1]);
        route = null;
    }

    // Walking to a clicked exit: on one of its tiles, the game is asked to travel. Standing
    // on an exit without having clicked it loads nothing. A walk that ended short forgets it.
    private void updateExitTarget() {
        if (exitTarget == null) {
            return;
        }
        if (player.isDead() || exitClosedReason(exitTarget) != null) {
            exitTarget = null;
            return;
        }
        if (map.exitAtPoint(player.getFeetX(), player.getFeetY()) == exitTarget) {
            travelRequest = exitTarget.getTarget();
            exitTarget = null;
            hasTarget = false;
            route = null;
            player.stop();
        } else if (!hasTarget) {
            exitTarget = null;
        }
    }

    // A lock opening (Hillock's death opens the Strand's gate) shows its line, and the timers.
    private void updateExitLocks() {
        List<ZoneMap.Exit> exits = map.getExits();
        for (int i = 0; i < exits.size(); i++) {
            boolean open = isLockOpen(exits.get(i));
            if (open && !exitWasOpen[i] && exits.get(i).getOpenLine() != null) {
                openLine = exits.get(i).getOpenLine();
                openLineLeft = OPEN_LINE_UPDATES;
                System.out.println("Exit to " + exitLabel(exits.get(i)) + " opened: \"" + openLine
                        + "\" (W:Hillock, unverified: not in T:npctextaudio)");
            }
            exitWasOpen[i] = open;
        }
        if (closedLineLeft > 0 && --closedLineLeft == 0) {
            closedLine = null;
        }
        if (openLineLeft > 0 && --openLineLeft == 0) {
            openLine = null;
        }
    }

    // The exit a click is walking to, or null (capture scenarios).
    public ZoneMap.Exit getExitTarget() {
        return exitTarget;
    }

    // The exit label last drawn, or null (capture scenarios).
    public String getLastExitLabel() {
        return lastExitLabel;
    }

    // The closed-exit line and the opened lock's line now shown, or null.
    public String getClosedLine() {
        return closedLine;
    }

    public String getOpenLine() {
        return openLine;
    }

    // The quest journal: the world panel's lower part since D08 (the same panel).
    public QuestJournalPanel getJournalPanel() {
        return worldPanel;
    }

    public WorldPanel getWorldPanel() {
        return worldPanel;
    }

    public CharacterPanel getCharacterPanel() {
        return characterPanel;
    }

    // The area a click on an activated waypoint's pin chose, once (the game travels there), or null.
    public String takeWaypointRequest() {
        String request = waypointRequest;
        waypointRequest = null;
        return request;
    }

    // As in PoE the player stays dead until a button of the death panel is used: no
    // automatic respawn. This only notices the moment of death.
    private void catchDeath() {
        if (player.isDead() && !wasDead) {
            onPlayerDeath();
        }
        wasDead = player.isDead();
    }

    // The moment the player dies: every living act boss of the zone heals to full (Hillock
    // keeps his sword if he has it), and the player stops wherever it was going.
    private void onPlayerDeath() {
        for (Monster monster : instance.getMonsters()) {
            if (monster.isUnique() && !monster.isDead()) {
                monster.healOnPlayerDeath();
            }
        }
        hasTarget = false;
        pickingUp = null;
        attackTarget = null;
        route = null;
        // The player's totems fall with the player, and her Holy Armaments fade away; thrown weapons in flight vanish.
        player.removeTotems();
        combat.removeArmaments();
        thrownWeapons.clear();
        // Their effect stops with them (spec 112); what it spawned fades out.
        effects.endThrowFlights();
        talkTarget = null;
        containerTarget = null;
        portalTarget = null;
        talkPanel.close();
        vendorPanel.close();
        buyPanel.close();
        stashPanel.close();
        // The death panel takes every click from now on.
        escapeMenu.close();
    }

    // "Resurrect at Checkpoint": back at the checkpoint with full life and mana; flasks keep
    // their charges, no experience is lost (Acts 1 to 5), the monsters stay where they are.
    // The checkpoint is where the player came into the zone (the map's spawn tile).
    // TODO: the boss door (Hillock's) becomes a checkpoint once it exists.
    public void resurrectAtCheckpoint() {
        if (!player.isDead()) {
            return;
        }
        player.respawn(map.getSpawnX(), map.getSpawnY());
        wasDead = false;
        hasTarget = false;
        attackTarget = null;
        route = null;
        camera.centerOn(player.getFeetX(), player.getFeetY());
        // A jump across the zone, like a loading screen: the ground there is painted now.
        terrain.prepareAround(player.getFeetX(), player.getFeetY());
        instance.getExplored().revealAround(player.getFeetX(), player.getFeetY());
    }

    public DeathPanel getDeathPanel() {
        return deathPanel;
    }

    // While the player is dead a new left click goes to the death panel only: it never
    // moves the player or attacks (the click is kept until the button is released).
    private void clickWhileDead(int x, int y) {
        clickTaken = true;
        hasTarget = false;
        attackTarget = null;
        switch (deathPanel.buttonAt(x, y)) {
            case TOWN -> deathPanel.ignoreTownClick();
            case CHECKPOINT -> resurrectAtCheckpoint();
            default -> { }
        }
    }

    public AreaInstance getInstance() {
        return instance;
    }

    public Player getPlayer() {
        return player;
    }

    public Camera getCamera() {
        return camera;
    }

    // The objects drawn on the exits (test hook for the capture notes).
    public List<ExitArt> getExitArts() {
        return exitArts;
    }

    public long getExitArtNanos() {
        return exitArtNanos;
    }

    // Test hook: the camera held on a world point instead of following the player (null: follow
    // him again). Null in normal play.
    public void holdCameraOn(double[] point) {
        cameraFocus = point;
        if (point != null) {
            camera.centerOn(point[0], point[1]);
        }
    }

    // Where the player is walking to (world pixels), or null (capture scenarios).
    public java.awt.geom.Point2D getWalkTarget() {
        return hasTarget ? new java.awt.geom.Point2D.Double(targetX, targetY) : null;
    }

    // True from a left press a window (or an item label, ...) used until the button is let go.
    public boolean isClickTaken() {
        return clickTaken;
    }

    public UiKitTestPanel getUiKitPanel() {
        return uiKitPanel;
    }

    // True if an open window covers a screen point: a click there is the window's, the
    // mouse there points at no monster or ground item.
    public boolean isOverWindow(int x, int y) {
        return escapeMenu.contains(x, y) || talkPanel.contains(x, y) || worldPanel.contains(x, y) || uiKitPanel.contains(x, y)
                || keyBindingPanel.contains(x, y) || vendorPanel.contains(x, y) || buyPanel.contains(x, y)
                || stashPanel.contains(x, y)
                || inventoryPanel.contains(x, y) || characterPanel.contains(x, y);
    }

    public NpcTalkPanel getTalkPanel() {
        return talkPanel;
    }

    public List<Npc> getNpcs() {
        return npcs;
    }

    // The map's waypoint in world px (x, y), or null where it has none (test hook).
    public double[] getWaypointSpot() {
        return Double.isNaN(waypointX) ? null : new double[]{waypointX, waypointY};
    }

    public List<Engine.StaticActor> getFigures() {
        return figures;
    }

    // The NPC a click is walking the player to, or null.
    public Npc getTalkTarget() {
        return talkTarget;
    }

    // The NPC under a screen point (its feet, body or label), or null; none over a window.
    public Npc npcAt(int screenX, int screenY) {
        if (isOverWindow(screenX, screenY)) {
            return null;
        }
        double x = camera.toWorldX(screenX);
        double y = camera.toWorldY(screenY);
        Npc found = null;
        for (Npc npc : npcs) {
            if (npc.isUnder(x, y) && (found == null || npc.getDepth() > found.getDepth())) {
                found = npc;
            }
        }
        return found;
    }

    // Distance from the player's feet to an NPC's (world pixels).
    public double distanceTo(Npc npc) {
        return Math.hypot(npc.getFeetX() - player.getFeetX(), npc.getFeetY() - player.getFeetY());
    }

    // A capture scenario's NPCs for this zone (call before load).
    public void addTestNpcs(String list) {
        testNpcs = list == null ? "" : list.trim();
    }

    // The instance's NPCs, made the first time a zone is built on it (makeNpcs); a zone built
    // again on a kept instance finds the same ones. The Dying Exile lies dead if he died before.
    private void placeNpcs() {
        instance.placeNpcs(this::makeNpcs);
        npcs = instance.getNpcs();
        for (Npc npc : npcs) {
            if (instance.getExileScene().isExile(npc)) {
                instance.getExileScene().attach(npc);
            }
        }
    }

    // The map settings' NPCs, each moved to the nearest open ground around its spot (with room
    // for the body) and loaded (on the loading thread):
    // - "npcs": id@dx,dy[@lying];... from the spawn, world pixels; "@lying" draws it lying down;
    // - "npc.<name>=x,y": a mark at absolute world pixels (Lioneye's Watch: npc.nessa ...), the
    //   NPC whose game id (T:npcs Id) ends in that name, e.g. Metadata/NPC/Act1/Nessa.
    private List<Npc> makeNpcs() {
        List<Npc> made = new java.util.ArrayList<>();
        String list = map.getSettings().getProperty("npcs", "").trim();
        if (!testNpcs.isEmpty()) {
            list = list.isEmpty() ? testNpcs : list + ";" + testNpcs;
        }
        for (String entry : list.isEmpty() ? new String[0] : list.split(";")) {
            String[] parts = entry.trim().split("@");
            String[] offset = parts[1].split(",");
            double x = map.getSpawnX() + Double.parseDouble(offset[0].trim());
            double y = map.getSpawnY() + Double.parseDouble(offset[1].trim());
            boolean lying = parts.length > 2 && parts[2].trim().equals("lying");
            double[] spot = openGroundNear(x, y);
            Npc npc = new Npc(parts[0].trim(), spot[0], spot[1], lying);
            npc.load();
            made.add(npc);
        }
        // Sorted, so the NPCs are always made in the same order.
        List<String> keys = new java.util.ArrayList<>(map.getSettings().stringPropertyNames());
        java.util.Collections.sort(keys);
        for (String key : keys) {
            if (!key.startsWith(NPC_MARK)) {
                continue;
            }
            String name = key.substring(NPC_MARK.length());
            String id = npcIdNamed(name);
            if (id == null) {
                System.out.println("Map " + map.getName() + ": " + key + " ignored, the game has no NPC named " + name);
                continue;
            }
            String[] mark = map.getSettings().getProperty(key).split(",");
            double x = Double.parseDouble(mark[0].trim());
            double y = Double.parseDouble(mark[1].trim());
            double[] spot = openGroundNear(x, y);
            Npc npc = new Npc(id, spot[0], spot[1]);
            npc.load();
            made.add(npc);
            System.out.printf(java.util.Locale.ROOT, "NPC %s (%s) placed at (%.0f, %.0f) from the mark %s (%.0f, %.0f):"
                    + " moved %.0f px to open ground%n", npc.getName(), id, spot[0], spot[1], key, x, y,
                    Math.hypot(spot[0] - x, spot[1] - y));
        }
        return made;
    }

    // The game's id of the NPC whose id ends in "/<name>" (any case), or null.
    private static String npcIdNamed(String name) {
        for (String id : NpcTalk.get().npcIds()) {
            if (id.substring(id.lastIndexOf('/') + 1).equalsIgnoreCase(name)) {
                return id;
            }
        }
        return null;
    }

    // The Dying Exile of this zone, or null.
    public Npc exileNpc() {
        for (Npc npc : npcs) {
            if (instance.getExileScene().isExile(npc)) {
                return npc;
            }
        }
        return null;
    }

    public DyingExileScene getExileScene() {
        return instance.getExileScene();
    }

    // The open ground nearest a point (rings of growing size), or the point itself.
    private double[] openGroundNear(double x, double y) {
        return openGroundNear(x, y, BODY_RADIUS * 2);
    }

    // The same, with this much room all around.
    private double[] openGroundNear(double x, double y, double room) {
        for (int distance = 0; distance <= NPC_PLACE_SEARCH; distance += 16) {
            int steps = Math.max(1, distance / 8);
            for (int step = 0; step < steps; step++) {
                double angle = Math.PI * 2 * step / steps;
                double px = x + Math.cos(angle) * distance;
                double py = y + Math.sin(angle) * distance;
                if (ground.canStandAt(px, py, room)) {
                    return new double[]{px, py};
                }
            }
        }
        return new double[]{x, y};
    }

    // The instance's barrels (the map's barrel sprites) and chests (its settings: "chests":
    // id@share;... where share is how far along the way from the spawn to the exit it lies).
    private List<Container> makeContainers() {
        List<Container> made = new java.util.ArrayList<>();
        for (ZoneObjects.BarrelSpot spot : objects.getBarrelSpots()) {
            made.add(spot.build());
        }
        // A town's stash chest at its map mark ("stash=x,y", world pixels); no other area has one.
        String mark = map.getSettings().getProperty("stash", "").trim();
        if (area.isTown() && !mark.isEmpty()) {
            String[] parts = mark.split(",");
            Container chest = Container.stash((int) Math.round(Double.parseDouble(parts[0].trim())),
                    (int) Math.round(Double.parseDouble(parts[1].trim())), map.getAmbient());
            made.add(chest);
            System.out.println("Stash placed at the mark stash=" + mark + " (" + chest.getGroundX() + ", "
                    + chest.getGroundY() + ")");
        }
        // The waypoint stone at the map's mark ("waypoint=x,y", world pixels), in any area whose
        // map has one (the same spot as the overlay map's icon).
        if (!Double.isNaN(waypointX)) {
            WaypointObject waypoint = WaypointObject.at((int) Math.round(waypointX), (int) Math.round(waypointY),
                    map.getAmbient());
            made.add(waypoint);
            System.out.println("Waypoint placed at the mark waypoint=" + Math.round(waypointX) + ","
                    + Math.round(waypointY) + " (" + waypoint.getGroundX() + ", " + waypoint.getGroundY() + ")");
        }
        String list = map.getSettings().getProperty("chests", "").trim();
        if (list.isEmpty()) {
            return made;
        }
        List<double[]> route = routeToExit();
        loadRoute = List.copyOf(route);
        for (String entry : list.split(";")) {
            String[] parts = entry.trim().split("@");
            double[] along = pointAlong(route, Double.parseDouble(parts[1].trim()));
            double[] spot = openGroundNear(along[0], along[1], CHEST_ROOM);
            Container chest = Container.chest(parts[0].trim(), (int) Math.round(spot[0]), (int) Math.round(spot[1]),
                    map.getAmbient(), player.getCharacterClass());
            System.out.println(chest.getName() + " (" + chest.getId() + ") placed at (" + chest.getGroundX() + ", "
                    + chest.getGroundY() + "), " + String.format(java.util.Locale.ROOT, "%.2f",
                    shareAlong(route, spot[0], spot[1])) + " of the way from the spawn to the exit");
            made.add(chest);
        }
        return made;
    }

    // The way from the spawn to the exit found under the loading screen to place the chests
    // (capture scenarios walk it without a long search during play), or null if none was.
    public List<double[]> getLoadRoute() {
        return loadRoute;
    }

    // The way from the spawn to the exit over walkable ground: points from the spawn on, or
    // the spawn alone when the map has no exit.
    public List<double[]> routeToExit() {
        List<double[]> route = new java.util.ArrayList<>();
        route.add(new double[]{map.getSpawnX(), map.getSpawnY()});
        if (map.hasExit()) {
            route.addAll(pathFinder.find(map.getSpawnX(), map.getSpawnY(), map.getExitX(), map.getExitY(),
                    ROUTE_SEARCH_CELLS));
        }
        return route;
    }

    static double length(List<double[]> route) {
        double total = 0;
        for (int i = 1; i < route.size(); i++) {
            total += Math.hypot(route.get(i)[0] - route.get(i - 1)[0], route.get(i)[1] - route.get(i - 1)[1]);
        }
        return total;
    }

    // The point that far along a route (share 0: its start, 1: its end).
    public static double[] pointAlong(List<double[]> route, double share) {
        double left = length(route) * share;
        for (int i = 1; i < route.size(); i++) {
            double[] a = route.get(i - 1);
            double[] b = route.get(i);
            double piece = Math.hypot(b[0] - a[0], b[1] - a[1]);
            if (left <= piece && piece > 0) {
                return new double[]{a[0] + (b[0] - a[0]) * left / piece, a[1] + (b[1] - a[1]) * left / piece};
            }
            left -= piece;
        }
        return route.get(route.size() - 1).clone();
    }

    // How far along a route a point lies (0 to 1): where the nearest point of the route is.
    public static double shareAlong(List<double[]> route, double x, double y) {
        double total = length(route);
        if (total == 0) {
            return 0;
        }
        double best = Double.MAX_VALUE;
        double bestAlong = 0;
        double before = 0;
        for (int i = 1; i < route.size(); i++) {
            double[] a = route.get(i - 1);
            double[] b = route.get(i);
            double piece = Math.hypot(b[0] - a[0], b[1] - a[1]);
            double t = piece == 0 ? 0 : Math.max(0, Math.min(1,
                    ((x - a[0]) * (b[0] - a[0]) + (y - a[1]) * (b[1] - a[1])) / (piece * piece)));
            double distance = Math.hypot(a[0] + (b[0] - a[0]) * t - x, a[1] + (b[1] - a[1]) * t - y);
            if (distance < best) {
                best = distance;
                bestAlong = before + piece * t;
            }
            before += piece;
        }
        return bestAlong / total;
    }

    // The standing barrel or closed chest under a screen point (the front-most), or null;
    // none over a window.
    public Container containerAt(int screenX, int screenY) {
        if (isOverWindow(screenX, screenY)) {
            return null;
        }
        double x = camera.toWorldX(screenX);
        double y = camera.toWorldY(screenY);
        Container found = null;
        for (Container container : instance.getContainers()) {
            if (container.isUnder(x, y) && (found == null || container.getDepth() > found.getDepth())) {
                found = container;
            }
        }
        return found;
    }

    // The barrel or chest a click is walking the player to, or null.
    public Container getContainerTarget() {
        return containerTarget;
    }

    public int getBarrelsBroken() {
        return barrelsBroken;
    }

    // Walking to a clicked barrel or chest: in reach, a barrel is attacked (a plain swing at
    // it), a chest opened. A walk that ended short of it forgets it.
    private void updateContainerTarget() {
        if (containerTarget == null) {
            return;
        }
        Container target = containerTarget;
        if (!target.isClickable() || player.isDead()) {
            containerTarget = null;
            return;
        }
        double distance = target.edgeDistance(player.getFeetX(), player.getFeetY());
        double reach = target.getKind() == Container.Kind.BARREL ? player.getReach()
                : target.getKind() == Container.Kind.WAYPOINT ? WAYPOINT_USE_RANGE : CHEST_OPEN_RANGE;
        if (distance <= reach) {
            hasTarget = false;
            route = null;
            player.stop();
            if (target.getKind() == Container.Kind.WAYPOINT) {
                containerTarget = null;
                useWaypoint(target);
            } else if (target.getKind() == Container.Kind.STASH) {
                containerTarget = null;
                openStashWindow(target);
            } else if (target.getKind() == Container.Kind.CHEST) {
                containerTarget = null;
                openChest(target);
            } else if (player.canAct()) {
                containerTarget = null;
                aimX = target.getFootX() - player.getFeetX();
                aimY = target.getFootY() - player.getFeetY();
                player.face(Facing.fromVector(aimX, aimY));
                combat.swing();
            }
        } else if (!hasTarget) {
            containerTarget = null;
        }
    }

    // Opens a closed chest where it stands: its items fall in front of it, spread side by side.
    public void openChest(Container chest) {
        if (!chest.open()) {
            return;
        }
        // The chest's "open" animation plays its sound at time 0 (CopperChestEpic3.ao SoundEvents:
        // Chests/CopperChests/Copper_Typeone_$(#).ogg, sfx.txt chest_open).
        SoundEffects.fire("chest_open", chest.getFootX(), chest.getFootY());
        List<Item> items = chest.rollDrops(itemGenerator, damageRandom);
        // Clear of the chest's front, so its label doesn't cover the chest and the player can
        // walk up to it.
        // The Large Chest's model reaches 48 px below its ground point and a label stands 34 px
        // above its item, so the item goes as far out as the reach allows (78 of 80 px).
        double front = Math.min(chest.getFrontY() - chest.getFootY() + 46, CHEST_DROP_REACH - 2);
        for (int i = 0; i < items.size(); i++) {
            double offset = (i - (items.size() - 1) / 2.0) * 60;
            instance.addGroundItem(new GroundItem(items.get(i), chest.getFootX() + offset, chest.getFootY() + front));
        }
        System.out.println(chest.getName() + " opened: dropped " + describe(items));
    }

    // A hit on a standing barrel, from the player's swing, skill or projectile: it breaks and
    // may let one item fall where it stood.
    private void hitContainer(Container container, Damage hit) {
        if (!container.takeHit(hit.total())) {
            return;
        }
        barrelsBroken++;
        List<Item> items = container.rollDrops(itemGenerator, damageRandom);
        for (Item item : items) {
            instance.addGroundItem(new GroundItem(item, container.getFootX(), container.getFootY()));
        }
        System.out.println(container.getName() + " broken at (" + container.getGroundX() + ", " + container.getGroundY()
                + "): dropped " + describe(items) + " (" + Math.round(Container.BARREL_DROP_CHANCE * 100) + "% chance)");
    }

    // A hit on a barrel from outside the player's swing (capture scenarios), through the same
    // path as the player's hits.
    public void strike(Container container, Damage hit) {
        hitContainer(container, hit);
    }

    private static String describe(List<Item> items) {
        if (items.isEmpty()) {
            return "nothing";
        }
        StringBuilder names = new StringBuilder();
        for (Item item : items) {
            names.append(names.length() == 0 ? "" : ", ").append(item.getName());
        }
        return names.toString();
    }

    // The standing barrels a blow in this direction reaches (their edge within reach, in front);
    // a single target strike breaks only the nearest.
    void hitBarrelsInFront(double reach, double aimX, double aimY, Damage hit, boolean onlyNearest) {
        double aimLength = Math.hypot(aimX, aimY);
        Container nearest = null;
        for (Container container : instance.getContainers()) {
            if (container.getKind() != Container.Kind.BARREL || !container.isSolid()) {
                continue;
            }
            double dx = container.getFootX() - player.getFeetX();
            double dy = container.getFootY() - player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0 || (dx * aimX + dy * aimY) / (distance * aimLength) > 0.3;
            double edge = container.edgeDistance(player.getFeetX(), player.getFeetY());
            if (!inFront || edge > reach) {
                continue;
            }
            if (!onlyNearest) {
                hitContainer(container, hit);
            } else if (nearest == null || edge < nearest.edgeDistance(player.getFeetX(), player.getFeetY())) {
                nearest = container;
            }
        }
        if (nearest != null) {
            hitContainer(nearest, hit);
        }
    }

    // Opens an NPC's talk window, the player stopped where it stands. The Dying Exile has no
    // option list: his scene opens the speech for the player's hands at once.
    private void startTalk(Npc npc) {
        talkTarget = null;
        hasTarget = false;
        route = null;
        player.stop();
        if (!npc.isClickable()) {
            return;
        }
        if (instance.getExileScene().isExile(npc)) {
            instance.getExileScene().talk(npc, player, talkPanel);
        } else {
            talkPanel.open(npc);
        }
    }

    // Walking to a clicked NPC: the window opens once the player is in talk range; a walk
    // that ended (given up, or another click) forgets the NPC. An open window closes when the
    // player is too far from its NPC.
    private void updateTalk() {
        if (talkTarget != null && !talkTarget.isClickable()) {
            // He died on the way (the Dying Exile).
            talkTarget = null;
        }
        if (talkTarget != null) {
            if (distanceTo(talkTarget) <= TALK_RANGE) {
                startTalk(talkTarget);
            } else if (!hasTarget) {
                talkTarget = null;
            }
        }
        // (A reward window opened with no NPC, by the scenarios' hook, has none to walk from.)
        if (talkPanel.isOpen() && talkPanel.getNpc() != null && distanceTo(talkPanel.getNpc()) > TALK_CLOSE_DISTANCE) {
            talkPanel.close();
        }
        if (vendorPanel.isOpen() && vendorPanel.getVendor() != null
                && distanceTo(vendorPanel.getVendor()) > TALK_CLOSE_DISTANCE) {
            vendorPanel.close();
        }
        if (buyPanel.isOpen() && buyPanel.getVendor() != null && distanceTo(buyPanel.getVendor()) > TALK_CLOSE_DISTANCE) {
            buyPanel.close();
        }
        // The stash window too, from its chest (the same 400 px).
        Container chest = stashPanel.getChest();
        if (stashPanel.isOpen() && chest != null && Math.hypot(chest.getFootX() - player.getFeetX(),
                chest.getFootY() - player.getFeetY()) > TALK_CLOSE_DISTANCE) {
            stashPanel.close();
        }
    }

    // Sends the player walking to a world point, as a click there does (capture scenarios).
    public void walkTo(double x, double y) {
        targetX = x;
        targetY = y;
        hasTarget = true;
        bestDistance = Double.MAX_VALUE;
        updatesWithoutProgress = 0;
    }

    // True if the player's body fits at a world point (no wall, no standing object): capture
    // scenarios look for open ground with it.
    public boolean isOpenGround(double x, double y) {
        return ground.canStandAt(x, y, BODY_RADIUS);
    }

    // Test hook: how far from (toX, toY) the player's route from (fromX, fromY) ends (the same
    // search a click makes), in pixels; 0 when it reaches the point.
    public double routeShortfall(double fromX, double fromY, double toX, double toY) {
        List<double[]> path = pathFinder.find(fromX, fromY, toX, toY, PLAYER_SEARCH_CELLS);
        double[] end = path.isEmpty() ? new double[]{fromX, fromY} : path.get(path.size() - 1);
        return Math.hypot(end[0] - toX, end[1] - toY);
    }

    // Test hook: the player's route from one world point to another (the same search a click
    // makes), its points after the start; capture scenarios walk it with the held button.
    public List<double[]> routeBetween(double fromX, double fromY, double toX, double toY) {
        return pathFinder.find(fromX, fromY, toX, toY, PLAYER_SEARCH_CELLS);
    }

    public KeyBindingPanel getKeyBindingPanel() {
        return keyBindingPanel;
    }

    public boolean isInventoryOpen() {
        return inventoryPanel.isOpen();
    }

    // The inventory's left edge on screen (capture scenarios click inside it).
    public int getInventoryLeft() {
        return inventoryPanel.getLeft();
    }

    public boolean isCharacterOpen() {
        return characterPanel.isOpen();
    }

    public boolean isTreeOpen() {
        return treeScreen.isOpen();
    }

    public PassiveTreeScreen getTreeScreen() {
        return treeScreen;
    }

    // A new Escape press, as in PoE 1: it stops a currency orb in use, else closes one open
    // panel (the topmost kind first, the inventory last), else opens the menu. It never quits
    // the game. Returns true if it closed something, false if it opened the menu or did
    // nothing (the player is dead: the death panel stays, alone).
    public boolean takeEscape() {
        if (player.isDead()) {
            return false;
        }
        // Escape stops using a currency orb first (nothing is spent).
        if (inventoryPanel.isUsing()) {
            inventoryPanel.stopUsing();
            return true;
        }
        if (escapeMenu.isOpen()) {
            escapeMenu.close();
            return true;
        }
        // The sell window and the inventory beside it close together.
        if (vendorPanel.isOpen()) {
            vendorPanel.close();
            return true;
        }
        if (buyPanel.isOpen()) {
            buyPanel.close();
            return true;
        }
        // The stash window too, with the inventory.
        if (stashPanel.isOpen()) {
            stashPanel.close();
            return true;
        }
        // The talk window closes whole: the speech and the list in one press.
        if (talkPanel.isOpen()) {
            talkPanel.close();
            return true;
        }
        if (keyBindingPanel.isOpen()) {
            keyBindingPanel.close();
            return true;
        }
        if (worldPanel.isOpen()) {
            worldPanel.close();
            return true;
        }
        if (uiKitPanel.isOpen()) {
            uiKitPanel.close();
            return true;
        }
        if (treeScreen.isOpen()) {
            treeScreen.toggle();
            return true;
        }
        if (characterPanel.isOpen()) {
            characterPanel.close();
            return true;
        }
        if (inventoryPanel.isOpen()) {
            inventoryPanel.toggle();
            return true;
        }
        escapeMenu.open();
        return false;
    }

    public EscapeMenu getEscapeMenu() {
        return escapeMenu;
    }

    // True once after the menu's Exit Game was clicked (the game then stops).
    public boolean takeExitRequest() {
        return escapeMenu.takeExitRequest();
    }

    // True once after the menu's Exit to Character Selection was clicked.
    public boolean takeCharacterSelectionRequest() {
        return escapeMenu.takeCharacterSelectionRequest();
    }

    // Zones made since the game started, and zones loaded and not unloaded yet (test hooks:
    // the title screen runs with no zone).
    public static int getZonesMade() {
        return ZONES_MADE.get();
    }

    public static int getZonesAlive() {
        return ZONES_ALIVE.get();
    }

    // Monster updates of every zone since the game started (test hook).
    public static long getMonsterUpdates() {
        return monsterUpdates;
    }

    // Updates of this zone since it was loaded.
    public int getUpdateCount() {
        return updateCount;
    }

    // A hit on a monster from outside the player's swing (capture scenarios), through the
    // same path as the player's hits: a kill gives experience and drops items.
    public void strike(Monster monster, Damage hit) {
        combat.damage(monster, hit);
    }

    // Loads a monster added after the zone was made (capture scenarios) with the zone's light.
    public void prepare(Monster monster) {
        monster.load(map.getAmbient());
    }

    // C opens or closes the character screen, I the inventory; H hurts the player (to
    // test the life globe); T adds a random item to the bag (to test the inventory);
    // O opens or closes the key binding screen, U the world panel, Y the UI kit's test
    // panel. wheel: notches
    // turned since the last update.
    private void updateKeys(int wheel) {
        keyBindingPanel.update();
        boolean keyBindingPressed = gamePad.isKeyBindingPressed();
        if (keyBindingPressed && !keyBindingWasPressed) {
            keyBindingPanel.toggle();
        }
        keyBindingWasPressed = keyBindingPressed;
        boolean uiKitPressed = gamePad.isUiKitPressed();
        if (uiKitPressed && !uiKitWasPressed) {
            uiKitPanel.toggle();
        }
        uiKitWasPressed = uiKitPressed;
        boolean journalPressed = gamePad.isJournalPressed();
        if (journalPressed && !journalWasPressed) {
            worldPanel.toggle();
            if (worldPanel.isOpen()) {
                closeBesideWorldPanel();
            }
        }
        journalWasPressed = journalPressed;
        boolean questTrackerPressed = gamePad.isQuestTrackerPressed();
        if (questTrackerPressed && !questTrackerWasPressed) {
            questTracker.toggle();
        }
        questTrackerWasPressed = questTrackerPressed;
        boolean menuPressed = gamePad.isCharacterMenuPressed();
        if (menuPressed && !menuWasPressed) {
            characterPanel.toggle();
            // As in the game, opening a panel closes the talk window; the world panel, docked
            // to the same left edge, gives its place.
            if (characterPanel.isOpen()) {
                talkPanel.close();
                worldPanel.close();
                stashPanel.closeAlone();
            }
        }
        menuWasPressed = menuPressed;
        boolean hurtPressed = gamePad.isFlinchPressed();
        if (hurtPressed && !hurtWasPressed) {
            // Test key: a fifth of the life, and the flinch it showed before stun was
            // rolled (a 20% hit can no longer stun by itself, see Defences.stunChance).
            player.takeDamage(player.getMaximumLife() * 0.2);
            if (!player.isDead()) {
                player.flinch();
            }
        }
        hurtWasPressed = hurtPressed;
        boolean inventoryPressed = gamePad.isInventoryPressed();
        if (inventoryPressed && !inventoryWasPressed) {
            inventoryPanel.toggle();
            if (inventoryPanel.isOpen()) {
                talkPanel.close();
            }
        }
        inventoryWasPressed = inventoryPressed;
        boolean testItemPressed = gamePad.isTestItemPressed();
        if (testItemPressed && !testItemWasPressed) {
            player.getInventory().add(itemGenerator.random());
        }
        testItemWasPressed = testItemPressed;
        boolean testingKitPressed = gamePad.isTestingKitPressed();
        if (testingKitPressed && !testingKitWasPressed) {
            // Shift + J (testing): the scenarios' sample items into the stash instead.
            if (gamePad.isStandStillPressed()) {
                StartingKit.fillStash(stash);
            } else if (gamePad.isMoveItemPressed()) {
                // Ctrl + J (testing): one of every skill and support gem; what doesn't fit the bag
                // lands at the player's feet.
                for (Item gem : StartingKit.allGems()) {
                    if (!player.getInventory().add(gem)) {
                        dropAtFeet(gem);
                    }
                }
            } else {
                StartingKit.giveTesting(player);
            }
        }
        testingKitWasPressed = testingKitPressed;
        for (int i = 0; i < FLASK_SLOTS.length; i++) {
            boolean flaskPressed = gamePad.isFlaskPressed(i);
            if (flaskPressed && !flaskWasPressed[i]) {
                player.useFlask(FLASK_SLOTS[i]);
            }
            flaskWasPressed[i] = flaskPressed;
        }

        // A new left click goes to the open windows first (the inventory is drawn on top),
        // then drops the item on the cursor, then picks up a ground item; if any of
        // these uses it, the player doesn't walk until the button is released.
        boolean left = mouse.isLeftPressed();
        int mx = mouse.getX();
        int my = mouse.getY();
        // Shift + click on a stack in the bag takes one off it.
        inventoryPanel.setSplitKeyHeld(gamePad.isStandStillPressed());
        // Ctrl + click moves an item between the bag and an open sell window.
        vendorPanel.setMoveKeyHeld(gamePad.isMoveItemPressed());
        // Ctrl + click buys straight into the bag from the purchase window.
        buyPanel.setMoveKeyHeld(gamePad.isMoveItemPressed());
        // ... and between the bag and the open stash; Shift takes one off a stack there too.
        stashPanel.setMoveKeyHeld(gamePad.isMoveItemPressed());
        stashPanel.setSplitKeyHeld(gamePad.isStandStillPressed());
        if (left && !leftWasPressed && player.isDead()) {
            clickWhileDead(mx, my);
        } else if (left && !leftWasPressed) {
            // Every new click ends the old attack target: a window, an item label or the
            // ground takes it, or it picks a new monster below.
            attackTarget = null;
            // ... and the walk to an NPC (unless the click is on an NPC again, below), a barrel
            // or a chest.
            talkTarget = null;
            containerTarget = null;
            exitTarget = null;
            portalTarget = null;
            long now = System.currentTimeMillis();
            // The windows are asked from the top one down (the NPC talk window, the UI kit's
            // test panel, then the key binding screen); a click anywhere on an open window is
            // used up by it, even on its empty stone, so it never walks the player.
            // The sell window comes before the inventory: its Ctrl + click takes a bag item.
            // The escape menu is drawn over everything, so it is asked first; a click beside it
            // is a normal world click and leaves it open.
            clickTaken = escapeMenu.press(mx, my, now) || talkPanel.press(mx, my, now) || worldPanel.press(mx, my, now) || uiKitPanel.press(mx, my, now)
                    || keyBindingPanel.press(mx, my, now) || vendorPanel.press(mx, my, now) || buyPanel.press(mx, my, now)
                    || stashPanel.press(mx, my, now) || inventoryPanel.press(mx, my, now) || characterPanel.press(mx, my, now)
                    || isOverWindow(mx, my);
            // A pin of the world panel opened for travel: the game goes there.
            String waypoint = worldPanel.takeTravel();
            if (waypoint != null) {
                waypointRequest = waypoint;
            }
            if (!clickTaken && hud.isOverPointsButton(player, mx, my)) {
                treeScreen.toggle();
                clickTaken = true;
            }
            // A gem's "+" at the right edge: the gem levels up and the click never walks.
            Item gemToLevel = clickTaken ? null : hud.gemButtonAt(player, mx, my);
            if (gemToLevel != null) {
                player.levelUpGem(gemToLevel);
                clickTaken = true;
            }
            // A click on the world during a charge or a jump does nothing (it can't be steered or cut
            // short); the press stays spent until the button is let go.
            if (!clickTaken && player.isDashing()) {
                clickTaken = true;
                clicksDuringCharge++;
            }
            if (!clickTaken && inventoryPanel.getHeld() != null) {
                dropHeldItem();
                clickTaken = true;
            }
            // A click outside the windows while an orb is in use puts the orb away.
            if (!clickTaken && inventoryPanel.isUsing()) {
                inventoryPanel.stopUsing();
                clickTaken = true;
            }
            if (!clickTaken) {
                GroundItem item = groundLabels.labelAt(mx, my);
                pickingUp = item;
                if (item != null) {
                    targetX = item.x();
                    targetY = item.y();
                    hasTarget = true;
                    bestDistance = Double.MAX_VALUE;
                    clickTaken = true;
                }
            }
            // A click on an NPC walks up to it (or talks at once if it is near); the press is
            // spent on it, so it never also attacks or walks past it.
            Npc npc = clickTaken ? null : npcAt(mx, my);
            if (npc != null) {
                clickTaken = true;
                if (distanceTo(npc) <= TALK_RANGE) {
                    startTalk(npc);
                } else {
                    talkTarget = npc;
                    walkTo(npc.getFeetX(), npc.getFeetY());
                    route = null;
                }
            }
            // A click on a monster attacks it (with Shift held the click swings in place
            // instead, see updateClickAttack).
            Monster clicked = clickTaken || gamePad.isStandStillPressed() ? null : monsterUnder(mx, my, true);
            if (clicked != null) {
                attackTarget = clicked;
                swungAtTarget = false;
                hasTarget = false;
                route = null;
                bestDistance = Double.MAX_VALUE;
                updatesWithoutProgress = 0;
            }
            // A click on a standing barrel walks up to it and attacks it; on a closed chest,
            // walks up to it and opens it; on the waypoint, walks to its ring's edge and opens the
            // world panel (updateContainerTarget). The press is spent on it.
            Container container = clickTaken || clicked != null || gamePad.isStandStillPressed() ? null
                    : containerAt(mx, my);
            if (container != null) {
                clickTaken = true;
                containerTarget = container;
                walkTo(container.getFootX(), container.getFootY());
                route = null;
            }
            // A click on a town portal walks into it (updatePortalTarget); the press is spent on it.
            TownPortal portal = clickTaken || clicked != null || gamePad.isStandStillPressed() ? null : portalAt(mx, my);
            if (portal != null) {
                clickTaken = true;
                clickPortal(portal);
            }
            // A click on a zone exit walks to it (open) or says why not (closed); the press is
            // spent on it either way, so holding the button doesn't walk on.
            ZoneMap.Exit exit = clickTaken || clicked != null || gamePad.isStandStillPressed() ? null : exitAt(mx, my);
            if (exit != null) {
                clickTaken = true;
                clickExit(exit, mx, my);
            }
        } else if (!left) {
            clickTaken = false;
        }
        leftWasPressed = left;
        boolean right = mouse.isRightPressed();
        if (right && !rightWasPressed) {
            inventoryPanel.rightPress(mx, my);
        }
        rightWasPressed = right;
        inventoryPanel.drag(mx, my, left);
        // The "requirements not met" line's time.
        inventoryPanel.update();
        characterPanel.drag(mx, my, left);
        keyBindingPanel.drag(mx, my, left);
        // The menu's button looks and releases (Resume, Options and Exit Game act on release).
        escapeMenu.update(mx, my, left);
        // Its buttons' looks and releases, its list's thumb drag and wheel, its title bar drag.
        uiKitPanel.update(mx, my, left, wheel);
        // The world panel's quest list selection and refusal line; its content follows the flags.
        worldPanel.update(mx, my, left, wheel);
        // Its rows' and buttons' looks and releases, the speech's scrolling.
        talkPanel.update(mx, my, left, wheel);
        // The sell window's button and tab looks and releases. It goes with the inventory: the
        // inventory closed (I, its X) closes it too, giving the offered items back.
        vendorPanel.update(mx, my, left, wheel);
        if (vendorPanel.isOpen() && !inventoryPanel.isOpen()) {
            vendorPanel.close();
        }
        // The purchase window goes with the inventory the same way.
        buyPanel.update(mx, my, left, wheel);
        if (buyPanel.isOpen() && !inventoryPanel.isOpen()) {
            buyPanel.close();
        }
        // The stash window goes with the inventory the same way.
        stashPanel.update(mx, my, left, wheel);
        if (stashPanel.isOpen() && !inventoryPanel.isOpen()) {
            stashPanel.close();
        }
    }

    // The item on the cursor falls at the feet of the player.
    private void dropHeldItem() {
        dropAtFeet(inventoryPanel.takeHeld());
    }

    // The vendor's sell window docked left and the inventory open on the right; the panels
    // that share the left side close.
    private void openSellWindow(Npc vendor) {
        characterPanel.close();
        stashPanel.closeAlone();
        worldPanel.close();
        buyPanel.close();
        vendorPanel.open(vendor);
        if (!inventoryPanel.isOpen()) {
            inventoryPanel.toggle();
        }
    }

    public VendorSellPanel getVendorPanel() {
        return vendorPanel;
    }

    // The vendor's purchase window docked left on the character's stock (made the first time),
    // the inventory open on the right; the panels that share the left side close.
    private void openBuyWindow(Npc vendor) {
        characterPanel.close();
        stashPanel.closeAlone();
        worldPanel.close();
        vendorPanel.close();
        buyPanel.open(vendor, player.getWeaponStock());
        if (!inventoryPanel.isOpen()) {
            inventoryPanel.toggle();
        }
    }

    public VendorBuyPanel getBuyPanel() {
        return buyPanel;
    }

    // As in the game, opening the world panel closes the talk window; the character panel and
    // the sell window, docked to the same left edge, close too (the sell window gives its
    // offered items back to the bag).
    private void closeBesideWorldPanel() {
        talkPanel.close();
        vendorPanel.close();
        buyPanel.close();
        // The stash window gives its place; the inventory beside it stays open.
        stashPanel.closeAlone();
        characterPanel.close();
    }

    // The player reached the waypoint he clicked: the world panel opens, a click on an
    // activated waypoint's pin travels there. Already open, it stays as it is.
    private void useWaypoint(Container waypoint) {
        if (!worldPanel.isOpen() || !worldPanel.isTravelMode()) {
            worldPanel.openForTravel();
            closeBesideWorldPanel();
        }
        waypointUses++;
        lastWaypointUseDistance = Math.hypot(waypoint.getGroundX() - player.getFeetX(),
                waypoint.getGroundY() - player.getFeetY());
        System.out.println("Waypoint used at (" + waypoint.getGroundX() + ", " + waypoint.getGroundY()
                + "): world panel open, the player " + Math.round(lastWaypointUseDistance) + " px from the mark");
    }

    // How many times a click on a waypoint opened (or kept) the world panel, and the player's
    // distance to its mark the last time (capture scenarios read them).
    public int getWaypointUses() {
        return waypointUses;
    }

    public double getLastWaypointUseDistance() {
        return lastWaypointUseDistance;
    }

    // The zone's waypoint stone, or null where the map has none.
    public WaypointObject getWaypointObject() {
        for (Container container : instance.getContainers()) {
            if (container instanceof WaypointObject waypoint) {
                return waypoint;
            }
        }
        return null;
    }

    // The stash window docked left and the inventory open on the right, the player beside the
    // chest; the windows that share the left side (and the talk window) close.
    private void openStashWindow(Container chest) {
        talkPanel.close();
        vendorPanel.close();
        buyPanel.close();
        characterPanel.close();
        worldPanel.close();
        stashPanel.open(chest);
        if (!inventoryPanel.isOpen()) {
            inventoryPanel.toggle();
        }
    }

    public StashPanel getStashPanel() {
        return stashPanel;
    }

    // The town's stash chest in this zone, or null.
    public Container getStashChest() {
        for (Container container : instance.getContainers()) {
            if (container.getKind() == Container.Kind.STASH) {
                return container;
            }
        }
        return null;
    }

    // Before a save (CharacterSave): the item on the cursor goes back into the inventory, or falls
    // at the player's feet when there is no room (the ground is not saved). What happened, or null
    // when the cursor was empty.
    public String putAwayHeldItem() {
        if (inventoryPanel == null || inventoryPanel.getHeld() == null) {
            return null;
        }
        Item item = inventoryPanel.takeHeld();
        if (player.getInventory().add(item)) {
            return item.getShownName() + " on the cursor put back in the inventory";
        }
        dropAtFeet(item);
        return item.getShownName() + " on the cursor dropped at the player's feet (inventory full)";
    }

    private void dropAtFeet(Item item) {
        double angle = damageRandom.nextDouble() * Math.PI * 2;
        instance.addGroundItem(new GroundItem(item, player.getFeetX() + Math.cos(angle) * 30,
                player.getFeetY() + Math.sin(angle) * 20));
    }

    // A footstep each time a foot of the walking player touches the ground: two per walk cycle,
    // at the sheet's first frame and its middle one (a charge or a jump in the air makes none).
    private void updateFootsteps() {
        int frame = player.getState() == Creature.State.WALK && !player.isDashing() ? player.getCurrentFrame() : -1;
        if (frame >= 0 && frame != lastWalkFrame
                && (frame == 0 || frame == player.getFrameCount(Creature.State.WALK) / 2)) {
            SoundEffects.fire("footstep");
        }
        lastWalkFrame = frame;
    }

    // Picks up the ground item walked to, once close enough (if the bag has room).
    private void updatePickUp() {
        if (pickingUp == null) {
            return;
        }
        if (Math.hypot(pickingUp.x() - player.getFeetX(), pickingUp.y() - player.getFeetY()) <= PICK_UP_REACH) {
            Item taken = pickingUp.item();
            if (player.getInventory().add(taken)) {
                instance.removeGroundItem(pickingUp);
                SoundEffects.fire(SoundEffects.pickUpSound(taken));
            }
            pickingUp = null;
            hasTarget = false;
        } else if (!hasTarget) {
            pickingUp = null;
        }
    }

    // Skill effects now in the zone (capture scenarios count them).
    public SkillEffects getEffects() {
        return effects;
    }

    // A press sets where to go; holding the button keeps moving that point with the cursor.
    // Not while it attacks a monster (the walking point is the monster) or Shift holds the
    // player in place.
    private void updateMovement() {
        // A charge or a jump moves the player by itself; the mouse is read again once it is over.
        if (player.isDashing()) {
            if (player.getDash().isJump()) {
                combat.updateLeap();
            } else {
                combat.updateCharge();
            }
            return;
        }
        boolean pressed = mouse.isLeftPressed() && !clickTaken;
        boolean held = pressed && attackTarget == null && !gamePad.isStandStillPressed();
        if (held) {
            targetX = camera.toWorldX(mouse.getX());
            targetY = camera.toWorldY(mouse.getY());
            hasTarget = true;
            bestDistance = Double.MAX_VALUE;
        }
        // While casting Portal the player stands still; a click's walk starts when it ends.
        if (!hasTarget || !player.canAct() || isCastingPortal()) {
            player.stop();
            return;
        }
        double dx = targetX - player.getFeetX();
        double dy = targetY - player.getFeetY();
        double distance = Math.hypot(dx, dy);
        if (distance <= ARRIVAL_DISTANCE) {
            hasTarget = false;
            player.stop();
            return;
        }
        // Around walls: follow a route found by the path finder. While the button is held
        // the target moves with the cursor, so the route is found again now and then.
        double goalX = targetX;
        double goalY = targetY;
        double left = distance;
        if (pathFinder.isClear(player.getFeetX(), player.getFeetY(), targetX, targetY)) {
            route = null;
        } else {
            repath.tick();
            boolean keep = route != null && (route.leadsTo(targetX, targetY, PathFinder.CELL * 2)
                    || route.retarget(pathFinder, targetX, targetY, player.getFeetX(), player.getFeetY()));
            if (route == null || (!keep && repath.isReady())) {
                route = new Route(pathFinder.find(player.getFeetX(), player.getFeetY(), targetX, targetY,
                        PLAYER_SEARCH_CELLS), targetX, targetY);
                repath.start(REPATH_UPDATES);
            }
            double[] waypoint = route.next(player.getFeetX(), player.getFeetY());
            if (waypoint != null) {
                goalX = waypoint[0];
                goalY = waypoint[1];
                left = route.remaining(player.getFeetX(), player.getFeetY());
            }
        }
        dx = goalX - player.getFeetX();
        dy = goalY - player.getFeetY();
        // After a click (button released), give up when nothing brings the player any
        // closer (the target can't be reached), instead of rubbing against a wall forever.
        if (left < bestDistance - 1) {
            bestDistance = left;
            updatesWithoutProgress = 0;
        } else if (!pressed && ++updatesWithoutProgress > GIVE_UP_AFTER) {
            hasTarget = false;
            // A monster clicked once that can't be reached is let go too.
            attackTarget = null;
            player.stop();
            return;
        }
        if (!ground.step(player, dx, dy, Math.min(player.getSpeed(), Math.hypot(dx, dy)), BODY_RADIUS,
                instance.getMonsters(), MONSTER_SPACING)) {
            player.stop();
            if (!pressed) {
                hasTarget = false;
            }
        }
    }

    boolean isNearScreen(Creature actor) {
        return isNearScreen(actor.getFeetX(), actor.getFeetY());
    }

    boolean isNearScreen(double worldX, double worldY) {
        int x = camera.toScreenX(worldX);
        int y = camera.toScreenY(worldY);
        return x > -DRAW_MARGIN && x < Config.GAME_WIDTH + DRAW_MARGIN
                && y > -DRAW_MARGIN && y < Config.GAME_HEIGHT + DRAW_MARGIN;
    }

    public QuestTracker getQuestTracker() {
        return questTracker;
    }

    // The area name banner (capture scenarios: its text, opacity, updates left, drawn box).
    public AreaBanner getAreaBanner() {
        return areaBanner;
    }

    // The player's standing totem under the mouse (its picture's box), or null; none while the
    // mouse is over an open window.
    public Totem totemAt(int screenX, int screenY) {
        if (isOverWindow(screenX, screenY)) {
            return null;
        }
        double x = camera.toWorldX(screenX);
        double y = camera.toWorldY(screenY);
        for (Totem totem : player.getTotems()) {
            if (Math.abs(x - totem.getFeetX()) <= totem.getHalfWidth() && y >= totem.getFeetY() - totem.getHeadHeight()
                    && y <= totem.getFeetY() + HOVER_BELOW_FEET) {
                return totem;
            }
        }
        return null;
    }

    public Hud getHud() {
        return hud;
    }

    public InventoryPanel getInventoryPanel() {
        return inventoryPanel;
    }

    // The living monster under the mouse (the front-most one), for its name plate; none
    // while the mouse is over an open window. Bosses have their own bar instead.
    public Monster monsterAt(int screenX, int screenY) {
        return monsterUnder(screenX, screenY, false);
    }

    // The living monster under a screen point (the front-most one): its body box. For a click
    // also a circle round its feet, and bosses too (a click attacks them, but their name
    // plate is the big bar).
    private Monster monsterUnder(int screenX, int screenY, boolean forClick) {
        if (isOverWindow(screenX, screenY)) {
            return null;
        }
        double x = camera.toWorldX(screenX);
        double y = camera.toWorldY(screenY);
        Monster found = null;
        for (Monster monster : instance.getMonsters()) {
            boolean over = Math.abs(x - monster.getFeetX()) <= HOVER_HALF_WIDTH
                    && y >= monster.getFeetY() - HOVER_HEIGHT && y <= monster.getFeetY() + HOVER_BELOW_FEET
                    || forClick && Math.hypot(x - monster.getFeetX(), y - monster.getFeetY()) <= FEET_CLICK_RADIUS;
            if (over && !monster.isDead() && (forClick || !monster.isUnique())
                    && (found == null || monster.getDepth() > found.getDepth())) {
                found = monster;
            }
        }
        return found;
    }

    // The skill bar's keys for the help line ("Q W E R T" by default).
    String skillKeyNames() {
        SkillBar bar = player.getSkillBar();
        StringBuilder names = new StringBuilder();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            names.append(slot == 0 ? "" : " ").append(bar.getKeyName(slot));
        }
        return names.toString();
    }

    public PlayerCombat getCombat() {
        return combat;
    }

    public GroundLabels getGroundLabels() {
        return groundLabels;
    }

    public ZoneRenderer getRenderer() {
        return renderer;
    }



}
