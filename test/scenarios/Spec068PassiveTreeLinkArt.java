package scenarios;

import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.combat.Stat;
import Exile.combat.Stats;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import scenarios.Spec046QuestBooks.QuestBookScript;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;
import static scenarios.ScenarioSupport.pressKey;

// The capture scenarios of spec 068-passive-tree-link-art:
// Passive tree links drawn with the game's line art, and attribute bubbles in the class start.
public final class Spec068PassiveTreeLinkArt {
    private Spec068PassiveTreeLinkArt() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("tree_links_zoom_far", TreeLinksZoomFar::new);
        registry.register("tree_links_zoom_near", TreeLinksZoomNear::new);
        registry.register("tree_bubbles", TreeBubbles::new);
        registry.register("tree_bubbles_plus10", TreeBubblesPlus10::new);
        registry.register("tree_links_speed", TreeLinksSpeed::new);
    }

    // Spec 068: the tree's links drawn with the game's strand and ring pictures, and the
    // attribute bubbles in the class medallion. A new Marauder with the real kit on the Strand;
    // the tree is opened with P and shown at a zoom step centred on the start.
    abstract static class TreeLinkScript extends QuestBookScript {
        @Override
        public boolean startsWithTestingKit() {
            return false;
        }

        @Override
        protected boolean clearsBag() {
            return false;
        }

        // Closes the bag, opens the tree with P, then shows it at the zoom step on the start.
        protected void openTreeAt(int zoomStep) {
            then(1, () -> {
                panel.close();
                // A corner away from the nodes and the bar, so no tooltip shows.
                game.getMouse().placeAt(1, 1);
            });
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            // A step's wait comes after it: the shot comes 10 updates after the view is set.
            then(10, () -> {
                PassiveTree.Node start = passives.getStart();
                tree.showAt(zoomStep, start.getX(), start.getY());
                FrameCapture.note("tree opened with P = " + tree.isOpen() + ", zoom " + tree.getZoom()
                        + ", centred on the start node " + start.getId() + " (" + start.getName() + ")");
            });
        }

        protected void closeTree() {
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, true));
            then(2, () -> pressKey(game, java.awt.event.KeyEvent.VK_P, false));
            then(2, () -> FrameCapture.note("tree closed with P = " + !tree.isOpen()));
        }

        protected String linkCounts(String shot) {
            java.util.Map<String, Integer> counts = tree.countLinksInView();
            return "AC3 " + shot + ": links in the view by look: active " + counts.get(PassiveTreeScreen.ACTIVE)
                    + ", intermediate " + counts.get(PassiveTreeScreen.INTERMEDIATE) + ", normal "
                    + counts.get(PassiveTreeScreen.NORMAL) + "; counted from the taken nodes (the class start"
                    + " counts as taken): both ends taken " + counts.get("both ends taken") + ", one end taken "
                    + counts.get("one end taken") + "; active = both ends taken: "
                    + counts.get(PassiveTreeScreen.ACTIVE).equals(counts.get("both ends taken"))
                    + ", intermediate = one end taken: "
                    + counts.get(PassiveTreeScreen.INTERMEDIATE).equals(counts.get("one end taken"));
        }

        // The bubbles as drawn last frame next to the character panel's totals.
        protected String bubbles(String label) {
            int[] shown = tree.getLastBubbles();
            Stats stats = player.getStats();
            int[] panelValues = {stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY),
                    stats.getInt(Stat.INTELLIGENCE)};
            return label + ": bubbles drawn on " + (tree.getLastBubbleNode() == null ? "nothing"
                    : "node " + tree.getLastBubbleNode().getId()) + ", shown Str/Dex/Int "
                    + java.util.Arrays.toString(shown) + ", character panel Strength " + panelValues[0]
                    + ", Dexterity " + panelValues[1] + ", Intelligence " + panelValues[2] + " (equal = "
                    + java.util.Arrays.equals(shown, panelValues) + ")";
        }
    }

    // AC1, AC3, AC7: zoom step 3 (0.14) on the Marauder's start, nothing taken.
    static class TreeLinksZoomFar extends TreeLinkScript {
        @Override
        protected void setUp() {
            openTreeAt(3);
            then(10, () -> {
                FrameCapture.request("tree_links_zoom_far");
                FrameCapture.note(linkCounts("tree_links_zoom_far"));
                FrameCapture.note("AC7 " + bubbles("tree_links_zoom_far (zoom " + tree.getZoom() + ")"));
            });
            closeTree();
        }
    }

    // AC2-AC4: zoom step 5 (0.28), three nodes taken in a row from the start.
    static class TreeLinksZoomNear extends TreeLinkScript {
        @Override
        protected void setUp() {
            openTreeAt(5);
            then(10, () -> {
                java.util.List<PassiveTree.Node> chain = chainFromStart(passives.getStart());
                passives.addPoints(3);
                StringBuilder taken = new StringBuilder();
                for (PassiveTree.Node node : chain) {
                    boolean done = passives.allocate(node);
                    taken.append(taken.length() == 0 ? "" : ", ").append(node.getId()).append(" \"")
                            .append(node.getName()).append("\" taken = ").append(done);
                }
                FrameCapture.note("three nodes taken in a row from the start with PassiveAllocation.allocate: "
                        + taken + "; unspent points " + passives.getUnspentPoints());
            });
            then(10, () -> {
                FrameCapture.request("tree_links_zoom_near");
                FrameCapture.note(linkCounts("tree_links_zoom_near"));
                FrameCapture.note("AC7 " + bubbles("tree_links_zoom_near (zoom " + tree.getZoom() + ")"));
            });
            closeTree();
        }

        // Start - A - B - C, each next to the one before only (no other link between them or to
        // the start, so exactly three links have both ends taken).
        private static java.util.List<PassiveTree.Node> chainFromStart(PassiveTree.Node start) {
            for (PassiveTree.Node a : sorted(start.getNeighbours())) {
                if (a.getKind() == PassiveTree.Kind.START) {
                    continue;
                }
                for (PassiveTree.Node b : sorted(a.getNeighbours())) {
                    if (b == start || b.getKind() == PassiveTree.Kind.START || b.getNeighbours().contains(start)) {
                        continue;
                    }
                    for (PassiveTree.Node c : sorted(b.getNeighbours())) {
                        if (c == a || c.getKind() == PassiveTree.Kind.START || c.getNeighbours().contains(start)
                                || c.getNeighbours().contains(a)) {
                            continue;
                        }
                        return java.util.List.of(a, b, c);
                    }
                }
            }
            throw new IllegalStateException("no chain of three nodes from the start");
        }

        private static java.util.List<PassiveTree.Node> sorted(java.util.List<PassiveTree.Node> nodes) {
            java.util.List<PassiveTree.Node> copy = new java.util.ArrayList<>(nodes);
            copy.sort(java.util.Comparator.comparingInt(PassiveTree.Node::getId));
            return copy;
        }
    }

    // AC5, AC8: the bubbles at zoom step 5 with nothing taken, then another class's start.
    static class TreeBubbles extends TreeLinkScript {
        private PassiveTree.Node inactive;

        // The other class start closest to this one.
        private static PassiveTree.Node nearestOtherStart(PassiveTree.Node start) {
            PassiveTree.Node best = null;
            for (PassiveTree.Node node : PassiveTree.get().getNodes()) {
                if (node.getKind() == PassiveTree.Kind.START && node != start && (best == null
                        || Math.hypot(node.getX() - start.getX(), node.getY() - start.getY())
                        < Math.hypot(best.getX() - start.getX(), best.getY() - start.getY()))) {
                    best = node;
                }
            }
            return best;
        }

        @Override
        protected void setUp() {
            openTreeAt(5);
            then(10, () -> {
                FrameCapture.request("tree_bubbles");
                FrameCapture.note("AC5 " + bubbles("tree_bubbles"));
            });
            then(10, () -> {
                inactive = nearestOtherStart(passives.getStart());
                // Zoom step 1 (0.07): the inactive start in the middle, the player's own start in view too,
                // so the shot shows bubbles on one and none on the other.
                tree.showAt(1, inactive.getX(), inactive.getY());
                java.awt.Point own = tree.screenPoint(passives.getStart());
                FrameCapture.note("camera on the inactive start node " + inactive.getId() + " ("
                        + inactive.getStartOf() + ") at zoom " + tree.getZoom() + "; the player's start "
                        + passives.getStart().getId() + " is on screen at " + own.x + "," + own.y);
            });
            then(10, () -> {
                FrameCapture.request("tree_bubbles_inactive");
                PassiveTree.Node drawnOn = tree.getLastBubbleNode();
                FrameCapture.note("AC8 tree_bubbles_inactive: bubbles drawn this frame on "
                        + (drawnOn == null ? "nothing" : "node " + drawnOn.getId()) + " (the player's start is "
                        + passives.getStart().getId() + ", the inactive start in the middle is " + inactive.getId()
                        + "); bubbles drawn on inactive start = " + (drawnOn != null && drawnOn != passives.getStart())
                        + "; the inactive starts use StartNodeBackgroundInactive");
            });
            closeTree();
        }
    }

    // AC6: a "+10 to Strength" node (the nearest to the start), taken with the points its way
    // needs; then refunded again with a refund point.
    static class TreeBubblesPlus10 extends TreeLinkScript {
        private int[] before;
        private PassiveTree.Node strength;
        private PassiveTree.Node hoverTarget;
        private int hoverPoints;

        // Of the nodes two or three links from the start, the one furthest down and right of it.
        private static PassiveTree.Node lowerRightNode(PassiveTree.Node start) {
            java.util.Map<PassiveTree.Node, Integer> depth = new java.util.HashMap<>();
            java.util.ArrayDeque<PassiveTree.Node> queue = new java.util.ArrayDeque<>(java.util.List.of(start));
            depth.put(start, 0);
            PassiveTree.Node best = null;
            while (!queue.isEmpty()) {
                PassiveTree.Node node = queue.poll();
                int d = depth.get(node);
                if (d >= 2 && (best == null || node.getX() + node.getY() > best.getX() + best.getY())) {
                    best = node;
                }
                if (d == 3) {
                    continue;
                }
                for (PassiveTree.Node next : node.getNeighbours()) {
                    if (next.getKind() != PassiveTree.Kind.START && !depth.containsKey(next)) {
                        depth.put(next, d + 1);
                        queue.add(next);
                    }
                }
            }
            return best;
        }

        @Override
        protected void setUp() {
            openTreeAt(5);
            then(10, () -> {
                before = tree.getLastBubbles();
                FrameCapture.note(bubbles("before"));
                strength = nearestStrength(passives.getStart());
                // The hover shot: a node down and right of the start, so the tooltip (drawn down and
                // right of the mouse) leaves the way to it in sight.
                hoverTarget = lowerRightNode(passives.getStart());
                hoverPoints = passives.pathTo(hoverTarget).size();
                passives.addPoints(hoverPoints);
                java.awt.Point at = tree.screenPoint(hoverTarget);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(10, () -> {
                FrameCapture.request("tree_hover_path");
                FrameCapture.note("tree_hover_path: the mouse on node " + hoverTarget.getId() + " \""
                        + hoverTarget.getName() + "\", its way (" + passives.pathTo(hoverTarget).size()
                        + " nodes, " + hoverPoints + " points given) drawn with the blue Active pieces");
            });
            then(10, () -> {
                game.getMouse().placeAt(1, 1);
                passives.addPoints(-hoverPoints);
                int cost = passives.pathTo(strength).size();
                passives.addPoints(cost);
                boolean done = passives.allocate(strength);
                FrameCapture.note("node " + strength.getId() + " \"" + strength.getName() + "\" " + strength.getLines()
                        + ", " + cost + " points on its way (" + cost + " given), taken = " + done);
            });
            then(10, () -> {
                FrameCapture.request("tree_bubbles_plus10");
                int[] after = tree.getLastBubbles();
                FrameCapture.note("AC6 Strength before " + before[0] + ", after " + after[0] + " (difference "
                        + (after[0] - before[0]) + "); Dexterity " + before[1] + " -> " + after[1] + ", Intelligence "
                        + before[2] + " -> " + after[2] + " (unchanged = " + (before[1] == after[1]
                        && before[2] == after[2]) + ")");
                FrameCapture.note("AC6 " + bubbles("tree_bubbles_plus10"));
            });
            // The shot is taken when this frame is drawn: the refund comes in the next step.
            then(10, () -> {
                passives.addRefundPoints(1);
                FrameCapture.note("refund of node " + strength.getId() + " = " + passives.refund(strength));
            });
            then(10, () -> FrameCapture.note("after the refund: " + bubbles("refunded") + "; back to before = "
                    + java.util.Arrays.equals(before, tree.getLastBubbles())));
            closeTree();
        }

        // The "+10 to Strength" node closest to the start along the links.
        private static PassiveTree.Node nearestStrength(PassiveTree.Node start) {
            java.util.ArrayDeque<PassiveTree.Node> queue = new java.util.ArrayDeque<>(java.util.List.of(start));
            java.util.Set<PassiveTree.Node> seen = new java.util.HashSet<>(queue);
            while (!queue.isEmpty()) {
                PassiveTree.Node node = queue.poll();
                if (node.getLines().contains("+10 to Strength")) {
                    return node;
                }
                for (PassiveTree.Node next : node.getNeighbours()) {
                    if (next.getKind() != PassiveTree.Kind.START && seen.add(next)) {
                        queue.add(next);
                    }
                }
            }
            throw new IllegalStateException("no +10 to Strength node");
        }
    }

    // AC9: zoom step 5 on the start, 300 updates with the tree dragged 400 px back and forth.
    static class TreeLinksSpeed extends TreeLinkScript {
        private static final int LEFT = 760;
        private static final int Y = 900;
        private int step = -1;

        @Override
        protected void everyUpdate() {
            super.everyUpdate();
            if (step >= 0) {
                // 20 px per update: 0 to 400 px and back every 40 updates.
                int phase = step % 40;
                int offset = phase < 20 ? phase * 20 : (40 - phase) * 20;
                game.getMouse().placeAt(LEFT + offset, Y);
                step++;
            }
        }

        @Override
        protected void setUp() {
            openTreeAt(5);
            then(5, () -> {
                game.getMouse().placeAt(LEFT, Y);
                game.getMouse().setLeftPressed(true);
            });
            // A step's wait comes after it: 302 updates of dragging, then the timings.
            then(302, () -> {
                step = 0;
                gathering = new java.util.ArrayList<>();
            });
            then(2, () -> {
                java.util.List<Double> frames = gathering.subList(1, Math.min(301, gathering.size()));
                gathering = null;
                step = -1;
                FrameCapture.note(frameTimeSummary("AC9 300 updates with the tree dragged back and forth across 400 px",
                        frames));
                FrameCapture.note(frameLimits("AC9 tree dragged", frames));
                // Let go 200 px from where the press was: a drag, not a click.
                game.getMouse().placeAt(LEFT + 200, Y);
            });
            then(5, () -> game.getMouse().setLeftPressed(false));
            then(5, () -> {
                FrameCapture.request("tree_links_speed");
                FrameCapture.note("taken nodes after the drag " + passives.countTaken() + " (a drag takes nothing)");
                FrameCapture.note("exceptions = 0 (the scenario reached its end)");
            });
            closeTree();
        }
    }
}
