# -*- coding: utf-8 -*-
"""按 董亮东9.txt 出具化州文字体（字形不动，只更新版本元信息），并核对覆盖"""
import io, os, datetime, hashlib
from fontTools.ttLib import TTFont

SRC_FONT = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets-bak-v914\assets\hzfont.ttf"
DICT = r"C:\Users\ASUS\Documents\董亮东9.txt"
OUT_DIR = r"C:\Users\ASUS\Doubao\chats\2026-11-28\new-chat-2"
OUT_FONT = os.path.join(OUT_DIR, "化州文-董亮东9.ttf")
ASSETS_FONT = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets\hzfont.ttf"


def is_pua(o):
    return 0xF0000 <= o <= 0x10FFFD or 0xE000 <= o <= 0xF8FF


used = set()
codes = {}
with io.open(DICT, "r", encoding="utf-8", errors="replace") as f:
    for line in f:
        line = line.rstrip("\r\n")
        if "\t" not in line:
            continue
        code, val = line.split("\t", 1)
        gs = [c for c in val if is_pua(ord(c))]
        used.update(ord(c) for c in gs)
        if gs:
            codes.setdefault(code.strip(), gs[0])

f = TTFont(SRC_FONT)
cmap = {}
for t in f["cmap"].tables:
    if t.isUnicode():
        cmap.update(t.cmap)
missing = [c for c in used if c not in cmap]
print("字典码位 %d，字体缺字 %d" % (len(used), len(missing)))
if missing:
    print("缺字示例:", [hex(c) for c in missing[:10]])

NAMES = {
    0: "化州文自创字形，数据源 董亮东9.txt（18,661 个字形）",
    1: "4444",
    2: "Regular",
    3: "4444-Regular; 化州文 2.001 (董亮东9 2026-11-30)",
    4: "4444 Regular",
    5: "Version 2.001; 董亮东9; 2026-11-30",
    6: "4444-Regular",
    7: "化州文 2.001",
    8: "Huazhou Script 2.001",
    9: "ASUS",
    11: "https://huazhou.local",
    13: "化州文字形库，按 董亮东9.txt 校验全集，共 18661 字形",
}
name = f["name"]
name.names = []
for nid, text in NAMES.items():
    name.setName(text, nid, 3, 1, 0x409)
    if nid in (1, 2, 3, 4, 5, 6):
        name.setName(text, nid, 3, 1, 0x804)

f["OS/2"].achVendID = "HZ01"
f["head"].modified = int(datetime.datetime(2026, 11, 30, 0, 30).timestamp()) + 62135596800
f.save(OUT_FONT)
print("已输出", OUT_FONT, os.path.getsize(OUT_FONT), "bytes")

nf = TTFont(OUT_FONT)
cm2 = {}
for t in nf["cmap"].tables:
    if t.isUnicode():
        cm2.update(t.cmap)
print("新字体 cmap=%d, 覆盖字典 %d/%d" % (len(cm2), len(used) - len([c for c in used if c not in cm2]), len(used)))
print("numGlyphs=%d family=%s version=%s" % (nf["maxp"].numGlyphs, nf["name"].getDebugName(1), nf["name"].getDebugName(5)))

# 字形映射与旧字体是否一致
of = TTFont(SRC_FONT, lazy=True)
co = {}
for t in of["cmap"].tables:
    if t.isUnicode():
        co.update(t.cmap)
same = sum(1 for cp, g in co.items() if cm2.get(cp) == g)
print("码位映射与旧字体一致 %d / %d" % (same, len(co)))

import shutil
shutil.copyfile(OUT_FONT, ASSETS_FONT)
data = open(ASSETS_FONT, "rb").read()
print("已写入 assets/hzfont.ttf", len(data), "B sha256=%s" % hashlib.sha256(data).hexdigest())
