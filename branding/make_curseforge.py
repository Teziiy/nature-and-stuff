"""Builds branding/curseforge.html (the CurseForge description) from MODRINTH.md."""
import os, re, markdown
ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
md = open(os.path.join(ROOT, "MODRINTH.md"), encoding="utf-8").read()
# The same page on both sites; here the shader credit links to its CurseForge page.
md = md.replace("https://modrinth.com/shader/complementary-reimagined", "https://www.curseforge.com/minecraft/shaders/complementary-reimagined")
assert "modrinth.com" not in md
md += ("\n---\n\n*Made with AI assistance: the code, critter models and textures, icon and description were generated with Claude, "
       "an AI coding assistant. The ideas, design and in-game testing are by Teziiy. The mod doesn't use AI while it runs.*\n")
html = markdown.markdown(md, extensions=["tables"])
html = html.replace('<p align="center">', '<p style="text-align: center;">')
html = re.sub(r'<p><img alt="Nature &amp; Stuff" src="([^"]+)" /></p>',
              r'<p style="text-align: center;"><img src="\1" alt="Nature &amp; Stuff" width="100%" /></p>', html)
open(os.path.join(ROOT, "branding", "curseforge.html"), "w", encoding="utf-8").write(html)
print(len(html)); print(html[:900])
