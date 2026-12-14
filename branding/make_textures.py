"""Draws the mod's particle sprites (src/main/resources/assets/nature/textures/particle).

Most critters are built from small tinted cubes using white.png, so only wings, glows and a
few shapes need real textures. Run: python branding/make_textures.py
"""
import math
import os
import random

from PIL import Image, ImageDraw, ImageFilter

OUT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "assets", "nature", "textures", "particle")
os.makedirs(OUT, exist_ok=True)


def save(img, name):
    img.save(os.path.join(OUT, name + ".png"))


def white():
    save(Image.new("RGBA", (8, 8), (255, 255, 255, 255)), "white")


def radial(name, size, power, inner=0.0):
    img = Image.new("RGBA", (size, size))
    c = (size - 1) / 2
    for y in range(size):
        for x in range(size):
            d = math.hypot(x - c, y - c) / (size / 2)
            a = 0.0 if d >= 1 else (1 - max(0.0, d - inner) / (1 - inner)) ** power
            img.putpixel((x, y), (255, 255, 255, int(255 * a)))
    save(img, name)


def wing_mask(points, size=32):
    """A filled shape in a 32x32 grid (points in 0..1), soft-free, hard alpha edges."""
    img = Image.new("L", (size, size), 0)
    ImageDraw.Draw(img).polygon([(x * size, y * size) for x, y in points], fill=255)
    return img


# Butterfly half-wings: the body side is the left edge (x = 0), the wing tip goes right.
FOREWING = [(0.0, 0.48), (0.05, 0.3), (0.35, 0.08), (0.8, 0.02), (0.98, 0.12), (0.85, 0.35), (0.55, 0.5), (0.05, 0.52)]
HINDWING = [(0.0, 0.4), (0.6, 0.36), (0.84, 0.42), (0.86, 0.7), (0.66, 0.94), (0.3, 0.92), (0.05, 0.72)]


def butterfly(name, base, edge, spots=None, veins=None, eye=None, edge_w=2):
    size = 32
    mask = Image.new("L", (size, size), 0)
    mask.paste(wing_mask(FOREWING), (0, 0), wing_mask(FOREWING))
    mask.paste(wing_mask(HINDWING), (0, 0), wing_mask(HINDWING))
    col = Image.new("RGBA", (size, size), base + (255,))
    d = ImageDraw.Draw(col)
    # Darker body-side shading.
    for x in range(6):
        d.line([(x, 0), (x, size)], fill=tuple(int(c * (0.6 + 0.07 * x)) for c in base) + (255,))
    if veins:
        for x0, y0, x1, y1 in [(0, 15, 26, 3), (0, 15, 20, 12), (0, 16, 22, 22), (0, 16, 14, 28), (2, 15, 30, 5)]:
            d.line([(x0, y0), (x1, y1)], fill=veins + (255,), width=1)
    if eye:
        for cx, cy, r in [(22, 9, 4), (16, 24, 3)]:
            d.ellipse([cx - r, cy - r, cx + r, cy + r], fill=eye[0] + (255,))
            d.ellipse([cx - r + 1, cy - r + 1, cx + r - 1, cy + r - 1], fill=eye[1] + (255,))
            d.ellipse([cx - 1, cy - 1, cx + 1, cy + 1], fill=eye[2] + (255,))
    # Dark edge band along the outline.
    edge_mask = mask.filter(ImageFilter.MinFilter(edge_w * 2 + 1))
    out = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    border = Image.new("RGBA", (size, size), edge + (255,))
    out.paste(border, (0, 0), mask)
    out.paste(col, (0, 0), edge_mask)
    if spots:
        dd = ImageDraw.Draw(out)
        rnd = random.Random(name)
        for _ in range(9):
            x = rnd.randint(14, 29)
            y = rnd.randint(3, 28)
            if mask.getpixel((x, y)) and not edge_mask.getpixel((x, y)):
                dd.point((x, y), fill=spots + (255,))
            elif mask.getpixel((x, y)):
                dd.point((x, y), fill=spots + (255,))
    save(out, "wing_" + name)


def tinted_shape(name, points, shade=True):
    """A white/grey shape tinted by the critter's colour in game."""
    size = 32
    mask = wing_mask(points)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            if mask.getpixel((x, y)):
                v = 255 if not shade else int(255 * (0.75 + 0.25 * (y / size)))
                img.putpixel((x, y), (v, v, v, 255))
    save(img, name)


def bird_wing():
    # Body side on the left; long primaries at the right, feathered trailing edge at the bottom.
    pts = [(0.0, 0.3), (0.4, 0.22), (0.75, 0.25), (1.0, 0.38), (0.86, 0.5), (0.78, 0.6), (0.68, 0.55), (0.6, 0.66),
           (0.5, 0.6), (0.4, 0.7), (0.3, 0.62), (0.18, 0.72), (0.0, 0.66)]
    size = 32
    mask = wing_mask(pts)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            if mask.getpixel((x, y)):
                # Lighter coverts near the body, darker flight feathers at the tip and trailing edge.
                v = 0.95 - 0.35 * (x / size) - (0.15 if y > 19 else 0)
                v = int(255 * max(0.45, v))
                img.putpixel((x, y), (v, v, v, 255))
    save(img, "bird_wing")


def bat_wing():
    pts = [(0.0, 0.35), (0.3, 0.2), (0.62, 0.15), (1.0, 0.25), (0.92, 0.55), (0.78, 0.48), (0.66, 0.66), (0.52, 0.56),
           (0.38, 0.72), (0.24, 0.6), (0.0, 0.62)]
    tinted_shape("bat_wing", pts, shade=False)


def insect_wing(name, alpha, veins):
    size = 32
    pts = [(0.0, 0.42), (0.3, 0.36), (0.8, 0.38), (1.0, 0.46), (0.8, 0.56), (0.3, 0.56), (0.0, 0.52)]
    mask = wing_mask(pts)
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        for x in range(size):
            if mask.getpixel((x, y)):
                img.putpixel((x, y), (235, 245, 255, alpha))
    if veins:
        d = ImageDraw.Draw(img)
        d.line([(0, 15), (31, 14)], fill=(70, 80, 90, 200))
        for x in range(4, 30, 4):
            d.point((x, 13), fill=(70, 80, 90, 160))
            d.point((x + 2, 16), fill=(70, 80, 90, 160))
    save(img, name)


def round_wing():
    """Small round bee/fly wing."""
    size = 32
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    d.ellipse([0, 8, 30, 24], fill=(240, 248, 255, 150), outline=(160, 170, 180, 200))
    save(img, "round_wing")


def thread():
    size = 16
    img = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    for y in range(size):
        img.putpixel((7, y), (240, 240, 245, 210))
        img.putpixel((8, y), (240, 240, 245, 90))
    save(img, "thread")


def eye():
    """A tiny dark eye with a highlight, for heads."""
    img = Image.new("RGBA", (8, 8), (20, 18, 16, 255))
    img.putpixel((5, 2), (255, 255, 255, 255))
    img.putpixel((5, 3), (200, 200, 200, 255))
    save(img, "eye")


if __name__ == "__main__":
    white()
    radial("glow", 32, 2.2)
    radial("pool", 32, 1.6, inner=0.15)
    butterfly("monarch", (232, 120, 20), (25, 20, 18), spots=(250, 250, 240), veins=(30, 22, 16))
    butterfly("cabbage", (245, 244, 235), (230, 230, 220), spots=(40, 40, 40), edge_w=1)
    butterfly("morpho", (40, 120, 235), (15, 20, 35), spots=(220, 230, 255))
    butterfly("brimstone", (240, 225, 80), (215, 200, 70), edge_w=1)
    butterfly("cherry", (250, 175, 205), (190, 90, 140), spots=(255, 240, 245))
    butterfly("peacock", (175, 40, 35), (60, 30, 25), eye=((30, 30, 60), (90, 140, 210), (250, 250, 250)))
    butterfly("moth", (150, 135, 115), (95, 85, 72), veins=(110, 98, 84), edge_w=1)
    butterfly("swallowtail", (245, 225, 120), (25, 22, 20), veins=(25, 22, 20))
    bird_wing()
    bat_wing()
    insect_wing("dragonfly_wing", 140, True)
    round_wing()
    thread()
    eye()
    print("textures written to", os.path.abspath(OUT))
