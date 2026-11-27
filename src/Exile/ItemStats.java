package Exile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

// Which of the game's stat ids (T:stats, as item_mods.txt names them) change one of our Stats,
// and how. A stat that is not here is shown in the tooltip but has no effect yet (added damage,
// life on kill, stun, light radius...). Local weapon and armour stats count as global ones for
// now (the item's own maths comes later), as the hand-typed modifiers did before.
public final class ItemStats {

    // One change: the stat, its kind, and what the value is divided by (per minute -> per second).
    private record Effect(Stat stat, Modifier.Type type, int divisor) {
    }

    private static final Map<String, List<Effect>> EFFECTS = new HashMap<>();

    static {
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
        flat("local_energy_shield", Stat.MAXIMUM_ENERGY_SHIELD);
        flat("local_base_physical_damage_reduction_rating", Stat.ARMOUR);
        flat("base_physical_damage_reduction_rating", Stat.ARMOUR);
        flat("local_base_evasion_rating", Stat.EVASION);
        flat("base_evasion_rating", Stat.EVASION);
        increased("local_physical_damage_reduction_rating_+%", Stat.ARMOUR);
        increased("physical_damage_reduction_rating_+%", Stat.ARMOUR);
        increased("local_evasion_rating_+%", Stat.EVASION);
        increased("evasion_rating_+%", Stat.EVASION);
        increased("local_energy_shield_+%", Stat.MAXIMUM_ENERGY_SHIELD);
        increased("maximum_energy_shield_+%", Stat.MAXIMUM_ENERGY_SHIELD);
        increased("energy_shield_+%", Stat.MAXIMUM_ENERGY_SHIELD);
        increased("local_armour_and_evasion_+%", Stat.ARMOUR, Stat.EVASION);
        increased("local_armour_and_energy_shield_+%", Stat.ARMOUR, Stat.MAXIMUM_ENERGY_SHIELD);
        increased("local_evasion_and_energy_shield_+%", Stat.EVASION, Stat.MAXIMUM_ENERGY_SHIELD);
        increased("local_armour_and_evasion_and_energy_shield_+%", Stat.ARMOUR, Stat.EVASION,
                Stat.MAXIMUM_ENERGY_SHIELD);
        flat("base_fire_damage_resistance_%", Stat.FIRE_RESISTANCE);
        flat("base_cold_damage_resistance_%", Stat.COLD_RESISTANCE);
        flat("base_lightning_damage_resistance_%", Stat.LIGHTNING_RESISTANCE);
        flat("base_chaos_damage_resistance_%", Stat.CHAOS_RESISTANCE);
        flat("base_resist_all_elements_%", Stat.FIRE_RESISTANCE, Stat.COLD_RESISTANCE, Stat.LIGHTNING_RESISTANCE);
        flat("fire_and_cold_damage_resistance_%", Stat.FIRE_RESISTANCE, Stat.COLD_RESISTANCE);
        flat("fire_and_lightning_damage_resistance_%", Stat.FIRE_RESISTANCE, Stat.LIGHTNING_RESISTANCE);
        flat("cold_and_lightning_damage_resistance_%", Stat.COLD_RESISTANCE, Stat.LIGHTNING_RESISTANCE);
        increased("base_movement_velocity_+%", Stat.MOVEMENT_SPEED);
        increased("local_attack_speed_+%", Stat.ATTACK_SPEED);
        increased("attack_speed_+%", Stat.ATTACK_SPEED);
        increased("base_cast_speed_+%", Stat.CAST_SPEED);
        increased("cast_speed_+%", Stat.CAST_SPEED);
        flat("local_accuracy_rating", Stat.ACCURACY);
        flat("accuracy_rating", Stat.ACCURACY);
        increased("local_physical_damage_+%", Stat.PHYSICAL_DAMAGE);
        increased("physical_damage_+%", Stat.PHYSICAL_DAMAGE);
        increased("melee_physical_damage_+%", Stat.MELEE_PHYSICAL_DAMAGE);
        increased("fire_damage_+%", Stat.FIRE_DAMAGE);
        increased("cold_damage_+%", Stat.COLD_DAMAGE);
        increased("lightning_damage_+%", Stat.LIGHTNING_DAMAGE);
        increased("chaos_damage_+%", Stat.CHAOS_DAMAGE);
        increased("elemental_damage_+%", Stat.ELEMENTAL_DAMAGE);
        increased("spell_damage_+%", Stat.SPELL_DAMAGE);
        increased("local_critical_strike_chance_+%", Stat.CRITICAL_STRIKE_CHANCE);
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

    public static boolean hasEffect(String statId) {
        return EFFECTS.containsKey(statId);
    }

    // The stat ids that change a Stat, sorted (for the capture notes and the summary).
    public static Set<String> covered() {
        return new TreeSet<>(EFFECTS.keySet());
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
