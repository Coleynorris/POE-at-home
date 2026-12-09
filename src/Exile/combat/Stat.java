package Exile.combat;

// Every number a character can have, as in PoE. Skill tree nodes, items and buffs all
// change them through Modifiers (see Stats). Add new ones here as the tree needs them;
// a stat nobody modifies is simply 0 (or its base value).
public enum Stat {
    // Attributes
    STRENGTH,
    DEXTERITY,
    INTELLIGENCE,
    // Modifies all three attributes at once ("+10 to all Attributes").
    ALL_ATTRIBUTES,

    // Life, mana, energy shield
    MAXIMUM_LIFE,
    MAXIMUM_MANA,
    MAXIMUM_ENERGY_SHIELD,
    // Life regenerated per second, flat and in percent of maximum life.
    LIFE_REGENERATION,
    LIFE_REGENERATION_PERCENT,
    // Percent of maximum mana regenerated per second ("increased mana regeneration rate"
    // is an INCREASED modifier of this stat).
    MANA_REGENERATION_PERCENT,
    ENERGY_SHIELD_RECHARGE_RATE,

    // Defences
    ARMOUR,
    EVASION,
    BLOCK_CHANCE,
    SPELL_BLOCK_CHANCE,
    FIRE_RESISTANCE,
    COLD_RESISTANCE,
    LIGHTNING_RESISTANCE,
    CHAOS_RESISTANCE,
    // Highest a resistance can go (75% by default).
    MAXIMUM_FIRE_RESISTANCE,
    MAXIMUM_COLD_RESISTANCE,
    MAXIMUM_LIGHTNING_RESISTANCE,
    MAXIMUM_CHAOS_RESISTANCE,

    // Offence
    ACCURACY,
    PHYSICAL_DAMAGE,
    MELEE_PHYSICAL_DAMAGE,
    FIRE_DAMAGE,
    COLD_DAMAGE,
    LIGHTNING_DAMAGE,
    CHAOS_DAMAGE,
    ELEMENTAL_DAMAGE,
    SPELL_DAMAGE,
    PROJECTILE_DAMAGE,
    AREA_DAMAGE,
    // Percent: 100 = normal speed.
    ATTACK_SPEED,
    CAST_SPEED,
    CRITICAL_STRIKE_CHANCE,
    CRITICAL_STRIKE_MULTIPLIER,
    LIFE_LEECH,
    MANA_LEECH,
    AREA_OF_EFFECT,
    PROJECTILE_SPEED,

    // Utility. Percent: 100 = normal speed.
    MOVEMENT_SPEED,
    FLASK_CHARGES_GAINED,
    FLASK_EFFECT,
    MANA_COST,
    ITEM_RARITY,
    ITEM_QUANTITY
}
