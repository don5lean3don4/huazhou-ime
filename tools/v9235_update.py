# -*- coding: utf-8 -*-
"""9.23.5：按董亮东17 修码表（牺归 hei4、兴 heng1/heng4），修语料错配，补兴字词。"""
import pathlib
import re
from collections import Counter, defaultdict

ASSETS = pathlib.Path(__file__).resolve().parent.parent / "assets"
DONG17 = "/tmp/dong17.txt"

# 语料里明确的错配
XING_WORDS = """
高兴 x
兴趣 x
扫兴 x
尽兴 x
助兴 x
雅兴 x
败兴 x
兴致 x
兴味 x
兴奋 s
兴旺 s
兴建 s
振兴 s
复兴 s
新兴 s
绍兴 s
嘉兴 s
兴宁 s
兴国 s
兴办 s
兴衰 s
兴隆 s
"""

VALID = lambda c: "\u4e00" <= c <= "\u9fff"


def load():
    rows = []
    for l in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines():
        p = l.split("\t")
        if len(p) >= 3:
            rows.append([p[0], p[1], p[2]] + p[3:])
    return rows


def main():
    rows = load()
    index = {r[0]: r for r in rows}

    # 1) 董17 的三处变化
    want = {}
    for line in open(DONG17, encoding="utf-8-sig"):
        line = line.rstrip("\r\n")
        if not line:
            continue
        key = re.split(r"\t| {2,}", line, maxsplit=1)[0]
        if key in ("hei4", "sang4", "heng1", "hem1"):
            body = re.split(r"\t| {2,}", line, maxsplit=1)[1]
            chars = body[1:]
            for cut in ("(", "（"):
                if cut in chars:
                    chars = chars[: chars.index(cut)]
            want[key] = chars
    # hei4：加 牺；sang4：去 牺；heng1：加 兴
    for key, chars in want.items():
        r = index[key]
        new = "".join(c for c in chars if VALID(c))
        # 保留 dict 里董17 没列出的粤语字，只做「加」和「把 牺 移走」
        add = "".join(c for c in new if c not in r[2])
        r[2] = r[2] + add
    index["sang4"][2] = index["sang4"][2].replace("牺", "")
    if "牺" not in index["hei4"][2]:
        index["hei4"][2] += "牺"
    if "兴" not in index["heng1"][2]:
        index["heng1"][2] = "兴" + index["heng1"][2]
    (ASSETS / "dict.tsv").write_text("".join("\t".join(r) + "\n" for r in rows), encoding="utf-8", newline="")
    print("兴:", {k: ("兴" in index[k][2]) for k in ("heng1", "heng4", "hem1", "hem4")})

    # 2) hanzi_rank 重建（旧顺序为骨架）
    old = {}
    for l in (ASSETS / "hanzi_rank.tsv").read_text(encoding="utf-8").splitlines():
        if "\t" in l:
            s, c = l.split("\t")[:2]
            old[s] = c
    import jieba
    cw = Counter()
    jd = pathlib.Path(jieba.__file__).parent / "dict.txt"
    for line in open(jd, encoding="utf-8", errors="ignore"):
        p = line.split()
        if len(p) < 2 or not p[1].isdigit():
            continue
        w, f = p[0], int(p[1])
        if len(w) > 4:
            continue
        for c in w:
            if VALID(c):
                cw[c] += f / len(w)
    out = []
    for r in rows:
        if len(r) < 3 or not r[2]:
            continue
        L = [c for c in old.get(r[0], "") if c in r[2]]
        for c in sorted([c for c in r[2] if c not in L], key=lambda c: -cw[c]):
            pos = len(L)
            for i, x in enumerate(L):
                if cw[x] > 0 and cw[x] < cw[c]:
                    pos = i
                    break
            L.insert(pos, c)
        out.append(r[0] + "\t" + "".join(L))
    (ASSETS / "hanzi_rank.tsv").write_text("\n".join(out) + "\n", encoding="utf-8", newline="")
    print("hanzi_rank 音节", len(out))

    # 3) 修语料错配
    char_syls = defaultdict(set)
    glyph = {}
    for r in rows:
        glyph[r[0]] = r[1][0]
        for ch in r[2]:
            char_syls[ch].add(r[0])
    stat = defaultdict(Counter)
    sylfreq = Counter()
    cor = []
    for l in (ASSETS / "corpus.tsv").read_text(encoding="utf-8").splitlines():
        if not l:
            continue
        code, g, f, w = l.split("\t")
        cor.append([code, g, f, w])
        parts = code.split("-")
        if len(parts) != len(w):
            continue
        for ch, s in zip(w, parts):
            if ch in index.get(s, ["", "", ""])[2]:
                stat[ch][s] += int(f)
                sylfreq[s] += int(f)
    rankstr = {}
    for l in (ASSETS / "hanzi_rank.tsv").read_text(encoding="utf-8").splitlines():
        if "\t" in l:
            s, c = l.split("\t")[:2]
            rankstr[s] = c

    def pick(ch):
        opts = char_syls.get(ch)
        if not opts:
            return None
        if len(opts) == 1:
            return next(iter(opts))
        ct = stat.get(ch)
        if ct:
            return ct.most_common(1)[0][0]
        return min(opts, key=lambda s: (rankstr.get(s, "").find(ch), -sylfreq[s]))

    fixed = rebuilt = 0
    out = []
    for code, g, f, w in cor:
        parts = code.split("-")
        good = len(parts) == len(w) and all(ch in index.get(s, ["", "", ""])[2] for ch, s in zip(w, parts))
        if good:
            out.append([code, g, f, w])
            continue
        cand = []
        for ch, s in zip(w, parts):
            t = "mouik3" if (ch == "没" and s == "mak3") else s.replace("uen", "un")
            cand.append(t)
        if len(cand) == len(w) and all(ch in index.get(s, ["", "", ""])[2] for ch, s in zip(w, cand)):
            fixed += 1
        else:
            ss = [pick(ch) for ch in w]
            if len(ss) == len(w) and all(ch in index.get(s, ["", "", ""])[2] for ch, s in zip(w, ss)):
                cand = ss
                rebuilt += 1
            else:
                print("丢弃", w, code)
                continue
        out.append(["-".join(cand), "".join(glyph[s] for s in cand), f, w])
    print("语料修复", fixed, "重算", rebuilt)

    # 4) 兴字词：兴 的读音按语义固定，其余字按语料统计选音
    have = {r[3] for r in out}
    added = 0
    for line in XING_WORDS.strip().splitlines():
        w, kind = line.split()
        parts = []
        for ch in w:
            if ch == "兴":
                parts.append("heng1" if kind == "x" else "heng4")
            else:
                parts.append(pick(ch))
        code = "-".join(parts)
        assert len(parts) == len(w), (w, code)
        for ch, syl in zip(w, parts):
            assert syl and ch in index[syl][2], (w, ch, syl)
        g = "".join(glyph[s] for s in parts)
        if w in have:
            for r in out:
                if r[3] == w:
                    r[0], r[1] = code, g
                    break
            continue
        out.append([code, g, "60", w])
        have.add(w)
        added += 1
    print("兴词 +", added)

    # 去重：同词保留词频最高的一条
    best = {}
    for r in out:
        k = r[3]
        if k not in best or int(r[2]) > int(best[k][2]):
            best[k] = r
    out = list(best.values())
    (ASSETS / "corpus.tsv").write_text("".join("\t".join(r) + "\n" for r in out), encoding="utf-8", newline="")
    print("语料总数", len(out))

    # 5) bigram：保留原来的二元表，只补兴词的搭配
    base, hanzi = Counter(), Counter()
    for line in (ASSETS / "bigram.tsv").read_text(encoding="utf-8").splitlines():
        if not line:
            continue
        pp = line.split("\t")
        if len(pp) < 3:
            continue
        try:
            c = int(pp[2])
        except ValueError:
            continue
        if len(pp) >= 4 and pp[3] == "H":
            hanzi[(pp[0], pp[1])] += c
        else:
            base[(pp[0], pp[1])] += c
    for r in out:
        if r[3] not in {w for w, _ in [tuple(x.split()) for x in XING_WORDS.strip().splitlines()]}:
            continue
        wgt = int(r[2])
        gs = list(r[1])
        for i in range(len(gs) - 1):
            base[(gs[i], gs[i + 1])] += wgt
        for i in range(len(r[3]) - 1):
            hanzi[(r[3][i], r[3][i + 1])] += wgt
    (ASSETS / "bigram.tsv").write_text(
        "".join("%s\t%s\t%d\n" % (a, b, c) for (a, b), c in base.most_common())
        + "".join("%s\t%s\t%d\tH\n" % (a, b, c) for (a, b), c in hanzi.most_common()),
        encoding="utf-8", newline="")
    print("bigram 字形对", len(base), "汉字对", len(hanzi))

    # 6) 自检：所有语料码字一致
    bad = 0
    for code, g, f, w in out:
        parts = code.split("-")
        if len(parts) != len(w) or any(ch not in index.get(s, ["", "", ""])[2] for ch, s in zip(w, parts)):
            bad += 1
    print("语料不一致", bad)


if __name__ == "__main__":
    main()
