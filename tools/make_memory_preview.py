# -*- coding: utf-8 -*-
"""候选记忆示意图：打 a5 第一次 vs 选过 a5-zeik4 之后。"""
import pathlib

from PIL import Image, ImageDraw, ImageFont

R = pathlib.Path(r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime8")
HZ = str(R / "assets" / "hzfont.ttf")
UI = r"C:\Windows\Fonts\msyh.ttc"

words = [l.split("\t") for l in (R / "assets" / "words.tsv").read_text(encoding="utf-8").splitlines()]
a5 = [w for w in words if w[0] == "a5"]

S = 3
W, H = 1200, 560
img = Image.new("RGB", (W, H), (233, 235, 239))
dr = ImageDraw.Draw(img)

f_buf = ImageFont.truetype(UI, 15 * S)
f_w = ImageFont.truetype(HZ, 13 * S)
f_l = ImageFont.truetype(UI, 8 * S)
f_cap = ImageFont.truetype(UI, 10 * S)
f_title = ImageFont.truetype(UI, 12 * S)


def chip(x, y, w, h, bg, text, font, color, label, lcol):
    dr.rounded_rectangle([x, y, x + w, y + h], radius=10 * S, fill=bg)
    bb = dr.textbbox((0, 0), text, font=font)
    dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + 7 * S), text, font=font, fill=color)
    bb = dr.textbbox((0, 0), label, font=f_l)
    dr.text((x + (w - (bb[2] - bb[0])) / 2 - bb[0], y + h - 14 * S), label, font=f_l, fill=lcol)


def row(y, items, caption):
    x = 16
    dr.rounded_rectangle([x, y, x + 52 * S, y + 46 * S], radius=10 * S, fill=(255, 255, 255))
    bb = dr.textbbox((0, 0), "a5", font=f_buf)
    dr.text((x + (52 * S - (bb[2] - bb[0])) / 2 - bb[0], y + 14 * S), "a5", font=f_buf, fill=(27, 31, 36))
    x += 52 * S + 10 * S
    for glyph, label, star in items:
        w = 112 * S
        chip(x, y, w, 46 * S, (255, 230, 190) if star else (255, 243, 223), glyph, f_w,
             (27, 31, 36), ("★ " if star else "") + label, (154, 106, 34))
        x += w + 6 * S
    dr.text((16, y + 46 * S + 10), caption, font=f_cap, fill=(120, 128, 138))


def title(y, text):
    dr.text((16, y), text, font=f_title, fill=(60, 70, 82))


title(6, "打 a5（还没选过）：按字典顺序")
row(46, [(a5[0][2], "词 " + a5[0][1], False),
         (a5[1][2], "词 " + a5[1][1], False),
         (a5[2][2], "词 " + a5[2][1], False)],
    "第一次出现时，a5-si1 在前")

title(240, "选过一次 a5-zeik4 之后：它带 ★ 排到最前")
row(280, [(a5[1][2], "词 " + a5[1][1], True),
          (a5[0][2], "词 " + a5[0][1], False),
          (a5[2][2], "词 " + a5[2][1], False)],
    "同一屏里它已经跳到第一张")

dr.text((16, 470), "记忆存在 SharedPreferences 里：关掉输入法、重启手机都还在，卸载应用才会清空。",
        font=f_cap, fill=(90, 98, 108))
dr.text((16, 505), "单字字形和汉字候选也有同样的记忆；★ 表示被选过。",
        font=f_cap, fill=(120, 128, 138))

img.save(R / "preview-memory.png")
print("saved", img.size)
