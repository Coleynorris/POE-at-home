"""Cut named pieces of the game's UI atlas into PNGs (for resources/poe/ui/...).

    python scripts/cut_ui_piece.py <out_folder> <PieceName> [<PieceName> ...]
    python scripts/cut_ui_piece.py --find <regex>          (list matching piece names)

A piece name is the part after "Art/2DArt/UIImages/InGame/" in out/ui/uiimages1.txt,
e.g. EntityFrameRareLeft. A full name ("Art/2DArt/UIImages/...") works too.
If the atlas page isn't in out/art yet, it is dumped from the local install first
(read-only; PoE must be closed). Each piece is saved as <out_folder>/<short name>.png.
"""
import os
import re
import subprocess
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ART = os.path.join(ROOT, 'out', 'art')
INDEX = os.path.join(ROOT, 'out', 'ui', 'uiimages1.txt')
TOOL = os.path.join(ROOT, 'tool', 'poe_data_tools.exe')
STEAM = r'C:\Program Files (x86)\Steam\steamapps\common\Path of Exile'
PREFIX = 'Art/2DArt/UIImages/InGame/'


def read_index():
    pieces = {}
    pattern = re.compile(r'"([^"]+)" "([^"]+)" (\d+) (\d+) (\d+) (\d+)')
    with open(INDEX, encoding='utf-8') as f:
        for line in f:
            m = pattern.match(line.strip())
            if m:
                pieces[m.group(1)] = (m.group(2), *map(int, m.groups()[2:]))
    return pieces


def page(dds):
    png = os.path.join(ART, os.path.splitext(dds.lower())[0] + '.png')
    if not os.path.exists(png):
        subprocess.run([TOOL, '-p', '1', '--steam', STEAM, 'dump-art', ART, dds.lower()], check=True)
    return Image.open(png).convert('RGBA')


def main():
    if len(sys.argv) >= 3 and sys.argv[1] == '--find':
        rx = re.compile(sys.argv[2], re.I)
        for name, (dds, x1, y1, x2, y2) in read_index().items():
            if rx.search(name):
                print(f'{name}  {dds}  {x2 - x1 + 1}x{y2 - y1 + 1}')
        return
    if len(sys.argv) < 3:
        sys.exit(__doc__)
    out = sys.argv[1]
    os.makedirs(out, exist_ok=True)
    pieces = read_index()
    for name in sys.argv[2:]:
        full = name if name.startswith('Art/') else PREFIX + name
        if full not in pieces:
            sys.exit(f'not in the atlas index: {full} (try --find)')
        dds, x1, y1, x2, y2 = pieces[full]
        short = full.rsplit('/', 1)[1]
        page(dds).crop((x1, y1, x2 + 1, y2 + 1)).save(os.path.join(out, short + '.png'), optimize=True)
        print(f'{short}.png  {x2 - x1 + 1}x{y2 - y1 + 1}  from {dds}')


if __name__ == '__main__':
    main()
