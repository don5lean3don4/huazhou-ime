# -*- coding: utf-8 -*-
"""生成 15 键笔画模式效果图（不生成 APK，只做设计预览）。"""
import pathlib
from PIL import Image, ImageDraw, ImageFont, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
OUT = pathlib.Path(r"C:\Users\ASUS\Doubao\chats\2026-11-24\new-chat\化州文输入法-15键笔画效果图.png")

# ---- palette ----------------------------------------------------------------
BG_TOP = (232, 237, 246)
BG_BOTTOM = (211, 219, 232)
INK = (30, 34, 42)
MUTED = (112, 120, 134)
WHITE = (255, 255, 255)

THEMES = {
    "dark": {
        "panel": (18, 21, 29),
        "base": (12, 15, 21),
        "key_top": (49, 56, 72),
        "key_bottom": (35, 41, 54),
        "key_border": (72, 82, 105),
        "candidate": (27, 32, 44),
        "candidate_border": (55, 64, 83),
        "text": (242, 245, 255),
        "muted": (164, 174, 198),
        "accent": (124, 136, 255),
        "accent_soft": (49, 55, 92),
        "accent_text": (225, 228, 255),
        "shadow": (8, 11, 20),
    },
    "light": {
        "panel": (248, 246, 240),
        "base": (238, 235, 226),
        "key_top": (255, 255, 255),
        "key_bottom": (240, 238, 232),
        "key_border": (210, 207, 197),
        "candidate": (255, 255, 255),
        "candidate_border": (224, 220, 210),
        "text": (38, 43, 50),
        "muted": (115, 120, 126),
        "accent": (47, 155, 143),
        "accent_soft": (220, 241, 237),
        "accent_text": (21, 100, 91),
        "shadow": (160, 166, 176),
    },
}
FONT_DIR = pathlib.Path(r"C:\Windows\Fonts")
F_TITLE = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 44)
F_SUB = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 24)
F_PANEL = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 18)
F_LABEL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 15)
F_KEY = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 21)
F_FUNC = ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 30)
F_SMALL = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 12)
F_CAND_CN = ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 26)
F_GLYPH = ImageFont.truetype(str(ROOT / "assets" / "hzfont.ttf"), 38)

W, H = 1720, 1050
img = Image.new("RGB", (W, H), BG_TOP)
d = ImageDraw.Draw(img)
for y in range(H):
    t = y / (H - 1)
    c = tuple(int(BG_TOP[i] * (1 - t) + BG_BOTTOM[i] * t) for i in range(3))
    d.line([(0, y), (W, y)], fill=c)

# background soft blobs
blob = Image.new("RGBA", (W, H), (0, 0, 0, 0))
bd = ImageDraw.Draw(blob)
bd.ellipse((90, 650, 520, 1120), fill=(255, 255, 255, 28))
bd.ellipse((1160, 560, 1610, 1080), fill=(180, 196, 222, 34))
img = Image.alpha_composite(img.convert("RGBA"), blob.filter(ImageFilter.GaussianBlur(30))).convert("RGB")
d = ImageDraw.Draw(img)

d.text((60, 28), "化州文输入法 · 笔画模式概念图", font=F_TITLE, fill=INK)
d.text((62, 84), "10 个笔形键 + 5 个功能键  ·  先按笔画选字  ·  26 键保留备用", font=F_SUB, fill=(82, 90, 105))

# ---- helpers ----------------------------------------------------------------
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
    mask = rounded_mask((w, h), radius)
    img.paste(grad, (x0, y0), mask)
    if outline:
        d.rounded_rectangle((x0, y0, x1, y1), radius=radius, outline=outline, width=width)


def soft_shadow(box, radius, color, blur=18, spread=6, alpha=55):
    x0, y0, x1, y1 = [int(v) for v in box]
    layer = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    ld.rounded_rectangle((x0 - spread, y0 - spread + 8, x1 + spread, y1 + spread + 8), radius=radius + spread,
                         fill=(color[0], color[1], color[2], alpha))
    layer = layer.filter(ImageFilter.GaussianBlur(blur))
    img.paste(Image.alpha_composite(img.convert("RGBA"), layer).convert("RGB"), (0, 0))


def center_text(box, text, font, fill):
    x0, y0, x1, y1 = box
    bb = d.textbbox((0, 0), text, font=font)
    tw, th = bb[2] - bb[0], bb[3] - bb[1]
    d.text((x0 + (x1 - x0 - tw) / 2 - bb[0], y0 + (y1 - y0 - th) / 2 - bb[1] - 1), text, font=font, fill=fill)


def line(canvas, pts, fill, width=4):
    canvas.line(pts, fill=fill, width=width, joint="curve")


def stroke_icon(canvas, cx, cy, kind, color, width=4):
    # 统一在 44×44 的视觉区内画线
    if kind == "heng":
        line(canvas, [(cx - 22, cy), (cx + 22, cy)], color, width)
    elif kind == "shu":
        line(canvas, [(cx, cy - 22), (cx, cy + 22)], color, width)
    elif kind == "pie":
        line(canvas, [(cx + 18, cy - 20), (cx - 18, cy + 20)], color, width)
    elif kind == "dian":
        canvas.ellipse((cx - 7, cy - 7, cx + 7, cy + 7), fill=color)
    elif kind == "zhe":
        line(canvas, [(cx - 20, cy - 14), (cx + 20, cy - 14), (cx + 9, cy + 16)], color, width)
    elif kind == "hengzhe":
        line(canvas, [(cx - 20, cy - 15), (cx + 20, cy - 15), (cx + 20, cy + 16)], color, width)
    elif kind == "shuzhe":
        line(canvas, [(cx - 19, cy - 16), (cx - 19, cy + 15), (cx + 20, cy + 15)], color, width)
    elif kind == "piezhe":
        line(canvas, [(cx + 18, cy - 17), (cx - 10, cy + 14), (cx + 20, cy + 14)], color, width)
    elif kind == "hengpie":
        line(canvas, [(cx - 20, cy - 16), (cx + 20, cy - 16), (cx - 8, cy + 18)], color, width)
    elif kind == "wangou":
        # 横折弯钩：横 → 竖弯 → 钩
        pts = [(cx - 20, cy - 16), (cx + 10, cy - 16), (cx + 10, cy + 7),
               (cx + 1, cy + 16), (cx - 9, cy + 16)]
        line(canvas, pts, color, width)
        line(canvas, [(cx - 9, cy + 16), (cx - 1, cy + 22)], color, width)
    else:
        canvas.ellipse((cx - 8, cy - 8, cx + 8, cy + 8), fill=color)


def panel(x, theme_name):
    t = THEMES[theme_name]
    y0, y1 = 124, 1000
    soft_shadow((x, y0, x + 760, y1), 28, t["shadow"], blur=22, spread=8, alpha=70)
    grad_round((x, y0, x + 760, y1), 28, t["panel"], t["panel"], outline=t["key_border"], width=1)
    # 顶部状态
    d.ellipse((x + 28, y0 + 19, x + 38, y0 + 29), fill=t["accent"])
    d.text((x + 48, y0 + 15), "笔画模式 · 自造字形", font=F_PANEL, fill=t["text"])
    mode = "夜间 · 靛蓝" if theme_name == "dark" else "日间 · 青瓷"
    d.text((x + 760 - 28 - d.textlength(mode, font=F_LABEL), y0 + 17), mode, font=F_LABEL, fill=t["muted"])

    # 输入条
    box = (x + 28, y0 + 58, x + 732, y0 + 134)
    grad_round(box, 18, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    d.text((x + 46, y0 + 74), "笔画码", font=F_LABEL, fill=t["muted"])
    codes = [("一", "heng"), ("丨", "shu"), ("丿", "pie"), ("丶", "dian")]
    cx = x + 110
    for i, (ch, kind) in enumerate(codes):
        # chip
        b = (cx + i * 62, y0 + 66, cx + i * 62 + 52, y0 + 126)
        grad_round(b, 13, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=1)
        center_text(b, ch, ImageFont.truetype(str(FONT_DIR / "msyhbd.ttc"), 25), t["accent_text"])
    # 光标
    d.line([(cx + 4 * 62 + 4, y0 + 69), (cx + 4 * 62 + 4, y0 + 123)], fill=t["accent"], width=2)
    d.text((x + 600, y0 + 76), "4 / 6", font=F_LABEL, fill=t["muted"])

    # 候选栏
    box = (x + 28, y0 + 150, x + 732, y0 + 240)
    grad_round(box, 18, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
    d.text((x + 46, y0 + 168), "候选", font=F_LABEL, fill=t["muted"])
    cand = ["\U000F4EED", "\U000F4EF3", "啊", "阿", "亚"]
    labels = ["a1", "a1", "a1", "a1", "a1"]
    for i, (txt, lab) in enumerate(zip(cand, labels)):
        bx = x + 94 + i * 124
        b = (bx, y0 + 162, bx + 114, y0 + 230)
        if i == 0:
            grad_round(b, 12, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=2)
        else:
            grad_round(b, 12, t["candidate"], t["candidate"], outline=t["candidate_border"], width=1)
        font = F_GLYPH if i < 2 else F_CAND_CN
        bb = d.textbbox((0, 0), txt, font=font)
        tw = bb[2] - bb[0]
        d.text((bx + 57 - tw / 2 - bb[0], y0 + 166), txt, font=font, fill=t["text"])
        d.text((bx + 10, y0 + 206), f"{i + 1}  {lab}", font=F_SMALL, fill=t["muted"])

    # 键盘底
    kb = (x + 28, y0 + 258, x + 732, y0 + 746)
    grad_round(kb, 20, t["base"], t["base"], outline=t["key_border"], width=1)

    # 键位：10 个笔形 + 5 个功能
    row1 = [("heng", "一  横"), ("shu", "丨  竖"), ("pie", "丿  撇"), ("dian", "丶  点捺"), ("zhe", "乙  折")]
    row2 = [("hengzhe", "横折"), ("shuzhe", "竖折"), ("piezhe", "撇折"), ("hengpie", "横撇"), ("wangou", "弯钩")]
    row3 = ["空格", "删", "回车", "符", "26键"]
    kw, kh, gap = 130, 140, 12
    xs = x + 39
    ys = y0 + 274

    for r, items in enumerate([row1, row2]):
        for c, (kind, label) in enumerate(items):
            bx, by = xs + c * (kw + gap), ys + r * (kh + gap)
            b = (bx, by, bx + kw, by + kh)
            soft_shadow(b, 18, t["shadow"], blur=8, spread=2, alpha=38)
            grad_round(b, 18, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
            if r == 0:
                # 基本笔画：大符号
                if kind in ("heng",):
                    d.text((bx + 30, by + 18), "一", font=ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 48), fill=t["text"])
                elif kind in ("shu",):
                    d.text((bx + 37, by + 14), "丨", font=ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 48), fill=t["text"])
                elif kind in ("pie",):
                    d.text((bx + 34, by + 15), "丿", font=ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 48), fill=t["text"])
                elif kind in ("dian",):
                    d.text((bx + 35, by + 12), "丶", font=ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 52), fill=t["text"])
                else:
                    d.text((bx + 31, by + 13), "乙", font=ImageFont.truetype(str(FONT_DIR / "msyh.ttc"), 48), fill=t["text"])
                d.text((bx + 15, by + 108), label, font=F_LABEL, fill=t["muted"])
            else:
                stroke_icon(d, bx + kw / 2, by + 52, kind, t["accent"], width=4)
                bb = d.textbbox((0, 0), label, font=F_KEY)
                d.text((bx + kw / 2 - (bb[2] - bb[0]) / 2 - bb[0], by + 102), label, font=F_KEY, fill=t["text"])

    # 功能键
    for c, label in enumerate(row3):
        bx, by = xs + c * (kw + gap), ys + 2 * (kh + gap)
        b = (bx, by, bx + kw, by + kh)
        soft_shadow(b, 18, t["shadow"], blur=8, spread=2, alpha=42)
        if c == 4:
            grad_round(b, 18, t["accent_soft"], t["accent_soft"], outline=t["accent"], width=2)
            center_text(b, "26 键", F_FUNC, t["accent_text"])
            d.text((bx + 44, by + 94), "备用", font=F_SMALL, fill=t["accent_text"])
        elif c == 1:
            grad_round(b, 18, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
            center_text((bx, by + 20, bx + kw, by + 106), "删", F_FUNC, t["text"])
            d.text((bx + 49, by + 108), "退格", font=F_LABEL, fill=t["muted"])
        elif c == 2:
            grad_round(b, 18, t["accent"], t["accent"], outline=None, width=1)
            center_text(b, "回车", F_FUNC, (255, 255, 255))
        else:
            grad_round(b, 18, t["key_top"], t["key_bottom"], outline=t["key_border"], width=1)
            center_text(b, label, F_FUNC, t["text"])

    # 底部提示
    d.text((x + 40, y0 + 770), "按笔画逐步缩小候选；同码字在候选栏里选。", font=F_LABEL, fill=t["muted"])
    d.text((x + 40, y0 + 800), "26 键随时可切回，不丢原来的用法。", font=F_LABEL, fill=t["muted"])


panel(60, "dark")
panel(900, "light")

# 页面底部说明
d.text((60, 1022), "效果图：只展示布局与按键层级，正式版以实际点按后的候选、震动和切换逻辑为准。",
       font=F_SMALL, fill=(94, 101, 115))

OUT.parent.mkdir(parents=True, exist_ok=True)
img.save(OUT, optimize=True)
print(OUT)
print(img.size, OUT.stat().st_size)
