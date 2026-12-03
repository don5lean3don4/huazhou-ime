# -*- coding: utf-8 -*-
"""v8.1 双栏示意图：上面词语栏，下面原来的候选栏（字形 + 汉字）。"""
import pathlib

from PIL import Image, ImageDraw, ImageFont

R = pathlib.Path(r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11")
HZ = str(R / "assets" / "hzfont.ttf")
UI = r"C:\Windows\Fonts\msyh.ttc"

dict_rows = {}
for line in (R / "assets" / "dict.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    dict_rows[p[0]] = {"glyphs": list(p[1]), "hanzi": p[2] if len(p) > 2 else "",
                       "gloss": p[3] if len(p) > 3 else ""}
words = [l.split("\t") for l in (R / "assets" / "words.tsv").read_text(encoding="utf-8").splitlines()]
a5_words = [w for w in words if w[0] == "a5"]
row = dict_rows["a5"]

S = 3
W, H = 1200, 430
img = Image.new("RGB", (W, H), (233, 235, 239))
dr = ImageDraw.Draw(img)

f_lbl = ImageFont.truetype(UI, 9 * S)
f_lbl2 = ImageFont.truetype(UI, 10 * S)
f_buf = ImageFont.truetype(UI, 15 * S)
f_g = ImageFont.truetype(HZ, 22 * S)
f_w = ImageFont.truetype(HZ, 11 * S)
f_h = ImageFont.truetype(UI, 18 * S)
f_cap = ImageFont.truetype(UI, 9 * S)


def chip(x, y, w, h, bg, text, font, color, label, lcol):
    dr.rounded_rectangle([x, y, x + w, y + h], radius=9 * S, fill=bg)
    bb = dr.textbbox((0, 0), text, font=font)
    dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + 4 * S), text, font=font, fill=color)
    bb = dr.textbbox((0, 0), label, font=f_lbl)
    dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + h - 11 * S), label, font=f_lbl, fill=lcol)


# 词语栏
dr.text((16, 14), "词语栏（新增的一排）：选过的带 ★，排最前", font=f_lbl2, fill=(60, 70, 82))
dr.rounded_rectangle([0, 44, W, 44 + 44 * S], radius=0, fill=(244, 245, 247))
x = 16
for i, w in enumerate(a5_words[:3]):
    star = (i == 1)
    cw = 108 * S
    chip(x, 50, cw, 38 * S, (255, 228, 186) if star else (255, 243, 223), w[2], f_w, (27, 31, 36),
         ("★ " if star else "") + "词 " + w[1], (154, 106, 34))
    x += cw + 6 * S

# 候选栏
dr.text((16, 190), "候选栏（和原来一样）：只放化州文字形 + 汉字", font=f_lbl2, fill=(60, 70, 82))
dr.rounded_rectangle([0, 220, W, 220 + 58 * S], radius=0, fill=(233, 235, 239))
x = 16
dr.rounded_rectangle([x, 232, x + 52 * S, 232 + 44 * S], radius=10 * S, fill=(255, 255, 255))
bb = dr.textbbox((0, 0), "a5", font=f_buf)
dr.text((x + (52 * S - (bb[2] - bb[0])) / 2 - bb[0], 244), "a5", font=f_buf, fill=(27, 31, 36))
x += 52 * S + 8 * S
for i, g in enumerate(row["glyphs"]):
    cw = 42 * S
    chip(x, 228, cw, 52 * S, (255, 255, 255), g, f_g, (27, 31, 36), "a5" if i == 0 else "a5·2", (107, 116, 128))
    x += cw + 4 * S
for ch in row["hanzi"]:
    cw = 38 * S
    chip(x, 228, cw, 52 * S, (230, 240, 251), ch, f_h, (27, 31, 36), "汉", (60, 110, 159))
    x += cw + 4 * S

dr.text((16, 390), "词语多了也不会挤：词在上一排横向滑动，字形和汉字保持原来的位置和大小。", font=f_cap, fill=(90, 98, 108))

img.save(R / "preview-two-rows.png")
print("saved", img.size)
