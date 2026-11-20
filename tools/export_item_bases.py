"""Writes resources/item_bases.txt: every Act 1 gear base (DropLevel 1 to 13) of PoE 1 with its
numbers, from the tables dumped by poe_data_tools (C:/Projects/poe-extract/out/tables/data).

    python -X utf8 tools/export_item_bases.py [<tables dir>] [<out file>]

Run from the repo root. Reads BaseItemTypes, WeaponTypes, ArmourTypes, ShieldTypes and
ComponentAttributeRequirements; writes one tab-separated line per base. Prints the count per
item class to the console.
"""
import json
import os
import sys

TABLES = 'C:/Projects/poe-extract/out/tables/data'
OUT = 'resources/item_bases.txt'

# Item classes kept (T:itemclasses Id), in the order of the file.
WEAPON_CLASSES = ['One Hand Sword', 'Thrusting One Hand Sword', 'One Hand Axe', 'One Hand Mace', 'Dagger',
                  'Rune Dagger', 'Claw', 'Sceptre', 'Wand', 'Bow', 'Staff', 'Warstaff', 'Two Hand Sword',
                  'Two Hand Axe', 'Two Hand Mace']
OTHER_CLASSES = ['Body Armour', 'Helmet', 'Gloves', 'Boots', 'Shield', 'Belt', 'Ring', 'Amulet', 'Quiver']
CLASSES = WEAPON_CLASSES + OTHER_CLASSES
LOWEST_DROP_LEVEL = 1
HIGHEST_DROP_LEVEL = 13


def load(folder, table):
    with open(os.path.join(folder, table + '.datc64.json'), encoding='utf-8') as f:
        return json.load(f)


def ref_id(value):
    # A reference is {"TableName": ..., "Id": ...}; some tables give the Id as plain text.
    if value is None:
        return None
    return value['Id'] if isinstance(value, dict) else value


def ref_ids(value):
    # A list of references is {"TableName": ..., "Ids": [...]}, or [] when it is empty.
    return value['Ids'] if isinstance(value, dict) else list(value or [])


def by_base(rows):
    found = {}
    for number, row in enumerate(rows):
        found[ref_id(row['BaseItemTypesKey'])] = (number, row)
    return found


def kept(row):
    item_class = ref_id(row['ItemClassesKey'])
    if item_class not in CLASSES:
        return False
    if not LOWEST_DROP_LEVEL <= row['DropLevel'] <= HIGHEST_DROP_LEVEL:
        return False
    # Talismans are items of class Amulet too; they are not Act 1 amulets.
    return not (item_class == 'Amulet' and 'Talisman' in row['Id'])


def listed(values):
    return ','.join(values) if values else '-'


def main():
    folder = sys.argv[1] if len(sys.argv) > 1 else TABLES
    out = sys.argv[2] if len(sys.argv) > 2 else OUT
    bases = load(folder, 'baseitemtypes')
    weapons = by_base(load(folder, 'weapontypes'))
    armours = by_base(load(folder, 'armourtypes'))
    shields = by_base(load(folder, 'shieldtypes'))
    requirements = by_base(load(folder, 'componentattributerequirements'))

    lines = []
    counts = {name: 0 for name in CLASSES}
    for item_class in CLASSES:
        for number, row in enumerate(bases):
            if ref_id(row['ItemClassesKey']) != item_class or not kept(row):
                continue
            counts[item_class] += 1
            base_id = row['Id']
            weapon = weapons.get(base_id, (None, {}))
            armour = armours.get(base_id, (None, {}))
            shield = shields.get(base_id, (None, {}))
            requirement = requirements.get(base_id, (None, {}))
            implicits = ref_ids(row.get('Implicit_ModsKeys'))
            tag_ids = ref_ids(row.get('TagsKeys'))
            w = weapon[1]
            a = armour[1]
            fields = [
                'base', base_id, row['Name'], item_class, row['Width'], row['Height'], row['DropLevel'],
                listed(implicits), listed(tag_ids), ref_id(row.get('ItemVisualIdentity')) or '-',
                w.get('DamageMin', 0), w.get('DamageMax', 0), w.get('Speed', 0), w.get('Critical', 0),
                w.get('RangeMax', 0),
                a.get('ArmourMin', 0), a.get('ArmourMax', 0), a.get('EvasionMin', 0), a.get('EvasionMax', 0),
                a.get('EnergyShieldMin', 0), a.get('EnergyShieldMax', 0), a.get('IncreasedMovementSpeed', 0),
                shield[1].get('Block', 0),
                requirement[1].get('ReqStr', 0), requirement[1].get('ReqDex', 0), requirement[1].get('ReqInt', 0),
                'r%d,%s,%s,%s,%s' % (number, row_of(weapon), row_of(armour), row_of(shield), row_of(requirement)),
            ]
            lines.append('\t'.join(str(f) for f in fields))

    header = [
        "# Act 1 gear bases of PoE 1: every base of the item classes below with DropLevel %d to %d"
        % (LOWEST_DROP_LEVEL, HIGHEST_DROP_LEVEL),
        "# (talismans left out of the amulets). Written by tools/export_item_bases.py from the tables dumped",
        "# by poe_data_tools; do not edit by hand. Fields are separated by tabs; \"-\" is an empty list.",
        "#",
        "# base <Id> <Name> <class> <Width> <Height> <DropLevel> <implicit mods> <tags> <visual identity>",
        "#      <DamageMin> <DamageMax> <Speed ms> <Critical /100 %> <RangeMax>",
        "#      <ArmourMin> <ArmourMax> <EvasionMin> <EvasionMax> <EnergyShieldMin> <EnergyShieldMax>",
        "#      <IncreasedMovementSpeed> <Block> <ReqStr> <ReqDex> <ReqInt> <source rows>",
        "#   Id, Name, class (ItemClassesKey), Width, Height, DropLevel, implicit mods (Implicit_ModsKeys, T:mods Ids),",
        "#     tags (TagsKeys, T:tags Ids), visual identity (ItemVisualIdentity): T:baseitemtypes",
        "#   DamageMin, DamageMax, Speed, Critical, RangeMax: T:weapontypes (0 for anything not a weapon)",
        "#   ArmourMin .. IncreasedMovementSpeed: T:armourtypes (0 when the base has no row)",
        "#   Block: T:shieldtypes",
        "#   ReqStr, ReqDex, ReqInt: T:componentattributerequirements",
        "#   source rows: baseitemtypes row, then the weapontypes, armourtypes, shieldtypes and",
        "#     componentattributerequirements rows (\"-\" when the base has none)",
        "#",
        "# Bases per class: " + ', '.join('%s %d' % (c, counts[c]) for c in CLASSES),
        "# Total: %d" % sum(counts.values()),
    ]
    with open(out, 'w', encoding='utf-8', newline='\n') as f:
        f.write('\n'.join(header + lines) + '\n')
    for item_class in CLASSES:
        print('%-26s %d' % (item_class, counts[item_class]))
    print('total', sum(counts.values()), '->', out)


def row_of(found):
    return '-' if found[0] is None else 'r%d' % found[0]


if __name__ == '__main__':
    main()
