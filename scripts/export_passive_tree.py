"""Exports PoE 1's passive skill tree, the experience table and monster experience for the game.

Reads (all extracted from the local install with poe_data_tools, see README notes in TODO.md):
  out/raw/passiveskillgraph.psg          the tree graph (groups, node orbits, links)
  out/tables/data/passiveskills.csv      node names, icons, stats
  out/tables/data/stats.csv              stat ids (the Stats column holds row numbers)
  out/tables/data/characters.csv         class rows (start nodes)
  out/raw/passive_desc.txt, stat_desc.txt  stat descriptions (UTF-16 .csd files saved as UTF-8)
  out/tables/data/experiencelevels.csv, defaultmonsterstats.csv

Writes into the game's resources folder (argument):
  tree/passive_tree.txt     one line per group, node and link (format at the top of the file)
  tree/experience.txt       total experience needed for each level
  tree/monster_experience.txt  base experience of a monster of each level
and lists the icon files the kept nodes use in out/tree_icons.txt (export_tree_icons.py
turns them into PNGs).

    python scripts/export_passive_tree.py <game resources folder>
"""
import csv
import math
import os
import re
import struct
import sys
from collections import Counter

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
TABLES = os.path.join(ROOT, 'out', 'tables', 'data')
RAW = os.path.join(ROOT, 'out', 'raw')

# PoE 1 orbit radii (tree units) and the angles of the 16- and 40-node orbits.
ORBIT_RADII = [0, 82, 162, 335, 493, 662, 846]
ANGLES_16 = [0, 30, 45, 60, 90, 120, 135, 150, 180, 210, 225, 240, 270, 300, 315, 330]
ANGLES_40 = [0, 10, 20, 30, 40, 45, 50, 60, 70, 80, 90, 100, 110, 120, 130, 135, 140, 150, 160, 170,
             180, 190, 200, 210, 220, 225, 230, 240, 250, 260, 270, 280, 290, 300, 310, 315, 320, 330, 340, 350]

CLASS_NAMES = {'Marauder': 'MARAUDER', 'Witch': 'WITCH', 'Scion': 'SCION', 'Ranger': 'RANGER',
               'Duelist': 'DUELIST', 'Shadow': 'SHADOW', 'Templar': 'TEMPLAR'}

# Stats the game understands: stat id -> (Stat enum name, FLAT / INCREASED / MORE, scale).
# Anything else is shown on the node but has no effect yet.
MAPPING = {
    'base_strength': ('STRENGTH', 'FLAT', 1), 'additional_strength': ('STRENGTH', 'FLAT', 1),
    'base_dexterity': ('DEXTERITY', 'FLAT', 1), 'additional_dexterity': ('DEXTERITY', 'FLAT', 1),
    'base_intelligence': ('INTELLIGENCE', 'FLAT', 1), 'additional_intelligence': ('INTELLIGENCE', 'FLAT', 1),
    'additional_all_attributes': ('ALL_ATTRIBUTES', 'FLAT', 1),
    'additional_strength_and_dexterity': [('STRENGTH', 'FLAT', 1), ('DEXTERITY', 'FLAT', 1)],
    'additional_strength_and_intelligence': [('STRENGTH', 'FLAT', 1), ('INTELLIGENCE', 'FLAT', 1)],
    'additional_dexterity_and_intelligence': [('DEXTERITY', 'FLAT', 1), ('INTELLIGENCE', 'FLAT', 1)],
    'strength_+%': ('STRENGTH', 'INCREASED', 1), 'dexterity_+%': ('DEXTERITY', 'INCREASED', 1),
    'intelligence_+%': ('INTELLIGENCE', 'INCREASED', 1),
    'base_maximum_life': ('MAXIMUM_LIFE', 'FLAT', 1), 'maximum_life_+%': ('MAXIMUM_LIFE', 'INCREASED', 1),
    'base_maximum_mana': ('MAXIMUM_MANA', 'FLAT', 1), 'maximum_mana_+%': ('MAXIMUM_MANA', 'INCREASED', 1),
    'base_maximum_energy_shield': ('MAXIMUM_ENERGY_SHIELD', 'FLAT', 1),
    'maximum_energy_shield_+%': ('MAXIMUM_ENERGY_SHIELD', 'INCREASED', 1),
    'base_life_regeneration_rate_per_minute': ('LIFE_REGENERATION', 'FLAT', 1 / 60),
    'life_regeneration_rate_per_minute_%': ('LIFE_REGENERATION_PERCENT', 'FLAT', 1 / 60),
    'mana_regeneration_rate_+%': ('MANA_REGENERATION_PERCENT', 'INCREASED', 1),
    'energy_shield_recharge_rate_+%': ('ENERGY_SHIELD_RECHARGE_RATE', 'INCREASED', 1),
    'base_physical_damage_reduction_rating': ('ARMOUR', 'FLAT', 1),
    'physical_damage_reduction_rating_+%': ('ARMOUR', 'INCREASED', 1),
    'base_evasion_rating': ('EVASION', 'FLAT', 1), 'evasion_rating_+%': ('EVASION', 'INCREASED', 1),
    'base_fire_damage_resistance_%': ('FIRE_RESISTANCE', 'FLAT', 1),
    'base_cold_damage_resistance_%': ('COLD_RESISTANCE', 'FLAT', 1),
    'base_lightning_damage_resistance_%': ('LIGHTNING_RESISTANCE', 'FLAT', 1),
    'base_chaos_damage_resistance_%': ('CHAOS_RESISTANCE', 'FLAT', 1),
    'base_resist_all_elements_%': [('FIRE_RESISTANCE', 'FLAT', 1), ('COLD_RESISTANCE', 'FLAT', 1),
                                   ('LIGHTNING_RESISTANCE', 'FLAT', 1)],
    'accuracy_rating': ('ACCURACY', 'FLAT', 1), 'accuracy_rating_+%': ('ACCURACY', 'INCREASED', 1),
    'physical_damage_+%': ('PHYSICAL_DAMAGE', 'INCREASED', 1),
    'melee_physical_damage_+%': ('MELEE_PHYSICAL_DAMAGE', 'INCREASED', 1),
    'fire_damage_+%': ('FIRE_DAMAGE', 'INCREASED', 1), 'cold_damage_+%': ('COLD_DAMAGE', 'INCREASED', 1),
    'lightning_damage_+%': ('LIGHTNING_DAMAGE', 'INCREASED', 1), 'chaos_damage_+%': ('CHAOS_DAMAGE', 'INCREASED', 1),
    'elemental_damage_+%': ('ELEMENTAL_DAMAGE', 'INCREASED', 1), 'spell_damage_+%': ('SPELL_DAMAGE', 'INCREASED', 1),
    'projectile_damage_+%': ('PROJECTILE_DAMAGE', 'INCREASED', 1), 'area_damage_+%': ('AREA_DAMAGE', 'INCREASED', 1),
    'attack_speed_+%': ('ATTACK_SPEED', 'INCREASED', 1), 'base_cast_speed_+%': ('CAST_SPEED', 'INCREASED', 1),
    'critical_strike_chance_+%': ('CRITICAL_STRIKE_CHANCE', 'INCREASED', 1),
    'base_critical_strike_multiplier_+': ('CRITICAL_STRIKE_MULTIPLIER', 'FLAT', 1),
    'base_skill_area_of_effect_+%': ('AREA_OF_EFFECT', 'INCREASED', 1),
    'base_projectile_speed_+%': ('PROJECTILE_SPEED', 'INCREASED', 1),
    'base_movement_velocity_+%': ('MOVEMENT_SPEED', 'INCREASED', 1),
    'base_mana_cost_-%': ('MANA_COST', 'INCREASED', -1),
    'flask_charges_gained_+%': ('FLASK_CHARGES_GAINED', 'INCREASED', 1),
    'flask_effect_+%': ('FLASK_EFFECT', 'INCREASED', 1),
    'base_item_found_rarity_+%': ('ITEM_RARITY', 'INCREASED', 1),
    'base_item_found_quantity_+%': ('ITEM_QUANTITY', 'INCREASED', 1),
    'base_block_%': ('BLOCK_CHANCE', 'FLAT', 1), 'additional_block_%': ('BLOCK_CHANCE', 'FLAT', 1),
    'base_spell_block_%': ('SPELL_BLOCK_CHANCE', 'FLAT', 1),
    'base_life_leech_from_physical_attack_damage_permyriad': ('LIFE_LEECH', 'FLAT', 0.01),
    'base_life_leech_from_attack_damage_permyriad': ('LIFE_LEECH', 'FLAT', 0.01),
    'base_mana_leech_from_physical_attack_damage_permyriad': ('MANA_LEECH', 'FLAT', 0.01),
    'base_mana_leech_from_attack_damage_permyriad': ('MANA_LEECH', 'FLAT', 0.01),
}


# ---------------------------------------------------------------- tree graph

def read_graph():
    data = open(os.path.join(RAW, 'passiveskillgraph.psg'), 'rb').read()
    pos = [0]

    def take(fmt):
        value = struct.unpack_from('<' + fmt, data, pos[0])[0]
        pos[0] += struct.calcsize(fmt)
        return value

    version = take('B')
    take('B')
    orbits = [take('B') for _ in range(take('B'))]
    assert version == 3 and orbits == [1, 6, 16, 16, 40, 72, 72], (version, orbits)
    roots = [take('I') for _ in range(take('I')) if take('I') == 0 or True]
    groups = []
    for _ in range(take('I')):
        x, y = take('f'), take('f')
        take('I'), take('I'), take('B')
        nodes = []
        for _ in range(take('I')):
            node_id, orbit, index = take('I'), take('I'), take('I')
            links = [(take('I'), take('i'))[0] for _ in range(take('I'))]
            nodes.append((node_id, orbit, index, links))
        groups.append((x, y, nodes))
    assert pos[0] == len(data)
    return groups


def node_position(gx, gy, orbit, index):
    radius = ORBIT_RADII[orbit]
    count = [1, 6, 16, 16, 40, 72, 72][orbit]
    if count == 16:
        angle = ANGLES_16[index]
    elif count == 40:
        angle = ANGLES_40[index]
    else:
        angle = 360.0 * index / count
    a = math.radians(angle)
    return gx + radius * math.sin(a), gy - radius * math.cos(a)


# ---------------------------------------------------------------- stat descriptions

class Descriptions:
    """English stat description blocks: stat ids -> lines with value conditions."""

    def __init__(self, paths):
        self.by_stat = {}
        for path in paths:
            self.read(path)

    def read(self, path):
        lines = [l for l in open(path, encoding='utf-8').read().splitlines() if l.strip()]
        i = 0
        while i < len(lines):
            if lines[i].strip().startswith('description'):
                ids = lines[i + 1].split()[1:]
                count = int(lines[i + 2].strip())
                variants = []
                for k in range(count):
                    variants.append(self.parse_variant(lines[i + 3 + k], len(ids)))
                block = (ids, variants)
                for stat in ids:
                    self.by_stat.setdefault(stat, block)
                i += 3 + count
            else:
                i += 1

    @staticmethod
    def parse_variant(line, n):
        m = re.match(r'\s*(.*?)\s*"(.*)"\s*(.*)$', line)
        conditions = m.group(1).split()[:n]
        return conditions, m.group(2), m.group(3).split()

    @staticmethod
    def matches(condition, value):
        if condition == '#':
            return True
        if condition.startswith('!'):
            return value != int(condition[1:])
        if '|' in condition:
            low, high = condition.split('|')
            return (low == '#' or value >= int(low)) and (high == '#' or value <= int(high))
        return value == int(condition)

    def describe(self, values):
        """values: {stat id: value} -> list of English lines (stats with no line are skipped)."""
        lines = []
        done = set()
        for stat in values:
            if stat in done or stat not in self.by_stat:
                continue
            ids, variants = self.by_stat[stat]
            vals = [values.get(s, 0) for s in ids]
            done.update(ids)
            for conditions, text, handlers in variants:
                if all(self.matches(c, v) for c, v in zip(conditions, vals)):
                    lines.extend(self.format(text, vals, handlers).split('\\n'))
                    break
        return lines

    @staticmethod
    def format(text, vals, handlers):
        shown = [float(v) for v in vals]
        k = 0
        while k < len(handlers):
            name = handlers[k]
            if k + 1 < len(handlers) and handlers[k + 1].isdigit():
                idx = int(handlers[k + 1]) - 1
                k += 2
            else:
                k += 1
                continue
            if idx >= len(shown):
                continue
            v = shown[idx]
            if name == 'negate':
                v = -v
            elif name == 'negate_and_double':
                v = -2 * v
            elif name == 'double':
                v = 2 * v
            elif name in ('divide_by_one_hundred', 'divide_by_one_hundred_2dp', 'divide_by_one_hundred_2dp_if_required'):
                v = v / 100
            elif name in ('divide_by_ten_0dp', 'divide_by_ten_1dp', 'divide_by_ten_1dp_if_required'):
                v = v / 10
            elif name in ('per_minute_to_per_second', 'per_minute_to_per_second_0dp', 'per_minute_to_per_second_1dp',
                          'per_minute_to_per_second_2dp', 'per_minute_to_per_second_2dp_if_required'):
                v = v / 60
            elif name in ('milliseconds_to_seconds', 'milliseconds_to_seconds_0dp', 'milliseconds_to_seconds_1dp',
                          'milliseconds_to_seconds_2dp', 'milliseconds_to_seconds_2dp_if_required'):
                v = v / 1000
            elif name == 'deciseconds_to_seconds':
                v = v / 10
            elif name == 'multiplicative_damage_modifier':
                v = v + 100
            elif name == 'times_twenty':
                v = v * 20
            elif name == '30%_of_value':
                v = v * 0.3
            elif name == '60%_of_value':
                v = v * 0.6
            shown[idx] = v

        def number(v, plus):
            s = ('%d' % round(v)) if abs(v - round(v)) < 1e-6 else ('%.2f' % v).rstrip('0').rstrip('.')
            return ('+' + s) if plus and v >= 0 else s

        def replace(m):
            idx = int(m.group(1)) if m.group(1) else 0
            plus = m.group(2) == ':+d'
            return number(shown[idx], plus) if idx < len(shown) else m.group(0)

        counter = [0]

        def replace_empty(m):
            idx = counter[0]
            counter[0] += 1
            return number(shown[idx], False) if idx < len(shown) else ''

        text = re.sub(r'\{(\d+)(:\+?d)?\}', replace, text)
        text = re.sub(r'\{\}', replace_empty, text)
        return text.replace('%%', '%')


# ---------------------------------------------------------------- export

def read_csv(name):
    with open(os.path.join(TABLES, name), encoding='utf-8', newline='') as f:
        return list(csv.DictReader(f))


def numbers(text):
    return [int(v) for v in re.findall(r'-?\d+', text)]


def main():
    out = sys.argv[1]
    os.makedirs(os.path.join(out, 'tree'), exist_ok=True)
    passives = {}
    for row in read_csv('passiveskills.csv'):
        passives.setdefault(int(row['PassiveSkillGraphId']), row)
    stat_ids = [row['Id'] for row in read_csv('stats.csv')]
    classes = [CLASS_NAMES[row['Name']] for row in read_csv('characters.csv')]
    desc = Descriptions([os.path.join(RAW, 'passive_desc.txt'), os.path.join(RAW, 'stat_desc.txt')])

    groups = read_graph()
    kept = {}
    group_of = {}
    unmapped = Counter()
    icons = set()
    lines = {}
    for g, (gx, gy, nodes) in enumerate(groups):
        for node_id, orbit, index, links in nodes:
            row = passives.get(node_id)
            if row is None or row['AscendancyKey'] or row['IsProxyPassive'] == 'true' \
                    or row['IsJustIcon'] == 'true' or row['IsMultipleChoiceOption'] == 'true' \
                    or row['IsExpansion'] == 'true':
                continue
            values = {}
            for k, stat in enumerate(numbers(row['Stats'])):
                values[stat_ids[stat]] = int(row['Stat%dValue' % (k + 1)]) if k < 5 else 0
            text = desc.describe(values)
            mods = []
            for stat, value in values.items():
                mapped = MAPPING.get(stat)
                if mapped is None:
                    unmapped[stat] += 1
                    continue
                for target, kind, scale in (mapped if isinstance(mapped, list) else [mapped]):
                    mods.append('%s:%s:%g' % (target, kind, value * scale))
            character = numbers(row['Characters'])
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
            x, y = node_position(gx, gy, orbit, index)
            icon = os.path.splitext(os.path.basename(row['Icon_DDSFile']))[0].lower()
            kept[node_id] = (g, orbit, x, y, kind, icon, links, row['Icon_DDSFile'])
            group_of[node_id] = g
            name = row['Name'] if kind != 'START' else classes[character[0]]
            lines[node_id] = ('N\t%d\t%d\t%d\t%.1f\t%.1f\t%s\t%s\t%s\t%s\t%s' % (
                node_id, g, orbit, x, y, kind, icon or '-', name.replace('\t', ' '),
                '|'.join(text).replace('\t', ' ') or '-', ';'.join(mods) or '-'))

    # Links between kept nodes (each once); none to masteries or class starts of ascendancies.
    links = set()
    for node_id, (g, orbit, x, y, kind, icon, others, _) in kept.items():
        for other in others:
            if other in kept and other != node_id and kept[other][4] != 'MASTERY' and kind != 'MASTERY':
                links.add((min(node_id, other), max(node_id, other)))
    # Keep only what can be reached from a class start (drops league and cluster jewel nodes
    # that sit outside the main tree).
    neighbours = {}
    for a, b in links:
        neighbours.setdefault(a, []).append(b)
        neighbours.setdefault(b, []).append(a)
    reached = {n for n, v in kept.items() if v[4] == 'START'}
    todo = list(reached)
    while todo:
        for other in neighbours.get(todo.pop(), []):
            if other not in reached:
                reached.add(other)
                todo.append(other)
    kept = {n: v for n, v in kept.items() if n in reached}
    links = {(a, b) for a, b in links if a in reached and b in reached}
    group_of = {n: g for n, g in group_of.items() if n in reached}
    for n, v in kept.items():
        if v[4] != 'START' and v[5]:
            icons.add(v[7])
    group_lines = []
    used_groups = sorted(set(group_of.values()))
    for g in used_groups:
        gx, gy, nodes = groups[g]
        orbits = [kept[n][1] for n, *_ in nodes if n in kept and kept[n][4] not in ('MASTERY', 'START')]
        biggest = max(orbits, default=0)
        background = {1: 'S', 2: 'M', 3: 'L'}.get(biggest, '-')
        if any(kept[n][4] == 'START' for n, *_ in nodes if n in kept):
            background = '-'
        group_lines.append('G\t%d\t%.1f\t%.1f\t%s' % (g, gx, gy, background))

    with open(os.path.join(out, 'tree', 'passive_tree.txt'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('# PoE 1 passive skill tree, exported from the game files by export_passive_tree.py.\n')
        f.write('# G <group> <x> <y> <background S/M/L/->\n')
        f.write('# N <id> <group> <orbit> <x> <y> <kind> <icon> <name> <lines split by |> '
                '<modifiers STAT:FLAT|INCREASED|MORE:value split by ;>\n')
        f.write('# L <id> <id>   (a link between two nodes)\n')
        f.write('# Orbit radii: %s\n' % ' '.join(map(str, ORBIT_RADII)))
        for line in group_lines + [lines[n] for n in kept]:
            f.write(line + '\n')
        for a, b in sorted(links):
            f.write('L\t%d\t%d\n' % (a, b))

    with open(os.path.join(out, 'tree', 'experience.txt'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('# Total experience needed to reach each level (ExperienceLevels table).\n')
        for row in read_csv('experiencelevels.csv'):
            f.write('%s %s\n' % (row['Level'], row['Experience']))
    with open(os.path.join(out, 'tree', 'monster_experience.txt'), 'w', encoding='utf-8', newline='\n') as f:
        f.write('# Base experience of a monster of each level (DefaultMonsterStats table), before the\n')
        f.write('# monster type multiplier (Drowned: 90%) and the level difference penalty.\n')
        for row in read_csv('defaultmonsterstats.csv'):
            f.write('%s %s\n' % (row['DisplayLevel'], row['Experience']))
    with open(os.path.join(ROOT, 'out', 'tree_icons.txt'), 'w', encoding='utf-8') as f:
        f.write('\n'.join(sorted(icons)) + '\n')

    kinds = Counter(v[4] for v in kept.values())
    print('nodes', len(kept), dict(kinds), 'groups', len(used_groups), 'links', len(links), 'icons', len(icons))
    print('most common stats with no effect yet:')
    for stat, n in unmapped.most_common(40):
        print('  ', n, stat)


if __name__ == '__main__':
    main()
