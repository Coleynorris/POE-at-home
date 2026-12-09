package Exile.combat;

import Exile.items.Item;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;

// The skill bar: five slots (Q W E R T by default) shown in the HUD. A skill is tied to its
// active gem: when a gem is socketed into equipped gear its skill goes to the first free
// slot by itself; when the gem is taken out the slot frees up. The key binding screen
// (KeyBindingPanel) changes the keys with setKey.
public class SkillBar {
    public static final int SLOTS = 5;

    private static final int[] DEFAULT_KEYS = {KeyEvent.VK_Q, KeyEvent.VK_W, KeyEvent.VK_E, KeyEvent.VK_R, KeyEvent.VK_T};

    private final int[] keys = DEFAULT_KEYS.clone();
    private final Item[] gems = new Item[SLOTS];

    // Follows the skills the player has now: drops the ones gone, adds new ones.
    public void refresh(List<Skill> skills) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (gems[slot] != null && find(skills, gems[slot]) == null) {
                gems[slot] = null;
            }
        }
        for (Skill skill : skills) {
            if (slotOf(skill.getGem()) < 0) {
                int free = firstFree();
                if (free >= 0) {
                    gems[free] = skill.getGem();
                }
            }
        }
    }

    // The skill in a slot, or null.
    public Skill skillIn(int slot, List<Skill> skills) {
        return gems[slot] == null ? null : find(skills, gems[slot]);
    }

    // Puts the skill of this active gem in a slot (taking it out of any other slot).
    public void assign(int slot, Item gem) {
        int old = slotOf(gem);
        if (old >= 0) {
            gems[old] = null;
        }
        gems[slot] = gem;
    }

    // Takes the skill out of a slot (the slot is left empty).
    public void clear(int slot) {
        gems[slot] = null;
    }

    // True if the skill of this active gem is in a slot.
    public boolean contains(Item gem) {
        return slotOf(gem) >= 0;
    }

    public int getKey(int slot) {
        return keys[slot];
    }

    // Changes the key of a slot (the game pad must also be told to watch that key).
    public void setKey(int slot, int keyCode) {
        keys[slot] = keyCode;
    }

    // Back to Q W E R T.
    public void resetKeys() {
        System.arraycopy(DEFAULT_KEYS, 0, keys, 0, SLOTS);
    }

    // The slot this key casts, or -1.
    public int slotWithKey(int keyCode) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (keys[slot] == keyCode) {
                return slot;
            }
        }
        return -1;
    }

    public String getKeyName(int slot) {
        return KeyEvent.getKeyText(keys[slot]);
    }

    public List<Integer> getKeys() {
        List<Integer> list = new ArrayList<>();
        for (int key : keys) {
            list.add(key);
        }
        return list;
    }

    private int slotOf(Item gem) {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (gems[slot] == gem) {
                return slot;
            }
        }
        return -1;
    }

    private int firstFree() {
        for (int slot = 0; slot < SLOTS; slot++) {
            if (gems[slot] == null) {
                return slot;
            }
        }
        return -1;
    }

    private static Skill find(List<Skill> skills, Item gem) {
        for (Skill skill : skills) {
            if (skill.getGem() == gem) {
                return skill;
            }
        }
        return null;
    }
}
