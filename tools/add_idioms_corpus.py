# -*- coding: utf-8 -*-
"""补一批常用四字成语到 corpus.tsv，并把已存在同读音/字形的成语权重抬高。

只收字典里每个字都能读出来的成语；不能完整映射的跳过并打印。
必须在 build_corpus.py、add_multilang_corpus.py 之后运行；可重复运行。
"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"

# 常用四字成语；按使用频率大致排序，权重统一给高一点，让它们优先出现在
# 「词联」和首音节词候选里。
IDIOMS = """
一心一意 一模一样 一目了然 一帆风顺 一鸣惊人 一举两得 一路平安 一清二楚 一丝不苟 一五一十
三心二意 四面八方 五湖四海 六六大顺 七上八下 八面玲珑 九牛一毛 十全十美
千方百计 万无一失 人山人海 人尽其才 人才济济 小心翼翼 大公无私 大器晚成 大同小异 大有可为
山清水秀 天长地久 天南地北 天高地厚 天翻地覆 不可思议 不约而同 不劳而获 不三不四 不折不扣
不闻不问 不言而喻 不计其数 不同凡响 风和日丽 风平浪静 风雨同舟 风生水起
心平气和 心甘情愿 心心相印 心急如焚 心花怒放 心口如一 心明眼亮
水到渠成 水滴石穿 水落石出 水泄不通 火眼金睛 火烧眉毛 井井有条
见义勇为 见多识广 见怪不怪 少见多怪 从头到尾 从容不迫 龙飞凤舞 龙马精神
平易近人 平心静气 东张西望 东奔西走 东山再起 东倒西歪 四通八达 四海为家 四平八稳
生龙活虎 生气勃勃 生机勃勃 白头偕老 白手起家 白日做梦 目瞪口呆 目不转睛 目中无人
石破天惊 石沉大海 立竿见影 礼尚往来 再接再厉 有口皆碑 有目共睹 有条不紊 有始有终
有说有笑 有备无患 百发百中 百战百胜 百花齐放 百家争鸣 百思不解 百感交集 百折不挠
成千上万 成群结队 成家立业 成人之美 耳聪目明 耳目一新 耳濡目染 过目不忘 过眼云烟
光阴似箭 光明正大 光天化日 同甘共苦 同心协力 同舟共济 同日而语 回心转意 回头是岸
岂有此理 岁月如流 年轻力壮 年年有余 先人后己 先见之明 先入为主 竹报平安
自强不息 自食其力 自言自语 自由自在 自相矛盾 自作自受 自高自大 自得其乐
血浓于水 血气方刚 后来居上 后生可畏 行之有效 行云流水 全力以赴 全心全意 全神贯注
会心一笑 合情合理 名副其实 名列前茅 名不虚传 名正言顺 各抒己见 各有千秋 各就各位 各奔东西
多才多艺 多多益善 争分夺秒 争先恐后 交头接耳 交相辉映 齐心协力 齐头并进 衣锦还乡
衣食父母 问心无愧 问长问短 闭门造车 灯红酒绿 安家落户 安然无恙 安分守己 兴高采烈 兴致勃勃
如鱼得水 如虎添翼 如火如荼 如日中天 如愿以偿 如出一辙 如影随形 如雷贯耳 好高骛远 好事多磨
好逸恶劳 好为人师 欢天喜地 欢声笑语 欢欣鼓舞 红红火火 红光满面 约定俗成 约法三章
寿比南山 弄巧成拙 弄假成真 形影不离 形形色色 走马观花 走投无路 走南闯北 声东击西
声名远扬 声情并茂 花好月圆 花言巧语 花枝招展 花团锦簇 花红柳绿 劳苦功高 劳而无功
克己奉公 克勤克俭 求同存异 求之不得 两全其美 两小无猜 两袖清风 两面三刀 严阵以待
严于律己 来之不易 来日方长 来龙去脉 抛砖引玉 报仇雪恨 投桃报李 投机取巧 投鼠忌器
""".split()


def load_dict():
    han2syl = {}
    first_glyph = {}
    for line in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) < 3:
            continue
        syl, glyphs, hanzi = p[0], p[1], p[2]
        if glyphs:
            first_glyph[syl] = glyphs[0]
        for ch in hanzi:
            han2syl.setdefault(ch, syl)
    return han2syl, first_glyph


def main():
    han2syl, first_glyph = load_dict()
    rows = []
    key_index = {}
    for line in (ASSETS / "corpus.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) < 3:
            continue
        rows.append(p)
        key_index[(p[0], p[1])] = len(rows) - 1

    added = []
    updated = []
    seen = set()
    missing = []
    for text in IDIOMS:
        if len(text) != 4 or text in seen:
            continue
        seen.add(text)
        syls = [han2syl.get(ch) for ch in text]
        if any(s is None for s in syls):
            miss = "".join(ch for ch, s in zip(text, syls) if s is None)
            missing.append((text, miss))
            continue
        pron = "-".join(syls)
        glyph = "".join(first_glyph[s] for s in syls)
        key = (pron, glyph)
        if key in key_index:
            p = rows[key_index[key]]
            if len(p) >= 4 and p[2] == "260" and p[3] == text:
                continue
            p[2] = "260"
            if len(p) >= 4:
                p[3] = text
            else:
                p.append(text)
            updated.append((pron, glyph, text))
        else:
            rows.append([pron, glyph, "260", text])
            key_index[key] = len(rows) - 1
            added.append((pron, glyph, text))

    with open(ASSETS / "corpus.tsv", "w", encoding="utf-8", newline="\n") as f:
        for p in rows:
            f.write("\t".join(p) + "\n")

    print("成语新增", len(added), "条；抬高权重", len(updated), "条；已存在或重复",
          len(seen) - len(added) - len(updated) - len(missing))
    print("示例新增", added[:8])
    print("示例更新", updated[:8])
    if missing:
        print("字典缺字，跳过", len(missing), "条")
        for text, miss in missing:
            print(" ", text, "缺", miss)


if __name__ == "__main__":
    main()
