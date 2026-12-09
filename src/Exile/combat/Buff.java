package Exile.combat;

import java.util.ArrayList;
import java.util.List;

// A timed effect on the player (PoE's buffs and debuffs): its name, the picture in its icon
// at the top left of the screen, whether it harms (drawn in the red Debuff frame), how many
// updates it still lasts, and the stat changes it gives while it runs. A new kind of effect
// (guard skill, aura, curse, chill) only has to make one and give it to Player.addBuff.
public class Buff {
    private static int made;

    private final String name;
    private final String picture;
    private final boolean harmful;
    // Every buff has its own source, so its modifiers leave the stats without touching others'.
    private final String source;
    private final List<Modifier> modifiers = new ArrayList<>();
    private int updatesLeft;
    // Its whole length when made, in updates.
    private final int updates;
    // Stacks shown on the icon (Momentum); 0 for a buff without stacks.
    private int stacks;
    // The game's line saying what it does (T:buffdefinitions Description), or null.
    private String description;
    // A buff that lasts until its owner takes it away (an aura while it is switched on): its time
    // never runs out and its icon shows no seconds.
    private boolean lasting;

    // picture: a resource path (e.g. "poe/items/quicksilver_flask.png"), or null for an empty frame.
    public Buff(String name, String picture, boolean harmful, int updates) {
        this.name = name;
        this.picture = picture;
        this.harmful = harmful;
        this.updatesLeft = Math.max(1, updates);
        this.updates = this.updatesLeft;
        this.source = "buff:" + name + ":" + (++made);
    }

    // Adds a stat change given while the buff runs ("40% increased Movement Speed").
    public Buff with(Stat stat, Modifier.Type type, double value) {
        modifiers.add(new Modifier(stat, type, value, source));
        return this;
    }

    public Buff describedAs(String description) {
        this.description = description;
        return this;
    }

    // Makes the buff last until it is taken away (Player.switchAuraOff).
    public Buff lasting() {
        lasting = true;
        return this;
    }

    public boolean isLasting() {
        return lasting;
    }

    public String getDescription() {
        return description;
    }

    // One update passes; true once the buff is over.
    public boolean tick() {
        if (lasting) {
            return false;
        }
        updatesLeft--;
        return updatesLeft <= 0;
    }

    // The time left as the icon shows it: whole seconds, rounded up.
    public int getSecondsShown(int updatesPerSecond) {
        return (updatesLeft + updatesPerSecond - 1) / updatesPerSecond;
    }

    public String getName() {
        return name;
    }

    public String getPicture() {
        return picture;
    }

    public boolean isHarmful() {
        return harmful;
    }

    public int getUpdatesLeft() {
        return updatesLeft;
    }

    // Its whole length when made (a buff's look stretches some emitters over it: BuffArt).
    public int getUpdates() {
        return updates;
    }

    // For a buff whose owner keeps its time itself (Momentum: each stack ends on its own).
    public void setUpdatesLeft(int updates) {
        updatesLeft = Math.max(1, updates);
    }

    public int getStacks() {
        return stacks;
    }

    public void setStacks(int stacks) {
        this.stacks = stacks;
    }

    public String getSource() {
        return source;
    }

    public List<Modifier> getModifiers() {
        return modifiers;
    }
}
