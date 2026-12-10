# -*- coding: utf-8 -*-
"""v9.23.2：以董亮东15 的汉字表为准，重建码表汉字列 + 扩展语料。

- 董15 每行是「字形+汉字候选(+组词示例)」，取 '(' 之前的汉字
- 与现有码表合并：保留原有字（含 9.23 的粤语字），补进董15 新增的字
- 幕 从 mouk3 移到 moak3（董15 的口径）
- hanzi_rank 按字频重排；语料按 9.23 的规则继续扩
"""
import math
import os
import pathlib
from collections import Counter, defaultdict

import jieba

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"
DONG15 = "/home/user/.doubao/agent_mode/workspace/.sessions/38459118319466242/attachments/董亮东15.txt"

CURATED = """
屏幕 手写 版本 键盘 语音 输入 输出 复制 粘贴 剪切 撤销 回车 空格 删除 保存 搜索 浏览器 网页 网站
链接 下载 安装 卸载 更新 软件 硬件 系统 设置 账号 密码 登录 注册 退出 刷新 缓存 文件 文件夹
图片 照片 视频 音频 录音 播放 暂停 截图 录屏 电池 充电 电量 手机 电脑 平板 耳机 蓝牙 网络
流量 信号 二维码 扫码 付款 收款 转账 红包 微信 抖音 朋友圈 直播间 点赞 评论 关注 收藏 转发
分享 表情 消息 短信 电话 通讯录 外卖 快递 打车 导航 地图 天气 日历 闹钟 计算器 相机
相册 邮箱 附件 文档 表格 幻灯片 打印 扫描 复印 充电器 数据线 充电宝 无线网 手机号 身份证
银行卡 余额 账单 订单 物流 客服 退款 优惠券 会员 积分 支付 钱包 收款码 付款码 离线 在线
加载 重启 关机 开机 待机 休眠 备份 恢复 同步 上传 压缩 解压 格式 字体 字号 颜色 主题 壁纸
铃声 震动 静音 免提 通话 挂断 接听 拨打 未接 拉黑 举报 屏蔽 置顶
时候 现在 知道 觉得 因为 但是 可以 这个 那个 哪里 为什么 谢谢 对不起 没关系 再见 早上 中午
晚上 晚安 吃饭 睡觉 上班 下班 回家 公司 学校 老师 学生 朋友 家人 爸爸 妈妈 哥哥 姐姐 弟弟
妹妹 儿子 女儿 孩子 老公 老婆 工作 工资 多少钱 便宜 买菜 做饭 洗碗 洗衣服 打扫 休息 旅游
电影 音乐 游戏 运动 跑步 医院 药店 感冒 发烧 头疼 医生 护士 上班族 打工 加班 请假
老板 同事 客户 开会 面试 简历 合同 工资条 房租 水电 生活费 存款 取钱 银行 排队 公交 地铁
火车 高铁 飞机 车站 机场 路口 红绿灯 停车 加油 堵车 下雨 台风 太阳 温度 冷天 热天
内里 内容 内心 及至 至少 至今 甚至 职业 职工 集体 集合 联系 联合 团结 团队 造成 制造 研究 研发
候选 项目 效率 法律 律法 承担 承认 严格 严重 验收 检验 咱们 冷静 欢乐 喜欢 描述 遗留 遗产
甲等 甲板 杂志 复杂 肯定 脱贫 客厅 忘记 冒雨 聚会 液体 润泽 佳话 跳跃 通俗 绕路 亩产
措施 袭击 穴位 娱乐 岳父 慈祥 反映 晋升 日记 铭刻 陶瓷 磁铁 祭祀 赐予 辞别 跃动
""".split()

MIN_CONF = 0.9
JIEBA_MIN_FREQ = 150
JIEBA_MAX = 900
VALID = lambda c: "\u4e00" <= c <= "\u9fff"


def jieba_dict_path():
    return os.path.join(os.path.dirname(jieba.__file__), "dict.txt")


def main():
    # ---------- 1. 解析董15 汉字 ----------
    dong = defaultdict(list)
    for line in open(DONG15, encoding="utf-8-sig"):
        p = line.rstrip("\r\n").split("\t")
        if len(p) < 2:
            continue
        body = p[1][1:]
        cut = body.find("(")
        chars = body[:cut] if cut >= 0 else body
        for c in chars:
            if VALID(c) and c not in dong[p[0]]:
                dong[p[0]].append(c)

    # ---------- 2. 合并进 dict.tsv ----------
    rows = [l.split("\t") for l in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines() if l]
    index = {r[0]: r for r in rows}
    # 幕 归 moak3
    if "mouk3" in index:
        index["mouk3"][2] = index["mouk3"][2].replace("幕", "")
    added = []
    for syl, chars in dong.items():
        r = index.get(syl)
        if not r:
            continue
        have = r[2] if len(r) > 2 else ""
        new = "".join(c for c in chars if c not in have)
        if new:
            r[2] = have + new
            added += [(c, syl) for c in new]
    (ASSETS / "dict.tsv").write_text(
        "".join("\t".join(r) + "\n" for r in rows), encoding="utf-8", newline="")
    print("并入汉字 %d" % len(added))

    # 幕 必须在 moak3
    for r in rows:
        if r[0] == "moak3":
            r[2] = r[2].replace("幕", "") + "幕"
    (ASSETS / "dict.tsv").write_text(
        "".join("\t".join(r) + "\n" for r in rows), encoding="utf-8", newline="")

    # ---------- 3. hanzi_rank 按字频重排 ----------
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
        if len(r) > 2 and r[2]:
            lst = sorted(dict.fromkeys(r[2]), key=lambda c: -cw[c])
            out.append(r[0] + "\t" + "".join(lst))
    (ASSETS / "hanzi_rank.tsv").write_text("\n".join(out) + "\n", encoding="utf-8", newline="")
    print("hanzi_rank 音节", len(out))

    # ---------- 4. 语料 ----------
    syl_chars, first_glyph = {}, {}
    char_syls = defaultdict(set)
    for line in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) < 3:
            continue
        syl_chars[p[0]] = set(p[2])
        first_glyph[p[0]] = p[1][0]
        for ch in p[2]:
            char_syls[ch].add(p[0])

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
    have_words = {r[3] for r in cor_rows}

    def build(word):
        ss, conf = [], 1.0
        for ch in word:
            opts = char_syls.get(ch)
            if not opts:
                return None, 0.0
            if len(opts) == 1:
                ss.append(next(iter(opts)))
                continue
            ct = stat.get(ch)
            if not ct:
                return None, 0.0
            s, n = ct.most_common(1)[0]
            c = n / sum(ct.values())
            if c < MIN_CONF:
                return None, c
            ss.append(s)
            conf = min(conf, c)
        return ("-".join(ss), "".join(first_glyph[s] for s in ss)), conf

    added_words, skipped = [], 0
    for w in dict.fromkeys(CURATED):
        if w in have_words:
            continue
        built, conf = build(w)
        if built is None:
            skipped += 1
            continue
        added_words.append([built[0], built[1], "58", w])
        have_words.add(w)

    cand = []
    for line in open(jieba_dict_path(), encoding="utf-8", errors="ignore"):
        p = line.split()
        if len(p) < 2 or not p[1].isdigit():
            continue
        w, f = p[0], int(p[1])
        if not (2 <= len(w) <= 3) or f < JIEBA_MIN_FREQ:
            continue
        if w in have_words or not all(VALID(c) for c in w):
            continue
        cand.append((f, w))
    cand.sort(reverse=True)
    n = 0
    for f, w in cand:
        if n >= JIEBA_MAX:
            break
        built, conf = build(w)
        if built is None:
            continue
        added_words.append([built[0], built[1], str(min(70, round(12 * math.log10(f + 1)))), w])
        have_words.add(w)
        n += 1

    cor_rows.extend(added_words)
    (ASSETS / "corpus.tsv").write_text(
        "".join("\t".join(r) + "\n" for r in cor_rows), encoding="utf-8", newline="")
    print("语料新增 %d（精选跳过 %d），总词条 %d" % (len(added_words), skipped, len(cor_rows)))

    # ---------- 5. bigram ----------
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
    print("bigram 字形对 %d，汉字对 %d" % (len(base), len(hanzi)))
    print("新增前 30：", " ".join(r[3] for r in added_words[:30]))


if __name__ == "__main__":
    main()
