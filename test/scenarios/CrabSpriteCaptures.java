package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.Creature;
import Exile.actors.Npc;
import Engine.Facing;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;
import static scenarios.Spec034TownNpcSprites.pngSize;

// The capture scenarios shared by the crabs of The Coast (specs 129, 130 and 132): crabs rendered
// by the same pipeline, their sheets measured side by side and shown in the Twilight Strand. Each
// spec gives its crabs, their places and limits as a Lineup.
final class CrabSpriteCaptures {
    private CrabSpriteCaptures() {
    }

    // The five sheets of each small crab (specs 129, 130): file name, the clip of the .act it was
    // rendered from, the fewest frames AC2 allows, and the make_sprites.py --step it was rendered
    // with.
    static final String[][] SHEETS = {
            {"idle", "idle_01 (Idle)", "1", "3"},
            {"walk", "run_01 (Run)", "6", "3"},
            {"attack", "attack_01 (Melee)", "6", "3"},
            {"flinch", "flinch_01 (TakeHit)", "3", "3"},
            {"death", "death_01 (Death)", "6", "3"},
    };

    // The project's scale (TODO R1): make_sprites.py's pixels per metre at ModelSizeMultiplier 100.
    static final double PIXELS_PER_METRE = 80;

    // Where the game files the sheets were made from were extracted (outside the repo, on the
    // machine that made the sheets): the facings scenarios read them back for AC1 and AC3. Set
    // -Dexile.poeExtract=<folder> when the extraction folder is somewhere else.
    static final String ROOT_PROPERTY = "exile.poeExtract";
    private static final String DEFAULT_ROOT = "C:/Projects/poe-extract";

    static String extractRoot() {
        return System.getProperty(ROOT_PROPERTY, DEFAULT_ROOT);
    }

    static String extractRootSource() {
        return System.getProperty(ROOT_PROPERTY) == null ? "the default (" + ROOT_PROPERTY + " not set)"
                : "the system property " + ROOT_PROPERTY;
    }

    // One crab: where its sheets are and the game files they were made from. modelSize is the
    // row's ModelSizeMultiplier and pixelsPerMetre the make_sprites.py scale it was rendered at;
    // extract is its folder under the extract root; clips is its table in the shape of SHEETS;
    // clipMillis are the .amd's animation_time for those clips, in order; greyLimit is AC3's
    // largest near white/grey/black share per figure; widest is AC4's range for the widest walk
    // frame (px).
    record Crab(String name, String sheets, String row, int modelSize, double pixelsPerMetre, String extract,
                String[][] clips, String ao, String act, String sm, String smd, String ast, String material,
                String texture, int[] clipMillis, double greyLimit, double[] widest) {
        // A small crab of specs 129 and 130: ModelSizeMultiplier 100, the default sheets.
        Crab(String name, String sheets, String row, String ao, String act, String sm, String smd, String ast,
             String material, String texture, int[] clipMillis, double greyLimit, double[] widest) {
            this(name, sheets, row, 100, PIXELS_PER_METRE, "out/m02_smallcrabs/", SHEETS, ao, act, sm, smd, ast,
                    material, texture, clipMillis, greyLimit, widest);
        }

        // A figure only drawn from its sheets (the Drowned next to a new monster): no game files
        // are read back for it.
        static Crab sheetsOnly(String name, String sheets, String row) {
            return new Crab(name, sheets, row, 100, PIXELS_PER_METRE, "", new String[0][], "", "", "", "", "", "", "",
                    new int[0], 1, new double[]{0, Double.MAX_VALUE});
        }

        // "Kelp" for the Kelp Crab, as the notes count them.
        String shortName() {
            return name.replace(" Crab", "");
        }

        // The folder its game files were extracted to.
        java.io.File dir() {
            return new java.io.File(extractRoot(), extract);
        }

        // A game path as the extracted copy (the tool writes lower-case paths).
        java.io.File extracted(String gamePath) {
            return new java.io.File(dir(), gamePath.toLowerCase(Locale.ROOT));
        }

        // The colour texture as dump-art wrote it (a PNG under tex/).
        java.io.File texturePng() {
            return new java.io.File(dir(), "tex/" + texture.replace(".dds", ".png").toLowerCase(Locale.ROOT));
        }
    }

    // One spec's crabs. crabs are the facings picture's rows, in order; places are each crab's
    // feet (dx, dy) from the player's in the zone; onceOnly is the one that plays attack and death
    // (AC6); heights are AC5's {min, max} against the Drowned per crab; secondWider adds AC4's "the
    // second crab's widest frame is greater" check; sizeRatios (or null) are AC4's expected size of
    // each crab over the first's (one mesh at several scales); ringY places each crab's ring of the
    // speed test below (or above) the player; clearMargin (or null) also keeps open sand, with no
    // weeds or driftwood drawn, that far {left, up, right, down} around each crab's feet.
    record Lineup(String prefix, Crab[] crabs, double[][] places, Crab onceOnly, double[][] heights,
                  boolean secondWider, double[] sizeRatios, double[] ringY, int[] clearMargin) {
        // Two crabs in a row right of the player (specs 129, 130); clearAround keeps the sand
        // clear from 60 px left of each crab to 150 px right of it (the far crab's death frames).
        static Lineup pair(String prefix, Crab first, Crab second, double firstX, double secondX, Crab onceOnly,
                           double heightMin, double heightMax, boolean secondWider, double firstRingY,
                           double secondRingY, boolean clearAround) {
            double[] heights = {heightMin, heightMax};
            return new Lineup(prefix, new Crab[]{first, second}, new double[][]{{firstX, 0}, {secondX, 0}}, onceOnly,
                    new double[][]{heights, heights}, secondWider, null, new double[]{firstRingY, secondRingY},
                    clearAround ? new int[]{60, 100, 150, 30} : null);
        }

        String facings() {
            return prefix + "_facings";
        }

        String inZone() {
            return prefix + "_in_zone";
        }

        String heightRange(int crab) {
            return plain(heights[crab][0]) + ".." + plain(heights[crab][1]);
        }

        // "the Kelp Crab and the Shore Crab", for the notes.
        String names() {
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < crabs.length; i++) {
                text.append(i == 0 ? "" : i == crabs.length - 1 ? " and " : ", ").append("the ").append(crabs[i].name());
            }
            return text.toString();
        }

        int sheetCount() {
            int count = 0;
            for (Crab crab : crabs) {
                count += crab.clips().length;
            }
            return count;
        }
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    // A game text file (UTF-16 with or without its byte order mark, or UTF-8), or null if missing.
    static String readText(java.io.File file) {
        try {
            byte[] bytes = java.nio.file.Files.readAllBytes(file.toPath());
            boolean bom = bytes.length >= 2 && (bytes[0] & 255) == 0xFF && (bytes[1] & 255) == 0xFE;
            boolean wide = bom || (bytes.length >= 2 && bytes[1] == 0);
            return new String(bytes, bom ? 2 : 0, bytes.length - (bom ? 2 : 0),
                    wide ? java.nio.charset.StandardCharsets.UTF_16LE : java.nio.charset.StandardCharsets.UTF_8);
        } catch (java.io.IOException e) {
            return null;
        }
    }

    static BufferedImage readImage(java.io.File file) {
        try {
            return file.isFile() ? javax.imageio.ImageIO.read(file) : null;
        } catch (java.io.IOException e) {
            return null;
        }
    }

    // Colour of the opaque pixels of an area: mean r, g, b, mean brightness ((r + g + b) / 3), the
    // share (%) with all three channels below 40, the share near white, grey or black by AC3's
    // rule, and the share (%) of the area's pixels counted. paintedOnly leaves out a texture's gutters between its painted islands: pure white (all
    // channels above 215, the small crabs' textures) or flat black (all channels 8 or below, the
    // Savage Crab's).
    static double[] colourStats(BufferedImage image, int x0, int y0, int width, int height, boolean paintedOnly) {
        double r = 0;
        double g = 0;
        double b = 0;
        int count = 0;
        int dark = 0;
        int grey = 0;
        for (int y = y0; y < y0 + height; y++) {
            for (int x = x0; x < x0 + width; x++) {
                int argb = image.getRGB(x, y);
                int red = (argb >> 16) & 255;
                int green = (argb >> 8) & 255;
                int blue = argb & 255;
                int low = Math.min(red, Math.min(green, blue));
                int high = Math.max(red, Math.max(green, blue));
                if ((argb >>> 24) < OPAQUE || (paintedOnly && (low > 215 || high <= 8))) {
                    continue;
                }
                r += red;
                g += green;
                b += blue;
                count++;
                dark += high < 40 ? 1 : 0;
                grey += high - low <= 12 && (high < 40 || low > 215) ? 1 : 0;
            }
        }
        double n = Math.max(1, count);
        return new double[]{r / n, g / n, b / n, (r + g + b) / (3 * n), 100.0 * dark / n, 100.0 * grey / n,
                100.0 * count / (width * height)};
    }
    private static final int OPAQUE = 128;

    // A colour texture with an alpha cut (the material's ForceAlphaTestWithShadow): mean r, g, b
    // and brightness of its painted pixels (alpha >= 128 and not all three channels 8 or below),
    // their count, and the count of pixels with alpha below 128 (not drawn).
    static double[] cutTextureStats(BufferedImage texture) {
        double r = 0;
        double g = 0;
        double b = 0;
        int painted = 0;
        int cut = 0;
        for (int y = 0; y < texture.getHeight(); y++) {
            for (int x = 0; x < texture.getWidth(); x++) {
                int argb = texture.getRGB(x, y);
                int red = (argb >> 16) & 255;
                int green = (argb >> 8) & 255;
                int blue = argb & 255;
                if ((argb >>> 24) < OPAQUE) {
                    cut++;
                    continue;
                }
                if (red <= 8 && green <= 8 && blue <= 8) {
                    continue;
                }
                r += red;
                g += green;
                b += blue;
                painted++;
            }
        }
        double n = Math.max(1, painted);
        return new double[]{r / n, g / n, b / n, (r + g + b) / (3 * n), painted, cut};
    }

    // Share (%) of an area's opaque pixels that are flat light grey (highest minus lowest channel
    // 10 or less, lowest 110 or more): a texture's gutter drawn where the alpha cut should hide it.
    static double flatGreyShare(BufferedImage image, int x0, int y0, int width, int height) {
        int opaque = 0;
        int grey = 0;
        for (int y = y0; y < y0 + height; y++) {
            for (int x = x0; x < x0 + width; x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) < OPAQUE) {
                    continue;
                }
                int red = (argb >> 16) & 255;
                int green = (argb >> 8) & 255;
                int blue = argb & 255;
                int low = Math.min(red, Math.min(green, blue));
                int high = Math.max(red, Math.max(green, blue));
                opaque++;
                grey += high - low <= 10 && low >= 110 ? 1 : 0;
            }
        }
        return opaque == 0 ? 0 : 100.0 * grey / opaque;
    }

    // One sheet read from the resources with its settings.
    record Sheet(BufferedImage image, Engine.SpriteSheet frames, int width, int height, int count,
                 int anchorX, int anchorY) {
        static Sheet load(Crab crab, String name) {
            String path = crab.sheets() + name;
            Properties settings = ActorSprite.loadSettings(path + ".properties");
            BufferedImage image = Engine.ImageLoader.load(path + ".png");
            int width = ActorSprite.number(settings, "frameWidth");
            int height = ActorSprite.number(settings, "frameHeight");
            return new Sheet(image, new Engine.SpriteSheet(image, width, height), width, height,
                    ActorSprite.number(settings, "frameCount"), ActorSprite.number(settings, "anchorX"),
                    ActorSprite.number(settings, "anchorY"));
        }

        FrameStats stats(int frame, Facing facing) {
            return frameStats(image, frame, facing.ordinal(), width, height);
        }

        // Opaque pixels (alpha >= 128) on a frame's outer rows and columns: more than 0 means the
        // frame cuts the body off.
        int edgeCount(int frame, Facing facing) {
            int left = frame * width;
            int top = facing.ordinal() * height;
            int count = 0;
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    boolean edge = x == 0 || y == 0 || x == width - 1 || y == height - 1;
                    count += edge && (image.getRGB(left + x, top + y) >>> 24) >= 128 ? 1 : 0;
                }
            }
            return count;
        }

        // The opaque boxes of the widest and of the tallest frame, over all facings.
        Rectangle[] widestAndTallest() {
            Rectangle wide = new Rectangle();
            Rectangle tall = new Rectangle();
            for (Facing facing : Facing.values()) {
                for (int frame = 0; frame < count; frame++) {
                    Rectangle box = stats(frame, facing).box();
                    wide = box.width > wide.width ? box : wide;
                    tall = box.height > tall.height ? box : tall;
                }
            }
            return new Rectangle[]{wide, tall};
        }
    }

    // What one frame's opaque pixels (alpha >= 128) are: their box inside the frame, how many,
    // and how many of them are near white, grey or black.
    record FrameStats(Rectangle box, int opaque, int grey) {
        double greyShare() {
            return opaque == 0 ? 1 : grey / (double) opaque;
        }
    }

    static FrameStats frameStats(BufferedImage image, int column, int row, int width, int height) {
        int left = width;
        int top = height;
        int right = -1;
        int bottom = -1;
        int opaque = 0;
        int grey = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int argb = image.getRGB(column * width + x, row * height + y);
                if ((argb >>> 24) < OPAQUE) {
                    continue;
                }
                opaque++;
                left = Math.min(left, x);
                right = Math.max(right, x);
                top = Math.min(top, y);
                bottom = Math.max(bottom, y);
                int r = (argb >> 16) & 255;
                int g = (argb >> 8) & 255;
                int b = argb & 255;
                int high = Math.max(r, Math.max(g, b));
                int low = Math.min(r, Math.min(g, b));
                if (high - low <= 12 && (high < 40 || low > 215)) {
                    grey++;
                }
            }
        }
        Rectangle box = right < 0 ? new Rectangle() : new Rectangle(left, top, right - left + 1, bottom - top + 1);
        return new FrameStats(box, opaque, grey);
    }

    // The box (world px) every frame of a sprite's sheet in one facing stays inside, drawn with
    // its feet at (feetX, feetY): no frame of the animation reaches outside it.
    static Rectangle sheetBox(ActorSprite sprite, Facing facing, double feetX, double feetY) {
        Rectangle union = null;
        for (int frame = 0; frame < sprite.getFrameCount(); frame++) {
            int[] rows = sprite.getOpaqueRows(facing, frame);
            int[] sides = sprite.getOpaqueSides(facing, frame);
            if (rows == null || sides == null) {
                continue;
            }
            Rectangle box = new Rectangle(sides[0], rows[0], sides[1] - sides[0] + 1, rows[1] - rows[0] + 1);
            union = union == null ? box : union.union(box);
        }
        if (union == null) {
            return new Rectangle();
        }
        union.translate((int) Math.round(feetX) - sprite.getAnchorX(), (int) Math.round(feetY) - sprite.getAnchorY());
        return union;
    }

    // One crab sheet drawn standing in a zone (not a monster: no life, no AI), sorted with the
    // characters by its feet.
    static class CrabFigure extends Engine.StaticActor {
        private final Crab crab;
        private final double feetX;
        private final double feetY;
        private final Facing facing;
        // The zone's ambient light, as the zone's monsters are tinted.
        private final Color light;
        private ActorSprite sprite;
        // The one frame drawn while held (-1: the sheet plays).
        private int held = -1;

        CrabFigure(Crab crab, String sheet, double feetX, double feetY, Facing facing, Color light) {
            this.crab = crab;
            this.feetX = feetX;
            this.feetY = feetY;
            this.facing = facing;
            this.light = light;
            moveTo((int) Math.round(feetX), (int) Math.round(feetY));
            show(sheet);
        }

        // Plays another of the crab's sheets from its first frame (the sheet is already loaded).
        void show(String sheet) {
            sprite = new ActorSprite(crab.sheets() + sheet, light);
            sprite.setFacing(facing);
            sprite.reset();
            held = -1;
        }

        // Shows only this frame of the sheet from now on (a pose picked by the caller).
        void hold(int frame) {
            held = frame;
        }

        // The frame drawn now.
        int getFrame() {
            return held >= 0 ? held : sprite.getCurrentFrame();
        }

        // How tall what is drawn now is (opaque rows, alpha >= 128), in px.
        int getShownHeight() {
            int[] rows = sprite.getOpaqueRows(facing, getFrame());
            return rows == null ? 0 : rows[1] - rows[0] + 1;
        }

        void update() {
            if (held < 0) {
                sprite.update();
            }
        }

        ActorSprite getSprite() {
            return sprite;
        }

        // The box every frame of the sheet stays in, or only the held frame's box.
        Rectangle getBox() {
            if (held < 0) {
                return sheetBox(sprite, facing, feetX, feetY);
            }
            int[] rows = sprite.getOpaqueRows(facing, held);
            int[] sides = sprite.getOpaqueSides(facing, held);
            if (rows == null || sides == null) {
                return new Rectangle();
            }
            return new Rectangle((int) Math.round(feetX) - sprite.getAnchorX() + sides[0],
                    (int) Math.round(feetY) - sprite.getAnchorY() + rows[0], sides[1] - sides[0] + 1, rows[1] - rows[0] + 1);
        }

        @Override
        public void draw(Engine.Canvas canvas) {
            if (held >= 0) {
                sprite.drawFrame(canvas, facing, held, (int) Math.round(feetX), (int) Math.round(feetY));
            } else {
                sprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
            }
        }

        @Override
        public int getDepth() {
            return (int) Math.round(feetY);
        }
    }

    // AC1-AC4: the source files, the sheets' settings, and the first walk frame of each crab
    // in each facing side by side at the game's scale on a dark background.
    static class Facings implements CaptureScenario {
        private static final int CELL_WIDTH = 150;
        private static final int HEADER = 40;
        private static final int ROW_LABEL = 30;
        private static final int ROW_GAP = 20;
        private static final int FOOTER = 36;
        private static final Color BACKGROUND = new Color(22, 22, 26);
        private static final Color GROUND = new Color(70, 70, 80);
        private final Lineup lineup;
        private final Crab[] crabs;
        private final String name;
        private boolean done;

        Facings(Lineup lineup) {
            this.lineup = lineup;
            this.crabs = lineup.crabs();
            this.name = lineup.facings();
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            FrameCapture.note(name + ": AC1 extract root " + extractRoot() + ", from " + extractRootSource());
            for (Crab crab : crabs) {
                noteSource(name, crab);
            }
            for (Crab crab : crabs) {
                for (String[] sheet : crab.clips()) {
                    noteSheet(name, crab, sheet);
                }
            }

            BufferedImage[] walks = new BufferedImage[crabs.length];
            Properties[] settings = new Properties[crabs.length];
            int rowHeight = 0;
            // Cells at least as wide as the widest frame, so long legs stay out of the next cell.
            int cellWidth = CELL_WIDTH;
            for (int i = 0; i < crabs.length; i++) {
                walks[i] = Engine.ImageLoader.load(crabs[i].sheets() + "walk.png");
                settings[i] = ActorSprite.loadSettings(crabs[i].sheets() + "walk.properties");
                rowHeight = Math.max(rowHeight, ActorSprite.number(settings[i], "frameHeight"));
                cellWidth = Math.max(cellWidth, ActorSprite.number(settings[i], "frameWidth") + 16);
            }
            int facings = Facing.values().length;
            BufferedImage picture = new BufferedImage(facings * cellWidth,
                    HEADER + crabs.length * (ROW_LABEL + rowHeight + ROW_GAP) + FOOTER, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, picture.getWidth(), picture.getHeight(), BACKGROUND);
            canvas.setFontSize(16);
            for (Facing facing : Facing.values()) {
                canvas.drawString(facing.ordinal() * cellWidth + 6, 26, facing.name(), Color.WHITE);
            }
            int rowTop = HEADER;
            for (int i = 0; i < crabs.length; i++) {
                Crab crab = crabs[i];
                int width = ActorSprite.number(settings[i], "frameWidth");
                int height = ActorSprite.number(settings[i], "frameHeight");
                int anchorX = ActorSprite.number(settings[i], "anchorX");
                int anchorY = ActorSprite.number(settings[i], "anchorY");
                Engine.SpriteSheet sheet = new Engine.SpriteSheet(walks[i], width, height);
                canvas.drawString(6, rowTop + 20, crab.name() + " (walk, frame 0)", Color.LIGHT_GRAY);
                int frameTop = rowTop + ROW_LABEL + (rowHeight - height);
                int feetY = frameTop + anchorY;
                for (Facing facing : Facing.values()) {
                    int left = facing.ordinal() * cellWidth;
                    canvas.drawRectangle(left + 8, feetY, cellWidth - 16, 1, GROUND);
                    sheet.draw(canvas, 0, facing.ordinal(), left + cellWidth / 2 - anchorX, frameTop);
                    FrameStats stats = frameStats(walks[i], 0, facing.ordinal(), width, height);
                    Rectangle box = stats.box();
                    boolean anchorInside = anchorX >= box.x && anchorX < box.x + box.width
                            && anchorY >= box.y && anchorY < box.y + box.height;
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC3 %s %s walk frame 0: %d opaque px, %d near white/grey/black "
                                    + "= %.1f %% (<= %.0f %%: %b); opaque box x %d..%d y %d..%d in the frame, anchor (%d, %d) "
                                    + "inside it: %b",
                            name, crab.name(), facing.name(), stats.opaque(), stats.grey(), 100 * stats.greyShare(),
                            100 * crab.greyLimit(), stats.greyShare() <= crab.greyLimit(), box.x, box.x + box.width - 1, box.y, box.y + box.height - 1,
                            anchorX, anchorY, anchorInside));
                }
                rowTop += ROW_LABEL + rowHeight + ROW_GAP;
            }
            canvas.drawString(6, picture.getHeight() - 12, "First walk frame in each facing at the game's scale "
                    + "(" + scales() + " px per metre, 1:1); grey line = the feet", Color.GRAY);
            graphics.dispose();
            FrameCapture.save(name, picture);
            StringBuilder rows = new StringBuilder();
            for (int i = 0; i < crabs.length; i++) {
                rows.append(i == 0 ? "" : ", ").append("row ").append(i + 1).append(" the ").append(crabs[i].name());
            }
            FrameCapture.note(name + ": shot " + name + ".png: " + rows
                    + "; columns in Facing order (DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, DOWN_RIGHT)");
            noteShape(walks, settings);
            noteColour(walks, settings);
        }

        // "80" or "48 / 64 / 88": the scales the rows were rendered at.
        private String scales() {
            List<String> scales = new ArrayList<>();
            for (Crab crab : crabs) {
                String scale = plain(crab.pixelsPerMetre());
                if (!scales.contains(scale)) {
                    scales.add(scale);
                }
            }
            return String.join(" / ", scales);
        }

        // AC3 evidence: how dark each crab's own colour texture is, against the walk frames rendered
        // from it, so a dark sprite can be told apart from a darkening render.
        private void noteColour(BufferedImage[] walks, Properties[] settings) {
            double[] ratio = new double[crabs.length];
            for (int i = 0; i < crabs.length; i++) {
                Crab crab = crabs[i];
                BufferedImage texture = readImage(crab.texturePng());
                if (texture == null) {
                    FrameCapture.note(name + ": AC3 colour " + crab.name() + ": texture not found: "
                            + crab.texturePng());
                    return;
                }
                // The texture's white or black gutters between its painted islands are left out.
                double[] painted = colourStats(texture, 0, 0, texture.getWidth(), texture.getHeight(), true);
                int width = ActorSprite.number(settings[i], "frameWidth");
                double[] drawn = colourStats(walks[i], 0, 0, width, walks[i].getHeight(), false);
                ratio[i] = drawn[3] / painted[3];
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC3 colour %s: texture %s %d x %d (painted pixels: %.1f %% of it, white gutters (all "
                                + "channels above 215) and flat black ones (all 8 or below) left out): "
                                + "mean r,g,b %.0f,%.0f,%.0f, mean brightness %.1f, all channels below 40: %.1f %%, near "
                                + "white/grey/black by the AC3 rule: %.1f %%; walk frame 0 in the 8 facings (opaque "
                                + "pixels): mean r,g,b %.0f,%.0f,%.0f, brightness %.1f, all below 40: %.1f %%, AC3 rule: "
                                + "%.1f %%; render brightness / texture brightness %.2f",
                        name, crab.name(), crab.texture(), texture.getWidth(), texture.getHeight(), painted[6],
                        painted[0], painted[1], painted[2], painted[3], painted[4],
                        painted[5], drawn[0], drawn[1], drawn[2], drawn[3], drawn[4], drawn[5], ratio[i]));
            }
            StringBuilder kept = new StringBuilder();
            for (int i = 0; i < crabs.length; i++) {
                kept.append(i == 0 ? "" : i == crabs.length - 1 ? " and " : ", ")
                        .append(String.format(Locale.ROOT, "%.2f for the %s", ratio[i], crabs[i].name()));
            }
            FrameCapture.note(name + ": AC3 colour: the render keeps " + kept
                    + " of the texture's brightness (same light for all)");
        }

        // AC4: the widest and the tallest walk frame of each crab over all facings and frames.
        private void noteShape(BufferedImage[] walks, Properties[] settings) {
            int[] widest = new int[crabs.length];
            int[] tallest = new int[crabs.length];
            for (int i = 0; i < crabs.length; i++) {
                int width = ActorSprite.number(settings[i], "frameWidth");
                int height = ActorSprite.number(settings[i], "frameHeight");
                int count = ActorSprite.number(settings[i], "frameCount");
                Rectangle wide = new Rectangle();
                Rectangle tall = new Rectangle();
                String wideAt = "";
                String tallAt = "";
                for (Facing facing : Facing.values()) {
                    for (int frame = 0; frame < count; frame++) {
                        Rectangle box = frameStats(walks[i], frame, facing.ordinal(), width, height).box();
                        if (box.width > wide.width) {
                            wide = box;
                            wideAt = facing.name() + " frame " + frame;
                        }
                        if (box.height > tall.height) {
                            tall = box;
                            tallAt = facing.name() + " frame " + frame;
                        }
                    }
                }
                widest[i] = wide.width;
                tallest[i] = tall.height;
                double[] limits = crabs[i].widest();
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 %s walk: widest frame %s %d x %d px (%.1f..%.1f: %b); tallest "
                                + "frame %s %d x %d px",
                        name, crabs[i].name(), wideAt, wide.width, wide.height, limits[0], limits[1],
                        wide.width >= limits[0] && wide.width <= limits[1], tallAt, tall.width, tall.height));
            }
            if (lineup.sizeRatios() != null) {
                noteRatios(widest, tallest);
            } else if (lineup.secondWider()) {
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 widest walk frame: %s %d px, %s %d px; the %s's is greater: %b", name,
                        crabs[1].name(), widest[1], crabs[0].name(), widest[0], crabs[1].name(), widest[1] > widest[0]));
            } else {
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 widest walk frame side by side: %s %d px, %s %d px", name,
                        crabs[0].name(), widest[0], crabs[1].name(), widest[1]));
            }
        }

        // AC4 for one mesh at several scales: each crab's widest width and tallest height over the
        // first crab's, against the ratio of their scales (within 10 %).
        private void noteRatios(int[] widest, int[] tallest) {
            for (int i = 1; i < crabs.length; i++) {
                double expected = lineup.sizeRatios()[i];
                double width = widest[i] / (double) widest[0];
                double height = tallest[i] / (double) tallest[0];
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 %s / %s: widest width %d / %d = %.3f, tallest height %d / %d = %.3f; "
                                + "expected %.3f +-10 %% (%.3f..%.3f): width %b, height %b",
                        name, crabs[i].name(), crabs[0].name(), widest[i], widest[0], width, tallest[i], tallest[0],
                        height, expected, expected * 0.9, expected * 1.1, Math.abs(width / expected - 1) <= 0.1,
                        Math.abs(height / expected - 1) <= 0.1));
            }
        }
    }

    // AC1: the paths and clip lengths read back from the files extracted from the game.
    static void checkFiles(String name, Crab crab) {
        String ao = readText(crab.extracted(crab.ao()));
        String act = readText(crab.extracted(crab.act()));
        String sm = readText(crab.extracted(crab.sm()));
        String material = readText(crab.extracted(crab.material()));
        // rig.ast -> rig.amd, in the letter case the .ao writes (Rig.ast for the Cannibal).
        String amd = crab.ast().substring(0, crab.ast().length() - ".ast".length()) + ".amd";
        String amdJson = readText(new java.io.File(crab.dir(), "json/" + amd.toLowerCase(Locale.ROOT) + ".json"));
        boolean textureExtracted = crab.extracted(crab.texture()).isFile() || crab.texturePng().isFile();
        if (ao == null || act == null || sm == null || material == null || amdJson == null) {
            FrameCapture.note(name + ": AC1 " + crab.name() + ": the extracted files are not in "
                    + crab.dir() + "; the paths above are the spec's, not read back");
            return;
        }
        boolean aoNames = ao.contains("metadata = \"" + amd + "\"") && ao.contains("skeleton = \"" + crab.ast() + "\"")
                && ao.contains("skin = \"" + crab.sm() + "\"");
        boolean noScale = !java.util.regex.Pattern.compile("(?im)^\\s*scale\\b").matcher(ao).find();
        // The game writes these paths in varying letter case (CRAB-Nimble / Crab-Nimble).
        String smLower = sm.toLowerCase(Locale.ROOT);
        boolean smNames = smLower.contains(crab.smd().toLowerCase(Locale.ROOT))
                && smLower.contains(crab.material().toLowerCase(Locale.ROOT));
        boolean materialNames = material.toLowerCase(Locale.ROOT).contains(crab.texture().toLowerCase(Locale.ROOT));
        StringBuilder clips = new StringBuilder();
        boolean clipsMatch = true;
        String[][] table = crab.clips();
        for (int i = 0; i < table.length; i++) {
            String clip = table[i][1].substring(0, table[i][1].indexOf(' '));
            String state = table[i][1].substring(table[i][1].indexOf('(') + 1, table[i][1].indexOf(')'));
            // The clip the state plays first ("death, death1, death2": death).
            boolean inAct = java.util.regex.Pattern.compile("(?m)^\\s*" + state + "\\s*=\\s*\"" + clip + "[\",]")
                    .matcher(act).find();
            java.util.regex.Matcher time = java.util.regex.Pattern.compile("\"name\":\"" + clip
                    + "\",\"animation_type\":\"(\\w+)\",\"animation_time\":(\\d+)").matcher(amdJson);
            int millis = time.find() ? Integer.parseInt(time.group(2)) : -1;
            clipsMatch &= inAct && millis == crab.clipMillis()[i];
            clips.append(i == 0 ? "" : ", ").append(clip).append(" (.act ").append(state).append(": ").append(inAct)
                    .append(", .amd ").append(millis).append(" ms ").append(millis < 0 ? "?" : time.group(1))
                    .append(')');
        }
        FrameCapture.note(String.format(Locale.ROOT,
                "%s: AC1 %s read back from %s: .ao names this .amd, skeleton and .sm: %b; no "
                        + "scale line in the .ao: %b; .sm names the .smd and material: %b; .mat names the colour "
                        + "texture: %b; colour texture extracted: %b; clips %s; all clips as used: %b",
                name, crab.name(), crab.dir(), aoNames, noScale, smNames, materialNames, textureExtracted, clips,
                clipsMatch));
    }

    // AC1: the files read back, then the row, the paths and each sheet's clip, length and --step.
    static void noteSource(String name, Crab crab) {
        checkFiles(name, crab);
        StringBuilder clips = new StringBuilder();
        String[][] table = crab.clips();
        for (int i = 0; i < table.length; i++) {
            clips.append(i == 0 ? "" : ", ").append(table[i][0]).append(" = ").append(table[i][1]).append(' ')
                    .append(crab.clipMillis()[i]).append(" ms --step ").append(table[i][3]);
        }
        // ModelSizeMultiplier is a percentage of the model's size, so the sheets were rendered
        // at that share of the project's 80 px per metre.
        double wanted = PIXELS_PER_METRE * crab.modelSize() / 100;
        FrameCapture.note(String.format(Locale.ROOT,
                "%s: AC1 %s: row %s, ModelSizeMultiplier %d; .ao %s, .act %s; mesh %s -> %s; "
                        + "skeleton %s; material %s -> texture %s; no scale in the .ao; clips (.amd length, "
                        + "make_sprites.py step): %s; --pixels-per-metre %.1f (80 x %d / 100 = %s within 0.5: %b)",
                name, crab.name(), crab.row(), crab.modelSize(), crab.ao(), crab.act(), crab.sm(), crab.smd(),
                crab.ast(), crab.material(), crab.texture(), clips, crab.pixelsPerMetre(), crab.modelSize(),
                plain(wanted), Math.abs(crab.pixelsPerMetre() - wanted) <= 0.5));
    }

    // Whether a clip table row's sheet loops: its sixth column ("loop" or "once") when it has one,
    // else idle and walk loop and the others play once.
    static boolean loops(String[] sheet) {
        return sheet.length > 5 ? sheet[5].equals("loop") : sheet[0].equals("idle") || sheet[0].equals("walk");
    }

    // AC2: one sheet's settings and PNG size. A clip table row may give a fifth column, the most
    // frames allowed, and a sixth, whether it loops (loops).
    static void noteSheet(String name, Crab crab, String[] sheet) {
        String path = crab.sheets() + sheet[0];
        Properties settings = ActorSprite.loadSettings(path + ".properties");
        int width = ActorSprite.number(settings, "frameWidth");
        int height = ActorSprite.number(settings, "frameHeight");
        int count = ActorSprite.number(settings, "frameCount");
        boolean looping = Boolean.parseBoolean(settings.getProperty("looping"));
        boolean loopWanted = loops(sheet);
        java.awt.Dimension png = pngSize(path + ".png");
        String range = sheet.length > 4 ? sheet[2] + ".." + sheet[4] : ">= " + sheet[2];
        boolean inRange = count >= Integer.parseInt(sheet[2]) && (sheet.length <= 4 || count <= Integer.parseInt(sheet[4]));
        FrameCapture.note(String.format(Locale.ROOT,
                "%s: AC2 %s %s (%s.png + .properties, clip %s): frame %d x %d, frameCount %d "
                        + "(%s: %b), updatesPerFrame %d, looping %b (as wanted: %b), PNG %d x %d (height = 8 x "
                        + "frameHeight: %b), anchor (%d, %d)",
                name, crab.name(), sheet[0], path, sheet[1], width, height, count, range, inRange,
                ActorSprite.number(settings, "updatesPerFrame"), looping, looping == loopWanted, png.width,
                png.height, png.height == 8 * height, ActorSprite.number(settings, "anchorX"),
                ActorSprite.number(settings, "anchorY")));
    }

    // Open ground for a row of figures around the player: places are each figure's feet (dx, dy)
    // from the player's; clearMargin (or null) also keeps open sand, with no weeds or driftwood
    // drawn, that far {left, up, right, down} around each figure's feet.
    static final class OpenSand {
        private final Exile.world.ZoneScene zone;
        private final double[][] places;
        private final int[] clearMargin;
        // Also keeps the player's own spot clear that far {left, up, right, down} around his feet
        // (null: not checked).
        private final int[] playerMargin;
        // The figure placed nearest the player (the NPCs must stay away from it).
        private final double[] nearest;
        // Why near turned spots down, for its error message.
        private int nearNpc;
        private int notWalkable;
        private int notClear;

        OpenSand(Exile.world.ZoneScene zone, double[][] places, int[] clearMargin) {
            this(zone, places, clearMargin, null);
        }

        OpenSand(Exile.world.ZoneScene zone, double[][] places, int[] clearMargin, int[] playerMargin) {
            this.zone = zone;
            this.places = places;
            this.clearMargin = clearMargin;
            this.playerMargin = playerMargin;
            double[] near = places[0];
            for (double[] place : places) {
                if (Math.hypot(place[0], place[1]) < Math.hypot(near[0], near[1])) {
                    near = place;
                }
            }
            nearest = near;
        }

        // The nearest open spot for the player around (x0, y0), away from the NPCs (their labels
        // would cover the row).
        double[] near(double x0, double y0) {
            for (int radius = 0; radius <= 4000; radius += 40) {
                int steps = Math.max(1, radius / 10);
                for (int step = 0; step < steps; step++) {
                    double angle = 2 * Math.PI * step / steps;
                    double x = x0 + Math.cos(angle) * radius;
                    double y = y0 + Math.sin(angle) * radius;
                    if (isOpen(x, y)) {
                        return new double[]{x, y};
                    }
                }
            }
            throw new IllegalStateException("No open ground for the row (spots too near an NPC: " + nearNpc
                    + ", not walkable: " + notWalkable + ", not clear of decorations: " + notClear + ")");
        }

        boolean isOpen(double x, double y) {
            for (Npc npc : zone.getNpcs()) {
                if (Math.hypot(npc.getFeetX() - (x + nearest[0]), npc.getFeetY() - (y + nearest[1])) < 500) {
                    nearNpc++;
                    return false;
                }
            }
            // Walkable along the line from the player to each figure, 40 px either side of it, from
            // 40 px behind the player to 60 px past the figure.
            for (double[] place : places) {
                double length = Math.hypot(place[0], place[1]);
                double alongX = place[0] / length;
                double alongY = place[1] / length;
                for (double along = -40; along <= length + 60; along += 20) {
                    for (double side = -40; side <= 40; side += 40) {
                        if (!zone.isOpenGround(x + alongX * along - alongY * side, y + alongY * along + alongX * side)) {
                            notWalkable++;
                            return false;
                        }
                    }
                }
            }
            if (clearMargin == null) {
                return true;
            }
            if (playerMargin != null && !clearAround(x, y, playerMargin)) {
                notClear++;
                return false;
            }
            for (double[] place : places) {
                if (!clearAround(x + place[0], y + place[1], clearMargin)) {
                    notClear++;
                    return false;
                }
            }
            return true;
        }

        // Open sand and no decoration drawn where a figure stands and plays its sheets (margin
        // {left, up, right, down} around its feet: a death's frames reach about 150 px right of them).
        private boolean clearAround(double x, double y, int[] margin) {
            Rectangle area = new Rectangle((int) (x - margin[0]), (int) (y - margin[1]), margin[0] + margin[2],
                    margin[1] + margin[3]);
            for (int px = area.x; px <= area.x + area.width; px += 20) {
                for (int py = area.y; py <= area.y + area.height; py += 30) {
                    if (!zone.isOpenGround(px, py)) {
                        return false;
                    }
                }
            }
            for (Exile.world.Decoration decoration
                    : Exile.world.ZoneObjects.load(zone.getInstance().getMap()).all()) {
                if (!decoration.getBounds().intersects(area)) {
                    continue;
                }
                for (int px = area.x; px <= area.x + area.width; px += 30) {
                    for (int py = area.y; py <= area.y + area.height; py += 30) {
                        if (decoration.isDrawnNear(px, py, 20)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }
    }

    // Watches a figure play a once-only sheet: the frame it shows at the start, the middle (update
    // duration / 2) and the end (update duration - 1), and 30 updates after the end.
    static final class OnceWatch {
        private CrabFigure figure;
        // Updates played since the switch (-1: not watching).
        private int played = -1;
        private int[] seen;

        // Switches the figure to the sheet (already loaded) and starts watching; returns how long
        // the switch took on the game thread (ms).
        double start(CrabFigure figure, String sheet) {
            long start = System.nanoTime();
            figure.show(sheet);
            double millis = (System.nanoTime() - start) / 1e6;
            this.figure = figure;
            seen = new int[]{figure.getSprite().getCurrentFrame(), -1, -1, -1};
            played = 0;
            return millis;
        }

        // Once per update, after the figure's own update.
        void update() {
            if (played < 0) {
                return;
            }
            played++;
            int duration = figure.getSprite().getDuration();
            int frame = figure.getSprite().getCurrentFrame();
            if (played == duration / 2) {
                seen[1] = frame;
            } else if (played == duration - 1) {
                seen[2] = frame;
            } else if (played == duration - 1 + 30) {
                seen[3] = frame;
            }
        }

        // Stops watching: "<sheet> (n frames x u updates = d updates): frame at the start ...",
        // with the checks (start 0, end = frameCount - 1, middle between, stays on the last).
        String stop(String sheet) {
            played = -1;
            ActorSprite sprite = figure.getSprite();
            int duration = sprite.getDuration();
            int last = sprite.getFrameCount() - 1;
            return String.format(Locale.ROOT,
                    "%s (%d frames x %d updates = %d updates): frame at the start %d, at the middle (update %d) %d, at "
                            + "the end (update %d) %d, 30 updates after the end %d; start 0: %b, end = frameCount - 1 "
                            + "(%d): %b, middle between: %b, stays on the last frame: %b",
                    sheet, sprite.getFrameCount(), sprite.getUpdatesPerFrame(), duration, seen[0], duration / 2,
                    seen[1], duration - 1, seen[2], seen[3], seen[0] == 0, last, seen[2] == last,
                    seen[0] < seen[1] && seen[1] < seen[2], seen[3] == last);
        }
    }

    // AC5-AC7 in the Twilight Strand: the Marauder, a standing Drowned and one crab of each kind
    // around the player; eight crabs of each kind for 300 updates of frame times; then one crab's
    // attack and death.
    static class InZone extends CurrencyScript {
        private static final double DROWNED_X = 110;
        private final Lineup lineup;
        private final String name;
        private final List<CrabFigure> ring = new ArrayList<>();
        // One figure per crab of the lineup, in its order (null until placed).
        private CrabFigure[] row;
        // The lineup's crab that plays its once-only sheets.
        private CrabFigure actor;
        private StandingMonster drowned;
        private Color light;
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private List<Double> measuring;
        // Opaque pixels of the acting crab's first walk frame and last death frame, facing LEFT.
        private int walkOpaque;
        private int deathOpaque;
        // The once-only sheet being played by the acting crab.
        private final OnceWatch watch = new OnceWatch();

        InZone(Lineup lineup) {
            this.lineup = lineup;
            this.name = lineup.inZone();
        }

        @Override
        protected void setUp() {
            panel.close();
            FrameCapture.allowFrames(3000);
            FrameCapture.note(name + ": zone " + zone.getInstance().getArea().getName() + " ("
                    + zone.getInstance().getArea().getId() + ")");
            light = zone.getInstance().getMap().getAmbient();
            // The sheets are read off the game thread, as a zone loads its monsters.
            then(1, () -> {
                watchingLoad = true;
                loader = new Thread(this::loadSheets, "crab-sheets");
                loader.start();
            });
            then(120, () -> {
            });
            then(1, () -> {
                try {
                    loader.join();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                }
                watchingLoad = false;
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC7 while the %d sheets loaded: %d frames, slowest game frame %.2f "
                                + "ms (under 50: %b)", name, lineup.sheetCount(), framesWhileLoading, slowestWhileLoading,
                        slowestWhileLoading < 50));
                placeRow();
            });
            then(30, () -> {
            });
            then(1, () -> {
                FrameCapture.request(name);
                noteRow();
            });
            then(1, this::placeRing);
            then(1, () -> measuring = new ArrayList<>());
            then(300, () -> {
            });
            then(1, () -> {
                List<Double> frames = measuring;
                measuring = null;
                FrameCapture.note(frameTimeSummary(name + ": AC7 " + ringText() + ", the lineup's "
                        + lineup.crabs().length + ", a Drowned and the Marauder on screen", frames));
                FrameCapture.note(frameLimits(name + ": AC7", frames));
                for (CrabFigure figure : ring) {
                    zone.getFigures().remove(figure);
                }
                ring.clear();
            });
            playOnce("attack", false);
            playOnce("death", true);
        }

        private void loadSheets() {
            for (Crab crab : lineup.crabs()) {
                for (String[] sheet : crab.clips()) {
                    long start = System.nanoTime();
                    ActorSprite.preload(crab.sheets() + sheet[0], light);
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC7 %s %s sheet read (and tinted with the zone's light) on a "
                                    + "background thread in %.1f ms", name, crab.name(), sheet[0],
                            (System.nanoTime() - start) / 1e6));
                }
            }
            // AC6's pixel counts, from the plain sheets, also off the game thread.
            walkOpaque = opaqueOf(lineup.onceOnly().sheets() + "walk", 0);
            deathOpaque = opaqueOf(lineup.onceOnly().sheets() + "death", -1);
        }

        // Opaque pixels of one frame (-1: the last) of a sheet, facing LEFT.
        static int opaqueOf(String path, int frame) {
            return statsOf(path, frame).opaque();
        }

        // The opaque pixels of one frame (-1: the last) of a sheet, facing LEFT.
        static FrameStats statsOf(String path, int frame) {
            Properties settings = ActorSprite.loadSettings(path + ".properties");
            int count = ActorSprite.number(settings, "frameCount");
            return frameStats(Engine.ImageLoader.load(path + ".png"), frame < 0 ? count - 1 : frame,
                    Facing.LEFT.ordinal(), ActorSprite.number(settings, "frameWidth"),
                    ActorSprite.number(settings, "frameHeight"));
        }

        // Plays a once-only sheet on the acting crab; everyUpdate notes the frames shown.
        private void playOnce(String sheet, boolean shoot) {
            // A step runs first and its wait follows: the switch, the whole sheet and 30 more
            // updates, then the note.
            String crabName = lineup.onceOnly().name();
            Properties settings = ActorSprite.loadSettings(lineup.onceOnly().sheets() + sheet + ".properties");
            int duration = ActorSprite.number(settings, "frameCount") * ActorSprite.number(settings, "updatesPerFrame");
            then(duration + 32, () -> {
                double millis = watch.start(actor, sheet);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC7 switching the %s to its %s sheet on the game thread took "
                                + "%.2f ms (at most 50: %b)", name, crabName, sheet, millis, millis <= 50));
            });
            then(1, () -> {
                ActorSprite sprite = actor.getSprite();
                FrameCapture.note(name + ": AC6 " + crabName + " " + watch.stop(sheet));
                if (shoot) {
                    String shot = lineup.prefix() + "_death";
                    FrameCapture.request(shot);
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC6 shot %s.png on the death's last frame (%d): "
                                    + "%d opaque px against %d in the first walk frame facing LEFT = %.1f %% (at least "
                                    + "30 %%: %b)", name, shot, sprite.getCurrentFrame(), deathOpaque, walkOpaque,
                            100.0 * deathOpaque / walkOpaque, deathOpaque >= 0.3 * walkOpaque));
                }
            });
            then(1, () -> {
            });
        }

        @Override
        protected void everyUpdate() {
            if (watchingLoad) {
                slowestWhileLoading = Math.max(slowestWhileLoading, game.getLastFrameMillis());
                framesWhileLoading++;
            }
            if (measuring != null) {
                measuring.add(game.getLastFrameMillis());
            }
            if (row != null) {
                for (CrabFigure figure : row) {
                    figure.update();
                }
            }
            for (CrabFigure figure : ring) {
                figure.update();
            }
            watch.update();
        }

        // The player stopped facing right; a Drowned to his right and the crabs at their places
        // around him, the crabs facing LEFT, on open ground.
        private void placeRow() {
            OpenSand sand = new OpenSand(zone, lineup.places(), lineup.clearMargin());
            double[] place = sand.near(player.getFeetX(), player.getFeetY());
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Facing.RIGHT);
            drowned = new StandingMonster(place[0] + DROWNED_X, place[1], 7);
            zone.prepare(drowned);
            drowned.face(Facing.LEFT);
            zone.getInstance().addMonsterNow(drowned);
            Crab[] crabs = lineup.crabs();
            row = new CrabFigure[crabs.length];
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < crabs.length; i++) {
                double[] offset = lineup.places()[i];
                row[i] = new CrabFigure(crabs[i], "walk", place[0] + offset[0], place[1] + offset[1], Facing.LEFT, light);
                zone.getFigures().add(row[i]);
                if (crabs[i] == lineup.onceOnly()) {
                    actor = row[i];
                }
                double distance = Math.hypot(offset[0], offset[1]);
                text.append(String.format(Locale.ROOT, "; the %s at (%+.0f, %+.0f) from the player = %.0f px anchor "
                        + "to anchor (200..450: %b)", crabs[i].name(), offset[0], offset[1], distance,
                        distance >= 200 && distance <= 450));
            }
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: player (the Marauder) at (%.0f, %.0f) facing RIGHT; a standing Drowned "
                            + "%.0f px to the right facing LEFT%s (walk sheets, facing LEFT); all on open ground: %b",
                    name, place[0], place[1], DROWNED_X, text, sand.isOpen(place[0], place[1])));
        }

        // AC5: opaque heights of the frames shown, and the boxes every frame of each one stays in.
        private void noteRow() {
            int marauder = player.getShownHeight();
            int drownedHeight = drowned.getShownHeight();
            Crab[] crabs = lineup.crabs();
            StringBuilder heights = new StringBuilder();
            boolean growing = true;
            for (int i = 0; i < crabs.length; i++) {
                int height = row[i].getSprite().getShownHeight();
                double ratio = height / (double) drownedHeight;
                heights.append(String.format(Locale.ROOT, ", %s %d px = %.3f x the Drowned's (%s: %b)",
                        crabs[i].name(), height, ratio, lineup.heightRange(i),
                        ratio >= lineup.heights()[i][0] && ratio <= lineup.heights()[i][1]));
                growing &= i == 0 || height > row[i - 1].getSprite().getShownHeight();
            }
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC5 opaque heights of the frames shown (alpha >= 128): Marauder %d px, Drowned %d px%s",
                    name, marauder, drownedHeight, heights));
            if (lineup.sizeRatios() != null) {
                FrameCapture.note(name + ": AC5 each crab taller than the one before it (" + lineup.names()
                        + "): " + growing);
            }
            List<Rectangle> boxes = new ArrayList<>(List.of(creatureBox(player), creatureBox(drowned)));
            List<String> names = new ArrayList<>(List.of("Marauder", "Drowned"));
            for (int i = 0; i < crabs.length; i++) {
                boxes.add(row[i].getBox());
                names.add(crabs[i].name());
            }
            boolean overlap = false;
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < boxes.size(); i++) {
                text.append(i == 0 ? "" : "; ").append(names.get(i)).append(' ').append(box(boxes.get(i)));
                for (int j = i + 1; j < boxes.size(); j++) {
                    overlap |= boxes.get(i).intersects(boxes.get(j));
                }
            }
            FrameCapture.note(name + ": AC5 opaque boxes (world px; every frame of the animation shown "
                    + "stays inside its box): " + text + "; any two overlap: " + overlap);
        }

        private static Rectangle creatureBox(Creature creature) {
            return sheetBox(creature.getSprite(creature.getState()), creature.getFacing(), creature.getFeetX(),
                    creature.getFeetY());
        }

        // "16 crabs (8 Kelp, 8 Shore, one per facing, walk sheet, in place)", for the notes.
        private String ringText() {
            Crab[] crabs = lineup.crabs();
            StringBuilder kinds = new StringBuilder();
            for (int i = 0; i < crabs.length; i++) {
                kinds.append(i == 0 ? "" : ", ").append(Facing.values().length).append(' ').append(crabs[i].shortName());
            }
            return Facing.values().length * crabs.length + " crabs (" + kinds + ", one per facing, walk sheet, in place)";
        }

        // Eight more crabs of each kind, one per facing, in one ring per kind (on screen).
        private void placeRing() {
            double centreX = player.getFeetX() + 160;
            Crab[] crabs = lineup.crabs();
            for (int i = 0; i < crabs.length; i++) {
                Crab crab = crabs[i];
                double centreY = player.getFeetY() + lineup.ringY()[i];
                for (Facing facing : Facing.values()) {
                    double angle = Math.PI * 2 * facing.ordinal() / Facing.values().length;
                    CrabFigure figure = new CrabFigure(crab, "walk", centreX + Math.cos(angle) * 300,
                            centreY + Math.sin(angle) * 50, facing, light);
                    ring.add(figure);
                    zone.getFigures().add(figure);
                }
            }
            FrameCapture.note(name + ": AC7 " + ringText() + " placed; figures drawn = " + zone.getFigures().size());
            FrameCapture.request(lineup.prefix() + "_speed");
        }
    }
}
