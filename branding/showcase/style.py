"""
Shared look for the Nature & Stuff page: a naturalist's field journal at dusk. Heavy Victorian display lettering
(Elephant) carved out with layered depth, Gill Sans specimen-tag labels, parchment and moss on night-forest ink,
firefly-gold glows, and the mod's own pixel butterfly wings as ornaments.
Used by make_logo.py, make_headers.py, make_clips.py and make_icon.py.
"""
import math
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter, ImageFont

ROOT = Path(__file__).resolve().parent
REPO = ROOT.parent.parent
WINGS = REPO / "src/main/resources/assets/nature/textures/particle"
FONTS = Path("C:/Windows/Fonts")
DISPLAY = str(FONTS / "ELEPHNT.TTF")     # heavy Victorian serif, like an old field guide's title page
DISPLAY_I = str(FONTS / "ELEPHNTI.TTF")
LABEL = str(FONTS / "GILB____.TTF")      # Gill Sans bold: museum labels and specimen tags
LABEL_R = str(FONTS / "GIL_____.TTF")

INK = (14, 26, 20)
FOREST = (29, 58, 42)
FOREST_2 = (44, 84, 58)
MOSS = (127, 163, 90)
FERN = (170, 200, 110)
PARCHMENT = (239, 228, 200)
PARCHMENT_2 = (214, 196, 156)
GOLD = (255, 212, 94)
EMBER = (232, 119, 42)


def font(path, size):
    return ImageFont.truetype(path, size)


def wing(name, scale=4):
    """One of the mod's wing textures, scaled up crisply."""
    im = Image.open(WINGS / f"wing_{name}.png").convert("RGBA")
    return im.resize((int(im.width * scale), int(im.height * scale)), Image.NEAREST)


def butterfly(name, flap, scale=4):
    """A pixel butterfly seen from above: the wing texture mirrored, foreshortened by flap in [0, 1] (1 = open)."""
    w = wing(name, scale)
    open_w = max(2, int(w.width * (0.18 + 0.82 * flap)))
    right = w.resize((open_w, w.height), Image.NEAREST)
    left = right.transpose(Image.FLIP_LEFT_RIGHT)
    body_w = max(2, int(scale * 2))
    out = Image.new("RGBA", (open_w * 2 + body_w, w.height), (0, 0, 0, 0))
    out.alpha_composite(left, (0, 0))
    out.alpha_composite(right, (open_w + body_w, 0))
    d = ImageDraw.Draw(out)
    cx = open_w
    d.rectangle((cx, int(w.height * 0.12), cx + body_w - 1, int(w.height * 0.82)), fill=(34, 26, 20, 255))
    return out


def glow_dot(radius, color=GOLD, strength=1.0):
    """A soft firefly glow: bright core, wide halo."""
    size = radius * 8
    yy, xx = np.mgrid[0:size, 0:size].astype(np.float32)
    r = np.sqrt((xx - size / 2) ** 2 + (yy - size / 2) ** 2) / radius
    a = np.clip(np.exp(-r * r * 0.9) + 0.35 * np.exp(-r * 0.9), 0, 1) * strength
    img = np.zeros((size, size, 4), np.float32)
    img[..., :3] = color
    core = np.clip(1.6 - r, 0, 1)[..., None]
    img[..., :3] = img[..., :3] * (1 - core) + 255 * core
    img[..., 3] = a * 255
    return Image.fromarray(img.clip(0, 255).astype(np.uint8), "RGBA")


def text_mask(text, font_path, size, pad=40, tracking=0):
    f = font(font_path, size)
    asc, desc = f.getmetrics()
    w = int(sum(f.getlength(ch) for ch in text) + tracking * (len(text) - 1) + pad * 2)
    h = asc + desc + pad * 2
    m = Image.new("L", (w, h), 0)
    d = ImageDraw.Draw(m)
    x = pad
    for ch in text:
        d.text((x, pad), ch, font=f, fill=255)
        x += f.getlength(ch) + tracking
    bbox = m.getbbox()
    return m.crop((max(0, bbox[0] - pad), max(0, bbox[1] - pad), min(w, bbox[2] + pad), min(h, bbox[3] + pad)))


def carved(mask, fill_top=FERN, fill_bottom=MOSS, depth=10, side=FOREST, edge=PARCHMENT, edge_w=3, shine=0.0):
    """Lettering with layered depth: a dark extruded side going down-right, a parchment rim, a gradient face and an
    optional moving light sweep (shine in [0, 1) is where the sweep is)."""
    w, h = mask.size
    W, H = w + depth + 8, h + depth + 8
    out = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    # soft drop shadow
    sh = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    sh.paste((0, 0, 0, 150), (depth + 4, depth + 6), mask)
    out.alpha_composite(sh.filter(ImageFilter.GaussianBlur(6)))
    rim = mask.filter(ImageFilter.MaxFilter(edge_w * 2 + 1))
    # extrusion: stacked copies, darkening with depth
    for i in range(depth, 0, -1):
        k = 0.55 + 0.45 * (1 - i / depth)
        col = tuple(int(c * k) for c in side) + (255,)
        layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        layer.paste(col, (i, i), rim)
        out.alpha_composite(layer)
    rim_layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    rim_layer.paste(edge + (255,), (0, 0), rim)
    out.alpha_composite(rim_layer)
    # gradient face
    yy = np.linspace(0, 1, h, dtype=np.float32)[:, None]
    top = np.array(fill_top, np.float32)
    bot = np.array(fill_bottom, np.float32)
    face = top * (1 - yy[..., None]) + bot * yy[..., None]
    face = np.broadcast_to(face, (h, w, 3)).copy()
    if shine:
        xx = np.arange(w, dtype=np.float32)[None, :]
        band = np.exp(-(((xx - (shine * 1.6 - 0.3) * w) - yy * w * 0.25) / (w * 0.06)) ** 2)
        face += band[..., None] * 90
    # a fine engraved highlight on the upper edge of each letter
    inner = np.asarray(mask.filter(ImageFilter.MinFilter(3)), np.float32) / 255
    shifted = np.asarray(Image.fromarray((inner * 255).astype(np.uint8)).transform(mask.size, Image.AFFINE, (1, 0, 0, 0, 1, 2)), np.float32) / 255
    hi = np.clip(inner - shifted, 0, 1)[..., None]
    face = face * (1 - hi * 0.6) + np.array(PARCHMENT, np.float32) * hi * 0.6
    f = Image.fromarray(face.clip(0, 255).astype(np.uint8), "RGB").convert("RGBA")
    f.putalpha(mask)
    out.alpha_composite(f)
    return out


def rounded_mask(w, h, r):
    m = Image.new("L", (w, h), 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, w - 1, h - 1), r, fill=255)
    return m


def tag(text, size=22, fg=INK, bg=PARCHMENT, border=FOREST):
    """A specimen tag: parchment label with a punched hole and a thin ink border."""
    f = font(LABEL, size)
    tw = int(f.getlength(text))
    pad_x, pad_y = int(size * 0.7), int(size * 0.42)
    hole = int(size * 0.9)
    w = tw + pad_x * 2 + hole
    h = size + pad_y * 2
    im = Image.new("RGBA", (w + 6, h + 6), (0, 0, 0, 0))
    sh = Image.new("RGBA", im.size, (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle((3, 4, w + 2, h + 3), h // 4, fill=(0, 0, 0, 120))
    im.alpha_composite(sh.filter(ImageFilter.GaussianBlur(2)))
    d = ImageDraw.Draw(im)
    # tag shape: the hole end is clipped at the corners
    c = h // 3
    poly = [(c, 0), (w - 1, 0), (w - 1, h - 1), (c, h - 1), (0, h - 1 - c), (0, c)]
    d.polygon(poly, fill=bg + (255,), outline=border + (255,))
    d.line(poly + [poly[0]], fill=border + (255,), width=2)
    r = max(3, size // 6)
    cy = h // 2
    d.ellipse((hole // 2 - r + 2, cy - r, hole // 2 + r + 2, cy + r), fill=(0, 0, 0, 0), outline=border + (255,), width=2)
    d.text((hole + pad_x - 2, pad_y - size * 0.08), text, font=f, fill=fg + (255,))
    return im


def save_webp(frames, path, ms, quality=72, lossless=False):
    path = Path(path)
    path.parent.mkdir(parents=True, exist_ok=True)
    frames[0].save(path, save_all=True, append_images=frames[1:], duration=ms, loop=0,
                   quality=quality, method=5, lossless=lossless, minimize_size=True)
    return path.stat().st_size
