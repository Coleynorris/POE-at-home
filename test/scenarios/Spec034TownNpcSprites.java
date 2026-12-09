package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.Npc;
import Exile.actors.NpcSprite;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.MARAUDER_IDLE;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.close;

// The capture scenarios of spec 034-town-npc-sprites:
// Sprites for the town people Nessa, Tarkleigh and Bestel.
public final class Spec034TownNpcSprites {
    private Spec034TownNpcSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("npc_sprites_facings", NpcSpritesFacings::new);
        registry.register("npc_sprites_in_zone", NpcSpritesInZone::new);
    }

    // The town NPCs' own sheets (spec 034), in this order on the pictures.
    static final String[][] TOWN_NPCS = {
            {"Metadata/NPC/Act1/Nessa", "Nessa"},
            {"Metadata/NPC/Act1/Tarkleigh", "Tarkleigh"},
            {"Metadata/NPC/Act1/Bestel", "Bestel"},
    };

    static final String DROWNED_IDLE = "poe/zombie/zombie_idle";

    // Feet to the top of the tallest frame of a sheet's DOWN row (the facing NPCs stand in),
    // in pixels: the "opaque height" the NPCs are compared by (alpha >= 128, as ActorSprite).
    static int downRowHeight(String path) {
        java.util.Properties settings = ActorSprite.loadSettings(path + ".properties");
        int width = ActorSprite.number(settings, "frameWidth");
        int height = ActorSprite.number(settings, "frameHeight");
        int count = ActorSprite.number(settings, "frameCount");
        Engine.SpriteSheet row = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(path + ".png",
                new java.awt.Rectangle(0, 0, width * count, height)), width, height);
        int top = height;
        for (int column = 0; column < count; column++) {
            top = Math.min(top, row.getTopRow(column, 0, 128));
        }
        return ActorSprite.number(settings, "anchorY") - top;
    }

    // The same over all 8 rows (read one row at a time, so a long sheet never sits whole in
    // memory): feet to the top of the tallest frame in any facing.
    static int allRowsHeight(String path) {
        java.util.Properties settings = ActorSprite.loadSettings(path + ".properties");
        int width = ActorSprite.number(settings, "frameWidth");
        int height = ActorSprite.number(settings, "frameHeight");
        int count = ActorSprite.number(settings, "frameCount");
        int top = height;
        for (int facing = 0; facing < Engine.Facing.values().length; facing++) {
            Engine.SpriteSheet row = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(path + ".png",
                    new java.awt.Rectangle(0, facing * height, width * count, height)), width, height);
            for (int column = 0; column < count; column++) {
                top = Math.min(top, row.getTopRow(column, 0, 128));
            }
        }
        return ActorSprite.number(settings, "anchorY") - top;
    }

    // A resource file's size on disk in bytes (-1 if it can't be read as a file).
    static long fileBytes(String path) {
        try {
            java.net.URL url = ScenarioRegistry.class.getClassLoader().getResource(path);
            return url == null ? -1 : new java.io.File(url.toURI()).length();
        } catch (java.net.URISyntaxException e) {
            return -1;
        }
    }

    // A PNG's size read from its header (the picture itself isn't decoded).
    static java.awt.Dimension pngSize(String path) {
        try (java.io.InputStream stream = ScenarioRegistry.class.getClassLoader().getResourceAsStream(path);
             javax.imageio.stream.ImageInputStream input = javax.imageio.ImageIO.createImageInputStream(stream)) {
            javax.imageio.ImageReader reader = javax.imageio.ImageIO.getImageReaders(input).next();
            reader.setInput(input, true, true);
            java.awt.Dimension size = new java.awt.Dimension(reader.getWidth(0), reader.getHeight(0));
            reader.dispose();
            return size;
        } catch (java.io.IOException e) {
            throw new RuntimeException("Unable to read " + path, e);
        }
    }

    // AC1-AC4: the first frame of each of the 8 rows of Nessa's, Tarkleigh's and Bestel's idle
    // sheets side by side at the game's scale (1 px = 1 px) on a dark background, a line at
    // the feet; each sheet's settings, rows, and opaque heights against the Marauder's idle.
    static class NpcSpritesFacings implements CaptureScenario {
        private static final int CELL_WIDTH = 150;
        private static final int NAME_WIDTH = 130;
        private static final int HEADER = 40;
        private static final int ROW_GAP = 30;
        private static final java.awt.Color BACKGROUND = new java.awt.Color(22, 22, 26);
        private static final java.awt.Color GROUND = new java.awt.Color(70, 70, 80);
        private boolean done;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            int marauder = downRowHeight(MARAUDER_IDLE);
            int drowned = downRowHeight(DROWNED_IDLE);
            java.util.Properties marauderSettings = ActorSprite.loadSettings(MARAUDER_IDLE + ".properties");
            Engine.SpriteSheet marauderSheet = new Engine.SpriteSheet(Engine.ImageLoader.load(MARAUDER_IDLE + ".png"),
                    ActorSprite.number(marauderSettings, "frameWidth"), ActorSprite.number(marauderSettings, "frameHeight"));
            int marauderFrameZero = ActorSprite.number(marauderSettings, "anchorY") - marauderSheet.getTopRow(0, 0, 128);
            int marauderAllRows = allRowsHeight(MARAUDER_IDLE);
            FrameCapture.note("npc_sprites_facings: AC4 Marauder idle (" + MARAUDER_IDLE + ") opaque height = " + marauder
                    + " px; Drowned idle (" + DROWNED_IDLE + ") = " + drowned + " px (feet to the top of the tallest frame"
                    + " of the DOWN row, alpha >= 128); Marauder frame 0 facing DOWN " + marauderFrameZero
                    + " px, tallest frame in any facing " + marauderAllRows + " px");
            FrameCapture.note("npc_sprites_facings: AC4 model heights in the game files (BoundingBox of the .sm, units "
                    + "~cm): Marauder warrior.sm 190.75, Tarkleigh TarkleighV2.sm 189.98 (0.996 x), Bestel Bester.sm 185.42 "
                    + "(0.972 x), Nessa Nessa.sm 159.39 (0.836 x); all rendered at the same 80 px per metre and 45 degrees. "
                    + "The Marauder's idle is a crouched combat stance, and Bestel's hat and Tarkleigh's quiver reach back "
                    + "behind the head (higher on screen from a camera 45 degrees up), so their sprites stand taller than it");
            int[][] sizes = new int[TOWN_NPCS.length][];
            int tallest = 0;
            for (int i = 0; i < TOWN_NPCS.length; i++) {
                java.util.Properties settings = NpcSprite.settingsOf(NpcSprite.pathFor(TOWN_NPCS[i][0]));
                sizes[i] = new int[]{ActorSprite.number(settings, "frameWidth"), ActorSprite.number(settings, "frameHeight"),
                        ActorSprite.number(settings, "anchorX"), ActorSprite.number(settings, "anchorY")};
                tallest = Math.max(tallest, sizes[i][1]);
            }
            int rowHeight = tallest + ROW_GAP;
            int facings = Engine.Facing.values().length;
            java.awt.image.BufferedImage picture = new java.awt.image.BufferedImage(NAME_WIDTH + facings * CELL_WIDTH,
                    HEADER + TOWN_NPCS.length * rowHeight, java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(18);
            for (Engine.Facing facing : Engine.Facing.values()) {
                canvas.drawString(NAME_WIDTH + facing.ordinal() * CELL_WIDTH + 6, 26, facing.name(), java.awt.Color.WHITE);
            }
            for (int i = 0; i < TOWN_NPCS.length; i++) {
                String path = NpcSprite.pathFor(TOWN_NPCS[i][0]);
                java.util.Properties settings = NpcSprite.settingsOf(path);
                int width = sizes[i][0];
                int height = sizes[i][1];
                int anchorX = sizes[i][2];
                int anchorY = sizes[i][3];
                java.awt.Dimension png = pngSize(path + ".png");
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC3 %s file size %.2f MB (PNG); the loop lasts %.1f s (%d frames x %d "
                                + "updates at 60 per second)",
                        TOWN_NPCS[i][1], fileBytes(path + ".png") / (1024.0 * 1024.0),
                        ActorSprite.number(settings, "frameCount") * ActorSprite.number(settings, "updatesPerFrame") / 60.0,
                        ActorSprite.number(settings, "frameCount"), ActorSprite.number(settings, "updatesPerFrame")));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC3 %s (%s.png + .properties): frameWidth=%d frameHeight=%d frameCount=%d "
                                + "(>= 6: %b) updatesPerFrame=%d looping=%s anchor=(%d, %d); PNG %d x %d = %d columns x %d rows "
                                + "(height = 8 x frameHeight: %b, width = frameCount x frameWidth: %b)",
                        TOWN_NPCS[i][1], path, width, height, ActorSprite.number(settings, "frameCount"),
                        ActorSprite.number(settings, "frameCount") >= 6, ActorSprite.number(settings, "updatesPerFrame"),
                        settings.getProperty("looping"), anchorX, anchorY, png.width, png.height, png.width / width,
                        png.height / height, png.height == 8 * height,
                        png.width == ActorSprite.number(settings, "frameCount") * width));
                // Column 0 of every row (the loop's frame 0 in each facing), read in one pass.
                long start = System.nanoTime();
                Engine.SpriteSheet firsts = new Engine.SpriteSheet(Engine.ImageLoader.loadRegion(path + ".png",
                        new java.awt.Rectangle(0, 0, width, facings * height)), width, height);
                double columnMillis = (System.nanoTime() - start) / 1e6;
                // Timed on a fresh read (the zone loading at the same time may already have
                // shared the row through NpcSprite).
                start = System.nanoTime();
                Engine.ImageLoader.loadRegion(path + ".png", new java.awt.Rectangle(0, 0,
                        width * ActorSprite.number(settings, "frameCount"), height));
                double rowMillis = (System.nanoTime() - start) / 1e6;
                NpcSprite down = new NpcSprite(path, Engine.Facing.DOWN);
                int opaque = down.getTallestHeadHeight();
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC4 %s opaque height %d px (DOWN row, whole loop) = %.3f x the Marauder's %d px "
                                + "(0.85..1.15: %b%s); %.3f x the Drowned's %d px",
                        TOWN_NPCS[i][1], opaque, opaque / (double) marauder, marauder,
                        opaque >= 0.85 * marauder && opaque <= 1.15 * marauder,
                        i == 0 ? ", Nessa not over 1.0: " + (opaque <= marauder) : "", opaque / (double) drowned, drowned));
                int frameZero = anchorY - firsts.getTopRow(0, 0, 128);
                int allRows = allRowsHeight(path);
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC4 %s other measures: frame 0 facing DOWN %d px = %.3f x the Marauder's "
                                + "frame 0 %d; tallest frame in any of the 8 facings %d px = %.3f x the Marauder's %d "
                                + "(0.85..1.15: %b)",
                        TOWN_NPCS[i][1], frameZero, frameZero / (double) marauderFrameZero, marauderFrameZero, allRows,
                        allRows / (double) marauderAllRows, marauderAllRows,
                        allRows >= 0.85 * marauderAllRows && allRows <= 1.15 * marauderAllRows));
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_facings: AC7 %s: reading the DOWN row the game uses (%d frames) took %.1f ms, the first "
                                + "column of the 8 rows %.1f ms (the zone does this on its loading thread, not the game's)",
                        TOWN_NPCS[i][1], down.getFrameCount(), rowMillis, columnMillis));
                int rowTop = HEADER + i * rowHeight;
                int feetY = rowTop + tallest - (height - anchorY);
                canvas.drawString(8, feetY - height / 2, TOWN_NPCS[i][1], java.awt.Color.WHITE);
                StringBuilder heights = new StringBuilder();
                for (Engine.Facing facing : Engine.Facing.values()) {
                    int feetX = NAME_WIDTH + facing.ordinal() * CELL_WIDTH + CELL_WIDTH / 2;
                    canvas.drawRectangle(feetX - CELL_WIDTH / 2 + 8, feetY, CELL_WIDTH - 16, 1, GROUND);
                    firsts.draw(canvas, 0, facing.ordinal(), feetX - anchorX, feetY - anchorY);
                    heights.append(heights.length() == 0 ? "" : ", ").append(facing.name()).append(' ')
                            .append(anchorY - firsts.getTopRow(0, facing.ordinal(), 128));
                }
                FrameCapture.note("npc_sprites_facings: " + TOWN_NPCS[i][1] + " frame 0 opaque height per facing: " + heights);
            }
            graphics.dispose();
            FrameCapture.save("npc_sprites_facings", picture);
            FrameCapture.note("npc_sprites_facings: shot npc_sprites_facings.png: rows Nessa, Tarkleigh, Bestel; columns in "
                    + "Facing order (DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, DOWN_RIGHT); grey line = the feet");
        }
    }

    // AC4-AC8 in the Twilight Strand: Nessa, Tarkleigh (the zone's own) and Bestel in a row,
    // the player 250 px below them facing up, a standing Drowned at the end of the row; the
    // idle frames at update 0 and 30, the heights, the frame times over 300 updates, then a
    // real click on each one's head and feet (walk up, talk window) and clicks 150 px away.
    static class NpcSpritesInZone extends NpcScript {
        private static final double SPACING = 130;
        private final java.util.List<Npc> row = new java.util.ArrayList<>();
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private double startX;
        private double startY;
        private int[] framesAtZero;

        @Override
        protected String name() {
            return "npc_sprites_in_zone";
        }

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (watchingLoad) {
                slowestWhileLoading = Math.max(slowestWhileLoading, game.getLastFrameMillis());
                framesWhileLoading++;
            }
        }

        @Override
        protected void script() {
            frameCriterion = "AC7";
            // Eight walks to an NPC and back take longer than the usual safety stop.
            FrameCapture.allowFrames(5000);
            Npc nessa = new Npc(TOWN_NPCS[0][0], tarkleigh.getFeetX() - SPACING, tarkleigh.getFeetY());
            Npc bestel = new Npc(TOWN_NPCS[2][0], tarkleigh.getFeetX() + SPACING, tarkleigh.getFeetY());
            row.add(nessa);
            row.add(tarkleigh);
            row.add(bestel);
            then(1, () -> {
                FrameCapture.note("npc_sprites_in_zone: Tarkleigh was loaded with the zone (ZoneScene.load, on the "
                        + "scene-loader thread); his sheet in use = " + !tarkleigh.usesPlaceholder());
                // As the zone does: the sheets are read off the game thread.
                watchingLoad = true;
                long start = System.nanoTime();
                loader = new Thread(() -> {
                    nessa.load();
                    bestel.load();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "npc_sprites_in_zone: AC7 Nessa's and Bestel's sheets loaded on a background thread in %.1f ms",
                            (System.nanoTime() - start) / 1e6));
                }, "npc-sheets");
                loader.start();
            });
            then(240, () -> {
            });
            then(1, () -> {
                try {
                    loader.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                watchingLoad = false;
                FrameCapture.note(String.format(java.util.Locale.ROOT,
                        "npc_sprites_in_zone: AC7 while the two sheets loaded: %d frames, slowest game frame %.2f ms "
                                + "(under 50: %b)", framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                zone.getNpcs().add(nessa);
                zone.getNpcs().add(bestel);
                for (Npc npc : row) {
                    FrameCapture.note("npc_sprites_in_zone: " + describeNpc(npc) + " on open ground = "
                            + zone.isOpenGround(npc.getFeetX(), npc.getFeetY()));
                }
                standAt(tarkleigh, 250, new double[]{90, 80, 100, 70, 110, 60, 120});
                player.face(Engine.Facing.UP);
                startX = player.getFeetX();
                startY = player.getFeetY();
                StandingMonster drowned = new StandingMonster(bestel.getFeetX() + SPACING, bestel.getFeetY(), 7);
                zone.prepare(drowned);
                drowned.face(Engine.Facing.DOWN);
                zone.getInstance().addMonsterNow(drowned);
                placeMouse(new java.awt.Point(160, 900));
                FrameCapture.note("npc_sprites_in_zone: player (the Marauder) at " + playerPlace() + ", "
                        + distance(tarkleigh) + " px below Tarkleigh, facing UP; a standing Drowned at ("
                        + Math.round(drowned.getFeetX()) + ", " + Math.round(drowned.getFeetY()) + "), right of Bestel");
            });
            then(1, () -> {
                framesAtZero = new int[row.size()];
                for (int i = 0; i < row.size(); i++) {
                    framesAtZero[i] = row.get(i).getOwnSprite().getCurrentFrame();
                }
            });
            then(30, () -> {
            });
            then(1, () -> {
                for (int i = 0; i < row.size(); i++) {
                    Npc npc = row.get(i);
                    int now = npc.getOwnSprite().getCurrentFrame();
                    FrameCapture.note("npc_sprites_in_zone: AC5 " + npc.getName() + " idle frame at update 0 = "
                            + framesAtZero[i] + ", at update 30 = " + now + " (of " + npc.getOwnSprite().getFrameCount()
                            + ", " + npc.getOwnSprite().getUpdatesPerFrame() + " updates each): different = "
                            + (now != framesAtZero[i]));
                }
            });
            then(1, () -> {
                FrameCapture.request("npc_sprites_in_zone");
                int marauder = downRowHeight(MARAUDER_IDLE);
                for (Npc npc : row) {
                    java.awt.Rectangle label = npc.labelBounds();
                    int headTop = (int) Math.round(npc.getFeetY()) - npc.getHeadHeight();
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "npc_sprites_in_zone: AC4/AC5 %s: opaque height %d px = %.3f x the Marauder's %d; own sheet "
                                    + "(no brown placeholder tint) = %b; label \"%s\" from y %d to %d, head top at y %d: label "
                                    + "clear of the head = %b",
                            npc.getName(), npc.getHeadHeight(), npc.getHeadHeight() / (double) marauder, marauder,
                            !npc.usesPlaceholder(), npc.getName(), label.y, label.y + label.height, headTop,
                            label.y + label.height <= headTop));
                }
            });
            measureFrames("three NPCs, the player and a Drowned on screen");
            for (Npc npc : row) {
                clickAndTalk(npc, "head", () -> new java.awt.Point(zone.getCamera().toScreenX(npc.getFeetX()),
                        zone.getCamera().toScreenY(npc.getFeetY() - npc.getHeadHeight() + 4)));
                clickAndTalk(npc, "feet", () -> new java.awt.Point(zone.getCamera().toScreenX(npc.getFeetX()),
                        zone.getCamera().toScreenY(npc.getFeetY() - 2)));
            }
            // The click area's sides follow the drawn figure: points at knee height 3 px inside
            // the widest reach of the loop, left and right of the feet.
            then(1, () -> {
                for (Npc npc : row) {
                    java.awt.Point left = edge(npc, true);
                    java.awt.Point right = edge(npc, false);
                    FrameCapture.note(String.format(java.util.Locale.ROOT,
                            "npc_sprites_in_zone: AC6 %s reaches %.0f px left and %.0f px right of the feet (widest frame "
                                    + "of the loop; the placeholder's box was 34 px each side): knee-height edge points "
                                    + "(%d, %d) on this NPC = %b, (%d, %d) on this NPC = %b",
                            npc.getName(), npc.getReachLeft(), npc.getReachRight(), left.x, left.y,
                            zone.npcAt(left.x, left.y) == npc, right.x, right.y, zone.npcAt(right.x, right.y) == npc));
                }
            });
            clickAndTalk(tarkleigh, "left edge at knee height", () -> edge(tarkleigh, true));
            clickAndTalk(bestel, "right edge at knee height", () -> edge(bestel, false));
            then(1, () -> {
                for (Npc npc : row) {
                    int x = zone.getCamera().toScreenX(npc.getFeetX());
                    int y = zone.getCamera().toScreenY(npc.getFeetY() + 150);
                    FrameCapture.note("npc_sprites_in_zone: AC6 " + npc.getName() + ": point 150 px below the feet ("
                            + x + ", " + y + ") is on no NPC = " + (zone.npcAt(x, y) == null));
                }
            });
            click(() -> new java.awt.Point(zone.getCamera().toScreenX(tarkleigh.getFeetX()),
                    zone.getCamera().toScreenY(tarkleigh.getFeetY() + 150)));
            then(90, () -> {
            });
            then(1, () -> {
                FrameCapture.note("npc_sprites_in_zone: AC6 click 150 px below Tarkleigh's feet: hit = "
                        + (talk.isOpen() || zone.getTalkTarget() != null) + " (talk window open = " + talk.isOpen()
                        + ", walking to an NPC = " + (zone.getTalkTarget() != null) + ")");
                FrameCapture.note("npc_sprites_in_zone: AC6 exile uses placeholder = " + exile.usesPlaceholder()
                        + ", lying = " + exile.isLying());
            });
        }

        // A screen point at knee height (a quarter of the way up), 3 px inside the NPC's
        // reach on one side.
        private java.awt.Point edge(Npc npc, boolean left) {
            double x = left ? npc.getFeetX() - npc.getReachLeft() + 3 : npc.getFeetX() + npc.getReachRight() - 3;
            return new java.awt.Point(zone.getCamera().toScreenX(x),
                    zone.getCamera().toScreenY(npc.getFeetY() - npc.getHeadHeight() / 4.0));
        }

        // A real click on a point of the NPC: the player walks up and the talk window opens
        // for that NPC; then it is closed and the player put back.
        private void clickAndTalk(Npc npc, String part, java.util.function.Supplier<java.awt.Point> at) {
            then(1, () -> {
                java.awt.Point point = at.get();
                FrameCapture.note("npc_sprites_in_zone: AC6 " + npc.getName() + " " + part + " at (" + point.x + ", "
                        + point.y + "): under the mouse = " + (zone.npcAt(point.x, point.y) == npc));
            });
            click(at);
            then(150, () -> {
            });
            then(1, () -> {
                FrameCapture.note("npc_sprites_in_zone: AC6 click on " + npc.getName() + "'s " + part + ": hit = "
                        + (talk.isOpen() && talk.getNpc() == npc) + " (talk window open = " + talk.isOpen() + " for "
                        + (talk.getNpc() == null ? "nobody" : talk.getNpc().getName()) + ")");
                talk.close();
                placePlayer(startX, startY);
                player.face(Engine.Facing.UP);
            });
        }
    }
}
