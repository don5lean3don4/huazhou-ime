# -*- coding: utf-8 -*-
"""v9.15：从 董亮东9.txt 生成 dict.tsv / letter_index.tsv / words.tsv"""
import re
import pathlib

SRC = pathlib.Path(r"C:\Users\ASUS\Documents\董亮东9.txt")
ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"


def is_pua(ch):
    return 0xF0000 <= ord(ch) <= 0xFFFFF


def is_han(ch):
    cp = ord(ch)
    return (0x4E00 <= cp <= 0x9FFF) or (0x3400 <= cp <= 0x4DBF) or (0x20000 <= cp <= 0x2FA1F)


PAREN = re.compile(r"[（(]([^）)]*)[）)]")

SPLIT = re.compile("\t|\\s{2,}")  # 少数行用空格代替制表符
# 董亮东7 里有 32 行音节和字形之间漏了分隔符，例如 `nguouik1󸲥`。
NO_TAB = re.compile(r"^([A-Za-z]+[1-6])\s*([\U000F0000-\U000FFFFF].*)$")


def split_line(line):
    """音节行：以调号数字结尾的，制表符或连续空格都算分隔符。"""
    if "\t" in line:
        return line.split("\t", 1)
    parts = SPLIT.split(line.strip(), 1)
    if len(parts) == 2 and parts[0][-1:].isdigit():
        return parts
    m = NO_TAB.match(line.strip())
    if m:
        return [m.group(1), m.group(2)]
    return None


rows = []
for line in SRC.read_text(encoding="utf-8-sig").splitlines():
    if not line.strip():
        continue
    parts = split_line(line)
    if parts is None:
        continue
    syl = parts[0].strip()
    rest = parts[1] if len(parts) > 1 else ""
    body = PAREN.sub("", rest)
    glyphs = [c for c in body if is_pua(c)]
    hanzi = "".join(c for c in body if is_han(c))
    parens = [m.group(1) for m in PAREN.finditer(rest)]
    words, glosses = [], []
    for p in parens:
        gl = [c for c in p if is_pua(c)]
        if len(gl) >= 2:
            words.append("".join(gl))
        else:
            hz = "".join(c for c in p if is_han(c)).strip()
            if hz and hz not in glosses:
                glosses.append(hz)
    rows.append((syl, glyphs, hanzi, "／".join(glosses), words))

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

# 粤语高频字在 6 号字库里还没收，但不补的话「冇 / 嘅 / 嚟 / 啲」这类常用词打不出来。
# 这些字只补汉字候选，不新增字形；读音沿用现有音节。
EXTRA_HANZI = {
    "mou5": "冇",
    "ge3": "嘅",
    "lei4": "嚟",
    "di1": "啲",
    "ga3": "㗎",
    "wo3": "喎",
    "sai3": "嗮",
    "dang2": "㨂",
    "deng3": "掟",
    "kit3": "㓤",
    "nei2": "您",
}
for syl, hz in EXTRA_HANZI.items():
    if syl in syl_rows and hz not in syl_rows[syl]["hanzi"]:
        syl_rows[syl]["hanzi"] += hz

glyph2syl = {}
for syl, d in syl_rows.items():
    for g in d["glyphs"]:
        glyph2syl.setdefault(g, syl)

words = []
seen = set()
for first, w in word_src:
    sy = [glyph2syl.get(c) for c in w]
    if any(s is None for s in sy):
        continue
    key = (first, w)
    if key in seen:
        continue
    seen.add(key)
    words.append((first, "-".join(sy), w))

print("syllables", len(syl_rows), "letters", len(letters), "words", len(words))
print("汉字条目", sum(len(d["hanzi"]) for d in syl_rows.values()),
      "有释义音节", sum(1 for d in syl_rows.values() if d["gloss"]))
print("词长分布", {n: sum(1 for _, _, w in words if len(w) == n) for n in (2, 3, 4)})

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
print("示例词:", words[:8])
