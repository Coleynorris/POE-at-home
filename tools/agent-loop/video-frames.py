"""Still frames from real gameplay videos (YouTube), for comparing the game with what players saw.

  python -X utf8 tools/agent-loop/video-frames.py search "<query>" [count]
      lists videos: id, length, upload date, title (newest PoE 1 footage is the closest match)
  python -X utf8 tools/agent-loop/video-frames.py frames <video id or url> <start> <end> [every]
      downloads only that part (at most 1080p) and saves one frame every <every> seconds (default 2)
      as a JPEG at most 1568 px wide (a full-size PNG frame is over 1 MB, and a few of those in one
      request stall a session's connection); start and end are seconds or m:ss; prints the paths
      (open them with Read)

Writes only under runs/.web-cache/video (ignored by git), and reuses frames already saved there.
Only PoE 1 footage of the same place counts: say in your summary which video and time each
reference frame comes from.
"""
import glob
import json
import os
import shutil
import subprocess
import sys

sys.dont_write_bytecode = True   # a .pyc written into the repo would make the loop discard the review
HERE = os.path.dirname(os.path.abspath(__file__))
OUT = os.path.join(HERE, 'runs', '.web-cache', 'video')
MAX_WIDTH = 1568   # the API scales anything larger down to this anyway
PACKAGES = os.path.join(os.environ.get('LOCALAPPDATA', ''), 'Microsoft', 'WinGet', 'Packages')


def tool(name):
    found = shutil.which(name)
    if found:
        return found
    hits = glob.glob(os.path.join(PACKAGES, '*', '**', name + '.exe'), recursive=True)
    if not hits:
        sys.exit(f'{name} is not installed (winget install yt-dlp.yt-dlp / Gyan.FFmpeg)')
    return hits[0]


def seconds(text):
    parts = [float(p) for p in str(text).split(':')]
    total = 0.0
    for p in parts:
        total = total * 60 + p
    return total


def shrink(folder):
    """JPEG copies (at most MAX_WIDTH wide) of a folder's PNG frames; returns their paths."""
    from PIL import Image
    saved = []
    for path in sorted(glob.glob(os.path.join(folder, '*.png'))):
        out = os.path.splitext(path)[0] + '.jpg'
        with Image.open(path) as image:
            image = image.convert('RGB')
            if image.width > MAX_WIDTH:
                image = image.resize((MAX_WIDTH, round(image.height * MAX_WIDTH / image.width)), Image.LANCZOS)
            image.save(out, 'JPEG', quality=85)
        saved.append(out)
    return saved


def search(query, count=8):
    out = subprocess.run([tool('yt-dlp'), '--flat-playlist', '-J', f'ytsearch{count}:{query}'],
                         capture_output=True, text=True, encoding='utf-8')
    if out.returncode != 0:
        sys.exit(out.stderr.strip()[-800:])
    for entry in json.loads(out.stdout).get('entries', []):
        length = entry.get('duration') or 0
        print(f"{entry.get('id')}  {int(length) // 60}:{int(length) % 60:02d}  "
              f"{entry.get('upload_date') or '?'}  {entry.get('title')}")


def frames(video, start, end, every=2.0):
    video_id = video.split('v=')[-1].split('&')[0].rsplit('/', 1)[-1]
    url = video if video.startswith('http') else f'https://www.youtube.com/watch?v={video_id}'
    start, end, every = seconds(start), seconds(end), float(every)
    folder = os.path.join(OUT, video_id, f'{int(start)}-{int(end)}-{every:g}')
    saved = sorted(glob.glob(os.path.join(folder, '*.jpg')))
    if not saved and glob.glob(os.path.join(folder, '*.png')):
        saved = shrink(folder)   # frames saved as PNG by an earlier version
    if not saved:
        os.makedirs(folder, exist_ok=True)
        clip = os.path.join(folder, 'clip.mp4')
        ffmpeg = tool('ffmpeg')
        got = subprocess.run([tool('yt-dlp'), '-q', '--no-playlist', '-f', 'bv*[height<=1080][ext=mp4]/bv*[height<=1080]',
                              '--download-sections', f'*{start}-{end}', '--ffmpeg-location', os.path.dirname(ffmpeg),
                              '-o', clip, '--force-overwrites', url], capture_output=True, text=True, encoding='utf-8')
        if got.returncode != 0 or not os.path.exists(clip):
            sys.exit(got.stderr.strip()[-800:] or 'download failed')
        subprocess.run([ffmpeg, '-loglevel', 'error', '-i', clip, '-vf', f"fps=1/{every},scale='min({MAX_WIDTH},iw)':-2",
                        '-q:v', '3', os.path.join(folder, 'f%03d.jpg')], check=True)
        os.remove(clip)
        saved = sorted(glob.glob(os.path.join(folder, '*.jpg')))
    for i, path in enumerate(saved):
        print(f'{path}  (t = {start + i * every:.0f} s)')


if __name__ == '__main__':
    if len(sys.argv) >= 3 and sys.argv[1] == 'search':
        search(sys.argv[2], int(sys.argv[3]) if len(sys.argv) > 3 else 8)
    elif len(sys.argv) >= 5 and sys.argv[1] == 'frames':
        frames(*sys.argv[2:6])
    else:
        sys.exit(__doc__)
