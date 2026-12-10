package scenarios;

import Engine.FrameCapture;
import Exile.actors.PassiveTree;
import Exile.combat.Stat;
import Exile.ui.PassiveTooltip;
import Exile.ui.PassiveTreeScreen;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import scenarios.Spec068PassiveTreeLinkArt.TreeLinkScript;
import scenarios.Spec080HudVsRealGame.QaHud;
import scenarios.Spec081InventoryPanelVsRealGame.QaInv;
import scenarios.Spec119CharacterPanelVsRealGame.QaSheet;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenario of spec 123-passive-tree-screen-vs-real-game: the passive tree screen (points
// bars, node frames, popups, refund footer, the start's attribute numbers) next to real 1080p
// frames of PoE 1's tree. The scenarios tree_bubbles and tree_links_zoom_near the spec also lists
// are spec 068's, registered there.
public final class Spec123PassiveTreeScreenVsRealGame {
    private Spec123PassiveTreeScreenVsRealGame() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("qa_tree_look", QaTreeLook::new);
    }

    static final int START_ZOOM = 5;
    static final int SAMPLE = 300;
    static final String HOW = "read by eye on 2x-6x crops of the still (scratch/real in the attempt's folder), +-3 px";
    static final String VIDEO = "idWoxpHbJ6g";

    // The real tree screen: one English PoE 1 video ("Path Of Exile For Beginners: Skill Tree
    // Explained"), frames saved at 1920x1080.
    static final class RealTree {
        static final QaHud.Real BAR = new QaHud.Real("YouTube " + VIDEO + " at 2:18 (138 s, still 84-480-6/f010): "
                + "the tree, '1 Point Left' and '0 Refund Points Left' side by side under the 'Skills' title, the "
                + "small node 'Melee Damage and Life' hovered", null, VIDEO, "84-480-6/f010.png");
        static final QaHud.Real NOTABLE = new QaHud.Real("YouTube " + VIDEO + " at 2:42 (162 s, still 84-480-6/f014): "
                + "the notable 'Butchery' hovered", null, VIDEO, "84-480-6/f014.png");
        static final QaHud.Real KEYSTONE = new QaHud.Real("YouTube " + VIDEO + " at 3:42 (222 s, still "
                + "84-480-6/f024): the keystone 'Avatar of Fire' hovered", null, VIDEO, "84-480-6/f024.png");
        static final QaHud.Real MEDALLION = new QaHud.Real("YouTube " + VIDEO + " at 7:20 (440 s, still "
                + "0-820-40/f012): the Marauder's start, Strength 32, Dexterity 14, Intelligence 14 in its sockets",
                null, VIDEO, "0-820-40/f012.png");

        // Boxes {x, y, width, height} at 1080p.
        static final int[] LEFT_BAR = {730, 104, 226, 27};
        static final int[] RIGHT_BAR = {963, 104, 226, 27};
        // The popups: the title bar's top left to the body's bottom right; where the mouse's tip
        // was; the title bar's height; the title's and the first stat line's baselines.
        static final int[] SMALL_TIP = {1052, 458, 363, 175};
        static final Point SMALL_MOUSE = new Point(1036, 462);
        static final int[] NOTABLE_TIP = {789, 351, 735, 236};
        static final Point NOTABLE_MOUSE = new Point(771, 357);
        static final int[] KEYSTONE_TIP = {710, 349, 637, 217};
        static final Point KEYSTONE_MOUSE = new Point(693, 354);
        static final int HEADER_HEIGHT = 58;
        static final int TITLE_BASELINE = 37;
        static final int FIRST_LINE_BASELINE = 98;
        static final int LINE_PITCH = 22;
        static final int FOOTER_AFTER_LAST = 42;
        // Node frames: outer edge to edge, and the icon's disc inside the ring (px on the still;
        // 6x crops of f014 for the small node at 600,438 and the notable 'Butchery' at 760,345, 5x
        // of f024 for the keystone 'Avatar of Fire' at 677,312).
        static final double[][] FRAME_AND_ICON = {{48, 35}, {78, 54}, {116, 68}};
        // The medallion (f012, 3x crop): body centre 1219,449, 208 px across; the three numbers'
        // middles, offsets from that centre.
        static final double MEDALLION_DIAMETER = 208;
        static final double[][] SOCKETS = {{-50, 34}, {50, 34}, {2, -52}};

        static final QaSheet.Text LEFT_TEXT = new QaSheet.Text("points bar text", new int[]{740, 107, 206, 21}, 600,
                false, false);
        static final QaSheet.Text RIGHT_TEXT = new QaSheet.Text("refund bar text", new int[]{973, 107, 206, 21}, 600,
                false, true);
        static final QaSheet.Text SMALL_TITLE = new QaSheet.Text("title 'Melee Damage and Life'",
                new int[]{1110, 468, 250, 38}, 450, false, false);
        static final QaSheet.Text SMALL_STAT = new QaSheet.Text("first stat line", new int[]{1054, 540, 350, 20}, 250,
                false, false);
        static final QaSheet.Text SMALL_FOOTER = new QaSheet.Text("footer 'Click to allocate'",
                new int[]{1054, 604, 200, 22}, 300, false, true);
        static final QaSheet.Text NOTABLE_TITLE = new QaSheet.Text("title 'Butchery'", new int[]{1060, 365, 200, 32}, 450,
                false, false);
        static final QaSheet.Text NOTABLE_STAT = new QaSheet.Text("first stat line", new int[]{791, 433, 600, 20}, 250,
                false, false);
        static final QaSheet.Text KEYSTONE_TITLE = new QaSheet.Text("title 'Avatar of Fire'",
                new int[]{900, 362, 260, 32}, 450, false, false);
        static final QaSheet.Text KEYSTONE_STAT = new QaSheet.Text("first stat line", new int[]{713, 428, 620, 20}, 250,
                false, false);
        static final int[][] NUMBER_AREAS = {{1160, 477, 18, 13}, {1260, 477, 18, 13}, {1212, 391, 18, 13}};
    }

    // AC1-AC8 on a new Marauder with 2 unspent points and 1 refund point.
    static class QaTreeLook extends TreeLinkScript {
        private static final String SHOT = "qa_tree_look";
        private PassiveTree.Node thickSkin;
        private PassiveTree.Node resolute;
        private PassiveTree.Node next;
        private int unspentBefore;
        private int refundsBefore;
        private List<Point> walk;
        private int walkStep = -1;

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (walkStep >= 0 && walk != null && !walk.isEmpty()) {
                Point at = walk.get(walkStep % walk.size());
                game.getMouse().placeAt(at.x, at.y);
                walkStep++;
            }
        }

        @Override
        protected void setUp() {
            then(1, () -> {
                passives.addPoints(2);
                passives.addRefundPoints(1);
                thickSkin = byName("Thick Skin");
                resolute = byName("Resolute Technique");
                FrameCapture.note("setup: a new " + player.getCharacterClass().getDisplayName() + " level "
                        + player.getLevel() + ", unspent points " + passives.getUnspentPoints() + ", refund points "
                        + passives.getRefundPoints());
            });
            openTreeAt(START_ZOOM);
            then(5, () -> FrameCapture.request(SHOT + "_full"));
            then(2, this::writeBar);
            hover(() -> thickSkin, RealTree.NOTABLE_MOUSE, SHOT + "_tooltip");
            then(2, () -> writeTooltip(SHOT + "_tooltip", thickSkin, RealTree.NOTABLE, RealTree.NOTABLE_TIP,
                    RealTree.NOTABLE_MOUSE, RealTree.NOTABLE_TITLE, RealTree.NOTABLE_STAT, null));
            hover(() -> resolute, RealTree.KEYSTONE_MOUSE, SHOT + "_keystone");
            then(2, () -> writeTooltip(SHOT + "_keystone", resolute, RealTree.KEYSTONE, RealTree.KEYSTONE_TIP,
                    RealTree.KEYSTONE_MOUSE, RealTree.KEYSTONE_TITLE, RealTree.KEYSTONE_STAT, null));
            then(1, () -> next = nextToStart());
            hover(() -> next, RealTree.SMALL_MOUSE, SHOT + "_small");
            then(2, () -> writeTooltip(SHOT + "_small", next, RealTree.BAR, RealTree.SMALL_TIP, RealTree.SMALL_MOUSE,
                    RealTree.SMALL_TITLE, RealTree.SMALL_STAT, RealTree.SMALL_FOOTER));
            then(2, () -> QaHud.writeCompare(SHOT + "_tooltip", SHOT + "_tooltip", RealTree.NOTABLE,
                    new int[][]{{700, 300, 900, 320}}, null));
            clicks();
            barLines();
            speed();
            then(1, () -> {
                for (int i = 0; i < DIFFERENCES.length; i++) {
                    FrameCapture.note("AC5 difference " + (i + 1) + ": " + DIFFERENCES[i]);
                }
                FrameCapture.note("AC6 qa_tree_look_bar_compare.png: ours left (qa_tree_look_full, top 200 px), right "
                        + RealTree.BAR.caption() + "; qa_tree_look_tooltip_compare.png: ours left (Thick Skin hovered), "
                        + "right " + RealTree.NOTABLE.caption());
            });
            closeTree();
        }

        // Puts a node under the given screen point at the start zoom, the mouse on it, then shoots.
        private void hover(java.util.function.Supplier<PassiveTree.Node> node, Point at, String shot) {
            then(1, () -> {
                PassiveTree.Node target = node.get();
                double z = tree.getZoom();
                tree.showAt(START_ZOOM, target.getX() - (at.x - 960) / z, target.getY() - (at.y - 540) / z);
                Point on = tree.screenPoint(target);
                game.getMouse().placeAt(on.x, on.y);
            });
            then(10, () -> FrameCapture.request(shot));
        }

        // AC1 bars, AC2 node frames, AC3 the first bar lines, the bar's compare image, the bubbles.
        private void writeBar() {
            BufferedImage full = QaHud.saved(SHOT + "_full");
            if (full != null) {
                FrameCapture.save(SHOT + "_bar", full.getSubimage(0, 0, 1920, 200));
            }
            QaHud.writeCompare(SHOT + "_bar", SHOT + "_full", RealTree.BAR, new int[][]{{0, 0, 1920, 200}}, null);
            BufferedImage real = RealTree.BAR.load(System.getProperty("capture.dir"));
            FrameCapture.note("AC1 real bars: " + RealTree.BAR.caption() + "; boxes " + HOW);
            FrameCapture.note(QaSheet.compare("points bar (PassiveSkillScreenPointsBackground)", bar(0),
                    RealTree.LEFT_BAR, HOW));
            FrameCapture.note(QaSheet.compare("refund bar (the same piece, right of it)", bar(1), RealTree.RIGHT_BAR, HOW));
            if (full != null && real != null) {
                letters("points bar text (ours '" + tree.getLastBarLines().get(0) + "', the frame's '1 Point Left')",
                        full, real, RealTree.LEFT_TEXT, RealTree.LEFT_TEXT);
                letters("refund bar text (ours '" + tree.getLastBarLines().get(1) + "', the frame's '0 Refund Points "
                        + "Left')", full, real, RealTree.RIGHT_TEXT, RealTree.RIGHT_TEXT);
                colour("bar text", QaSheet.colour(full, RealTree.LEFT_TEXT), QaSheet.colour(real, RealTree.LEFT_TEXT),
                        PassiveTreeScreen.BAR_TEXT);
            }
            FrameCapture.note("AC3 wording at the start: " + tree.getLastBarLines() + " (2 points, 1 refund point); the "
                    + "frame writes '1 Point Left' and '0 Refund Points Left', the game's strings PassiveTreePointLeft / "
                    + "PassiveTreePointsLeft (clientstrings r135 / r136) and PassiveTreeRefundLeft / RefundsLeft (r133 / "
                    + "r134): taken from the frame (it matches those rows), not HUDPassivePoint(s)");
            writeFrames();
            writeBubbles(full);
        }

        private static Rectangle bar(int i) {
            return new Rectangle(PassiveTreeScreen.BAR_LEFT + i * (PassiveTreeScreen.BAR_WIDTH
                    + PassiveTreeScreen.BAR_GAP), PassiveTreeScreen.BAR_TOP, PassiveTreeScreen.BAR_WIDTH,
                    PassiveTreeScreen.BAR_HEIGHT);
        }

        // AC2: each kind's frame and icon at the start zoom, ours and the frame's.
        private void writeFrames() {
            String[] kinds = {"small node", "notable", "keystone"};
            PassiveTree.Kind[] kind = {PassiveTree.Kind.NORMAL, PassiveTree.Kind.NOTABLE, PassiveTree.Kind.KEYSTONE};
            String[] pieces = {"PassiveSkillScreenPassiveFrame", "PassiveSkillScreenNotableFrame",
                    "PassiveSkillScreenKeystoneFrame"};
            double z = tree.getZoom();
            for (int i = 0; i < 3; i++) {
                long frame = Math.round(PassiveTreeScreen.FRAME_PIECE_WIDTH[i] * PassiveTreeScreen.ART_UNITS * z);
                long icon = Math.round(PassiveTreeScreen.iconUnits(kind[i]) * z);
                double ours = (double) frame / icon;
                double real = RealTree.FRAME_AND_ICON[i][0] / RealTree.FRAME_AND_ICON[i][1];
                FrameCapture.note(String.format(Locale.ROOT, "AC2 %s at the start zoom (%.2f): frame %d px, icon %d px, "
                                + "ratio ours %.2f; the frame's %.0f px / %.0f px = %.2f -> within 0.1 = %b; pieces %s"
                                + "Normal / CanAllocate / Active (by the node's state)", kinds[i], z, frame, icon, ours,
                        RealTree.FRAME_AND_ICON[i][0], RealTree.FRAME_AND_ICON[i][1], real, Math.abs(ours - real) <= 0.1,
                        pieces[i]));
            }
            FrameCapture.note("AC2 drawn shapes: no circle or rectangle over a node or a bar (frames, bars and the popup's "
                    + "title bar are pieces); the attribute numbers' discs are gone (the medallion's own lit sockets show); "
                    + "the popup's body is a drawn dark fill (no piece for it, reference F4)");
        }

        // The attribute numbers on the start, ours against the frame's (scaled to our medallion).
        private void writeBubbles(BufferedImage full) {
            Point start = tree.screenPoint(passives.getStart());
            double z = tree.getZoom();
            // Our medallion's body is 250 picture px (500 units) across, its middle 10 units right
            // of and 10 above the node.
            double scale = 500 * z / RealTree.MEDALLION_DIAMETER;
            BufferedImage real = RealTree.MEDALLION.load(System.getProperty("capture.dir"));
            String[] names = {"Strength (red)", "Dexterity (green)", "Intelligence (blue)"};
            int[] values = tree.getLastBubbles();
            for (int i = 0; i < 3; i++) {
                double ourX = PassiveTreeScreen.BUBBLES[i][0] * z - 10 * z;
                double ourY = PassiveTreeScreen.BUBBLES[i][1] * z + 10 * z;
                double realX = RealTree.SOCKETS[i][0] * scale;
                double realY = RealTree.SOCKETS[i][1] * scale;
                int[] area = RealTree.NUMBER_AREAS[i];
                int[] realColour = real == null ? new int[3] : QaHud.brightest(real, new Rectangle(area[0], area[1],
                        area[2], area[3]));
                int bx = start.x + (int) Math.round(PassiveTreeScreen.BUBBLES[i][0] * z);
                int by = start.y + (int) Math.round(PassiveTreeScreen.BUBBLES[i][1] * z);
                int[] ourColour = QaHud.brightest(full, new Rectangle(bx - 6, by - 5, 12, 10));
                FrameCapture.note(String.format(Locale.ROOT, "AC1 start's %s number %d: ours %.0f,%.0f px from the "
                                + "medallion's middle, the frame's %.0f,%.0f (its %.0f px medallion scaled to ours) -> off "
                                + "%.0f px (within 10 = %b); colour ours %s (constant %s), the frame's %s -> within 30 = %b",
                        names[i], values.length > i ? values[i] : -1, ourX, ourY, realX, realY,
                        RealTree.MEDALLION_DIAMETER, Math.hypot(ourX - realX, ourY - realY),
                        Math.hypot(ourX - realX, ourY - realY) <= 10, QaHud.rgb(ourColour),
                        QaHud.rgb(PassiveTreeScreen.BUBBLE_COLOURS[i]), QaHud.rgb(realColour),
                        QaInv.close(ourColour, realColour, 30)));
            }
            FrameCapture.note("AC1 start numbers: ours Str/Dex/Int " + java.util.Arrays.toString(values) + " = the "
                    + "character panel's " + player.getStats().getInt(Stat.STRENGTH) + "/"
                    + player.getStats().getInt(Stat.DEXTERITY) + "/" + player.getStats().getInt(Stat.INTELLIGENCE)
                    + "; source of the frame: " + RealTree.MEDALLION.caption());
        }

        // AC1 and AC4 of one hovered popup.
        private void writeTooltip(String shot, PassiveTree.Node node, QaHud.Real realShot, int[] realBox, Point realMouse,
                                  QaSheet.Text realTitle, QaSheet.Text realStat, QaSheet.Text realFooter) {
            BufferedImage ours = QaHud.saved(shot);
            BufferedImage real = realShot.load(System.getProperty("capture.dir"));
            Rectangle box = tree.getTooltipBounds();
            Point mouse = new Point(game.getMouse().getX(), game.getMouse().getY());
            FrameCapture.note("AC4 " + shot + ": node " + node.getId() + " " + node.getKind() + " title '"
                    + PassiveTooltip.title(node) + "', stat lines " + PassiveTooltip.lines(node) + ", footer '"
                    + tree.footer(node) + "' (unspent " + passives.getUnspentPoints() + ", refunds "
                    + passives.getRefundPoints() + ")" + rowCheck(node));
            FrameCapture.note(String.format(Locale.ROOT, "AC1 %s popup: ours %s, mouse %d,%d (box %+d,%+d from it); the "
                            + "frame's x %d y %d w %d h %d (%s), mouse %d,%d (box %+d,%+d) -> place off %+d,%+d px "
                            + "(within 10 = %b); the width and height follow the text (different texts), judged by the "
                            + "lines below", shot, rect(box), mouse.x, mouse.y, box.x - mouse.x, box.y - mouse.y,
                    realBox[0], realBox[1], realBox[2], realBox[3], realShot.caption(), realMouse.x, realMouse.y,
                    realBox[0] - realMouse.x, realBox[1] - realMouse.y, (box.x - mouse.x) - (realBox[0] - realMouse.x),
                    (box.y - mouse.y) - (realBox[1] - realMouse.y),
                    Math.abs((box.x - mouse.x) - (realBox[0] - realMouse.x)) <= 10
                            && Math.abs((box.y - mouse.y) - (realBox[1] - realMouse.y)) <= 10));
            FrameCapture.note(String.format(Locale.ROOT, "AC1 %s lines: title bar height ours %d (the header pieces at "
                            + "%.2f), the frame's %d; title baseline %d / %d px under the top; first stat line's baseline "
                            + "%d / %d; line pitch %d / %d; footer %d / %d px under the last line; narrowest width %d "
                            + "(MIN_WIDTH) / the frame's narrowest popup 363", shot, PassiveTooltip.headerHeight(),
                    PassiveTooltip.HEADER_SCALE, RealTree.HEADER_HEIGHT, PassiveTooltip.TITLE_BASELINE,
                    RealTree.TITLE_BASELINE, PassiveTooltip.headerHeight() + PassiveTooltip.FIRST_LINE,
                    RealTree.FIRST_LINE_BASELINE, PassiveTooltip.LINE_HEIGHT, RealTree.LINE_PITCH,
                    PassiveTooltip.FOOTER_GAP, RealTree.FOOTER_AFTER_LAST,
                    PassiveTooltip.MIN_WIDTH));
            if (ours == null || real == null) {
                FrameCapture.note("AC4 " + shot + ": pictures missing  <-- WRONG");
                return;
            }
            int top = box.y + PassiveTooltip.headerHeight();
            QaSheet.Text ourTitle = new QaSheet.Text("title", new int[]{box.x + 50, box.y + 8, box.width - 100, 40}, 450,
                    false, false);
            QaSheet.Text ourStat = new QaSheet.Text("first stat line", new int[]{box.x + 2, top + PassiveTooltip.FIRST_LINE
                    - 16, box.width - 4, 20}, 250, false, false);
            letters(shot + " title (ours '" + PassiveTooltip.title(node) + "')", ours, real, ourTitle, realTitle);
            letters(shot + " first stat line", ours, real, ourStat, realStat);
            colour(shot + " title", QaSheet.colour(ours, ourTitle), QaSheet.colour(real, realTitle), PassiveTooltip.TITLE);
            colour(shot + " stat line", QaSheet.colour(ours, ourStat), QaSheet.colour(real, realStat), PassiveTooltip.STAT);
            if (realFooter != null) {
                QaSheet.Text ourFooter = new QaSheet.Text("footer", new int[]{box.x + 2, footerTop(box, node),
                        box.width - 4, 22}, 300, false, true);
                letters(shot + " footer ('" + tree.footer(node) + "', the frame's 'Click to allocate')", ours, real,
                        ourFooter, realFooter);
                colour(shot + " footer", QaSheet.colour(ours, ourFooter), QaSheet.colour(real, realFooter),
                        PassiveTooltip.FOOTER);
            }
        }

        // The top of the area holding a popup's footer letters (its baseline 17 px lower).
        private static int footerTop(Rectangle box, PassiveTree.Node node) {
            return box.y + PassiveTooltip.headerHeight() + PassiveTooltip.FIRST_LINE + (PassiveTooltip.lines(node).size()
                    - 1) * PassiveTooltip.LINE_HEIGHT + PassiveTooltip.FOOTER_GAP - 17;
        }

        // The node's name against its passiveskills row.
        private static String rowCheck(PassiveTree.Node node) {
            return switch (node.getName()) {
                case "Thick Skin" -> "; T:passiveskills r734 Name 'Thick Skin' IsNotable true -> name equal, kind NOTABLE = "
                        + (node.getKind() == PassiveTree.Kind.NOTABLE);
                case "Resolute Technique" -> "; T:passiveskills r712 Name 'Resolute Technique' IsKeystone true -> name "
                        + "equal, kind KEYSTONE = " + (node.getKind() == PassiveTree.Kind.KEYSTONE);
                default -> "";
            };
        }

        // AC7: the clicks, and the footers of a taken node with and without a refund point.
        private void clicks() {
            then(1, () -> {
                PassiveTree.Node start = passives.getStart();
                tree.showAt(START_ZOOM, start.getX(), start.getY());
                game.getMouse().placeAt(1, 1);
                remember();
                FrameCapture.note("AC7 node next to the start: " + next.getId() + " '" + next.getName() + "', can be "
                        + "allocated = " + passives.isReachable(next));
            });
            leftClick(node(() -> next));
            then(5, () -> {
                FrameCapture.note("AC7 left click on it: taken = " + passives.isTaken(next) + ", unspent "
                        + unspentBefore + " -> " + passives.getUnspentPoints() + " (down by 1 = "
                        + (unspentBefore - passives.getUnspentPoints() == 1) + ")");
                remember();
            });
            then(10, () -> FrameCapture.request(SHOT + "_allocated"));
            then(2, () -> {
                FrameCapture.note("AC4 allocated node hovered with " + passives.getRefundPoints() + " refund point: "
                        + "title '" + PassiveTooltip.title(next) + "', lines " + PassiveTooltip.lines(next) + ", footer '"
                        + tree.footer(next) + "' (REFUND_FOOTER = " + PassiveTreeScreen.REFUND_FOOTER.equals(
                        tree.footer(next)) + "; the game's PassiveNodeUnallocate, clientstrings r154 'Click to "
                        + "unallocate', with 'Right ' before it: here the right click refunds); the frame of a "
                        + "hovered allocated node: UNVERIFIED (none in " + VIDEO + " 1:24-8:00: no node is taken there)");
                BufferedImage ours = QaHud.saved(SHOT + "_allocated");
                Rectangle box = tree.getTooltipBounds();
                int footerTop = footerTop(box, next);
                colour("allocated node's footer 'Right click to unallocate' (the frame's 'Click to allocate' colour)",
                        QaHud.brightest(ours, new Rectangle(box.x + 2, footerTop, box.width - 4, 22)),
                        QaSheet.colour(RealTree.BAR.load(System.getProperty("capture.dir")), RealTree.SMALL_FOOTER),
                        PassiveTooltip.FOOTER);
            });
            rightClick(node(() -> next));
            then(5, () -> {
                FrameCapture.note("AC7 right click on it with a refund point: taken = " + passives.isTaken(next)
                        + ", unspent " + unspentBefore + " -> " + passives.getUnspentPoints() + " (up by 1 = "
                        + (passives.getUnspentPoints() - unspentBefore == 1) + "), refund points " + refundsBefore
                        + " -> " + passives.getRefundPoints() + " (down by 1 = "
                        + (refundsBefore - passives.getRefundPoints() == 1) + ")");
                remember();
            });
            leftClick(node(() -> next));
            then(5, () -> FrameCapture.note("AC7 taken again with a left click = " + passives.isTaken(next)
                    + "; footer with " + passives.getRefundPoints() + " refund points: '" + tree.footer(next)
                    + "' (NO_REFUND_POINTS = " + PassiveTreeScreen.NO_REFUND_POINTS.equals(tree.footer(next)) + ")"));
            then(1, () -> {
                passives.addRefundPoints(1);
                remember();
            });
            leftClick(node(() -> next));
            then(5, () -> FrameCapture.note("AC7 left click on the taken node with a refund point changes nothing (as "
                    + "before this spec): still taken = " + passives.isTaken(next) + ", unspent " + unspentBefore + " -> "
                    + passives.getUnspentPoints() + ", refund points " + refundsBefore + " -> "
                    + passives.getRefundPoints() + " (unchanged = " + (passives.getUnspentPoints() == unspentBefore
                    && passives.getRefundPoints() == refundsBefore) + "); footer '" + tree.footer(next) + "'"));
        }

        private void remember() {
            unspentBefore = passives.getUnspentPoints();
            refundsBefore = passives.getRefundPoints();
        }

        // AC3: the bars' lines for 0, 1 and 2 points and refunds.
        private void barLines() {
            for (int n = 0; n <= 2; n++) {
                int count = n;
                then(1, () -> {
                    passives.addPoints(count - passives.getUnspentPoints());
                    passives.addRefundPoints(count - passives.getRefundPoints());
                });
                then(2, () -> {
                    List<String> lines = tree.getLastBarLines();
                    String points = PassiveTreeScreen.barLine(count, PassiveTreeScreen.POINT_LEFT,
                            PassiveTreeScreen.POINTS_LEFT);
                    String refunds = PassiveTreeScreen.barLine(count, PassiveTreeScreen.REFUND_LEFT,
                            PassiveTreeScreen.REFUNDS_LEFT);
                    FrameCapture.note("AC3 " + count + " points and " + count + " refund points: getLastBarLines() "
                            + lines + "; the game's strings give '" + points + "' and '" + refunds + "' -> equal = "
                            + (lines.get(0).equals(points) && lines.get(1).equals(refunds)));
                });
            }
        }

        // AC8: 300 updates, the mouse on a different node of the view every update.
        private void speed() {
            // A step's wait comes after it: the walk runs SAMPLE + 2 updates, then the timings.
            then(SAMPLE + 2, () -> {
                walk = new ArrayList<>();
                for (PassiveTree.Node node : PassiveTree.get().getNodes()) {
                    Point at = tree.screenPoint(node);
                    if (node.getKind() != PassiveTree.Kind.START && at.x > 20 && at.y > 160 && at.x < 1900
                            && at.y < 1040) {
                        walk.add(at);
                    }
                }
                walkStep = 0;
                gathering = new ArrayList<>();
            });
            then(1, () -> {
                List<Double> frames = new ArrayList<>(gathering.subList(0, Math.min(SAMPLE, gathering.size())));
                gathering = null;
                walkStep = -1;
                game.getMouse().placeAt(1, 1);
                FrameCapture.note(frameTimeSummary("AC8 " + SAMPLE + " updates with the tree open, the mouse on another of "
                        + walk.size() + " nodes in view every update (popup each time)", frames));
                FrameCapture.note(frameLimits("AC8 after the first frame", frames.subList(1, frames.size())));
            });
        }

        private PassiveTree.Node nextToStart() {
            PassiveTree.Node best = null;
            for (PassiveTree.Node node : passives.getStart().getNeighbours()) {
                if (node.getKind() == PassiveTree.Kind.NORMAL && (best == null || node.getId() < best.getId())) {
                    best = node;
                }
            }
            return best;
        }

        private static PassiveTree.Node byName(String name) {
            for (PassiveTree.Node node : PassiveTree.get().getNodes()) {
                if (name.equals(node.getName())) {
                    return node;
                }
            }
            throw new IllegalStateException("no node " + name);
        }

        // Where a text's letters sit on both pictures (their left, middle and height).
        private static void letters(String what, BufferedImage ours, BufferedImage real, QaSheet.Text ourText,
                                    QaSheet.Text realText) {
            Rectangle o = QaSheet.letters(ours, ourText);
            Rectangle r = QaSheet.letters(real, realText);
            if (o == null || r == null) {
                FrameCapture.note("AC1 " + what + ": letters not found (ours " + o + ", real " + r + ")  <-- WRONG");
                return;
            }
            FrameCapture.note(String.format(Locale.ROOT, "AC1 %s letters: ours %s, the frame's %s -> middle off %+.0f,%+.0f "
                            + "px, height %+d px (letters of channel sum over the threshold, read the same way on both)",
                    what, rect(o), rect(r), o.getCenterX() - r.getCenterX(), o.getCenterY() - r.getCenterY(),
                    o.height - r.height));
        }

        private static void colour(String what, int[] ours, int[] real, java.awt.Color constant) {
            FrameCapture.note("AC4 " + what + " colour: ours " + QaHud.rgb(ours) + " (constant " + QaHud.rgb(constant)
                    + "), the frame's " + QaHud.rgb(real) + " -> within 30 per channel = " + QaInv.close(ours, real, 30));
        }

        private static String rect(Rectangle r) {
            return "x " + r.x + " y " + r.y + " w " + r.width + " h " + r.height;
        }
    }

    // AC5: what a player would notice, and what became of it.
    static final String[] DIFFERENCES = {
            "Points bars: ours two 345 x 49 bars stacked at the top (y 18 and 69); the real two 226 x 27 bars side by "
                    + "side at y 104 under the 'Skills' title. Fixed: BAR_TOP 18 -> 104, BAR_WIDTH 226, BAR_HEIGHT 27, "
                    + "BAR_GAP 7, the refund bar right of the points bar (AC1 bar lines).",
            "Bar wording: ours 'N Passive Skill Points Left' and 'M Refund Points'; the real 'N Point(s) Left' and 'M "
                    + "Refund Point(s) Left'. Fixed: the game's strings clientstrings r133-r136 (AC3).",
            "Bar text: ours 22 px gold rgb(220,190,130); the real letters 14 px high, near white. Fixed: BAR_TEXT_SIZE "
                    + "22 -> 18, BAR_TEXT from the frame (AC1 letters, AC4 colour line).",
            "Popup title: ours text on a plain box with a thin brown edge and the separator piece under it; the real a "
                    + "title bar piece of the node's kind (curls for small nodes, stars for notables, NormalPassiveHeader... "
                    + "/ NotablePassiveHeader... / KeystonePassiveHeader..., 57-59 px high), no edge, no separator. Fixed: "
                    + "PassiveTooltip draws the kind's three header pieces at HEADER_SCALE 0.65, no outline, no separator.",
            "Popup text: ours title 28 px gold (white for small nodes), stat lines 22 px centred, 28 px apart; the real "
                    + "title near white for every kind, stat lines in a lighter blue, smaller, left aligned 5 px in, 22 "
                    + "px apart. Fixed: TITLE_SIZE 28 -> 24, TEXT_SIZE 22 -> 18, LINE_HEIGHT 22, TITLE and STAT colours "
                    + "from the frames, lines left aligned (AC1 popup lines, AC4 colours).",
            "Popup place: ours 24 px right of and 24 px under the mouse; the real 17 px right, its top 4-6 px above the "
                    + "mouse. Fixed: FROM_MOUSE_X 17, FROM_MOUSE_Y -6 (AC1 popup place).",
            "Popup footer: ours 'Click to allocate (N points)', 'Right click to refund (1 refund point)', 'No refund "
                    + "points', centred, grey or light grey; the real 'Click to allocate' in light gold after a blank "
                    + "line, left aligned. Fixed: the game's strings r153 'Click to allocate', r154 'Click to unallocate' "
                    + "written 'Right click to unallocate' (the game unallocates with a left click, the project with the "
                    + "right click, which this spec keeps: AC7), r5017 'Not enough refund points!' (its look on the tree: "
                    + "unverified), FOOTER colour, left aligned after a blank line (AC4, AC7).",
            "Footer of a node too far for the points: ours 'Needs N points (you have M)' (the project's line); the "
                    + "frames show none for that case (the real game takes nothing until Apply Points) and the client "
                    + "strings have no such line. Left as is: an accepted difference, the project's own hint.",
            "Node icons: ours small and notable icons too small in their frames (frame / icon 1.59 and 1.58); the real "
                    + "1.37 and 1.44 (keystones 1.65 / 1.71). Fixed: each kind's icon drawn at its frame piece's width "
                    + "over the frames' ratio (SMALL / NOTABLE / KEYSTONE_FRAME_TO_ICON) (AC2).",
            "Start numbers: ours white numbers on filled red / green / blue discs over the medallion's sockets; the real "
                    + "numbers alone, small, in the socket's colour, inside the medallion's own lit sockets. Fixed: no disc, "
                    + "BUBBLE_TEXT 50 -> 27 units, BUBBLE_COLOURS from the frame (AC1 start number lines).",
            "Title, Apply Points and Cancel: the real screen has a 'Skills' title piece with a search box and two "
                    + "buttons (the points are spent when Apply is pressed). Left out: the project takes a node at once "
                    + "(a new pending-points rule, out of scope); no title piece was cut.",
            "Requirements and flavour lines ('Requirements not met' in red, the keystone's quote in orange italics): "
                    + "left out: the project's nodes have no attribute requirements nor flavour text.",
            "Hover radii: NORMAL_RADIUS 50, BIG_RADIUS 75, KEYSTONE_RADIUS 108 units are half the frame pieces' widths "
                    + "(51, 76, 109 picture px = 102, 152, 218 units): unchanged.",
            "Help line ('Left click: allocate ...') at the bottom: not in the real game. Left as is: the project's "
                    + "controls hint (drag and wheel are not shown anywhere else).",
            "Zoom: the frames show the tree closer than our start zoom (0.28); zoom levels are out of scope, so frame "
                    + "sizes are compared as ratios.",
            "Font: Fontin in the game, Dialog here (allowed difference): widths differ by a few px.",
    };
}
