# -*- coding: utf-8 -*-
"""对比 董亮东8 / 董亮东9，并检查新码位在字体里是否存在"""
import io, collections
from fontTools.ttLib import TTFont

A = r"C:\Users\ASUS\Documents\董亮东8.txt"
B = r"C:\Users\ASUS\Documents\董亮东9.txt"
FONT = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets\hzfont.ttf"


def is_pua(o):
    return 0xF0000 <= o <= 0x10FFFD or 0xE000 <= o <= 0xF8FF


def load(p):
    rows = []
    with io.open(p, "r", encoding="utf-8-sig", errors="replace") as f:
        for line in f:
            rows.append(line.rstrip("\r\n"))
    return rows


a, b = load(A), load(B)
print("行数 %d / %d" % (len(a), len(b)))

diff = [(i + 1, x, y) for i, (x, y) in enumerate(zip(a, b)) if x != y]
print("不同行数 %d" % len(diff))
for ln, old, new in diff[:40]:
    print("行 %d\n  OLD %r\n  NEW %r" % (ln, old, new))
if len(diff) > 40:
    print("……还有 %d 行" % (len(diff) - 40))

# 码位集合变化
def cps(rows):
    s = set()
    for line in rows:
        for ch in line:
            if is_pua(ord(ch)):
                s.add(ord(ch))
    return s

ca, cb = cps(a), cps(b)
print("码位 8=%d 9=%d；仅9有 %d，仅8有 %d" % (len(ca), len(cb), len(cb - ca), len(ca - cb)))
print("仅9有:", [hex(c) for c in sorted(cb - ca)])
print("仅8有:", [hex(c) for c in sorted(ca - cb)])

f = TTFont(FONT, lazy=True)
cm = {}
for t in f["cmap"].tables:
    if t.isUnicode():
        cm.update(t.cmap)
missing = [c for c in cb if c not in cm]
print("字体缺字（董9用到的码位）:", len(missing), [hex(c) for c in missing[:20]])
