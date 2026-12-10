package scenarios;

import Exile.world.AreaInstance;
import Exile.world.ExploredArea;
import Exile.items.GroundItem;
import Exile.items.ItemGenerator;
import Exile.ui.Minimap;
import Exile.actors.Monster;
import Exile.actors.MonsterModifiers;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.world.ZoneMap;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.describeMarks;
import static scenarios.ScenarioSupport.isWalkable;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.ScenarioSupport.pointAt;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 002-minimap:
// Minimap in the top right corner that shows the explored part of the zone.
public final class Spec002Minimap {
    private Spec002Minimap() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("minimap_start", MinimapStart::new);
        registry.register("minimap_explored", MinimapExplored::new);
    }

    // The minimap half a second after arriving: only the ground around the spawn is explored.
    // Then the inventory (I) and the passive tree (P) are opened with their keys and shot,
    // to show they still draw over the minimap as before.
    static class MinimapStart implements CaptureScenario {
        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            int inventory = java.awt.event.KeyEvent.VK_I;
            int tree = java.awt.event.KeyEvent.VK_P;
            switch (updatesInZone) {
                case 30 -> {
                    FrameCapture.request("minimap_start");
                    noteExplored(game, zone, "minimap_start");
                    noteDrawCost(game, zone);
                }
                case 32, 40 -> pressKey(game, inventory, true);
                case 34, 42 -> pressKey(game, inventory, false);
                case 37 -> {
                    FrameCapture.request("minimap_inventory");
                    noteExplored(game, zone, "minimap_inventory");
                }
                case 44, 52 -> pressKey(game, tree, true);
                case 46, 54 -> pressKey(game, tree, false);
                case 49 -> {
                    FrameCapture.request("minimap_tree");
                    noteExplored(game, zone, "minimap_tree");
                }
                case 56 -> FrameCapture.note("minimap_inventory / minimap_tree: opened with I and P, minimap visible = "
                        + game.getMinimap().isVisible() + "; both closed again");
                case 58 -> nearBoss(game, zone);
                case 60 -> pointAt(game, zone, target);
                case 63 -> {
                    FrameCapture.request("minimap_boss");
                    Monster hovered = zone.monsterAt(game.getMouse().getX(), game.getMouse().getY());
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_boss: player %.0f,%.0f is %.0f px from %s (boss bar shows within 1400 px), "
                                    + "hovered the placed rare = %b (its name plate under the boss bar), item \"%s\" on the ground",
                            game.getPlayer().getFeetX(), game.getPlayer().getFeetY(),
                            Math.hypot(boss.getFeetX() - game.getPlayer().getFeetX(), boss.getFeetY() - game.getPlayer().getFeetY()),
                            boss.getName(), hovered == target, item.item().getName()));
                    noteExplored(game, zone, "minimap_boss");
                }
                case 65 -> {
                    // The mouse on the item's name label (drawn 34 px to 4 px above its spot).
                    zone.getCamera().centerOn(game.getPlayer().getFeetX(), game.getPlayer().getFeetY());
                    game.getMouse().placeAt(zone.getCamera().toScreenX(item.x()), zone.getCamera().toScreenY(item.y()) - 19);
                }
                case 68 -> {
                    FrameCapture.request("minimap_item");
                    FrameCapture.note("minimap_item: mouse on the label of \"" + item.item().getName()
                            + "\" (its tooltip shows)");
                    noteExplored(game, zone, "minimap_item");
                }
                // Two shots with the player 12 world px apart: the map must move by
                // 12 / 8 = 1.5 screen pixels (1 or 2 after rounding), not a whole 4 px tile.
                case 70 -> {
                    glideFromX = game.getPlayer().getFeetX();
                    FrameCapture.request("minimap_glide_a");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_glide_a: player at world x %.1f, map pixel %d",
                            glideFromX, Math.round(glideFromX / 8)));
                }
                case 71 -> game.getPlayer().placeAt(glideFromX + 12, game.getPlayer().getFeetY());
                case 74 -> {
                    double x = game.getPlayer().getFeetX();
                    FrameCapture.request("minimap_glide_b");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_glide_b: player at world x %.1f (moved %.1f px), map pixel %d, "
                                    + "so the map moved %d screen px (a tile is %d px)",
                            x, x - glideFromX, Math.round(x / 8), Math.round(x / 8) - Math.round(glideFromX / 8),
                            ExploredArea.PIXELS_PER_TILE));
                }
                case 76 -> game.stop();
                default -> { }
            }
        }

        private double glideFromX;
        private Monster boss;
        private Monster target;
        private GroundItem item;

        // Puts the player about 450 px from the boss (so its bar shows), with a rare monster
        // right of the player and an item on the ground left of it. Nothing attacks.
        private void nearBoss(ExileGame game, ZoneScene zone) {
            AreaInstance instance = zone.getInstance();
            ZoneMap map = instance.getMap();
            for (Monster monster : instance.getMonsters()) {
                monster.setNoticeRange(0);
                if (monster.isUnique()) {
                    boss = monster;
                }
            }
            java.awt.Point best = null;
            double bestScore = Double.MAX_VALUE;
            for (java.awt.Point tile : map.getFloorTiles()) {
                double x = map.centerX(tile);
                double y = map.centerY(tile);
                double score = Math.abs(Math.hypot(boss.getFeetX() - x, boss.getFeetY() - y) - 450);
                boolean room = map.isWalkable(x + 250, y) && map.isWalkable(x - 200, y + 120) && y > boss.getFeetY();
                if (room && score < bestScore) {
                    bestScore = score;
                    best = tile;
                }
            }
            Player player = game.getPlayer();
            player.placeAt(map.centerX(best), map.centerY(best));
            paintGroundAround(zone, player);
            for (long seed = 1; target == null || !target.getModifierNames().contains("Fecund"); seed++) {
                target = new Monster(player.getFeetX() + 250, player.getFeetY(), seed);
                MonsterModifiers.give(target, Rarity.RARE, new java.util.Random(seed));
            }
            target.setNoticeRange(0);
            zone.prepare(target);
            target.face(Engine.Facing.LEFT);
            instance.addMonsterNow(target);
            item = new GroundItem(new ItemGenerator(new java.util.Random(7)).random(),
                    player.getFeetX() - 200, player.getFeetY() + 120);
            instance.addGroundItemNow(item);
        }
    }

    // Walks the player about 3000 px from the spawn along the beach toward the exit (the
    // shortest way over walkable tiles), with the monsters cleared so nothing fights.
    // Then leaves and comes back as the L key does, and hides and shows the minimap with M.
    // Last, goes on along the way to just before the exit, for a shot of the exit marker.
    static class MinimapExplored implements CaptureScenario {
        private static final double WALK = 3000;
        // How far along the way the player is sent at each update (tiles).
        private static final int LOOK_AHEAD = 6;
        private static final int GIVE_UP = 1300;
        // At the end, the player goes on toward the exit this many way tiles per update and
        // stops this many tiles before it for the exit shot.
        private static final int HOP = 4;
        private static final int EXIT_SHOT_BEFORE = 18;
        private java.util.List<java.awt.Point> way;
        private int progress;
        private double walked;
        private double lastX;
        private double lastY;
        private boolean shot;
        private boolean reloaded;
        private int countBefore;
        private AreaInstance before;
        // Frame times while walking, with the minimap shown and hidden (switched every
        // SWITCH_EVERY updates, after the first SETTLE updates of the zone).
        private static final int SWITCH_EVERY = 20;
        private static final int SETTLE = 60;
        private boolean shownLastFrame = true;
        private double shownMillis;
        private double hiddenMillis;
        private int shownFrames;
        private int hiddenFrames;

        private void noteFrameTimes() {
            double shown = shownMillis / Math.max(1, shownFrames);
            double hidden = hiddenMillis / Math.max(1, hiddenFrames);
            FrameCapture.note(String.format(java.util.Locale.ROOT,
                    "frame time (update + draw) while walking: minimap shown %.3f ms average over %d frames, "
                            + "minimap hidden (baseline) %.3f ms over %d frames, difference %+.3f ms, "
                            + "within 1 ms = %b",
                    shown, shownFrames, hidden, hiddenFrames, shown - hidden, shown - hidden <= 1.0));
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene zone = game.getCurrentZone();
            if (zone == null) {
                return;
            }
            AreaInstance instance = zone.getInstance();
            Player player = game.getPlayer();
            if (reloaded) {
                afterReload(game, zone, instance, updatesInZone);
                return;
            }
            if (updatesInZone == 1) {
                instance.removeMonstersNowIf(monster -> !monster.isUnique());
                way = wayToExit(instance.getMap(), player.getFeetX(), player.getFeetY());
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                FrameCapture.note("minimap_explored: way to the exit " + way.size() + " tiles, monsters cleared but the boss");
            } else if (updatesInZone > 1 && !shot) {
                // The frame just finished was drawn with the minimap as it was at the last update.
                if (updatesInZone > SETTLE) {
                    if (shownLastFrame) {
                        shownMillis += game.getLastFrameMillis();
                        shownFrames++;
                    } else {
                        hiddenMillis += game.getLastFrameMillis();
                        hiddenFrames++;
                    }
                }
                walked += Math.hypot(player.getFeetX() - lastX, player.getFeetY() - lastY);
                lastX = player.getFeetX();
                lastY = player.getFeetY();
                boolean done = walked >= WALK || updatesInZone >= GIVE_UP;
                if (done && !game.getMinimap().isVisible()) {
                    // Show it again for the shot, on the next update.
                    game.getMinimap().toggle();
                } else if (done) {
                    shot = true;
                    noteFrameTimes();
                    FrameCapture.request("minimap_explored");
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "minimap_explored: walked %.0f px in %d updates", walked, updatesInZone));
                    noteExplored(game, zone, "minimap_explored");
                    ExploredArea explored = instance.getExplored();
                    int eastColumn = explored.getMap().getColumns() - 5;
                    int eastRow = explored.getMap().getRows() / 2;
                    FrameCapture.note("minimap_explored: unexplored sample tile (far east) " + eastColumn + "," + eastRow
                            + " explored: " + explored.isExplored(eastColumn, eastRow));
                    FrameCapture.note("unexplored sample tile (far east): " + explored.isExplored(eastColumn, eastRow));
                    noteDrawCost(game, zone);
                } else {
                    // Baseline for the frame time: the minimap is shown and hidden in turns
                    // along the same walk.
                    if (updatesInZone % SWITCH_EVERY == 0) {
                        game.getMinimap().toggle();
                    }
                    followWay(zone, player);
                }
                shownLastFrame = game.getMinimap().isVisible();
            } else if (shot) {
                // The frame of the shot is drawn; leave and come back through the cache.
                before = instance;
                countBefore = instance.getExplored().getCount();
                reloaded = true;
                game.travelTo(instance.getArea().getId());
            }
        }

        private void afterReload(ExileGame game, ZoneScene zone, AreaInstance instance, int updatesInZone) {
            switch (updatesInZone) {
                case 10 -> {
                    int count = instance.getExplored().getCount();
                    FrameCapture.note("after reload: same instance = " + (instance == before) + ", explored count "
                            + count + " (before leaving " + countBefore + ")");
                    FrameCapture.note("after reload: same explored count = " + (count == countBefore));
                    pressKey(game, java.awt.event.KeyEvent.VK_M, true);
                }
                case 12 -> pressKey(game, java.awt.event.KeyEvent.VK_M, false);
                case 14 -> {
                    FrameCapture.request("minimap_hidden");
                    FrameCapture.note("minimap visible = " + game.getMinimap().isVisible());
                    noteExplored(game, zone, "minimap_hidden");
                    pressKey(game, java.awt.event.KeyEvent.VK_M, true);
                }
                case 16 -> pressKey(game, java.awt.event.KeyEvent.VK_M, false);
                case 18 -> {
                    FrameCapture.note("minimap visible = " + game.getMinimap().isVisible());
                    // Nothing fights on the way to the exit (the boss is still there).
                    for (Monster monster : instance.getMonsters()) {
                        monster.setNoticeRange(0);
                    }
                }
                default -> {
                    if (updatesInZone > 18) {
                        towardExit(game, zone, updatesInZone);
                    }
                }
            }
        }

        // Moves the player along the rest of the way, a few tiles per update (each step
        // reveals the ground around it, as walking would), and stops short of the exit so
        // its marker shows inside the minimap; then shoots it.
        private int exitShotAt = -1;

        private void towardExit(ExileGame game, ZoneScene zone, int updatesInZone) {
            int stop = Math.max(0, way.size() - 1 - EXIT_SHOT_BEFORE);
            if (exitShotAt < 0 && progress < stop) {
                progress = Math.min(stop, progress + HOP);
                java.awt.Point tile = way.get(progress);
                int tileSize = zone.getInstance().getMap().getTileSize();
                game.getPlayer().placeAt((tile.x + 0.5) * tileSize, (tile.y + 0.5) * tileSize);
            } else if (exitShotAt < 0) {
                exitShotAt = updatesInZone + 3;
                paintGroundAround(zone, game.getPlayer());
            } else if (updatesInZone == exitShotAt) {
                ExploredArea explored = zone.getInstance().getExplored();
                Player player = game.getPlayer();
                int tileSize = explored.getMap().getTileSize();
                FrameCapture.request("minimap_exit");
                noteExplored(game, zone, "minimap_exit");
                boolean seen = !explored.getExploredExits().isEmpty();
                ZoneMap.Exit exit = seen ? explored.getExploredExits().get(0) : null;
                double column = seen ? exit.getCentreX() / tileSize : 0;
                double row = seen ? exit.getCentreY() / tileSize : 0;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "minimap_exit: explored exit tiles = %b, their middle %.1f,%.1f is %.1f,%.1f tiles from the player "
                                + "(the panel shows about %d tiles each way, so the exit's door icon is inside it); marks %s",
                        seen, column, row, column - player.getFeetX() / tileSize, row - player.getFeetY() / tileSize,
                        Minimap.SIZE / 2 / ExploredArea.PIXELS_PER_TILE, describeMarks(game.getMinimap().getMarks())));
            } else if (updatesInZone == exitShotAt + 2) {
                game.stop();
            }
        }

        // Sends the player a few tiles further along the way than the nearest way tile.
        private void followWay(ZoneScene zone, Player player) {
            progress = followWay(zone, player, way, progress);
        }

        // Returns the index of the way tile nearest the player (searching on from progress).
        static int followWay(ZoneScene zone, Player player, java.util.List<java.awt.Point> way, int progress) {
            int tileSize = zone.getInstance().getMap().getTileSize();
            double best = Double.MAX_VALUE;
            int nearest = progress;
            int end = Math.min(way.size(), progress + 30);
            for (int i = progress; i < end; i++) {
                double d = Math.hypot((way.get(i).x + 0.5) * tileSize - player.getFeetX(),
                        (way.get(i).y + 0.5) * tileSize - player.getFeetY());
                if (d < best) {
                    best = d;
                    nearest = i;
                }
            }
            java.awt.Point next = way.get(Math.min(way.size() - 1, nearest + LOOK_AHEAD));
            zone.walkTo((next.x + 0.5) * tileSize, (next.y + 0.5) * tileSize);
            return nearest;
        }

        // The shortest way over walkable tiles from a world point to the nearest exit tile.
        static java.util.List<java.awt.Point> wayToExit(ZoneMap map, double x, double y) {
            int columns = map.getColumns();
            int rows = map.getRows();
            int[] from = new int[columns * rows];
            java.util.Arrays.fill(from, -2);
            int start = (int) (y / map.getTileSize()) * columns + (int) (x / map.getTileSize());
            java.util.ArrayDeque<Integer> open = new java.util.ArrayDeque<>();
            open.add(start);
            from[start] = -1;
            int found = -1;
            int[][] steps = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
            while (!open.isEmpty() && found < 0) {
                int cell = open.poll();
                int column = cell % columns;
                int row = cell / columns;
                if (map.tileAtCell(column, row) == ZoneMap.EXIT) {
                    found = cell;
                    break;
                }
                for (int[] step : steps) {
                    int c = column + step[0];
                    int r = row + step[1];
                    char tile = map.tileAtCell(c, r);
                    boolean walkable = tile == ZoneMap.FLOOR || tile == ZoneMap.SPAWN || tile == ZoneMap.EXIT;
                    if (walkable && from[r * columns + c] == -2) {
                        from[r * columns + c] = cell;
                        open.add(r * columns + c);
                    }
                }
            }
            java.util.LinkedList<java.awt.Point> way = new java.util.LinkedList<>();
            for (int cell = found; cell >= 0; cell = from[cell]) {
                way.addFirst(new java.awt.Point(cell % columns, cell / columns));
            }
            return new java.util.ArrayList<>(way);
        }
    }

    // The explored tile count next to what the zone has, and the player's tile.
    static void noteExplored(ExileGame game, ZoneScene zone, String shot) {
        ZoneMap map = zone.getInstance().getMap();
        ExploredArea explored = zone.getInstance().getExplored();
        int walkable = 0;
        int border = 0;
        for (int row = 0; row < map.getRows(); row++) {
            for (int column = 0; column < map.getColumns(); column++) {
                if (isWalkable(map.tileAtCell(column, row))) {
                    walkable++;
                } else if (touchesWalkable(map, column, row)) {
                    border++;
                }
            }
        }
        Player player = game.getPlayer();
        FrameCapture.note(String.format(java.util.Locale.ROOT,
                "%s: explored tile count %d, player tile %d,%d (world %.0f,%.0f), zone walkable tiles %d, "
                        + "walkable plus border tiles %d, minimap visible = %b, reveal radius %d tiles",
                shot, explored.getCount(), (int) (player.getFeetX() / map.getTileSize()),
                (int) (player.getFeetY() / map.getTileSize()), player.getFeetX(), player.getFeetY(),
                walkable, walkable + border, game.getMinimap().isVisible(), ExploredArea.REVEAL_RADIUS));
    }

    static boolean touchesWalkable(ZoneMap map, int column, int row) {
        for (int dy = -1; dy <= 1; dy++) {
            for (int dx = -1; dx <= 1; dx++) {
                if ((dx != 0 || dy != 0) && isWalkable(map.tileAtCell(column + dx, row + dy))) {
                    return true;
                }
            }
        }
        return false;
    }

    // What the minimap costs: its draw (averaged over many draws on a spare picture) and
    // one reveal step (a fresh mask, so every tile in the circle is new).
    static void noteDrawCost(ExileGame game, ZoneScene zone) {
        java.awt.image.BufferedImage spare = new java.awt.image.BufferedImage(Engine.Config.GAME_WIDTH,
                Engine.Config.GAME_HEIGHT, java.awt.image.BufferedImage.TYPE_INT_RGB);
        java.awt.Graphics2D graphics = spare.createGraphics();
        Engine.Canvas canvas = new Engine.Canvas(graphics);
        Player player = game.getPlayer();
        ExploredArea explored = zone.getInstance().getExplored();
        boolean visible = game.getMinimap().isVisible();
        if (!visible) {
            game.getMinimap().toggle();
        }
        // One draw per frame while walking at the player's speed (the map is made again each
        // time the player reaches a new tile), back and forth so it stays on explored ground.
        int draws = 300;
        for (int i = 0; i < 30; i++) {
            game.getMinimap().draw(canvas, explored, player.getFeetX() + walkOffset(i, player), player.getFeetY(),
                    player.getFacing(), Double.NaN, Double.NaN);
        }
        long start = System.nanoTime();
        for (int i = 0; i < draws; i++) {
            game.getMinimap().draw(canvas, explored, player.getFeetX() + walkOffset(i, player), player.getFeetY(),
                    player.getFacing(), Double.NaN, Double.NaN);
        }
        double drawMillis = (System.nanoTime() - start) / 1e6 / draws;
        if (!visible) {
            game.getMinimap().toggle();
        }
        graphics.dispose();
        ExploredArea fresh = new ExploredArea(explored.getMap());
        long revealStart = System.nanoTime();
        fresh.revealAround(player.getFeetX(), player.getFeetY());
        double revealMillis = (System.nanoTime() - revealStart) / 1e6;
        FrameCapture.note(String.format(java.util.Locale.ROOT,
                "minimap cost: draw %.3f ms per frame (average of %d frames while walking), reveal of a whole new circle %.3f ms "
                        + "(%d tiles; only on updates where the player enters a new tile), game FPS %d",
                drawMillis, draws, revealMillis, fresh.getCount(), game.getFps()));
    }

    // Where a walking player would be after i frames: up to 100 frames one way, then back.
    static double walkOffset(int i, Player player) {
        int step = i % 200;
        return player.getSpeed() * (step < 100 ? step : 200 - step) - player.getSpeed() * 50;
    }
}
