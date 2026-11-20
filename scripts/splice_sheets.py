"""Joins two renders of one animation into one sheet: frames before SWITCH from the first,
the rest from the second (e.g. Hillock's "extract": the sword in his shoulder, then in his
hand). Frames are lined up on the feet; the output uses the bigger frame size.

    python scripts/splice_sheets.py <first base> <second base> <switch frame> <out base>
(bases are paths without .png/.json/.properties, as written by make_sprites.py)
"""
import json
import sys

from PIL import Image


def main():
    first, second, switch, out = sys.argv[1], sys.argv[2], int(sys.argv[3]), sys.argv[4]
    a, b = json.load(open(first + '.json')), json.load(open(second + '.json'))
    assert a['frameCount'] == b['frameCount']
    left = max(a['anchorX'], b['anchorX'])
    top = max(a['anchorY'], b['anchorY'])
    width = left + max(a['frameWidth'] - a['anchorX'], b['frameWidth'] - b['anchorX'])
    height = top + max(a['frameHeight'] - a['anchorY'], b['frameHeight'] - b['anchorY'])
    count = a['frameCount']
    sheet = Image.new('RGBA', (width * count, height * 8), (0, 0, 0, 0))
    for info, base, frames in ((a, first, range(0, switch)), (b, second, range(switch, count))):
        image = Image.open(base + '.png').convert('RGBA')
        w, h = info['frameWidth'], info['frameHeight']
        for row in range(8):
            for column in frames:
                frame = image.crop((column * w, row * h, (column + 1) * w, (row + 1) * h))
                sheet.alpha_composite(frame, (column * width + left - info['anchorX'], row * height + top - info['anchorY']))
    sheet.save(out + '.png', optimize=True)
    info = dict(b, frameWidth=width, frameHeight=height, anchorX=left, anchorY=top)
    json.dump(info, open(out + '.json', 'w'), indent=2)
    with open(out + '.properties', 'w') as f:
        for key in ('frameWidth', 'frameHeight', 'frameCount', 'anchorX', 'anchorY', 'updatesPerFrame', 'looping'):
            value = info[key]
            f.write('%s=%s\n' % (key, str(value).lower() if isinstance(value, bool) else value))
    print(out, width, height, count)


if __name__ == '__main__':
    main()
