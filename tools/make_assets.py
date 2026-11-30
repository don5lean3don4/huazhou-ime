# -*- coding: utf-8 -*-
"""Build IME assets from the 化州文 table + bundle the font."""
import pathlib, shutil, collections, sys

SRC = pathlib.Path(r"C:\Users\ASUS\Documents\副本工作簿1化州文(1)3.txt")
FONT = pathlib.Path(r"C:\Users\ASUS\AppData\Local\Microsoft\Windows\Fonts\fa1zau4-Regular.ttf")
ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
ASSETS.mkdir(exist_ok=True)

rows = []
for ln in SRC.read_text(encoding="utf-16").splitlines():
    p = ln.split("\t")
    if len(p) == 2 and p[0] and p[1]:
        rows.append((p[0], p[1].strip()))

syl_glyphs = collections.OrderedDict()
letters = collections.OrderedDict()
for ch, syl in rows:
    if syl[-1].isdigit():
        syl_glyphs.setdefault(syl, []).append(ch)
    else:
        letters.setdefault(syl, []).append(ch)

# sanity: every syllable is [a-z]+digit
bad = [s for s in syl_glyphs if not (s[:-1].isalpha() and s[-1] in "123456")]
if bad:
    print("unexpected syllables:", bad[:10])
    sys.exit(1)

bases = sorted({s[:-1] for s in syl_glyphs})
print(f"entries={len(rows)} syllables={len(syl_glyphs)} bases={len(bases)} letters={len(letters)}")
print("glyphs per syllable:", collections.Counter(len(v) for v in syl_glyphs.values()))

with open(ASSETS / "dict.tsv", "w", encoding="utf-8", newline="\n") as f:
    for s in sorted(syl_glyphs, key=lambda x: (x[:-1], x[-1])):
        f.write(s + "\t" + "".join(syl_glyphs[s]) + "\n")

with open(ASSETS / "letters.tsv", "w", encoding="utf-8", newline="\n") as f:
    for s, gs in letters.items():
        f.write(s + "\t" + "".join(gs) + "\n")

# 字母表：每个「声母/韵母」条目单独一行（m 既是声母又是韵母，共 61 条）
# 表里前 20 条是声母，其后 41 条是韵母（按出现顺序判定，避免 m 重复归类出错）
INITIAL_COUNT = 20
with open(ASSETS / "letter_index.tsv", "w", encoding="utf-8", newline="\n") as f:
    i = 0
    for ch, syl in rows:
        if syl[-1].isdigit():
            continue
        f.write(("I" if i < INITIAL_COUNT else "F") + "\t" + syl + "\t" + ch + "\n")
        i += 1

shutil.copyfile(FONT, ASSETS / "hzfont.ttf")
print("font copied:", (ASSETS / "hzfont.ttf").stat().st_size, "bytes")
for p in sorted(ASSETS.iterdir()):
    print(" ", p.name, p.stat().st_size)

