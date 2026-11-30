# -*- coding: utf-8 -*-
"""微调预览脚本：键盘图输出 v3，图标预览补上浅底和小尺寸效果。"""
import pathlib
import re

ROOT = pathlib.Path(__file__).resolve().parent.parent

kp = ROOT / "tools" / "make_preview.py"
s = kp.read_text(encoding="utf-8").replace('preview-v2.png', 'preview-v3.png')
kp.write_text(s, encoding="utf-8")
print("keyboard preview -> preview-v3.png")

ip = ROOT / "tools" / "make_icon.py"
t = ip.read_text(encoding="utf-8")
old = t[t.index("# 预览：大图 + 圆形遮罩效果"):]
new = '''# 预览：大图 + 圆形遮罩 + 48px 小图（浅色底）
bg = Image.new("RGBA", (384, 384), (255, 255, 255, 255))
bg.alpha_composite(draw_glyph(384, 0.72, bg=BLUE))
legacy = bg.convert("RGB")

mask = Image.new("L", (384, 384), 0)
ImageDraw.Draw(mask).ellipse([0, 0, 383, 383], fill=255)
circle = Image.new("RGBA", (384, 384), (255, 255, 255, 255))
circle.alpha_composite(draw_glyph(384, 0.72, bg=BLUE).crop((0, 0, 384, 384)))
circle.putalpha(mask)

preview = Image.new("RGB", (384 * 2 + 220, 460), (246, 247, 249))
preview.paste(legacy, (20, 20))
preview.paste(circle.convert("RGB"), (384 + 40, 20), circle)
small = legacy.resize((48, 48), Image.LANCZOS)
preview.paste(small, (384 * 2 + 80, 40))
small2 = legacy.resize((96, 96), Image.LANCZOS)
preview.paste(small2, (384 * 2 + 80, 110))
d = ImageDraw.Draw(preview)
f = ImageFont.truetype(r"C:\\Windows\\Fonts\\msyh.ttc", 20)
f2 = ImageFont.truetype(r"C:\\Windows\\Fonts\\msyh.ttc", 14)
d.text((20, 420), "传统图标（方形圆角）", font=f, fill=(90, 98, 108))
d.text((384 + 40, 420), "自适应图标（圆形遮罩）", font=f, fill=(90, 98, 108))
d.text((384 * 2 + 76, 220), "48px", font=f2, fill=(120, 128, 138))
d.text((384 * 2 + 76, 74), "96px", font=f2, fill=(120, 128, 138))
preview.save(ROOT / "preview-icon.png")
print("saved preview-icon.png")
'''
ip.write_text(t.replace(old, new), encoding="utf-8")
print("icon preview updated")
