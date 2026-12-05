#!/usr/bin/env python3
"""Generate legacy launcher PNGs from the same geometry as the adaptive icon."""
import os
from PIL import Image, ImageDraw

ORANGE = (232, 71, 28, 255)
INK = (20, 19, 15, 255)
S = 1024


def glyph(draw, scale=1.0, color=INK):
    cx = cy = 54 * S / 108

    def p(x, y):
        return (cx + (x - 54) * S / 108 * scale, cy + (y - 54) * S / 108 * scale)

    draw.polygon([p(49, 27), p(59, 27), p(59, 56), p(69, 56), p(54, 71), p(39, 56), p(49, 56)], fill=color)
    x1, y1 = p(31, 84)
    x2, y2 = p(77, 84)
    w = int(8 * S / 108 * scale)
    draw.line([(x1, y1), (x2, y2)], fill=color, width=w)
    r = w / 2
    draw.ellipse([x1 - r, y1 - r, x1 + r, y1 + r], fill=color)
    draw.ellipse([x2 - r, y2 - r, x2 + r, y2 + r], fill=color)


def square_icon():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.rounded_rectangle([0, 0, S - 1, S - 1], radius=210, fill=ORANGE)
    glyph(d, scale=1.4)
    return img


def round_icon():
    img = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([0, 0, S - 1, S - 1], fill=ORANGE)
    glyph(d, scale=1.4)
    return img


sizes = {"mdpi": 48, "hdpi": 72, "xhdpi": 96, "xxhdpi": 144, "xxxhdpi": 192}
for density, px in sizes.items():
    out = f"app/src/main/res/mipmap-{density}"
    os.makedirs(out, exist_ok=True)
    square_icon().resize((px, px), Image.LANCZOS).save(f"{out}/ic_launcher.png")
    round_icon().resize((px, px), Image.LANCZOS).save(f"{out}/ic_launcher_round.png")

square_icon().save("icon-preview.png")
print("icons written")
