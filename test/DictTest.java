import com.huazhou.ime.Dict;
import com.huazhou.ime.Memory;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** 纯 JVM 测试：字典解析、候选匹配、词语、记忆排序（不依赖 Android）。 */
public class DictTest {

    private static int failures = 0;

    static class FakeMemory implements Memory {
        final Map<String, Integer> m = new HashMap<>();

        @Override
        public int score(String key) {
            Integer v = m.get(key);
            return v == null ? 0 : v;
        }

        @Override
        public void bump(String key) {
            m.put(key, score(key) + 1);
        }
    }

    static void check(boolean cond, String msg) {
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + msg);
        }
    }

    static InputStream open(String path) throws Exception {
        return new FileInputStream(path);
    }

    /** 取某个音节的汉字候选串（按候选顺序拼接）。 */
    static String hanOf(Dict d, String syl) {
        StringBuilder sb = new StringBuilder();
        for (Dict.Item it : d.query(syl)) {
            if (it.kind == Dict.KIND_HANZI) sb.append(it.glyph);
        }
        return sb.toString();
    }

    public static void main(String[] args) throws Exception {
        String assets = args.length > 0 ? args[0] : "../assets";
        FakeMemory mem = new FakeMemory();
        Dict d = new Dict(open(assets + "/dict.tsv"), open(assets + "/letter_index.tsv"),
                open(assets + "/words.tsv"), mem);

        System.out.println("syllables=" + d.size() + " words=" + d.wordCount()
                + " letters=" + d.letterCount() + " initials=" + d.initials().size()
                + " finals=" + d.finals().size());
        check(d.size() == 9361, "音节数 = " + d.size());
        int wordLines = 0;
        BufferedReader wr = new BufferedReader(new InputStreamReader(
                new FileInputStream(assets + "/words.tsv"), "UTF-8"));
        while (wr.readLine() != null) wordLines++;
        wr.close();
        check(d.wordCount() == wordLines, "词语数 = " + d.wordCount() + " / words.tsv " + wordLines);
        check(d.letterCount() == 61, "字母数");
        check(d.initials().size() == 20 && d.finals().size() == 41, "声母/韵母数");

        // 1. 字形都是补充私用区 A 的单码位
        for (Dict.Item it : d.query("a")) {
            int cp = it.glyph.codePointAt(0);
            check(it.glyph.codePointCount(0, it.glyph.length()) == 1, "单个码位: " + it);
            check(cp >= 0xF0000 && cp <= 0xFFFFF, "私用区 A: " + it);
            check(it.glyph.length() == 2, "代理对: " + it);
        }

        // 2. 全库统计
        int totalGlyphs = 0, badGlyph = 0;
        BufferedReader reader = new BufferedReader(new InputStreamReader(
                new FileInputStream(assets + "/dict.tsv"), "UTF-8"));
        String line;
        while ((line = reader.readLine()) != null) {
            String g = line.split("\t")[1];
            totalGlyphs += g.codePointCount(0, g.length());
            for (int i = 0; i < g.length(); ) {
                int cp = g.codePointAt(i);
                if (cp < 0xF0000 || cp > 0xFFFFF) badGlyph++;
                i += Character.charCount(cp);
            }
        }
        reader.close();
        System.out.println("字形总数 " + totalGlyphs + "，非法 " + badGlyph);
        check(totalGlyphs > 18000, "字形总数 = " + totalGlyphs);
        check(badGlyph == 0, "全部在私用区 A");

        // 3. 带调精确匹配
        List<Dict.Item> ba4 = d.query("ba4");
        check(!ba4.isEmpty(), "ba4 有候选");
        check(ba4.get(0).kind == Dict.KIND_GLYPH && ba4.get(0).syllable.equals("ba4"), "ba4 首项是字形");
        int n4 = 0;
        for (Dict.Item it : ba4) if (it.kind == Dict.KIND_GLYPH) n4++;
        check(n4 == 2, "ba4 字形数 = " + n4);

        // 4. 同音各调按调序
        Set<String> order = new LinkedHashSet<>();
        for (Dict.Item it : d.query("ba")) order.add(it.syllable);
        String joined = String.join(" ", order);
        check(joined.startsWith("ba1 ba2 ba3 ba4 ba5 ba6 "), "调序: " + joined);
        check(joined.indexOf("bai1") > joined.indexOf("ba6"), "前缀扩展在后");

        // 5. 词语：打首音节时整词排最前
        List<Dict.Item> a5 = d.query("a5");
        check(!a5.isEmpty() && a5.get(0).isWord(), "a5 首项是词");
        int a5words = 0;
        for (Dict.Item it : a5) if (it.isWord()) a5words++;
        check(a5words >= 3, "a5 词数 = " + a5words);
        System.out.println("a5 词数 " + a5words + "，首词 " + a5.get(0).syllable);
        for (Dict.Item it : a5) if (it.isWord()) check(it.glyph.codePointCount(0, it.glyph.length()) >= 2, "词至少 2 字形");

        // 6. 记忆：选过的词排到最前
        String key = a5.get(1).key;
        List<Dict.Item> before = d.query("a5");
        check(before.get(0).key.equals(key) == false, "记忆前不是它");
        mem.bump(key);
        mem.bump(key);
        List<Dict.Item> after = d.query("a5");
        check(after.get(0).key.equals(key), "记忆后该词排第一");
        check(after.get(0).score == 2, "记忆次数 = " + after.get(0).score);
        System.out.println("记忆测试：" + key + " 现在排第一，次数 " + after.get(0).score);

        // 7. 汉字候选
        int han = 0;
        StringBuilder hz = new StringBuilder();
        for (Dict.Item it : d.query("a1")) {
            if (it.kind == Dict.KIND_HANZI) { han++; hz.append(it.glyph); }
        }
        check(han >= 3, "a1 汉字数 = " + han);
        check(hz.toString().contains("啊"), "a1 含「啊」");
        System.out.println("a1 汉字：" + hz + "（" + han + " 个）");

        // 7b. 最新字库的扩展区汉字必须保留；缺音节至少给出拼合字形
        StringBuilder kakHan = new StringBuilder();
        for (Dict.Item it : d.query("kak4")) {
            if (it.kind == Dict.KIND_HANZI) kakHan.append(it.glyph);
        }
        check(kakHan.toString().contains("㝓"), "kak4 含扩展区「㝓」：" + kakHan);
        check(kakHan.toString().contains("䆟"), "kak4 含扩展区「䆟」：" + kakHan);
        check(kakHan.toString().contains("吸") && kakHan.toString().contains("縎"),
                "kak4 含新字「吸縎」：" + kakHan);
        List<Dict.Item> kat4 = d.query("kat4");
        check(!kat4.isEmpty(), "kat4 不再空白");
        boolean exactKat4 = false;
        for (Dict.Item it : kat4) {
            if (it.kind == Dict.KIND_GLYPH && it.syllable.equals("kat4")) exactKat4 = true;
        }
        check(exactKat4, "kat4 已有专用字形");
        List<Dict.Item> kat5 = d.query("kiut5");
        boolean hasCompose = false;
        for (Dict.Item it : kat5) {
            if (it.kind == Dict.KIND_COMPOSE) hasCompose = true;
        }
        check(hasCompose, "真正缺音节时仍有拼合兜底");
        System.out.println("kak4 汉字：" + kakHan + "；kat4 候选 " + kat4.size());

        // 7c. ci 系列：第九批起“处”只在 ci2(名词)/ci5(动词)，旧读 ci1 不再挂“处”
        String ci1 = hanOf(d, "ci1");
        String ci2 = hanOf(d, "ci2");
        String ci3 = hanOf(d, "ci3");
        String ci5 = hanOf(d, "ci5");
        check(!ci1.contains("处"), "ci1 不应再含旧读「处」：" + ci1);
        check(ci2.contains("处") && ci2.contains("除"), "ci2 含「处除」：" + ci2);
        check(ci2.contains("杵") && ci2.contains("橱") && ci2.contains("滁"),
                "ci2 含「杵橱滁」：" + ci2);
        check(ci3.contains("除") && ci3.contains("杵") && ci3.contains("橱")
                && ci3.contains("滁"), "ci3 含「除杵橱滁」：" + ci3);
        check(ci5.contains("处"), "ci5 含「处」：" + ci5);
        System.out.println("ci2 汉字：" + ci2);

        // 7e. 第九批多音字：新读音候选入列、旧读音候选清理
        check(hanOf(d, "hong5").contains("行"), "hong5 含「行」：" + hanOf(d, "hong5"));
        check(!hanOf(d, "hang2").contains("行"), "hang2 不应再含旧读「行」");
        check(!hanOf(d, "hong2").contains("行"), "hong2 不应再含旧读「行」");
        check(!hanOf(d, "hong3").contains("行"), "hong3 不应再含旧读「行」");
        check(hanOf(d, "si2").contains("使"), "si2 含「使」：" + hanOf(d, "si2"));
        check(hanOf(d, "dou4").contains("度") && hanOf(d, "douk3").contains("度"),
                "dou4/douk3 含「度」");
        check(!hanOf(d, "dou3").contains("度"), "dou3 不应再含旧读「度」");
        check(hanOf(d, "de3").startsWith("嗲") && hanOf(d, "de3").contains("了"),
                "de3 首字仍为嗲且含「了」：" + hanOf(d, "de3"));
        check(hanOf(d, "tan1").contains("亲"), "tan1 含「亲」：" + hanOf(d, "tan1"));
        check(!hanOf(d, "guong1").contains("降") && !hanOf(d, "guun1").contains("冠")
                && !hanOf(d, "gae6").contains("龟") && !hanOf(d, "nyon5").contains("佣")
                && !hanOf(d, "sam4").contains("参") && !hanOf(d, "hao3").contains("校"),
                "旧读音候选已清理：降/冠/龟/佣/参/校");

        // 7d. 董亮东9 在 pak1/pat1 补的字必须进候选
        String pak1 = hanOf(d, "pak1");
        String pat1 = hanOf(d, "pat1");
        check(pak1.contains("迫"), "pak1 含「迫」：" + pak1);
        for (String ch : new String[]{"迫", "魄", "泊", "珀", "粕"}) {
            check(pat1.contains(ch), "pat1 含「" + ch + "」：" + pat1);
        }
        System.out.println("pak1 汉字：" + pak1 + "；pat1 汉字：" + pat1);

        // 8. 释义：找一个有释义的音节
        String glossSyl = null;
        BufferedReader r2 = new BufferedReader(new InputStreamReader(
                new FileInputStream(assets + "/dict.tsv"), "UTF-8"));
        while ((line = r2.readLine()) != null) {
            String[] p = line.split("\t", -1);
            if (p.length >= 4 && !p[3].isEmpty()) { glossSyl = p[0]; break; }
        }
        r2.close();
        check(glossSyl != null, "存在带释义的音节");
        String gloss = null;
        for (Dict.Item it : d.query(glossSyl)) {
            if (it.kind == Dict.KIND_GLOSS) gloss = it.glyph;
        }
        check(gloss != null && !gloss.isEmpty(), "释义可查：" + glossSyl + " -> " + gloss);

        // 9. 边界
        check(d.query("").isEmpty(), "空串");
        check(d.query("qq").isEmpty(), "无匹配");
        check(d.query("1").isEmpty(), "只有声调");
        check(d.query("n").size() <= 200, "上限 200");

        // 10. 字母表
        check("b".equals(d.initials().get(0).roman), "首个声母是 b");
        boolean hasEau = false;
        for (Dict.Letter l : d.finals()) if (l.roman.equals("eau")) hasEau = true;
        check(hasEau, "有韵母 eau");

        System.out.println(failures == 0 ? "ALL TESTS PASSED" : failures + " FAILURES");
        if (failures > 0) System.exit(1);
    }
}
