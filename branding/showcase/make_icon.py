"""
The animated project icon: the mod's own monarch wing texture as a butterfly flapping over a dusk-forest tile, with
fireflies blinking. Saved as a GIF (Modrinth only animates GIF icons) under 256 KB, plus PNG stills.
"""
import math

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from style import FOREST, FOREST_2, GOLD, INK, MOSS, ROOT, butterfly, glow_dot, rounded_mask

OUT = ROOT / "media"
S = 200
N = 20


def background():
    yy = np.linspace(0, 1, S, dtype=np.float32)[:, None, None]
    top = np.array(FOREST_2, np.float32)
    bot = np.array(INK, np.float32)
    arr = np.broadcast_to(top * (1 - yy) + bot * yy, (S, S, 3)).copy()
    # a moon-glow behind the butterfly
    y, x = np.mgrid[0:S, 0:S].astype(np.float32)
    r = np.sqrt((x - S * 0.5) ** 2 + (y - S * 0.44) ** 2) / S
    arr += (np.exp(-(r / 0.28) ** 2) * 46)[..., None] * np.array([1.0, 0.95, 0.7])
    img = Image.fromarray(arr.clip(0, 255).astype(np.uint8), "RGB").convert("RGBA")
    d = ImageDraw.Draw(img)
    # grass blades along the bottom, in two greens
    rnd = np.random.default_rng(3)
    for i in range(46):
        bx = int(rnd.uniform(-4, S + 4))
        bh = int(rnd.uniform(18, 52))
        lean = rnd.uniform(-10, 10)
        col = MOSS if i % 3 else FOREST
        d.polygon([(bx - 4, S), (bx + 4, S), (bx + lean, S - bh)], fill=col + (255,))
    return img


def frame(i, bg):
    t = i / N
    img = bg.copy()
    # fireflies blinking on their own rhythms
    for k, (fx, fy, ph) in enumerate(((0.17, 0.30, 0.0), (0.84, 0.24, 0.35), (0.78, 0.70, 0.62), (0.22, 0.74, 0.8))):
        b = 0.5 + 0.5 * math.sin((t + ph) * 2 * math.pi)
        if b > 0.12:
            g = glow_dot(4, GOLD, strength=b)
            img.alpha_composite(g, (int(fx * S - g.width / 2), int(fy * S - g.height / 2 + 4 * math.sin((t + ph) * 4 * math.pi))))
    # the butterfly: two flaps per loop, a gentle bob
    flap = 0.5 + 0.5 * math.cos(t * 2 * 2 * math.pi)
    bf = butterfly("monarch", 0.12 + 0.88 * flap, scale=2.6)
    bob = -7 * math.sin(t * 2 * math.pi)
    shadow = Image.new("RGBA", img.size, (0, 0, 0, 0))
    sb = Image.new("RGBA", bf.size, (0, 0, 0, 120))
    sb.putalpha(bf.getchannel("A").point(lambda a: 110 if a else 0))
    shadow.alpha_composite(sb, (int(S / 2 - bf.width / 2 + 8), int(S * 0.44 - bf.height / 2 + 16 - bob * 0.3)))
    img.alpha_composite(shadow.filter(ImageFilter.GaussianBlur(5)))
    img.alpha_composite(bf, (int(S / 2 - bf.width / 2), int(S * 0.44 - bf.height / 2 + bob)))
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    out.paste(img, (0, 0), rounded_mask(S, S, 36))
    return out


def main():
    bg = background()
    frames = [frame(i, bg) for i in range(N)]
    OUT.mkdir(parents=True, exist_ok=True)
    frames[0].save(OUT / "icon.png")
    for s in (64, 32):
        frames[0].resize((s, s), Image.LANCZOS).save(OUT / f"icon_{s}.png")
    # GIF: shared palette, transparency at the rounded corners
    pal_src = Image.new("RGB", (S, S * N))
    for i, f in enumerate(frames):
        pal_src.paste(f.convert("RGB"), (0, S * i))
    pal = pal_src.quantize(colors=200, method=Image.Quantize.MEDIANCUT)
    gif = []
    for f in frames:
        q = f.convert("RGB").quantize(palette=pal, dither=Image.Dither.NONE)
        alpha = f.getchannel("A")
        q.paste(255, (0, 0), alpha.point(lambda a: 255 if a < 128 else 0))
        gif.append(q)
    gif[0].save(OUT / "icon.gif", save_all=True, append_images=gif[1:], duration=70, loop=0, transparency=255, disposal=2, optimize=True)
    size = (OUT / "icon.gif").stat().st_size
    print("icon.gif", size // 1024, "KB")
    sheet = Image.new("RGBA", (S + 64 + 32 + 40, S), (30, 32, 36, 255))
    sheet.alpha_composite(frames[0], (0, 0))
    sheet.alpha_composite(frames[0].resize((64, 64), Image.LANCZOS), (S + 10, 20))
    sheet.alpha_composite(frames[0].resize((32, 32), Image.LANCZOS), (S + 84, 36))
    sheet.alpha_composite(frames[6].resize((64, 64), Image.LANCZOS), (S + 10, 120))
    sheet.save(ROOT / "media" / "icon_check.png")


if __name__ == "__main__":
    main()
