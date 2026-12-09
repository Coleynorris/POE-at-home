package Exile.items;

import java.awt.*;

// Item rarity: how many modifiers an item has, and the colour and tooltip header of
// its name (PoE's own colours and pictures). Monsters use the same rarities and colours;
// their modifier counts and bonuses are in MonsterModifiers.
// Item modifier counts: the game's Rarity table (MinMods, MaxMods), rows 0-3.
// UNIQUE (row 3: MinMods 0, MaxMods 0; a unique's modifiers are fixed, not rolled) is only
// an item rarity: no generator rolls it and no monster has it (unique monsters are
// Monster.isUnique()). Its colour is the game's unique item text, #AF6025.
public enum Rarity {
    NORMAL(new Color(200, 200, 200), "White", 0, 0),
    MAGIC(new Color(136, 136, 255), "Magic", 1, 2),
    RARE(new Color(255, 255, 119), "Rare", 4, 6),
    UNIQUE(new Color(175, 96, 37), "Unique", 0, 0);

    private final Color colour;
    private final String art;
    private final int minModifiers;
    private final int maxModifiers;

    Rarity(Color colour, String art, int minModifiers, int maxModifiers) {
        this.colour = colour;
        this.art = art;
        this.minModifiers = minModifiers;
        this.maxModifiers = maxModifiers;
    }

    public Color getColour() {
        return colour;
    }

    // Name part of the tooltip pictures (ItemsHeader<art>Left...).
    public String getArt() {
        return art;
    }

    public int getMinModifiers() {
        return minModifiers;
    }

    public int getMaxModifiers() {
        return maxModifiers;
    }
}
