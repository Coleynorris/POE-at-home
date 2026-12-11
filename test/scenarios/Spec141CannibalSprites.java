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

// The capture scenarios of spec 141-male-cannibal-sprites: sprites for the male Cannibal of The
// Coast with his club (the four first body parts of T:monstersegments r28, the club fixed to
// R_Weapon, the texture's alpha cut honoured). Facings and InZone take the kind of Cannibal, so
// the female's scenarios (Spec142FemaleCannibalSprites) run the same code. Shares its measures and
// figures with the crabs' scenarios (CrabSpriteCaptures).
public final class Spec141CannibalSprites {
    private Spec141CannibalSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_male_facings", () -> new Facings(MALE));
        registry.register("cannibal_male_in_zone", () -> new InZone(MALE));
    }

    // A figure the Cannibal is measured against: its name in the notes, its sheet, the title of
    // its row in the facings picture, and the {min, max} of the Cannibal's height over its own.
    record Compare(String name, Crab crab, String sheet, String title, double min, double max) {
        boolean holds(double ratio) {
            return ratio >= min && ratio <= max;
        }

        String range() {
            return String.format(Locale.ROOT, "%.2f..%.2f", min, max);
        }
    }

    // One kind of Cannibal. prefix names the scenarios and shots; label and pronoun are the notes'
    // words for it; rowText is AC1's row line after "ModelSizeMultiplier ..."; weaponFiles are
    // {kind, game path} of the weapon's files read back; weaponTriangles is the weapon's wanted
    // triangle count (0: only more than 0); parts are the glTF's mesh names wanted; gltf and renders
    // are the export's files under the extract folder; contactMillis is the .ao's contact event of
    // attack1 (attackMillis long); compares[0] is the figure of the picture's first row and of the
    // zone's row, and every compare is one AC5 size check.
    record Kind(String prefix, Crab crab, String label, String pronoun, String rowText, String[][] weaponFiles,
                String weaponPart, int weaponTriangles, List<String> parts, String gltf, String renders,
                double contactMillis, int attackMillis, Compare[] compares) {
        // AC3's contact frame of the attack sheet: round(contact / length x (frameCount - 1)).
        int contactFrame(int frameCount) {
            return (int) Math.round(contactMillis / attackMillis * (frameCount - 1));
        }

        Compare rowFigure() {
            return compares[0];
        }
    }

    // The six sheets: file name, the clip of malecannibal.act's default stance it was rendered
    // from (Idle = "idle", Run = "walk,walk1", Melee = "attack1,...", TakeHit = "flinch",
    // Death = "soul_suck, ...", Throw = "throw"), AC2's fewest frames, the make_sprites.py
    // --step, AC2's most frames.
    private static final String[][] CLIPS = {
            {"idle", "idle (Idle)", "25", "3", "35"},
            {"walk", "walk (Run)", "8", "3", "14"},
            {"attack", "attack1 (Melee)", "11", "3", "17"},
            {"flinch", "flinch (TakeHit)", "5", "3", "10"},
            {"death", "soul_suck (Death)", "15", "3", "23"},
            {"throw", "throw (Throw)", "9", "3", "16"},
    };

    // rig.amd's animation_time of those clips, in order (ms).
    private static final int[] CLIP_MILLIS = {3000, 1000, 1333, 666, 1833, 1166};

    private static final String MODEL = "Art/Models/MONSTERS/Cannibals/male/";

    // T:monstervarieties r2964: Name "Cannibal", ModelSizeMultiplier 100, AOFiles Male_Cannibal.ao,
    // ACTFiles MaleCannibal.act. The .ao names rig.amd, rig.ast and male_cannibal.sm, with no
    // scale line; the .sm names rig_101b0b2d.smd and the material.
    static final Crab CANNIBAL = new Crab("Cannibal", "poe/cannibal/cannibal_male_",
            "T:monstervarieties r2964 Metadata/Monsters/Cannibal/CannibalMale", 100,
            CrabSpriteCaptures.PIXELS_PER_METRE, "out/m05_cannibal/", CLIPS,
            "Metadata/Monsters/Cannibal/Male_Cannibal.ao", "Metadata/Monsters/Cannibal/MaleCannibal.act",
            MODEL + "male_cannibal.sm", MODEL + "Rig_101b0b2d.smd", MODEL + "Rig.ast",
            "Art/Textures/Monsters/Cannibals/malemergecnmalemerge_specs.mat",
            "Art/Textures/Monsters/Cannibals/malemerge_colour.dds", CLIP_MILLIS, 1,
            new double[]{0, Double.MAX_VALUE});

    // The Strand's Drowned (T:monstervarieties r1207, ModelSizeMultiplier 100): only its walk
    // sheet is drawn next to the Cannibal.
    static final Crab DROWNED = Crab.sheetsOnly("Drowned", "poe/zombie/zombie_",
            "T:monstervarieties r1207 Metadata/Monsters/ZombieDismember/ZombieDrowned1");
    static final String DROWNED_WALK = "walk1";

    // The club: T:monstervarieties r2964 Weapon1_ItemVisualIdentityKeys CannibalMace_ =
    // T:itemvisualidentity r14873, whose AOFile2 is this fixed mesh.
    private static final String CLUB = "Art/Models/Items/Weapons/Monsters/CannibalClub/CannibalClub.fmt";

    // The male Cannibal: the first choice of each group of T:monstersegments r28 CannibalMale and
    // the club; the .ao's attack1 "contact" event at 0.766 s of the clip's 1333 ms; measured against
    // the Drowned (spec 141 AC5, AC6: 0.80 to 1.35).
    static final Kind MALE = new Kind("cannibal_male", CANNIBAL, "Cannibal", "his",
            "Weapon1_ItemVisualIdentityKeys CannibalMace_ (T:itemvisualidentity r14873, AOFile2 " + CLUB
                    + "), MonsterSegmentsKey CannibalMale (T:monstersegments r28)",
            new String[][]{{"club .fmt", CLUB},
                    {"club .mat", "Art/Models/Items/Weapons/Monsters/CannibalClub/Textures/CannibalClubc.mat"},
                    {"club texture", "tex/art/models/items/weapons/monsters/cannibalclub/textures/"
                            + "cannibalclub_colour_dxt5.png"}},
            "club", 0, List.of("arms02Shape", "legs02Shape", "skirt02Shape", "torso02Shape", "club"),
            "models/cannibal_male.gltf", "sprites/cannibal_male_", 766, 1333,
            new Compare[]{new Compare("Drowned", DROWNED, DROWNED_WALK, "the Strand's Drowned", 0.80, 1.35)});

    // The clip name of a sheet ("attack1" for attack), from the clip table.
    private static String clipOf(String[] sheet) {
        return sheet[1].substring(0, sheet[1].indexOf(' '));
    }

    private static int number(Properties settings, String key) {
        return ActorSprite.number(settings, key);
    }

    // AC1-AC5: the source files, the parts exported, the six sheets' settings, the picture, the
    // colours and the size against the other figures.
    static class Facings implements CaptureScenario {
        private static final int MIN_CELL = 160;
        private static final int HEADER = 40;
        private static final int ROW_LABEL = 30;
        private static final int FACING_LABEL = 22;
        private static final int ROW_GAP = 16;
        private static final int FOOTER = 36;
        private static final Color BACKGROUND = new Color(22, 22, 26);
        private static final Color GROUND = new Color(70, 70, 80);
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
            FrameCapture.note(name + ": AC1 row " + crab.row() + ": Name \"Cannibal\", ModelSizeMultiplier "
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
            drawPicture(beside, walk, attack);
            noteColour(walk);
            noteSize(walk);
        }

        // AC1: every game file read, with where it was read from.
        private void noteFilesRead() {
            String body = crab.ast().substring(0, crab.ast().length() - ".ast".length());
            List<java.io.File> files = new ArrayList<>(List.of(crab.extracted(crab.ao()), crab.extracted(crab.act()),
                    crab.extracted(crab.sm()), crab.extracted(crab.smd()), crab.extracted(crab.ast()),
                    crab.extracted(body + ".amd"), crab.extracted(crab.material()), crab.texturePng()));
            List<String> kinds = new ArrayList<>(List.of(".ao", ".act", ".sm", ".smd", "skeleton", ".amd", ".mat",
                    "texture"));
            for (String[] weapon : kind.weaponFiles()) {
                kinds.add(weapon[0]);
                files.add(crab.extracted(weapon[1]));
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

        // AC1: the parts in the exported glTF (its mesh names), and the weapon's triangles and
        // bone (the "extras" smd_to_gltf.py --attach writes on it).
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
            Matcher weapon = Pattern.compile("\"extras\":\\s*\\{\"bone\":\\s*\"([^\"]+)\",\\s*\"triangles\":\\s*(\\d+)\\}")
                    .matcher(gltf);
            String bone = weapon.find() ? weapon.group(1) : "?";
            int triangles = bone.equals("?") ? 0 : Integer.parseInt(weapon.group(2));
            String wanted = kind.weaponTriangles() > 0
                    ? String.format(Locale.ROOT, "%d: %b", kind.weaponTriangles(), triangles == kind.weaponTriangles())
                    : "more than 0: " + (triangles > 0);
            List<String> parts = kind.parts();
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 parts in %s (mesh names): %s; exactly %s: %b; %s: %d triangles (%s), "
                            + "fixed to bone %s (R_Weapon: %b)",
                    name, file.getPath(), names, parts, names.size() == parts.size() && names.containsAll(parts),
                    kind.weaponPart(), triangles, wanted, bone, bone.equals("R_Weapon")));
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
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 sheet %s: clip %s, rig.amd %d ms, %d frames rendered, %d kept (all: %b), --step %d "
                            + "(3: %b), %.1f px per metre (80 within 0.5: %b)",
                    name, sheet[0], clip, crab.clipMillis()[index], rendered, kept, kept == rendered, step, step == 3,
                    pixelsPerMetre, Math.abs(pixelsPerMetre - 80) <= 0.5));
        }

        // A number written as "key": value in a make_sprites.py .json.
        private static String value(String json, String key) {
            Matcher value = Pattern.compile("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+)").matcher(json);
            return value.find() ? value.group(1) : "0";
        }

        // AC3's picture: the first compared figure's and the Cannibal's first walk frame in each
        // facing, then the Cannibal's attack contact frame in each facing; each figure labelled
        // with its facing.
        private void drawPicture(Sheet beside, Sheet walk, Sheet attack) {
            int contact = kind.contactFrame(attack.count());
            Compare first = kind.rowFigure();
            String file = first.crab().sheets().substring(first.crab().sheets().lastIndexOf('/') + 1) + first.sheet();
            Sheet[] rows = {beside, walk, attack};
            int[] frames = {0, 0, contact};
            String[] labels = {"Row 1: " + first.title() + " (" + file + ", frame 0)",
                    "Row 2: the " + kind.label() + " (walk, frame 0)",
                    "Row 3: the " + kind.label() + "'s attack at the contact (frame " + contact + " of 0.."
                            + (attack.count() - 1) + ")"};
            int cell = MIN_CELL;
            int height = HEADER + FOOTER;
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
            for (int i = 0; i < rows.length; i++) {
                Sheet sheet = rows[i];
                canvas.setFontSize(16);
                canvas.drawString(6, rowTop + 20, labels[i], Color.LIGHT_GRAY);
                int feetY = rowTop + ROW_LABEL + sheet.anchorY();
                int bottom = rowTop + ROW_LABEL + sheet.height();
                canvas.setFontSize(13);
                for (Facing facing : Facing.values()) {
                    int left = facing.ordinal() * cell;
                    canvas.drawRectangle(left + 8, feetY, cell - 16, 1, GROUND);
                    sheet.frames().draw(canvas, frames[i], facing.ordinal(), left + cell / 2 - sheet.anchorX(),
                            feetY - sheet.anchorY());
                    canvas.drawString(left + 6, bottom + 16, facing.name(), Color.GRAY);
                }
                rowTop = bottom + FACING_LABEL + ROW_GAP;
            }
            canvas.setFontSize(16);
            canvas.drawString(6, height - 12, "At the game's scale (80 px per metre, 1:1); grey line = the feet",
                    Color.GRAY);
            graphics.dispose();
            FrameCapture.save(name, picture);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: shot %s.png: row 1 %s (%s frame 0), row 2 the %s (walk frame 0), "
                            + "row 3 the %s's attack frame %d = round(%.0f / %d x (%d - 1)) (the .ao's contact at "
                            + "%.0f ms of attack1's %d ms); columns in Facing order DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, "
                            + "UP_RIGHT, RIGHT, DOWN_RIGHT, each figure labelled",
                    name, name, first.title(), first.sheet(), kind.label(), kind.label(), contact, kind.contactMillis(),
                    kind.attackMillis(), attack.count(), kind.contactMillis(), kind.attackMillis()));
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
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC4 colour the 8 %s walk frame 0 figures (alpha >= 128): mean r,g,b %.1f,%.1f,%.1f, "
                            + "brightness %.1f; render brightness / texture brightness %.3f (0.40..0.90: %b); mean r - "
                            + "mean b %.1f (at least 12: %b); flat light grey (max - min <= 10, min >= 110) %.2f %% "
                            + "(at most 3 %%: %b)",
                    name, kind.label(), drawn[0], drawn[1], drawn[2], drawn[3], ratio, ratio >= 0.40 && ratio <= 0.90,
                    redOverBlue, redOverBlue >= 12, grey, grey <= 3));
        }

        // AC5: the tallest walk frame over all facings, the Cannibal's and each compared figure's.
        private void noteSize(Sheet walk) {
            Rectangle cannibal = walk.widestAndTallest()[1];
            StringBuilder sizes = new StringBuilder();
            StringBuilder ratios = new StringBuilder();
            for (Compare compare : kind.compares()) {
                Rectangle other = Sheet.load(compare.crab(), compare.sheet()).widestAndTallest()[1];
                double ratio = cannibal.height / (double) other.height;
                sizes.append(String.format(Locale.ROOT, ", %s %d x %d px", compare.name(), other.width, other.height));
                ratios.append(String.format(Locale.ROOT, "; %s / %s height %.3f (%s: %b)", kind.label(),
                        compare.name(), ratio, compare.range(), compare.holds(ratio)));
            }
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC5 tallest walk frame over all facings (opaque, alpha >= 128): %s %d x %d px%s%s",
                    name, kind.label(), cannibal.width, cannibal.height, sizes, ratios));
        }
    }

    // AC6-AC8 in the Twilight Strand: the Marauder, the first compared figure walking, a walking
    // Cannibal and a second one held on the attack's contact frame; then 16 Cannibals for 300
    // updates; then the walking one's attack, flinch, throw and death.
    static class InZone extends CurrencyScript {
        // Feet of the compared figure, the walking Cannibal and the held one from the player's, on
        // one line through the player; open sand around each (the attack and death frames reach
        // about 120 px either side of the feet).
        private static final double[][] PLACES = {{230, 0}, {440, 0}, {-290, 0}};
        private static final int[] CLEAR_MARGIN = {120, 130, 120, 30};
        // The Marauder's own spot, clear of weeds too.
        private static final int[] PLAYER_MARGIN = {30, 90, 30, 10};
        // AC6's height ratio is read on this walk frame, facing LEFT, of both sheets (the frame
        // shown at the shot changes as they walk).
        private static final int RATIO_FRAME = 0;
        private final Kind kind;
        private final Crab crab;
        private final String name;
        private final String[] placed;
        private final List<CrabFigure> walkRing = new ArrayList<>();
        private final List<CrabFigure> idleRing = new ArrayList<>();
        private final CrabSpriteCaptures.OnceWatch watch = new CrabSpriteCaptures.OnceWatch();
        private CrabFigure[] row;
        private CrabFigure walker;
        private Color light;
        private Thread loader;
        private boolean watchingLoad;
        private double slowestWhileLoading;
        private int framesWhileLoading;
        private List<Double> measuring;
        // Counted on the sheets off the game thread: the attack's frame count, the opaque pixels
        // facing LEFT of the first walk frame and the last death frame, and the opaque heights
        // facing LEFT of the walk frame AC6 compares (the Cannibal's and the compared figure's).
        private int attackFrames;
        private int walkFirst;
        private int deathLast;
        private int walkHeight;
        private int besideHeight;

        InZone(Kind kind) {
            this.kind = kind;
            this.crab = kind.crab();
            this.name = kind.prefix() + "_in_zone";
            Compare first = kind.rowFigure();
            this.placed = new String[]{first.name() + " (" + first.sheet() + ")", kind.label() + " (walk)",
                    kind.label() + " (attack, held)"};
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
                        "%s: AC8 while the 7 sheets loaded: %d frames, slowest game frame %.2f ms (under 50: %b)",
                        name, framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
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
                FrameCapture.note(frameTimeSummary(name + ": AC8 16 " + kind.label() + "s (8 walk sheet, 8 idle sheet, "
                        + "one per facing each), the row's three and the Marauder on screen", frames));
                FrameCapture.note(frameLimits(name + ": AC8", frames));
                for (CrabFigure figure : walkRing) {
                    zone.getFigures().remove(figure);
                }
                for (CrabFigure figure : idleRing) {
                    zone.getFigures().remove(figure);
                }
                walkRing.clear();
                idleRing.clear();
            });
            playOnce("attack", false);
            playOnce("flinch", false);
            playOnce("throw", false);
            playOnce("death", true);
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
                        "%s: AC8 sheet %s read (and tinted with the zone's light) on a background thread in %.1f ms",
                        name, path, (System.nanoTime() - start) / 1e6));
            }
            String sheets = crab.sheets();
            attackFrames = number(ActorSprite.loadSettings(sheets + "attack.properties"), "frameCount");
            walkFirst = CrabSpriteCaptures.InZone.opaqueOf(sheets + "walk", 0);
            deathLast = CrabSpriteCaptures.InZone.opaqueOf(sheets + "death", -1);
            walkHeight = CrabSpriteCaptures.InZone.statsOf(sheets + "walk", RATIO_FRAME).box().height;
            besideHeight = CrabSpriteCaptures.InZone.statsOf(beside, RATIO_FRAME).box().height;
        }

        // The player stopped facing right; the compared figure and the walking Cannibal right of
        // him facing LEFT, the held Cannibal left of him facing RIGHT, all on open sand (the player
        // too).
        private void placeRow() {
            CrabSpriteCaptures.OpenSand sand = new CrabSpriteCaptures.OpenSand(zone, PLACES, CLEAR_MARGIN,
                    PLAYER_MARGIN);
            double[] place = sand.near(player.getFeetX(), player.getFeetY());
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Facing.RIGHT);
            Compare first = kind.rowFigure();
            Crab[] kinds = {first.crab(), crab, crab};
            String[] sheets = {first.sheet(), "walk", "attack"};
            Facing[] facings = {Facing.LEFT, Facing.LEFT, Facing.RIGHT};
            row = new CrabFigure[PLACES.length];
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < PLACES.length; i++) {
                double[] offset = PLACES[i];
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
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: player (the Marauder) at (%.0f, %.0f) facing RIGHT%s; all on one line through the player "
                            + "(same y); all on open ground: %b",
                    name, place[0], place[1], text, sand.isOpen(place[0], place[1])));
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

        // AC8: eight walking Cannibals above the row and eight idle ones above them (the sea is
        // below the row), one per facing in each ring.
        private void placeRings() {
            double centreX = player.getFeetX() + 160;
            for (Facing facing : Facing.values()) {
                double angle = Math.PI * 2 * facing.ordinal() / Facing.values().length;
                double x = centreX + Math.cos(angle) * 300;
                double y = Math.sin(angle) * 50;
                CrabFigure walking = new CrabFigure(crab, "walk", x, player.getFeetY() - 220 + y, facing, light);
                CrabFigure idle = new CrabFigure(crab, "idle", x, player.getFeetY() - 400 + y, facing, light);
                walkRing.add(walking);
                idleRing.add(idle);
                zone.getFigures().add(walking);
                zone.getFigures().add(idle);
            }
            FrameCapture.note(name + ": AC8 16 " + kind.label() + "s placed (8 walk sheet, 8 idle sheet, one per "
                    + "facing each); figures drawn = " + zone.getFigures().size());
        }

        // Plays a once-only sheet on the walking Cannibal; the watch notes the frames shown.
        private void playOnce(String sheet, boolean shoot) {
            // A step runs first and its wait follows: the switch, the whole sheet and 30 more
            // updates, then the note.
            then(duration(sheet) + 32, () -> {
                double millis = watch.start(walker, sheet);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC8 switching the walking %s to %s %s sheet on the game thread took %.2f ms "
                                + "(at most 50: %b)", name, kind.label(), kind.pronoun(), sheet, millis, millis <= 50));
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
            for (CrabFigure figure : idleRing) {
                figure.update();
            }
            watch.update();
        }
    }
}
