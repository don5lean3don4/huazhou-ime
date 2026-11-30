# -*- coding: utf-8 -*-
"""核对 v9.13 APK：版本、资源、字体哈希、字体名"""
import zipfile, hashlib, os, io
from fontTools.ttLib import TTFont

APK = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\build\huazhou-ime-v9.13.apk"
NEW = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\assets\hzfont.ttf"

z = zipfile.ZipFile(APK)
names = z.namelist()
print("APK", os.path.basename(APK), os.path.getsize(APK), "B, entries", len(names))

data = z.read("assets/hzfont.ttf")
print("包内 hzfont.ttf %d B sha256=%s" % (len(data), hashlib.sha256(data).hexdigest()))
src = open(NEW, "rb").read()
print("源码字体 %d B sha256=%s" % (len(src), hashlib.sha256(src).hexdigest()))
print("一致:", hashlib.sha256(data).hexdigest() == hashlib.sha256(src).hexdigest())

tmp = os.path.join(os.environ["TEMP"], "_apkfont.ttf")
open(tmp, "wb").write(data)
f = TTFont(tmp)
cm = {}
for t in f["cmap"].tables:
    if t.isUnicode():
        cm.update(t.cmap)
print("包内字体 family=%s full=%s version=%s cmap=%d numGlyphs=%d"
      % (f["name"].getDebugName(1), f["name"].getDebugName(4),
         f["name"].getDebugName(5), len(cm), f["maxp"].numGlyphs))

for asset in ("dict.tsv", "corpus.tsv", "bigram.tsv", "hanzi_rank.tsv", "words.tsv", "letters.tsv", "letter_index.tsv"):
    d = z.read("assets/" + asset)
    print("%-14s %8d B  lines=%d" % (asset, len(d), d.count(b"\n")))

print("dex:", [(n, z.getinfo(n).file_size) for n in names if n.endswith(".dex")])
print("manifest:", z.read("AndroidManifest.xml")[:16].hex())
z.close()
os.remove(tmp)
