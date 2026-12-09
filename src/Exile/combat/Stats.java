package Exile.combat;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

// All the stats of a character, worked out from its modifiers the way PoE does:
//   total = (sum of FLAT) x (1 + sum of INCREASED / 100) x (1 + MORE / 100) x (1 + MORE / 100)...
// Attributes also give their usual bonuses:
//   every 2 Strength      +1 maximum Life,   every 5: 1% increased melee physical damage
//   every Dexterity       +2 Accuracy,       every 5: 1% increased Evasion
//   every 2 Intelligence  +1 maximum Mana,   every 5: 1% increased maximum Energy Shield
// Totals are kept until a modifier is added or removed.
public class Stats {
    private final EnumMap<Stat, List<Modifier>> modifiers = new EnumMap<>(Stat.class);
    private final EnumMap<Stat, Double> totals = new EnumMap<>(Stat.class);
    // Counts the changes (see getVersion).
    private int version;

    public void add(Modifier modifier) {
        modifiers.computeIfAbsent(modifier.stat(), stat -> new ArrayList<>()).add(modifier);
        totals.clear();
        version++;
    }

    public void addAll(List<Modifier> list) {
        for (Modifier modifier : list) {
            add(modifier);
        }
    }

    // Removes every modifier from one source (an unequipped item, a refunded node...).
    public void removeSource(String source) {
        for (List<Modifier> list : modifiers.values()) {
            list.removeIf(modifier -> modifier.source().equals(source));
        }
        totals.clear();
        version++;
    }

    // A number that changes whenever a modifier is added or removed: what is built from the
    // stats (the player's skills) is built again only when it has moved.
    public int getVersion() {
        return version;
    }

    public double get(Stat stat) {
        Double total = totals.get(stat);
        if (total == null) {
            total = compute(stat);
            totals.put(stat, total);
        }
        return total;
    }

    // Rounded down, as the game shows it.
    public int getInt(Stat stat) {
        return (int) Math.floor(get(stat) + 1e-9);
    }

    // Multiplier from the INCREASED and MORE modifiers of several stats together, e.g. a
    // melee hit uses PHYSICAL_DAMAGE and MELEE_PHYSICAL_DAMAGE: all their increases add up,
    // each more multiplies. Attribute bonuses count (5 Str = 1% melee physical damage).
    public double multiplier(Stat... damageStats) {
        double increased = 0;
        double more = 1;
        for (Stat stat : damageStats) {
            for (Modifier modifier : modifiers.getOrDefault(stat, List.of())) {
                if (modifier.type() == Modifier.Type.INCREASED) {
                    increased += modifier.value();
                } else if (modifier.type() == Modifier.Type.MORE) {
                    more *= 1 + modifier.value() / 100;
                }
            }
            if (stat == Stat.MELEE_PHYSICAL_DAMAGE) {
                increased += Math.floor(get(Stat.STRENGTH) / 5);
            }
        }
        return Math.max(0, 1 + increased / 100) * more;
    }

    // The flat amount one source gives a stat (e.g. the class's base life), without the
    // attribute bonuses or other sources.
    public double flatFrom(Stat stat, String source) {
        double flat = 0;
        for (Modifier modifier : modifiers.getOrDefault(stat, List.of())) {
            if (modifier.type() == Modifier.Type.FLAT && modifier.source().equals(source)) {
                flat += modifier.value();
            }
        }
        return flat;
    }

    // Every stat that has at least one modifier, with its total (for debugging).
    public Map<Stat, Double> all() {
        EnumMap<Stat, Double> all = new EnumMap<>(Stat.class);
        for (Stat stat : modifiers.keySet()) {
            all.put(stat, get(stat));
        }
        return all;
    }

    private double compute(Stat stat) {
        double flat = 0;
        double increased = 0;
        double more = 1;
        List<Modifier> list = new ArrayList<>(modifiers.getOrDefault(stat, List.of()));
        if (stat == Stat.STRENGTH || stat == Stat.DEXTERITY || stat == Stat.INTELLIGENCE) {
            list.addAll(modifiers.getOrDefault(Stat.ALL_ATTRIBUTES, List.of()));
        }
        for (Modifier modifier : list) {
            switch (modifier.type()) {
                case FLAT -> flat += modifier.value();
                case INCREASED -> increased += modifier.value();
                case MORE -> more *= 1 + modifier.value() / 100;
            }
        }
        switch (stat) {
            case MAXIMUM_LIFE -> flat += Math.floor(get(Stat.STRENGTH) / 2);
            case MAXIMUM_MANA -> flat += Math.floor(get(Stat.INTELLIGENCE) / 2);
            case ACCURACY -> flat += 2 * Math.floor(get(Stat.DEXTERITY));
            case MELEE_PHYSICAL_DAMAGE -> increased += Math.floor(get(Stat.STRENGTH) / 5);
            case EVASION -> increased += Math.floor(get(Stat.DEXTERITY) / 5);
            case MAXIMUM_ENERGY_SHIELD -> increased += Math.floor(get(Stat.INTELLIGENCE) / 5);
            default -> { }
        }
        return flat * Math.max(0, 1 + increased / 100) * more;
    }
}
