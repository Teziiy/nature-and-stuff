"""Link badges for under the logo, drawn as specimen tags. Usage: python make_badges.py"""
from style import FOREST, GOLD, INK, MOSS, PARCHMENT, ROOT, tag

OUT = ROOT / "media"
BADGES = {
    "b_github": ("SOURCE ON GITHUB", PARCHMENT, INK),
    "b_issues": ("REPORT A BUG", PARCHMENT, INK),
    "b_licence": ("MIT LICENCE", PARCHMENT, INK),
    "b_client": ("CLIENT-SIDE ONLY", GOLD, INK),
}

if __name__ == "__main__":
    OUT.mkdir(exist_ok=True)
    for key, (text, bg, fg) in BADGES.items():
        im = tag(text, size=30, fg=fg, bg=bg, border=FOREST)
        im.save(OUT / f"{key}.png")
        print(key, im.size)
