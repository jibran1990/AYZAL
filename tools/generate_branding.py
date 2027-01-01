#!/usr/bin/env python3
"""Generates AYZAL's raster branding assets (legacy launcher icons + Android TV banner).

Pure standard library (zlib + struct); no Pillow or ImageMagick required. All artwork is
original to AYZAL and derived from the same geometric "A + red slash + Z notch" mark that the
in-app vector logo and adaptive icon foreground use.

Usage: python3 tools/generate_branding.py
"""
import math
import os
import struct
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
RES = os.path.join(ROOT, "app", "src", "main", "res")

WHITE = (255, 255, 255)
RED = (229, 9, 20)


# --------------------------------------------------------------------------- PNG writing

def write_png(path, width, height, pixels):
    """pixels: list of rows, each row a list of (r, g, b, a) 0-255 tuples."""
    raw = bytearray()
    for row in pixels:
        raw.append(0)
        for r, g, b, a in row:
            raw.extend((r & 255, g & 255, b & 255, a & 255))

    def chunk(kind, data):
        out = struct.pack(">I", len(data)) + kind + data
        return out + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)

    ihdr = struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n"
    png += chunk(b"IHDR", ihdr)
    png += chunk(b"IDAT", zlib.compress(bytes(raw), 9))
    png += chunk(b"IEND", b"")
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "wb") as f:
        f.write(png)


# ------------------------------------------------------------------------- geometry helpers

def clamp01(v):
    return 0.0 if v < 0.0 else (1.0 if v > 1.0 else v)


def mix(a, b, t):
    return (a[0] + (b[0] - a[0]) * t, a[1] + (b[1] - a[1]) * t, a[2] + (b[2] - a[2]) * t)


def dist_segment(px, py, ax, ay, bx, by):
    vx, vy = bx - ax, by - ay
    wx, wy = px - ax, py - ay
    denom = vx * vx + vy * vy
    t = 0.0 if denom == 0 else clamp01((wx * vx + wy * vy) / denom)
    cx, cy = ax + vx * t, ay + vy * t
    return math.hypot(px - cx, py - cy)


def sdf_round_rect(px, py, cx, cy, w, h, r):
    dx = abs(px - cx) - (w * 0.5 - r)
    dy = abs(py - cy) - (h * 0.5 - r)
    return math.hypot(max(dx, 0.0), max(dy, 0.0)) + min(max(dx, dy), 0.0) - r


def over(dst, src, alpha):
    if alpha <= 0:
        return dst
    return (dst[0] + (src[0] - dst[0]) * alpha,
            dst[1] + (src[1] - dst[1]) * alpha,
            dst[2] + (src[2] - dst[2]) * alpha)


# --------------------------------------------------------------------------- AYZAL mark

# Stroke geometry in a 100 x 100 box (identical to AyzalMark / ic_launcher_foreground.xml).
MARK_LEGS = [((14, 88), (50, 10)), ((86, 88), (50, 10))]
MARK_CROSS = [((29, 63), (71, 63))]
MARK_Z = [((70, 80), (86, 80)), ((86, 80), (70, 93))]


def shade_mark(x, y, ox, oy, box):
    """Returns (white_coverage, red_coverage) of the AYZAL mark at pixel (x, y).

    ox, oy: top-left of the 100-unit box in pixel coordinates. box: box size in pixels.
    """
    ux = (x - ox) * 100.0 / box
    uy = (y - oy) * 100.0 / box
    px_per_unit = box / 100.0

    white = 0.0
    half = 13.5 * 0.5
    for (ax, ay), (bx, by) in MARK_LEGS:
        d = dist_segment(ux, uy, ax, ay, bx, by)
        cov = clamp01((half - d) * px_per_unit + 0.5)
        if cov > white:
            white = cov
    # Fill the apex gap so the two legs meet cleanly.
    apex = clamp01((half - math.hypot(ux - 50.0, uy - 10.0)) * px_per_unit + 0.5)
    if apex > white:
        white = apex

    red = 0.0
    half_c = 13.5 * 0.9 * 0.5
    for (ax, ay), (bx, by) in MARK_CROSS:
        d = dist_segment(ux, uy, ax, ay, bx, by)
        cov = clamp01((half_c - d) * px_per_unit + 0.5)
        if cov > red:
            red = cov
    half_z = 13.5 * 0.55 * 0.5 + 0.6
    for (ax, ay), (bx, by) in MARK_Z:
        d = dist_segment(ux, uy, ax, ay, bx, by)
        cov = clamp01((half_z - d) * px_per_unit + 0.5)
        if cov > red:
            red = cov
    return white, red


RING_RADIUS = 47.0  # in 100-unit box


# --------------------------------------------------------------------------- launcher icon

def render_icon(size, round_icon=False):
    rows = []
    mark_box = size * 0.70
    ox = (size - mark_box) * 0.5
    oy = (size - mark_box) * 0.5
    radius = 0.235 * size if not round_icon else size * 0.5
    cx = cy = size * 0.5
    px_per_unit = mark_box / 100.0
    ring_half = max(0.6, 1.1 * px_per_unit)

    for j in range(size):
        row = []
        for i in range(size):
            x, y = i + 0.5, j + 0.5
            # Icon silhouette
            if round_icon:
                sdf = math.hypot(x - cx, y - cy) - radius
            else:
                sdf = sdf_round_rect(x, y, cx, cy, size, size, radius)
            mask = clamp01(0.5 - sdf)
            if mask <= 0.0:
                row.append((0, 0, 0, 0))
                continue

            # Background: vertical near-black gradient with a faint crimson glow.
            g = y / size
            col = mix((20, 20, 20), (4, 4, 4), g)
            glow = math.exp(-(((x / size - 0.24) ** 2 + (y / size - 0.94) ** 2) / 0.16))
            col = mix(col, (120, 6, 12), min(0.42, glow * 0.42))

            # Ring
            ru_x = (x - ox) / px_per_unit
            ru_y = (y - oy) / px_per_unit
            rd = abs(math.hypot(ru_x - 50.0, ru_y - 50.0) - RING_RADIUS)
            ring = clamp01((ring_half - rd) * px_per_unit + 0.5)
            col = over(col, (255, 255, 255), ring * 0.18)

            white, red = shade_mark(x, y, ox, oy, mark_box)
            col = over(col, (255, 255, 255), white)
            col = over(col, (255, 60, 70), red * 0.25)  # subtle lift inside red strokes
            col = over(col, RED, red)

            row.append((int(col[0] + 0.5), int(col[1] + 0.5), int(col[2] + 0.5), int(mask * 255 + 0.5)))
        rows.append(row)
    return rows


# --------------------------------------------------------------------------- TV banner

LETTER_STROKES = {
    "A": [((0, 100), (50, 0)), ((100, 100), (50, 0)), ((20, 66), (80, 66))],
    "Y": [((0, 0), (50, 50)), ((100, 0), (50, 50)), ((50, 50), (50, 100))],
    "Z": [((8, 6), (92, 6)), ((92, 6), (8, 94)), ((8, 94), (92, 94))],
    "L": [((12, 0), (12, 100)), ((12, 100), (92, 100))],
}


def render_banner(width=320, height=180):
    rows = []
    mark_box = 94.0
    ox, oy = 22.0, (height - mark_box) * 0.5
    # Wordmark letters, normalized 100-unit boxes.
    letter_w, letter_h, stroke, gap = 25.0, 40.0, 7.6, 6.0
    top = (height - letter_h) * 0.5
    start_x = 132.0
    letters = ["A", "Y", "Z", "A", "L"]
    px_per_mark_unit = mark_box / 100.0

    for j in range(height):
        row = []
        for i in range(width):
            x, y = i + 0.5, j + 0.5
            # Background: black to #141414 with diagonal red band glow on the left.
            col = mix((2, 2, 2), (20, 20, 20), y / height)
            glow = math.exp(-(((x - 74.0) / 120.0) ** 2 + ((y - 96.0) / 95.0) ** 2))
            col = mix(col, (150, 8, 16), min(0.5, glow * 0.5))
            band = math.exp(-(((x * 0.55 + y - 150.0) / 34.0) ** 2))
            col = mix(col, (60, 4, 8), min(0.45, band * 0.45))

            # Logo mark
            mwhite, mred = shade_mark(x, y, ox, oy, mark_box)
            col = over(col, WHITE, mwhite)
            col = over(col, RED, mred)

            # Wordmark
            lwhite = 0.0
            half = stroke * 0.5
            for idx, ch in enumerate(letters):
                lx = start_x + idx * (letter_w + gap)
                if lx - 2 <= x <= lx + letter_w + 2 and top - 2 <= y <= top + letter_h + 2:
                    ux = (x - lx) * 100.0 / letter_w
                    uy = (y - top) * 100.0 / letter_h
                    ppu = letter_w / 100.0
                    for (ax, ay), (bx, by) in LETTER_STROKES[ch]:
                        d = dist_segment(ux, uy, ax, ay, bx, by)
                        cov = clamp01((half - d) * ppu + 0.5)
                        if cov > lwhite:
                            lwhite = cov
            col = over(col, WHITE, lwhite)

            # Red full stop after the wordmark
            dot_cx = start_x + len(letters) * (letter_w + gap) - gap + 5.0
            dot_cy = top + letter_h - 4.0
            dot_cov = clamp01(4.2 + 0.5 - math.hypot(x - dot_cx, y - dot_cy))
            col = over(col, RED, dot_cov)

            # Thin red baseline under the wordmark
            if start_x <= x <= dot_cx + 4.0:
                line_cov = clamp01(1.2 + 0.5 - abs(y - (top + letter_h + 9.0)))
                col = over(col, RED, line_cov * 0.9)

            row.append((int(col[0] + 0.5), int(col[1] + 0.5), int(col[2] + 0.5), 255))
        rows.append(row)
    return rows


def main():
    densities = {
        "mdpi": 48,
        "hdpi": 72,
        "xhdpi": 96,
        "xxhdpi": 144,
        "xxxhdpi": 192,
    }
    for name, size in densities.items():
        base = os.path.join(RES, f"mipmap-{name}")
        write_png(os.path.join(base, "ic_launcher.png"), size, size, render_icon(size, round_icon=False))
        write_png(os.path.join(base, "ic_launcher_round.png"), size, size, render_icon(size, round_icon=True))
        print(f"mipmap-{name}: {size}x{size}")

    banner = render_banner(320, 180)
    write_png(os.path.join(RES, "drawable-xhdpi", "tv_banner.png"), 320, 180, banner)
    print("drawable-xhdpi/tv_banner.png: 320x180")


if __name__ == "__main__":
    main()
