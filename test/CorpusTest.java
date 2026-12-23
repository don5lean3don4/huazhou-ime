import com.huazhou.ime.Dict;
import com.huazhou.ime.English;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

/** 多语种语料与粤语高频字的冒烟测试。 */
public class CorpusTest {

    static int failures = 0;

    static void check(boolean cond, String msg) {
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + msg);
        }
    }


    static boolean hasWord(Dict d, String pron, String chinese) {
        for (Dict.Word w : d.wordsForPron(pron)) {
            if (chinese.equals(w.chinese)) return true;
        }
        return false;
    }

    public static void main(String[] args) throws Exception {
        String assets = args.length > 0 ? args[0] : "../assets";
        InputStream dict = new FileInputStream(assets + "/dict.tsv");
        InputStream letters = new FileInputStream(assets + "/letter_index.tsv");
        InputStream words = new FileInputStream(assets + "/words.tsv");
        InputStream corpus = new FileInputStream(assets + "/corpus.tsv");
        InputStream bigram = new FileInputStream(assets + "/bigram.tsv");
        InputStream rank = new FileInputStream(assets + "/hanzi_rank.tsv");
        Dict d = new Dict(dict, letters, words, corpus, bigram, rank, null);

        check(d.wordCount() > 30000, "语料词数 " + d.wordCount());
        check(!d.wordsForPron("m3-koi4").isEmpty(), "粤语「唔该」未加载");
        check(!d.wordsForPron("mou5-man3-tae2").isEmpty(), "粤语「冇问题」未加载");
        check(!d.wordsForPron("nei2-hou5").isEmpty(), "普通话「您好」未加载");
        check("冇".equals(d.firstHanzi("mou5")), "mou5 首字不是冇：" + d.firstHanzi("mou5"));
        check("嘅".equals(d.firstHanzi("ge3")), "ge3 首字不是嘅：" + d.firstHanzi("ge3"));
        check("点".equals(d.firstHanzi("din5")), "din5 首字不是点：" + d.firstHanzi("din5"));
        check("嗲".equals(d.firstHanzi("de3")), "de3 首字不是嗲：" + d.firstHanzi("de3"));
        check("来".equals(d.firstHanzi("loi2")), "loi2 首字不是来：" + d.firstHanzi("loi2"));
        check("啲".equals(d.firstHanzi("ni6")), "ni6 首字不是啲：" + d.firstHanzi("ni6"));
        check("厘".equals(d.firstHanzi("lei4")), "lei4 首字不是厘：" + d.firstHanzi("lei4"));
        check("冇".equals(d.hanziOptions("mou5").get(0)), "mou5 汉字候选首项不是冇");
        check(hasWord(d, "srean4-sran1", "相信"), "相 相信未按 srean4");
        check(hasWord(d, "srean1-pean1", "相片"), "相 相片未按 srean1");
        check(hasWord(d, "srean4-zon1", "相中"), "相 相中未按 srean4");
        check(hasWord(d, "srean1-sem4", "相声"), "相 相声未按 srean1");
        check(!hasWord(d, "srean1-sran1", "相信"), "相信仍残留旧读 srean1");
        check(!hasWord(d, "srean4-pean1", "相片"), "相片仍残留旧读 srean4");

        List<String> phrases = English.topPhrases(6);
        check(!phrases.isEmpty(), "英文短句为空");
        check(phrases.get(0).startsWith("thank"), "英文短句首项异常：" + phrases);
        check(English.suggest("zzzz").isEmpty(), "英文空前缀误匹配");

        System.out.println("词总数=" + d.wordCount() + " 粤语=" + d.wordsForPron("m3-koi4").size()
                + " 短句=" + phrases);
        if (failures > 0) {
            System.out.println("CORPUS TESTS FAILED: " + failures);
            System.exit(1);
        }
        System.out.println("CORPUS TESTS PASSED");
    }
}
