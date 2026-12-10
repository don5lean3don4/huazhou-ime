package com.huazhou.ime;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

/**
 * 智能层：上下文词频排序 + 上屏后联想 + 整句候选 + 用户自造词学习。
 *
 * 所有统计都存在 {@link Context} 里，输入法重启、手机重启都还在。
 */
public class Smart {

    private static final int MAX_PREDICT = 8;
    private static final int MAX_HANZI_PREDICT = 5;
    private static final int MAX_HANZI_WORD = 10;
    private static final int MAX_SENTENCE = 3;
    private static final int K = 3;

    private final Dict dict;
    private final Context ctx;

    /** 连着打的单字（用来学自造词），最多留 6 个。 */
    private final java.util.List<String> pendGlyphs = new ArrayList<>();
    private final java.util.List<String> pendProns = new ArrayList<>();

    public Smart(Dict dict, Context ctx) {
        this.dict = dict;
        this.ctx = ctx;
    }

    // ---------------- 候选组装 ----------------

    /**
     * @param base      字典本身查出来的候选
     * @param buffer    当前拼音
     * @param lastGlyph 上一次上屏的内容（没有就是 null）
     */
    public List<Dict.Item> assemble(List<Dict.Item> base, String buffer, String lastGlyph) {
        List<Dict.Item> out = new ArrayList<>();
        boolean empty = buffer == null || buffer.isEmpty();
        if (!empty) {
            String first = firstSyllable(buffer);
            if (first != null) addUserWords(out, first);
            if (syllableCount(buffer) >= 2) {
                int before = out.size();
                addSentences(out, buffer, lastGlyph);
                boolean gotSentence = false;
                for (int i = before; i < out.size(); i++) {
                    if (out.get(i).kind == Dict.KIND_SENTENCE) { gotSentence = true; break; }
                }
                // 整句没规划出来（有音节打错、或音节不在字典里）时，至少把最后
                // 一个音节的候选摆出来，别让候选栏整片空白只剩罗马字母。
                if (!gotSentence) addTailFallback(out, buffer);
            } else if (base.isEmpty()) {
                // 例：don5le —— 下一个音节才打了字母还没点调，整串已经不是合法音节，
                // query 什么都给不出；这时退一步显示上一个完整音节的候选。
                addTailFallback(out, buffer);
            }
        } else if (lastGlyph != null && !lastGlyph.isEmpty()) {
            addPredictions(out, lastGlyph);
        }
        if (empty && pendGlyphs.size() >= 2) {
            out.add(new Dict.Item("存词", join(pendGlyphs, ""), 0, Dict.KIND_SAVE, null, 0, true));
        }
        out.addAll(rerank(base, lastGlyph));
        return out;
    }

    private void addPredictions(List<Dict.Item> out, String lastGlyph) {
        java.util.List<String> shown = new ArrayList<>();
        for (String[] f : ctx.followers(lastGlyph)) {
            if (shown.size() >= MAX_PREDICT) break;
            if (!Dict.isGlyphText(f[0])) continue;
            int count = Integer.parseInt(f[1]);
            shown.add(f[0]);
            out.add(new Dict.Item("联想", f[0], 0, Dict.KIND_PREDICT, null, count, false));
        }
        // 没有个人历史时，用语料里的高频接续兜底
        if (shown.size() < MAX_PREDICT) {
            for (String g : dict.baselineFollowers(lastGlyph)) {
                if (shown.size() >= MAX_PREDICT) break;
                if (!Dict.isGlyphText(g)) continue;
                if (shown.contains(g)) continue;
                shown.add(g);
                out.add(new Dict.Item("联想", g, 0, Dict.KIND_PREDICT, null, 0, false));
            }
        }
        // 汉字接续：先给“以这个汉字开头”的常用词组，再给单字接续
        String prevHanzi = dict.lastHanziOf(lastGlyph);
        if (prevHanzi != null) {
            java.util.List<String> phraseShown = new ArrayList<>();
            for (Dict.Word w : dict.wordsOfHanzi(prevHanzi)) {
                if (phraseShown.size() >= MAX_HANZI_WORD) break;
                String hz = w.chinese;
                if (hz == null || !Dict.isHanziText(hz) || hz.codePointCount(0, hz.length()) < 2) continue;
                if (phraseShown.contains(hz)) continue;
                phraseShown.add(hz);
                out.add(new Dict.Item("词联", hz, 0, Dict.KIND_HANZI_WORD_PREDICT, null, 0, false));
            }
        }
        if (prevHanzi != null) {
            java.util.List<String> hzShown = new ArrayList<>();
            for (String[] f : ctx.hanziFollowers(prevHanzi)) {
                if (hzShown.size() >= MAX_HANZI_PREDICT) break;
                if (!Dict.isHanziText(f[0]) || f[0].codePointCount(0, f[0].length()) != 1) continue;
                if (hzShown.contains(f[0])) continue;
                hzShown.add(f[0]);
                out.add(new Dict.Item("汉联", f[0], 0, Dict.KIND_HANZI_PREDICT, null, 0, false));
            }
            if (hzShown.size() < MAX_HANZI_PREDICT) {
                for (String h : dict.hanziFollowers(prevHanzi)) {
                    if (hzShown.size() >= MAX_HANZI_PREDICT) break;
                    if (!Dict.isHanziText(h) || h.codePointCount(0, h.length()) != 1) continue;
                    if (hzShown.contains(h)) continue;
                    hzShown.add(h);
                    out.add(new Dict.Item("汉联", h, 0, Dict.KIND_HANZI_PREDICT, null, 0, false));
                }
            }
        }
    }

    private void addUserWords(List<Dict.Item> out, String firstSyl) {
        for (String[] w : ctx.userWords(firstSyl)) {
            int count = Integer.parseInt(w[2]);
            out.add(new Dict.Item("自造", w[1], 0, Dict.KIND_USERWORD, "uw:" + w[0], count, true));
        }
    }

    /** 同组内按「记忆次数 + 上下文次数」重排，跨组顺序不动。 */
    private List<Dict.Item> rerank(List<Dict.Item> base, final String lastGlyph) {
        final String lastHanzi = dict.lastHanziOf(lastGlyph);
        List<Dict.Item> out = new ArrayList<>(base.size());
        int i = 0;
        while (i < base.size()) {
            final int kind = base.get(i).kind;
            List<Dict.Item> group = new ArrayList<>();
            while (i < base.size() && base.get(i).kind == kind) group.add(base.get(i++));
            Collections.sort(group, new Comparator<Dict.Item>() {
                @Override
                public int compare(Dict.Item a, Dict.Item b) {
                    int sa = kind == Dict.KIND_HANZI ? combinedHanzi(a, lastHanzi) : combined(a, lastGlyph);
                    int sb = kind == Dict.KIND_HANZI ? combinedHanzi(b, lastHanzi) : combined(b, lastGlyph);
                    return sb - sa;
                }
            });
            out.addAll(group);
        }
        return out;
    }

    private int combined(Dict.Item it, String lastGlyph) {
        if (lastGlyph == null || lastGlyph.isEmpty()) return it.score;
        int user = Math.min(9, ctx.bigram(lastGlyph, it.glyph));
        int base = Math.min(4, dict.baselineBigram(lastGlyph, it.glyph) / 200);
        return it.score + user * 3 + base * 2;
    }

    /** 汉字候选按「上一个汉字 -> 这个字」的二元词频重排。 */
    private int combinedHanzi(Dict.Item it, String lastHanzi) {
        if (lastHanzi == null || lastHanzi.isEmpty()) return it.score;
        int user = Math.min(9, ctx.hanziBigram(lastHanzi, it.glyph));
        int base = Math.min(4, dict.hanziBigram(lastHanzi, it.glyph) / 80);
        return it.score + user * 3 + base * 2;
    }

    // ---------------- 整句 ----------------

    private static final class State {
        final double score;
        final String glyph;
        /** 这一路的汉字写法；中间有一段没有汉字就整条作废（null）。 */
        final String hz;
        final int prevPos;
        final int prevIdx;
        final int sylls;

        State(double score, String glyph, String hz, int prevPos, int prevIdx, int sylls) {
            this.score = score;
            this.glyph = glyph;
            this.hz = hz;
            this.prevPos = prevPos;
            this.prevIdx = prevIdx;
            this.sylls = sylls;
        }
    }

    private void addSentences(List<Dict.Item> out, String buffer, String lastGlyph) {
        // 空格、撇号、上标逗号这类分隔符不参与切分，否则整串会匹配失败
        String buf = buffer.toLowerCase().replace(" ", "").replace("'", "")
                .replace("\u2019", "").replace("`", "");
        int n = buf.length();
        List<List<State>> best = new ArrayList<>(n + 1);
        for (int i = 0; i <= n; i++) best.add(new ArrayList<State>(K));
        best.get(0).add(new State(0, "", "", -1, -1, 0));

        for (int pos = 0; pos < n; pos++) {
            List<State> states = best.get(pos);
            if (states.isEmpty()) continue;
            for (int si = 0; si < states.size(); si++) {
                State st = states.get(si);
                String prev = st.glyph.isEmpty() ? lastGlyph : st.glyph;
                // 整词：读音正好覆盖 pos..pos+len
                int maxLen = Math.min(20, n - pos);
                for (int len = 1; len <= maxLen; len++) {
                    String sub = buf.substring(pos, pos + len);
                    if (len < 3 || !endsWithTone(sub)) continue;
                    List<Dict.Word> ws = dict.wordsForPron(sub);
                    for (int wi = 0; wi < ws.size() && wi < 2; wi++) {
                        Dict.Word w = ws.get(wi);
                        int sylls = syllablesInWord(w.pron);
                        double sc = 2 + 0.8 * w.weight + 1.5 * sylls
                                + 2.0 * ctxScore(prev, w.glyphs);
                        // 词本身带汉字就直接用，比后面逐字猜准得多
                        String nhz = (st.hz == null || w.chinese == null) ? null : st.hz + w.chinese;
                        push(best.get(pos + len), new State(sc + st.score, st.glyph + w.glyphs, nhz, pos, si, st.sylls + sylls));
                    }
                }
                // 单字：一个音节一个字形
                int maxSyl = Math.min(8, n - pos);
                for (int len = 1; len <= maxSyl; len++) {
                    String sub = buf.substring(pos, pos + len);
                    if (!endsWithTone(sub) || !dict.hasSyllable(sub)) continue;
                    String g = dict.firstGlyph(sub);
                    if (g == null) continue;
                    double sc = 1 + 1.2 * ctx.unigram(g) + 2.0 * ctxScore(prev, g);
                    String hzc = bestHanzi(sub, lastChar(st.hz));
                    String nhz = (st.hz == null || hzc == null) ? null : st.hz + hzc;
                    push(best.get(pos + len), new State(sc + st.score, st.glyph + g, nhz, pos, si, st.sylls + 1));
                }
            }
        }

        List<State> finals = best.get(n);
        int added = 0;
        for (State st : finals) {
            if (added >= MAX_SENTENCE) break;
            if (st.glyph.isEmpty() || st.sylls < 2) continue;
            out.add(new Dict.Item("整句", st.glyph, 0, Dict.KIND_SENTENCE, null, 0, false));
            String hz = st.hz;
            if (hz == null || hz.isEmpty()) hz = toHanziByContext(st.glyph, lastGlyph);
            if (!hz.equals(st.glyph)) {
                out.add(new Dict.Item("整句·汉", hz, 0, Dict.KIND_SENTENCE, null, 0, false));
            }
            added++;
        }
        // 兜底：DP 没走出来（打分被剪掉、或者某个音节没收录）时，用最左最长贪心逐音节拼一条，
        // 至少保证连打能出化州文，不会只剩罗马字母。
        if (added == 0) {
            String g = greedyCompose(buf);
            if (g != null) {
                out.add(new Dict.Item("整句", g, 0, Dict.KIND_SENTENCE, null, 0, false));
                String hz = toHanziByContext(g, lastGlyph);
                if (!hz.equals(g)) {
                    out.add(new Dict.Item("整句·汉", hz, 0, Dict.KIND_SENTENCE, null, 0, false));
                }
            }
        }
    }

    /** 从左到右每次取最长的合法带调音节，拼成一条字形串；不足两个音节返回 null。 */
    private String greedyCompose(String buf) {
        StringBuilder sb = new StringBuilder();
        int pos = 0, n = buf.length(), syl = 0;
        while (pos < n) {
            int take = 0;
            String g = null;
            for (int len = Math.min(8, n - pos); len >= 1; len--) {
                String sub = buf.substring(pos, pos + len);
                if (!endsWithTone(sub) || !dict.hasSyllable(sub)) continue;
                String gg = dict.firstGlyph(sub);
                if (gg == null) continue;
                take = len;
                g = gg;
                break;
            }
            if (take == 0) return null;
            sb.append(g);
            pos += take;
            syl++;
        }
        return syl >= 2 ? sb.toString() : null;
    }

    /** 整句规划不出来时，把「最后一个音节」的候选补出来，避免候选栏全空。 */
    private void addTailFallback(List<Dict.Item> out, String buffer) {
        String b = buffer.toLowerCase();
        int last = -1, prev = -1;
        for (int i = 0; i < b.length(); i++) {
            if (isTone(b.charAt(i))) {
                prev = last;
                last = i;
            }
        }
        if (last < 0) return;
        int start = prev + 1;
        String tail = b.substring(start, last + 1);
        if (tail.equals(b)) return;                 // 只有一个音节，query 已经给过
        int n = 0;
        for (Dict.Item it : dict.query(tail)) {
            if (n >= 20) break;
            if (it == null || it.kind == Dict.KIND_GLOSS) continue;
            out.add(it);
            n++;
        }
    }

    private int ctxScore(String prev, String cur) {        if (prev == null || prev.isEmpty()) return 0;
        int user = Math.min(9, ctx.bigram(prev, cur));
        int base = Math.min(4, dict.baselineBigram(prev, cur) / 200);
        return user + base;
    }

    /** 整句·汉：每个音节在多个汉字里挑一个跟上文最搭的字，而不是死取第一个。 */
    private String toHanziByContext(String glyphSeq, String lastGlyph) {
        StringBuilder sb = new StringBuilder();
        String prev = dict.lastHanziOf(lastGlyph);
        for (int i = 0; i < glyphSeq.length(); ) {
            int cp = glyphSeq.codePointAt(i);
            String ch = new String(Character.toChars(cp));
            i += Character.charCount(cp);
            String syl = dict.syllableOfGlyph(ch);
            if (syl == null) {
                sb.append(ch);
                prev = Dict.isHanziText(ch) ? ch : null;
                continue;
            }
            java.util.List<String> options = dict.hanziOptions(syl);
            if (options.isEmpty()) {
                sb.append(ch);
                prev = null;
                continue;
            }
            String best = options.get(0);
            int bestScore = -1;
            for (String opt : options) {
                int score = 0;
                if (prev != null && !prev.isEmpty()) {
                    score += 3 * Math.min(4, dict.hanziBigram(prev, opt) / 80);
                    score += 2 * Math.min(9, ctx.hanziBigram(prev, opt));
                }
                if (score > bestScore) {
                    bestScore = score;
                    best = opt;
                }
            }
            sb.append(best);
            prev = best;
        }
        return sb.toString();
    }

    /** 取一串汉字里的最后一个字，给下一个字的搭配打分用。 */
    private static String lastChar(String s) {
        if (s == null || s.isEmpty()) return null;
        int cp = s.codePointBefore(s.length());
        return new String(Character.toChars(cp));
    }

    /** 在同一个音节的多个汉字里，挑跟上一个字最搭的那个；没有上下文就取最常用的。 */
    private String bestHanzi(String syl, String prevHz) {
        java.util.List<String> opts = dict.hanziOptions(syl);
        if (opts.isEmpty()) return dict.firstHanzi(syl);
        String best = opts.get(0);
        int bestScore = Integer.MIN_VALUE;
        for (int i = 0; i < opts.size(); i++) {
            String opt = opts.get(i);
            int score = Math.max(0, 8 - i);
            if (prevHz != null && !prevHz.isEmpty()) {
                score += 3 * Math.min(4, dict.hanziBigram(prevHz, opt) / 80);
                score += 2 * Math.min(9, ctx.hanziBigram(prevHz, opt));
            }
            if (score > bestScore) {
                bestScore = score;
                best = opt;
            }
        }
        return best;
    }

    private static void push(List<State> list, State s) {
        int dup = -1;
        for (int i = 0; i < list.size(); i++) {
            if (list.get(i).glyph.equals(s.glyph)) {
                dup = i;
                break;
            }
        }
        if (dup >= 0) {
            if (s.score <= list.get(dup).score) return;
            list.remove(dup);
        }
        int idx = 0;
        while (idx < list.size() && list.get(idx).score >= s.score) idx++;
        if (idx >= K) return;
        list.add(idx, s);
        while (list.size() > K) list.remove(list.size() - 1);
    }

    private static int syllableCount(String buffer) {
        if (buffer == null) return 0;
        int n = 0;
        for (int i = 0; i < buffer.length(); i++) if (isTone(buffer.charAt(i))) n++;
        return n;
    }

    private static int syllablesInWord(String pron) {
        int n = 0;
        for (int i = 0; i < pron.length(); i++) if (isTone(pron.charAt(i))) n++;
        return n;
    }

    private static boolean isTone(char c) {
        return c >= '1' && c <= '6';
    }

    private static boolean endsWithTone(String s) {
        return !s.isEmpty() && isTone(s.charAt(s.length() - 1));
    }

    /** buffer 正好是一个带调音节时返回它，用来找自造词。 */
    private static String firstSyllable(String buffer) {
        if (buffer == null || buffer.isEmpty()) return null;
        String b = buffer.toLowerCase();
        if (!endsWithTone(b)) return null;
        return b;
    }

    // ---------------- 学习 ----------------

    /** 每次上屏都调用：记词频、二元词频，并尝试学自造词。 */
    public void learn(Dict.Item item, String lastGlyph) {
        if (item == null || item.glyph == null || item.glyph.isEmpty()) return;
        String glyph = item.glyph;
        ctx.bumpUnigram(glyph);
        if (lastGlyph != null && !lastGlyph.isEmpty()) ctx.bumpBigram(lastGlyph, glyph);
        // 汉字候选/汉字句子单独记一份字与字的搭配，供下一次汉字重排和汉字联想
        if (item.kind != Dict.KIND_GLOSS && Dict.isHanziText(glyph)) {
            java.util.List<String> chars = new ArrayList<>();
            for (int i = 0; i < glyph.length(); ) {
                int cp = glyph.codePointAt(i);
                chars.add(new String(Character.toChars(cp)));
                i += Character.charCount(cp);
            }
            String prevHanzi = dict.lastHanziOf(lastGlyph);
            if (prevHanzi != null && !prevHanzi.isEmpty() && !chars.isEmpty()) {
                ctx.bumpHanziBigram(prevHanzi, chars.get(0));
            }
            for (int i = 1; i < chars.size(); i++) {
                ctx.bumpHanziBigram(chars.get(i - 1), chars.get(i));
            }
        }

        boolean single = glyph.codePointCount(0, glyph.length()) == 1
                && (item.kind == Dict.KIND_GLYPH || item.kind == Dict.KIND_HANZI);
        if (!single) {
            clearPending();
            return;
        }
        String pron = item.syllable;
        if (pron == null || pron.isEmpty()) {
            clearPending();
            return;
        }
        pendGlyphs.add(glyph);
        pendProns.add(pron);
        while (pendGlyphs.size() > 6) {
            pendGlyphs.remove(0);
            pendProns.remove(0);
        }
        // 从最新的 2–4 个字的尾巴里找重复：同一个组合打第二次就收成自造词
        int size = pendGlyphs.size();
        for (int len = 2; len <= Math.min(4, size); len++) {
            String g = join(pendGlyphs.subList(size - len, size), "");
            String p = join(pendProns.subList(size - len, size), "-");
            ctx.bumpOccurrence(p, g);
            if (ctx.occurrence(p, g) >= 2) ctx.addUserWord(p, g);
        }
    }

    /** 「存词」：立刻把刚才连着打的几个字收成自造词。 */
    public boolean savePending() {
        if (pendGlyphs.size() < 2) return false;
        ctx.addUserWord(join(pendProns, "-"), join(pendGlyphs, ""));
        clearPending();
        return true;
    }

    /** 空格 / 标点 / 回车 / 删字之后，之前的字就不算一个词了。 */
    public void breakSequence() {
        clearPending();
    }

    public void clearPending() {
        pendGlyphs.clear();
        pendProns.clear();
    }

    private static String join(java.util.List<String> parts, String sep) {
        StringBuilder sb = new StringBuilder();
        for (String p : parts) {
            if (sb.length() > 0) sb.append(sep);
            sb.append(p);
        }
        return sb.toString();
    }
}
