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
import html
import io
import json
import os
import re
import sys
import time
import urllib.error
import urllib.request

from PIL import Image

MAX_INLINE_CHARS = 150_000
MAX_TOOL_CHARS = 30_000
MAX_ROUNDS = 40
MAX_DOWNLOAD = 15 * 1024 * 1024
USER_AGENT = 'Mozilla/5.0 (agent-loop reviewer)'

FUNCTIONS = [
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
WEB_SEARCH = {'type': 'deepseek_web_search'}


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


def download(url):
    if not re.match(r'(?i)^https?://', url or ''):
        raise ValueError('only http(s) URLs')
    request = urllib.request.Request(url, headers={'User-Agent': USER_AGENT})
    with urllib.request.urlopen(request, timeout=60) as response:
        data = response.read(MAX_DOWNLOAD + 1)
        if len(data) > MAX_DOWNLOAD:
            raise ValueError('larger than 15 MB')
        return data, response.headers.get_content_charset() or 'utf-8', response.geturl()


def image_part(image, max_side=2048):
    image = image.convert('RGB')
    if max(image.size) > max_side:
        image.thumbnail((max_side, max_side))
    buffer = io.BytesIO()
    image.save(buffer, 'PNG')
    url = 'data:image/png;base64,' + base64.b64encode(buffer.getvalue()).decode('ascii')
    return {'type': 'image_url', 'image_url': {'url': url, 'detail': 'high'}}


def fetch_page(url):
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
        if name == 'fetch_page':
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


def first_message(prompt_path, inline_paths, shots):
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
    parts = [{'type': 'text', 'text': text + '\n\n---\n## The screenshots of this build (1920x1080)'}]
    for name, path in shots.items():
        parts.append({'type': 'text', 'text': f'Screenshot {name}:'})
        parts.append(image_part(Image.open(path), max_side=1920))
    return {'role': 'user', 'content': parts}


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument('--prompt')
    parser.add_argument('--verdict')
    parser.add_argument('--repo', default='.')
    parser.add_argument('--model', default='deepseek-flash')
    parser.add_argument('--inline', nargs='*', default=[])
    parser.add_argument('--shots', nargs='*', default=[])
    parser.add_argument('--timeout-min', type=float, default=45)
    parser.add_argument('--no-web-search', action='store_true')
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
    tools = FUNCTIONS + ([] if args.no_web_search else [WEB_SEARCH])
    deadline = time.time() + args.timeout_min * 60
    messages = [first_message(args.prompt, args.inline, shots)]
    model_name = args.model
    for round_number in range(1, MAX_ROUNDS + 1):
        if time.time() > deadline:
            sys.exit('DeepSeek: review timed out without a verdict')
        last_round = round_number == MAX_ROUNDS
        if last_round:
            messages.append({'role': 'user', 'content': 'No more tool calls: answer now with the verdict JSON only.'})
        body = {'model': args.model, 'messages': messages, 'max_tokens': 8000}
        if not last_round:
            body['tools'] = tools
        try:
            reply = call_api(base_url, key, body)
        except RuntimeError as error:
            # If this model or account doesn't offer DeepSeek's web search, go on without it.
            if WEB_SEARCH in tools and 'deepseek_web_search' in str(error):
                log(f'DeepSeek web search unavailable, continuing without it: {error}')
                tools = FUNCTIONS
                continue
            raise
        model_name = reply.get('model') or model_name
        message = reply['choices'][0]['message']
        calls = [c for c in (message.get('tool_calls') or []) if c.get('type', 'function') == 'function']
        kept = {'role': 'assistant', 'content': message.get('content') or ''}
        if message.get('reasoning_content'):
            kept['reasoning_content'] = message['reasoning_content']   # thinking mode needs it back during tool use
        if calls:
            kept['tool_calls'] = calls
        messages.append(kept)
        if not calls:
            break
        for call in calls:
            log(f"tool {call['function']['name']} {call['function'].get('arguments')}")
            messages.append({'role': 'tool', 'tool_call_id': call['id'], 'content': run_tool(args.repo, shots, call)})

    answer = messages[-1].get('content') or ''
    log(answer)
    try:
        verdict = parse_verdict(answer)
    except ValueError as error:
        messages.append({'role': 'user', 'content': f'That was not valid JSON ({error}). Answer with the verdict JSON object only.'})
        reply = call_api(base_url, key, {'model': args.model, 'messages': messages, 'max_tokens': 8000})
        answer = reply['choices'][0]['message'].get('content') or ''
        log(answer)
        verdict = parse_verdict(answer)
    verdict['reviewer'] = 'deepseek'
    verdict['model'] = model_name
    with open(args.verdict, 'w', encoding='utf-8') as f:
        json.dump(verdict, f, indent=2, ensure_ascii=False)
    log(f"verdict written: {args.verdict} ({verdict.get('verdict')}, fidelity {verdict.get('fidelity')})")


if __name__ == '__main__':
    main()
