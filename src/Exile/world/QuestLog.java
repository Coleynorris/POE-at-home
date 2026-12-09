package Exile.world;

import Exile.GameFiles;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// The quests of Act 1 and their journal states, read once from resources/quests.txt (copied
// from the game's tables quest and queststates). A quest is a list of states; each state has
// flags that must be set and flags that must be missing. The journal shows the state with
// the lowest Order whose flags fit; when none fits, the quest is not started (not shown).
public final class QuestLog {
    private static final String FILE = "quests.txt";

    // One row of T:queststates. row: the table's row; message: "" for none; objective: what the
    // quest tracker shows, the Message or, for a state with none, its map pin's text
    // (MapPinsTexts; "" when it has neither).
    public record State(int row, String questId, int order, List<String> present, List<String> missing,
                        String text, String message, String objective) {
        public boolean fits(QuestFlags flags) {
            for (String flag : present) {
                if (!flags.has(flag)) {
                    return false;
                }
            }
            for (String flag : missing) {
                if (flags.has(flag)) {
                    return false;
                }
            }
            return true;
        }
    }

    // One row of T:quest with its states in table order.
    public static final class Quest {
        private final String id;
        private final String name;
        private final boolean optional;
        private final int row;
        private final List<State> states = new ArrayList<>();

        private Quest(String id, String name, boolean optional, int row) {
            this.id = id;
            this.name = name;
            this.optional = optional;
            this.row = row;
        }

        public String getId() {
            return id;
        }

        public String getName() {
            return name;
        }

        // T:quest Type "Optional" (else "Normal").
        public boolean isOptional() {
            return optional;
        }

        public String getType() {
            return optional ? "Optional" : "Normal";
        }

        // The quest's row in T:quest.
        public int getRow() {
            return row;
        }

        public List<State> getStates() {
            return Collections.unmodifiableList(states);
        }

        // The fitting state with the lowest Order, or null (not started).
        public State currentState(QuestFlags flags) {
            State best = null;
            for (State state : states) {
                if ((best == null || state.order() < best.order()) && state.fits(flags)) {
                    best = state;
                }
            }
            return best;
        }

        // The state shown is the one at Order 0.
        public boolean isComplete(QuestFlags flags) {
            State current = currentState(flags);
            return current != null && current.order() == 0;
        }
    }

    private static QuestLog loaded;

    private final Map<String, Quest> quests = new LinkedHashMap<>();
    private int stateCount;

    public static synchronized QuestLog get() {
        if (loaded == null) {
            loaded = new QuestLog(GameFiles.readLines(FILE));
            System.out.println("Quests loaded from " + FILE + ": " + loaded.quests.size() + " quests, "
                    + loaded.stateCount + " states; flags treated as set (no tutorials in this build): "
                    + QuestFlags.TREATED_AS_SET);
        }
        return loaded;
    }

    private QuestLog(List<String> lines) {
        // The map pins' texts first (by state row): the states below take theirs.
        Map<Integer, String> pins = new java.util.HashMap<>();
        for (String line : lines) {
            String[] fields = fieldsOf(line);
            if (fields != null && fields[0].equals("pin")) {
                pins.put(Integer.parseInt(fields[1]), fields[2].replace("\\n", "\n"));
            }
        }
        for (String line : lines) {
            String[] fields = fieldsOf(line);
            if (fields == null) {
                continue;
            }
            switch (fields[0]) {
                case "quest" -> quests.put(fields[1], new Quest(fields[1], fields[2], fields[3].equals("Optional"),
                        quests.size()));
                case "state" -> {
                    Quest quest = quests.get(fields[1]);
                    if (quest == null) {
                        throw new RuntimeException(FILE + ": state of an unknown quest: " + line);
                    }
                    String message = fields[6].equals("-") ? "" : fields[6];
                    String objective = message.isEmpty() ? pins.getOrDefault(stateCount, "") : message;
                    quest.states.add(new State(stateCount++, fields[1], Integer.parseInt(fields[2]), flagList(fields[3]),
                            flagList(fields[4]), fields[5].replace("\\n", "\n"), message, objective));
                }
                case "pin" -> {
                }
                default -> throw new RuntimeException(FILE + ": unknown line: " + line);
            }
        }
    }

    // A line's fields (split by " | ", the comment after " # " dropped), or null for a blank or
    // comment line.
    private static String[] fieldsOf(String line) {
        int comment = line.indexOf(" # ");
        String content = (comment >= 0 ? line.substring(0, comment) : line).trim();
        if (content.isEmpty() || content.startsWith("#")) {
            return null;
        }
        return content.split(" \\| ");
    }

    private static List<String> flagList(String field) {
        return field.equals("-") ? List.of() : List.copyOf(Arrays.asList(field.split(",")));
    }

    // Every quest in T:quest row order.
    public List<Quest> getQuests() {
        return new ArrayList<>(quests.values());
    }

    public Quest quest(String id) {
        Quest quest = quests.get(id);
        if (quest == null) {
            throw new RuntimeException(FILE + " has no quest " + id);
        }
        return quest;
    }

    public int getStateCount() {
        return stateCount;
    }

    // The quests the journal lists: those with a fitting state, Normal ones first, then the
    // Optional ones, each group in table order.
    public List<Quest> active(QuestFlags flags) {
        List<Quest> listed = new ArrayList<>();
        for (boolean optional : new boolean[]{false, true}) {
            for (Quest quest : quests.values()) {
                if (quest.isOptional() == optional && quest.currentState(flags) != null) {
                    listed.add(quest);
                }
            }
        }
        return listed;
    }
}
