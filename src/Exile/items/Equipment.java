package Exile.items;

import Exile.combat.Requirements;
import Exile.combat.Stat;
import Exile.combat.Stats;
import java.util.EnumMap;

// What the player wears and holds: at most one item per slot. Equipping an item adds its
// modifiers to the player's stats (source "item:<slot>"); taking it off removes them.
// A two-handed weapon uses both hands: nothing can be in the off hand with it.
// An item whose level or attribute requirements the wearer doesn't meet can't be put on
// (Requirements); an item already worn stays on when the wearer's attributes drop later.
public class Equipment {
    private final EnumMap<EquipmentSlot, Item> items = new EnumMap<>(EquipmentSlot.class);
    private final Stats stats;
    // The wearer's level (the attributes are in stats).
    private final java.util.function.IntSupplier level;

    public Equipment(Stats stats, java.util.function.IntSupplier level) {
        this.stats = stats;
        this.level = level;
    }

    public Item get(EquipmentSlot slot) {
        return items.get(slot);
    }

    // True if the item may go in the slot (replacing what is there): the slot takes its kind,
    // the hands allow it, and the wearer meets its requirements.
    public boolean canEquip(EquipmentSlot slot, Item item) {
        return fitsSlot(slot, item) && meetsRequirements(item);
    }

    // True if the wearer meets the item's level and attribute requirements.
    public boolean meetsRequirements(Item item) {
        return Requirements.of(item).isMetBy(level.getAsInt(), stats.getInt(Stat.STRENGTH),
                stats.getInt(Stat.DEXTERITY), stats.getInt(Stat.INTELLIGENCE));
    }

    // True if the item would go in some slot but for its requirements (the inventory then
    // says why it refused).
    public boolean refusedForRequirements(Item item) {
        if (meetsRequirements(item)) {
            return false;
        }
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (fitsSlot(slot, item)) {
                return true;
            }
        }
        return false;
    }

    // The slot and hand rules alone, without the requirements.
    public boolean fitsSlot(EquipmentSlot slot, Item item) {
        if (!slot.accepts(item)) {
            return false;
        }
        if (slot == EquipmentSlot.MAIN_HAND && item.getKind() == Item.Kind.TWO_HAND_WEAPON) {
            return items.get(EquipmentSlot.OFF_HAND) == null;
        }
        if (slot == EquipmentSlot.OFF_HAND) {
            Item main = items.get(EquipmentSlot.MAIN_HAND);
            return main == null || main.getKind() != Item.Kind.TWO_HAND_WEAPON;
        }
        return true;
    }

    // Puts the item in the slot and returns what was there (or null).
    public Item equip(EquipmentSlot slot, Item item) {
        if (!canEquip(slot, item)) {
            throw new IllegalArgumentException(item.getName() + " cannot go in " + slot
                    + (fitsSlot(slot, item) ? " (requirements not met: " + Requirements.of(item) + ")" : ""));
        }
        return put(slot, item);
    }

    // Testing only (capture scenarios that set up gear by code): puts the item on without
    // looking at its requirements; the slot and hand rules still hold.
    public Item equipUnchecked(EquipmentSlot slot, Item item) {
        if (!fitsSlot(slot, item)) {
            throw new IllegalArgumentException(item.getName() + " cannot go in " + slot);
        }
        return put(slot, item);
    }

    // A number that changes whenever an item is put on or taken off (see Stats.getVersion).
    public int getVersion() {
        return version;
    }

    private int version;

    private Item put(EquipmentSlot slot, Item item) {
        Item old = unequip(slot);
        items.put(slot, item);
        version++;
        stats.addAll(item.modifiersFrom(source(slot)));
        if (item.getArmour() > 0 || item.getEvasion() > 0 || item.getEnergyShield() > 0) {
            System.out.println("Equipment: " + item.getName() + " in " + slot + " gives its armour "
                    + item.getShownArmour() + ", evasion " + item.getShownEvasion() + ", energy shield "
                    + item.getShownEnergyShield() + " (rolled " + item.getArmour() + ", " + item.getEvasion() + ", "
                    + item.getEnergyShield() + ")");
        }
        return old;
    }

    public Item unequip(EquipmentSlot slot) {
        Item old = items.remove(slot);
        if (old != null) {
            version++;
            stats.removeSource(source(slot));
        }
        return old;
    }

    // The slot the item is worn in, or null.
    public EquipmentSlot slotOf(Item item) {
        for (EquipmentSlot slot : items.keySet()) {
            if (items.get(slot) == item) {
                return slot;
            }
        }
        return null;
    }

    // An equipped item's modifiers changed (a currency orb): its stats are put in again.
    public void refresh(Item item) {
        EquipmentSlot slot = slotOf(item);
        if (slot != null) {
            stats.removeSource(source(slot));
            stats.addAll(item.modifiersFrom(source(slot)));
        }
    }

    // The slot a double click sends the item to: an empty slot that takes it, else the
    // first slot that takes it (swapping); null if none can.
    public EquipmentSlot bestSlotFor(Item item) {
        EquipmentSlot taken = null;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (canEquip(slot, item)) {
                if (items.get(slot) == null) {
                    return slot;
                }
                if (taken == null) {
                    taken = slot;
                }
            }
        }
        return taken;
    }

    private static String source(EquipmentSlot slot) {
        return "item:" + slot.name();
    }
}
