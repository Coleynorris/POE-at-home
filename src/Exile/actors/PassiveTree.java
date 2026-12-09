package Exile.actors;

import Exile.GameFiles;
import Exile.combat.Modifier;
import Exile.combat.Stat;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// PoE 1's whole passive skill tree (resources/tree/passive_tree.txt, exported from the game
// files by export_passive_tree.py): every node of the main tree with its place, kind, icon,
// name, description lines and the modifiers the game understands, the node groups (for
// the round backgrounds) and the links between nodes. Positions are in tree units
// (the game's own; the tree is about 20 000 units across). Read once and shared.
public final class PassiveTree {
    public enum Kind { NORMAL, NOTABLE, KEYSTONE, JEWEL, START }

    // One node. modifiers have the source "tree:<id>" (removed together on a refund).
    public static final class Node {
        private final int id;
        private final int group;
        private final int orbit;
        private final double x;
        private final double y;
        private final Kind kind;
        private final String icon;
        private final String name;
        private final List<String> lines;
        private final List<Modifier> modifiers;
        private final List<Node> neighbours = new ArrayList<>();
        private CharacterClass startOf;

        Node(int id, int group, int orbit, double x, double y, Kind kind, String icon, String name,
             List<String> lines, List<Modifier> modifiers) {
            this.id = id;
            this.group = group;
            this.orbit = orbit;
            this.x = x;
            this.y = y;
            this.kind = kind;
            this.icon = icon;
            this.name = name;
            this.lines = lines;
            this.modifiers = modifiers;
        }

        public int getId() {
            return id;
        }

        public int getGroup() {
            return group;
        }

        public int getOrbit() {
            return orbit;
        }

        public double getX() {
            return x;
        }

        public double getY() {
            return y;
        }

        public Kind getKind() {
            return kind;
        }

        // Icon file name in resources/poe/tree/icons (null for class starts and jewel sockets).
        public String getIcon() {
            return icon;
        }

        public String getName() {
            return name;
        }

        public List<String> getLines() {
            return lines;
        }

        public List<Modifier> getModifiers() {
            return modifiers;
        }

        public List<Node> getNeighbours() {
            return neighbours;
        }

        // The class that starts here, or null.
        public CharacterClass getStartOf() {
            return startOf;
        }
    }

    public record Group(int id, double x, double y, char background) { }

    public record Link(Node a, Node b) { }

    public static final int[] ORBIT_RADII = {0, 82, 162, 335, 493, 662, 846};
    private static PassiveTree tree;

    private final Map<Integer, Node> nodes = new LinkedHashMap<>();
    private final Map<Integer, Group> groups = new HashMap<>();
    private final List<Link> links = new ArrayList<>();
    private double minX = Double.MAX_VALUE;
    private double minY = Double.MAX_VALUE;
    private double maxX = -Double.MAX_VALUE;
    private double maxY = -Double.MAX_VALUE;

    public static synchronized PassiveTree get() {
        if (tree == null) {
            tree = new PassiveTree(GameFiles.readLines("tree/passive_tree.txt"));
        }
        return tree;
    }

    private PassiveTree(List<String> fileLines) {
        for (String line : fileLines) {
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            String[] p = line.split("\t");
            switch (p[0]) {
                case "G" -> groups.put(Integer.parseInt(p[1]), new Group(Integer.parseInt(p[1]),
                        Double.parseDouble(p[2]), Double.parseDouble(p[3]), p[4].charAt(0)));
                case "N" -> readNode(p);
                case "L" -> {
                    Node a = nodes.get(Integer.parseInt(p[1]));
                    Node b = nodes.get(Integer.parseInt(p[2]));
                    links.add(new Link(a, b));
                    a.neighbours.add(b);
                    b.neighbours.add(a);
                }
                default -> { }
            }
        }
    }

    private void readNode(String[] p) {
        int id = Integer.parseInt(p[1]);
        Kind kind = Kind.valueOf(p[6]);
        List<String> lines = p[9].equals("-") ? List.of() : List.of(p[9].split("\\|"));
        List<Modifier> modifiers = new ArrayList<>();
        if (!p[10].equals("-")) {
            for (String text : p[10].split(";")) {
                String[] m = text.split(":");
                modifiers.add(new Modifier(Stat.valueOf(m[0]), Modifier.Type.valueOf(m[1]),
                        Double.parseDouble(m[2]), "tree:" + id));
            }
        }
        double x = Double.parseDouble(p[4]);
        double y = Double.parseDouble(p[5]);
        String icon = p[7].equals("-") || kind == Kind.JEWEL || kind == Kind.START ? null : p[7];
        Node node = new Node(id, Integer.parseInt(p[2]), Integer.parseInt(p[3]), x, y, kind, icon,
                p[8], lines, List.copyOf(modifiers));
        if (kind == Kind.START) {
            node.startOf = CharacterClass.valueOf(p[8]);
        }
        nodes.put(id, node);
        minX = Math.min(minX, x);
        minY = Math.min(minY, y);
        maxX = Math.max(maxX, x);
        maxY = Math.max(maxY, y);
    }

    public Node getNode(int id) {
        return nodes.get(id);
    }

    public Collection<Node> getNodes() {
        return nodes.values();
    }

    public Group getGroup(int id) {
        return groups.get(id);
    }

    public Collection<Group> getGroups() {
        return groups.values();
    }

    public List<Link> getLinks() {
        return links;
    }

    public Node getStart(CharacterClass characterClass) {
        for (Node node : nodes.values()) {
            if (node.startOf == characterClass) {
                return node;
            }
        }
        throw new IllegalStateException("No start node for " + characterClass);
    }

    public double getMinX() {
        return minX;
    }

    public double getMinY() {
        return minY;
    }

    public double getMaxX() {
        return maxX;
    }

    public double getMaxY() {
        return maxY;
    }
}
