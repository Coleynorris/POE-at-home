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
// R_Weapon, the texture's alpha cut honoured). Shares its measures and figures with the crabs'
// scenarios (CrabSpriteCaptures).
public final class Spec141CannibalSprites {
    private Spec141CannibalSprites() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("cannibal_male_facings", Facings::new);
        registry.register("cannibal_male_in_zone", InZone::new);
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

    // male_cannibal.ao: attack1's "contact" event at 0.766 s of the clip's 1333 ms.
    private static final double CONTACT_MILLIS = 766;
    private static final int ATTACK_MILLIS = 1333;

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
    private static final String DROWNED_WALK = "walk1";

    // The club: T:monstervarieties r2964 Weapon1_ItemVisualIdentityKeys CannibalMace_ =
    // T:itemvisualidentity r14873, whose AOFile2 is this fixed mesh.
    private static final String CLUB = "Art/Models/Items/Weapons/Monsters/CannibalClub/CannibalClub.fmt";
    private static final String CLUB_MATERIAL = "Art/Models/Items/Weapons/Monsters/CannibalClub/Textures/CannibalClubc.mat";
    private static final String CLUB_TEXTURE = "tex/art/models/items/weapons/monsters/cannibalclub/textures/"
            + "cannibalclub_colour_dxt5.png";

    // The body parts wanted: the first choice of each group of T:monstersegments r28 CannibalMale,
    // and the club.
    private static final List<String> PARTS = List.of("arms02Shape", "legs02Shape", "skirt02Shape", "torso02Shape",
            "club");

    // smd_to_gltf.py's export and make_sprites.py's renders, under the extract folder.
    private static final String GLTF = "models/cannibal_male.gltf";
    private static final String RENDERS = "sprites/cannibal_male_";

    // The clip name of a sheet ("attack1" for attack), from the CLIPS table.
    private static String clipOf(String[] sheet) {
        return sheet[1].substring(0, sheet[1].indexOf(' '));
    }

    // AC3's contact frame of the attack sheet: round(766 / 1333 x (frameCount - 1)).
    static int contactFrame(int frameCount) {
        return (int) Math.round(CONTACT_MILLIS / ATTACK_MILLIS * (frameCount - 1));
    }

    private static int number(Properties settings, String key) {
        return ActorSprite.number(settings, key);
    }

    // AC1-AC5: the source files, the parts exported, the six sheets' settings, the picture, the
    // colours and the size against the Drowned.
    static class Facings implements CaptureScenario {
        private static final String NAME = "cannibal_male_facings";
        private static final int MIN_CELL = 160;
        private static final int HEADER = 40;
        private static final int ROW_LABEL = 30;
        private static final int FACING_LABEL = 22;
        private static final int ROW_GAP = 16;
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
            CrabSpriteCaptures.noteSource(NAME, CANNIBAL);
            FrameCapture.note(NAME + ": AC1 row " + CANNIBAL.row() + ": Name \"Cannibal\", ModelSizeMultiplier "
                    + CANNIBAL.modelSize() + ", Weapon1_ItemVisualIdentityKeys CannibalMace_ (T:itemvisualidentity "
                    + "r14873, AOFile2 " + CLUB + "), MonsterSegmentsKey CannibalMale (T:monstersegments r28)");
            noteFilesRead();
            noteParts();
            for (String[] sheet : CLIPS) {
                noteRender(sheet);
            }
            for (String[] sheet : CLIPS) {
                CrabSpriteCaptures.noteSheet(NAME, CANNIBAL, sheet);
            }
            Sheet drowned = Sheet.load(DROWNED, DROWNED_WALK);
            Sheet walk = Sheet.load(CANNIBAL, "walk");
            Sheet attack = Sheet.load(CANNIBAL, "attack");
            drawPicture(drowned, walk, attack);
            noteColour(walk);
            noteSize(drowned, walk);
        }

        // AC1: every game file read, with where it was read from.
        private void noteFilesRead() {
            Crab crab = CANNIBAL;
            java.io.File[] files = {crab.extracted(crab.ao()), crab.extracted(crab.act()), crab.extracted(crab.sm()),
                    crab.extracted(crab.smd()), crab.extracted(crab.ast()),
                    crab.extracted(MODEL + "Rig.amd"), crab.extracted(crab.material()),
                    crab.texturePng(), crab.extracted(CLUB), crab.extracted(CLUB_MATERIAL),
                    new java.io.File(crab.dir(), CLUB_TEXTURE)};
            String[] kinds = {".ao", ".act", ".sm", ".smd", "skeleton", ".amd", ".mat", "texture", "club .fmt",
                    "club .mat", "club texture"};
            StringBuilder text = new StringBuilder();
            boolean all = true;
            for (int i = 0; i < files.length; i++) {
                text.append(i == 0 ? "" : "; ").append(kinds[i]).append(' ').append(files[i].getPath())
                        .append(" (found: ").append(files[i].isFile()).append(')');
                all &= files[i].isFile();
            }
            FrameCapture.note(NAME + ": AC1 Cannibal files read: " + text + "; all found: " + all);
        }

        // AC1: the parts in the exported glTF (its mesh names), and the club's triangles and bone
        // (the "extras" smd_to_gltf.py --attach writes on it).
        private void noteParts() {
            java.io.File file = new java.io.File(CANNIBAL.dir(), GLTF);
            String gltf = readText(file);
            if (gltf == null) {
                FrameCapture.note(NAME + ": AC1 parts: the glTF is not found: " + file);
                return;
            }
            List<String> names = new ArrayList<>();
            Matcher mesh = Pattern.compile("\\{\"name\":\\s*\"([^\"]+)\",\\s*\"primitives\"").matcher(gltf);
            while (mesh.find()) {
                names.add(mesh.group(1));
            }
            Matcher club = Pattern.compile("\"extras\":\\s*\\{\"bone\":\\s*\"([^\"]+)\",\\s*\"triangles\":\\s*(\\d+)\\}")
                    .matcher(gltf);
            String bone = club.find() ? club.group(1) : "?";
            int triangles = bone.equals("?") ? 0 : Integer.parseInt(club.group(2));
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 parts in %s (mesh names): %s; exactly %s: %b; club: %d triangles (more than 0: %b), "
                            + "fixed to bone %s (R_Weapon: %b)",
                    NAME, file.getPath(), names, PARTS, names.size() == PARTS.size() && names.containsAll(PARTS),
                    triangles, triangles > 0, bone, bone.equals("R_Weapon")));
        }

        // AC1: one sheet's clip, its rig.amd length, the frames rendered and kept, and the
        // --step, read back from make_sprites.py's output (.json next to each render).
        private void noteRender(String[] sheet) {
            String clip = clipOf(sheet);
            int index = java.util.Arrays.asList(CLIPS).indexOf(sheet);
            java.io.File file = new java.io.File(CANNIBAL.dir(), RENDERS + clip + ".json");
            String json = readText(file);
            if (json == null) {
                FrameCapture.note(NAME + ": AC1 " + sheet[0] + ": render output not found: " + file);
                return;
            }
            int rendered = Integer.parseInt(value(json, "frameCount"));
            int step = Integer.parseInt(value(json, "updatesPerFrame")) / 2;
            int kept = number(ActorSprite.loadSettings(CANNIBAL.sheets() + sheet[0] + ".properties"), "frameCount");
            double pixelsPerMetre = CANNIBAL.pixelsPerMetre();
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC1 sheet %s: clip %s, rig.amd %d ms, %d frames rendered, %d kept (all: %b), --step %d "
                            + "(3: %b), %.1f px per metre (80 within 0.5: %b)",
                    NAME, sheet[0], clip, CLIP_MILLIS[index], rendered, kept, kept == rendered, step, step == 3,
                    pixelsPerMetre, Math.abs(pixelsPerMetre - 80) <= 0.5));
        }

        // A number written as "key": value in a make_sprites.py .json.
        private static String value(String json, String key) {
            Matcher value = Pattern.compile("\"" + key + "\"\\s*:\\s*([-0-9.eE+]+)").matcher(json);
            return value.find() ? value.group(1) : "0";
        }

        // AC3's picture: the Drowned's and the Cannibal's first walk frame in each facing, then the
        // Cannibal's attack contact frame in each facing; each figure labelled with its facing.
        private void drawPicture(Sheet drowned, Sheet walk, Sheet attack) {
            int contact = contactFrame(attack.count());
            Sheet[] rows = {drowned, walk, attack};
            int[] frames = {0, 0, contact};
            String[] labels = {"Row 1: the Strand's Drowned (zombie_walk1, frame 0)",
                    "Row 2: the Cannibal (walk, frame 0)",
                    "Row 3: the Cannibal's attack at the contact (frame " + contact + " of 0.." + (attack.count() - 1)
                            + ")"};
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
            FrameCapture.save(NAME, picture);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: shot %s.png: row 1 the Strand's Drowned (walk1 frame 0), row 2 the Cannibal (walk frame 0), "
                            + "row 3 the Cannibal's attack frame %d = round(%.0f / %d x (%d - 1)) (the .ao's contact at "
                            + "%.0f ms of attack1's %d ms); columns in Facing order DOWN, DOWN_LEFT, LEFT, UP_LEFT, UP, "
                            + "UP_RIGHT, RIGHT, DOWN_RIGHT, each figure labelled",
                    NAME, NAME, contact, CONTACT_MILLIS, ATTACK_MILLIS, attack.count(), CONTACT_MILLIS, ATTACK_MILLIS));
        }

        // AC4: the texture's painted pixels and cut ones, against the walk frame 0 figures in the 8
        // facings: brightness ratio, red over blue, and flat light grey (a gutter drawn).
        private void noteColour(Sheet walk) {
            BufferedImage texture = readImage(CANNIBAL.texturePng());
            if (texture == null) {
                FrameCapture.note(NAME + ": AC4 colour: texture not found: " + CANNIBAL.texturePng());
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
                    NAME, CANNIBAL.texturePng(), texture.getWidth(), texture.getHeight(), painted[4], painted[0],
                    painted[1], painted[2], painted[3], painted[5]));
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC4 colour the 8 Cannibal walk frame 0 figures (alpha >= 128): mean r,g,b %.1f,%.1f,%.1f, "
                            + "brightness %.1f; render brightness / texture brightness %.3f (0.40..0.90: %b); mean r - "
                            + "mean b %.1f (at least 12: %b); flat light grey (max - min <= 10, min >= 110) %.2f %% "
                            + "(at most 3 %%: %b)",
                    NAME, drawn[0], drawn[1], drawn[2], drawn[3], ratio, ratio >= 0.40 && ratio <= 0.90, redOverBlue,
                    redOverBlue >= 12, grey, grey <= 3));
        }

        // AC5: the tallest walk frame over all facings, the Cannibal's and the Drowned's.
        private void noteSize(Sheet drowned, Sheet walk) {
            Rectangle cannibal = walk.widestAndTallest()[1];
            Rectangle zombie = drowned.widestAndTallest()[1];
            double ratio = cannibal.height / (double) zombie.height;
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC5 tallest walk frame over all facings (opaque, alpha >= 128): Cannibal %d x %d px, Drowned "
                            + "%d x %d px; Cannibal / Drowned height %.3f (0.80..1.35: %b)",
                    NAME, cannibal.width, cannibal.height, zombie.width, zombie.height, ratio,
                    ratio >= 0.80 && ratio <= 1.35));
        }
    }

    // AC6-AC8 in the Twilight Strand: the Marauder, a walking Drowned, a walking Cannibal and a
    // second one held on his attack's contact frame; then 16 Cannibals for 300 updates; then the
    // walking one's attack, flinch, throw and death.
    static class InZone extends CurrencyScript {
        private static final String NAME = "cannibal_male_in_zone";
        // Feet of the Drowned, the walking Cannibal and the held one from the player's, on one
        // line through the player; open sand around each (the attack and death frames reach
        // about 120 px either side of the feet).
        private static final double[][] PLACES = {{230, 0}, {440, 0}, {-290, 0}};
        private static final int[] CLEAR_MARGIN = {120, 130, 120, 30};
        // The Marauder's own spot, clear of weeds too.
        private static final int[] PLAYER_MARGIN = {30, 90, 30, 10};
        private static final String[] PLACED = {"Drowned (walk1)", "Cannibal (walk)", "Cannibal (attack, held)"};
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
        // Counted on the sheets off the game thread: the attack's frame count, and the opaque
        // pixels facing LEFT of the first walk frame and the last death frame.
        private int attackFrames;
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
                        NAME, framesWhileLoading, slowestWhileLoading, slowestWhileLoading < 50));
                placeRow();
            });
            then(30, () -> {
            });
            then(1, () -> {
                FrameCapture.request(NAME);
                noteRow();
            });
            then(1, this::placeRings);
            then(1, () -> measuring = new ArrayList<>());
            then(300, () -> {
            });
            then(1, () -> {
                List<Double> frames = measuring;
                measuring = null;
                FrameCapture.note(frameTimeSummary(NAME + ": AC8 16 Cannibals (8 walk sheet, 8 idle sheet, one per "
                        + "facing each), the row's three and the Marauder on screen", frames));
                FrameCapture.note(frameLimits(NAME + ": AC8", frames));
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
        private static int duration(String sheet) {
            Properties settings = ActorSprite.loadSettings(CANNIBAL.sheets() + sheet + ".properties");
            return number(settings, "frameCount") * number(settings, "updatesPerFrame");
        }

        private void loadSheets() {
            List<String> paths = new ArrayList<>();
            for (String[] sheet : CLIPS) {
                paths.add(CANNIBAL.sheets() + sheet[0]);
            }
            paths.add(DROWNED.sheets() + DROWNED_WALK);
            for (String path : paths) {
                long start = System.nanoTime();
                ActorSprite.preload(path, light);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC8 sheet %s read (and tinted with the zone's light) on a background thread in %.1f ms",
                        NAME, path, (System.nanoTime() - start) / 1e6));
            }
            String sheets = CANNIBAL.sheets();
            attackFrames = number(ActorSprite.loadSettings(sheets + "attack.properties"), "frameCount");
            walkFirst = CrabSpriteCaptures.InZone.opaqueOf(sheets + "walk", 0);
            deathLast = CrabSpriteCaptures.InZone.opaqueOf(sheets + "death", -1);
        }

        // The player stopped facing right; the Drowned and the walking Cannibal right of him facing
        // LEFT, the held Cannibal left of him facing RIGHT, all on open sand (the player too).
        private void placeRow() {
            CrabSpriteCaptures.OpenSand sand = new CrabSpriteCaptures.OpenSand(zone, PLACES, CLEAR_MARGIN,
                    PLAYER_MARGIN);
            double[] place = sand.near(player.getFeetX(), player.getFeetY());
            player.placeAt(place[0], place[1]);
            player.stop();
            zone.walkTo(place[0], place[1]);
            paintGroundAround(zone, player);
            player.face(Facing.RIGHT);
            Crab[] kinds = {DROWNED, CANNIBAL, CANNIBAL};
            String[] sheets = {DROWNED_WALK, "walk", "attack"};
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
                        + "anchor (200..450: %b)", PLACED[i], offset[0], offset[1], facings[i], distance,
                        distance >= 200 && distance <= 450));
            }
            walker = row[1];
            row[2].hold(contactFrame(attackFrames));
            game.getMouse().placeAt(160, 900);
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: player (the Marauder) at (%.0f, %.0f) facing RIGHT%s; all on one line through the player "
                            + "(same y); all on open ground: %b",
                    NAME, place[0], place[1], text, sand.isOpen(place[0], place[1])));
        }

        // AC6: opaque heights of the frames shown and the boxes the figures stay in.
        private void noteRow() {
            int marauder = player.getShownHeight();
            int[] heights = new int[row.length];
            StringBuilder text = new StringBuilder();
            for (int i = 0; i < row.length; i++) {
                heights[i] = row[i].getShownHeight();
                text.append(String.format(Locale.ROOT, ", %s %d px (frame %d)", PLACED[i], heights[i],
                        row[i].getFrame()));
            }
            double ratio = heights[1] / (double) heights[0];
            FrameCapture.note(String.format(Locale.ROOT,
                    "%s: AC6 shot %s.png, the held Cannibal on attack frame %d (the AC3 contact frame); opaque heights "
                            + "of the frames shown (alpha >= 128): Marauder %d px%s; walking Cannibal / Drowned %.3f "
                            + "(0.80..1.35: %b)",
                    NAME, NAME, row[2].getFrame(), marauder, text, ratio, ratio >= 0.80 && ratio <= 1.35));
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
            FrameCapture.note(NAME + ": AC6 opaque boxes (world px; a playing sheet's box holds every frame of it, the "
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
                CrabFigure walking = new CrabFigure(CANNIBAL, "walk", x, player.getFeetY() - 220 + y, facing, light);
                CrabFigure idle = new CrabFigure(CANNIBAL, "idle", x, player.getFeetY() - 400 + y, facing, light);
                walkRing.add(walking);
                idleRing.add(idle);
                zone.getFigures().add(walking);
                zone.getFigures().add(idle);
            }
            FrameCapture.note(NAME + ": AC8 16 Cannibals placed (8 walk sheet, 8 idle sheet, one per facing each); "
                    + "figures drawn = " + zone.getFigures().size());
        }

        // Plays a once-only sheet on the walking Cannibal; the watch notes the frames shown.
        private void playOnce(String sheet, boolean shoot) {
            // A step runs first and its wait follows: the switch, the whole sheet and 30 more
            // updates, then the note.
            then(duration(sheet) + 32, () -> {
                double millis = watch.start(walker, sheet);
                FrameCapture.note(String.format(Locale.ROOT,
                        "%s: AC8 switching the walking Cannibal to his %s sheet on the game thread took %.2f ms "
                                + "(at most 50: %b)", NAME, sheet, millis, millis <= 50));
            });
            then(1, () -> {
                FrameCapture.note(NAME + ": AC7 Cannibal " + watch.stop(sheet));
                if (shoot) {
                    FrameCapture.request("cannibal_male_death");
                    FrameCapture.note(String.format(Locale.ROOT,
                            "%s: AC7 shot cannibal_male_death.png on the death's last frame (%d): %d opaque px (on the "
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
