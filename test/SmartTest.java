import com.huazhou.ime.Context;
import com.huazhou.ime.Dict;
import com.huazhou.ime.Smart;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** 纯 JVM 测试：上下文词频、联想、整句、自造词。 */
public class SmartTest {

    static int failures = 0;

    static void check(boolean cond, String msg) {
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + msg);
        }
    }

    static class FakeContext implements Context {
        final Map<String, Integer> bi = new HashMap<>();
        final Map<String, Integer> hbi = new HashMap<>();
        final Map<String, Integer> uni = new HashMap<>();
        final Map<String, Integer> occ = new HashMap<>();
        final Map<String, Integer> uw = new HashMap<>();

        public int bigram(String prev, String cur) {
            Integer v = bi.get(prev + "|" + cur);
            return v == null ? 0 : v;
        }

        public void bumpBigram(String prev, String cur) {
            String k = prev + "|" + cur;
            bi.put(k, bigram(prev, cur) + 1);
        }

        public int unigram(String glyph) {
            Integer v = uni.get(glyph);
            return v == null ? 0 : v;
        }

        public void bumpUnigram(String glyph) {
            uni.put(glyph, unigram(glyph) + 1);
        }

        public List<String[]> followers(String prev) {
            List<String[]> out = new ArrayList<>();
            for (Map.Entry<String, Integer> e : bi.entrySet()) {
                if (e.getKey().startsWith(prev + "|")) {
                    out.add(new String[]{e.getKey().substring(prev.length() + 1), String.valueOf(e.getValue())});
                }
            }
            Collections.sort(out, new Comparator<String[]>() {
                public int compare(String[] a, String[] b) {
                    return Integer.parseInt(b[1]) - Integer.parseInt(a[1]);
                }
            });
            return out;
        }

        public int hanziBigram(String prev, String cur) {
            Integer v = hbi.get(prev + "|" + cur);
            return v == null ? 0 : v;
        }

        public void bumpHanziBigram(String prev, String cur) {
            String k = prev + "|" + cur;
            hbi.put(k, hanziBigram(prev, cur) + 1);
        }

        public List<String[]> hanziFollowers(String prev) {
            List<String[]> out = new ArrayList<>();
            for (Map.Entry<String, Integer> e : hbi.entrySet()) {
                if (e.getKey().startsWith(prev + "|")) {
                    out.add(new String[]{e.getKey().substring(prev.length() + 1), String.valueOf(e.getValue())});
                }
            }
            Collections.sort(out, new Comparator<String[]>() {
                public int compare(String[] a, String[] b) {
                    return Integer.parseInt(b[1]) - Integer.parseInt(a[1]);
                }
            });
            return out;
        }

        public int occurrence(String pron, String glyph) {            Integer v = occ.get(pron + "|" + glyph);
            return v == null ? 0 : v;
        }

        public void bumpOccurrence(String pron, String glyph) {
            String k = pron + "|" + glyph;
            occ.put(k, occurrence(pron, glyph) + 1);
        }

        public List<String[]> userWords(String firstPron) {
            List<String[]> out = new ArrayList<>();
            for (Map.Entry<String, Integer> e : uw.entrySet()) {
                String k = e.getKey();
                int bar = k.indexOf('|');
                String p = k.substring(0, bar);
                String head = p.indexOf('-') > 0 ? p.substring(0, p.indexOf('-')) : p;
                if (head.equals(firstPron)) {
                    out.add(new String[]{p, k.substring(bar + 1), String.valueOf(e.getValue())});
                }
            }
            return out;
        }

        public void addUserWord(String pron, String glyph) {
            String k = pron + "|" + glyph;
            uw.put(k, occurrence(pron, glyph) + 1);
        }
    }

    static Dict.Item glyphItem(Dict d, String syl) {
        for (Dict.Item it : d.query(syl)) {
            if (it.kind == Dict.KIND_GLYPH) return it;
        }
        return null;
    }

    public static void main(String[] args) throws Exception {
        String assets = args.length > 0 ? args[0] : "../assets";
        InputStream in1 = new FileInputStream(assets + "/dict.tsv");
        InputStream in2 = new FileInputStream(assets + "/letter_index.tsv");
        InputStream in3 = new FileInputStream(assets + "/words.tsv");
        InputStream in4 = new FileInputStream(assets + "/corpus.tsv");
        InputStream in5 = new FileInputStream(assets + "/bigram.tsv");
        Dict d = new Dict(in1, in2, in3, in4, in5, null);
        System.out.println("词总数 " + d.wordCount());
        check(d.wordCount() > 1000, "语料词已加载：" + d.wordCount());

        check(d.hasSyllable("ngo2") && d.hasSyllable("hai6"), "音节表");
        check(!d.hasSyllable("ngo"), "不带调不算音节");
        check(d.wordsForPron("a5si1").size() > 0, "整词读音表 a5si1");
        check(!d.wordsOfHanzi("你").isEmpty(), "首汉字词组索引：你");
        check(!d.query("ngo2hou5").isEmpty()
                && d.query("ngo2hou5").get(0).kind == Dict.KIND_WORD, "完整读音直接给出整词");
        check(d.toHanzi(d.firstGlyph("ngo2")).equals("我"), "字形转汉字");
        check(Dict.isGlyphText(d.firstGlyph("ngo2")), "字形识别");
        check(Dict.isHanziText("我是"), "汉字串识别");

        FakeContext ctx = new FakeContext();
        Smart s = new Smart(d, ctx);

        // 1. 没有上文，没有联想
        List<Dict.Item> empty = s.assemble(d.query(""), "", null);
        check(empty.isEmpty(), "空缓冲 + 无上文 = 无候选");

        // 2. 联想：我 -> 鞋
        String wo = d.firstGlyph("ngo2");
        String hai = d.firstGlyph("hai6");
        ctx.bumpBigram(wo, hai);
        List<Dict.Item> pred = s.assemble(d.query(""), "", wo);
        boolean hasPredict = false;
        for (Dict.Item it : pred) if (it.kind == Dict.KIND_PREDICT && it.glyph.equals(hai)) hasPredict = true;
        check(hasPredict, "联想出「鞋」：" + pred);

        // 2b. 语料兜底联想：没有个人历史时也能接
        String bprev = null;
        java.io.BufferedReader br = new java.io.BufferedReader(new java.io.InputStreamReader(new FileInputStream(assets + "/bigram.tsv"), "UTF-8"));
        String bgLine = br.readLine();
        br.close();
        if (bgLine != null) bprev = bgLine.split("\\t")[0];
        check(bprev != null, "bigram.tsv 有内容");
        check(d.baselineFollowers(bprev).size() > 0, "语料接续索引：" + bprev);
        FakeContext emptyCtx = new FakeContext();
        Smart s2 = new Smart(d, emptyCtx);
        List<Dict.Item> basePred = s2.assemble(d.query(""), "", bprev);
        boolean baselinePredict = false;
        for (Dict.Item it : basePred) if (it.kind == Dict.KIND_PREDICT) baselinePredict = true;
        check(baselinePredict, "无历史也能用词连接续：" + basePred);

        // 3. 整句：ngo2hai6 -> 我鞋
        List<Dict.Item> sent = s.assemble(d.query("ngo2hai6"), "ngo2hai6", null);
        boolean hasSentence = false;
        for (Dict.Item it : sent) {
            if (it.kind == Dict.KIND_SENTENCE && it.glyph.equals(wo + hai)) hasSentence = true;
        }
        check(hasSentence, "整句「我鞋」：" + sent);

        // 4. 自造词：连着打 我 + 鞋 两次
        Dict.Item i1 = glyphItem(d, "ngo2");
        Dict.Item i2 = glyphItem(d, "hai6");
        check(i1 != null && i2 != null, "取到单字候选");
        s.learn(i1, null);
        s.learn(i2, wo);
        check(ctx.occurrence("ngo2-hai6", wo + hai) == 1, "第一次连着打只记次数");
        s.learn(i1, hai);
        s.learn(i2, wo);
        check(ctx.userWords("ngo2").size() == 1, "第二次连着打后收录自造词");

        List<Dict.Item> user = s.assemble(d.query("ngo2"), "ngo2", null);
        boolean hasUser = false;
        for (Dict.Item it : user) if (it.kind == Dict.KIND_USERWORD) hasUser = true;
        check(hasUser, "候选里出现自造词：" + user);

        // 5. 存词按钮
        List<Dict.Item> pend = s.assemble(d.query(""), "", null);
        boolean hasSave = false;
        for (Dict.Item it : pend) if (it.kind == Dict.KIND_SAVE) hasSave = true;
        check(hasSave, "有存词按钮");
        check(s.savePending(), "点存词收下");
        check(ctx.userWords("ngo2").size() == 2, "自造词又多一条");

        // 6. 上下文词频：a5 第二个字形被顶到前面
        s.breakSequence();
        List<Dict.Item> a5base = d.query("a5");
        String g2 = null;
        int seen = 0;
        for (Dict.Item it : a5base) {
            if (it.kind == Dict.KIND_GLYPH) {
                seen++;
                if (seen == 2) g2 = it.glyph;
            }
        }
        check(g2 != null, "a5 有两个字形");
        String prev = d.firstGlyph("ngo2");
        for (int k = 0; k < 5; k++) ctx.bumpBigram(prev, g2);
        List<Dict.Item> a5re = s.assemble(a5base, "a5", prev);
        int pos = 0, hit = -1;
        for (Dict.Item it : a5re) {
            if (it.kind != Dict.KIND_GLYPH) continue;
            if (it.glyph.equals(g2)) hit = pos;
            pos++;
        }
        check(hit == 0, "上下文把第二个字形排到第 0 位，实际 " + hit);

        // 7. 分段保护：不完整的拼音不出整句
        List<Dict.Item> half = s.assemble(d.query("ngo2hai"), "ngo2hai", null);
        for (Dict.Item it : half) check(it.kind != Dict.KIND_SENTENCE, "半截拼音不出整句：" + it);

        // 8. 汉字上下文重排：用户常用「我 -> 视」，视要顶到 si3 汉字组第一
        check(d.hanziBigram("我", "是") > 0, "汉字二元表已加载：" + d.hanziBigram("我", "是"));
        String hz2 = null;
        int hzSeen = 0;
        for (Dict.Item it : d.query("si3")) {
            if (it.kind == Dict.KIND_HANZI) {
                hzSeen++;
                if (hzSeen == 2) hz2 = it.glyph;
            }
        }
        check(hz2 != null, "si3 至少两个汉字");
        for (int k = 0; k < 5; k++) ctx.bumpHanziBigram("我", hz2);
        List<Dict.Item> si3re = s.assemble(d.query("si3"), "si3", wo);
        String firstHz = null;
        for (Dict.Item it : si3re) {
            if (it.kind == Dict.KIND_HANZI) { firstHz = it.glyph; break; }
        }
        check(hz2.equals(firstHz), "汉字候选按上文字重排，首位是 " + firstHz + "，期望 " + hz2);

        // 9. 汉字联想：上屏「我」之后给出「是」
        List<Dict.Item> hzPred = s.assemble(d.query(""), "", wo);
        boolean hasHzPredict = false;
        for (Dict.Item it : hzPred) {
            if (it.kind == Dict.KIND_HANZI_PREDICT && it.glyph.equals("是")) hasHzPredict = true;
        }
        check(hasHzPredict, "汉字联想出「是」：" + hzPred);

        // 10. 汉字上屏后的中文词组联想：你 -> 你好 / 你们 ...
        String ni = d.firstHanzi("nei2");
        check(ni != null, "nei2 有汉字");
        List<Dict.Item> wordPred = s.assemble(d.query(""), "", ni);
        boolean hasWordPred = false;
        for (Dict.Item it : wordPred) {
            if (it.kind == Dict.KIND_HANZI_WORD_PREDICT && it.glyph.startsWith("你")) hasWordPred = true;
        }
        check(hasWordPred, "汉字词组联想：你 -> " + wordPred);

        System.out.println(failures == 0 ? "SMART TESTS PASSED" : failures + " FAILURES");
        if (failures > 0) System.exit(1);
    }
}
