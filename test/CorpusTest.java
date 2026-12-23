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

        // 第九批多音字（v9.24.7）
        check(hasWord(d, "ngan3-hong5", "银行"), "行 银行未按 hong5");
        check(hasWord(d, "hang3-don3", "行动"), "行 行动未按 hang3");
        check(!hasWord(d, "ngan3-hong2", "银行"), "银行仍残留旧读 hong2");
        check(hasWord(d, "dai3-si2-gun5", "大使馆"), "使 大使馆未按 si2");
        check(hasWord(d, "sae5-yon3", "使用"), "使 使用未按 sae5");
        check(hasWord(d, "srouk3-dou4", "速度"), "度 速度未按 dou4");
        check(hasWord(d, "sam5-si2-douk3-sae1", "审时度势"), "度 审时度势未按 douk3");
        check(hasWord(d, "hon4-gang4", "空间"), "间 空间未按 gang4");
        check(hasWord(d, "gang1-dit3", "间谍"), "间 间谍未按 gang1");
        check(hasWord(d, "ton3-si5", "松鼠"), "松 松鼠未按 ton3");
        check(hasWord(d, "hem4-sron4", "轻松"), "松 轻松未按 sron4");
        check(hasWord(d, "bou3-nyan2", "仆人"), "仆 仆人未按 bou3");
        check(hasWord(d, "tin3-pouk4-hau3-gae1", "前仆后继"), "仆 前仆后继未按 pouk4");
        check(hasWord(d, "tau3-hong2", "投降"), "降 投降未按 hong2");
        check(hasWord(d, "gong1-loak3", "降落"), "降 降落未按 gong1");
        check(hasWord(d, "da5-dou5", "打倒"), "倒 打倒未按 dou5");
        check(hasWord(d, "dou1-sou5", "倒数"), "倒 倒数未按 dou1");
        check(hasWord(d, "dang4-sram4", "担心"), "担 担心未按 dang4");
        check(hasWord(d, "dang1-drei5", "担子"), "担 担子未按 dang1");
        check(hasWord(d, "piu1-lean3", "漂亮"), "漂 漂亮未按 piu1");
        check(hasWord(d, "zem4-ngit3", "正月"), "正 正月未按 zem4");
        check(hasWord(d, "sin3-i4", "单于"), "单 单于未按 sin3");
        check(hasWord(d, "ciu3-srin4", "朝鲜"), "朝 朝鲜未按 ciu3");
        check(hasWord(d, "ziu4-yean2", "朝阳"), "朝 朝阳未按 ziu4");
        check(hasWord(d, "sit1-wa3", "说话"), "说 说话未按 sit1");
        check(hasWord(d, "soui1-fouk3", "说服"), "说 说服未按 soui1");
        check(hasWord(d, "gai5-kit1", "解决"), "解 解决未按 gai5");
        check(hasWord(d, "hai3-bou5", "解宝"), "解 姓氏未按 hai3");
        check(hasWord(d, "ci5-lei2", "处理"), "处 处理未按 ci5");
        check(hasWord(d, "hou5-ci2", "好处"), "处 好处未按 ci2");
        check(hasWord(d, "tiu3-zem5", "调整"), "调 调整未按 tiu3");
        check(hasWord(d, "diu3-ca2", "调查"), "调 调查未按 diu3");
        check(hasWord(d, "ngoak1-lit1", "恶劣"), "恶 恶劣未按 ngoak1");
        check(hasWord(d, "ho5-u1", "可恶"), "恶 可恶未按 u1");
        check(hasWord(d, "ei4-gun4", "衣冠"), "冠 衣冠未按 gun4");
        check(hasWord(d, "gun1-guan4", "冠军"), "冠 冠军未按 gun1");
        check(hasWord(d, "drean4-loi2", "将来"), "将 将来未按 drean4");
        check(hasWord(d, "drean1-lem2", "将领"), "将 将领未按 drean1");
        check(hasWord(d, "srang1-bou3", "散步"), "散 散步未按 srang1");
        check(hasWord(d, "fan1-srang5", "分散"), "散 分散未按 srang5");
        check(hasWord(d, "srong4-si3", "丧事"), "丧 丧事未按 srong4");
        check(hasWord(d, "srong1-sak4", "丧失"), "丧 丧失未按 srong1");
        check(hasWord(d, "se5-dak4", "舍得"), "舍 舍得未按 se5");
        check(hasWord(d, "srouk4-se1", "宿舍"), "舍 宿舍未按 se1");
        check(hasWord(d, "tang4-ga4", "参加"), "参 参加未按 tang4");
        check(hasWord(d, "nyan3-sam5", "人参"), "参 人参未按 sam5");
        check(hasWord(d, "sang5-zean5", "省长"), "省 省长未按 sang5");
        check(hasWord(d, "fang5-srem5", "反省"), "省 反省未按 srem5");
        check(hasWord(d, "hat3-hao4", "学校"), "校 学校未按 hao4");
        check(hasWord(d, "gai1-doui1", "校对"), "校 校对未按 gai1");
        check(hasWord(d, "iu4-kau2", "要求"), "要 要求未按 iu4");
        check(hasWord(d, "con3-iu1", "重要"), "要 重要未按 iu1");
        check(hasWord(d, "in4-hau2", "咽喉"), "咽 咽喉未按 in4");
        check(hasWord(d, "gan5-in2", "哽咽"), "咽 哽咽未按 in2");
        check(hasWord(d, "gang4-douk4", "监督"), "监 监督未按 gang4");
        check(hasWord(d, "tai1-gang1", "太监"), "监 太监未按 gang1");
        check(hasWord(d, "tan3-gem4", "曾经"), "曾 曾经未按 tan3");
        check(hasWord(d, "dran4-srim4", "曾孙"), "曾 曾孙未按 dran4");
        check(hasWord(d, "ca4-bit3", "差别"), "差 差别未按 ca4");
        check(hasWord(d, "cak4-cai4", "出差"), "差 出差未按 cai4");
        check(hasWord(d, "tin4-droi5-nang2-fon2", "千载难逢"), "载 千载难逢未按 droi5");
        check(hasWord(d, "gei1-droi1", "记载"), "载 记载未按 droi1");
        check(hasWord(d, "srak4-lem2", "率领"), "率 率领未按 srak4");
        check(hasWord(d, "hao3-lak3", "效率"), "率 效率未按 lak3");
        check(hasWord(d, "zong4-wa3", "脏话"), "脏 脏话未按 zong4");
        check(hasWord(d, "sram4-cong3", "心脏"), "脏 心脏未按 cong3");
        check(hasWord(d, "zang4-zat1", "挣扎"), "挣 挣扎未按 zang4");
        check(hasWord(d, "cang3-tim2", "挣钱"), "挣 挣钱未按 cang3");
        check(hasWord(d, "sran4-srin4", "新鲜"), "鲜 新鲜未按 srin4");
        check(hasWord(d, "sin5-wae2-nyan2-zi4", "鲜为人知"), "鲜 鲜为人知未按 sin5");
        check(hasWord(d, "ciu1-ciu1", "悄悄"), "悄 悄悄未按 ciu1");
        check(hasWord(d, "ciu5-in2", "悄然"), "悄 悄然未按 ciu5");
        check(hasWord(d, "fu3-tan4", "父亲"), "亲 父亲未按 tan4");
        check(hasWord(d, "tan1-ga4", "亲家"), "亲 亲家未按 tan1");
        check(hasWord(d, "hong1-ceak3", "看着"), "着 看着未按 ceak3");
        check(hasWord(d, "ei4-zeak1", "衣着"), "着 衣着未按 zeak1");
        check(hasWord(d, "srak4-ce4", "塞车"), "塞 塞车未按 srak4");
        check(hasWord(d, "iu1-sroi1", "要塞"), "塞 要塞未按 sroi1");
        check(hasWord(d, "tou2-mouik3", "涂抹"), "抹 涂抹未按 mouik3");
        check(hasWord(d, "mat1-bou1", "抹布"), "抹 抹布未按 mat1");
        check(hasWord(d, "drei5-srae1", "仔细"), "仔 仔细未按 drei5");
        check(hasWord(d, "ngau3-drae5", "牛仔"), "仔 牛仔未按 drae5");
        check(hasWord(d, "u4-guae4", "乌龟"), "龟 未按 guae4");
        check(hasWord(d, "gu1-yon4", "雇佣"), "佣 雇佣未按 yon4");
        check(hasWord(d, "yon5-gam4", "佣金"), "佣 佣金未按 yon5");
        check(hasWord(d, "in1-drei5", "燕子"), "燕 燕子未按 in1");
        check(hasWord(d, "in4-sang4", "燕山"), "燕 燕山未按 in4");
        check(hasWord(d, "pou4-cit1", "铺设"), "铺 铺设未按 pou4");
        check(hasWord(d, "din1-pou1", "店铺"), "铺 店铺未按 pou1");
        check(hasWord(d, "liu2-gai5", "了解"), "了 了解未按 liu2");
        check(hasWord(d, "zi4-dou3-de3", "知道了"), "了 知道了未按 de3");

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
