"""Writes resources/test/table_snapshot.txt: the PoE 1 table values the table audit (src/Exile/tools/TableAudit.java,
capture scenario table_audit) compares with the numbers the running game holds.

    python -X utf8 tools/export_table_snapshot.py <tables dir> [<out file>]
    e.g. python -X utf8 tools/export_table_snapshot.py C:/Projects/poe-extract/out/tables/data

Run from the repo root. Reads the tables dumped by poe_data_tools (read-only; never the game folder) and,
for the passive tree, the tree graph out/raw/passiveskillgraph.psg next to them with the stat description
code of C:/Projects/poe-extract/scripts/export_passive_tree.py. The game's own data files are read for their
keys only (which monster kinds, gems, quest rows, dialogue rows, sound lines the game has): every value
written comes from a table row. One line per value:
    group;key;field;value;table;row
A line break inside a value is written \\n. The value may hold ";" (texts): a reader takes the first three
fields from the left and the last two from the right.
"""
import csv
import json
import os
import sys

OUT = 'resources/test/table_snapshot.txt'
RESOURCES = 'resources'
# The 20 passive nodes whose stats are compared are picked with this seed (spec 072).
PASSIVE_SEED = 72
PASSIVE_SAMPLE = 20

tables_dir = None
cache = {}


def table(name):
    if name not in cache:
        json_path = os.path.join(tables_dir, name + '.datc64.json')
        if os.path.exists(json_path):
            with open(json_path, encoding='utf-8') as f:
                cache[name] = json.load(f)
        else:
            with open(os.path.join(tables_dir, name + '.csv'), encoding='utf-8', newline='') as f:
                cache[name] = list(csv.DictReader(f))
    return cache[name]


def ref_id(value):
    if value is None:
        return None
    return value['Id'] if isinstance(value, dict) else value


def ref_ids(value):
    return value['Ids'] if isinstance(value, dict) else list(value or [])


def find(name, column, value):
    # (row number, row) of the first row whose column (or the Id it refers to) is the value.
    for number, row in enumerate(table(name)):
        if ref_id(row.get(column)) == value:
            return number, row
    raise SystemExit('No row of %s with %s = %s' % (name, column, value))


def resource_lines(path):
    with open(os.path.join(RESOURCES, path), encoding='utf-8') as f:
        return [line.rstrip('\n') for line in f]


def fmt(value):
    if isinstance(value, bool):
        return 'true' if value else 'false'
    if isinstance(value, float):
        return ('%d' % value) if value == int(value) else ('%.6f' % value).rstrip('0')
    return str(value).replace('\r', '').replace('\n', '\\n')


class Snapshot:
    def __init__(self):
        self.lines = []

    def add(self, group, key, field, value, table_name, row):
        if isinstance(value, list):
            value = ','.join(fmt(v) for v in value) if value else '-'
        self.lines.append('%s;%s;%s;%s;%s;r%s' % (group, key, field, fmt(value), table_name, row))


def number(text):
    return float(text) if '.' in text else int(text)


# ---------------------------------------------------------------- monsters

def monster_level(snap):
    # T:defaultmonsterstats r0-12 (DisplayLevel 1-13).
    for row_number, row in enumerate(table('defaultmonsterstats')[:13]):
        for field in ('Damage', 'MonsterLife', 'Experience', 'Evasion', 'Accuracy', 'Armour'):
            snap.add('monster_level', row['DisplayLevel'], field, number(row[field]), 'defaultmonsterstats', row_number)


def monster_kinds():
    kinds = []
    for line in resource_lines('monster_stats.txt'):
        parts = line.split('\t')
        if parts[0] == 'kind':
            kinds.append((parts[1], parts[2], parts[9]))
    return kinds


def monster_kind(snap):
    varieties = table('monstervarieties')
    for name, variety, type_id in monster_kinds():
        row_number, row = next((n, r) for n, r in enumerate(varieties) if r['Id'].split('/')[-1] == variety)
        snap.add('monster_kind', name, 'Name', row['Name'], 'monstervarieties', row_number)
        snap.add('monster_kind', name, 'Variety', variety, 'monstervarieties', row_number)
        for field in ('LifeMultiplier', 'DamageMultiplier', 'ExperienceMultiplier', 'AttackSpeed', 'MovementSpeed',
                      'MaximumAttackDistance'):
            snap.add('monster_kind', name, field, row[field], 'monstervarieties', row_number)
        snap.add('monster_kind', name, 'MonsterTypesKey', ref_id(row['MonsterTypesKey']), 'monstervarieties',
                 row_number)
        type_row_number, type_row = find('monstertypes', 'Id', ref_id(row['MonsterTypesKey']))
        for field in ('DamageSpread', 'Accuracy', 'Armour', 'Evasion'):
            snap.add('monster_kind', name, field, type_row[field], 'monstertypes', type_row_number)
        if name in ('Drowned', 'Sand Spitter', 'Gravel Eater', 'Kelp Crab', 'Shore Crab', 'Coconut Crab', 'Spider Crab',
                    'Savage Crab (small)', 'Savage Crab (medium)', 'Savage Crab (large)', 'Cannibal (male)',
                    'Cannibal (female)', 'Cannibal Fire-eater', 'Cannibal fire-thrower (male)',
                    'Cannibal fire-thrower (female)'):
            # The kinds monster_mods.txt lists the tags of (what a modifier rolls on).
            snap.add('monster_kind', name, 'TagsKeys', sorted(ref_ids(row['TagsKeys'])), 'monstervarieties',
                     row_number)
    # The Sand Spitter's and the Gravel Eater's minimum distance, kept in SandSpitter.
    for name, variety in (('Sand Spitter', 'SandSpitter12'), ('Gravel Eater', 'SandSpitterEmergeStandard')):
        row_number, row = next((n, r) for n, r in enumerate(varieties) if r['Id'].endswith('/' + variety))
        snap.add('monster_kind', name, 'MinimumAttackDistance', row['MinimumAttackDistance'],
                 'monstervarieties', row_number)


def mod_stat(mod_id, stat):
    row_number, row = find('mods', 'Id', mod_id)
    for n in range(1, 7):
        if ref_id(row.get('StatsKey%d' % n)) == stat:
            return row['Stat%dMin' % n], row_number
    raise SystemExit('%s has no stat %s' % (mod_id, stat))


def rarity(snap):
    rules = {'MAGIC': 'MonsterMagic', 'RARE': 'MonsterRare'}
    stats = [('life', 2, 'monster_life_+%_final_from_rarity'), ('experience', 1, 'monster_slain_experience_+%'),
             ('damage', 5, 'monster_rarity_damage_+%_final'), ('movement', 8, 'base_movement_velocity_+%'),
             ('attack_speed', 9, 'monster_rarity_attack_cast_speed_+%_and_damage_-%_final')]
    for key, prefix in rules.items():
        for field, number_, stat in stats:
            value, row_number = mod_stat(prefix + str(number_), stat)
            snap.add('rarity', key, field, value, 'mods', row_number)
    for field, number_, stat in stats[:3]:
        value, row_number = mod_stat('MonsterUnique' + str(number_), stat)
        snap.add('rarity', 'UNIQUE', field, value, 'mods', row_number)
    for row_number, row in enumerate(table('rarity')[:3]):
        key = row['Id'].upper()
        for field in ('MinMods', 'MaxMods', 'MaxPrefix', 'MaxSuffix'):
            if key != 'NORMAL':
                snap.add('rarity', key, field, row[field], 'rarity', row_number)
            # The item rarities (Rarity enum) read the same rows for their modifier counts.
            if field in ('MinMods', 'MaxMods'):
                snap.add('rarity', 'item_' + key, field, row[field], 'rarity', row_number)


def monster_mod(snap):
    # Every Mods row with Domain MONSTER, a prefix or suffix, Level 1 and a weight on "default".
    for row_number, row in enumerate(table('mods')):
        if ref_id(row['Domain']) != 'MONSTER' or row['Level'] != 1:
            continue
        kind = ref_id(row['GenerationType'])
        if kind not in ('PREFIX', 'SUFFIX'):
            continue
        tags = ref_ids(row['SpawnWeight_TagsKeys'])
        weights = row['SpawnWeight_Values']
        if 'default' not in tags or weights[tags.index('default')] <= 0:
            continue
        key = row['Id']
        snap.add('monster_mod', key, 'Name', row['Name'], 'mods', row_number)
        snap.add('monster_mod', key, 'GenerationType', kind, 'mods', row_number)
        snap.add('monster_mod', key, 'Level', row['Level'], 'mods', row_number)
        snap.add('monster_mod', key, 'Weight', weights[tags.index('default')], 'mods', row_number)
        snap.add('monster_mod', key, 'NeverOn', sorted(t for t, w in zip(tags, weights) if w == 0), 'mods',
                 row_number)
        for n in range(1, 7):
            stat = ref_id(row.get('StatsKey%d' % n))
            if stat:
                snap.add('monster_mod', key, 'stat:' + stat, row['Stat%dMin' % n], 'mods', row_number)


# ---------------------------------------------------------------- player

def player_class(snap):
    for row_number, row in enumerate(table('characters')[:7]):
        key = row['Name']
        snap.add('player_class', key, 'Id', row['Id'], 'characters', row_number)
        for field in ('BaseMaxLife', 'BaseMaxMana', 'BaseStrength', 'BaseDexterity', 'BaseIntelligence', 'MinDamage',
                      'MaxDamage', 'WeaponSpeed', 'MaxAttackDistance'):
            snap.add('player_class', key, field, number(row[field]), 'characters', row_number)


def experience(snap):
    # T:experiencelevels: every level the game loads (1 to 100).
    for row_number, row in enumerate(table('experiencelevels')):
        snap.add('experience', 'player_level_' + row['Level'], 'Experience', number(row['Experience']),
                 'experiencelevels', row_number)
    types = []
    for line in resource_lines('gem_levels.txt'):
        parts = line.split('\t')
        if parts[0] == 'experience' and parts[1] not in types:
            types.append(parts[1])
    for row_number, row in enumerate(table('itemexperienceperlevel')):
        kind = ref_id(row['ItemExperienceType'])
        if kind in types and row['ItemCurrentLevel'] <= 6:
            snap.add('experience', '%s_%d' % (kind, row['ItemCurrentLevel']), 'Experience', row['Experience'],
                     'itemexperienceperlevel', row_number)


# ---------------------------------------------------------------- items

FLASKS = ['Metadata/Items/Flasks/FlaskLife1', 'Metadata/Items/Flasks/FlaskLife2', 'Metadata/Items/Flasks/FlaskLife3',
          'Metadata/Items/Flasks/FlaskMana1', 'Metadata/Items/Flasks/FlaskMana2', 'Metadata/Items/Flasks/FlaskMana3',
          'Metadata/Items/Flasks/FlaskUtility6']


def flask(snap):
    for base_id in FLASKS:
        row_number, row = find('flasks', 'BaseItemTypesKey', base_id)
        key = row['Name']
        snap.add('flask', key, 'LifePerUse', row['LifePerUse'], 'flasks', row_number)
        snap.add('flask', key, 'ManaPerUse', row['ManaPerUse'], 'flasks', row_number)
        # RecoveryTime is in tenths of a second; the game keeps seconds.
        snap.add('flask', key, 'RecoverySeconds', row['RecoveryTime'] / 10, 'flasks', row_number)
        if row['BuffStatValues']:
            snap.add('flask', key, 'BuffStatValue', row['BuffStatValues'][0], 'flasks', row_number)
        charge_row_number, charges = find('componentcharges', 'BaseItemTypesKey', base_id)
        snap.add('flask', key, 'MaxCharges', charges['MaxCharges'], 'componentcharges', charge_row_number)
        snap.add('flask', key, 'PerCharge', charges['PerCharge'], 'componentcharges', charge_row_number)
        base_row_number, base = find('baseitemtypes', 'Id', base_id)
        snap.add('flask', key, 'Width', base['Width'], 'baseitemtypes', base_row_number)
        snap.add('flask', key, 'Height', base['Height'], 'baseitemtypes', base_row_number)
        snap.add('drops', key, 'DropLevel', base['DropLevel'], 'baseitemtypes', base_row_number)


def item_base(snap):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import export_item_bases as bases_script
    bases = table('baseitemtypes')
    weapons = bases_script.by_base(table('weapontypes'))
    armours = bases_script.by_base(table('armourtypes'))
    shields = bases_script.by_base(table('shieldtypes'))
    requirements = bases_script.by_base(table('componentattributerequirements'))
    for item_class in bases_script.CLASSES:
        for row_number, row in enumerate(bases):
            if ref_id(row['ItemClassesKey']) != item_class or not bases_script.kept(row):
                continue
            key = row['Id']

            def add(field, value, table_name, number_):
                snap.add('item_base', key, field, value, table_name, number_)

            add('Name', row['Name'], 'baseitemtypes', row_number)
            add('ItemClass', item_class, 'baseitemtypes', row_number)
            add('Width', row['Width'], 'baseitemtypes', row_number)
            add('Height', row['Height'], 'baseitemtypes', row_number)
            add('DropLevel', row['DropLevel'], 'baseitemtypes', row_number)
            add('Implicit_ModsKeys', ref_ids(row.get('Implicit_ModsKeys')), 'baseitemtypes', row_number)
            add('TagsKeys', ref_ids(row.get('TagsKeys')), 'baseitemtypes', row_number)
            add('ItemVisualIdentity', ref_id(row.get('ItemVisualIdentity')) or '-', 'baseitemtypes', row_number)
            parts = [('weapontypes', weapons, ['DamageMin', 'DamageMax', 'Speed', 'Critical', 'RangeMax']),
                     ('armourtypes', armours, ['ArmourMin', 'ArmourMax', 'EvasionMin', 'EvasionMax',
                                               'EnergyShieldMin', 'EnergyShieldMax', 'IncreasedMovementSpeed']),
                     ('shieldtypes', shields, ['Block']),
                     ('componentattributerequirements', requirements, ['ReqStr', 'ReqDex', 'ReqInt'])]
            for table_name, rows, fields in parts:
                found_number, found = rows.get(key, (None, {}))
                for field in fields:
                    # A base with no row of that table has 0 there (the game's file writes 0 too).
                    add(field, found.get(field, 0), table_name, '-' if found_number is None else found_number)


def item_mod(snap):
    sys.path.insert(0, os.path.dirname(os.path.abspath(__file__)))
    import export_item_mods as mods_script
    for row_number, row in enumerate(table('mods')):
        if not mods_script.kept(row):
            continue
        key = row['Id']

        def add(field, value):
            snap.add('item_mod', key, field, value, 'mods', row_number)

        add('Name', row['Name'])
        add('Level', row['Level'])
        add('GenerationType', ref_id(row['GenerationType']).lower())
        add('Families', ref_ids(row.get('Families')))
        for stat, low, high in mods_script.stats_of(row):
            add('stat:' + stat, '%d:%d' % (low, high))
        add('SpawnWeight_TagsKeys', ref_ids(row['SpawnWeight_TagsKeys']))
        add('SpawnWeight_Values', list(row['SpawnWeight_Values']))


def currency(snap):
    for line in resource_lines('currency.txt'):
        parts = line.split('\t')
        if parts[0] != 'currency':
            continue
        key = parts[1]
        base_id = 'Metadata/Items/Currency/' + key
        row_number, row = find('currencyitems', 'BaseItemTypesKey', base_id)
        snap.add('currency', key, 'StackSize', row['StackSize'], 'currencyitems', row_number)
        snap.add('currency', key, 'Description', row['Description'], 'currencyitems', row_number)
        snap.add('currency', key, 'Directions', row['Directions'], 'currencyitems', row_number)
        full = ref_id(row['FullStack_BaseItemTypesKey'])
        snap.add('currency', key, 'FullStack_BaseItemTypesKey', full.split('/')[-1] if full else '-',
                 'currencyitems', row_number)
        base_row_number, base = find('baseitemtypes', 'Id', base_id)
        snap.add('currency', key, 'Name', base['Name'], 'baseitemtypes', base_row_number)
        if not full:
            # Shards and fragments (they have a full-stack base) never drop on their own here.
            snap.add('drops', base_id, 'DropLevel', base['DropLevel'], 'baseitemtypes', base_row_number)


# ---------------------------------------------------------------- gems

# The numbers each gem's Skill takes from T:grantedeffectstatsetsperlevel, by stat id (FloatStats with
# BaseResolvedValues, AdditionalStats with AdditionalStatsValues), and the field the audit names them.
GEM_STATS = {
    'GROUND_SLAM': [('extra_radius', 'active_skill_base_radius_+'),
                    ('close_target_bonus', 'groundslam_damage_to_close_targets_+%_final')],
    'FIREBALL': [('min_damage', 'spell_minimum_base_fire_damage'), ('max_damage', 'spell_maximum_base_fire_damage')],
    'SHIELD_CRUSH': [('min_damage', 'off_hand_local_minimum_added_physical_damage'),
                     ('max_damage', 'off_hand_local_maximum_added_physical_damage'),
                     ('min_per_armour', 'off_hand_minimum_added_physical_damage_per_15_shield_armour_and_evasion_rating'),
                     ('max_per_armour', 'off_hand_maximum_added_physical_damage_per_15_shield_armour_and_evasion_rating'),
                     ('extra_radius', 'active_skill_base_radius_+')],
    'SHIELD_CHARGE': [('min_damage', 'off_hand_local_minimum_added_physical_damage'),
                      ('max_damage', 'off_hand_local_maximum_added_physical_damage'),
                      ('min_per_armour', 'off_hand_minimum_added_physical_damage_per_15_shield_armour_and_evasion_rating'),
                      ('max_per_armour', 'off_hand_maximum_added_physical_damage_per_15_shield_armour_and_evasion_rating'),
                      ('movement_speed', 'base_movement_velocity_+%')],
    'LEAP_SLAM': [('full_life_stun', 'stun_duration_+%_vs_enemies_that_are_on_full_life')],
    'STEELSKIN': [('guard_limit', 'quick_guard_damage_absorb_limit')],
    'DECOY_TOTEM': [('totem_life', 'totem_life_+%')],
    'VITALITY': [('life_regeneration', 'base_life_regeneration_rate_per_minute'),
                 ('radius_bonus', 'active_skill_base_radius_+')],
    'ENDURING_CRY': [('warcry_speed', 'warcry_speed_+%'), ('duration', 'base_skill_effect_duration')],
    'INTIMIDATING_CRY': [('warcry_speed', 'warcry_speed_+%'), ('duration', 'base_skill_effect_duration')],
    'RUTHLESS': [('value', 'support_ruthless_big_hit_damage_+%_final')],
    'ADDED_FIRE_DAMAGE': [('value', 'physical_damage_%_to_add_as_fire')],
    'CHANCE_TO_BLEED': [('value', 'support_chance_to_bleed_bleeding_damage_+%_final')],
    'MOMENTUM': [('value', 'support_momentum_attack_speed_+%_per_stack'),
                 ('second_value', 'support_momentum_max_stacks'),
                 ('third_value', 'support_momentum_stack_while_channelling_base_ms')],
    'ANCESTRAL_CALL': [('value', 'support_spirit_strike_damage_+%_final')],
    'MELEE_SPLASH': [('value', 'melee_splash_area_of_effect_+%_final')],
    'LIFETAP': [('value', 'support_lifetap_damage_+%_final_while_buffed'),
                ('second_value', 'support_lifetap_spent_life_threshold')],
    'FLAMEWOOD': [('value', 'infernal_bolt_base_fire_damage_%_maximum_life'),
                  ('second_value', 'active_skill_base_area_of_effect_radius')],
}
# A gem whose numbers above are those of another granted effect's stat set (Flamewood: its Avenging Flame).
GEM_STAT_SET = {'FLAMEWOOD': 'AvengingFlame'}
# Attacks whose DamageEffectiveness the game reads (GemType.getEffectiveness).
EFFECTIVENESS_GEMS = ['HEAVY_STRIKE', 'GROUND_SLAM', 'MOLTEN_STRIKE', 'LEAP_SLAM', 'VIGILANT_STRIKE']
# Skills whose GrantedEffects CastTime the game uses (spells, warcries, and Leap Slam's jump).
CAST_TIME_GEMS = ['FIREBALL', 'DECOY_TOTEM', 'ENDURING_CRY', 'INTIMIDATING_CRY', 'LEAP_SLAM']
GEM_LEVELS = range(1, 7)


def stat_value(stat_row, stat):
    for ids_column, values_column in (('FloatStats', 'BaseResolvedValues'),
                                      ('AdditionalStats', 'AdditionalStatsValues')):
        ids = ref_ids(stat_row.get(ids_column))
        if stat in ids:
            return stat_row[values_column][ids.index(stat)]
    return None


def per_level_rows(name, column, effect):
    rows = {}
    for number_, row in enumerate(table(name)):
        if ref_id(row[column]) == effect:
            level = row.get('Level', row.get('GemLevel'))
            rows.setdefault(level, (number_, row))
    return rows


def gem(snap):
    # The gems the player can get: the "gem" lines of gem_levels.txt; their BaseItemTypes Id is named in
    # gem_requirements.txt (its T:skillgems row).
    gem_ids = {}
    for line in resource_lines('gem_requirements.txt'):
        parts = line.split('\t')
        if parts[0] == 'gem':
            gem_ids[parts[1]] = 'Metadata/Items/Gems/' + parts[5].split(' ')[1]
    gems = [line.split('\t')[1] for line in resource_lines('gem_levels.txt') if line.startswith('gem\t')]
    tag_names = {row['Id']: row['Tag'] for row in table('gemtags')}
    for key in gems:
        base_id = gem_ids[key]
        gem_row_number, gem_row = find('skillgems', 'BaseItemTypesKey', base_id)
        base_row_number, base = find('baseitemtypes', 'Id', base_id)
        snap.add('gem', key, 'Name', base['Name'], 'baseitemtypes', base_row_number)
        snap.add('gem', key, 'ItemExperienceType', ref_id(gem_row['ItemExperienceType']), 'skillgems', gem_row_number)
        for field in ('StrengthRequirementPercent', 'DexterityRequirementPercent', 'IntelligenceRequirementPercent'):
            snap.add('gem', key, field, gem_row[field], 'skillgems', gem_row_number)
        effect_row_number, effect_row = find('gemeffects', 'Id', ref_ids(gem_row['GemVariants'])[0])
        tags = sorted(tag_names[t] for t in ref_ids(effect_row['GemTags']) if tag_names[t])
        snap.add('gem', key, 'GemTags', tags, 'gemeffects', effect_row_number)
        effect = ref_id(effect_row['GrantedEffect'])
        granted_number, granted = find('grantedeffects', 'Id', effect)
        support = granted['IsSupport']
        if key in CAST_TIME_GEMS:
            snap.add('gem', key, 'CastTime', granted['CastTime'], 'grantedeffects', granted_number)
        levels = per_level_rows('grantedeffectsperlevel', 'GrantedEffect', effect)
        stat_set = GEM_STAT_SET.get(key, ref_id(granted['StatSet1']))
        stat_levels = per_level_rows('grantedeffectstatsetsperlevel', 'StatSet', stat_set)
        for level in GEM_LEVELS:
            level_number, row = levels[level]
            stat_number, stat_row = stat_levels[level]
            suffix = '_%d' % level
            # Vitality's per-level row gives no player level: its stat set row does (gem_levels.txt).
            if row['PlayerLevelReq'] > 0:
                snap.add('gem', key, 'PlayerLevelReq' + suffix, row['PlayerLevelReq'], 'grantedeffectsperlevel',
                         level_number)
            else:
                snap.add('gem', key, 'PlayerLevelReq' + suffix, stat_row['PlayerLevelReq'],
                         'grantedeffectstatsetsperlevel', stat_number)
            if support:
                if level == 1:
                    snap.add('gem', key, 'CostMultiplier', row['CostMultiplier'], 'grantedeffectsperlevel',
                             level_number)
            else:
                costs = dict(zip(ref_ids(row['CostTypes']), row['CostAmounts']))
                snap.add('gem', key, 'Mana' + suffix, costs.get('Mana', 0), 'grantedeffectsperlevel', level_number)
                snap.add('gem', key, 'AttackSpeedMultiplier' + suffix, row['AttackSpeedMultiplier'],
                         'grantedeffectsperlevel', level_number)
                snap.add('gem', key, 'Cooldown' + suffix, row['Cooldown'], 'grantedeffectsperlevel', level_number)
                if row['Cooldown'] > 0:
                    snap.add('gem', key, 'CooldownGroup' + suffix, row['CooldownGroup'], 'grantedeffectsperlevel',
                             level_number)
                    snap.add('gem', key, 'StoredUses' + suffix, row['StoredUses'], 'grantedeffectsperlevel',
                             level_number)
                if key == 'VITALITY':
                    snap.add('gem', key, 'ManaReservationFlat' + suffix, row['ManaReservationFlat'],
                             'grantedeffectsperlevel', level_number)
            if key in EFFECTIVENESS_GEMS:
                snap.add('gem', key, 'DamageEffectiveness' + suffix, stat_row['DamageEffectiveness'],
                         'grantedeffectstatsetsperlevel', stat_number)
            for field, stat in GEM_STATS.get(key, []):
                value = stat_value(stat_row, stat)
                snap.add('gem', key, field + suffix, 'missing' if value is None else value,
                         'grantedeffectstatsetsperlevel', stat_number)


# ---------------------------------------------------------------- quests and talk

def split_fields(line):
    comment = line.find(' # ')
    content = (line[:comment] if comment >= 0 else line).strip()
    return content.split(' | ') if content and not content.startswith('#') else None


def quest(snap):
    quests = table('quest')
    for row_number in range(9):
        row = quests[row_number]
        snap.add('quest', row['Id'], 'Name', row['Name'], 'quest', row_number)
        snap.add('quest', row['Id'], 'Type', ref_id(row['Type']), 'quest', row_number)
        snap.add('quest', row['Id'], 'Row', row_number, 'quest', row_number)
    states = table('queststates')
    for row_number in range(73):
        row = states[row_number]
        key = 'state_r%d' % row_number

        def add(field, value):
            snap.add('quest', key, field, value, 'queststates', row_number)

        add('Quest', ref_id(row['Quest']))
        add('Order', row['Order'])
        add('FlagsPresent', ref_ids(row['FlagsPresent']))
        add('FlagsMissing', ref_ids(row['FlagsMissing']))
        add('Text', row['Text'])
        add('Message', row['Message'] or '-')
    rewards = table('questrewards')
    for line in resource_lines('quest_rewards.txt'):
        fields = split_fields(line)
        if not fields:
            continue
        if fields[0] == 'offer':
            row_number, row = find('questrewardoffers', 'Id', fields[1])
            key = 'offer_' + fields[1]
            snap.add('quest', key, 'QuestFlag', ref_id(row['QuestFlag']) or '-', 'questrewardoffers', row_number)
            snap.add('quest', key, 'QuestKey', ref_id(row['QuestKey']), 'questrewardoffers', row_number)
        elif fields[0] == 'reward':
            row_number = int(fields[1])
            row = rewards[row_number]
            key = 'reward_r%d' % row_number

            def add(field, value):
                snap.add('quest', key, field, value, 'questrewards', row_number)

            add('RewardOffer', ref_id(row['RewardOffer']))
            add('Characters', ref_ids(row['Characters']))
            add('Reward', ref_id(row['Reward']))
            add('RewardLevel', row['RewardLevel'])
            add('RewardStack', row['RewardStack'])
        elif fields[0] == 'name':
            base_id = 'Metadata/Items/' + fields[1]
            row_number, row = find('baseitemtypes', 'Id', base_id)
            snap.add('quest', 'name_' + base_id, 'Name', row['Name'], 'baseitemtypes', row_number)


def npc_talk(snap):
    talk = table('npctalk')
    texts = {row['Id']: (number_, row) for number_, row in enumerate(table('npctextaudio'))}
    for line in resource_lines('npc_talk.txt'):
        fields = split_fields(line)
        if not fields:
            continue
        if fields[0] == 'npc':
            row_number, row = find('npcs', 'Id', fields[1])
            snap.add('npc_talk', 'npc_' + fields[1], 'Name', row['Name'], 'npcs', row_number)
        elif fields[0] == 'option':
            row_number = int(fields[1])
            row = talk[row_number]
            key = 'option_r%d' % row_number

            def add(field, value):
                snap.add('npc_talk', key, field, value, 'npctalk', row_number)

            add('NPCKey', ref_id(row['NPCKey']))
            add('DialogueOption', row['DialogueOption'])
            for n in (1, 2, 3):
                add('QuestFlag%d' % n, ref_ids(row['QuestFlag%d' % n]))
            for n in (4, 5):
                add('QuestFlag%d' % n, ref_id(row['QuestFlag%d' % n]) or '-')
            add('Category', ref_id(row['Category']))
            add('NPCTextAudioKeys', ref_ids(row['NPCTextAudioKeys']))
            add('QuestRewardOffersKey', ref_id(row['QuestRewardOffersKey']) or '-')
        elif fields[0] == 'text':
            row_number, row = texts[fields[1]]
            key = 'text_' + fields[1]
            characters = ref_ids(row['Characters']) if isinstance(row['Characters'], (dict, list)) else row['Characters']
            snap.add('npc_talk', key, 'Characters', characters if characters else '-', 'npctextaudio', row_number)
            snap.add('npc_talk', key, 'Text', row['Text'], 'npctextaudio', row_number)


# ---------------------------------------------------------------- vendor, drops, sound, areas

def vendor(snap):
    for row_number, row in enumerate(table('goldpricefromitemlevel')[:13]):
        snap.add('vendor', row['ItemLevel'], 'unknown_0', row['unknown_0'], 'goldpricefromitemlevel', row_number)


def drops(snap):
    # The monster_drops.txt rarity rows, against the Mods rows its header names.
    named = {'magic': ('MonsterMagic3', 'MonsterMagic4', 'MonsterMagic10'),
             'rare': ('MonsterRare3', 'MonsterRare4', 'MonsterRare11'),
             'unique': ('MonsterUnique3', 'MonsterUnique4', 'MonsterUnique9')}
    stats = ('monster_dropped_item_quantity_+%', 'monster_dropped_item_rarity_+%', 'monster_drop_higher_level_gear')
    fields = ('quantity', 'rarity', 'higher_level')
    for key, mods in named.items():
        for field, mod_id, stat in zip(fields, mods, stats):
            value, row_number = mod_stat(mod_id, stat)
            snap.add('drops', key, field, value, 'mods', row_number)


def music_sfx(snap):
    for line in resource_lines('music.txt'):
        if not line.strip() or line.startswith('#'):
            continue
        area, track, file, loop = line.split(';')
        row_number, row = find('music', 'Id', track)
        snap.add('music_sfx', 'music_' + area, 'Id', row['Id'], 'music', row_number)
        snap.add('music_sfx', 'music_' + area, 'SoundFile', os.path.splitext(os.path.basename(row['SoundFile']))[0],
                 'music', row_number)
    for line in resource_lines('sfx.txt'):
        if not line.strip() or line.startswith('#'):
            continue
        event, table_name, row_id, files, gain = line.split(';')
        if table_name == '-':
            continue
        row_number = int(row_id.split(' ')[0][1:])
        row = table(table_name)[row_number]
        key = 'sfx_' + event
        snap.add('music_sfx', key, 'Id', row['Id'], table_name, row_number)
        if table_name == 'soundeffects':
            sound = row['SoundFile'] or row['SoundFile_2D']
            snap.add('music_sfx', key, 'SoundFile', os.path.splitext(os.path.basename(sound))[0].lower(),
                     table_name, row_number)


def area(snap):
    for area_id in ('1_1_1', '1_1_town'):
        row_number, row = find('worldareas', 'Id', area_id)

        def add(field, value):
            snap.add('area', area_id, field, value, 'worldareas', row_number)

        add('Name', row['Name'])
        add('AreaLevel', row['AreaLevel'])
        add('IsTown', row['IsTown'])
        add('HasWaypoint', row['HasWaypoint'])
        add('Connections_WorldAreasKeys', sorted(ref_ids(row['Connections_WorldAreasKeys'])))
        add('ParentTown_WorldAreasKey', ref_id(row['ParentTown_WorldAreasKey']) or '-')


# ---------------------------------------------------------------- passive tree

def pick(ids, count, seed):
    # A plain linear congruential generator, so that TableSnapshotExport.java picks the same nodes.
    left = list(ids)
    x = seed
    picked = []
    for _ in range(count):
        x = (x * 1103515245 + 12345) % 2147483648
        picked.append(left.pop(x % len(left)))
    return picked


def passive(snap):
    scripts = 'C:/Projects/poe-extract/scripts'
    sys.path.insert(0, scripts)
    import export_passive_tree as tree_script
    rows = {}
    row_numbers = {}
    for row_number, row in enumerate(table('passiveskills')):
        node = int(row['PassiveSkillGraphId'])
        if node not in rows:
            rows[node] = row
            row_numbers[node] = row_number
    stat_ids = [row['Id'] for row in table('stats')]
    classes = [tree_script.CLASS_NAMES[row['Name']] for row in table('characters')]
    raw = tree_script.RAW
    desc = tree_script.Descriptions([os.path.join(raw, 'passive_desc.txt'), os.path.join(raw, 'stat_desc.txt')])
    kept = {}
    for gx, gy, nodes in tree_script.read_graph():
        for node_id, orbit, index, links in nodes:
            row = rows.get(node_id)
            if row is None or row['AscendancyKey'] or row['IsProxyPassive'] == 'true' \
                    or row['IsJustIcon'] == 'true' or row['IsMultipleChoiceOption'] == 'true' \
                    or row['IsExpansion'] == 'true':
                continue
            character = tree_script.numbers(row['Characters'])
            if character:
                kind = 'START'
            elif row['IsKeystone'] == 'true':
                kind = 'KEYSTONE'
            elif row['IsJewelSocket'] == 'true':
                kind = 'JEWEL'
            elif row['MasteryGroup']:
                kind = 'MASTERY'
            elif row['IsNotable'] == 'true':
                kind = 'NOTABLE'
            else:
                kind = 'NORMAL'
            kept[node_id] = (kind, links, row, character)
    links = set()
    for node_id, (kind, others, row, character) in kept.items():
        for other in others:
            if other in kept and other != node_id and kept[other][0] != 'MASTERY' and kind != 'MASTERY':
                links.add((min(node_id, other), max(node_id, other)))
    neighbours = {}
    for a, b in links:
        neighbours.setdefault(a, []).append(b)
        neighbours.setdefault(b, []).append(a)
    reached = {n for n, v in kept.items() if v[0] == 'START'}
    todo = list(reached)
    while todo:
        for other in neighbours.get(todo.pop(), []):
            if other not in reached:
                reached.add(other)
                todo.append(other)
    kept = {n: v for n, v in kept.items() if n in reached}
    links = {(a, b) for a, b in links if a in reached and b in reached}
    snap.add('passive', 'tree', 'Nodes', len(kept), 'passiveskills', '0-%d' % (len(table('passiveskills')) - 1))
    snap.add('passive', 'tree', 'Links', len(links), 'passiveskills', '0-%d' % (len(table('passiveskills')) - 1))
    for node_id in pick(sorted(kept), PASSIVE_SAMPLE, PASSIVE_SEED):
        kind, others, row, character = kept[node_id]
        row_number = row_numbers[node_id]
        key = str(node_id)
        values = {}
        for k, stat in enumerate(tree_script.numbers(row['Stats'])):
            values[stat_ids[stat]] = int(row['Stat%dValue' % (k + 1)]) if k < 5 else 0
        name = row['Name'] if kind != 'START' else classes[character[0]]
        snap.add('passive', key, 'Name', name, 'passiveskills', row_number)
        snap.add('passive', key, 'Kind', kind, 'passiveskills', row_number)
        # The node's stats as the game's stat descriptions word them (the same code that wrote the tree file).
        snap.add('passive', key, 'Lines', '|'.join(desc.describe(values)) or '-', 'passiveskills', row_number)


def main():
    global tables_dir
    if len(sys.argv) < 2:
        print(__doc__)
        sys.exit(1)
    tables_dir = sys.argv[1]
    out = sys.argv[2] if len(sys.argv) > 2 else OUT
    snap = Snapshot()
    for group in (monster_level, monster_kind, rarity, monster_mod, player_class, experience, flask, item_base,
                  item_mod, currency, gem, quest, npc_talk, vendor, drops, music_sfx, area, passive):
        before = len(snap.lines)
        group(snap)
        print('%-14s %d lines' % (group.__name__, len(snap.lines) - before))
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with open(out, 'w', encoding='utf-8', newline='\n') as f:
        f.write('# PoE 1 table values for the table audit (spec 072). Written by tools/export_table_snapshot.py from\n')
        f.write('# the tables dumped by poe_data_tools; do not edit by hand. group;key;field;value;table;row\n')
        for line in snap.lines:
            f.write(line + '\n')
    print('total', len(snap.lines), '->', out)


if __name__ == '__main__':
    main()
