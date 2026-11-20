"""Cuts the passive tree screen and experience bar pictures out of the game's UI atlas.

Reads out/ui/uiimages1.txt (atlas index) and the atlas pages dumped by
`poe_data_tools dump-art out/art .../uiimages/ingame/N.dds`, writes one PNG per piece
into the folder given (the game's resources/poe/ui/tree and resources/poe/ui/hud).

    python scripts/export_tree_art.py <tree output folder> <hud output folder>
"""
import os
import re
import sys

from PIL import Image

HERE = os.path.dirname(os.path.abspath(__file__))
ROOT = os.path.dirname(HERE)
ART = os.path.join(ROOT, 'out', 'art')
INDEX = os.path.join(ROOT, 'out', 'ui', 'uiimages1.txt')
PREFIX = 'Art/2DArt/UIImages/InGame/'

TREE = [
    'PassiveSkillScreenPassiveFrameNormal', 'PassiveSkillScreenPassiveFrameCanAllocate',
    'PassiveSkillScreenPassiveFrameActive',
    'PassiveSkillScreenNotableFrameNormal', 'PassiveSkillScreenNotableFrameCanAllocate',
    'PassiveSkillScreenNotableFrameActive',
    'PassiveSkillScreenKeystoneFrameNormal', 'PassiveSkillScreenKeystoneFrameCanAllocate',
    'PassiveSkillScreenKeystoneFrameActive',
    'PassiveSkillScreenJewelSocketNormal', 'PassiveSkillScreenJewelSocketCanAllocate',
    'PassiveSkillScreenJewelSocketActive',
    'PassiveSkillScreenGroupBackgroundSmall', 'PassiveSkillScreenGroupBackgroundMedium',
    'PassiveSkillScreenGroupBackgroundLargeHalf',
    'PassiveSkillScreenStartNodeBackgroundInactive',
    'PassiveSkillScreenPointsBackground', 'PassiveSkillScreenPassivePopupSeparator',
    'PassiveSkillScreenLineNormal', 'PassiveSkillScreenLineIntermediate', 'PassiveSkillScreenLineActive',
]
HUD = ['ExperienceBarBackground', 'ExperienceBarFill', 'ExperienceBarMarker',
       'GemLevelupButtonNormal', 'GemLevelupButtonHover']
# Start node backgrounds of each class (whole files, not in the atlas).
CLASSES = ['str', 'dex', 'int', 'strdex', 'strint', 'dexint', 'strdexint']


def read_index():
    pieces = {}
    pattern = re.compile(r'"([^"]+)" "([^"]+)" (\d+) (\d+) (\d+) (\d+)')
    with open(INDEX, encoding='utf-8') as f:
        for line in f:
            m = pattern.match(line.strip())
            if m:
                pieces[m.group(1)] = (m.group(2), *map(int, m.groups()[2:]))
    return pieces


def page(path, cache={}):
    png = os.path.join(ART, os.path.splitext(path.lower())[0] + '.png')
    if png not in cache:
        cache[png] = Image.open(png).convert('RGBA')
    return cache[png]


def half(image):
    """Tree pictures are saved at half size: the tree screen never zooms past 0.5."""
    return image.resize((max(1, image.width // 2), max(1, image.height // 2)), Image.LANCZOS)


def cut(pieces, name, folder, short, shrink=False):
    file, x1, y1, x2, y2 = pieces[PREFIX + name]
    image = page(file).crop((x1, y1, x2 + 1, y2 + 1))
    (half(image) if shrink else image).save(os.path.join(folder, short + '.png'), optimize=True)


def main():
    tree, hud = sys.argv[1], sys.argv[2]
    os.makedirs(tree, exist_ok=True)
    os.makedirs(hud, exist_ok=True)
    pieces = read_index()
    for name in TREE:
        cut(pieces, name, tree, name.replace('PassiveSkillScreen', ''), shrink='Points' not in name and 'Popup' not in name)
    for name in HUD:
        cut(pieces, name, hud, name)
    for c in CLASSES:
        src = os.path.join(ART, 'art/textures/interface/2d/2dart/uiimages/ingame/classes', c,
                           'passiveskillscreenstartnodebackground.png')
        half(Image.open(src).convert('RGBA')).save(os.path.join(tree, 'StartNode_' + c + '.png'), optimize=True)
    print('done')


if __name__ == '__main__':
    main()
