# -*- coding: utf-8 -*-
"""20 键笔画模式效果图：15 个笔形键 + 5 个功能键，优化笔形图标。"""
import math
import pathlib
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(r"C:\Users\ASUS\Doubao\chats\2026-11-24\new-chat\化州文输入法-20键笔画效果图.png")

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
F_KEY = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 21)
F_FUNC = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 27)
F_FUNC_SM = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 22)
F_SMALL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 12)
F_CAND_CN = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 24)
F_GLYPH = ImageFont.truetype(str(ROOT / "assets" / "hzfont.ttf"), 34)
F_CODE = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 24)

W, H = 1720, 1160
img = Image.new("RGB", (W, H), BG_TOP)
d = ImageDraw.Draw(img)
for y in range(H):
    t = y / (H - 1)
    c = tuple(int(BG_TOP[i] * (1 - t) + BG_BOTTOM[i] * t) for i in range(3))
    d.line([(0, y), (W, y)], fill=c)

blob = Image.new("RGBA", (W, H), (0, 0, 0, 0))
bd = ImageDraw.Draw(blob)
bd.ellipse((60, 720, 560, 1220), fill=(255, 255, 255, 30))
bd.ellipse((1160, 620, 1640, 1160), fill=(180, 196, 222, 36))
img = Image.alpha_composite(img.convert("RGBA"), blob.filter(ImageFilter.GaussianBlur(30))).convert("RGB")
d = ImageDraw.Draw(img)

d.text((60, 28), "化州文输入法 · 20 键笔画模式", font=F_TITLE, fill=INK)
d.text((62, 84), "15 个笔形键 + 5 个功能键  ·  笔形拆细，减少同码候选  ·  26 键保留备用",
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


def dot(canvas, x, y, r, fill):
    canvas.ellipse((x - r, y - r, x + r, y + r), fill=fill)


def rline(canvas, pts, fill, width=5):
    canvas.line(pts, fill=fill, width=width, joint="curve")
    # round caps
    for x, y in (pts[0], pts[-1]):
        dot(canvas, x, y, width // 2, fill)


def quad(canvas, p0, p1, p2, fill, width=5):
    pts = []
    for i in range(31):
        t = i / 30
        x = (1 - t) ** 2 * p0[0] + 2 * (1 - t) * t * p1[0] + t * t * p2[0]
        y = (1 - t) ** 2 * p0[1] + 2 * (1 - t) * t * p1[1] + t * t * p2[1]
        pts.append((x, y))
    rline(canvas, pts, fill, width)


def stroke_icon(canvas, cx, cy, kind, color, width=5):
    """统一 44×44 视觉区，所有笔形用同一套圆头线条。"""
    if kind == "heng":
        rline(canvas, [(cx - 23, cy - 1), (cx + 23, cy - 1)], color, width)
    elif kind == "shu":
        rline(canvas, [(cx + 1, cy - 23), (cx + 1, cy + 23)], color, width)
    elif kind == "pie":
        quad(canvas, (cx + 19, cy - 22), (cx + 4, cy - 10), (cx - 21, cy + 21), color, width)
    elif kind == "dian":
        # 斜点：短斜线加圆头，不是圆球
        rline(canvas, [(cx - 7, cy + 8), (cx + 8, cy - 9)], color, 8)
    elif kind == "zhe":
        rline(canvas, [(cx - 22, cy - 12), (cx + 18, cy - 12), (cx + 18, cy + 10), (cx + 3, cy + 20)],
              color, width)
    elif kind == "hengzhe":
        rline(canvas, [(cx - 23, cy - 16), (cx + 17, cy - 16), (cx + 17, cy + 17)], color, width)
    elif kind == "shuzhe":
        rline(canvas, [(cx - 18, cy - 18), (cx - 18, cy + 15), (cx + 21, cy + 15)], color, width)
    elif kind == "piezhe":
        rline(canvas, [(cx + 20, cy - 18), (cx - 5, cy + 2), (cx - 5, cy + 15), (cx + 20, cy + 15)],
              color, width)
    elif kind == "hengpie":
        rline(canvas, [(cx - 22, cy - 16), (cx + 18, cy - 16), (cx - 7, cy + 19)], color, width)
    elif kind == "shuti":
        rline(canvas, [(cx - 19, cy - 18), (cx - 19, cy + 15), (cx + 21, cy + 1)], color, width)
        # 提的方向小尖
        rline(canvas, [(cx + 21, cy + 1), (cx + 11, cy + 2)], color, width)
    elif kind == "henggou":
        rline(canvas, [(cx - 22, cy - 15), (cx + 17, cy - 15), (cx + 17, cy + 7), (cx + 4, cy + 17)],
              color, width)
    elif kind == "shugou":
        rline(canvas, [(cx - 18, cy - 18), (cx - 18, cy + 14), (cx - 2, cy + 18)], color, width)
        rline(canvas, [(cx - 2, cy + 18), (cx + 4, cy + 10)], color, width)
    elif kind == "wangou":
        quad(canvas, (cx - 17, cy - 18), (cx + 4, cy - 4), (cx - 2, cy + 12), color, width)
        rline(canvas, [(cx - 2, cy + 12), (cx + 14, cy + 9)], color, width)
        rline(canvas, [(cx + 14, cy + 9), (cx + 8, cy + 1)], color, width)
    elif kind == "xiegou":
        rline(canvas, [(cx - 19, cy - 19), (cx + 15, cy + 12), (cx + 2, cy + 18)], color, width)
        rline(canvas, [(cx + 2, cy + 18), (cx + 8, cy + 7)], color, width)
    elif kind == "wanggou":
        quad(canvas, (cx - 21, cy + 10), (cx - 2, cy - 12), (cx + 17, cy + 9), color, width)
        rline(canvas, [(cx + 17, cy + 9), (cx + 7, cy + 13)], color, width)
    elif kind == "shuxian":
        rline(canvas, [(cx - 21, cy - 5), (cx - 21, cy + 15)], color, width)


def panel(x, theme_name):
    t = THEMES[theme_name]
    y0, y1 = 126, 1066
    soft_shadow((x, y0, x + 760, y1), 28, t["shadow"], blur=22, spread=8, alpha=70)
    grad_round((x, y0, x + 760, y1), 28, t["panel"], t["panel"], outline=t["key_border"], width=1)
    d.ellipse((x + 28, y0 + 19, x + 38, y0 + 29), fill=t["accent"])
    d.text((x + 48, y0 + 15), "20 键 · 笔画模式 · 自造字形", font=F_PANEL, fill=t["text"])
    mode = "夜间 · 靛蓝" if theme_name == "dark" else "日间 · 青瓷"
    d.text((x + 760 - 28 - d.textlength(mode, font=F_LABEL), y0 + 17), mode, font=F_LABEL, fill=t["muted"])

    # 输入条
    box = (x + 28, y0 + 52, x + 732, y0 + 124)
    grad_round(box, 17, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    d.text((x + 45, y0 + 68), "笔画码", font=F_LABEL, fill=t["muted"])
    codes = ["一", "丨", "丿", "丶", "乙"]
    cx = x + 108
    for i, ch in enumerate(codes):
        b = (cx + i * 56, y0 + 60, cx + i * 56 + 48, y0 + 116)
        grad_round(b, 12, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=1)
        center_text(b, ch, F_CODE, t["accent_text"])
    d.line([(cx + 5 * 56 + 2, y0 + 63), (cx + 5 * 56 + 2, y0 + 113)], fill=t["accent"], width=2)
    d.text((x + 620, y0 + 68), "5 / 8", font=F_LABEL, fill=t["muted"])

    # 候选栏
    box = (x + 28, y0 + 136, x + 732, y0 + 218)
    grad_round(box, 17, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    d.text((x + 45, y0 + 152), "候选", font=F_LABEL, fill=t["muted"])
    cand = ["\U000F4EED", "\U000F4EF3", "啊", "阿", "亚"]
    for i, txt in enumerate(cand):
        bx = x + 94 + i * 124
        b = (bx, y0 + 146, bx + 114, y0 + 210)
        if i == 0:
            grad_round(b, 11, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=2)
        else:
            grad_round(b, 11, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
        font = F_GLYPH if i < 2 else F_CAND_CN
        bb = d.textbbox((0, 0), txt, font=font)
        d.text((bx + 57 - (bb[2] - bb[0]) / 2 - bb[0], y0 + 150), txt, font=font, fill=t["text"])
        d.text((bx + 10, y0 + 188), f"{i + 1}  a1", font=F_SMALL, fill=t["muted"])

    # 键盘底座
    kb = (x + 28, y0 + 236, x + 732, y0 + 742)
    grad_round(kb, 20, t["base"], t["base"], outline=t["key_border"], width=1)

    # 15 个笔形键 + 5 个功能键 = 20
    row1 = [("heng", "横"), ("shu", "竖"), ("pie", "撇"), ("dian", "点/捺"), ("zhe", "折")]
    row2 = [("hengzhe", "横折"), ("shuzhe", "竖折"), ("piezhe", "撇折"), ("hengpie", "横撇"), ("shuti", "竖提")]
    row3 = [("henggou", "横钩"), ("shugou", "竖钩"), ("wangou", "弯钩"), ("xiegou", "斜钩"), ("wanggou", "卧钩")]
    row4 = ["空格", "删", "回车", "符", "26键"]
    kw, kh, gap = 130, 112, 10
    xs, ys = x + 39, y0 + 250

    for r, items in enumerate([row1, row2, row3]):
        for c, (kind, label) in enumerate(items):
            bx, by = xs + c * (kw + gap), ys + r * (kh + gap)
            b = (bx, by, bx + kw, by + kh)
            active = (r == 0 and c == 0)
            soft_shadow(b, 16, t["shadow"], blur=7, spread=2, alpha=32)
            grad_round(b, 16, t["accent_soft"] if active else t["key_top"],
                       t["accent_soft"] if active else t["key_bottom"],
                       outline=t["accent"] if active else t["key_border"], width=2 if active else 1)
            stroke_icon(d, bx + kw / 2, by + 38, kind, t["accent"], width=5)
            bb = d.textbbox((0, 0), label, font=F_KEY)
            d.text((bx + kw / 2 - (bb[2] - bb[0]) / 2 - bb[0], by + 75), label, font=F_KEY,
                   fill=t["accent_text"] if active else t["text"])
            if active:
                d.ellipse((bx + 8, by + 8, bx + 14, by + 14), fill=t["accent"])

    # 功能键
    for c, label in enumerate(row4):
        bx, by = xs + c * (kw + gap), ys + 3 * (kh + gap)
        b = (bx, by, bx + kw, by + kh)
        soft_shadow(b, 16, t["shadow"], blur=7, spread=2, alpha=38)
        if c == 4:
            grad_round(b, 16, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=2)
            center_text(b, "26 键", F_FUNC, t["accent_text"])
            d.text((bx + 40, by + 78), "备用", font=F_SMALL, fill=t["accent_text"])
        elif c == 1:
            grad_round(b, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
            center_text((bx, by + 12, bx + kw, by + 78), "删", F_FUNC, t["text"])
            d.text((bx + 49, by + 84), "退格", font=F_SMALL, fill=t["muted"])
        elif c == 2:
            grad_round(b, 16, t["accent"], t["accent"], outline=None, width=1)
            center_text(b, "回车", F_FUNC, (255, 255, 255))
        else:
            grad_round(b, 16, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
            center_text(b, label, F_FUNC if c != 0 else F_FUNC_SM, t["text"])

    d.text((x + 38, y0 + 766), "20 键：15 个笔形 + 5 个功能；笔形更细，候选更少，学习成本也略高。",
           font=F_LABEL, fill=t["muted"])
    d.text((x + 38, y0 + 794), "26 键随时可切回；想更简单可以退回 15 键版。", font=F_LABEL, fill=t["muted"])


panel(60, "dark")
panel(900, "light")

d.text((60, 1120), "效果图：笔形图标与键位为设计示意；正式版以实际提取的笔画码、候选和点按手感为准。",
       font=F_SMALL, fill=(94, 101, 115))

OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT, optimize=True)
print(OUT)
print(img.size, OUT.stat().st_size)
