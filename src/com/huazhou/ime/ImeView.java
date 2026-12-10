package com.huazhou.ime;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.InsetDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Handler;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.HorizontalScrollView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 键盘界面：
 *  - 候选栏（拼音 + 化州文候选）
 *  - 主键区：键帽用 fa1zau4 化州文字母，下面带小号拉丁字母提示
 *  - 更多页：标点 / 英文 / 数字 / 字母表，四个标签
 */
public class ImeView extends LinearLayout {

    public interface Callback {
        void onLetter(String s);
        void onTone(String d);
        void onBackspace();
        void onSpace();
        void onEnter();
        /** 长按回车强制换行。 */
        void onEnterNewline();
        void onCandidate(String glyph);
        void onCandidateItem(Dict.Item item);
        void onPunct(String s);
        void onClearBuffer();
        /** 切换键盘深浅色：跟随系统 -> 黑色 -> 白色 -> 跟随系统。 */
        void onCycleTheme();
        /** 光标左/右移：-1 左，1 右。 */
        void onMoveCursor(int dir);
        void onCopy();
        void onPaste();
        /** 直接上屏拉丁/英文文本，不进入化州拼音缓冲。 */
        void onAscii(String text);
        /** 直接粘贴历史剪贴文字。 */
        void onPasteText(String text);
        /** 选中英文联想词。 */
        void onEnglishSuggestion(String word);
        /** 当前页切换，服务据此清掉/刷新英文联想。 */
        void onTabChanged(int tab);
        /** 收起键盘。 */
        void onHideKeyboard();
    }

    // 颜色按深浅色主题在构造时赋值，见 applyPalette()
    private int KEY = 0xFFFFFFFF;
    private int KEY_ALT = 0xFFDDE3EC;
    private int KEY_TONE = 0xFFC9DDF5;
    private int KEY_FUNC = 0xFFB9C3CF;
    private int KEY_ON = 0xFF9DC3EC;
    private int KEY_TAB = 0xFFC8D4E0;
    private int WORD_BG = 0xFFFFF3DF;
    private int HANZI_BG = 0xFFE6F0FB;
    private int HANZI_TEXT = 0xFF3C6E9F;
    private int GLOSS_BG = 0xFFEDF1F6;
    private int GLOSS_TEXT = 0xFF6B7480;
    private int WORD_TEXT = 0xFF9A6A22;
    private int PREDICT_BG = 0xFFE3F1E8;
    private int PREDICT_TEXT = 0xFF3F7A56;
    private int SENTENCE_BG = 0xFFE6EDF8;
    private int SENTENCE_TEXT = 0xFF3B5E8C;
    private int USER_BG = 0xFFFFE6C0;
    private int USER_TEXT = 0xFF8A5A12;
    private int SAVE_BG = 0xFFDDE5EF;
    private int SAVE_TEXT = 0xFF43566B;
    private int TEXT = 0xFF1B1F24;
    private int MUTED = 0xFF6B7480;
    private int PRESSED = 0xFFA9C7EA;
    private int ACCENT = 0xFF3D6FB4;
    private int ACCENT_SOFT = 0xFFDCE8FA;
    private int ACCENT_TEXT = 0xFF2A5A8F;
    private int TAB_TEXT = 0xFF2A5A8F;
    private int ENTER_TEXT = 0xFFFFFFFF;
    private int BG_TOP = 0xFFF7F9FC;
    private int BG_BOTTOM = 0xFFE8EEF5;
    private int BAR_BG = 0xFFEDF2F8;
    private int CAND_BG = 0x00000000;
    private int CAND_HL = 0xFFE8F0FE;
    private boolean darkTheme;
    private int accentMode;

    private static final int TAB_PUNCT = 0;
    public static final int TAB_EN = 1;
    private static final int TAB_NUM = 2;
    private static final int TAB_LETTERS = 3;
    private static final int TAB_EMOJI = 4;
    private static final int TAB_CLIP = 5;

    private final Callback cb;
    private final Typeface hzFont;
    private final float d;
    private final float keyScale;
    private final boolean keyHaptic;
    private final Handler handler = new Handler();

    private final LinearLayout candidateRow;
    private final LinearLayout wordRow;
    private final HorizontalScrollView wordScroll;
    private final TextView bufferView;
    private final TextView hintView;
    private final LinearLayout keysPage;
    private final LinearLayout morePage;
    private final LinearLayout tabRow;
    private final LinearLayout pageContent;
    private final ScrollView pageScroll;
    private final TextView[] tabViews = new TextView[6];

    private final Map<String, String> singleGlyph = new HashMap<>();
    private List<Dict.Letter> initials;
    private List<Dict.Letter> finals;

    private boolean glyphCaps = true;
    private boolean moreShown;
    private boolean asciiShift;
    private boolean asciiCaps;
    private int tab = TAB_PUNCT;
    private String enterLabel = "回车";
    private TextView enterKey;
    private TextView enterMoreKey;

    public ImeView(Context ctx, Callback cb, Typeface hzFont) {
        super(ctx);
        this.cb = cb;
        this.hzFont = hzFont;
        this.d = ctx.getResources().getDisplayMetrics().density;
        this.keyScale = Appearance.keyScale(ctx);
        this.keyHaptic = Appearance.haptic(ctx);
        this.accentMode = Appearance.accent(ctx);
        applyPalette(Appearance.isDark(ctx));
        setOrientation(VERTICAL);
        setBackground(pageBackground());
        setPadding(px(6), px(6), px(6), px(8));

        // ---------------- 候选栏 ----------------
        LinearLayout bar = new LinearLayout(ctx);
        bar.setOrientation(HORIZONTAL);
        bar.setGravity(Gravity.CENTER_VERTICAL);
        bar.setBackground(box(BAR_BG, 16));
        bar.setPadding(px(5), px(3), px(5), px(3));
        bar.setLayoutParams(new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, px(54)));

        bufferView = new TextView(ctx);
        bufferView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        bufferView.setTextColor(ACCENT_TEXT);
        bufferView.setGravity(Gravity.CENTER);
        bufferView.setSingleLine(true);
        bufferView.setEllipsize(TextUtils.TruncateAt.START);
        bufferView.setIncludeFontPadding(false);
        bufferView.setBackground(touchable(ACCENT_SOFT, PRESSED, 11));
        bufferView.setOnClickListener(v -> cb.onClearBuffer());
        bar.addView(bufferView, new LinearLayout.LayoutParams(px(64), px(40)));

        HorizontalScrollView scroll = new HorizontalScrollView(ctx);
        scroll.setHorizontalScrollBarEnabled(false);
        scroll.setLayoutParams(new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        candidateRow = new LinearLayout(ctx);
        candidateRow.setOrientation(HORIZONTAL);
        candidateRow.setGravity(Gravity.CENTER_VERTICAL);
        scroll.addView(candidateRow, new HorizontalScrollView.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        bar.addView(scroll);

        hintView = new TextView(ctx);
        hintView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        hintView.setTextColor(MUTED);
        hintView.setText("拼音 + 声调");
        hintView.setGravity(Gravity.CENTER);
        hintView.setPadding(px(4), 0, px(4), 0);
        bar.addView(hintView, new LinearLayout.LayoutParams(px(78), LayoutParams.WRAP_CONTENT));

        // ---------------- 词语栏（候选栏上面单独一排） ----------------
        wordScroll = new HorizontalScrollView(ctx);
        wordScroll.setHorizontalScrollBarEnabled(false);
        LinearLayout.LayoutParams wlp = new LinearLayout.LayoutParams(
                LayoutParams.MATCH_PARENT, px(40));
        wlp.bottomMargin = px(4);
        wordScroll.setLayoutParams(wlp);
        wordScroll.setBackground(box(BAR_BG, 12));
        wordScroll.setPadding(px(4), px(2), px(4), px(2));
        wordScroll.setVisibility(GONE);
        wordRow = new LinearLayout(ctx);
        wordRow.setOrientation(HORIZONTAL);
        wordRow.setGravity(Gravity.CENTER_VERTICAL);
        wordScroll.addView(wordRow, new HorizontalScrollView.LayoutParams(
                LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));
        addView(wordScroll);
        addView(bar);

        // ---------------- 主键区 ----------------
        keysPage = new LinearLayout(ctx);
        keysPage.setOrientation(VERTICAL);
        addView(keysPage, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        // ---------------- 更多页（标点/英文/数字/字母表） ----------------
        morePage = new LinearLayout(ctx);
        morePage.setOrientation(VERTICAL);
        morePage.setVisibility(GONE);
        addView(morePage, new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        tabRow = new LinearLayout(ctx);
        tabRow.setOrientation(HORIZONTAL);
        tabRow.setBackground(box(BAR_BG, 12));
        tabRow.setPadding(px(2), px(2), px(2), px(2));
        String[] tabs = {"符号", "英文", "数字", "字母", "表情", "剪贴"};
        for (int i = 0; i < tabs.length; i++) {
            final int idx = i;
            TextView t = key(tabs[i], KEY_ALT, TEXT, 13);
            t.setOnClickListener(v -> showTab(idx));
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(0, px(36), 1f);
            tlp.setMargins(px(2), px(2), px(2), px(2));
            tabRow.addView(t, tlp);
            tabViews[i] = t;
        }
        morePage.addView(tabRow);
        ScrollView ps = new ScrollView(ctx);
        ps.setLayoutParams(new LinearLayout.LayoutParams(LayoutParams.MATCH_PARENT, px(164 * keyScale)));
        pageScroll = ps;
        pageContent = new LinearLayout(ctx);
        pageContent.setOrientation(VERTICAL);
        ps.addView(pageContent, new ScrollView.LayoutParams(
                LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
        morePage.addView(ps);

        // 编辑辅助键：光标左/右、复制、粘贴
        LinearLayout editRow = new LinearLayout(ctx);
        editRow.setOrientation(HORIZONTAL);
        TextView left = key("←", KEY_ALT, TEXT, 16);
        attachRepeat(left, () -> cb.onMoveCursor(-1));
        editRow.addView(left, keyLp(1f));
        TextView right = key("→", KEY_ALT, TEXT, 16);
        attachRepeat(right, () -> cb.onMoveCursor(1));
        editRow.addView(right, keyLp(1f));
        TextView copy = key("复制", KEY_ALT, TEXT, 13);
        copy.setOnClickListener(v -> cb.onCopy());
        editRow.addView(copy, keyLp(1.2f));
        TextView paste = key("粘贴", KEY_ALT, TEXT, 13);
        paste.setOnClickListener(v -> cb.onPaste());
        editRow.addView(paste, keyLp(1.2f));
        morePage.addView(editRow);

        LinearLayout moreBottom = new LinearLayout(ctx);
        moreBottom.setOrientation(HORIZONTAL);
        TextView back = key("返回", KEY_ALT, TEXT, 14);
        back.setOnClickListener(v -> toggleMore());
        moreBottom.addView(back, keyLp(1.4f));
        TextView sp = key("空格", KEY, TEXT, 15);
        sp.setOnClickListener(v -> cb.onSpace());
        moreBottom.addView(sp, keyLp(2.4f));
        TextView en = key(enterLabel, ACCENT, ENTER_TEXT, 13);
        en.setTypeface(Typeface.DEFAULT_BOLD);
        en.setOnClickListener(v -> cb.onEnter());
        attachLongPress(en, cb::onEnterNewline);
        enterMoreKey = en;
        moreBottom.addView(en, keyLp(1.3f));
        TextView dl = key("删", KEY_FUNC, TEXT, 15);
        attachRepeat(dl, cb::onBackspace);
        moreBottom.addView(dl, keyLp(1.3f));
        TextView theme = key("主题", KEY_ALT, TEXT, 12);
        theme.setOnClickListener(v -> cb.onCycleTheme());
        moreBottom.addView(theme, keyLp(1.1f));
        TextView hideMore = key("收起", KEY_ALT, TEXT, 12);
        hideMore.setOnClickListener(v -> cb.onHideKeyboard());
        moreBottom.addView(hideMore, keyLp(0.9f));
        morePage.addView(moreBottom);
    }

    /** 主键区依赖字母表（键帽字形），字母表加载完后重建。 */
    public void bindLetters(List<Dict.Letter> initials, List<Dict.Letter> finals) {
        this.initials = initials;
        this.finals = finals;
        singleGlyph.clear();
        for (Dict.Letter l : initials) if (l.roman.length() == 1) singleGlyph.put(l.roman, l.glyph);
        for (Dict.Letter l : finals) if (l.roman.length() == 1) singleGlyph.put(l.roman, l.glyph);
        buildKeys();
        showTab(TAB_PUNCT);
    }

    // ---------------- 主键区 ----------------

    private void buildKeys() {
        keysPage.removeAllViews();
        // 第 1 排：1-6 声调（整行 6 个键，等宽）
        keysPage.addView(toneRow());
        keysPage.addView(row("q w e r t y u i o p"));
        keysPage.addView(row("a s d f g h j k l"));

        LinearLayout r3 = new LinearLayout(getContext());
        r3.setOrientation(HORIZONTAL);
        for (String s : "z x c v b n m".split(" ")) r3.addView(letterCap(s), keyLp(1f));
        TextView del = key("删", KEY_FUNC, TEXT, 15);
        attachRepeat(del, cb::onBackspace);
        r3.addView(del, keyLp(1.4f));
        keysPage.addView(r3);

        // 第五行：符号 / 英文 / 逗号 / 空格 / 句号 / 回车 / 收起
        LinearLayout r4 = new LinearLayout(getContext());
        r4.setOrientation(HORIZONTAL);
        r4.addView(tabKey("符号", TAB_PUNCT), keyLp(1.0f));
        r4.addView(tabKey("英文", TAB_EN), keyLp(1.0f));

        TextView comma = key("，", KEY_ALT, TEXT, 17);
        comma.setOnClickListener(v -> cb.onPunct("，"));
        attachLongPress(comma, () -> cb.onPunct("、"));
        r4.addView(comma, keyLp(0.9f));

        TextView space = key("空格", KEY, TEXT, 15);
        space.setOnClickListener(v -> cb.onSpace());
        r4.addView(space, keyLp(2.5f));

        TextView period = key("。", KEY_ALT, TEXT, 17);
        period.setOnClickListener(v -> cb.onPunct("。"));
        attachLongPress(period, () -> cb.onPunct("？"));
        r4.addView(period, keyLp(0.9f));

        TextView enter = key(enterLabel, ACCENT, ENTER_TEXT, 14);
        enter.setTypeface(Typeface.DEFAULT_BOLD);
        enter.setOnClickListener(v -> cb.onEnter());
        attachLongPress(enter, cb::onEnterNewline);
        enterKey = enter;
        r4.addView(enter, keyLp(1.4f));

        TextView hide = key("收起", KEY_ALT, TEXT, 12);
        hide.setOnClickListener(v -> cb.onHideKeyboard());
        r4.addView(hide, keyLp(0.95f));
        keysPage.addView(r4);
    }

    /** 声调行：1-6 放在键盘第一排（qwert 之上），一行 6 键。 */
    private View toneRow() {
        LinearLayout r = new LinearLayout(getContext());
        r.setOrientation(HORIZONTAL);
        for (int t = 1; t <= 6; t++) {
            final String tone = String.valueOf(t);
            TextView k = key(tone, KEY_TONE, ACCENT_TEXT, 17);
            k.setTypeface(Typeface.DEFAULT_BOLD);
            k.setOnClickListener(v -> cb.onTone(tone));
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(36 * keyScale), 1f);
            lp.setMargins(px(3), px(3), px(3), px(4));
            r.addView(k, lp);
        }
        return r;
    }

    private View tabKey(String label, final int tabIndex) {
        TextView k = key(label, KEY_TAB, TAB_TEXT, 13);
        k.setOnClickListener(v -> openTab(tabIndex));
        return k;
    }

    /** 从主键区直接打开某个候选栏（符号/英文/数字/字母）。 */
    private void openTab(int idx) {
        if (!moreShown) {
            moreShown = true;
            keysPage.setVisibility(GONE);
            morePage.setVisibility(VISIBLE);
        }
        showTab(idx);
    }

    private LinearLayout row(String keys) {
        LinearLayout r = new LinearLayout(getContext());
        r.setOrientation(HORIZONTAL);
        for (String s : keys.split(" ")) r.addView(letterCap(s), keyLp(1f));
        return r;
    }

    /** 键帽：化州文字母 + 小号拉丁提示；没有对应字母时退回拉丁字母。 */
    private View letterCap(final String latin) {
        String glyph = glyphCaps ? singleGlyph.get(latin) : null;
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setBackground(touchableKey(KEY, PRESSED, 12));
        lift(cell, 1.0f);
        haptic(cell);

        TextView main = new TextView(getContext());
        main.setGravity(Gravity.CENTER);
        main.setTextColor(TEXT);
        main.setIncludeFontPadding(false);
        if (glyph != null) {
            main.setText(glyph);
            main.setTypeface(hzFont);
            main.setTextSize(TypedValue.COMPLEX_UNIT_SP, 21);
            cell.addView(main);

            TextView hint = new TextView(getContext());
            hint.setText(latin);
            hint.setTextSize(TypedValue.COMPLEX_UNIT_SP, 8);
            hint.setTextColor(MUTED);
            hint.setGravity(Gravity.CENTER);
            hint.setIncludeFontPadding(false);
            cell.addView(hint);
        } else {
            main.setText(latin);
            main.setTextSize(TypedValue.COMPLEX_UNIT_SP, 20);
            cell.addView(main);
        }
        cell.setOnClickListener(v -> cb.onLetter(latin));
        return cell;
    }

    // ---------------- 更多页 ----------------

    private void toggleMore() {
        moreShown = !moreShown;
        keysPage.setVisibility(moreShown ? GONE : VISIBLE);
        morePage.setVisibility(moreShown ? VISIBLE : GONE);
        if (!moreShown) hintView.setText("拼音 + 声调");
    }

    private void showTab(int idx) {
        tab = idx;
        cb.onTabChanged(idx);
        for (int i = 0; i < tabViews.length; i++) {
            tabViews[i].setBackground(touchable(i == idx ? KEY_ON : KEY_ALT, PRESSED, 9));
            tabViews[i].setTextColor(i == idx ? TAB_TEXT : TEXT);
            tabViews[i].setTypeface(i == idx ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
        }
        hintView.setText(idx == TAB_EN ? "英文 26 键"
                : idx == TAB_EMOJI ? "常用表情" : idx == TAB_CLIP ? "最近剪贴" : "拼音 + 声调");
        pageContent.removeAllViews();
        pageScroll.scrollTo(0, 0);
        if (idx == TAB_LETTERS) {
            buildLetterTab();
            return;
        }
        if (idx == TAB_EN) {
            buildEnglishTab();
            return;
        }
        if (idx == TAB_CLIP) {
            buildClipboardTab();
            return;
        }
        if (idx == TAB_NUM) {
            buildNumberTab();
            return;
        }
        String[] items = idx == TAB_PUNCT ? Punct.ZH : Punct.EMOJI;
        LinearLayout r = null;
        for (int i = 0; i < items.length; i++) {
            if (i % 5 == 0) {
                r = new LinearLayout(getContext());
                r.setOrientation(HORIZONTAL);
                pageContent.addView(r);
            }
            r.addView(punctCell(items[i]), keyLp(1f));
        }
    }

    private View punctCell(final String s) {
        TextView k = new TextView(getContext());
        k.setText(s);
        k.setTextColor(TEXT);
        k.setGravity(Gravity.CENTER);
        k.setBackground(touchableKey(KEY, PRESSED, 12));
        k.setIncludeFontPadding(false);
        lift(k, 1.0f);
        int cps = s.codePointCount(0, s.length());
        k.setTextSize(TypedValue.COMPLEX_UNIT_SP, cps <= 1 ? 19 : 16);
        haptic(k);
        k.setOnClickListener(v -> cb.onPunct(s));
        return k;
    }

    /**
     * 英文 26 键：3 排字母 + 1 排常用符号。
     * 字母直接上屏，不走化州拼音缓冲；Shift 点一下管一个字母，连点两下锁定大写。
     */
    private void buildEnglishTab() {
        addAsciiRow("qwertyuiop");
        addAsciiRow("asdfghjkl");

        LinearLayout r3 = new LinearLayout(getContext());
        r3.setOrientation(HORIZONTAL);
        r3.addView(shiftKey(), asciiLp(1.3f));
        for (char c : "zxcvbnm".toCharArray()) r3.addView(asciiKey(c), asciiLp(1f));
        r3.addView(asciiPunctKey("'"), asciiLp(1f));
        pageContent.addView(r3);

        LinearLayout r4 = new LinearLayout(getContext());
        r4.setOrientation(HORIZONTAL);
        for (String s : new String[]{",", ".", "?", "!", "\"", "@"}) {
            r4.addView(asciiPunctKey(s), asciiLp(1f));
        }
        TextView del = key("删", KEY_FUNC, TEXT, 15);
        del.setTypeface(Typeface.DEFAULT_BOLD);
        attachRepeat(del, cb::onBackspace);
        r4.addView(del, asciiLp(1.35f));
        pageContent.addView(r4);
    }

    private void addAsciiRow(String keys) {
        LinearLayout r = new LinearLayout(getContext());
        r.setOrientation(HORIZONTAL);
        for (char c : keys.toCharArray()) r.addView(asciiKey(c), asciiLp(1f));
        pageContent.addView(r);
    }

    private View asciiKey(final char lower) {
        boolean upper = asciiCaps || asciiShift;
        final String out = String.valueOf(upper ? Character.toUpperCase(lower) : lower);
        TextView k = key(out, KEY, TEXT, 20);
        k.setOnClickListener(v -> {
            cb.onAscii(out);
            // 单次 Shift 用完自动回小写；锁定大写则保持
            if (asciiShift && !asciiCaps) {
                asciiShift = false;
                showTab(TAB_EN);
            }
        });
        return k;
    }

    private View asciiPunctKey(final String s) {
        TextView k = key(s, KEY_ALT, TEXT, 18);
        k.setOnClickListener(v -> {
            cb.onAscii(s);
            if (asciiShift && !asciiCaps) {
                asciiShift = false;
                showTab(TAB_EN);
            }
        });
        return k;
    }

    private View shiftKey() {
        String label = asciiCaps ? "⇪" : "⇧";
        TextView k = key(label, (asciiCaps || asciiShift) ? KEY_ON : KEY_ALT,
                (asciiCaps || asciiShift) ? TAB_TEXT : TEXT, 18);
        k.setOnClickListener(v -> {
            if (asciiCaps) {
                asciiCaps = false;
                asciiShift = false;
            } else if (asciiShift) {
                asciiCaps = true;
                asciiShift = false;
            } else {
                asciiShift = true;
            }
            showTab(TAB_EN);
        });
        return k;
    }

    /** 最近剪贴：只存在本机，最多 8 条；点一下粘贴，长按删除。 */
    /** 数字页：1–9 真九宫格，0 宽键；下面是常用运算符。 */
    private void buildNumberTab() {
        addNumberRow("1 2 3");
        addNumberRow("4 5 6");
        addNumberRow("7 8 9");

        LinearLayout zeroRow = new LinearLayout(getContext());
        zeroRow.setOrientation(HORIZONTAL);
        zeroRow.addView(numberKey("0"), numLp(3f));
        pageContent.addView(zeroRow);

        TextView opTitle = new TextView(getContext());
        opTitle.setText("运算 / 符号");
        opTitle.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        opTitle.setTextColor(MUTED);
        opTitle.setPadding(px(6), px(6), 0, px(2));
        pageContent.addView(opTitle);

        LinearLayout r = null;
        for (int i = 10; i < Punct.NUM.length; i++) {
            if ((i - 10) % 5 == 0) {
                r = new LinearLayout(getContext());
                r.setOrientation(HORIZONTAL);
                pageContent.addView(r);
            }
            r.addView(punctCell(Punct.NUM[i]), numLp(1f));
        }
    }

    private void addNumberRow(String keys) {
        LinearLayout r = new LinearLayout(getContext());
        r.setOrientation(HORIZONTAL);
        for (String s : keys.split(" ")) r.addView(numberKey(s), numLp(1f));
        pageContent.addView(r);
    }

    private View numberKey(final String s) {
        TextView k = key(s, KEY, TEXT, 23);
        k.setTypeface(Typeface.DEFAULT_BOLD);
        k.setOnClickListener(v -> cb.onPunct(s));
        return k;
    }

    private void buildClipboardTab() {
        LinearLayout head = new LinearLayout(getContext());
        head.setOrientation(HORIZONTAL);
        head.setGravity(Gravity.CENTER_VERTICAL);
        TextView note = new TextView(getContext());
        note.setText("最近 8 条，只记本输入法复制/粘贴过的文字。点一下粘贴，长按删除。");
        note.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        note.setTextColor(MUTED);
        note.setIncludeFontPadding(false);
        note.setPadding(px(6), 0, px(4), 0);
        head.addView(note, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        TextView clear = key("清空", KEY_ALT, TEXT, 12);
        clear.setOnClickListener(v -> {
            ClipHistory.clear(getContext());
            showTab(TAB_CLIP);
        });
        head.addView(clear, new LinearLayout.LayoutParams(px(58), px(34)));
        pageContent.addView(head);

        List<String> list = ClipHistory.list(getContext());
        if (list.isEmpty()) {
            TextView empty = new TextView(getContext());
            empty.setText("还没有剪贴记录。选中文字点「复制」，或粘贴一次后会出现在这里。");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            empty.setTextColor(MUTED);
            empty.setPadding(px(8), px(12), px(8), px(12));
            pageContent.addView(empty);
            return;
        }
        for (String text : list) {
            final String clipText = text;
            TextView clip = new TextView(getContext());
            clip.setText(clipText.replace('\n', ' '));
            clip.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            clip.setTextColor(TEXT);
            clip.setSingleLine(true);
            clip.setEllipsize(TextUtils.TruncateAt.END);
            clip.setGravity(Gravity.CENTER_VERTICAL);
            clip.setPadding(px(10), 0, px(10), 0);
            clip.setBackground(touchable(KEY, PRESSED, 9));
            lift(clip, 0.5f);
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, px(42 * keyScale));
            lp.setMargins(px(2), px(2), px(2), px(2));
            clip.setLayoutParams(lp);
            haptic(clip);
            clip.setOnClickListener(v -> cb.onPasteText(clipText));
            clip.setOnLongClickListener(v -> {
                ClipHistory.remove(getContext(), clipText);
                showTab(TAB_CLIP);
                return true;
            });
            pageContent.addView(clip);
        }
    }

    private void buildLetterTab() {
        LinearLayout head = new LinearLayout(getContext());
        head.setOrientation(HORIZONTAL);
        TextView caps = key(glyphCaps ? "键帽：化州文（点此换拉丁）" : "键帽：拉丁（点此换化州文）",
                KEY_TONE, TAB_TEXT, 12);
        caps.setOnClickListener(v -> {
            glyphCaps = !glyphCaps;
            buildKeys();
            showTab(TAB_LETTERS);
        });
        head.addView(caps, new LinearLayout.LayoutParams(0, px(34), 1f));
        pageContent.addView(head);
        addLetterGroup("声母", initials);
        addLetterGroup("韵母", finals);
    }

    private void addLetterGroup(String title, List<Dict.Letter> items) {
        if (items == null || items.isEmpty()) return;
        TextView h = new TextView(getContext());
        h.setText(title);
        h.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
        h.setTextColor(MUTED);
        h.setPadding(px(6), px(6), 0, px(2));
        pageContent.addView(h);

        LinearLayout row = null;
        for (int i = 0; i < items.size(); i++) {
            if (i % 5 == 0) {
                row = new LinearLayout(getContext());
                row.setOrientation(HORIZONTAL);
                pageContent.addView(row);
            }
            row.addView(letterCell(items.get(i)), keyLp(1f));
        }
    }

    private View letterCell(final Dict.Letter letter) {
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER);
        cell.setBackground(touchable(KEY, PRESSED, 9));
        cell.setPadding(0, px(2), 0, px(2));
        lift(cell, 1.0f);
        haptic(cell);

        TextView g = new TextView(getContext());
        g.setText(letter.glyph);
        g.setTypeface(hzFont);
        g.setTextSize(TypedValue.COMPLEX_UNIT_SP, 22);
        g.setTextColor(TEXT);
        g.setGravity(Gravity.CENTER);
        g.setIncludeFontPadding(false);
        cell.addView(g);

        TextView l = new TextView(getContext());
        l.setText(letter.roman);
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, 9);
        l.setTextColor(MUTED);
        l.setGravity(Gravity.CENTER);
        l.setIncludeFontPadding(false);
        cell.addView(l);

        cell.setOnClickListener(v -> cb.onCandidate(letter.glyph));
        return cell;
    }

    // ---------------- 候选 ----------------

    public void setBuffer(String text) {
        boolean empty = text == null || text.isEmpty();
        bufferView.setText(empty ? "\u2022" : text);
        bufferView.setTextColor(empty ? MUTED : TEXT);
        hintView.setVisibility(empty ? VISIBLE : GONE);
    }

    public boolean isEnglishTab() {
        return moreShown && tab == TAB_EN;
    }

    /** 英文页上方的本地常用词/前缀联想，点一下替换并上屏。 */
    public void setEnglishSuggestions(List<String> words) {
        setEnglishSuggestions(words, null);
    }

    /** 英文页：第一排是单词联想；没有前缀时，第二排给常用短句。 */
    public void setEnglishSuggestions(List<String> words, List<String> phrases) {
        candidateRow.removeAllViews();
        wordRow.removeAllViews();
        wordScroll.setVisibility(GONE);
        if (words != null && !words.isEmpty()) {
            for (String word : words) {
                final String w = word;
                TextView k = key(w, KEY_ALT, TEXT, 14);
                k.setSingleLine(true);
                k.setPadding(px(10), 0, px(10), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, px(52));
                lp.rightMargin = px(4);
                k.setOnClickListener(v -> cb.onEnglishSuggestion(w));
                candidateRow.addView(k, lp);
            }
            if (candidateRow.getParent() instanceof HorizontalScrollView) {
                ((HorizontalScrollView) candidateRow.getParent()).scrollTo(0, 0);
            }
        }
        if (phrases != null && !phrases.isEmpty()) {
            TextView tag = key("短句", KEY_TONE, TAB_TEXT, 11);
            tag.setClickable(false);
            LinearLayout.LayoutParams tlp = new LinearLayout.LayoutParams(
                    LayoutParams.WRAP_CONTENT, px(38));
            tlp.rightMargin = px(4);
            wordRow.addView(tag, tlp);
            for (String phrase : phrases) {
                final String p = phrase;
                TextView k = key(p, KEY_ALT, TEXT, 12);
                k.setSingleLine(true);
                k.setPadding(px(9), 0, px(9), 0);
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                        LayoutParams.WRAP_CONTENT, px(38));
                lp.rightMargin = px(4);
                k.setOnClickListener(v -> cb.onEnglishSuggestion(p));
                wordRow.addView(k, lp);
            }
            wordScroll.setVisibility(VISIBLE);
            wordScroll.scrollTo(0, 0);
            hintView.setText("英文 / 常用短句");
        } else if (isEnglishTab()) {
            hintView.setText("英文 26 键");
        }
    }

    public void setCandidates(List<Dict.Item> items) {
        candidateRow.removeAllViews();
        wordRow.removeAllViews();
        int words = 0;
        int shown = 0;   // 候选栏一次最多渲染 60 个，避免每个按键重建上千个 View 造成卡顿
        for (Dict.Item it : items) {
            if (shown >= 60) break;
            shown++;
            if (it.kind == Dict.KIND_WORD || it.kind == Dict.KIND_GLOSS
                    || it.kind == Dict.KIND_PREDICT || it.kind == Dict.KIND_SENTENCE
                    || it.kind == Dict.KIND_USERWORD || it.kind == Dict.KIND_SAVE
                    || it.kind == Dict.KIND_HANZI_PREDICT
                    || it.kind == Dict.KIND_HANZI_WORD_PREDICT) {
                wordRow.addView(chip(it, true, words == 0));
                words++;
            } else {
                candidateRow.addView(chip(it, false, shown == 1));
            }
        }
        wordScroll.setVisibility(words > 0 ? VISIBLE : GONE);
        if (!items.isEmpty() && candidateRow.getParent() instanceof HorizontalScrollView) {
            ((HorizontalScrollView) candidateRow.getParent()).scrollTo(0, 0);
        }
        wordScroll.scrollTo(0, 0);
    }

    private View chip(final Dict.Item it, boolean compact, boolean first) {
        LinearLayout cell = new LinearLayout(getContext());
        cell.setOrientation(VERTICAL);
        cell.setGravity(Gravity.CENTER);

        int n = it.glyph.codePointCount(0, it.glyph.length());
        int bg;
        float gsp;
        String label;
        int labelColor;

        switch (it.kind) {
            case Dict.KIND_WORD:
                bg = WORD_BG;
                gsp = compact ? (n <= 1 ? 16f : (n == 2 ? 12f : 10f)) : (n <= 1 ? 24f : (n == 2 ? 17f : 14f));
                label = it.syllable;
                labelColor = WORD_TEXT;
                break;
            case Dict.KIND_PREDICT:
                bg = PREDICT_BG;
                gsp = compact ? (n <= 1 ? 16f : (n == 2 ? 12f : 10f)) : (n <= 1 ? 24f : (n == 2 ? 17f : 14f));
                label = it.syllable;
                labelColor = PREDICT_TEXT;
                break;
            case Dict.KIND_USERWORD:
                bg = USER_BG;
                gsp = compact ? (n <= 1 ? 16f : (n == 2 ? 12f : 10f)) : (n <= 1 ? 24f : (n == 2 ? 17f : 14f));
                label = it.syllable;
                labelColor = USER_TEXT;
                break;
            case Dict.KIND_SENTENCE:
                bg = SENTENCE_BG;
                gsp = compact ? (n <= 3 ? 10f : (n <= 5 ? 8.5f : 7f)) : (n <= 3 ? 15f : 12f);
                label = it.syllable;
                labelColor = SENTENCE_TEXT;
                break;
            case Dict.KIND_SAVE:
                bg = SAVE_BG;
                gsp = compact ? (n <= 1 ? 16f : (n == 2 ? 12f : 10f)) : (n <= 2 ? 17f : 13f);
                label = it.syllable;
                labelColor = SAVE_TEXT;
                break;
            case Dict.KIND_HANZI:
                bg = HANZI_BG;
                gsp = compact ? 18f : 22f;
                label = "汉";
                labelColor = HANZI_TEXT;
                break;
            case Dict.KIND_HANZI_PREDICT:
                bg = HANZI_BG;
                gsp = compact ? 16f : 22f;
                label = "汉联";
                labelColor = HANZI_TEXT;
                break;
            case Dict.KIND_HANZI_WORD_PREDICT:
                bg = SENTENCE_BG;
                gsp = compact ? (n <= 2 ? 12f : (n <= 4 ? 10f : 9f)) : (n <= 2 ? 16f : (n <= 4 ? 13f : 11f));
                label = "词联";
                labelColor = SENTENCE_TEXT;
                break;
            case Dict.KIND_COMPOSE:
                bg = HANZI_BG;
                gsp = compact ? (n <= 2 ? 12f : 10f) : (n <= 2 ? 17f : 14f);
                label = it.syllable;
                labelColor = HANZI_TEXT;
                break;
            case Dict.KIND_GLOSS:
                bg = GLOSS_BG;
                gsp = compact ? 10f : 11f;
                label = "释";
                labelColor = GLOSS_TEXT;
                break;
            default:
                bg = KEY;
                gsp = n <= 1 ? 24f : (n == 2 ? 17f : 14f);
                label = it.variant > 1 ? it.syllable + "\u00b7" + it.variant : it.syllable;
                labelColor = MUTED;
                break;
        }

        // 候选不再一块一块上色：默认透明，只给第一个候选一层强调色底
        cell.setBackground(first ? solidBox(CAND_HL, 11)
                : touchable(CAND_BG, PRESSED, 11));
        cell.setPadding(px(compact ? 7 : 9), px(compact ? 1 : 2), px(compact ? 7 : 9), px(2));

        TextView g = new TextView(getContext());
        g.setText(it.glyph);
        boolean glyphFont = it.kind == Dict.KIND_GLYPH || it.kind == Dict.KIND_WORD
                || it.kind == Dict.KIND_PREDICT || it.kind == Dict.KIND_USERWORD
                || it.kind == Dict.KIND_SAVE || it.kind == Dict.KIND_COMPOSE;
        if (it.kind == Dict.KIND_SENTENCE) glyphFont = isGlyphText(it.glyph);
        if (glyphFont) g.setTypeface(hzFont);
        g.setTextSize(TypedValue.COMPLEX_UNIT_SP, gsp);
        g.setTextColor(TEXT);
        g.setGravity(Gravity.CENTER);
        g.setIncludeFontPadding(false);
        cell.addView(g);

        TextView l = new TextView(getContext());
        l.setText(it.star ? "★ " + label : label);
        l.setTextSize(TypedValue.COMPLEX_UNIT_SP, compact ? 8.0f : 8.8f);
        l.setTextColor(first ? ACCENT_TEXT : MUTED);
        l.setGravity(Gravity.CENTER);
        l.setIncludeFontPadding(false);
        cell.addView(l);

        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(LayoutParams.WRAP_CONTENT, px(compact ? 34 : 50));
        lp.rightMargin = px(2);
        cell.setLayoutParams(lp);
        cell.setOnClickListener(v -> cb.onCandidateItem(it));
        return cell;
    }

    // ---------------- 控件工具 ----------------

    private void applyPalette(boolean dark) {
        darkTheme = dark;
        if (!dark) {
            // 宣纸：近白底 + 极浅冷灰层次，键帽靠阴影出体积
            BG_TOP = 0xFFF8F9FB;
            BG_BOTTOM = 0xFFEDF0F4;
            BAR_BG = 0xFFFFFFFF;
            KEY = 0xFFFFFFFF;
            KEY_ALT = 0xFFF3F5F8;
            KEY_FUNC = 0xFFE9EDF2;
            WORD_BG = 0xFFF1F4F9;
            HANZI_BG = 0xFFF0F4FA;
            HANZI_TEXT = 0xFF4A6B8F;
            GLOSS_BG = 0xFFF3F4F6;
            GLOSS_TEXT = 0xFF7C838C;
            WORD_TEXT = 0xFF5E6B7A;
            PREDICT_BG = 0xFFF0F6F2;
            PREDICT_TEXT = 0xFF4D7A64;
            SENTENCE_BG = 0xFFF1F4F9;
            SENTENCE_TEXT = 0xFF4A6484;
            USER_BG = 0xFFF7F1E6;
            USER_TEXT = 0xFF7A6746;
            SAVE_BG = 0xFFF1F3F7;
            SAVE_TEXT = 0xFF5A6470;
            TEXT = 0xFF15181C;
            MUTED = 0xFF868D96;
            PRESSED = 0xFFD8E3F3;
            ENTER_TEXT = 0xFFFFFFFF;
        } else {
            // 墨玉：石墨底 + 低饱和键帽，只有强调色一处亮
            BG_TOP = 0xFF15181D;
            BG_BOTTOM = 0xFF0A0C10;
            BAR_BG = 0xFF1A1E24;
            KEY = 0xFF262A31;
            KEY_ALT = 0xFF1F232A;
            KEY_FUNC = 0xFF2C313A;
            WORD_BG = 0xFF232830;
            HANZI_BG = 0xFF232A33;
            HANZI_TEXT = 0xFF9FC0E2;
            GLOSS_BG = 0xFF242A31;
            GLOSS_TEXT = 0xFF9AA4B0;
            WORD_TEXT = 0xFFAEB8C4;
            PREDICT_BG = 0xFF212A26;
            PREDICT_TEXT = 0xFF9BC7AE;
            SENTENCE_BG = 0xFF222932;
            SENTENCE_TEXT = 0xFFA9BED6;
            USER_BG = 0xFF2E2A22;
            USER_TEXT = 0xFFD9C39B;
            SAVE_BG = 0xFF262C34;
            SAVE_TEXT = 0xFFBFC9D4;
            TEXT = 0xFFF1F4F8;
            MUTED = 0xFF98A1AC;
            PRESSED = 0xFF3B4C63;
            ENTER_TEXT = 0xFFFFFFFF;
        }
        CAND_BG = 0x00000000;
        applyAccent(dark);
    }

    private void applyAccent(boolean dark) {
        if (accentMode == Appearance.ACCENT_JADE) {
            ACCENT = dark ? 0xFF4FC3AC : 0xFF12907A;
            ACCENT_SOFT = dark ? 0xFF16332E : 0xFFE2F4F0;
            ACCENT_TEXT = dark ? 0xFFA9E0D4 : 0xFF0C6B5B;
        } else if (accentMode == Appearance.ACCENT_AMBER) {
            ACCENT = dark ? 0xFFE0A468 : 0xFFC07A2E;
            ACCENT_SOFT = dark ? 0xFF33261A : 0xFFFBEEE0;
            ACCENT_TEXT = dark ? 0xFFF0C89B : 0xFF8A5316;
        } else {
            ACCENT = dark ? 0xFF6EA8FF : 0xFF2F6BE0;
            ACCENT_SOFT = dark ? 0xFF1B2A42 : 0xFFE8F0FE;
            ACCENT_TEXT = dark ? 0xFFBBD5FF : 0xFF1F55BC;
        }
        KEY_TONE = blend(KEY, ACCENT, dark ? 0.16f : 0.10f);
        KEY_TAB = blend(BAR_BG, ACCENT, 0.07f);
        KEY_ON = blend(KEY, ACCENT, dark ? 0.24f : 0.16f);
        TAB_TEXT = ACCENT_TEXT;
        CAND_HL = blend(BAR_BG, ACCENT, dark ? 0.22f : 0.11f);
        // 暖砂的白字对比度偏低，浅色模式改用深棕字
        ENTER_TEXT = (accentMode == Appearance.ACCENT_AMBER && !dark) ? 0xFF3A2408 : 0xFFFFFFFF;
    }

    /** 回车键的标签随输入框动作变化：搜索/发送/前往/完成/换行。 */
    public void setEnterLabel(String label) {
        if (label == null || label.isEmpty()) label = "回车";
        enterLabel = label;
        if (enterKey != null) enterKey.setText(label);
        if (enterMoreKey != null) enterMoreKey.setText(label);
    }

    /** 整串都是补充私用区 A 的字形（不是汉字）。 */
    private static boolean isGlyphText(String s) {
        if (s == null || s.isEmpty()) return false;
        for (int i = 0; i < s.length(); ) {
            int cp = s.codePointAt(i);
            if (cp < 0xF0000 || cp > 0xFFFFF) return false;
            i += Character.charCount(cp);
        }
        return true;
    }

    private TextView key(String label, int bg, int fg, float sizeSp) {
        TextView k = new TextView(getContext());
        k.setText(label);
        k.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        k.setTextColor(fg);
        k.setGravity(Gravity.CENTER);
        k.setIncludeFontPadding(false);
        k.setBackground(touchableKey(bg, PRESSED, 12));
        k.setClickable(true);
        lift(k, 1.0f);
        haptic(k);
        return k;
    }

    /** 按键按下时的系统触感；OnTouchListener 返回 false，不影响点击和长按。 */
    private void haptic(View v) {
        if (!keyHaptic) return;
        v.setOnTouchListener(new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                if (e.getActionMasked() == MotionEvent.ACTION_DOWN) {
                    view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                }
                return false;
            }
        });
    }

    private void lift(View v, float dp) {
        v.setElevation(pxf(dp));
    }

    private LinearLayout.LayoutParams keyLp(float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(50 * keyScale), weight);
        lp.setMargins(px(3), px(3), px(3), px(3));
        return lp;
    }

    /** 英文页键高 38，4 排正好放进滚动区。 */
    private LinearLayout.LayoutParams asciiLp(float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(38 * keyScale), weight);
        lp.setMargins(px(1), px(1), px(1), px(1));
        return lp;
    }

    /** 数字九宫格键高 36，四排（1–9 加 0）刚好放进滚动区。 */
    private LinearLayout.LayoutParams numLp(float weight) {
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, px(36 * keyScale), weight);
        lp.setMargins(px(2), px(2), px(2), px(2));
        return lp;
    }

    /** 长按一个键执行另一个动作，不影响短按。 */
    private void attachLongPress(View v, final Runnable action) {
        v.setOnLongClickListener(view -> {
            action.run();
            return true;
        });
    }

    private void attachRepeat(View v, final Runnable action) {
        final int[] repeats = {0};
        final boolean[] held = {false};
        final Runnable repeat = new Runnable() {
            @Override
            public void run() {
                // 手指已经离键还继续跑，就是 ACTION_UP 丢了的“幽灵连发”。
                // 这里再兜一层：最多连发 80 次（约 4.4 秒），到点自己停。
                if (!held[0] || repeats[0] >= 80) {
                    held[0] = false;
                    return;
                }
                repeats[0]++;
                action.run();
                handler.postDelayed(this, 55);
            }
        };
        final View.OnTouchListener listener = new View.OnTouchListener() {
            @Override
            public boolean onTouch(View view, MotionEvent e) {
                int a = e.getActionMasked();
                if (a == MotionEvent.ACTION_DOWN) {
                    // 上一次的连发没停干净就再来一次，会变成双倍速
                    handler.removeCallbacks(repeat);
                    repeats[0] = 0;
                    held[0] = true;
                    if (keyHaptic) {
                        view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP);
                    }
                    action.run();
                    handler.postDelayed(repeat, 380);
                } else if (a == MotionEvent.ACTION_UP || a == MotionEvent.ACTION_CANCEL) {
                    held[0] = false;
                    handler.removeCallbacks(repeat);
                } else if (a == MotionEvent.ACTION_MOVE) {
                    // 手指滑出键帽就停，别一边划一边删/移光标
                    float x = e.getX(), y = e.getY();
                    float slop = pxf(14);
                    if (x < -slop || y < -slop || x > view.getWidth() + slop
                            || y > view.getHeight() + slop) {
                        held[0] = false;
                        handler.removeCallbacks(repeat);
                    }
                }
                return true;
            }
        };
        v.setOnTouchListener(listener);
        // 键盘被收起/视图被移走时，触摸事件不会再来，必须主动停
        v.addOnAttachStateChangeListener(new View.OnAttachStateChangeListener() {
            @Override
            public void onViewAttachedToWindow(View view) {
            }

            @Override
            public void onViewDetachedFromWindow(View view) {
                held[0] = false;
                handler.removeCallbacks(repeat);
            }
        });
    }

    private StateListDrawable touchable(int normal, int pressed, float radiusDp) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, solidBox(pressed, radiusDp));
        sd.addState(new int[]{}, flatBox(normal, radiusDp));
        return sd;
    }

    /** 键帽专用：底下垫一层暗影，按下时整块压平，做出「按下去」的手感。 */
    private StateListDrawable touchableKey(int normal, int pressed, float radiusDp) {
        StateListDrawable sd = new StateListDrawable();
        sd.addState(new int[]{android.R.attr.state_pressed}, solidBox(pressed, radiusDp));
        sd.addState(new int[]{}, keyBox(normal, radiusDp));
        return sd;
    }

    /** 键盘底板：上浅下深的轻微渐变，比整块纯色更有层次。 */
    private GradientDrawable pageBackground() {
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{BG_TOP, BG_BOTTOM});
        float r = pxf(18);
        g.setCornerRadii(new float[]{r, r, r, r, 0, 0, 0, 0});
        g.setStroke(px(1), darkTheme ? 0x22FFFFFF : 0x12000000);
        return g;
    }

    /** 键帽：上高光、下压暗，背后 2.5dp 暗影，形成有厚度的立体键。 */
    private Drawable keyBox(int color, float radiusDp) {
        int top = lighten(color, darkTheme ? 0.10f : 0.035f);
        int bottom = darken(color, darkTheme ? 0.06f : 0.035f);
        GradientDrawable face = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        face.setCornerRadius(pxf(radiusDp));
        face.setStroke(px(1), strokeFor(color));
        GradientDrawable shade = new GradientDrawable();
        shade.setColor(darkTheme ? 0x5C000000 : 0x20000000);
        shade.setCornerRadius(pxf(radiusDp));
        Drawable shadeIn = new InsetDrawable(shade, px(1), px(2.5f), px(1), 0);
        Drawable faceIn = new InsetDrawable(face, 0, 0, 0, px(2.5f));
        return new LayerDrawable(new Drawable[]{shadeIn, faceIn});
    }

    /** 平面底：候选、标签页这类不需要厚度的块。 */
    private GradientDrawable flatBox(int color, float radiusDp) {
        int top = lighten(color, darkTheme ? 0.05f : 0.02f);
        int bottom = darken(color, darkTheme ? 0.05f : 0.02f);
        GradientDrawable g = new GradientDrawable(GradientDrawable.Orientation.TOP_BOTTOM,
                new int[]{top, bottom});
        g.setCornerRadius(pxf(radiusDp));
        if (color >>> 24 != 0) g.setStroke(px(1), strokeFor(color));
        return g;
    }

    private GradientDrawable solidBox(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(pxf(radiusDp));
        g.setStroke(px(1), strokeFor(color));
        return g;
    }

    /** 普通底板：不描边，避免大块区域出现一圈线。 */
    private GradientDrawable box(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(pxf(radiusDp));
        return g;
    }

    private int strokeFor(int color) {
        return darkTheme ? lighten(color, 0.16f) : darken(color, 0.13f);
    }

    private static int lighten(int color, float f) {
        return blend(color, 0xFFFFFFFF, f);
    }

    private static int darken(int color, float f) {
        return blend(color, 0xFF000000, f);
    }

    private static int blend(int a, int b, float f) {
        f = Math.max(0f, Math.min(1f, f));
        int ar = (a >> 16) & 0xFF, ag = (a >> 8) & 0xFF, ab = a & 0xFF;
        int br = (b >> 16) & 0xFF, bg = (b >> 8) & 0xFF, bb = b & 0xFF;
        int r = Math.round(ar + (br - ar) * f);
        int g = Math.round(ag + (bg - ag) * f);
        int bl = Math.round(ab + (bb - ab) * f);
        return 0xFF000000 | (r << 16) | (g << 8) | bl;
    }

    private int px(float dp) {
        return Math.round(dp * d);
    }

    private float pxf(float dp) {
        return dp * d;
    }
}
