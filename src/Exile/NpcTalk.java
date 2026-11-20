package Exile;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// What the NPCs can say, read once from resources/npc_talk.txt (copied from the game's
// tables npcs, npctalk and npctextaudio): each NPC's name, its talk options and their texts.
public final class NpcTalk {
    private static final String FILE = "npc_talk.txt";
    // A paragraph break of the game's texts (\r\n\r\n in npctextaudio).
    public static final String PARAGRAPH_BREAK = "\n\n";

    // T:npctalk Category. rank: where its options go in the list, as in the game: quest
    // rewards first, then quests, then talk (gossip), then the trade options; marked: a gold
    // marker before the label (quest rows).
    public enum Category {
        QuestReward(0, true),
        Quests(1, true),
        Gossip(2, false),
        BuyItems(3, false),
        SellItems(4, false),
        IdentifyItems(5, false),
        // Any other trade (respec, gamble...): after the shop rows.
        Other(6, false),
        // The exit row the window adds under every list.
        Goodbye(7, false);

        private final int rank;
        private final boolean marked;

        Category(int rank, boolean marked) {
            this.rank = rank;
            this.marked = marked;
        }

        public int getRank() {
            return rank;
        }

        public boolean isMarked() {
            return marked;
        }

        // Shop rows have no speech of their own yet (the vendor windows come later).
        public boolean isTrade() {
            return this == BuyItems || this == SellItems || this == IdentifyItems || this == Other;
        }

        static Category read(String name) {
            for (Category category : values()) {
                if (category.name().equals(name)) {
                    return category;
                }
            }
            return Other;
        }
    }

    // One row of the option list. textKey: T:npctextaudio Id, or null (trade rows, Goodbye).
    public record Option(String title, Category category, String textKey, int tableOrder) {
    }

    private static NpcTalk loaded;

    private final Map<String, String> names = new LinkedHashMap<>();
    private final Map<String, List<Option>> options = new HashMap<>();
    private final Map<String, String> texts = new HashMap<>();

    public static synchronized NpcTalk get() {
        if (loaded == null) {
            loaded = new NpcTalk(GameFiles.readLines(FILE));
        }
        return loaded;
    }

    private NpcTalk(List<String> lines) {
        for (String line : lines) {
            int comment = line.indexOf(" # ");
            String content = (comment >= 0 ? line.substring(0, comment) : line).trim();
            if (content.isEmpty() || content.startsWith("#")) {
                continue;
            }
            String[] fields = content.split(" \\| ");
            switch (fields[0]) {
                case "npc" -> names.put(fields[1], fields[2]);
                case "option" -> {
                    List<Option> list = options.computeIfAbsent(fields[1], key -> new ArrayList<>());
                    String key = fields[4].equals("-") ? null : fields[4];
                    list.add(new Option(fields[2], Category.read(fields[3]), key, list.size()));
                }
                case "text" -> texts.put(fields[1], fields[2].replace("\\n", "\n"));
                default -> throw new RuntimeException(FILE + ": unknown line: " + line);
            }
        }
    }

    public String nameOf(String npcId) {
        String name = names.get(npcId);
        if (name == null) {
            throw new RuntimeException(FILE + " has no NPC " + npcId);
        }
        return name;
    }

    // The NPC's options in the order the game lists them (by category, then table order),
    // without the Goodbye row.
    public List<Option> optionsOf(String npcId) {
        List<Option> sorted = new ArrayList<>(options.getOrDefault(npcId, List.of()));
        sorted.sort(Comparator.comparingInt((Option option) -> option.category().getRank())
                .thenComparingInt(Option::tableOrder));
        return sorted;
    }

    // The text of a T:npctextaudio key, paragraphs split by PARAGRAPH_BREAK; null if unknown.
    public String text(String key) {
        return key == null ? null : texts.get(key);
    }
}
