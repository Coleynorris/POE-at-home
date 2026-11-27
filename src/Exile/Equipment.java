package Exile;

import java.util.EnumMap;

// What the player wears and holds: at most one item per slot. Equipping an item adds its
// modifiers to the player's stats (source "item:<slot>"); taking it off removes them.
// A two-handed weapon uses both hands: nothing can be in the off hand with it.
public class Equipment {
    private final EnumMap<EquipmentSlot, Item> items = new EnumMap<>(EquipmentSlot.class);
    private final Stats stats;

    public Equipment(Stats stats) {
        this.stats = stats;
    }

    public Item get(EquipmentSlot slot) {
        return items.get(slot);
    }

    // True if the item may go in the slot (replacing what is there).
    public boolean canEquip(EquipmentSlot slot, Item item) {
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
            throw new IllegalArgumentException(item.getName() + " cannot go in " + slot);
        }
        Item old = unequip(slot);
        items.put(slot, item);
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
