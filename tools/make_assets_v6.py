# -*- coding: utf-8 -*-
"""v6：从 化州文.txt 生成 dict.tsv / letter_index.tsv / words.tsv（字体另行拷贝）"""
import re
import pathlib

SRC = pathlib.Path(r"C:\Users\ASUS\Documents\化州文.txt")
ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"


def is_pua(ch):
    return 0xF0000 <= ord(ch) <= 0xFFFFF


PAREN = re.compile(r"[（(]([^）)]*)[）)]")

rows = []
for line in SRC.read_text(encoding="utf-8-sig").splitlines():
    if "\t" not in line or not line.strip():
        continue
    syl, rest = line.split("\t", 1)
    body = PAREN.sub("", rest)
    glyphs = [c for c in body if is_pua(c)]
    parens = [m.group(1) for m in PAREN.finditer(rest)]
    rows.append((syl.strip(), glyphs, parens))

syl_glyphs = {}
letters = []
word_src = []
for syl, glyphs, parens in rows:
    if not glyphs:
        continue
    if syl and syl[-1].isdigit():
        for g in glyphs:
            syl_glyphs.setdefault(syl, [])
            if g not in syl_glyphs[syl]:
                syl_glyphs[syl].append(g)
    else:
        letters.append((syl, glyphs[0]))
    for p in parens:
        gl = [c for c in p if is_pua(c)]
        if len(gl) >= 2:
            word_src.append((syl, "".join(gl)))

glyph2syl = {}
for syl, gs in syl_glyphs.items():
    for g in gs:
        glyph2syl.setdefault(g, syl)

words = []
for first, w in word_src:
    sy = [glyph2syl.get(c) for c in w]
    if any(s is None for s in sy):
        continue
    words.append((first, "-".join(sy), w))

print("syllables", len(syl_glyphs), "letters", len(letters), "words", len(words))

with open(ASSETS / "dict.tsv", "w", encoding="utf-8", newline="\n") as f:
    for s in sorted(syl_glyphs, key=lambda x: (x[:-1], x[-1])):
        f.write(s + "\t" + "".join(syl_glyphs[s]) + "\n")

with open(ASSETS / "letter_index.tsv", "w", encoding="utf-8", newline="\n") as f:
    for i, (roman, g) in enumerate(letters):
        f.write(("I" if i < 20 else "F") + "\t" + roman + "\t" + g + "\n")

with open(ASSETS / "words.tsv", "w", encoding="utf-8", newline="\n") as f:
    for first, pron, w in words:
        f.write(first + "\t" + pron + "\t" + w + "\n")

for p in sorted(ASSETS.iterdir()):
    print(" ", p.name, p.stat().st_size)
for w in words:
    print("  word", w)
