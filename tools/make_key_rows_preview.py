# -*- coding: utf-8 -*-
"""v8.4 键位示意图：声调行挪到第三行。"""
import pathlib

from PIL import Image, ImageDraw, ImageFont

R = pathlib.Path(r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11")
HZ = str(R / "assets" / "hzfont.ttf")
UI = r"C:\Windows\Fonts\msyh.ttc"

letters = {}
for line in (R / "assets" / "letter_index.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    if len(p) >= 3 and len(p[1]) == 1:
        letters.setdefault(p[1], p[2])

BG = (233, 235, 239)
KEY = (255, 255, 255)
TONE = (201, 221, 245)
FUNC = (185, 195, 207)
TAB = (200, 212, 224)
TEXT = (27, 31, 36)
MUTED = (107, 116, 128)

S = 2
W = 1100
PAD = 12
ROW_H = 58
GAP = 4
CAP_H = 20

f_g = ImageFont.truetype(HZ, 22 * S)
f_hint = ImageFont.truetype(UI, 7 * S)
f_lat = ImageFont.truetype(UI, 14 * S)
f_tone = ImageFont.truetype(UI, 17 * S)
f_btn = ImageFont.truetype(UI, 14 * S)
f_cap = ImageFont.truetype(UI, 8 * S)
f_title = ImageFont.truetype(UI, 11 * S)
f_note = ImageFont.truetype(UI, 9 * S)

rows = [
    ("第 1 行", [("L", k) for k in "q w e r t y u i o p".split()], None),
    ("第 2 行", [("L", k) for k in "a s d f g h j k l".split()], None),
    ("第 3 行 ← 原顶部声调行（1–6）", [("T", str(i)) for i in range(1, 7)], TONE),
    ("第 4 行", [("L", k) for k in "z x c v b n m".split()] + [("F", "删")], None),
    ("第 5 行", [("A", "符号"), ("A", "英文"), ("A", "数字"), ("A", "字母"),
                 ("S", "空格"), ("F", "回车")], None),
]

weights = {"L": 1.0, "T": 1.0, "A": 1.2, "S": 2.4, "F": 1.4}
H = 44 + len(rows) * (ROW_H + GAP + CAP_H) + 34
img = Image.new("RGB", (W, H), BG)
dr = ImageDraw.Draw(img)
dr.text((PAD, 12), "化州文输入法 v8.4：声调 1–6 从顶部移到第 3 行（qwert / asdf 之后）",
        font=f_title, fill=(60, 70, 82))


def row_cells(spec):
    cells = []
    total = 0.0
    for kind, label in spec:
        wt = 1.4 if (kind == "F" and label == "删") else weights[kind]
        cells.append((kind, label, wt))
        total += wt
    return cells, total


y = 44
for title, spec, force_bg in rows:
    cells, total = row_cells(spec)
    avail = W - 2 * PAD - GAP * (len(cells) - 1)
    x = PAD
    for kind, label, wt in cells:
        cw = avail * wt / total
        bg = force_bg or (FUNC if kind == "F" else TAB if kind == "A" else KEY)
        dr.rounded_rectangle([x, y, x + cw, y + ROW_H], radius=9 * S, fill=bg,
                             outline=(205, 210, 218), width=1)
        cy = y + ROW_H / 2
        if kind == "L":
            g = letters.get(label)
            if g:
                bb = dr.textbbox((0, 0), g, font=f_g)
                dy = -6
                dr.text((x + (cw - (bb[2] - bb[0])) / 2 - bb[0], cy + dy - (bb[3] - bb[1]) / 2 - bb[1]),
                        g, font=f_g, fill=TEXT)
                bb2 = dr.textbbox((0, 0), label, font=f_hint)
                dr.text((x + (cw - (bb2[2] - bb2[0])) / 2 - bb2[0], y + ROW_H - 15),
                        label, font=f_hint, fill=MUTED)
            else:
                bb = dr.textbbox((0, 0), label, font=f_lat)
                dr.text((x + (cw - (bb[2] - bb[0])) / 2 - bb[0],
                         cy - (bb[3] - bb[1]) / 2 - bb[1]), label, font=f_lat, fill=TEXT)
        else:
            f = f_tone if kind == "T" else f_btn
            bb = dr.textbbox((0, 0), label, font=f)
            dr.text((x + (cw - (bb[2] - bb[0])) / 2 - bb[0],
                     cy - (bb[3] - bb[1]) / 2 - bb[1]), label, font=f, fill=TEXT)
        x += cw + GAP
    dr.text((PAD, y + ROW_H + 3), title, font=f_cap, fill=(90, 98, 108))
    y += ROW_H + GAP + CAP_H

dr.text((PAD, H - 30), "其它行顺序不变：字母照旧，最后一行仍是 符号 / 英文 / 数字 / 字母 + 空格 + 回车。",
        font=f_note, fill=(90, 98, 108))

img.save(R / "preview-key-rows.png")
print("saved", img.size)
