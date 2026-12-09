package Exile.items;

import Exile.GameRandom;
import Exile.combat.GemLevels;
import Exile.combat.Modifier;
import Exile.combat.Stat;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

// One item: its base type (kind, size, picture), rarity, name and the modifiers it
// gives when equipped (each with the line shown in the tooltip).
public class Item {

    public enum Kind { ONE_HAND_WEAPON, TWO_HAND_WEAPON, SHIELD, HELMET, BODY_ARMOUR, GLOVES, BOOTS,
        BELT, AMULET, RING, FLASK, GEM, OTHER, QUEST }

    // A socket: its colour and the gem in it (or null).
    public static final class Socket {
        private final SocketColour colour;
        private Item gem;

        public Socket(SocketColour colour) {
            this.colour = colour;
        }

        public SocketColour getColour() {
            return colour;
        }

        public Item getGem() {
            return gem;
        }

        // Puts a gem in (it must fit the colour) and returns the one that was there.
        public Item setGem(Item newGem) {
            if (newGem != null && !colour.accepts(newGem.getBase().getGem().getColour())) {
                throw new IllegalArgumentException(newGem.getName() + " does not fit a " + colour + " socket");
            }
            Item old = gem;
            gem = newGem;
            gemChanges++;
            return old;
        }
    }

    // A rolled modifier: the game's modifier (item_mods.txt) and the value rolled for each of its
    // stats. Its tooltip lines ("+12 to maximum Life") and its effects come from those two.
    public record Affix(ItemMod mod, int[] values) {
        public String modId() {
            return mod.id();
        }

        public boolean prefix() {
            return mod.prefix();
        }

        // The word it puts in a magic item's name ("Healthy", "of the Brute").
        public String name() {
            return mod.name();
        }

        public List<String> lines() {
            return mod.textWith(values);
        }

        // The lines on one line (for notes).
        public String text() {
            return String.join(", ", lines());
        }

        // The changes to the player's stats (none for a text-only stat).
        public List<Modifier> modifiers() {
            return mod.effectsWith(values, "item");
        }
    }

    private final ItemBase base;
    // Rarity, name and modifiers change when a currency orb is used on the item.
    private Rarity rarity;
    private String name;
    private final List<Affix> affixes;
    // False for a magic or rare drop until a Scroll of Wisdom is used on it: its name and
    // modifiers are fixed already but hidden, and the modifiers give nothing while worn.
    private boolean identified = true;
    // The level the item's modifiers were rolled at (the area level for a drop; 1 by default).
    private int itemLevel = 1;
    // Currency: how many share the cell (1 to the base's stack size); 1 for everything else.
    private int stackSize = 1;
    // Flasks only: charges left, with parts of a charge (a new flask is full).
    private double charges;
    // Sockets in order (as laid out on the item) and whether each is linked to the next.
    private final List<Socket> sockets = new ArrayList<>();
    // Counts every change to any item's sockets, the gems in them and those gems' levels: the
    // player's skills are built again only when it has moved (Player.refreshSkillsIfChanged).
    private static int gemChanges;

    public static int getGemChanges() {
        return gemChanges;
    }
    private boolean[] linkedToNext = new boolean[0];
    // Gems only: the gem's level and its total experience (with parts of a point: a gem gets
    // a tenth of what the player earns).
    private int gemLevel = 1;
    private double gemExperience;
    // Testing kit gems: requirements not enforced (ignoreRequirements).
    private boolean requirementsIgnored;
    // Armour pieces: armour, evasion and energy shield, each rolled once when the item is made,
    // anywhere between its base's minimum and maximum (ArmourTypes; a Plate Vest 19 to 27), as in
    // the game. 0 when the base has none. Currency orbs don't change them.
    private int armour;
    private int evasion;
    private int energyShield;
    private static final Random DEFENCE_ROLLS = GameRandom.create("defence rolls");
    // Quality in percent, 0 to 20 (W:Quality, unverified): each point is 1 % increased physical
    // damage on a weapon, 1 % increased armour, evasion and energy shield on armour, added to the
    // item's own increases. No drop or currency gives it yet, and it is not saved.
    public static final int MAX_QUALITY = 20;
    private int quality;

    public Item(ItemBase base, Rarity rarity, String name, List<Affix> affixes) {
        this.base = base;
        this.rarity = rarity;
        this.name = name;
        this.affixes = new ArrayList<>(affixes);
        this.charges = base.getMaxCharges();
        BaseData data = base.getData();
        this.armour = data == null ? 0 : roll(data.armourMin(), data.armourMax());
        this.evasion = data == null ? 0 : roll(data.evasionMin(), data.evasionMax());
        this.energyShield = data == null ? 0 : roll(data.energyShieldMin(), data.energyShieldMax());
    }

    // A whole number from min to max, each as likely.
    private static int roll(int min, int max) {
        return max <= min ? min : min + DEFENCE_ROLLS.nextInt(max - min + 1);
    }

    // A normal (white) item of this base.
    public Item(ItemBase base) {
        this(base, Rarity.NORMAL, base.getDisplayName(), List.of());
    }

    // A stack of currency.
    public Item(ItemBase base, int stackSize) {
        this(base);
        setStackSize(stackSize);
    }

    public ItemBase getBase() {
        return base;
    }

    public int getStackSize() {
        return stackSize;
    }

    // The most this item's stack holds (1 for anything that is not currency).
    public int getMaxStackSize() {
        return base.getMaxStack();
    }

    public void setStackSize(int count) {
        if (count < 0 || count > getMaxStackSize()) {
            throw new IllegalArgumentException(name + ": stack of " + count + " (most " + getMaxStackSize() + ")");
        }
        stackSize = count;
    }

    public boolean isFullStack() {
        return stackSize >= getMaxStackSize();
    }

    // True if the other item can join this one's stack (the same currency).
    public boolean stacksWith(Item other) {
        return other != this && base.isCurrency() && other.base == base;
    }

    // Moves as many as there is room for from the other stack onto this one; returns how many moved.
    public int takeFrom(Item other) {
        int moved = Math.min(other.stackSize, getMaxStackSize() - stackSize);
        stackSize += moved;
        other.stackSize -= moved;
        return moved;
    }

    // A currency orb changed the item: its new rarity, name and modifiers (sockets stay).
    // What an orb makes is identified, as in the game.
    public void change(Rarity newRarity, String newName, List<Affix> newAffixes) {
        rarity = newRarity;
        name = newName;
        affixes.clear();
        affixes.addAll(newAffixes);
        identified = true;
    }

    public Rarity getRarity() {
        return rarity;
    }

    // The real name: the base name, a magic name ("Healthy Plate Vest of the Brute") or a rare
    // name ("Dire Bind"; the base name is shown under it). Known even while unidentified.
    public String getName() {
        return name;
    }

    // The name the player sees: the base name while the item is unidentified.
    public String getShownName() {
        return identified ? name : base.getDisplayName();
    }

    public boolean isIdentified() {
        return identified;
    }

    // A dropped magic or rare item starts hidden (normal items have nothing to hide).
    public void makeUnidentified() {
        if (rarity == Rarity.MAGIC || rarity == Rarity.RARE) {
            identified = false;
        }
    }

    // A Scroll of Wisdom: the name and modifiers fixed at the drop are shown and count.
    public void identify() {
        identified = true;
    }

    public List<Affix> getAffixes() {
        return affixes;
    }

    public int getItemLevel() {
        return itemLevel;
    }

    public void setItemLevel(int level) {
        itemLevel = Math.max(1, level);
    }

    // The rolled armour of the base, before the item's own modifiers and quality.
    public int getArmour() {
        return armour;
    }

    // Test hook: an armour value no base rolls (a capture scenario's shield of 45 armour).
    public void setArmour(int value) {
        armour = value;
    }

    public int getEvasion() {
        return evasion;
    }

    // Test hook: a chosen evasion roll.
    public void setEvasion(int value) {
        evasion = value;
    }

    public int getEnergyShield() {
        return energyShield;
    }

    // Test hook: a chosen energy shield roll.
    public void setEnergyShield(int value) {
        energyShield = value;
    }

    public int getQuality() {
        return quality;
    }

    // Test hook (nothing gives quality in play yet): 0 to 20.
    public void setQuality(int value) {
        quality = Math.max(0, Math.min(MAX_QUALITY, value));
    }

    // The sum of the item's local modifiers on one of its numbers (none while unidentified).
    public double localTotal(ItemStats.Local which) {
        double total = 0;
        for (Affix affix : activeAffixes()) {
            List<ItemMod.StatRange> stats = affix.mod().stats();
            for (int i = 0; i < stats.size(); i++) {
                if (ItemStats.localEffects(stats.get(i).stat()).contains(which)) {
                    total += affix.values()[i];
                }
            }
        }
        return total;
    }

    private boolean isWeapon() {
        BaseData data = base.getData();
        return data != null && data.isWeapon();
    }

    // Quality raises a weapon's physical damage, and an armour piece's defences.
    private int weaponQuality() {
        return isWeapon() ? quality : 0;
    }

    private int armourQuality() {
        return isWeapon() ? 0 : quality;
    }

    // Weapons: (base + local added physical) x (1 + (local increased physical + quality) / 100),
    // with decimals (the tooltip rounds it). The base's own numbers for anything else (0).
    public double getPhysicalDamageMin() {
        return physical(base.getMinDamage(), ItemStats.Local.ADDED_PHYSICAL_MIN);
    }

    public double getPhysicalDamageMax() {
        return physical(base.getMaxDamage(), ItemStats.Local.ADDED_PHYSICAL_MAX);
    }

    private double physical(int baseDamage, ItemStats.Local added) {
        if (!isWeapon()) {
            return baseDamage;
        }
        return (baseDamage + localTotal(added))
                * (1 + (localTotal(ItemStats.Local.PHYSICAL_INCREASED) + weaponQuality()) / 100);
    }

    // Added fire, cold and lightning damage of a weapon (min, max): no increase or quality
    // raises them here. {0, 0} for an element the item doesn't add.
    public double[] getAddedFireDamage() {
        return pair(ItemStats.Local.ADDED_FIRE_MIN, ItemStats.Local.ADDED_FIRE_MAX);
    }

    public double[] getAddedColdDamage() {
        return pair(ItemStats.Local.ADDED_COLD_MIN, ItemStats.Local.ADDED_COLD_MAX);
    }

    public double[] getAddedLightningDamage() {
        return pair(ItemStats.Local.ADDED_LIGHTNING_MIN, ItemStats.Local.ADDED_LIGHTNING_MAX);
    }

    private double[] pair(ItemStats.Local min, ItemStats.Local max) {
        return isWeapon() ? new double[]{localTotal(min), localTotal(max)} : new double[]{0, 0};
    }

    // 1000 / the base's attack time x (1 + local increased attack speed / 100); 0 for a non-weapon.
    public double getAttacksPerSecond() {
        return base.getAttacksPerSecond() * (1 + localTotal(ItemStats.Local.ATTACK_SPEED_INCREASED) / 100);
    }

    // The milliseconds of one attack with this weapon (1000 / attacks per second); 0 for a non-weapon.
    public double getAttackTimeMillis() {
        // The base's time divided by the speed factor: exactly 1000 / attacks per second, and
        // exactly the base's own milliseconds when nothing changes it.
        return base.getAttackTimeMillis() / (1 + localTotal(ItemStats.Local.ATTACK_SPEED_INCREASED) / 100);
    }

    // The base's critical chance (in percent) x (1 + local increased critical chance / 100).
    public double getCriticalChance() {
        return base.getCriticalChance() * (1 + localTotal(ItemStats.Local.CRITICAL_INCREASED) / 100);
    }

    // Armour, evasion and energy shield: (rolled base + local flat) x (1 + (local increased +
    // quality) / 100), with decimals. An increase on a defence the item has none of stays at 0.
    public double getFinalArmour() {
        return defence(armour, ItemStats.Local.ARMOUR_FLAT, ItemStats.Local.ARMOUR_INCREASED);
    }

    public double getFinalEvasion() {
        return defence(evasion, ItemStats.Local.EVASION_FLAT, ItemStats.Local.EVASION_INCREASED);
    }

    public double getFinalEnergyShield() {
        return defence(energyShield, ItemStats.Local.ENERGY_SHIELD_FLAT, ItemStats.Local.ENERGY_SHIELD_INCREASED);
    }

    private double defence(int rolled, ItemStats.Local flat, ItemStats.Local increased) {
        return (rolled + localTotal(flat)) * (1 + (localTotal(increased) + armourQuality()) / 100);
    }

    // The whole numbers the tooltip shows and the player gets.
    public int getShownArmour() {
        return (int) Math.round(getFinalArmour());
    }

    public int getShownEvasion() {
        return (int) Math.round(getFinalEvasion());
    }

    public int getShownEnergyShield() {
        return (int) Math.round(getFinalEnergyShield());
    }

    // The item's own armour plus evasion after its own modifiers and quality, with decimals
    // (Shield Crush counts a shield's total; PoE's local defence rule).
    public double getLocalArmourAndEvasion() {
        return getFinalArmour() + getFinalEvasion();
    }

    // The modifiers to add to the player's stats while equipped, tagged with a source: the
    // item's own final armour, evasion and energy shield (its local modifiers and quality are in
    // them, once), then its affixes' other stats (none while unidentified).
    public List<Modifier> modifiersFrom(String source) {
        List<Modifier> list = new ArrayList<>();
        if (getShownArmour() > 0) {
            list.add(Modifier.flat(Stat.ARMOUR, getShownArmour(), source));
        }
        if (getShownEvasion() > 0) {
            list.add(Modifier.flat(Stat.EVASION, getShownEvasion(), source));
        }
        if (getShownEnergyShield() > 0) {
            list.add(Modifier.flat(Stat.MAXIMUM_ENERGY_SHIELD, getShownEnergyShield(), source));
        }
        for (Affix affix : activeAffixes()) {
            for (Modifier m : affix.modifiers()) {
                list.add(new Modifier(m.stat(), m.type(), m.value(), source));
            }
        }
        return list;
    }

    // The affixes that work now: an unidentified item's give nothing until it is identified.
    private List<Affix> activeAffixes() {
        return identified ? affixes : List.of();
    }

    public void setSockets(List<SocketColour> colours, boolean[] links) {
        gemChanges++;
        sockets.clear();
        for (SocketColour colour : colours) {
            sockets.add(new Socket(colour));
        }
        linkedToNext = links.clone();
    }

    public List<Socket> getSockets() {
        return sockets;
    }

    public boolean isLinkedToNext(int index) {
        return index < linkedToNext.length && linkedToNext[index];
    }

    // Groups of linked sockets: support gems only work with active gems in the same group.
    public List<List<Socket>> linkGroups() {
        List<List<Socket>> groups = new ArrayList<>();
        List<Socket> group = new ArrayList<>();
        for (int i = 0; i < sockets.size(); i++) {
            group.add(sockets.get(i));
            if (!isLinkedToNext(i)) {
                groups.add(group);
                group = new ArrayList<>();
            }
        }
        if (!group.isEmpty()) {
            groups.add(group);
        }
        return groups;
    }

    // The whole charges shown (tooltip, liquid level): parts of a charge are kept but not shown.
    public int getCharges() {
        return (int) Math.floor(charges);
    }

    // The charges with their parts (a magic kill gives 3.5).
    public double getExactCharges() {
        return charges;
    }

    // Flasks: gains charges, up to the most the flask holds.
    public void addCharges(double amount) {
        charges = Math.min(base.getMaxCharges(), charges + amount);
    }

    // Flasks: sets the charges (between none and the most the flask holds).
    public void setCharges(double amount) {
        charges = Math.max(0, Math.min(base.getMaxCharges(), amount));
    }

    // Flasks: spends the charges of one drink; false (nothing spent) if there are too few.
    public boolean useCharges() {
        if (base.getChargesPerUse() == 0 || charges < base.getChargesPerUse()) {
            return false;
        }
        charges -= base.getChargesPerUse();
        return true;
    }

    public int getGemLevel() {
        return gemLevel;
    }

    public double getGemExperience() {
        return gemExperience;
    }

    // True for a gem that can reach no higher level (the end of its table in gem_levels.txt).
    public boolean isGemAtLastLevel() {
        return base.getGem() == null || gemLevel >= GemLevels.lastLevel(base.getGem());
    }

    // The total experience the gem's next level needs (-1 at its last level).
    public long nextGemLevelExperience() {
        return isGemAtLastLevel() ? -1 : GemLevels.experienceFor(base.getGem(), gemLevel + 1);
    }

    // The player level the gem's next level needs (0 at its last level).
    public int nextGemLevelPlayerLevel() {
        return isGemAtLastLevel() ? 0 : base.getGem().getPlayerLevelFor(gemLevel + 1);
    }

    // Experience for a gem: none once it is at its last level. What goes past the next
    // level's total is kept (it counts toward the level after).
    public void addGemExperience(double amount) {
        if (amount > 0 && !isGemAtLastLevel()) {
            gemExperience += amount;
        }
    }

    // True if the gem has its next level's experience and the player is high enough for it.
    public boolean canGemLevelUp(int playerLevel) {
        return !isGemAtLastLevel() && gemExperience >= nextGemLevelExperience()
                && playerLevel >= nextGemLevelPlayerLevel();
    }

    // The click on the gem's "+": one level up, the experience kept.
    public void levelUpGem() {
        if (!isGemAtLastLevel()) {
            gemLevel++;
            gemChanges++;
        }
    }

    // Testing: puts a gem at a level with an experience total.
    public void setGemLevelAndExperience(int level, double experience) {
        gemLevel = level;
        gemExperience = experience;
        gemChanges++;
    }

    // Testing only (the testing kit): a gem that works whatever its requirements, so the
    // kit's Added Fire Damage (player level 8) still supports at level 1. Never set in play.
    public void ignoreRequirements() {
        requirementsIgnored = true;
        gemChanges++;
    }

    public boolean areRequirementsIgnored() {
        return requirementsIgnored;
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
