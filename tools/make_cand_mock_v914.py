# -*- coding: utf-8 -*-
"""画一张 v9.14 候选栏模拟示意：ci1/ci2/ci3/ci5 的汉字候选，董8 新增字标红"""
import os
from PIL import Image, ImageDraw, ImageFont

OUT = r"C:\Users\ASUS\Doubao\chats\2026-11-28\new-chat-2\化州文输入法-v9.14-候选示意.png"
RANK = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets\hanzi_rank.tsv"

NEW = set("处除杵橱滁")
rows = {}
for line in open(RANK, encoding="utf-8"):
    p = line.rstrip("\n").split("\t")
    if len(p) >= 2 and p[0] in ("ci1", "ci2", "ci3", "ci5"):
        rows[p[0]] = p[1]

W, H = 1000, 640
img = Image.new("RGB", (W, H), "white")
d = ImageDraw.Draw(img)
title = ImageFont.truetype("C:/Windows/Fonts/msyhbd.ttc", 30)
sub = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 19)
key = ImageFont.truetype("C:/Windows/Fonts/consola.ttf", 26)
cand = ImageFont.truetype("C:/Windows/Fonts/msyh.ttc", 40)

d.text((36, 24), "化州文输入法 v9.14 · 候选栏模拟示意", font=title, fill=(20, 20, 20))
d.text((36, 68), "董亮东8 新增的 处 / 除 / 杵 / 橱 / 滁 已进入候选，红色为本次新增字", font=sub, fill=(120, 120, 120))

y = 112
for syl in ("ci1", "ci2", "ci3", "ci5"):
    d.text((36, y + 10), syl, font=key, fill=(90, 90, 90))
    x = 110
    for ch in rows[syl][:9]:
        tw = d.textlength(ch, font=cand)
        color = (200, 40, 40) if ch in NEW else (30, 30, 30)
        d.text((x, y), ch, font=cand, fill=color)
        x += int(tw) + 30
    d.line([(36, y + 62), (W - 36, y + 62)], fill=(225, 225, 225), width=1)
    y += 78

# 后段位置说明
d.text((36, y + 8), "大字行只画前 9 位；靠后的新增字位置如下（1 起算）：", font=sub, fill=(100, 100, 100))
y2 = y + 42
for syl in ("ci2", "ci3"):
    pos = {ch: rows[syl].index(ch) + 1 for ch in NEW if ch in rows[syl]}
    items = "、".join("%s 第%d位" % (ch, pos[ch]) for ch in sorted(pos, key=lambda c: pos[c]))
    d.text((48, y2), "%s：%s" % (syl, items), font=sub, fill=(60, 60, 60))
    y2 += 30

d.text((36, H - 40), "示意图，非真机截图；候选顺序取自 hanzi_rank.tsv", font=sub, fill=(150, 150, 150))
img.save(OUT)
print("saved", OUT, os.path.getsize(OUT))
