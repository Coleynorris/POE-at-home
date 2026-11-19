"""DeepSeek reviewer for the agent loop (DeepSeek has no CLI, so this calls its API).

    python -X utf8 deepseek-review.py --prompt <filled prompt.md> --verdict <verdict.json>
        --repo <repo root> [--model deepseek-flash] [--inline <file> ...] [--shots <png> ...]
    python -X utf8 deepseek-review.py --ping        (checks the key and the model)

The API key comes from the DEEPSEEK_API_KEY environment variable. DeepSeek reviews the
visuals: it gets the prompt, the --inline text files, and the screenshots as images, and
can search the web (DeepSeek's own search tool), read a web page, look at an image from
the web, zoom into a screenshot and read a repository file. All of that is read-only.
Its final answer is the verdict JSON, which this script writes; the model writes nothing.
Needs Pillow (already used by our extraction scripts).
"""
import argparse
import base64
import hashlib
import html
import io
import json
import os
import re
import sys
import time
import urllib.error
import urllib.parse
import urllib.request

from PIL import Image

MAX_INLINE_CHARS = 150_000
MAX_TOOL_CHARS = 30_000
MAX_ROUNDS = 40
MAX_DOWNLOAD = 15 * 1024 * 1024
USER_AGENT = 'Mozilla/5.0 (agent-loop reviewer)'

FUNCTIONS = [
    {'type': 'function', 'function': {
        'name': 'web_search',
        'description': 'Search the Path of Exile wiki (pathofexile.fandom.com): matching pages, and pictures with '
                       'their URLs for view_image. Short queries work best, e.g. "minimap" or "rare monster".',
        'parameters': {'type': 'object', 'properties': {'query': {'type': 'string'}}, 'required': ['query']}}},
    {'type': 'function', 'function': {
        'name': 'fetch_page',
        'description': 'Read a web page (e.g. a poewiki.net page or a Reddit thread): its text, '
                       'followed by the URLs of the images on it.',
        'parameters': {'type': 'object', 'properties': {'url': {'type': 'string'}}, 'required': ['url']}}},
    {'type': 'function', 'function': {
        'name': 'view_image',
        'description': 'Look at an image from the web (a real Path of Exile 1 screenshot, a wiki picture). '
                       'Returns the image.',
        'parameters': {'type': 'object', 'properties': {'url': {'type': 'string'}}, 'required': ['url']}}},
    {'type': 'function', 'function': {
        'name': 'zoom_screenshot',
        'description': 'Zoom into part of one of this build\'s screenshots (all are 1920x1080) to read small '
                       'text or check alignment. x, y, width, height are in screenshot pixels.',
        'parameters': {'type': 'object', 'properties': {
            'name': {'type': 'string', 'description': 'screenshot file name, e.g. target_rare.png'},
            'x': {'type': 'integer'}, 'y': {'type': 'integer'},
            'width': {'type': 'integer'}, 'height': {'type': 'integer'}},
            'required': ['name', 'x', 'y', 'width', 'height']}}},
    {'type': 'function', 'function': {
        'name': 'read_file',
        'description': 'Read a text file of the repository (read-only), e.g. the Java code that draws what you '
                       'see. Paths are relative to the repository root.',
        'parameters': {'type': 'object', 'properties': {
            'path': {'type': 'string'},
            'start_line': {'type': 'integer', 'description': 'first line, 1-based (default 1)'},
            'max_lines': {'type': 'integer', 'description': 'default 400'}},
            'required': ['path']}}},
]
MAX_ANSWER_TOKENS = 32000   # a thinking model spends part of it on its reasoning


def log(text):
    print(text, flush=True)


def call_api(base_url, key, body, timeout=600):
    data = json.dumps(body).encode('utf-8')
    for attempt in range(4):
        request = urllib.request.Request(
            base_url.rstrip('/') + '/chat/completions', data=data,
            headers={'Content-Type': 'application/json', 'Authorization': 'Bearer ' + key})
        try:
            with urllib.request.urlopen(request, timeout=timeout) as response:
                return json.loads(response.read().decode('utf-8'))
        except urllib.error.HTTPError as error:
            detail = error.read().decode('utf-8', 'replace')
            # The loop's out-of-usage check looks for these words in the log.
            if error.code == 402:
                sys.exit(f'DeepSeek: out of credits (HTTP 402, insufficient balance): {detail}')
            if error.code == 401:
                sys.exit(f'DeepSeek: the API key was refused (HTTP 401): {detail}')
            if error.code in (429, 500, 502, 503) and attempt < 3:
                log(f'DeepSeek: HTTP {error.code}, retrying in {10 * (attempt + 1)} s')
                time.sleep(10 * (attempt + 1))
                continue
            if error.code == 429:
                sys.exit(f'DeepSeek: rate limit (HTTP 429): {detail}')
            raise RuntimeError(f'HTTP {error.code}: {detail}')
        except (urllib.error.URLError, TimeoutError) as error:
            if attempt < 3:
                log(f'DeepSeek: {error}, retrying')
                time.sleep(10)
                continue
            raise


# Pages and pictures from the web are kept on disk: the next review of the same feature
# (or the next attempt) reads them from there instead of downloading them again.
CACHE_DIR = os.path.join(os.path.dirname(os.path.abspath(__file__)), 'runs', '.web-cache')


def download(url):
    if not re.match(r'(?i)^https?://', url or ''):
        raise ValueError('only http(s) URLs')
    path = os.path.join(CACHE_DIR, hashlib.sha1(url.encode('utf-8')).hexdigest())
    if os.path.isfile(path) and os.path.isfile(path + '.json'):
        with open(path + '.json', encoding='utf-8') as f:
            meta = json.load(f)
        with open(path, 'rb') as f:
            return f.read(), meta['charset'], meta['final_url']
    data, charset, final_url = download_live(url)
    try:
        os.makedirs(CACHE_DIR, exist_ok=True)
        with open(path, 'wb') as f:
            f.write(data)
        with open(path + '.json', 'w', encoding='utf-8') as f:
            json.dump({'url': url, 'charset': charset, 'final_url': final_url}, f)
    except OSError:
        pass
    return data, charset, final_url


def download_live(url):
    request = urllib.request.Request(url, headers={'User-Agent': USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        data = response.read(MAX_DOWNLOAD + 1)
        if len(data) > MAX_DOWNLOAD:
            raise ValueError('larger than 15 MB')
        return data, response.headers.get_content_charset() or 'utf-8', response.geturl()


# Every request sends the whole conversation again, pictures included, and DeepSeek refuses
# a request over 48 MB (HTTP 413). The model sees each picture at about 1024 tokens anyway,
# so pictures go as good-quality JPEG (a tenth of a PNG), and only the last few web
# pictures stay in the conversation (see forget_old_images).
def image_part(image, max_side=1600):
    image = image.convert('RGB')
    if max(image.size) > max_side:
        image.thumbnail((max_side, max_side))
    buffer = io.BytesIO()
    image.save(buffer, 'JPEG', quality=90)
    url = 'data:image/jpeg;base64,' + base64.b64encode(buffer.getvalue()).decode('ascii')
    return {'type': 'image_url', 'image_url': {'url': url, 'detail': 'high'}}


# DeepSeek caches the start of a request that matches an earlier one (cache hits are much
# cheaper), so earlier messages are changed as rarely as possible: old web pictures are only
# dropped when the request gets too big, and then several at once.
KEEP_TOOL_IMAGES = 6
MAX_REQUEST_BYTES = 30 * 1024 * 1024


def forget_old_images(messages, keep=KEEP_TOOL_IMAGES):
    """Replaces all but the last `keep` pictures returned by tools with a note.
    Our screenshots, in the first message, always stay."""
    seen = 0
    for message in reversed(messages):
        if message.get('role') != 'tool' or not isinstance(message.get('content'), list):
            continue
        if any(part.get('type') == 'image_url' for part in message['content']):
            seen += 1
            if seen > keep:
                label = ' '.join(part.get('text', '') for part in message['content'] if part.get('type') == 'text')
                message['content'] = f'{label} (picture viewed earlier; removed to keep the request small: write down what you saw)'


def fetch_page(url):
    # Both wikis refuse scripts on their normal pages: read the Fandom copy through its API.
    wiki = re.match(r'(?i)^https?://(?:www\.)?(?:poewiki\.net|pathofexile\.fandom\.com)/wiki/([^?#]+)', url or '')
    if wiki:
        return fetch_wiki_page(urllib.parse.unquote(wiki.group(1)))
    data, charset, final_url = download(url)
    page = data.decode(charset, 'replace')
    images = []
    for src in re.findall(r'<img[^>]+?src="([^"]+)"', page, re.I):
        src = html.unescape(src)
        src = urllib.request.urljoin(final_url, src)
        if src not in images and not src.startswith('data:'):
            images.append(src)
    text = re.sub(r'(?is)<(script|style|noscript)\b.*?</\1>', ' ', page)
    text = html.unescape(re.sub(r'<[^>]+>', ' ', text))
    text = re.sub(r'\s+', ' ', text).strip()
    out = text[:MAX_TOOL_CHARS - 4000]
    return out + '\n\nImages on the page:\n' + '\n'.join(images[:60])


# General search engines and poewiki.net turn scripts away (bot checks), so the search goes
# to the Path of Exile wiki on Fandom through its MediaWiki API: pages, and pictures with
# their file URLs (ready for view_image).
WIKI = 'https://pathofexile.fandom.com'


def wiki_api(params):
    data, charset, _ = download(f'{WIKI}/api.php?format=json&' + urllib.parse.urlencode(params))
    return json.loads(data.decode(charset, 'replace'))


def fetch_wiki_page(title):
    parsed = wiki_api({'action': 'parse', 'page': title, 'prop': 'text|images', 'redirects': 1}).get('parse')
    if not parsed:
        return f'No wiki page "{title}" on {WIKI} (poewiki.net pages are read from that copy).'
    text = re.sub(r'(?is)<(script|style)\b.*?</\1>', ' ', parsed['text']['*'])
    text = re.sub(r'\s+', ' ', html.unescape(re.sub(r'<[^>]+>', ' ', text))).strip()
    images = []
    names = parsed.get('images', [])[:40]
    if names:
        info = wiki_api({'action': 'query', 'titles': '|'.join('File:' + n for n in names), 'prop': 'imageinfo', 'iiprop': 'url'})
        for page in info.get('query', {}).get('pages', {}).values():
            if (page.get('imageinfo') or [{}])[0].get('url'):
                images.append(f"{page['title']}: {page['imageinfo'][0]['url']}")
    return (f"{parsed['title']} ({WIKI}/wiki/{urllib.parse.quote(parsed['title'].replace(' ', '_'))})\n\n"
            + text[:MAX_TOOL_CHARS - 5000] + '\n\nPictures on the page:\n' + '\n'.join(images))


def web_search(query):
    q = urllib.parse.quote(str(query))
    lines = ['Wiki pages:']
    data, charset, _ = download(f'{WIKI}/api.php?action=query&list=search&format=json&srlimit=8&srsearch={q}')
    for hit in json.loads(data.decode(charset, 'replace')).get('query', {}).get('search', []):
        lines.append(f"- {hit['title']}: {WIKI}/wiki/{urllib.parse.quote(hit['title'].replace(' ', '_'))}")
    lines.append('Pictures:')
    data, charset, _ = download(f'{WIKI}/api.php?action=query&generator=search&gsrnamespace=6&gsrlimit=10'
                                f'&prop=imageinfo&iiprop=url&format=json&gsrsearch={q}')
    for page in json.loads(data.decode(charset, 'replace')).get('query', {}).get('pages', {}).values():
        info = (page.get('imageinfo') or [{}])[0]
        if info.get('url'):
            lines.append(f"- {page['title']}: {info['url']}")
    return '\n'.join(lines)


def view_image(url):
    data, _, _ = download(url)
    return [{'type': 'text', 'text': f'Image from {url}:'}, image_part(Image.open(io.BytesIO(data)))]


def zoom_screenshot(shots, name, x, y, width, height):
    path = shots.get(os.path.basename(str(name)))
    if not path:
        return f'No screenshot named {name}. They are: {", ".join(shots)}'
    image = Image.open(path)
    left, top = max(0, int(x)), max(0, int(y))
    right, bottom = min(image.width, left + max(1, int(width))), min(image.height, top + max(1, int(height)))
    crop = image.crop((left, top, right, bottom))
    scale = min(4.0, 1024 / max(crop.size))   # small areas are enlarged so text is readable
    if scale > 1:
        crop = crop.resize((int(crop.width * scale), int(crop.height * scale)), Image.LANCZOS)
    return [{'type': 'text', 'text': f'{name}, area x {left}-{right}, y {top}-{bottom} (enlarged x{max(scale, 1):.1f}):'},
            image_part(crop)]


def inside(repo, path):
    full = os.path.realpath(os.path.join(repo, path))
    root = os.path.realpath(repo)
    return full if os.path.commonpath([full, root]) == root else None


def read_file(repo, path, start_line=1, max_lines=400):
    full = inside(repo, path)
    if not full:
        return 'Refused: only files inside the repository can be read.'
    if not os.path.isfile(full):
        return f'No such file: {path}'
    with open(full, encoding='utf-8', errors='replace') as f:
        lines = f.readlines()
    start = max(1, int(start_line or 1))
    count = max(1, min(int(max_lines or 400), 2000))
    part = lines[start - 1:start - 1 + count]
    text = ''.join(f'{start + i}: {line}' for i, line in enumerate(part))
    if start - 1 + count < len(lines):
        text += f'\n... ({len(lines)} lines in all; ask for start_line {start + count} for more)'
    return text


def run_tool(repo, shots, call):
    """Returns the tool message content: a string, or a list of parts with an image."""
    name = call['function']['name']
    try:
        arguments = json.loads(call['function'].get('arguments') or '{}')
        if name == 'web_search':
            output = web_search(arguments.get('query', ''))
        elif name == 'fetch_page':
            output = fetch_page(arguments.get('url', ''))
        elif name == 'view_image':
            output = view_image(arguments.get('url', ''))
        elif name == 'zoom_screenshot':
            output = zoom_screenshot(shots, arguments.get('name', ''), arguments.get('x', 0), arguments.get('y', 0),
                                     arguments.get('width', 400), arguments.get('height', 300))
        elif name == 'read_file':
            output = read_file(repo, arguments.get('path', ''), arguments.get('start_line'), arguments.get('max_lines'))
        else:
            output = f'Unknown tool {name}'
    except Exception as error:   # a failed download or a bad call is reported to the model
        output = f'Tool error: {error}'
    if isinstance(output, str) and len(output) > MAX_TOOL_CHARS:
        output = output[:MAX_TOOL_CHARS] + '\n... (cut)'
    return output


def parse_verdict(text):
    start, end = text.find('{'), text.rfind('}')
    if start < 0 or end < start:
        raise ValueError('no JSON object in the answer')
    return json.loads(text[start:end + 1])


def previous_notes(path):
    """What DeepSeek found when it reviewed the last attempt of this feature: its research on
    the real game is reused instead of being done again."""
    if not path or not os.path.isfile(path):
        return ''
    try:
        with open(path, encoding='utf-8-sig') as f:
            old = parse_verdict(f.read())
    except (ValueError, OSError):
        return ''
    kept = {k: old.get(k) for k in ('verdict', 'fidelity', 'summary', 'region_comparison', 'inspected',
                                    'differences_from_game', 'instructions', 'bugs', 'references_used') if old.get(k)}
    return ('\n\n---\n## Your notes from reviewing the previous attempt of this feature\n'
            'You already researched the real game for this feature; your notes are below. Reuse them: '
            'they are what the real game looks like. Do not search or open real pictures again for what '
            'they already describe; open one only when you need a detail the notes lack. Spend your tool '
            'calls on this build instead (zoom into the screenshots, read the code), check each of your '
            'earlier instructions and bugs (done or not), and look for anything new.\n'
            '```json\n' + json.dumps(kept, indent=1, ensure_ascii=False)[:40000] + '\n```')


def first_message(prompt_path, inline_paths, shots, previous=''):
    with open(prompt_path, encoding='utf-8') as f:
        text = f.read()
    budget = MAX_INLINE_CHARS
    for path in inline_paths:
        if not path or not os.path.isfile(path):
            text += f'\n\n---\n## {path}\n(missing)'
            continue
        with open(path, encoding='utf-8', errors='replace') as f:
            content = f.read()
        if len(content) > budget:
            content = content[:max(budget, 0)] + '\n... (cut)'
        budget -= len(content)
        text += f'\n\n---\n## {path}\n```\n{content}\n```'
    text += previous_notes(previous)
    parts = [{'type': 'text', 'text': text + '\n\n---\n## The screenshots of this build (1920x1080)'}]
    for name, path in shots.items():
        parts.append({'type': 'text', 'text': f'Screenshot {name}:'})
        parts.append(image_part(Image.open(path), max_side=1920))   # our screenshots at full size
    return {'role': 'user', 'content': parts}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--prompt')
    parser.add_argument('--verdict')
    parser.add_argument('--repo', default='.')
    parser.add_argument('--model', default='deepseek-flash')
    parser.add_argument('--inline', nargs='*', default=[])
    parser.add_argument('--shots', nargs='*', default=[])
    parser.add_argument('--previous', default='', help="DeepSeek's verdict on the last attempt of this feature")
    parser.add_argument('--timeout-min', type=float, default=45)
    parser.add_argument('--ping', action='store_true')
    args = parser.parse_args()

    key = os.environ.get('DEEPSEEK_API_KEY')
    if not key:
        sys.exit('DEEPSEEK_API_KEY is not set')
    base_url = os.environ.get('DEEPSEEK_BASE_URL', 'https://api.deepseek.com')

    if args.ping:
        reply = call_api(base_url, key, {'model': args.model, 'max_tokens': 20,
                                         'messages': [{'role': 'user', 'content': 'Answer with the word ready.'}]}, 120)
        log(f"model {reply.get('model')}: {reply['choices'][0]['message'].get('content')!r}")
        return

    shots = {os.path.basename(p): p for p in args.shots if os.path.isfile(p)}
    deadline = time.time() + args.timeout_min * 60
    messages = [first_message(args.prompt, args.inline, shots, args.previous)]
    totals = {'in': 0, 'hit': 0, 'out': 0}
    model_name = args.model
    max_tokens = MAX_ANSWER_TOKENS

    def ask(with_tools):
        nonlocal max_tokens, model_name
        body = {'model': args.model, 'messages': messages, 'max_tokens': max_tokens}
        if with_tools:
            body['tools'] = FUNCTIONS
        size = len(json.dumps(body))
        keep_images = KEEP_TOOL_IMAGES
        while size > MAX_REQUEST_BYTES and keep_images >= 0:   # too big: forget old pictures, several at once
            forget_old_images(messages, keep_images)
            size = len(json.dumps(body))
            keep_images -= 2
        log(f'request {size / 1e6:.1f} MB')
        try:
            reply = call_api(base_url, key, body)
        except RuntimeError as error:
            if 'max_tokens' in str(error) and max_tokens > 8192:   # this model allows less
                max_tokens = 8192
                body['max_tokens'] = max_tokens
                reply = call_api(base_url, key, body)
            else:
                raise
        model_name = reply.get('model') or model_name
        choice = reply['choices'][0]
        message = choice['message']
        usage = reply.get('usage') or {}
        log(f"round: finish {choice.get('finish_reason')}, answer {len(message.get('content') or '')} chars, "
            f"reasoning {len(message.get('reasoning_content') or '')} chars, tool calls {len(message.get('tool_calls') or [])}, "
            f"tokens in {usage.get('prompt_tokens')} (cache hit {usage.get('prompt_cache_hit_tokens')}) out {usage.get('completion_tokens')}")
        totals['in'] += usage.get('prompt_tokens') or 0
        totals['hit'] += usage.get('prompt_cache_hit_tokens') or 0
        totals['out'] += usage.get('completion_tokens') or 0
        return choice, message

    def keep(message, calls):
        kept = {'role': 'assistant', 'content': message.get('content') or ''}
        if message.get('reasoning_content'):
            kept['reasoning_content'] = message['reasoning_content']   # thinking mode needs it back during tool use
        if calls:
            kept['tool_calls'] = calls
        messages.append(kept)

    answer = ''
    for round_number in range(1, MAX_ROUNDS + 1):
        if time.time() > deadline:
            sys.exit('DeepSeek: review timed out without a verdict')
        if round_number == MAX_ROUNDS:
            messages.append({'role': 'user', 'content': 'No more tool calls: answer now with the verdict JSON only.'})
        choice, message = ask(with_tools=round_number < MAX_ROUNDS)
        calls = message.get('tool_calls') or []
        keep(message, calls)
        if not calls:
            answer = message.get('content') or ''
            break
        for call in calls:
            log(f"tool {call['function']['name']} {call['function'].get('arguments')}")
            messages.append({'role': 'tool', 'tool_call_id': call['id'], 'content': run_tool(args.repo, shots, call)})

    log(answer)
    verdict = None
    for retry in range(3):
        try:
            verdict = parse_verdict(answer)
            break
        except ValueError:
            # The verdict is sometimes left in the reasoning, or the answer ran out of room.
            reasoning = messages[-1].get('reasoning_content') or ''
            try:
                verdict = parse_verdict(reasoning)
                log('verdict taken from the reasoning')
                break
            except ValueError:
                pass
            if retry == 2:
                sys.exit('DeepSeek: no verdict JSON after 3 tries (see the rounds above)')
            messages.append({'role': 'user', 'content': 'Your answer had no verdict JSON. Answer now with only the verdict JSON object '
                             'described in the prompt, no other text, and keep each field short.'})
            choice, message = ask(with_tools=False)
            keep(message, [])
            answer = message.get('content') or ''
            log(answer)
    log(f"total tokens: in {totals['in']} (cache hit {totals['hit']}), out {totals['out']}")
    verdict['reviewer'] = 'deepseek'
    verdict['model'] = model_name
    with open(args.verdict, 'w', encoding='utf-8') as f:
        json.dump(verdict, f, indent=2, ensure_ascii=False)
    log(f"verdict written: {args.verdict} ({verdict.get('verdict')}, fidelity {verdict.get('fidelity')})")


if __name__ == '__main__':
    main()
