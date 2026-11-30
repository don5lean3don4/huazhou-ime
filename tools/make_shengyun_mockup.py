# -*- coding: utf-8 -*-
"""26 键声母/韵母双页输入法效果图（类韩文组合，不生成 APK）。"""
import pathlib
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(r"C:\Users\ASUS\Doubao\chats\2026-11-24\new-chat\化州文输入法-26键声韵双页效果图.png")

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
F_SUB = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 24)
F_PANEL = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 18)
F_LABEL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 15)
F_TINY = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 11)
F_SMALL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 12)
F_KEY = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 21)
F_FUNC = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 20)
F_GLYPH = ImageFont.truetype(str(ROOT / "assets" / "hzfont.ttf"), 25)
F_CAND_CN = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 22)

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

d.text((60, 28), "化州文输入法 · 26 键声韵双页", font=F_TITLE, fill=INK)
d.text((62, 84), "20 声母 + 41 韵母  ·  类韩文组合  ·  声母/韵母自动切页  ·  原 26 键保留",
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
# 用于示意候选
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
        fit_glyph(d, (x + 3, y + 2, x + w - 3, y + h - 14), glyph, F_GLYPH, t["accent_text"] if active else t["text"],
                  w - 8, h - 16, 27)
        d.text((x + w / 2 - d.textlength(roman, font=F_TINY) / 2, y + h - 14), roman, font=F_TINY,
               fill=t["muted"])


def tone_chip(x, y, n, t, selected=False, enabled=True):
    b = (x, y, x + 30, y + 26)
    if selected:
        grad_round(b, 8, t["accent"], t["accent"], outline=None, width=1)
        center_text(b, str(n), F_TINY, (255, 255, 255))
    else:
        grad_round(b, 8, t["candidate"], t["candidate"],
                   outline=t["accent"] if enabled else t["candidate_border"], width=1)
        center_text(b, str(n), F_TINY, t["accent_text"] if enabled else t["muted"])


def panel(x, state, theme_name):
    t = THEMES[theme_name]
    y0, y1 = 126, 1086
    soft_shadow((x, y0, x + 760, y1), 28, t["shadow"], blur=22, spread=8, alpha=70)
    grad_round((x, y0, x + 760, y1), 28, t["panel"], t["panel"], outline=t["key_border"], width=1)
    d.ellipse((x + 28, y0 + 19, x + 38, y0 + 29), fill=t["accent"])
    title = "① 声母页 · 20 键" if state == "initial" else "② 韵母页 · 20 键"
    d.text((x + 48, y0 + 15), title, font=F_PANEL, fill=t["text"])
    side = "夜间 · 靛蓝" if theme_name == "dark" else "日间 · 青瓷"
    d.text((x + 760 - 28 - d.textlength(side, font=F_LABEL), y0 + 17), side, font=F_LABEL, fill=t["muted"])

    # 输入/组合条
    box = (x + 28, y0 + 52, x + 732, y0 + 130)
    grad_round(box, 17, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    d.text((x + 44, y0 + 67), "声母", font=F_LABEL, fill=t["muted"])
    token(x + 96, y0 + 62, 54, 54, INITIALS[16][1], "ng", t, True)
    chevron(d, x + 160, y0 + 89, t["accent"])
    d.text((x + 176, y0 + 67), "韵母", font=F_LABEL, fill=t["muted"])
    if state == "initial":
        token(x + 224, y0 + 62, 54, 54, "", "", t, False, True)
    else:
        token(x + 224, y0 + 62, 54, 54, FINALS[1][1], "o", t, True)
    chevron(d, x + 288, y0 + 89, t["accent"])
    d.text((x + 304, y0 + 67), "声调", font=F_LABEL, fill=t["muted"])
    for i in range(6):
        tone_chip(x + 350 + i * 36, y0 + 76, i + 1, t,
                  selected=(state == "final" and i == 1), enabled=(state == "final"))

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

    # 26 键：10 + 9 + 7
    if state == "initial":
        row1 = INITIALS[:10]
        row2 = INITIALS[10:19]
        row3_letter = INITIALS[19]
        active_roman = "ng"
    else:
        row1 = FINALS[:10]
        row2 = FINALS[10:19]
        row3_letter = FINALS[19]
        active_roman = "o"

    rows = [
        (row1, x + 33, 64, 6),
        (row2, x + 32, 72, 6),
        ([row3_letter], x + 33, 94, 6),
    ]
    ky = y0 + 264
    for ri, (items, xs, kw, gap) in enumerate(rows):
        if ri == 2:
            # 第 3 排：第一个是字母，后 6 个功能键
            funcs = ["韵页", "空格", "删", "回车", "符", "原26"]
            for ci, (roman, glyph) in enumerate(items):
                bx = xs
                b = (bx, ky + ri * 132, bx + kw, ky + ri * 132 + 120)
                active = roman == active_roman
                soft_shadow(b, 16, t["shadow"], blur=7, spread=2, alpha=32)
                grad_round(b, 16, t["accent_soft"] if active else t["key_top"],
                           t["accent_soft"] if active else t["key_bottom"],
                           outline=t["accent"] if active else t["key_border"], width=2 if active else 1)
                fit_glyph(d, (bx + 4, b[1] + 5, bx + kw - 4, b[1] + 86), glyph, F_GLYPH, t["text"], kw - 10, 76, 31)
                d.text((bx + kw / 2 - d.textlength(roman, font=F_TINY) / 2, b[1] + 91), roman,
                       font=F_TINY, fill=t["muted"])
            for fi, label in enumerate(funcs):
                bx = xs + (fi + 1) * (kw + gap)
                b = (bx, ky + ri * 132, bx + kw, ky + ri * 132 + 120)
                soft_shadow(b, 16, t["shadow"], blur=7, spread=2, alpha=38)
                if label == "回车":
                    grad_round(b, 16, t["accent"], t["accent"], outline=None, width=1)
                    center_text(b, "回车", F_FUNC, (255, 255, 255))
                elif label == "韵页":
                    grad_round(b, 16, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=1)
                    center_text((bx, b[1] + 12, bx + kw, b[1] + 78), "韵页", F_FUNC, t["accent_text"])
                    d.text((bx + 37, b[1] + 84), "1/2" if state == "final" else "手动", font=F_TINY, fill=t["accent_text"])
                elif label == "空格":
                    grad_round(b, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
                    center_text(b, "空格", F_FUNC, t["text"])
                elif label == "删":
                    grad_round(b, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
                    center_text((bx, b[1] + 10, bx + kw, b[1] + 78), "删", F_FUNC, t["text"])
                    d.text((bx + 38, b[1] + 84), "退格", font=F_TINY, fill=t["muted"])
                elif label == "符":
                    grad_round(b, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
                    center_text(b, "符", F_FUNC, t["text"])
                else:
                    grad_round(b, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
                    center_text((bx, b[1] + 10, bx + kw, b[1] + 78), "原26", F_FUNC, t["text"])
                    d.text((bx + 32, b[1] + 84), "旧键盘", font=F_TINY, fill=t["muted"])
            continue

        for ci, (roman, glyph) in enumerate(items):
            bx = xs + ci * (kw + gap)
            by = ky + ri * 132
            b = (bx, by, bx + kw, by + 120)
            active = roman == active_roman
            soft_shadow(b, 16, t["shadow"], blur=7, spread=2, alpha=32)
            grad_round(b, 16, t["accent_soft"] if active else t["key_top"],
                       t["accent_soft"] if active else t["key_bottom"],
                       outline=t["accent"] if active else t["key_border"], width=2 if active else 1)
            fit_glyph(d, (bx + 4, by + 5, bx + kw - 4, by + 86), glyph, F_GLYPH, t["text"], kw - 10, 76, 30)
            d.text((bx + kw / 2 - d.textlength(roman, font=F_TINY) / 2, by + 91), roman,
                   font=F_TINY, fill=t["muted"])

    # 底部提示
    if state == "initial":
        d.text((x + 38, y0 + 696), "按一个声母后，自动跳到韵母页；选完韵母自动回声母页。",
               font=F_LABEL, fill=t["muted"])
        d.text((x + 38, y0 + 724), "声调 1–6 在输入条里点；26 键本体保留原布局入口。",
               font=F_LABEL, fill=t["muted"])
    else:
        d.text((x + 38, y0 + 696), "韵母共 41 个，本页 20 个；按「韵页 1/2」翻第 2 页（21 个）。",
               font=F_LABEL, fill=t["muted"])
        d.text((x + 38, y0 + 724), "选完韵母自动回第 1 页；候选栏按声调出字。",
               font=F_LABEL, fill=t["muted"])

    # 底部说明卡：把 41 韵母分页和组合顺序讲清楚
    card = (x + 28, y0 + 780, x + 732, y0 + 920)
    grad_round(card, 16, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    if state == "initial":
        d.text((x + 46, y0 + 794), "组合顺序", font=F_PANEL, fill=t["text"])
        labels = ["声母", "韵母", "声调", "候选"]
        cx0 = x + 46
        for i, lab in enumerate(labels):
            b = (cx0 + i * 148, y0 + 822, cx0 + i * 148 + 104, y0 + 872)
            grad_round(b, 12, t["accent_soft"] if i in (0, 1) else t["base"],
                       t["accent_soft"] if i in (0, 1) else t["base"],
                       outline=t["accent"] if i in (0, 1) else t["key_border"], width=1)
            center_text(b, lab, F_LABEL, t["accent_text"] if i in (0, 1) else t["text"])
            if i < 3:
                chevron(d, cx0 + i * 148 + 116, y0 + 847, t["muted"])
        d.text((x + 46, y0 + 882), "声母键 → 自动跳韵母页 → 选韵母 → 选声调出候选。",
               font=F_TINY, fill=t["muted"])
    else:
        d.text((x + 46, y0 + 794), "韵母第 2 页 · 21 个", font=F_PANEL, fill=t["text"])
        samples = FINALS[20:26]
        for i, (roman, glyph) in enumerate(samples):
            bx = x + 46 + i * 98
            b = (bx, y0 + 818, bx + 82, y0 + 878)
            grad_round(b, 10, t["base"], t["base"], outline=t["key_border"], width=1)
            fit_glyph(d, (bx + 3, y0 + 820, bx + 79, y0 + 858), glyph, F_GLYPH, t["text"], 74, 36, 25)
            d.text((bx + 41 - d.textlength(roman, font=F_TINY) / 2, y0 + 860), roman, font=F_TINY, fill=t["muted"])
        d.text((x + 640, y0 + 842), "+15", font=F_PANEL, fill=t["accent_text"])
        d.text((x + 46, y0 + 884), "按「韵页 1/2」翻到第 2 页；选完自动回第 1 页。",
               font=F_TINY, fill=t["muted"])

    # 状态小标
    d.rounded_rectangle((x + 28, y0 + 930, x + 218, y0 + 958), radius=14, fill=t["accent_soft"], outline=t["accent"], width=1)
    d.text((x + 42, y0 + 936), "自动切页 · 组合输入", font=F_TINY, fill=t["accent_text"])


panel(60, "initial", "dark")
panel(900, "final", "light")

d.text((60, 1120), "效果图：声母页与韵母页各 26 键；韵母第 2 页 21 个，图上未展开。正式版以实际组合和候选为准。",
       font=F_SMALL, fill=(94, 101, 115))

OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT, optimize=True)
print(OUT)
print(img.size, OUT.stat().st_size)
