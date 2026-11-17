package Exile;

// Item base types, with the name, size (cells) and picture of the real game
// (BaseItemTypes + ItemVisualIdentity tables). More bases get added here.
public enum ItemBase {
    DRIFTWOOD_CLUB("Driftwood Club", Item.Kind.ONE_HAND_WEAPON, 1, 3, "driftwood_club"),
    RUSTED_SWORD("Rusted Sword", Item.Kind.ONE_HAND_WEAPON, 1, 3, "rusted_sword"),
    DRIFTWOOD_MAUL("Driftwood Maul", Item.Kind.TWO_HAND_WEAPON, 2, 4, "driftwood_maul"),
    SPLINTERED_TOWER_SHIELD("Splintered Tower Shield", Item.Kind.SHIELD, 2, 4, "splintered_tower_shield"),
    IRON_HAT("Iron Hat", Item.Kind.HELMET, 2, 2, "iron_hat"),
    PLATE_VEST("Plate Vest", Item.Kind.BODY_ARMOUR, 2, 3, "plate_vest"),
    IRON_GAUNTLETS("Iron Gauntlets", Item.Kind.GLOVES, 2, 2, "iron_gauntlets"),
    IRON_GREAVES("Iron Greaves", Item.Kind.BOOTS, 2, 2, "iron_greaves"),
    RUSTIC_SASH("Rustic Sash", Item.Kind.BELT, 2, 1, "rustic_sash"),
    CORAL_AMULET("Coral Amulet", Item.Kind.AMULET, 1, 1, "coral_amulet"),
    IRON_RING("Iron Ring", Item.Kind.RING, 1, 1, "iron_ring"),
    SMALL_LIFE_FLASK("Small Life Flask", Item.Kind.FLASK, 1, 2, "small_life_flask"),
    SMALL_MANA_FLASK("Small Mana Flask", Item.Kind.FLASK, 1, 2, "small_mana_flask"),
    SCROLL_OF_WISDOM("Scroll of Wisdom", Item.Kind.OTHER, 1, 1, "scroll_of_wisdom");

    private final String displayName;
    private final Item.Kind kind;
    private final int width;
    private final int height;
    private final String picture;

    ItemBase(String displayName, Item.Kind kind, int width, int height, String picture) {
        this.displayName = displayName;
        this.kind = kind;
        this.width = width;
        this.height = height;
        this.picture = picture;
    }

    public String getDisplayName() {
        return displayName;
    }

    public Item.Kind getKind() {
        return kind;
    }

    public int getWidth() {
        return width;
    }

    public int getHeight() {
        return height;
    }

    // Picture in resources/poe/items, without extension.
    public String getPicture() {
        return picture;
    }

    // True for gear that can roll modifiers (not flasks or currency).
    public boolean canHaveModifiers() {
        return kind != Item.Kind.FLASK && kind != Item.Kind.OTHER;
    }
}
