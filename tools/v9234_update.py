# -*- coding: utf-8 -*-
"""9.23.4：补 145 个常用字读音，扩语料/bigram，重生成董亮东16.txt。"""
import math
import os
import pathlib
import re
from collections import Counter, defaultdict

import jieba

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
DONG15 = "/home/user/.doubao/agent_mode/workspace/.sessions/38459118319466242/attachments/董亮东15.txt"
OUT16 = pathlib.Path("/home/user/Doubao/chats/38459118319466242/化州文-9.23.4-补齐常用字/董亮东16.txt")

TEXT = """邓dam3 叽gei4 冉in2 乍za1 孕yan3 朽hao5 戌srak4 贞zeng4 迄hak4 旭youk4 汛sram1 讼con3
杉sang4 吭ham4 吮wan2 岖koui4 牡mao2 闰yan3 沧tong4 沁sram4 坠zoui3 拎leng4 拄ci3 拇mou2
茁cak4 厕ci1 殴ou4 ou5 顷keng4 咙lon2 侥iu2 侈ci5 沸fak4 隶dae3 帚zao5 屉tae1 贰nyi3
玷din1 拽zoi5 拴sang4 挣zang4 耍sa5 鸥ou4 哆do4 徊woui3 饶iu2 ngiu2 洼gae4 柒tak4
恃ci3 恤srak4 祠ci3 蚤drou5 绑bong5 绚san4 捌bak1 砾leik4 畔bun3 蚓yan2 哩li3
唁ngin2 ngin3 唧dreik4 峭ciu1 峻zam1 赂loak3 牺sang4 赁leng3 倔kak1 涝lou4 涣un3
袍pao2 埠fau3 掐ceak1 掷zat3 萤yeng3 萧sriu4 眯mi4 啰lo3 啥sa2 崛kak3 秸dit1
徘poui3 徙tou3 舶pat1 脯pou5 阐sin3 焕un3 涮sat1 琢deak1 揩hai3 gai4 彭pang3
揣cim5 惑wat3 跋bat3 蛙wa4 蜒teng2 腋yeik3 腔hong4 馋sang2 sang3 痪yean4 愣lan4
窘zon5 粥zouk4 携kae3 聘peng1 酪loak1 鄙pei5 畸kei4 锰mang2 魁fu4 雏ci2 ci3
誊i3 滇tim2 溯soak1 粱lean2 lean3 寝cam5 谬miu3 缠cin2 摔srak4 摹mou3 槛lang5
瞅cau2 墅soui3 瘩dat1 寥liu3 慧wae3 撮cit1 橡tean3 嘶si4 嘿hei4 褥youk3 蟆mou4
篡srang1 瘸bae4 鞠gouk4 蟀srak4 徽fae4 爵zeak1 癌ngang2 ngang3 臀tan2 蹭can1
壤yean2 馨heng4 嚷yean4 譬bei5 黯ngan1 瓤piu2"""

MIN_CONF = 0.9
JIEBA_MIN_FREQ = 150
JIEBA_MAX = 900
VALID = lambda c: "\u4e00" <= c <= "\u9fff"


def jieba_dict_path():
    return os.path.join(os.path.dirname(jieba.__file__), "dict.txt")


def pairs():
    out = []
    for m in re.finditer(r"([\u4e00-\u9fff])((?:[a-z]+[1-6])(?:\s+[a-z]+[1-6])*)", TEXT):
        for s in m.group(2).split():
            out.append((m.group(1), s))
    return out


def main():
    rows = [l.split("\t") for l in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines() if l]
    index = {r[0]: r for r in rows}
    added = []
    for ch, syl in pairs():
        r = index.get(syl)
        assert r is not None, syl
        if ch not in r[2]:
            r[2] += ch
            added.append((ch, syl))
    (ASSETS / "dict.tsv").write_text("".join("\t".join(r) + "\n" for r in rows), encoding="utf-8", newline="")
    print("补字 %d" % len(added), added[:6])

    # hanzi_rank：旧顺序为骨架，新字按字频插入
    old = {}
    for l in (ASSETS / "hanzi_rank.tsv").read_text(encoding="utf-8").splitlines():
        if "\t" in l:
            s, c = l.split("\t")[:2]
            old[s] = c
    cw = Counter()
    for line in open(jieba_dict_path(), encoding="utf-8", errors="ignore"):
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
    print("hanzi_rank 音节 %d" % len(out))

    # 语料
    syl_chars, first_glyph = {}, {}
    char_syls = defaultdict(set)
    for r in rows:
        if len(r) < 3:
            continue
        syl_chars[r[0]] = set(r[2])
        first_glyph[r[0]] = r[1][0]
        for ch in r[2]:
            char_syls[ch].add(r[0])
    stat = defaultdict(Counter)
    cor_rows = []
    for line in (ASSETS / "corpus.tsv").read_text(encoding="utf-8").splitlines():
        if not line:
            continue
        code, glyph, freq, word = line.split("\t")
        cor_rows.append([code, glyph, freq, word])
        parts = code.split("-")
        if len(parts) != len(word):
            continue
        for ch, s in zip(word, parts):
            if ch in syl_chars.get(s, ()):
                stat[ch][s] += int(freq)
    have = {r[3] for r in cor_rows}

    def build(word):
        ss, conf = [], 1.0
        for ch in word:
            opts = char_syls.get(ch)
            if not opts:
                return None, None, 0.0
            if len(opts) == 1:
                ss.append(next(iter(opts)))
                continue
            ct = stat.get(ch)
            if not ct:
                return None, None, 0.0
            s, n = ct.most_common(1)[0]
            c = n / sum(ct.values())
            if c < MIN_CONF:
                return None, c
            ss.append(s)
            conf = min(conf, c)
        return "-".join(ss), "".join(first_glyph[s] for s in ss), conf

    newset = {c for c, _ in pairs()}
    cand = []
    for line in open(jieba_dict_path(), encoding="utf-8", errors="ignore"):
        p = line.split()
        if len(p) < 2 or not p[1].isdigit():
            continue
        w, f = p[0], int(p[1])
        if not (2 <= len(w) <= 3) or f < JIEBA_MIN_FREQ:
            continue
        if w in have or not all(VALID(c) for c in w):
            continue
        if not (set(w) & newset):
            continue
        cand.append((f, w))
    cand.sort(reverse=True)
    added_words = []
    for f, w in cand:
        if len(added_words) >= JIEBA_MAX:
            break
        code, glyph, _ = build(w)
        if not code:
            continue
        added_words.append([code, glyph, str(min(70, round(12 * math.log10(f + 1)))), w])
        have.add(w)
    cor_rows.extend(added_words)
    (ASSETS / "corpus.tsv").write_text("".join("\t".join(r) + "\n" for r in cor_rows), encoding="utf-8", newline="")
    print("语料新增 %d，总 %d" % (len(added_words), len(cor_rows)))

    # bigram
    base, hanzi = {}, {}
    for line in (ASSETS / "bigram.tsv").read_text(encoding="utf-8").splitlines():
        if not line:
            continue
        p = line.split("\t")
        if len(p) < 3:
            continue
        try:
            c = int(p[2])
        except ValueError:
            continue
        if len(p) >= 4 and p[3] == "H":
            hanzi[(p[0], p[1])] = c
        else:
            base[(p[0], p[1])] = c
    for code, glyph, freq, word in added_words:
        gs = list(glyph)
        w = int(freq)
        for i in range(len(gs) - 1):
            k = (gs[i], gs[i + 1])
            base[k] = base.get(k, 0) + w
        for i in range(len(word) - 1):
            k = (word[i], word[i + 1])
            hanzi[k] = hanzi.get(k, 0) + w
    (ASSETS / "bigram.tsv").write_text(
        "".join("%s\t%s\t%d\n" % (a, b, c) for (a, b), c in sorted(base.items(), key=lambda x: -x[1]))
        + "".join("%s\t%s\t%d\tH\n" % (a, b, c) for (a, b), c in sorted(hanzi.items(), key=lambda x: -x[1])),
        encoding="utf-8", newline="")
    print("bigram 字形对 %d 汉字对 %d" % (len(base), len(hanzi)))

    # 董亮东16
    order = []
    for line in open(DONG15, encoding="utf-8-sig"):
        line = line.rstrip("\r\n")
        if line:
            order.append(line)
    lines, seen = [], set()
    for line in order:
        if "\t" in line:
            key, sep = line.split("\t", 1)[0], "\t"
            body = line.split("\t", 1)[1]
        else:
            m = re.match(r"^([a-z]+\d)([ \t]*)(\S.*)$", line)
            if m:
                key, sep, body = m.group(1), m.group(2) or " ", m.group(3)
            else:
                lines.append(line)
                continue
        r = index.get(key)
        if not r or len(r) < 2:
            lines.append(line)
            continue
        if not any(ch.isdigit() for ch in key):
            lines.append(line)
            seen.add(key)
            continue
        lead = body[1:]
        for cut in ("(", "（"):
            if cut in lead:
                lead = lead[:lead.index(cut)]
        seen.add(key)
        if lead == r[2]:
            lines.append(line)
        elif body[0] == r[1][0]:
            lines.append(key + sep + r[1][0] + r[2])
        else:
            lines.append(line)
    for r in rows:
        if len(r) < 3 or not r[2] or r[0] in seen:
            continue
        lines.append(r[0] + "\t" + r[1][0] + r[2])
        if len(r[1]) > 1:
            lines.append(r[0] + "\t" + r[1][1])
    OUT16.parent.mkdir(parents=True, exist_ok=True)
    OUT16.write_text("\ufeff" + "\r\n".join(lines) + "\r\n", encoding="utf-8", newline="")
    print("董16 行数 %d 字节 %d" % (len(lines), OUT16.stat().st_size))
    print("样例：", " ".join(r[3] for r in added_words[:20]))


if __name__ == "__main__":
    main()
