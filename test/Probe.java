import com.huazhou.ime.Dict;
import com.huazhou.ime.Smart;
import com.huazhou.ime.Context;
import com.huazhou.ime.Memory;

import java.io.FileInputStream;
import java.util.List;
import java.util.Collections;

/** 临时检查：看语料接进来的词、联想、整句效果。 */
public class Probe {

    static class NoCtx implements Context {
        public int bigram(String a, String b) { return 0; }
        public void bumpBigram(String a, String b) { }
        public int unigram(String g) { return 0; }
        public void bumpUnigram(String g) { }
        public List<String[]> followers(String p) { return Collections.emptyList(); }
        public int hanziBigram(String a, String b) { return 0; }
        public void bumpHanziBigram(String a, String b) { }
        public List<String[]> hanziFollowers(String p) { return Collections.emptyList(); }
        public int occurrence(String p, String g) { return 0; }
        public void bumpOccurrence(String p, String g) { }
        public List<String[]> userWords(String f) { return Collections.emptyList(); }
        public void addUserWord(String p, String g) { }
    }

    public static void main(String[] args) throws Exception {
        String a = args[0];
        Dict d = new Dict(new FileInputStream(a + "/dict.tsv"), new FileInputStream(a + "/letter_index.tsv"),
                new FileInputStream(a + "/words.tsv"), new FileInputStream(a + "/corpus.tsv"),
                new FileInputStream(a + "/bigram.tsv"), new FileInputStream(a + "/hanzi_rank.tsv"), (Memory) null);
        Smart s = new Smart(d, new NoCtx());

        for (String syl : new String[]{"ngo2", "nei5", "hou5", "a5"}) {
            System.out.println("== " + syl + " 常用词 " + d.wordsOfFirst(syl).size());
            int n = 0;
            for (Dict.Word w : d.wordsOfFirst(syl)) {
                if (n++ >= 5) break;
                System.out.println("   " + (w.curated ? "词 " : "常 ") + w.pron + " -> " + d.toHanzi(w.glyphs) + " w=" + w.weight);
            }
        }

        String wo = d.firstGlyph("ngo2");
        System.out.println("== 我 的语料接续 " + d.baselineFollowers(wo).size());
        for (String g : d.baselineFollowers(wo)) {
            System.out.println("   联想 " + d.toHanzi(g));
        }

        for (String buf : new String[]{"ngo2hou5", "ngo2si6", "nei5hou5", "hou5"}) {
            List<Dict.Item> items = s.assemble(d.query(buf), buf, null);
            System.out.println("== 整句 " + buf);
            int n = 0;
            for (Dict.Item it : items) {
                if (it.kind != Dict.KIND_SENTENCE) continue;
                if (n++ >= 4) break;
                System.out.println("   " + it.syllable + " " + it.glyph + " | " + d.toHanzi(it.glyph));
            }
            if (n == 0) System.out.println("   （没有整句）");
        }
    }
}
