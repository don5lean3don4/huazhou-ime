# -*- coding: utf-8 -*-
"""取若干音节的字形，检查 hzfont 在 PIL 里渲染是否正常"""
import io, os
from PIL import Image, ImageDraw, ImageFont

ROOT = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11"
FONT = os.path.join(ROOT, "assets", "hzfont.ttf")
DICT = os.path.join(ROOT, "assets", "dict.tsv")

rows = {}
for line in io.open(DICT, encoding="utf-8"):
    p = line.rstrip("\n").split("\t")
    if len(p) >= 3 and p[0]:
        rows[p[0]] = (p[1], p[2])

for s in ("nei2", "hou1", "ci2", "pak1", "kat4", "kak4", "a1", "mou5", "dei2", "srang4"):
    print(s, "->", rows.get(s))

W, H = 1200, 260
img = Image.new("RGB", (W, H), "black")
d = ImageDraw.Draw(img)
f = ImageFont.truetype(FONT, 100)
x = 40
for s in ("nei2", "hou1", "ci2", "pak1", "kat4", "kak4"):
    g = rows[s][0][0]
    d.text((x, 40), g, font=f, fill="white")
    d.text((x, 170), s, font=ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 26), fill="#888888")
    x += 185
img.save(os.path.join(ROOT, "preview_promo_glyphs.png"))
print("saved preview")
