# -*- coding: utf-8 -*-
"""v9.23 语料扩充：补现代常用词 + jieba 里缺口的常用词。

读音口径：
1. 单读音字直接用码表里的唯一读音；
2. 多读音字取语料里出现最多的那一路（占比低于阈值就不收这个词，宁可少收也不错收）；
3. 词形按音节取首个自制字形。

用法：python3 tools/add_common_corpus.py
"""
import math
import pathlib
import sys
from collections import Counter, defaultdict

ROOT = pathlib.Path(__file__).resolve().parent.parent
ASSETS = ROOT / "assets"

CURATED = """
输入法 输入 复制 粘贴 剪切 撤销 回车 空格 删除 保存 搜索 浏览器 网页 网站 链接 下载 安装 卸载
更新 版本 软件 硬件 系统 设置 账号 密码 登录 注册 退出 刷新 缓存 文件 文件夹 图片 照片 视频 音频
录音 播放 暂停 截图 录屏 键盘 屏幕 电池 充电 电量 手机 电脑 平板 耳机 蓝牙 网络 流量 信号
二维码 扫码 付款 收款 转账 红包 微信 抖音 朋友圈 直播间 点赞 评论 关注 收藏 转发 分享 表情 语音
消息 短信 电话 通讯录 外卖 快递 打车 导航 地图 天气 日历 闹钟 计算器 相机 相册 备忘录 邮箱 附件
文档 表格 幻灯片 打印 扫描 复印 充电器 数据线 充电宝 无线网 验证码 手机号 身份证 银行卡 余额 账单
订单 物流 客服 退款 优惠券 会员 积分 支付 钱包 收款码 付款码 离线 在线 加载 重启 关机 开机 待机
休眠 备份 恢复 同步 上传 下载 压缩 解压 格式 字体 字号 颜色 主题 壁纸 铃声 震动 静音 免提 通话
挂断 接听 拨打 未接 联系人 群聊 单聊 拉黑 举报 屏蔽 置顶 免打扰
""".split()

MIN_CONF = 0.85
JIEBA_MIN_FREQ = 500
JIEBA_MAX_WORDS = 80


def main():
    syl_chars = {}
    char_syls = defaultdict(set)
    first_glyph = {}
    for line in (ASSETS / "dict.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) < 3:
            continue
        syl_chars[p[0]] = set(p[2])
        if p[1]:
            first_glyph[p[0]] = p[1][0]
        for ch in p[2]:
            char_syls[ch].add(p[0])

    stat = defaultdict(Counter)
    rows = []
    for line in (ASSETS / "corpus.tsv").read_text(encoding="utf-8").splitlines():
        if not line:
            continue
        code, glyph, freq, word = line.split("\t")
        rows.append([code, glyph, freq, word])
        parts = code.split("-")
        if len(parts) != len(word):
            continue
        for ch, s in zip(word, parts):
            if ch in syl_chars.get(s, ()):
                stat[ch][s] += int(freq)
    have = {r[3] for r in rows}

    def pick(ch):
        ss = char_syls.get(ch)
        if not ss:
            return None, 0.0
        if len(ss) == 1:
            return next(iter(ss)), 1.0
        ct = stat.get(ch)
        if not ct:
            return None, 0.0
        s, n = ct.most_common(1)[0]
        return s, n / sum(ct.values())

    def build(word):
        ss = []
        conf = 1.0
        for ch in word:
            s, c = pick(ch)
            if s is None or c < MIN_CONF:
                return None, c
            ss.append(s)
            conf = min(conf, c)
        code = "-".join(ss)
        glyph = "".join(first_glyph[s] for s in ss)
        return (code, glyph), conf

    added = []
    skipped = []
    for w in CURATED:
        if w in have:
            continue
        built, conf = build(w)
        if built is None:
            skipped.append((w, round(conf, 2)))
            continue
        added.append([built[0], built[1], "60", w])
        have.add(w)

    # jieba 常用词里语料还缺、且全是单读音字的，补一批
    jieba = pathlib.Path("/tmp/jieba.txt")
    if jieba.exists():
        cand = []
        for line in jieba.read_text(encoding="utf-8", errors="ignore").splitlines():
            p = line.split()
            if len(p) < 2 or not p[1].isdigit():
                continue
            w, f = p[0], int(p[1])
            if not (2 <= len(w) <= 3) or f < JIEBA_MIN_FREQ:
                continue
            if w in have or not all("\u3400" <= c <= "\u9fff" for c in w):
                continue
            cand.append((f, w))
        cand.sort(reverse=True)
        n = 0
        for f, w in cand:
            if n >= JIEBA_MAX_WORDS:
                break
            built, conf = build(w)
            if built is None:
                continue
            weight = str(min(70, round(12 * math.log10(f + 1))))
            added.append([built[0], built[1], weight, w])
            have.add(w)
            n += 1

    rows.extend(added)
    with open(ASSETS / "corpus.tsv", "w", encoding="utf-8", newline="") as f:
        for r in rows:
            f.write("\t".join(r) + "\n")

    print("新增词", len(added), "总词条", len(rows))
    for r in added:
        print("  ", r[3], r[0], "w=" + r[2])
    if skipped:
        print("跳过（读音不确定）", skipped)


if __name__ == "__main__":
    sys.exit(main())
