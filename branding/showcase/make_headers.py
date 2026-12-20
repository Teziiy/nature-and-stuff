"""
Animated section headers: the title carved in Elephant on a strip of dusk, a pixel butterfly (one of the mod's own
wing textures) fluttering along a wavy path across it, a fern-green rule drawing itself in underneath, and fireflies
blinking. Each section gets its own butterfly. Usage: python make_headers.py
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from style import (DISPLAY, FERN, FOREST, GOLD, INK, LABEL, MOSS, PARCHMENT, ROOT, butterfly, carved, font,
                   glow_dot, save_webp, text_mask)

OUT = ROOT / "media"
W, H = 960, 150
N = 40

HEADERS = {
    "h_meet": ("Meet the locals", "monarch"),
    "h_water": ("By the water", "morpho"),
    "h_night": ("After dark", "moth"),
    "h_small": ("The small stuff", "cherry"),
    "h_react": ("They notice you", "peacock"),
    "h_world": ("Weather & seasons", "brimstone"),
    "h_shaders": ("Shaders welcome", "swallowtail"),
    "h_settings": ("Settings", "cabbage"),
    "h_requirements": ("Requirements", "monarch"),
}


def strip(night=False):
    yy = np.linspace(0, 1, H, dtype=np.float32)[:, None, None]
    xx = np.linspace(0, 1, W, dtype=np.float32)[None, :, None]
    a = np.array((10, 20, 16) if night else INK, np.float32)
    b = np.array(FOREST, np.float32)
    arr = a + (b - a) * np.clip(0.9 - yy * 0.6 - np.abs(xx - 0.5) * 0.6, 0, 1)
    img = Image.fromarray(np.broadcast_to(arr, (H, W, 3)).clip(0, 255).astype(np.uint8), "RGB").convert("RGBA")
    # fade the strip out at both ends so it sits softly on either Modrinth theme
    alpha = np.clip(np.minimum(np.linspace(0, 1, W) / 0.12, np.linspace(1, 0, W) / 0.12), 0, 1)
    alpha = (alpha[None, :] * np.clip(np.minimum(np.linspace(0, 1, H) / 0.18, np.linspace(1, 0, H) / 0.18), 0, 1)[:, None])
    img.putalpha(Image.fromarray((alpha * 255).astype(np.uint8), "L"))
    return img


def header(key, title, wing_name):
    base = strip(night=wing_name == "moth")
    mask = text_mask(title, DISPLAY, 66, pad=14, tracking=1)
    rnd = np.random.default_rng(abs(hash(key)) % 2 ** 32)
    flies = [(rnd.uniform(0.08, 0.92), rnd.uniform(0.15, 0.85), rnd.uniform(0, 1)) for _ in range(7)]
    frames = []
    for i in range(N):
        t = i / N
        img = base.copy()
        for fx, fy, ph in flies:
            b = max(0.0, math.sin((t + ph) * 2 * math.pi))
            if b > 0.05:
                g = glow_dot(3, GOLD, strength=b * 0.9)
                img.alpha_composite(g, (int(fx * W - g.width / 2), int(fy * H - g.height / 2)))
        word = carved(mask, depth=7, shine=(t * 1.25) % 1.25 if t < 0.8 else 0.0)
        x0 = (W - word.width) // 2
        y0 = (H - word.height) // 2 - 10
        img.alpha_composite(word, (x0, y0))
        # the rule draws itself in from the middle, then rests
        k = min(1.0, t / 0.35)
        k = 1 - (1 - k) ** 3
        half = int((word.width * 0.42) * k)
        d = ImageDraw.Draw(img)
        cy = y0 + word.height - 4
        d.line((W // 2 - half, cy, W // 2 + half, cy), fill=MOSS + (255,), width=3)
        d.line((W // 2 - half, cy + 5, W // 2 + half, cy + 5), fill=FERN + (110,), width=1)
        for sx in (-1, 1):
            px = W // 2 + sx * half
            d.polygon([(px, cy - 4), (px + 4 * sx, cy + 1), (px, cy + 6), (px - 4 * sx, cy + 1)], fill=PARCHMENT + (255,))
        # the butterfly flutters across on a wavy path, flapping
        px = -60 + (W + 120) * t
        py = H * 0.5 + math.sin(t * 2 * math.pi * 2.2) * 32
        flap = 0.5 + 0.5 * math.cos(t * 2 * math.pi * 7)
        bf = butterfly(wing_name, 0.15 + 0.85 * flap, scale=2.2)
        bf = bf.rotate(-90 + 8 * math.cos(t * 2 * math.pi * 2.2), expand=True, resample=Image.NEAREST)
        img.alpha_composite(bf, (int(px - bf.width / 2), int(py - bf.height / 2)))
        frames.append(img)
    size = save_webp(frames, OUT / f"{key}.webp", 60, quality=76)
    print(f"{key}.webp {size // 1024} KB")


def main():
    for key, (title, wing_name) in HEADERS.items():
        header(key, title, wing_name)


if __name__ == "__main__":
    main()
