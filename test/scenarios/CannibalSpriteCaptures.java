package scenarios;

import Exile.actors.ActorSprite;
import Exile.actors.Creature;
import Engine.Facing;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Color;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import static scenarios.CrabSpriteCaptures.Crab;
import static scenarios.CrabSpriteCaptures.CrabFigure;
import static scenarios.CrabSpriteCaptures.Sheet;
import static scenarios.CrabSpriteCaptures.colourStats;
import static scenarios.CrabSpriteCaptures.cutTextureStats;
import static scenarios.CrabSpriteCaptures.extractRoot;
import static scenarios.CrabSpriteCaptures.extractRootSource;
import static scenarios.CrabSpriteCaptures.flatGreyShare;
import static scenarios.CrabSpriteCaptures.readImage;
import static scenarios.CrabSpriteCaptures.readText;
import static scenarios.CrabSpriteCaptures.sheetBox;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.paintGroundAround;

// The capture scenarios shared by the Cannibals of The Coast (specs 141, 142, 143, 147 and 150): each kind's
// sprites rendered by the same pipeline from the game's files, measured against other figures and
// shown in the Twilight Strand. Each spec gives only its kind's values (a Kind) and registers
// Facings and InZone with it. Shares its measures and figures with the crabs' scenarios
// (CrabSpriteCaptures).
final class CannibalSpriteCaptures {
    private CannibalSpriteCaptures() {
    }

    // The sheet AC7 shoots on its last frame, played after the other once-only sheets.
    private static final String DEATH = "death";

    // A figure the Cannibal is measured against: its name in the notes, its sheet, the title of
    // its row in the facings picture, the {min, max} of the Cannibal's height over its own, and the
    // Cannibal's own sheet the height is read on (walk, or idle against an idle).
    record Compare(String name, Crab crab, String sheet, String title, double min, double max, String own) {
        Compare(String name, Crab crab, String sheet, String title, double min, double max) {
            this(name, crab, sheet, title, min, max, "walk");
        }

        boolean holds(double ratio) {
            return ratio >= min && ratio <= max;
        }

        String range() {
            return String.format(Locale.ROOT, "%.2f..%.2f", min, max);
        }
    }

    // One item a Cannibal holds: the glTF part's name, the bone it is fixed to, its files read back
    // ({kind, game path}) and its wanted triangle count (0: only more than 0).
    record Held(String part, String bone, String[][] files, int triangles) {
    }

    // One held item left out of a second render of the walk and attack clips (renders is that
    // render's file prefix under the extract folder; texture the item's colour texture there):
    // comparing the two tells, pixel by pixel, where the item shows in the frames drawn. regenerate
    // is the commands that make that render, written out when it is missing.
    record Without(String part, String renders, String texture, String regenerate) {
        // The line for a render not found: without it every count would only read 0.
        void noteMissing(String scenario, java.io.File file) {
            FrameCapture.note("MISSING no-item render: " + file.getPath() + " (" + scenario + ", the " + part
                    + " left out); regenerate it with: " + regenerate);
        }
    }

    // One kind of Cannibal. prefix names the scenarios and shots; label and pronoun are the notes'
    // words for it; name is the row's Name; rowText is AC1's row line after "ModelSizeMultiplier
    // ..."; held are the items in its hands; parts are the glTF's mesh names wanted; gltf and
    // renders are the export's files under the extract folder; contactMillis is the .ao's contact
    // event of the attack sheet's clip (attackMillis long); compares[0] is the figure of the
    // picture's first row and of the zone's row, and every compare is one AC5 size check. cast (or
    // null) is a looping sheet held on frame 0 facing DOWN in the zone's row, played by the second
    // ring of the speed check (idle without it) and checked to wrap. redAbove (or null) is a figure
    // whose walk frame 0 red-over-blue must be at least 5 above this one's (a recolour); speed is
    // the criterion the load, speed and switch lines are logged under. without (or null) is a held
    // item measured and marked in the facings picture (rows 4 and 5).
    record Kind(String prefix, Crab crab, String label, String pronoun, String name, String rowText, List<Held> held,
                List<String> parts, String gltf, String renders, double contactMillis, int attackMillis,
                Compare[] compares, String cast, Crab redAbove, String speed, Without without) {
        // A kind built one named step at a time (cast, redAbove and without stay null unless given).
        static Builder of(String prefix, Crab crab) {
            return new Builder(prefix, crab);
        }

        static final class Builder {
            private final String prefix;
            private final Crab crab;
            private String label;
            private String pronoun;
            private String name;
            private String rowText;
            private List<Held> held = List.of();
            private List<String> parts = List.of();
            private String gltf;
            private String renders;
            private double contactMillis;
            private int attackMillis;
            private Compare[] compares = new Compare[0];
            private String cast;
            private Crab redAbove;
            private String speed;
            private Without without;

            private Builder(String prefix, Crab crab) {
                this.prefix = prefix;
                this.crab = crab;
            }

            // The notes' words for it and the row's Name.
            Builder words(String label, String pronoun, String name) {
                this.label = label;
                this.pronoun = pronoun;
                this.name = name;
                return this;
            }

            // AC1's row line after "ModelSizeMultiplier ...".
            Builder row(String rowText) {
                this.rowText = rowText;
                return this;
            }

            Builder held(Held... held) {
                this.held = List.of(held);
                return this;
            }

            // The glTF's mesh names wanted.
            Builder parts(String... parts) {
                this.parts = List.of(parts);
                return this;
            }

            // The export's glTF and the renders' file prefix, under the extract folder.
            Builder export(String gltf, String renders) {
                this.gltf = gltf;
                this.renders = renders;
                return this;
            }

            // The .ao's contact event of the attack sheet's clip, and the clip's length (ms).
            Builder contact(double contactMillis, int attackMillis) {
                this.contactMillis = contactMillis;
                this.attackMillis = attackMillis;
                return this;
            }

            Builder compares(Compare... compares) {
                this.compares = compares;
                return this;
            }

            Builder cast(String cast) {
                this.cast = cast;
                return this;
            }

            Builder redAbove(Crab redAbove) {
                this.redAbove = redAbove;
                return this;
            }

            // The criterion the load, speed and switch lines are logged under.
            Builder speed(String speed) {
                this.speed = speed;
                return this;
            }

            // A held item to find in the frames by a second render without it, and the commands
            // that make that render.
            Builder without(String part, String renders, String texture, String regenerate) {
                this.without = new Without(part, renders, texture, regenerate);
                return this;
            }

            Kind build() {
                return new Kind(prefix, crab, label, pronoun, name, rowText, held, parts, gltf, renders, contactMillis,
                        attackMillis, compares, cast, redAbove, speed, without);
            }
        }

        // AC3's contact frame of the attack sheet: round(contact / length x (frameCount - 1)).
        int contactFrame(int frameCount) {
            return (int) Math.round(contactMillis / attackMillis * (frameCount - 1));
        }

        Compare rowFigure() {
            return compares[0];
        }

        // The clip the attack sheet was rendered from ("attack1"), from the clip table.
        String attackClip() {
            return clipFor("attack");
        }

        // The clip a sheet was rendered from, from the clip table.
        String clipFor(String name) {
            for (String[] sheet : crab.clips()) {
                if (sheet[0].equals(name)) {
                    return clipOf(sheet);
                }
            }
            return "?";
        }

        // The sheets played once (not looping), the death last.
        List<String> onceSheets() {
            List<String> once = new ArrayList<>();
            for (String[] sheet : crab.clips()) {
                if (!CrabSpriteCaptures.loops(sheet) && !sheet[0].equals(DEATH)) {
                    once.add(sheet[0]);
                }
            }
            once.add(DEATH);
            return once;
        }
    }

    // A render of a clip without a kind's left-out item, as make_sprites.py wrote it (untrimmed).
    record Bare(BufferedImage image, int width, int height, int anchorX, int anchorY) {
        // How far apart (in one channel) a pixel and the render without the item may be and still
        // count as the same: the two renders differ only where the item is (and on its edges).
        static final int ITEM_STEP = 24;
        // The colour the facings picture paints the item's visible pixels with.
        static final Color MARK = new Color(255, 140, 0);

        // The render of the clip a kind's sheet was made from, without the item.
        static java.io.File file(Kind kind, String sheet) {
            return new java.io.File(kind.crab().dir(), kind.without().renders() + kind.clipFor(sheet) + ".png");
        }

        // null when the render or its settings are not found.
        static Bare load(java.io.File png) {
            Properties settings = new Properties();
            java.io.File properties = new java.io.File(png.getPath().replace(".png", ".properties"));
            try (java.io.Reader reader = new java.io.FileReader(properties)) {
                settings.load(reader);
            } catch (java.io.IOException e) {
                return null;
            }
            BufferedImage image = readImage(png);
            return image == null ? null : new Bare(image, number(settings, "frameWidth"),
                    number(settings, "frameHeight"), number(settings, "anchorX"), number(settings, "anchorY"));
        }

        // The pixel at a frame's (x, y) counted from its top left, see-through outside it.
        private int pixel(int frame, Facing facing, int x, int y) {
            if (x < 0 || y < 0 || x >= width || y >= height) {
                return 0;
            }
            return image.getRGB(frame * width + x, facing.ordinal() * height + y);
        }

        // How many of a sheet frame's pixels are the item: opaque in the sheet and, at the same
        // place from the feet, see-through here or a channel more than ITEM_STEP apart. figure (or
        // null) gets the frame with those pixels painted MARK; sums (or null) adds their r, g, b
        // and count.
        int itemPixels(Sheet sheet, int frame, Facing facing, BufferedImage figure, double[] sums) {
            int left = frame * sheet.width();
            int top = facing.ordinal() * sheet.height();
            int count = 0;
            for (int y = 0; y < sheet.height(); y++) {
                for (int x = 0; x < sheet.width(); x++) {
                    int argb = sheet.image().getRGB(left + x, top + y);
                    boolean item = false;
                    if ((argb >>> 24) >= 128) {
                        int other = pixel(frame, facing, x - sheet.anchorX() + anchorX, y - sheet.anchorY() + anchorY);
                        item = (other >>> 24) < 128 || channelGap(argb, other) > ITEM_STEP;
                    }
                    if (item) {
                        count++;
                        if (sums != null) {
                            sums[0] += (argb >> 16) & 255;
                            sums[1] += (argb >> 8) & 255;
                            sums[2] += argb & 255;
                            sums[3]++;
                        }
                    }
                    if (figure != null) {
                        figure.setRGB(x, y, item ? MARK.getRGB() : argb);
                    }
                }
            }
            return count;
        }

        // The largest gap between two colours' red, green or blue.
        private static int channelGap(int one, int two) {
            int gap = 0;
            for (int shift = 0; shift <= 16; shift += 8) {
                gap = Math.max(gap, Math.abs(((one >> shift) & 255) - ((two >> shift) & 255)));
            }
            return gap;
        }
    }

    // The clip name of a sheet ("attack1" for attack), from the clip table.
    private static String clipOf(String[] sheet) {
        return sheet[1].substring(0, sheet[1].indexOf(' '));
    }

    private static int number(Properties settings, String key) {
        return ActorSprite.number(settings, key);
    }

    private static String plain(double value) {
        return BigDecimal.valueOf(value).stripTrailingZeros().toPlainString();
    }

    // Share (%) of an area's opaque pixels that are cyan (blue and green each 60 or more above red):
    // the colour behind a texture's cut-out texels, drawn where the alpha cut should hide it.
    static double cyanShare(BufferedImage image, int x0, int y0, int width, int height) {
        int opaque = 0;
        int cyan = 0;
        for (int y = y0; y < y0 + height; y++) {
            for (int x = x0; x < x0 + width; x++) {
                int argb = image.getRGB(x, y);
                if ((argb >>> 24) < 128) {
                    continue;
                }
                int red = (argb >> 16) & 255;
                int green = (argb >> 8) & 255;
                int blue = argb & 255;
                opaque++;
                cyan += blue - red >= 60 && green - red >= 60 ? 1 : 0;
            }
        }
        return opaque == 0 ? 0 : 100.0 * cyan / opaque;
    }

    // AC1-AC5: the source files, the parts exported, the six sheets' settings, the picture, the
    // colours and the size against the other figures.
    static class Facings implements CaptureScenario {
        private static final int MIN_CELL = 160;
        // Rows 4 and 5 label each figure with its count ("DOWN_RIGHT: torch 167 px"), wider than
        // a facing's name alone.
        private static final int MARKED_CELL = 196;
        private static final int HEADER = 40;
        private static final int ROW_LABEL = 30;
        private static final int FACING_LABEL = 22;
        private static final int ROW_GAP = 16;
        private static final int FOOTER = 36;
        private static final Color BACKGROUND = new Color(22, 22, 26);
        private static final Color GROUND = new Color(70, 70, 80);
        // The height the left-out item's colour texture is shown at, under the rows.
        private static final int SWATCH = 160;
        private final Kind kind;
        private final Crab crab;
        private final String name;
        private boolean done;

        Facings(Kind kind) {
            this.kind = kind;
            this.crab = kind.crab();
            this.name = kind.prefix() + "_facings";
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            if (done) {
                game.stop();
                return;
            }
            done = true;
            FrameCapture.note(name + ": AC1 extract root " + extractRoot() + ", from " + extractRootSource());
            CrabSpriteCaptures.noteSource(name, crab);
            FrameCapture.note(name + ": AC1 row " + crab.row() + ": Name \"" + kind.name() + "\", ModelSizeMultiplier "
                    + crab.modelSize() + ", " + kind.rowText());
            noteFilesRead();
            noteParts();
            for (String[] sheet : crab.clips()) {
                noteRender(sheet);
            }
            for (String[] sheet : crab.clips()) {
                CrabSpriteCaptures.noteSheet(name, crab, sheet);
            }
            Compare first = kind.rowFigure();
            Sheet beside = Sheet.load(first.crab(), first.sheet());
            Sheet walk = Sheet.load(crab, "walk");
            Sheet attack = Sheet.load(crab, "attack");
            int contact = kind.contactFrame(attack.count());
            List<Marked> marked = new ArrayList<>();
            if (kind.without() != null) {
                double[] sums = new double[4];
                marked.add(mark(walk, "walk", 0, sums));
                marked.add(mark(attack, "attack", contact, sums));
                noteItemColour(sums);
            }
            drawPicture(beside, walk, attack, marked);
            noteColour(walk);
            noteSize();
        }

        // The frames of rows 2 and 3 with the left-out item's visible pixels painted MARK (one
        // figure per facing), how many there are in each facing, and the sheet they belong to.
        record Marked(Sheet sheet, String label, BufferedImage[] figures, int[] counts) {
        }

        // The left-out item's visible pixels in one frame of a sheet, in each facing (Bare.itemPixels),
        // painted MARK on a copy of the frame; their colours are summed into sums (r, g, b, count).
        private Marked mark(Sheet sheet, String sheetName, int frame, double[] sums) {
            Without without = kind.without();
            java.io.File file = Bare.file(kind, sheetName);
            Bare bare = Bare.load(file);
            if (bare == null) {
                without.noteMissing(name, file);
            }
            int facings = Facing.values().length;
            BufferedImage[] figures = new BufferedImage[facings];
            int[] counts = new int[facings];
            StringBuilder text = new StringBuilder();
            for (Facing facing : Facing.values()) {
                BufferedImage figure = new BufferedImage(sheet.width(), sheet.height(), BufferedImage.TYPE_INT_ARGB);
                int count = bare == null ? 0 : bare.itemPixels(sheet, frame, facing, figure, sums);
                figures[facing.ordinal()] = figure;
                counts[facing.ordinal()] = count;
                text.append(facing.ordinal() == 0 ? "" : ", ").append(facing.name()).append(' ').append(count);
            }
            int shown = 0;
            for (int count : counts) {
                shown += count > 0 ? 1 : 0;
            }
            String label = sheetName + " frame " + frame;
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC3 the %s's visible pixels on %s (this sheet against the same clip rendered without "
                            + "it, %s (found: %b), aligned on the feet; opaque here and see-through there or a channel "
                            + "more than %d apart): %s; shown in %d of %d facings", name, without.part(), label,
                    file.getPath(), bare != null, Bare.ITEM_STEP, text, shown, facings));
            return new Marked(sheet, label, figures, counts);
        }

        // The left-out item's visible pixels' colour against its colour texture's painted pixels.
        private void noteItemColour(double[] sums) {
            Without without = kind.without();
            java.io.File file = new java.io.File(crab.dir(), without.texture());
            BufferedImage texture = readImage(file);
            if (texture == null || sums[3] == 0) {
                FrameCapture.note(name + ": AC3 the " + without.part() + "'s colour: texture " + file + " found: "
                        + (texture != null) + ", visible pixels " + (int) sums[3]);
                return;
            }
            double[] painted = cutTextureStats(texture);
            double r = sums[0] / sums[3];
            double g = sums[1] / sums[3];
            double b = sums[2] / sums[3];
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC3 the %s's colour: its %d visible pixels (walk frame 0 and the attack frame, 8 facings) "
                            + "mean r,g,b %.1f,%.1f,%.1f (blue - red %.1f, brightness %.1f); its colour texture %s "
                            + "(%d x %d) painted pixels mean r,g,b %.1f,%.1f,%.1f (blue - red %.1f, brightness %.1f); "
                            + "render brightness / texture brightness %.3f", name, without.part(), (int) sums[3], r, g,
                    b, b - r, (r + g + b) / 3, file.getPath(), texture.getWidth(), texture.getHeight(), painted[0],
                    painted[1], painted[2], painted[2] - painted[0], painted[3], (r + g + b) / 3 / painted[3]));
        }

        // AC1: every game file read, with where it was read from.
        private void noteFilesRead() {
            String body = crab.ast().substring(0, crab.ast().length() - ".ast".length());
            List<java.io.File> files = new ArrayList<>(List.of(crab.extracted(crab.ao()), crab.extracted(crab.act()),
                    crab.extracted(crab.sm()), crab.extracted(crab.smd()), crab.extracted(crab.ast()),
                    crab.extracted(body + ".amd"), crab.extracted(crab.material()), crab.texturePng()));
            List<String> kinds = new ArrayList<>(List.of(".ao", ".act", ".sm", ".smd", "skeleton", ".amd", ".mat",
                    "texture"));
            for (Held item : kind.held()) {
                for (String[] file : item.files()) {
                    kinds.add(file[0]);
                    files.add(crab.extracted(file[1]));
                }
            }
            StringBuilder text = new StringBuilder();
            boolean all = true;
            for (int i = 0; i < files.size(); i++) {
                text.append(i == 0 ? "" : "; ").append(kinds.get(i)).append(' ').append(files.get(i).getPath())
                        .append(" (found: ").append(files.get(i).isFile()).append(')');
                all &= files.get(i).isFile();
            }
            FrameCapture.note(name + ": AC1 " + kind.label() + " files read: " + text + "; all found: " + all);
        }

        // AC1: the parts in the exported glTF (its mesh names), and each held item's triangles and
        // bone (the "extras" smd_to_gltf.py --attach writes on its mesh).
        private void noteParts() {
            java.io.File file = new java.io.File(crab.dir(), kind.gltf());
            String gltf = readText(file);
            if (gltf == null) {
                FrameCapture.note(name + ": AC1 parts: the glTF is not found: " + file);
                return;
            }
            List<String> names = new ArrayList<>();
            Matcher mesh = Pattern.compile("\\{\"name\":\\s*\"([^\"]+)\",\\s*\"primitives\"").matcher(gltf);
            while (mesh.find()) {
                names.add(mesh.group(1));
            }
            StringBuilder items = new StringBuilder();
            for (Held item : kind.held()) {
                Matcher extras = Pattern.compile("\\{\"name\":\\s*\"" + Pattern.quote(item.part())
                        + "\",\\s*\"primitives\".*?\"extras\":\\s*\\{\"bone\":\\s*\"([^\"]+)\",\\s*\"triangles\":\\s*(\\d+)\\}")
                        .matcher(gltf);
                String bone = extras.find() ? extras.group(1) : "?";
                int triangles = bone.equals("?") ? 0 : Integer.parseInt(extras.group(2));
                String wanted = item.triangles() > 0
                        ? String.format(Locale.ROOT, "%d: %b", item.triangles(), triangles == item.triangles())
                        : "more than 0: " + (triangles > 0);
                items.append(String.format(Locale.ROOT, "; %s: %d triangles (%s), fixed to bone %s (%s: %b)",
                        item.part(), triangles, wanted, bone, item.bone(), bone.equals(item.bone())));
            }
            List<String> parts = kind.parts();
            FrameCapture.note(String.format(Locale.ROOT, "%s: AC1 parts in %s (mesh names): %s; exactly %s: %b%s",
                    name, file.getPath(), names, parts, names.size() == parts.size() && names.containsAll(parts),
                    items));
        }

        // AC1: one sheet's clip, its rig.amd length, the frames rendered and kept, and the
        // --step, read back from make_sprites.py's output (.json next to each render).
        private void noteRender(String[] sheet) {
            String clip = clipOf(sheet);
            int index = java.util.Arrays.asList(crab.clips()).indexOf(sheet);
            java.io.File file = new java.io.File(crab.dir(), kind.renders() + clip + ".json");
            String json = readText(file);
            if (json == null) {
                FrameCapture.note(name + ": AC1 " + sheet[0] + ": render output not found: " + file);
                return;
            }
            int rendered = Integer.parseInt(value(json, "frameCount"));
            int step = Integer.parseInt(value(json, "updatesPerFrame")) / 2;
            int kept = number(ActorSprite.loadSettings(crab.sheets() + sheet[0] + ".properties"), "frameCount");
            double pixelsPerMetre = crab.pixelsPerMetre();
            // ModelSizeMultiplier is a percentage of the project's 80 px per metre.
            double wanted = CrabSpriteCaptures.PIXELS_PER_METRE * crab.modelSize() / 100;
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 sheet %s: clip %s, rig.amd %d ms, %d frames rendered, %d kept (all: %b), --step %d "
                            + "(%s: %b), %.1f px per metre (%s within 0.5: %b)",
                    name, sheet[0], clip, crab.clipMillis()[index], rendered, kept, kept == rendered, step, sheet[3],
                    step == Integer.parseInt(sheet[3]), pixelsPerMetre, plain(wanted),
                    Math.abs(pixelsPerMetre - wanted) <= 0.5));
        }

        // A number written as "key": value in a make_sprites.py .json.
        private static String value(String json, String key) {
            Matcher value = Pattern.compile("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+)").matcher(json);
            return value.find() ? value.group(1) : "0";
        }

        // AC3's picture: the first compared figure's and the Cannibal's first walk frame in each
        // facing, then the Cannibal's attack contact frame in each facing; each figure labelled
        // with its facing.
        // Rows 4 and 5 (marked, when the kind has a left-out item): rows 2 and 3 again with the
        // item's visible pixels painted MARK, then its colour texture as the game file paints it.
        private void drawPicture(Sheet beside, Sheet walk, Sheet attack, List<Marked> marked) {
            int contact = kind.contactFrame(attack.count());
            Compare first = kind.rowFigure();
            String file = first.crab().sheets().substring(first.crab().sheets().lastIndexOf('/') + 1) + first.sheet();
            List<Sheet> rows = new ArrayList<>(List.of(beside, walk, attack));
            List<Integer> frames = new ArrayList<>(List.of(0, 0, contact));
            List<String> labels = new ArrayList<>(List.of("Row 1: " + first.title() + " (" + file + ", frame 0)",
                    "Row 2: the " + kind.label() + " (walk, frame 0)",
                    "Row 3: the " + kind.label() + "'s attack at the contact (frame " + contact + " of 0.."
                            + (attack.count() - 1) + ")"));
            for (int i = 0; i < marked.size(); i++) {
                rows.add(marked.get(i).sheet());
                frames.add(-1);
                labels.add("Row " + (4 + i) + ": row " + (2 + i) + " again, the " + kind.without().part()
                        + "'s visible pixels painted orange (found against a render without it)");
            }
            BufferedImage swatch = marked.isEmpty() ? null
                    : readImage(new java.io.File(crab.dir(), kind.without().texture()));
            int cell = marked.isEmpty() ? MIN_CELL : MARKED_CELL;
            int height = HEADER + FOOTER + (swatch == null ? 0 : ROW_LABEL + SWATCH + ROW_GAP);
            for (Sheet sheet : rows) {
                cell = Math.max(cell, sheet.width() + 8);
                height += ROW_LABEL + sheet.height() + FACING_LABEL + ROW_GAP;
            }
            int facings = Facing.values().length;
            int width = facings * cell;
            BufferedImage picture = new BufferedImage(width, height, BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D graphics = picture.createGraphics();
            Engine.Canvas canvas = new Engine.Canvas(graphics);
            canvas.drawRectangle(0, 0, width, height, BACKGROUND);
            canvas.setFontSize(16);
            for (Facing facing : Facing.values()) {
                canvas.drawString(facing.ordinal() * cell + 6, 26, facing.name(), Color.WHITE);
            }
            int rowTop = HEADER;
            for (int i = 0; i < rows.size(); i++) {
                Sheet sheet = rows.get(i);
                Marked mark = i < 3 ? null : marked.get(i - 3);
                canvas.setFontSize(16);
                canvas.drawString(6, rowTop + 20, labels.get(i), Color.LIGHT_GRAY);
                int feetY = rowTop + ROW_LABEL + sheet.anchorY();
                int bottom = rowTop + ROW_LABEL + sheet.height();
                canvas.setFontSize(13);
                for (Facing facing : Facing.values()) {
                    int left = facing.ordinal() * cell;
                    int x = left + cell / 2 - sheet.anchorX();
                    canvas.drawRectangle(left + 8, feetY, cell - 16, 1, GROUND);
                    if (mark == null) {
                        sheet.frames().draw(canvas, frames.get(i), facing.ordinal(), x, feetY - sheet.anchorY());
                        canvas.drawString(left + 6, bottom + 16, facing.name(), Color.GRAY);
                    } else {
                        canvas.drawImage(mark.figures()[facing.ordinal()], x, feetY - sheet.anchorY());
                        canvas.drawString(left + 6, bottom + 16, facing.name() + ": " + kind.without().part() + " "
                                + mark.counts()[facing.ordinal()] + " px", Color.GRAY);
                    }
                }
                rowTop = bottom + FACING_LABEL + ROW_GAP;
            }
            if (swatch != null) {
                canvas.setFontSize(16);
                String texture = kind.without().texture();
                canvas.drawString(6, rowTop + 20, "The " + kind.without().part() + "'s colour texture, the game file "
                        + texture.substring(texture.lastIndexOf('/') + 1) + " (" + swatch.getWidth() + " x "
                        + swatch.getHeight() + ", shown at " + SWATCH + " px high)", Color.LIGHT_GRAY);
                canvas.drawImage(swatch, 6, rowTop + ROW_LABEL, swatch.getWidth() * SWATCH / swatch.getHeight(),
                        SWATCH);
            }
            canvas.setFontSize(16);
            canvas.drawString(6, height - 12, "At the game's scale (" + plain(crab.pixelsPerMetre())
                    + " px per metre, 1:1); grey line = the feet", Color.GRAY);
            graphics.dispose();
            FrameCapture.save(name, picture);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: shot %s.png: row 1 %s (%s frame 0), row 2 the %s (walk frame 0), "
                            + "row 3 the %s's attack frame %d = round(%.0f / %d x (%d - 1)) (the .ao's contact at "
                            + "%.0f ms of %s's %d ms); columns in Facing order DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, "
                            + "UP_RIGHT, RIGHT, DOWN_RIGHT, each figure labelled",
                    name, name, first.title(), first.sheet(), kind.label(), kind.label(), contact, kind.contactMillis(),
                    kind.attackMillis(), attack.count(), kind.contactMillis(), kind.attackClip(),
                    kind.attackMillis()));
            if (swatch != null) {
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: shot %s.png also has rows 4 and 5 (rows 2 and 3 with the %s's visible pixels painted "
                                + "orange, each facing labelled with their count) and the %s's colour texture %s under them",
                        name, name, kind.without().part(), kind.without().part(), kind.without().texture()));
            }
        }

        // AC4: the texture's painted pixels and cut ones, against the walk frame 0 figures in the 8
        // facings: brightness ratio, red over blue, and flat light grey (a gutter drawn).
        private void noteColour(Sheet walk) {
            BufferedImage texture = readImage(crab.texturePng());
            if (texture == null) {
                FrameCapture.note(name + ": AC4 colour: texture not found: " + crab.texturePng());
                return;
            }
            double[] painted = cutTextureStats(texture);
            int height = walk.image().getHeight();
            double[] drawn = colourStats(walk.image(), 0, 0, walk.width(), height, false);
            double grey = flatGreyShare(walk.image(), 0, 0, walk.width(), height);
            double ratio = drawn[3] / painted[3];
            double redOverBlue = drawn[0] - drawn[2];
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC4 colour texture %s (%d x %d): painted pixels (alpha >= 128, not all three channels 8 or "
                            + "below) %.0f: mean r,g,b %.1f,%.1f,%.1f, brightness %.1f; pixels with alpha below 128: %.0f",
                    name, crab.texturePng(), texture.getWidth(), texture.getHeight(), painted[4], painted[0],
                    painted[1], painted[2], painted[3], painted[5]));
            String figures = String.format(Locale.ROOT,
                    "%s: AC4 colour the 8 %s walk frame 0 figures (alpha >= 128): mean r,g,b %.1f,%.1f,%.1f, "
                            + "brightness %.1f; render brightness / texture brightness %.3f (0.40..0.90: %b); ",
                    name, kind.label(), drawn[0], drawn[1], drawn[2], drawn[3], ratio, ratio >= 0.40 && ratio <= 0.90);
            String greyText = String.format(Locale.ROOT,
                    "flat light grey (max - min <= 10, min >= 110) %.2f %% (at most 3 %%: %b)", grey, grey <= 3);
            if (kind.redAbove() == null) {
                FrameCapture.note(figures + String.format(Locale.ROOT, "mean r - mean b %.1f (at least 12: %b); ",
                        redOverBlue, redOverBlue >= 12) + greyText);
                return;
            }
            // A recolour of another kind's texture: its red over blue is read against that kind's.
            Crab other = kind.redAbove();
            Sheet otherWalk = Sheet.load(other, "walk");
            double[] otherDrawn = colourStats(otherWalk.image(), 0, 0, otherWalk.width(),
                    otherWalk.image().getHeight(), false);
            double otherRedOverBlue = otherDrawn[0] - otherDrawn[2];
            double lower = otherRedOverBlue - redOverBlue;
            double cyan = cyanShare(walk.image(), 0, 0, walk.width(), height);
            String file = other.sheets().substring(other.sheets().lastIndexOf('/') + 1) + "walk";
            FrameCapture.note(figures + String.format(Locale.ROOT,
                    "mean r - mean b %.1f; the %s's (%s frame 0, 8 facings: mean r,g,b %.1f,%.1f,%.1f) %.1f; lower by "
                            + "%.1f (at least 5: %b); ", redOverBlue, other.name(), file, otherDrawn[0], otherDrawn[1],
                    otherDrawn[2], otherRedOverBlue, lower, lower >= 5) + greyText + String.format(Locale.ROOT,
                    "; cyan (b - r >= 60 and g - r >= 60) %.2f %% (at most 1 %%: %b)", cyan, cyan <= 1));
        }

        // AC5: the tallest frame over all facings of each of the Cannibal's sheets compared (walk,
        // and idle when a compare asks), against each compared figure's.
        private void noteSize() {
            Set<String> owns = new LinkedHashSet<>();
            for (Compare compare : kind.compares()) {
                owns.add(compare.own());
            }
            for (String own : owns) {
                Rectangle cannibal = Sheet.load(crab, own).widestAndTallest()[1];
                StringBuilder sizes = new StringBuilder();
                StringBuilder ratios = new StringBuilder();
                for (Compare compare : kind.compares()) {
                    if (!compare.own().equals(own)) {
                        continue;
                    }
                    Rectangle other = Sheet.load(compare.crab(), compare.sheet()).widestAndTallest()[1];
                    double ratio = cannibal.height / (double) other.height;
                    sizes.append(String.format(Locale.ROOT, ", %s %d x %d px", compare.name(), other.width,
                            other.height));
                    ratios.append(String.format(Locale.ROOT, "; %s / %s height %.3f (%s: %b)", kind.label(),
                            compare.name(), ratio, compare.range(), compare.holds(ratio)));
                }
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC5 tallest %s frame over all facings (opaque, alpha >= 128): %s %d x %d px%s%s",
                        name, own, kind.label(), cannibal.width, cannibal.height, sizes, ratios));
            }
        }
    }

    // In the Twilight Strand: the Marauder, the first compared figure walking, a walking Cannibal,
    // a second one held on the attack's contact frame (and a third held on the cast sheet's first
    // frame); then 16 Cannibals for 300 updates; then the walking one's once-only sheets, the death
    // last, and the cast sheet's loop.
    static class InZone extends CurrencyScript {
        // Feet of the compared figure, the walking Cannibal and the held one from the player's, on
        // one line through the player; open sand around each (the attack and death frames reach
        // about 120 px either side of the feet).
        private static final double[][] PLACES = {{230, 0}, {440, 0}, {-290, 0}};
        // The cast figure's feet off the row's line, tried in order until the sand around all of
        // them is open (the Strand's beach is narrow in places).
        private static final double[][] CAST_PLACES = {{0, -220}, {0, 220}, {-450, 0}, {60, -210}, {60, 210}};
        private static final int[] CLEAR_MARGIN = {120, 130, 120, 30};
        // The Marauder's own spot, clear of weeds too.
        private static final int[] PLAYER_MARGIN = {30, 90, 30, 10};
        // AC6's height ratio is read on this walk frame, facing LEFT, of both sheets (the frame
        // shown at the shot changes as they walk).
        private static final int RATIO_FRAME = 0;
        private final Kind kind;
        private final Crab crab;
        private final String name;
        private final String speed;
        private final String[] placed;
        private double[][] places;
        private final List<CrabFigure> walkRing = new ArrayList<>();
        private final List<CrabFigure> secondRing = new ArrayList<>();
        private final CrabSpriteCaptures.OnceWatch watch = new CrabSpriteCaptures.OnceWatch();
        private CrabFigure[] row;
        private CrabFigure walker;
        private Color light;
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private List<Double> measuring;
        // The frames the walking Cannibal shows while it plays the cast sheet (null: not watching).
        private List<Integer> looping;
        // Counted on the sheets off the game thread: how many were read, the attack's frame count,
        // the opaque pixels facing LEFT of the first walk frame and the last death frame, and the
        // opaque heights facing LEFT of the walk frame AC6 compares (the Cannibal's and the compared
        // figure's).
        private int sheetsLoaded;
        private int attackFrames;
        private int walkFirst;
        private int deathLast;
        private int walkHeight;
        private int besideHeight;
        // The left-out item's visible pixels facing LEFT on each walk frame (null: the kind has none).
        private int[] itemLeft;

        InZone(Kind kind) {
            this.kind = kind;
            this.crab = kind.crab();
            this.name = kind.prefix() + "_in_zone";
            this.speed = kind.speed();
            Compare first = kind.rowFigure();
            List<String> names = new ArrayList<>(List.of(first.name() + " (" + first.sheet() + ")",
                    kind.label() + " (walk)", kind.label() + " (attack, held)"));
            if (kind.cast() != null) {
                names.add(kind.label() + " (" + kind.cast() + ", held)");
            }
            this.placed = names.toArray(new String[0]);
            this.places = PLACES;
        }

        // The open sand for the row: the row's line, and the first of CAST_PLACES that fits when
        // the kind has a cast figure. Sets places.
        private CrabSpriteCaptures.OpenSand openSand(double[] spot) {
            double[][] casts = kind.cast() == null ? new double[][]{null} : CAST_PLACES;
            for (int i = 0; i < casts.length; i++) {
                List<double[]> spots = new ArrayList<>(List.of(PLACES));
                if (casts[i] != null) {
                    spots.add(casts[i]);
                }
                places = spots.toArray(new double[0][]);
                CrabSpriteCaptures.OpenSand sand = new CrabSpriteCaptures.OpenSand(zone, places, CLEAR_MARGIN,
                        PLAYER_MARGIN);
                try {
                    double[] found = sand.near(player.getFeetX(), player.getFeetY());
                    spot[0] = found[0];
                    spot[1] = found[1];
                    return sand;
                } catch (IllegalStateException e) {
                    if (i == casts.length - 1) {
                        throw e;
                    }
                }
            }
            throw new IllegalStateException("No place for the row");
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
                loader = new Thread(this::loadSheets, "cannibal-sheets");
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
                        "%s: %s while the %d sheets loaded: %d frames, slowest game frame %.2f ms (under 50: %b)",
                        name, speed, sheetsLoaded, framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                placeRow();
            });
            then(30, () -> {
            });
            then(1, () -> {
                FrameCapture.request(name);
                noteRow();
            });
            then(1, this::placeRings);
            then(1, () -> measuring = new ArrayList<>());
            then(300, () -> {
            });
            then(1, () -> {
                List<Double> frames = measuring;
                measuring = null;
                FrameCapture.note(frameTimeSummary(name + ": " + speed + " 16 " + kind.label() + "s (8 walk sheet, 8 "
                        + secondSheet() + " sheet, one per facing each), the row's " + numberWord(row.length)
                        + " and the Marauder on screen", frames));
                FrameCapture.note(frameLimits(name + ": " + speed, frames));
                for (CrabFigure figure : walkRing) {
                    zone.getFigures().remove(figure);
                }
                for (CrabFigure figure : secondRing) {
                    zone.getFigures().remove(figure);
                }
                walkRing.clear();
                secondRing.clear();
            });
            for (String sheet : kind.onceSheets()) {
                playOnce(sheet, sheet.equals(DEATH));
            }
            if (kind.cast() != null) {
                playLoop(kind.cast());
            }
        }

        // The second ring's sheet in the speed check.
        private String secondSheet() {
            return kind.cast() != null ? kind.cast() : "idle";
        }

        private static String numberWord(int count) {
            return count == 3 ? "three" : count == 4 ? "four" : String.valueOf(count);
        }

        // Updates a Cannibal sheet takes to play once, from its settings only (the picture is read
        // by the loader).
        private int duration(String sheet) {
            Properties settings = ActorSprite.loadSettings(crab.sheets() + sheet + ".properties");
            return number(settings, "frameCount") * number(settings, "updatesPerFrame");
        }

        private void loadSheets() {
            List<String> paths = new ArrayList<>();
            for (String[] sheet : crab.clips()) {
                paths.add(crab.sheets() + sheet[0]);
            }
            Compare first = kind.rowFigure();
            String beside = first.crab().sheets() + first.sheet();
            paths.add(beside);
            for (String path : paths) {
                long start = System.nanoTime();
                ActorSprite.preload(path, light);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: %s sheet %s read (and tinted with the zone's light) on a background thread in %.1f ms",
                        name, speed, path, (System.nanoTime() - start) / 1e6));
            }
            sheetsLoaded = paths.size();
            String sheets = crab.sheets();
            attackFrames = number(ActorSprite.loadSettings(sheets + "attack.properties"), "frameCount");
            walkFirst = CrabSpriteCaptures.InZone.opaqueOf(sheets + "walk", 0);
            deathLast = CrabSpriteCaptures.InZone.opaqueOf(sheets + DEATH, -1);
            walkHeight = CrabSpriteCaptures.InZone.statsOf(sheets + "walk", RATIO_FRAME).box().height;
            besideHeight = CrabSpriteCaptures.InZone.statsOf(beside, RATIO_FRAME).box().height;
            if (kind.without() != null) {
                java.io.File file = Bare.file(kind, "walk");
                Bare bare = Bare.load(file);
                if (bare == null) {
                    kind.without().noteMissing(name, file);
                }
                Sheet walk = Sheet.load(crab, "walk");
                int[] counts = new int[walk.count()];
                for (int frame = 0; frame < counts.length; frame++) {
                    counts[frame] = bare == null ? 0 : bare.itemPixels(walk, frame, Facing.LEFT, null, null);
                }
                itemLeft = counts;
            }
        }

        // The player stopped facing right; the compared figure and the walking Cannibal right of
        // him facing LEFT, the held Cannibal left of him facing RIGHT (and the cast one above him
        // facing DOWN), all on open sand (the player too).
        private void placeRow() {
            double[] place = new double[2];
            CrabSpriteCaptures.OpenSand sand = openSand(place);
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Facing.RIGHT);
            Compare first = kind.rowFigure();
            Crab[] kinds = {first.crab(), crab, crab, crab};
            String[] sheets = {first.sheet(), "walk", "attack", kind.cast()};
            Facing[] facings = {Facing.LEFT, Facing.LEFT, Facing.RIGHT, Facing.DOWN};
            row = new CrabFigure[places.length];
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < places.length; i++) {
                double[] offset = places[i];
                row[i] = new CrabFigure(kinds[i], sheets[i], place[0] + offset[0], place[1] + offset[1], facings[i],
                        light);
                zone.getFigures().add(row[i]);
                double distance = Math.hypot(offset[0], offset[1]);
                text.append(String.format(Locale.ROOT, "; the %s at (%+.0f, %+.0f) facing %s = %.0f px anchor to "
                        + "anchor (200..450: %b)", placed[i], offset[0], offset[1], facings[i], distance,
                        distance >= 200 && distance <= 450));
            }
            walker = row[1];
            row[2].hold(kind.contactFrame(attackFrames));
            if (kind.cast() != null) {
                row[3].hold(0);
            }
            game.getMouse().placeAt(160, 900);
            boolean sameY = true;
            for (double[] offset : places) {
                sameY &= offset[1] == 0;
            }
            String line = sameY ? "all on one line through the player (same y)"
                    : "the first three on one line through the player (same y), the " + kind.cast() + " one off it";
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: player (the Marauder) at (%.0f, %.0f) facing RIGHT%s; %s; all on open ground: %b",
                    name, place[0], place[1], text, line, sand.isOpen(place[0], place[1])));
        }

        // AC6: opaque heights of the frames shown, the height ratio read on the same walk frame of
        // both sheets, and the boxes the figures stay in.
        private void noteRow() {
            int marauder = player.getShownHeight();
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < row.length; i++) {
                text.append(String.format(Locale.ROOT, ", %s %d px (frame %d)", placed[i], row[i].getShownHeight(),
                        row[i].getFrame()));
            }
            Compare first = kind.rowFigure();
            double ratio = walkHeight / (double) besideHeight;
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC6 shot %s.png, the held %s on attack frame %d (the AC3 contact frame); opaque heights "
                            + "of the frames shown (alpha >= 128): Marauder %d px%s; read on walk frame %d facing LEFT "
                            + "of each sheet: %s %d px, %s %d px; walking %s / %s %.3f (%s: %b)",
                    name, name, kind.label(), row[2].getFrame(), marauder, text, RATIO_FRAME, placed[1], walkHeight,
                    placed[0], besideHeight, kind.label(), first.name(), ratio, first.range(), first.holds(ratio)));
            if (itemLeft != null) {
                boolean every = true;
                for (int count : itemLeft) {
                    every &= count > 0;
                }
                int shown = row[1].getFrame();
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC6 the walking %s's %s: visible pixels facing LEFT on each walk frame (the sheet against "
                                + "%s, the clip rendered without it) %s; on the frame shown at the shot (%d) %d; "
                                + "shown on every walk frame: %b", name, kind.label(), kind.without().part(),
                        Bare.file(kind, "walk").getPath(), java.util.Arrays.toString(itemLeft), shown,
                        shown < itemLeft.length ? itemLeft[shown] : 0, every));
            }
            List<Rectangle> boxes = new ArrayList<>(List.of(creatureBox(player)));
            List<String> names = new ArrayList<>(List.of("Marauder"));
            for (int i = 0; i < row.length; i++) {
                boxes.add(row[i].getBox());
                names.add(placed[i]);
            }
            boolean overlap = false;
            StringBuilder list = new StringBuilder();
            for (int i = 0; i < boxes.size(); i++) {
                list.append(i == 0 ? "" : "; ").append(names.get(i)).append(' ').append(box(boxes.get(i)));
                for (int j = i + 1; j < boxes.size(); j++) {
                    overlap |= boxes.get(i).intersects(boxes.get(j));
                }
            }
            FrameCapture.note(name + ": AC6 opaque boxes (world px; a playing sheet's box holds every frame of it, the "
                    + "held one's its frame): " + list + "; any two overlap: " + overlap);
        }

        private static Rectangle creatureBox(Creature creature) {
            return sheetBox(creature.getSprite(creature.getState()), creature.getFacing(), creature.getFeetX(),
                    creature.getFeetY());
        }

        // The speed check: eight walking Cannibals above the row and eight on the second sheet
        // above them (the sea is below the row), one per facing in each ring.
        private void placeRings() {
            double centreX = player.getFeetX() + 160;
            for (Facing facing : Facing.values()) {
                double angle = Math.PI * 2 * facing.ordinal() / Facing.values().length;
                double x = centreX + Math.cos(angle) * 300;
                double y = Math.sin(angle) * 50;
                CrabFigure walking = new CrabFigure(crab, "walk", x, player.getFeetY() - 220 + y, facing, light);
                CrabFigure second = new CrabFigure(crab, secondSheet(), x, player.getFeetY() - 400 + y, facing, light);
                walkRing.add(walking);
                secondRing.add(second);
                zone.getFigures().add(walking);
                zone.getFigures().add(second);
            }
            FrameCapture.note(name + ": " + speed + " 16 " + kind.label() + "s placed (8 walk sheet, 8 " + secondSheet()
                    + " sheet, one per facing each); figures drawn = " + zone.getFigures().size());
        }

        // Plays a once-only sheet on the walking Cannibal; the watch notes the frames shown.
        private void playOnce(String sheet, boolean shoot) {
            // A step runs first and its wait follows: the switch, the whole sheet and 30 more
            // updates, then the note.
            then(duration(sheet) + 32, () -> {
                double millis = watch.start(walker, sheet);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: %s switching the walking %s to %s %s sheet on the game thread took %.2f ms "
                                + "(at most 50: %b)", name, speed, kind.label(), kind.pronoun(), sheet, millis,
                        millis <= 50));
            });
            then(1, () -> {
                FrameCapture.note(name + ": AC7 " + kind.label() + " " + watch.stop(sheet));
                if (shoot) {
                    String shot = kind.prefix() + "_death";
                    FrameCapture.request(shot);
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC7 shot %s.png on the death's last frame (%d): %d opaque px (on the "
                                    + "sheet frame, facing LEFT) against %d in the first walk frame = %.1f %% (at least "
                                    + "30 %%: %b)", name, shot, walker.getSprite().getCurrentFrame(), deathLast,
                            walkFirst, 100.0 * deathLast / walkFirst, deathLast >= 0.3 * walkFirst));
                }
            });
            then(1, () -> {
            });
        }

        // Plays a looping sheet on the walking Cannibal for three rounds and notes every frame
        // shown: it must wrap from its last frame back to 0.
        private void playLoop(String sheet) {
            int updates = 3 * duration(sheet);
            then(updates, () -> {
                long start = System.nanoTime();
                walker.show(sheet);
                double millis = (System.nanoTime() - start) / 1e6;
                looping = new ArrayList<>(List.of(walker.getSprite().getCurrentFrame()));
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: %s switching the walking %s to %s %s sheet on the game thread took %.2f ms "
                                + "(at most 50: %b)", name, speed, kind.label(), kind.pronoun(), sheet, millis,
                        millis <= 50));
            });
            then(1, () -> {
                List<Integer> frames = looping;
                looping = null;
                ActorSprite sprite = walker.getSprite();
                int last = sprite.getFrameCount() - 1;
                int wraps = 0;
                for (int i = 1; i < frames.size(); i++) {
                    wraps += frames.get(i - 1) == last && frames.get(i) == 0 ? 1 : 0;
                }
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC7 %s %s (%d frames x %d updates, looping %b) for 3 x %d x %d = %d updates: frames shown "
                                + "(the switch, then after each update) %s; wraps from %d back to 0: %d (at least 2: %b)",
                        name, kind.label(), sheet, sprite.getFrameCount(), sprite.getUpdatesPerFrame(),
                        Boolean.parseBoolean(ActorSprite.loadSettings(crab.sheets() + sheet + ".properties")
                                .getProperty("looping")), sprite.getFrameCount(), sprite.getUpdatesPerFrame(), updates, frames,
                        last, wraps, wraps >= 2));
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
            for (CrabFigure figure : walkRing) {
                figure.update();
            }
            for (CrabFigure figure : secondRing) {
                figure.update();
            }
            watch.update();
            if (looping != null) {
                looping.add(walker.getSprite().getCurrentFrame());
            }
        }
    }
}
