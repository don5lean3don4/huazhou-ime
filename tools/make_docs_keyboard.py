# -*- coding: utf-8 -*-
"""生成 docs/keyboard.png：v9.15 键盘示意图（浅色主题，键帽用 hzfont，候选取真实字库）"""
import io
import os
from PIL import Image, ImageDraw, ImageFont

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
FONT_HZ = os.path.join(ROOT, "assets", "hzfont.ttf")
DICT = os.path.join(ROOT, "assets", "dict.tsv")
LETTERS = os.path.join(ROOT, "assets", "letters.tsv")
OUT = os.path.join(ROOT, "docs", "keyboard.png")

MSYH = "C:/Windows/Fonts/msyh.ttc"
MSYHB = "C:/Windows/Fonts/msyhbd.ttc"
MONO = "C:/Windows/Fonts/consola.ttf"

BG = (238, 240, 243)
WHITE = (255, 255, 255)
INK = (28, 31, 35)
GRAY = (122, 130, 144)
LIGHT = (198, 215, 240)
FUNC = (203, 211, 222)
PANEL = (232, 235, 240)

W = 1080
PAD = 24
INNER = W - 2 * PAD


def rrect(d, box, r, fill, outline=None, width=1):
    d.rounded_rectangle(box, radius=r, fill=fill, outline=outline, width=width)


def main():
    dict_rows = {}
    for line in io.open(DICT, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if len(p) >= 2:
            dict_rows[p[0]] = p[1:]

    single = {}
    for line in io.open(LETTERS, encoding="utf-8"):
        p = line.rstrip("\n").split("\t")
        if len(p) >= 2 and len(p[0]) == 1:
            single[p[0]] = p[1][0]

    compose_h = 132
    cand_h = 168
    key_h = 104
    gap = 9
    row_gap = 10
    TOP = PAD + 56
    rows = [
        (["1", "2", "3", "4", "5", "6"], "tone"),
        (list("qwertyuiop"), "letter"),
        (list("asdfghjkl"), "letter"),
        (list("zxcvbnm") + ["删"], "letter"),
        (["符", "英", "，", "空格", "。", "回车", "收"], "func"),
    ]
    kb_top = TOP + compose_h + 16 + cand_h + 18
    kb_h = len(rows) * key_h + (len(rows) - 1) * row_gap + 2 * 12
    H = kb_top + kb_h + 56

    img = Image.new("RGB", (W, H), BG)
    d = ImageDraw.Draw(img)

    f_title = ImageFont.truetype(MSYHB, 30)
    f_sub = ImageFont.truetype(MSYH, 22)
    f_small = ImageFont.truetype(MSYH, 20)
    f_comp = ImageFont.truetype(MONO, 62)
    f_lat = ImageFont.truetype(MONO, 19)
    f_lat_s = ImageFont.truetype(MONO, 18)
    f_glyph_c = ImageFont.truetype(FONT_HZ, 74)
    f_glyph_k = ImageFont.truetype(FONT_HZ, 46)
    f_key = ImageFont.truetype(MSYH, 30)
    f_key_s = ImageFont.truetype(MSYH, 22)
    f_tone = ImageFont.truetype(MONO, 44)

    d.text((PAD + 8, PAD - 2), "化州文输入法 v9.15", font=f_title, fill=INK)
    tw = d.textlength("化州文输入法 v9.15", font=f_title)
    d.text((PAD + 8 + tw + 16, PAD + 8), "26 键 + 声调行", font=f_sub, fill=GRAY)

    # 输入栏
    y = TOP
    rrect(d, (PAD, y, W - PAD, y + compose_h), 26, WHITE, (216, 220, 227), 2)
    d.text((PAD + 34, y + 26), "ba", font=f_comp, fill=INK)
    cw = d.textlength("ba", font=f_comp)
    caret_x = PAD + 34 + cw + 6
    d.line([(caret_x, y + 34), (caret_x, y + 34 + 60)], fill=(70, 130, 220), width=4)
    hint = "拼音 + 声调"
    hw = d.textlength(hint, font=f_sub)
    d.text((W - PAD - 34 - hw, y + compose_h / 2 - 16), hint, font=f_sub, fill=GRAY)

    # 候选栏
    y += compose_h + 16
    syls = ["ba%d" % i for i in range(1, 7)]
    cell_gap = 8
    cell_w = (INNER - 5 * cell_gap) / 6
    for i, syl in enumerate(syls):
        x0 = PAD + i * (cell_w + cell_gap)
        rrect(d, (x0, y, x0 + cell_w, y + cand_h), 20, WHITE, (223, 227, 233), 2)
        row = dict_rows.get(syl)
        glyph = row[0][0] if row else ""
        hanzi = row[1] if row and len(row) > 1 else ""
        gw = d.textlength(glyph, font=f_glyph_c)
        d.text((x0 + cell_w / 2 - gw / 2, y + 16), glyph, font=f_glyph_c, fill=INK)
        lw = d.textlength(syl, font=f_lat)
        d.text((x0 + cell_w / 2 - lw / 2, y + 104), syl, font=f_lat, fill=(94, 128, 180))
        label = hanzi[:3] if hanzi else "—"
        zw = d.textlength(label, font=f_small)
        d.text((x0 + cell_w / 2 - zw / 2, y + 130), label, font=f_small, fill=GRAY)

    # 键盘面板
    rrect(d, (PAD, kb_top, W - PAD, kb_top + kb_h), 30, PANEL)

    ky = kb_top + 12
    for keys, kind in rows:
        if kind == "func":
            weights = [1.0, 1.0, 0.85, 3.1, 0.85, 1.25, 1.0]
            total = sum(weights)
            unit = (INNER - 24 - gap * (len(keys) - 1)) / total
            widths = [unit * w for w in weights]
        else:
            widths = [(INNER - 24 - gap * (len(keys) - 1)) / len(keys)] * len(keys)
        x = PAD + 12
        for k, kw in zip(keys, widths):
            if kind == "tone":
                fill, outline = LIGHT, None
            elif kind == "func":
                fill, outline = FUNC, None
            else:
                fill, outline = WHITE, (222, 226, 232)
            is_space = (k == "空格")
            if is_space:
                fill = WHITE
            if k == "删":
                fill, outline = FUNC, None
            rrect(d, (x, ky, x + kw, ky + key_h), 16, fill, outline, 1)
            if k == "删":
                lw = d.textlength(k, font=f_key_s)
                d.text((x + kw / 2 - lw / 2, ky + key_h / 2 - 12), k, font=f_key_s, fill=INK)
            elif kind == "letter" and k in single:
                g = single[k]
                gw = d.textlength(g, font=f_glyph_k)
                d.text((x + kw / 2 - gw / 2, ky + 16), g, font=f_glyph_k, fill=INK)
                lw = d.textlength(k, font=f_lat_s)
                d.text((x + kw / 2 - lw / 2, ky + 72), k, font=f_lat_s, fill=GRAY)
            elif kind == "letter":
                lw = d.textlength(k, font=ImageFont.truetype(MONO, 34))
                d.text((x + kw / 2 - lw / 2, ky + 30), k, font=ImageFont.truetype(MONO, 34), fill=INK)
            elif kind == "tone":
                lw = d.textlength(k, font=f_tone)
                d.text((x + kw / 2 - lw / 2, ky + 26), k, font=f_tone, fill=(38, 62, 96))
            else:
                fk = f_key_s if k in ("回车", "收") else f_key
                lw = d.textlength(k, font=fk)
                d.text((x + kw / 2 - lw / 2, ky + key_h / 2 - (16 if fk is f_key else 12)), k, font=fk, fill=(60, 68, 80) if is_space else INK)
            x += kw + gap
        ky += key_h + row_gap

    note = "敲 ba 先列出 ba1–ba6 六个调的字形，按 1–6 收窄；字形下方标常用汉字"
    nw = d.textlength(note, font=f_small)
    d.text((W / 2 - nw / 2, kb_top + kb_h + 16), note, font=f_small, fill=(140, 146, 156))

    os.makedirs(os.path.dirname(OUT), exist_ok=True)
    img.save(OUT)
    print("saved", OUT, img.size, os.path.getsize(OUT))


if __name__ == "__main__":
    main()
