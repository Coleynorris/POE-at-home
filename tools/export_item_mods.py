"""Writes resources/item_mods.txt and resources/item_words.txt: the item prefixes and suffixes of PoE 1
that an item of level 13 or less can roll, the full tags of every base of resources/item_bases.txt, and
the words of rare item names, from the tables dumped by poe_data_tools
(C:/Projects/poe-extract/out/tables/data) and the item metadata files extracted to
C:/Projects/poe-extract/out/raw/metadata/items.

    python -X utf8 tools/export_item_mods.py [<tables dir>] [<metadata dir>]

Run from the repo root, after tools/export_item_bases.py. Reads Mods, BaseItemTypes and Words, and
the Metadata/Items/... .it files the bases inherit from (their "tag =" lines). The metadata files
come from the game with:
    poe_data_tools.exe -p 1 --steam "<install>" extract C:/Projects/poe-extract/out/raw
        "metadata/items/item.it" "metadata/items/equipment.it" "metadata/items/**/abstract*.it"
Prints the counts and the stats that have no line template.
"""
import json
import os
import sys

TABLES = 'C:/Projects/poe-extract/out/tables/data'
METADATA = 'C:/Projects/poe-extract/out/raw'
BASES = 'resources/item_bases.txt'
MODS_OUT = 'resources/item_mods.txt'
WORDS_OUT = 'resources/item_words.txt'
HIGHEST_LEVEL = 13
WORD_LISTS = ['ITEM_PREFIX', 'ITEM_SUFFIX']

# Tooltip line of each stat (or group of stats shown on one line), as the game's stat
# descriptions (Metadata/StatDescriptions/stat_descriptions.txt) word them. {0}, {1}... are the
# values of the stats in the order of the key; {0/60} is the value divided by 60. Several lines
# are joined by "|". A key of several stats is used when the mod has all of them; the rest go one
# by one. Keep every key and text in single quotes with no quote inside (the game's capture
# scenarios read this table too).
TEMPLATES = {
    # Attributes
    ('additional_strength',): '+{0} to Strength',
    ('additional_dexterity',): '+{0} to Dexterity',
    ('additional_intelligence',): '+{0} to Intelligence',
    ('additional_all_attributes',): '+{0} to all Attributes',
    ('additional_strength_and_dexterity',): '+{0} to Strength and Dexterity',
    ('additional_strength_and_intelligence',): '+{0} to Strength and Intelligence',
    ('additional_dexterity_and_intelligence',): '+{0} to Dexterity and Intelligence',
    # Life, mana, energy shield
    ('base_maximum_life',): '+{0} to maximum Life',
    ('base_maximum_mana',): '+{0} to maximum Mana',
    ('base_maximum_energy_shield',): '+{0} to maximum Energy Shield',
    ('base_life_regeneration_rate_per_minute',): 'Regenerate {0/60} Life per second',
    ('base_mana_regeneration_rate_+%',): '{0}% increased Mana Regeneration Rate',
    ('mana_regeneration_rate_+%',): '{0}% increased Mana Regeneration Rate',
    ('base_life_gained_on_enemy_death',): 'Gain {0} Life per Enemy Killed',
    ('base_mana_gained_on_enemy_death',): 'Gain {0} Mana per Enemy Killed',
    ('life_gained_on_enemy_death',): 'Gain {0} Life per Enemy Killed',
    ('mana_gained_on_enemy_death',): 'Gain {0} Mana per Enemy Killed',
    ('life_gain_per_target',): 'Gain {0} Life per Enemy Hit with Attacks',
    ('base_life_gain_per_target',): 'Gain {0} Life per Enemy Hit with Attacks',
    ('mana_gain_per_target',): 'Gain {0} Mana per Enemy Hit with Attacks',
    ('energy_shield_recharge_rate_+%',): '{0}% increased Energy Shield Recharge Rate',
    # Local defences (the item's own armour, evasion and energy shield)
    ('local_base_physical_damage_reduction_rating',): '+{0} to Armour',
    ('local_base_evasion_rating',): '+{0} to Evasion Rating',
    ('local_energy_shield',): '+{0} to maximum Energy Shield',
    ('local_physical_damage_reduction_rating_+%',): '{0}% increased Armour',
    ('local_evasion_rating_+%',): '{0}% increased Evasion Rating',
    ('local_energy_shield_+%',): '{0}% increased Energy Shield',
    ('local_armour_and_evasion_+%',): '{0}% increased Armour and Evasion',
    ('local_armour_and_energy_shield_+%',): '{0}% increased Armour and Energy Shield',
    ('local_evasion_and_energy_shield_+%',): '{0}% increased Evasion and Energy Shield',
    ('local_armour_and_evasion_and_energy_shield_+%',): '{0}% increased Armour, Evasion and Energy Shield',
    ('local_physical_damage_reduction_rating_+%', 'local_evasion_rating_+%'): '{0}% increased Armour and Evasion',
    ('local_physical_damage_reduction_rating_+%', 'local_energy_shield_+%'): '{0}% increased Armour and Energy Shield',
    ('local_evasion_rating_+%', 'local_energy_shield_+%'): '{0}% increased Evasion and Energy Shield',
    ('local_base_physical_damage_reduction_rating', 'local_base_evasion_rating'):
        '+{0} to Armour|+{1} to Evasion Rating',
    ('local_base_physical_damage_reduction_rating', 'local_energy_shield'):
        '+{0} to Armour|+{1} to maximum Energy Shield',
    ('local_base_evasion_rating', 'local_energy_shield'): '+{0} to Evasion Rating|+{1} to maximum Energy Shield',
    ('local_block_chance_+%',): '{0}% increased Chance to Block',
    ('local_additional_block_chance_%',): '+{0}% Chance to Block',
    # Global defences (jewellery)
    ('base_physical_damage_reduction_rating',): '+{0} to Armour',
    ('base_evasion_rating',): '+{0} to Evasion Rating',
    ('evasion_rating_+%',): '{0}% increased Evasion Rating',
    ('physical_damage_reduction_rating_+%',): '{0}% increased Armour',
    ('energy_shield_+%',): '{0}% increased maximum Energy Shield',
    ('maximum_energy_shield_+%',): '{0}% increased maximum Energy Shield',
    ('stun_threshold_reduction_+%',): '{0}% reduced Enemy Stun Threshold',
    ('base_stun_recovery_+%',): '{0}% increased Stun and Block Recovery',
    ('base_stun_threshold_reduction_+%',): '{0}% reduced Enemy Stun Threshold',
    ('stun_duration_+%',): '{0}% increased Stun Duration on Enemies',
    ('base_stun_duration_+%',): '{0}% increased Stun Duration on Enemies',
    # Resistances
    ('base_fire_damage_resistance_%',): '+{0}% to Fire Resistance',
    ('base_cold_damage_resistance_%',): '+{0}% to Cold Resistance',
    ('base_lightning_damage_resistance_%',): '+{0}% to Lightning Resistance',
    ('base_chaos_damage_resistance_%',): '+{0}% to Chaos Resistance',
    ('base_resist_all_elements_%',): '+{0}% to all Elemental Resistances',
    ('fire_and_cold_damage_resistance_%',): '+{0}% to Fire and Cold Resistances',
    ('fire_and_lightning_damage_resistance_%',): '+{0}% to Fire and Lightning Resistances',
    ('cold_and_lightning_damage_resistance_%',): '+{0}% to Cold and Lightning Resistances',
    # Speed
    ('base_movement_velocity_+%',): '{0}% increased Movement Speed',
    ('local_attack_speed_+%',): '{0}% increased Attack Speed',
    ('attack_speed_+%',): '{0}% increased Attack Speed',
    ('base_cast_speed_+%',): '{0}% increased Cast Speed',
    ('cast_speed_+%',): '{0}% increased Cast Speed',
    ('local_accuracy_rating',): '+{0} to Accuracy Rating',
    ('accuracy_rating',): '+{0} to Accuracy Rating',
    ('local_accuracy_rating_+%',): '{0}% increased Accuracy Rating',
    # Weapon damage
    ('local_physical_damage_+%',): '{0}% increased Physical Damage',
    ('local_minimum_added_physical_damage', 'local_maximum_added_physical_damage'):
        'Adds {0} to {1} Physical Damage',
    ('local_minimum_added_fire_damage', 'local_maximum_added_fire_damage'): 'Adds {0} to {1} Fire Damage',
    ('local_minimum_added_cold_damage', 'local_maximum_added_cold_damage'): 'Adds {0} to {1} Cold Damage',
    ('local_minimum_added_lightning_damage', 'local_maximum_added_lightning_damage'):
        'Adds {0} to {1} Lightning Damage',
    ('local_minimum_added_chaos_damage', 'local_maximum_added_chaos_damage'): 'Adds {0} to {1} Chaos Damage',
    ('attack_minimum_added_physical_damage', 'attack_maximum_added_physical_damage'):
        'Adds {0} to {1} Physical Damage to Attacks',
    ('attack_minimum_added_fire_damage', 'attack_maximum_added_fire_damage'): 'Adds {0} to {1} Fire Damage to Attacks',
    ('attack_minimum_added_cold_damage', 'attack_maximum_added_cold_damage'): 'Adds {0} to {1} Cold Damage to Attacks',
    ('attack_minimum_added_lightning_damage', 'attack_maximum_added_lightning_damage'):
        'Adds {0} to {1} Lightning Damage to Attacks',
    ('attack_minimum_added_chaos_damage', 'attack_maximum_added_chaos_damage'):
        'Adds {0} to {1} Chaos Damage to Attacks',
    ('spell_minimum_added_fire_damage', 'spell_maximum_added_fire_damage'): 'Adds {0} to {1} Fire Damage to Spells',
    ('spell_minimum_added_cold_damage', 'spell_maximum_added_cold_damage'): 'Adds {0} to {1} Cold Damage to Spells',
    ('spell_minimum_added_lightning_damage', 'spell_maximum_added_lightning_damage'):
        'Adds {0} to {1} Lightning Damage to Spells',
    ('spell_minimum_added_physical_damage', 'spell_maximum_added_physical_damage'):
        'Adds {0} to {1} Physical Damage to Spells',
    ('spell_minimum_added_chaos_damage', 'spell_maximum_added_chaos_damage'):
        'Adds {0} to {1} Chaos Damage to Spells',
    ('local_critical_strike_chance_+%',): '{0}% increased Critical Strike Chance',
    ('critical_strike_chance_+%',): '{0}% increased Global Critical Strike Chance',
    ('base_critical_strike_multiplier_+',): '+{0}% to Global Critical Strike Multiplier',
    ('spell_critical_strike_chance_+%',): '{0}% increased Critical Strike Chance for Spells',
    ('local_life_leech_from_physical_damage_permyriad',): '{0/100}% of Physical Attack Damage Leeched as Life',
    ('local_mana_leech_from_physical_damage_permyriad',): '{0/100}% of Physical Attack Damage Leeched as Mana',
    ('life_leech_from_physical_attack_damage_permyriad',): '{0/100}% of Physical Attack Damage Leeched as Life',
    ('mana_leech_from_physical_attack_damage_permyriad',): '{0/100}% of Physical Attack Damage Leeched as Mana',
    ('local_weapon_range_+',): '+{0/10} metres to Weapon Range',
    ('local_light_radius_+%',): '{0}% increased Light Radius',
    ('local_accuracy_rating', 'local_light_radius_+%'): '+{0} to Accuracy Rating|{1}% increased Light Radius',
    ('accuracy_rating', 'light_radius_+%'): '+{0} to Accuracy Rating|{1}% increased Light Radius',
    ('local_minimum_added_physical_damage', 'local_maximum_added_physical_damage', 'local_accuracy_rating'):
        'Adds {0} to {1} Physical Damage|+{2} to Accuracy Rating',
    ('local_physical_damage_+%', 'local_accuracy_rating'): '{0}% increased Physical Damage|+{1} to Accuracy Rating',
    # Damage
    ('physical_damage_+%',): '{0}% increased Global Physical Damage',
    ('fire_damage_+%',): '{0}% increased Fire Damage',
    ('cold_damage_+%',): '{0}% increased Cold Damage',
    ('lightning_damage_+%',): '{0}% increased Lightning Damage',
    ('chaos_damage_+%',): '{0}% increased Chaos Damage',
    ('elemental_damage_+%',): '{0}% increased Elemental Damage',
    ('spell_damage_+%',): '{0}% increased Spell Damage',
    ('weapon_elemental_damage_+%',): '{0}% increased Elemental Damage with Attack Skills',
    ('base_spell_damage_+%',): '{0}% increased Spell Damage',
    ('spell_damage_+%', 'base_maximum_mana'): '{0}% increased Spell Damage|+{1} to maximum Mana',
    ('local_spell_damage_+%',): '{0}% increased Spell Damage',
    ('projectile_speed_+%',): '{0}% increased Projectile Speed',
    ('base_projectile_speed_+%',): '{0}% increased Projectile Speed',
    ('base_number_of_arrows',): 'Bow Attacks fire {0} additional Arrows',
    ('melee_physical_damage_+%',): '{0}% increased Melee Physical Damage',
    # Flasks, rarity, light radius, other
    ('base_item_found_rarity_+%',): '{0}% increased Rarity of Items found',
    ('base_item_found_quantity_+%',): '{0}% increased Quantity of Items found',
    ('light_radius_+%',): '{0}% increased Light Radius',
    ('local_item_stat_requirements_+%',): '{0}% reduced Attribute Requirements',
    ('local_attribute_requirements_+%',): '{0}% reduced Attribute Requirements',
    ('base_reduce_enemy_fire_resistance_%',): 'Damage Penetrates {0}% Fire Resistance',
    ('base_reduce_enemy_cold_resistance_%',): 'Damage Penetrates {0}% Cold Resistance',
    ('base_reduce_enemy_lightning_resistance_%',): 'Damage Penetrates {0}% Lightning Resistance',
    ('physical_damage_taken_on_minion_death',): '{0} Physical Damage taken on Minion Death',
    ('physical_attack_damage_taken_+',): '{0} Physical Damage taken from Attack Hits',
    ('base_physical_damage_taken_from_attacks',): '-{0} Physical Damage taken from Attack Hits',
    ('attack_damage_taken_+',): '{0} Physical Damage taken from Attack Hits',
    ('physical_attack_damage_taken_+_from_attacks',): '-{0} Physical Damage taken from Attack Hits',
    ('flask_charges_gained_+%',): '{0}% increased Flask Charges gained',
    ('flask_life_recovery_rate_+%',): '{0}% increased Flask Life Recovery rate',
    ('flask_mana_recovery_rate_+%',): '{0}% increased Flask Mana Recovery rate',
    ('beneficial_flask_charges_gained_+%',): '{0}% increased Flask Charges gained',
    ('base_avoid_ignite_%',): '{0}% chance to Avoid being Ignited',
    ('base_avoid_freeze_%',): '{0}% chance to Avoid being Frozen',
    ('base_avoid_shock_%',): '{0}% chance to Avoid being Shocked',
    ('base_avoid_chill_%',): '{0}% chance to Avoid being Chilled',
    ('base_avoid_stun_%',): '{0}% chance to Avoid being Stunned',
    ('ignite_duration_+%',): '{0}% increased Ignite Duration on Enemies',
    ('freeze_duration_+%',): '{0}% increased Freeze Duration on Enemies',
    ('shock_duration_+%',): '{0}% increased Shock Duration on Enemies',
    ('chill_duration_+%',): '{0}% increased Chill Duration on Enemies',
    ('base_chance_to_ignite_%',): '{0}% chance to Ignite',
    ('base_chance_to_freeze_%',): '{0}% chance to Freeze',
    ('base_chance_to_shock_%',): '{0}% chance to Shock',
    ('local_minion_gem_level_+',): '+{0} to Level of all Minion Skill Gems',
    ('minion_damage_+%',): 'Minions deal {0}% increased Damage',
    ('minion_maximum_life_+%',): 'Minions have {0}% increased maximum Life',
    ('minion_movement_speed_+%',): 'Minions have {0}% increased Movement Speed',
    ('local_socketed_gem_level_+',): '+{0} to Level of Socketed Gems',
    ('thorns_minimum_base_physical_damage', 'thorns_maximum_base_physical_damage'):
        'Reflects {0} to {1} Physical Thorns damage',
    ('base_physical_damage_taken_on_block', ): '{0} Physical Damage taken on Block',
    # The stats below are worded as the game's stat_descriptions.txt has them (the positive line);
    # a negative value turns "increased" into "reduced" and "+" into "-" when shown.
    ('physical_damage_to_return_to_melee_attacker', 'dummy_stat_display_nothing'):
        'Reflects {0} Physical Damage to Melee Attackers',
    ('physical_damage_to_return_to_melee_attacker',): 'Reflects {0} Physical Damage to Melee Attackers',
    ('accuracy_rating_+%',): '{0}% increased Global Accuracy Rating',
    ('attack_damage_+%',): '{0}% increased Attack Damage',
    ('damage_+%',): '{0}% increased Damage',
    ('fire_dot_multiplier_+',): '+{0}% to Fire Damage over Time Multiplier',
    ('cold_dot_multiplier_+',): '+{0}% to Cold Damage over Time Multiplier',
    ('chaos_dot_multiplier_+',): '+{0}% to Chaos Damage over Time Multiplier',
    ('physical_dot_multiplier_+',): '+{0}% to Physical Damage over Time Multiplier',
    ('bow_critical_strike_chance_+%',): '{0}% increased Critical Strike Chance with Bows',
    ('bow_critical_strike_multiplier_+',): '+{0}% to Critical Strike Multiplier with Bows',
    ('base_mana_regeneration_rate_per_minute',): 'Regenerate {0/60} Mana per second',
    ('spell_skill_gem_level_+',): '+{0} to Level of all Spell Skill Gems',
    ('fire_spell_skill_gem_level_+',): '+{0} to Level of all Fire Spell Skill Gems',
    ('cold_spell_skill_gem_level_+',): '+{0} to Level of all Cold Spell Skill Gems',
    ('lightning_spell_skill_gem_level_+',): '+{0} to Level of all Lightning Spell Skill Gems',
    ('chaos_spell_skill_gem_level_+',): '+{0} to Level of all Chaos Spell Skill Gems',
    ('physical_spell_skill_gem_level_+',): '+{0} to Level of all Physical Spell Skill Gems',
    ('base_life_leech_from_fire_damage_permyriad',): '{0/100}% of Fire Damage Leeched as Life',
    ('base_life_leech_from_cold_damage_permyriad',): '{0/100}% of Cold Damage Leeched as Life',
    ('base_life_leech_from_lightning_damage_permyriad',): '{0/100}% of Lightning Damage Leeched as Life',
    ('chance_to_gain_power_charge_on_killing_frozen_enemy_%',):
        '{0}% chance to gain a Power Charge on Killing a Frozen Enemy',
    ('base_cannot_be_frozen',): 'Cannot be Frozen',
    ('base_avoid_poison_%',): '{0}% chance to Avoid being Poisoned',
    ('base_avoid_bleed_%',): '{0}% chance to Avoid Bleeding',
    ('base_skill_area_of_effect_+%',): '{0}% increased Area of Effect',
    ('cold_damage_%_to_add_as_chaos',): 'Gain {0}% of Cold Damage as Extra Chaos Damage',
    ('fire_damage_%_to_add_as_chaos',): 'Gain {0}% of Fire Damage as Extra Chaos Damage',
    ('lightning_damage_%_to_add_as_chaos',): 'Gain {0}% of Lightning Damage as Extra Chaos Damage',
    ('physical_damage_%_to_add_as_chaos',): 'Gain {0}% of Physical Damage as Extra Chaos Damage',
    ('non_chaos_damage_to_add_as_chaos_damage_%',): 'Gain {0}% of Non-Chaos Damage as extra Chaos Damage',
    ('chaos_damage_taken_over_time_+%',): '{0}% increased Chaos Damage taken over time',
    ('base_physical_damage_%_to_convert_to_fire',): '{0}% of Physical Damage Converted to Fire Damage',
    ('base_physical_damage_%_to_convert_to_cold',): '{0}% of Physical Damage Converted to Cold Damage',
    ('base_physical_damage_%_to_convert_to_lightning',): '{0}% of Physical Damage Converted to Lightning Damage',
    ('attack_lightning_damage_%_to_convert_to_chaos',):
        '{0}% of Lightning Damage with Attack Skills Converted to Chaos Damage',
    ('charges_gained_+%',): '{0}% increased Flask Charges gained',
    ('flask_charges_used_+%',): '{0}% increased Flask Charges used',
    ('flask_duration_+%',): '{0}% increased Flask Effect Duration',
    ('additional_block_chance_against_projectiles_%',): '+{0}% chance to Block Projectile Attack Damage',
    ('curse_on_hit_level_10_vulnerability_%',): '{0}% chance to Curse Enemies with Vulnerability on Hit',
    ('base_energy_shield_regeneration_rate_per_minute_%',): 'Regenerate {0/60}% of Energy Shield per second',
    ('chill_enemy_when_hit_duration_ms',): 'Chill Enemy for {0/1000} seconds when Hit, reducing their Action Speed by 30%',
    ('base_poison_duration_+%',): '{0}% increased Poison Duration',
    ('base_poison_damage_+%',): '{0}% increased Damage with Poison',
    ('damage_+%_during_flask_effect',): '{0}% increased Damage during any Flask Effect',
    ('apply_covered_in_ash_to_attacker_when_hit_%',): '{0}% chance to cover Enemies in Ash when they Hit you',
    ('arctic_armour_mana_reservation_efficiency_+%',): 'Arctic Armour has {0}% increased Mana Reservation Efficiency',
    ('arctic_armour_mana_reservation_efficiency_-2%_per_1',):
        'Arctic Armour has {0}% reduced Mana Reservation Efficiency (x2)',
    ('armour_increased_by_overcapped_fire_resistance',): 'Armour is increased by Overcapped Fire Resistance',
    ('evasion_rating_increased_by_overcapped_cold_resistance',): 'Evasion Rating is increased by Overcapped Cold Resistance',
    ('critical_strike_chance_increased_by_overcapped_lightning_resistance',):
        'Critical Strike Chance is increased by Overcapped Lightning Resistance',
    ('attack_speed_+%_per_25_dex',): '{0}% increased Attack Speed per 25 Dexterity',
    ('base_minion_duration_+%',): '{0}% increased Minion Duration',
    ('blind_chilled_enemies_on_hit_%',): '{0}% chance to Blind Chilled Enemies on Hit',
    ('chaos_damage_does_not_bypass_energy_shield_while_not_low_life',):
        'Chaos Damage taken does not bypass Energy Shield while not on Low Life',
    ('critical_strike_chance_+%_vs_shocked_enemies',): '{0}% increased Critical Strike Chance against Shocked Enemies',
    ('damage_+%_with_bow_skills',): '{0}% increased Damage with Bow Skills',
    ('damage_+%_vs_chilled_enemies',): '{0}% increased Damage with Hits against Chilled Enemies',
    ('elemental_damage_with_attack_skills_+%',): '{0}% increased Elemental Damage with Attack Skills',
    ('local_socketed_bow_gem_level_+',): '+{0} to Level of Socketed Bow Gems',
    ('local_socketed_chaos_gem_level_+',): '+{0} to Level of Socketed Chaos Gems',
    ('local_socketed_cold_gem_level_+',): '+{0} to Level of Socketed Cold Gems',
    ('local_socketed_fire_gem_level_+',): '+{0} to Level of Socketed Fire Gems',
    ('local_socketed_lightning_gem_level_+',): '+{0} to Level of Socketed Lightning Gems',
    ('local_socketed_melee_gem_level_+',): '+{0} to Level of Socketed Melee Gems',
    ('local_socketed_minion_gem_level_+',): '+{0} to Level of Socketed Minion Gems',
    ('local_socketed_spell_gem_level_+',): '+{0} to Level of Socketed Spell Gems',
    ('local_socketed_support_gem_level_+',): '+{0} to Level of Socketed Support Gems',
    ('local_socketed_trap_gem_level_+',): '+{0} to Level of Socketed Trap Gems',
    ('local_socketed_support_gem_quality_+',): '+{0}% to Quality of Socketed Support Gems',
    ('local_can_socket_gems_ignoring_colour',): 'Gems Socketed always have the Quality bonus from Socket Colour',
    ('local_display_grants_level_X_envy',): 'Grants Level {0} Envy Skill',
    ('local_always_hit',): 'Hits cannot be Evaded',
    ('local_life_gain_per_target',): 'Grants {0} Life per Enemy Hit',
    ('local_chance_to_bleed_on_hit_%',): '{0}% chance to cause Bleeding on Hit',
    ('local_chance_to_bleed_on_hit_25%',): '25% chance to cause Bleeding on Hit',
    ('local_poison_on_hit_%',): '{0}% chance to Poison on Hit',
    ('local_fire_penetration_%',): 'Attacks with this Weapon Penetrate {0}% Fire Resistance',
    ('local_cold_penetration_%',): 'Attacks with this Weapon Penetrate {0}% Cold Resistance',
    ('local_lightning_penetration_%',): 'Attacks with this Weapon Penetrate {0}% Lightning Resistance',
    ('local_ward',): '+{0} to Ward',
    ('local_ward_+%',): '{0}% increased Ward',
    ('maximum_life_+%',): '{0}% increased maximum Life',
    ('maximum_mana_+%',): '{0}% increased maximum Mana',
    ('maximum_life_%_to_convert_to_maximum_energy_shield',): '{0}% of Maximum Life Converted to Energy Shield',
    ('life_degeneration_per_minute_not_in_grace',): 'Lose {0/60} Life per second',
    ('life_gain_on_ignited_enemy_hit',): 'Gain {0} Life for each Ignited Enemy hit with Attacks',
    ('life_gained_on_block',): '{0} Life gained when you Block',
    ('life_leech_speed_+%',): '{0}% increased total Recovery per second from Life Leech',
    ('life_regeneration_rate_per_minute_%',): 'Regenerate {0/60}% of Life per second',
    ('skill_mana_cost_+',): '+{0} to Total Mana Cost of Skills',
    ('mana_reservation_efficiency_-2%_per_1',): '{0}% reduced Mana Reservation Efficiency of Skills (x2)',
    ('trap_damage_+%',): '{0}% increased Trap Damage',
    ('trap_duration_+%',): '{0}% increased Trap Duration',
    ('trap_throwing_speed_+%',): '{0}% increased Trap Throwing Speed',
    ('trap_skill_area_of_effect_+%',): 'Skills used by Traps have {0}% increased Area of Effect',
    ('placing_traps_cooldown_recovery_+%',): '{0}% increased Cooldown Recovery Rate for throwing Traps',
    ('physical_damage_taken_%_as_fire',): '{0}% of Physical Damage from Hits taken as Fire Damage',
    ('physical_damage_taken_%_as_cold',): '{0}% of Physical Damage from Hits taken as Cold Damage',
    ('physical_damage_taken_%_as_lightning',): '{0}% of Physical Damage from Hits taken as Lightning Damage',
    ('physical_damage_reduction_rating_%_while_not_moving',): '{0}% increased Armour while stationary',
    ('item_rarity_+%_while_using_flask',): '{0}% increased Rarity of Items found during any Flask Effect',
    ('global_defences_+%',): '{0}% increased Global Defences',
    ('stun_threshold_+%',): '{0}% increased Stun Threshold',
    ('resist_all_%',): '+{0}% to all Resistances',
    ('reflect_shocks',): 'Shocks you cause are reflected back to you',
    ('permanently_intimidate_enemy_on_block',): 'Permanently Intimidate Enemies on Block',
    ('no_extra_bleed_damage_while_moving',): 'Moving while Bleeding does not cause you to take extra Damage',
    ('minion_accuracy_rating',): 'Minions have +{0} to Accuracy Rating',
    ('minion_attack_and_cast_speed_+%',): 'Minions have {0}% increased Attack and Cast Speed',
    ('minion_attack_speed_+%',): 'Minions have {0}% increased Attack Speed',
    ('minion_cast_speed_+%',): 'Minions have {0}% increased Cast Speed',
    ('minion_critical_strike_chance_+%',): 'Minions have {0}% increased Critical Strike Chance',
    ('minion_critical_strike_multiplier_+',): 'Minions have +{0}% to Critical Strike Multiplier',
    ('minion_elemental_resistance_%',): 'Minions have +{0}% to all Elemental Resistances',
    ('minions_chance_to_poison_on_hit_%',): 'Minions have {0}% chance to Poison Enemies on Hit',
    ('global_minimum_added_fire_damage_vs_burning_enemies', 'global_maximum_added_fire_damage_vs_burning_enemies'):
        'Adds {0} to {1} Fire Damage against Burning Enemies',
    ('minimum_added_lightning_damage_per_shocked_enemy_killed_recently',
     'maximum_added_lightning_damage_per_shocked_enemy_killed_recently'):
        'Adds {0} to {1} Lightning Damage for each Shocked Enemy you have Killed Recently',
    ('spell_minimum_added_cold_damage_per_power_charge', 'spell_maximum_added_cold_damage_per_power_charge'):
        'Adds {0} to {1} Cold Damage to Spells per Power Charge',
    ('from_self_minimum_added_attack_physical_damage_taken', 'from_self_maximum_added_attack_physical_damage_taken'):
        'Adds {0} to {1} Physical Damage to Attacks against you',
    ('from_self_minimum_added_attack_fire_damage_taken', 'from_self_maximum_added_attack_fire_damage_taken'):
        'Adds {0} to {1} Fire Damage to Attacks against you',
    ('from_self_minimum_added_attack_cold_damage_taken', 'from_self_maximum_added_attack_cold_damage_taken'):
        'Adds {0} to {1} Cold Damage to Attacks against you',
    ('from_self_minimum_added_attack_lightning_damage_taken', 'from_self_maximum_added_attack_lightning_damage_taken'):
        'Adds {0} to {1} Lightning Damage to Attacks against you',
    ('enchantment_boots_movement_speed_+%_when_not_hit_for_4_seconds',):
        '{0}% increased Movement Speed if you have not been Hit Recently',
    ('old_do_not_use_life_leech_from_physical_damage_%',): '{0}% of Physical Attack Damage Leeched as Life',
    ('old_do_not_use_mana_leech_from_physical_damage_%',): '{0}% of Physical Attack Damage Leeched as Mana',
    ('fishing_line_strength_+%',): '{0}% increased Fishing Line Strength',
    ('fishing_pool_consumption_+%',): '{0}% increased Fishing Pool Consumption',
    ('fishing_range_+%',): '{0}% increased Fishing Range',
    ('fish_quantity_+%',): '{0}% increased Quantity of Fish Caught',
    ('fish_rarity_+%',): '{0}% increased Rarity of Fish Caught',
    ('fishing_lure_type',): 'Fishing lure type {0}',
    ('fishing_hook_type',): 'Fishing hook type {0}',
    ('map_num_extra_invasion_bosses', 'dummy_stat_display_nothing', 'map_drop_scaling_+%', 'map_extra_content_weighting'):
        'Area is inhabited by {0} additional Invasion Boss',
}


def load(folder, table):
    with open(os.path.join(folder, table + '.datc64.json'), encoding='utf-8') as f:
        return json.load(f)


def ref_id(value):
    if value is None:
        return None
    return value['Id'] if isinstance(value, dict) else value


def ref_ids(value):
    return value['Ids'] if isinstance(value, dict) else list(value or [])


def kept(row):
    return (ref_id(row['Domain']) == 'ITEM'
            and ref_id(row['GenerationType']) in ('PREFIX', 'SUFFIX')
            and row['Level'] <= HIGHEST_LEVEL
            and not row['IsEssenceOnlyModifier'])


def stats_of(row):
    # The used stats in order: (stat id, min, max).
    stats = []
    for n in range(1, 9):
        stat = ref_id(row.get('StatsKey%d' % n))
        if stat:
            stats.append((stat, row['Stat%dMin' % n], row['Stat%dMax' % n]))
    return stats


def lines_of(stats, missing):
    # The tooltip templates of a mod: the longest group of its stats with a template first, then
    # each stat left; {i} counts over the mod's stats. A stat with no template keeps its id.
    ids = [s[0] for s in stats]
    left = list(range(len(ids)))
    lines = []
    keys = sorted(TEMPLATES, key=len, reverse=True)
    while left:
        for key in keys:
            if all(k in [ids[i] for i in left] for k in key):
                places = [next(i for i in left if ids[i] == k) for k in key]
                if places[0] != left[0] and len(key) == 1:
                    continue
                text = TEMPLATES[key]
                for number, place in enumerate(places):
                    text = text.replace('{%d' % number, '{@%d' % place)
                lines.extend(text.replace('{@', '{').split('|'))
                for place in places:
                    left.remove(place)
                break
        else:
            first = left.pop(0)
            missing[ids[first]] = missing.get(ids[first], 0) + 1
            lines.append('%s {%d}' % (ids[first], first))
    return lines


def inherited_tags(metadata, path, cache):
    # Tags from the "tag =" lines of the .it file and its parents (a parent's first);
    # "remove_tag =" takes one away.
    if path in cache:
        return cache[path]
    file = os.path.join(metadata, path.lower() + '.it')
    if not os.path.exists(file):
        raise SystemExit('Missing %s: extract the item metadata first (see the top of this script)' % file)
    with open(file, encoding=read_encoding(file)) as f:
        text = f.read()
    tags = []
    removed = []
    for line in text.splitlines():
        line = line.strip()
        if line.startswith('extends '):
            parent = line.split('"')[1]
            if parent != 'nothing':
                tags = list(inherited_tags(metadata, parent, cache))
        elif line.startswith('tag = '):
            tags.append(line.split('"')[1])
        elif line.startswith('remove_tag = '):
            removed.append(line.split('"')[1])
    tags = [t for t in tags if t not in removed]
    cache[path] = tags
    return tags


def listed(values):
    return ','.join(str(v) for v in values) if values else '-'


def base_ids(bases_file):
    ids = []
    with open(bases_file, encoding='utf-8') as f:
        for line in f:
            if line.startswith('base\t'):
                ids.append(line.split('\t')[1])
    return ids


def read_encoding(path):
    # The game's .it files are UTF-16 with a byte order mark.
    with open(path, 'rb') as f:
        start = f.read(2)
    return 'utf-16' if start in (b'\xff\xfe', b'\xfe\xff') else 'utf-8'


def main():
    folder = sys.argv[1] if len(sys.argv) > 1 else TABLES
    metadata = sys.argv[2] if len(sys.argv) > 2 else METADATA
    mods = load(folder, 'mods')
    bases = {row['Id']: (number, row) for number, row in enumerate(load(folder, 'baseitemtypes'))}
    words = load(folder, 'words')

    # Every base of item_bases.txt with its own tags (TagsKeys), then the tags of the
    # Metadata/Items/... files it inherits from (InheritsFrom), which end with "default".
    cache = {}
    base_lines = []
    for base_id in base_ids(BASES):
        number, row = bases[base_id]
        tags = list(ref_ids(row.get('TagsKeys')))
        for tag in inherited_tags(metadata, row['InheritsFrom'], cache):
            if tag not in tags:
                tags.append(tag)
        base_lines.append('\t'.join(['tags', base_id, listed(tags), row['InheritsFrom'], 'r%d' % number]))

    missing = {}
    mod_lines = []
    counts = {'PREFIX': {}, 'SUFFIX': {}}
    for number, row in enumerate(mods):
        if not kept(row):
            continue
        kind = ref_id(row['GenerationType'])
        counts[kind][row['Level']] = counts[kind].get(row['Level'], 0) + 1
        stats = stats_of(row)
        fields = [
            'mod', row['Id'], row['Name'], row['Level'], kind.lower(), listed(ref_ids(row['Families'])),
            listed(['%s:%d:%d' % s for s in stats]), '|'.join(lines_of(stats, missing)),
            listed(ref_ids(row['SpawnWeight_TagsKeys'])), listed(row['SpawnWeight_Values']), 'r%d' % number,
        ]
        mod_lines.append('\t'.join(str(f) for f in fields))

    prefixes = sum(counts['PREFIX'].values())
    suffixes = sum(counts['SUFFIX'].values())
    by_level = '; '.join('level %d: %d prefixes, %d suffixes' % (level, counts['PREFIX'].get(level, 0),
                                                                 counts['SUFFIX'].get(level, 0))
                         for level in range(1, HIGHEST_LEVEL + 1))
    header = [
        '# The item prefixes and suffixes of PoE 1 with Level 1 to %d: every T:mods row with Domain ITEM,' % HIGHEST_LEVEL,
        '# GenerationType PREFIX or SUFFIX, Level <= %d and IsEssenceOnlyModifier false, in the table\'s order;' % HIGHEST_LEVEL,
        '# then the full tags of each base of item_bases.txt. Written by tools/export_item_mods.py from the',
        '# tables dumped by poe_data_tools (T:mods, T:baseitemtypes) and the Metadata/Items .it files; do not',
        '# edit by hand. Fields are separated by tabs; "-" is an empty list.',
        '#',
        '# mod <Id> <Name> <Level> <prefix|suffix> <Families> <stats> <lines> <spawn tags> <spawn weights> <row>',
        '#   Id, Name, Level, GenerationType, Families (T:modfamily Ids): T:mods',
        '#   stats: StatsKey1.. with Stat1Min..Stat1Max as <stat id>:<min>:<max>, the used ones only',
        '#   lines: the tooltip line templates joined by "|"; {i} is the rolled value of stat i, {i/60} that',
        '#     value divided by 60 (from the TEMPLATES table of the script; a stat with no template is',
        '#     written as its id followed by its value)',
        '#   spawn tags, spawn weights: SpawnWeight_TagsKeys (T:tags Ids) and SpawnWeight_Values, in the',
        '#     table\'s order: the first tag the base has gives the weight',
        '#   row: the T:mods row',
        '# tags <base Id> <tags> <InheritsFrom> <row>',
        '#   tags: T:baseitemtypes TagsKeys, then the "tag =" lines of the InheritsFrom file and its parents',
        '#',
        '# Count: %d prefixes, %d suffixes, %d in all' % (prefixes, suffixes, prefixes + suffixes),
        '# By level: ' + by_level,
    ]
    with open(MODS_OUT, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(header + mod_lines + base_lines) + '\n')

    word_lines = []
    word_counts = {}
    for number, row in enumerate(words):
        wordlist = ref_id(row['Wordlist'])
        if wordlist not in WORD_LISTS:
            continue
        word_counts[wordlist] = word_counts.get(wordlist, 0) + 1
        word_lines.append('\t'.join(['word', wordlist, row['Text'].strip(), listed(ref_ids(row['SpawnWeight_Tags'])),
                                     listed(row['SpawnWeight_Values']), 'r%d' % number]))
    word_header = [
        '# The words of rare item names in PoE 1: every T:words row of the word lists %s,' % ' and '.join(WORD_LISTS),
        '# in the table\'s order. Written by tools/export_item_mods.py; do not edit by hand. Tab-separated.',
        '#',
        '# word <Wordlist> <Text> <spawn tags> <spawn weights> <row>',
        '#   Text without its leading space; SpawnWeight_Tags (T:tags Ids) and SpawnWeight_Values in order:',
        '#   the first tag the base has gives the weight',
        '#',
        '# Count: ' + ', '.join('%s %d' % (w, word_counts.get(w, 0)) for w in WORD_LISTS),
    ]
    with open(WORDS_OUT, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(word_header + word_lines) + '\n')

    print('prefixes', prefixes, 'suffixes', suffixes, 'total', prefixes + suffixes, '->', MODS_OUT)
    print(by_level)
    print('bases', len(base_lines))
    print('words', word_counts, '->', WORDS_OUT)
    print('stats with no template:', len(missing))
    for stat, count in sorted(missing.items()):
        print('  %s (%d mods)' % (stat, count))


if __name__ == '__main__':
    main()
