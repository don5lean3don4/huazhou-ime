# -*- coding: utf-8 -*-
"""v9.15 候选栏模拟示意：pak1 / pat1 的汉字候选，董9 新增字标红"""
import os
from PIL import Image, ImageDraw, ImageFont

OUT = r"C:\Users\ASUS\Doubao\chats\2026-11-28\new-chat-2\化州文输入法-v9.15-候选示意.png"
RANK = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets\hanzi_rank.tsv"

NEW = set("迫魄泊珀粕")
rows = {}
for line in open(RANK, encoding="utf-8"):
    p = line.rstrip("\n").split("\t")
    if len(p) >= 2:
        rows[p[0]] = p[1]

W, H = 1000, 560
img = Image.new("RGB", (W, H), "white")
d = ImageDraw.Draw(img)
title = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 30)
sub = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 19)
key = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 26)
cand = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 40)

d.text((36, 24), "化州文输入法 v9.15 · 候选栏模拟示意", font=title, fill=(20, 20, 20))
d.text((36, 68), "董亮东9 新增的 迫 / 魄 / 泊 / 珀 / 粕 已进入候选，红色为本次新增字", font=sub, fill=(120, 120, 120))

y = 112
for syl in ("pak1", "pat1", "no4"):
    label = syl if syl != "no4" else "no4（词组首音节）"
    d.text((36, y + 10), syl, font=key, fill=(90, 90, 90))
    x = 110
    for ch in rows[syl][:9]:
        tw = d.textlength(ch, font=cand)
        color = (200, 40, 40) if ch in NEW else (30, 30, 30)
        d.text((x, y), ch, font=cand, fill=color)
        x += int(tw) + 30
    d.line([(36, y + 62), (W - 36, y + 62)], fill=(225, 225, 225), width=1)
    y += 78

d.text((36, y + 6), "连起来打能出的词（语料已含）：", font=sub, fill=(100, 100, 100))
y2 = y + 40
lines = [
    ("pak1", "迫", "pak1 → 迫；配合其他音节：强迫 kean2-pak1、压迫 at1-pak1、从容不迫"),
    ("pat1", "魄泊珀粕", "pat1 → 迫魄泊珀粕；配合其他音节：魄力 pat1-leik3、停泊 tem2-pat1、琥珀 fu5-pat1"),
]
for syl, chars, txt in lines:
    d.text((48, y2), txt, font=sub, fill=(60, 60, 60))
    y2 += 30

d.text((36, H - 40), "示意图，非真机截图；候选顺序取自 hanzi_rank.tsv", font=sub, fill=(150, 150, 150))
img.save(OUT)
print("saved", OUT, os.path.getsize(OUT))
