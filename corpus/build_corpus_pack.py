# -*- coding: utf-8 -*-
"""从化州文输入法仓库的 assets/ 生成「化州文语料库（字词级）」TSV 文件。

用法：python build_corpus_pack.py
默认读取本脚本上一级目录的 assets/（可用环境变量 HZ_IME_ASSETS 覆盖）。
"""
import collections
import json
import os
import pathlib
import re

SRC = pathlib.Path(os.environ.get("HZ_IME_ASSETS", str(pathlib.Path(__file__).resolve().parent.parent / "assets")))
OUT = pathlib.Path(__file__).resolve().parent
ENC = "utf-8-sig"

def rd(name):
    return [l for l in (SRC / name).read_text(encoding="utf-8").splitlines() if l.strip()]

def wr(name, header, rows):
    with open(OUT / name, "w", encoding=ENC, newline="\n") as f:
        f.write("\t".join(header) + "\n")
        for r in rows:
            f.write("\t".join("" if x is None else str(x) for x in r) + "\n")

stats = {}

# ---------- 01 字音表 ----------
dict_rows = [l.split("\t") for l in rd("dict.tsv")]
dict_rows = [r + [""] * (4 - len(r)) for r in dict_rows]
rows01 = []
for syl, glyphs, hanzi, note in dict_rows:
    m = re.match(r"^(.*?)(\d)$", syl)
    base, tone = (m.group(1), m.group(2)) if m else (syl, "")
    rows01.append([syl, base, tone, glyphs, hanzi, note])
wr("01_字音表.tsv", ["音节", "基础音节", "调类", "字形", "汉字", "备注"], rows01)

tone_rows = [r for r in rows01 if r[2] != ""]
toneless_rows = [r for r in rows01 if r[2] == ""]
all_glyph_tokens = [g for r in rows01 for g in r[3]]
stats["字音表_行数"] = len(rows01)
stats["带调音节数"] = len(tone_rows)
stats["无调行数"] = len(toneless_rows)
stats["基础音节数"] = len(set(r[1] for r in rows01))
stats["字形出现总数"] = len(all_glyph_tokens)
stats["不同字形数"] = len(set(all_glyph_tokens))
stats["有候选汉字的音节行数"] = sum(1 for r in rows01 if r[4])
stats["候选汉字去重数"] = len(set("".join(r[4] for r in rows01)))
stats["有备注行数"] = sum(1 for r in rows01 if r[5])

# ---------- 02 字形表 ----------
rows02 = []
seq = 0
for syl, base, tone, glyphs, hanzi, note in rows01:
    for i, g in enumerate(glyphs, 1):
        seq += 1
        rows02.append([seq, g, "U+%05X" % ord(g), syl, base, tone, i, len(glyphs), hanzi])
wr("02_字形表.tsv", ["序号", "字形", "码位", "音节", "基础音节", "调类", "同音节第几个", "同音节字形数", "该音节候选汉字"], rows02)
stats["字形表_行数"] = len(rows02)

# ---------- 03 词表 ----------
corpus = [l.split("\t") for l in rd("corpus.tsv")]
corpus = [r + [""] * (4 - len(r)) for r in corpus]
words = [l.split("\t") for l in rd("words.tsv")]
words = [r + [""] * (3 - len(r)) for r in words]

# 成语名单：从 tools/add_idioms_corpus.py 里解析
idioms = set()
script = SRC.parent / "tools" / "add_idioms_corpus.py"
if script.exists():
    txt = script.read_text(encoding="utf-8")
    m = re.search(r'IDIOMS\s*=\s*"""(.*?)"""', txt, re.S)
    if m:
        idioms = set(m.group(1).split())

rows03 = []
type_count = collections.Counter()
for pron, glyphs, weight, hanzi in corpus:
    typ = "成语" if hanzi in idioms else "常用词"
    type_count[typ] += 1
    rows03.append([pron, glyphs, hanzi, weight, typ, len(glyphs)])
seen_words = set()
dup_words = 0
for first, pron, glyphs in words:
    key = (pron, glyphs)
    if key in seen_words:
        dup_words += 1
        continue
    seen_words.add(key)
    type_count["精选词"] += 1
    rows03.append([pron, glyphs, "", "", "精选词", len(glyphs)])
wr("03_词表.tsv", ["拼音串", "字形串", "汉字", "权重", "类型", "音节数"], rows03)

stats["词表_行数"] = len(rows03)
stats["词表_各类型"] = dict(type_count)
stats["词表_字形总数"] = sum(len(r[1]) for r in rows03)
stats["词表_不同字形数"] = len(set("".join(r[1] for r in rows03)))
stats["词表_拼音+字形唯一组合数"] = len(set((r[0], r[1]) for r in rows03))
stats["词表_精选词重复行数"] = dup_words
stats["成语名单条数"] = len(idioms)

# ---------- 04 联想表 ----------
bigram = [l.split("\t") for l in rd("bigram.tsv")]
rows04 = []
for p in bigram:
    p = p + [""] * (4 - len(p))
    typ = "汉字" if p[3].strip() == "H" else "化州文"
    rows04.append([p[0], p[1], p[2], typ])
wr("04_联想表.tsv", ["前", "后", "次数", "类型"], rows04)
stats["联想表_行数"] = len(rows04)
stats["联想表_各类型"] = dict(collections.Counter(r[3] for r in rows04))

# ---------- 05 汉字频次表 ----------
hr = [l.split("\t") for l in rd("hanzi_rank.tsv")]
hr = [r + [""] * (2 - len(r)) for r in hr]
wr("05_汉字频次表.tsv", ["音节", "汉字（按频次从高到低）"], hr)
stats["汉字频次表_行数"] = len(hr)
stats["汉字频次表_汉字数"] = len(set("".join(r[1] for r in hr)))

# ---------- 06 字母表 ----------
lindex = [l.split("\t") for l in rd("letter_index.tsv")]
tmap = {"I": "声母", "F": "韵母"}
rows06 = [[tmap.get(typ, typ), lat, glyph, "U+%05X" % ord(glyph)] for typ, lat, glyph in lindex]
wr("06_字母表.tsv", ["类型", "拉丁字母", "字形", "码位"], rows06)
stats["字母表_行数"] = len(rows06)
stats["字母表_各类型"] = dict(collections.Counter(r[0] for r in rows06))

# ---------- 统计 ----------
with open(OUT / "统计.json", "w", encoding="utf-8", newline="\n") as f:
    json.dump(stats, f, ensure_ascii=False, indent=2)

for k, v in stats.items():
    print(k, v)