"""Look up rows of a game data table dumped by poe_data_tools (read-only).

    python scripts/lookup.py <table> [<column>=<regex> ...] [--cols A,B,C] [--limit N]
    python scripts/lookup.py --dump <table> [<table> ...]   (dump tables missing from out/tables)

<table> is the lower-case file name without extension (e.g. mods, monstervarieties).
Filters match against the column's text (for references, the referenced row Id(s)), case
insensitive; all filters must match. <column>=<regex> searches; <column>==<value> needs an
exact value (one of the Ids for a list of references). Prints one JSON row per line.
Examples:
    python scripts/lookup.py mods Id=^MonsterRare2$
    python scripts/lookup.py monsterpacks WorldAreasKeys==1_1_1 --cols Id,MinCount,MaxCount
    python scripts/lookup.py words Wordlist=MONSTER_PREFIX SpawnWeight_Tags=zombie --cols Text
"""
import csv
import json
import os
import re
import subprocess
import sys

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
DATA = os.path.join(ROOT, 'out', 'tables', 'data')
TOOL = os.path.join(ROOT, 'tool', 'poe_data_tools.exe')
STEAM = r'C:\Program Files (x86)\Steam\steamapps\common\Path of Exile'


def dump(tables):
    globs = [f'data/{t}.datc64' for t in tables]
    subprocess.run([TOOL, '-p', '1', '--steam', STEAM, 'dump-tables', '--mode', 'json',
                    os.path.join(ROOT, 'out', 'tables')] + globs, check=True)


def load(table):
    js = os.path.join(DATA, table + '.datc64.json')
    if os.path.exists(js):
        with open(js, encoding='utf-8') as f:
            return json.load(f)
    cs = os.path.join(DATA, table + '.csv')
    if os.path.exists(cs):
        with open(cs, encoding='utf-8') as f:
            return list(csv.DictReader(f))
    sys.exit(f'{table} is not dumped yet: python scripts/lookup.py --dump {table}')


def text(value):
    if isinstance(value, dict):
        if 'Id' in value:
            return str(value['Id'])
        if 'Ids' in value:
            return ' '.join(map(str, value['Ids']))
    if isinstance(value, list):
        return ' '.join(text(v) for v in value)
    return str(value)


def main():
    args = sys.argv[1:]
    if not args:
        sys.exit(__doc__)
    if args[0] == '--dump':
        dump(args[1:])
        return
    table, cols, limit, filters = args[0], None, 50, []
    i = 1
    while i < len(args):
        if args[i] == '--cols':
            cols = args[i + 1].split(','); i += 2
        elif args[i] == '--limit':
            limit = int(args[i + 1]); i += 2
        elif '==' in args[i]:
            k, v = args[i].split('==', 1)
            filters.append((k, re.compile(r'(^| )' + re.escape(v) + r'( |$)', re.I))); i += 1
        else:
            k, v = args[i].split('=', 1); filters.append((k, re.compile(v, re.I))); i += 1
    shown = 0
    for n, row in enumerate(load(table)):
        if all(rx.search(text(row.get(k, ''))) for k, rx in filters):
            out = {'_row': n, **({c: row.get(c) for c in cols} if cols else row)}
            print(json.dumps(out, ensure_ascii=False))
            shown += 1
            if shown >= limit:
                print(f'... (stopped at --limit {limit})')
                break


if __name__ == '__main__':
    main()
