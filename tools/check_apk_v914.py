# -*- coding: utf-8 -*-
"""核对 v9.14 APK：版本、字体、字库行数、ci 行候选"""
import zipfile, hashlib, os, io
from fontTools.ttLib import TTFont

APK = r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\hz-ime11\build\huazhou-ime-v9.14.apk"

z = zipfile.ZipFile(APK)
print("APK", os.path.basename(APK), os.path.getsize(APK), "B entries", len(z.namelist()))

data = z.read("assets/hzfont.ttf")
print("包内字体 %d B sha256=%s" % (len(data), hashlib.sha256(data).hexdigest()))
tmp = os.path.join(r"C:\Users\ASUS\Documents\deepseek-harness\default-workspace\tmp", "_apkfont914.ttf")
open(tmp, "wb").write(data)
f = TTFont(tmp)
cm = {}
for t in f["cmap"].tables:
    if t.isUnicode():
        cm.update(t.cmap)
print("字体 family=%s version=%s cmap=%d numGlyphs=%d"
      % (f["name"].getDebugName(1), f["name"].getDebugName(5), len(cm), f["maxp"].numGlyphs))
os.remove(tmp)

for asset in ("dict.tsv", "corpus.tsv", "bigram.tsv", "hanzi_rank.tsv", "words.tsv", "letters.tsv", "letter_index.tsv"):
    d = z.read("assets/" + asset).decode("utf-8")
    print("%-16s lines=%d" % (asset, d.count("\n")))

dict_txt = z.read("assets/dict.tsv").decode("utf-8")
rank_txt = z.read("assets/hanzi_rank.tsv").decode("utf-8")
for syl in ("ci1", "ci2", "ci3", "ci5"):
    row = [l for l in dict_txt.splitlines() if l.split("\t")[0] == syl][0]
    rk = [l for l in rank_txt.splitlines() if l.split("\t")[0] == syl][0]
    print("dict %-4s 汉字=%s" % (syl, row.split("\t")[2]))
    print("rank %-4s 顺序=%s" % (syl, rk.split("\t")[1]))

# 语料里带新字的词
new_chars = "处除杵橱滁"
corpus = z.read("assets/corpus.tsv").decode("utf-8")
hits = [l.split("\t")[3] for l in corpus.splitlines() if len(l.split("\t")) >= 4 and any(c in l.split("\t")[3] for c in new_chars)]
print("语料含新字的词 %d 条，示例 %s" % (len(hits), hits[:8]))
z.close()
