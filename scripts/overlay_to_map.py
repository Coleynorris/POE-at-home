"""Turn a screenshot of PoE's full-screen map overlay into a zone map for the game.

Usage:
    python overlay_to_map.py <screenshot.png> <out_dir> <zone_id>
           --crop X0 Y0 X1 Y1 --seed X Y --spawn X Y [--scale-x 8] [--scale-y 11.3] [--tile 32]

--crop  : part of the screenshot that holds the zone (screenshot pixels)
--seed  : any point inside the walkable area (screenshot pixels)
--spawn : where the player arrives (screenshot pixels; moved to the nearest walkable tile)
--scale : game pixels per screenshot pixel. The overlay is drawn flatter than the game's
          own view, so the vertical scale is larger than the horizontal one.

How it reads the overlay: the thin bluish line is the edge of the walkable area, the
grey textured bands are cliffs, grey shapes inside the area are obstacles. Everything
outside that is nearer to the open shoreline than to a cliff is water.

Writes to <out_dir>:
    <zone_id>.map          text grid, one character per tile:
                           . floor   # rock/cliff   ~ water   P player spawn   E exit
    <zone_id>_terrain.png  one pixel per overlay pixel, used to paint the ground:
                           red = how much sand, green = how much rock, blue = distance
                           to the edge (rock: into the rock, water: from the shore,
                           sand: from the water)
    <zone_id>.properties   sizes and scales tying the two together
    <zone_id>_preview.png  picture of the result, to check by eye
"""
import argparse
import os

import numpy as np
from PIL import Image
from scipy import ndimage


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("screenshot")
    parser.add_argument("out_dir")
    parser.add_argument("zone_id")
    parser.add_argument("--crop", type=int, nargs=4, required=True)
    parser.add_argument("--seed", type=int, nargs=2, required=True)
    parser.add_argument("--spawn", type=int, nargs=2, required=True)
    parser.add_argument("--scale-x", type=float, default=8.0)
    parser.add_argument("--scale-y", type=float, default=11.3)
    parser.add_argument("--tile", type=int, default=32)
    parser.add_argument("--margin", type=int, nargs=2, default=[130, 60])
    parser.add_argument("--close-gaps", type=int, default=6)
    parser.add_argument("--min-line", type=int, default=150)
    parser.add_argument("--cliff-size", type=int, default=15000)
    args = parser.parse_args()

    x0, y0, x1, y1 = args.crop
    shot = np.asarray(Image.open(args.screenshot).convert("RGB")).astype(int)[y0:y1, x0:x1]
    red, green, blue = shot[..., 0], shot[..., 1], shot[..., 2]

    line = (blue > 95) & (blue - (red + green) / 2 > 22)
    grey = (np.minimum(np.minimum(red, green), blue) > 52) & (abs(red - blue) < 22) & (abs(red - green) < 18)
    grey = ndimage.binary_closing(grey, iterations=2)
    orange = (red > 180) & (green > 60) & (green < 140) & (blue < 80)

    # Walkable area: everything reachable from the seed without crossing the line or a cliff.
    # Bright streaks of the game seen through the overlay look like the line but are short:
    # keep only the long pieces.
    pieces, count = ndimage.label(line, structure=np.ones((3, 3)))
    sizes = ndimage.sum(line, pieces, range(1, count + 1))
    line = np.isin(pieces, [i + 1 for i, size in enumerate(sizes) if size >= args.min_line])
    # The line has small gaps where it crosses bright parts of the game behind it: close them.
    line = ndimage.binary_closing(line, iterations=args.close_gaps)
    barrier = ndimage.binary_dilation(line, iterations=1) | grey
    labels, _ = ndimage.label(~barrier)
    seed = labels[args.seed[1] - y0, args.seed[0] - x0]
    if seed == 0:
        raise SystemExit("the seed point is on a line or a cliff")
    inside = labels == seed
    if inside[0].any() or inside[-1].any() or inside[:, 0].any() or inside[:, -1].any():
        raise SystemExit("the walkable area leaks to the edge of the crop: the outline is not closed")
    sand = ndimage.binary_dilation(inside, iterations=2) & ~grey

    # Holes in the walkable area are obstacles, except small specks (lit sand seen through
    # the overlay, the player's own marker), which are just floor.
    filled = ndimage.binary_fill_holes(sand)
    holes, count = ndimage.label(filled & ~sand)
    obstacle = np.zeros_like(sand)
    for index in range(1, count + 1):
        hole = holes == index
        if hole.sum() >= 60 and (grey & hole).sum() >= 0.2 * hole.sum():
            obstacle |= hole
        else:
            sand |= hole
    sand &= ~orange | sand  # markers drawn over the floor stay floor

    # Outside: the cliff side is rock, the open side is water.
    # A point outside belongs to the side of the nearest piece of the walkable edge:
    # rock if that piece runs along one of the long cliff bands, water otherwise.
    # Boulders standing on the shoreline are rock themselves but have sea behind them.
    outside = ~filled
    grey_parts, count = ndimage.label(grey & outside)
    sizes = ndimage.sum(grey, grey_parts, range(1, count + 1))
    big = np.isin(grey_parts, [i + 1 for i, size in enumerate(sizes) if size >= args.cliff_size])
    near_zone = ndimage.binary_dilation(filled, iterations=40)
    boulders = np.isin(grey_parts, [i + 1 for i, size in enumerate(sizes) if 300 <= size < args.cliff_size])
    boulders &= near_zone
    edge = filled & ~ndimage.binary_erosion(filled)
    cliff_edge = edge & ndimage.binary_dilation(big, iterations=8)
    _, (near_y, near_x) = ndimage.distance_transform_edt(~edge, return_indices=True)
    land_side = cliff_edge[near_y, near_x]
    rock = obstacle | big | boulders | (outside & land_side)
    water = ~sand & ~rock
    # Only the open sea is water: stray pockets on the cliff side become rock.
    seas, count = ndimage.label(water)
    if count > 1:
        sizes = ndimage.sum(water, seas, range(1, count + 1))
        water = seas == int(np.argmax(sizes)) + 1
        rock = ~sand & ~water

    # Trim to the zone plus a margin, so the camera never shows past the picture.
    ys, xs = np.nonzero(sand)
    mx, my = args.margin
    left, right = max(xs.min() - mx, 0), min(xs.max() + mx, sand.shape[1])
    top, bottom = max(ys.min() - my, 0), min(ys.max() + my, sand.shape[0])
    sand, rock, water = (m[top:bottom, left:right] for m in (sand, rock, water))
    orange = orange[top:bottom, left:right]
    height, width = sand.shape

    # Terrain picture.
    distance = np.zeros(sand.shape)
    distance[rock] = ndimage.distance_transform_edt(rock)[rock]
    distance[water] = ndimage.distance_transform_edt(water)[water]
    distance[sand] = ndimage.distance_transform_edt(~water)[sand]
    terrain = np.zeros((height, width, 3), np.uint8)
    terrain[..., 0] = np.clip(ndimage.gaussian_filter(sand.astype(float), 0.8) * 255, 0, 255)
    terrain[..., 1] = np.clip(ndimage.gaussian_filter(rock.astype(float), 0.8) * 255, 0, 255)
    terrain[..., 2] = np.clip(ndimage.gaussian_filter(distance, 0.8) * 8, 0, 255)

    # Text grid: one character per tile, read at the tile's centre.
    world_width, world_height = int(width * args.scale_x), int(height * args.scale_y)
    columns, rows = world_width // args.tile, world_height // args.tile
    world_width, world_height = columns * args.tile, rows * args.tile
    tile_x = np.minimum(((np.arange(columns) + 0.5) * args.tile / args.scale_x).astype(int), width - 1)
    tile_y = np.minimum(((np.arange(rows) + 0.5) * args.tile / args.scale_y).astype(int), height - 1)
    grid = np.full((rows, columns), "~", dtype="<U1")
    grid[rock[np.ix_(tile_y, tile_x)]] = "#"
    floor = sand[np.ix_(tile_y, tile_x)]
    grid[floor] = "."

    def nearest_floor(px, py):
        """Tile (column, row) of the floor tile closest to an overlay pixel."""
        column = (px - x0 - left) * args.scale_x / args.tile
        row = (py - y0 - top) * args.scale_y / args.tile
        rr, cc = np.nonzero(floor)
        best = np.argmin((cc - column) ** 2 + (rr - row) ** 2)
        return int(cc[best]), int(rr[best])

    # Exit: the orange door icon of the overlay; the floor tiles around it lead out.
    spots, count = ndimage.label(orange)
    exit_tile = None
    if count:
        sizes = ndimage.sum(orange, spots, range(1, count + 1))
        cy, cx = ndimage.center_of_mass(orange, spots, int(np.argmax(sizes)) + 1)
        exit_tile = nearest_floor(cx + x0 + left, cy + y0 + top)
        rr, cc = np.nonzero(floor)
        near = (cc - exit_tile[0]) ** 2 + (rr - exit_tile[1]) ** 2 <= 5 ** 2
        grid[rr[near], cc[near]] = "E"
    spawn = nearest_floor(*args.spawn)
    grid[spawn[1], spawn[0]] = "P"

    os.makedirs(args.out_dir, exist_ok=True)
    base = os.path.join(args.out_dir, args.zone_id)
    with open(base + ".map", "w", newline="\n") as f:
        f.write("\n".join("".join(row) for row in grid) + "\n")
    Image.fromarray(terrain).save(base + "_terrain.png")
    with open(base + ".properties", "w", newline="\n") as f:
        f.write(f"tileSize={args.tile}\ncolumns={columns}\nrows={rows}\n")
        f.write(f"worldWidth={world_width}\nworldHeight={world_height}\n")
        f.write(f"terrainScaleX={args.scale_x}\nterrainScaleY={args.scale_y}\n")

    preview = np.zeros((rows, columns, 3), np.uint8)
    for char, colour in {"~": (40, 70, 110), "#": (90, 85, 80), ".": (200, 185, 150),
                         "E": (255, 140, 0), "P": (0, 255, 0)}.items():
        preview[grid == char] = colour
    Image.fromarray(preview).resize((columns * 3, rows * 3), Image.NEAREST).save(base + "_preview.png")
    print(f"{args.zone_id}: {columns}x{rows} tiles of {args.tile}px = {world_width}x{world_height} game pixels; "
          f"floor {int(floor.sum())} tiles; spawn {spawn}; exit {exit_tile}")


if __name__ == "__main__":
    main()
