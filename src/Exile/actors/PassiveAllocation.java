package Exile.actors;

import Exile.combat.Stats;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

// The passive skill tree nodes one character has taken. As in PoE, the tree is entered
// from the class's start node, every new node must touch one already taken, and each costs
// one passive skill point (one per level after the first). Taking a node adds its modifiers
// to the character's Stats (source "tree:<id>"); refunding one removes them, and is only
// allowed when every other taken node stays connected to the start. As in PoE each refund costs
// one refund point (a Book of Regrets gives 2); a new character has none.
public class PassiveAllocation {
    private final PassiveTree tree = PassiveTree.get();
    private final PassiveTree.Node start;
    private final Stats stats;
    private final Set<Integer> taken = new LinkedHashSet<>();
    private int points;
    private int refundPoints;
    // Goes up every time a node is taken or given back (lets the tree screen know when to redraw).
    private int version;

    public PassiveAllocation(CharacterClass characterClass, Stats stats) {
        this.start = tree.getStart(characterClass);
        this.stats = stats;
    }

    public PassiveTree.Node getStart() {
        return start;
    }

    public int getUnspentPoints() {
        return points;
    }

    public void addPoints(int amount) {
        points += amount;
    }

    // Refund points: each gives one taken node back (the tree screen's top bar shows them).
    public int getRefundPoints() {
        return refundPoints;
    }

    public void addRefundPoints(int amount) {
        refundPoints += amount;
    }

    public int getVersion() {
        return version;
    }

    public int countTaken() {
        return taken.size();
    }

    // The ids of the taken nodes, in the order they were taken (the save file keeps them).
    public List<Integer> getTakenIds() {
        return List.copyOf(taken);
    }

    // Loading a saved character (CharacterSave): the node counts as taken with its modifiers,
    // without a point spent or a path checked (the file's nodes were taken in play already).
    public void take(PassiveTree.Node node) {
        if (node != start && taken.add(node.getId())) {
            stats.addAll(node.getModifiers());
            version++;
        }
    }

    // Taken: the node is allocated (the class start always counts as taken).
    public boolean isTaken(PassiveTree.Node node) {
        return node == start || taken.contains(node.getId());
    }

    // True if the node is next to a taken one (and can be bought with one point).
    public boolean isReachable(PassiveTree.Node node) {
        if (isTaken(node) || node.getKind() == PassiveTree.Kind.START) {
            return false;
        }
        for (PassiveTree.Node other : node.getNeighbours()) {
            if (isTaken(other)) {
                return true;
            }
        }
        return false;
    }

    // The shortest list of nodes to take to reach this one (the node last), or an empty
    // list if it is taken already or can't be reached (other class starts block the way).
    public List<PassiveTree.Node> pathTo(PassiveTree.Node target) {
        if (isTaken(target) || target.getKind() == PassiveTree.Kind.START) {
            return List.of();
        }
        Map<PassiveTree.Node, PassiveTree.Node> cameFrom = new HashMap<>();
        ArrayDeque<PassiveTree.Node> queue = new ArrayDeque<>();
        queue.add(target);
        cameFrom.put(target, null);
        while (!queue.isEmpty()) {
            PassiveTree.Node node = queue.poll();
            for (PassiveTree.Node next : node.getNeighbours()) {
                if (cameFrom.containsKey(next)) {
                    continue;
                }
                cameFrom.put(next, node);
                if (isTaken(next)) {
                    // Walk back from the taken node toward the target.
                    List<PassiveTree.Node> path = new ArrayList<>();
                    for (PassiveTree.Node step = node; step != null; step = cameFrom.get(step)) {
                        path.add(step);
                    }
                    return path;
                }
                if (next.getKind() != PassiveTree.Kind.START) {
                    queue.add(next);
                }
            }
        }
        return List.of();
    }

    // Takes every node on the way to the target if there are enough points.
    public boolean allocate(PassiveTree.Node target) {
        List<PassiveTree.Node> path = pathTo(target);
        if (path.isEmpty() || path.size() > points) {
            return false;
        }
        for (PassiveTree.Node node : path) {
            taken.add(node.getId());
            stats.addAll(node.getModifiers());
            points--;
        }
        version++;
        return true;
    }

    // Gives a node back for one refund point (its passive point returns), if the rest of the
    // tree stays connected. With no refund point nothing changes.
    public boolean refund(PassiveTree.Node node) {
        if (refundPoints < 1 || !canRefund(node)) {
            return false;
        }
        taken.remove(node.getId());
        stats.removeSource("tree:" + node.getId());
        points++;
        refundPoints--;
        version++;
        return true;
    }

    // True if the node could be given back (taken, and nothing taken depends on it); the refund
    // point it costs is not checked here.
    public boolean canRefund(PassiveTree.Node node) {
        return node != start && taken.contains(node.getId()) && staysConnectedWithout(node);
    }

    private boolean staysConnectedWithout(PassiveTree.Node removed) {
        Set<Integer> seen = new java.util.HashSet<>();
        ArrayDeque<PassiveTree.Node> queue = new ArrayDeque<>();
        queue.add(start);
        seen.add(start.getId());
        while (!queue.isEmpty()) {
            for (PassiveTree.Node next : queue.poll().getNeighbours()) {
                if (next != removed && taken.contains(next.getId()) && seen.add(next.getId())) {
                    queue.add(next);
                }
            }
        }
        return seen.size() - 1 == taken.size() - 1;
    }
}
