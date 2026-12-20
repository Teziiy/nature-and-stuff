"""
The animated banner logo. Behind it runs real footage from the mod (fireflies over the glade at dusk, shader pack
on), softened like a shallow depth of field; on top, the title carved in Elephant with a light sweep, "& Stuff" in
firefly gold, a specimen-tag strapline, and two of the mod's own pixel butterflies looping round the lettering.
Usage: python make_logo.py <footage dir>   (uses <footage dir>/logo_bg)
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageFilter

import grade
from style import (DISPLAY, DISPLAY_I, EMBER, GOLD, ROOT, butterfly, carved, save_webp, tag, text_mask)

OUT = ROOT / "media"
W, H = 960, 400
N = 60


def background_frames(folder):
    frames, _ = grade.load_frames(folder)
    frames = frames[:N + 12]
    out = []
    for f in frames:
        box = grade.crop_box(f.width, f.height, W / H, 0.5, 0.55)
        g = grade.grade(f.crop(box), bloom=0.55, vignette=0.45, contrast=1.05, sat=1.2, lift=0.03, gamma=1.45)
        g = g.resize((W, H), Image.LANCZOS).filter(ImageFilter.GaussianBlur(1.6))
        out.append(g.convert("RGBA"))
    # loop seamlessly: cross-fade the tail into the head
    if len(out) > N:
        tail = out[N:]
        for k, t in enumerate(tail):
            a = (k + 1) / (len(tail) + 1)
            out[k] = Image.blend(t, out[k], a)
        out = out[:N]
    return out


def main(footage):
    bgs = background_frames(Path(footage) / "logo_bg")
    nature = text_mask("Nature", DISPLAY, 150, pad=16, tracking=3)
    stuff = carved(text_mask("& Stuff", DISPLAY_I, 84, pad=12), fill_top=(255, 232, 150), fill_bottom=EMBER, depth=7)
    strap = tag("WILDLIFE THAT NOTICES YOU  ·  CLIENT-SIDE", size=20)
    frames = []
    for i in range(N):
        t = i / N
        img = bgs[i % len(bgs)].copy()
        # darken behind the lettering so it reads on any frame
        shade = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        sh = Image.new("L", (W, H), 0)
        from PIL import ImageDraw
        ImageDraw.Draw(sh).ellipse((W * 0.14, H * 0.06, W * 0.86, H * 0.80), fill=95)
        shade.putalpha(sh.filter(ImageFilter.GaussianBlur(60)))
        img.alpha_composite(shade)
        word = carved(nature, depth=11, shine=(t * 1.4) % 1.4 if t < 0.7 else 0.0)
        x = (W - word.width) // 2 - 40
        y = 26
        img.alpha_composite(word, (x, y))
        img.alpha_composite(stuff, (x + word.width - stuff.width + 110, y + word.height - 34))
        img.alpha_composite(strap, ((W - strap.width) // 2, H - strap.height - 34))
        # two butterflies looping round the title on figure-of-eight paths
        for k, (name, ph, r) in enumerate((("monarch", 0.0, 1.0), ("morpho", 0.37, 0.82))):
            a = (t + ph) * 2 * math.pi
            px = W / 2 + math.sin(a) * W * 0.40 * r
            py = H * 0.42 + math.sin(2 * a) * H * 0.22 * r
            vx = math.cos(a) * W * 0.40 * r
            vy = 2 * math.cos(2 * a) * H * 0.22 * r
            ang = math.degrees(math.atan2(vx, -vy))
            flap = 0.5 + 0.5 * math.cos((t * 9 + ph) * 2 * math.pi)
            bf = butterfly(name, 0.15 + 0.85 * flap, scale=2.2)
            bf = bf.rotate(-ang, expand=True, resample=Image.NEAREST)
            img.alpha_composite(bf, (int(px - bf.width / 2), int(py - bf.height / 2)))
        framed = grade.frame_it(img.convert("RGB"), radius=22, glow_px=16)
        frames.append(framed)
    size = save_webp(frames, OUT / "logo.webp", 70, quality=78)
    print("logo.webp", size // 1024, "KB")
    frames[0].save(OUT / "logo_still.png")


if __name__ == "__main__":
    main(sys.argv[1])
