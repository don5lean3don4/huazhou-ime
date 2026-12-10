# -*- coding: utf-8 -*-
"""9.23.3：补用户给的 48 个读音，重建 hanzi_rank，并生成董亮东16.txt。"""
import os
import pathlib
import re
from collections import Counter

import jieba

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
DONG15 = "/home/user/.doubao/agent_mode/workspace/.sessions/38459118319466242/attachments/董亮东15.txt"
OUT16 = pathlib.Path("/home/user/Doubao/chats/38459118319466242/化州文-9.23.3-补48字与董16/董亮东16.txt")

PAIRS = """亏kae4 巳si3 匹kat4 仓tong4 勿mak3 刊hong3 扔ngin4 圾srat1 舌sit3 抑eik4
苍tong4 甫pou5 伺si3 沃youk4 歧kei3 哎ei3 咐fu1 帕pat1 侦zeng4 肪fong4
胁hit1 怯hit1 姆mou2 挟keak3 砍zang5 昨toak3 钠nak3 钥yeak3 侮mou2 洽hak4
恰hak4 窃cit1 娃wa4 栓sang4 栗srouk1 辱youk1 砸zat1 轿kiu2 钻drin1 钾gak1
舱tong4 脐drae4 拳kin2 悦i3 恳han5 掘kak3 勘ham4 菊gouk4"""
EXTRA = {"哎": ["ei6"]}  # 第二个读音

VALID = lambda c: "\u4e00" <= c <= "\u9fff"


def split_line(line):
    if "\t" in line:
        key, rest = line.split("\t", 1)
        return key, "\t", rest
    p = re.split(r"( {2,})", line.strip(), maxsplit=1)
    if len(p) == 3:
        return p[0], p[1], p[2]
    p = line.strip().split(" ", 1)
    return p[0], " ", p[1] if len(p) > 1 else ""


def main():
    # 1. 解析董15（含空格分隔行）
    dong = {}
    order = []
    for line in open(DONG15, encoding="utf-8-sig"):
        line = line.rstrip("\r\n")
        if not line:
            continue
        key, sep, rest = split_line(line)
        body = rest[1:]
        cut = body.find("(")
        chars = body[:cut] if cut >= 0 else body
        dong.setdefault(key, [])
        for c in chars:
            if VALID(c) and c not in dong[key]:
                dong[key].append(c)
        order.append((key, sep, line))

    # 2. 并入 dict
    rows = [l.split("\t") for l in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines() if l]
    index = {r[0]: r for r in rows}
    added = []
    for syl, chars in dong.items():
        r = index.get(syl)
        if not r or len(r) < 3:
            continue
        new = "".join(c for c in chars if c not in r[2])
        if new:
            r[2] += new
            added += [(c, syl) for c in new]

    # 3. 用户给的读音
    for tok in PAIRS.split():
        ch, syl = tok[0], tok[1:]
        r = index.get(syl)
        assert r is not None, syl
        if ch not in r[2]:
            r[2] += ch
            added.append((ch, syl))
    for ch, syls in EXTRA.items():
        for syl in syls:
            r = index[syl]
            if ch not in r[2]:
                r[2] += ch
                added.append((ch, syl))

    (ASSETS / "dict.tsv").write_text(
        "".join("\t".join(r) + "\n" for r in rows), encoding="utf-8", newline="")
    print("补字", len(added), added)

    # 4. hanzi_rank：保持旧顺序，新字按字频插入
    old = {}
    for l in (ASSETS / "hanzi_rank.tsv").read_text(encoding="utf-8").splitlines():
        if "\t" in l:
            s, c = l.split("\t")[:2]
            old[s] = c
    cw = Counter()
    for line in open(os.path.join(os.path.dirname(jieba.__file__), "dict.txt"), encoding="utf-8", errors="ignore"):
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
        chars = r[2]
        L = [c for c in old.get(r[0], "") if c in chars]
        missing = sorted([c for c in chars if c not in L], key=lambda c: -cw[c])
        for c in missing:
            pos = len(L)
            for i, x in enumerate(L):
                if cw[x] > 0 and cw[x] < cw[c]:
                    pos = i
                    break
            L.insert(pos, c)
        out.append(r[0] + "\t" + "".join(L))
    (ASSETS / "hanzi_rank.tsv").write_text("\n".join(out) + "\n", encoding="utf-8", newline="")
    print("hanzi_rank 音节", len(out))

    # 5. 生成董16
    lines = []
    seen = set()
    for key, sep, line in order:
        r = index.get(key)
        if not r or len(r) < 2:
            lines.append(line)
            continue
        glyphs = r[1]
        body = split_line(line)[2]
        if not any(ch.isdigit() for ch in key):  # 单字母行，保持原样
            lines.append(line)
            seen.add(key)
            continue
        g = body[0]
        lead = body[1:]
        for cut in ("(", "（"):
            if cut in lead:
                lead = lead[:lead.index(cut)]
        if lead == r[2]:
            lines.append(line)
            seen.add(key)
            continue
        if g == glyphs[0]:
            rest = glyphs[0] + r[2]
        elif len(glyphs) > 1 and g == glyphs[1]:
            rest = glyphs[1]
        else:
            rest = body
        lines.append(key + sep + rest)
        seen.add(key)
    for r in rows:
        if len(r) < 3 or r[0] in seen or r[0] in ("",):
            continue
        if not r[2]:
            continue
        lines.append(r[0] + "\t" + r[1][0] + r[2])
        if len(r[1]) > 1:
            lines.append(r[0] + "\t" + r[1][1])
    OUT16.parent.mkdir(parents=True, exist_ok=True)
    OUT16.write_text("\ufeff" + "\r\n".join(lines) + "\r\n", encoding="utf-8", newline="")
    print("董16 行数", len(lines), "字节", OUT16.stat().st_size)


if __name__ == "__main__":
    main()
