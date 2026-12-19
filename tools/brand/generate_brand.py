#!/usr/bin/env python3
"""
Generates every Horivya brand asset from one geometric definition, so the logo, launcher icon, monochrome icon,
notification icon and splash mark always match.

The mark («H hoja», chosen by Koala for 1.0.9): a white H whose crossbar is a light-green leaf with a vein,
on a forest-green to turquoise gradient.

Usage: python3 -I tools/brand/generate_brand.py [--no-png]  (from the repository root)
Requires Pillow for the PNG renders.
"""
import os
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
RES = os.path.join(ROOT, "app", "src", "main", "res")
ASSETS = os.path.join(ROOT, "docs", "assets")

# Palette
FOREST = "#245C43"      # gradient start
TURQUOISE = "#15917B"   # gradient end
WHITE = "#FFFFFF"       # H on the gradient
LEAF = "#B9E7A8"        # leaf crossbar
VEIN = "#2F7D5B"        # leaf vein and dot

# ---- Geometry (108 x 108 adaptive-icon canvas; the motif sits inside the central safe zone) ----------------------
BAR_LEFT = "M32.8,32.9v42.2a6.9,6.9 0,0 0,6.9 6.9a6.9,6.9 0,0 0,6.9 -6.9v-42.2a6.9,6.9 0,0 0,-6.9 -6.9a6.9,6.9 0,0 0,-6.9 6.9Z"
BAR_RIGHT = "M61.4,32.9v42.2a6.9,6.9 0,0 0,6.9 6.9a6.9,6.9 0,0 0,6.9 -6.9v-42.2a6.9,6.9 0,0 0,-6.9 -6.9a6.9,6.9 0,0 0,-6.9 6.9Z"
LEAF_PATH = "M33.4,63.7Q54,34.6 74.6,44.3Q54,73.4 33.4,63.7Z"
VEIN_PATH = "M36.3,61.8L71.7,46.2"
DOT_PATH = "M56.4,54a2.4,2.4 0,1 1,-4.8 0a2.4,2.4 0,1 1,4.8 0Z"


def svg_mark(h_color, size=108, background=False, rounded=False, monochrome=False):
    defs = bg = ""
    if background:
        defs = (f'<defs><linearGradient id="g" x1="0" y1="1" x2="1" y2="0">'
                f'<stop offset="0" stop-color="{FOREST}"/><stop offset="1" stop-color="{TURQUOISE}"/>'
                f'</linearGradient></defs>')
        rx = ' rx="26"' if rounded else ""
        bg = f'<rect width="108" height="108"{rx} fill="url(#g)"/>'
    leaf_color = h_color if monochrome else LEAF
    vein = "" if monochrome else (
        f'<path d="{VEIN_PATH}" fill="none" stroke="{VEIN}" stroke-width="1.9" stroke-linecap="round"/>'
        f'<path d="{DOT_PATH}" fill="{VEIN}"/>'
    )
    return (
        f'<svg xmlns="http://www.w3.org/2000/svg" width="{size}" height="{size}" viewBox="0 0 108 108">'
        f"{defs}{bg}"
        f'<path d="{BAR_LEFT}" fill="{h_color}"/><path d="{BAR_RIGHT}" fill="{h_color}"/>'
        f'<path d="{LEAF_PATH}" fill="{leaf_color}"/>{vein}</svg>\n'
    )


def vector_drawable(size_dp=108, monochrome=False):
    h = "#FF000000" if monochrome else "#FFFFFFFF"
    leaf = h if monochrome else "#FFB9E7A8"
    vein = "" if monochrome else (
        '    <path android:fillColor="@android:color/transparent" android:strokeColor="#FF2F7D5B" '
        'android:strokeWidth="1.9" android:strokeLineCap="round" android:pathData="M36.3,61.8L71.7,46.2"/>\n'
        '    <path android:fillColor="#FF2F7D5B" android:pathData="M56.4,54a2.4,2.4 0,1 1,-4.8 0a2.4,2.4 0,1 1,4.8 0Z"/>\n'
    )
    return (
        '<?xml version="1.0" encoding="utf-8"?>\n'
        '<!-- Horivya «H hoja» logo (chosen by Koala, 1.0.9). Motif inside the adaptive-icon safe zone. -->\n'
        f'<vector xmlns:android="http://schemas.android.com/apk/res/android" android:width="{size_dp}dp" '
        f'android:height="{size_dp}dp" android:viewportWidth="108" android:viewportHeight="108">\n'
        f'    <path android:fillColor="{h}" android:pathData="{BAR_LEFT}"/>\n'
        f'    <path android:fillColor="{h}" android:pathData="{BAR_RIGHT}"/>\n'
        f'    <path android:fillColor="{leaf}" android:pathData="{LEAF_PATH}"/>\n'
        f"{vein}</vector>\n"
    )


BACKGROUND_XML = (
    '<?xml version="1.0" encoding="utf-8"?>\n'
    '<!-- Horivya «H hoja» adaptive-icon background: forest green to turquoise. -->\n'
    '<shape xmlns:android="http://schemas.android.com/apk/res/android" android:shape="rectangle">\n'
    '    <gradient android:type="linear" android:angle="315" android:startColor="#FF245C43" '
    'android:endColor="#FF15917B" />\n'
    '</shape>\n'
)

STAT_XML = (
    '<?xml version="1.0" encoding="utf-8"?>\n'
    '<!-- Notification small icon: white «H hoja» silhouette (alpha only, tinted by the system). -->\n'
    '<vector xmlns:android="http://schemas.android.com/apk/res/android"\n'
    '    android:width="24dp" android:height="24dp"\n'
    '    android:viewportWidth="24" android:viewportHeight="24">\n'
    '    <path android:fillColor="#FFFFFFFF" android:pathData="M5,4h4v16H5zM15,4h4v16h-4z"/>\n'
    '    <path android:fillColor="#FFFFFFFF" android:pathData="M6,15.5Q12,7.5 18,10.5Q12,17.5 6,15.5Z"/>\n'
    '</vector>\n'
)


def write(path, text):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        f.write(text)
    print("wrote", os.path.relpath(path, ROOT))


def _quad(p0, p1, p2, n=40):
    return [((1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t ** 2 * p2[0],
             (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t ** 2 * p2[1])
            for t in (i / n for i in range(n + 1))]


def render_png(path, px, rounded_radius=None, circle=False):
    from PIL import Image, ImageDraw

    ss = 4  # supersample for smooth edges
    size = px * ss
    s = size / 108.0

    # Diagonal gradient, forest (bottom-left) to turquoise (top-right), matching the adaptive background.
    start = tuple(int(FOREST[i:i + 2], 16) for i in (1, 3, 5))
    end = tuple(int(TURQUOISE[i:i + 2], 16) for i in (1, 3, 5))
    grad = Image.new("RGB", (size, size))
    gp = grad.load()
    for y in range(size):
        for x in range(0, size, ss):
            t = (x + (size - y)) / (2 * size)
            color = tuple(round(a + (b - a) * t) for a, b in zip(start, end))
            for dx in range(ss):
                if x + dx < size:
                    gp[x + dx, y] = color
    img = grad.convert("RGBA")

    mask = Image.new("L", (size, size), 0)
    md = ImageDraw.Draw(mask)
    if circle:
        md.ellipse([0, 0, size - 1, size - 1], fill=255)
    elif rounded_radius is not None:
        md.rounded_rectangle([0, 0, size - 1, size - 1], radius=rounded_radius * s, fill=255)
    else:
        md.rectangle([0, 0, size, size], fill=255)
    img.putalpha(mask)

    d = ImageDraw.Draw(img)
    for x0 in (32.8, 61.4):  # H bars: 13.8 wide, y 26.0 to 82.0, radius 6.9
        d.rounded_rectangle([x0 * s, 26.0 * s, (x0 + 13.8) * s, 82.0 * s], radius=6.9 * s, fill=WHITE)
    leaf = _quad((33.4, 63.7), (54, 34.6), (74.6, 44.3)) + _quad((74.6, 44.3), (54, 73.4), (33.4, 63.7))
    d.polygon([(x * s, y * s) for x, y in leaf], fill=LEAF)
    d.line([(36.3 * s, 61.8 * s), (71.7 * s, 46.2 * s)], fill=VEIN, width=max(1, round(1.9 * s)))
    r = 2.4 * s
    d.ellipse([54 * s - r, 54 * s - r, 54 * s + r, 54 * s + r], fill=VEIN)

    img = img.resize((px, px), Image.LANCZOS)
    os.makedirs(os.path.dirname(path), exist_ok=True)
    img.save(path, optimize=True)
    print("wrote", os.path.relpath(path, ROOT))


def main():
    # Docs / README assets
    write(os.path.join(ASSETS, "horivya-logo.svg"), svg_mark(WHITE, 512, background=True, rounded=True))
    write(os.path.join(ASSETS, "horivya-mark.svg"), svg_mark(FOREST, 512))
    write(os.path.join(ASSETS, "horivya-mark-light.svg"), svg_mark(WHITE, 512))

    # Android adaptive icon layers, splash, in-app mark and notification icon.
    write(os.path.join(RES, "drawable", "ic_launcher_background.xml"), BACKGROUND_XML)
    write(os.path.join(RES, "drawable", "ic_launcher_foreground.xml"), vector_drawable())
    write(os.path.join(RES, "drawable", "ic_launcher_monochrome.xml"), vector_drawable(monochrome=True))
    write(os.path.join(RES, "drawable", "ic_splash_mark.xml"), vector_drawable())
    write(os.path.join(RES, "drawable", "ic_horivya_mark.xml"), vector_drawable(size_dp=48))
    write(os.path.join(RES, "drawable", "ic_stat_horivya.xml"), STAT_XML)

    if "--no-png" in sys.argv:
        return
    render_png(os.path.join(ASSETS, "horivya-logo-1024.png"), 1024, rounded_radius=26)
    render_png(os.path.join(ASSETS, "horivya-icon-512.png"), 512, rounded_radius=26)
    # Legacy launcher icons (pre-adaptive launchers and some third-party launchers still read these).
    for density, px in {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}.items():
        render_png(os.path.join(RES, f"mipmap-{density}", "ic_launcher.png"), px, rounded_radius=22)
        render_png(os.path.join(RES, f"mipmap-{density}", "ic_launcher_round.png"), px, circle=True)


if __name__ == "__main__":
    main()
