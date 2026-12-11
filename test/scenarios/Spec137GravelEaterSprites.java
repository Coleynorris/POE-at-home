package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.Creature;
import Engine.Facing;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static scenarios.CrabSpriteCaptures.Crab;
import static scenarios.CrabSpriteCaptures.CrabFigure;
import static scenarios.CrabSpriteCaptures.FrameStats;
import static scenarios.CrabSpriteCaptures.colourStats;
import static scenarios.CrabSpriteCaptures.extractRoot;
import static scenarios.CrabSpriteCaptures.extractRootSource;
import static scenarios.CrabSpriteCaptures.frameStats;
import static scenarios.CrabSpriteCaptures.readImage;
import static scenarios.CrabSpriteCaptures.readText;
import static scenarios.CrabSpriteCaptures.sheetBox;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;

// The capture scenarios of spec 137-gravel-eater-sprites:
// Sprites for the Gravel Eater of The Coast, with its rise out of the sand (the emerge sheet,
// rendered with the ground cut of make_sprites.py). Shares its measures and figures with the
// crabs' scenarios (CrabSpriteCaptures).
public final class Spec137GravelEaterSprites {
    private Spec137GravelEaterSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("gravel_eater_facings", Facings::new);
        registry.register("gravel_eater_in_zone", InZone::new);
    }

    // The six sheets: file name, the clip of sandspitter3.act it was rendered from (Idle = "idle",
    // Run = "run", SpellProjectile = "attack1,attack2", TakeHit = "flinch", Death = "death,...",
    // Emerge = "emerge"), AC2's fewest frames, the make_sprites.py --step, AC2's most frames.
    private static final String[][] CLIPS = {
            {"idle", "idle (Idle)", "6", "3", "12"},
            {"walk", "run (Run)", "4", "3", "8"},
            {"attack", "attack1 (SpellProjectile)", "6", "3", "12"},
            {"flinch", "flinch (TakeHit)", "6", "3", "12"},
            {"death", "death (Death)", "23", "3", "25"},
            {"emerge", "emerge (Emerge)", "6", "3", "12"},
    };

    // rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {1000, 583, 1000, 1000, 15866, 1000};

    // The sheet rendered with the ground cut (make_sprites.py --ground-cut).
    private static final String CUT_SHEET = "emerge";

    // PoE animations run at 30 frames per second.
    private static final double CLIP_FPS = 30;

    private static final String MODEL = "Art/Models/MONSTERS/sandspitter/";

    // T:monstervarieties r531: ModelSizeMultiplier 100, AOFiles SandSpitter3.ao, ACTFiles
    // SandSpitterEmerge/SandSpitter3.act. The .ao names the Strand spitter's rig.ast and rig.amd and
    // SandSpitter3.sm, with no scale line; the .sm names rig_8aace235.smd and the material. AC3's
    // grey share and AC4's widest range of the crabs are not used here (1 and an open range).
    static final Crab GRAVEL_EATER = new Crab("Gravel Eater", "poe/graveleater/graveleater_",
            "T:monstervarieties r531 Metadata/Monsters/SandSpitterEmerge/SandSpitterEmergeStandard", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/m04_graveleater/", CLIPS,
            "Metadata/Monsters/SandSpitters/SandSpitter3.ao", "Metadata/Monsters/SandSpitterEmerge/SandSpitter3.act",
            MODEL + "SandSpitter3.sm", MODEL + "rig_8aace235.smd", MODEL + "rig.ast",
            "Art/Textures/Monsters/sandspitter3csandspitter2ns.mat", "Art/Textures/Monsters/sandspitter3_colour.dds",
            CLIP_MILLIS, 1, new double[]{0, Double.MAX_VALUE});

    // The Strand's Sand Spitter (spec 037): T:monstervarieties r508, the same mesh and rig with its
    // own material and texture. Only its walk sheet and texture are read here.
    static final Crab SAND_SPITTER = new Crab("Sand Spitter", "poe/sandspitter/sandspitter_",
            "T:monstervarieties r508 Metadata/Monsters/SandSpitters/SandSpitter12", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/sandspitter/", Spec037SandSpitterSprites.SAND_SPITTER_SHEETS,
            "Metadata/Monsters/SandSpitters/SandSpitter1.ao", "Metadata/Monsters/SandSpitters/SandSpitter1.act",
            MODEL + "SandSpitter1.sm", MODEL + "rig_8aace235.smd", MODEL + "rig.ast",
            "Art/Textures/Monsters/sandspittercns.mat", "Art/Textures/Monsters/sandspitter_colour_DXT1.dds",
            new int[]{1000, 583, 1000, 1000, 15866}, 1, new double[]{0, Double.MAX_VALUE});

    // Where the Strand spitter's export left the mesh and skeleton the Gravel Eater's glTF was
    // made from (smd_to_gltf.py), and the Gravel Eater's own render output (make_sprites.py).
    private static final String STRAND_EXTRACT = "out/sandspitter/";
    private static final String RENDERS = "out/m04_graveleater/sprites/graveleater_";

    // The clip name of a sheet ("run" for walk), from the CLIPS table.
    private static String clipOf(String[] sheet) {
        return sheet[1].substring(0, sheet[1].indexOf(' '));
    }

    private static int number(Properties settings, String key) {
        return ActorSprite.number(settings, key);
    }

    // AC1-AC5: the source files, the six sheets' settings, the colours, the sizes against the
    // Strand spitter and the rise; the picture of AC3.
    static class Facings implements CaptureScenario {
        private static final String NAME = "gravel_eater_facings";
        private static final int FACING_CELL = 160;
        private static final int EMERGE_CELL = 140;
        private static final int HEADER = 40;
        private static final int ROW_LABEL = 30;
        private static final int ROW_GAP = 24;
        private static final int NUMBER_ROW = 24;
        private static final int FOOTER = 36;
        private static final Color BACKGROUND = new Color(22, 22, 26);
        private static final Color GROUND = new Color(70, 70, 80);
        private boolean done;

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            FrameCapture.note(NAME + ": AC1 extract root " + extractRoot() + ", from " + extractRootSource());
            CrabSpriteCaptures.noteSource(NAME, GRAVEL_EATER);
            noteFilesRead();
            noteSameMesh();
            for (String[] sheet : CLIPS) {
                noteRender(sheet);
            }
            for (String[] sheet : CLIPS) {
                CrabSpriteCaptures.noteSheet(NAME, GRAVEL_EATER, sheet);
            }
            Sheet sandWalk = Sheet.load(SAND_SPITTER, "walk");
            Sheet walk = Sheet.load(GRAVEL_EATER, "walk");
            Sheet emerge = Sheet.load(GRAVEL_EATER, "emerge");
            Sheet idle = Sheet.load(GRAVEL_EATER, "idle");
            drawPicture(sandWalk, walk, emerge);
            noteColour(sandWalk, walk);
            noteShape(sandWalk, walk);
            noteRise(emerge, idle);
        }

        // AC1: every game file read, with where it was read from.
        private void noteFilesRead() {
            Crab crab = GRAVEL_EATER;
            java.io.File strand = new java.io.File(extractRoot(), STRAND_EXTRACT);
            java.io.File smd = new java.io.File(strand, crab.smd().toLowerCase(Locale.ROOT));
            java.io.File skeleton = new java.io.File(strand, crab.ast().toLowerCase(Locale.ROOT));
            java.io.File[] files = {crab.extracted(crab.ao()), crab.extracted(crab.act()), crab.extracted(crab.sm()),
                    smd, skeleton, crab.extracted(crab.material()), crab.texturePng()};
            String[] kinds = {".ao", ".act", ".sm", ".smd", "skeleton", ".mat", "texture"};
            StringBuilder text = new StringBuilder();
            boolean all = true;
            for (int i = 0; i < files.length; i++) {
                text.append(i == 0 ? "" : "; ").append(kinds[i]).append(' ').append(files[i].getPath())
                        .append(" (found: ").append(files[i].isFile()).append(')');
                all &= files[i].isFile();
            }
            FrameCapture.note(NAME + ": AC1 Gravel Eater files read: " + text + "; all found: " + all
                    + " (the .smd and rig.ast are the Strand spitter's, extracted in spec 037)");
        }

        // AC1: SandSpitter3.sm and the Strand's SandSpitter1.sm name the same .smd and bounding box.
        private void noteSameMesh() {
            String gravel = readText(GRAVEL_EATER.extracted(GRAVEL_EATER.sm()));
            String strand = readText(GRAVEL_EATER.extracted(SAND_SPITTER.sm()));
            if (gravel == null || strand == null) {
                FrameCapture.note(NAME + ": AC1 same mesh: the .sm files are not in " + GRAVEL_EATER.dir());
                return;
            }
            String[] gravelMesh = {lineOf(gravel, "SkinnedMeshData"), lineOf(gravel, "BoundingBox")};
            String[] strandMesh = {lineOf(strand, "SkinnedMeshData"), lineOf(strand, "BoundingBox")};
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 same mesh: sandspitter3.sm [%s] [%s], sandspitter1.sm [%s] [%s] (both read from %s); "
                            + "same .smd: %b, same bounding box: %b",
                    NAME, gravelMesh[0], gravelMesh[1], strandMesh[0], strandMesh[1], GRAVEL_EATER.dir(),
                    gravelMesh[0].equals(strandMesh[0]) && gravelMesh[0].contains("rig_8aace235.smd"),
                    gravelMesh[1].equals(strandMesh[1]) && !gravelMesh[1].isEmpty()));
        }

        private static String lineOf(String text, String key) {
            Matcher line = Pattern.compile("(?m)^\\s*(" + key + "[^\\r\\n]*?)\\s*$").matcher(text);
            return line.find() ? line.group(1) : "";
        }

        // AC1: one sheet's clip, its rig.amd length, the milliseconds kept, the --step, the scale
        // and the ground cut, read back from make_sprites.py's output (.json next to each render).
        private void noteRender(String[] sheet) {
            String clip = clipOf(sheet);
            int index = java.util.Arrays.asList(CLIPS).indexOf(sheet);
            String json = readText(new java.io.File(extractRoot(), RENDERS + clip + ".json"));
            if (json == null) {
                FrameCapture.note(NAME + ": AC1 " + sheet[0] + ": render output not found: "
                        + new java.io.File(extractRoot(), RENDERS + clip + ".json"));
                return;
            }
            int rendered = Integer.parseInt(value(json, "frameCount"));
            int step = Integer.parseInt(value(json, "updatesPerFrame")) / 2;
            String groundCut = value(json, "groundCut");
            boolean cut = !groundCut.equals("null") && !groundCut.isEmpty();
            int kept = number(ActorSprite.loadSettings(GRAVEL_EATER.sheets() + sheet[0] + ".properties"), "frameCount");
            int millis = CLIP_MILLIS[index];
            // The whole clip when the sheet keeps every rendered frame, else the frames kept.
            int keptMillis = kept == rendered ? millis : (int) Math.round(kept * step * 1000 / CLIP_FPS);
            double pixelsPerMetre = GRAVEL_EATER.pixelsPerMetre();
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 sheet %s: clip %s, rig.amd %d ms, kept %d ms (%d of %d rendered frames%s), --step %d (3: "
                            + "%b), %.1f px per metre (80 within 0.5: %b), ground cut used: %b (%s; wanted only for %s: "
                            + "%b)",
                    NAME, sheet[0], clip, millis, keptMillis, kept, rendered, kept == rendered ? ", the whole clip"
                            : ", the first " + kept + " x " + step + " / 30 s", step, step == 3, pixelsPerMetre,
                    Math.abs(pixelsPerMetre - 80) <= 0.5, cut, cut ? "plane at " + groundCut + " m" : "none",
                    CUT_SHEET, cut == sheet[0].equals(CUT_SHEET)));
        }

        // A number (or null) written as "key": value in a make_sprites.py .json.
        private static String value(String json, String key) {
            Matcher value = Pattern.compile("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+|null)").matcher(json);
            return value.find() ? value.group(1) : "";
        }

        // AC3's picture: the Strand spitter's and the Gravel Eater's first walk frame in each
        // facing, then every frame of the emerge sheet facing LEFT, numbered.
        private void drawPicture(Sheet sandWalk, Sheet walk, Sheet emerge) {
            int facings = Facing.values().length;
            int width = Math.max(facings * FACING_CELL, emerge.count * EMERGE_CELL);
            int cell = width / facings;
            int walkHeight = Math.max(sandWalk.height, walk.height);
            int height = HEADER + 2 * (ROW_LABEL + walkHeight + ROW_GAP) + ROW_LABEL + emerge.height + NUMBER_ROW
                    + FOOTER;
            BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, width, height, BACKGROUND);
            canvas.setFontSize(16);
            for (Facing facing : Facing.values()) {
                canvas.drawString(facing.ordinal() * cell + 6, 26, facing.name(), Color.WHITE);
            }
            int rowTop = HEADER;
            Sheet[] rows = {sandWalk, walk};
            String[] labels = {"Row 1: the Strand's Sand Spitter (walk, frame 0)", "Row 2: the Gravel Eater (walk, frame 0)"};
            for (int i = 0; i < rows.length; i++) {
                Sheet sheet = rows[i];
                canvas.drawString(6, rowTop + 20, labels[i], Color.LIGHT_GRAY);
                int feetY = rowTop + ROW_LABEL + (walkHeight - sheet.height) + sheet.anchorY;
                for (Facing facing : Facing.values()) {
                    int left = facing.ordinal() * cell;
                    canvas.drawRectangle(left + 8, feetY, cell - 16, 1, GROUND);
                    sheet.frames.draw(canvas, 0, facing.ordinal(), left + cell / 2 - sheet.anchorX, feetY - sheet.anchorY);
                }
                rowTop += ROW_LABEL + walkHeight + ROW_GAP;
            }
            canvas.drawString(6, rowTop + 20, "Row 3: the Gravel Eater's emerge, every frame facing LEFT (ground cut "
                    + "at the feet)", Color.LIGHT_GRAY);
            int feetY = rowTop + ROW_LABEL + emerge.anchorY;
            int emergeCell = width / emerge.count;
            for (int frame = 0; frame < emerge.count; frame++) {
                int left = frame * emergeCell;
                canvas.drawRectangle(left + 6, feetY, emergeCell - 12, 1, GROUND);
                emerge.frames.draw(canvas, frame, Facing.LEFT.ordinal(), left + emergeCell / 2 - emerge.anchorX,
                        feetY - emerge.anchorY);
                canvas.drawString(left + emergeCell / 2 - 6, rowTop + ROW_LABEL + emerge.height + 18,
                        String.valueOf(frame), Color.WHITE);
            }
            canvas.drawString(6, height - 12, "At the game's scale (80 px per metre, 1:1); grey line = the feet",
                    Color.GRAY);
            graphics.dispose();
            FrameCapture.save(NAME, picture);
            FrameCapture.note(NAME + ": shot " + NAME + ".png: row 1 the Strand's Sand Spitter, row 2 the Gravel Eater "
                    + "(walk frame 0, columns in Facing order DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, UP_RIGHT, RIGHT, "
                    + "DOWN_RIGHT), row 3 the Gravel Eater's emerge frames 0.." + (emerge.count - 1) + " facing LEFT");
        }

        // AC3: each texture's painted pixels against its render's walk frame 0 in the 8 facings,
        // and the two renders' colours side by side.
        private void noteColour(Sheet sandWalk, Sheet walk) {
            Crab[] crabs = {GRAVEL_EATER, SAND_SPITTER};
            Sheet[] walks = {walk, sandWalk};
            double[][] drawn = new double[2][];
            for (int i = 0; i < crabs.length; i++) {
                BufferedImage texture = readImage(crabs[i].texturePng());
                if (texture == null) {
                    FrameCapture.note(NAME + ": AC3 colour " + crabs[i].name() + ": texture not found: "
                            + crabs[i].texturePng());
                    return;
                }
                double[] painted = paintedMeans(texture);
                drawn[i] = colourStats(walks[i].image, 0, 0, walks[i].width, walks[i].image.getHeight(), false);
                double ratio = drawn[i][3] / painted[3];
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC3 colour %s: texture %s (%d x %d, painted = not all three channels 8 or below: %.1f %% "
                                + "of it): mean r,g,b %.1f,%.1f,%.1f, brightness %.1f; walk frame 0 in the 8 facings "
                                + "(alpha >= 128): mean r,g,b %.1f,%.1f,%.1f, brightness %.1f; render brightness / texture "
                                + "brightness %.3f%s",
                        NAME, crabs[i].name(), crabs[i].texturePng(), texture.getWidth(), texture.getHeight(),
                        painted[4], painted[0], painted[1], painted[2], painted[3], drawn[i][0], drawn[i][1],
                        drawn[i][2], drawn[i][3], ratio, i == 0 ? String.format(Locale.ROOT, " (0.40..0.90: %b)",
                                ratio >= 0.40 && ratio <= 0.90) : ""));
            }
            double[] difference = new double[3];
            double largest = 0;
            for (int channel = 0; channel < 3; channel++) {
                difference[channel] = drawn[0][channel] - drawn[1][channel];
                largest = Math.max(largest, Math.abs(difference[channel]));
            }
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC3 colour Gravel Eater - Sand Spitter (walk frame 0, 8 facings): r %+.1f, g %+.1f, b %+.1f; "
                            + "largest %.1f (at least 8 in one channel: %b)",
                    NAME, difference[0], difference[1], difference[2], largest, largest >= 8));
        }

        // Mean r, g, b and brightness of a texture's painted pixels (not all three channels 8 or
        // below), and the share (%) of the texture they cover.
        private static double[] paintedMeans(BufferedImage texture) {
            double r = 0;
            double g = 0;
            double b = 0;
            int count = 0;
            for (int y = 0; y < texture.getHeight(); y++) {
                for (int x = 0; x < texture.getWidth(); x++) {
                    int rgb = texture.getRGB(x, y);
                    int red = (rgb >> 16) & 255;
                    int green = (rgb >> 8) & 255;
                    int blue = rgb & 255;
                    if (red <= 8 && green <= 8 && blue <= 8) {
                        continue;
                    }
                    r += red;
                    g += green;
                    b += blue;
                    count++;
                }
            }
            double n = Math.max(1, count);
            return new double[]{r / n, g / n, b / n, (r + g + b) / (3 * n),
                    100.0 * count / (texture.getWidth() * texture.getHeight())};
        }

        // AC4: the widest and the tallest walk frame over all facings, and the Gravel Eater's over
        // the Strand spitter's.
        private void noteShape(Sheet sandWalk, Sheet walk) {
            Rectangle[] gravel = widestAndTallest(walk);
            Rectangle[] sand = widestAndTallest(sandWalk);
            double width = gravel[0].width / (double) sand[0].width;
            double height = gravel[1].height / (double) sand[1].height;
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC4 walk, all facings and frames: Gravel Eater widest %d x %d px, tallest %d x %d px; Sand "
                            + "Spitter widest %d x %d px, tallest %d x %d px; Gravel Eater / Sand Spitter: widest width "
                            + "%.3f (0.90..1.10: %b), tallest height %.3f (0.90..1.10: %b)",
                    NAME, gravel[0].width, gravel[0].height, gravel[1].width, gravel[1].height, sand[0].width,
                    sand[0].height, sand[1].width, sand[1].height, width, width >= 0.9 && width <= 1.1, height,
                    height >= 0.9 && height <= 1.1));
        }

        // The opaque boxes of the widest and of the tallest frame of a sheet, over all facings.
        private static Rectangle[] widestAndTallest(Sheet sheet) {
            Rectangle wide = new Rectangle();
            Rectangle tall = new Rectangle();
            for (Facing facing : Facing.values()) {
                for (int frame = 0; frame < sheet.count; frame++) {
                    Rectangle box = sheet.stats(frame, facing).box();
                    wide = box.width > wide.width ? box : wide;
                    tall = box.height > tall.height ? box : tall;
                }
            }
            return new Rectangle[]{wide, tall};
        }

        // AC5: the rise in each facing: the emerge frames' opaque pixels, the last against the
        // first idle frame (count, bottom edge and centre relative to the anchor), and nothing
        // opaque on any frame's outer rows and columns.
        private void noteRise(Sheet emerge, Sheet idle) {
            boolean all = true;
            for (Facing facing : Facing.values()) {
                StringBuilder counts = new StringBuilder();
                int edges = 0;
                FrameStats first = null;
                FrameStats last = null;
                for (int frame = 0; frame < emerge.count; frame++) {
                    FrameStats stats = emerge.stats(frame, facing);
                    counts.append(frame == 0 ? "" : " ").append(stats.opaque());
                    edges += emerge.edgeCount(frame, facing);
                    first = frame == 0 ? stats : first;
                    last = stats;
                }
                FrameStats standing = idle.stats(0, facing);
                Rectangle lastBox = relative(last.box(), emerge);
                Rectangle idleBox = relative(standing.box(), idle);
                double share = first.opaque() / (double) last.opaque();
                double toIdle = last.opaque() / (double) standing.opaque();
                int bottom = (lastBox.y + lastBox.height) - (idleBox.y + idleBox.height);
                double centre = lastBox.getCenterX() - idleBox.getCenterX();
                boolean ok = share <= 0.25 && toIdle >= 0.6 && toIdle <= 1.6 && Math.abs(bottom) <= 20
                        && Math.abs(centre) <= 20 && edges == 0;
                all &= ok;
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC5 %s: emerge opaque px per frame [%s]; idle frame 0 %d px; first / last emerge %.3f "
                                + "(at most 0.25: %b); last emerge / idle %.3f (0.60..1.60: %b); box relative to the "
                                + "anchor (x, y, w, h): last emerge %s, idle frame 0 %s; bottom edge differs by %d px, "
                                + "centre by %.1f px (within 20: %b, %b); opaque px on the outer rows and columns of all "
                                + "%d emerge frames: %d (0: %b)",
                        NAME, facing.name(), counts, standing.opaque(), share, share <= 0.25, toIdle,
                        toIdle >= 0.6 && toIdle <= 1.6, box(lastBox), box(idleBox), bottom, centre,
                        Math.abs(bottom) <= 20, Math.abs(centre) <= 20, emerge.count, edges, edges == 0));
            }
            FrameCapture.note(NAME + ": AC5 every facing meets every limit: " + all);
        }

        private static Rectangle relative(Rectangle box, Sheet sheet) {
            return new Rectangle(box.x - sheet.anchorX, box.y - sheet.anchorY, box.width, box.height);
        }
    }

    // One sheet read from the resources with its settings.
    private record Sheet(BufferedImage image, Engine.SpriteSheet frames, int width, int height, int count,
                         int anchorX, int anchorY) {
        static Sheet load(Crab crab, String name) {
            String path = crab.sheets() + name;
            Properties settings = ActorSprite.loadSettings(path + ".properties");
            BufferedImage image = Engine.ImageLoader.load(path + ".png");
            int width = number(settings, "frameWidth");
            int height = number(settings, "frameHeight");
            return new Sheet(image, new Engine.SpriteSheet(image, width, height), width, height,
                    number(settings, "frameCount"), number(settings, "anchorX"), number(settings, "anchorY"));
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
    }

    // AC6-AC8 in the Twilight Strand: the Marauder, a Strand Sand Spitter, a walking Gravel Eater
    // and a second one rising out of the sand; then 16 Gravel Eaters for 300 updates; then the
    // walking one's emerge, attack and death.
    static class InZone extends CurrencyScript {
        private static final String NAME = "gravel_eater_in_zone";
        // Feet of the Sand Spitter, the walking Gravel Eater and the rising one from the player's,
        // on one line through the player; open sand 100 px left and right of each, 100 px above
        // and 30 below.
        private static final double[][] PLACES = {{-250, 0}, {230, 0}, {430, 0}};
        private static final int[] CLEAR_MARGIN = {100, 100, 100, 30};
        private static final String[] PLACED = {"Sand Spitter (walk)", "Gravel Eater (walk)",
                "Gravel Eater (emerge)"};
        private final List<CrabFigure> walkRing = new ArrayList<>();
        private final List<CrabFigure> emergeRing = new ArrayList<>();
        private final CrabSpriteCaptures.OnceWatch watch = new CrabSpriteCaptures.OnceWatch();
        private CrabFigure[] row;
        private CrabFigure walker;
        private CrabFigure riser;
        // The rising Gravel Eater plays its emerge once the hidden shot is taken.
        private boolean rising;
        private Color light;
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private List<Double> measuring;
        // Opaque pixels facing LEFT, counted on the sheets off the game thread: emerge first and
        // last frame, walk first frame, death last frame.
        private int emergeFirst;
        private int emergeLast;
        private int walkFirst;
        private int deathLast;

        @Override
        protected void setUp() {
            panel.close();
            FrameCapture.allowFrames(3000);
            FrameCapture.note(NAME + ": zone " + zone.getInstance().getArea().getName() + " ("
                    + zone.getInstance().getArea().getId() + ")");
            light = zone.getInstance().getMap().getAmbient();
            // The sheets are read off the game thread, as a zone loads its monsters.
            then(1, () -> {
                watchingLoad = true;
                loader = new Thread(this::loadSheets, "gravel-eater-sheets");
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
                        "%s: AC8 while the 7 sheets loaded: %d frames, slowest game frame %.2f ms (under 50: %b)",
                        NAME, framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                placeRow();
            });
            then(30, () -> {
            });
            then(1, () -> {
                FrameCapture.request("gravel_eater_hidden");
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC6 shot gravel_eater_hidden.png: the second Gravel Eater on emerge frame %d; opaque px "
                                + "facing LEFT: first emerge frame %d, last %d = %.1f %% (at most 25 %%: %b)",
                        NAME, riser.getSprite().getCurrentFrame(), emergeFirst, emergeLast,
                        100.0 * emergeFirst / emergeLast, emergeFirst <= 0.25 * emergeLast));
            });
            then(duration("emerge") + 10, () -> rising = true);
            then(1, () -> {
                FrameCapture.request(NAME);
                noteRow();
            });
            then(1, this::placeRings);
            then(1, () -> measuring = new ArrayList<>());
            // Shot halfway, so the emerging ring shows bodies at several heights.
            then(150, () -> {
            });
            then(150, () -> FrameCapture.request("gravel_eater_speed"));
            then(1, () -> {
                List<Double> frames = measuring;
                measuring = null;
                FrameCapture.note(frameTimeSummary(NAME + ": AC8 16 Gravel Eaters (8 walking, 8 emerging over and "
                        + "over, one per facing each), the row's three and the Marauder on screen", frames));
                FrameCapture.note(frameLimits(NAME + ": AC8", frames));
                for (CrabFigure figure : walkRing) {
                    zone.getFigures().remove(figure);
                }
                for (CrabFigure figure : emergeRing) {
                    zone.getFigures().remove(figure);
                }
                walkRing.clear();
                emergeRing.clear();
            });
            playOnce("emerge", false);
            playOnce("attack", false);
            playOnce("death", true);
        }

        // Updates a Gravel Eater sheet takes to play once, from its settings only (the picture is
        // read by the loader).
        private static int duration(String sheet) {
            Properties settings = ActorSprite.loadSettings(GRAVEL_EATER.sheets() + sheet + ".properties");
            return number(settings, "frameCount") * number(settings, "updatesPerFrame");
        }

        private void loadSheets() {
            List<String> paths = new ArrayList<>();
            for (String[] sheet : CLIPS) {
                paths.add(GRAVEL_EATER.sheets() + sheet[0]);
            }
            paths.add(SAND_SPITTER.sheets() + "walk");
            for (String path : paths) {
                long start = System.nanoTime();
                ActorSprite.preload(path, light);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC8 sheet %s read (and tinted with the zone's light) on a background thread in %.1f ms",
                        NAME, path, (System.nanoTime() - start) / 1e6));
            }
            String sheets = GRAVEL_EATER.sheets();
            emergeFirst = CrabSpriteCaptures.InZone.opaqueOf(sheets + "emerge", 0);
            emergeLast = CrabSpriteCaptures.InZone.opaqueOf(sheets + "emerge", -1);
            walkFirst = CrabSpriteCaptures.InZone.opaqueOf(sheets + "walk", 0);
            deathLast = CrabSpriteCaptures.InZone.opaqueOf(sheets + "death", -1);
        }

        // The player stopped facing right; the Sand Spitter left of him, the two Gravel Eaters
        // right of him, all facing LEFT on open sand. The rising one holds its first emerge frame.
        private void placeRow() {
            CrabSpriteCaptures.OpenSand sand = new CrabSpriteCaptures.OpenSand(zone, PLACES, CLEAR_MARGIN);
            double[] place = sand.near(player.getFeetX(), player.getFeetY());
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Facing.RIGHT);
            Crab[] crabs = {SAND_SPITTER, GRAVEL_EATER, GRAVEL_EATER};
            String[] sheets = {"walk", "walk", "emerge"};
            row = new CrabFigure[PLACES.length];
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < PLACES.length; i++) {
                double[] offset = PLACES[i];
                row[i] = new CrabFigure(crabs[i], sheets[i], place[0] + offset[0], place[1] + offset[1], Facing.LEFT,
                        light);
                zone.getFigures().add(row[i]);
                double distance = Math.hypot(offset[0], offset[1]);
                text.append(String.format(Locale.ROOT, "; the %s at (%+.0f, %+.0f) = %.0f px anchor to anchor "
                        + "(200..450: %b)", PLACED[i], offset[0], offset[1], distance, distance >= 200 && distance <= 450));
            }
            walker = row[1];
            riser = row[2];
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: player (the Marauder) at (%.0f, %.0f) facing RIGHT%s; all facing LEFT on one line through "
                            + "the player (same y); all on open ground: %b",
                    NAME, place[0], place[1], text, sand.isOpen(place[0], place[1])));
        }

        // AC6: opaque heights of the frames shown and the boxes every frame of each sheet stays in.
        private void noteRow() {
            int marauder = player.getShownHeight();
            int[] heights = new int[row.length];
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < row.length; i++) {
                heights[i] = row[i].getSprite().getShownHeight();
                text.append(String.format(Locale.ROOT, ", %s %d px (frame %d)", PLACED[i], heights[i],
                        row[i].getSprite().getCurrentFrame()));
            }
            double ratio = heights[1] / (double) heights[0];
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC6 shot %s.png, the second Gravel Eater on its last emerge frame (%d of 0..%d); opaque "
                            + "heights of the frames shown (alpha >= 128): Marauder %d px%s; Gravel Eater (walk) / Sand "
                            + "Spitter (walk) %.3f (0.90..1.10: %b)",
                    NAME, NAME, riser.getSprite().getCurrentFrame(), riser.getSprite().getFrameCount() - 1, marauder,
                    text, ratio, ratio >= 0.9 && ratio <= 1.1));
            List<Rectangle> boxes = new ArrayList<>(List.of(creatureBox(player)));
            List<String> names = new ArrayList<>(List.of("Marauder"));
            for (int i = 0; i < row.length; i++) {
                boxes.add(row[i].getBox());
                names.add(PLACED[i]);
            }
            boolean overlap = false;
            StringBuilder list = new StringBuilder();
            for (int i = 0; i < boxes.size(); i++) {
                list.append(i == 0 ? "" : "; ").append(names.get(i)).append(' ').append(box(boxes.get(i)));
                for (int j = i + 1; j < boxes.size(); j++) {
                    overlap |= boxes.get(i).intersects(boxes.get(j));
                }
            }
            FrameCapture.note(NAME + ": AC6 opaque boxes (world px; every frame of the sheet shown stays inside its "
                    + "box): " + list + "; any two overlap: " + overlap);
        }

        private static Rectangle creatureBox(Creature creature) {
            return sheetBox(creature.getSprite(creature.getState()), creature.getFacing(), creature.getFeetX(),
                    creature.getFeetY());
        }

        // AC8: eight walking Gravel Eaters above the row and eight emerging ones above them (the
        // sea is below the row), one per facing in each ring.
        private void placeRings() {
            double centreX = player.getFeetX() + 160;
            for (Facing facing : Facing.values()) {
                double angle = Math.PI * 2 * facing.ordinal() / Facing.values().length;
                double x = centreX + Math.cos(angle) * 300;
                double y = Math.sin(angle) * 50;
                CrabFigure walking = new CrabFigure(GRAVEL_EATER, "walk", x, player.getFeetY() - 200 + y, facing, light);
                CrabFigure emerging = new CrabFigure(GRAVEL_EATER, "emerge", x, player.getFeetY() - 380 + y, facing,
                        light);
                walkRing.add(walking);
                emergeRing.add(emerging);
                zone.getFigures().add(walking);
                zone.getFigures().add(emerging);
            }
            FrameCapture.note(NAME + ": AC8 16 Gravel Eaters placed (8 walk sheet, 8 emerge sheet restarted when it "
                    + "ends); figures drawn = " + zone.getFigures().size());
        }

        // Plays a once-only sheet on the walking Gravel Eater; the watch notes the frames shown.
        private void playOnce(String sheet, boolean shoot) {
            // A step runs first and its wait follows: the switch, the whole sheet and 30 more
            // updates, then the note.
            then(duration(sheet) + 32, () -> {
                double millis = watch.start(walker, sheet);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC8 switching the walking Gravel Eater to its %s sheet on the game thread took %.2f ms "
                                + "(at most 50: %b)", NAME, sheet, millis, millis <= 50));
            });
            then(1, () -> {
                FrameCapture.note(NAME + ": AC7 Gravel Eater " + watch.stop(sheet));
                if (shoot) {
                    FrameCapture.request("gravel_eater_death");
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC7 shot gravel_eater_death.png on the death's last frame (%d): %d opaque px (on the "
                                    + "sheet frame, facing LEFT) against %d in the first walk frame = %.1f %% (at least "
                                    + "30 %%: %b)", NAME, walker.getSprite().getCurrentFrame(), deathLast, walkFirst,
                            100.0 * deathLast / walkFirst, deathLast >= 0.3 * walkFirst));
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
                row[0].update();
                walker.update();
                if (rising) {
                    riser.update();
                }
            }
            for (CrabFigure figure : walkRing) {
                figure.update();
            }
            for (CrabFigure figure : emergeRing) {
                figure.update();
                if (figure.getSprite().isFinished()) {
                    figure.getSprite().reset();
                }
            }
            watch.update();
        }
    }
}
