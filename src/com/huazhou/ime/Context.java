package com.huazhou.ime;

import java.util.List;

/**
 * 上下文模型：记录「上一个上屏内容 -> 下一个上屏内容」的二元词频，
 * 以及单字词频、用户自造词。
 *
 * 键都是字形串（化州文字形或汉字），所以换一个输入框也还在。
 */
public interface Context {

    int bigram(String prev, String cur);

    void bumpBigram(String prev, String cur);

    int unigram(String glyph);

    void bumpUnigram(String glyph);

    /** prev 后面出现过的内容，每项 {glyph, count}，按次数降序。 */
    List<String[]> followers(String prev);

    /** 汉字二元词频：上一个汉字 -> 下一个汉字。 */
    int hanziBigram(String prev, String cur);

    void bumpHanziBigram(String prev, String cur);

    /** 上一个汉字后面出现过的汉字，每项 {汉字, count}，按次数降序。 */
    List<String[]> hanziFollowers(String prev);

    int occurrence(String pron, String glyph);

    void bumpOccurrence(String pron, String glyph);

    /** 首音节为 firstPron 的自造词，每项 {pron, glyph, count}，按次数降序。 */
    List<String[]> userWords(String firstPron);

    void addUserWord(String pron, String glyph);
}
