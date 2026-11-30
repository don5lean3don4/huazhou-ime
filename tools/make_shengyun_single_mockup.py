# -*- coding: utf-8 -*-
"""26 键声母/元音单页输入法效果图（类韩文组合，不生成 APK）。"""
import pathlib
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(r"C:\Users\ASUS\Doubao\chats\2026-11-24\new-chat\化州文输入法-26键声韵单页效果图.png")

BG_TOP = (232, 237, 246)
BG_BOTTOM = (210, 218, 232)
INK = (30, 34, 42)

THEMES = {
    "dark": {
        "panel": (18, 21, 29), "base": (12, 15, 21),
        "key_top": (49, 56, 72), "key_bottom": (35, 41, 54), "key_border": (72, 82, 105),
        "candidate": (27, 32, 44), "candidate_border": (55, 64, 83),
        "text": (242, 245, 255), "muted": (164, 174, 198),
        "accent": (124, 136, 255), "accent_soft": (49, 55, 92), "accent_text": (225, 228, 255),
        "shadow": (8, 11, 20),
    },
    "light": {
        "panel": (248, 246, 240), "base": (238, 235, 226),
        "key_top": (255, 255, 255), "key_bottom": (240, 238, 232), "key_border": (210, 207, 197),
        "candidate": (255, 255, 255), "candidate_border": (224, 220, 210),
        "text": (38, 43, 50), "muted": (115, 120, 126),
        "accent": (47, 155, 143), "accent_soft": (220, 241, 237), "accent_text": (21, 100, 91),
        "shadow": (160, 166, 176),
    },
}

FONT_DIR = pathlib.Path(r"C:\Windows\Fonts")
F_TITLE = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 44)
F_SUB = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 23)
F_PANEL = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 18)
F_LABEL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 15)
F_TINY = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 11)
F_SMALL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 12)
F_FUNC = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 21)
F_SPACE = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 24)
F_VOWEL = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 31)
F_GLYPH = ImageFont.truetype(str(ROOT / "assets" / "hzfont.ttf"), 25)

W, H = 1720, 1160
img = Image.new("RGB", (W, H), BG_TOP)
d = ImageDraw.Draw(img)
for y in range(H):
    t = y / (H - 1)
    c = tuple(int(BG_TOP[i] * (1 - t) + BG_BOTTOM[i] * t) for i in range(3))
    d.line([(0, y), (W, y)], fill=c)

blob = Image.new("RGBA", (W, H), (0, 0, 0, 0))
bd = ImageDraw.Draw(blob)
bd.ellipse((50, 700, 550, 1210), fill=(255, 255, 255, 30))
bd.ellipse((1160, 620, 1660, 1170), fill=(180, 196, 222, 36))
img = Image.alpha_composite(img.convert("RGBA"), blob.filter(ImageFilter.GaussianBlur(30))).convert("RGB")
d = ImageDraw.Draw(img)

d.text((60, 28), "化州文输入法 · 26 键声韵单页", font=F_TITLE, fill=INK)
d.text((62, 84), "20 声母 + 5 元音 + 6 韵尾  ·  41 韵母靠组合  ·  不翻页  ·  原 26 键保留",
       font=F_SUB, fill=(82, 90, 105))


def rounded_mask(size, radius):
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1), radius=radius, fill=255)
    return m


def grad_round(box, radius, top, bottom, outline=None, width=1):
    x0, y0, x1, y1 = [int(v) for v in box]
    w, h = x1 - x0, y1 - y0
    if w <= 0 or h <= 0:
        return
    grad = Image.new("RGB", (w, h), top)
    gd = ImageDraw.Draw(grad)
    for yy in range(h):
        t = yy / max(1, h - 1)
        gd.line([(0, yy), (w, yy)], fill=tuple(int(top[i] * (1 - t) + bottom[i] * t) for i in range(3)))
    img.paste(grad, (x0, y0), rounded_mask((w, h), radius))
    if outline:
        d.rounded_rectangle((x0, y0, x1, y1), radius=radius, outline=outline, width=width)


def soft_shadow(box, radius, color, blur=18, spread=6, alpha=55):
    x0, y0, x1, y1 = [int(v) for v in box]
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    ld.rounded_rectangle((x0 - spread, y0 - spread + 8, x1 + spread, y1 + spread + 8),
                         radius=radius + spread, fill=(color[0], color[1], color[2], alpha))
    layer = layer.filter(ImageFilter.GaussianBlur(blur))
    img.paste(Image.alpha_composite(img.convert("RGBA"), layer).convert("RGB"), (0, 0))


def center_text(box, text, font, fill):
    x0, y0, x1, y1 = box
    bb = d.textbbox((0, 0), text, font=font)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    d.text((x0 + (x1 - x0 - tw) / 2 - bb[0], y0 + (y1 - y0 - th) / 2 - bb[1] - 1), text, font=font, fill=fill)


def fit_glyph(canvas, box, text, font, fill, max_w, max_h, start_size=30):
    size = start_size
    f = font
    while size > 13:
        f = ImageFont.truetype(str(ROOT / "assets" / "hzfont.ttf"), size)
        bb = canvas.textbbox((0, 0), text, font=f)
        if bb[2] - bb[0] <= max_w and bb[3] - bb[1] <= max_h:
            break
        size -= 1
    bb = canvas.textbbox((0, 0), text, font=f)
    x0, y0, x1, y1 = box
    canvas.text((x0 + (x1 - x0 - (bb[2] - bb[0])) / 2 - bb[0],
                 y0 + (y1 - y0 - (bb[3] - bb[1])) / 2 - bb[1] - 1), text, font=f, fill=fill)


def chevron(canvas, x, y, color):
    canvas.line([(x, y - 7), (x + 7, y), (x, y + 7)], fill=color, width=2)


def load_letters():
    initials, finals = [], []
    for line in (ROOT / "assets" / "letter_index.tsv").read_text(encoding="utf-8").splitlines():
        p = line.split("\t")
        if len(p) >= 3:
            (initials if p[0] == "I" else finals).append((p[1], p[2]))
    return initials, finals


INITIALS, FINALS = load_letters()
FIN_MAP = {r: g for r, g in FINALS}
# a/o/e 有单字字形；i/u 只作为介音/元音组件存在，用拉丁字母直显。
VOWELS = [("a", FIN_MAP.get("a")), ("o", FIN_MAP.get("o")), ("e", FIN_MAP.get("e")),
          ("i", None), ("u", None)]
CODA = {"m", "n", "ng", "k", "t", "p"}

DICT = {}
for line in (ROOT / "assets" / "dict.tsv").read_text(encoding="utf-8").splitlines():
    p = line.split("\t")
    if len(p) >= 3:
        DICT[p[0]] = (p[1], p[2])
RECENT = ["我", "你", "他", "来", "去"]
RECENT_SYL = ["ngo2", "nei2", "ta4", "loi2", "houi1"]
NGO = ["ngo2", "ngo3", "ngo4", "ngo5", "ngo6"]


def token(x, y, w, h, glyph, roman, t, active=True, placeholder=False):
    b = (x, y, x + w, y + h)
    if placeholder:
        grad_round(b, 12, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
        center_text(b, "待选", F_LABEL, t["muted"])
    else:
        grad_round(b, 12, t["accent_soft"] if active else t["candidate"],
                   t["accent_soft"] if active else t["candidate"],
                   outline=t["accent"] if active else t["candidate_border"], width=1)
        fit_glyph(d, (x + 3, y + 2, x + w - 3, y + h - 14), glyph, F_GLYPH,
                  t["accent_text"] if active else t["text"], w - 8, h - 16, 25)
        d.text((x + w / 2 - d.textlength(roman, font=F_TINY) / 2, y + h - 13), roman,
               font=F_TINY, fill=t["muted"])


def tone_chip(x, y, n, t, selected=False, enabled=True):
    b = (x, y, x + 24, y + 30)
    if selected:
        grad_round(b, 8, t["accent"], t["accent"], outline=None, width=1)
        center_text(b, str(n), F_TINY, (255, 255, 255))
    else:
        grad_round(b, 8, t["candidate"], t["candidate"],
                   outline=t["accent"] if enabled else t["candidate_border"], width=1)
        center_text(b, str(n), F_TINY, t["accent_text"] if enabled else t["muted"])


def action(x, y, w, label, t, primary=False, small=False):
    b = (x, y, x + w, y + 32)
    if primary:
        grad_round(b, 9, t["accent"], t["accent"], outline=None, width=1)
        fill = (255, 255, 255)
    else:
        grad_round(b, 9, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
        fill = t["text"]
    center_text(b, label, F_TINY if small else F_SMALL, fill)


def key(box, glyph, roman, t, active=False, vowel=False):
    bx0, by0, bx1, by1 = box
    soft_shadow(box, 16, t["shadow"], blur=7, spread=2, alpha=32)
    if active:
        top, bottom, border, bw = t["accent_soft"], t["accent_soft"], t["accent"], 2
    elif vowel:
        top, bottom, border, bw = t["accent_soft"], t["accent_soft"], t["key_border"], 1
    else:
        top, bottom, border, bw = t["key_top"], t["key_bottom"], t["key_border"], 1
    grad_round((bx0, by0, bx1, by1), 16, top, bottom, outline=border, width=bw)
    if glyph:
        fit_glyph(d, (bx0 + 4, by0 + 5, bx1 - 4, by0 + 84), glyph, F_GLYPH,
                  t["text"], bx1 - bx0 - 10, 74, 30 if bx1 - bx0 > 70 else 26)
    else:
        center_text((bx0 + 4, by0 + 5, bx1 - 4, by0 + 84), roman, F_VOWEL, t["text"])
    label = roman if glyph else "元音"
    d.text((bx0 + (bx1 - bx0) / 2 - d.textlength(label, font=F_TINY) / 2, by0 + 90),
           label, font=F_TINY, fill=t["muted"])
    if roman in CODA:
        b = (bx1 - 23, by0 + 6, bx1 - 6, by0 + 23)
        grad_round(b, 8, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=1)
        center_text(b, "尾", F_TINY, t["accent_text"])


def panel(x, state, theme_name):
    t = THEMES[theme_name]
    y0, y1 = 126, 1086
    soft_shadow((x, y0, x + 760, y1), 28, t["shadow"], blur=22, spread=8, alpha=70)
    grad_round((x, y0, x + 760, y1), 28, t["panel"], t["panel"], outline=t["key_border"], width=1)
    d.ellipse((x + 28, y0 + 19, x + 38, y0 + 29), fill=t["accent"])
    title = "① 单页键盘 · 26 键" if state == "initial" else "② 组合示例 · 26 键"
    d.text((x + 48, y0 + 15), title, font=F_PANEL, fill=t["text"])
    side = "夜间 · 靛蓝" if theme_name == "dark" else "日间 · 青瓷"
    d.text((x + 760 - 28 - d.textlength(side, font=F_LABEL), y0 + 17), side, font=F_LABEL, fill=t["muted"])

    # 输入/组合条：动作按钮放在条内，不占 26 键
    box = (x + 28, y0 + 52, x + 732, y0 + 130)
    grad_round(box, 17, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    d.text((x + 42, y0 + 67), "声母", font=F_LABEL, fill=t["muted"])
    token(x + 82, y0 + 62, 86, 52, INITIALS[16][1], "ng", t, True)
    chevron(d, x + 176, y0 + 88, t["accent"])
    d.text((x + 190, y0 + 67), "韵母", font=F_LABEL, fill=t["muted"])
    if state == "initial":
        token(x + 230, y0 + 62, 86, 52, "", "", t, False, True)
    else:
        token(x + 230, y0 + 62, 86, 52, FIN_MAP["o"], "o", t, True)
    chevron(d, x + 324, y0 + 88, t["accent"])
    d.text((x + 338, y0 + 67), "声调", font=F_LABEL, fill=t["muted"])
    for i in range(6):
        tone_chip(x + 376 + i * 28, y0 + 73, i + 1, t,
                  selected=(state == "final" and i == 1), enabled=(state == "final"))

    # 右侧动作：删 / 回车 / 符 / 原26
    action(x + 552, y0 + 74, 30, "删", t, small=True)
    action(x + 588, y0 + 74, 38, "回车", t, primary=True)
    action(x + 632, y0 + 74, 30, "符", t, small=True)
    action(x + 668, y0 + 74, 40, "原26", t, small=True)

    # 候选/最近条
    box = (x + 28, y0 + 140, x + 732, y0 + 232)
    grad_round(box, 17, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    if state == "initial":
        d.text((x + 44, y0 + 157), "最近", font=F_LABEL, fill=t["muted"])
        items = [(DICT[s][0], DICT[s][1][0] if DICT[s][1] else "", "常用") for s in RECENT_SYL]
    else:
        d.text((x + 44, y0 + 157), "候选", font=F_LABEL, fill=t["muted"])
        items = [(DICT[s][0], DICT[s][1][0] if DICT[s][1] else "", str(i + 1)) for i, s in enumerate(NGO)]

    for i, (g, cn, label) in enumerate(items):
        bx = x + 94 + i * 124
        b = (bx, y0 + 150, bx + 114, y0 + 220)
        if state == "final" and i == 0:
            grad_round(b, 11, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=2)
        else:
            grad_round(b, 11, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
        fit_glyph(d, (bx + 4, y0 + 152, bx + 110, y0 + 196), g, F_GLYPH, t["text"], 100, 42, 32)
        d.text((bx + 10, y0 + 198), f"{label}  {cn}", font=F_SMALL, fill=t["muted"])

    # 键盘底座
    kb = (x + 28, y0 + 248, x + 732, y0 + 676)
    grad_round(kb, 20, t["base"], t["base"], outline=t["key_border"], width=1)

    # 单页 26 键：10 + 9 + 7（20 声母 + 5 元音 + 空格）
    row1 = INITIALS[:10]
    row2 = INITIALS[10:19]
    ky = y0 + 264
    for ri, (items, xs, kw, gap) in enumerate([
        (row1, x + 33, 64, 6),
        (row2, x + 32, 72, 6),
    ]):
        for ci, (roman, glyph) in enumerate(items):
            bx = xs + ci * (kw + gap)
            by = ky + ri * 132
            key((bx, by, bx + kw, by + 120), glyph, roman, t, active=(roman == "ng"))

    # 第三排：dr + 5 元音 + 空格
    ry = ky + 2 * 132
    dr = INITIALS[19]
    bx = x + 30
    key((bx, ry, bx + 94, ry + 120), dr[1], dr[0], t, active=False)
    bx += 94 + 6
    for roman, glyph in VOWELS:
        key((bx, ry, bx + 78, ry + 120), glyph, roman, t,
            active=(roman == "o" and state == "final"), vowel=True)
        bx += 78 + 6
    # 空格键
    sb = (bx, ry, bx + 180, ry + 120)
    soft_shadow(sb, 16, t["shadow"], blur=7, spread=2, alpha=32)
    grad_round(sb, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
    center_text(sb, "空格", F_SPACE, t["text"])

    # 底部提示
    if state == "initial":
        d.text((x + 38, y0 + 696), "20 声母 + 5 元音 + 空格 = 26 键；41 韵母靠组合，不翻页。",
               font=F_LABEL, fill=t["muted"])
        d.text((x + 38, y0 + 724), "声母后接元音；元音后的 n / ng / k / t / p / m 自动变韵尾。",
               font=F_SMALL, fill=t["muted"])
    else:
        d.text((x + 38, y0 + 696), "声母后接元音；元音后的 n / ng / k / t / p / m 自动变韵尾。",
               font=F_LABEL, fill=t["muted"])
        d.text((x + 38, y0 + 724), "ng + o + 声调 2 = ngo2「我」；候选栏直接出声韵字。",
               font=F_SMALL, fill=t["muted"])

    # 底部说明卡
    card = (x + 28, y0 + 760, x + 732, y0 + 900)
    grad_round(card, 16, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    if state == "initial":
        d.text((x + 46, y0 + 776), "41 个韵母，不需要 41 个键", font=F_PANEL, fill=t["text"])
        samples = [("ai", "a + i"), ("ang", "a + ng"), ("eik", "e + i + k")]
        for i, (f, expr) in enumerate(samples):
            bx = x + 46 + i * 224
            b = (bx, y0 + 808, bx + 198, y0 + 862)
            grad_round(b, 12, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=1)
            d.text((bx + 12, y0 + 816), f, font=F_PANEL, fill=t["accent_text"])
            d.text((bx + 58, y0 + 822), expr, font=F_SMALL, fill=t["accent_text"])
        d.text((x + 46, y0 + 874), "5 个元音键 + 6 个可复用韵尾键，覆盖全部 41 个韵母。",
               font=F_TINY, fill=t["muted"])
    else:
        d.text((x + 46, y0 + 776), "单页组合顺序", font=F_PANEL, fill=t["text"])
        labels = ["声母", "元音 / 韵尾", "声调", "候选"]
        cx0 = x + 46
        widths = [92, 142, 92, 92]
        gap = 26
        for i, lab in enumerate(labels):
            bx = cx0 + sum(widths[:i]) + gap * i
            b = (bx, y0 + 808, bx + widths[i], y0 + 858)
            grad_round(b, 12, t["accent_soft"] if i in (0, 1) else t["base"],
                       t["accent_soft"] if i in (0, 1) else t["base"],
                       outline=t["accent"] if i in (0, 1) else t["key_border"], width=1)
            center_text(b, lab, F_LABEL, t["accent_text"] if i in (0, 1) else t["text"])
            if i < 3:
                chevron(d, bx + widths[i] + 9, y0 + 833, t["muted"])
        d.text((x + 46, y0 + 874), "打一个音节，不需要切页；韵母全部在当前位置组合。",
               font=F_TINY, fill=t["muted"])

    # 状态小标
    d.rounded_rectangle((x + 28, y0 + 930, x + 218, y0 + 958), radius=14,
                        fill=t["accent_soft"], outline=t["accent"], width=1)
    d.text((x + 42, y0 + 936), "单页组合 · 无翻页", font=F_TINY, fill=t["accent_text"])


panel(60, "initial", "dark")
panel(900, "final", "light")

d.text((60, 1120), "效果图：单页 26 键；20 声母 + 5 元音 + 空格；41 韵母由元音与 n/ng/k/t/p/m 韵尾组合。正式版以实际音节拆分为准。",
       font=F_SMALL, fill=(94, 101, 115))

OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT, optimize=True)
print(OUT)
print(img.size, OUT.stat().st_size)
