# -*- coding: utf-8 -*-
"""检查 4444-Regular 是否覆盖字典里的全部字形，并导出几个候选图标字形。"""
import struct, pathlib, sys
from PIL import Image, ImageDraw, ImageFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
FONT = ROOT / "assets" / "hzfont.ttf"
data = FONT.read_bytes()


def u16(o):
    return struct.unpack(">H", data[o:o + 2])[0]


def u32(o):
    return struct.unpack(">I", data[o:o + 4])[0]


tables = {}
for i in range(u16(4)):
    rec = 12 + i * 16
    tables[data[rec:rec + 4].decode("latin1")] = (u32(rec + 8), u32(rec + 12))

print("tables:", sorted(tables))
cmap_off = tables["cmap"][0]
best = None
for i in range(u16(cmap_off + 2)):
    pid, eid, off = u16(cmap_off + 4 + i * 8), u16(cmap_off + 6 + i * 8), u32(cmap_off + 8 + i * 8)
    fmt = u16(cmap_off + off)
    if fmt == 12:
        best = cmap_off + off

n_groups = u32(best + 12)
cmap = {}
for g in range(n_groups):
    o = best + 16 + g * 12
    sc, ec, sg = u32(o), u32(o + 4), u32(o + 8)
    for c in range(sc, ec + 1):
        cmap[c] = sg + (c - sc)
print("codepoints", len(cmap), "range U+%X..U+%X" % (min(cmap), max(cmap)))
print("numGlyphs", u16(tables["maxp"][0] + 4))

# 字典覆盖率
missing = []
total = 0
for line in (ROOT / "assets" / "dict.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    s, g = p[0], p[1] if len(p) > 1 else ""
    for ch in g:
        total += 1
        if ord(ch) not in cmap:
            missing.append((s, hex(ord(ch))))
for line in (ROOT / "assets" / "letter_index.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    total += 1
    if ord(p[2]) not in cmap:
        missing.append((p[1], hex(ord(p[2]))))
print("dict glyphs", total, "missing", len(missing), missing[:5])

# 取 fa1 / zau1 的字形做对比图
syl = {}
for line in (ROOT / "assets" / "dict.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    if len(p) >= 2:
        syl[p[0]] = list(p[1])

f_big = ImageFont.truetype(str(FONT), 220)
cands = ["fa1", "zau4", "fa1zau4" if "fa1zau4" in syl else "zau1", "ngo5"]
img = Image.new("RGB", (260 * 4, 320), "white")
d = ImageDraw.Draw(img)
label = ImageFont.truetype(r"C:\Windows\Fonts\msyh.ttc", 22)
for i, key in enumerate(cands):
    g = syl.get(key, [""])[0]
    if g:
        d.text((i * 260 + 20, 20), g, font=f_big, fill="black")
    d.text((i * 260 + 20, 280), key, font=label, fill="#666")
img.save(ROOT / "tools" / "icon_candidates.png")
print("saved candidates")
