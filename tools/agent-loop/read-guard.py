"""Keeps big pictures out of a Claude session's requests.

A few multi-MB PNGs in one request stall the connection for about 20 minutes and then drop it
(ECONNRESET), and every picture a session opens is sent again with each later request. The loop
registers this script as a PreToolUse hook on the Read tool (run-loop.ps1 writes the settings file).

  hook mode (no argument): the tool call arrives as JSON on stdin. A picture over 1 MB is not
      opened: a JPEG copy at most 1568 px wide is saved under runs/.small and the session is told
      to open that instead (exit code 2 refuses the call and shows the message to Claude).
      Anything else passes (exit code 0). An error in this script never blocks a Read (exit code 0).
  python -X utf8 tools/agent-loop/read-guard.py copy [--to <folder>] <picture> [...]
      prints the path of a small copy of each picture (the picture's own path when it is small).
      With --to the copies go to that folder, named <the picture's folder>_<its name>.jpg.
"""
import hashlib
import json
import os
import sys

sys.dont_write_bytecode = True
HERE = os.path.dirname(os.path.abspath(__file__))
SMALL = os.path.join(HERE, 'runs', '.small')
LIMIT_BYTES = 1024 * 1024
MAX_WIDTH = 1568      # the API scales anything larger down to this anyway
QUALITY = 85
PICTURES = ('.png', '.bmp', '.jpg', '.jpeg', '.gif', '.webp', '.tif', '.tiff')


def is_big_picture(path):
    return path.lower().endswith(PICTURES) and os.path.isfile(path) and os.path.getsize(path) > LIMIT_BYTES


def small_copy(path, folder=None):
    """The path of a JPEG copy at most MAX_WIDTH wide (made once, then reused)."""
    from PIL import Image
    stat = os.stat(path)
    name = os.path.splitext(os.path.basename(path))[0]
    if folder:
        out = os.path.join(folder, f'{os.path.basename(os.path.dirname(os.path.abspath(path)))}_{name}.jpg')
        if os.path.exists(out) and os.path.getmtime(out) >= stat.st_mtime:
            return out
    else:
        key = hashlib.sha1(f'{os.path.abspath(path).lower()}|{stat.st_size}|{int(stat.st_mtime)}'.encode('utf-8')).hexdigest()[:10]
        out = os.path.join(SMALL, f'{name}-{key}.jpg')
        if os.path.exists(out):
            return out
    os.makedirs(os.path.dirname(out), exist_ok=True)
    with Image.open(path) as image:
        image = image.convert('RGB')
        if image.width > MAX_WIDTH:
            image = image.resize((MAX_WIDTH, round(image.height * MAX_WIDTH / image.width)), Image.LANCZOS)
        image.save(out, 'JPEG', quality=QUALITY)
    return out


def hook():
    try:
        call = json.loads(sys.stdin.buffer.read().decode('utf-8', 'replace') or '{}')
        if call.get('tool_name') != 'Read':
            return 0
        path = (call.get('tool_input') or {}).get('file_path') or ''
        if not is_big_picture(path):
            return 0
        copy = small_copy(path)
    except Exception:
        return 0    # never block a Read because of this script
    megabytes = os.path.getsize(path) / LIMIT_BYTES
    sys.stderr.write(
        f'Not opened: {path} is {megabytes:.1f} MB, and a picture that big stalls the connection. '
        f'A smaller copy of the whole picture is here, open it instead: {copy}\n'
        'To see one area at full detail, cut it out (crop.py for the implementer, '
        '`web-cache.py zoom` for a reviewer) and open the crop.\n')
    return 2


def main(argv):
    if len(argv) >= 2 and argv[0] == 'copy':
        folder = None
        paths = argv[1:]
        if paths[0] == '--to' and len(paths) >= 2:
            folder, paths = os.path.abspath(paths[1]), paths[2:]
        for path in paths:
            try:
                print(small_copy(path, folder) if is_big_picture(path) else path)
            except Exception as error:
                print(path)
                sys.stderr.write(f'read-guard: no copy of {path}: {error}\n')
        return 0
    if argv:
        sys.stderr.write(__doc__)
        return 1
    return hook()


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
