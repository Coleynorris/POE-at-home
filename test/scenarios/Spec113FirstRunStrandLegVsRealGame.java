package scenarios;

import Exile.ui.AreaBanner;
import Exile.world.AreaInstance;
import Exile.actors.CharacterClass;
import Exile.world.Container;
import Exile.actors.Creature;
import Exile.world.DyingExileScene;
import Exile.items.EquipmentSlot;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.actors.Hillock;
import Exile.actors.HungryCorpse;
import Exile.world.InstanceCache;
import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Monster;
import Exile.items.MonsterDrops;
import Exile.actors.MonsterPack;
import Exile.audio.Music;
import Exile.audio.MusicTable;
import Exile.actors.Npc;
import Exile.actors.NpcTalk;
import Exile.ui.NpcTalkPanel;
import Exile.actors.Player;
import Exile.world.QuestFlags;
import Exile.world.QuestLog;
import Exile.ui.QuestTracker;
import Exile.items.Rarity;
import Exile.actors.SandSpitter;
import Exile.audio.SfxTable;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.audio.SoundEffects;
import Exile.ui.UiList;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec001MagicRareMonsters.MonsterPacks;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 113-first-run-strand-leg-vs-real-game:
// Compare a scripted run along The Twilight Strand with a real run, every 20 seconds.
public final class Spec113FirstRunStrandLegVsRealGame {
    private Spec113FirstRunStrandLegVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("first_run_strand", FirstRunStrand::new);
        registry.register("first_run_town", () -> new FirstRunStrand(true));
    }

    // QA08, first slice (spec 113): one scripted first run of The Twilight Strand, from waking on
    // the beach to the gate into Lioneye's Watch, on a new Marauder with the real starting kit and a
    // fixed seed, played only through the game's own mouse paths (clicks on the exile, the labels,
    // the monsters, the chest and the gate; a held button to walk). A shot every 20 s of run time,
    // each next to the frame of one real run (YouTube X2ePDOD67mo) at the same run time.
    static class FirstRunStrand implements CaptureScenario {
        private static final String NAME = "first_run_strand";
        // The run's seed: the instance (packs, monsters), the hits, the drops, the barrels' items.
        // The spec's number, not a seed picked from trials: the player's way of fighting (dodge(),
        // safeToSwing()) is what gets it through the packs.
        private static final long SEED = 113;
        private static final int PER_SECOND = 60;
        private static final int SHOT_EVERY = 20 * PER_SECOND;
        private static final int MAX_UPDATES = 900 * PER_SECOND;
        private static final int DRAW_EVERY = 5;
        // A monster, item or container given up on is tried again after this long.
        private static final int GIVE_UP_UPDATES = 5 * PER_SECOND;
        // A fight with no damage done and no step closer for this long is given up (waiting out
        // blows, see dodge(), takes time).
        private static final int GIVE_UP_FIGHT = 30 * PER_SECOND;
        // The flask keys (ExileGamePad's 1-5) and their slots; a life flask is drunk once life is
        // under half its maximum (the scripted player's choice, not a game number).
        private static final int[] FLASK_KEYS = {KeyEvent.VK_1, KeyEvent.VK_2, KeyEvent.VK_3, KeyEvent.VK_4, KeyEvent.VK_5};
        private static final EquipmentSlot[] FLASK_SLOTS = {EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5};
        private static final double DRINK_BELOW = 0.5;
        private static final String STRAND = "1_1_1";
        private static final String TOWN = "1_1_town";
        // The scripted player's choices (its own, not the game's): fight what comes this near,
        // pick up what lies this near, open the chest and break barrels this near, aim this far
        // ahead along the beach, read each speech this long.
        private static final double FIGHT_RANGE = 600;
        private static final double PICK_RANGE = 500;
        private static final double CHEST_RANGE = 700;
        private static final double BARREL_RANGE = 250;
        private static final double EXIT_RANGE = 700;
        private static final double LOOK_AHEAD = 300;
        private static final int READ_UPDATES = 90;
        // Dodging (see swingStarts): how far beyond a blow's reach the player steps, the updates of
        // slack for letting go of the button and pressing again, how much further than needed it
        // aims when it steps out (the walk stops at the point clicked), and
        // the shortest swing assumed before one is seen (the club's 690 ms, BaseItemTypes r561).
        private static final double DODGE_MARGIN = 25;
        private static final int DODGE_SPARE = 4;
        private static final double DODGE_STEP = 15;
        private static final int MIN_OUR_SWING = 42;
        // A sidestep starts this many updates before a spit leaves, and goes this far across; the
        // monsters within this distance are watched before each swing (a Drowned walking up, a
        // spitter at the edge of its band).
        private static final int SIDESTEP_LEAD = 6;
        private static final double SIDESTEP = 120;
        private static final double SAFETY_RANGE = 400;
        // Waiting for an opening lasts at most this long; then the player swings anyway.
        private static final int LONGEST_WAIT = 3 * PER_SECOND;
        // Where the player walks to strike with Heavy Strike: this far beside the monster's feet
        // (outside ZoneScene's click box, 32 px either side), and this much inside its own reach.
        private static final double BESIDE = 50;
        private static final double BESIDE_MARGIN = 10;
        // The Marauder's standing height in world pixels (Player.BASE_SPEED's note: 120 px); the
        // Templar of the video stands about 150 px tall in its 1080p frames (measured by eye).
        private static final double PLAYER_HEIGHT = 120;
        private static final double VIDEO_PLAYER_HEIGHT = 150;
        // Where the mouse may point: the screen less its edges and the HUD at the bottom.
        private static final int SAFE_LEFT = 60;
        private static final int SAFE_RIGHT = 1860;
        private static final int SAFE_TOP = 90;
        private static final int SAFE_BOTTOM = 880;

        // The reference run: "Path of Exile Noob Walkthrough - Twilight Strand" (a Templar, patch
        // 2.x, 1080p with side bars, played through without cuts). Its run time 0 is video 123 s,
        // the first frame after the loading screen where the character can be moved (it lies
        // until clicked). Frames every 20 s from there: video-frames.py frames X2ePDOD67mo 123 723 20.
        private static final String VIDEO = "X2ePDOD67mo";
        private static final int VIDEO_ZERO = 123;
        private static final String FRAMES = "tools/agent-loop/runs/.web-cache/video/X2ePDOD67mo/123-723-20/";
        private static final int VIDEO_FRAMES = 30;

        // One video frame read by eye: monsters alive on screen by type, the nearest one's
        // distance in the character's heights (-1: none), whether the beach is in view.
        private record VideoShot(int seconds, int drowned, int spitters, int others, double nearest, boolean usable,
                                 String shows) {
        }

        private static final VideoShot[] VIDEO_SHOTS = {
                new VideoShot(0, 0, 0, 0, -1, true, "the character lying at the water's edge"),
                new VideoShot(20, 0, 0, 0, -1, true, "the Dying Exile's talk window"),
                new VideoShot(40, 0, 0, 0, -1, true, "the exile and the Hungry Corpse dead on the sand"),
                new VideoShot(60, 0, 0, 0, -1, true, "inventory open, the class weapon equipped"),
                new VideoShot(80, 0, 1, 0, 1.5, true, "a Sand Spitter's name plate, the spitter by a rock"),
                new VideoShot(100, 1, 0, 0, 4.8, true, "one Drowned at the right edge, a dead spitter"),
                new VideoShot(120, 2, 0, 0, 0.5, true, "two Drowned by the cliff, one fought"),
                new VideoShot(140, 0, 0, 0, -1, true, "a barrel just broken, two corpses"),
                new VideoShot(160, 2, 0, 0, 3.5, true, "two Drowned walking up from the water, life at half"),
                new VideoShot(180, 0, 0, 0, -1, true, "inventory open: an Orb of Augmentation picked up"),
                new VideoShot(200, 1, 0, 0, 1.2, true, "one Drowned fought"),
                new VideoShot(220, 0, 0, 0, -1, true, "walking along the cliff"),
                new VideoShot(240, 3, 0, 0, 0.9, true, "three Drowned, one fought"),
                new VideoShot(260, 0, 0, 0, -1, true, "three corpses after the fight"),
                new VideoShot(280, 1, 0, 0, 0.3, true, "one Drowned fought at a wreck, life low"),
                new VideoShot(300, 0, 0, 0, -1, false, "the passive tree open, no beach in view"),
                new VideoShot(320, 0, 0, 0, -1, false, "the passive tree open, no beach in view"),
                new VideoShot(340, 0, 0, 0, -1, false, "the passive tree open, no beach in view"),
                new VideoShot(360, 0, 0, 0, -1, true, "walking past a wreck"),
                new VideoShot(380, 0, 0, 0, -1, true, "the Large Chest open beside the wreck"),
                new VideoShot(400, 3, 0, 0, 0.8, true, "three Drowned by a rock, one fought"),
                new VideoShot(420, 2, 0, 0, 1.3, true, "two Drowned, one fought"),
                new VideoShot(440, 3, 0, 0, 1.0, true, "three Drowned on the sand spit"),
                new VideoShot(460, 0, 0, 0, -1, true, "walking up the beach"),
                new VideoShot(480, 0, 0, 1, 1.0, true, "Hillock fought (his boss bar, 'Kill Hillock')"),
                new VideoShot(500, 0, 0, 1, 1.2, true, "Hillock at low life"),
                new VideoShot(520, 0, 0, 0, -1, true, "Hillock dead; inventory open, a shield picked up"),
                new VideoShot(540, 0, 0, 0, -1, true, "a magic shield's tooltip, Hillock's corpse"),
                new VideoShot(560, 0, 0, 0, -1, true, "at the gate: 'Enter town for your reward'"),
                new VideoShot(580, 0, 0, 0, -1, false, "the loading screen into Lioneye's Watch"),
        };
        // Monsters seen alive in the usable frames, each counted once (18 Drowned, 1 Sand
        // Spitter; Hillock apart): a lower bound, since a frame every 20 s misses some.
        private static final int VIDEO_MONSTERS_SEEN = 19;
        // The video's pace marks (run time, s), each between two frames: the middle of the two.
        private static final String[] MARKS = {"Dying Exile's death", "Heavy Strike picked up", "Large Chest opened",
                "first Sand Spitter killed", "Hillock first seen", "Hillock dead", "gate passed"};
        private static final int[] VIDEO_MARKS = {30, 50, 370, 90, 470, 515, 575};
        private static final String[] VIDEO_MARK_EVIDENCE = {
                "talk window at 20 s (video 143), both dead at 40 s (163)",
                "the Templar's class gem (Glacial Hammer, not Heavy Strike): not on the bar at 40 s, on it at 60 s (183)",
                "closed at 360 s (483), open at 380 s (503)",
                "spitter fought at 80 s (203), dead at 100 s (223)",
                "not in view at 460 s (583), fought at 480 s (603)",
                "alive at 509 s (video 632, frames 624-644-4), dead at 520 s (643)",
                "at the open gate at 569 s (video 692, frames 684-704-4), loading screen at 580 s (703)"};
        private static final String VIDEO_PICKUPS = "the class weapon (a staff) and the class skill gem at the start; "
                + "currency: an Orb of Augmentation (inventory at 180 s); a magic shield (Twig Spirit Shield, 520-540 s); "
                + "a helmet worn by 520 s (where it came from: unverified); the Large Chest's support gem: unverified "
                + "(not seen in the frames)";

        private enum Phase { FIRST_TALK, READ_FIRST, CLUB, SECOND_TALK, CORPSE, FREE }

        private enum Act { NONE, FIGHT, PICK, CHEST, BARREL, EXIT, WALK }

        private ExileGame game;
        private ZoneScene zone;
        private Player player;
        private Inventory bag;
        private NpcTalkPanel talk;
        private DyingExileScene scene;
        private Npc exile;
        private Hillock hillock;
        private Container chest;
        private ZoneMap.Exit exit;
        private java.util.List<double[]> route;
        private double routeLength;
        private int routeIndex;
        private CharacterClass characterClass;

        // Updates since the character woke (-1: not yet in the Strand).
        private int run = -1;
        private boolean done;
        private boolean died;
        private int exceptions;
        private Phase phase = Phase.FIRST_TALK;
        private int phaseStart;
        private int lastTap = -1000;

        // The mouse: a press held, the update it was last let go, a tap's release update.
        private boolean pressed;
        private int releasedAt = -1;
        private int tapUntil = -1;
        private Act act = Act.NONE;
        private Act holding = Act.NONE;
        private int actStart;
        private int attempts;
        private Monster target;
        private GroundItem pickTarget;
        private Container containerTarget;
        private double bestTargetLife;
        private double bestTargetDistance;
        private int lastProgress;
        private final java.util.Map<Object, Integer> given = new java.util.HashMap<>();
        private int drawnBefore;
        private int updateOnlyFrames;
        private double stuckX;
        private double stuckY;
        private int stuckSince;

        // The scripted player's way of fighting (its own play, as a player does it, not a game
        // rule): it steps out of a melee monster's reach while that monster winds up a blow (a blow
        // lands only on a target still within the monster's hitReach and in front of it,
        // Monster.landBlow), and starts a swing only when no blow can land before the swing is over
        // and the player has stepped back out. When each monster last started a swing, the length
        // of the player's own swing (the longest seen), and Heavy Strike on the bar.
        private final java.util.Map<Monster, Integer> swingStarts = new java.util.HashMap<>();
        private int ourSwing = MIN_OUR_SWING;
        private int ourSwingStart = -1;
        private int heavyStrikeKey = -1;
        private double heavyStrikeCost;
        private int keyUntil = -1;
        private int sidestepUntil = -1;
        private int unsafeSince = -1;
        private double stepSideX;
        private double stepSideY = 1;
        private int sidesteps;
        private int dodges;
        private int heavyStrikesUsed;
        private int flaskKey;
        private int flaskKeyUntil = -1;
        private int drinks;

        // Frame times (ms) of the play in the Strand; the loading frames are left out.
        private final double[] frameMillis = new double[MAX_UPDATES + 10];
        private final double[] updateOnlyMillis = new double[MAX_UPDATES + 10];
        private int frames;
        private int loadingUpdates;

        // Pace marks (run updates, -1: not reached), and the cues' first moments.
        private final int[] marks = {-1, -1, -1, -1, -1, -1, -1};
        private int townAt = -1;
        private int firstHitAt = -1;
        private int openLineAt = -1;
        private int extractAt = -1;
        private String[] sfxIds;
        private int[] sfxCounts;
        private int[] sfxFirst;
        private String lastSound = "none";
        private String lastTrack;
        private boolean trackSeen;
        private int silent;
        private int longestSilence;
        private double walked;
        private double lastX;
        private double lastY;

        // Monsters seen alive on the screen (Hillock and the Hungry Corpse apart), items seen on
        // the ground, picked up, and the shots' own counts.
        private final java.util.Set<Monster> seenInView = new java.util.HashSet<>();
        private final java.util.Set<GroundItem> seenGround = new java.util.HashSet<>();
        private final java.util.List<String> pickedUp = new java.util.ArrayList<>();
        private int monsterDrops;
        private int barrelDrops;
        private int dropsOutsideRule;
        private final java.util.List<Integer> shots = new java.util.ArrayList<>();
        private final int[][] ourCounts = new int[MAX_UPDATES / SHOT_EVERY + 2][3];
        private final double[] ourNearest = new double[MAX_UPDATES / SHOT_EVERY + 2];

        FirstRunStrand() {
            this(false);
        }

        // townLeg: the run goes on into Lioneye's Watch up to Nessa's first talk (first_run_town,
        // spec 114); the beach is played the same way but takes no shots of its own.
        FirstRunStrand(boolean townLeg) {
            this.townLeg = townLeg;
            // A run of up to 900 s plays 54 000 updates (and the town leg up to 120 s more):
            // unpaced, so it fits the capture's time limit.
            FrameCapture.allowFrames(MAX_UPDATES + 6000 + TOWN_LIMIT);
            FrameCapture.setUnpaced(true);
            // Even unpaced, a run of 4-8 minutes drawn in full (about 9 ms a frame) is longer than the
            // capture's 90 s: one frame in DRAW_EVERY is drawn (and every shot), the others only update.
            FrameCapture.setDrawEvery(DRAW_EVERY);
        }

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public InstanceCache makeInstanceCache() {
            return new InstanceCache(System::currentTimeMillis, SEED);
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                return;
            }
            try {
                step(game, updatesInZone);
            } catch (RuntimeException e) {
                exceptions++;
                FrameCapture.note(NAME + ": exception at run time " + seconds(run) + " s: " + e);
                e.printStackTrace();
            }
        }

        private void step(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (run < 0) {
                if (current == null || !STRAND.equals(current.getArea().getId())) {
                    return;
                }
                start(game, current);
                run = 0;
            } else {
                run++;
            }
            if (current == null) {
                // The gate's loading screen: the run clock goes on.
                if (marks[6] < 0) {
                    marks[6] = run;
                    noteMark(6);
                }
                loadingUpdates++;
                if (townLeg) {
                    watchMusic();
                } else {
                    shotIfDue(null);
                }
                return;
            }
            if (TOWN.equals(current.getArea().getId())) {
                if (townLeg) {
                    stepInTown(current);
                    return;
                }
                if (townAt < 0) {
                    townAt = run;
                    release();
                    FrameCapture.note(NAME + ": " + clock() + " entered " + current.getArea().getName() + " (" + TOWN
                            + ") after " + loadingUpdates + " loading updates");
                }
                shotIfDue(current);
                if (run - townAt >= 30) {
                    finish();
                }
                return;
            }
            // The previous frame's time (update + draw), when it was drawn; the first two frames of the
            // Strand (its load: the first drawing of its sprites) left out.
            int drawn = FrameCapture.getDrawnFrames();
            if (updatesInZone >= 2 && drawn != drawnBefore) {
                frameMillis[frames++] = game.getLastFrameMillis();
            } else if (updatesInZone >= 2) {
                // A frame that only updated (not drawn): its update's own time.
                updateOnlyMillis[updateOnlyFrames++] = FrameCapture.getLastUpdateNanos() / 1e6;
            }
            drawnBefore = drawn;
            watch();
            if (townLeg) {
                rememberBeforeTown();
            } else {
                shotIfDue(current);
            }
            if (player.isDead()) {
                died = true;
                FrameCapture.note(NAME + ": " + clock() + " the player died at " + place() + ", level " + player.getLevel()
                        + "; swings " + zone.getCombat().getLog().getSwingCount() + ", hits landed " + zone.getCombat().getLog().getHitsLanded() + ", missed "
                        + zone.getCombat().getLog().getAttacksMissed() + ", fighting " + (target == null ? "nothing" : target.getName() + " (life "
                        + Math.round(target.getLife()) + "/" + Math.round(target.getMaximumLife()) + ")"));
                finish();
                return;
            }
            if (run >= MAX_UPDATES) {
                FrameCapture.note(NAME + ": " + clock() + " 900 s reached before the town: AC1 fails");
                finish();
                return;
            }
            watchSwings();
            play();
        }

        // When each monster near the player started its swing, and how long the player's own
        // swings last (the scripted player's timing, see swingStarts).
        private void watchSwings() {
            java.util.List<Monster> monsters = zone.getInstance().getMonsters();
            for (int i = 0; i < monsters.size(); i++) {
                Monster monster = monsters.get(i);
                if (monster.getState() != Creature.State.ATTACK || monster.isDead()) {
                    continue;
                }
                int startedAt = run - monster.getStateUpdates();
                Integer known = swingStarts.get(monster);
                if (known == null || Math.abs(known - startedAt) > 2) {
                    swingStarts.put(monster, startedAt);
                }
            }
            if (player.getState() == Creature.State.ATTACK) {
                if (ourSwingStart < 0) {
                    ourSwingStart = run;
                }
            } else if (ourSwingStart >= 0) {
                ourSwing = Math.max(ourSwing, run - ourSwingStart);
                ourSwingStart = -1;
            }
            if (keyUntil >= 0 && run >= keyUntil) {
                game.getGamePad().release(heavyStrikeKey);
                keyUntil = -1;
            }
            drink();
        }

        private void start(ExileGame game, ZoneScene current) {
            this.game = game;
            zone = current;
            player = game.getPlayer();
            bag = player.getInventory();
            talk = zone.getTalkPanel();
            scene = zone.getExileScene();
            exile = zone.exileNpc();
            characterClass = player.getCharacterClass();
            zone.getCombat().seedRandoms(SEED);
            AreaInstance instance = zone.getInstance();
            for (Monster monster : instance.getMonsters()) {
                if (monster instanceof Hillock boss) {
                    hillock = boss;
                }
            }
            for (Container container : instance.getContainers()) {
                if (container.getKind() == Container.Kind.CHEST) {
                    chest = container;
                }
            }
            for (ZoneMap.Exit candidate : instance.getMap().getExits()) {
                if (exit == null || TOWN.equals(candidate.getTarget())) {
                    exit = candidate;
                }
            }
            route = zone.getLoadRoute() != null ? zone.getLoadRoute() : zone.routeToExit();
            for (int i = 1; i < route.size(); i++) {
                routeLength += Math.hypot(route.get(i)[0] - route.get(i - 1)[0], route.get(i)[1] - route.get(i - 1)[1]);
            }
            java.util.List<SfxTable.Line> lines = game.getSoundEffects().getTable().getLines();
            sfxIds = new String[lines.size()];
            for (int i = 0; i < lines.size(); i++) {
                sfxIds[i] = lines.get(i).eventId();
            }
            sfxCounts = new int[sfxIds.length];
            sfxFirst = new int[sfxIds.length];
            java.util.Arrays.fill(sfxFirst, -1);
            for (int i = 0; i < sfxIds.length; i++) {
                sfxCounts[i] = game.getSoundEffects().getFiredCount(sfxIds[i]);
            }
            lastX = player.getFeetX();
            lastY = player.getFeetY();
            stuckX = lastX;
            stuckY = lastY;
            Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            StringBuilder kit = new StringBuilder();
            for (Inventory.Placed placed : bag.getItems()) {
                kit.append(kit.length() == 0 ? "" : ", ").append(placed.item().getName()).append(" x")
                        .append(placed.item().getStackSize());
            }
            FrameCapture.note(NAME + ": run time 0.00 s = the first update in " + zone.getArea().getName() + " ("
                    + STRAND + ", area level " + zone.getArea().getLevel() + "): a new " + characterClass + " level "
                    + player.getLevel() + ", life " + Math.round(player.getLife()) + "/" + player.getMaximumLife()
                    + ", weapon " + (hand == null ? "none" : hand.getName()) + ", bag: " + kit + " (real kit, "
                    + "startsWithTestingKit false); seed " + SEED + " (instance cache, hits, drops, barrels, effects)");
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: route from the spawn (%.0f, %.0f) to the gate "
                            + "%s: %d points, %.0f px; Large Chest at (%d, %d); Hillock at (%.0f, %.0f); Dying Exile at "
                            + "(%.0f, %.0f)", NAME, route.get(0)[0], route.get(0)[1],
                    exit == null ? "none" : exit.getTarget(), route.size(), routeLength,
                    chest == null ? 0 : chest.getGroundX(), chest == null ? 0 : chest.getGroundY(),
                    hillock == null ? 0 : hillock.getFeetX(), hillock == null ? 0 : hillock.getFeetY(),
                    exile.getFeetX(), exile.getFeetY()));
            notePacks(instance);
            for (GroundItem item : instance.getGroundItems()) {
                seenGround.add(item);
                FrameCapture.note(NAME + ": " + clock() + " on the ground at the start: " + item.item().getName()
                        + " (" + item.item().getRarity() + ", " + item.item().getKind() + "), source: the class "
                        + "weapon placed for a new game (C03)");
            }
        }

        // AC3: the packs the instance spawned, by kind, against MonsterPacks r0 / r1.
        private void notePacks(AreaInstance instance) {
            StringBuilder drowned = new StringBuilder();
            StringBuilder spitters = new StringBuilder();
            int drownedPacks = 0;
            int spitterPacks = 0;
            int magic = 0;
            int rare = 0;
            boolean inside = true;
            int monsters = 0;
            for (MonsterPack pack : instance.getPacks()) {
                int leader = pack.kind() == MonsterPack.Kind.RARE_LED ? 1 : 0;
                int size = pack.members().size() - leader;
                inside &= size >= 1 && size <= 3;
                monsters += pack.members().size();
                String entry = size + (leader > 0 ? "+1 rare" : "") + (pack.kind() == MonsterPack.Kind.MAGIC ? " magic" : "");
                if ("Sand Spitter".equals(pack.monsterKind())) {
                    spitterPacks++;
                    spitters.append(spitters.length() == 0 ? "" : ", ").append(entry);
                } else {
                    drownedPacks++;
                    drowned.append(drowned.length() == 0 ? "" : ", ").append(entry);
                }
                magic += pack.kind() == MonsterPack.Kind.MAGIC ? 1 : 0;
                rare += leader;
            }
            FrameCapture.note(NAME + ": AC3 packs spawned: Act1-ZombieDrownedStrand (MonsterPacks r0, 1-3, weight 100) "
                    + drownedPacks + " packs, sizes [" + drowned + "]; Act1-SandspitterStrand (r1, 1-3, weight 50) "
                    + spitterPacks + " packs, sizes [" + spitters + "]; plus Hillock (map settings boss=hillock)");
            FrameCapture.note(NAME + ": AC3 every pack's size (its table count, a rare leader apart) inside 1-3 = " + inside
                    + "; at least one pack of each kind = " + (drownedPacks > 0 && spitterPacks > 0) + "; " + monsters
                    + " pack monsters in all; magic packs " + magic + ", rare-led packs " + rare
                    + " (the build's rule, AreaInstance MAGIC_PACK_SHARE 0.17 / RARE_PACK_SHARE 0.08, unchanged)");
        }

        // Once per update: the marks, the cues, the walk's length, what came into view and onto the ground.
        private void watch() {
            double x = player.getFeetX();
            double y = player.getFeetY();
            walked += Math.hypot(x - lastX, y - lastY);
            lastX = x;
            lastY = y;
            if (marks[0] < 0 && scene.isExileDead()) {
                marks[0] = run;
                noteMark(0);
            }
            if (marks[2] < 0 && chest != null && chest.getState() == Container.State.OPEN) {
                marks[2] = run;
                noteMark(2);
            }
            if (hillock != null) {
                if (marks[4] < 0 && !hillock.isDead() && inView(hillock.getFeetX(), hillock.getFeetY())) {
                    marks[4] = run;
                    noteMark(4);
                }
                if (extractAt < 0 && hillock.isExtracting()) {
                    extractAt = run;
                    FrameCapture.note(NAME + ": " + clock() + " Hillock starts pulling his sword out (life "
                            + Math.round(hillock.getLife()) + "/" + Math.round(hillock.getMaximumLife()) + ")");
                }
                if (marks[5] < 0 && hillock.isDead()) {
                    marks[5] = run;
                    noteMark(5);
                }
            }
            if (firstHitAt < 0 && zone.getCombat().getLog().getHitsLanded() > 0) {
                firstHitAt = run;
                FrameCapture.note(NAME + ": " + clock() + " the player's first hit landed");
            }
            if (openLineAt < 0 && zone.getOpenLine() != null) {
                openLineAt = run;
                FrameCapture.note(NAME + ": " + clock() + " AC6 gate opening line shown: \"" + zone.getOpenLine() + "\"");
            }
            java.util.List<Monster> monsters = zone.getInstance().getMonsters();
            for (int i = 0; i < monsters.size(); i++) {
                Monster monster = monsters.get(i);
                if (monster.isDead()) {
                    if (marks[3] < 0 && monster instanceof SandSpitter) {
                        marks[3] = run;
                        noteMark(3);
                    }
                } else if (monster != hillock && !(monster instanceof HungryCorpse)
                        && inView(monster.getFeetX(), monster.getFeetY())) {
                    seenInView.add(monster);
                }
            }
            SoundEffects effects = game.getSoundEffects();
            for (int i = 0; i < sfxIds.length; i++) {
                int count = effects.getFiredCount(sfxIds[i]);
                if (count != sfxCounts[i]) {
                    sfxCounts[i] = count;
                    lastSound = sfxIds[i];
                    if (sfxFirst[i] < 0) {
                        sfxFirst[i] = run;
                        FrameCapture.note(NAME + ": " + clock() + " AC6 sound effect first played: " + sfxIds[i]);
                    }
                }
            }
            String track = game.getMusic().getCurrentTrack();
            if (!trackSeen || !java.util.Objects.equals(track, lastTrack)) {
                trackSeen = true;
                lastTrack = track;
                FrameCapture.note(NAME + ": " + clock() + " AC6 music now: " + (track == null ? "silence" : track));
            }
            if (track == null) {
                silent++;
                longestSilence = Math.max(longestSilence, silent);
            } else {
                silent = 0;
            }
            java.util.List<GroundItem> items = zone.getInstance().getGroundItems();
            for (int i = 0; i < items.size(); i++) {
                GroundItem item = items.get(i);
                if (seenGround.add(item)) {
                    noteDrop(item);
                }
            }
        }

        // AC5: where a new ground item came from, and whether the build's drop code can make it here.
        private void noteDrop(GroundItem ground) {
            Item item = ground.item();
            String source;
            String check = "";
            boolean fromMonster = false;
            for (Item dropped : zone.getCombat().getLog().getLastDrops()) {
                fromMonster |= dropped == item;
            }
            if (item.getBase().getGem() == DyingExileScene.startGem(characterClass) && marks[1] < 0) {
                source = "the Hungry Corpse's death (DyingExileScene, the class gem)";
            } else if (item.getBase().getGem() == Container.startSupportGem(characterClass) && chest != null
                    && chest.getState() == Container.State.OPEN) {
                source = "the Large Chest (T:chests r39, the class's start support gem)";
            } else if (fromMonster) {
                monsterDrops++;
                Monster near = nearestDead(ground.x(), ground.y());
                source = "a kill (" + (near == null ? "?" : near.getRarity() + " " + near.getName()) + ", MonsterDrops)";
                boolean allowed = allowedDrop(item);
                dropsOutsideRule += allowed ? 0 : 1;
                check = "; spec 049 can make it at area level 1 = " + allowed;
            } else if (nearBrokenBarrel(ground.x(), ground.y())) {
                barrelDrops++;
                source = "a barrel (Container, ItemGenerator.random, spec 023)";
            } else {
                source = "unknown";
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s AC5 dropped at (%.0f, %.0f): %s (%s %s, "
                            + "item level %d, base drop level %s), source: %s%s", NAME, clock(), ground.x(), ground.y(),
                    item.getShownName(), item.getRarity(), item.getKind(), item.getItemLevel(), dropLevel(item.getBase()),
                    source, check));
        }

        private static String dropLevel(ItemBase base) {
            try {
                return String.valueOf(MonsterDrops.dropLevelOf(base));
            } catch (IllegalStateException e) {
                return "none";
            }
        }

        // The drop table of spec 049 at area level 1: a currency of its list or a gear base of its
        // list, whose drop level is at most the item level (1 + 0..2 by the monster's kind).
        private static boolean allowedDrop(Item item) {
            int level = item.getItemLevel();
            if (level < 1 || level > 3) {
                return false;
            }
            if (item.getBase().isCurrency()) {
                for (MonsterDrops.CurrencyDrop currency : MonsterDrops.currencies()) {
                    if (currency.base() == item.getBase()) {
                        return currency.dropLevel() <= level;
                    }
                }
                return false;
            }
            return MonsterDrops.gearBaseList().contains(item.getBase())
                    && MonsterDrops.dropLevelOf(item.getBase()) <= level && item.getRarity() != Rarity.UNIQUE;
        }

        private Monster nearestDead(double x, double y) {
            Monster best = null;
            double bestDistance = 250;
            for (Monster monster : zone.getInstance().getMonsters()) {
                double distance = Math.hypot(monster.getFeetX() - x, monster.getFeetY() - y);
                if (monster.isDead() && distance < bestDistance) {
                    best = monster;
                    bestDistance = distance;
                }
            }
            return best;
        }

        private boolean nearBrokenBarrel(double x, double y) {
            for (Container container : zone.getInstance().getContainers()) {
                if (container.getKind() == Container.Kind.BARREL && container.getState() == Container.State.BROKEN
                        && Math.hypot(container.getFootX() - x, container.getFootY() - y) < 200) {
                    return true;
                }
            }
            return false;
        }

        private void noteMark(int index) {
            FrameCapture.note(NAME + ": " + clock() + " AC4 mark: " + MARKS[index]);
        }

        // AC2: a shot every 20 s of run time, with its line.
        private void shotIfDue(ZoneScene current) {
            if (run % SHOT_EVERY != 0) {
                return;
            }
            int seconds = run / PER_SECOND;
            int index = run / SHOT_EVERY;
            shots.add(seconds);
            FrameCapture.request(NAME + "_t" + seconds);
            String music = game.getMusic().getCurrentTrack();
            if (current == null || current != zone) {
                ourNearest[index] = -1;
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC2 shot t=%d s (run update %d, run time "
                                + "%.2f s): %s, player life %.0f/%d, monsters alive in view 0, nearest monster none, ground "
                                + "items in view 0, music %s, last sound effect %s", NAME, seconds, run, run / 60.0,
                        current == null ? "loading screen (the gate passed)" : "in " + current.getArea().getName(),
                        player.getLife(), player.getMaximumLife(), music == null ? "silence" : music, lastSound));
                return;
            }
            int drowned = 0;
            int spitters = 0;
            int others = 0;
            double nearest = -1;
            String nearestName = "";
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (monster.isDead() || !inView(monster.getFeetX(), monster.getFeetY())) {
                    continue;
                }
                if (monster instanceof SandSpitter) {
                    spitters++;
                } else if ("Drowned".equals(monster.getTypeName()) && !(monster instanceof HungryCorpse)) {
                    drowned++;
                } else {
                    others++;
                }
                double distance = Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
                if (nearest < 0 || distance < nearest) {
                    nearest = distance;
                    nearestName = monster.getName();
                }
            }
            ourCounts[index][0] = drowned;
            ourCounts[index][1] = spitters;
            ourCounts[index][2] = others;
            ourNearest[index] = nearest < 0 ? -1 : nearest / PLAYER_HEIGHT;
            StringBuilder labels = new StringBuilder();
            int items = 0;
            for (GroundItem item : zone.getInstance().getGroundItems()) {
                if (inView(item.x(), item.y())) {
                    items++;
                    labels.append(labels.length() == 0 ? "" : ", ").append(item.item().getShownName());
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC2 shot t=%d s (run update %d, run time %.2f s): "
                            + "player at %s, life %.0f/%d, monsters alive in view %d (Drowned %d, Sand Spitter %d, other %d), "
                            + "nearest monster %s, ground items in view %d [%s], music %s, last sound effect %s", NAME, seconds,
                    run, run / 60.0, place(), player.getLife(), player.getMaximumLife(), drowned + spitters + others, drowned,
                    spitters, others, nearest < 0 ? "none" : String.format(java.util.Locale.ROOT, "%.0f px = %.1f heights (%s)",
                            nearest, nearest / PLAYER_HEIGHT, nearestName), items, labels,
                    music == null ? "silence" : music, lastSound));
        }

        // The scripted player: one decision per update, only mouse presses on the game's own paths.
        private void play() {
            if (tapUntil >= 0) {
                if (run >= tapUntil) {
                    release();
                    tapUntil = -1;
                }
                return;
            }
            switch (phase) {
                case FIRST_TALK -> {
                    if (talk.getSpeech() != null) {
                        FrameCapture.note(NAME + ": " + clock() + " the exile talks (no weapon): \""
                                + shortText(talk.getSpeech().getText()) + "\"");
                        next(Phase.READ_FIRST);
                    } else if (run - lastTap >= 120) {
                        tapNpc(exile);
                    }
                }
                case READ_FIRST -> {
                    if (talk.getSpeech() == null) {
                        next(Phase.CLUB);
                    } else if (run - phaseStart >= READ_UPDATES && run - lastTap >= 60) {
                        java.awt.Rectangle box = talk.getSpeech().getGoodbyeButton().bounds();
                        tap(box.x + box.width / 2, box.y + box.height / 2);
                    }
                }
                case CLUB -> playClub();
                case SECOND_TALK -> {
                    if (talk.getSpeech() != null) {
                        FrameCapture.note(NAME + ": " + clock() + " the exile talks (weapon equipped): \""
                                + shortText(talk.getSpeech().getText()) + "\"");
                        next(Phase.CORPSE);
                    } else if (run - lastTap >= 120) {
                        tapNpc(exile);
                    }
                }
                case CORPSE -> {
                    if (talk.getSpeech() != null && run - phaseStart >= READ_UPDATES && run - lastTap >= 60) {
                        java.awt.Rectangle box = talk.getSpeech().getGoodbyeButton().bounds();
                        tap(box.x + box.width / 2, box.y + box.height / 2);
                    } else if (scene.isExileDead() || run - phaseStart > 900) {
                        next(Phase.FREE);
                    }
                }
                case FREE -> playFree();
            }
        }

        private void next(Phase phase) {
            this.phase = phase;
            phaseStart = run;
        }

        private void playClub() {
            GroundItem club = null;
            for (GroundItem item : zone.getInstance().getGroundItems()) {
                if (item.item().getBase() == ItemBase.DRIFTWOOD_CLUB) {
                    club = item;
                }
            }
            if (club == null) {
                for (Inventory.Placed placed : bag.getItems()) {
                    if (placed.item().getBase() == ItemBase.DRIFTWOOD_CLUB) {
                        Item item = placed.item();
                        pickedUp.add(describePick(item));
                        FrameCapture.note(NAME + ": " + clock() + " AC5 picked up: " + describePick(item));
                        // Into the weapon slot as the inventory panel's own call does (Equipment.equip).
                        bag.remove(item);
                        player.getEquipment().equip(EquipmentSlot.MAIN_HAND, item);
                        player.refreshSkills();
                        FrameCapture.note(NAME + ": " + clock() + " equipped " + item.getName() + ": weapon in hand = "
                                + DyingExileScene.hasWeapon(player));
                        next(Phase.SECOND_TALK);
                        return;
                    }
                }
                return;
            }
            if (run - lastTap >= 120) {
                java.awt.Rectangle box = zone.getGroundLabels().labelBoxOf(club);
                if (box != null) {
                    tap(box.x + box.width / 2, box.y + box.height / 2);
                }
            }
        }

        private void playFree() {
            if (dodge()) {
                return;
            }
            Act wanted = Act.NONE;
            if (act == Act.PICK && pickTarget != null && !zone.getInstance().getGroundItems().contains(pickTarget)) {
                pick();
            }
            // The class gem the corpse dropped comes first, as a new player picks it up at once.
            GroundItem classGem = null;
            if (marks[1] < 0) {
                for (GroundItem item : zone.getInstance().getGroundItems()) {
                    if (item.item().getBase().getGem() == DyingExileScene.startGem(characterClass)) {
                        classGem = item;
                    }
                }
            }
            Monster fight = classGem == null ? chooseMonster() : null;
            GroundItem pick = classGem != null ? classGem : fight == null ? choosePick() : null;
            Container box = fight == null && pick == null ? chooseContainer() : null;
            if (fight != null) {
                wanted = Act.FIGHT;
            } else if (pick != null) {
                wanted = Act.PICK;
            } else if (box != null) {
                wanted = box.getKind() == Container.Kind.CHEST ? Act.CHEST : Act.BARREL;
            } else if (hillock != null && hillock.isDead() && exit != null
                    && Math.hypot(exit.getCentreX() - player.getFeetX(), exit.getCentreY() - player.getFeetY()) < EXIT_RANGE) {
                wanted = Act.EXIT;
            } else {
                wanted = Act.WALK;
            }
            Object object = wanted == Act.FIGHT ? fight : wanted == Act.PICK ? pick : box;
            if (wanted != act || (object != null && object != target && object != pickTarget && object != containerTarget)) {
                act = wanted;
                actStart = run;
                attempts = 0;
                target = fight;
                pickTarget = pick;
                containerTarget = box;
                bestTargetLife = fight == null ? 0 : fight.getLife();
                bestTargetDistance = Double.MAX_VALUE;
                lastProgress = run;
                if (pressed) {
                    release();
                    return;
                }
            }
            switch (act) {
                case FIGHT -> fight();
                case PICK -> pick();
                case CHEST, BARREL -> openContainer();
                case EXIT -> takeExit();
                case WALK -> walkRoute();
                default -> {
                }
            }
        }

        // The nearest living monster within reach of the walk (none given up on); the Hungry Corpse
        // only once the exile is dead; Hillock wherever he is once the beach is walked.
        private Monster chooseMonster() {
            Monster best = null;
            double bestDistance = FIGHT_RANGE;
            // The Sand Spitters first (they hit from afar, and die fast), then the others.
            for (int pass = 0; pass < 2 && best == null; pass++) {
                for (Monster monster : zone.getInstance().getMonsters()) {
                    double distance = Math.hypot(monster.getFeetX() - player.getFeetX(), monster.getFeetY() - player.getFeetY());
                    if (!monster.isDead() && distance < bestDistance && !isGiven(monster)
                            && (pass == 1 || monster instanceof SandSpitter)) {
                        best = monster;
                        bestDistance = distance;
                    }
                }
            }
            if (best instanceof SandSpitter && target != null && act == Act.FIGHT && target instanceof SandSpitter
                    && !target.isDead() && !isGiven(target)) {
                return target;
            }
            // The monster being fought stays the target while it is about as near as the nearest one
            // (a player hits what stands in front of him, not one behind the others).
            if (target != null && act == Act.FIGHT && !target.isDead() && !isGiven(target) && best != null
                    && Math.hypot(target.getFeetX() - player.getFeetX(), target.getFeetY() - player.getFeetY())
                    <= bestDistance + 60) {
                return target;
            }
            if (best == null && hillock != null && !hillock.isDead() && routeIndex >= route.size() - 1) {
                best = hillock;
            }
            return best;
        }

        // What the player picks up: currency, gems, flasks, the class weapon and every item of a
        // rarity above normal. Normal gear is left lying (noted at the end).
        private GroundItem choosePick() {
            if (pickTarget != null && act == Act.PICK && zone.getInstance().getGroundItems().contains(pickTarget)
                    && !isGiven(pickTarget)) {
                return pickTarget;
            }
            GroundItem best = null;
            double bestDistance = PICK_RANGE;
            for (GroundItem item : zone.getInstance().getGroundItems()) {
                double distance = Math.hypot(item.x() - player.getFeetX(), item.y() - player.getFeetY());
                if (wanted(item.item()) && distance < bestDistance && !isGiven(item)) {
                    best = item;
                    bestDistance = distance;
                }
            }
            return best;
        }

        private static boolean wanted(Item item) {
            return item.getBase().isCurrency() || item.getKind() == Item.Kind.GEM || item.getKind() == Item.Kind.FLASK
                    || item.getRarity() != Rarity.NORMAL || item.getBase() == ItemBase.DRIFTWOOD_CLUB;
        }

        private Container chooseContainer() {
            if (containerTarget != null && (act == Act.CHEST || act == Act.BARREL) && containerTarget.isClickable()
                    && !isGiven(containerTarget)) {
                return containerTarget;
            }
            Container best = null;
            double bestDistance = Double.MAX_VALUE;
            for (Container container : zone.getInstance().getContainers()) {
                double distance = Math.hypot(container.getFootX() - player.getFeetX(), container.getFootY() - player.getFeetY());
                boolean open = container.getKind() == Container.Kind.CHEST && container.getState() == Container.State.CLOSED
                        && distance < CHEST_RANGE;
                boolean barrel = container.getKind() == Container.Kind.BARREL && container.getState() == Container.State.INTACT
                        && distance < BARREL_RANGE;
                if ((open || barrel) && container.isClickable() && distance < bestDistance && !isGiven(container)) {
                    best = container;
                    bestDistance = distance;
                }
            }
            return best;
        }

        // The left button held on the monster's feet (B04): the game walks into reach and swings.
        private void fight() {
            double distance = Math.hypot(target.getFeetX() - player.getFeetX(), target.getFeetY() - player.getFeetY());
            if (target.getLife() < bestTargetLife - 0.01 || distance < bestTargetDistance - 20) {
                bestTargetLife = Math.min(bestTargetLife, target.getLife());
                bestTargetDistance = Math.min(bestTargetDistance, distance);
                lastProgress = run;
            }
            if (run - lastProgress > GIVE_UP_FIGHT) {
                giveUp(target, "no progress for " + GIVE_UP_FIGHT / PER_SECOND + " s");
                return;
            }
            int sx = zone.getCamera().toScreenX(target.getFeetX());
            int sy = zone.getCamera().toScreenY(target.getFeetY() - (attempts % 2 == 1 ? 50 : 0));
            if (!onSafeScreen(sx, sy)) {
                walkToward(target.getFeetX(), target.getFeetY());
                return;
            }
            if (safeToSwing()) {
                unsafeSince = -1;
            } else if (unsafeSince < 0 || player.getState() == Creature.State.ATTACK && run - unsafeSince >= LONGEST_WAIT) {
                // (A swing made without an opening has started: the next one waits again.)
                unsafeSince = run;
            }
            if (unsafeSince >= 0 && run - unsafeSince < LONGEST_WAIT) {
                // A blow could land before a swing ends: no new swing (the button let go ends the
                // lock once the swing under way is over); the monsters come, and dodge() steps out.
                // After LONGEST_WAIT the player swings all the same, as one does when no opening comes.
                if (pressed) {
                    release();
                }
                return;
            }
            if (useHeavyStrike(sx, sy, distance)) {
                return;
            }
            if (holding == Act.WALK) {
                release();
                return;
            }
            if (!pressed) {
                if (press(sx, sy, Act.FIGHT)) {
                    actStart = run;
                }
                return;
            }
            Monster locked = zone.getCombat().getAttackTarget();
            if (locked != null && locked != target && !locked.isDead()) {
                // The click took the monster in front of it (they stand close): fight that one.
                target = locked;
                bestTargetLife = locked.getLife();
                bestTargetDistance = Double.MAX_VALUE;
                lastProgress = run;
                return;
            }
            if (run - actStart >= 3 && locked != target) {
                // The press went to something else (a label in the way): let go and aim again.
                attempts++;
                release();
                if (attempts > 6) {
                    giveUp(target, "the click never locked on it");
                }
            }
        }

        // Updates until this monster's next blow lands (a Sand Spitter's: its next spit leaves its
        // mouth), or MAX_VALUE if dead. A swing under way lands at its hit moment; otherwise the next
        // one starts once its rest since the last start is over and it stands close enough (a melee
        // monster within its attackReach, a spitter within its band: it walks there at its speed),
        // and lands a wind-up later.
        private int blowIn(Monster monster, double distance) {
            if (monster.isDead()) {
                return Integer.MAX_VALUE;
            }
            double swing = monster.getStateDuration(Creature.State.ATTACK) / monster.attackAnimationRate();
            int windUp = (int) Math.ceil(monster.getHitMoment() * swing);
            if (monster.getState() == Creature.State.ATTACK && monster.getStateProgress() < monster.getHitMoment()) {
                return (int) Math.ceil((monster.getHitMoment() - monster.getStateProgress()) * swing);
            }
            Integer started = swingStarts.get(monster);
            int rest = started == null ? 0 : Math.max(0, started + monster.getAttackRestUpdates() - run);
            double reach = monster instanceof SandSpitter ? SandSpitter.MAX_DISTANCE : monster.getAttackReach();
            int approach = (int) Math.ceil(Math.max(0, distance - reach) / Math.max(0.1, monster.getSpeed()));
            return Math.max(rest, approach) + windUp;
        }

        // Updates the player needs to get out of the way of this monster's blow: walking beyond a
        // melee blow's reach, or sideways off a spit's line (none: a moving player is already off it).
        private int stepOutUpdates(Monster monster, double distance) {
            if (monster instanceof SandSpitter) {
                return 0;
            }
            return (int) Math.ceil(Math.max(0, monster.getHitReach() + DODGE_MARGIN - distance) / Player.BASE_SPEED);
        }

        // Out of the way of a blow about to land: a melee monster within reach winding up one (walk
        // straight away from it, from all of them, beyond their reach), or a Sand Spitter about to
        // spit (walk across its line of fire until the ball has gone by: it flies at where the
        // player stood). True while stepping out.
        private boolean dodge() {
            if (!player.canAct()) {
                return false;
            }
            double awayX = 0;
            double awayY = 0;
            boolean threat = false;
            // How far to go: just beyond the farthest-reaching blow (stepping further only makes the
            // way back longer, past the monster's rest).
            double stepNeeded = 0;
            java.util.List<Monster> monsters = zone.getInstance().getMonsters();
            for (int i = 0; i < monsters.size(); i++) {
                Monster monster = monsters.get(i);
                double dx = player.getFeetX() - monster.getFeetX();
                double dy = player.getFeetY() - monster.getFeetY();
                double distance = Math.hypot(dx, dy);
                if (monster.isDead() || monster.getState() != Creature.State.ATTACK
                        || monster.getStateProgress() >= monster.getHitMoment() || distance < 1) {
                    continue;
                }
                if (monster instanceof SandSpitter) {
                    int fireIn = blowIn(monster, distance);
                    if (distance <= SandSpitter.SHOT_RANGE && fireIn <= SIDESTEP_LEAD) {
                        // Across the line, on the side with open ground (the last side kept if both are).
                        double sideX = -dy / distance;
                        double sideY = dx / distance;
                        if (sideX * stepSideX + sideY * stepSideY < 0) {
                            sideX = -sideX;
                            sideY = -sideY;
                        }
                        if (!zone.isOpenGround(player.getFeetX() + sideX * SIDESTEP, player.getFeetY() + sideY * SIDESTEP)) {
                            sideX = -sideX;
                            sideY = -sideY;
                        }
                        if (run > sidestepUntil) {
                            sidesteps++;
                        }
                        stepSideX = sideX;
                        stepSideY = sideY;
                        sidestepUntil = Math.max(sidestepUntil,
                                run + fireIn + (int) Math.ceil(distance / SandSpitter.SHOT_SPEED) + 2);
                    }
                    continue;
                }
                if (distance > monster.getHitReach() + DODGE_MARGIN) {
                    continue;
                }
                threat = true;
                awayX += dx / distance;
                awayY += dy / distance;
                stepNeeded = Math.max(stepNeeded, monster.getHitReach() + DODGE_MARGIN - distance);
            }
            if (threat) {
                double length = Math.hypot(awayX, awayY);
                if (length < 0.01) {
                    // Hemmed in on both sides: step out sideways.
                    awayX = -awayY;
                    awayY = 1;
                    length = Math.hypot(awayX, awayY);
                }
                if (holding != Act.WALK) {
                    dodges++;
                }
                double step = Math.max(stepNeeded, 0) + DODGE_STEP;
                walkToward(player.getFeetX() + awayX / length * step, player.getFeetY() + awayY / length * step);
                return true;
            }
            if (run <= sidestepUntil) {
                walkToward(player.getFeetX() + stepSideX * SIDESTEP, player.getFeetY() + stepSideY * SIDESTEP);
                return true;
            }
            return false;
        }

        // True if the player can walk into reach of the target, swing, and step out of reach before
        // any melee monster lands a blow, and before another Sand Spitter's ball reaches the player standing
        // still (the target spitter's own is not waited for: one Heavy Strike kills it). A pack of
        // spitters may never leave an opening: fight() then swings anyway after LONGEST_WAIT.
        // Spits are sidestepped while waiting (dodge()).
        private boolean safeToSwing() {
            java.util.List<Monster> monsters = zone.getInstance().getMonsters();
            for (int i = 0; i < monsters.size(); i++) {
                Monster monster = monsters.get(i);
                double distance = Math.hypot(player.getFeetX() - monster.getFeetX(), player.getFeetY() - monster.getFeetY());
                if (distance > SAFETY_RANGE) {
                    continue;
                }
                if (monster instanceof SandSpitter) {
                    // Another spitter's ball arriving while the player stands swinging (the target's
                    // own is not waited for: the swing kills it).
                    if (monster != target && !monster.isDead() && distance <= SandSpitter.SHOT_RANGE
                            && blowIn(monster, distance) + distance / SandSpitter.SHOT_SPEED <= ourSwing) {
                        return false;
                    }
                    continue;
                }
                // The target is swung at from within the player's reach: the player walks there first
                // (it need not come to him), and steps out from there.
                double at = distance;
                int walkIn = 0;
                if (monster == target) {
                    at = Math.min(distance, player.getReach() - BESIDE_MARGIN);
                    walkIn = (int) Math.ceil((distance - at) / Player.BASE_SPEED);
                }
                int blow = blowIn(monster, at);
                if (blow != Integer.MAX_VALUE && blow <= walkIn + ourSwing + stepOutUpdates(monster, at) + DODGE_SPARE) {
                    return false;
                }
            }
            return true;
        }

        // Heavy Strike from the bar on a magic, rare or unique monster or a Sand Spitter in reach (the
        // key pressed with the cursor on it; the skill swings where the cursor is): its mana goes on
        // the monsters that take longest to kill, and on the spitters, which one blow of it kills
        // (15 life against 6-8 x 224% damage). True if the key was pressed (or the button let go for it).
        // Out of reach, the player walks up beside the monster with a click on the ground next to its
        // feet (a click on the monster itself would start a plain swing as soon as it is in reach).
        private boolean useHeavyStrike(int sx, int sy, double distance) {
            boolean worth = target.getRarity() != Rarity.NORMAL || target instanceof Hillock || target instanceof SandSpitter;
            if (heavyStrikeKey < 0 || player.getMana() < heavyStrikeCost || !worth) {
                return false;
            }
            if (distance > player.getReach() - BESIDE_MARGIN) {
                // The near side first; the far one if the near is water or rock; neither: the plain
                // click on the monster (fight() goes on to it).
                double side = player.getFeetX() < target.getFeetX() ? -BESIDE : BESIDE;
                if (!zone.isOpenGround(target.getFeetX() + side, target.getFeetY())) {
                    side = -side;
                    if (!zone.isOpenGround(target.getFeetX() + side, target.getFeetY())) {
                        return false;
                    }
                }
                if (pressed && holding == Act.WALK && player.getState() == Creature.State.IDLE) {
                    // The button held on the spot and the player not walking: no way there.
                    return false;
                }
                walkToward(target.getFeetX() + side, target.getFeetY());
                return true;
            }
            if (pressed) {
                release();
                return true;
            }
            if (keyUntil < 0 && player.canAct()) {
                game.getMouse().placeAt(sx, sy);
                game.getGamePad().press(heavyStrikeKey);
                keyUntil = run + 2;
                heavyStrikesUsed++;
            }
            return true;
        }

        // Heavy Strike's key on the bar and its mana cost, once the gem is in the weapon.
        private void findHeavyStrike(Item gem) {
            SkillBar bar = player.getSkillBar();
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                Skill skill = bar.skillIn(slot, player.getSkills());
                if (skill != null && skill.getGem() == gem) {
                    heavyStrikeKey = bar.getKey(slot);
                    heavyStrikeCost = skill.computeStats(player).manaCost;
                    FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s %s on the bar, key %s, mana cost %.0f "
                                    + "(of %.0f)", NAME, clock(), skill.getType().getDisplayName(), bar.getKeyName(slot),
                            heavyStrikeCost, (double) player.getMaximumMana()));
                    return;
                }
            }
            FrameCapture.note(NAME + ": " + clock() + " " + gem.getName() + " is not on the skill bar");
        }

        private void pick() {
            if (!zone.getInstance().getGroundItems().contains(pickTarget)) {
                if (bagHolds(pickTarget.item()) || isSocketed(pickTarget.item())) {
                    picked(pickTarget.item());
                } else {
                    FrameCapture.note(NAME + ": " + clock() + " " + pickTarget.item().getName() + " left the ground "
                            + "but is not in the bag");
                }
                act = Act.NONE;
                pickTarget = null;
                return;
            }
            if (run - lastTap < 240) {
                return;
            }
            java.awt.Rectangle box = zone.getGroundLabels().labelBoxOf(pickTarget);
            if (box == null || !onSafeScreen(box.x + box.width / 2, box.y + box.height / 2)) {
                walkToward(pickTarget.x(), pickTarget.y());
                return;
            }
            if (pressed) {
                release();
                return;
            }
            if (++attempts > 4) {
                giveUp(pickTarget, "its label click never picked it up");
                return;
            }
            tap(box.x + box.width / 2, box.y + box.height / 2);
        }

        // In the bag itself, or joined to a stack of its kind already there (a Scroll of Wisdom).
        private boolean bagHolds(Item item) {
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item() == item || placed.item().stacksWith(item)) {
                    return true;
                }
            }
            return false;
        }

        // A life flask picked up goes from the bag into the first empty flask slot, as the inventory
        // panel's double click does (Equipment.bestSlotFor, Equipment.equip).
        private void belt(Item flask) {
            EquipmentSlot slot = player.getEquipment().bestSlotFor(flask);
            if (slot == null || player.getEquipment().get(slot) != null || !bagHolds(flask)) {
                return;
            }
            bag.remove(flask);
            player.getEquipment().equip(slot, flask);
            FrameCapture.note(NAME + ": " + clock() + " " + flask.getName() + " put in the flask slot "
                    + (slot.ordinal() - EquipmentSlot.FLASK_1.ordinal() + 1) + " (its key drinks it)");
        }

        // Life under DRINK_BELOW of the maximum: the key of a life flask that has the charges for a
        // drink and is not already working is pressed for a frame (ExileGamePad's flask keys 1-5).
        private void drink() {
            if (flaskKeyUntil >= 0) {
                if (run >= flaskKeyUntil) {
                    game.getGamePad().release(flaskKey);
                    flaskKeyUntil = -1;
                }
                return;
            }
            if (player.isDead() || player.getLife() >= DRINK_BELOW * player.getMaximumLife()) {
                return;
            }
            for (int i = 0; i < FLASK_KEYS.length; i++) {
                Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                if (flask != null && flask.getBase().getLifePerUse() > 0 && !player.isRecovering(flask)
                        && flask.getCharges() >= flask.getBase().getChargesPerUse()) {
                    flaskKey = FLASK_KEYS[i];
                    game.getGamePad().press(flaskKey);
                    flaskKeyUntil = run + 1;
                    drinks++;
                    return;
                }
            }
        }

        private boolean isSocketed(Item item) {
            Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            if (hand == null) {
                return false;
            }
            for (Item.Socket socket : hand.getSockets()) {
                if (socket.getGem() == item) {
                    return true;
                }
            }
            return false;
        }

        private void picked(Item item) {
            pickedUp.add(describePick(item));
            FrameCapture.note(NAME + ": " + clock() + " AC5 picked up: " + describePick(item));
            if (item.getKind() == Item.Kind.FLASK && item.getBase().getLifePerUse() > 0) {
                belt(item);
            }
            GemType classGem = DyingExileScene.startGem(characterClass);
            if (item.getBase().getGem() == classGem && marks[1] < 0) {
                marks[1] = run;
                noteMark(1);
                socket(item);
            }
        }

        // The class gem into a free socket of its colour in the weapon, as the inventory panel's
        // own call does (Item.Socket.setGem after the colour check).
        private void socket(Item gem) {
            Item hand = player.getEquipment().get(EquipmentSlot.MAIN_HAND);
            if (hand == null) {
                return;
            }
            for (Item.Socket socket : hand.getSockets()) {
                if (socket.getGem() == null && socket.getColour().accepts(gem.getBase().getGem().getColour())) {
                    bag.remove(gem);
                    socket.setGem(gem);
                    player.refreshSkills();
                    FrameCapture.note(NAME + ": " + clock() + " " + gem.getName() + " socketed in " + hand.getName()
                            + " (a " + socket.getColour() + " socket)");
                    findHeavyStrike(gem);
                    return;
                }
            }
            FrameCapture.note(NAME + ": " + clock() + " no free socket for " + gem.getName() + " in " + hand.getName());
        }

        private static String describePick(Item item) {
            return item.getShownName() + " (" + item.getKind() + ", " + item.getRarity() + ")";
        }

        private void openContainer() {
            boolean done = containerTarget.getKind() == Container.Kind.CHEST
                    ? containerTarget.getState() == Container.State.OPEN
                    : containerTarget.getState() == Container.State.BROKEN;
            if (done) {
                act = Act.NONE;
                containerTarget = null;
                return;
            }
            if (run - lastTap < 180) {
                return;
            }
            int sx = zone.getCamera().toScreenX(containerTarget.getFootX());
            int sy = zone.getCamera().toScreenY(containerTarget.getFootY() - 30 - 15 * (attempts % 3));
            if (!onSafeScreen(sx, sy)) {
                walkToward(containerTarget.getFootX(), containerTarget.getFootY());
                return;
            }
            if (pressed) {
                release();
                return;
            }
            if (++attempts > 8) {
                giveUp(containerTarget, "its click never took");
                return;
            }
            tap(sx, sy);
        }

        private void takeExit() {
            if (run - lastTap < 180) {
                return;
            }
            int sx = zone.getCamera().toScreenX(exit.getCentreX());
            int sy = zone.getCamera().toScreenY(exit.getCentreY());
            if (!onSafeScreen(sx, sy) || zone.getExits().exitAt(sx, sy) == null) {
                walkToward(exit.getCentreX(), exit.getCentreY());
                return;
            }
            if (pressed) {
                release();
                return;
            }
            FrameCapture.note(NAME + ": " + clock() + " clicking the gate (" + zone.getExits().exitLabel(exit) + ", open = "
                    + zone.getExits().describeExitOpen(exit) + ")");
            tap(sx, sy);
        }

        // The left button held on a point of the beach some way ahead (the game walks to the cursor).
        private void walkRoute() {
            while (routeIndex < route.size() - 1 && Math.hypot(route.get(routeIndex)[0] - player.getFeetX(),
                    route.get(routeIndex)[1] - player.getFeetY()) < LOOK_AHEAD) {
                routeIndex++;
            }
            double[] point = route.get(routeIndex);
            if (routeIndex >= route.size() - 1 && Math.hypot(point[0] - player.getFeetX(), point[1] - player.getFeetY()) < 60) {
                // At the gate with Hillock alive and out of reach: nothing to do but wait for him.
                release();
                return;
            }
            walkToward(point[0], point[1]);
            if (run - stuckSince >= 90) {
                if (Math.hypot(player.getFeetX() - stuckX, player.getFeetY() - stuckY) < 30 && pressed
                        && routeIndex < route.size() - 1) {
                    routeIndex++;
                    release();
                }
                stuckX = player.getFeetX();
                stuckY = player.getFeetY();
                stuckSince = run;
            }
        }

        private void walkToward(double x, double y) {
            double dx = x - player.getFeetX();
            double dy = y - player.getFeetY();
            double length = Math.hypot(dx, dy);
            int sx = zone.getCamera().toScreenX(x);
            int sy = zone.getCamera().toScreenY(y);
            if (!onSafeScreen(sx, sy) && length > 0) {
                double step = Math.min(length, 350);
                sx = zone.getCamera().toScreenX(player.getFeetX() + dx / length * step);
                sy = zone.getCamera().toScreenY(player.getFeetY() + dy / length * step);
            }
            sx = Math.max(SAFE_LEFT, Math.min(SAFE_RIGHT, sx));
            sy = Math.max(SAFE_TOP, Math.min(SAFE_BOTTOM, sy));
            if (!onSafeScreen(sx, sy)) {
                // Toward the top right corner: aim at its edge, below the minimap.
                sy = 440;
            }
            if (pressed && holding != Act.WALK) {
                release();
                return;
            }
            if (pressed) {
                game.getMouse().placeAt(sx, sy);
            } else {
                press(sx, sy, Act.WALK);
            }
        }

        private void giveUp(Object what, String why) {
            given.put(what, run);
            FrameCapture.note(NAME + ": " + clock() + " gave up on " + (what instanceof Monster monster ? monster.getName()
                    : what instanceof GroundItem item ? item.item().getShownName()
                    : what instanceof Container container ? container.getName() : what) + ": " + why);
            release();
            act = Act.NONE;
        }

        private boolean isGiven(Object what) {
            Integer at = given.get(what);
            return at != null && run - at < GIVE_UP_UPDATES;
        }

        private void tapNpc(Npc npc) {
            int sx = zone.getCamera().toScreenX(npc.getFeetX());
            int sy = zone.getCamera().toScreenY(npc.getFeetY() - (npc.isLying() ? 0 : 50));
            if (pressed) {
                release();
                return;
            }
            tap(sx, sy);
        }

        // A press for two updates, then let go (the click path reads the press).
        private void tap(int x, int y) {
            if (press(x, y, Act.NONE)) {
                tapUntil = run + 2;
                lastTap = run;
            }
        }

        // A new press needs the button up for an update first.
        private boolean press(int x, int y, Act kind) {
            if (pressed || run <= releasedAt) {
                return false;
            }
            game.getMouse().placeAt(x, y);
            game.getMouse().setLeftPressed(true);
            pressed = true;
            holding = kind;
            return true;
        }

        private void release() {
            if (game != null) {
                game.getMouse().setLeftPressed(false);
            }
            if (pressed) {
                releasedAt = run;
            }
            pressed = false;
            holding = Act.NONE;
        }

        private static boolean onSafeScreen(int x, int y) {
            // Not under the minimap and the area's name in the top right corner either.
            return x >= SAFE_LEFT && x <= SAFE_RIGHT && y >= SAFE_TOP && y <= SAFE_BOTTOM && !(x > 1560 && y < 440);
        }

        private boolean inView(double x, double y) {
            int sx = zone.getCamera().toScreenX(x);
            int sy = zone.getCamera().toScreenY(y);
            return sx >= 0 && sx < Engine.Config.GAME_WIDTH && sy >= 0 && sy < Engine.Config.GAME_HEIGHT;
        }

        private String clock() {
            return String.format(java.util.Locale.ROOT, "[run time %.2f s]", run / 60.0);
        }

        private static String seconds(int updates) {
            return String.format(java.util.Locale.ROOT, "%.2f", updates / 60.0);
        }

        // A moment of the run with its unit, or "never" (-1: it did not happen).
        private static String at(int updates) {
            return updates < 0 ? "never" : seconds(updates) + " s";
        }

        private String place() {
            return "(" + Math.round(player.getFeetX()) + ", " + Math.round(player.getFeetY()) + ")";
        }

        private static String shortText(String text) {
            String line = text.replace("\n", " ");
            return line.length() > 70 ? line.substring(0, 70) + "..." : line;
        }

        // The end of the run: the summaries of items 3-8, the speed line, the compare images,
        // the numbered differences and AC1's line.
        private void finish() {
            done = true;
            release();
            if (townLeg) {
                finishTown();
                return;
            }
            try {
                noteSummaries();
                writeCompares();
            } catch (RuntimeException e) {
                exceptions++;
                FrameCapture.note(NAME + ": exception while writing the summaries: " + e);
                e.printStackTrace();
            }
            boolean town = townAt >= 0;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC1 shots taken at run times %s s", NAME, shots));
            FrameCapture.note(String.format(java.util.Locale.ROOT, "first_run_strand: reached town = %b at run time %s "
                            + "(under 900 s = %b), player died = %b, exceptions = %d", town, town ? seconds(townAt) + " s" : "none",
                    town && townAt < MAX_UPDATES, died, exceptions));
            game.stop();
        }

        private void noteSummaries() {
            // AC3: monsters per 1000 px.
            double ours = seenInView.size() * 1000 / routeLength;
            double video = VIDEO_MONSTERS_SEEN * 1000 / routeLength;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC3 beach length walked %.0f px (the route from "
                            + "the spawn to the gate %.0f px); monsters seen alive on the screen %d (Hillock and the Hungry "
                            + "Corpse apart) = %.2f per 1000 px of the beach; the video: %d seen alive in its usable frames "
                            + "(a lower bound) over the same beach = %.2f per 1000 px; ours / video = %.2f (within a factor "
                            + "of 2 = %b)", NAME, walked, routeLength, seenInView.size(), ours, VIDEO_MONSTERS_SEEN, video,
                    ours / video, ours / video >= 0.5 && ours / video <= 2));
            // AC4: pace marks.
            int previous = -1;
            boolean inOrder = true;
            for (int i = 0; i < MARKS.length; i++) {
                int mark = marks[i];
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 mark %d %s: ours %s, video %d s (%s)",
                        NAME, i + 1, MARKS[i], mark < 0 ? "not reached" : seconds(mark) + " s", VIDEO_MARKS[i],
                        VIDEO_MARK_EVIDENCE[i]));
                if (mark >= 0 && i != 3) {
                    inOrder &= mark >= previous;
                    previous = mark;
                }
            }
            double gate = marks[6] < 0 ? -1 : marks[6] / (double) PER_SECOND;
            String gateText = gate < 0 ? "not reached" : String.format(java.util.Locale.ROOT, "%.2f s", gate);
            String ratioText = gate < 0 ? "none" : String.format(java.util.Locale.ROOT, "%.2f", gate / VIDEO_MARKS[6]);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 marks in the run's order = %b (the first "
                            + "Sand Spitter kill falls where the beach puts it); gate passed ours %s (60-480 s = %b), "
                            + "video %d s, ratio %s (0.4-2.0 = %b)", NAME, inOrder, gateText, gate >= 60 && gate <= 480,
                    VIDEO_MARKS[6], ratioText, gate >= 0 && gate / VIDEO_MARKS[6] >= 0.4 && gate / VIDEO_MARKS[6] <= 2.0));
            // Item 4: counts and spacing per shot, ours next to the video's.
            for (int seconds : shots) {
                int index = seconds / 20;
                VideoShot shot = index < VIDEO_SHOTS.length ? VIDEO_SHOTS[index] : null;
                String theirs = shot == null ? "no frame (the video's run is in town by then): unverified"
                        : !shot.usable() ? "unverified: " + shot.shows()
                        : String.format(java.util.Locale.ROOT, "Drowned %d, Sand Spitter %d, other %d, nearest %s (%s)",
                        shot.drowned(), shot.spitters(), shot.others(),
                        shot.nearest() < 0 ? "none" : String.format(java.util.Locale.ROOT, "%.1f heights", shot.nearest()),
                        shot.shows());
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: counts t=%d s: ours Drowned %d, Sand Spitter "
                                + "%d, other %d, nearest %s | video %s", NAME, seconds, ourCounts[index][0],
                        ourCounts[index][1], ourCounts[index][2], ourNearest[index] < 0 ? "none"
                                : String.format(java.util.Locale.ROOT, "%.1f heights", ourNearest[index]), theirs));
            }
            // AC5: drops.
            StringBuilder left = new StringBuilder();
            for (GroundItem item : zone.getInstance().getGroundItems()) {
                left.append(left.length() == 0 ? "" : ", ").append(item.item().getShownName()).append(" (")
                        .append(item.item().getRarity()).append(')');
            }
            FrameCapture.note(NAME + ": AC5 picked up over the leg: " + pickedUp);
            FrameCapture.note(NAME + ": AC5 items dropped by kills: " + monsterDrops + "; by barrels: " + barrelDrops
                    + "; of these, items spec 049's drop table cannot make at area level 1: " + dropsOutsideRule
                    + " (each drop's own line says which); left lying on the beach: [" + left + "]");
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: the scripted player's fighting: %d steps out of a "
                            + "blow's reach, %d sidesteps off a spit's line, %d Heavy Strikes from the bar (key pressed on the target), %d plain swings "
                            + "(left clicks, B04), %d life flask drinks (flask keys); its own swing %d updates; level %d at the end, life %.0f/%d",
                    NAME, dodges, sidesteps, heavyStrikesUsed, zone.getCombat().getLog().getSwingCount(), drinks, ourSwing, player.getLevel(), player.getLife(),
                    player.getMaximumLife()));
            FrameCapture.note(NAME + ": AC5 the video's pick-ups (kinds): " + VIDEO_PICKUPS);
            // AC6: cues.
            StringBuilder sounds = new StringBuilder();
            for (int i = 0; i < sfxIds.length; i++) {
                if (sfxFirst[i] >= 0) {
                    sounds.append(sounds.length() == 0 ? "" : ", ").append(sfxIds[i]).append(" ").append(seconds(sfxFirst[i]))
                            .append(" s");
                }
            }
            FrameCapture.note(NAME + ": AC6 sound effects with their first run time: " + sounds);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC6 longest silence of the music in the Strand "
                    + "%.2f s (at most 2 s = %b); track at the end %s", NAME, longestSilence / 60.0, longestSilence <= 120,
                    lastTrack));
            noteCue("hit sound on the first hit", "hit_flesh", firstHitAt, "unverified (the frames carry no sound)");
            noteCue("the chest opening", "chest_open", marks[2], "chest: same (its lids open, video 380 s); its sound "
                    + "unverified");
            noteCue("Hillock's extract", "hillock_extract_vocal", extractAt, "unverified (no frame shows the sword pulled "
                    + "out, the video is of patch 2.x)");
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC6 cue the gate opening: line shown at %s, "
                    + "Hillock dead at %s (sensible: at or after his death = %b); video: same (the gate stands open after "
                    + "Hillock, 'Enter town for your reward' at 560 s); the spoken line unverified", NAME,
                    at(openLineAt), at(marks[5]), openLineAt >= 0 && marks[5] >= 0 && openLineAt >= marks[5]));
            FrameCapture.note(NAME + ": AC6 music: video unverified (the frames carry no sound)");
            // AC10: frame times.
            java.util.List<Double> list = new java.util.ArrayList<>(frames);
            int over = 0;
            for (int i = 0; i < frames; i++) {
                list.add(frameMillis[i]);
                over += frameMillis[i] > 50 ? 1 : 0;
            }
            FrameCapture.note(frameTimeSummary(NAME + ": AC10 frame times (update + draw) of the drawn frames of the play "
                    + "in the Strand (one in " + DRAW_EVERY + " and every shot, spread over the whole run; the gate's "
                    + loadingUpdates + " loading-screen updates and the Strand's first two frames, its load, left out)", list)
                    + "; frames over 50 ms " + over);
            // The frames between them only updated (FrameCapture.setDrawEvery, asked for by this scenario
            // alone: every other scenario and normal play draw every frame): their update's own time.
            java.util.List<Double> updatesOnly = new java.util.ArrayList<>(updateOnlyFrames);
            int updatesOver = 0;
            for (int i = 0; i < updateOnlyFrames; i++) {
                updatesOnly.add(updateOnlyMillis[i]);
                updatesOver += updateOnlyMillis[i] > 50 ? 1 : 0;
            }
            FrameCapture.note(frameTimeSummary(NAME + ": AC10 the other frames of the run, not drawn (only one frame in "
                    + DRAW_EVERY + " is, so the run fits the capture's time limit): the time of their update alone",
                    updatesOnly) + "; over 50 ms " + updatesOver + ". Every frame of the run is timed in one of these two lines");
            noteDifferences(ours / video, gate);
        }

        private void noteCue(String what, String id, int eventAt, String video) {
            int first = -1;
            for (int i = 0; i < sfxIds.length; i++) {
                if (sfxIds[i].equals(id)) {
                    first = sfxFirst[i];
                }
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC6 cue %s: %s first at %s, the event at %s "
                            + "(within 0.5 s = %b); video: %s", NAME, what, id, at(first), at(eventAt), first >= 0 && eventAt >= 0 && Math.abs(first - eventAt) <= 30,
                    video));
        }

        // AC8: the differences found, numbered.
        private void noteDifferences(double density, double gate) {
            String[] differences = {
                    String.format(java.util.Locale.ROOT, "whole beach: the run's pace. Ours passes the gate at %s, the "
                            + "video at %d s: the scripted player never stops (the video spends 300-340 s in the "
                            + "passive tree and reads the exile's text; ours opened the Large Chest at the time in the AC4 "
                            + "mark 3 line, the video at 370 s). Not fixable: the script plays without pauses "
                            + "(allowed difference)", gate < 0 ? "never (the run ended first)"
                            : String.format(java.util.Locale.ROOT, "%.0f s (ratio %.2f)", gate, gate / VIDEO_MARKS[6]),
                    VIDEO_MARKS[6]),
                    String.format(java.util.Locale.ROOT, "whole beach: monsters met. Ours %.2f times the video's count per "
                            + "1000 px (the video's is a lower bound, one frame every 20 s). Not fixable: the packs follow "
                            + "MonsterPacks r0/r1 already; their count (22) is the build's own (no table gives it)", density),
                    "whole beach: magic and rare-led packs. Ours has some (AreaInstance 17% magic, 8% rare-led), the video's "
                            + "name plates are all normal Drowned and Sand Spitters. Left out: the spec keeps the build's rule "
                            + "unchanged (Out of scope)",
                    "the Large Chest: no sound played when it opened. Fixed: chest_open (T:chests r39 CopperChestEpic3, its "
                            + ".ao SoundEvents: CopperChests.bank Copper_Typeone_01-04) plays as it opens (see the AC6 cue line)",
                    "Hillock: pulling his sword out was silent. Fixed: hillock_extract_vocal and hillock_extract_sword "
                            + "(ZombieBoss.ao SoundEvents of \"extract\" at 0.2227 s and 0.5105 s) play during the extract "
                            + "(see the AC6 cue line)",
                    "every fight: the video's Templar uses his class skill from the bar and drinks his flasks. Fixed: ours "
                            + "uses Heavy Strike from the bar on magic, rare and unique monsters and on Sand Spitters, plain left "
                            + "clicks (B04) on the rest, and drinks its life flasks under half life (see the scripted player's "
                            + "fighting line; spec item 1 says 'drinking nothing': without drinks the run dies at the first "
                            + "spitter pack)",
                    "the drops: the video picks up an Orb of Augmentation and a magic shield; ours are luck of the seed (see "
                            + "AC5). Not fixable: exact items are luck (spec item 6)",
                    "whole beach: light, colour grading, water and blood. Left out: belongs to QA02-QA07 (look)"};
            for (int i = 0; i < differences.length; i++) {
                FrameCapture.note(NAME + ": AC8 difference " + (i + 1) + ": " + differences[i]);
            }
        }

        // AC7: every shot beside the video's frame at the same run time, and the contact sheet.
        private void writeCompares() {
            String directory = System.getProperty("capture.dir");
            if (directory == null) {
                return;
            }
            java.io.File folder = new java.io.File(directory);
            java.util.List<java.awt.image.BufferedImage> pairs = new java.util.ArrayList<>();
            java.util.List<String> captions = new java.util.ArrayList<>();
            int real = 0;
            for (int seconds : shots) {
                int index = seconds / 20;
                String shot = NAME + "_t" + seconds;
                java.io.File ours = new java.io.File(folder, shot + ".png");
                java.io.File frame = new java.io.File(FRAMES + String.format(java.util.Locale.ROOT, "f%03d.png", index + 1));
                if (index >= VIDEO_FRAMES || !frame.isFile() || !ours.isFile()) {
                    FrameCapture.note(NAME + ": AC7 t=" + seconds + " s: unverified (no video frame: the video's run is in "
                            + "town by then, or the frame or shot is missing)");
                    continue;
                }
                try {
                    java.awt.image.BufferedImage left = javax.imageio.ImageIO.read(ours);
                    java.awt.image.BufferedImage right = javax.imageio.ImageIO.read(frame);
                    int width = left.getWidth();
                    int height = left.getHeight();
                    java.awt.image.BufferedImage pair = new java.awt.image.BufferedImage(2 * width, height,
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    java.awt.Graphics2D graphics = pair.createGraphics();
                    graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(left, 0, 0, null);
                    graphics.drawImage(right, width, 0, width, height, null);
                    boolean usable = VIDEO_SHOTS[index].usable();
                    String caption = String.format(java.util.Locale.ROOT, "run time %d s | ours (left) | video %s at %d s "
                            + "(right)%s", seconds, VIDEO, VIDEO_ZERO + seconds, usable ? "" : " | unverified: "
                            + VIDEO_SHOTS[index].shows());
                    caption(graphics, caption, 0, 0, 2 * width, 28);
                    graphics.dispose();
                    javax.imageio.ImageIO.write(pair, "png", new java.io.File(folder, shot + "_compare.png"));
                    real += usable ? 1 : 0;
                    pairs.add(pair);
                    captions.add(caption);
                    FrameCapture.note(NAME + ": AC7 " + shot + "_compare.png written (" + pair.getWidth() + "x"
                            + pair.getHeight() + "): \"" + caption + "\"" + (usable ? "" : " (unverified)"));
                } catch (java.io.IOException e) {
                    FrameCapture.note(NAME + ": AC7 " + shot + ": could not read or write the pictures: " + e);
                }
            }
            FrameCapture.note(NAME + ": AC7 real pairs " + real + " (at least 8 = " + (real >= 8) + ")");
            if (pairs.isEmpty()) {
                return;
            }
            // The contact sheet: every pair at a quarter of its size, two pairs a row, a caption above each.
            int cellWidth = pairs.get(0).getWidth() / 4;
            int cellHeight = pairs.get(0).getHeight() / 4;
            int captionHeight = 24;
            int rows = (pairs.size() + 1) / 2;
            java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(2 * cellWidth,
                    rows * (cellHeight + captionHeight), java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D graphics = sheet.createGraphics();
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (int i = 0; i < pairs.size(); i++) {
                int x = (i % 2) * cellWidth;
                int y = (i / 2) * (cellHeight + captionHeight);
                caption(graphics, captions.get(i), x, y, cellWidth, 13);
                graphics.drawImage(pairs.get(i), x, y + captionHeight, cellWidth, cellHeight, null);
            }
            graphics.dispose();
            try {
                javax.imageio.ImageIO.write(sheet, "png", new java.io.File(folder, NAME + "_overview.png"));
                FrameCapture.note(NAME + ": AC7 " + NAME + "_overview.png written (" + sheet.getWidth() + "x"
                        + sheet.getHeight() + ", " + pairs.size() + " pairs at a quarter size)");
            } catch (java.io.IOException e) {
                FrameCapture.note(NAME + ": AC7 overview: could not write it: " + e);
            }
        }

        private static void caption(java.awt.Graphics2D graphics, String text, int x, int y, int width, int size) {
            graphics.setColor(new java.awt.Color(0, 0, 0, 190));
            graphics.fillRect(x, y, width, size + 12);
            graphics.setColor(java.awt.Color.WHITE);
            graphics.setFont(new java.awt.Font(java.awt.Font.SANS_SERIF, java.awt.Font.BOLD, size));
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING,
                    java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            graphics.drawString(text, x + 8, y + size + 3);
        }

        // ---- The town leg (first_run_town, spec 114): from the gate into Lioneye's Watch to
        // Nessa's first talk read and closed, on the same run, then the compare with one real run.

        private static final String TOWN_NAME = "first_run_town";
        // The run ends when Nessa's talk is closed, or after this much town time (spec item 1).
        private static final int TOWN_LIMIT = 120 * PER_SECOND;
        private static final String NESSA = "Metadata/NPC/Act1/Nessa";
        // The arrival spot (the map's spawn, entrance.1_1_1=P) and Nessa's mark (npc.nessa) of
        // resources/maps/lioneyes_watch.properties.
        private static final double SPAWN_X = 1040;
        private static final double SPAWN_Y = 2160;
        private static final double NESSA_MARK_X = 2440;
        private static final double NESSA_MARK_Y = 333;
        // The scripted player's own choices: it clicks Nessa once she is this near, looks at her
        // option list this long before picking a row.
        private static final double CLICK_FROM = 600;
        private static final int LOOK_UPDATES = 30;
        // T:npctextaudio r1 NessaIntro2 (the Marauder's), word for word (lookup.py npctextaudio
        // Id==NessaIntro2); the table's paragraph break "\r\n\r\n" is written as a blank line.
        private static final String NESSA_INTRO_2 = "Tala moana, Marauder of Ngamakanui. No need to be surprised, Karui. "
                + "My father and I were amongst those who tried to save your people from ignorance and damnation. My "
                + "father paid for his arrogance with his life. I'm still paying for mine.\n\nI'm Nessa. And I suppose I "
                + "should thank you ridding us of Hillock, that putrid giant you felled out there.\n\nBe careful in the "
                + "days to come. Karui savagery is nothing when compared to the ferocity that is Wraeclast.";
        // Its voice file (the same row's Mono_AudioFile).
        private static final String NESSA_VOICE = "Audio/Dialogue/NPC/Nessa/Ne01d.ogg";
        // The a1q1 journal text once the town is visited: T:queststates r1 (Order 1, FlagsPresent
        // a1q1-KilledHillock and Visited-1_town). The spec names r3, which is the text before it:
        // "... Enter through the gate for a reward." (Message "Enter town for your reward").
        private static final String TARKLEIGH_TEXT = "You have killed Hillock, the zombie attacking the town. Talk to "
                + "Tarkleigh for a reward.";
        private static final String KILLED_HILLOCK = "a1q1-KilledHillock";

        // The town leg's reference run (a second video: X2ePDOD67mo stops on the loading screen):
        // "Act 1 Walkthrough Witch Class - PATH OF EXILE - PC Gameplay | No Commentary" (a Witch,
        // current patch, 1080p, Portuguese client, no cuts from the Hillock fight through Nessa's
        // talks). Frames: video-frames.py frames AvpS5iyn9mw 300 400 1 (f001 = 300 s). Its town time
        // 0 is video 312 s: the loading screen at 310 and 311 s, the town (the palisade gate, the
        // torch) at 312 s.
        private static final String TOWN_VIDEO = "AvpS5iyn9mw";
        private static final int TOWN_VIDEO_ZERO = 312;
        private static final String TOWN_FRAMES = "tools/agent-loop/runs/.web-cache/video/AvpS5iyn9mw/300-400-1/";
        private static final int TOWN_FRAMES_FIRST = 300;
        private static final int TOWN_FRAMES_LAST = 399;
        // The Witch stands about 110 px tall in the town frames (head to feet in f059, by eye).
        private static final double TOWN_VIDEO_HEIGHT = 110;

        // The pace marks of spec item 5, and the video's town times for them (-1: not shown).
        private static final String[] TOWN_MARKS = {"loading screen over", "Nessa first in view",
                "Nessa within click range", "her panel opened", "her text finished", "panel closed"};
        private static final double[] TOWN_VIDEO_MARKS = {0, 43, 46, 47, 68.5, -1};
        private static final String[] TOWN_VIDEO_EVIDENCE = {
                "loading screen at 310-311 s (f011, f012), the town at 312 s (f013)",
                "not in view at 354 s (f055), her name label at the top edge at 355 s (f056)",
                "highlighted under the cursor about 1.3 heights away at 358 s (f059): estimated",
                "the window on her first line at 359 s (f060)",
                "her last paragraph shown at 379 s (f080), her next talk on at 382 s (f083): the middle",
                "unverified: the player goes straight on to her next talk (the 'Charity' quest), the window "
                        + "still open at 399 s (f100)"};
        // The moment each of our event shots is paired with: the video's frame of the same event.
        private static final String[] EVENT_SHOTS = {"nessa_in_view", "click_range", "panel_open", "talk"};
        private static final int[] EVENT_VIDEO_SECONDS = {355, 358, 359, 379};

        // One video frame read by eye: the NPCs with a name label in view, the nearest one's
        // distance in the Witch's heights (-1: none), what it shows.
        private record TownFrame(int videoSeconds, String npcs, double nearest, String shows) {
        }

        private static final TownFrame[] TOWN_VIDEO_FRAMES = {
                new TownFrame(312, "none", -1, "the arrival inside the palisade gate, a torch, 'You have entered: "
                        + "Lioneye's Watch' in the chat, the tracker 'Talk to Tarkleigh for your reward'"),
                new TownFrame(313, "none", -1, "the arrival: the palisade gate and its torch"),
                new TownFrame(355, "Nessa, Bestel", 5.0, "Nessa's and Bestel's labels at the top edge, the stash "
                        + "chests"),
                new TownFrame(358, "Nessa, Bestel", 1.3, "Nessa highlighted under the cursor, Bestel, the stash"),
                new TownFrame(359, "Bestel", 0.7, "Nessa's window opened on her first line (her label under it)"),
                new TownFrame(379, "none", 1.0, "Nessa's window on the last paragraph of her introduction"),
        };

        private enum TownStep { WALK, CLICK, LIST, READ, BACK, DONE }

        private final boolean townLeg;
        // Run update of the first update in town (-1: not yet), its step, Nessa and the way to her.
        private int townStart = -1;
        private TownStep townStep = TownStep.WALK;
        private int townStepStart;
        private Npc nessa;
        private java.util.List<double[]> townRoute;
        private int townRouteIndex;
        private double townRouteLength;
        private double arrivalX;
        private double arrivalY;
        private double townWalked;
        private final int[] townMarks = {-1, -1, -1, -1, -1, -1};
        private final double[] townMarkHeights = {-1, -1, -1, -1, -1, -1};
        private String optionsShown = "none";
        private String optionsAfter = "none";
        private String spokenText;
        private String spokenTitle;
        private int scrolls;
        private int talkShotAt = -1;
        // The last Strand update's values (the arrival rules compare them with the first town update's).
        private final int[] flasksBefore = {-1, -1, -1, -1, -1};
        private double lifeBefore;
        private double manaBefore;
        private boolean visitedBefore;
        private String journalBefore = "none";
        private QuestLog.State stateBefore;
        // Music and sounds from the gate on: the changes, the longest silence, the town's sounds.
        private String townTrack;
        private boolean townTrackSeen;
        private int townSilent;
        private int townLongestSilence;
        private int fadeEndedAt = -1;
        private int musicChangedAt = -1;
        private final StringBuilder musicChanges = new StringBuilder();
        private int[] sfxTownFirst;
        private String lastTownSound = "none";
        // Frame times in town (ms), the town's first two frames (its load) left out.
        private final double[] townFrameMillis = new double[TOWN_LIMIT + 10];
        private int townFrames;
        // Our shots in town with their run and town updates, for the compare images.
        private final java.util.List<String> townShotNames = new java.util.ArrayList<>();
        private final java.util.List<int[]> townShotTimes = new java.util.ArrayList<>();
        private final java.util.List<String> townShotNpcs = new java.util.ArrayList<>();
        private final java.util.List<Double> townShotNearest = new java.util.ArrayList<>();
        private int monstersSeenInTown;
        private boolean bannerShot;

        // Each Strand update: what the arrival rules are checked against (no new objects).
        private void rememberBeforeTown() {
            for (int i = 0; i < FLASK_SLOTS.length; i++) {
                Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                flasksBefore[i] = flask == null ? -1 : flask.getCharges();
            }
            lifeBefore = player.getLife();
            manaBefore = player.getMana();
            QuestFlags flags = zone.getQuestFlags();
            visitedBefore = flags.has(QuestFlags.visitedFlag(TOWN));
            stateBefore = QuestLog.get().quest("a1q1").currentState(flags);
        }

        // The music from the gate on (also under the loading screen): each change, the silences,
        // the end of the cross-fade.
        private void watchMusic() {
            Music music = game.getMusic();
            String track = music.getCurrentTrack();
            if (!townTrackSeen || !java.util.Objects.equals(track, townTrack)) {
                if (townTrackSeen) {
                    musicChangedAt = run;
                    fadeEndedAt = -1;
                }
                townTrackSeen = true;
                townTrack = track;
                String line = String.format(java.util.Locale.ROOT, "%s %s (fading out %s, fade updates left %d)",
                        townClock(), track == null ? "silence" : track, music.getFadingOutTrack(),
                        music.getFadeUpdatesLeft());
                musicChanges.append(musicChanges.length() == 0 ? "" : "; ").append(line);
                FrameCapture.note(TOWN_NAME + ": AC4 music now: " + line);
            }
            if (musicChangedAt >= 0 && fadeEndedAt < 0 && music.getFadeUpdatesLeft() == 0) {
                fadeEndedAt = run;
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 %s the cross-fade is over: the track "
                                + "was switched under the loading screen (ZoneScene.load, Music.playFor) and its fade moves "
                                + "with the zone's updates, so it ran from the first town update; now only %s plays",
                        TOWN_NAME, townClock(), track));
            }
            if (track == null) {
                townSilent++;
                townLongestSilence = Math.max(townLongestSilence, townSilent);
            } else {
                townSilent = 0;
            }
        }

        // [run time X s, town time Y s] (town time "-" before the town).
        private String townClock() {
            return townStart < 0 ? String.format(java.util.Locale.ROOT, "[run time %.2f s, town time -]", run / 60.0)
                    : String.format(java.util.Locale.ROOT, "[run time %.2f s, town time %.2f s]", run / 60.0,
                    (run - townStart) / 60.0);
        }

        private void stepInTown(ZoneScene current) {
            if (townStart < 0) {
                arriveInTown(current);
            } else {
                // The previous frame's time; the town's first two frames (its load) left out.
                if (run - townStart >= 2) {
                    townFrameMillis[townFrames++] = game.getLastFrameMillis();
                }
            }
            watchTown();
            townShotIfDue();
            if (player.isDead()) {
                died = true;
                FrameCapture.note(TOWN_NAME + ": " + townClock() + " the player died in town");
                finish();
                return;
            }
            if (run - townStart >= TOWN_LIMIT) {
                FrameCapture.note(TOWN_NAME + ": " + townClock() + " 120 s of town time reached before Nessa's talk "
                        + "was closed: AC1 fails");
                finish();
                return;
            }
            playTown();
        }

        // The first update in town: the arrival rules, the way to Nessa and the arrival shot.
        private void arriveInTown(ZoneScene current) {
            townStart = run;
            townAt = run;
            release();
            tapUntil = -1;
            zone = current;
            player = game.getPlayer();
            talk = zone.getTalkPanel();
            // Every frame of the town leg is drawn (the speed check covers them all).
            FrameCapture.setDrawEvery(1);
            arrivalX = player.getFeetX();
            arrivalY = player.getFeetY();
            lastX = arrivalX;
            lastY = arrivalY;
            for (Npc npc : zone.getNpcs()) {
                if (NESSA.equals(npc.getId())) {
                    nessa = npc;
                }
            }
            townRoute = zone.routeBetween(arrivalX, arrivalY, nessa.getFeetX(), nessa.getFeetY());
            double x = arrivalX;
            double y = arrivalY;
            for (double[] point : townRoute) {
                townRouteLength += Math.hypot(point[0] - x, point[1] - y);
                x = point[0];
                y = point[1];
            }
            sfxTownFirst = new int[sfxIds.length];
            java.util.Arrays.fill(sfxTownFirst, -1);
            for (int i = 0; i < sfxIds.length; i++) {
                sfxCounts[i] = game.getSoundEffects().getFiredCount(sfxIds[i]);
            }
            townMarks[0] = run;
            noteTownMark(0);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: beach leg (first_run_strand's code, seed %d, "
                            + "no shots of its own): reached town = true at run time %.2f s; gate passed at %.2f s (spec 113's "
                            + "mark), %d loading-screen updates between", TOWN_NAME, SEED, run / 60.0, marks[6] / 60.0,
                    loadingUpdates));
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s arrived in %s (%s) by the Strand gate's own "
                            + "exit (no teleport) at (%.0f, %.0f): %.0f px from the map's spawn (%.0f, %.0f) "
                            + "(lioneyes_watch.properties entrance.1_1_1=P); Nessa at (%.0f, %.0f), her mark (%.0f, %.0f), "
                            + "%.0f px as the crow flies; the path finder's way to her %d points, %.0f px", TOWN_NAME,
                    townClock(), zone.getArea().getName(), TOWN, arrivalX, arrivalY,
                    Math.hypot(arrivalX - SPAWN_X, arrivalY - SPAWN_Y), SPAWN_X, SPAWN_Y, nessa.getFeetX(),
                    nessa.getFeetY(), NESSA_MARK_X, NESSA_MARK_Y, zone.distanceTo(nessa), townRoute.size(),
                    townRouteLength));
            noteArrivalRules();
            townShot(TOWN_NAME + "_arrive");
        }

        // AC4: the arrival rules, each before (the last Strand update) and after (this first town update).
        private void noteArrivalRules() {
            StringBuilder before = new StringBuilder();
            StringBuilder after = new StringBuilder();
            boolean full = true;
            for (int i = 0; i < FLASK_SLOTS.length; i++) {
                Item flask = player.getEquipment().get(FLASK_SLOTS[i]);
                if (flask == null) {
                    continue;
                }
                before.append(before.length() == 0 ? "" : ", ").append(flask.getName()).append(' ')
                        .append(flasksBefore[i]).append('/').append(flask.getBase().getMaxCharges());
                after.append(after.length() == 0 ? "" : ", ").append(flask.getName()).append(' ')
                        .append(flask.getCharges()).append('/').append(flask.getBase().getMaxCharges());
                full &= flask.getCharges() == flask.getBase().getMaxCharges();
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 flasks before (last Strand update): [%s]; "
                            + "after (first town update): [%s]; all full = %b (W:Town, TODO B08: entering a town refills "
                            + "every flask; Player.refillInTown); life %.0f -> %.0f/%d, mana %.0f -> %.0f/%d", TOWN_NAME,
                    before, after, full, lifeBefore, player.getLife(), player.getMaximumLife(), manaBefore,
                    player.getMana(), player.getMaximumMana()));
            QuestFlags flags = zone.getQuestFlags();
            QuestLog.State state = QuestLog.get().quest("a1q1").currentState(flags);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 quest flags: Visited-1_town before %b, after "
                            + "%b; %s still set = %b", TOWN_NAME, visitedBefore, flags.has(QuestFlags.visitedFlag(TOWN)),
                    KILLED_HILLOCK, flags.has(KILLED_HILLOCK)));
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 a1q1 journal before: T:queststates r%d \"%s\" "
                            + "(message \"%s\"); after: T:queststates r%d \"%s\" (message \"%s\"); equals the Tarkleigh text "
                            + "of T:queststates r1 word for word = %b", TOWN_NAME, stateBefore == null ? -1 : stateBefore.row(),
                    stateBefore == null ? "none" : stateBefore.text(), stateBefore == null ? "" : stateBefore.message(),
                    state == null ? -1 : state.row(), state == null ? "none" : state.text(),
                    state == null ? "" : state.message(), state != null && TARKLEIGH_TEXT.equals(state.text())));
            StringBuilder tracker = new StringBuilder();
            for (QuestTracker.Line line : zone.getQuestTracker().getLines()) {
                tracker.append(tracker.length() == 0 ? "" : " | ").append(line.name()).append(": ").append(line.message());
            }
            FrameCapture.note(TOWN_NAME + ": AC4 the quest tracker shows: [" + tracker + "] (shown = "
                    + zone.getQuestTracker().isVisible() + ")");
            AreaBanner banner = zone.getAreaBanner();
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 area-name banner (spec 064): visible = %b, "
                            + "text \"%s\", opacity %.2f, updates left %d (shown on the arrival shot)", TOWN_NAME,
                    banner.isVisible(), banner.getText(), banner.getAlpha(), banner.getUpdatesLeft()));
            MusicTable.Line line = game.getMusic().getTable().lineFor(TOWN);
            FrameCapture.note(TOWN_NAME + ": AC4 the town's track in resources/music.txt (T:music r5): "
                    + (line == null ? "none" : line.trackId() + " (" + line.file() + ")") + "; playing now "
                    + game.getMusic().getCurrentTrack() + ", fading out " + game.getMusic().getFadingOutTrack());
        }

        // Once per town update: the walk, the marks, what is in view, the sounds and the music.
        private void watchTown() {
            double x = player.getFeetX();
            double y = player.getFeetY();
            townWalked += Math.hypot(x - lastX, y - lastY);
            lastX = x;
            lastY = y;
            double distance = zone.distanceTo(nessa);
            // AC4: the area-name banner fades in over AreaBanner.FADE_IN_UPDATES, so the arrival shot
            // (town time 0) shows it faint; this shot is its first fully shown update.
            AreaBanner banner = zone.getAreaBanner();
            if (!bannerShot && banner.isVisible() && banner.getAlpha() >= 1) {
                bannerShot = true;
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 %s area-name banner fully shown: "
                                + "text \"%s\", opacity %.2f, updates left %d (shot %s_banner)", TOWN_NAME, townClock(),
                        banner.getText(), banner.getAlpha(), banner.getUpdatesLeft(), TOWN_NAME));
                townShot(TOWN_NAME + "_banner");
            }
            if (townMarks[1] < 0 && inView(nessa.getFeetX(), nessa.getFeetY())) {
                townMarks[1] = run;
                noteTownMark(1);
                townShot(TOWN_NAME + "_nessa_in_view");
            }
            if (townMarks[2] < 0 && distance <= ZoneScene.TALK_RANGE) {
                townMarks[2] = run;
                noteTownMark(2);
                townShot(TOWN_NAME + "_click_range");
            }
            if (townMarks[3] < 0 && talk.isOpen()) {
                townMarks[3] = run;
                noteTownMark(3);
                townShot(TOWN_NAME + "_panel_open");
            }
            java.util.List<Monster> monsters = zone.getInstance().getMonsters();
            for (int i = 0; i < monsters.size(); i++) {
                if (!monsters.get(i).isDead() && inView(monsters.get(i).getFeetX(), monsters.get(i).getFeetY())) {
                    monstersSeenInTown++;
                }
            }
            SoundEffects effects = game.getSoundEffects();
            for (int i = 0; i < sfxIds.length; i++) {
                int count = effects.getFiredCount(sfxIds[i]);
                if (count != sfxCounts[i]) {
                    sfxCounts[i] = count;
                    lastTownSound = sfxIds[i];
                    if (sfxTownFirst[i] < 0) {
                        sfxTownFirst[i] = run;
                        FrameCapture.note(TOWN_NAME + ": " + townClock() + " cue: sound effect first played in town: "
                                + sfxIds[i]);
                    }
                }
            }
            watchMusic();
        }

        private void noteTownMark(int index) {
            townMarkHeights[index] = zone.distanceTo(nessa) / PLAYER_HEIGHT;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s AC3 mark: %s (Nessa %.0f px = %.1f heights "
                    + "away)", TOWN_NAME, townClock(), TOWN_MARKS[index], zone.distanceTo(nessa), townMarkHeights[index]));
        }

        // AC2: a shot at every multiple of 20 s of run time inside the town leg.
        private void townShotIfDue() {
            if (run % SHOT_EVERY == 0 && run != townStart) {
                townShot(TOWN_NAME + "_t" + run / PER_SECOND);
            }
        }

        // A shot and its line (spec item 2): run and town time, place, NPCs and monsters in view,
        // life, mana, flasks, music and the last sound effect.
        private void townShot(String shot) {
            FrameCapture.request(shot);
            StringBuilder npcs = new StringBuilder();
            int npcCount = 0;
            double nearest = -1;
            String nearestName = "none";
            for (Npc npc : zone.getNpcs()) {
                double distance = zone.distanceTo(npc);
                if (inView(npc.getFeetX(), npc.getFeetY())) {
                    npcCount++;
                    npcs.append(npcs.length() == 0 ? "" : ", ").append(npc.getName());
                }
                if (nearest < 0 || distance < nearest) {
                    nearest = distance;
                    nearestName = npc.getName();
                }
            }
            int monsters = 0;
            for (Monster monster : zone.getInstance().getMonsters()) {
                if (!monster.isDead() && inView(monster.getFeetX(), monster.getFeetY())) {
                    monsters++;
                }
            }
            StringBuilder flasks = new StringBuilder();
            for (EquipmentSlot slot : FLASK_SLOTS) {
                Item flask = player.getEquipment().get(slot);
                if (flask != null) {
                    flasks.append(flasks.length() == 0 ? "" : ", ").append(flask.getCharges()).append('/')
                            .append(flask.getBase().getMaxCharges());
                }
            }
            townShotNames.add(shot);
            townShotTimes.add(new int[]{run, run - townStart});
            townShotNpcs.add(npcCount + " (" + (npcs.length() == 0 ? "none" : npcs) + ")");
            townShotNearest.add(nearest / PLAYER_HEIGHT);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC2 shot %s: run time %.2f s, town time %.2f s, "
                            + "player at %s, NPCs in view %d [%s], nearest NPC %s %.0f px = %.2f player heights, monsters in "
                            + "view %d, life %.0f/%d, mana %.0f/%d, flask charges [%s], music %s, last sound effect %s",
                    TOWN_NAME, shot, run / 60.0, (run - townStart) / 60.0, place(), npcCount, npcs, nearestName, nearest,
                    nearest / PLAYER_HEIGHT, monsters, player.getLife(), player.getMaximumLife(), player.getMana(),
                    player.getMaximumMana(), flasks, game.getMusic().getCurrentTrack(), lastTownSound));
        }

        // The scripted player in town: walk to Nessa with the held button, click her, pick
        // "Introduction", read it to its end (the mouse wheel scrolls it), Continue, Goodbye.
        private void playTown() {
            if (tapUntil >= 0) {
                if (run >= tapUntil) {
                    release();
                    tapUntil = -1;
                }
                return;
            }
            switch (townStep) {
                case WALK -> walkToNessa();
                case CLICK -> clickNessa();
                case LIST -> pickIntroduction();
                case READ -> readIntroduction();
                case BACK -> closeTalk();
                default -> {
                }
            }
        }

        private void nextTownStep(TownStep step) {
            townStep = step;
            townStepStart = run;
        }

        private void walkToNessa() {
            int sx = zone.getCamera().toScreenX(nessa.getFeetX());
            int sy = zone.getCamera().toScreenY(nessa.getFeetY() - 50);
            if (zone.distanceTo(nessa) < CLICK_FROM && onSafeScreen(sx, sy)) {
                release();
                nextTownStep(TownStep.CLICK);
                return;
            }
            while (townRouteIndex < townRoute.size() - 1 && Math.hypot(townRoute.get(townRouteIndex)[0] - player.getFeetX(),
                    townRoute.get(townRouteIndex)[1] - player.getFeetY()) < LOOK_AHEAD) {
                townRouteIndex++;
            }
            double[] point = townRoute.isEmpty() ? new double[]{nessa.getFeetX(), nessa.getFeetY()}
                    : townRoute.get(townRouteIndex);
            walkToward(point[0], point[1]);
            if (run - stuckSince >= 90) {
                if (Math.hypot(player.getFeetX() - stuckX, player.getFeetY() - stuckY) < 30 && pressed
                        && townRouteIndex < townRoute.size() - 1) {
                    townRouteIndex++;
                    release();
                }
                stuckX = player.getFeetX();
                stuckY = player.getFeetY();
                stuckSince = run;
            }
        }

        // A click on her body (Npc click path): the game walks the player into talk range and opens
        // her window.
        private void clickNessa() {
            if (talk.getList() != null) {
                nextTownStep(TownStep.LIST);
                return;
            }
            if (run - lastTap >= 120) {
                FrameCapture.note(TOWN_NAME + ": " + townClock() + " clicking Nessa (" + Math.round(zone.distanceTo(nessa))
                        + " px away)");
                tapNpc(nessa);
            }
        }

        private void pickIntroduction() {
            if (talk.getSpeech() != null) {
                NpcTalkPanel.Speech speech = talk.getSpeech();
                spokenTitle = speech.getTitle();
                spokenText = speech.getText();
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: %s AC5 speech opened: \"%s\", %d lines (%d "
                                + "shown at once), %d paragraphs", TOWN_NAME, townClock(), spokenTitle,
                        speech.getLines().getLineCount(), speech.getLines().getVisibleLines(), speech.paragraphs()));
                talkShotAt = run + 2;
                nextTownStep(TownStep.READ);
                return;
            }
            NpcTalkPanel.OptionList list = talk.getList();
            if (list == null || run - townStepStart < LOOK_UPDATES) {
                return;
            }
            if ("none".equals(optionsShown)) {
                optionsShown = rowsOf(list);
                FrameCapture.note(TOWN_NAME + ": " + townClock() + " AC5 Nessa's options shown (a new Marauder): "
                        + optionsShown);
            }
            NpcTalkPanel.MenuRow row = list.row("Introduction");
            if (row == null) {
                FrameCapture.note(TOWN_NAME + ": " + townClock() + " no Introduction row: closing");
                nextTownStep(TownStep.BACK);
                return;
            }
            java.awt.Rectangle box = row.bounds();
            tap(box.x + box.width / 2, box.y + box.height / 2);
        }

        private static String rowsOf(NpcTalkPanel.OptionList list) {
            StringBuilder rows = new StringBuilder();
            for (NpcTalkPanel.MenuRow row : list.getRows()) {
                rows.append(rows.length() == 0 ? "" : ", ").append(row.getLabel());
                if (row.getOption().row() >= 0 && row.getOption().category() != NpcTalk.Category.Goodbye) {
                    rows.append(" (T:npctalk r").append(row.getOption().row()).append(')');
                }
            }
            return "[" + rows + "]";
        }

        // Each screenful is read for READ_UPDATES, then the wheel scrolls on; at the end, Continue.
        private void readIntroduction() {
            NpcTalkPanel.Speech speech = talk.getSpeech();
            if (speech == null) {
                nextTownStep(TownStep.BACK);
                return;
            }
            if (run == talkShotAt) {
                townShot(TOWN_NAME + "_talk");
            }
            if (run - townStepStart < READ_UPDATES) {
                return;
            }
            UiList lines = speech.getLines();
            java.awt.Rectangle box = lines.bounds();
            if (lines.getLastVisible() < lines.getLineCount() - 1) {
                game.getMouse().placeAt(box.x + box.width / 2, box.y + box.height / 2);
                game.getMouse().turnWheel(1);
                scrolls++;
                townStepStart = run;
                return;
            }
            townMarks[4] = run;
            noteTownMark(4);
            java.awt.Rectangle button = speech.getContinueButton().bounds();
            tap(button.x + button.width / 2, button.y + button.height / 2);
            nextTownStep(TownStep.BACK);
        }

        // Back on the list (Introduction stays: T:npctalk r0 sets no quest flag, so nothing hides it
        // once read); Goodbye closes her window.
        private void closeTalk() {
            if (!talk.isOpen()) {
                townMarks[5] = run;
                noteTownMark(5);
                nextTownStep(TownStep.DONE);
                finish();
                return;
            }
            NpcTalkPanel.OptionList list = talk.getList();
            if (list == null || run - townStepStart < LOOK_UPDATES) {
                return;
            }
            if ("none".equals(optionsAfter)) {
                optionsAfter = rowsOf(list);
                FrameCapture.note(TOWN_NAME + ": " + townClock() + " AC5 Nessa's options after her introduction: "
                        + optionsAfter + " (Introduction still listed = " + (list.row("Introduction") != null)
                        + ": T:npctalk r0 sets no quest flag)");
            }
            if (run - lastTap >= 60) {
                java.awt.Rectangle box = list.row("Goodbye").bounds();
                tap(box.x + box.width / 2, box.y + box.height / 2);
            }
        }

        // The end of the run: the summaries of items 3-10, the speed line, the compare images,
        // the numbered differences and AC1's line.
        private void finishTown() {
            boolean town = townStart >= 0;
            try {
                if (town) {
                    noteTownSummaries();
                    writeTownCompares();
                } else {
                    FrameCapture.note(TOWN_NAME + ": the beach leg never reached the town (see its lines)");
                }
            } catch (RuntimeException e) {
                exceptions++;
                FrameCapture.note(TOWN_NAME + ": exception while writing the summaries: " + e);
                e.printStackTrace();
            }
            boolean closed = townMarks[5] >= 0;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: Nessa's talk closed = %b at town time %s (under "
                            + "120 s = %b), player died = %b, exceptions = %d, reached town = %b at run time %s (under 900 s "
                            + "= %b)", TOWN_NAME, closed, closed ? seconds(townMarks[5] - townStart) + " s" : "none",
                    closed && townMarks[5] - townStart < TOWN_LIMIT, died, exceptions, town,
                    town ? seconds(townStart) + " s" : "none", town && townStart < MAX_UPDATES));
            game.stop();
        }

        private void noteTownSummaries() {
            // AC2: the periodic shots expected inside the leg.
            int end = townMarks[5] >= 0 ? townMarks[5] : run;
            StringBuilder expected = new StringBuilder();
            for (int multiple = (townStart / SHOT_EVERY + 1) * SHOT_EVERY; multiple <= end; multiple += SHOT_EVERY) {
                expected.append(expected.length() == 0 ? "" : ", ").append(multiple / PER_SECOND);
            }
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC2 the town leg runs from run time %.2f s to "
                            + "%.2f s (%.2f s long): periodic shots expected at run times [%s] s%s; monsters seen in view over "
                            + "the leg (updates x monsters) %d", TOWN_NAME, townStart / 60.0, end / 60.0, (end - townStart) / 60.0,
                    expected, expected.length() == 0 ? " (the leg is under 20 s and holds no multiple: none expected)" : "",
                    monstersSeenInTown));
            // AC3: the pace marks, ours and the video's, and the whole run.
            double gate = marks[6] / 60.0;
            int previous = -1;
            boolean inOrder = true;
            for (int i = 0; i < TOWN_MARKS.length; i++) {
                int mark = townMarks[i];
                double ours = mark < 0 ? -1 : (mark - townStart) / 60.0;
                double video = TOWN_VIDEO_MARKS[i];
                FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC3 mark %d %s: ours town time %s (run time "
                                + "%s, whole run %s) | video town time %s (video %s, whole run %s): %s", TOWN_NAME, i + 1,
                        TOWN_MARKS[i], mark < 0 ? "not reached" : String.format(java.util.Locale.ROOT, "%.2f s", ours),
                        mark < 0 ? "-" : seconds(mark) + " s", mark < 0 ? "-" : String.format(java.util.Locale.ROOT,
                                "%.2f s", gate + ours), video < 0 ? "unverified" : String.format(java.util.Locale.ROOT, "%.1f s",
                                video), video < 0 ? "-" : String.format(java.util.Locale.ROOT, "%.1f s", TOWN_VIDEO_ZERO + video),
                        video < 0 ? "-" : String.format(java.util.Locale.ROOT, "%.1f s", VIDEO_MARKS[6] + video),
                        TOWN_VIDEO_EVIDENCE[i]));
                if (mark >= 0) {
                    inOrder &= mark >= previous;
                    previous = mark;
                }
            }
            double opened = townMarks[3] < 0 ? -1 : (townMarks[3] - townStart) / 60.0;
            double ratio = opened / TOWN_VIDEO_MARKS[3];
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC3 marks in order = %b; loading screen over to "
                            + "panel opened: ours %.2f s (6-90 s = %b), video %.1f s, ratio %.2f (0.3-3.0 = %b)", TOWN_NAME,
                    inOrder, opened, opened >= 6 && opened <= 90, TOWN_VIDEO_MARKS[3], ratio, ratio >= 0.3 && ratio <= 3.0));
            double oursTotal = townMarks[5] < 0 ? -1 : gate + (townMarks[5] - townStart) / 60.0;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC3 whole run: ours %.2f s, video %.1f s (ours: "
                            + "the beach's gate passed %.2f s + town time to her panel closed; video: X2ePDOD67mo's gate passed "
                            + "%d s + %s's town time to her introduction finished %.1f s, its panel closed unverified); ours "
                            + "within 120-900 s = %b", TOWN_NAME, oursTotal, VIDEO_MARKS[6] + TOWN_VIDEO_MARKS[4], gate,
                    VIDEO_MARKS[6], TOWN_VIDEO, TOWN_VIDEO_MARKS[4], oursTotal >= 120 && oursTotal <= 900));
            // AC7: the layout, ours next to the video's.
            int arrive = townShotNames.indexOf(TOWN_NAME + "_arrive");
            int nearestShot = arrive;
            for (int i = 0; i < townShotNames.size(); i++) {
                if (townShotNearest.get(i) < townShotNearest.get(nearestShot) && !townShotNames.get(i).endsWith("_talk")) {
                    nearestShot = i;
                }
            }
            noteLayout("arrival", arrive, TOWN_VIDEO_FRAMES[0]);
            noteLayout("Nessa nearest", nearestShot, TOWN_VIDEO_FRAMES[4]);
            double straight = Math.hypot(NESSA_MARK_X - SPAWN_X, NESSA_MARK_Y - SPAWN_Y);
            double walk = townWalked;
            double lower = Math.min(2300, straight - ZoneScene.TALK_RANGE);
            // The video's walk: its seconds of walking (312-319 s and 351-358 s) at the real game's
            // walking speed measured from video frames (QaActors.REF_PLAYER_PX_PER_SECOND over REF_PLAYER_HEIGHT).
            double videoWalkSeconds = (319 - 312) + (358 - 351);
            double realHeightsPerSecond = QaActors.REF_PLAYER_PX_PER_SECOND / QaActors.REF_PLAYER_HEIGHT;
            double videoHeights = videoWalkSeconds * realHeightsPerSecond;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC7 walk from the arrival to Nessa: ours %.0f px "
                            + "walked = %.1f heights (the spawn to her mark %.0f px as the crow flies; talk range %.0f px "
                            + "(ZoneScene.TALK_RANGE), so the lower limit is %.0f px: within %.0f-4000 px = %b); video about "
                            + "%.0f heights (unverified estimate: %.0f s of walking, 312-319 s and 351-358 s, at the real "
                            + "game's %.2f heights/s, QaActors.REF_PLAYER_PX_PER_SECOND %.1f px/s / REF_PLAYER_HEIGHT %.0f px; "
                            + "the video's player first walks to the Letters of the Exile): %s",
                    TOWN_NAME, walk, walk / PLAYER_HEIGHT, straight, ZoneScene.TALK_RANGE, lower, lower,
                    walk >= lower && walk <= 4000, videoHeights, videoWalkSeconds, realHeightsPerSecond,
                    QaActors.REF_PLAYER_PX_PER_SECOND, QaActors.REF_PLAYER_HEIGHT,
                    Math.abs(walk / PLAYER_HEIGHT - videoHeights) <= videoHeights * 0.3 ? "same"
                            : "differs: the video's walk takes the detour to the Letters of the Exile (west of the gate); "
                            + "ours goes straight up the ramp to her"));
            // AC5: her talk.
            String expectedText = NESSA_INTRO_2;
            FrameCapture.note(TOWN_NAME + ": AC5 the speech \"" + spokenTitle + "\" equals T:npctextaudio r1 NessaIntro2 word "
                    + "for word = " + expectedText.equals(spokenText) + "; text shown: \"" + (spokenText == null ? "none"
                    : spokenText.replace("\n", "\\n")) + "\"");
            FrameCapture.note(TOWN_NAME + ": AC5 options shown for a new character: " + optionsShown + " (resources/"
                    + "npc_talk.txt: r0 Introduction shows; r4 Tarkleigh needs TarkleighIntroduced, r9 Bestel needs "
                    + "BestelIntroduced: hidden; r5 Lioneye's Watch needs no flag and only a1q5-NessaCongratulated "
                    + "missing: shown, as in the video, whose next talk after her introduction is that quest); after "
                    + "reading: " + optionsAfter + "; the text took " + scrolls + " wheel scrolls to read to its end");
            int before = 0;
            for (int i = 0; i < sfxIds.length; i++) {
                before += sfxTownFirst[i] >= 0 && townMarks[3] >= 0 && sfxTownFirst[i] >= townMarks[3] ? 1 : 0;
            }
            FrameCapture.note(TOWN_NAME + ": AC5 voice played = false: the build has no NPC speech sound path (spec 071 "
                    + "left NPC speech, T:npctextaudio, out of its scope; nothing plays " + NESSA_VOICE + "). The file "
                    + "exists in the game's files (poe_data_tools list: audio/dialogue/npc/nessa/ne01d.ogg), so it can "
                    + "be unpacked later; sound effect ids first played after her window opened: " + before);
            // Item 8: the cues.
            StringBuilder sounds = new StringBuilder();
            for (int i = 0; i < sfxIds.length; i++) {
                if (sfxTownFirst[i] >= 0) {
                    sounds.append(sounds.length() == 0 ? "" : ", ").append(sfxIds[i]).append(' ')
                            .append(seconds(sfxTownFirst[i] - townStart)).append(" s");
                }
            }
            FrameCapture.note(TOWN_NAME + ": cues: music changes from the gate on: " + musicChanges);
            FrameCapture.note(TOWN_NAME + ": cues: sound effects first played in town with their town time: ["
                    + sounds + "]; video: unverified (the frames carry no sound)");
            int fadeFrom = Math.max(musicChangedAt, townStart);
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC4 music: %s -> %s, longest silence from the "
                            + "gate on %.2f s (no gap over 2 s = %b); the cross-fade (Music.FADE_UPDATES %d updates = %.1f s, "
                            + "TODO S02) ended at town time %s, %s after the first town update (within about 2 s = %b); "
                            + "video: unverified (no sound in the frames)", TOWN_NAME,
                    game.getMusic().getTable().lineFor(STRAND).trackId(), game.getMusic().getTable().lineFor(TOWN).trackId(),
                    townLongestSilence / 60.0, townLongestSilence <= 120, Music.FADE_UPDATES, Music.FADE_UPDATES / 60.0,
                    fadeEndedAt < 0 ? "never" : seconds(fadeEndedAt - townStart) + " s",
                    fadeEndedAt < 0 || musicChangedAt < 0 ? "never" : seconds(fadeEndedAt - fadeFrom) + " s",
                    fadeEndedAt >= 0 && musicChangedAt >= 0 && fadeEndedAt - fadeFrom <= 2 * PER_SECOND + 6));
            // AC10: frame times in town.
            java.util.List<Double> list = new java.util.ArrayList<>(townFrames);
            int over = 0;
            double sum = 0;
            for (int i = 0; i < townFrames; i++) {
                list.add(townFrameMillis[i]);
                over += townFrameMillis[i] > 50 ? 1 : 0;
                sum += townFrameMillis[i];
            }
            FrameCapture.note(frameTimeSummary(TOWN_NAME + ": AC10 frame times (update + draw) of every frame of the "
                    + "town leg, all drawn (the loading screen's " + loadingUpdates + " updates and the town's first two "
                    + "frames, its load, left out)", list) + "; frames over 50 ms " + over + "; average under 16.7 ms = "
                    + (townFrames > 0 && sum / townFrames < 16.7));
            noteTownDifferences(opened, ratio);
        }

        // AC7: our NPC count and nearest NPC at a shot, next to a video frame's.
        private void noteLayout(String what, int shot, TownFrame frame) {
            if (shot < 0) {
                FrameCapture.note(TOWN_NAME + ": AC7 " + what + ": no shot");
                return;
            }
            double ours = townShotNearest.get(shot);
            boolean sameCount = townShotNpcs.get(shot).startsWith(frame.npcs().equals("none") ? "0"
                    : String.valueOf(frame.npcs().split(", ").length));
            String nearest = frame.nearest() < 0 ? "none" : String.format(java.util.Locale.ROOT, "%.1f", frame.nearest());
            boolean sameDistance = frame.nearest() < 0 ? ours > 8 : Math.abs(ours - frame.nearest()) <= 1;
            FrameCapture.note(String.format(java.util.Locale.ROOT, "%s: AC7 %s (%s): ours NPCs in view %s, nearest %.2f "
                            + "heights | video %s at %d s: NPCs with a label %s, nearest %s heights (%s): count %s, distance %s",
                    TOWN_NAME, what, townShotNames.get(shot), townShotNpcs.get(shot), ours, TOWN_VIDEO, frame.videoSeconds(),
                    frame.npcs(), nearest, frame.shows(), sameCount ? "same" : "differs: the video's camera shows "
                            + "another part of the town (see the compare image)", sameDistance ? "same"
                            : "differs: by " + String.format(java.util.Locale.ROOT, "%.1f", Math.abs(ours - Math.max(0,
                            frame.nearest()))) + " heights"));
        }

        // AC8: the differences found, numbered.
        private void noteTownDifferences(double opened, double ratio) {
            String[] differences = {
                    String.format(java.util.Locale.ROOT, "the walk to Nessa: the video's player first walks west to the "
                            + "Letters of the Exile and reads them (video 319-351 s), then walks up to Nessa; ours walks "
                            + "straight to her (panel opened at town time %.2f s, the video's at %.0f s, ratio %.2f). Left "
                            + "out: the lore object is not in this build (belongs to QA03), and the scripted player reads "
                            + "fast (allowed difference)", opened, TOWN_VIDEO_MARKS[3], ratio),
                    "Nessa's first click: the real game opens her introduction at once (video 359 s: her window opens on "
                            + "her text, no option list); ours opens her option list and the Introduction row is clicked. "
                            + "Not fixable from the data: no column of T:npctalk known to the build says which option "
                            + "opens by itself (QuestFlag4/5 are unknown); the window's look belongs to QA06",
                    "after her introduction the real game goes straight on to her next talk, 'Lioneye's Watch' (T:npctalk "
                            + "r5, the Medicine Chest quest: the video's tracker adds it at 382 s); ours goes back to her "
                            + "option list, where that row shows (see the options line). Not fixable from the data (as "
                            + "difference 2)",
                    "her voice: the real game speaks her line (Ne01d.ogg) and scrolls her text along with it (video "
                            + "359-379 s, no wheel); ours is silent and the wheel scrolls it. Left out: NPC speech belongs "
                            + "to S03 (see the voice line)",
                    "the area's name on arrival: the real client writes 'You have entered: Lioneye's Watch' in the chat "
                            + "(video 312 s) and shows no banner in these frames; ours shows the area-name banner of spec "
                            + "064. Left out: belongs to QA06",
                    "the townsfolk: the real town has many unnamed people around Nessa's fire and Bestel (video 357 s); "
                            + "ours has the three named NPCs only. Left out: belongs to QA03",
                    "light, ground, buildings, the palisade gate and the NPCs' and panels' look. Left out: belongs to QA03 "
                            + "and QA06",
                    "the quest tracker on arrival: the real tracker reads 'Enemy at the Gate: Talk to Tarkleigh for your "
                            + "reward' (video 312 s); ours showed the quest's name alone, because T:queststates r1 has an "
                            + "empty Message. Fixed: a state with no Message shows its map pin's text (T:queststates r1 "
                            + "MapPinsTexts; QuestLog.State.objective, resources/quests.txt pin lines); see the tracker "
                            + "line and the arrival shot"};
            for (int i = 0; i < differences.length; i++) {
                FrameCapture.note(TOWN_NAME + ": AC8 difference " + (i + 1) + ": " + differences[i]);
            }
        }

        // AC6: every town shot beside the video's frame (at the same town time, or of the same
        // event for the event shots), and the contact sheet.
        private void writeTownCompares() {
            String directory = System.getProperty("capture.dir");
            if (directory == null) {
                return;
            }
            java.io.File folder = new java.io.File(directory);
            java.util.List<java.awt.image.BufferedImage> pairs = new java.util.ArrayList<>();
            java.util.List<String> captions = new java.util.ArrayList<>();
            int real = 0;
            for (int i = 0; i < townShotNames.size(); i++) {
                String shot = townShotNames.get(i);
                int runUpdates = townShotTimes.get(i)[0];
                int townUpdates = townShotTimes.get(i)[1];
                int event = java.util.Arrays.asList(EVENT_SHOTS).indexOf(shot.substring(TOWN_NAME.length() + 1));
                int videoSeconds = event >= 0 ? EVENT_VIDEO_SECONDS[event]
                        : TOWN_VIDEO_ZERO + (int) Math.round(townUpdates / 60.0);
                java.io.File ours = new java.io.File(folder, shot + ".png");
                java.io.File frame = new java.io.File(TOWN_FRAMES + String.format(java.util.Locale.ROOT, "f%03d.png",
                        videoSeconds - TOWN_FRAMES_FIRST + 1));
                String pairing = event >= 0 ? "the same event" : "the same town time";
                if (videoSeconds > TOWN_FRAMES_LAST || !frame.isFile() || !ours.isFile()) {
                    FrameCapture.note(TOWN_NAME + ": AC6 " + shot + ": unverified (no usable video frame at " + videoSeconds
                            + " s, or the shot is missing)");
                    continue;
                }
                try {
                    java.awt.image.BufferedImage left = javax.imageio.ImageIO.read(ours);
                    java.awt.image.BufferedImage right = javax.imageio.ImageIO.read(frame);
                    int width = left.getWidth();
                    int height = left.getHeight();
                    java.awt.image.BufferedImage pair = new java.awt.image.BufferedImage(2 * width, height,
                            java.awt.image.BufferedImage.TYPE_INT_RGB);
                    java.awt.Graphics2D graphics = pair.createGraphics();
                    graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                            java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
                    graphics.drawImage(left, 0, 0, null);
                    graphics.drawImage(right, width, 0, width, height, null);
                    String caption = String.format(java.util.Locale.ROOT, "%s | ours (left): run time %.2f s, town time "
                                    + "%.2f s | video %s at %d s, town time %d s (right, %s)", shot, runUpdates / 60.0,
                            townUpdates / 60.0, TOWN_VIDEO, videoSeconds, videoSeconds - TOWN_VIDEO_ZERO, pairing);
                    caption(graphics, caption, 0, 0, 2 * width, 28);
                    graphics.dispose();
                    javax.imageio.ImageIO.write(pair, "png", new java.io.File(folder, shot + "_compare.png"));
                    real++;
                    pairs.add(pair);
                    captions.add(caption);
                    FrameCapture.note(TOWN_NAME + ": AC6 " + shot + "_compare.png written (" + pair.getWidth() + "x"
                            + pair.getHeight() + "): \"" + caption + "\"");
                } catch (java.io.IOException e) {
                    FrameCapture.note(TOWN_NAME + ": AC6 " + shot + ": could not read or write the pictures: " + e);
                }
            }
            FrameCapture.note(TOWN_NAME + ": AC6 real pairs " + real + " (at least 4 = " + (real >= 4) + ")");
            if (pairs.isEmpty()) {
                return;
            }
            // The contact sheet: every pair at a quarter of its size, two pairs a row, a caption above each.
            int cellWidth = pairs.get(0).getWidth() / 4;
            int cellHeight = pairs.get(0).getHeight() / 4;
            int captionHeight = 24;
            int rows = (pairs.size() + 1) / 2;
            java.awt.image.BufferedImage sheet = new java.awt.image.BufferedImage(2 * cellWidth,
                    rows * (cellHeight + captionHeight), java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D graphics = sheet.createGraphics();
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            for (int i = 0; i < pairs.size(); i++) {
                int x = (i % 2) * cellWidth;
                int y = (i / 2) * (cellHeight + captionHeight);
                caption(graphics, captions.get(i), x, y, cellWidth, 9);
                graphics.drawImage(pairs.get(i), x, y + captionHeight, cellWidth, cellHeight, null);
            }
            graphics.dispose();
            try {
                javax.imageio.ImageIO.write(sheet, "png", new java.io.File(folder, TOWN_NAME + "_overview.png"));
                FrameCapture.note(TOWN_NAME + ": AC6 " + TOWN_NAME + "_overview.png written (" + sheet.getWidth() + "x"
                        + sheet.getHeight() + ", " + pairs.size() + " pairs at a quarter size)");
            } catch (java.io.IOException e) {
                FrameCapture.note(TOWN_NAME + ": AC6 overview: could not write it: " + e);
            }
        }
    }
}
