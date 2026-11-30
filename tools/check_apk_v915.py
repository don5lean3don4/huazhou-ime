# -*- coding: utf-8 -*-
"""核对 v9.15 APK：版本、字体版本、字库行数、pak1/pat1 汉字、从容不迫"""
import zipfile, hashlib, os
from fontTools.ttLib import TTFont

APK = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\build\huazhou-ime-v9.15.apk"
TMP = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\tmp\_apkfont915.ttf"

z = zipfile.ZipFile(APK)
print("APK", os.path.basename(APK), os.path.getsize(APK), "B entries", len(z.namelist()))

data = z.read("assets/hzfont.ttf")
print("包内字体 %d B sha256=%s" % (len(data), hashlib.sha256(data).hexdigest()))
open(TMP, "wb").write(data)
f = TTFont(TMP)
cm = {}
for t in f["cmap"].tables:
    if t.isUnicode():
        cm.update(t.cmap)
print("字体 family=%s version=%s cmap=%d numGlyphs=%d"
      % (f["name"].getDebugName(1), f["name"].getDebugName(5), len(cm), f["maxp"].numGlyphs))
os.remove(TMP)

for asset in ("dict.tsv", "corpus.tsv", "bigram.tsv", "hanzi_rank.tsv", "words.tsv", "letters.tsv", "letter_index.tsv"):
    d = z.read("assets/" + asset).decode("utf-8")
    print("%-16s lines=%d" % (asset, d.count("\n")))

dict_txt = z.read("assets/dict.tsv").decode("utf-8")
rank_txt = z.read("assets/hanzi_rank.tsv").decode("utf-8")
for syl in ("pak1", "pat1", "no4"):
    row = [l for l in dict_txt.splitlines() if l.split("\t")[0] == syl][0]
    rk = [l for l in rank_txt.splitlines() if l.split("\t")[0] == syl]
    print("dict %-4s 汉字=%s" % (syl, row.split("\t")[2]))
    if rk:
        print("rank %-4s 顺序=%s" % (syl, rk[0].split("\t")[1]))

corpus = z.read("assets/corpus.tsv").decode("utf-8")
words = z.read("assets/words.tsv").decode("utf-8")
for target in ("从容不迫", "强迫", "压迫", "魄力", "停泊", "琥珀", "糟粕"):
    c = [l for l in corpus.splitlines() if len(l.split("\t")) >= 4 and l.split("\t")[3] == target]
    w = [l for l in words.splitlines() if len(l.split("\t")) >= 3 and l.split("\t")[2] == target]
    print("%-8s corpus=%s words=%s" % (target, (c[0].replace("\t", " | ") if c else "—"),
                                       (w[0].replace("\t", " | ") if w else "—")))
z.close()
