# -*- coding: utf-8 -*-
"""从网上收集的常用语料生成两个资源：

  assets/corpus.tsv   常用词（读音 + 字形 + 权重），来自 jieba 词频表 + 小黄鸡语料统计
  assets/bigram.tsv   上下文二元词频（上一个词 -> 下一个词），来自小黄鸡语料

用法：python tools/build_corpus.py
"""
import collections
import math
import pathlib
import re
import sys

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
JIEBA = ROOT / "tools" / "jieba_dict.txt"
CONV = ROOT / "tools" / "xhj" / "xiaohuangji50w_fenciA.conv"

HAN = re.compile(r"[\u4e00-\u9fff]")
PUNCT = set("，。？！、；：…—～·「」『』（）《》〈〉【】,.?!:;()[]{}<>\"' ")
MAX_WORD_LEN = 6
MIN_BIGRAM = 4
MAX_BIGRAM = 30000

# 6 号字库里补进来的粤语高频字，候选里应排在常见普通话字前面。
# 例如 mou5 要优先出「冇」，不能先出「毋」。
CANTONESE_FIRST = set("冇嘅嚟啲㗎喎嗮㨂掟㓤")


def load_dict():
    syl_rows = []
    for line in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) < 3:
            continue
        syl_rows.append((p[0], p[1], p[2]))
    han2syl = {}
    first_glyph = {}
    for syl, glyphs, hanzi in syl_rows:
        if glyphs:
            first_glyph.setdefault(syl, glyphs[0])
        for ch in hanzi:
            han2syl.setdefault(ch, syl)
    return han2syl, first_glyph, syl_rows


def load_jieba():
    words = {}
    for line in JIEBA.read_text(encoding="utf-8").splitlines():
        p = line.split(" ")
        if len(p) < 2:
            continue
        w, f = p[0], p[1]
        if not w or not f.isdigit():
            continue
        if len(w) < 2 or len(w) > MAX_WORD_LEN:
            continue
        if not all(HAN.match(c) for c in w):
            continue
        words[w] = max(words.get(w, 0), int(f))
    return words


def main():
    if not JIEBA.exists() or not CONV.exists():
        print("缺少语料文件：", JIEBA, CONV)
        sys.exit(1)
    han2syl, first_glyph, syl_rows = load_dict()
    jieba = load_jieba()
    print("字典汉字", len(han2syl), "jieba 词", len(jieba))

    # 只保留每个字都能读出来的词
    pron_of, glyphs_of, weight_of = {}, {}, {}
    for w, f in jieba.items():
        syls = [han2syl.get(c) for c in w]
        if any(s is None for s in syls):
            continue
        key = w
        pron_of[key] = "-".join(syls)
        glyphs_of[key] = "".join(first_glyph[s] for s in syls)
        weight_of[key] = 10 * math.log10(f + 1)
    print("可映射的词", len(pron_of))

    # 最长匹配分词用的词典（只收 2 字以上、常用一点的）
    seg = set(w for w, f in jieba.items() if f >= 50 and 2 <= len(w) <= MAX_WORD_LEN)

    def cut(s):
        out = []
        i, n = 0, len(s)
        while i < n:
            if s[i] in PUNCT:
                out.append(s[i])
                i += 1
                continue
            matched = None
            for L in range(min(MAX_WORD_LEN, n - i), 1, -1):
                cand = s[i:i + L]
                if cand in seg:
                    matched = cand
                    break
            if matched:
                out.append(matched)
                i += len(matched)
            else:
                out.append(s[i])
                i += 1
        return out

    word_occ = collections.Counter()
    bigram = collections.Counter()
    char_bigram = collections.Counter()
    hanzi_pair = collections.Counter()
    char_occ = collections.Counter()
    sentences = 0
    with open(CONV, "r", encoding="utf-8", errors="ignore") as f:
        for line in f:
            if not line.startswith("M "):
                continue
            text = line[2:].replace("/", "").strip()
            if len(text) < 2:
                continue
            sentences += 1
            if sentences % 3 != 0:
                continue
            for ch in text:
                if HAN.match(ch):
                    char_occ[ch] += 1
            for a, b in zip(text, text[1:]):
                if HAN.match(a) and HAN.match(b):
                    hanzi_pair[(a, b)] += 1
            toks = cut(text)
            prev = None
            run_prev = None
            for t in toks:
                if len(t) == 1 and t in PUNCT:
                    prev = None
                    run_prev = None
                    continue
                syls = [han2syl.get(c) for c in t]
                if any(s is None for s in syls):
                    prev = None
                    run_prev = None
                    continue
                word_occ[t] += 1
                g = "".join(first_glyph[s] for s in syls)
                if len(t) >= 2:
                    if prev:
                        bigram[(prev, g)] += 1
                    prev = g
                run_prev = None  # 单字不单独进二元表，够用
            # 单字二元表（同一个连续片段里）
            run_prev = None
            for t in toks:
                if len(t) == 1 and t in PUNCT:
                    run_prev = None
                    continue
                syls = [han2syl.get(c) for c in t]
                if any(s is None for s in syls):
                    run_prev = None
                    continue
                g = "".join(first_glyph[s] for s in syls)
                if len(t) == 1:
                    if run_prev:
                        char_bigram[(run_prev, g)] += 1
                    run_prev = g
                else:
                    run_prev = g[-1]
    print("句子", sentences, "词条", len(word_occ), "词二元", len(bigram), "字二元", len(char_bigram))

    # 语料观察到的词频加成
    for w, c in word_occ.items():
        if w in weight_of:
            weight_of[w] += 6 * math.log10(c + 1)

    # 去掉与精选词重复的读音+字形
    curated = set()
    for line in (ASSETS / "words.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) >= 3:
            curated.add(p[1] + "\t" + p[2])

    rows = []
    for w in pron_of:
        if pron_of[w] + "\t" + glyphs_of[w] in curated:
            continue
        wt = int(round(weight_of[w]))
        if wt < 20:
            continue
        rows.append((pron_of[w], glyphs_of[w], wt, w))
    rows.sort(key=lambda r: -r[2])

    with open(ASSETS / "corpus.tsv", "w", encoding="utf-8", newline="\n") as f:
        for pron, glyph, weight, chinese in rows:
            f.write(pron + "\t" + glyph + "\t" + str(weight) + "\t" + chinese + "\n")
    print("corpus.tsv", len(rows), (ASSETS / "corpus.tsv").stat().st_size)

    merged = {}
    for (p, c), n in bigram.items():
        merged[(p, c)] = merged.get((p, c), 0) + n
    for (p, c), n in char_bigram.items():
        merged[(p, c)] = merged.get((p, c), 0) + n
    pairs = [(p, c, n) for (p, c), n in merged.items() if n >= MIN_BIGRAM]
    pairs.sort(key=lambda x: -x[2])
    pairs = pairs[:MAX_BIGRAM]
    hanzi_pairs = [(p, c, n) for (p, c), n in hanzi_pair.items() if n >= 5]
    hanzi_pairs.sort(key=lambda x: -x[2])
    hanzi_pairs = hanzi_pairs[:30000]
    with open(ASSETS / "bigram.tsv", "w", encoding="utf-8", newline="\n") as f:
        for p, c, n in pairs:
            f.write(p + "\t" + c + "\t" + str(n) + "\n")
        for p, c, n in hanzi_pairs:
            f.write(p + "\t" + c + "\t" + str(n) + "\tH\n")
    print("bigram.tsv", len(pairs) + len(hanzi_pairs), "汉字对", len(hanzi_pairs),
          (ASSETS / "bigram.tsv").stat().st_size)

    # 汉字按语料频次排序：候选栏和整句·汉 都按这个顺序取
    with open(ASSETS / "hanzi_rank.tsv", "w", encoding="utf-8", newline="\n") as f:
        for syl, glyphs, hanzi in syl_rows:
            if not hanzi:
                continue
            seen = set()
            ordered = []
            for ch in hanzi:
                if ch in seen:
                    continue
                seen.add(ch)
                ordered.append(ch)
            ordered.sort(key=lambda c: -char_occ.get(c, 0))
            # 粤语高频字置顶（候选栏第一个汉字会用它）
            ordered = [c for c in ordered if c in CANTONESE_FIRST] + \
                      [c for c in ordered if c not in CANTONESE_FIRST]
            f.write(syl + "\t" + "".join(ordered) + "\n")
    print("hanzi_rank.tsv", (ASSETS / "hanzi_rank.tsv").stat().st_size)


if __name__ == "__main__":
    main()
