"""
Grades the raw footage from the showcase gametest (NATURE_GALLERY_ONLY=showcase) into the page's clips and the
Modrinth gallery's copies. Usage: python make_clips.py <footage dir> [clip names...]
Hero clips are 960 px wide at 2.2:1, paired clips 600 px at 16:10, the small-stuff mosaic 420 px at 4:3.
Speeds come from the real tick spacing (ticks.txt), so the badge always tells the truth.
"""
import math
import sys
from pathlib import Path

from PIL import Image, ImageDraw

import grade
from style import GOLD, PARCHMENT, ROOT, save_webp

OUT = ROOT / "media"
GALLERY = ROOT / "gallery"
HERO, PAIR, SMALL = 960, 600, 420
SHADER = "Complementary Reimagined"
BRIGHT = dict(bloom=0.12, gamma=0.85, contrast=1.1, sat=1.15)  # snow and sand
NIGHT = dict(bloom=0.45, lift=0.03, gamma=1.25, vignette=0.38)

# name: (folder, size, aspect, options). Options go to grade.make_clip.
CLIPS = {}


def clip(key, folder=None, size=PAIR, **opts):
    aspect = {HERO: 2.2, PAIR: 1.6, SMALL: 4 / 3}[size]
    CLIPS[key] = (folder or key, size, aspect, opts)


# --- meet the locals
clip("meadow", size=HERO, cy=0.45, zoom=1.15, name="Butterflies", gallery=True)
clip("songbirds", cy=0.42, zoom=1.15, first=30, name="Songbirds", gallery=True)
clip("squirrels", cy=0.62, zoom=1.35, name="Squirrels", gallery=True)
clip("fox", cx=0.43, cy=0.4, zoom=1.25, first=4, last=57, every=1, name="Fox at dusk", grade_args=dict(NIGHT, gamma=1.3))
clip("owl", cx=0.47, cy=0.55, zoom=1.9, last=56, name="Owl at dusk")
clip("starlings", size=HERO, cy=0.45, zoom=1.1, first=8, last=90, name="Starling flock", gallery=True)
clip("mice", cy=0.62, zoom=1.4, every=1, last=26, name="Field mice", gallery=True)
clip("nest", cy=0.5, zoom=1.2, name="Nest", gallery=True)
clip("woodpecker", cy=0.45, zoom=1.5, name="Woodpecker")
clip("hedgehogs", cx=0.4, cy=0.55, zoom=1.3, first=10, last=76, name="Hedgehogs", grade_args=NIGHT, gallery=True)
# --- by the water
clip("ducks", size=HERO, cy=0.55, zoom=1.2, name="Ducks", gallery=True)
clip("kingfisher", size=HERO, cx=0.5, cy=0.58, zoom=1.0, first=36, last=84, every=1, name="Kingfisher dive", gallery=True)
clip("heron", cx=0.45, cy=0.5, zoom=1.4, name="Heron")
clip("fish", cy=0.5, zoom=1.3, name="Fish")
clip("frogs", cx=0.47, cy=0.48, zoom=1.6, name="Frogs")
# --- after dark
clip("fireflies", size=HERO, cy=0.45, zoom=1.1, name="Fireflies", grade_args=NIGHT, gallery=True)
clip("glowworms", cy=0.35, zoom=1.05, name="Glow worms", grade_args=dict(NIGHT, gamma=1.1), gallery=True)
# --- the small stuff
clip("dragonflies", size=SMALL, cx=0.35, cy=0.42, zoom=1.15, every=1, last=28, name="Dragonflies")
clip("ladybirds", size=SMALL, cy=0.55, zoom=1.6, name="Ladybirds")
clip("snails", size=SMALL, cy=0.7, zoom=1.4, name="Snails")
# bees fly out of shot within a second: not used
# clip("bees", size=SMALL, cx=0.45, cy=0.72, zoom=1.6, name="Bees")
clip("ants", size=SMALL, cy=0.55, zoom=1.5, name="Ants")
clip("worms", size=SMALL, cx=0.4, cy=0.55, zoom=1.7, last=56, name="Worms")
clip("moles", size=SMALL, cy=0.6, every=1, cx=0.4, zoom=1.5, last=20, name="Moles")
clip("lizards", size=SMALL, cx=0.72, cy=0.78, zoom=1.35, name="Lizards", grade_args=BRIGHT)
# crow walks out of shot: not used
# clip("crows", size=SMALL, cx=0.32, cy=0.78, zoom=1.25, last=50, name="Crows")
clip("hares", size=SMALL, cy=0.55, zoom=1.3, last=70, name="Snow hares", grade_args=BRIGHT, gallery=True)
clip("crabs", cy=0.6, zoom=1.4, name="Crabs", grade_args=BRIGHT, gallery=True)
clip("gulls", cy=0.3, zoom=1.2, name="Gulls")
clip("swallows", cy=0.45, zoom=1.2, name="Swallows")
clip("moths", cy=0.35, zoom=1.3, name="Moths", grade_args=NIGHT, gallery=True)
# marsh lights read as a single dot at this distance: not used
clip("bats", size=SMALL, cx=0.47, cy=0.3, zoom=2.3, name="Bats", grade_args=dict(NIGHT, gamma=1.5))
# --- they notice you
clip("sprint", cy=0.45, zoom=1.1, every=1, first=8, last=38, name="Sprint, and they scatter", gallery=True)
clip("sneak", cy=0.45, zoom=1.1, last=50, name="Sneak, and they stay", gallery=True)
clip("headvisit", size=HERO, cy=0.35, zoom=1.15, name="Stand still long enough", gallery=True)
clip("feeding", cx=0.5, cy=0.6, zoom=1.5, name="Bread brings the birds down", gallery=True)
clip("chop", cx=0.5, cy=0.0, zoom=1.55, first=3, last=40, every=1, name="Chop a tree", gallery=True)
clip("bell", cx=0.47, cy=0.3, zoom=1.5, name="Ring a bell", gallery=True)
clip("fishing", cx=0.5, cy=0.5, zoom=2.2, first=12, last=64, every=1, name="The heron waits for your catch", gallery=True)
clip("campfire", cx=0.4, cy=0.4, zoom=1.4, name="Moths at the campfire", grade_args=NIGHT, gallery=True)
# --- weather and seasons
clip("storm", size=HERO, cy=0.5, zoom=1.15, first=8, last=80, every=1, ms=100, name="Into hiding before the storm", gallery=True)
clip("geese", cy=0.3, first=36, last=70, name="Geese, autumn and spring", gallery=True)


def wipe(folder, out, width=HERO, aspect=2.2, cy=0.5, frames=44, ms=60):
    """Before/after: 0000 (shaders off) and 0001 (shaders on) of the same moment, a gold line sweeping across."""
    a = Image.open(Path(folder) / "0000.png").convert("RGB")
    b = Image.open(Path(folder) / "0001.png").convert("RGB")
    box = grade.crop_box(a.width, a.height, aspect, 0.5, cy)
    size = (width, int(round(width / aspect)))
    ga = grade.grade(a.crop(box), bloom=0.0, vignette=0.0, contrast=1.0, sat=1.0, warmth=0.0).resize(size, Image.LANCZOS)
    gb = grade.grade(b.crop(box), bloom=0.15).resize(size, Image.LANCZOS)
    out_frames = []
    for i in range(frames):
        k = 0.5 - 0.5 * math.cos(i / frames * 2 * math.pi)
        x = int(size[0] * (0.06 + 0.88 * k))
        img = ga.copy()
        img.paste(gb.crop((0, 0, x, size[1])), (0, 0))
        d = ImageDraw.Draw(img)
        d.line((x, 0, x, size[1]), fill=GOLD, width=3)
        d.line((x + 2, 0, x + 2, size[1]), fill=PARCHMENT, width=1)
        out_frames.append(grade.frame_it(img, "SHADER ON  |  SHADER OFF", f"{SHADER} vs. none"))
    s = save_webp(out_frames, out, ms, quality=82)
    print(Path(out).name, s // 1024, "KB")


def still(folder, out, width=PAIR, box=None, badge=None, note=None):
    f = Image.open(Path(folder) / "0000.png").convert("RGB")
    if box:
        f = f.crop(box)
    g = grade.grade(f, bloom=0.0, vignette=0.0, contrast=1.0, sat=1.0, warmth=0.0)
    g = g.resize((width, int(width * g.height / g.width)), Image.LANCZOS)
    grade.frame_it(g, badge, note).save(out, "WEBP", quality=90)
    print(Path(out).name, Path(out).stat().st_size // 1024, "KB")


def main(footage, names):
    footage = Path(footage)
    for name, (folder, size, aspect, opts) in CLIPS.items():
        if names and name not in names:
            continue
        src = footage / folder
        if not src.exists():
            print("missing footage:", folder)
            continue
        o = dict(opts)
        gallery = o.pop("gallery", None)
        o.setdefault("note", SHADER)
        o.setdefault("every", 2)       # every second tick, shown at 10 fps: still real time
        o.setdefault("ms", 100 * o["every"] // 2)
        o.setdefault("quality", 62)
        grade.make_clip(src, OUT / f"c_{name}.webp", size, aspect, **o)
        if gallery:
            g = dict(o)
            g.pop("name", None)
            g["quality"] = 58
            grade.make_clip(src, GALLERY / f"g_{name}.webp", 800, 16 / 9, framed=False, **g)


if __name__ == "__main__":
    main(sys.argv[1], sys.argv[2:])
