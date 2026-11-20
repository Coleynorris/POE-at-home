"""Crops a rectangle out of a PNG, optionally laying other crops on top, and saves it.

Usage:
    python -X utf8 crop.py <in.png> <out.png> <x> <y> <w> <h> [--over <in2.png> <x> <y>] ...

    <x> <y> <w> <h>        the rectangle of <in.png> to keep (pixels, origin top left)
    --over <png> <x> <y>   paste a rectangle of the same size from <png>, starting at <x> <y>,
                           on top (alpha blended); repeat for more layers
    --scale <w> <h>        resize the result (smooth) before saving

Example (a flask sheet is glass | second glass | liquid, each 80 px wide):
    crop.py sprint.png quicksilver_flask_empty.png 0 0 80 156
    crop.py sprint.png quicksilver_flask_liquid.png 156 0 80 156
    crop.py sprint.png quicksilver_flask.png 156 0 80 156 --over sprint.png 0 0
Never overwrites <in.png>.
"""
import os
import sys

from PIL import Image


def main(argv):
    if len(argv) < 6:
        print(__doc__)
        return 2
    src, out = argv[0], argv[1]
    x, y, w, h = (int(v) for v in argv[2:6])
    if os.path.abspath(src) == os.path.abspath(out):
        print('refused: <out.png> is the same file as <in.png>')
        return 2
    image = Image.open(src).convert('RGBA').crop((x, y, x + w, y + h))
    rest = argv[6:]
    scale = None
    while rest:
        if rest[0] == '--over' and len(rest) >= 4:
            layer = Image.open(rest[1]).convert('RGBA')
            lx, ly = int(rest[2]), int(rest[3])
            image = Image.alpha_composite(image, layer.crop((lx, ly, lx + w, ly + h)))
            rest = rest[4:]
        elif rest[0] == '--scale' and len(rest) >= 3:
            scale = (int(rest[1]), int(rest[2]))
            rest = rest[3:]
        else:
            print(f'unknown argument: {rest[0]}')
            return 2
    if scale:
        image = image.resize(scale, Image.LANCZOS)
    os.makedirs(os.path.dirname(os.path.abspath(out)), exist_ok=True)
    image.save(out)
    print(f'wrote {out} ({image.width}x{image.height})')
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
