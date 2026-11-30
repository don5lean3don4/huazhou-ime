# -*- coding: utf-8 -*-
"""把 v2 的工程版本号改成 v3。"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent

m = ROOT / "AndroidManifest.xml"
t = m.read_text(encoding="utf-8")
t = t.replace('android:versionCode="2"', 'android:versionCode="3"')
t = t.replace('android:versionName="2.0"', 'android:versionName="3.0"')
m.write_text(t, encoding="utf-8")
print([l.strip() for l in t.splitlines() if "version" in l])

b = ROOT / "build.ps1"
s = b.read_text(encoding="utf-8")
s = s.replace("'--version-code', '2', '--version-name', '2.0'", "'--version-code', '3', '--version-name', '3.0'")
s = s.replace("huazhou-ime-v2.0.apk", "huazhou-ime-v3.0.apk")
b.write_text(s, encoding="utf-8")
print([l.strip() for l in s.splitlines() if "version-code" in l or "v3.0" in l])
