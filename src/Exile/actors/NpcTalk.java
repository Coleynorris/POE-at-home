package Exile.actors;

import Exile.GameFiles;
import Exile.world.QuestFlags;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// What the NPCs can say, read once from resources/npc_talk.txt (copied from the game's
// tables npcs, npctalk and npctextaudio): each NPC's name, its talk options with the quest
// flags that show or hide them, and their texts.
public final class NpcTalk {
    private static final String FILE = "npc_talk.txt";
    // A paragraph break of the game's texts (\r\n\r\n in npctextaudio).
    public static final String PARAGRAPH_BREAK = "\n\n";
    // The table's markup round a stressed word (<italic>{hadn't}): only the word is shown.
    private static final String MARKUP = "<[a-z]+>\\{([^}]*)\\}";

    // T:npctalk Category. rank: where its options go in the list, as in the game: quest
    // rewards first (unverified), then talk (gossip), then quests (the 1080p frames of spec 122:
    // Nessa's "Introduction" over her "Lioneye's Watch", Bestel's talk over "The Medicine
    // Chest"), then the trade options; marked: a quest row (the window draws no marker).
    public enum Category {
        QuestReward(0, true),
        Gossip(1, false),
        Quests(2, true),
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

    // One row of T:npctalk. row: its table row (-1 for the window's own rows, Continue and
    // Goodbye); present (QuestFlag1): flags that must all be set for it to show; missing
    // (QuestFlag2): flags of which none may be set; sets (QuestFlag3): flags set when it is
    // read; flag4, flag5: QuestFlag4 and QuestFlag5, kept for the notes (null for none);
    // textKeys: its T:npctextaudio ids (one per class, or paragraphs); offer: its
    // QuestRewardOffers id, or null.
    public record Option(int row, String title, Category category, List<String> present, List<String> missing,
                         List<String> sets, String flag4, String flag5, List<String> textKeys, String offer,
                         int tableOrder) {

        // A row the window adds itself (Continue, Goodbye): no flags, no text.
        public static Option windowRow(String title, int order) {
            return new Option(-1, title, Category.Goodbye, List.of(), List.of(), List.of(), null, null, List.of(), null,
                    order);
        }

        // The first text key, or null (trade rows, reward rows, the window's rows).
        public String textKey() {
            return textKeys.isEmpty() ? null : textKeys.get(0);
        }

        // True if its QuestFlag1 flags are all set and none of its QuestFlag2 flags is.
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

    // One T:npctextaudio row: the class it is for (T:characters Id), or null for every class.
    private record Text(String characters, String text) {
    }

    private static NpcTalk loaded;

    private final Map<String, String> names = new LinkedHashMap<>();
    private final Map<String, List<Option>> options = new HashMap<>();
    private final Map<String, Text> texts = new HashMap<>();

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
                    if (fields.length != 12) {
                        throw new RuntimeException(FILE + ": an option needs 12 fields: " + line);
                    }
                    List<Option> list = options.computeIfAbsent(fields[2], key -> new ArrayList<>());
                    list.add(new Option(Integer.parseInt(fields[1]), fields[3], Category.read(fields[9]),
                            idList(fields[4]), idList(fields[5]), idList(fields[6]), oneId(fields[7]), oneId(fields[8]),
                            idList(fields[10]), oneId(fields[11]), list.size()));
                }
                case "text" -> texts.put(fields[1], new Text(oneId(fields[2]),
                        fields[3].replace("\\n", "\n").replaceAll(MARKUP, "$1")));
                default -> throw new RuntimeException(FILE + ": unknown line: " + line);
            }
        }
    }

    // A comma-separated list of ids, or "-" for none.
    private static List<String> idList(String field) {
        return field.equals("-") ? List.of() : List.copyOf(Arrays.asList(field.split(",")));
    }

    private static String oneId(String field) {
        return field.equals("-") ? null : field;
    }

    // A table text as the game keeps it: the game's markup (<italic>{...}) taken out.
    public static String withoutMarkup(String text) {
        return text.replaceAll(MARKUP, "$1");
    }

    public String nameOf(String npcId) {
        String name = names.get(npcId);
        if (name == null) {
            throw new RuntimeException(FILE + " has no NPC " + npcId);
        }
        return name;
    }

    // Every option of the NPC, shown or not, in the order the game lists them (by category,
    // then table order), without the Goodbye row.
    public List<Option> optionsOf(String npcId) {
        List<Option> sorted = new ArrayList<>(options.getOrDefault(npcId, List.of()));
        sorted.sort(Comparator.comparingInt((Option option) -> option.category().getRank())
                .thenComparingInt(Option::tableOrder));
        return sorted;
    }

    // The options the character's flags show, in the same order.
    public List<Option> optionsOf(String npcId, QuestFlags flags) {
        List<Option> shown = new ArrayList<>();
        for (Option option : optionsOf(npcId)) {
            if (option.fits(flags)) {
                shown.add(option);
            }
        }
        return shown;
    }

    // Every option of the NPC in table order (for the notes).
    public List<Option> rowsOf(String npcId) {
        return List.copyOf(options.getOrDefault(npcId, List.of()));
    }

    // The NPCs, in the file's order.
    public List<String> npcIds() {
        return List.copyOf(names.keySet());
    }

    public int textCount() {
        return texts.size();
    }

    // Text keys named by an option that have no text (should be none).
    public List<String> missingTextKeys() {
        List<String> missing = new ArrayList<>();
        for (List<Option> list : options.values()) {
            for (Option option : list) {
                for (String key : option.textKeys()) {
                    if (!texts.containsKey(key) && !missing.contains(key)) {
                        missing.add(key);
                    }
                }
            }
        }
        return missing;
    }

    // The player reads an option: its QuestFlag3 flags are set. QuestFlag4 is set too only
    // when it is one of those (true of every Act 1 row but r165, r171, r172 and r173, whose
    // QuestFlag4 names another quest step or flag: it can't mean "set when read" there), so in
    // effect only QuestFlag3 counts; QuestFlag5 is only logged.
    public void read(Option option, QuestFlags flags) {
        for (String flag : option.sets()) {
            flags.set(flag);
        }
        if (option.flag4() != null && option.sets().contains(option.flag4())) {
            flags.set(option.flag4());
        }
        System.out.println("NPC talk: read r" + option.row() + " " + option.title() + ": sets " + option.sets()
                + " (QuestFlag4 " + option.flag4() + ", QuestFlag5 " + option.flag5() + ")");
    }

    // The text of a T:npctextaudio key, paragraphs split by PARAGRAPH_BREAK; null if unknown.
    public String text(String key) {
        Text text = key == null ? null : texts.get(key);
        return text == null ? null : text.text();
    }

    // The class a text is for (T:characters Id), or null for every class.
    public String classOf(String key) {
        Text text = texts.get(key);
        return text == null ? null : text.characters();
    }

    // The text of one key for the class: the key's text if it is for that class or for every
    // class, else null.
    public String textFor(String key, CharacterClass characterClass) {
        return textFor(List.of(key), characterClass);
    }

    // The text an option says to the class: among its keys, the one written for the class
    // (Nessa's and Bestel's introductions have one per class), else the keys with no class,
    // as paragraphs one after the other; null if none fits. Logs which it picked.
    public String textFor(List<String> keys, CharacterClass characterClass) {
        String wanted = characterClass.getCharactersId();
        for (String key : keys) {
            Text text = texts.get(key);
            if (text != null && wanted.equals(text.characters())) {
                System.out.println("NPC talk: text for " + characterClass.getDisplayName() + ": " + key + " ("
                        + text.characters() + ", the class's own text of " + keys.size() + ")");
                return text.text();
            }
        }
        List<String> common = new ArrayList<>();
        StringBuilder joined = new StringBuilder();
        for (String key : keys) {
            Text text = texts.get(key);
            if (text != null && text.characters() == null) {
                common.add(key);
                joined.append(joined.length() == 0 ? "" : PARAGRAPH_BREAK).append(text.text());
            }
        }
        if (common.isEmpty()) {
            System.out.println("NPC talk: text for " + characterClass.getDisplayName() + ": none of " + keys + " fits");
            return null;
        }
        System.out.println("NPC talk: text for " + characterClass.getDisplayName() + ": " + common
                + " (no text for the class: the text for every class)");
        return joined.toString();
    }
}
