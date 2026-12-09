package Exile.items;

import Exile.combat.Modifier;
import Exile.combat.Stat;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Which of the game's stat ids (T:stats, as item_mods.txt names them) change one of our Stats,
// and how. A stat that is not here is shown in the tooltip but has no effect yet (life on kill,
// stun, light radius...). The local weapon and armour stats (LOCAL) change only the numbers of
// the item that carries them (Item works them out); they never reach the player's Stats.
public final class ItemStats {

    // One change: the stat, its kind, and what the value is divided by (per minute -> per second).
    private record Effect(Stat stat, Modifier.Type type, int divisor) {
    }

    // The item's own numbers a local stat adds to (T:stats IsLocal true for every one of them).
    public enum Local {
        ADDED_PHYSICAL_MIN, ADDED_PHYSICAL_MAX, PHYSICAL_INCREASED, ATTACK_SPEED_INCREASED, CRITICAL_INCREASED,
        ADDED_FIRE_MIN, ADDED_FIRE_MAX, ADDED_COLD_MIN, ADDED_COLD_MAX, ADDED_LIGHTNING_MIN, ADDED_LIGHTNING_MAX,
        ARMOUR_FLAT, EVASION_FLAT, ENERGY_SHIELD_FLAT, ARMOUR_INCREASED, EVASION_INCREASED, ENERGY_SHIELD_INCREASED
    }

    private static final Map<String, List<Effect>> EFFECTS = new HashMap<>();
    private static final Map<String, List<Local>> LOCAL = new HashMap<>();

    static {
        // T:stats rows 32, 33, 27, 71, 559 (weapon), 47/48, 54/55, 61/62 (added elemental),
        // 364, 363, 136, 118, 121, 137, 736-739 (armour); all IsLocal true.
        local("local_minimum_added_physical_damage", Local.ADDED_PHYSICAL_MIN);
        local("local_maximum_added_physical_damage", Local.ADDED_PHYSICAL_MAX);
        local("local_physical_damage_+%", Local.PHYSICAL_INCREASED);
        local("local_attack_speed_+%", Local.ATTACK_SPEED_INCREASED);
        local("local_critical_strike_chance_+%", Local.CRITICAL_INCREASED);
        local("local_minimum_added_fire_damage", Local.ADDED_FIRE_MIN);
        local("local_maximum_added_fire_damage", Local.ADDED_FIRE_MAX);
        local("local_minimum_added_cold_damage", Local.ADDED_COLD_MIN);
        local("local_maximum_added_cold_damage", Local.ADDED_COLD_MAX);
        local("local_minimum_added_lightning_damage", Local.ADDED_LIGHTNING_MIN);
        local("local_maximum_added_lightning_damage", Local.ADDED_LIGHTNING_MAX);
        local("local_base_physical_damage_reduction_rating", Local.ARMOUR_FLAT);
        local("local_base_evasion_rating", Local.EVASION_FLAT);
        local("local_energy_shield", Local.ENERGY_SHIELD_FLAT);
        local("local_physical_damage_reduction_rating_+%", Local.ARMOUR_INCREASED);
        local("local_evasion_rating_+%", Local.EVASION_INCREASED);
        local("local_energy_shield_+%", Local.ENERGY_SHIELD_INCREASED);
        local("local_armour_and_evasion_+%", Local.ARMOUR_INCREASED, Local.EVASION_INCREASED);
        local("local_armour_and_energy_shield_+%", Local.ARMOUR_INCREASED, Local.ENERGY_SHIELD_INCREASED);
        local("local_evasion_and_energy_shield_+%", Local.EVASION_INCREASED, Local.ENERGY_SHIELD_INCREASED);
        local("local_armour_and_evasion_and_energy_shield_+%", Local.ARMOUR_INCREASED, Local.EVASION_INCREASED,
                Local.ENERGY_SHIELD_INCREASED);

        flat("additional_strength", Stat.STRENGTH);
        flat("additional_dexterity", Stat.DEXTERITY);
        flat("additional_intelligence", Stat.INTELLIGENCE);
        flat("additional_all_attributes", Stat.ALL_ATTRIBUTES);
        flat("additional_strength_and_dexterity", Stat.STRENGTH, Stat.DEXTERITY);
        flat("additional_strength_and_intelligence", Stat.STRENGTH, Stat.INTELLIGENCE);
        flat("additional_dexterity_and_intelligence", Stat.DEXTERITY, Stat.INTELLIGENCE);
        flat("base_maximum_life", Stat.MAXIMUM_LIFE);
        flat("base_maximum_mana", Stat.MAXIMUM_MANA);
        flat("base_maximum_energy_shield", Stat.MAXIMUM_ENERGY_SHIELD);
        flat("base_physical_damage_reduction_rating", Stat.ARMOUR);
        flat("base_evasion_rating", Stat.EVASION);
        increased("physical_damage_reduction_rating_+%", Stat.ARMOUR);
        increased("evasion_rating_+%", Stat.EVASION);
        increased("maximum_energy_shield_+%", Stat.MAXIMUM_ENERGY_SHIELD);
        increased("energy_shield_+%", Stat.MAXIMUM_ENERGY_SHIELD);
        flat("base_fire_damage_resistance_%", Stat.FIRE_RESISTANCE);
        flat("base_cold_damage_resistance_%", Stat.COLD_RESISTANCE);
        flat("base_lightning_damage_resistance_%", Stat.LIGHTNING_RESISTANCE);
        flat("base_chaos_damage_resistance_%", Stat.CHAOS_RESISTANCE);
        flat("base_resist_all_elements_%", Stat.FIRE_RESISTANCE, Stat.COLD_RESISTANCE, Stat.LIGHTNING_RESISTANCE);
        flat("fire_and_cold_damage_resistance_%", Stat.FIRE_RESISTANCE, Stat.COLD_RESISTANCE);
        flat("fire_and_lightning_damage_resistance_%", Stat.FIRE_RESISTANCE, Stat.LIGHTNING_RESISTANCE);
        flat("cold_and_lightning_damage_resistance_%", Stat.COLD_RESISTANCE, Stat.LIGHTNING_RESISTANCE);
        increased("base_movement_velocity_+%", Stat.MOVEMENT_SPEED);
        increased("attack_speed_+%", Stat.ATTACK_SPEED);
        increased("base_cast_speed_+%", Stat.CAST_SPEED);
        increased("cast_speed_+%", Stat.CAST_SPEED);
        flat("local_accuracy_rating", Stat.ACCURACY);
        flat("accuracy_rating", Stat.ACCURACY);
        increased("physical_damage_+%", Stat.PHYSICAL_DAMAGE);
        increased("melee_physical_damage_+%", Stat.MELEE_PHYSICAL_DAMAGE);
        increased("fire_damage_+%", Stat.FIRE_DAMAGE);
        increased("cold_damage_+%", Stat.COLD_DAMAGE);
        increased("lightning_damage_+%", Stat.LIGHTNING_DAMAGE);
        increased("chaos_damage_+%", Stat.CHAOS_DAMAGE);
        increased("elemental_damage_+%", Stat.ELEMENTAL_DAMAGE);
        increased("spell_damage_+%", Stat.SPELL_DAMAGE);
        increased("critical_strike_chance_+%", Stat.CRITICAL_STRIKE_CHANCE);
        flat("base_critical_strike_multiplier_+", Stat.CRITICAL_STRIKE_MULTIPLIER);
        put("base_life_regeneration_rate_per_minute", Stat.LIFE_REGENERATION, Modifier.Type.FLAT, 60);
        increased("base_mana_regeneration_rate_+%", Stat.MANA_REGENERATION_PERCENT);
        increased("mana_regeneration_rate_+%", Stat.MANA_REGENERATION_PERCENT);
        increased("energy_shield_recharge_rate_+%", Stat.ENERGY_SHIELD_RECHARGE_RATE);
        put("local_life_leech_from_physical_damage_permyriad", Stat.LIFE_LEECH, Modifier.Type.FLAT, 100);
        put("life_leech_from_physical_attack_damage_permyriad", Stat.LIFE_LEECH, Modifier.Type.FLAT, 100);
        put("local_mana_leech_from_physical_damage_permyriad", Stat.MANA_LEECH, Modifier.Type.FLAT, 100);
        put("mana_leech_from_physical_attack_damage_permyriad", Stat.MANA_LEECH, Modifier.Type.FLAT, 100);
        increased("projectile_speed_+%", Stat.PROJECTILE_SPEED);
        increased("base_projectile_speed_+%", Stat.PROJECTILE_SPEED);
        increased("base_item_found_rarity_+%", Stat.ITEM_RARITY);
        increased("base_item_found_quantity_+%", Stat.ITEM_QUANTITY);
        increased("flask_charges_gained_+%", Stat.FLASK_CHARGES_GAINED);
        increased("beneficial_flask_charges_gained_+%", Stat.FLASK_CHARGES_GAINED);
    }

    private ItemStats() {
    }

    // The modifiers a rolled value of this stat gives (none for a text-only stat).
    public static List<Modifier> effects(String statId, int value, String source) {
        List<Modifier> list = new ArrayList<>();
        for (Effect effect : EFFECTS.getOrDefault(statId, List.of())) {
            list.add(new Modifier(effect.stat, effect.type, value / (double) effect.divisor, source));
        }
        return list;
    }

    // True for a stat that changes the player's Stats or the item's own numbers.
    public static boolean hasEffect(String statId) {
        return EFFECTS.containsKey(statId) || LOCAL.containsKey(statId);
    }

    // The item numbers a local stat changes (none for any other stat).
    public static List<Local> localEffects(String statId) {
        return LOCAL.getOrDefault(statId, List.of());
    }

    public static boolean isItemLocal(String statId) {
        return LOCAL.containsKey(statId);
    }

    // The stat ids that change a Stat or the item, sorted (for the capture notes and the summary).
    public static Set<String> covered() {
        Set<String> all = new TreeSet<>(EFFECTS.keySet());
        all.addAll(LOCAL.keySet());
        return all;
    }

    // The local stats the item maths covers, sorted.
    public static Set<String> localCovered() {
        return new TreeSet<>(LOCAL.keySet());
    }

    private static void local(String id, Local... effects) {
        LOCAL.put(id, List.of(effects));
    }

    private static void flat(String id, Stat... stats) {
        for (Stat stat : stats) {
            put(id, stat, Modifier.Type.FLAT, 1);
        }
    }

    private static void increased(String id, Stat... stats) {
        for (Stat stat : stats) {
            put(id, stat, Modifier.Type.INCREASED, 1);
        }
    }

    private static void put(String id, Stat stat, Modifier.Type type, int divisor) {
        EFFECTS.computeIfAbsent(id, k -> new ArrayList<>()).add(new Effect(stat, type, divisor));
    }
}
