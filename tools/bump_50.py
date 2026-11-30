# -*- coding: utf-8 -*-
"""v5：版本号与输出名。"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent

m = ROOT / "AndroidManifest.xml"
t = m.read_text(encoding="utf-8")
t = t.replace('android:versionCode="5"', 'android:versionCode="6"')
t = t.replace('android:versionName="4.0"', 'android:versionName="5.0"')
m.write_text(t, encoding="utf-8")

b = ROOT / "build.ps1"
s = b.read_text(encoding="utf-8")
s = s.replace("'--version-code', '5', '--version-name', '4.0'", "'--version-code', '6', '--version-name', '5.0'")
s = s.replace("huazhou-ime-v4.0.apk", "huazhou-ime-v5.0.apk")
b.write_text(s, encoding="utf-8")
print("v5.0 / versionCode 6")
