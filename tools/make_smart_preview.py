# -*- coding: utf-8 -*-
"""v8.5 智能候选示意图：联想 / 整句 / 自造词 / 存词 都在词语栏里。"""
import pathlib

from PIL import Image, ImageDraw, ImageFont

R = pathlib.Path(r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11")
HZ = str(R / "assets" / "hzfont.ttf")
UI = r"C:\Windows\Fonts\msyh.ttc"

dict_rows = {}
for line in (R / "assets" / "dict.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    dict_rows[p[0]] = {"glyphs": list(p[1]), "hanzi": p[2] if len(p) > 2 else ""}

wo = dict_rows["ngo2"]["glyphs"][0]      # 我
hai = dict_rows["hai6"]["glyphs"][0]     # 鞋
ho = dict_rows["ho2"]["glyphs"][0]       # 何

S = 3
W, H = 1400, 680
img = Image.new("RGB", (W, H), (233, 235, 239))
dr = ImageDraw.Draw(img)

f_cap = ImageFont.truetype(UI, 9 * S)
f_head = ImageFont.truetype(UI, 10 * S)
f_chip = ImageFont.truetype(UI, 8 * S)
f_gw = ImageFont.truetype(HZ, 11 * S)
f_gs = ImageFont.truetype(HZ, 8 * S)
f_buf = ImageFont.truetype(UI, 15 * S)
f_g = ImageFont.truetype(HZ, 22 * S)
f_h = ImageFont.truetype(UI, 18 * S)


def chip(x, y, w, h, bg, text, font, color, label, lcol, radius=9):
    dr.rounded_rectangle([x, y, x + w, y + h], radius=radius * S, fill=bg)
    bb = dr.textbbox((0, 0), text, font=font)
    dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + 3 * S), text, font=font, fill=color)
    bb = dr.textbbox((0, 0), label, font=f_chip)
    dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + h - 10 * S), label, font=f_chip, fill=lcol)


dr.text((16, 12), "上屏之后：词语栏直接给「联想」（按上文预测下一个词）", font=f_head, fill=(60, 70, 82))
dr.rounded_rectangle([0, 42, W, 42 + 44 * S], radius=0, fill=(243, 245, 247))
x = 16
for glyph, label in [(hai, "联想"), (hai + ho, "联想"), (wo + hai, "整句"), (wo + hai, "整句·汉")]:
    cw = 120 * S if len(glyph) > 1 else 70 * S
    bg = (227, 241, 232) if label.startswith("联想") else (230, 237, 248)
    lc = (63, 122, 86) if label.startswith("联想") else (59, 94, 140)
    chip(x, 50, cw, 38 * S, bg, glyph, f_gs if len(glyph) > 1 else f_gw, (27, 31, 36), label, lc)
    x += cw + 6 * S

dr.text((16, 200), "连着打的字自动变自造词，点「存词」立刻收下", font=f_head, fill=(60, 70, 82))
dr.rounded_rectangle([0, 230, W, 230 + 44 * S], radius=0, fill=(243, 245, 247))
x = 16
chip(x, 238, 110 * S, 38 * S, (255, 230, 192), wo + hai, f_gs, (27, 31, 36), "★ 自造", (138, 90, 18))
x += 110 * S + 8 * S
chip(x, 238, 100 * S, 38 * S, (221, 229, 239), wo + hai, f_gs, (27, 31, 36), "存词", (67, 86, 107))
x += 100 * S + 8 * S
dr.text((x, 250), "（自造词连读音一起存，下次打同一音节就在最前）", font=f_cap, fill=(90, 98, 108))

dr.text((16, 400), "候选栏不变：还是 拼音 + 字形 + 汉字，上下文词频只在同组内重排", font=f_cap, fill=(90, 98, 108))
dr.rounded_rectangle([0, 424, W, 424 + 58 * S], radius=0, fill=(233, 235, 239))
x = 16
dr.rounded_rectangle([x, 436, x + 52 * S, 436 + 44 * S], radius=10 * S, fill=(255, 255, 255))
bb = dr.textbbox((0, 0), "ngo2", font=f_buf)
dr.text((x + (52 * S - (bb[2] - bb[0])) / 2 - bb[0], 448), "ngo2", font=f_buf, fill=(27, 31, 36))
x += 52 * S + 8 * S
for i, g in enumerate(dict_rows["ngo2"]["glyphs"]):
    chip(x, 432, 42 * S, 52 * S, (255, 255, 255), g, f_g, (27, 31, 36), "ngo2" if i == 0 else "ngo2·2", (107, 116, 128), 10)
    x += 46 * S
for ch in dict_rows["ngo2"]["hanzi"]:
    chip(x, 432, 38 * S, 52 * S, (230, 240, 251), ch, f_h, (27, 31, 36), "汉", (60, 110, 159), 10)
    x += 42 * S

img.save(R / "preview-smart-v85.png")
print("saved", img.size)
