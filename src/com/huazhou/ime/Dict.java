package com.huazhou.ime;

import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 化州文字典：音节(带调) -> 字形 / 汉字 / 释义，另有整词。
 *
 * dict.tsv   每行：音节 \t 字形(可多个) \t 汉字 \t 释义
 * words.tsv  每行：首音节 \t 读音 \t 整词字形
 *
 * 候选顺序：词 → 字形 → 汉字 → 释义；每一组内部按"记忆次数"降序，
 * 选得多的排前面（次数相同就保持字典顺序）。
 *
 * 化州文在 Unicode 补充私用区 A（U+F4930 起），取字形必须按 code point 切分。
 */
public class Dict {

    public static final int KIND_GLYPH = 0;
    public static final int KIND_WORD = 1;
    public static final int KIND_HANZI = 2;
    public static final int KIND_GLOSS = 3;
    /** 上屏后的联想词（上下文词频预测）。 */
    public static final int KIND_PREDICT = 4;
    /** 整句候选（多个音节一次解出来的一整句）。 */
    public static final int KIND_SENTENCE = 5;
    /** 用户自造词。 */
    public static final int KIND_USERWORD = 6;
    /** 「存词」按钮：把刚连着打出来的几个字收成自造词。 */
    public static final int KIND_SAVE = 7;
    /** 上屏后的汉字联想（按汉字二元词频预测下一个字）。 */
    public static final int KIND_HANZI_PREDICT = 8;
    /** 上屏汉字后，按首字给出的常用中文词组（显示实际汉字，不是化州文）。 */
    public static final int KIND_HANZI_WORD_PREDICT = 9;
    /** 字典没有该音节，但能由声母字形 + 韵母字形拼出来时的兜底候选。 */
    public static final int KIND_COMPOSE = 10;

    public static final class Item {
        public final String syllable;
        public final String glyph;
        public final int variant;
        public final int kind;
        /** 记忆用的键，null 表示不记忆（比如释义）。 */
        public final String key;
        /** 记忆次数，越大越靠前。 */
        public final int score;
        /** 是否显示 ★（记忆里选过的才显示，上下文加分不显示）。 */
        public final boolean star;

        Item(String syllable, String glyph, int variant, int kind, String key, int score) {
            this(syllable, glyph, variant, kind, key, score, score > 0);
        }

        Item(String syllable, String glyph, int variant, int kind, String key, int score, boolean star) {
            this.syllable = syllable;
            this.glyph = glyph;
            this.variant = variant;
            this.kind = kind;
            this.key = key;
            this.score = score;
            this.star = star;
        }

        public boolean isWord() {
            return kind == KIND_WORD;
        }

        @Override
        public String toString() {
            return syllable + "=" + glyph;
        }
    }

    /** 字母表条目：声母 / 韵母。 */
    public static final class Letter {
        public final String roman;
        public final String glyph;

        Letter(String roman, String glyph) {
            this.roman = roman;
            this.glyph = glyph;
        }
    }

    /** 词语：由多个音节字形组成。 */
    public static final class Word {
        public final String first;
        public final String pron;
        public final String glyphs;
        /** 原始中文词；语料里有，部分精选词没有，可能为 null。 */
        public final String chinese;
        /** 词频权重：精选词 40 起，常用语料词按词频给分。 */
        public final int weight;
        /** true = 词库里本来就有的化州词，false = 网上语料补进来的常用词。 */
        public final boolean curated;

        Word(String first, String pron, String glyphs) {
            this(first, pron, glyphs, null, 40, true);
        }

        Word(String first, String pron, String glyphs, int weight, boolean curated) {
            this(first, pron, glyphs, null, weight, curated);
        }

        Word(String first, String pron, String glyphs, String chinese, int weight, boolean curated) {
            this.first = first;
            this.pron = pron;
            this.glyphs = glyphs;
            this.chinese = chinese;
            this.weight = weight;
            this.curated = curated;
        }
    }

    private final String[] syllables;
    private final String[] glyphs;
    private final String[] hanzi;
    private final String[] gloss;
    private final java.util.HashSet<String> syllableSet = new java.util.HashSet<>();
    private final java.util.HashMap<String, java.util.List<Word>> pronMap = new java.util.HashMap<>();
    private final java.util.HashMap<String, String> glyphSyllable = new java.util.HashMap<>();
    private final List<Letter> initials = new ArrayList<>();
    private final List<Letter> finals = new ArrayList<>();
    private final List<Word> words = new ArrayList<>();
    private final java.util.HashMap<String, java.util.List<Word>> wordIndex = new java.util.HashMap<>();
    /** 中文词组索引：首汉字 -> 以它开头的词，用于汉字上屏后的词组联想。 */
    private final java.util.HashMap<String, java.util.List<Word>> hanziWordIndex = new java.util.HashMap<>();
    private final java.util.HashMap<String, Integer> baselineBigram = new java.util.HashMap<>();
    private final java.util.HashMap<String, java.util.List<String>> baselineFollowers = new java.util.HashMap<>();
    /** 汉字二元：上一个汉字 -> 下一个汉字，用于汉字候选的上下文重排。 */
    private final java.util.HashMap<String, Integer> hanziBigram = new java.util.HashMap<>();
    private final java.util.HashMap<String, java.util.List<String>> hanziFollowerIndex = new java.util.HashMap<>();
    private final Memory memory;

    public Dict(InputStream dictIn, InputStream lettersIn, InputStream wordsIn, Memory memory) {
        this(dictIn, lettersIn, wordsIn, null, null, null, memory);
    }

    public Dict(InputStream dictIn, InputStream lettersIn, InputStream wordsIn,
                InputStream corpusIn, InputStream bigramIn, Memory memory) {
        this(dictIn, lettersIn, wordsIn, corpusIn, bigramIn, null, memory);
    }

    public Dict(InputStream dictIn, InputStream lettersIn, InputStream wordsIn,
                InputStream corpusIn, InputStream bigramIn, InputStream hanziRankIn, Memory memory) {
        this.memory = memory;
        List<String> a = new ArrayList<>();
        List<String> b = new ArrayList<>();
        List<String> c = new ArrayList<>();
        List<String> d = new ArrayList<>();
        try {
            readLines(dictIn, line -> {
                String[] p = line.split("\t", -1);
                if (p.length >= 2 && !p[0].isEmpty()) {
                    a.add(p[0]);
                    b.add(p[1]);
                    c.add(p.length >= 3 ? p[2] : "");
                    d.add(p.length >= 4 ? p[3] : "");
                }
            });
        } catch (Exception ignored) {
        }
        // 查询靠二分查找，字典文件必须按音节升序。手改过字典（追加、插行）顺序容易乱，
        // 这里统一按音节重排，保证 indexOfSyllable / listGlyph 永远查得到。
        final List<String> key = a;
        int n0 = a.size();
        Integer[] order = new Integer[n0];
        for (int i = 0; i < n0; i++) order[i] = i;
        java.util.Arrays.sort(order, new java.util.Comparator<Integer>() {
            @Override
            public int compare(Integer x, Integer y) {
                return key.get(x).compareTo(key.get(y));
            }
        });
        String[] sSyl = new String[n0], sGly = new String[n0], sHz = new String[n0], sGl = new String[n0];
        for (int i = 0; i < n0; i++) {
            int k = order[i];
            sSyl[i] = a.get(k);
            sGly[i] = b.get(k);
            sHz[i] = c.get(k);
            sGl[i] = d.get(k);
        }
        syllables = sSyl;
        glyphs = sGly;
        hanzi = sHz;
        gloss = sGl;

        for (int i = 0; i < syllables.length; i++) {
            syllableSet.add(syllables[i]);
            String g = glyphs[i];
            for (int k = 0; k < g.length(); ) {
                int cp = g.codePointAt(k);
                String ch = new String(Character.toChars(cp));
                if (!glyphSyllable.containsKey(ch)) glyphSyllable.put(ch, syllables[i]);
                k += Character.charCount(cp);
            }
        }

        // 汉字按语料频次重排：hanzi_rank.tsv 每行 音节 \t 汉字
        try {
            readLines(hanziRankIn, line -> {
                String[] p = line.split("\t", -1);
                if (p.length >= 2) {
                    int idx = indexOfSyllable(p[0]);
                    if (idx >= 0) hanzi[idx] = p[1];
                }
            });
        } catch (Exception ignored) {
        }

        try {
            readLines(lettersIn, line -> {
                String[] p = line.split("\t");
                if (p.length >= 3) {
                    if ("I".equals(p[0])) initials.add(new Letter(p[1], p[2]));
                    else finals.add(new Letter(p[1], p[2]));
                }
            });
        } catch (Exception ignored) {
        }

        try {
            readLines(wordsIn, line -> {
                String[] p = line.split("\t");
                if (p.length >= 3) {
                    String chinese = p.length >= 4 && !p[3].isEmpty() ? p[3] : null;
                    Word w = new Word(p[0], p[1], p[2], chinese, 40, true);
                    words.add(w);
                    putPron(p[1], w);
                    putPron(p[1].replace("-", ""), w);
                }
            });
        } catch (Exception ignored) {
        }

        // 网上语料补进来的常用词：pron \t glyphs \t weight
        try {
            readLines(corpusIn, line -> {
                String[] p = line.split("\t");
                if (p.length >= 3) {
                    int weight = 20;
                    try {
                        weight = Integer.parseInt(p[2]);
                    } catch (Exception ignored) {
                    }
                    String pron = p[0];
                    int dash = pron.indexOf('-');
                    String first = dash > 0 ? pron.substring(0, dash) : pron;
                    String chinese = p.length >= 4 && !p[3].isEmpty() ? p[3] : null;
                    Word w = new Word(first, pron, p[1], chinese, weight, false);
                    words.add(w);
                    putPron(pron, w);
                    putPron(pron.replace("-", ""), w);
                }
            });
        } catch (Exception ignored) {
        }

        // 按首音节建索引，候选栏按词频权重排；同时按首汉字建一份中文词组索引
        for (Word w : words) {
            java.util.List<Word> bucket = wordIndex.get(w.first);
            if (bucket == null) {
                bucket = new java.util.ArrayList<>();
                wordIndex.put(w.first, bucket);
            }
            bucket.add(w);

            String hz = w.chinese == null ? null : firstHanziOf(w.chinese);
            if (hz != null && !hz.isEmpty()) {
                java.util.List<Word> hzBucket = hanziWordIndex.get(hz);
                if (hzBucket == null) {
                    hzBucket = new java.util.ArrayList<>();
                    hanziWordIndex.put(hz, hzBucket);
                }
                hzBucket.add(w);
            }
        }
        for (java.util.List<Word> bucket : wordIndex.values()) sortWords(bucket);
        for (java.util.List<Word> bucket : hanziWordIndex.values()) sortWords(bucket);

        // 上下文二元词频：prev \t cur \t count
        try {
            readLines(bigramIn, line -> {
                String[] p = line.split("\t");
                if (p.length >= 3) {
                    int n;
                    try {
                        n = Integer.parseInt(p[2]);
                    } catch (Exception ignored) {
                        return;
                    }
                    if (p.length >= 4 && "H".equals(p[3])) {
                        hanziBigram.put(p[0] + "|" + p[1], n);
                    } else {
                        baselineBigram.put(p[0] + "|" + p[1], n);
                    }
                }
            });
        } catch (Exception ignored) {
        }
        buildFollowerIndex();
        buildHanziFollowerIndex();
    }

    /** 预先把每个词后面最常见的 8 个词挑出来，联想时不用扫全表。 */
    private void buildFollowerIndex() {
        java.util.HashMap<String, java.util.HashMap<String, Integer>> tmp = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, Integer> e : baselineBigram.entrySet()) {
            String key = e.getKey();
            int bar = key.indexOf('|');
            if (bar <= 0) continue;
            String prev = key.substring(0, bar);
            String cur = key.substring(bar + 1);
            java.util.HashMap<String, Integer> m = tmp.get(prev);
            if (m == null) {
                m = new java.util.HashMap<>();
                tmp.put(prev, m);
            }
            m.put(cur, e.getValue());
        }
        for (java.util.Map.Entry<String, java.util.HashMap<String, Integer>> e : tmp.entrySet()) {
            java.util.List<java.util.Map.Entry<String, Integer>> list = new java.util.ArrayList<>(e.getValue().entrySet());
            java.util.Collections.sort(list, new java.util.Comparator<java.util.Map.Entry<String, Integer>>() {
                @Override
                public int compare(java.util.Map.Entry<String, Integer> a, java.util.Map.Entry<String, Integer> b) {
                    return b.getValue() - a.getValue();
                }
            });
            java.util.List<String> top = new java.util.ArrayList<>();
            for (int i = 0; i < list.size() && i < 12; i++) top.add(list.get(i).getKey());
            baselineFollowers.put(e.getKey(), top);
        }
    }

    public int baselineBigram(String prev, String cur) {
        if (prev == null || cur == null) return 0;
        Integer v = baselineBigram.get(prev + "|" + cur);
        return v == null ? 0 : v;
    }

    public java.util.List<String> baselineFollowers(String prev) {
        if (prev == null) return java.util.Collections.emptyList();
        java.util.List<String> list = baselineFollowers.get(prev);
        return list == null ? java.util.Collections.<String>emptyList() : list;
    }

    /** 汉字接续索引：每个汉字后面最常见的 8 个汉字。 */
    private void buildHanziFollowerIndex() {
        java.util.HashMap<String, java.util.HashMap<String, Integer>> tmp = new java.util.HashMap<>();
        for (java.util.Map.Entry<String, Integer> e : hanziBigram.entrySet()) {
            String key = e.getKey();
            int bar = key.indexOf('|');
            if (bar <= 0) continue;
            String prev = key.substring(0, bar);
            String cur = key.substring(bar + 1);
            java.util.HashMap<String, Integer> m = tmp.get(prev);
            if (m == null) {
                m = new java.util.HashMap<>();
                tmp.put(prev, m);
            }
            m.put(cur, e.getValue());
        }
        for (java.util.Map.Entry<String, java.util.HashMap<String, Integer>> e : tmp.entrySet()) {
            java.util.List<java.util.Map.Entry<String, Integer>> list = new java.util.ArrayList<>(e.getValue().entrySet());
            java.util.Collections.sort(list, new java.util.Comparator<java.util.Map.Entry<String, Integer>>() {
                @Override
                public int compare(java.util.Map.Entry<String, Integer> a, java.util.Map.Entry<String, Integer> b) {
                    return b.getValue() - a.getValue();
                }
            });
            java.util.List<String> top = new java.util.ArrayList<>();
            for (int i = 0; i < list.size() && i < 8; i++) top.add(list.get(i).getKey());
            hanziFollowerIndex.put(e.getKey(), top);
        }
    }

    public int hanziBigram(String prev, String cur) {
        if (prev == null || cur == null) return 0;
        Integer v = hanziBigram.get(prev + "|" + cur);
        return v == null ? 0 : v;
    }

    public java.util.List<String> hanziFollowers(String prev) {
        if (prev == null) return java.util.Collections.emptyList();
        java.util.List<String> list = hanziFollowerIndex.get(prev);
        return list == null ? java.util.Collections.<String>emptyList() : list;
    }

    /** 字形串最后一个字形对应的汉字；最后一个是无汉字的字形就返回 null。 */
    public String lastHanziOf(String glyphSeq) {
        if (glyphSeq == null || glyphSeq.isEmpty()) return null;
        int k = 0;
        String last = null;
        while (k < glyphSeq.length()) {
            int cp = glyphSeq.codePointAt(k);
            String ch = new String(Character.toChars(cp));
            k += Character.charCount(cp);
            if (glyphSyllable.containsKey(ch)) {
                String hz = firstHanzi(glyphSyllable.get(ch));
                last = hz;
            } else if (isHanziChar(cp)) {
                last = ch;
            } else {
                last = null;
            }
        }
        return last;
    }

    /** 词条排序：精选词优先，其次词频高的；同分保持原顺序。 */
    private static void sortWords(java.util.List<Word> bucket) {
        java.util.Collections.sort(bucket, new java.util.Comparator<Word>() {
            @Override
            public int compare(Word a, Word b) {
                if (a.curated != b.curated) return a.curated ? -1 : 1;
                return b.weight - a.weight;
            }
        });
    }

    /** 字形串第一个字形对应的汉字；不是化州文字形开头就返回 null。 */
    public String firstHanziOf(String glyphSeq) {
        if (glyphSeq == null || glyphSeq.isEmpty()) return null;
        int cp = glyphSeq.codePointAt(0);
        String ch = new String(Character.toChars(cp));
        if (glyphSyllable.containsKey(ch)) {
            String syl = glyphSyllable.get(ch);
            return firstHanzi(syl);
        }
        return isHanziChar(cp) ? ch : null;
    }

    /** 首汉字对应的常用中文词组，已按精选/词频排好。 */
    public java.util.List<Word> wordsOfHanzi(String hanzi) {
        java.util.List<Word> list = hanziWordIndex.get(hanzi);
        if (list == null) return java.util.Collections.emptyList();
        java.util.List<Word> out = new java.util.ArrayList<>();
        java.util.HashSet<String> seen = new java.util.HashSet<>();
        for (Word w : list) {
            // 同一个字形串只留一条，避免同音不同来源重复堆在候选栏
            if (seen.add(w.glyphs)) out.add(w);
        }
        return out;
    }

    /** 首音节对应的词（按词频排好），候选栏最多取前若干条。 */
    public java.util.List<Word> wordsOfFirst(String first) {
        java.util.List<Word> list = wordIndex.get(first);
        return list == null ? java.util.Collections.<Word>emptyList() : list;
    }

    private void putPron(String pron, Word w) {
        java.util.List<Word> list = pronMap.get(pron);
        if (list == null) {
            list = new java.util.ArrayList<>();
            pronMap.put(pron, list);
        }
        if (!list.contains(w)) list.add(w);
    }

    /** 读音（不带连字符，如 a5si1）对应的整词，可能有多条。 */
    public java.util.List<Word> wordsForPron(String pron) {
        java.util.List<Word> list = pronMap.get(pron);
        return list == null ? java.util.Collections.<Word>emptyList() : list;
    }

    /** 这个字符串是不是一个合法音节（带调）。 */
    public boolean hasSyllable(String s) {
        return s != null && syllableSet.contains(s);
    }

    /** 音节的第一个（主）字形。 */
    public String firstGlyph(String syl) {
        int idx = indexOfSyllable(syl);
        if (idx < 0) return null;
        String g = glyphs[idx];
        if (g.isEmpty()) return null;
        return g.substring(0, Character.charCount(g.codePointAt(0)));
    }

    /** 音节对应的第一个汉字。 */
    public String firstHanzi(String syl) {
        int idx = indexOfSyllable(syl);
        if (idx < 0 || hanzi[idx].isEmpty()) return null;
        int cp = hanzi[idx].codePointAt(0);
        return new String(Character.toChars(cp));
    }

    /** 某个字形属于哪个音节。 */
    public String syllableOfGlyph(String glyph) {
        return glyphSyllable.get(glyph);
    }

    /** 某个音节的全部汉字候选（按语料字频排好）。 */
    public java.util.List<String> hanziOptions(String syl) {
        java.util.List<String> out = new java.util.ArrayList<>();
        int idx = indexOfSyllable(syl);
        if (idx < 0) return out;
        String hz = hanzi[idx];
        for (int i = 0; i < hz.length(); ) {
            int cp = hz.codePointAt(i);
            out.add(new String(Character.toChars(cp)));
            i += Character.charCount(cp);
        }
        return out;
    }

    /** 把一串化州文字形换成汉字（没有对应汉字的字形原样保留）。 */
    public String toHanzi(String glyphSeq) {
        StringBuilder sb = new StringBuilder();
        for (int k = 0; k < glyphSeq.length(); ) {
            int cp = glyphSeq.codePointAt(k);
            String ch = new String(Character.toChars(cp));
            k += Character.charCount(cp);
            if (ch.length() == 2 && glyphSyllable.containsKey(ch)) {
                String hz = firstHanzi(glyphSyllable.get(ch));
                sb.append(hz != null ? hz : ch);
            } else {
                sb.append(ch);
            }
        }
        return sb.toString();
    }

    private int indexOfSyllable(String syl) {
        int i = lowerBound(syl);
        if (i < syllables.length && syllables[i].equals(syl)) return i;
        return -1;
    }

    public int size() {
        return syllables.length;
    }

    public int wordCount() {
        return words.size();
    }

    public List<Letter> initials() {
        return initials;
    }

    public List<Letter> finals() {
        return finals;
    }

    public int letterCount() {
        return initials.size() + finals.size();
    }

    private interface LineHandler {
        void line(String s);
    }

    private static void readLines(InputStream in, LineHandler h) throws Exception {
        if (in == null) return;
        BufferedReader r = new BufferedReader(new InputStreamReader(in, "UTF-8"), 1 << 16);
        String line;
        while ((line = r.readLine()) != null) {
            if (!line.isEmpty()) h.line(line);
        }
        r.close();
    }

    private static boolean isTone(char c) {
        return c >= '1' && c <= '6';
    }

    private static boolean isHanziChar(int cp) {
        return (cp >= 0x4E00 && cp <= 0x9FFF) || (cp >= 0x3400 && cp <= 0x4DBF)
                || (cp >= 0x20000 && cp <= 0x2FA1F);
    }

    /** 整个串都是补充私用区字形（化州文），不是汉字。 */
    public static boolean isGlyphText(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (cp < 0xF0000 || cp > 0xFFFFF) return false;
            i += Character.charCount(cp);
        }
        return true;
    }

    /** 整个串都是汉字。 */
    public static boolean isHanziText(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (!isHanziChar(cp)) return false;
            i += Character.charCount(cp);
        }
        return true;
    }

    private int scoreOf(String key) {
        return memory == null ? 0 : memory.score(key);
    }

    private Item makeGlyph(String syl, String ch, int variant, String key) {
        return new Item(syl, ch, variant, KIND_GLYPH, key, scoreOf(key));
    }

    private int lowerBound(String prefix) {
        int lo = 0, hi = syllables.length;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (syllables[mid].compareTo(prefix) < 0) lo = mid + 1;
            else hi = mid;
        }
        return lo;
    }

    private static void sortByMemory(List<Item> items) {
        Collections.sort(items, new Comparator<Item>() {
            @Override
            public int compare(Item a, Item b) {
                if (a.score != b.score) return b.score - a.score;
                return 0;
            }
        });
    }

    /** 把一个读音桶里的词转成候选，按上限截断并去重。 */
    private void addWordItems(List<Item> out, java.util.List<Word> source, int max,
                              java.util.Set<String> seenWords) {
        for (Word w : source) {
            if (out.size() >= max) break;
            String dedupe = w.pron + "\t" + w.glyphs;
            if (!seenWords.add(dedupe)) continue;
            String key = "w:" + w.pron;
            String label = w.pron.length() > 16 ? w.pron.substring(0, 16) + "…" : w.pron;
            out.add(new Item((w.curated ? "词 " : "常 ") + label, w.glyphs, 0, KIND_WORD,
                    key, scoreOf(key)));
        }
    }

    /** @param buffer 用户当前输入，如 "ba" / "ba4"。 */
    public List<Item> query(String buffer) {
        List<Item> out = new ArrayList<>();
        if (buffer == null || buffer.isEmpty()) return out;

        String q = buffer.toLowerCase();
        boolean hasTone = isTone(q.charAt(q.length() - 1));
        String base = hasTone ? q.substring(0, q.length() - 1) : q;
        if (base.isEmpty()) return out;

        // ---- 整词：打了声调时，先给读音完全匹配的词，再给同首音节的词
        if (hasTone) {
            List<Item> wordItems = new ArrayList<>();
            java.util.Set<String> seenWords = new java.util.HashSet<>();
            addWordItems(wordItems, wordsForPron(q), 20, seenWords);
            addWordItems(wordItems, wordsOfFirst(q), 50, seenWords);
            sortByMemory(wordItems);
            out.addAll(wordItems);
        }

        List<Item> exact = new ArrayList<>();
        List<Item> sameBase = new ArrayList<>();
        List<Item> extended = new ArrayList<>();
        int exactIndex = -1;

        for (int i = lowerBound(base); i < syllables.length; i++) {
            String s = syllables[i];
            if (!s.startsWith(base)) break;
            String g = glyphs[i];
            int variant = 0;
            for (int k = 0; k < g.length(); ) {
                int cp = g.codePointAt(k);
                k += Character.charCount(cp);
                variant++;
                String ch = new String(Character.toChars(cp));
                Item it = makeGlyph(s, ch, variant, "g:" + ch);
                if (s.equals(q)) exact.add(it);
                else if (s.length() == base.length() + 1) sameBase.add(it);
                else extended.add(it);
            }
            if (s.equals(q)) exactIndex = i;
        }

        if (!exact.isEmpty()) {
            sortByMemory(exact);
            out.addAll(exact);
            if (exactIndex >= 0) addHanziAndGloss(out, exactIndex, q);
        } else {
            out.addAll(sameBase);
            out.addAll(extended);
            if (sameBase.isEmpty() && extended.isEmpty()) {
                // 字库没有收录这个音节，但声母和韵母都存在时，给一个拼合字形，
                // 至少不会让用户打完合法组合后候选栏全空。
                String composed = composeGlyph(base);
                if (composed != null && !composed.isEmpty()) {
                    out.add(new Item("拼 " + q, composed, 0, KIND_COMPOSE, "c:" + q, scoreOf("c:" + q)));
                }
            }
        }
        return out.size() > 200 ? out.subList(0, 200) : out;
    }

    /** 用现有声母/韵母字形拼一个兜底字形；没有匹配就返回 null。 */
    private String composeGlyph(String base) {
        Letter bestInitial = null;
        for (Letter l : initials) {
            if (l.roman.isEmpty() || !base.startsWith(l.roman)) continue;
            if (bestInitial == null || l.roman.length() > bestInitial.roman.length()) {
                bestInitial = l;
            }
        }
        String tail = base;
        String prefix = "";
        if (bestInitial != null) {
            prefix = bestInitial.glyph;
            tail = base.substring(bestInitial.roman.length());
        }
        for (Letter f : finals) {
            if (f.roman.equals(tail)) return prefix + f.glyph;
        }
        return null;
    }

    private void addHanziAndGloss(List<Item> out, int idx, String syl) {
        List<Item> hzItems = new ArrayList<>();
        String hz = hanzi[idx];
        if (hz != null) {
            for (int i = 0; i < hz.length(); i++) {
                String ch = String.valueOf(hz.charAt(i));
                String key = "h:" + ch;
                hzItems.add(new Item(syl, ch, 0, KIND_HANZI, key, scoreOf(key)));
            }
        }
        sortByMemory(hzItems);
        out.addAll(hzItems);

        String gl = gloss[idx];
        if (gl != null && !gl.isEmpty()) {
            out.add(new Item(syl, gl, 0, KIND_GLOSS, null, 0));
        }
    }
}
