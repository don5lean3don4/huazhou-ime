# -*- coding: utf-8 -*-
"""v3.1：字体里入 in5 字形修正，版本号 +1。"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent

m = ROOT / "AndroidManifest.xml"
t = m.read_text(encoding="utf-8")
t = t.replace('android:versionCode="3"', 'android:versionCode="4"')
t = t.replace('android:versionName="3.0"', 'android:versionName="3.1"')
m.write_text(t, encoding="utf-8")

b = ROOT / "build.ps1"
s = b.read_text(encoding="utf-8")
s = s.replace("'--version-code', '3', '--version-name', '3.0'", "'--version-code', '4', '--version-name', '3.1'")
s = s.replace("huazhou-ime-v3.0.apk", "huazhou-ime-v3.1.apk")
b.write_text(s, encoding="utf-8")
print("version -> 3.1 / 4")

# 把修过的字体装回 assets，并单独留一份给 FontCreator 用
src = ROOT / "tools" / "hzfont-in5.ttf"
(ROOT / "assets" / "hzfont.ttf").write_bytes(src.read_bytes())
(ROOT / "4444-Regular-in5.ttf").write_bytes(src.read_bytes())
print("font installed:", (ROOT / "assets" / "hzfont.ttf").stat().st_size)
