#!/usr/bin/env python3
"""Renders res/drawable-xhdpi/banner.png (640x360, the 320x180 dp Fire TV / Android TV banner)."""
import math
import os
import sys
from PIL import Image, ImageDraw, ImageFilter, ImageFont

W, H = 640, 360
OUT = os.path.join(os.path.dirname(__file__), "..", "res", "drawable-xhdpi", "banner.png")
FONT = "/System/Library/Fonts/Avenir Next.ttc"  # macOS; index 2 = Demi Bold, 7 = Regular


def font(index, size):
    return ImageFont.truetype(FONT, size, index=index)


def lerp(a, b, t):
    return tuple(round(a[i] + (b[i] - a[i]) * t) for i in range(len(a)))


img = Image.new("RGB", (W, H))
px = img.load()
top, bottom = (16, 23, 39), (6, 8, 13)
for y in range(H):
    for x in range(W):
        c = lerp(top, bottom, y / (H - 1))
        d = math.hypot(x - W * 0.08, y + H * 0.15) / (W * 0.75)
        g = max(0.0, 1 - d) ** 2 * 0.30
        px[x, y] = lerp(c, (255, 160, 76), g)

# App mark: amber-to-coral rounded square with the IR emitter and three waves.
S = 4  # supersample
mark = 168
m = Image.new("RGBA", (mark * S, mark * S), (0, 0, 0, 0))
grad = Image.new("RGBA", m.size)
gp = grad.load()
for y in range(m.size[1]):
    for x in range(m.size[0]):
        t = (x + y) / (2 * (m.size[0] - 1))
        gp[x, y] = lerp((255, 160, 76, 255), (255, 106, 92, 255), t)
mask = Image.new("L", m.size, 0)
ImageDraw.Draw(mask).rounded_rectangle([0, 0, m.size[0] - 1, m.size[1] - 1], radius=48 * S, fill=255)
m.paste(grad, (0, 0), mask)
d = ImageDraw.Draw(m)
u = mark * S / 24.0
cx, cy = 6.6 * u, 12 * u
d.ellipse([cx - 2.5 * u, cy - 2.5 * u, cx + 2.5 * u, cy + 2.5 * u], fill="white")
for r in (5.0, 8.6, 12.2):
    box = [cx + 4.4 * u - r * u, cy - r * u, cx + 4.4 * u + r * u, cy + r * u]
    d.arc(box, -46, 46, fill="white", width=round(2.1 * u))
m = m.resize((mark, mark), Image.LANCZOS)
shadow = Image.new("RGBA", (mark + 60, mark + 60), (0, 0, 0, 0))
ImageDraw.Draw(shadow).rounded_rectangle([30, 38, mark + 30, mark + 38], radius=48, fill=(0, 0, 0, 150))
shadow = shadow.filter(ImageFilter.GaussianBlur(14))
mx, my = 58, (H - mark) // 2
img.paste(shadow, (mx - 30, my - 30), shadow)
img.paste(m, (mx, my), m)

t = ImageDraw.Draw(img)
x = mx + mark + 40
t.text((x, 92), "Vizio", font=font(2, 78), fill=(245, 247, 251))
t.text((x, 172), "Controls", font=font(7, 58), fill=(245, 247, 251))
t.text((x + 3, 252), "FOR FIRE TV", font=font(2, 21), fill=(255, 160, 76), spacing=0)
img.save(OUT, optimize=True)
print("wrote", os.path.relpath(OUT), img.size)
