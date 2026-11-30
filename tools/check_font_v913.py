# -*- coding: utf-8 -*-
"""核对新旧 hzfont 对 董亮东8.txt 的覆盖情况"""
import io, os, hashlib
from fontTools.ttLib import TTFont

DICT = r"C:\Users\ASUS\Documents\董亮东8.txt"
NEW = r"C:\Users\ASUS\Doubao\chats\2026-11-28\new-chat\化州文-董亮东8.ttf"
OLD = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets\hzfont.ttf"


def is_pua(o):
    return 0xF0000 <= o <= 0x10FFFD or 0xE000 <= o <= 0xF8FF


used = set()
rows = 0
with io.open(DICT, "r", encoding="utf-8", errors="replace") as f:
    for line in f:
        line = line.rstrip("\r\n")
        if "\t" not in line:
            continue
        rows += 1
        code, val = line.split("\t", 1)
        for ch in val:
            if is_pua(ord(ch)):
                used.add(ord(ch))
print("字典行数 %d，用到的私用区码位 %d" % (rows, len(used)))

for path in (OLD, NEW):
    f = TTFont(path, lazy=True)
    cm = {}
    for t in f["cmap"].tables:
        if t.isUnicode():
            cm.update(t.cmap)
    missing = [c for c in used if c not in cm]
    data = open(path, "rb").read()
    print("== %s" % path)
    print("   cmap %d  numGlyphs %d  缺字 %d  family=%s  version=%s"
          % (len(cm), f["maxp"].numGlyphs, len(missing),
             f["name"].getDebugName(1), f["name"].getDebugName(5)))
    print("   size %d  sha256=%s" % (len(data), hashlib.sha256(data).hexdigest()))
    if missing:
        print("   缺字示例", [hex(c) for c in missing[:10]])

# 字形轮廓是否逐字一致
fo = TTFont(OLD, lazy=True)
fn = TTFont(NEW, lazy=True)
co, cn = {}, {}
for t in fo["cmap"].tables:
    if t.isUnicode():
        co.update(t.cmap)
for t in fn["cmap"].tables:
    if t.isUnicode():
        cn.update(t.cmap)
same = 0
diff = []
for cp, name in co.items():
    if cn.get(cp) != name:
        diff.append((hex(cp), name, cn.get(cp)))
    else:
        same += 1
print("码位映射一致 %d，不一致 %d" % (same, len(diff)))
if diff:
    print("前 10 处差异", diff[:10])
print("glyf 表同一对象数：hmtx 长度 %d / %d" % (len(fo["hmtx"].metrics), len(fn["hmtx"].metrics)))
