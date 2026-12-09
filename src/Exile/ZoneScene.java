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
    private static final int TEXT_SIZE = 28;
    private static final int TITLE_SIZE = 40;
    private static final Color TARGET = new Color(255, 230, 120, 160);
    private static final Color SHADOW = new Color(0, 0, 0, 170);
    private static final Color FOOTPRINT = new Color(255, 60, 60, 110);
    private static final double ARRIVAL_DISTANCE = 6;
    // The player's feet need this much room from a wall.
    private static final double BODY_RADIUS = 12;
    // How far the plain swing reaches when its blow lands: more than the longest reach a
    // swing starts at (Player.getReach, a Driftwood Club's 96 px), so a target can't step
    // out of a started blow by a few pixels.
    public static final double ATTACK_REACH = 130;
    // A click this close to a monster's feet also counts as a click on it (besides its body box).
    private static final double FEET_CLICK_RADIUS = 30;
    // Fraction of the player's swing at which the blow lands, and the frame of the Marauder's
    // 9-frame swing (marauder_attack1_unarmed) shown then: frame 7, where the fist comes down on
    // the target (spec 079: before it the blow landed with the fist still going up). The game's
    // blow lands half way through the swing (spec 082: YouTube EQYAeIBkVTA, the Heavy Strike at
    // 1:07.4-1:07.8, wind-up start to the weapon down, of a 0.8 s swing; reference F8: 40-60 %),
    // so the sheet plays its wind-up (frames 0-6) over the first half and its follow-through
    // over the second (Creature.setAttackContact). Before spec 082 the blow landed at 7/9.
    public static final double HIT_MOMENT = 0.5;
    public static final int HIT_FRAME = 7;
    // The player can't walk closer than this to a monster.
    private static final double MONSTER_SPACING = 40;
    // Largest search for the player's path (cells), and how often it is found again
    // while the target moves with the cursor.
    private static final int PLAYER_SEARCH_CELLS = 6000;
    private static final int REPATH_UPDATES = 10;
    private static final int MONSTER_SEARCHES_PER_UPDATE = 2;
    private static final double UPDATES_PER_SECOND = 60;
    // Fraction of a spell's animation at which it is released.
    private static final double CAST_MOMENT = 0.55;
    public static final double PROJECTILE_SPREAD_DEGREES = 12;
    // Ground Slam: a wedge in front of the player, this long at gem level 1 (the project's
    // value: the game's base radius is not in its tables); each level's extra radius
    // (active_skill_base_radius_+) adds Player.PIXELS_PER_UNIT per unit.
    public static final double SLAM_RADIUS = 230;
    public static final double SLAM_HALF_ANGLE_DEGREES = 40;
    // Shield Charge: a monster whose feet are this close to the player's is touched by the charge
    // (the distance the player keeps from monsters when walking: their bodies meet there). A monster
    // pushed aside moves at least CHARGE_PUSH_LEAST px (else it is not pushed: it stops the charge);
    // its way is checked every CHARGE_PUSH_CHECK px, so it never crosses rock.
    private static final double CHARGE_CONTACT = MONSTER_SPACING;
    private static final double CHARGE_PUSH_LEAST = 24;
    private static final double CHARGE_PUSH_CHECK = 6;
    // A monster's feet need this much room from a wall (Monster's body radius).
    private static final double MONSTER_RADIUS = 12;
    // The way a charge would take is checked for rock every this many px.
    private static final double CHARGE_WAY_CHECK = 4;
    // Leap Slam's jump in updates (GemType.LEAP_MILLIS at 60 updates a second), and the shadow left
    // on the ground under the player meanwhile.
    public static final int LEAP_UPDATES = (int) Math.round(GemType.LEAP_MILLIS * 60 / 1000.0);
    private static final int AIR_SHADOW_WIDTH = 44;
    private static final int AIR_SHADOW_HEIGHT = 18;
    private static final Color AIR_SHADOW = new Color(0, 0, 0, 90);
    // Drops spread this far around a monster's feet when it drops more than one item.
    private static final double DROP_SPREAD = 50;
    // A boss's life bar shows while it is alive and the player is this close.
    private static final double BOSS_BAR_RANGE = 1400;
    // The player walks up next to a clicked item before picking it up.
    private static final double PICK_UP_REACH = 30;
    // An item's picture lies this far below its spot, so the name label (which ends 4 px
    // above the spot) doesn't cover it.
    private static final int GROUND_PICTURE_DROP = 12;
    private static final int LABEL_SIZE = 22;
    private static final Color LABEL_BACK = new Color(0, 0, 0, 200);
    // Items' ground labels as the game draws them (spec 080, measured on YouTube _by-r2rX5WY at
    // 11:30, native 1080p, three stacked magic labels): the name in small capitals (GameFont,
    // capitals 12.5 px high) on a dark box 29 px high with no edge, 12 px of box each side of the
    // text, the labels of a pile stacked 1 px apart. The box is about 86 % opaque (the sand reads
    // through at about a seventh of its brightness).
    public static final int ITEM_LABEL_SIZE = 19;
    public static final int ITEM_LABEL_HEIGHT = 29;
    private static final int ITEM_LABEL_PAD = 12;
    private static final int ITEM_LABEL_BASELINE = 20;
    public static final Color ITEM_LABEL_BACK = new Color(0, 0, 0, 220);
    // The label under the mouse: a lighter, opaque box with an edge in its text colour (the
    // project's reading of the game's highlight; no frame shows a hovered label: unverified).
    public static final Color ITEM_LABEL_HOVER_BACK = new Color(40, 40, 54, 240);
    // The box's bottom is this far above the item's spot (its picture lies GROUND_PICTURE_DROP under it).
    public static final int ITEM_LABEL_ABOVE_SPOT = 4;
    // Label text colours by kind (PoE's default item filter colours; currency, gems and quest
    // items have their own, the rest the colour of their rarity).
    public static final Color CURRENCY_LABEL = new Color(170, 158, 130);
    public static final Color GEM_LABEL = new Color(27, 162, 155);
    public static final Color QUEST_LABEL = new Color(74, 230, 58);
    private static final Color LABEL_SHADOW = new Color(0, 0, 0, 160);
    // Space between two stacked ground labels.
    private static final int LABEL_GAP = 1;
    // Updates without getting closer to a clicked point before the player gives up.
    private static final int GIVE_UP_AFTER = 45;
    // Actors further than this outside the screen are not drawn.
    private static final int DRAW_MARGIN = 300;
    // The part of the screen over a monster that counts as pointing at it (world pixels
    // around its feet: about the size of a Drowned's body).
    private static final double HOVER_HALF_WIDTH = 32;
    private static final double HOVER_HEIGHT = 120;
    private static final double HOVER_BELOW_FEET = 15;
    private static final int PLATE_UNDER_BOSS_BAR = 12;
    // The zone's name and monster count, then the FPS counter (ExileGame), right-aligned
    // with the minimap. In the game the quest tracker sits right under the minimap (spec 080),
    // so these lines go under the tracker (the first baseline 56 px under its plate's bottom:
    // the 40 px name's capitals then stand clear of the plate by about 27 px), or under the
    // minimap while no quest shows. A tracker so tall that the lines would reach the right
    // frame (its top less CORNER_CLEAR) puts them beside it instead, left of its plate.
    // M doesn't move them.
    private static final int CORNER_UNDER = 56;
    private static final int LINE_GAP = 36;
    private static final int CORNER_CLEAR = 16;
    private static final int CORNER_BESIDE = 16;
    // The first corner line's baseline and the lines' right edge, as last drawn.
    private int cornerLineY = Minimap.bottom() + CORNER_UNDER;
    private int cornerRight = Config.GAME_WIDTH - Minimap.MARGIN;
    // The key help: entries wrapped to lines no wider than HELP_WIDTH, centred between the
    // HUD's left frame (ends near x 555) and right frame (starts near x 1360), the last line's
    // baseline just above the experience bar. PoE shows no key list on screen, so only the
    // main keys show (two short lines); the whole list shows while F1 is held.
    private static final int HELP_WIDTH = 760;
    private static final int HELP_LINE = 34;
    private static final int HELP_LAST_BASELINE = 1040;
    private static final String HELP_GAP = "    ";
    // Zone exits (spec 026): the mouse on an exit's tiles, or this close to them, points at
    // it and shows the area behind it in a label next to the cursor (ground label style).
    public static final double EXIT_HOVER_REACH = 40;
    private static final int EXIT_LABEL_SIZE = 28;
    private static final Color EXIT_LABEL_EDGE = new Color(170, 160, 140);
    // The label's corner from the cursor: right of it and above, clear of the pointer.
    private static final int EXIT_LABEL_FROM_CURSOR = 22;
    // A click on a closed exit says why for 2 s in the middle of the screen (above the
    // player's head); a lock opening shows its line at the top middle for 4 s, above the
    // objective banner (BANNER_TOP).
    public static final int CLOSED_LINE_UPDATES = 120;
    public static final int OPEN_LINE_UPDATES = 240;
    // A guarded hit's two numbers over the player (the project's colours): the absorbed part
    // blue-grey, the life lost red, this far left and right of the head's middle.
    public static final Color ABSORBED_TEXT = new Color(150, 175, 200);
    // An ignite's burning damage, summed once a second as the bleed's, in orange (the project's colour, as the
    // spec asks: the game shows no damage numbers by default), beside a bleed's number when both run.
    public static final Color IGNITE_TEXT = new Color(255, 145, 30);
    private static final int IGNITE_NUMBER_GAP = 30;
    // Poison's damage, summed once a second as the bleed's, in green (the project's colour: the game's poison is
    // green, reference F6), left of a bleed's number when both run.
    public static final Color POISON_TEXT = new Color(110, 220, 70);
    public static final Color LIFE_LOST_TEXT = new Color(225, 60, 50);
    private static final int GUARD_NUMBER_GAP = 22;
    private static final int CLOSED_LINE_BASELINE = 380;
    private static final int OPEN_LINE_BASELINE = 135;
    private static final int OPEN_LINE_SIZE = 36;
    public static final String GATE_CLOSED = "The gate is closed";
    public static final String NO_RETURN = "You cannot go back there";
    public static final String NOT_BUILT = "(not built yet)";
    // Room between the objective banner and a hovered monster's name plate under it.
    private static final int PLATE_UNDER_BANNER = 12;
    // The FPS counter while the inventory is open: left of the panel, under the help text,
    // so it doesn't read as part of the help's first line.
    private static final int FPS_BESIDE_WINDOW_Y = 160;
    // Room the "FPS 60" line takes left of its right end (28 px text, with a margin).
    private static final int FPS_WIDTH = 110;
    // Room the zone's name and monster line take at the right edge (their longest line,
    // "Monster level: 1    Monsters left: 99", is about 440 px at 28 px).
    private static final int CORNER_INFO_WIDTH = 460;
    // The quest tracker's plate top: 8 px under the minimap (y 285 on the real HUD, spec 080).
    public static final int QUEST_TRACKER_TOP = Minimap.bottom() + 8;
    // The objective banner's top, the same in every frame (spec 025: about 150; 170 keeps it
    // under the boss bar at the top edge and under the FPS line drawn at y 160 beside an open
    // inventory).
    public static final int BANNER_TOP = 170;
    // Room between the boss bar's frame and the level-up lines (its ornament hangs under it).
    private static final int LEVEL_UP_UNDER_BOSS_BAR = 30;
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
    public static final String KILLED_HILLOCK = "a1q1-KilledHillock";
    // Portal Scroll (spec 043): the portal opens this far from the player's feet, toward the
    // cursor, on open ground with this much room; a click on it walks the player until his feet
    // are this close, then he goes through. He arrives this far below the portal on the other side
    // (reference F6: 80-120 px, unverified). The refusal's line (wording unverified) shows in red
    // for 2 s where the closed exit's line goes.
    public static final double PORTAL_DISTANCE = 60;
    private static final double PORTAL_ROOM = BODY_RADIUS * 2;
    public static final double PORTAL_ENTER_REACH = 40;
    public static final double PORTAL_ARRIVAL_DISTANCE = 100;
    public static final String NO_PORTALS = "You cannot use portals here";
    private static final Color NO_PORTALS_COLOUR = new Color(230, 60, 50);
    // In the town the twin stands this far from the waypoint (not in the game data: unverified).
    private static final double TWIN_FROM_WAYPOINT_X = -220;
    private static final double TWIN_FROM_WAYPOINT_Y = 80;
    // How often the zone asks the cache to drop the instances that expired (updates).
    private static final int EXPIRY_CHECK_UPDATES = 60;
    private static final Color CAST_GLOW = new Color(70, 150, 255, 90);
    private static final Color CAST_RING = new Color(120, 190, 255, 120);

    private Rectangle lastExitPromptBox;
    private String lastExitLabel;
    // The exit a click is walking the player to (it travels on reaching one of its tiles), or null.
    private ZoneMap.Exit exitTarget;
    // The area to travel to, asked by reaching an exit, for the game to take (takeTravelRequest).
    private String travelRequest;
    // The area the player comes from through an exit (he arrives at its entrance), or null.
    private String arrivalFrom;
    // Whether each exit was open at the last update (to catch a lock opening).
    private boolean[] exitWasOpen = new boolean[0];
    // The objects drawn on the exits whose map names one (exitArt), sorted with the characters.
    private List<ExitArt> exitArts = List.of();
    // Where a capture holds the camera (holdCameraOn), or null: on the player.
    private double[] cameraFocus;
    // Nanoseconds load spent making the exits' objects (test hook).
    private long exitArtNanos;
    // The closed exit's line and the opened lock's line, with the updates they still show.
    private String closedLine;
    private int closedLineLeft;
    private String openLine;
    private int openLineLeft;
    private List<String> lastHelpLines = List.of();
    private final AreaGraph graph;
    private final AreaDefinition area;
    private final InstanceCache cache;
    private final ExileGamePad gamePad;
    private final MouseController mouse;
    private final Camera camera = new Camera();
    private final DrawQueue drawQueue = new DrawQueue();
    // Standing pictures sorted with the characters but outside play: art shown before its
    // monster exists (a capture of new sprite sheets). Empty in normal play.
    private final List<Engine.StaticActor> figures = new java.util.ArrayList<>();
    private AreaInstance instance;
    private ZoneMap map;
    private Terrain terrain;
    private ZoneObjects objects;
    // The light of the zone's torches (the town), or null: the scene draws their flames.
    private TorchLight torchLight;
    private Player player;
    // Made in load, under the loading screen: they read and scale their pictures, which held
    // the frame that takes an exit for about 100 ms when they were made with the zone.
    private Hud hud;
    private DeathPanel deathPanel;
    // The player was dead at the last update (to catch the moment of death).
    private boolean wasDead;
    private final Minimap minimap;
    // The overlay map (Tab), one for the whole game like the minimap.
    private final OverlayMap overlayMap;
    // Where the map's waypoint stands (world px), or NaN where the map has none.
    private double waypointX = Double.NaN;
    private double waypointY = Double.NaN;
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
    private boolean clickTaken;
    private InventoryPanel inventoryPanel;
    private CharacterPanel characterPanel;
    private KeyBindingPanel keyBindingPanel;
    private boolean keyBindingWasPressed;
    // The UI kit's test panel (Y), drawn over the other windows.
    private UiKitTestPanel uiKitPanel;
    private boolean uiKitWasPressed;
    // The menu Escape opens when nothing else is open (Resume, Options, Exit...).
    private EscapeMenu escapeMenu;
    // Updates of this zone so far (capture runs check the world keeps running under the menu).
    private int updateCount;
    // Test hooks: zones made, zones loaded and not unloaded (a zone loads on the loader thread),
    // and monster updates of all zones.
    private static final java.util.concurrent.atomic.AtomicInteger ZONES_MADE = new java.util.concurrent.atomic.AtomicInteger();
    private static final java.util.concurrent.atomic.AtomicInteger ZONES_ALIVE = new java.util.concurrent.atomic.AtomicInteger();
    private static long monsterUpdates;
    // The world panel (U): the act's map with the quest journal under it, and the character's
    // quest flags it reads.
    private final QuestFlags questFlags;
    private WorldPanel worldPanel;
    // The waypoint a click on the world panel chose, for the game to take (takeWaypointRequest).
    private String waypointRequest;
    private boolean journalWasPressed;
    // The quest tracker and objective banner (kept by the game session), and its switch (V).
    private final QuestTracker questTracker;
    private boolean questTrackerWasPressed;
    // The area's name shown large for a few seconds on every arrival (each arrival is a new
    // ZoneScene loaded): not again on a panel opening or a checkpoint resurrection.
    private final AreaBanner areaBanner = new AreaBanner();
    // Updates until the next look for a living Hillock near the player.
    private int questCheckIn;
    private PassiveTreeScreen treeScreen;
    private boolean treeWasPressed;
    // The zone's NPCs (its map settings place them, the instance keeps them), and the talk window.
    private List<Npc> npcs = new java.util.ArrayList<>();
    // NPCs a capture scenario adds to the zone (CaptureScenario.extraNpcs), "" for none.
    private String testNpcs = "";
    private NpcTalkPanel talkPanel;
    // A vendor's sell window (left), opened from the talk list's "Sell Items" with the inventory.
    private VendorSellPanel vendorPanel;
    // Tarkleigh's purchase window (spec 045), docked left like the sell window.
    private VendorBuyPanel buyPanel;
    // The game's stash, and its window (left), opened by a click on the town's stash chest with
    // the inventory on the right.
    private final Stash stash;
    private StashPanel stashPanel;
    // The NPC a click is walking the player to (its window opens on arrival), or null.
    private Npc talkTarget;
    // The barrel or chest a click is walking the player to (a barrel is attacked once in
    // reach, a chest opened), or null.
    private Container containerTarget;
    // Barrels broken in this zone, for capture scenarios.
    private int barrelsBroken;
    private boolean levelUpWasPressed;
    // The barrels' and chests' rolls.
    private final java.util.Random itemRandom = GameRandom.create("test items");
    private final ItemGenerator itemGenerator = new ItemGenerator(itemRandom);
    // What killed monsters drop (their rarity, level, and the act boss's rare).
    private final java.util.Random dropRandom = GameRandom.create("drops");
    private final MonsterDrops monsterDrops = new MonsterDrops(dropRandom);
    // Time spent in the drop rolls of kills, for capture scenarios.
    private long dropRollNanos;
    // Test hook: replaces the chance roll of a kill's last drop (0: it drops, 1: it doesn't), or null.
    private Double forcedDropRoll;
    // The items the last kill dropped, for capture scenarios.
    private List<Item> lastDrops = List.of();
    // Labels of the items on the ground, as last drawn (screen rectangles), for clicks.
    private final List<Object[]> labels = new java.util.ArrayList<>();
    // The ground item the player is walking to, to pick it up on arrival.
    private GroundItem pickingUp;
    // The monster a left click is attacking, or null. While the button is held it stays the
    // target wherever the cursor goes (PoE's name lock); after a quick click it stays until
    // the first swing at it has started, so a click still walks up and hits once.
    private Monster attackTarget;
    private boolean swungAtTarget;
    // Plain swings started (Space, a click on a monster, Shift + click), for capture scenarios.
    private int swingCount;
    // Their blows that came down (at HIT_MOMENT of the swing), for capture scenarios.
    private int plainBlows;
    // Skill and attack uses refused because the zone is a town, for capture scenarios.
    private int refusedInTown;
    // Updates in which a skill key was pressed for a switched-off gem (capture scenarios), and
    // whether the last such press was already logged.
    private int refusedDisabled;
    private boolean lastUseRefusedDisabled;
    // Burning Arrow (spec 100): arrows launched, and arrow hits rolled against a monster's evasion that hit or
    // missed (a missed arrow flies on), since the zone was made.
    private int arrowsLaunched;
    private int arrowHits;
    private int arrowMisses;
    // Updates in which a skill key was pressed while its cooldown ran, whether the last press was
    // already logged, and the instant skills used (capture scenarios).
    private int refusedOnCooldown;
    private boolean lastUseOnCooldown;
    private int usedInstant;
    private boolean hasTarget;
    private double targetX;
    private double targetY;
    private boolean attackWasPressed;
    private Ground ground;
    private final SkillEffects effects = new SkillEffects();

    {
        // An arrow reaching a monster is an attack's hit (hitByArrow).
        effects.setArrowHit(this::hitByArrow);
        // A spell's projectile (Fireball) lands always, with its skill's numbers (a linked Chance to Poison rolls).
        effects.setSpellHit((monster, hit, stats) -> {
            hitMonster(monster, hit, stats);
            return true;
        });
    }

    // The skill being used (null: the plain Space attack) and its numbers for this use.
    private Skill pendingSkill;
    private SkillStats pendingStats;
    private PathFinder pathFinder;
    // The way to the target when it can't be walked to in a straight line, or null.
    private Route route;
    // Updates before a route that no longer fits may be searched again.
    private final Cooldown repath = new Cooldown();
    private final java.util.Random damageRandom = GameRandom.create("damage");
    private double aimX;
    private double aimY;
    private boolean blowLanded = true;
    // Double Strike: the use's hits still to come after the first (SkillStats.additionalHits) and the updates
    // until the next one (GemType.DOUBLE_STRIKE_GAP_MILLIS at 60 updates a second: 9). Test hooks: the update
    // of each strike of the last use, and the hits rolled (landed or missed) by strikes since the scene began.
    private static final int STRIKE_GAP_UPDATES = (int) Math.round(GemType.DOUBLE_STRIKE_GAP_MILLIS
            * UPDATES_PER_SECOND / 1000);
    private int strikesLeft;
    private int nextStrikeIn;
    private final List<Integer> lastUseStrikeUpdates = new java.util.ArrayList<>();
    private int strikeRolls;
    // Test hooks (see forceAttackRolls, didLastStrikeLand).
    private Boolean forcedAttackRoll;
    // Test hooks (see getHitsLanded, forceCriticalStrikes).
    private int hitsLanded;
    private int attacksMissed;
    private boolean forcedCritical;
    // The player's walk frame at the last update (-1: not walking), for the footsteps.
    private int lastWalkFrame = -1;
    private boolean lastStrikeLanded;
    private boolean lastUseFortified;
    // Decoy Totem: where the totem of the cast going on goes, the last one put down, how many
    // were, and whether the last use was refused for its spot (with this line).
    public static final String NO_ROOM_FOR_TOTEM = "Cannot place a totem there";
    private double totemX;
    private double totemY;
    private Totem lastTotem;
    private int totemsPlaced;
    // Totems put in the draw queue on the last frame (standing and sinking; test hook).
    private int totemsDrawn;
    private boolean lastTotemRefused;
    // Flamewood: the last Avenging Flames launched in this zone (test hook; one per second at most per totem).
    private final List<SkillEffects.AvengingFlame> avengingFlames = new java.util.ArrayList<>();
    // Warcries: what the last one did at the end of its cast (a test hook), how many ended, and the old
    // ring's colours (warm for Enduring Cry, red for Intimidating Cry: a guess), drawn only when the game's
    // cast effect (WarcryArt) is switched off.
    private Player.WarcryUse lastWarcry;
    private int warcriesCast;
    private static final Color ENDURING_RING = new Color(255, 190, 90);
    private static final Color INTIMIDATING_RING = new Color(225, 45, 35);
    // Shield Charge: the skill and numbers of the charge going on, its report (also the last one's,
    // a test hook), the uses refused for a way too short (with this line), and the clicks on the
    // world made during a charge (they do nothing).
    public static final String CHARGE_TOO_SHORT = "Too close to charge";
    private Skill chargeSkill;
    private SkillStats chargeStats;
    private Charge charge;
    private int chargesRefusedShort;
    private int clicksDuringCharge;
    // A side to push a monster standing right on the charge's line to (it changes each time).
    private int pushSide = 1;
    // Leap Slam: the skill and numbers of the jump going on, its report (also the last one's, a test
    // hook), and the uses refused for want of open ground to land on (with this line).
    public static final String NO_LANDING = "No room to land there";
    private Skill leapSkill;
    private SkillStats leapStats;
    private Leap leap;
    // The jump's takeoff effect, ended by its landing (SkillEffects.addLeapSlam); the look only.
    private ParticlePlayer.Play leapTakeoff;
    // The charge's dash effect, moved with the feet and stopped when the charge ends; the look only.
    private ParticlePlayer.Play chargeDashPlay;
    private int leapsRefused;
    private List<SkillEffects.MagmaBall> lastMagmaBalls = List.of();
    private List<SkillEffects.Wave> lastWaves = List.of();
    private boolean lastUseNeededShield;
    private boolean lastUseRefusedWeapon;
    // Ground Slam's last use: each monster in its wedge, how far it stood, the hit before and
    // after the close-target multiplier (null: the attack missed). Test hook.
    private List<Slammed> lastSlammed = List.of();
    // Test hooks (see forceBleedRolls, getLastStruck, hitOnce).
    private Boolean forcedBleedRoll;
    private boolean lastHitBled;
    private Boolean forcedPoisonRoll;
    private boolean lastHitPoisoned;
    // The same for the ignite roll (forceIgniteRolls); whether the last hit's roll ignited, and whether that
    // ignite took (a weaker one than the burning ignite is ignored).
    private Boolean forcedIgniteRoll;
    private boolean lastHitIgnited;
    private boolean lastIgniteTook;
    private java.util.List<Struck> lastStruck = List.of();
    // Holy Strike's armaments (spec 103), oldest first: the standing ones and those still fading out. The monster
    // the player last hit with Holy Strike (their target) and where it stood then (a dead one's replacement is
    // looked for around it). Test hooks: the armaments made since the zone began, the most standing at once, their
    // attacks and misses, and the last hit an armament rolled.
    private final java.util.List<HolyArmament> armaments = new java.util.ArrayList<>();
    private Monster holyStrikeTarget;
    private int armamentsMade;
    private int peakArmaments;
    private int armamentAttacks;
    private int armamentMisses;
    private Damage lastArmamentHit;
    // Hallow Support: the extra fire the last hit gained by using up a Hallowing Flame (0: none), the flames
    // inflicted and used up since the zone began, and the most monsters carrying one at once.
    private double lastHallowExtraFire;
    private int flamesInflicted;
    private int flamesConsumed;
    private int peakFlamed;
    // Spectral Throw's weapons in flight (spec 104), oldest first. Test hooks: the throws made since the zone began,
    // the most in the air at once, each roll a thrown weapon made on a monster (hit or miss), and each weapon that came
    // back (its id and its updates of flight).
    private final java.util.List<SpectralThrow> thrownWeapons = new java.util.ArrayList<>();
    private int throwsMade;
    private int peakThrown;
    private final java.util.List<ThrowHit> throwHits = new java.util.ArrayList<>();
    private final java.util.List<int[]> throwsReturned = new java.util.ArrayList<>();
    // Prismatic Burst Support (spec 104): when its spell was last triggered (zone time, ms; it waits out its cooldown
    // after that; its look is the game's effect, SkillEffects.addPrismaticBurst), and test hooks: the bursts triggered
    // and those its cooldown held back, the most burst plays at once, the last burst, and a forced element (null:
    // chosen at random by the attributes).
    private double lastBurstMillis = Double.NEGATIVE_INFINITY;
    private int burstsTriggered;
    private int burstsOnCooldown;
    private int peakBurstPlays;
    private Burst lastBurst;
    private PrismaticBurst.Element forcedBurstElement;
    // Melee Splash: the monsters the last strike use splashed (test hook), and Lifetap: the uses
    // refused because the life was not above the cost, with the line that says why.
    private java.util.List<Splashed> lastSplashed = List.of();
    public static final String NOT_ENOUGH_LIFE = "Not enough life";
    private int refusedNoLife;
    // An aura (Vitality): the skill bar slot whose key switched it and is still held (-1: none): a
    // held key does not switch it again (T:activeskills r241 InstantNoRepeatWhenHeld); the switches
    // refused for want of mana (Player.NOT_ENOUGH_MANA shows) and the switches made (test hooks).
    private int heldAuraSlot = -1;
    private int auraRefusedNoMana;
    private int auraSwitches;
    // A bleeding monster near the screen lets a drop of blood fall about once in this many updates.
    private static final int DRIP_EVERY = 5;
    private double bestDistance;
    private int updatesWithoutProgress;
    // The Portal cast: updates left (0: none running), its length, the stack right-clicked
    // (one scroll is taken from it when the portal opens) and where the cursor was.
    private int portalCastLeft;
    private int portalCastUpdates;
    private Item castScroll;
    private double castAimX;
    private double castAimY;
    // The refusal's red line and the updates it still shows, and why the last cast was refused.
    private String portalMessage;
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
    private List<TownPortal> portals = List.of();
    private TownPortal hoveredPortal;
    private String lastPortalLabel;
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
    private static final String[] STAGES = {"update", "movement", "explored", "terrain", "world", "minimap", "hud"};
    private final long[] stageNanos = new long[STAGES.length];
    private long stageStart;

    private void endStage(int stage) {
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
        updateAttack();
        // The player's totems stand in the way of the monsters' shots.
        effects.setTotems(player.getTotems());
        // Projectiles test the map's tiles (CollisionRules), not the terrain picture's sand,
        // so a Fireball crosses water and stops at rock.
        effects.update(instance.getMonsters(), instance.getContainers(), player, map, this::damage,
                hit -> player.takeHit(hit, damageRandom), this::hitContainer);
        // Molten Strike's balls are attack hits: each monster under one rolls to be hit.
        effects.updateBalls(instance.getMonsters(), (monster, hit, stats) -> {
            if (!hits(monster, Set.of(SkillTag.ATTACK))) {
                return false;
            }
            hitMonster(monster, hit, stats);
            return true;
        });
        // Shield Crush's waves too: each hit rolls on its own, also for a monster in two waves.
        effects.updateWaves(instance.getMonsters(), (monster, hit, stats) -> {
            if (!hits(monster, Set.of(SkillTag.ATTACK))) {
                return false;
            }
            hitMonster(monster, hit, stats);
            return true;
        });
        // Flamewood's Avenging Flames: a spell's hit, it never misses; a kill is the player's.
        effects.updateFlames(instance.getMonsters(), this::damage);
        // Spectral Throw's weapons fly out and back, hitting what they touch; then Prismatic Burst's effects take their
        // update, those its bursts placed on this update included (spec 107).
        updateThrownWeapons();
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
        updateArmaments();
        // Their effect follows them, and stops once one has faded (spec 106).
        effects.updateArmamentPlays();
        // After the monsters have moved: a bleeding one that moved this update bleeds more.
        updateBleeding();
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
        showGuardedHits();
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

    @Override
    public void draw(Canvas canvas) {
        ItemTooltip.forgetDrawn();
        if (treeScreen.isOpen()) {
            // The tree covers the whole screen: no need to draw the zone under it.
            treeScreen.draw(canvas, mouse.getX(), mouse.getY());
            return;
        }
        stageStart = System.nanoTime();
        camera.apply(canvas);
        terrain.draw(canvas, camera);
        endStage(3);
        // Objects lying on the ground first; standing ones are sorted with the characters.
        for (Decoration decoration : objects.visibleTo(camera)) {
            if (decoration.isFlat()) {
                decoration.draw(canvas);
            } else {
                drawQueue.add(decoration);
            }
        }
        // The exits' ramps lie on the ground like those objects (exitGround).
        for (ExitArt art : exitArts) {
            art.drawGround(canvas, camera.getX(), camera.getY(), Config.GAME_WIDTH, Config.GAME_HEIGHT);
        }
        // Broken barrels and the waypoint's stone floor lie flat like those objects; standing
        // barrels and chests are sorted with the characters. The stash or waypoint under the
        // mouse lights up.
        Container hoveredContainer = containerAt(mouse.getX(), mouse.getY());
        for (Container container : instance.getContainers()) {
            container.setMouseOver(container == hoveredContainer);
            if (!isNearScreen(container.getFootX(), container.getFootY())) {
                continue;
            }
            if (container.isFlat()) {
                container.draw(canvas);
            } else {
                drawQueue.add(container);
            }
        }
        // The exits' objects: closed while the exit can't be used (the Strand's gate until
        // Hillock dies), open after; read from the quest flags, so a return visit or a kept
        // instance shows the right one.
        for (ExitArt art : exitArts) {
            art.show(exitClosedReason(art.getExit()) == null);
            // The whole picture against the screen: it stands far above its ground point.
            if (art.getBounds().intersects(camera.getX(), camera.getY(), Config.GAME_WIDTH, Config.GAME_HEIGHT)) {
                drawQueue.add(art);
            }
        }
        // Items lie on the ground under the characters, their name labels come later on top.
        drawGroundItemPictures(canvas);
        // Fire bursts on the ground (Molten Strike), under the characters standing in them.
        effects.drawGround(canvas);
        // The Decoy Totems' ground effect (DecoyTotemArt), under the totems and the characters.
        for (List<Totem> totems : List.of(player.getTotems(), player.getSinkingTotems())) {
            for (Totem totem : totems) {
                if (isNearScreen(totem.getFeetX(), totem.getFeetY())) {
                    totem.drawGroundEffect(canvas);
                }
            }
        }
        // The walking point's marker; none on a monster being attacked.
        if (hasTarget && attackTarget == null) {
            canvas.drawCircle((int) targetX - 8, (int) targetY - 8, 16, TARGET);
        }
        // In the air (Leap Slam), a shadow stays on the ground under the player's feet.
        if (player.isInTheAir()) {
            canvas.drawArc((int) player.getFeetX() - AIR_SHADOW_WIDTH / 2, (int) player.getFeetY() - AIR_SHADOW_HEIGHT / 2,
                    AIR_SHADOW_WIDTH, AIR_SHADOW_HEIGHT, 0, 360, AIR_SHADOW);
        }
        for (Creature monster : instance.getMonsters()) {
            if (isNearScreen(monster)) {
                drawQueue.add(monster);
            }
        }
        for (Npc npc : npcs) {
            drawQueue.add(npc);
        }
        // The player's totems, sorted with the characters: the standing ones and those still sinking.
        totemsDrawn = 0;
        for (List<Totem> totems : List.of(player.getTotems(), player.getSinkingTotems())) {
            for (Totem totem : totems) {
                if (isNearScreen(totem.getFeetX(), totem.getFeetY())) {
                    drawQueue.add(totem);
                    totemsDrawn++;
                }
            }
        }
        // Holy Strike's armaments, sorted with the characters (those fading out too).
        for (int i = 0; i < armaments.size(); i++) {
            HolyArmament armament = armaments.get(i);
            if (isNearScreen(armament.getFeetX(), armament.getFeetY())) {
                drawQueue.add(armament);
            }
        }
        // The Portal cast's blue circle at the player's feet, filling as the cast goes on.
        if (isCastingPortal()) {
            drawCastCircle(canvas);
        }
        // The town portals, sorted with the characters; the one under the mouse brighter.
        hoveredPortal = inventoryPanel.getHeld() == null ? portalAt(mouse.getX(), mouse.getY()) : null;
        for (TownPortal portal : portals) {
            if (isNearScreen(portal.getFeetX(), portal.getFeetY())) {
                portal.setHovered(portal == hoveredPortal);
                drawQueue.add(portal);
            }
        }
        drawQueue.addAll(figures);
        drawQueue.add(player);
        drawQueue.draw(canvas);
        // In the air, over the characters: Spectral Throw's spinning weapons (Prismatic Burst's effect is drawn with
        // the other skills' plays, SkillEffects).
        for (int i = 0; i < thrownWeapons.size(); i++) {
            SpectralThrow thrown = thrownWeapons.get(i);
            if (isNearScreen(thrown.getX(), thrown.getY())) {
                thrown.draw(canvas);
            }
        }
        // The camera-facing part of the totems' effect, over the characters.
        for (List<Totem> totems : List.of(player.getTotems(), player.getSinkingTotems())) {
            for (Totem totem : totems) {
                if (isNearScreen(totem.getFeetX(), totem.getFeetY())) {
                    totem.drawAirEffect(canvas);
                }
            }
        }
        // The torches' flames (their light on the ground and objects is painted in already).
        if (torchLight != null) {
            torchLight.drawFlames(canvas, camera);
        }
        effects.draw(canvas, camera);
        // The world's light, before the life bars, numbers and labels, which stay readable.
        // It works on the screen's pixels, so the camera's transform doesn't matter here.
        drawLightPool(canvas);
        drawLifeBars(canvas);
        effects.drawNumbers(canvas, camera);
        // The NPCs' names over their heads, the one under the mouse brighter. A label the
        // talk window covers is left out: through the window's see-through body it would read
        // as part of the window's text.
        // The same for the zone's name, monster count and FPS lines under the minimap.
        Npc hoveredNpc = npcAt(mouse.getX(), mouse.getY());
        Rectangle window = talkPanel.bounds();
        Rectangle corner = inventoryPanel.isOpen() ? null : new Rectangle(cornerRight + Minimap.MARGIN - CORNER_INFO_WIDTH,
                Minimap.bottom(), CORNER_INFO_WIDTH, cornerLineY + 2 * LINE_GAP + 12 - Minimap.bottom());
        // And the quest tracker's lines (where the last frame drew them).
        Rectangle tracker = inventoryPanel.isOpen() ? null : hud.getLastTrackerBox();
        // And the FPS line left of the open inventory (fpsPlace), which a label would cross.
        Point fps = inventoryPanel.isOpen() ? fpsPlace() : null;
        Rectangle fpsLine = fps == null ? null : new Rectangle(fps.x - FPS_WIDTH, fps.y - LINE_GAP, FPS_WIDTH, LINE_GAP + 8);
        for (Npc npc : npcs) {
            Rectangle onScreen = labelOnScreen(npc.labelBounds());
            if ((window == null || !window.intersects(onScreen)) && (corner == null || !corner.intersects(onScreen))
                    && (tracker == null || !tracker.intersects(onScreen))
                    && (fpsLine == null || !fpsLine.intersects(onScreen))) {
                drawPinned(canvas, npc.labelBounds(), () -> npc.drawLabel(canvas, npc == hoveredNpc));
            }
        }
        // A chest's name while the mouse is over it (D02's labels); none under the talk window.
        if (hoveredContainer != null) {
            Rectangle onScreen = labelOnScreen(hoveredContainer.labelBounds());
            if (window == null || !window.intersects(onScreen)) {
                Container labelled = hoveredContainer;
                drawPinned(canvas, labelled.labelBounds(), () -> labelled.drawLabel(canvas));
            }
        }
        if (Config.DEBUG) {
            for (Decoration decoration : objects.visibleTo(camera)) {
                decoration.drawFootprint(canvas, FOOTPRINT);
            }
        }
        camera.reset(canvas);
        drawGroundItems(canvas);
        if (player.isDead()) {
            // The world goes dark behind the death panel; the HUD stays bright.
            deathPanel.drawDarkening(canvas);
        }
        endStage(4);
        drawHud(canvas);
        // The menu over every window, the HUD and the tooltips (only the loading screen covers it).
        escapeMenu.draw(canvas, mouse.getX(), mouse.getY());
        endStage(6);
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
        removeArmaments();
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

    // Where the FPS counter goes: its right end and its line, or null while the passive tree
    // covers the whole screen. Under the zone's name and monster line, right-aligned with
    // them; left of the inventory while it is open, so it never covers a window.
    public Point fpsPlace() {
        if (treeScreen.isOpen()) {
            return null;
        }
        if (inventoryPanel.isOpen()) {
            int x = inventoryPanel.getLeft() - Minimap.MARGIN;
            // A tooltip drawn this frame over that place (a bag item's, which reaches left of the
            // panel): the counter goes under the tooltip.
            Rectangle tip = ItemTooltip.getLastDrawn();
            if (tip != null && tip.intersects(new Rectangle(x - FPS_WIDTH, FPS_BESIDE_WINDOW_Y - LINE_GAP, FPS_WIDTH,
                    LINE_GAP))) {
                return new Point(x, tip.y + tip.height + LINE_GAP);
            }
            // The talk window reaching that corner (it hangs at the top middle): the line goes
            // under it instead of over its rows.
            Rectangle window = talkPanel.bounds();
            if (window != null && window.x + window.width > x - FPS_WIDTH && window.y < FPS_BESIDE_WINDOW_Y) {
                return new Point(x, window.y + window.height + LINE_GAP);
            }
            return new Point(x, FPS_BESIDE_WINDOW_Y);
        }
        return new Point(cornerRight, cornerLineY + 2 * LINE_GAP);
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

    private static double length(List<double[]> route) {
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
                swing();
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
    private void hitBarrelsInFront(double reach, double aimX, double aimY, Damage hit, boolean onlyNearest) {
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
        damage(monster, hit);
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
                GroundItem item = labelAt(mx, my);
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

    private GroundItem labelAt(int x, int y) {
        for (int i = labels.size() - 1; i >= 0; i--) {
            if (((Rectangle) labels.get(i)[1]).contains(x, y)) {
                return (GroundItem) labels.get(i)[0];
            }
        }
        return null;
    }

    // Test hook: the screen box of a ground item's label as last drawn, or null.
    public Rectangle labelBoxOf(GroundItem item) {
        for (Object[] label : labels) {
            if (label[0] == item) {
                return new Rectangle((Rectangle) label[1]);
            }
        }
        return null;
    }

    // Space: a plain swing toward the cursor (no gem, no mana). Skill bar keys (Q W E R T by
    // default, see SkillBar): the skill in that slot, held to repeat, if there is mana.
    // The animation plays at the skill's speed; part-way through, the skill takes effect.
    // In a town neither is used (W:Town): the press is only counted (refusedInTown).
    private void updateAttack() {
        // First, so a skill key held down can't start something else over the ended cast.
        finishCast();
        boolean attackPressed = gamePad.isAttackPressed();
        // Nothing else is used while Portal is cast (the cast goes on, spec 043).
        boolean free = player.canAct() && !isCastingPortal();
        if (attackPressed && !attackWasPressed && free) {
            if (area.isTown()) {
                refusedInTown++;
            } else {
                aim();
                swing();
            }
        }
        attackWasPressed = attackPressed;
        // No skill while the key binding screen waits for a key.
        if (free && inventoryPanel.getHeld() == null && !keyBindingPanel.isWaiting()) {
            useSkillFromBar();
        }
        if (!isCastingPortal()) {
            updateClickAttack();
        }
        // A bow shot's arrow leaves at its own moment (Player.BOW_RELEASE_SHARE, the game's contact stage).
        double moment = pendingSkill != null && pendingSkill.getTags().contains(SkillTag.SPELL) ? CAST_MOMENT
                : player.getAttackMoment();
        // A totem's or a warcry's cast has no moment part-way: finishCast places the totem, or lets
        // out the warcry, at the end.
        boolean wholeCast = pendingSkill != null && takesEffectAtCastEnd(pendingSkill.getType());
        updateFollowingStrikes();
        if (wholeCast) {
            if (player.getState() != Creature.State.ATTACK) {
                blowLanded = true;
            }
        } else if (!blowLanded && player.getState() == Creature.State.ATTACK && player.getStateProgress() >= moment) {
            blowLanded = true;
            // The weapon's swing at the moment the blow lands, hit or miss (the club or bare hands:
            // a blunt swing). A spell's cast makes none (skill sounds are a later item).
            if (moment == HIT_MOMENT) {
                SoundEffects.fire("swing");
            }
            if (pendingSkill == null) {
                plainBlows++;
                hitMonsters();
            } else {
                lastUseStrikeUpdates.clear();
                lastUseStrikeUpdates.add(updateCount);
                release(pendingSkill, pendingStats);
                // Double Strike: its other hit follows on the same swing (updateFollowingStrikes).
                strikesLeft = pendingStats.additionalHits;
                nextStrikeIn = STRIKE_GAP_UPDATES;
            }
        } else if (player.getState() != Creature.State.ATTACK) {
            blowLanded = true;
        }
    }

    // Double Strike's next hit: STRIKE_GAP_UPDATES after the one before, on the same swing, at the monster in
    // front then, with its own hit roll, damage roll, number, stun check and bleed roll (release). A swing cut
    // off (a stun, death) loses the hits still to come; nothing more is spent for them.
    private void updateFollowingStrikes() {
        if (strikesLeft <= 0) {
            return;
        }
        if (player.getState() != Creature.State.ATTACK || pendingSkill == null) {
            strikesLeft = 0;
            return;
        }
        nextStrikeIn--;
        if (nextStrikeIn > 0) {
            return;
        }
        strikesLeft--;
        nextStrikeIn = STRIKE_GAP_UPDATES;
        lastUseStrikeUpdates.add(updateCount);
        SoundEffects.fire("swing");
        release(pendingSkill, pendingStats);
    }

    // Test hooks: the update of each strike of the last strike use with more than one hit (Double Strike), the
    // strikes' hit rolls (a monster in reach, landed or missed) since the scene began, and the gap between two
    // strikes in updates.
    public List<Integer> getLastUseStrikeUpdates() {
        return lastUseStrikeUpdates;
    }

    public int getStrikeRolls() {
        return strikeRolls;
    }

    public static int strikeGapUpdates() {
        return STRIKE_GAP_UPDATES;
    }

    // Test hook: one use of a strike skill's numbers on a monster through the same path as release's strike
    // (for each of its 1 + additionalHits hits: the hit roll against the monster's evasion, the damage roll,
    // hitMonster with its bleed roll). Each hit's result: the damage rolled (null on a miss), the life the
    // monster lost, and whether it was made to bleed.
    public List<StrikeHit> strikeUseOnce(Monster monster, SkillStats stats, Set<SkillTag> tags) {
        List<StrikeHit> result = new java.util.ArrayList<>();
        for (int hit = 0; hit <= stats.additionalHits; hit++) {
            if (monster.isDead()) {
                break;
            }
            if (!hits(monster, tags)) {
                result.add(new StrikeHit(null, 0, false));
                continue;
            }
            double before = monster.getLife();
            Damage rolled = stats.rollHit(damageRandom);
            hitMonster(monster, rolled, stats);
            result.add(new StrikeHit(rolled, before - monster.getLife(), lastHitBled));
            afterStrikeHit(monster, stats);
        }
        return result;
    }

    // One hit of strikeUseOnce.
    public record StrikeHit(Damage rolled, double lifeLost, boolean bled) {
    }

    // The skills whose cast takes effect at its very end: Decoy Totem and the warcries.
    private static boolean takesEffectAtCastEnd(GemType type) {
        return type.summonsTotem() || type.isWarcry();
    }

    // The end of a whole cast: Decoy Totem puts the totem down where the cast aimed; a warcry taunts the
    // monsters around the player and gives its buff (Player.applyWarcry), and its ring shows on the
    // ground. A cast cut off (a stun, death) does nothing; its mana and cooldown are spent, as any skill's.
    private void finishCast() {
        if (blowLanded || pendingSkill == null || !takesEffectAtCastEnd(pendingSkill.getType())) {
            return;
        }
        Creature.State state = player.getState();
        if (state == Creature.State.ATTACK && player.getStateProgress() < 1) {
            return;
        }
        blowLanded = true;
        if (state != Creature.State.ATTACK && state != Creature.State.IDLE && state != Creature.State.WALK) {
            if (pendingSkill.getType().isWarcry()) {
                System.out.println("Warcry: " + pendingSkill.getType().getDisplayName() + " cut off (" + state
                        + "): no taunt, no buff");
            }
            return;
        }
        if (pendingSkill.getType().isWarcry()) {
            lastWarcry = player.applyWarcry(pendingSkill.getGem(), instance.getMonsters());
            warcriesCast++;
            // The game's cast effect at the feet (spec 092), or the old ring when it is off; the look only.
            effects.addWarcryCast(pendingSkill.getType(), player.getFeetX(), player.getFeetY(), Warcry.RADIUS,
                    pendingSkill.getType() == GemType.INTIMIDATING_CRY ? INTIMIDATING_RING : ENDURING_RING);
        } else {
            lastTotem = player.placeTotem(pendingSkill.getGem(), totemX, totemY);
            totemsPlaced++;
            // With Flamewood linked when the cast started, the totem answers enemy hits with Avenging Flame.
            if (pendingStats != null && pendingStats.flamewoodLevel > 0) {
                lastTotem.makeFlamewood(pendingStats.flamewoodLevel, this::launchAvengingFlame);
            }
        }
    }

    // Flamewood: a totem hit by `attacker` launches Avenging Flame at the point the attacker stands on
    // now (the tables only say "on a target": reference F5, unverified). Its fire damage is the gem
    // level's share of the totem's maximum life (not its current life), the same for every monster in
    // the radius (the stat has no spread); its radius is 13 units plus the level's extra units.
    private void launchAvengingFlame(Totem totem, Monster attacker) {
        int level = totem.getFlamewoodLevel();
        double fire = GemType.flamewoodDamagePercent(level) / 100 * totem.getMaximumLife();
        SkillEffects.AvengingFlame flame = effects.launchFlame(totem, attacker.getFeetX(), attacker.getFeetY(),
                GemType.flamewoodRadius(level), fire, attacker);
        avengingFlames.add(flame);
        // Only the recent ones are kept for the hooks.
        if (avengingFlames.size() > 100) {
            avengingFlames.remove(0);
        }
    }

    // Test hook: every Avenging Flame launched in this zone, oldest first (where each lands, its radius,
    // its damage, and once landed the monsters it burned with the life each lost).
    public List<SkillEffects.AvengingFlame> getAvengingFlames() {
        return avengingFlames;
    }

    public int countFlamesInFlight() {
        return effects.countFlames();
    }

    // Test hooks: what the last warcry did at the end of its cast (null before the first), and how
    // many warcry casts have ended.
    public Player.WarcryUse getLastWarcry() {
        return lastWarcry;
    }

    public int getWarcriesCast() {
        return warcriesCast;
    }

    // Where a use of a totem skill now would put the totem: the cursor, or the point at the
    // placement range on the line to it; null if that point is not open ground (rock, deep water,
    // a standing object). The game walks the player into range first (reference F7): here the
    // simple version (spec 055).
    public double[] totemSpot() {
        double dx = camera.toWorldX(mouse.getX()) - player.getFeetX();
        double dy = camera.toWorldY(mouse.getY()) - player.getFeetY();
        double distance = Math.hypot(dx, dy);
        double scale = distance > Totem.PLACEMENT_RANGE ? Totem.PLACEMENT_RANGE / distance : 1;
        double x = player.getFeetX() + dx * scale;
        double y = player.getFeetY() + dy * scale;
        return isOpenGround(x, y) ? new double[]{x, y} : null;
    }

    // Test hooks: the last totem put down, how many were, and whether the last totem use was
    // refused for its spot.
    public Totem getLastTotem() {
        return lastTotem;
    }

    public int getTotemsPlaced() {
        return totemsPlaced;
    }

    public int getTotemsDrawn() {
        return totemsDrawn;
    }

    // The live particles of every totem's ground effect (standing and sinking totems; a gone totem has none).
    public int countTotemEffectParticles() {
        int live = 0;
        for (List<Totem> totems : List.of(player.getTotems(), player.getSinkingTotems())) {
            for (Totem totem : totems) {
                live += totem.countEffectParticles();
            }
        }
        return live;
    }

    public boolean wasLastTotemRefused() {
        return lastTotemRefused;
    }

    private void aim() {
        aimX = camera.toWorldX(mouse.getX()) - player.getFeetX();
        aimY = camera.toWorldY(mouse.getY()) - player.getFeetY();
        player.face(Facing.fromVector(aimX, aimY));
        hasTarget = false;
        attackTarget = null;
    }

    // The plain swing (no gem, no mana) toward the aim. The animation is played so it lasts
    // the weapon's attack time (WeaponTypes Speed, or the class's bare hands: 690 ms for the
    // Driftwood Club, 833 ms unarmed), as skills play at their own speed.
    private void swing() {
        double wanted = UPDATES_PER_SECOND * player.getExactAttackTimeMillis() / 1000.0;
        player.useBowShot(false);
        player.playAttack(player.getStateDuration(Creature.State.ATTACK) / wanted);
        pendingSkill = null;
        blowLanded = false;
        strikesLeft = 0;
        swingCount++;
    }

    // The left button as the attack button. A target from a click: walk until its feet are
    // within the player's reach, then face it and swing whenever the swing is ready; walk
    // after it again if it leaves the reach. Shift held with the button down: swing toward
    // the cursor where the player stands, with no target.
    private void updateClickAttack() {
        boolean held = mouse.isLeftPressed() && !clickTaken;
        if (attackTarget != null) {
            boolean gone = attackTarget.isDead() || player.isDead() || !instance.getMonsters().contains(attackTarget);
            // Released: the lock ends (the swing in progress finishes), unless a quick click
            // hasn't swung at it yet.
            if (gone || (!held && swungAtTarget)) {
                attackTarget = null;
                hasTarget = false;
                route = null;
                if (gone && held) {
                    // The press was spent on that monster: no walking to the cursor until it
                    // is released.
                    clickTaken = true;
                }
                return;
            }
            double dx = attackTarget.getFeetX() - player.getFeetX();
            double dy = attackTarget.getFeetY() - player.getFeetY();
            if (Math.hypot(dx, dy) <= player.getReach()) {
                hasTarget = false;
                route = null;
                if (player.canAct() && area.isTown()) {
                    refusedInTown++;
                } else if (player.canAct()) {
                    aimX = dx;
                    aimY = dy;
                    player.face(Facing.fromVector(dx, dy));
                    swing();
                    swungAtTarget = true;
                }
            } else {
                // Out of reach: its feet are the walking point (updateMovement walks there).
                targetX = attackTarget.getFeetX();
                targetY = attackTarget.getFeetY();
                hasTarget = true;
            }
            return;
        }
        if (held && gamePad.isStandStillPressed() && !player.isDead()) {
            hasTarget = false;
            route = null;
            pickingUp = null;
            if (player.canAct() && inventoryPanel.getHeld() == null && area.isTown()) {
                refusedInTown++;
            } else if (player.canAct() && inventoryPanel.getHeld() == null) {
                aimX = camera.toWorldX(mouse.getX()) - player.getFeetX();
                aimY = camera.toWorldY(mouse.getY()) - player.getFeetY();
                player.face(Facing.fromVector(aimX, aimY));
                swing();
            }
        }
    }

    // Plain swings started since the zone was made (capture scenarios count them).
    public int getSwingCount() {
        return swingCount;
    }

    // Blows of plain swings that came down (hit or miss) since the zone was made.
    public int getPlainBlowCount() {
        return plainBlows;
    }

    // Updates in which a skill or attack was asked for in a town and refused (capture scenarios).
    public int getRefusedInTown() {
        return refusedInTown;
    }

    // Updates in which a skill key was pressed but its gem is switched off (requirements).
    public int getRefusedDisabled() {
        return refusedDisabled;
    }

    // Test hooks: Burning Arrow's arrows launched, and the arrow hit rolls that hit and missed.
    public int getArrowsLaunched() {
        return arrowsLaunched;
    }

    public int getArrowHits() {
        return arrowHits;
    }

    public int getArrowMisses() {
        return arrowMisses;
    }

    // Updates in which a skill key was pressed while that skill's cooldown ran, and the instant
    // skills used (capture scenarios).
    public int getRefusedOnCooldown() {
        return refusedOnCooldown;
    }

    public int getUsedInstant() {
        return usedInstant;
    }

    // Aura switches made from the skill bar, and the ones refused for want of mana (capture scenarios).
    public int getAuraSwitches() {
        return auraSwitches;
    }

    public int getAuraRefusedNoMana() {
        return auraRefusedNoMana;
    }

    // Skill effects now in the zone (capture scenarios count them).
    public SkillEffects getEffects() {
        return effects;
    }

    // The monster a left click is attacking, or null (capture scenarios).
    public Monster getAttackTarget() {
        return attackTarget;
    }

    private void useSkillFromBar() {
        SkillBar bar = player.getSkillBar();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            if (!gamePad.isKeyPressed(bar.getKey(slot))) {
                if (heldAuraSlot == slot) {
                    heldAuraSlot = -1;
                }
                continue;
            }
            Skill skill = bar.skillIn(slot, player.getSkills());
            if (skill == null) {
                continue;
            }
            boolean aura = skill.getType().isAura();
            if (aura && heldAuraSlot == slot) {
                continue;
            }
            // No skill can be used in a town: nothing is cast and no mana is spent.
            if (area.isTown()) {
                refusedInTown++;
                return;
            }
            // A gem whose requirements are not met is switched off: the key does nothing.
            if (!player.isGemEnabled(skill.getGem())) {
                if (!lastUseRefusedDisabled) {
                    System.out.println("Skill: " + skill.getType().getDisplayName() + " not used: gem disabled ("
                            + Requirements.of(skill.getGem()).unmet(player) + " not met)");
                }
                lastUseRefusedDisabled = true;
                refusedDisabled++;
                continue;
            }
            lastUseRefusedDisabled = false;
            // A skill that needs a shield (Shield Crush) is not used without one, nor one with a
            // weapon it doesn't allow (Ground Slam with a sword): no mana is spent, and the line
            // in the middle of the screen says why.
            String weaponLine = skill.getType().unmetWeaponLine(player);
            if (weaponLine != null) {
                lastUseNeededShield |= weaponLine.equals(GemType.REQUIRES_SHIELD);
                lastUseRefusedWeapon |= !weaponLine.equals(GemType.REQUIRES_SHIELD);
                closedLine = weaponLine;
                closedLineLeft = CLOSED_LINE_UPDATES;
                continue;
            }
            // A totem goes where the cursor is, at most the placement range away; on rock or
            // water nothing is cast and no mana is spent, and the line says why.
            double[] spot = null;
            if (skill.getType().summonsTotem() && !player.isOnCooldown(skill.getGem())) {
                spot = totemSpot();
                if (spot == null) {
                    lastTotemRefused = true;
                    closedLine = NO_ROOM_FOR_TOTEM;
                    closedLineLeft = CLOSED_LINE_UPDATES;
                    continue;
                }
            }
            // A charge runs toward the cursor, at most its maximum distance; one whose open way
            // (before rock or deep water) is shorter than CHARGE_SHORTEST is refused: no mana is
            // spent, and the line says why.
            double chargeLength = 0;
            // A jump goes toward the cursor, kept between its shortest and longest length; one with
            // no open ground to land on (on the line, toward the start) is refused the same way.
            double[] landing = null;
            if (skill.getType().isJump()) {
                landing = leapLanding();
                if (landing == null) {
                    leapsRefused++;
                    closedLine = NO_LANDING;
                    closedLineLeft = CLOSED_LINE_UPDATES;
                    continue;
                }
            } else if (skill.getType().isMovement()) {
                chargeLength = chargeLength();
                if (chargeLength <= 0) {
                    chargesRefusedShort++;
                    closedLine = CHARGE_TOO_SHORT;
                    closedLineLeft = CLOSED_LINE_UPDATES;
                    continue;
                }
            }
            SkillStats stats = skill.computeStats(player);
            Player.SkillUse use = player.useSkill(skill, stats);
            if (aura) {
                // One switch (or refusal) per press: the key must be let go before the next.
                heldAuraSlot = slot;
            }
            if (aura && use == Player.SkillUse.NO_MANA) {
                // Not enough mana left to reserve: the aura stays off, the line says why.
                System.out.println("Skill: " + skill.getType().getDisplayName() + " not switched on: not enough mana ("
                        + String.format(java.util.Locale.ROOT, "%.1f", player.getMana()) + " of "
                        + skill.getType().getManaReservation(skill.getGem().getGemLevel()) + ")");
                auraRefusedNoMana++;
                closedLine = Player.NOT_ENOUGH_MANA;
                closedLineLeft = CLOSED_LINE_UPDATES;
                continue;
            }
            if (use == Player.SkillUse.ON_COOLDOWN) {
                // Nothing spent, nothing played: the line says why (once per press in the console).
                if (!lastUseOnCooldown) {
                    System.out.println("Skill: " + skill.getType().getDisplayName() + " not used: on cooldown ("
                            + String.format(java.util.Locale.ROOT, "%.1f", player.cooldownSecondsLeft(skill.getGem()))
                            + " s left)");
                }
                lastUseOnCooldown = true;
                refusedOnCooldown++;
                closedLine = Player.ON_COOLDOWN;
                closedLineLeft = CLOSED_LINE_UPDATES;
                continue;
            }
            lastUseOnCooldown = false;
            if (use == Player.SkillUse.NO_LIFE) {
                // Lifetap: the life is not above the cost; nothing is spent, no swing, the line says why.
                refusedNoLife++;
                closedLine = NOT_ENOUGH_LIFE;
                closedLineLeft = CLOSED_LINE_UPDATES;
                continue;
            }
            if (use != Player.SkillUse.USED) {
                continue;
            }
            player.noteSkillUsed(skill.getGem());
            skill.use(player, stats);
            if (skill.getType().isInstant()) {
                // An instant skill (Steelskin, an aura's switch) has taken effect: no swing, the player
                // keeps walking.
                usedInstant++;
                auraSwitches += aura ? 1 : 0;
                return;
            }
            aim();
            if (stats.leap) {
                // No wind-up either: the jump starts in this update (updateMovement).
                startLeap(skill, stats, landing);
                return;
            }
            if (stats.charge) {
                // No wind-up: the run starts in this update (updateMovement) and plays the run pose.
                startCharge(skill, stats, chargeLength);
                return;
            }
            if (spot != null) {
                // The cast faces the spot; the totem appears when the cast ends (finishCast).
                lastTotemRefused = false;
                totemX = spot[0];
                totemY = spot[1];
                if (Math.hypot(totemX - player.getFeetX(), totemY - player.getFeetY()) >= 1) {
                    aimX = totemX - player.getFeetX();
                    aimY = totemY - player.getFeetY();
                    player.face(Facing.fromVector(aimX, aimY));
                }
            }
            double wanted = UPDATES_PER_SECOND / Math.max(0.1, stats.usesPerSecond);
            // An arrow skill plays the bow shot, Spectral Throw the weapon throw (each with its own release moment), any
            // other the swing.
            player.useAttackSheet(skill.getType().firesArrows(), stats.thrownWeapon);
            player.playAttack(player.getStateDuration(Creature.State.ATTACK) / wanted);
            pendingSkill = skill;
            pendingStats = stats;
            blowLanded = false;
            strikesLeft = 0;
            return;
        }
    }

    // The skill takes effect: a strike hits the nearest monster in front, an area skill
    // every monster in its wedge, a projectile skill fires its projectiles. A strike is
    // tested first: Molten Strike's Projectile and Area tags are for its balls, thrown from
    // the monster its strike hit (none on a miss).
    private void release(Skill skill, SkillStats stats) {
        double angle = Math.atan2(aimY, aimX);
        Set<SkillTag> tags = skill.getTags();
        lastStrikeLanded = false;
        lastMagmaBalls = List.of();
        if (stats.shieldWaves) {
            // Shield Crush: the swipe sends its three waves toward the aim; each hits when it
            // goes out (SkillEffects.updateWaves, later in this update for the first).
            lastWaves = effects.sendWaves(player.getFeetX(), player.getFeetY(), angle, stats);
            hitBarrelsInFront(lastWaves.get(lastWaves.size() - 1).getReach(), aimX, aimY,
                    stats.rollHit(damageRandom), false);
        } else if (tags.contains(SkillTag.STRIKE)) {
            Monster target = strikeTarget();
            lastStruck = new java.util.ArrayList<>();
            lastSplashed = new java.util.ArrayList<>();
            strikeRolls += target != null ? 1 : 0;
            if (target != null && hits(target, tags)) {
                lastStrikeLanded = true;
                // Double Strike's effect against a bleeding monster: bleeding as this strike lands (before its own
                // bleed roll).
                boolean bledBefore = target.isBleeding();
                Damage hit = stats.rollHit(damageRandom);
                hitMonster(target, hit, stats);
                lastStruck.add(new Struck(target, hit, false));
                afterStrikeHit(target, stats);
                double blow = Math.atan2(target.getFeetY() - player.getFeetY(), target.getFeetX() - player.getFeetX());
                if (skill.getType() == GemType.DOUBLE_STRIKE) {
                    // The game's slash at the struck monster's feet (DoubleStrikeArt, spec 105): the first strike's
                    // file, or the second's (its place in this use's strikes).
                    effects.addDoubleStrikeHit(target.getFeetX(), target.getFeetY(), blow,
                            lastUseStrikeUpdates.size() - 1, bledBefore);
                } else if (skill.getType() == GemType.VIPER_STRIKE) {
                    // The game's poison strike at the struck monster's feet, and its orb while the poison this hit
                    // put on it ticks (ViperStrikeArt, spec 105).
                    effects.addViperHit(target.getFeetX(), target.getFeetY(), blow);
                    if (lastHitPoisoned) {
                        effects.addViperOrb(target, blow);
                    }
                } else if (skill.getType() == GemType.HOLY_STRIKE
                        && GemType.HOLY_STRIKE.allowsWeaponClass(player.getWeaponClass())) {
                    // The game's strike (HolyStrikeArt, spec 106): its trails swept along the swing that just ended,
                    // from her feet to the struck monster's, over the attack's updates so far.
                    effects.addHolyStrikeHit(player.getFeetX(), player.getFeetY(), target.getFeetX(), target.getFeetY(),
                            blow, player.getStateUpdates() * ParticlePlayer.SECONDS_PER_UPDATE);
                }
                if (skill.getType() == GemType.HEAVY_STRIKE) {
                    // The game's hit on the body (HeavyStrikeArt, spec 082), the blow going from the player.
                    effects.addStrikeImpact(target.getFeetX(),
                            target.getFeetY() - HeavyStrikeArt.BODY_SHARE * target.getHeadHeight(),
                            Math.atan2(target.getFeetY() - player.getFeetY(), target.getFeetX() - player.getFeetX()));
                }
                if (stats.spiritStrikes > 0) {
                    // Ancestral Call: the same swing strikes other monsters at once.
                    effects.addStrikeMark(target.getFeetX(), target.getFeetY(), false);
                    spiritStrikes(target, stats, tags);
                }
                if (stats.splashRadius > 0) {
                    // Melee Splash: each monster the swing hit splashes the ones around it.
                    splash(stats, tags);
                }
                if (stats.strikeBalls > 0) {
                    // The molten strike's hit on the monster it hits (the game's heavy_molten_strike_hit effect at
                    // its feet, facing along the swing).
                    effects.addMoltenHit(target.getFeetX(), target.getFeetY(),
                            Math.atan2(target.getFeetY() - player.getFeetY(), target.getFeetX() - player.getFeetX()));
                    // Multiple Projectiles' extra projectiles are extra balls, as in the game.
                    lastMagmaBalls = effects.throwBalls(target.getFeetX(), target.getFeetY(),
                            stats.strikeBalls + stats.projectiles - 1, stats,
                            1 - GemType.MOLTEN_STRIKE_BALL_LESS_DAMAGE / 100.0, map);
                }
            } else if (target == null) {
                hitBarrelsInFront(ATTACK_REACH, aimX, aimY, stats.rollHit(damageRandom), true);
            }
            fortifyIfStruck(stats);
        } else if (skill.getType().firesArrows()) {
            // Burning Arrow: one arrow (more with Multiple Projectiles, fanned as the Fireball's) from her feet
            // toward the aim, drawn at the bow's height, and the muzzle flash at the bow. Its hits are attack hits
            // (arrowHit: they roll against the monster's evasion, and may ignite).
            double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
            double lift = player.getBowReleaseLift();
            effects.addMuzzleFlash(player.getFeetX() + Math.cos(angle) * Player.bowReleaseForward(),
                    player.getFeetY() + Math.sin(angle) * Player.bowReleaseForward(), lift, angle);
            for (int i = 0; i < stats.projectiles; i++) {
                double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
                effects.addArrowNow(player.getFeetX(), player.getFeetY(), angle + offset, stats, lift);
                arrowsLaunched++;
            }
        } else if (stats.thrownWeapon) {
            // Spectral Throw: a spectral copy of the weapon flies toward the aim and back (updateThrownWeapons).
            throwWeapons(angle, stats);
        } else if (tags.contains(SkillTag.PROJECTILE)) {
            double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
            for (int i = 0; i < stats.projectiles; i++) {
                double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
                // Fired before the projectiles move (no loop over them is running), so it
                // joins at once and flies in this same update, as it always did.
                effects.addProjectileNow(player.getFeetX(), player.getFeetY(), angle + offset, stats);
            }
        } else if (tags.contains(SkillTag.AREA)) {
            // Ground Slam: every monster in the wedge rolls its own hit, raised the more the
            // closer it stands (SkillStats.closeTargetMultiplier).
            double radius = slamRadius(stats);
            double half = Math.toRadians(SLAM_HALF_ANGLE_DEGREES);
            if (skill.getType() == GemType.GROUND_SLAM) {
                // The game's dust, shock wave and rubble (GroundSlamArt, spec 082).
                effects.addSlam(player.getFeetX(), player.getFeetY(), radius, angle, half);
            } else {
                effects.addFlash(player.getFeetX(), player.getFeetY(), radius, angle, half);
            }
            List<Slammed> slammed = new java.util.ArrayList<>();
            for (Monster monster : instance.getMonsters()) {
                double dx = monster.getFeetX() - player.getFeetX();
                double dy = monster.getFeetY() - player.getFeetY();
                double distance = Math.hypot(dx, dy);
                double off = Math.abs(Math.atan2(Math.sin(Math.atan2(dy, dx) - angle), Math.cos(Math.atan2(dy, dx) - angle)));
                if (distance > radius || off > half || monster.isDead()) {
                    continue;
                }
                if (hits(monster, tags)) {
                    Damage rolled = stats.rollHit(damageRandom);
                    Damage hit = rolled.times(stats.closeTargetMultiplier(distance, radius));
                    hitMonster(monster, hit, stats);
                    slammed.add(new Slammed(monster, distance, rolled, hit));
                } else {
                    slammed.add(new Slammed(monster, distance, null, null));
                }
            }
            lastSlammed = slammed;
            hitBarrelsInFront(radius, aimX, aimY, stats.rollHit(damageRandom), false);
        } else {
            Monster target = strikeTarget();
            if (target != null && hits(target, tags)) {
                hitMonster(target, stats.rollHit(damageRandom), stats);
                afterStrikeHit(target, stats);
            } else if (target == null) {
                hitBarrelsInFront(ATTACK_REACH, aimX, aimY, stats.rollHit(damageRandom), true);
            }
        }
    }

    // How long a charge used now would be: the cursor's distance, at most the maximum distance; 0 when
    // its open way (before rock, deep water or a standing object) is shorter than CHARGE_SHORTEST.
    private double chargeLength() {
        double toX = camera.toWorldX(mouse.getX());
        double toY = camera.toWorldY(mouse.getY());
        double length = Math.min(Math.hypot(toX - player.getFeetX(), toY - player.getFeetY()),
                GemType.CHARGE_MAXIMUM_DISTANCE);
        double open = Dash.openLength(ground, player.getFeetX(), player.getFeetY(), toX, toY, length, BODY_RADIUS,
                CHARGE_WAY_CHECK);
        return length < GemType.CHARGE_SHORTEST || open < GemType.CHARGE_SHORTEST ? 0 : length;
    }

    // Shield Charge: the player runs toward the cursor at the movement speed raised by the gem's
    // bonus (90% at level 1). Mana was spent by the use; no cooldown.
    private void startCharge(Skill skill, SkillStats stats, double length) {
        double toX = camera.toWorldX(mouse.getX());
        double toY = camera.toWorldY(mouse.getY());
        double speed = player.getSpeed() * (1 + stats.chargeSpeedBonus / 100);
        Dash dash = new Dash(player.getFeetX(), player.getFeetY(), toX, toY, length, speed);
        // The game's charge effect (shield_charge_003) at the player's feet as the run starts (spec 091); the look
        // only.
        chargeDashPlay = effects.addChargeDash(player.getFeetX(), player.getFeetY(), Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()));
        player.startDash(dash);
        chargeSkill = skill;
        chargeStats = stats;
        charge = new Charge(dash, toX, toY);
        hasTarget = false;
        route = null;
        attackTarget = null;
        pickingUp = null;
        // The table's attack time is not used by the charge (spec 056): only written down.
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: %s charge of %.0f px at %.2f px per update "
                        + "(attack time %d ms in the table, not used)", skill.getType().getDisplayName(), length, speed,
                GemType.CHARGE_ATTACK_TIME_MILLIS));
    }

    // One update of the charge going on: each living monster the body would touch at the next point
    // is pushed aside and takes the charge's hit (once per monster per charge); a unique monster,
    // or one with no room to be pushed to, stops the charge there. A stun (or death) ends it with
    // nothing more. Clicks and skill keys do nothing meanwhile (Player.canAct, updateKeys).
    private void updateCharge() {
        Dash dash = player.getDash();
        hasTarget = false;
        route = null;
        attackTarget = null;
        pickingUp = null;
        Creature.State state = player.getState();
        if (state != Creature.State.WALK && state != Creature.State.IDLE) {
            dash.stop(Dash.End.INTERRUPTED);
            finishCharge(false);
            return;
        }
        Dash.Step step = dash.next(player, ground, BODY_RADIUS);
        double travelledThere = dash.getTravelled() + Math.hypot(step.x() - player.getFeetX(), step.y() - player.getFeetY());
        for (Monster monster : instance.getMonsters()) {
            if (monster.isDead() || charge.wasHit(monster)
                    || Math.hypot(monster.getFeetX() - step.x(), monster.getFeetY() - step.y()) >= CHARGE_CONTACT) {
                continue;
            }
            double[] from = {monster.getFeetX(), monster.getFeetY()};
            if (monster.isUnique() || !pushAside(monster, dash, step)) {
                charge.blockedBy = monster;
                dash.stop(Dash.End.BLOCKED);
                break;
            }
            chargeHit(monster, travelledThere, from, false);
        }
        if (!dash.isOver()) {
            dash.take(player, step);
            charge.runUpdates += player.getState() == Creature.State.WALK ? 1 : 0;
            // The dash part's emitters follow the feet.
            if (chargeDashPlay != null) {
                chargeDashPlay.moveTo(player.getFeetX(), player.getFeetY());
            }
        }
        if (dash.isOver()) {
            finishCharge(true);
        }
    }

    // Moves a monster off the charge's line, to the side it stands on (a monster right on the line:
    // each side in turn): CHARGE_PUSH px, or less down to CHARGE_PUSH_LEAST where rock is closer, the
    // other side when that side has no room. False when neither side has room.
    private boolean pushAside(Monster monster, Dash dash, Dash.Step step) {
        double sideX = -dash.getDirectionY();
        double sideY = dash.getDirectionX();
        double offset = (monster.getFeetX() - step.x()) * sideX + (monster.getFeetY() - step.y()) * sideY;
        int first = offset > 1e-6 ? 1 : offset < -1e-6 ? -1 : (pushSide = -pushSide);
        for (int side : new int[]{first, -first}) {
            for (double amount = GemType.CHARGE_PUSH; amount >= CHARGE_PUSH_LEAST - 1e-9; amount -= CHARGE_PUSH_CHECK) {
                if (isClearWay(monster.getFeetX(), monster.getFeetY(), sideX * side, sideY * side, amount)) {
                    monster.placeAt(monster.getFeetX() + sideX * side * amount, monster.getFeetY() + sideY * side * amount);
                    return true;
                }
            }
        }
        return false;
    }

    // True if a monster can stand at every point of the way from (x, y), `length` px along (dx, dy).
    private boolean isClearWay(double x, double y, double dx, double dy, double length) {
        for (double along = CHARGE_PUSH_CHECK; along < length + CHARGE_PUSH_CHECK; along += CHARGE_PUSH_CHECK) {
            double at = Math.min(along, length);
            if (!ground.canStandAt(x + dx * at, y + dy * at, MONSTER_RADIUS)) {
                return false;
            }
        }
        return true;
    }

    // One hit of the charge on a monster: the shield's damage times the distance bonus, and the
    // monster's stun threshold lowered by the distance share (GemType.chargeDamageMultiplier,
    // chargeStunReduction), through the usual hit path (the attack roll, the stun roll, bleeding).
    private void chargeHit(Monster monster, double travelled, double[] from, boolean slam) {
        SkillStats hitStats = chargeStats.withDamageTimes(GemType.chargeDamageMultiplier(travelled));
        hitStats.stunThresholdReduction = GemType.chargeStunReduction(travelled);
        Damage hit = null;
        if (hits(monster, chargeSkill.getTags())) {
            hit = hitStats.rollHit(damageRandom);
            hitMonster(monster, hit, hitStats);
        }
        ChargeHit record = new ChargeHit(monster, travelled, GemType.chargeDamageMultiplier(travelled),
                hitStats.stunThresholdReduction, hit, from[0], from[1], monster.getFeetX(), monster.getFeetY(), slam);
        (slam ? charge.slamHits : charge.hits).add(record);
    }

    // The charge is over: at its end (its length run, rock reached, or a monster too big to push) a
    // slam hits every living monster within CHARGE_SLAM_RADIUS of the player once, with the whole
    // distance's bonus; a stun ends it with no slam. The player stands in place, facing the same way.
    private void finishCharge(boolean slam) {
        Dash dash = player.getDash();
        player.endDash();
        charge.endX = player.getFeetX();
        charge.endY = player.getFeetY();
        double radius = GemType.CHARGE_SLAM_RADIUS * Math.sqrt(chargeStats.areaMultiplier);
        // The dash part stops emitting; with the slam, the file's end part plays here (or the old flash when the
        // effect is off).
        effects.addChargeEnd(player.getFeetX(), player.getFeetY(), radius, Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()), slam, chargeDashPlay);
        chargeDashPlay = null;
        if (slam) {
            for (Monster monster : instance.getMonsters()) {
                if (!monster.isDead() && Math.hypot(monster.getFeetX() - player.getFeetX(),
                        monster.getFeetY() - player.getFeetY()) <= radius) {
                    chargeHit(monster, dash.getTravelled(), new double[]{monster.getFeetX(), monster.getFeetY()}, true);
                }
            }
        }
        if (player.getState() == Creature.State.WALK) {
            player.stop();
        }
        charge.finished = true;
        chargeSkill = null;
        chargeStats = null;
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: charge over (%s) after %.1f px in %d updates; "
                + "%d pushed and hit, %d hit by the slam", dash.getEnd(), dash.getTravelled(), dash.getUpdates(),
                charge.hits.size(), charge.slamHits.size()));
    }

    // Test hooks: the charge going on or the last one, the uses refused for a way too short, and
    // the clicks on the world made during a charge.
    public Charge getCharge() {
        return charge;
    }

    public int getChargesRefusedShort() {
        return chargesRefusedShort;
    }

    public int getClicksDuringCharge() {
        return clicksDuringCharge;
    }

    // One hit of a charge: the monster, how far the charge had gone, the damage multiplier and the
    // stun threshold reduction (%) of that distance, the hit (null: the attack missed), where the
    // monster stood before and after its push (the same for the slam's hits).
    public record ChargeHit(Monster monster, double travelled, double multiplier, double stunReduction, Damage hit,
                            double fromX, double fromY, double toX, double toY, boolean slam) {
    }

    // What one charge did: its run (Dash), the cursor point it went for, the monsters pushed and hit
    // on the way, the ones hit by the end slam, the monster that stopped it (or null), the updates
    // in the run pose, and where it ended.
    public static final class Charge {
        private final Dash dash;
        private final double targetX;
        private final double targetY;
        private final List<ChargeHit> hits = new java.util.ArrayList<>();
        private final List<ChargeHit> slamHits = new java.util.ArrayList<>();
        private Monster blockedBy;
        private int runUpdates;
        private double endX;
        private double endY;
        private boolean finished;

        Charge(Dash dash, double targetX, double targetY) {
            this.dash = dash;
            this.targetX = targetX;
            this.targetY = targetY;
        }

        boolean wasHit(Monster monster) {
            for (ChargeHit hit : hits) {
                if (hit.monster() == monster) {
                    return true;
                }
            }
            return false;
        }

        public Dash getDash() {
            return dash;
        }

        public double getTargetX() {
            return targetX;
        }

        public double getTargetY() {
            return targetY;
        }

        public List<ChargeHit> getHits() {
            return java.util.Collections.unmodifiableList(hits);
        }

        public List<ChargeHit> getSlamHits() {
            return java.util.Collections.unmodifiableList(slamHits);
        }

        public Monster getBlockedBy() {
            return blockedBy;
        }

        public int getRunUpdates() {
            return runUpdates;
        }

        public double getEndX() {
            return endX;
        }

        public double getEndY() {
            return endY;
        }

        public boolean isFinished() {
            return finished;
        }
    }

    // Where a jump used now would land: {cursor x, cursor y, wanted length, landing length}. The
    // wanted length is the cursor's distance kept between GemType.LEAP_SHORTEST and LEAP_LONGEST; the
    // landing length is that, or (no open ground there) the farthest open point at least
    // LEAP_LANDING_BACK px nearer. Null when no point of the line is open ground.
    private double[] leapLanding() {
        double toX = camera.toWorldX(mouse.getX());
        double toY = camera.toWorldY(mouse.getY());
        if (Math.hypot(toX - player.getFeetX(), toY - player.getFeetY()) < 1) {
            // The cursor on the player's feet: the jump goes the way the player faces.
            double angle = Math.toRadians(player.getFacing().degrees());
            toX = player.getFeetX() + Math.cos(angle);
            toY = player.getFeetY() + Math.sin(angle);
        }
        double wanted = Math.max(GemType.LEAP_SHORTEST, Math.min(GemType.LEAP_LONGEST,
                Math.hypot(toX - player.getFeetX(), toY - player.getFeetY())));
        double landed = Dash.landingLength(ground, player.getFeetX(), player.getFeetY(), toX, toY, wanted, BODY_RADIUS,
                GemType.LEAP_LANDING_BACK, CHARGE_WAY_CHECK);
        return landed <= 0 ? null : new double[]{toX, toY, wanted, landed};
    }

    // Leap Slam: the player jumps toward the cursor, over monsters, totems, rock and water, to the
    // landing point, in LEAP_UPDATES whatever the length. Mana was spent by the use; no cooldown.
    private void startLeap(Skill skill, SkillStats stats, double[] landing) {
        Dash dash = Dash.jump(player.getFeetX(), player.getFeetY(), landing[0], landing[1], landing[3], LEAP_UPDATES,
                GemType.LEAP_ARC);
        // The game's leap effect (leapslam rig.ao) at the player's feet as the jump starts (spec 090).
        leapTakeoff = effects.addLeapTakeoff(player.getFeetX(), player.getFeetY(), Math.atan2(dash.getDirectionY(),
                dash.getDirectionX()));
        player.startDash(dash);
        leapSkill = skill;
        leapStats = stats;
        leap = new Leap(dash, landing[0], landing[1], landing[2], landing[3] < landing[2] - 1e-9);
        hasTarget = false;
        route = null;
        attackTarget = null;
        pickingUp = null;
        // The table's cast time and extra weapon time are not used by the jump (spec 058): only written down.
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: %s jump of %.0f px (wanted %.0f) in %d updates "
                        + "(cast time %d ms and +%d ms weapon attack time in the tables, not used)",
                skill.getType().getDisplayName(), landing[3], landing[2], LEAP_UPDATES, GemType.LEAP_CAST_TIME_MILLIS,
                GemType.LEAP_EXTRA_ATTACK_TIME_MILLIS));
    }

    // One update of the jump going on: the player moves along its line, over everything; nothing on
    // the way stops it (only death does). Clicks and skill keys do nothing meanwhile.
    private void updateLeap() {
        Dash dash = player.getDash();
        hasTarget = false;
        route = null;
        attackTarget = null;
        pickingUp = null;
        if (player.isDead()) {
            dash.stop(Dash.End.INTERRUPTED);
            player.endDash();
            leap.finished = true;
            leapSkill = null;
            leapStats = null;
            return;
        }
        dash.take(player, dash.next(player, ground, BODY_RADIUS));
        leap.runUpdates += player.getState() == Creature.State.WALK ? 1 : 0;
        leap.highestLift = Math.max(leap.highestLift, player.getLift());
        if (dash.getUpdates() == LEAP_UPDATES / 2) {
            leap.middleLift = player.getLift();
        }
        if (dash.isOver()) {
            landLeap();
        }
    }

    // The landing: a monster the player would land on is pushed out to GemType.LEAP_PUSH_OUT px, then
    // every living monster within the slam's radius takes one hit of the skill's numbers through the
    // usual hit path (the attack roll, armour, the stun roll, bleeding). One on full life before the
    // hit is always stunned by a damaging hit, for (1 + the level's bonus / 100) times the usual stun;
    // every one in the radius but a unique is knocked back away from the landing point to
    // LEAP_KNOCKBACK_PAST px past the radius. Barrels in the radius break.
    private void landLeap() {
        Dash dash = player.getDash();
        player.endDash();
        double x = player.getFeetX();
        double y = player.getFeetY();
        leap.endX = x;
        leap.endY = y;
        double radius = leapRadius(leapStats);
        // The file's landing part at the landing point (rig.ao: its whole effect again), the takeoff's ended; or the
        // old flash when the effect is off.
        effects.addLeapSlam(x, y, radius, Math.atan2(dash.getDirectionY(), dash.getDirectionX()), leapTakeoff);
        leapTakeoff = null;
        for (Monster monster : instance.getMonsters()) {
            if (!monster.isDead() && Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) < GemType.LEAP_PUSH_OUT) {
                double[] from = {monster.getFeetX(), monster.getFeetY()};
                pushOut(monster, dash, x, y);
                leap.pushedOut.add(new LeapPush(monster, from[0], from[1], monster.getFeetX(), monster.getFeetY()));
            }
        }
        double stunTimes = 1 + leapStats.fullLifeStunBonus / 100;
        for (Monster monster : instance.getMonsters()) {
            double distance = Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
            if (monster.isDead() || distance > radius) {
                continue;
            }
            double fromX = monster.getFeetX();
            double fromY = monster.getFeetY();
            boolean full = monster.isOnFullLife();
            Damage hit = null;
            boolean stunned = false;
            if (hits(monster, leapSkill.getTags())) {
                double lifeBefore = monster.getLife();
                hit = leapStats.rollHit(damageRandom);
                hitMonster(monster, hit, leapStats);
                if (full && monster.getLife() < lifeBefore && !monster.isDead()) {
                    stunned = monster.stunFor(stunTimes);
                }
            }
            if (!monster.isDead() && !monster.isUnique()) {
                knockBack(monster, x, y, radius + GemType.LEAP_KNOCKBACK_PAST);
            }
            leap.hits.add(new LeapHit(monster, distance, full, hit, stunned, fromX, fromY, monster.getFeetX(),
                    monster.getFeetY()));
        }
        hitBarrelsInFront(radius, 0, 0, leapStats.rollHit(damageRandom), false);
        if (player.getState() == Creature.State.WALK) {
            player.stop();
        }
        leap.finished = true;
        leapSkill = null;
        leapStats = null;
        System.out.println(String.format(java.util.Locale.ROOT, "Skill: leap over after %.1f px in %d updates; %d pushed "
                + "out, %d in the slam's %.0f px", dash.getTravelled(), dash.getUpdates(), leap.pushedOut.size(),
                leap.hits.size(), radius));
    }

    // Leap Slam's slam radius for a use's numbers: 15 units, grown by the area multiplier's square
    // root (Increased Area of Effect).
    public static double leapRadius(SkillStats stats) {
        return GemType.LEAP_RADIUS * Math.sqrt(stats.areaMultiplier);
    }

    // Moves a monster the player lands on out to GemType.LEAP_PUSH_OUT px from the landing point:
    // straight away from it, or (one right on the point) off the jump's line to a side; the other way
    // when that place is not open ground (it stays where it is when neither is).
    private void pushOut(Monster monster, Dash dash, double x, double y) {
        double dx = monster.getFeetX() - x;
        double dy = monster.getFeetY() - y;
        double distance = Math.hypot(dx, dy);
        double awayX;
        double awayY;
        if (distance < 1) {
            int side = pushSide = -pushSide;
            awayX = -dash.getDirectionY() * side;
            awayY = dash.getDirectionX() * side;
        } else {
            awayX = dx / distance;
            awayY = dy / distance;
        }
        for (int way : new int[]{1, -1}) {
            double toX = x + awayX * way * GemType.LEAP_PUSH_OUT;
            double toY = y + awayY * way * GemType.LEAP_PUSH_OUT;
            if (ground.canStandAt(toX, toY, MONSTER_RADIUS)) {
                monster.placeAt(toX, toY);
                return;
            }
        }
    }

    // Moves a monster straight away from (x, y) until it is `to` px from it, at most GemType.LEAP_RADIUS
    // px in all, stopping at the last open point before rock or deep water (checked every
    // CHARGE_PUSH_CHECK px).
    private void knockBack(Monster monster, double x, double y, double to) {
        double dx = monster.getFeetX() - x;
        double dy = monster.getFeetY() - y;
        double distance = Math.hypot(dx, dy);
        if (distance >= to) {
            return;
        }
        double awayX = distance < 1e-6 ? 1 : dx / distance;
        double awayY = distance < 1e-6 ? 0 : dy / distance;
        double move = Math.min(to - distance, GemType.LEAP_RADIUS);
        double open = 0;
        for (double along = CHARGE_PUSH_CHECK; along < move + CHARGE_PUSH_CHECK; along += CHARGE_PUSH_CHECK) {
            double at = Math.min(along, move);
            if (!ground.canStandAt(monster.getFeetX() + awayX * at, monster.getFeetY() + awayY * at, MONSTER_RADIUS)) {
                break;
            }
            open = at;
        }
        monster.placeAt(monster.getFeetX() + awayX * open, monster.getFeetY() + awayY * open);
    }

    // Test hooks: the jump going on or the last one, and the uses refused for want of open ground to land on.
    public Leap getLeap() {
        return leap;
    }

    public int getLeapsRefused() {
        return leapsRefused;
    }

    // One monster in a leap's slam: how far from the landing point it stood when the slam came, whether
    // it was on full life, the hit (null: the attack missed), whether the full-life rule stunned it,
    // and where it stood before and after the knock back.
    public record LeapHit(Monster monster, double distance, boolean fullLife, Damage hit, boolean stunned,
                          double fromX, double fromY, double toX, double toY) {
    }

    // One monster pushed out from under the landing point: where it stood before and after.
    public record LeapPush(Monster monster, double fromX, double fromY, double toX, double toY) {
    }

    // What one jump did: its Dash, the cursor point and the length it went for, whether the landing was
    // moved back (no open ground at the wanted point), the monsters pushed out and slammed, the
    // updates in the run pose, the lift at the middle and the highest, and where it landed.
    public static final class Leap {
        private final Dash dash;
        private final double targetX;
        private final double targetY;
        private final double wanted;
        private final boolean landingMoved;
        private final List<LeapHit> hits = new java.util.ArrayList<>();
        private final List<LeapPush> pushedOut = new java.util.ArrayList<>();
        private int runUpdates;
        private double middleLift;
        private double highestLift;
        private double endX;
        private double endY;
        private boolean finished;

        Leap(Dash dash, double targetX, double targetY, double wanted, boolean landingMoved) {
            this.dash = dash;
            this.targetX = targetX;
            this.targetY = targetY;
            this.wanted = wanted;
            this.landingMoved = landingMoved;
        }

        public Dash getDash() {
            return dash;
        }

        public double getTargetX() {
            return targetX;
        }

        public double getTargetY() {
            return targetY;
        }

        public double getWanted() {
            return wanted;
        }

        public boolean isLandingMoved() {
            return landingMoved;
        }

        public List<LeapHit> getHits() {
            return java.util.Collections.unmodifiableList(hits);
        }

        public List<LeapPush> getPushedOut() {
            return java.util.Collections.unmodifiableList(pushedOut);
        }

        public int getRunUpdates() {
            return runUpdates;
        }

        public double getMiddleLift() {
            return middleLift;
        }

        public double getHighestLift() {
            return highestLift;
        }

        public double getEndX() {
            return endX;
        }

        public double getEndY() {
            return endY;
        }

        public boolean isFinished() {
            return finished;
        }
    }

    // Vigilant Strike: a use whose strike hit at least one monster Fortifies the player once,
    // however many it hit (Ancestral Call's extra strikes); a miss or a swing at nothing gives none.
    private void fortifyIfStruck(SkillStats stats) {
        lastUseFortified = false;
        if (stats.fortifyMillis <= 0) {
            return;
        }
        for (Struck struck : lastStruck) {
            if (struck.hit() != null) {
                player.fortify(stats.fortifyMillis);
                lastUseFortified = true;
                return;
            }
        }
    }

    // Test hook: whether the last strike use Fortified the player.
    public boolean didLastUseFortify() {
        return lastUseFortified;
    }

    // Ancestral Call's extra strikes: the nearest other living monsters at least
    // SPIRIT_STRIKE_MIN_DISTANCE and at most SPIRIT_STRIKE_RANGE from the player (any side),
    // as many as the skill's spirit strikes. Each rolls its own hit chance and damage, with
    // the skill's numbers (its less damage included); no extra mana or time.
    private void spiritStrikes(Monster main, SkillStats stats, Set<SkillTag> tags) {
        java.util.List<Monster> near = new java.util.ArrayList<>();
        for (Monster monster : instance.getMonsters()) {
            double distance = distanceToPlayer(monster);
            if (monster != main && !monster.isDead() && distance >= GemType.SPIRIT_STRIKE_MIN_DISTANCE
                    && distance <= GemType.SPIRIT_STRIKE_RANGE) {
                near.add(monster);
            }
        }
        near.sort(java.util.Comparator.comparingDouble(this::distanceToPlayer));
        for (Monster monster : near.subList(0, Math.min(stats.spiritStrikes, near.size()))) {
            effects.addStrikeMark(monster.getFeetX(), monster.getFeetY(), true);
            if (hits(monster, tags)) {
                Damage hit = stats.rollHit(damageRandom);
                hitMonster(monster, hit, stats);
                lastStruck.add(new Struck(monster, hit, true));
            } else {
                lastStruck.add(new Struck(monster, null, true));
            }
        }
    }

    // Melee Splash: around each monster the swing hit (the main target, then Ancestral Call's extra
    // ones), every other living monster within the splash radius of it (centre: that monster) is hit
    // once by the same swing for the splash's less damage. Each rolls its own hit chance and damage;
    // a monster the swing struck itself, or one already splashed, is not splashed again. No extra
    // mana or time: it is part of the same release.
    private void splash(SkillStats stats, Set<SkillTag> tags) {
        SkillStats splashStats = stats.withDamageTimes(1 + stats.splashDamage / 100);
        java.util.Set<Monster> done = java.util.Collections.newSetFromMap(new java.util.IdentityHashMap<>());
        for (Struck struck : lastStruck) {
            done.add(struck.monster());
        }
        for (Struck struck : List.copyOf(lastStruck)) {
            Monster centre = struck.monster();
            if (struck.hit() == null) {
                continue;
            }
            // The game's splash effect at the struck monster's feet (MeleeSplashArt), whatever it splashes.
            effects.addSplash(centre.getFeetX(), centre.getFeetY());
            for (Monster monster : instance.getMonsters()) {
                if (monster.isDead() || done.contains(monster)) {
                    continue;
                }
                double distance = Math.hypot(monster.getFeetX() - centre.getFeetX(), monster.getFeetY() - centre.getFeetY());
                if (distance > stats.splashRadius) {
                    continue;
                }
                done.add(monster);
                Damage hit = null;
                if (hits(monster, tags)) {
                    hit = splashStats.rollHit(damageRandom);
                    hitMonster(monster, hit, splashStats);
                }
                lastSplashed.add(new Splashed(monster, centre, distance, hit));
            }
        }
    }

    // Test hook: the monsters the last strike use splashed (Melee Splash), in order.
    public java.util.List<Splashed> getLastSplashed() {
        return lastSplashed;
    }

    // Test hook: Melee Splash's effect plays going on (MeleeSplashArt).
    public int countSplashPlays() {
        return effects.countSplashPlays();
    }

    // Test hook: the numbers of the last skill use that started a cast or swing (after its supports'
    // use-time changes, such as Arcane Surge's more damage), or null.
    public SkillStats getLastUseStats() {
        return pendingStats;
    }

    // Test hook: the skill uses refused because the life was not above a Lifetap skill's cost.
    public int getRefusedNoLife() {
        return refusedNoLife;
    }

    // One monster splashed by a strike: the monster struck at the centre, how far from it, and the
    // hit (null: the hit missed).
    public record Splashed(Monster monster, Monster around, double distance, Damage hit) {
    }

    private double distanceToPlayer(Monster monster) {
        return Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
    }

    // A hit of a skill on a monster: its damage, then (Chance to Bleed) the roll to make it
    // bleed, once per hit, for a hit with physical damage. The bleed deals 70% of the hit's
    // physical part per second, times the skill's bleeding multipliers (Monster.bleed).
    private void hitMonster(Monster monster, Damage hit, SkillStats stats) {
        // Hallowing Flame: an attack hit (the player's or an armament's, not a spell's) uses up the monster's flame and
        // gains GemType.HALLOWING_FLAME_FIRE_PERCENT of its physical damage after armour as extra fire, which the
        // monster's fire resistance then lowers as any fire (Monster.takeHit).
        lastHallowExtraFire = 0;
        if (stats.attack && monster.consumeHallowingFlame()) {
            lastHallowExtraFire = GemType.HALLOWING_FLAME_FIRE_PERCENT / 100.0 * monster.physicalAfterDefences(hit);
            hit = new Damage(hit.physical(), hit.fire() + lastHallowExtraFire, hit.cold(), hit.lightning(), hit.chaos());
            flamesConsumed++;
        }
        // What a poison takes its share of: the hit's physical and chaos parts as dealt (after armour and chaos
        // resistance), measured before the hit changes the monster.
        double poisonBase = stats.poisonChance > 0
                ? monster.physicalAfterDefences(hit) + monster.chaosAfterResistance(hit) : 0;
        damage(monster, hit, stats.stunThresholdReduction);
        // Prismatic Burst Support: every hit of the supported attack triggers its spell at the monster hit (its cooldown
        // allowing); the spell's own hits go through damage, not here, so a burst never triggers another.
        if (stats.prismaticBurstLevel > 0) {
            triggerPrismaticBurst(monster, stats.prismaticBurstLevel);
        }
        lastHitPoisoned = false;
        // Chance to Poison (Viper Strike's 60 %, the support's 40 %): rolled on every hit with physical or chaos
        // damage; a poison adds a stack of Monster.POISON_SHARE_PER_SECOND of that damage a second (Monster.poison).
        if (poisonBase > 0 && !monster.isDead()) {
            lastHitPoisoned = forcedPoisonRoll != null ? forcedPoisonRoll
                    : damageRandom.nextDouble() * 100 < stats.poisonChance;
            if (lastHitPoisoned) {
                monster.poison(Monster.POISON_SHARE_PER_SECOND * poisonBase, stats.poisonSeconds);
            }
        }
        lastHitBled = false;
        lastHitIgnited = false;
        lastIgniteTook = false;
        // Chance to Ignite (Burning Arrow's 25 %): rolled on every hit that deals fire damage; the ignite burns
        // Monster.IGNITE_SHARE_PER_SECOND of the hit's fire damage a second (Monster.ignite).
        if (stats.igniteChance > 0 && hit.fire() > 0 && !monster.isDead()) {
            lastHitIgnited = forcedIgniteRoll != null ? forcedIgniteRoll
                    : damageRandom.nextDouble() * 100 < stats.igniteChance;
            if (lastHitIgnited) {
                lastIgniteTook = monster.ignite(Monster.IGNITE_SHARE_PER_SECOND * hit.fire());
            }
        }
        if (stats.bleedChance <= 0 || hit.physical() <= 0 || monster.isDead()) {
            return;
        }
        boolean bleeds = forcedBleedRoll != null ? forcedBleedRoll : damageRandom.nextDouble() * 100 < stats.bleedChance;
        if (bleeds) {
            lastHitBled = true;
            monster.bleed(Monster.BLEED_SHARE_PER_SECOND * hit.physical() * stats.bleedMultiplier);
        }
    }

    // Every bleeding monster loses life; a bleed can kill (a kill as any other). Its damage
    // shows as a floating number once a second; drops of blood fall from it.
    private void updateBleeding() {
        int flamed = 0;
        for (Monster monster : instance.getMonsters()) {
            // Hallowing Flame's time runs down (a debuff, not damage over time: it deals nothing by itself).
            monster.updateHallowingFlame();
            if (monster.hasHallowingFlame()) {
                flamed++;
            }
            if (monster.isBleeding()) {
                boolean wasAlive = !monster.isDead();
                monster.updateBleed();
                if (wasAlive && monster.isDead()) {
                    rewardKill(monster);
                }
                if (monster.isBleeding() && isNearScreen(monster) && damageRandom.nextInt(DRIP_EVERY) == 0) {
                    effects.addDrip(monster.getFeetX() + damageRandom.nextInt(25) - 12,
                            monster.getFeetY() - 25 - damageRandom.nextInt(45), monster.getFeetY());
                }
            }
            double shown = monster.takeBleedNumber();
            if (shown > 0 && isNearScreen(monster)) {
                effects.addNumber(monster.getFeetX(), monster.getFeetY() - monster.getHeadHeight() - 30,
                        String.valueOf(Math.max(1, Math.round(shown))));
            }
            // Ignite: the second damage over time, burning as the bleed bleeds (a kill as any other).
            if (monster.isIgnited()) {
                boolean wasAlive = !monster.isDead();
                monster.updateIgnite();
                if (wasAlive && monster.isDead()) {
                    rewardKill(monster);
                }
            }
            double burned = monster.takeIgniteNumber();
            if (burned > 0 && isNearScreen(monster)) {
                effects.addNumber(monster.getFeetX() + (monster.isBleeding() ? IGNITE_NUMBER_GAP : 0),
                        monster.getFeetY() - monster.getHeadHeight() - 30,
                        String.valueOf(Math.max(1, Math.round(burned))), IGNITE_TEXT);
            }
            // Poison: the stacks' summed damage, as the bleed's (a kill as any other), its number in green on the
            // other side of the bleed's.
            if (monster.isPoisoned()) {
                boolean wasAlive = !monster.isDead();
                monster.updatePoison();
                if (wasAlive && monster.isDead()) {
                    rewardKill(monster);
                }
            }
            double poisoned = monster.takePoisonNumber();
            if (poisoned > 0 && isNearScreen(monster)) {
                effects.addNumber(monster.getFeetX() - (monster.isBleeding() ? IGNITE_NUMBER_GAP : 0),
                        monster.getFeetY() - monster.getHeadHeight() - 30,
                        String.valueOf(Math.max(1, Math.round(poisoned))), POISON_TEXT);
            }
        }
        peakFlamed = Math.max(peakFlamed, flamed);
    }

    // How far beside the monster an armament appears (px, toward the player, the second one on the other side),
    // and how close it stays to the player while it has no target. The look only.
    private static final double ARMAMENT_GAP = 55;
    private static final double ARMAMENT_WAIT_GAP = 70;
    // A dead target's replacement: the nearest living monster within this distance of it (px, spec 103).
    private static final double ARMAMENT_RETARGET_RADIUS = 400;

    // After a strike's hit lands on its target (release, strikeUseOnce): Hallow Support's flame on the monster (the
    // hit that inflicts it has already been dealt, so it does not use it up), and Holy Strike's armament.
    private void afterStrikeHit(Monster target, SkillStats stats) {
        if (stats.hallowingFlameMillis > 0 && !target.isDead()) {
            target.inflictHallowingFlame(stats.hallowingFlameMillis);
            flamesInflicted++;
            // Its look on the monster (spec 108): a new play, or the one it has goes on.
            effects.addHallowingFlame(target);
        }
        if (stats.armamentLimit > 0) {
            holyStrikeTarget = target;
            summonArmament(target, stats);
        }
    }

    // Holy Strike's hit summons a copy of the main-hand weapon next to the monster: past the limit the oldest standing
    // one is taken away first. Its numbers are made now, once: the strike's with the minion damage change
    // (active_skill_minion_damage_+%_final), no flame and no summon of its own. No weapon of the allowed classes: none.
    private void summonArmament(Monster target, SkillStats stats) {
        Item weapon = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        if (weapon == null || weapon.getBase().getAttackTimeMillis() <= 0
                || !GemType.HOLY_STRIKE.allowsWeaponClass(player.getWeaponClass())) {
            return;
        }
        int standing = countArmaments();
        for (int i = 0; i < armaments.size() && standing >= stats.armamentLimit; i++) {
            if (armaments.get(i).isActive()) {
                armaments.get(i).remove();
                standing--;
            }
        }
        SkillStats armamentStats = stats.withDamageTimes(1 + stats.armamentDamagePercent / 100);
        armamentStats.hallowingFlameMillis = 0;
        armamentStats.armamentLimit = 0;
        armamentStats.prismaticBurstLevel = 0;
        double reach = (player.getReachUnits() + stats.armamentReachUnits) * Player.PIXELS_PER_UNIT;
        // Beside the monster on the player's side, turned a little left or right so two don't stand on each other.
        double dx = player.getFeetX() - target.getFeetX();
        double dy = player.getFeetY() - target.getFeetY();
        double length = Math.hypot(dx, dy);
        double towardX = length > 0 ? dx / length : 0;
        double towardY = length > 0 ? dy / length : 1;
        double side = armamentsMade % 2 == 0 ? 1 : -1;
        double angle = Math.atan2(towardY, towardX) + side * Math.toRadians(60);
        armamentsMade++;
        HolyArmament armament = new HolyArmament(armamentsMade, weapon.getBase(), armamentStats, reach,
                1000 / stats.usesPerSecond, GemType.HOLY_STRIKE_DURATION_MILLIS,
                target.getFeetX() + Math.cos(angle) * ARMAMENT_GAP, target.getFeetY() + Math.sin(angle) * ARMAMENT_GAP);
        armaments.add(armament);
        // The game's summon and standing effects on it (HolyStrikeArt, spec 106).
        effects.addArmamentSummon(armament);
        peakArmaments = Math.max(peakArmaments, countArmaments());
    }

    // Every armament: its time runs down; a standing one walks to the target (or stays by the player without one)
    // and attacks it when its timer is ready. Those whose fade is over are let go.
    private void updateArmaments() {
        if (armaments.isEmpty()) {
            return;
        }
        Monster target = armamentTarget();
        double speed = player.getSpeed();
        for (int i = 0; i < armaments.size(); i++) {
            HolyArmament armament = armaments.get(i);
            armament.update();
            if (!armament.isActive()) {
                continue;
            }
            if (target == null) {
                armament.walkToward(player.getFeetX(), player.getFeetY(), speed, ARMAMENT_WAIT_GAP);
            } else if (!armament.reaches(target)) {
                armament.walkToward(target.getFeetX(), target.getFeetY(), speed, ARMAMENT_GAP);
            } else if (armament.isReady()) {
                armament.swingAt(target);
                armamentAttack(armament, target);
            }
        }
        for (int i = armaments.size() - 1; i >= 0; i--) {
            if (armaments.get(i).isGone()) {
                armaments.remove(i);
            }
        }
    }

    // The armaments' target: the monster the player last hit with Holy Strike; if it is dead, the nearest living
    // monster within ARMAMENT_RETARGET_RADIUS of it (it becomes the target), else none.
    private Monster armamentTarget() {
        if (holyStrikeTarget == null || !holyStrikeTarget.isDead()) {
            return holyStrikeTarget;
        }
        Monster best = null;
        double bestDistance = ARMAMENT_RETARGET_RADIUS;
        for (Monster monster : instance.getMonsters()) {
            double distance = Math.hypot(monster.getFeetX() - holyStrikeTarget.getFeetX(),
                    monster.getFeetY() - holyStrikeTarget.getFeetY());
            if (!monster.isDead() && distance <= bestDistance) {
                bestDistance = distance;
                best = monster;
            }
        }
        if (best != null) {
            holyStrikeTarget = best;
        }
        return best;
    }

    // One armament attack: an attack hit, rolled with the player's accuracy against the monster's evasion, then the
    // armament's numbers through hitMonster (a kill is the player's: rewardKill).
    private void armamentAttack(HolyArmament armament, Monster target) {
        armamentAttacks++;
        if (!hits(target, ATTACK_TAGS)) {
            armamentMisses++;
            return;
        }
        lastArmamentHit = armament.getStats().rollHit(damageRandom);
        hitMonster(target, lastArmamentHit, armament.getStats());
    }

    // The player's death: every standing armament stops and fades (also a test hook: the capture scenarios start a
    // test over with none).
    public void removeArmaments() {
        for (int i = 0; i < armaments.size(); i++) {
            armaments.get(i).remove();
        }
    }

    // Test hooks for Holy Strike's armaments: those standing now, every one still drawn (oldest first), the most
    // standing at once since the zone began (and starting that count over), the armaments made, their attacks and
    // misses, the last hit one rolled, and their target.
    public int countArmaments() {
        int standing = 0;
        for (int i = 0; i < armaments.size(); i++) {
            if (armaments.get(i).isActive()) {
                standing++;
            }
        }
        return standing;
    }

    public List<HolyArmament> getArmaments() {
        return List.copyOf(armaments);
    }

    public int getPeakArmaments() {
        return peakArmaments;
    }

    public void resetPeaks() {
        peakArmaments = countArmaments();
        peakFlamed = 0;
    }

    public int getArmamentsMade() {
        return armamentsMade;
    }

    public int getArmamentAttacks() {
        return armamentAttacks;
    }

    public int getArmamentMisses() {
        return armamentMisses;
    }

    public Damage getLastArmamentHit() {
        return lastArmamentHit;
    }

    public Monster getArmamentTarget() {
        return holyStrikeTarget;
    }

    // Test hooks for Hallow Support: the extra fire the last hit gained from a flame (0: none), the flames inflicted
    // and used up since the zone began, and the most monsters carrying one at once.
    public double getLastHallowExtraFire() {
        return lastHallowExtraFire;
    }

    public int getFlamesInflicted() {
        return flamesInflicted;
    }

    public int getFlamesConsumed() {
        return flamesConsumed;
    }

    public int getPeakFlamed() {
        return peakFlamed;
    }

    // Test hook: one armament's hit on a monster through its own path (hit roll with the player's accuracy, then
    // hitMonster); the hit rolled, or null on a miss.
    public Damage armamentHitOnce(HolyArmament armament, Monster monster) {
        int misses = armamentMisses;
        armamentAttack(armament, monster);
        return armamentMisses > misses ? null : lastArmamentHit;
    }

    // One roll a thrown weapon made on a monster: the weapon's id, the zone update and the weapon's age it happened
    // on, whether the weapon was on its way back, and the hit (null: it missed, no number shown, it flew on).
    public record ThrowHit(int throwId, Monster monster, int update, int age, boolean returning, Damage hit) {
    }

    // One Prismatic Burst: the monster it was centred on, the element chosen, its radius, the zone time (ms), and each
    // monster it hit with the damage rolled for it (before the monster's resistances) and the life that cost it.
    public record Burst(Monster centre, PrismaticBurst.Element element, double radius, double millis,
                        List<Monster> hit, List<Damage> rolled, List<Double> lifeLost) {
    }

    // The zone's clock: updates since it began, in milliseconds.
    private double zoneMillis() {
        return updateCount * 1000.0 / UPDATES_PER_SECOND;
    }

    // Spectral Throw's use: one spectral copy of the main-hand weapon per projectile (one without Multiple
    // Projectiles, fanned as the Fireball's otherwise) leaves the player's hand toward the aim, out to the cursor or
    // SpectralThrow.RANGE, whichever is nearer. The use was refused before (unmetWeaponLine) without a weapon of the
    // gem's classes.
    private void throwWeapons(double angle, SkillStats stats) {
        Item weapon = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
        if (weapon == null) {
            return;
        }
        double distance = Math.max(SpectralThrow.SPEED, Math.min(SpectralThrow.RANGE, Math.hypot(aimX, aimY)));
        double spread = Math.toRadians(PROJECTILE_SPREAD_DEGREES);
        for (int i = 0; i < stats.projectiles; i++) {
            double offset = (i - (stats.projectiles - 1) / 2.0) * spread;
            throwsMade++;
            SpectralThrow thrown = new SpectralThrow(throwsMade, weapon.getBase(), stats, player.getFeetX(),
                    player.getFeetY(), angle + offset, distance, player.getThrowReleaseLift());
            thrownWeapons.add(thrown);
            // Its effect (spec 112): the look only, riding on it until it vanishes (no actor, no collision).
            effects.addThrowFlight(thrown);
        }
        peakThrown = Math.max(peakThrown, thrownWeapons.size());
    }

    // Every thrown weapon flies one update; each living monster it touches that it may hit now (not rolled against in
    // the last 225 ms) takes an attack roll; one back at the player is gone.
    private void updateThrownWeapons() {
        for (int i = thrownWeapons.size() - 1; i >= 0; i--) {
            SpectralThrow thrown = thrownWeapons.get(i);
            thrown.update(map, player.getFeetX(), player.getFeetY());
            if (thrown.isOver()) {
                keepLast(throwsReturned, new int[]{thrown.getId(), thrown.getAge(), thrown.getTurnAge()});
                thrownWeapons.remove(i);
                continue;
            }
            for (Monster monster : instance.getMonsters()) {
                if (!monster.isDead() && thrown.touches(monster) && thrown.canHit(monster)) {
                    thrown.remember(monster);
                    throwHit(thrown, monster);
                }
            }
        }
    }

    // A thrown weapon reaching a monster: an attack, so it rolls against the monster's evasion; a miss deals nothing and
    // shows no number (the weapon flies on). A hit is the skill's hit (hitMonster: armour, then Prismatic Burst).
    private void throwHit(SpectralThrow thrown, Monster monster) {
        Damage hit = null;
        if (hits(monster, ATTACK_TAGS)) {
            hit = thrown.getStats().rollHit(damageRandom);
            hitMonster(monster, hit, thrown.getStats());
            // The impact's effect at its feet (spec 112), only for a hit that lands.
            effects.addThrowImpact(monster.getFeetX(), monster.getFeetY(), thrown.getHeading());
        }
        keepLast(throwHits, new ThrowHit(thrown.getId(), monster, updateCount, thrown.getAge(), thrown.isReturning(), hit));
    }

    // The test logs keep only their last THROW_LOG_LIMIT entries, so a long game does not fill them up.
    private static final int THROW_LOG_LIMIT = 2000;

    private static <T> void keepLast(List<T> log, T entry) {
        if (log.size() >= THROW_LOG_LIMIT) {
            log.remove(0);
        }
        log.add(entry);
    }

    // Prismatic Burst at the monster a supported attack hit: refused while its cooldown runs (one stored use, the
    // level's Cooldown since the last burst); else it chooses its element by the player's attributes and hits every
    // living monster in its radius once with that element's damage. A spell: it never misses, armour does not touch
    // it (Monster.takeHit lowers only physical damage with armour), each monster's resistance to the element does; it
    // costs no mana, and its kills are the player's (damage, rewardKill).
    private void triggerPrismaticBurst(Monster target, int level) {
        GemLevels.BurstRow row = GemLevels.burst(GemType.PRISMATIC_BURST, level);
        if (row == null) {
            return;
        }
        double now = zoneMillis();
        if (now - lastBurstMillis < row.cooldownMillis()) {
            burstsOnCooldown++;
            return;
        }
        lastBurstMillis = now;
        burstsTriggered++;
        Stats stats = player.getStats();
        PrismaticBurst.Element element = forcedBurstElement != null ? forcedBurstElement
                : PrismaticBurst.chooseElement(damageRandom, stats.get(Stat.STRENGTH), stats.get(Stat.DEXTERITY),
                stats.get(Stat.INTELLIGENCE));
        Stat elementDamage = element == PrismaticBurst.Element.FIRE ? Stat.FIRE_DAMAGE
                : element == PrismaticBurst.Element.COLD ? Stat.COLD_DAMAGE : Stat.LIGHTNING_DAMAGE;
        double multiplier = stats.multiplier(Stat.SPELL_DAMAGE, elementDamage, Stat.ELEMENTAL_DAMAGE, Stat.AREA_DAMAGE);
        double radius = PrismaticBurst.radius(row);
        double x = target.getFeetX();
        double y = target.getFeetY();
        List<Monster> hit = new java.util.ArrayList<>();
        List<Damage> rolled = new java.util.ArrayList<>();
        List<Double> lost = new java.util.ArrayList<>();
        for (Monster monster : instance.getMonsters()) {
            if (monster.isDead() || Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y) > radius) {
                continue;
            }
            Damage damage = PrismaticBurst.roll(row, element, damageRandom, multiplier);
            double before = monster.getLife();
            damage(monster, damage);
            hit.add(monster);
            rolled.add(damage);
            lost.add(before - monster.getLife());
        }
        lastBurst = new Burst(target, element, radius, now, hit, rolled, lost);
        // The chosen element's effect at the hit monster's feet (the look only: no actor, no collision).
        effects.addPrismaticBurst(element, x, y);
        peakBurstPlays = Math.max(peakBurstPlays, effects.getBurstPlays().size());
    }

    // Test hooks for Spectral Throw: the weapons in flight (oldest first), the throws made, the most in the air at once
    // (and starting that count over), each roll on a monster, and each weapon that came back ({id, updates of flight,
    // update it turned}).
    public List<SpectralThrow> getThrownWeapons() {
        return List.copyOf(thrownWeapons);
    }

    public int getThrowsMade() {
        return throwsMade;
    }

    public int getPeakThrown() {
        return peakThrown;
    }

    public List<ThrowHit> getThrowHits() {
        return List.copyOf(throwHits);
    }

    public List<int[]> getThrowsReturned() {
        return List.copyOf(throwsReturned);
    }

    // Starts the peaks and the logs of the thrown weapons and bursts over (a capture scenario's next test).
    public void resetThrowAndBurstLogs() {
        peakThrown = thrownWeapons.size();
        peakBurstPlays = effects.getBurstPlays().size();
        throwHits.clear();
        throwsReturned.clear();
    }

    // Test hooks for Prismatic Burst: the bursts triggered and held back by the cooldown, the most burst plays at once
    // and those going on now, the last burst, when it was (zone ms), its cooldown made ready (a test's next burst), and
    // a forced element (null: chosen by the attributes).
    public int getBurstsTriggered() {
        return burstsTriggered;
    }

    public int getBurstsOnCooldown() {
        return burstsOnCooldown;
    }

    public int getPeakBurstPlays() {
        return peakBurstPlays;
    }

    public int countBurstPlays() {
        return effects.getBurstPlays().size();
    }

    public Burst getLastBurst() {
        return lastBurst;
    }

    public double getLastBurstMillis() {
        return lastBurstMillis;
    }

    public double getZoneMillis() {
        return zoneMillis();
    }

    public void readyPrismaticBurst() {
        lastBurstMillis = Double.NEGATIVE_INFINITY;
    }

    public void forceBurstElement(PrismaticBurst.Element element) {
        forcedBurstElement = element;
    }

    // Test hook: one supported attack hit on a monster through the thrown weapon's own path (the attack roll, then
    // hitMonster, which triggers the burst); the hit rolled, or null on a miss.
    public Damage throwHitOnce(Monster monster, SkillStats stats) {
        if (!hits(monster, ATTACK_TAGS)) {
            return null;
        }
        Damage hit = stats.rollHit(damageRandom);
        hitMonster(monster, hit, stats);
        return hit;
    }

    // Test hooks: every poison roll of the player's hits succeeds (true), fails (false), or is rolled (null); and
    // whether the last hit's roll poisoned.
    public void forcePoisonRolls(Boolean poison) {
        forcedPoisonRoll = poison;
    }

    public boolean didLastHitPoison() {
        return lastHitPoisoned;
    }

    // An arrow reaching a monster (SkillEffects): an attack's hit, so it rolls against the monster's evasion; a
    // miss deals nothing, shows no number, and the arrow flies on (false). A hit is a skill's hit (hitMonster:
    // its damage, then its ignite roll).
    private boolean hitByArrow(Monster monster, Damage hit, SkillStats stats) {
        if (!hits(monster, ATTACK_TAGS)) {
            arrowMisses++;
            return false;
        }
        arrowHits++;
        hitMonster(monster, hit, stats);
        return true;
    }

    private static final Set<SkillTag> ATTACK_TAGS = Set.of(SkillTag.ATTACK);

    // Test hooks: every ignite roll of the player's hits succeeds (true), fails (false), or is rolled (null);
    // whether the last hit's roll ignited, and whether that ignite took (not a weaker one ignored).
    public void forceIgniteRolls(Boolean ignite) {
        forcedIgniteRoll = ignite;
    }

    public boolean didLastHitIgnite() {
        return lastHitIgnited;
    }

    public boolean didLastIgniteTake() {
        return lastIgniteTook;
    }

    // Test hook: one hit of a skill's numbers on a monster through the same path as an arrow's (its hit roll
    // against the monster's evasion, then hitMonster); the hit rolled, or null on a miss.
    public Damage arrowHitOnce(Monster monster, SkillStats stats) {
        Damage hit = stats.rollHit(damageRandom);
        return hitByArrow(monster, hit, stats) ? hit : null;
    }

    // A hit Steelskin's guard took part of: the absorbed part rises in blue-grey over the
    // player's head, and the life it still cost in red beside it (none when all was absorbed).
    private void showGuardedHits() {
        for (double[] hit : player.takeGuardedHits()) {
            double y = player.getFeetY() - player.getHeadHeight() - 30;
            boolean lost = hit[1] > 0;
            effects.addNumber(player.getFeetX() - (lost ? GUARD_NUMBER_GAP : 0), y,
                    String.valueOf(Math.max(1, Math.round(hit[0]))), ABSORBED_TEXT);
            if (lost) {
                effects.addNumber(player.getFeetX() + GUARD_NUMBER_GAP, y,
                        String.valueOf(Math.max(1, Math.round(hit[1]))), LIFE_LOST_TEXT);
            }
        }
    }

    // Test hooks: every bleed roll of the player's hits succeeds (true), fails (false), or is
    // rolled (null); the random source of hits and rolls starts over from a seed; one hit of a
    // skill's numbers on a monster, through the same path as a use (no hit chance roll), true
    // if its bleed roll succeeded.
    public void forceBleedRolls(Boolean bleed) {
        forcedBleedRoll = bleed;
    }

    public void seedDamageRandom(long seed) {
        damageRandom.setSeed(seed);
    }

    // Test hook: every random source of the zone (hits, drops, barrels and chests, the skills'
    // effects) starts over from one seed, so a scripted run repeats.
    public void seedRandoms(long seed) {
        damageRandom.setSeed(seed);
        dropRandom.setSeed(seed + 1);
        itemRandom.setSeed(seed + 2);
        effects.seed(seed + 3);
    }

    public boolean hitOnce(Monster monster, SkillStats stats) {
        hitMonster(monster, stats.rollHit(damageRandom), stats);
        return lastHitBled;
    }

    // Test hook: the monsters the last strike use struck (the main target first, then
    // Ancestral Call's extra ones; a missed extra strike has no hit).
    public java.util.List<Struck> getLastStruck() {
        return lastStruck;
    }

    public int countStrikeMarks() {
        return effects.countStrikeMarks();
    }

    public int countSpiritMarks() {
        return effects.countSpiritMarks();
    }

    public int countBloodDrips() {
        return effects.countDrips();
    }

    public int countDamageNumbers() {
        return effects.countNumbers();
    }

    // One monster struck by a strike use, and its hit (null: the hit missed).
    public record Struck(Monster monster, Damage hit, boolean spirit) {
    }

    // The living monster nearest the player within reach in front of the aim, or null.
    private Monster strikeTarget() {
        Monster target = null;
        double best = Double.MAX_VALUE;
        double aimLength = Math.hypot(aimX, aimY);
        for (Monster monster : instance.getMonsters()) {
            double dx = monster.getFeetX() - player.getFeetX();
            double dy = monster.getFeetY() - player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0 || (dx * aimX + dy * aimY) / (distance * aimLength) > 0.3;
            if (!monster.isDead() && distance <= ATTACK_REACH && inFront && distance < best) {
                best = distance;
                target = monster;
            }
        }
        return target;
    }

    // Attacks can be evaded (the monster's evasion against the player's accuracy); spells always hit.
    // A capture scenario may force the roll (forceAttackRolls).
    private boolean hits(Monster monster, Set<SkillTag> tags) {
        if (!tags.contains(SkillTag.ATTACK)) {
            return true;
        }
        boolean hit = forcedAttackRoll != null ? forcedAttackRoll
                : Defences.rolls(Defences.chanceToHit(player.getStats().get(Stat.ACCURACY), monster.getEvasion()),
                damageRandom);
        if (!hit) {
            attacksMissed++;
        }
        return hit;
    }

    // Test hooks: the player's hits that landed on a living monster and the player's attack rolls
    // that missed, since the zone was made; and every hit from now on made a critical strike
    // (true) or not (false). The game has no critical strikes yet (GemType), so only a forced one
    // plays the critical impact.
    public int getHitsLanded() {
        return hitsLanded;
    }

    public int getAttacksMissed() {
        return attacksMissed;
    }

    public void forceCriticalStrikes(boolean critical) {
        forcedCritical = critical;
    }

    // Test hook: every attack roll of the player hits (true), misses (false), or is rolled (null).
    public void forceAttackRolls(Boolean hit) {
        forcedAttackRoll = hit;
    }

    // Test hooks: whether the last skill use's strike hit a monster, and Molten Strike's last
    // thrown balls (where each landed, the monsters it hurt and each hit).
    public boolean didLastStrikeLand() {
        return lastStrikeLanded;
    }

    public List<SkillEffects.MagmaBall> getLastMagmaBalls() {
        return lastMagmaBalls;
    }

    // Test hooks: Shield Crush's last waves (reach, the monsters each hurt and each hit), the
    // waves still going out or drawn, and whether a use was refused for want of a shield
    // since the flag was last cleared.
    public List<SkillEffects.Wave> getLastWaves() {
        return lastWaves;
    }

    public int countWaves() {
        return effects.countWaves();
    }

    public int countWavesShown() {
        return effects.countWavesShown();
    }

    public boolean didUseNeedShield() {
        return lastUseNeededShield;
    }

    public void clearUseNeededShield() {
        lastUseNeededShield = false;
        lastUseRefusedWeapon = false;
    }

    // Test hook: whether a use was refused for a weapon the skill doesn't allow (Ground Slam
    // with a sword) since clearUseNeededShield.
    public boolean didUseRefuseWeapon() {
        return lastUseRefusedWeapon;
    }

    // Ground Slam's wedge radius for a use's numbers: the level 1 radius plus the level's extra
    // units, all of it grown by the area multiplier's square root (Increased Area of Effect).
    public static double slamRadius(SkillStats stats) {
        return (SLAM_RADIUS + stats.extraRadiusUnits * Player.PIXELS_PER_UNIT) * Math.sqrt(stats.areaMultiplier);
    }

    // Test hook: the monsters in Ground Slam's wedge at its last use.
    public List<Slammed> getLastSlammed() {
        return lastSlammed;
    }

    // One monster in the wedge: its distance (px), the rolled hit and the hit it took after the
    // close-target multiplier (both null: the attack missed).
    public record Slammed(Monster monster, double distance, Damage rolled, Damage hit) {
    }

    public int countMagmaBallsInFlight() {
        return effects.countBalls();
    }

    public int countFireBursts() {
        return effects.countBursts();
    }

    // Test hook: seeds the skill effects' random source (Molten Strike's landing points).
    public void seedSkillEffects(long seed) {
        effects.seed(seed);
    }

    public int countProjectilesInFlight() {
        return effects.countProjectiles();
    }

    // Deals damage to a monster; a kill fills the flasks (by the monster's rarity) and may drop an item.
    // Called during the update (a hit can come from inside the projectile loop), so the
    // dropped items join the ground at the end of the update.
    private void damage(Monster monster, Damage hit) {
        damage(monster, hit, 0);
    }

    // The same for a skill that lowers the stun threshold by this percent (Ground Slam: 25).
    private void damage(Monster monster, Damage hit, double stunThresholdReduction) {
        boolean wasAlive = !monster.isDead();
        // Every hit of the player that lands on a living monster sounds where the monster stands.
        if (wasAlive) {
            hitsLanded++;
            SoundEffects.fire(forcedCritical ? "hit_crit" : "hit_flesh", monster.getFeetX(), monster.getFeetY());
        }
        monster.takeHit(hit, damageRandom, stunThresholdReduction);
        if (wasAlive && monster.isDead()) {
            rewardKill(monster);
        }
    }

    // What a kill gives, by a hit or by bleeding: the quest flag of a boss, flask charges,
    // experience and what it drops (MonsterDrops).
    private void rewardKill(Monster monster) {
        if (monster instanceof Hillock) {
            questFlags.set(KILLED_HILLOCK);
            System.out.println("Quest flag set: " + KILLED_HILLOCK);
        }
        player.gainFlaskCharges(FlaskCharges.forKill(monster));
        player.gainExperience(Experience.forKill(monster.getExperience(), monster.getLevel(), player.getLevel()));
        // Several drops are spread in a ring around where it fell.
        long start = System.nanoTime();
        List<Item> drops = monsterDrops.rollFor(monster, forcedDropRoll);
        dropRollNanos += System.nanoTime() - start;
        lastDrops = drops;
        for (int i = 0; i < drops.size(); i++) {
            double angle = Math.PI * 2 * i / drops.size();
            double spread = drops.size() > 1 ? DROP_SPREAD : 0;
            instance.addGroundItem(new GroundItem(drops.get(i),
                    monster.getFeetX() + Math.cos(angle) * spread, monster.getFeetY() + Math.sin(angle) * spread * 0.6));
        }
    }

    // Test hooks: the chance roll of each kill's last drop (0: it drops, 1: it doesn't; null:
    // rolled), the drops' random source started over from a seed, the time spent in drop
    // rolls so far, and the items the last kill dropped.
    public void forceDropRoll(Double roll) {
        forcedDropRoll = roll;
    }

    public void seedDrops(long seed) {
        dropRandom.setSeed(seed);
    }

    public double getDropRollMillis() {
        return dropRollNanos / 1e6;
    }

    public List<Item> getLastDrops() {
        return lastDrops;
    }

    private void hitMonsters() {
        // The plain swing is a melee attack too: Intimidating Cry's empower doubles it (and is used up
        // by it, hit or miss).
        double times = player.takeEmpoweredAttack();
        double aimLength = Math.hypot(aimX, aimY);
        for (Monster monster : instance.getMonsters()) {
            double dx = monster.getFeetX() - player.getFeetX();
            double dy = monster.getFeetY() - player.getFeetY();
            double distance = Math.hypot(dx, dy);
            boolean inFront = aimLength == 0 || distance == 0
                    || (dx * aimX + dy * aimY) / (distance * aimLength) > 0.3;
            if (distance <= ATTACK_REACH && inFront && hits(monster, Set.of(SkillTag.ATTACK))) {
                damage(monster, Damage.physical(player.rollMeleeDamage(damageRandom) * times));
            }
        }
        hitBarrelsInFront(ATTACK_REACH, aimX, aimY, Damage.physical(player.rollMeleeDamage(damageRandom) * times), false);
    }

    // A press sets where to go; holding the button keeps moving that point with the cursor.
    // Not while it attacks a monster (the walking point is the monster) or Shift holds the
    // player in place.
    private void updateMovement() {
        // A charge or a jump moves the player by itself; the mouse is read again once it is over.
        if (player.isDashing()) {
            if (player.getDash().isJump()) {
                updateLeap();
            } else {
                updateCharge();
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

    private boolean isNearScreen(Creature actor) {
        return isNearScreen(actor.getFeetX(), actor.getFeetY());
    }

    // The zone's light around the player (map setting lightPool), read on the first frame.
    private double[] lightPool;
    private boolean lightPoolRead;

    // The world darkens away from the player, as the real game's night zones do: the light
    // pool is centred on the middle of the player's body, after the world and before the HUD.
    private void drawLightPool(Canvas canvas) {
        if (!lightPoolRead) {
            lightPool = instance.getMap().getLightPool();
            lightPoolRead = true;
        }
        if (lightPool == null) {
            return;
        }
        int centreX = camera.toScreenX(player.getFeetX());
        int centreY = camera.toScreenY(player.getFeetY() - player.getHeadHeight() / 2.0);
        canvas.darkenAround(centreX, centreY, (int) lightPool[0], (int) lightPool[1], lightPool[2]);
    }

    // Where a label given in world pixels lands on the screen: it hangs from its bottom middle
    // (labelAnchor), at its own size, whatever the zoom.
    private Rectangle labelOnScreen(Rectangle label) {
        int middle = camera.toScreenX(label.x + label.width / 2.0);
        int bottom = camera.toScreenY(label.y + label.height);
        return new Rectangle(middle - label.width / 2, bottom - label.height, label.width, label.height);
    }

    // Draws a label (given in world pixels) at its own size, hung from its bottom middle.
    private void drawPinned(Canvas canvas, Rectangle label, Runnable draw) {
        camera.pinAt(canvas, label.x + label.width / 2.0, label.y + label.height);
        draw.run();
        camera.unpin(canvas);
    }

    private boolean isNearScreen(double worldX, double worldY) {
        int x = camera.toScreenX(worldX);
        int y = camera.toScreenY(worldY);
        return x > -DRAW_MARGIN && x < Config.GAME_WIDTH + DRAW_MARGIN
                && y > -DRAW_MARGIN && y < Config.GAME_HEIGHT + DRAW_MARGIN;
    }

    private void drawHud(Canvas canvas) {
        // The minimap first: the windows are drawn over it.
        minimap.draw(canvas, instance.getExplored(), player.getFeetX(), player.getFeetY(), player.getFacing());
        // The overlay map next, under the HUD and every window, so they stay readable. It
        // leaves the minimap's corner alone, so the minimap isn't dimmed.
        overlayMap.draw(canvas, instance.getExplored(), player.getFeetX(), player.getFeetY(), player.getFacing(),
                npcs, waypointX, waypointY, minimap.isVisible() ? Minimap.bounds() : null);
        endStage(5);
        // The gems' "+" entries sit at the right edge (left of the inventory while it is open).
        hud.setGemEntryRight(inventoryPanel.isOpen() ? inventoryPanel.getLeft() : Config.GAME_WIDTH);
        canvas.setFontSize(TEXT_SIZE);
        if (!inventoryPanel.isOpen()) {
            // The quest tracker right under the minimap, as in the game; it hides while the
            // inventory covers the right of the screen. While gem entries show it moves left of
            // their column, so every quest stays whole beside them.
            Rectangle trackerBox = hud.drawQuestTracker(canvas, questTracker, QUEST_TRACKER_TOP,
                    hud.trackerRight(player));
            // The zone's name and monster line under it (and the FPS counter under those).
            cornerLineY = (trackerBox == null ? Minimap.bottom() : trackerBox.y + trackerBox.height) + CORNER_UNDER;
            int right = Math.min(Config.GAME_WIDTH - Minimap.MARGIN, hud.trackerRight(player));
            cornerRight = Config.GAME_WIDTH - Minimap.MARGIN;
            if (trackerBox != null && cornerLineY + 2 * LINE_GAP > hud.rightFrameBox().y - CORNER_CLEAR) {
                cornerLineY = Minimap.bottom() + CORNER_UNDER;
                right = trackerBox.x - CORNER_BESIDE;
                cornerRight = right;
            }
            if (DevMode.isInfoShown()) {
                canvas.setFontSize(TITLE_SIZE);
                drawText(canvas, right - canvas.getTextWidth(area.getName()), cornerLineY, area.getName());
                canvas.setFontSize(TEXT_SIZE);
                String info = "Monster level: " + area.getLevel() + "    Monsters left: " + instance.countLivingMonsters();
                drawText(canvas, right - canvas.getTextWidth(info), cornerLineY + LINE_GAP, info);
            }
        }
        // The entries after the tracker: opaque art over the HUD, as in the game.
        hud.drawGemLevelUps(canvas, player, mouse.getX(), mouse.getY());
        // The top left corner belongs to the buff icons, as in PoE.
        hud.drawBuffs(canvas, player);
        canvas.setFontSize(TEXT_SIZE);
        // The key help sits at the bottom middle, between the HUD's two frames, so the top
        // strip is free for the boss bar (at the top edge, as in the game) and the objective
        // banner. Like the area name it hides while the inventory is open (it would run under
        // it), and while the talk window is open. It also hides while the mouse is on a skill
        // slot: a skill's tooltip (with its support lines) reaches down over it.
        if (DevMode.isInfoShown() && !inventoryPanel.isOpen() && !talkPanel.isOpen()
                && hud.skillSlotAt(mouse.getX(), mouse.getY()) < 0) {
            drawHelp(canvas);
        }
        // The level-up lines go under the objective banner and the boss bar while they show.
        Monster boss = bossWithBar();
        boolean bannerShown = questTracker.getBanner() != null;
        int levelUpBelow = bannerShown ? BANNER_TOP + hud.bannerHeight() : 0;
        if (boss != null) {
            levelUpBelow = Math.max(levelUpBelow, hud.bossBarBottom() + LEVEL_UP_UNDER_BOSS_BAR);
        }
        hud.setLevelUpBelow(levelUpBelow);
        // The area's name after an arrival: over the world and the overlay map, under the HUD's
        // frames and every window. It moves itself clear of the objective banner, never the
        // other way round. Under the see-through talk window it is left out (as the NPCs' labels).
        areaBanner.draw(canvas, bannerShown ? objectiveBannerBox() : null, talkPanel.bounds());
        // The objective banner stays at one place, as in the game: over the world, under the
        // HUD's frames and every window (the inventory too).
        hud.drawQuestBanner(canvas, questTracker, BANNER_TOP);
        // The inventory lies under the HUD (the mana globe covers its bottom, as in the game).
        inventoryPanel.draw(canvas, mouse.getX(), mouse.getY());
        // The mana number sits over the bag's last row while the inventory is open: left out then.
        hud.setManaTextCovered(inventoryPanel.isOpen());
        hud.draw(canvas, player, mouse.getX(), mouse.getY());
        int plateTop = 0;
        if (boss != null) {
            // At the top edge, above the banner's place (Hud.BOSS_BAR_TOP).
            plateTop = hud.drawBossBar(canvas, boss) + PLATE_UNDER_BOSS_BAR;
        }
        // The hovered monster's name plate goes under the boss bar, and under the banner while
        // that shows: in the game the monster's bar never crosses the objective message.
        if (bannerShown) {
            plateTop = Math.max(plateTop, BANNER_TOP + hud.bannerHeight() + PLATE_UNDER_BANNER);
        }
        Monster target = monsterAt(mouse.getX(), mouse.getY());
        Totem totemUnder = target == null ? totemAt(mouse.getX(), mouse.getY()) : null;
        if (target != null) {
            hud.drawNamePlate(canvas, target, plateTop);
        } else if (totemUnder != null) {
            // The player's totem: its plate as a normal monster's, "Totem" and its life.
            hud.drawNamePlate(canvas, totemUnder, plateTop);
        }
        // The sell window over the HUD's top left corner (the buff icons), as the game's.
        vendorPanel.draw(canvas, mouse.getX(), mouse.getY());
        buyPanel.draw(canvas, mouse.getX(), mouse.getY());
        stashPanel.draw(canvas, mouse.getX(), mouse.getY());
        characterPanel.draw(canvas, mouse.getX(), mouse.getY());
        keyBindingPanel.draw(canvas, mouse.getX(), mouse.getY());
        worldPanel.draw(canvas, mouse.getX(), mouse.getY());
        uiKitPanel.draw(canvas, mouse.getX(), mouse.getY());
        // The talk window over the world, the HUD and the other windows.
        talkPanel.draw(canvas, mouse.getX(), mouse.getY());
        if (player.isDead()) {
            deathPanel.draw(canvas, player.getName(), mouse.getX(), mouse.getY(), mouse.isLeftPressed());
        }
        drawExitLines(canvas);
        drawExitLabel(canvas);
        inventoryPanel.drawHeld(canvas, mouse.getX(), mouse.getY());
        Item hovered = inventoryPanel.itemAt(mouse.getX(), mouse.getY());
        if (hovered == null) {
            hovered = vendorPanel.itemAt(mouse.getX(), mouse.getY());
        }
        // A stocked item of the purchase window: its tooltip ends with its price.
        Item forSale = hovered == null ? buyPanel.itemAt(mouse.getX(), mouse.getY()) : null;
        if (forSale != null) {
            ItemTooltip.drawForSale(canvas, forSale, mouse.getX(), buyPanel.tooltipBottom(mouse.getX(), mouse.getY()),
                    player, GoldPrices.priceOf(forSale));
            return;
        }
        Item inStash = hovered == null ? stashPanel.itemAt(mouse.getX(), mouse.getY()) : null;
        if (inStash != null) {
            hovered = inStash;
        }
        // The tooltip's bottom goes just above this line (the mouse, or the flask arches).
        int tooltipBottom = hovered == null ? mouse.getY() : inStash != null
                ? stashPanel.tooltipBottom(mouse.getX(), mouse.getY())
                : inventoryPanel.tooltipBottom(mouse.getX(), mouse.getY());
        if (hovered == null && inventoryPanel.getHeld() == null && !isOverWindow(mouse.getX(), mouse.getY())) {
            GroundItem onGround = labelAt(mouse.getX(), mouse.getY());
            hovered = onGround == null ? null : onGround.item();
            // As in PoE, a flask in the HUD shows its tooltip above the flask slots.
            EquipmentSlot flaskSlot = hovered == null ? hud.flaskSlotAt(mouse.getX(), mouse.getY()) : null;
            if (flaskSlot != null) {
                hovered = player.getEquipment().get(flaskSlot);
                tooltipBottom = hud.flaskArchTop();
            }
        }
        // A gem's "+" at the right edge: the gem's own tooltip, left of its entry, as in the game.
        Rectangle gemEntry = hovered == null && inventoryPanel.getHeld() == null
                ? hud.gemEntryUnderButton(player, mouse.getX(), mouse.getY()) : null;
        if (gemEntry != null) {
            Item gem = hud.gemButtonAt(player, mouse.getX(), mouse.getY());
            ItemTooltip.draw(canvas, gem, gemEntry.x, gemEntry.y + gemEntry.height + 12, player, true);
        } else if (hovered != null && inStash == null && inventoryPanel.itemAt(mouse.getX(), mouse.getY()) == hovered
                && inventoryPanel.itemBoxAt(mouse.getX(), mouse.getY()) != null) {
            // An item of the inventory (or a gem in one of its sockets): the tooltip centred above
            // the item, as in the game.
            ItemTooltip.drawOver(canvas, hovered, inventoryPanel.itemBoxAt(mouse.getX(), mouse.getY()), player);
        } else if (hovered != null) {
            ItemTooltip.draw(canvas, hovered, mouse.getX(), tooltipBottom, player);
        } else if (inventoryPanel.getHeld() == null && !isOverWindow(mouse.getX(), mouse.getY())) {
            // A skill of the skill bar: its tooltip with the cost a use takes now.
            int slot = hud.skillSlotAt(mouse.getX(), mouse.getY());
            Skill skill = slot < 0 ? null : player.getSkillBar().skillIn(slot, player.getSkills());
            if (skill != null) {
                ItemTooltip.drawSkill(canvas, skill, player, mouse.getX(), mouse.getY());
            }
            // A buff icon at the top left: its name and what it does.
            Buff buff = skill == null ? hud.buffAt(player, mouse.getX(), mouse.getY()) : null;
            if (buff != null) {
                ItemTooltip.drawBuff(canvas, buff, mouse.getX(), mouse.getY());
            }
        }
    }

    // The key help lines, centred in the bottom middle (see HELP_WIDTH). Returns the first
    // line's baseline.
    private int drawHelp(Canvas canvas) {
        List<String> lines = helpLines(canvas);
        int first = HELP_LAST_BASELINE - (lines.size() - 1) * HELP_LINE;
        int y = first;
        for (String line : lines) {
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(line)) / 2, y, line);
            y += HELP_LINE;
        }
        lastHelpLines = lines;
        return first;
    }

    // The help entries put on lines, whole entries only, at the current font size: the main
    // keys, or every key while F1 is held.
    private List<String> helpLines(Canvas canvas) {
        String[] entries = gamePad.isHelpPressed() ? new String[] {
                "Left click (hold): move, or attack the monster clicked", "Shift: attack in place",
                "Space: attack", "H: hurt (test)", skillKeyNames() + ": skills", "1-5: flasks", "C: character",
                "I: inventory", "P: passive tree", "M: minimap", "Tab: overlay map", "T / J: test item / kit", "Ctrl+J: every gem (test)", "N: +1 level (test)",
                "F: full screen", "G: debug boxes", "L: leave and come back", "O: key bindings", "Esc: close / menu",
                "U: world panel", "V: quest tracker", "Y: UI test panel"}
                : new String[] {"Click: move / attack", "Space: attack", skillKeyNames() + ": skills",
                "1-5: flasks", "F1: all keys"};
        List<String> lines = new java.util.ArrayList<>();
        String line = "";
        for (String entry : entries) {
            String longer = line.isEmpty() ? entry : line + HELP_GAP + entry;
            if (!line.isEmpty() && canvas.getTextWidth(longer) > HELP_WIDTH) {
                lines.add(line);
                line = entry;
            } else {
                line = longer;
            }
        }
        lines.add(line);
        return lines;
    }

    // True while a boss bar shows (drawn at the top edge, above the banner), for capture scenarios.
    public boolean isBossBarShown() {
        return bossWithBar() != null;
    }

    public QuestTracker getQuestTracker() {
        return questTracker;
    }

    // The area name banner (capture scenarios: its text, opacity, updates left, drawn box).
    public AreaBanner getAreaBanner() {
        return areaBanner;
    }

    // The objective banner's plate on the screen (it shows from BANNER_TOP, centred).
    public Rectangle objectiveBannerBox() {
        return new Rectangle((Config.GAME_WIDTH - hud.bannerWidth()) / 2, BANNER_TOP, hud.bannerWidth(),
                hud.bannerHeight());
    }

    // The exit label's box as last drawn (null: the mouse is not on an exit), and the key help
    // lines last drawn, for capture scenarios.
    public Rectangle getLastExitPromptBox() {
        return lastExitPromptBox;
    }

    public List<String> getLastHelpLines() {
        return lastHelpLines;
    }

    // The boss whose life bar shows at the top of the screen (alive and close), or null.
    private Monster bossWithBar() {
        for (Monster monster : instance.getMonsters()) {
            if (monster.isUnique() && !monster.isDead() && Math.hypot(monster.getFeetX() - player.getFeetX(),
                    monster.getFeetY() - player.getFeetY()) < BOSS_BAR_RANGE) {
                return monster;
            }
        }
        return null;
    }

    // The small life bars over the monsters' heads, after every actor (so no monster covers
    // another's bar) and before the HUD. Drawn with the camera on.
    private void drawLifeBars(Canvas canvas) {
        Monster hovered = monsterAt(mouse.getX(), mouse.getY());
        Monster boss = bossWithBar();
        // Bars and marks keep their own size under the zoom, hung from the top of the head.
        for (Monster monster : instance.getMonsters()) {
            if (!isNearScreen(monster)) {
                continue;
            }
            boolean bar = showsLifeBar(monster, hovered, boss);
            if (!bar && !monster.isBleeding() && !monster.isTauntedByWarcry() && !monster.hasHallowingFlame()) {
                // Nothing to draw (and some test monsters have no standing picture to measure).
                continue;
            }
            camera.pinAt(canvas, monster.getFeetX(), monster.getFeetY() - monster.getHeadHeight());
            if (bar) {
                hud.drawMiniLifeBar(canvas, monster);
            }
            if (monster.isBleeding()) {
                hud.drawBleedMark(canvas, monster);
            }
            if (monster.isTauntedByWarcry()) {
                hud.drawTauntMark(canvas, monster);
            }
            if (monster.hasHallowingFlame()) {
                hud.drawHallowingFlameMark(canvas, monster);
            }
            camera.unpin(canvas);
        }
        // A totem's bar as a monster's: while it is hurt or under the mouse; not once it sinks (the
        // bar would float over the sand where its head was).
        Totem hoveredTotem = hovered == null ? totemAt(mouse.getX(), mouse.getY()) : null;
        for (Totem totem : player.getTotems()) {
            if (isNearScreen(totem.getFeetX(), totem.getFeetY()) && !totem.isSinking()
                    && (totem == hoveredTotem || totem.getLife() < totem.getMaximumLife())) {
                camera.pinAt(canvas, totem.getFeetX(), totem.getFeetY() - totem.getHeadHeight());
                hud.drawMiniLifeBar(canvas, totem);
                camera.unpin(canvas);
            }
        }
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

    // True if a monster shows its small life bar now: alive, and hurt or under the mouse;
    // not a boss while its big bar shows at the top of the screen.
    public boolean showsLifeBar(Monster monster) {
        return showsLifeBar(monster, monsterAt(mouse.getX(), mouse.getY()), bossWithBar());
    }

    private boolean showsLifeBar(Monster monster, Monster hovered, Monster boss) {
        if (monster.isDead() || monster == boss) {
            return false;
        }
        return monster == hovered || monster.getLife() < monster.getMaximumLife();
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

    // The item's own picture lying on its spot, just below its name label (world pixels: the
    // camera is applied). Only items near the screen.
    private void drawGroundItemPictures(Canvas canvas) {
        for (GroundItem item : instance.getGroundItems()) {
            int sx = camera.toScreenX(item.x());
            int sy = camera.toScreenY(item.y());
            if (sx < -100 || sx > Config.GAME_WIDTH + 100 || sy < -100 || sy > Config.GAME_HEIGHT + 100) {
                continue;
            }
            java.awt.image.BufferedImage picture = ItemArt.onGround(item.item().getBase());
            canvas.drawImage(picture, (int) Math.round(item.x()) - picture.getWidth() / 2,
                    (int) Math.round(item.y()) + GROUND_PICTURE_DROP - picture.getHeight() / 2);
        }
    }

    // Item names on the ground, in the game's dark box and small capitals, coloured by kind
    // (labelColour). The label under the mouse is highlighted.
    private void drawGroundItems(Canvas canvas) {
        labels.clear();
        for (GroundItem item : instance.getGroundItems()) {
            int sx = camera.toScreenX(item.x());
            int sy = camera.toScreenY(item.y());
            if (sx < -200 || sx > Config.GAME_WIDTH + 200 || sy < -50 || sy > Config.GAME_HEIGHT + 50) {
                continue;
            }
            // An unidentified item shows its base name (in its rarity's colour).
            String name = item.item().getShownName();
            int width = GameFont.smallCapsWidth(canvas, name, ITEM_LABEL_SIZE) + 2 * ITEM_LABEL_PAD;
            Rectangle box = new Rectangle(sx - width / 2, sy - ITEM_LABEL_ABOVE_SPOT - ITEM_LABEL_HEIGHT, width,
                    ITEM_LABEL_HEIGHT);
            // Labels don't cover each other: one that would lies just above the one in its way
            // (as the game stacks the labels of a pile of loot).
            moveAboveLabels(box);
            Color colour = labelColour(item.item());
            boolean hovered = box.contains(mouse.getX(), mouse.getY());
            canvas.drawRectangle(box, hovered ? ITEM_LABEL_HOVER_BACK : ITEM_LABEL_BACK);
            if (hovered) {
                canvas.drawRectangleOutline(box.x, box.y, box.width - 1, box.height - 1, 1, colour);
            }
            GameFont.drawSmallCaps(canvas, box.x + ITEM_LABEL_PAD, box.y + ITEM_LABEL_BASELINE, name, ITEM_LABEL_SIZE,
                    colour, LABEL_SHADOW);
            labels.add(new Object[]{item, box});
        }
    }

    // A ground label's text colour: currency, gems and quest items have their own (PoE's default
    // filter colours), other items the colour of their rarity.
    public static Color labelColour(Item item) {
        ItemBase base = item.getBase();
        if (base.isCurrency()) {
            return CURRENCY_LABEL;
        }
        if (base.getGem() != null) {
            return GEM_LABEL;
        }
        if (base.isQuestBook()) {
            return QUEST_LABEL;
        }
        return item.getRarity().getColour();
    }

    // Moves a label up until it overlaps none of those already placed this frame.
    private void moveAboveLabels(Rectangle box) {
        boolean moved = true;
        for (int tries = 0; moved && tries <= labels.size(); tries++) {
            moved = false;
            for (Object[] placed : labels) {
                Rectangle other = (Rectangle) placed[1];
                if (other.intersects(box)) {
                    box.y = other.y - box.height - LABEL_GAP;
                    moved = true;
                }
            }
        }
    }

    // The skill bar's keys for the help line ("Q W E R T" by default).
    private String skillKeyNames() {
        SkillBar bar = player.getSkillBar();
        StringBuilder names = new StringBuilder();
        for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
            names.append(slot == 0 ? "" : " ").append(bar.getKeyName(slot));
        }
        return names.toString();
    }

    // The name of the area behind the exit under the mouse, in a small dark box next to the
    // cursor (like the ground items' labels), kept on the screen.
    // A town portal under the mouse shows the same label: the area it leads to, with its owner's
    // name under it in grey.
    private void drawExitLabel(Canvas canvas) {
        lastExitPromptBox = null;
        lastExitLabel = null;
        lastPortalLabel = null;
        if (inventoryPanel.getHeld() != null) {
            return;
        }
        TownPortal portal = hoveredPortal;
        ZoneMap.Exit exit = portal == null ? exitAt(mouse.getX(), mouse.getY()) : null;
        if (exit == null && portal == null) {
            return;
        }
        String text = portal != null ? portalLabel(portal) : exitLabel(exit);
        String owner = portal != null ? portal.getOwnerName() : null;
        canvas.setFontSize(EXIT_LABEL_SIZE);
        int lineHeight = canvas.getTextAscent() + canvas.getTextDescent();
        int ownerSize = LABEL_SIZE;
        int width = canvas.getTextWidth(text) + 20;
        int height = lineHeight + 10;
        if (owner != null) {
            canvas.setFontSize(ownerSize);
            width = Math.max(width, canvas.getTextWidth(owner) + 20);
            height += canvas.getTextAscent() + canvas.getTextDescent();
            canvas.setFontSize(EXIT_LABEL_SIZE);
        }
        // Above right of the cursor; else the first other corner clear of the lines at the top
        // (the opened lock's line, the closed exit's line, the objective banner).
        List<Rectangle> avoid = new java.util.ArrayList<>();
        if (bossWithBar() != null) {
            avoid.add(new Rectangle(0, 0, Config.GAME_WIDTH, hud.bossBarBottom()));
        }
        if (openLine != null) {
            avoid.add(new Rectangle(0, OPEN_LINE_BASELINE - OPEN_LINE_SIZE, Config.GAME_WIDTH, OPEN_LINE_SIZE + 12));
        }
        if (closedLine != null || portalMessage != null) {
            int lines = closedLine != null && portalMessage != null ? 2 : 1;
            avoid.add(new Rectangle(0, CLOSED_LINE_BASELINE - TITLE_SIZE, Config.GAME_WIDTH, lines * (TITLE_SIZE + 8) + 4));
        }
        if (questTracker.getBanner() != null) {
            avoid.add(objectiveBannerBox());
        }
        if (areaBanner.isVisible() && areaBanner.getLastBox() != null && !areaBanner.isLastHidden()) {
            avoid.add(areaBanner.getLastBox());
        }
        int gap = EXIT_LABEL_FROM_CURSOR;
        int[][] corners = {{gap, -gap - height}, {gap, gap}, {-gap - width, -gap - height}, {-gap - width, gap}};
        Rectangle box = null;
        for (int[] corner : corners) {
            int x = Math.max(4, Math.min(Config.GAME_WIDTH - width - 4, mouse.getX() + corner[0]));
            int y = Math.max(4, Math.min(Config.GAME_HEIGHT - height - 4, mouse.getY() + corner[1]));
            Rectangle place = new Rectangle(x, y, width, height);
            boolean clear = true;
            for (Rectangle other : avoid) {
                clear &= !other.intersects(place);
            }
            if (box == null || clear) {
                box = place;
            }
            if (clear) {
                break;
            }
        }
        // No corner is clear (the cursor is among the top lines): just under them, at the cursor's side.
        boolean moved = true;
        while (moved) {
            moved = false;
            for (Rectangle other : avoid) {
                if (other.intersects(box)) {
                    box.y = other.y + other.height + 4;
                    moved = true;
                }
            }
        }
        // Not over the open inventory: the label moves left of it.
        if (inventoryPanel.isOpen() && box.x + box.width > inventoryPanel.getLeft() - 4) {
            box.x = Math.max(4, Math.min(box.x, mouse.getX() - gap - width));
            box.x = Math.min(box.x, inventoryPanel.getLeft() - 4 - width);
        }
        canvas.drawRectangle(box, LABEL_BACK);
        canvas.drawRectangleOutline(box.x, box.y, box.width, box.height, 1, EXIT_LABEL_EDGE);
        canvas.drawString(box.x + 10, box.y + 5 + canvas.getTextAscent(), text, Color.WHITE);
        lastExitPromptBox = box;
        if (owner != null) {
            int ownerTop = box.y + 5 + lineHeight;
            canvas.setFontSize(ownerSize);
            canvas.drawString(box.x + 10, ownerTop + canvas.getTextAscent(), owner, EXIT_LABEL_EDGE);
            lastPortalLabel = text;
        } else {
            lastExitLabel = text;
        }
    }

    // A pulsing blue oval flat on the ground round the feet, a brighter slice of it filling as
    // the cast goes on (world pixels: the camera is applied).
    private void drawCastCircle(Canvas canvas) {
        int x = (int) Math.round(player.getFeetX());
        int y = (int) Math.round(player.getFeetY());
        double pulse = 0.5 + 0.5 * Math.sin(portalCastLeft * Math.PI * 2 / 40);
        int width = (int) Math.round(96 + 12 * pulse);
        int height = width / 2;
        canvas.drawArc(x - width / 2, y - height / 2, width, height, 0, 360, CAST_GLOW);
        canvas.drawArc(x - width / 2, y - height / 2, width, height, 90,
                (int) Math.round(-getPortalCastProgress() * 360), CAST_RING);
    }

    // The closed exit's line in the middle of the screen, the opened lock's line at the top middle,
    // and a refused Portal Scroll's red line where the closed exit's goes.
    private void drawExitLines(Canvas canvas) {
        if (portalMessage != null) {
            canvas.setFontSize(TITLE_SIZE);
            int x = (Config.GAME_WIDTH - canvas.getTextWidth(portalMessage)) / 2;
            int y = closedLine != null ? CLOSED_LINE_BASELINE + TITLE_SIZE + 8 : CLOSED_LINE_BASELINE;
            canvas.drawString(x + 2, y + 2, portalMessage, SHADOW);
            canvas.drawString(x, y, portalMessage, NO_PORTALS_COLOUR);
        }
        if (closedLine != null) {
            canvas.setFontSize(TITLE_SIZE);
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(closedLine)) / 2, CLOSED_LINE_BASELINE, closedLine);
        }
        if (openLine != null) {
            canvas.setFontSize(OPEN_LINE_SIZE);
            drawText(canvas, (Config.GAME_WIDTH - canvas.getTextWidth(openLine)) / 2, OPEN_LINE_BASELINE, openLine);
        }
    }

    // White text with a dark copy behind it, readable on any ground.
    private void drawText(Canvas canvas, int x, int y, String text) {
        canvas.drawString(x + 2, y + 2, text, SHADOW);
        canvas.drawString(x, y, text, Color.WHITE);
    }
}
