"""Turns the passive node icons (dumped by dump-art from out/tree_icons.txt) into small PNGs.

Each icon is saved at the size it has on the tree screen at its largest zoom: normal nodes
32 px, notables 48 px, keystones 66 px (an icon used by several kinds gets the largest).

    python scripts/export_tree_icons.py <game resources folder>
"""
import os
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
SIZES = {'NORMAL': 32, 'NOTABLE': 48, 'KEYSTONE': 66}


def main():
    res = sys.argv[1]
    folder = os.path.join(res, 'poe', 'tree', 'icons')
    os.makedirs(folder, exist_ok=True)
    wanted = {}
    with open(os.path.join(res, 'tree', 'passive_tree.txt'), encoding='utf-8') as f:
        for line in f:
            parts = line.rstrip('\n').split('\t')
            if parts[0] == 'N' and parts[6] in SIZES and parts[7] != '-':
                wanted[parts[7]] = max(wanted.get(parts[7], 0), SIZES[parts[6]])
    paths = {}
    with open(os.path.join(ROOT, 'out', 'tree_icons.txt'), encoding='utf-8') as f:
        for line in f:
            line = line.strip()
            if line:
                name = os.path.splitext(os.path.basename(line))[0].lower()
                paths[name] = os.path.join(ROOT, 'out', 'art', os.path.splitext(line.lower())[0] + '.png')
    for name, size in wanted.items():
        image = Image.open(paths[name]).convert('RGBA').resize((size, size), Image.LANCZOS)
        image.save(os.path.join(folder, name + '.png'), optimize=True)
    print(len(wanted), 'icons')


if __name__ == '__main__':
    main()
