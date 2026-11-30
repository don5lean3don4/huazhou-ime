# -*- coding: utf-8 -*-
"""v7：从 化州文.txt 生成 dict.tsv（音节/字形/汉字/释义）、letter_index.tsv、words.tsv"""
import re
import pathlib

SRC = pathlib.Path(r"C:\Users\ASUS\Documents\化州文.txt")
ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"


def is_pua(ch):
    return 0xF0000 <= ord(ch) <= 0xFFFFF


def is_han(ch):
    return 0x4E00 <= ord(ch) <= 0x9FFF


PAREN = re.compile(r"[（(]([^）)]*)[）)]")

rows = []
for line in SRC.read_text(encoding="utf-8-sig").splitlines():
    if "\t" not in line or not line.strip():
        continue
    syl, rest = line.split("\t", 1)
    body = PAREN.sub("", rest)
    glyphs = [c for c in body if is_pua(c)]
    hanzi = "".join(c for c in body if is_han(c))
    parens = [m.group(1) for m in PAREN.finditer(rest)]
    gloss_parts = []
    word_parts = []
    for p in parens:
        gl = [c for c in p if is_pua(c)]
        if len(gl) >= 2:
            word_parts.append("".join(gl))
            continue
        hz = "".join(c for c in p if is_han(c))
        if hz:
            hz = hz.strip()
            if hz and hz not in gloss_parts:
                gloss_parts.append(hz)
    rows.append((syl.strip(), glyphs, hanzi, "／".join(gloss_parts), word_parts))

syl_rows = {}
letters = []
word_src = []
for syl, glyphs, hanzi, gloss, words in rows:
    if not glyphs:
        continue
    if syl and syl[-1].isdigit():
        cur = syl_rows.setdefault(syl, {"glyphs": [], "hanzi": "", "gloss": ""})
        for g in glyphs:
            if g not in cur["glyphs"]:
                cur["glyphs"].append(g)
        if hanzi and not cur["hanzi"]:
            cur["hanzi"] = hanzi
        if gloss and not cur["gloss"]:
            cur["gloss"] = gloss
    else:
        letters.append((syl, glyphs[0]))
    for w in words:
        word_src.append((syl, w))

glyph2syl = {}
for syl, d in syl_rows.items():
    for g in d["glyphs"]:
        glyph2syl.setdefault(g, syl)

words = []
for first, w in word_src:
    sy = [glyph2syl.get(c) for c in w]
    if any(s is None for s in sy):
        continue
    words.append((first, "-".join(sy), w))

n_han = sum(len(d["hanzi"]) for d in syl_rows.values())
n_gloss = sum(1 for d in syl_rows.values() if d["gloss"])
print("syllables", len(syl_rows), "letters", len(letters), "words", len(words))
print("汉字条目", n_han, "有释义的音节", n_gloss)

with open(ASSETS / "dict.tsv", "w", encoding="utf-8", newline="\n") as f:
    for s in sorted(syl_rows, key=lambda x: (x[:-1], x[-1])):
        d = syl_rows[s]
        f.write(s + "\t" + "".join(d["glyphs"]) + "\t" + d["hanzi"] + "\t" + d["gloss"] + "\n")

with open(ASSETS / "letter_index.tsv", "w", encoding="utf-8", newline="\n") as f:
    for i, (roman, g) in enumerate(letters):
        f.write(("I" if i < 20 else "F") + "\t" + roman + "\t" + g + "\n")

with open(ASSETS / "words.tsv", "w", encoding="utf-8", newline="\n") as f:
    for first, pron, w in words:
        f.write(first + "\t" + pron + "\t" + w + "\n")

for p in sorted(ASSETS.iterdir()):
    print(" ", p.name, p.stat().st_size)
print("示例:", [(s, syl_rows[s]) for s in ["a1", "a5", "ha6", "ca1"]])
