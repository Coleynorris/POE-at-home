"""Makes sprite sheets smaller: crops every frame to the area any frame of the sheet uses
(the feet position is moved to match), and can keep only one frame out of N (each kept
frame then shows N times longer, so the animation lasts as long).

    python scripts/trim_sheet.py <base> [<base> ...] [--keep-every N]
(base: path without .png/.properties, as written by make_sprites.py; files are replaced)
"""
import argparse

from PIL import Image


def read_properties(path):
    values = {}
    for line in open(path):
        if '=' in line:
            key, value = line.strip().split('=', 1)
            values[key] = value
    return values


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('bases', nargs='+')
    parser.add_argument('--keep-every', type=int, default=1)
    args = parser.parse_args()
    for base in args.bases:
        info = read_properties(base + '.properties')
        w, h, count = int(info['frameWidth']), int(info['frameHeight']), int(info['frameCount'])
        sheet = Image.open(base + '.png').convert('RGBA')
        kept = list(range(0, count, args.keep_every))
        box = None
        for row in range(8):
            for column in kept:
                b = sheet.crop((column * w, row * h, (column + 1) * w, (row + 1) * h)).getbbox()
                if b:
                    box = b if box is None else (min(box[0], b[0]), min(box[1], b[1]), max(box[2], b[2]), max(box[3], b[3]))
        left, top, right, bottom = box
        nw, nh = right - left, bottom - top
        out = Image.new('RGBA', (nw * len(kept), nh * 8), (0, 0, 0, 0))
        for row in range(8):
            for i, column in enumerate(kept):
                frame = sheet.crop((column * w + left, row * h + top, column * w + right, row * h + bottom))
                out.paste(frame, (i * nw, row * nh))
        out.save(base + '.png', optimize=True)
        info.update(frameWidth=nw, frameHeight=nh, frameCount=len(kept),
                    anchorX=int(info['anchorX']) - left, anchorY=int(info['anchorY']) - top,
                    updatesPerFrame=int(info['updatesPerFrame']) * args.keep_every)
        with open(base + '.properties', 'w') as f:
            for key, value in info.items():
                f.write('%s=%s\n' % (key, value))
        print(base, '%dx%d -> %dx%d, %d -> %d frames' % (w, h, nw, nh, count, len(kept)))


if __name__ == '__main__':
    main()
