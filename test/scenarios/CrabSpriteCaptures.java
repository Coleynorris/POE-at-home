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

// The capture scenarios shared by the small crabs of The Coast (specs 129 and 130): two crabs
// rendered by the same pipeline, their sheets measured side by side and shown in the Twilight
// Strand. Each spec gives its two crabs and limits as a Pair.
final class CrabSpriteCaptures {
    private CrabSpriteCaptures() {
    }

    // The five sheets of each crab: file name, the clip of the .act it was rendered from, and the
    // fewest frames AC2 allows.
    static final String[][] SHEETS = {
            {"idle", "idle_01 (Idle)", "1"},
            {"walk", "run_01 (Run)", "6"},
            {"attack", "attack_01 (Melee)", "6"},
            {"flinch", "flinch_01 (TakeHit)", "3"},
            {"death", "death_01 (Death)", "6"},
    };

    // One crab: where its sheets are and the game files they were made from. clipMillis are the
    // .amd's animation_time for the clips of SHEETS, in order; greyLimit is AC3's largest near
    // white/grey/black share per figure; widest is AC4's range for the widest walk frame (px).
    record Crab(String name, String sheets, String row, String ao, String act, String sm, String smd, String ast,
                String material, String texture, int[] clipMillis, double greyLimit, double[] widest) {
        // "Kelp" for the Kelp Crab, as the notes count them.
        String shortName() {
            return name.replace(" Crab", "");
        }
    }

    // One spec's two crabs. first is row 1 of the facings picture; the in-zone row puts each crab
    // its own distance right of the player; onceOnly is the one that plays attack and death (AC6);
    // heightMin..heightMax is AC5's range against the Drowned; secondWider adds AC4's "the second
    // crab's widest frame is greater" check; firstRingY / secondRingY place the speed test's rings;
    // clearAround also keeps open sand, with no weeds or driftwood drawn, all around the crabs and
    // under the far crab's death frames.
    record Pair(String prefix, Crab first, Crab second, double firstX, double secondX, Crab onceOnly,
                double heightMin, double heightMax, boolean secondWider, double firstRingY, double secondRingY,
                boolean clearAround) {
        Crab[] crabs() {
            return new Crab[]{first, second};
        }

        String facings() {
            return prefix + "_facings";
        }

        String inZone() {
            return prefix + "_in_zone";
        }

        double nearX() {
            return Math.min(firstX, secondX);
        }

        double farX() {
            return Math.max(firstX, secondX);
        }

        String heightRange() {
            return plain(heightMin) + ".." + plain(heightMax);
        }
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    // ModelSizeMultiplier of all the small crabs' rows (a percentage of the model's own size) and
    // the make_sprites.py scale they were rendered at.
    static final int MODEL_SIZE_MULTIPLIER = 100;
    static final double PIXELS_PER_METRE = 80;

    // Where the game files the sheets were made from were extracted (outside the repo, on the
    // machine that made the sheets): the facings scenario reads them back for AC1 and AC3.
    static final String EXTRACT = "C:/Projects/poe-extract/out/m02_smallcrabs/";

    // A game path as the extracted copy (the tool writes lower-case paths).
    static java.io.File extracted(String gamePath) {
        return new java.io.File(EXTRACT, gamePath.toLowerCase(Locale.ROOT));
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
    // share (%) with all three channels below 40, and the share near white, grey or black by AC3's
    // rule. paintedOnly leaves out pure-white gutter pixels (all channels above 215) of a texture.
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
                if ((argb >>> 24) < OPAQUE || (paintedOnly && low > 215)) {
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
        return new double[]{r / n, g / n, b / n, (r + g + b) / (3 * n), 100.0 * dark / n, 100.0 * grey / n};
    }
    private static final int OPAQUE = 128;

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
        }

        void update() {
            sprite.update();
        }

        ActorSprite getSprite() {
            return sprite;
        }

        Rectangle getBox() {
            return sheetBox(sprite, facing, feetX, feetY);
        }

        @Override
        public void draw(Engine.Canvas canvas) {
            sprite.draw(canvas, (int) Math.round(feetX), (int) Math.round(feetY));
        }

        @Override
        public int getDepth() {
            return (int) Math.round(feetY);
        }
    }

    // AC1-AC4: the source files, the ten sheets' settings, and the first walk frame of each crab
    // in each facing side by side at the game's scale on a dark background.
    static class Facings implements CaptureScenario {
        private static final int CELL_WIDTH = 150;
        private static final int HEADER = 40;
        private static final int ROW_LABEL = 30;
        private static final int ROW_GAP = 20;
        private static final int FOOTER = 36;
        private static final Color BACKGROUND = new Color(22, 22, 26);
        private static final Color GROUND = new Color(70, 70, 80);
        private final Pair pair;
        private final Crab[] crabs;
        private final String name;
        private boolean done;

        Facings(Pair pair) {
            this.pair = pair;
            this.crabs = pair.crabs();
            this.name = pair.facings();
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            for (Crab crab : crabs) {
                noteSource(crab);
            }
            for (Crab crab : crabs) {
                for (String[] sheet : SHEETS) {
                    noteSheet(crab, sheet);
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
                    + "(80 px per metre, 1:1); grey line = the feet", Color.GRAY);
            graphics.dispose();
            FrameCapture.save(name, picture);
            FrameCapture.note(name + ": shot " + name + ".png: row 1 the " + crabs[0].name() + ", row 2 the "
                    + crabs[1].name() + "; columns in Facing order (DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, DOWN_RIGHT)");
            noteShape(walks, settings);
            noteColour(walks, settings);
        }

        // AC1: the paths and clip lengths read back from the files extracted from the game.
        private void checkFiles(Crab crab) {
            String ao = readText(extracted(crab.ao()));
            String act = readText(extracted(crab.act()));
            String sm = readText(extracted(crab.sm()));
            String material = readText(extracted(crab.material()));
            String amd = crab.ast().replace("rig.ast", "rig.amd");
            String amdJson = readText(new java.io.File(EXTRACT, "json/" + amd.toLowerCase(Locale.ROOT) + ".json"));
            if (ao == null || act == null || sm == null || material == null || amdJson == null) {
                FrameCapture.note(name + ": AC1 " + crab.name() + ": the extracted files are not in "
                        + EXTRACT + "; the paths above are the spec's, not read back");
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
            for (int i = 0; i < SHEETS.length; i++) {
                String clip = SHEETS[i][1].substring(0, SHEETS[i][1].indexOf(' '));
                String state = SHEETS[i][1].substring(SHEETS[i][1].indexOf('(') + 1, SHEETS[i][1].indexOf(')'));
                boolean inAct = java.util.regex.Pattern.compile("(?m)^\\s*" + state + "\\s*=\\s*\"" + clip + "\"")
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
                            + "texture: %b; clips %s; all clips as used: %b",
                    name, crab.name(), EXTRACT, aoNames, noScale, smNames, materialNames, clips, clipsMatch));
        }

        // AC3 evidence: how dark each crab's own colour texture is, against the walk frames rendered
        // from it, so a dark sprite can be told apart from a darkening render.
        private void noteColour(BufferedImage[] walks, Properties[] settings) {
            double[] ratio = new double[crabs.length];
            for (int i = 0; i < crabs.length; i++) {
                Crab crab = crabs[i];
                BufferedImage texture = readImage(new java.io.File(EXTRACT, "tex/" + crab.texture()
                        .replace(".dds", ".png").toLowerCase(Locale.ROOT)));
                if (texture == null) {
                    FrameCapture.note(name + ": AC3 colour " + crab.name() + ": texture not found in "
                            + EXTRACT + "tex");
                    return;
                }
                // The texture's white gutters between its painted islands are left out.
                double[] painted = colourStats(texture, 0, 0, texture.getWidth(), texture.getHeight(), true);
                int width = ActorSprite.number(settings[i], "frameWidth");
                double[] drawn = colourStats(walks[i], 0, 0, width, walks[i].getHeight(), false);
                ratio[i] = drawn[3] / painted[3];
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC3 colour %s: texture %s (painted pixels, white gutters left out): "
                                + "mean r,g,b %.0f,%.0f,%.0f, mean brightness %.1f, all channels below 40: %.1f %%, near "
                                + "white/grey/black by the AC3 rule: %.1f %%; walk frame 0 in the 8 facings (opaque "
                                + "pixels): mean r,g,b %.0f,%.0f,%.0f, brightness %.1f, all below 40: %.1f %%, AC3 rule: "
                                + "%.1f %%; render brightness / texture brightness %.2f",
                        name, crab.name(), crab.texture(), painted[0], painted[1], painted[2], painted[3], painted[4],
                        painted[5], drawn[0], drawn[1], drawn[2], drawn[3], drawn[4], drawn[5], ratio[i]));
            }
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC3 colour: the render keeps %.2f of the texture's brightness for the %s and %.2f for the %s "
                            + "(same light for both)", name, ratio[0], crabs[0].name(), ratio[1], crabs[1].name()));
        }

        private void noteSource(Crab crab) {
            checkFiles(crab);
            StringBuilder clips = new StringBuilder();
            for (int i = 0; i < SHEETS.length; i++) {
                clips.append(i == 0 ? "" : ", ").append(SHEETS[i][0]).append(" = ").append(SHEETS[i][1]).append(' ')
                        .append(crab.clipMillis()[i]).append(" ms");
            }
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 %s: row %s, ModelSizeMultiplier %d; .ao %s, .act %s; mesh %s -> %s; "
                            + "skeleton %s; material %s -> texture %s; no scale in the .ao; clips (.amd length): %s; "
                            + "--pixels-per-metre %.1f (80 within 0.5: %b)",
                    name, crab.name(), crab.row(), MODEL_SIZE_MULTIPLIER, crab.ao(), crab.act(), crab.sm(), crab.smd(),
                    crab.ast(), crab.material(), crab.texture(), clips, PIXELS_PER_METRE,
                    Math.abs(PIXELS_PER_METRE - 80) <= 0.5));
        }

        private void noteSheet(Crab crab, String[] sheet) {
            String path = crab.sheets() + sheet[0];
            Properties settings = ActorSprite.loadSettings(path + ".properties");
            int width = ActorSprite.number(settings, "frameWidth");
            int height = ActorSprite.number(settings, "frameHeight");
            int count = ActorSprite.number(settings, "frameCount");
            boolean looping = Boolean.parseBoolean(settings.getProperty("looping"));
            boolean loopWanted = sheet[0].equals("idle") || sheet[0].equals("walk");
            java.awt.Dimension png = pngSize(path + ".png");
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC2 %s %s (%s.png + .properties, clip %s): frame %d x %d, frameCount %d "
                            + "(>= %s: %b), updatesPerFrame %d, looping %b (as wanted: %b), PNG %d x %d (height = 8 x "
                            + "frameHeight: %b), anchor (%d, %d)",
                    name, crab.name(), sheet[0], path, sheet[1], width, height, count, sheet[2],
                    count >= Integer.parseInt(sheet[2]), ActorSprite.number(settings, "updatesPerFrame"), looping,
                    looping == loopWanted, png.width, png.height, png.height == 8 * height,
                    ActorSprite.number(settings, "anchorX"), ActorSprite.number(settings, "anchorY")));
        }

        // AC4: the widest and the tallest walk frame of each crab over all facings and frames.
        private void noteShape(BufferedImage[] walks, Properties[] settings) {
            int[] widest = new int[crabs.length];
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
                double[] limits = crabs[i].widest();
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 %s walk: widest frame %s %d x %d px (%.1f..%.1f: %b); tallest "
                                + "frame %s %d x %d px",
                        name, crabs[i].name(), wideAt, wide.width, wide.height, limits[0], limits[1],
                        wide.width >= limits[0] && wide.width <= limits[1], tallAt, tall.width, tall.height));
            }
            if (pair.secondWider()) {
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 widest walk frame: %s %d px, %s %d px; the %s's is greater: %b", name,
                        crabs[1].name(), widest[1], crabs[0].name(), widest[0], crabs[1].name(), widest[1] > widest[0]));
            } else {
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC4 widest walk frame side by side: %s %d px, %s %d px", name,
                        crabs[0].name(), widest[0], crabs[1].name(), widest[1]));
            }
        }
    }

    // AC5-AC7 in the Twilight Strand: the Marauder, a standing Drowned and one crab of each kind in
    // a row; sixteen crabs for 300 updates of frame times; then one crab's attack and death.
    static class InZone extends CurrencyScript {
        private static final double DROWNED_X = 110;
        private final Pair pair;
        private final String name;
        private final List<CrabFigure> ring = new ArrayList<>();
        private CrabFigure first;
        private CrabFigure second;
        // The row's crab that plays its once-only sheets (first or second).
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
        // The once-only sheet being watched: updates played and the frames seen at the start,
        // the middle, the end and 30 updates after the end.
        private int playedUpdates = -1;
        private int[] seen;

        InZone(Pair pair) {
            this.pair = pair;
            this.name = pair.inZone();
        }

        @Override
        protected void setUp() {
            panel.close();
            FrameCapture.allowFrames(3000);
            FrameCapture.note(name + ": zone " + zone.getInstance().getArea().getName() + " ("
                    + zone.getInstance().getArea().getId() + ")");
            light = zone.getInstance().getMap().getAmbient();
            // The ten sheets are read off the game thread, as a zone loads its monsters.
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
                        "%s: AC7 while the ten sheets loaded: %d frames, slowest game frame %.2f "
                                + "ms (under 50: %b)", name, framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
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
                FrameCapture.note(frameTimeSummary(name + ": AC7 sixteen crabs (8 " + pair.first().shortName()
                        + ", 8 " + pair.second().shortName() + ", one per facing, walk sheet, in place), the row's two, "
                        + "a Drowned and the Marauder on screen", frames));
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
            for (Crab crab : pair.crabs()) {
                for (String[] sheet : SHEETS) {
                    long start = System.nanoTime();
                    ActorSprite.preload(crab.sheets() + sheet[0], light);
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC7 %s %s sheet read (and tinted with the zone's light) on a "
                                    + "background thread in %.1f ms", name, crab.name(), sheet[0],
                            (System.nanoTime() - start) / 1e6));
                }
            }
            // AC6's pixel counts, from the plain sheets, also off the game thread.
            walkOpaque = opaqueOf(pair.onceOnly().sheets() + "walk", 0);
            deathOpaque = opaqueOf(pair.onceOnly().sheets() + "death", -1);
        }

        // Opaque pixels of one frame (-1: the last) of a sheet, facing LEFT.
        private static int opaqueOf(String path, int frame) {
            Properties settings = ActorSprite.loadSettings(path + ".properties");
            int count = ActorSprite.number(settings, "frameCount");
            return frameStats(Engine.ImageLoader.load(path + ".png"), frame < 0 ? count - 1 : frame,
                    Facing.LEFT.ordinal(), ActorSprite.number(settings, "frameWidth"),
                    ActorSprite.number(settings, "frameHeight")).opaque();
        }

        // Plays a once-only sheet on the acting crab; everyUpdate notes the frames shown.
        private void playOnce(String sheet, boolean shoot) {
            // A step runs first and its wait follows: the switch, the whole sheet and 30 more
            // updates, then the note.
            String crabName = pair.onceOnly().name();
            Properties settings = ActorSprite.loadSettings(pair.onceOnly().sheets() + sheet + ".properties");
            int duration = ActorSprite.number(settings, "frameCount") * ActorSprite.number(settings, "updatesPerFrame");
            then(duration + 32, () -> {
                long start = System.nanoTime();
                actor.show(sheet);
                double millis = (System.nanoTime() - start) / 1e6;
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC7 switching the %s to its %s sheet on the game thread took "
                                + "%.2f ms (at most 50: %b)", name, crabName, sheet, millis, millis <= 50));
                seen = new int[]{actor.getSprite().getCurrentFrame(), -1, -1, -1};
                playedUpdates = 0;
            });
            then(1, () -> {
                ActorSprite sprite = actor.getSprite();
                int last = sprite.getFrameCount() - 1;
                playedUpdates = -1;
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC6 %s %s (%d frames x %d updates = %d updates): frame at the "
                                + "start %d, at the middle (update %d) %d, at the end (update %d) %d, 30 updates after the "
                                + "end %d; start 0: %b, end = frameCount - 1 (%d): %b, middle between: %b, stays on the "
                                + "last frame: %b",
                        name, crabName, sheet, sprite.getFrameCount(), sprite.getUpdatesPerFrame(), duration, seen[0],
                        duration / 2, seen[1], duration - 1, seen[2], seen[3], seen[0] == 0, last, seen[2] == last,
                        seen[0] < seen[1] && seen[1] < seen[2], seen[3] == last));
                if (shoot) {
                    String shot = pair.prefix() + "_death";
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
            if (first != null) {
                first.update();
                second.update();
            }
            for (CrabFigure figure : ring) {
                figure.update();
            }
            if (playedUpdates >= 0) {
                playedUpdates++;
                int duration = actor.getSprite().getDuration();
                int frame = actor.getSprite().getCurrentFrame();
                if (playedUpdates == duration / 2) {
                    seen[1] = frame;
                } else if (playedUpdates == duration - 1) {
                    seen[2] = frame;
                } else if (playedUpdates == duration - 1 + 30) {
                    seen[3] = frame;
                }
            }
        }

        // The player stopped facing right; a Drowned and the two crabs to his right on the same
        // line, the crabs facing him, on open ground.
        private void placeRow() {
            double[] place = openRow();
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Facing.RIGHT);
            drowned = new StandingMonster(place[0] + DROWNED_X, place[1], 7);
            zone.prepare(drowned);
            drowned.face(Facing.LEFT);
            zone.getInstance().addMonsterNow(drowned);
            first = new CrabFigure(pair.first(), "walk", place[0] + pair.firstX(), place[1], Facing.LEFT, light);
            second = new CrabFigure(pair.second(), "walk", place[0] + pair.secondX(), place[1], Facing.LEFT, light);
            actor = pair.onceOnly() == pair.first() ? first : second;
            zone.getFigures().add(first);
            zone.getFigures().add(second);
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: player (the Marauder) at (%.0f, %.0f) facing RIGHT; a standing Drowned "
                            + "%.0f px to the right facing LEFT; the %s %.0f px and the %s %.0f px from the "
                            + "player (walk sheets, facing LEFT, toward the player); all on open ground: %b",
                    name, place[0], place[1], DROWNED_X, pair.first().name(), pair.firstX(), pair.second().name(),
                    pair.secondX(), rowIsOpen(place[0], place[1])));
        }

        // AC5: opaque heights of the frames shown, and the boxes every frame of each one stays in.
        private void noteRow() {
            int marauder = player.getShownHeight();
            int drownedHeight = drowned.getShownHeight();
            int firstHeight = first.getSprite().getShownHeight();
            int secondHeight = second.getSprite().getShownHeight();
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC5 opaque heights of the frames shown (alpha >= 128): Marauder %d px, "
                            + "Drowned %d px, %s %d px = %.3f x the Drowned's (%s: %b), %s %d px = "
                            + "%.3f x the Drowned's (%s: %b)",
                    name, marauder, drownedHeight, pair.first().name(), firstHeight, firstHeight / (double) drownedHeight,
                    pair.heightRange(), inRange(firstHeight / (double) drownedHeight), pair.second().name(), secondHeight,
                    secondHeight / (double) drownedHeight, pair.heightRange(),
                    inRange(secondHeight / (double) drownedHeight)));
            Rectangle[] boxes = {creatureBox(player), creatureBox(drowned), first.getBox(), second.getBox()};
            String[] names = {"Marauder", "Drowned", pair.first().name(), pair.second().name()};
            boolean overlap = false;
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < boxes.length; i++) {
                text.append(i == 0 ? "" : "; ").append(names[i]).append(' ').append(box(boxes[i]));
                for (int j = i + 1; j < boxes.length; j++) {
                    overlap |= boxes[i].intersects(boxes[j]);
                }
            }
            FrameCapture.note(name + ": AC5 opaque boxes (world px; every frame of the animation shown "
                    + "stays inside its box): " + text + "; any two overlap: " + overlap);
        }

        private boolean inRange(double ratio) {
            return ratio >= pair.heightMin() && ratio <= pair.heightMax();
        }

        private static Rectangle creatureBox(Creature creature) {
            return sheetBox(creature.getSprite(creature.getState()), creature.getFacing(), creature.getFeetX(),
                    creature.getFeetY());
        }

        // Open ground for the row, away from the NPCs (their labels would cover it): the nearest
        // such spot around the player's start.
        private double[] openRow() {
            double x0 = player.getFeetX();
            double y0 = player.getFeetY();
            for (int radius = 0; radius <= 2000; radius += 40) {
                int steps = Math.max(1, radius / 10);
                for (int step = 0; step < steps; step++) {
                    double angle = 2 * Math.PI * step / steps;
                    double x = x0 + Math.cos(angle) * radius;
                    double y = y0 + Math.sin(angle) * radius;
                    if (rowIsOpen(x, y)) {
                        return new double[]{x, y};
                    }
                }
            }
            throw new IllegalStateException("No open ground for the crab row");
        }

        private boolean rowIsOpen(double x, double y) {
            for (Npc npc : zone.getNpcs()) {
                if (Math.hypot(npc.getFeetX() - (x + pair.nearX()), npc.getFeetY() - y) < 500) {
                    return false;
                }
            }
            for (double dx = -40; dx <= pair.farX() + 60; dx += 20) {
                for (double dy = -40; dy <= 40; dy += 40) {
                    if (!zone.isOpenGround(x + dx, y + dy)) {
                        return false;
                    }
                }
            }
            return !pair.clearAround() || clearAround(x, y);
        }

        // Open sand and no decoration drawn where the crabs stand and play their sheets (the far
        // crab's death frames reach about 150 px right of its feet).
        private boolean clearAround(double x, double y) {
            Rectangle crabs = new Rectangle((int) (x + pair.nearX() - 60), (int) (y - 100),
                    (int) (pair.farX() - pair.nearX() + 210), 130);
            for (int px = crabs.x; px <= crabs.x + crabs.width; px += 20) {
                for (int py = crabs.y; py <= crabs.y + crabs.height; py += 30) {
                    if (!zone.isOpenGround(px, py)) {
                        return false;
                    }
                }
            }
            for (Exile.world.Decoration decoration
                    : Exile.world.ZoneObjects.load(zone.getInstance().getMap()).all()) {
                if (!decoration.getBounds().intersects(crabs)) {
                    continue;
                }
                for (int px = crabs.x; px <= crabs.x + crabs.width; px += 30) {
                    for (int py = crabs.y; py <= crabs.y + crabs.height; py += 30) {
                        if (decoration.isDrawnNear(px, py, 20)) {
                            return false;
                        }
                    }
                }
            }
            return true;
        }

        // Sixteen more crabs, one per facing of each kind, in two rings below the row (on screen).
        private void placeRing() {
            double centreX = player.getFeetX() + 160;
            for (Crab crab : pair.crabs()) {
                double centreY = player.getFeetY() + (crab == pair.first() ? pair.firstRingY() : pair.secondRingY());
                for (Facing facing : Facing.values()) {
                    double angle = Math.PI * 2 * facing.ordinal() / Facing.values().length;
                    CrabFigure figure = new CrabFigure(crab, "walk", centreX + Math.cos(angle) * 300,
                            centreY + Math.sin(angle) * 50, facing, light);
                    ring.add(figure);
                    zone.getFigures().add(figure);
                }
            }
            FrameCapture.note(name + ": AC7 sixteen crabs placed (8 " + pair.first().shortName() + ", 8 "
                    + pair.second().shortName() + ", one per facing, walk sheet, not moving); figures drawn = "
                    + zone.getFigures().size());
            FrameCapture.request(pair.prefix() + "_sixteen");
        }
    }
}
