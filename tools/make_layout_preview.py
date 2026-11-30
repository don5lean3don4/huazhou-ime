# -*- coding: utf-8 -*-
"""v8.6 键位示意图：1-6 声调回到第一排，一行 6 键。"""
import pathlib

from PIL import Image, ImageDraw, ImageFont

R = pathlib.Path(r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11")
HZ = str(R / "assets" / "hzfont.ttf")
UI = r"C:\Windows\Fonts\msyh.ttc"

glyph_of = {}
for line in (R / "assets" / "letter_index.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    if len(p) >= 3 and len(p[1]) == 1:
        glyph_of[p[1]] = p[2]

S = 3
W = 1180
rowh = 46 * S
pad = 5
img_w = W
rows = [
    ("第1行", list("123456"), "tone"),
    ("第2行", "q w e r t y u i o p".split(" "), None),
    ("第3行", "a s d f g h j k l".split(" "), None),
    ("第4行", "z x c v b n m".split(" ") + ["删"], None),
    ("第5行", ["符号", "英文", "数字", "字母", "空格", "回车"], "func"),
]
img_h = 175 + len(rows) * (rowh + pad * 2 + 18) + 70
img = Image.new("RGB", (img_w, img_h), (233, 235, 239))
dr = ImageDraw.Draw(img)

f_lbl = ImageFont.truetype(UI, 9 * S)
f_txt = ImageFont.truetype(UI, 13 * S)
f_g = ImageFont.truetype(HZ, 20 * S)
f_g2 = ImageFont.truetype(HZ, 14 * S)

# 顶部说明
dr.text((18, 20), "化州文输入法 v8.6：1–6 声调回到第 1 排，一行 6 个键", font=ImageFont.truetype(UI, 12 * S), fill=(30, 40, 54))
dr.text((18, 20 + 20 * S), "词语栏 / 候选栏不变，再下面就是这 5 行键区", font=f_lbl, fill=(90, 98, 108))

y = 190
for title, keys, kind in rows:
    dr.text((18, y - 24), title, font=f_lbl, fill=(110, 118, 130))
    x = 10
    usable = img_w - 20
    weights = []
    for k in keys:
        if k == "删":
            weights.append(1.4)
        elif k == "空格":
            weights.append(2.4)
        elif k == "回车":
            weights.append(1.4)
        elif kind == "func":
            weights.append(1.2)
        else:
            weights.append(1.0)
    unit = (usable - pad * 2 * len(keys)) / sum(weights)
    for k, wt in zip(keys, weights):
        w = unit * wt
        bg = (255, 255, 255)
        txtcol = (27, 31, 36)
        if kind == "tone":
            bg = (201, 221, 245)
        elif k in ("符号", "英文", "数字", "字母"):
            bg = (200, 212, 224)
        elif k in ("空格",):
            bg = (255, 255, 255)
        elif k in ("回车", "删"):
            bg = (185, 195, 207)
        dr.rounded_rectangle([x + pad, y, x + w - pad, y + rowh], radius=10 * S, fill=bg)
        g = glyph_of.get(k)
        if g and kind is None:
            bb = dr.textbbox((0, 0), g, font=f_g)
            dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + 4 * S), g, font=f_g, fill=txtcol)
            bb = dr.textbbox((0, 0), k, font=f_lbl)
            dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + rowh - 11 * S), k, font=f_lbl, fill=(107, 116, 128))
        else:
            fnt = f_g2 if kind == "tone" else f_txt
            size = 17 * S if kind == "tone" else 13 * S
            fnt = ImageFont.truetype(UI if kind != "tone" else UI, size)
            bb = dr.textbbox((0, 0), k, font=fnt)
            dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + (rowh - (bb[3] - bb[1])) / 2 - bb[1]), k, font=fnt, fill=txtcol)
        x += w
    y += rowh + pad * 2 + 18

dr.text((18, img_h - 40), "第 1 排是 1–6 声调；底部第 5 排仍是 符号 / 英文 / 数字 / 字母 + 空格 + 回车。",
        font=f_lbl, fill=(90, 98, 108))
img.save(R / "preview-keys-v86.png")
print("saved", img.size)
