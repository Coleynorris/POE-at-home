package Exile.combat;

import Exile.items.BaseData;
import Exile.GameFiles;
import Exile.items.Item;
import Exile.items.ItemBase;
import Exile.actors.Player;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;

// What a character needs to wear an item or use a gem: a level and some Strength, Dexterity
// and Intelligence. A part of 0 is always met. Items, gems, the equipment slots and the
// tooltips all use this one rule.
//   gear: the base's DropLevel and its ReqStr / ReqDex / ReqInt (item_bases.txt); quality,
//     modifiers and rarity don't change it (the game also raises the level for high-level
//     modifiers: left out).
//   gems: PlayerLevelReq of the gem's current level (gem_levels.txt) and the attribute shares
//     of gem_requirements.txt (the size per level there is a guess, see that file).
//   flasks, currency, quest items: nothing.
public record Requirements(int level, int str, int dex, int intelligence) {
    public static final Requirements NONE = new Requirements(0, 0, 0, 0);

    // The four parts, in the order the tooltip writes them.
    public enum Part {
        LEVEL, STR, DEX, INT;

        // As the scenarios log it: "level", "str", "dex", "int".
        @Override
        public String toString() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final String FILE = "gem_requirements.txt";
    // Attribute points per player level above 1 (the guessed size, from the file).
    private static double perLevel;
    // Each gem's shares of Strength, Dexterity and Intelligence, in percent.
    private static final EnumMap<GemType, int[]> SHARES = new EnumMap<>(GemType.class);

    static {
        for (String line : GameFiles.readLines(FILE)) {
            if (line.isBlank() || line.startsWith("#")) {
                continue;
            }
            String[] f = line.split("\t");
            switch (f[0]) {
                case "per_level" -> perLevel = Double.parseDouble(f[1]);
                case "gem" -> SHARES.put(GemType.valueOf(f[1]),
                        new int[]{Integer.parseInt(f[2]), Integer.parseInt(f[3]), Integer.parseInt(f[4])});
                default -> throw new IllegalStateException("Bad line in " + FILE + ": " + line);
            }
        }
    }

    // What the item needs: a gem at its current level, a piece of gear by its base, nothing
    // for the rest.
    public static Requirements of(Item item) {
        ItemBase base = item.getBase();
        if (base.getGem() != null) {
            return ofGem(base.getGem(), item.getGemLevel());
        }
        BaseData data = base.getData();
        if (data == null || item.getKind() == Item.Kind.FLASK) {
            return NONE;
        }
        return ofBase(data);
    }

    public static Requirements ofBase(BaseData data) {
        return new Requirements(data.dropLevel(), data.reqStr(), data.reqDex(), data.reqInt());
    }

    // A gem at a gem level: the level's PlayerLevelReq, and the attributes from it (see FILE).
    public static Requirements ofGem(GemType type, int gemLevel) {
        int level = type.getPlayerLevelFor(gemLevel);
        int base = gemAttributeBase(level);
        int[] shares = SHARES.getOrDefault(type, new int[3]);
        return new Requirements(level, share(shares[0], base), share(shares[1], base), share(shares[2], base));
    }

    // The guessed attribute total of a gem needing this player level (100 % of one attribute).
    public static int gemAttributeBase(int playerLevel) {
        return (int) Math.round(perLevel * Math.max(0, playerLevel - 1));
    }

    public static double gemAttributePerLevel() {
        return perLevel;
    }

    // A gem's percent shares {Str, Dex, Int} as the file has them (0s for a gem not in it).
    public static int[] gemShares(GemType type) {
        return SHARES.getOrDefault(type, new int[3]).clone();
    }

    private static int share(int percent, int base) {
        return (int) Math.round(percent / 100.0 * base);
    }

    public boolean isMetBy(Player player) {
        Stats stats = player.getStats();
        return isMetBy(player.getLevel(), stats.getInt(Stat.STRENGTH), stats.getInt(Stat.DEXTERITY),
                stats.getInt(Stat.INTELLIGENCE));
    }

    public boolean isMetBy(int characterLevel, int strength, int dexterity, int intelligenceValue) {
        return characterLevel >= level && strength >= str && dexterity >= dex && intelligenceValue >= intelligence;
    }

    // The parts the player falls short of (empty when all are met).
    public List<Part> unmet(Player player) {
        Stats stats = player.getStats();
        List<Part> parts = new ArrayList<>();
        if (player.getLevel() < level) {
            parts.add(Part.LEVEL);
        }
        if (stats.getInt(Stat.STRENGTH) < str) {
            parts.add(Part.STR);
        }
        if (stats.getInt(Stat.DEXTERITY) < dex) {
            parts.add(Part.DEX);
        }
        if (stats.getInt(Stat.INTELLIGENCE) < intelligence) {
            parts.add(Part.INT);
        }
        return parts;
    }

    // The tooltip line, cut in its parts: "Requires Level " 11, ", " 27 " Str", ... Each piece
    // holds the number of one part between its words (the game colours only a failing number).
    public List<Piece> pieces() {
        List<Piece> pieces = new ArrayList<>();
        pieces.add(new Piece("Requires Level ", String.valueOf(Math.max(1, level)), "", Part.LEVEL));
        if (str > 0) {
            pieces.add(new Piece(", ", String.valueOf(str), " Str", Part.STR));
        }
        if (dex > 0) {
            pieces.add(new Piece(", ", String.valueOf(dex), " Dex", Part.DEX));
        }
        if (intelligence > 0) {
            pieces.add(new Piece(", ", String.valueOf(intelligence), " Int", Part.INT));
        }
        return pieces;
    }

    public record Piece(String before, String number, String after, Part part) {
        public String text() {
            return before + number + after;
        }
    }

    // "Requires Level 11, 27 Str".
    public String line() {
        StringBuilder line = new StringBuilder();
        for (Piece piece : pieces()) {
            line.append(piece.text());
        }
        return line.toString();
    }

    @Override
    public String toString() {
        return "level " + level + ", " + str + " Str, " + dex + " Dex, " + intelligence + " Int";
    }
}
