# -*- coding: utf-8 -*-
"""v4：版本号与输出名。"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent

m = ROOT / "AndroidManifest.xml"
t = m.read_text(encoding="utf-8")
t = t.replace('android:versionCode="4"', 'android:versionCode="5"')
t = t.replace('android:versionName="3.1"', 'android:versionName="4.0"')
m.write_text(t, encoding="utf-8")

b = ROOT / "build.ps1"
s = b.read_text(encoding="utf-8")
s = s.replace("'--version-code', '4', '--version-name', '3.1'", "'--version-code', '5', '--version-name', '4.0'")
s = s.replace("huazhou-ime-v3.1.apk", "huazhou-ime-v4.0.apk")
b.write_text(s, encoding="utf-8")

v = ROOT / "src" / "com" / "huazhou" / "ime" / "ImeView.java"
u = v.read_text(encoding="utf-8").replace("px(160)", "px(164)")
v.write_text(u, encoding="utf-8")
print("v4.0 / versionCode 5, 符号页滚动区 164dp")
