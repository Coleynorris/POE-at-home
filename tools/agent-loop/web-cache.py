"""The reviewers' web access, through the loop's on-disk cache (runs/.web-cache).

Uses deepseek-review.py's own fetchers, so every reviewer shares one cache: a page, a search
or a picture that any review downloaded once is read from disk afterwards (next attempt, next
feature, other reviewer) instead of being fetched again. poewiki.net pages are read through
the Fandom wiki's API (both wikis refuse scripts on their normal pages).

  python -X utf8 tools/agent-loop/web-cache.py search "<query>"      wiki pages + pictures (URLs)
  python -X utf8 tools/agent-loop/web-cache.py page <url>            page text + its picture URLs
  python -X utf8 tools/agent-loop/web-cache.py image <url>           saves a small JPEG, prints its path (open it with Read)
  python -X utf8 tools/agent-loop/web-cache.py zoom <png> x y w h    crops a screenshot, prints the crop's path

Writes only under runs/ (ignored by git).
"""
import hashlib
import importlib.util
import io
import os
import sys

sys.dont_write_bytecode = True   # a .pyc written into the repo would make the loop discard the review
HERE = os.path.dirname(os.path.abspath(__file__))
spec = importlib.util.spec_from_file_location('deepseek_review', os.path.join(HERE, 'deepseek-review.py'))
ds = importlib.util.module_from_spec(spec)
spec.loader.exec_module(ds)
Image = ds.Image

VIEW_DIR = os.path.join(ds.CACHE_DIR, 'view')
MAX_SIDE = 1280   # a picture costs tokens by its size: this is enough to judge a game UI
MAX_CHARS = 12_000


def save_jpeg(image, name):
    os.makedirs(VIEW_DIR, exist_ok=True)
    path = os.path.join(VIEW_DIR, name + '.jpg')
    if not os.path.isfile(path):
        image = image.convert('RGB')
        if max(image.size) > MAX_SIDE:
            image.thumbnail((MAX_SIDE, MAX_SIDE))
        image.save(path, 'JPEG', quality=88)
    return path


def main(argv):
    if len(argv) < 2:
        print(__doc__)
        return 2
    command, rest = argv[0], argv[1:]
    try:
        if command == 'search':
            print(ds.web_search(' '.join(rest)))
        elif command == 'page':
            text = ds.fetch_page(rest[0])
            print(text if len(text) <= MAX_CHARS else text[:MAX_CHARS] + '\n... (cut)')
        elif command == 'image':
            url = rest[0]
            name = hashlib.sha1(url.encode('utf-8')).hexdigest()
            cached = os.path.join(VIEW_DIR, name + '.jpg')
            if not os.path.isfile(cached):
                data, _, _ = ds.download(url)
                save_jpeg(Image.open(io.BytesIO(data)), name)
            print(cached)
        elif command == 'zoom':
            path, x, y, w, h = rest[0], *(int(v) for v in rest[1:5])
            image = Image.open(path)
            left, top = max(0, x), max(0, y)
            crop = image.crop((left, top, min(image.width, left + max(1, w)), min(image.height, top + max(1, h))))
            scale = min(3.0, 900 / max(crop.size))   # small areas enlarged so text is readable
            if scale > 1:
                crop = crop.resize((int(crop.width * scale), int(crop.height * scale)), Image.LANCZOS)
            key = hashlib.sha1(f'{os.path.abspath(path)}|{os.path.getmtime(path)}|{x},{y},{w},{h}'.encode()).hexdigest()
            print(save_jpeg(crop, 'zoom-' + key))
        else:
            print(__doc__)
            return 2
    except Exception as error:   # a failed fetch is an answer, not a crash: the review carries on
        print(f'{command} failed: {error}')
        return 1
    return 0


if __name__ == '__main__':
    sys.exit(main(sys.argv[1:]))
