"""Picks and crops the gallery images from a capture run (./gradlew runClientGameTest).

Usage: python branding/make_gallery.py <capture folder> [<shader capture folder>]
"""
import os
import sys

from PIL import Image

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
OUT = os.path.join(ROOT, "gallery")

# name in gallery/ : (shot, x, y, width of the 16:9 crop, or None for the whole shot)
PICKS = {
    "01_meadow": ("01_butterfly.png", None),
    "02_songbirds": ("15_songbird.png", (150, 60, 900)),
    "03_ducks": ("22_duck.png", (300, 300, 800)),
    "04_kingfisher": ("23_kingfisher.png", (650, 60, 700)),
    "05_squirrels": ("28_squirrel.png", (100, 250, 1000)),
    "06_starlings": ("18_starling.png", (300, 150, 1000)),
    "07_bees": ("03_bee.png", None),
    "08_snow_hares": ("34_hare.png", (420, 130, 800)),
    "09_glow_worms": ("06_glowworm.png", (420, 0, 800)),
    "10_heron_fishing": ("41_fishing_b.png", (300, 200, 1000)),
    "11_campfire_moths": ("42_campfire_b.png", (500, 100, 900)),
    "12_settings": ("settings.png", (0, 0, 860)),
    "13_mod_menu": ("modmenu.png", (0, 0, 860)),
}
SHADER_PICKS = {
    "14_shaders_meadow": ("shader_01_butterfly.png", None),
    "15_shaders_ducks": ("shader_22_duck.png", (300, 300, 800)),
}


def make(src_dir, picks):
    for name, (shot, box) in picks.items():
        im = Image.open(os.path.join(src_dir, shot)).convert("RGB")
        if box:
            x, y, w = box
            im = im.crop((x, y, x + w, y + w * 9 // 16)).resize((1600, 900), Image.LANCZOS)
        im.save(os.path.join(OUT, name + ".png"), optimize=True)
        print(name)


if __name__ == "__main__":
    os.makedirs(OUT, exist_ok=True)
    make(sys.argv[1], PICKS)
    if len(sys.argv) > 2:
        make(sys.argv[2], SHADER_PICKS)
