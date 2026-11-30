# -*- coding: utf-8 -*-
"""分析 in5 字形与其它音节字形的高度差异。"""
import sys, pathlib, statistics

WS = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(WS / "tools" / "pylibs"))

from fontTools.ttLib import TTFont

ROOT = pathlib.Path(__file__).resolve().parent.parent
FONT = ROOT / "assets" / "hzfont.ttf"
font = TTFont(str(FONT))
cmap = font.getBestCmap()
gs = font.getGlyphSet()

syl = {}
for line in (ROOT / "assets" / "dict.tsv").read_text(encoding="utf-8").splitlines():
    s, g = line.split("\t")
    syl[s] = list(g)

print("upem", font["head"].unitsPerEm)
print("hhea asc/desc", font["hhea"].ascent, font["hhea"].descent)

rows = []
for s, glyphs in syl.items():
    for i, ch in enumerate(glyphs):
        gname = cmap.get(ord(ch))
        if not gname:
            continue
        g = gs[gname]
        # 直接读 glyf 里的边界
        glyf = font["glyf"][gname]
        glyf.recalcBounds(font["glyf"])
        rows.append((s, i + 1, gname, glyf.xMin, glyf.yMin, glyf.xMax, glyf.yMax))

heights = [r[6] - r[4] for r in rows]
print("glyph count", len(rows))
print("height min/median/max", min(heights), statistics.median(heights), max(heights))

# 按高度排序看异常
rows_sorted = sorted(rows, key=lambda r: r[6] - r[4])
print("\n--- 最矮的 12 个 ---")
for r in rows_sorted[:12]:
    print(f"{r[0]:>8} v{r[1]} {r[2]:<10} y={r[4]}..{r[6]} h={r[6]-r[4]}")

print("\n--- in 系列 ---")
for r in rows:
    if r[0].startswith("in"):
        print(f"{r[0]:>8} v{r[1]} {r[2]:<10} x={r[3]}..{r[5]} y={r[4]}..{r[6]} h={r[6]-r[4]}")

print("\n--- 参考音节 ---")
for key in ["an1", "an5", "im5", "iu5", "un5", "m5", "ng5"]:
    for r in rows:
        if r[0] == key:
            print(f"{r[0]:>8} v{r[1]} {r[2]:<10} y={r[4]}..{r[6]} h={r[6]-r[4]}")
