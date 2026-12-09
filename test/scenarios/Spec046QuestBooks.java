package scenarios;

import Exile.items.Inventory;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.ui.ItemTooltip;
import Exile.actors.PassiveAllocation;
import Exile.actors.PassiveTree;
import Exile.ui.PassiveTreeScreen;
import Exile.ui.QuestRewardWindow;
import Exile.items.QuestRewards;
import Engine.FrameCapture;
import Exile.*;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Supplier;
import static scenarios.ScenarioSupport.close;
import static scenarios.ScenarioSupport.frameLimits;
import static scenarios.ScenarioSupport.frameTimeSummary;

// The capture scenarios of spec 046-quest-books:
// Books of Skill and Regrets give passive points and refund points.
public final class Spec046QuestBooks {
    private Spec046QuestBooks() {
    }

    static void register(ScenarioRegistry registry) {
        registry.register("quest_books_use", QuestBooksUse::new);
        registry.register("quest_books_refund", QuestBooksRefund::new);
    }

    // Spec 046: the Books of Skill and of Regrets, and refund points. Steps through the real
    // mouse path (right clicks in the bag, clicks on the tree), in The Twilight Strand.
    abstract static class QuestBookScript extends CurrencyScript {
        protected PassiveAllocation passives;
        protected PassiveTreeScreen tree;
        // Frame times being gathered (null: not gathering).
        protected java.util.List<Double> gathering;

        @Override
        protected void everyUpdate() {
            if (passives == null) {
                passives = player.getPassives();
                tree = zone.getTreeScreen();
            }
            if (gathering != null) {
                gathering.add(game.getLastFrameMillis());
            }
        }

        // Shows the tree alone (the bag closed), the mouse in an empty corner.
        protected void openTree() {
            panel.close();
            if (!tree.isOpen()) {
                tree.toggle();
            }
            game.getMouse().placeAt(60, 300);
        }

        protected void openBag() {
            if (tree.isOpen()) {
                tree.toggle();
            }
            if (!panel.isOpen()) {
                panel.toggle();
            }
        }

        protected int booksInBag() {
            int books = 0;
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getBase().isQuestBook()) {
                    books++;
                }
            }
            return books;
        }

        protected int freeCells() {
            int used = 0;
            for (Inventory.Placed placed : bag.getItems()) {
                used += placed.item().getWidth() * placed.item().getHeight();
            }
            return Inventory.COLUMNS * Inventory.ROWS - used;
        }

        protected java.util.function.Supplier<java.awt.Point> node(java.util.function.Supplier<PassiveTree.Node> node) {
            return () -> tree.screenPoint(node.get());
        }

        protected String bar() {
            return "top bar " + tree.getLastBarLines();
        }

        protected boolean moved(double x, double y) {
            return Math.abs(player.getFeetX() - x) > 0.01 || Math.abs(player.getFeetY() - y) > 0.01;
        }
    }

    static class QuestBooksUse extends QuestBookScript {
        private Item skill;
        private Item regrets;
        private int freeBefore;
        private double feetX;
        private double feetY;
        private final java.util.List<Double> useFrames = new java.util.ArrayList<>();

        @Override
        protected void setUp() {
            skill = new Item(ItemBase.BOOK_OF_SKILL_A1Q6);
            regrets = new Item(ItemBase.BOOK_OF_REGRETS_A1Q8);
            then(1, this::openTree);
            then(20, () -> {
                FrameCapture.request("quest_books_tree_before");
                FrameCapture.note("AC5 before any book: " + bar());
            });
            then(1, () -> {
                openBag();
                put(skill, 0, 0);
                put(regrets, 2, 0);
                put(new Item(ItemBase.SCROLL_OF_WISDOM, 3), 5, 0);
                game.getMouse().placeAt(300, 300);
            });
            then(20, () -> {
                FrameCapture.request("quest_books_use_before");
                freeBefore = freeCells();
                FrameCapture.note("AC1 bag: " + placedList() + "; free cells " + freeBefore);
                FrameCapture.note("AC3 before: passive points " + passives.getUnspentPoints() + ", refund points "
                        + passives.getRefundPoints() + ", bag books " + booksInBag());
            });
            then(1, () -> {
                java.awt.Point at = panel.cellCentre(3, 1);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(20, () -> {
                FrameCapture.request("quest_books_tooltip");
                FrameCapture.note("AC2 tooltip of the item under the mouse: "
                        + ItemTooltip.textOf(panel.itemAt(game.getMouse().getX(), game.getMouse().getY()), player));
                feetX = player.getFeetX();
                feetY = player.getFeetY();
                gathering = useFrames;
            });
            // Right click the Book of Skill.
            rightClick(cell(0, 0));
            then(10, () -> {
                FrameCapture.note("AC3 after the Book of Skill: passive points " + passives.getUnspentPoints()
                        + ", refund points " + passives.getRefundPoints() + ", bag books " + booksInBag()
                        + ", Book of Skill in bag = " + inBag(skill));
                FrameCapture.note("AC8 right click on a book: player moved = " + moved(feetX, feetY));
            });
            // AC8: a Scroll of Wisdom on the cursor, then a right click on the Book of Regrets.
            leftClick(cell(5, 0));
            rightClick(cell(2, 0));
            then(5, () -> FrameCapture.note("AC8 right click on the Book of Regrets while holding "
                    + (panel.getHeld() == null ? "nothing" : panel.getHeld().getName()) + ": used = "
                    + !inBag(regrets) + ", refund points " + passives.getRefundPoints() + ", bag books "
                    + booksInBag()));
            leftClick(cell(5, 0));
            rightClick(cell(2, 0));
            then(10, () -> {
                gathering = null;
                FrameCapture.note("AC3 after the Book of Regrets: passive points " + passives.getUnspentPoints()
                        + ", refund points " + passives.getRefundPoints() + ", bag books " + booksInBag()
                        + ", free cells " + freeCells() + " (free cells +" + (freeCells() - freeBefore) + ")"
                        + ", held " + (panel.getHeld() == null ? "nothing" : panel.getHeld().getName()));
                FrameCapture.note("AC8 after both books: player moved = " + moved(feetX, feetY));
                FrameCapture.note(frameLimits("AC9 frames while the books were used (" + useFrames.size()
                        + " updates)", useFrames));
                openTree();
            });
            then(302, () -> {
                FrameCapture.request("quest_books_tree_after");
                FrameCapture.note("AC5 after one Book of Skill and one Book of Regrets: " + bar());
                gathering = new java.util.ArrayList<>();
            });
            then(1, () -> {
                java.util.List<Double> frames = gathering.subList(0, Math.min(300, gathering.size()));
                gathering = null;
                FrameCapture.note(frameTimeSummary("AC9 300 updates with the tree screen open", frames));
                FrameCapture.note(frameLimits("AC9 tree screen open", frames));
            });
        }

        private boolean inBag(Item item) {
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item() == item) {
                    return true;
                }
            }
            return false;
        }

        private String placedList() {
            StringBuilder text = new StringBuilder();
            for (Inventory.Placed placed : bag.getItems()) {
                text.append(text.length() == 0 ? "" : ", ").append(placed.item().getName()).append(" ")
                        .append(placed.item().getWidth()).append("x").append(placed.item().getHeight())
                        .append(" at (").append(placed.column()).append(", ").append(placed.row()).append(")");
            }
            return text.toString();
        }
    }

    static class QuestBooksRefund extends QuestBookScript {
        // A: a node next to the class start; B: a node next to A only (taking A then B makes
        // a chain start - A - B, so A can't be refunded while B is taken).
        private PassiveTree.Node a;
        private PassiveTree.Node b;
        private int refundBefore;
        private int unspentBefore;

        @Override
        protected void setUp() {
            then(1, () -> {
                pickNodes();
                passives.addPoints(2);
                openTree();
                FrameCapture.note("nodes: A " + a.getId() + " \"" + a.getName() + "\" next to the start, B " + b.getId()
                        + " \"" + b.getName() + "\" next to A; unspent points " + passives.getUnspentPoints()
                        + ", refund points " + passives.getRefundPoints());
            });
            leftClick(node(() -> a));
            leftClick(node(() -> b));
            then(10, () -> FrameCapture.note("AC4 nodes bought with the points: A taken = " + passives.isTaken(a)
                    + ", B taken = " + passives.isTaken(b) + ", unspent points " + passives.getUnspentPoints()));
            // Hover B with no refund point: "No refund points".
            then(1, () -> {
                java.awt.Point at = tree.screenPoint(b);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(15, () -> {
                FrameCapture.request("quest_books_footer_none");
                FrameCapture.note("AC5 footer of taken node B with " + passives.getRefundPoints()
                        + " refund points: \"" + tree.footer(b) + "\"; " + bar());
                remember();
            });
            rightClick(node(() -> b));
            then(5, () -> FrameCapture.note("AC4 refund with 0 refund points refused = " + passives.isTaken(b)
                    + ", refund points " + refundBefore + " -> " + passives.getRefundPoints() + ", unspent points "
                    + unspentBefore + " -> " + passives.getUnspentPoints() + ", node still taken = " + passives.isTaken(b)));
            // A Book of Regrets from the reward window of A Dirty Job (a1q8), used in the bag.
            then(1, () -> {
                QuestRewards.Offer offer = QuestRewards.get().offer("a1q8");
                QuestRewardWindow window = new QuestRewardWindow(offer, offer.itemsFor(player.getCharacterClass()),
                        "A Dirty Job", game.getQuestFlags(), bag, player, () -> { });
                QuestRewardWindow.Result result = window.take(0);
                FrameCapture.note("reward window a1q8: take(0) = " + result + ", bag books " + booksInBag());
                openBag();
            });
            rightClick(this::bookCell);
            then(5, () -> {
                FrameCapture.note("Book of Regrets used: refund points " + passives.getRefundPoints() + ", bag books "
                        + booksInBag());
                openTree();
            });
            then(1, () -> {
                java.awt.Point at = tree.screenPoint(b);
                game.getMouse().placeAt(at.x, at.y);
            });
            then(15, () -> {
                FrameCapture.request("quest_books_footer_refund");
                FrameCapture.note("AC5 footer of taken node B with " + passives.getRefundPoints()
                        + " refund points: \"" + tree.footer(b) + "\"; " + bar());
                remember();
            });
            // AC6: A holds B to the start.
            rightClick(node(() -> a));
            then(5, () -> {
                FrameCapture.note("AC6 refund of A (B hangs on it) refused: refund keeps tree connected = "
                        + (passives.isTaken(a) && passives.isTaken(b)) + ", refund points " + refundBefore + " -> "
                        + passives.getRefundPoints() + ", unspent points " + unspentBefore + " -> "
                        + passives.getUnspentPoints());
                remember();
            });
            rightClick(node(() -> b));
            then(5, () -> {
                FrameCapture.note("AC4 refund of B with 2 refund points works = " + !passives.isTaken(b)
                        + ", refund points " + refundBefore + " -> " + passives.getRefundPoints() + ", unspent points "
                        + unspentBefore + " -> " + passives.getUnspentPoints() + ", node taken = " + passives.isTaken(b));
                remember();
            });
            rightClick(node(() -> a));
            then(5, () -> {
                FrameCapture.note("AC4 second refund (A): refund points " + refundBefore + " -> "
                        + passives.getRefundPoints() + ", unspent points " + unspentBefore + " -> "
                        + passives.getUnspentPoints() + ", node taken = " + passives.isTaken(a));
            });
            leftClick(node(() -> a));
            then(5, () -> {
                FrameCapture.note("A taken again: " + passives.isTaken(a) + ", unspent points "
                        + passives.getUnspentPoints() + ", footer \"" + tree.footer(a) + "\"");
                remember();
            });
            rightClick(node(() -> a));
            then(5, () -> FrameCapture.note("AC4 third refund (A) with 0 refund points refused = " + passives.isTaken(a)
                    + ", refund points " + refundBefore + " -> " + passives.getRefundPoints() + ", unspent points "
                    + unspentBefore + " -> " + passives.getUnspentPoints()));
            then(1, this::noteRewards);
        }

        private void remember() {
            refundBefore = passives.getRefundPoints();
            unspentBefore = passives.getUnspentPoints();
        }

        // A: the start's first neighbour (not a class start) that has a neighbour B touching
        // neither the start nor another class start.
        private void pickNodes() {
            PassiveTree.Node start = passives.getStart();
            for (PassiveTree.Node first : start.getNeighbours()) {
                if (first.getKind() == PassiveTree.Kind.START) {
                    continue;
                }
                for (PassiveTree.Node second : first.getNeighbours()) {
                    if (second != start && second.getKind() != PassiveTree.Kind.START
                            && !second.getNeighbours().contains(start)) {
                        a = first;
                        b = second;
                        return;
                    }
                }
            }
            throw new IllegalStateException("no chain of two nodes from the start");
        }

        private java.awt.Point bookCell() {
            for (Inventory.Placed placed : bag.getItems()) {
                if (placed.item().getBase().isQuestBook()) {
                    return panel.cellCentre(placed.column(), placed.row());
                }
            }
            return new java.awt.Point(300, 300);
        }

        // AC7: the books' offers, and a gem offer as it was.
        private void noteRewards() {
            for (String id : java.util.List.of("a1q6", "a1q7", "a1q8", "a1q9", "a1q1")) {
                QuestRewards.Offer offer = QuestRewards.get().offer(id);
                for (QuestRewards.Offered offered : offer.itemsFor(player.getCharacterClass())) {
                    Item item = offered.makeItem();
                    FrameCapture.note("AC7 offer " + id + " T:questrewards r" + offered.reward().row() + " "
                            + offered.reward().baseId() + ": \"" + offered.name() + "\" built = " + offered.isBuilt()
                            + ", item " + (item == null ? "null" : "\"" + item.getName() + "\" " + item.getWidth() + "x"
                            + item.getHeight() + " " + item.getKind()) + ", reason " + offered.reason());
                }
            }
        }
    }
}
