package Exile;

// The seven PoE classes with their starting attributes.
// Only the Marauder has sprites so far; the others borrow them until theirs are rendered.
public enum CharacterClass {
    MARAUDER("Marauder", 32, 14, 14),
    RANGER("Ranger", 14, 32, 14),
    WITCH("Witch", 14, 14, 32),
    DUELIST("Duelist", 23, 23, 14),
    TEMPLAR("Templar", 23, 14, 23),
    SHADOW("Shadow", 14, 23, 23),
    SCION("Scion", 20, 20, 20);

    private static final String[] MARAUDER_SHEETS = {"poe/marauder/marauder_idle_unarmed",
            "poe/marauder/marauder_run_unarmed", "poe/marauder/marauder_attack1_unarmed",
            "poe/marauder/marauder_flinch_unarmed", "poe/marauder/marauder_death"};

    private final String displayName;
    private final int strength;
    private final int dexterity;
    private final int intelligence;

    CharacterClass(String displayName, int strength, int dexterity, int intelligence) {
        this.displayName = displayName;
        this.strength = strength;
        this.dexterity = dexterity;
        this.intelligence = intelligence;
    }

    public String getDisplayName() {
        return displayName;
    }

    public int getStrength() {
        return strength;
    }

    public int getDexterity() {
        return dexterity;
    }

    public int getIntelligence() {
        return intelligence;
    }

    // Sprite sheets of each Creature.State, in State order.
    public String[] getSheets() {
        return MARAUDER_SHEETS;
    }
}
