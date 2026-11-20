"""Render an animated .gltf model into a sprite sheet for the game engine.

Usage:
    python make_sprites.py <model.gltf> <out_dir> <name> <animation> [animation ...]
                           [--once ANIMATION ...] [--step 3] [--elevation 45]
                           [--pixels-per-metre 80]

One sheet per animation: <out_dir>/<name>_<animation>.png, with 8 rows in the order of
the engine's Facing enum (DOWN first) and one column per frame, plus a .json next to it
(and a .properties with the same values, for Java) holding the frame size, frame count,
the feet position inside a frame and the animation speed. That is the layout
Engine.SpriteSheet / Engine.DirectionalAnimation expect.

--once             : animations that play once (attack, death) instead of looping
--step             : keep one frame out of this many (PoE animations are 30 per second)
--elevation        : camera angle above the ground, in degrees
--pixels-per-metre : size on screen (a zombie is about 1.65 m tall)
"""
import argparse
import json
import os
import shutil
import subprocess
import sys
import tempfile

from PIL import Image

BLENDER = r"C:\Program Files (x86)\Steam\steamapps\common\Blender\blender.exe"
HERE = os.path.dirname(os.path.abspath(__file__))


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("model")
    parser.add_argument("out_dir")
    parser.add_argument("name")
    parser.add_argument("animations", nargs="*")
    parser.add_argument("--once", nargs="*", default=[])
    parser.add_argument("--step", type=int, default=3)
    parser.add_argument("--elevation", type=float, default=45)
    parser.add_argument("--pixels-per-metre", type=float, default=80)
    parser.add_argument("--blender", default=BLENDER)
    args = parser.parse_args()

    os.makedirs(args.out_dir, exist_ok=True)
    for animation in args.animations + args.once:
        frames_dir = tempfile.mkdtemp(prefix="sprites_")
        options = {
            "model": os.path.abspath(args.model),
            "animation": animation,
            "loop": animation not in args.once,
            "step": args.step,
            "elevation": args.elevation,
            "pixels_per_metre": args.pixels_per_metre,
            "frames_dir": frames_dir,
        }
        result = subprocess.run(
            [args.blender, "-b", "--factory-startup", "--python",
             os.path.join(HERE, "render_frames.py"), "--", json.dumps(options)],
            capture_output=True, text=True)
        info_path = os.path.join(frames_dir, "info.json")
        if not os.path.exists(info_path):
            sys.exit(f"Blender failed on {animation}:\n{result.stdout[-2000:]}\n{result.stderr[-2000:]}")
        info = json.load(open(info_path))

        width, height, count = info["frameWidth"], info["frameHeight"], info["frameCount"]
        sheet = Image.new("RGBA", (width * count, height * len(info["rows"])), (0, 0, 0, 0))
        for row in range(len(info["rows"])):
            for column in range(count):
                frame = Image.open(os.path.join(frames_dir, f"{row}_{column:03d}.png")).convert("RGBA")
                sheet.paste(frame, (column * width, row * height))
        base = os.path.join(args.out_dir, f"{args.name}_{animation}")
        sheet.save(base + ".png")
        with open(base + ".json", "w") as f:
            json.dump(info, f, indent=2)
        # Same values as key=value lines, which Java reads without a JSON library.
        with open(base + ".properties", "w") as f:
            for key in ("frameWidth", "frameHeight", "frameCount", "anchorX", "anchorY", "updatesPerFrame"):
                f.write(f"{key}={info[key]}\n")
            f.write(f"looping={'true' if info['looping'] else 'false'}\n")
        shutil.rmtree(frames_dir, ignore_errors=True)
        print(f"{base}.png: {count} frames x 8 directions, frame {width}x{height}, "
              f"feet at ({info['anchorX']}, {info['anchorY']}), {info['updatesPerFrame']} updates per frame")


if __name__ == "__main__":
    main()
