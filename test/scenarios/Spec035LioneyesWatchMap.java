package scenarios;

import Exile.world.AreaDefinition;
import Exile.world.AreaInstance;
import Exile.world.QuestFlags;
import Exile.combat.Skill;
import Exile.effects.SkillEffects;
import Exile.world.Terrain;
import Exile.world.ZoneMap;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.isWalkable;
import static scenarios.ScenarioSupport.pointAtWorld;
import static scenarios.ScenarioSupport.pressKey;
import static scenarios.Spec002Minimap.noteExplored;

// The capture scenarios of spec 035-lioneyes-watch-map:
// Build Lioneye's Watch from the captured overlay, with no fighting in town.
public final class Spec035LioneyesWatchMap {
    private Spec035LioneyesWatchMap() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("town_map_overview", TownMapOverview::new);
        registry.register("town_arrival", TownArrival::new);
        registry.register("town_rules", TownRules::new);
    }

    // AC1-AC3: the whole town map (the ground as the game paints it, shrunk, beside the tile
    // grid) with the marks, its size, walkable share and connectedness, and the marks' relations.
    static class TownMapOverview extends TownScript {
        private static final int SHRINK = 4;
        private static final int GRID_CELL = 4;
        private static final int GAP = 20;
        private static final int HEADER = 50;
        private static final java.awt.Color BACKGROUND = new java.awt.Color(20, 20, 24);

        @Override
        protected String name() {
            return "town_map_overview";
        }

        @Override
        protected void script() {
            then(1, () -> game.travelTo(TOWN));
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 5, this::measure);
            then(1, this::picture);
        }

        private void measure() {
            ZoneMap map = zone.getInstance().getMap();
            int columns = map.getColumns();
            int rows = map.getRows();
            int walkableCount = 0;
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    walkableCount += walkable(map.tileAtCell(column, row)) ? 1 : 0;
                }
            }
            note(String.format(java.util.Locale.ROOT, "AC2 map %s: %d x %d tiles of %d px (%d x %d world px); width 60-200 = %b,"
                            + " height 40-200 = %b; walkable %d of %d tiles = %.1f %% (20-70 = %b)", map.getName(), columns,
                    rows, map.getTileSize(), map.getWorldWidth(), map.getWorldHeight(), columns >= 60 && columns <= 200,
                    rows >= 40 && rows <= 200, walkableCount, columns * rows, 100.0 * walkableCount / (columns * rows),
                    walkableCount >= 0.2 * columns * rows && walkableCount <= 0.7 * columns * rows));

            // Every walkable tile reached from the spawn, through the four sides of each tile.
            boolean[][] reached = new boolean[rows][columns];
            java.util.ArrayDeque<java.awt.Point> open = new java.util.ArrayDeque<>();
            java.awt.Point spawn = new java.awt.Point((int) (map.getSpawnX() / map.getTileSize()),
                    (int) (map.getSpawnY() / map.getTileSize()));
            reached[spawn.y][spawn.x] = true;
            open.add(spawn);
            int reachedCount = 0;
            while (!open.isEmpty()) {
                java.awt.Point tile = open.poll();
                reachedCount++;
                int[][] sides = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
                for (int[] side : sides) {
                    int c = tile.x + side[0];
                    int r = tile.y + side[1];
                    if (c >= 0 && r >= 0 && c < columns && r < rows && !reached[r][c] && walkable(map.tileAtCell(c, r))) {
                        reached[r][c] = true;
                        open.add(new java.awt.Point(c, r));
                    }
                }
            }
            int stray = walkableCount - reachedCount;
            note(String.format(java.util.Locale.ROOT, "AC2 connected = %b: %d of %d walkable tiles reached from the spawn;"
                            + " stray pockets %d tiles = %.2f %% (under 2 %% = %b)", stray < 0.02 * walkableCount,
                    reachedCount, walkableCount, stray, 100.0 * stray / walkableCount, stray < 0.02 * walkableCount));

            double[] strand = map.entranceFrom(STRAND);
            ZoneMap.Exit coast = exitTo("1_1_2");
            ZoneMap.Exit back = exitTo(STRAND);
            double[] coastCentre = {coast.getCentreX(), coast.getCentreY()};
            note(placeLine(map, "spawn (P, entrance.1_1_1)", new double[]{map.getSpawnX(), map.getSpawnY()}));
            note(placeLine(map, "exit to The Coast (1_1_2), " + coast.getTiles().size() + " tiles, centre", coastCentre));
            note(placeLine(map, "exit to The Twilight Strand (1_1_1), " + back.getTiles().size() + " tiles, centre",
                    new double[]{back.getCentreX(), back.getCentreY()}));
            for (String key : MARKS) {
                double[] spot = mark(map, key);
                note(spot == null ? "AC2 " + key + " missing  <-- WRONG" : placeLine(map, key, spot));
            }

            // AC3: the relations read from the overlay.
            double farthest = 0;
            for (int row = 0; row < rows; row++) {
                for (int column = 0; column < columns; column++) {
                    if (reached[row][column]) {
                        farthest = Math.max(farthest, Math.hypot((column + 0.5) * map.getTileSize() - strand[0],
                                (row + 0.5) * map.getTileSize() - strand[1]));
                    }
                }
            }
            double coastFromStrand = distance(coastCentre, strand);
            note(String.format(java.util.Locale.ROOT, "AC3 the Coast exit lies at the end away from the Strand entrance = %b"
                            + " (%.0f px from the entrance, %.0f %% of the farthest walkable tile's %.0f px; at least 75 %%;"
                            + " the Strand exit is %.0f px from it)", coastFromStrand >= 0.75 * farthest, coastFromStrand,
                    100 * coastFromStrand / farthest, farthest, Math.hypot(back.getCentreX() - strand[0],
                            back.getCentreY() - strand[1])));
            double[] nessa = mark(map, "npc.nessa");
            double[] bestel = mark(map, "npc.bestel");
            double[] tarkleigh = mark(map, "npc.tarkleigh");
            double[] waypoint = mark(map, "waypoint");
            note(String.format(java.util.Locale.ROOT, "AC3 Nessa's and Bestel's marks within 400 px = %b (%.0f px)",
                    distance(nessa, bestel) <= 400, distance(nessa, bestel)));
            note(String.format(java.util.Locale.ROOT, "AC3 Tarkleigh's mark nearer the Coast exit than Nessa's and Bestel's"
                            + " = %b (Tarkleigh %.0f px, Nessa %.0f px, Bestel %.0f px)",
                    distance(tarkleigh, coastCentre) < Math.min(distance(nessa, coastCentre), distance(bestel, coastCentre)),
                    distance(tarkleigh, coastCentre), distance(nessa, coastCentre), distance(bestel, coastCentre)));
            double strandToTarkleigh = distance(strand, tarkleigh);
            double along = ((waypoint[0] - strand[0]) * (tarkleigh[0] - strand[0])
                    + (waypoint[1] - strand[1]) * (tarkleigh[1] - strand[1])) / (strandToTarkleigh * strandToTarkleigh);
            note(String.format(java.util.Locale.ROOT, "AC3 the waypoint lies between the Strand entrance and Tarkleigh's"
                            + " mark = %b (nearer each of them than they are to each other: %.0f and %.0f px < %.0f px;"
                            + " %.2f of the way along the line between them)",
                    distance(waypoint, strand) < strandToTarkleigh && distance(waypoint, tarkleigh) < strandToTarkleigh,
                    distance(waypoint, strand), distance(waypoint, tarkleigh), strandToTarkleigh, along));
            note("AC2 the map's settings were read without error: exits " + describeExits(zone) + "; npcs made in the"
                    + " zone = " + zone.getNpcs().size() + " (from the npc.* marks), monsters = "
                    + zone.getInstance().countLivingMonsters());
        }

        // "<name> at (x, y), tile (c, r), inside = .., walkable = ..", or the nearest open
        // ground with its distance when the spot itself is not walkable.
        private String placeLine(ZoneMap map, String name, double[] spot) {
            boolean inside = spot[0] >= 0 && spot[1] >= 0 && spot[0] < map.getWorldWidth() && spot[1] < map.getWorldHeight();
            boolean onFloor = map.isWalkable(spot[0], spot[1]);
            String line = String.format(java.util.Locale.ROOT, "AC2 %s at (%.0f, %.0f), tile (%d, %d), inside = %b,"
                            + " walkable = %b, open ground for the body = %b", name, spot[0], spot[1],
                    (int) (spot[0] / map.getTileSize()), (int) (spot[1] / map.getTileSize()), inside, onFloor,
                    zone.isOpenGround(spot[0], spot[1]));
            if (onFloor) {
                return line;
            }
            double best = Double.MAX_VALUE;
            for (java.awt.Point tile : map.getFloorTiles()) {
                best = Math.min(best, Math.hypot(map.centerX(tile) - spot[0], map.centerY(tile) - spot[1]));
            }
            return line + String.format(java.util.Locale.ROOT, "; nearest open ground %.0f px away", best);
        }

        // The ground painted whole (on this thread), shrunk 4 times, and the tile grid beside it.
        private void picture() {
            ZoneMap map = zone.getInstance().getMap();
            Terrain terrain = Terrain.load(map);
            long start = System.nanoTime();
            java.awt.image.BufferedImage world = new java.awt.image.BufferedImage(map.getWorldWidth(), map.getWorldHeight(),
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D worldGraphics = world.createGraphics();
            Engine.Canvas worldCanvas = new Engine.Canvas(worldGraphics);
            // One world pixel per picture pixel: the whole ground, not the play view.
            Engine.Camera camera = new Engine.Camera(1);
            Terrain.paintOnCallingThread = true;
            try {
                for (int y = 0; y < map.getWorldHeight(); y += Engine.Config.GAME_HEIGHT) {
                    for (int x = 0; x < map.getWorldWidth(); x += Engine.Config.GAME_WIDTH) {
                        camera.centerOn(x + Engine.Config.GAME_WIDTH / 2.0, y + Engine.Config.GAME_HEIGHT / 2.0);
                        terrain.draw(worldCanvas, camera);
                    }
                }
            } finally {
                Terrain.paintOnCallingThread = false;
            }
            worldGraphics.dispose();
            note(String.format(java.util.Locale.ROOT, "the whole ground painted for the picture in %.0f ms (this scenario"
                    + " only, not in play)", (System.nanoTime() - start) / 1e6));

            int groundWidth = map.getWorldWidth() / SHRINK;
            int groundHeight = map.getWorldHeight() / SHRINK;
            int gridWidth = map.getColumns() * GRID_CELL;
            int gridHeight = map.getRows() * GRID_CELL;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(groundWidth + GAP + gridWidth + GAP,
                    HEADER + Math.max(groundHeight, gridHeight) + GAP, java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_BILINEAR);
            graphics.setRenderingHint(java.awt.RenderingHints.KEY_ANTIALIASING, java.awt.RenderingHints.VALUE_ANTIALIAS_ON);
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(22);
            canvas.drawString(10, 32, "Lioneye's Watch: the ground as painted (1/4 size)", java.awt.Color.WHITE);
            canvas.drawString(groundWidth + GAP, 32, "Tiles: floor, rock, water, exits, spawn", java.awt.Color.WHITE);
            graphics.drawImage(world, 0, HEADER, groundWidth, groundHeight, null);

            int left = groundWidth + GAP;
            for (int row = 0; row < map.getRows(); row++) {
                for (int column = 0; column < map.getColumns(); column++) {
                    char tile = map.tileAtCell(column, row);
                    java.awt.Color colour = switch (tile) {
                        case ZoneMap.FLOOR -> new java.awt.Color(200, 185, 150);
                        case ZoneMap.ROCK -> new java.awt.Color(90, 85, 80);
                        case ZoneMap.EXIT -> new java.awt.Color(255, 140, 0);
                        case ZoneMap.SPAWN -> new java.awt.Color(0, 255, 0);
                        default -> new java.awt.Color(40, 70, 110);
                    };
                    canvas.drawRectangle(left + column * GRID_CELL, HEADER + row * GRID_CELL, GRID_CELL, GRID_CELL, colour);
                }
            }
            // The marks on both halves.
            canvas.setFontSize(16);
            java.util.List<Object[]> marks = new java.util.ArrayList<>();
            marks.add(new Object[]{"Strand exit", new double[]{exitTo(STRAND).getCentreX(), exitTo(STRAND).getCentreY()}});
            marks.add(new Object[]{"Coast exit", new double[]{exitTo("1_1_2").getCentreX(), exitTo("1_1_2").getCentreY()}});
            marks.add(new Object[]{"arrival", map.entranceFrom(STRAND)});
            for (String key : MARKS) {
                marks.add(new Object[]{key.replace("npc.", ""), mark(map, key)});
            }
            double gridScale = (double) GRID_CELL / map.getTileSize();
            for (Object[] each : marks) {
                String label = (String) each[0];
                double[] spot = (double[]) each[1];
                int[][] places = {{(int) (spot[0] / SHRINK), HEADER + (int) (spot[1] / SHRINK)},
                        {left + (int) (spot[0] * gridScale), HEADER + (int) (spot[1] * gridScale)}};
                // The Strand exit and the arrival point are close: that one label goes under its dot.
                int textDrop = label.equals("Strand exit") ? 22 : -7;
                for (int[] place : places) {
                    canvas.drawCircle(place[0] - 5, place[1] - 5, 10, java.awt.Color.RED);
                    canvas.drawString(place[0] + 7, place[1] + textDrop + 1, label, java.awt.Color.BLACK);
                    canvas.drawString(place[0] + 6, place[1] + textDrop, label, java.awt.Color.WHITE);
                }
            }
            graphics.dispose();
            FrameCapture.save("town_map_overview", picture);
            note("AC1 town_map_overview.png: left the ground at 1/4 size, right the tiles at " + GRID_CELL + " px each;"
                    + " red dots are the exits, the arrival point and the marks");
        }
    }

    // AC4, AC8: from the Strand through its gate (Hillock dead) to the town's arrival point,
    // then a walk towards The Coast; the frame times of the loading and of the walk.
    static class TownArrival extends TownScript {
        private static final int WALK_SAMPLE = 300;
        private final java.util.List<Double> loadingFrames = new java.util.ArrayList<>();
        private final java.util.List<Double> walkFrames = new java.util.ArrayList<>();
        private boolean timingLoad;
        private boolean timingWalk;
        private int readyAt = -1;
        private double startX;
        private double startY;

        @Override
        protected String name() {
            return "town_arrival";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            super.update(game, updatesInZone);
            if (timingLoad) {
                loadingFrames.add(game.getLastFrameMillis());
                if (readyAt < 0 && game.getCurrentZone() != null && TOWN.equals(game.getCurrentAreaId())) {
                    readyAt = loadingFrames.size() - 1;
                }
            }
            if (timingWalk) {
                walkFrames.add(game.getLastFrameMillis());
            }
        }

        @Override
        protected void script() {
            then(1, this::killHillock);
            then(1, () -> standFromExit(300));
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                note("in " + game.getCurrentAreaId() + ", Hillock dead = " + hillock.isDead() + "; click on the gate ("
                        + zone.getExits().exitLabel(exit) + ")");
                timingLoad = true;
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone == null, 1, () -> game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y));
            thenWhen(() -> zone != null, 30, () -> {
            });
            then(1, () -> {
                timingLoad = false;
                note(frameTimeSummary("AC8 game-thread frames from the click to 30 updates in the town (loading included)",
                        loadingFrames));
                note("AC8 loading frames over 30 ms (index from the click): " + slowFrames(loadingFrames, 30)
                        + "; the zone was ready at index " + readyAt);
                double slowest = loadingFrames.stream().mapToDouble(Double::doubleValue).max().orElse(0);
                note(String.format(java.util.Locale.ROOT, "AC8 loading the town: slowest game-thread frame %.2f ms (under"
                        + " 100 = %b)", slowest, slowest < 100));
                ZoneMap map = zone.getInstance().getMap();
                double[] entrance = map.entranceFrom(STRAND);
                Engine.Camera camera = zone.getCamera();
                AreaDefinition area = zone.getArea();
                note(String.format(java.util.Locale.ROOT, "AC4 area id %s, name \"%s\", level %d, town = %b, map %s",
                        area.getId(), area.getName(), area.getLevel(), area.isTown(), map.getName()));
                note(String.format(java.util.Locale.ROOT, "AC4 feet (%.0f, %.0f), the entrance from 1_1_1 (%.0f, %.0f) is %.0f px"
                                + " away; walkable = %b (tile '%c'), open ground = %b; on screen at (%d, %d) of %d x %d,"
                                + " camera (%d, %d) on a %d x %d world", player.getFeetX(), player.getFeetY(), entrance[0],
                        entrance[1], Math.hypot(player.getFeetX() - entrance[0], player.getFeetY() - entrance[1]),
                        map.isWalkable(player.getFeetX(), player.getFeetY()), map.tileAt(player.getFeetX(), player.getFeetY()),
                        zone.isOpenGround(player.getFeetX(), player.getFeetY()), camera.toScreenX(player.getFeetX()),
                        camera.toScreenY(player.getFeetY()), Engine.Config.GAME_WIDTH, Engine.Config.GAME_HEIGHT,
                        camera.getX(), camera.getY(), map.getWorldWidth(), map.getWorldHeight()));
                int offX = camera.toScreenX(player.getFeetX()) - Engine.Config.GAME_WIDTH / 2;
                int offY = camera.toScreenY(player.getFeetY()) - Engine.Config.GAME_HEIGHT / 2;
                note(String.format(java.util.Locale.ROOT, "AC4 arrival tile %d,%d; feet %d, %d px from the screen's"
                                + " centre (centred = %b)", (int) (player.getFeetX() / map.getTileSize()),
                        (int) (player.getFeetY() / map.getTileSize()), offX, offY,
                        Math.abs(offX) <= 2 && Math.abs(offY) <= 2));
                note("AC4 " + QuestFlags.visitedFlag(TOWN) + " = " + game.getQuestFlags().has(QuestFlags.visitedFlag(TOWN))
                        + ", monsters = " + zone.getInstance().getMonsters().size() + ", packs = "
                        + zone.getInstance().getPacks().size() + ", music = " + map.getSettings().getProperty("music")
                        + " (T:music r5; played by Music since S02)");
                FrameCapture.request("town_arrival");
            });
            then(2, () -> {
                noteExplored(game, zone, "AC8 minimap in town");
                // About 600 px from the arrival towards the Coast exit, clicked on the ground.
                ZoneMap.Exit coast = exitTo("1_1_2");
                double dx = coast.getCentreX() - player.getFeetX();
                double dy = coast.getCentreY() - player.getFeetY();
                double length = Math.hypot(dx, dy);
                startX = player.getFeetX();
                startY = player.getFeetY();
                pointAtWorld(startX + dx / length * 600, startY + dy / length * 600);
                timingWalk = true;
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone.getWalkTarget() == null || walkFrames.size() >= 200, 1, () -> {
                note(String.format(java.util.Locale.ROOT, "walked %.0f px towards the Coast exit in %d updates, feet %s,"
                                + " walkable = %b", Math.hypot(player.getFeetX() - startX, player.getFeetY() - startY),
                        walkFrames.size(), feet(), zone.getInstance().getMap().isWalkable(player.getFeetX(),
                                player.getFeetY())));
                FrameCapture.request("town_arrival_walk");
                // On across the town to the waypoint's place, for the rest of the sample.
                double[] waypoint = mark(zone.getInstance().getMap(), "waypoint");
                zone.walkTo(waypoint[0], waypoint[1]);
            });
            thenWhen(() -> walkFrames.size() >= WALK_SAMPLE, 1, () -> {
                timingWalk = false;
                java.util.List<Double> sample = walkFrames.subList(0, WALK_SAMPLE);
                note(frameTimeSummary("AC8 " + WALK_SAMPLE + " updates walking across the town", sample));
                note("AC8 walk frames over 30 ms: " + slowFrames(sample, 30));
                note(frameLimits("AC8 walking in town", sample));
                note("after the walk: feet " + feet() + ", " + Math.round(Math.hypot(player.getFeetX() - startX,
                        player.getFeetY() - startY)) + " px from the arrival point");
                noteExplored(game, zone, "AC8 minimap after the walk");
            });
        }
    }

    // AC5-AC7: the refill on entering the town (twice, same instance), skills refused in the
    // town and allowed on the Strand, and the town's two exits. The testing kit: Heavy Strike
    // on the skill bar (Q) and three flasks.
    static class TownRules extends TownScript {
        private AreaInstance town;
        private double manaBefore;
        private int refusedBefore;
        private int swingsBefore;
        private int effectsBefore;
        private double beforeX;
        private double beforeY;

        @Override
        public boolean startsWithTestingKit() {
            return true;
        }

        @Override
        protected String name() {
            return "town_rules";
        }

        private int effects() {
            SkillEffects effects = zone.getEffects();
            return effects.countProjectiles() + effects.countBursts() + effects.countWaves() + effects.getMolten().countBalls()
                    + effects.countStrikeMarks();
        }

        private String skillOnQ() {
            Skill skill = player.getSkillBar().skillIn(0, player.getSkills());
            return skill == null ? "none" : skill.getGem().getName() + " (key "
                    + player.getSkillBar().getKeyName(0) + ")";
        }

        @Override
        protected void script() {
            then(1, () -> {
                lowerValues();
                note("AC5 on the Strand, lowered: " + values() + "; all full = " + allFull());
                game.travelTo(TOWN);
            });
            // (Each step's wait comes after it.) The lowered life may have stunned the player:
            // the test starts once he can act.
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()) && player.canAct(), 10, () -> {
            });
            then(40, () -> {
                town = zone.getInstance();
                note("AC5 entered " + zone.getArea().getName() + ": " + values() + "; all at their maximum = " + allFull());
                note("monsters = " + town.getMonsters().size() + "; skill on the bar: " + skillOnQ());
                castTestStart();
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
            });
            then(30, () -> pressKey(game, java.awt.event.KeyEvent.VK_Q, false));
            then(1, () -> castTestEnd("AC6 skill key Q held 40 updates in town", "town"));
            // The left mouse button is the game's attack button (the skill bar has keys only):
            // Shift + left click attacks in place.
            then(20, () -> {
                castTestStart();
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, true);
                game.getMouse().placeAt(1100, 450);
                game.getMouse().setLeftPressed(true);
            });
            then(30, () -> {
                game.getMouse().setLeftPressed(false);
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, false);
            });
            then(1, () -> castTestEnd("AC6 Shift + left click (the mouse's attack) held 20 updates in town", "town"));
            then(3, () -> {
                beforeX = player.getFeetX();
                beforeY = player.getFeetY();
                pointAtWorld(beforeX + 250, beforeY - 120);
                note("click on open ground at (" + Math.round(beforeX + 250) + ", " + Math.round(beforeY - 120)
                        + "): walkable = " + zone.getInstance().getMap().isWalkable(beforeX + 250, beforeY - 120));
                game.getMouse().setLeftPressed(true);
            });
            then(60, () -> game.getMouse().setLeftPressed(false));
            then(5, () -> {
                double moved = Math.hypot(player.getFeetX() - beforeX, player.getFeetY() - beforeY);
                note(String.format(java.util.Locale.ROOT, "AC6 a click on open ground in town: moved = %b (%.0f px)",
                        moved > 20, moved));
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
            });
            then(2, () -> {
                note("town_rules.png: Q held in town, " + zone.getCombat().getLog().getRefusedInTown() + " refused uses so far, skill effects "
                        + effects() + ", player state " + player.getState() + ", mana " + Math.round(player.getMana())
                        + " / " + player.getMaximumMana());
                FrameCapture.request("town_rules");
            });
            then(1, () -> {
                pressKey(game, java.awt.event.KeyEvent.VK_Q, false);
                game.travelTo(STRAND);
            });
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()) && player.canAct(), 10, () -> {
            });
            then(40, () -> {
                // Mana back to full first (test set-up), so a use shows how much it took.
                player.refillInTown();
                castTestStart();
                note("on the Strand: skill on the bar: " + skillOnQ() + ", " + values());
                pressKey(game, java.awt.event.KeyEvent.VK_Q, true);
            });
            then(30, () -> pressKey(game, java.awt.event.KeyEvent.VK_Q, false));
            then(1, () -> castTestEnd("AC6 skill key Q held 40 updates on the Strand", "strand"));
            then(20, () -> {
                castTestStart();
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, true);
                game.getMouse().placeAt(1100, 450);
                game.getMouse().setLeftPressed(true);
            });
            then(30, () -> {
                game.getMouse().setLeftPressed(false);
                pressKey(game, java.awt.event.KeyEvent.VK_SHIFT, false);
            });
            then(1, () -> castTestEnd("AC6 Shift + left click held 20 updates on the Strand", "strand"));
            then(1, () -> {
                lowerValues();
                note("AC5 on the Strand again, lowered: " + values() + "; all full = " + allFull());
                game.getMouse().placeAt(MOUSE_AWAY.x, MOUSE_AWAY.y);
                game.travelTo(TOWN);
            });
            thenWhen(() -> zone != null && TOWN.equals(game.getCurrentAreaId()), 10, () -> {
                note("AC5 back in town: same instance = " + (zone.getInstance() == town) + "; " + values()
                        + "; all at their maximum = " + allFull());
                exit = exitTo("1_1_2");
                standFromExit(300);
            });
            then(5, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Coast exit hover");
                game.getMouse().setLeftPressed(true);
            });
            then(3, () -> game.getMouse().setLeftPressed(false));
            // The shots wait a second after the click (the closed line stays two), so the FPS
            // counter no longer counts the scenario's jump next to the exit.
            then(60, () -> note("AC7 click on the Coast exit: line \"" + zone.getClosedLine() + "\", area "
                    + game.getCurrentAreaId() + " (stays 1_1_town = " + TOWN.equals(game.getCurrentAreaId()) + ")"));
            // The click walked him on, so the camera moved: the mouse goes back over the exit,
            // and the shot shows its label together with the "(not built yet)" line.
            then(2, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Coast exit hovered for the shot, line \"" + zone.getClosedLine() + "\"");
                FrameCapture.request("town_rules_coast_exit");
            });
            then(1, () -> {
                exit = exitTo(STRAND);
                standFromExit(300);
            });
            // The road back to the Strand is open (spec 074): the shot shows its label before the
            // click, and the click takes the player to the Strand.
            then(60, () -> pointAtExit(exit));
            then(1, () -> {
                noteLabel("AC7 Strand exit hovered for the shot, open = " + zone.getExits().describeExitOpen(exit));
                FrameCapture.request("town_rules_strand_exit");
            });
            then(1, () -> game.getMouse().setLeftPressed(true));
            then(3, () -> game.getMouse().setLeftPressed(false));
            thenWhen(() -> zone != null && STRAND.equals(game.getCurrentAreaId()), 1, () -> note(
                    "AC7 click on the Strand exit: open, it travels to " + game.getCurrentAreaId()));
        }

        private void castTestStart() {
            note("before the test: player state " + player.getState() + ", can act = " + player.canAct() + ", feet " + feet()
                    + ", walking = " + (zone.getWalkTarget() != null));
            manaBefore = player.getMana();
            refusedBefore = zone.getCombat().getLog().getRefusedInTown();
            swingsBefore = zone.getCombat().getLog().getSwingCount();
            effectsBefore = effects();
        }

        private void castTestEnd(String label, String where) {
            int refused = zone.getCombat().getLog().getRefusedInTown() - refusedBefore;
            boolean used = player.getMana() < manaBefore || zone.getCombat().getLog().getSwingCount() > swingsBefore;
            note(String.format(java.util.Locale.ROOT, "%s: skill use in %s = %s (refused updates %d); mana %.1f -> %.1f"
                            + " (unchanged = %b); plain swings %d; skill effects %d -> %d (none added = %b)", label, where,
                    used ? "allowed" : refused > 0 ? "refused" : "nothing happened", refused, manaBefore, player.getMana(),
                    player.getMana() == manaBefore, zone.getCombat().getLog().getSwingCount() - swingsBefore, effectsBefore, effects(),
                    effects() <= effectsBefore));
        }
    }
}
