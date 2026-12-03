# -*- coding: utf-8 -*-
"""把 in5 的音节字形（U+F5871）拉齐到和其他字母一样的高度。

目标：以同音节另一字形 U+F5877 的边界为准（y=-160..1616，高 1776），
底边对齐、等比放大，字形比例不扭曲。
"""
import sys, pathlib

WS = pathlib.Path(__file__).resolve().parents[2]
sys.path.insert(0, str(WS / "tools" / "pylibs"))

from fontTools.ttLib import TTFont
from fontTools.ttLib.tables import ttProgram
from fontTools.ttLib.tables._g_l_y_f import GlyphCoordinates

ROOT = pathlib.Path(__file__).resolve().parent.parent
SRC = ROOT / "assets" / "hzfont.ttf"
DST = ROOT / "tools" / "hzfont-in5.ttf"

CP = 0xF5871          # in5 第一个字形
REF_CP = 0xF5877      # in5 第二个字形（作为高度基准）

font = TTFont(str(SRC))
cmap = font.getBestCmap()
glyf = font["glyf"]

gname = cmap[CP]
refname = cmap[REF_CP]
g = glyf[gname]
ref = glyf[refname]
g.recalcBounds(glyf)
ref.recalcBounds(glyf)

print("before:", gname, "y", g.yMin, "..", g.yMax, "h", g.yMax - g.yMin, "w", g.xMax - g.xMin)
print("target:", refname, "y", ref.yMin, "..", ref.yMax, "h", ref.yMax - ref.yMin, "w", ref.xMax - ref.xMin)
assert g.numberOfContours > 0, "expected a simple glyph"

target_h = ref.yMax - ref.yMin
cur_h = g.yMax - g.yMin
k = target_h / cur_h
x0 = float(g.xMin)
y0 = g.yMin

coords = []
for (x, y) in g.coordinates:
    coords.append((int(round(x0 + (x - x0) * k)), int(round(y0 + (y - y0) * k))))
g.coordinates = GlyphCoordinates(coords)

# 清掉旧 hinting，避免字节码和改过的轮廓不匹配
g.program = ttProgram.Program()
g.program.fromBytecode(b"")
if hasattr(g, "instructions"):
    g.instructions = None

g.recalcBounds(glyf)
print("after: ", gname, "y", g.yMin, "..", g.yMax, "h", g.yMax - g.yMin, "w", g.xMax - g.xMin)

font.save(str(DST))
print("saved", DST, DST.stat().st_size, "bytes")

# 复核：重新打开确认
f2 = TTFont(str(DST))
gg = f2["glyf"][f2.getBestCmap()[CP]]
gg.recalcBounds(f2["glyf"])
print("verify:", gg.yMin, gg.yMax, gg.yMax - gg.yMin)

