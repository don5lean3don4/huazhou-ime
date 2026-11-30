import com.huazhou.ime.Dict;
import com.huazhou.ime.Smart;

import java.io.FileInputStream;
import java.io.InputStream;
import java.util.List;

/** 词组联想回归：确认候选栏确实拿到更多词，而不只是单字。 */
public class RichTest {

    static int failures = 0;

    static void check(boolean cond, String msg) {
        if (!cond) {
            failures++;
            System.out.println("FAIL: " + msg);
        }
    }

    public static void main(String[] args) throws Exception {
        String assets = args.length > 0 ? args[0] : "../assets";
        InputStream in1 = new FileInputStream(assets + "/dict.tsv");
        InputStream in2 = new FileInputStream(assets + "/letter_index.tsv");
        InputStream in3 = new FileInputStream(assets + "/words.tsv");
        InputStream in4 = new FileInputStream(assets + "/corpus.tsv");
        InputStream in5 = new FileInputStream(assets + "/bigram.tsv");
        Dict d = new Dict(in1, in2, in3, in4, in5, null);

        int neiWords = 0;
        for (Dict.Item it : d.query("nei2")) if (it.kind == Dict.KIND_WORD) neiWords++;
        int mouWords = 0;
        for (Dict.Item it : d.query("mou5")) if (it.kind == Dict.KIND_WORD) mouWords++;
        int youWords = d.wordsOfHanzi("你").size();
        int houWords = d.wordsOfHanzi("好").size();
        int yiWords = d.wordsOfHanzi("一").size();
        System.out.println("nei2 词候选=" + neiWords + "；mou5 词候选=" + mouWords
                + "；你开头词组=" + youWords + "；好开头词组=" + houWords
                + "；一开头词组=" + yiWords);

        check(neiWords >= 15, "nei2 词候选不足：" + neiWords);
        check(mouWords >= 8, "mou5 词候选不足：" + mouWords);
        check(youWords >= 5, "你开头词组不足：" + youWords);
        check(houWords >= 5, "好开头词组不足：" + houWords);
        check(yiWords >= 6, "一开头成语不足：" + yiWords);

        Smart s = new Smart(d, new SmartTest.FakeContext());
        String ni = d.firstHanzi("nei2");
        List<Dict.Item> assoc = s.assemble(d.query(""), "", ni);
        int phraseCount = 0;
        for (Dict.Item it : assoc) {
            if (it.kind == Dict.KIND_HANZI_WORD_PREDICT) phraseCount++;
        }
        System.out.println("「你」上屏后的中文词组候选=" + phraseCount + "：" + assoc);
        check(phraseCount >= 3, "中文词组联想不足：" + phraseCount);

        String yi = "一";
        boolean hasIdiomWord = false;
        for (Dict.Word w : d.wordsOfHanzi(yi)) {
            if ("一心一意".equals(w.chinese)) hasIdiomWord = true;
        }
        check(hasIdiomWord, "一心一意未进入一开头词组索引");
        List<Dict.Item> yiAssoc = s.assemble(d.query(""), "", yi);
        boolean hasIdiomChip = false;
        for (Dict.Item it : yiAssoc) {
            if (it.kind == Dict.KIND_HANZI_WORD_PREDICT && "一心一意".equals(it.glyph)) {
                hasIdiomChip = true;
            }
        }
        check(hasIdiomChip, "一心一意未出现在词联候选：" + yiAssoc);

        System.out.println(failures == 0 ? "RICH TESTS PASSED" : failures + " FAILURES");
        if (failures > 0) System.exit(1);
    }
}
