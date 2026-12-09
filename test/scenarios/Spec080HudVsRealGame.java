package scenarios;

import Exile.ui.AreaBanner;
import Exile.combat.Buff;
import Exile.items.EquipmentSlot;
import Exile.actors.Experience;
import Exile.ui.GameFont;
import Exile.combat.GemType;
import Exile.items.GroundItem;
import Exile.world.GroundLabels;
import Exile.ui.Hud;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.items.ItemGenerator;
import Exile.ui.Minimap;
import Exile.actors.Player;
import Exile.items.Rarity;
import Exile.combat.Skill;
import Exile.combat.SkillBar;
import Exile.world.ZoneScene;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.box;
import static scenarios.ScenarioSupport.clearForCombat;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 080-hud-vs-real-game:
// Match the HUD's globes, flasks, skill bar, XP bar and ground labels to the real game.
public final class Spec080HudVsRealGame {
    private Spec080HudVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_hud_full", QaHudFull::new);
        registry.register("qa_hud_states", QaHudStates::new);
        registry.register("qa_hud_buffs_minimap", QaHudBuffsMinimap::new);
        registry.register("qa_hud_labels", QaHudLabels::new);
    }

    // Spec 080 (QA05): the whole HUD next to the real game's. The real pictures: the HUD screenshot
    // on this PC (2560x1440, scaled x0.75 to 1920x1080) and stills of two YouTube videos (native
    // 1080p, in runs/.web-cache/video). Every reference box below is read by eye on those pictures
    // at x2 to x8 zoom (crops in the attempt's scratch/ref folder), the same way on our capture.
    static final class QaHud {
        static final int START = AreaBanner.LIFE_UPDATES + 20;
        static final String KILLED_HILLOCK = "a1q1-KilledHillock";
        // Where the mouse waits: over open ground, away from the HUD and the labels.
        static final java.awt.Point MOUSE_AWAY = new java.awt.Point(700, 420);

        // A real picture: its caption, and a file on this PC or a still of the video cache.
        record Real(String caption, String path, String video, String still) {
            java.awt.image.BufferedImage load(String folder) {
                java.io.File file = path != null ? new java.io.File(path) : QaActors.findStill(folder, video, still);
                java.awt.image.BufferedImage image = file == null ? null : QaActors.readImage(file);
                if (image == null || image.getWidth() == 1920) {
                    return image;
                }
                java.awt.image.BufferedImage scaled = new java.awt.image.BufferedImage(1920, 1080,
                        java.awt.image.BufferedImage.TYPE_INT_RGB);
                java.awt.Graphics2D g = scaled.createGraphics();
                g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                        java.awt.RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                g.drawImage(image, 0, 0, 1920, 1080, null);
                g.dispose();
                return scaled;
            }
        }

        static final Real SCREENSHOT = new Real("HUD screenshot.png (C:\\Projects\\poe-extract, real game at 2560x1440 "
                + "scaled x0.75; Twilight Strand, 'Enter town for your reward')", "C:/Projects/poe-extract/HUD screenshot.png",
                null, null);
        static final Real TRACKER_BUFF = new Real("YouTube Sg2dehWquGg at 2:50 (native 1080p; still 90-330-40/f003): "
                + "a buff icon with its seconds at the top left, the minimap and the quest tracker", null, "Sg2dehWquGg",
                "90-330-40/f003.png");
        static final Real MANA_HALF = new Real("YouTube Sg2dehWquGg at 0:56 (native 1080p; still 20-80-12/f004): the mana "
                + "globe about half full (liquid top y 963), flasks 1, 2 and 5 part charged", null, "Sg2dehWquGg",
                "20-80-12/f004.png");
        static final Real LABELS = new Real("YouTube _by-r2rX5WY at 11:30 (native 1080p; still 240-840-75/f007): three "
                + "stacked magic ground labels and a normal one", null, "_by-r2rX5WY", "240-840-75/f007.png");

        // Reference boxes {x, y, width, height} at 1080p, with how each was read.
        static final int[] REF_LEFT_FRAME = {0, 859, 552, 221};
        static final int[] REF_RIGHT_FRAME = {1370, 857, 550, 223};
        static final int[] REF_LIFE_GLOBE = {-1, 858, 218, 218};
        static final int[] REF_MANA_GLOBE = {1697, 859, 218, 218};
        static final int[] REF_FLASK_1 = {308, 984, 41, 90};
        static final int[] REF_FLASK_5 = {493, 984, 41, 90};
        static final int[] REF_SKILL_Q = {1410, 1020, 52, 52};
        static final int[] REF_SKILL_T = {1637, 1020, 52, 52};
        static final int[] REF_UPPER_LAST = {1632, 950, 55, 55};
        static final int[] REF_XP_BAR = {552, 1056, 818, 24};
        static final int[] REF_MINIMAP = {1642, 7, 273, 270};
        static final int[] REF_TRACKER_NAME = {1620, 299, 154, 14};
        static final String HOW = "read by eye at x2-x8 zoom on HUD screenshot.png scaled to 1080p";

        // One AC1 line: both boxes, the centres' distance and the sizes' differences, and the checks.
        static String compareBox(String what, java.awt.Rectangle ours, int[] real, String how) {
            double ourX = ours.x + ours.width / 2.0;
            double ourY = ours.y + ours.height / 2.0;
            double realX = real[0] + real[2] / 2.0;
            double realY = real[1] + real[3] / 2.0;
            double dx = ourX - realX;
            double dy = ourY - realY;
            double width = 100.0 * (ours.width - real[2]) / real[2];
            double height = 100.0 * (ours.height - real[3]) / real[3];
            boolean centre = Math.abs(dx) <= 12 && Math.abs(dy) <= 12;
            boolean size = Math.abs(width) <= 10 && Math.abs(height) <= 10;
            return String.format(java.util.Locale.ROOT, "AC1 %s: ours x %d y %d w %d h %d (centre %.0f,%.0f); real x %d "
                            + "y %d w %d h %d (centre %.0f,%.0f; %s); centre off %+.0f,%+.0f px (within 12 = %b), "
                            + "width %+.1f %% height %+.1f %% (within 10 %% = %b)", what, ours.x, ours.y, ours.width,
                    ours.height, ourX, ourY, real[0], real[1], real[2], real[3], realX, realY, how, dx, dy, centre, width,
                    height, size);
        }

        // Ours on the left, the real picture on the right (1920x1080 each, captioned), then each
        // crop of the same region of both, enlarged side by side. Written as <scenario>_compare.png.
        static void writeCompare(String scenario, String ours, Real real, int[][] crops, String unverified) {
            String folder = System.getProperty("capture.dir");
            if (folder == null) {
                return;
            }
            java.awt.image.BufferedImage left = QaActors.readImage(new java.io.File(folder, ours + ".png"));
            java.awt.image.BufferedImage right = real.load(folder);
            String caption = right != null ? "Real game: " + real.caption() : "no usable frame (" + real.caption() + " not found)";
            if (right == null) {
                unverified = unverified == null ? caption : caption + "; " + unverified;
            }
            int height = 1080 + 60;
            int[] scaledHeights = new int[crops.length];
            double[] scales = new double[crops.length];
            for (int i = 0; i < crops.length; i++) {
                scales[i] = Math.min(4, Math.min(1880.0 / crops[i][2], 640.0 / crops[i][3]));
                scaledHeights[i] = (int) Math.round(crops[i][3] * scales[i]);
                height += scaledHeights[i] + 60;
            }
            height += unverified == null ? 10 : 60;
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(3840, height,
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = out.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setRenderingHint(java.awt.RenderingHints.KEY_INTERPOLATION,
                    java.awt.RenderingHints.VALUE_INTERPOLATION_NEAREST_NEIGHBOR);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 26));
            if (left != null) {
                g.drawImage(left, 0, 0, 1920, 1080, null);
            }
            if (right != null) {
                g.drawImage(right, 1920, 0, 1920, 1080, null);
            }
            g.setColor(java.awt.Color.WHITE);
            g.drawString("Ours: " + ours + ".png", 20, 1118);
            QaActors.drawWrapped(g, caption, 1940, 1118, 1880, 28);
            int y = 1140;
            for (int i = 0; i < crops.length; i++) {
                int[] c = crops[i];
                int w = (int) Math.round(c[2] * scales[i]);
                int h = scaledHeights[i];
                for (int side = 0; side < 2; side++) {
                    java.awt.image.BufferedImage image = side == 0 ? left : right;
                    if (image == null) {
                        continue;
                    }
                    // A crop of eight numbers takes the real picture's region from the last four
                    // (same size): the two sides' subjects are in different places.
                    int[] r = side == 1 && c.length == 8 ? new int[]{c[4], c[5], c[2], c[3]} : c;
                    int x0 = side * 1920 + (1920 - w) / 2;
                    g.drawImage(image, x0, y, x0 + w, y + h, r[0], r[1], r[0] + r[2], r[1] + r[3], null);
                    g.setColor(new java.awt.Color(255, 200, 60));
                    g.drawRect(x0, y, w - 1, h - 1);
                    g.drawRect(side * 1920 + r[0], r[1], r[2], r[3]);
                }
                g.setColor(java.awt.Color.WHITE);
                String what = c.length == 8 ? "" : " of both pictures";
                g.drawString(String.format(java.util.Locale.ROOT, "Ours, x %d y %d %dx%d%s, enlarged x%.1f", c[0], c[1],
                        c[2], c[3], what, scales[i]), 20, y + h + 34);
                int realX = c.length == 8 ? c[4] : c[0];
                int realY = c.length == 8 ? c[5] : c[1];
                g.drawString(String.format(java.util.Locale.ROOT, "Real, x %d y %d %dx%d%s, enlarged x%.1f", realX, realY,
                        c[2], c[3], what, scales[i]), 1940, y + h + 34);
                y += h + 60;
            }
            g.setColor(java.awt.Color.WHITE);
            g.drawLine(1920, 0, 1920, height);
            if (unverified != null) {
                g.setColor(new java.awt.Color(255, 200, 60));
                g.drawString("UNVERIFIED: " + unverified, 20, y + 34);
            }
            g.dispose();
            FrameCapture.save(scenario + "_compare", out);
            FrameCapture.note(scenario + "_compare.png: ours " + ours + ".png on the left, right: " + caption
                    + (unverified == null ? "" : "; UNVERIFIED: " + unverified));
        }

        // The brightest pixel inside a box of a saved picture (a label's text colour, the text being
        // the brightest thing on its dark box), as "rgb(r,g,b)".
        static int[] brightest(java.awt.image.BufferedImage image, java.awt.Rectangle box) {
            int[] best = {0, 0, 0};
            if (image == null) {
                return best;
            }
            for (int y = Math.max(0, box.y); y < Math.min(image.getHeight(), box.y + box.height); y++) {
                for (int x = Math.max(0, box.x); x < Math.min(image.getWidth(), box.x + box.width); x++) {
                    int rgb = image.getRGB(x, y);
                    int r = rgb >> 16 & 255;
                    int g = rgb >> 8 & 255;
                    int b = rgb & 255;
                    if (r + g + b > best[0] + best[1] + best[2]) {
                        best = new int[]{r, g, b};
                    }
                }
            }
            return best;
        }

        static String rgb(int[] c) {
            return "rgb(" + c[0] + "," + c[1] + "," + c[2] + ")";
        }

        static String rgb(java.awt.Color c) {
            return rgb(new int[]{c.getRed(), c.getGreen(), c.getBlue()});
        }

        static boolean within(int[] a, java.awt.Color b, int limit) {
            return Math.abs(a[0] - b.getRed()) <= limit && Math.abs(a[1] - b.getGreen()) <= limit
                    && Math.abs(a[2] - b.getBlue()) <= limit;
        }

        static java.awt.image.BufferedImage saved(String name) {
            String folder = System.getProperty("capture.dir");
            return folder == null ? null : QaActors.readImage(new java.io.File(folder, name + ".png"));
        }
    }

    // The HUD scenarios' base: the real starting kit on the Strand, the steps run one after the
    // other once the area's name banner is gone (then / thenWhen), the frame times recorded on demand.
    abstract static class QaHudScript implements CaptureScenario {
        private static final int WAIT_LIMIT = 3600;
        protected ExileGame game;
        protected ZoneScene zone;
        protected Player player;
        protected Hud hud;
        protected final java.util.List<Double> frames = new java.util.ArrayList<>();
        protected boolean recording;
        private final java.util.List<Runnable> actions = new java.util.ArrayList<>();
        private final java.util.List<Integer> waits = new java.util.ArrayList<>();
        private final java.util.List<java.util.function.BooleanSupplier> conditions = new java.util.ArrayList<>();
        private int index;
        private int waitLeft;
        private int waited;
        private boolean started;

        protected abstract String name();

        protected abstract void script();

        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        public void update(ExileGame game, int updatesInZone) {
            ZoneScene current = game.getCurrentZone();
            if (current == null) {
                return;
            }
            if (!started) {
                if (updatesInZone < QaHud.START) {
                    return;
                }
                started = true;
                this.game = game;
                zone = current;
                player = game.getPlayer();
                hud = zone.getHud();
                clearForCombat(zone);
                game.getMouse().placeAt(QaHud.MOUSE_AWAY.x, QaHud.MOUSE_AWAY.y);
                script();
            }
            if (recording) {
                frames.add(game.getLastFrameMillis());
            }
            if (waitLeft > 0) {
                waitLeft--;
                return;
            }
            if (index >= actions.size()) {
                game.stop();
                return;
            }
            java.util.function.BooleanSupplier condition = conditions.get(index);
            if (condition != null && !condition.getAsBoolean()) {
                if (++waited < WAIT_LIMIT) {
                    return;
                }
                note("waited " + WAIT_LIMIT + " updates for step " + index + ", running it anyway  <-- WRONG");
            }
            waited = 0;
            waitLeft = waits.get(index) - 1;
            actions.get(index++).run();
        }

        protected void then(int wait, Runnable step) {
            thenWhen(null, wait, step);
        }

        protected void thenWhen(java.util.function.BooleanSupplier condition, int wait, Runnable step) {
            actions.add(step);
            waits.add(wait);
            conditions.add(condition);
        }

        protected void note(String text) {
            FrameCapture.note(name() + ": " + text);
        }

        // The game's Marauder starts with Heavy Strike in the club, bound to a skill key; the
        // project's starting kit gives the club alone (the gem drops later), so the HUD scenarios
        // socket it and bind it to Q: the "one bound skill" of the real picture.
        protected void bindHeavyStrike() {
            Item gem = ItemGenerator.gem(GemType.HEAVY_STRIKE);
            Item club = new Item(ItemBase.DRIFTWOOD_CLUB);
            club.setSockets(java.util.List.of(gem.getBase().getGem().getColour()), new boolean[]{false});
            club.getSockets().get(0).setGem(gem);
            player.getEquipment().unequip(EquipmentSlot.MAIN_HAND);
            player.getEquipment().equip(EquipmentSlot.MAIN_HAND, club);
            player.refreshSkills();
            player.getSkillBar().assign(0, gem);
        }

        // The quest of the real picture in the tracker ("Enter town for your reward"), its banner
        // and glow over before the shots.
        protected void showHillockQuest() {
            then(1, () -> game.getQuestFlags().set(QaHud.KILLED_HILLOCK));
            thenWhen(() -> zone.getQuestTracker().getBanner() == null && zone.getQuestTracker().flashLeft("a1q1") <= 0,
                    2, () -> note("quest a1q1 in the tracker: " + zone.getQuestTracker().getLines()));
        }
    }

    // AC1, AC2: the Strand with the real starting kit, the XP bar about 45 % full, Enemy at the Gate
    // in the tracker; the full screen, the boxes against the real HUD's and the art pieces.
    static class QaHudFull extends QaHudScript {
        @Override
        protected String name() {
            return "qa_hud_full";
        }

        @Override
        protected void script() {
            then(1, () -> {
                bindHeavyStrike();
                double toNext = Experience.forLevel(2) - Experience.forLevel(1);
                player.gainExperience(toNext * 0.45);
            });
            showHillockQuest();
            then(2, () -> FrameCapture.request("qa_hud_full"));
            then(2, () -> {
                StringBuilder kit = new StringBuilder();
                for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                        EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5}) {
                    Item flask = player.getEquipment().get(slot);
                    kit.append(slot).append(" = ").append(flask == null ? "empty" : flask.getName()).append("; ");
                }
                note("kit: " + kit + "skill bar Q = " + player.getSkillBar().skillIn(0, player.getSkills())
                        + "; level progress " + QaActors.f2(player.getLevelProgress()));
                Rectangle left = hud.leftFrameBox();
                FrameCapture.note(QaHud.compareBox("left frame (MainLeft; visible part: screen edge to its last pillar's "
                                + "right edge, its ring's top to the bottom)",
                        new Rectangle(0, left.y + 3, hud.experienceBarBox().x, Engine.Config.GAME_HEIGHT - left.y - 3),
                        QaHud.REF_LEFT_FRAME, "pillar edge x 551.5 and ring top 859, " + QaHud.HOW));
                Rectangle right = hud.rightFrameBox();
                Rectangle bar = hud.experienceBarBox();
                FrameCapture.note(QaHud.compareBox("right frame (MainRight; visible part: its first pillar's left edge "
                                + "to the screen edge, the statue's helmet to the bottom)",
                        new Rectangle(bar.x + bar.width, right.y, Engine.Config.GAME_WIDTH - bar.x - bar.width, right.height),
                        QaHud.REF_RIGHT_FRAME, "pillar edge x 1370, helmet top 857, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("life globe (OrbLife pieces, 218 px)", hud.lifeGlobeBox(),
                        QaHud.REF_LIFE_GLOBE, "placed from the ring: its outer right edge x 230 (ours 230) and top "
                                + "y 859 (ours 861), the same art, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("mana globe (OrbMana pieces, 218 px)", hud.manaGlobeBox(),
                        QaHud.REF_MANA_GLOBE, "placed from the ring: its outer left edge x 1705 (ours 1707) and top "
                                + "y 859 (ours 860), the same art, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("flask slot 1 (arch)", hud.flaskSlotBox(0), QaHud.REF_FLASK_1,
                        "arch between the pillars, centre x 328, arch top 984 to the ledge 1074, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("flask slot 5 (arch)", hud.flaskSlotBox(4), QaHud.REF_FLASK_5,
                        "centre x 513.5, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("skill slot 1 (Q, first of the bottom row)", hud.skillSlotBox(0),
                        QaHud.REF_SKILL_Q, "slot frame x 1410-1462, y 1020-1072, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("skill slot T (last of the Q W E R T row)", hud.skillSlotBox(4),
                        QaHud.REF_SKILL_T, "slot frame x 1637-1689, " + QaHud.HOW));
                FrameCapture.note(QaHud.compareBox("last slot of the upper row (part of the MainRight art; the game's "
                                + "right-mouse slot)", new Rectangle(1632, 951, 55, 54), QaHud.REF_UPPER_LAST,
                        "the slot with the red X icon in the real picture; ours read by eye the same way on "
                                + "qa_hud_full.png"));
                FrameCapture.note(QaHud.compareBox("XP bar (ExperienceBarBackground / Fill / Marker)", bar,
                        QaHud.REF_XP_BAR, "between the frames' pillars x 552-1370, top line y 1056 to the bottom, 19 "
                                + "beads 40.9 px apart (20 parts), " + QaHud.HOW + " and YouTube Sg2dehWquGg 0:56"));
                FrameCapture.note(QaHud.compareBox("minimap (CornerMapBackground / Foreground)", Minimap.bounds(),
                        QaHud.REF_MINIMAP, "the dark square's edges, " + QaHud.HOW));
                java.util.List<Rectangle> entries = hud.getTrackerEntries();
                if (entries.isEmpty()) {
                    note("AC1 quest tracker: nothing drawn  <-- WRONG");
                } else {
                    Rectangle entry = entries.get(0);
                    int capHeight = (int) Math.round(0.662 * Hud.TRACKER_NAME_SIZE);
                    Rectangle name = new Rectangle(entry.x, entry.y + Hud.TRACKER_NAME_SIZE - capHeight,
                            nameWidth(), capHeight);
                    FrameCapture.note(QaHud.compareBox("quest tracker's first line (the name 'Enemy at the Gate', its "
                                    + "capitals' top to the baseline)", name, QaHud.REF_TRACKER_NAME,
                            "x 1620-1774, capitals y 299-312.5, " + QaHud.HOW + "; ours: Times capitals 0.662 of the "
                                    + Hud.TRACKER_NAME_SIZE + " px size"));
                    note("AC1 tracker plate " + hud.getLastTrackerBox() + " (real plate about x 1605-1920, y 285-350 "
                            + "with one objective)");
                }
                note("AC2 art: left frame MainLeft (game: MainLeft, the same piece), right frame MainRight (game: "
                        + "MainRight); globes OrbLifeBackground/Content/Foreground/Trim and OrbManaBackground/Content/"
                        + "Foreground/Trim (game: the same); flask slots: the arches of MainLeft with the flask's own "
                        + "item art (game: the same, the flask's 2D art in the arch); skill slots: the slots of MainRight "
                        + "with the skill's icon (game: the same); XP bar ExperienceBarBackground/Fill/Marker (game: the "
                        + "same); minimap CornerMapBackground/Foreground (game: the same pieces); quest tracker: "
                        + "QuestTrackerButtonNormal (the '!' button), BulletPoint (the objective's bullet), QuestTrackerGlow "
                        + "(update halo) and the plate cut from WorldPanelQuestListBackground (the tracker's own backing "
                        + "is not in the atlas index: the closest piece, the world panel's quest list backing); buffs "
                        + "Buff/Debuff/BuffNumber (game: the same). No drawn rectangle or circle stands for a piece in "
                        + "qa_hud_full.png (the only drawn shapes of the HUD are state marks: the flask's working glow, "
                        + "the mana-short tint and the cooldown sweep, none of them on in this shot).");
            });
            then(2, () -> QaHud.writeCompare(name(), name(), QaHud.SCREENSHOT,
                    new int[][]{{0, 840, 600, 240}, {1320, 840, 600, 240}, {1520, 0, 400, 380}}, null));
        }

        private int nameWidth() {
            java.awt.image.BufferedImage scratch = new java.awt.image.BufferedImage(1, 1,
                    java.awt.image.BufferedImage.TYPE_INT_ARGB);
            java.awt.Graphics2D g = scratch.createGraphics();
            int width = GameFont.smallCapsWidth(new Engine.Canvas(g), "Enemy at the Gate", Hud.TRACKER_NAME_SIZE);
            g.dispose();
            return width;
        }
    }

    // AC3, AC4: life and mana at 100 %, 50 % and 0 %, the flasks full, half charged and empty, the
    // Q skill short of mana in the last; each state's full frame, then the three bottom strips in one
    // picture (qa_hud_states.png), the liquid's top line and the keys' text logged.
    static class QaHudStates extends QaHudScript {
        private static final double[] SHARES = {1.0, 0.5, 0.0};
        private static final String[] SHOTS = {"qa_hud_states_100", "qa_hud_states_50", "qa_hud_states_0"};
        private final int[][] liquidTops = new int[3][];

        @Override
        protected String name() {
            return "qa_hud_states";
        }

        @Override
        protected void script() {
            // Heavy Strike on Q, so that 0 % mana shows a skill short of mana.
            then(1, this::bindHeavyStrike);
            for (int i = 0; i < SHARES.length; i++) {
                int state = i;
                then(1, () -> {
                    double share = SHARES[state];
                    player.setLifeShownForTesting(player.getMaximumLife() * share);
                    player.setManaForTesting(player.getUnreservedMaximumMana() * share);
                    for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                            EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5}) {
                        Item flask = player.getEquipment().get(slot);
                        if (flask != null) {
                            flask.setCharges(Math.floor(flask.getBase().getMaxCharges() * share));
                        }
                    }
                    FrameCapture.request(SHOTS[state]);
                });
                then(1, () -> {
                    liquidTops[state] = new int[]{hud.getLastLifeLiquidTop(), hud.getLastManaLiquidTop()};
                    Skill q = player.getSkillBar().skillIn(0, player.getSkills());
                    String cost = q == null ? "no skill on Q" : q.getType().getDisplayName() + " costs "
                            + q.computeStats(player).shownManaCost() + " mana";
                    note(String.format(java.util.Locale.ROOT, "AC3 state %d %%: life %.1f / %d, mana %.1f / %d, "
                                    + "flask charges %s; %s, mana short = %b", Math.round(SHARES[state] * 100),
                            player.getLife(), player.getMaximumLife(), player.getMana(), player.getUnreservedMaximumMana(),
                            charges(), cost, q != null && player.getMana() < q.computeStats(player).shownManaCost()));
                });
            }
            then(2, () -> {
                Rectangle life = hud.lifeGlobeBox();
                Rectangle mana = hud.manaGlobeBox();
                int middle = life.y + life.height / 2;
                for (int i = 0; i < SHARES.length; i++) {
                    note(String.format(java.util.Locale.ROOT, "AC3 liquid top at %d %%: life y %s, mana y %s (globe "
                                    + "y %d-%d, middle %d; -1 = no liquid pixel drawn)", Math.round(SHARES[i] * 100),
                            liquidTops[i][0], liquidTops[i][1], life.y, life.y + life.height, middle));
                }
                // The real globe's middle from its ring (qa_hud_full's AC1: centre y 967).
                int realMiddle = QaHud.REF_MANA_GLOBE[1] + QaHud.REF_MANA_GLOBE[3] / 2;
                note(String.format(java.util.Locale.ROOT, "AC3 50 %%: liquid top %d vs the real globe's middle %d "
                                + "(from its ring) = %+d px (within 8 = %b); at 0 %% no liquid drawn = %b (life) %b (mana). "
                                + "UNVERIFIED against a real half-full globe: no frame with a known 50 %% was found; in "
                                + "%s the mana liquid's flat top is at y 963, 4 px over the middle, its share unknown",
                        liquidTops[1][0], realMiddle, liquidTops[1][0] - realMiddle,
                        Math.abs(liquidTops[1][0] - realMiddle) <= 8, liquidTops[2][0] < 0, liquidTops[2][1] < 0,
                        QaHud.MANA_HALF.caption()));
                note("AC3 empty and filled look: the globe's dark glass (OrbLifeBackground) shows where no liquid is, "
                        + "the liquid (OrbLifeContent) up to the line with the game's surface line OrbLifeTrim / "
                        + "OrbManaTrim on it; mana-short skill: the slot tinted " + "blue (unchanged behaviour)");
                noteKeys();
                composeStrips();
            });
            then(2, () -> QaHud.writeCompare(name(), "qa_hud_states_50", QaHud.MANA_HALF,
                    new int[][]{{0, 840, 600, 240}, {1320, 840, 600, 240}},
                    "the real frame's globe and flask levels are not known shares; it shows how a part-filled globe "
                            + "and part-charged flasks look"));
        }

        private String charges() {
            StringBuilder text = new StringBuilder();
            for (EquipmentSlot slot : new EquipmentSlot[]{EquipmentSlot.FLASK_1, EquipmentSlot.FLASK_2,
                    EquipmentSlot.FLASK_3, EquipmentSlot.FLASK_4, EquipmentSlot.FLASK_5}) {
                Item flask = player.getEquipment().get(slot);
                if (flask != null) {
                    text.append(slot.name().replace("FLASK_", "")).append(": ").append((int) flask.getCharges())
                            .append("/").append(flask.getBase().getMaxCharges()).append(" ");
                }
            }
            return text.toString().trim();
        }

        // AC4: the flask digits and skill keys, ours and the real HUD's.
        private void noteKeys() {
            int[] realDigitX = {312, 358, 405, 451, 498};
            for (int i = 0; i < 5; i++) {
                java.awt.Point place = hud.flaskDigitPlace(i);
                note(String.format(java.util.Locale.ROOT, "AC4 flask key '%d': ours serif bold %d px %s, left x %d "
                                + "baseline y %d; real Fontin white, digits 8 px high, left x %d baseline y 1066 (HUD "
                                + "screenshot.png and YouTube Sg2dehWquGg 2:50) -> off %+d, %+d px (within 10 = %b)",
                        i + 1, hud.flaskDigitSize(), QaHud.rgb(hud.keyTextColour()), place.x, place.y, realDigitX[i],
                        place.x - realDigitX[i], place.y - 1066,
                        Math.abs(place.x - realDigitX[i]) <= 10 && Math.abs(place.y - 1066) <= 10));
            }
            int[] realKeyX = {1420, 1472, 1530, 1585, 1640};
            for (int slot = 0; slot < SkillBar.SLOTS; slot++) {
                java.awt.Point place = hud.skillKeyPlace(slot);
                String key = player.getSkillBar().getKeyName(slot);
                note(String.format(java.util.Locale.ROOT, "AC4 skill key '%s': ours serif bold %d px %s, left x %d "
                                + "baseline y %d; real Fontin white, capitals 10 px high, left x %d baseline y 1069 "
                                + "(HUD screenshot.png) -> off %+d, %+d px (within 10 = %b)", key, hud.skillKeySize(),
                        QaHud.rgb(hud.keyTextColour()), place.x, place.y, realKeyX[slot], place.x - realKeyX[slot],
                        place.y - 1069, Math.abs(place.x - realKeyX[slot]) <= 10 && Math.abs(place.y - 1069) <= 10));
            }
            note("AC4 mouse buttons: in the game the three upper-row slots hold the left, middle and right mouse "
                    + "button's skills with a small mouse icon each; this project binds skills to Q W E R T only (the "
                    + "mouse moves and attacks), so the upper row stays empty: left out (changing bindings is out of "
                    + "scope)");
        }

        // The three states' bottom strips (y 820 to the bottom), one under the other, captioned.
        private void composeStrips() {
            int strip = 260;
            java.awt.image.BufferedImage out = new java.awt.image.BufferedImage(1920, 3 * (strip + 40),
                    java.awt.image.BufferedImage.TYPE_INT_RGB);
            java.awt.Graphics2D g = out.createGraphics();
            g.setRenderingHint(java.awt.RenderingHints.KEY_TEXT_ANTIALIASING, java.awt.RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
            g.setFont(new java.awt.Font("SansSerif", java.awt.Font.BOLD, 26));
            String[] captions = {"Life and mana 100 %, flasks full", "Life and mana 50 %, flasks half charged",
                    "Life and mana 0 %, flasks empty, Q short of mana (blue tint)"};
            for (int i = 0; i < SHOTS.length; i++) {
                java.awt.image.BufferedImage shot = QaHud.saved(SHOTS[i]);
                int y = i * (strip + 40);
                g.setColor(java.awt.Color.WHITE);
                g.drawString(captions[i] + " (" + SHOTS[i] + ".png, y 820-1080)", 20, y + 30);
                if (shot != null) {
                    g.drawImage(shot, 0, y + 40, 1920, y + 40 + strip, 0, 1080 - strip, 1920, 1080, null);
                }
            }
            g.dispose();
            FrameCapture.save("qa_hud_states", out);
        }
    }

    // AC5: a Quicksilver Flask drunk (its buff with the seconds) and a bleed shown on the player (a
    // harmful effect with the game's bleeding icon, buffvisuals r145 puncture: buffbleed.dds), the
    // quest in the tracker; the top corners against the real frame's.
    static class QaHudBuffsMinimap extends QaHudScript {
        @Override
        protected String name() {
            return "qa_hud_buffs_minimap";
        }

        @Override
        protected void script() {
            showHillockQuest();
            then(1, () -> {
                player.getEquipment().equip(EquipmentSlot.FLASK_4, new Item(ItemBase.QUICKSILVER_FLASK));
                Item flask = player.getEquipment().get(EquipmentSlot.FLASK_4);
                flask.setCharges(flask.getBase().getMaxCharges());
                note("Quicksilver Flask drunk = " + player.useFlask(EquipmentSlot.FLASK_4));
                player.addBuff(new Buff("Bleeding", "poe/ui/hud/BuffBleed.png", true, 5 * Player.getUpdatesPerSecond()));
                zone.getHud().prepareBuffPictures(player);
            });
            then(3, () -> FrameCapture.request("qa_hud_buffs_minimap"));
            then(2, () -> {
                java.util.List<Buff> buffs = player.getBuffs();
                for (int i = 0; i < buffs.size(); i++) {
                    note("AC5 icon " + (i + 1) + ": " + buffs.get(i).getName() + (buffs.get(i).isHarmful()
                            ? " (debuff, red Debuff frame)" : " (buff, Buff frame)") + ", frame " + hud.buffFrameBox(i)
                            + ", seconds plate " + hud.buffNumberBox(i) + ", seconds text " + hud.buffTextSize() + " px");
                }
                if (buffs.size() >= 2) {
                    Rectangle first = hud.buffFrameBox(0);
                    Rectangle second = hud.buffFrameBox(1);
                    note(String.format(java.util.Locale.ROOT, "AC5 buff icon: ours %dx%d at %d,%d, %d px between two "
                                    + "frames; real (%s) frame about 63x63 at 12,7 with its seconds '1:00' on the plate "
                                    + "under it, digits 9 px high -> size %+d,%+d px, corner %+d,%+d px; the gap between "
                                    + "two icons: UNVERIFIED (no frame shows two)", first.width, first.height, first.x,
                            first.y, second.x - first.x - first.width, QaHud.TRACKER_BUFF.caption(), first.width - 63,
                            first.height - 63, first.x - 12, first.y - 7));
                }
                FrameCapture.note(QaHud.compareBox("AC5 minimap", Minimap.bounds(), QaHud.REF_MINIMAP,
                        "the dark square's edges, " + QaHud.HOW + "; YouTube Sg2dehWquGg 2:50 agrees (x 1643-1914, "
                                + "y 8-278)"));
                java.util.List<Rectangle> entries = hud.getTrackerEntries();
                Rectangle plate = hud.getLastTrackerBox();
                if (!entries.isEmpty() && plate != null) {
                    Rectangle entry = entries.get(0);
                    int capHeight = (int) Math.round(0.662 * Hud.TRACKER_NAME_SIZE);
                    FrameCapture.note(QaHud.compareBox("AC5 tracker's first line", new Rectangle(entry.x,
                                    entry.y + Hud.TRACKER_NAME_SIZE - capHeight, QaHud.REF_TRACKER_NAME[2], capHeight),
                            QaHud.REF_TRACKER_NAME, "name's left x 1620 and capitals y 299-312.5 (the width is "
                                    + "qa_hud_full's), " + QaHud.HOW));
                    note("AC5 tracker plate " + plate + ", minimap bottom " + Minimap.bottom()
                            + ": the tracker covers the minimap = " + plate.intersects(Minimap.bounds()));
                } else {
                    note("AC5 tracker: nothing drawn  <-- WRONG");
                }
            });
            then(2, () -> QaHud.writeCompare(name(), name(), QaHud.TRACKER_BUFF,
                    new int[][]{{0, 0, 400, 200}, {1520, 0, 400, 400}}, null));
        }
    }

    // AC6, AC7, AC10: eight items and currency on the ground near the player (a normal, a magic, a
    // rare item, a currency stack, a gem, a quest item, a Scroll of Wisdom and a second normal one,
    // some in a pile so their labels stack), the labels' colours and boxes, a hovered label, the
    // frame times over 300 updates, and the list of differences found (AC7).
    static class QaHudLabels extends QaHudScript {
        private static final int FRAMES = 300;
        private final java.util.List<GroundItem> dropped = new java.util.ArrayList<>();
        private final java.util.List<String> kinds = new java.util.ArrayList<>();
        private final java.util.List<Rectangle> boxes = new java.util.ArrayList<>();

        @Override
        protected String name() {
            return "qa_hud_labels";
        }

        @Override
        protected void script() {
            showHillockQuest();
            then(1, () -> {
                java.util.List<Item> rolledMagic = ItemGenerator.rolls(ItemBase.IRON_GAUNTLETS, Rarity.MAGIC, 2, 1, 8001);
                java.util.List<Item> rolledRare = ItemGenerator.rolls(ItemBase.RUSTED_SWORD, Rarity.RARE, 2, 1, 8002);
                Object[][] items = {
                        {"normal", new Item(ItemBase.IRON_HAT), -260, 40},
                        {"magic", rolledMagic.get(0), -60, 120},
                        {"rare", rolledRare.get(0), -40, 135},
                        {"currency stack", new Item(ItemBase.ORB_OF_TRANSMUTATION, 3), 160, 60},
                        {"gem", ItemGenerator.gem(GemType.FIREBALL), 180, 75},
                        {"quest item", new Item(ItemBase.BOOK_OF_SKILL_A1Q6), -200, 230},
                        {"Scroll of Wisdom", new Item(ItemBase.SCROLL_OF_WISDOM, 4), 120, 240},
                        {"normal", new Item(ItemBase.PLATE_VEST), -30, 150},
                        // Redbeak, the game's unique Rusted Sword (words row 42, list UNIQUE_ITEM).
                        // No unique drops in this project, so the scenario makes one to show its label.
                        {"unique", new Item(ItemBase.RUSTED_SWORD, Rarity.UNIQUE, "Redbeak", java.util.List.of()),
                                250, 170},
                };
                for (Object[] entry : items) {
                    double x = player.getFeetX() + (int) entry[2];
                    double y = player.getFeetY() + (int) entry[3];
                    GroundItem ground = new GroundItem((Item) entry[1], x, y);
                    zone.getInstance().addGroundItem(ground);
                    dropped.add(ground);
                    kinds.add((String) entry[0]);
                }
                note("dropped " + dropped.size() + " items within 300 px of the player at "
                        + Math.round(player.getFeetX()) + "," + Math.round(player.getFeetY())
                        + " (the unique one, Redbeak, made by the scenario with Rarity.UNIQUE)");
            });
            then(3, () -> FrameCapture.request("qa_hud_labels"));
            then(2, () -> {
                java.awt.image.BufferedImage shot = QaHud.saved("qa_hud_labels");
                boolean overlap = false;
                boxes.clear();
                for (int i = 0; i < dropped.size(); i++) {
                    Rectangle box = zone.getGroundLabels().labelBoxOf(dropped.get(i));
                    boxes.add(box);
                    for (int j = 0; j < i; j++) {
                        overlap |= box != null && boxes.get(j) != null && box.intersects(boxes.get(j));
                    }
                }
                for (int i = 0; i < dropped.size(); i++) {
                    GroundItem ground = dropped.get(i);
                    Rectangle box = boxes.get(i);
                    java.awt.Color colour = GroundLabels.labelColour(ground.item());
                    java.awt.Color real = realColour(kinds.get(i), ground.item());
                    int[] drawn = box == null ? new int[3] : QaHud.brightest(shot, box);
                    int spotY = zone.getCamera().toScreenY(ground.y());
                    int above = box == null ? -1 : spotY - box.y - box.height;
                    // A label further up than its own place was pushed up by the overlap stacking:
                    // its own place overlaps a label already placed, so it goes 1 px above that one,
                    // as the game stacks a pile's labels.
                    String why = above > GroundLabels.ITEM_LABEL_ABOVE_SPOT
                            ? " (pushed up " + (above - GroundLabels.ITEM_LABEL_ABOVE_SPOT) + " px by the stacking: its own "
                            + "place overlaps the labels of nearby items, so it sits 1 px above them)"
                            : " (its own place, nothing to stack over)";
                    note(String.format(java.util.Locale.ROOT, "AC6 %s '%s': text colour %s (brightest pixel drawn "
                                    + "%s), game's %s -> within 25 per channel = %b; box %s; box bottom %d px above the "
                                    + "item's spot%s", kinds.get(i),
                            ground.item().getShownName(), QaHud.rgb(colour), QaHud.rgb(drawn), QaHud.rgb(real),
                            QaHud.within(drawn, real, 25), box, above, why));
                }
                note("AC6 labels: " + GroundLabels.ITEM_LABEL_SIZE + " px small capitals (lower case at "
                        + GameFont.SMALL_CAPS_SHARE + "), box " + GroundLabels.ITEM_LABEL_HEIGHT + " px high, back "
                        + QaHud.rgb(GroundLabels.ITEM_LABEL_BACK) + " alpha " + GroundLabels.ITEM_LABEL_BACK.getAlpha()
                        + ", no edge, stacked 1 px apart; real (" + QaHud.LABELS.caption() + "): capitals 12.5 px and "
                        + "small capitals 9.3 px high (Fontin SmallCaps), box 29 px high, about 86 % dark (alpha about "
                        + "220), no edge, stacked labels 0-1 px apart; labels overlap in the shot = " + overlap);
                int[] realMagic = QaHud.brightest(QaHud.LABELS.load(System.getProperty("capture.dir")),
                        new Rectangle(1125, 846, 120, 22));
                note("AC6 real magic label text, brightest pixel of 'Padded Vest' in the still: " + QaHud.rgb(realMagic)
                        + " (video compression lifts it; the game's magic colour is " + QaHud.rgb(Rarity.MAGIC.getColour())
                        + ")");
                // The hover highlight: the mouse on the first label.
                Rectangle first = boxes.get(0);
                if (first != null) {
                    game.getMouse().placeAt(first.x + first.width / 2, first.y + first.height / 2);
                }
            });
            then(2, () -> FrameCapture.request("qa_hud_labels_hover"));
            then(2, () -> {
                note("AC6 hovered label (mouse on the first): lighter opaque back "
                        + QaHud.rgb(GroundLabels.ITEM_LABEL_HOVER_BACK) + " with a 1 px edge in its text colour, in "
                        + "qa_hud_labels_hover.png (the game's highlight: UNVERIFIED, no frame shows a hovered label)");
                game.getMouse().placeAt(QaHud.MOUSE_AWAY.x, QaHud.MOUSE_AWAY.y);
                // Timed from here: the steps before read the saved pictures from disk, not the game's work.
                frames.clear();
                recording = true;
            });
            thenWhen(() -> frames.size() >= FRAMES, 1, () -> {
                recording = false;
                java.util.List<Double> measured = new java.util.ArrayList<>(frames.subList(0, FRAMES));
                FrameCapture.note(frameTimeSummary("AC10 qa_hud_labels: frame time over 300 updates with the "
                        + dropped.size() + " dropped items' labels and the whole HUD", measured));
                FrameCapture.note(frameLimits("AC10 qa_hud_labels 300 updates", measured));
                writeDifferences();
            });
            then(2, () -> {
                int left = Integer.MAX_VALUE;
                int top = Integer.MAX_VALUE;
                int right = 0;
                int bottom = 0;
                for (Rectangle box : boxes) {
                    if (box != null) {
                        left = Math.min(left, box.x);
                        top = Math.min(top, box.y);
                        right = Math.max(right, box.x + box.width);
                        bottom = Math.max(bottom, box.y + box.height);
                    }
                }
                int width = right - left + 40;
                int height = bottom - top + 40;
                // The real still's stacked labels are centred near 1145,895 (x 1000-1290, y 840-950).
                int realX = Math.max(0, Math.min(1920 - width, 1145 - width / 2));
                int realY = Math.max(0, Math.min(1080 - height, 895 - height / 2));
                // Eight numbers: ours x, y, width, height, then the real picture's x, y (and two unused).
                int[] labels = {Math.max(0, left - 20), Math.max(0, top - 20), width, height, realX, realY, 0, 0};
                QaHud.writeCompare(name(), name(), QaHud.LABELS, new int[][]{labels},
                        "the crop shows our labels (left) beside the real still's labels (right), regions of the same "
                                + "size; the real still has no unique, gem, currency or quest label to set beside ours");
            });
            then(1, () -> {
                for (GroundItem ground : dropped) {
                    zone.getInstance().removeGroundItemNow(ground);
                }
            });
        }

        // The game's colour for a label of that kind (PoE's default item filter colours, reference F8).
        private static java.awt.Color realColour(String kind, Item item) {
            return switch (kind) {
                case "currency stack", "Scroll of Wisdom" -> new java.awt.Color(170, 158, 130);
                case "gem" -> new java.awt.Color(27, 162, 155);
                case "quest item" -> new java.awt.Color(74, 230, 58);
                case "magic" -> new java.awt.Color(136, 136, 255);
                case "rare" -> new java.awt.Color(255, 255, 119);
                case "unique" -> new java.awt.Color(175, 96, 37);
                default -> new java.awt.Color(200, 200, 200);
            };
        }

        // AC7: what a player would see differ, and what became of it.
        private void writeDifferences() {
            String[] differences = {
                    "Bottom frames (MainLeft / MainRight): ours were drawn at 0.625 of the art, from the screen's "
                            + "edges; the game's are 8 % larger (0.677, flask arches 46.4 px apart) with the statues cut "
                            + "by the screen's edges. Fixed: Hud.FRAME_SCALE 0.625 -> 0.677, the left frame starts at "
                            + "x -40 (LEFT_FRAME_X), the right ends 46 px past the edge (RIGHT_FRAME_PAST_EDGE); "
                            + "frame top y 874 -> 857 (qa_hud_full.png, AC1 lines).",
                    "Globes: 201 px at x 136 / 1784 -> 218 px at x 108 / 1808 with the frames, the rings now where "
                            + "the game's are (within 2 px). Fixed (GLOBE_PICTURE_SIZE at FRAME_SCALE).",
                    "Globe liquid: a straight cut with no surface line; the game's liquid has a light line on its "
                            + "flat top. Fixed: the game's OrbLifeTrim / OrbManaTrim drawn at the liquid's top "
                            + "(qa_hud_states.png, 50 %).",
                    "Life / mana numbers: '66 / 66' in 28 px sans-serif over the globe; the game (its 'always show' "
                            + "option) writes 'Life: 69/78' in a small white serif. Fixed: 'Life: 66/66' at 19 px serif.",
                    "Flask keys 1-5: 18 px white sans-serif at the arch's left edge; the game's are small white serif "
                            + "digits under the flask's left side. Fixed: 13 px bold serif at x arch - 16, baseline "
                            + "1066 (AC4 lines).",
                    "Skill keys Q W E R T: 13 px cream sans-serif; the game's are white serif capitals 10 px high. "
                            + "Fixed: 15 px bold serif, white (AC4 lines).",
                    "XP bar: 10 parts with thin stretched markers, from x 550 to 1354, 23 px high; the game's has 19 "
                            + "beads (20 parts), x 552-1370, 24 px. Fixed: XP_MARKERS 10 -> 20, beads at their own "
                            + "size, the bar between the frames' pillars at FRAME_SCALE.",
                    "Minimap: 250 px, 26 px from the right edge, a 26 px soft edge; the game's is about 272 x 270, "
                            + "6 px from the edge, with a firm edge. Fixed: Minimap.SIZE 250 -> 270, MARGIN 26 -> 6, "
                            + "TOP 6 -> 7, FADE 26 -> 8.",
                    "Quest tracker: right-aligned 34 / 28 px sans-serif text at y 410 under the zone's name lines; the "
                            + "game's sits right under the minimap (name baseline y 312) on a dark plate, the name in "
                            + "gold small capitals, the objective after a bullet, a '!' button at the right. Fixed: "
                            + "QUEST_TRACKER_TOP 410 -> 285, the plate, BulletPoint and QuestTrackerButtonNormal "
                            + "pieces, 19 / 18 px serif (qa_hud_full.png, qa_hud_buffs_minimap.png).",
                    "Zone name, monster level and FPS lines under the minimap: the game shows none there. Not "
                            + "fixable without removing a project feature: moved under the quest tracker.",
                    "Buff icons: corner 10,10 and the seconds in 28 px text overhanging the plate; the game's at "
                            + "12,7 with small white digits on the plate. Fixed: BUFF_LEFT/TOP 12,7, 15 px bold serif "
                            + "(qa_hud_buffs_minimap.png).",
                    "Ground labels: 22 px sans-serif in a 30 px box with a 1 px edge in the rarity's colour, "
                            + "stacked 2 px apart, currency / gems / quest items white; the game's are small capitals "
                            + "in a 29 px dark box with no edge, stacked 0-1 px apart, currency tan, gems teal, quest "
                            + "items green. Fixed (ZoneScene ITEM_LABEL_*, labelColour; qa_hud_labels.png).",
                    "Font: the game's Fontin (and Fontin SmallCaps) is not in the project. Not fixable: no font "
                            + "file may be added; Java's serif stands in, small capitals drawn at two sizes (GameFont).",
                    "Upper skill row: the game shows the mouse buttons' skills there with small mouse icons; ours "
                            + "stays empty. Left out: the project binds skills to Q W E R T (out of scope).",
                    "Shop button, 'i' button, 'Menu' label and button, party list, chat, social buttons: left out "
                            + "(not in the project, spec 080's allowed differences).",
                    "Quest tracker plate: the tracker's own backing piece is not in the atlas index; the plate is "
                            + "cut from WorldPanelQuestListBackground (its body and right ornament, the left fading in). "
                            + "Not fixable exactly: closest piece.",
                    "Unique items: the game's labels are brown #AF6025; the project had no unique rarity, so no "
                            + "unique label could exist. Fixed: Rarity.UNIQUE (the game's Rarity row 3, no rolled "
                            + "modifiers) with the colour (175,96,37), its tooltip header and separator cut from the "
                            + "atlas (ItemsHeaderUnique*, ItemsSeparatorUnique); the Redbeak label in qa_hud_labels.png. "
                            + "Nothing drops a unique yet (no unique item list in the project).",
                    "Zone name too close to the tracker: its 40 px capitals stood about 7 px under the plate. "
                            + "Fixed: ZoneScene.CORNER_UNDER 36 -> 56 (about 27 px clear); a tracker so tall that the "
                            + "lines would reach the right frame puts them beside it instead.",
                    "Life flask buff: in the game drinking a life or mana flask shows a buff icon too; ours only for "
                            + "Quicksilver. Left out (behaviour, out of scope).",
                    "Globe swirl: the game's liquid moves; ours is still. Not fixable here (spec 080's allowed "
                            + "differences).",
                    "Key help text at the bottom middle ('Click: move / attack ...'): the game has none. Left as is "
                            + "(the project's help, F1 shows all keys).",
            };
            for (int i = 0; i < differences.length; i++) {
                FrameCapture.note("AC7 difference " + (i + 1) + ": " + differences[i]);
            }
        }
    }
}
