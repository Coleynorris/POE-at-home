package Exile;

import java.util.ArrayList;
import java.util.List;

// One item: its base type (kind, size, picture), rarity, name and the modifiers it
// gives when equipped (each with the line shown in the tooltip).
public class Item {

    public enum Kind { ONE_HAND_WEAPON, TWO_HAND_WEAPON, SHIELD, HELMET, BODY_ARMOUR, GLOVES, BOOTS,
        BELT, AMULET, RING, FLASK, OTHER }

    // A modifier with its tooltip text, e.g. "+12 to maximum Life".
    public record Affix(Modifier modifier, String text, boolean prefix) {
    }

    private final ItemBase base;
    private final Rarity rarity;
    private final String name;
    private final List<Affix> affixes;

    public Item(ItemBase base, Rarity rarity, String name, List<Affix> affixes) {
        this.base = base;
        this.rarity = rarity;
        this.name = name;
        this.affixes = new ArrayList<>(affixes);
    }

    // A normal (white) item of this base.
    public Item(ItemBase base) {
        this(base, Rarity.NORMAL, base.getDisplayName(), List.of());
    }

    public ItemBase getBase() {
        return base;
    }

    public Rarity getRarity() {
        return rarity;
    }

    // Shown name: the base name, a magic name ("Hale Iron Hat of the Brute") or a rare
    // name ("Grim Crown"; the base name is shown under it).
    public String getName() {
        return name;
    }

    public List<Affix> getAffixes() {
        return affixes;
    }

    // The modifiers to add to the player's stats while equipped, tagged with a source.
    public List<Modifier> modifiersFrom(String source) {
        List<Modifier> list = new ArrayList<>();
        for (Affix affix : affixes) {
            Modifier m = affix.modifier();
            list.add(new Modifier(m.stat(), m.type(), m.value(), source));
        }
        return list;
    }

    public Kind getKind() {
        return base.getKind();
    }

    // Size in inventory cells.
    public int getWidth() {
        return base.getWidth();
    }

    public int getHeight() {
        return base.getHeight();
    }
}
