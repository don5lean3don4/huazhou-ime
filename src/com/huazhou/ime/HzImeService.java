package com.huazhou.ime;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.res.Configuration;
import android.graphics.Typeface;
import android.inputmethodservice.InputMethodService;
import android.text.InputType;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.view.inputmethod.InputConnection;
import android.widget.Toast;

import java.util.Collections;
import java.util.List;

/** 化州文输入法服务：拉丁拼音 -> 化州文音节字符。 */
public class HzImeService extends InputMethodService implements ImeView.Callback {

    private Dict dict;
    private Memory memory;
    private Context context;
    private Smart smart;
    private Typeface hzFont;
    private ImeView view;
    private final StringBuilder buffer = new StringBuilder();
    /** 英文页刚敲出的连续字母，用于本地常用词前缀联想。 */
    private final StringBuilder asciiPrefix = new StringBuilder();
    /** 上一次上屏的内容，用来做上下文联想。 */
    private String lastGlyph;
    /** 当前输入框的动作（搜索/发送/完成等），回车键按它来。 */
    private EditorInfo editorInfo;
    /** 候选栏当前显示的项目，空格直接取第一个。 */
    private List<Dict.Item> currentItems = Collections.emptyList();
    private int themeMode;
    private boolean lastDark;
    private int keyHeightMode;
    private boolean hapticMode;
    private int accentMode;

    @Override
    public void onCreate() {
        super.onCreate();
        installCrashLogger();
        try {
            memory = new PrefsMemory(this);
            context = new PrefsContext(this);
            dict = new Dict(getAssets().open("dict.tsv"), getAssets().open("letter_index.tsv"), getAssets().open("words.tsv"),
                    getAssets().open("corpus.tsv"), getAssets().open("bigram.tsv"),
                    getAssets().open("hanzi_rank.tsv"), memory);
            smart = new Smart(dict, context);
        } catch (Exception e) {
            dict = new Dict(null, null, null, null);
        }
        hzFont = Typeface.createFromAsset(getAssets(), "hzfont.ttf");
        themeMode = Appearance.mode(this);
        lastDark = Appearance.isDark(this);
        keyHeightMode = Appearance.keyHeight(this);
        hapticMode = Appearance.haptic(this);
        accentMode = Appearance.accent(this);
    }

    /** 万一还是崩了，把堆栈写到 Android/data/com.huazhou.ime/files/crash.txt，方便排查。 */
    private void installCrashLogger() {
        try {
            final Thread.UncaughtExceptionHandler prev = Thread.getDefaultUncaughtExceptionHandler();
            Thread.setDefaultUncaughtExceptionHandler((t, e) -> {
                try {
                    java.io.StringWriter sw = new java.io.StringWriter();
                    e.printStackTrace(new java.io.PrintWriter(sw));
                    java.io.File dir = getExternalFilesDir(null);
                    if (dir == null) dir = getFilesDir();
                    java.io.File f = new java.io.File(dir, "crash.txt");
                    java.io.FileWriter w = new java.io.FileWriter(f, true);
                    w.write("\n===== " + new java.util.Date().toString() + " =====\n");
                    w.write(sw.toString());
                    w.close();
                    android.util.Log.e("HzIme", sw.toString());
                } catch (Throwable ignored) {
                }
                if (prev != null) prev.uncaughtException(t, e);
            });
        } catch (Throwable ignored) {
        }
    }

    @Override
    public View onCreateInputView() {
        view = new ImeView(this, this, hzFont);
        view.bindLetters(dict.initials(), dict.finals());
        updateEnterLabel();
        refresh();
        return view;
    }

    @Override
    public void onStartInput(EditorInfo attribute, boolean restarting) {
        super.onStartInput(attribute, restarting);
        editorInfo = attribute;
        if (!restarting) {
            buffer.setLength(0);
            asciiPrefix.setLength(0);
            lastGlyph = null;
            if (smart != null) smart.clearPending();
            // 安装页可能刚删过自造词，重新聚焦时刷新一遍用户数据
            if (context instanceof PrefsContext) ((PrefsContext) context).reload();
        }
        syncAppearanceIfNeeded();
        updateEnterLabel();
        refresh();
        if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
    }

    @Override
    public void onConfigurationChanged(Configuration newConfig) {
        super.onConfigurationChanged(newConfig);
        // 跟随系统时，手机切深色/浅色要立刻换键盘配色
        syncAppearanceIfNeeded();
    }

    @Override
    public void onWindowShown() {
        super.onWindowShown();
        // 从安装页改过背景/高度/震动后，下一次弹出键盘就生效
        syncAppearanceIfNeeded();
    }

    private void syncAppearanceIfNeeded() {
        if (view == null) return;
        int m = Appearance.mode(this);
        boolean dark = Appearance.isDark(this);
        int h = Appearance.keyHeight(this);
        boolean ha = Appearance.haptic(this);
        int a = Appearance.accent(this);
        if (m == themeMode && dark == lastDark && h == keyHeightMode && ha == hapticMode && a == accentMode) return;
        themeMode = m;
        lastDark = dark;
        keyHeightMode = h;
        hapticMode = ha;
        accentMode = a;
        recreateInputView();
    }

    private void recreateInputView() {
        if (view == null || dict == null) return;
        ImeView nv = new ImeView(this, this, hzFont);
        view = nv;
        nv.bindLetters(dict.initials(), dict.finals());
        setInputView(view);
        updateEnterLabel();
        refresh();
    }

    /** 按当前输入框的动作更新回车键标签。 */
    private void updateEnterLabel() {
        if (view == null) return;
        String label = "回车";
        boolean multiline = editorInfo != null
                && (editorInfo.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
        int action = editorInfo == null ? EditorInfo.IME_ACTION_NONE
                : editorInfo.imeOptions & EditorInfo.IME_MASK_ACTION;
        if (multiline) {
            label = "换行";
        } else {
            switch (action) {
                case EditorInfo.IME_ACTION_SEARCH:
                    label = "搜索";
                    break;
                case EditorInfo.IME_ACTION_SEND:
                    label = "发送";
                    break;
                case EditorInfo.IME_ACTION_GO:
                    label = "前往";
                    break;
                case EditorInfo.IME_ACTION_DONE:
                    label = "完成";
                    break;
                case EditorInfo.IME_ACTION_NEXT:
                    label = "下一项";
                    break;
                case EditorInfo.IME_ACTION_PREVIOUS:
                    label = "上一项";
                    break;
                default:
                    label = "回车";
            }
        }
        view.setEnterLabel(label);
    }

    @Override
    public void onFinishInput() {
        buffer.setLength(0);
        asciiPrefix.setLength(0);
        lastGlyph = null;
        if (smart != null) smart.clearPending();
        super.onFinishInput();
    }

    @Override
    public boolean onEvaluateFullscreenMode() {
        return false;
    }

    private void refresh() {
        if (view == null) return;
        view.setBuffer(buffer.toString());
        List<Dict.Item> base = dict.query(buffer.toString());
        List<Dict.Item> items = smart == null ? base : smart.assemble(base, buffer.toString(), lastGlyph);
        currentItems = items;
        view.setCandidates(items);
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                if (buffer.length() == 0) ic.finishComposingText();
                else ic.setComposingText(buffer.toString(), 1);
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onLetter(String s) {
        // 48 字符约 12 个音节，够打一整句；旧上限 24 满了会静默吞键，看着像卡死
        if (buffer.length() >= 48) return;
        asciiPrefix.setLength(0);
        // 声调就是音节的结束符：打完 don5 再打 l，应该是 don5 + 新音节 l…，
        // 不能把 5 往后挪（挪了就变成 donl5，连打整句全废）。
        buffer.append(s);
        refresh();
    }

    private static boolean isTone(char c) {
        return c >= '1' && c <= '6';
    }

    @Override
    public void onTone(String d) {
        if (buffer.length() == 0) return;
        asciiPrefix.setLength(0);
        int n = buffer.length();
        if (isTone(buffer.charAt(n - 1))) buffer.deleteCharAt(n - 1);
        buffer.append(d);
        refresh();
    }

    @Override
    public void onBackspace() {
        boolean english = view != null && view.isEnglishTab();
        if (buffer.length() > 0) {
            buffer.deleteCharAt(buffer.length() - 1);
            refresh();
            return;
        }
        if (english && asciiPrefix.length() > 0) {
            asciiPrefix.deleteCharAt(asciiPrefix.length() - 1);
        }
        if (smart != null) smart.breakSequence();
        lastGlyph = null;
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            CharSequence sel = ic.getSelectedText(0);
            if (sel != null && sel.length() > 0) {
                ic.commitText("", 1);
            } else {
                boolean ok = ic.deleteSurroundingText(1, 0);
                // 少数输入框不认 deleteSurroundingText，补一个物理删除键
                if (!ok) {
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
                    ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
                }
            }
        } catch (Exception ignored) {
        }
        if (english) updateEnglishSuggestions();
    }

    @Override
    public void onSpace() {
        // 有候选时，空格 = 选第一个（中文输入法的常规做法）
        if (buffer.length() > 0) {
            Dict.Item top = firstSelectable();
            if (top != null) {
                onCandidateItem(top);
                return;
            }
        }
        asciiPrefix.setLength(0);
        if (smart != null) smart.breakSequence();
        lastGlyph = null;
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            // 没有候选的拼音（比如想直接打拉丁字母）空格把它原样上屏
            if (buffer.length() > 0) {
                ic.commitText(buffer.toString(), 1);
                buffer.setLength(0);
                refresh();
                return;
            }
            ic.commitText(" ", 1);
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    /** 当前候选里第一个能上屏的（跳过释义和「存词」按钮）。 */
    private Dict.Item firstSelectable() {
        if (buffer.length() == 0) return null;
        // 末尾不是声调 = 最后一个音节还没打完（如 don5le），这时候按候选上屏
        // 会把后面半截字母吞掉，所以一律不选，交给调用方把整串原样上屏。
        if (!isTone(buffer.charAt(buffer.length() - 1))) return null;
        int tones = 0;
        for (int i = 0; i < buffer.length(); i++) if (isTone(buffer.charAt(i))) tones++;
        // 不带调的缓冲是原始拉丁字母，空格/回车应该原样上屏，不去选化州字
        if (tones == 0) return null;
        // 只打了一个音节时，不要用空格/回车去选「我觉得」这种多音节词，只选单字
        boolean singleSyllable = tones == 1;
        for (Dict.Item it : currentItems) {
            if (it == null || it.glyph == null || it.glyph.isEmpty()) continue;
            if (it.kind == Dict.KIND_GLOSS || it.kind == Dict.KIND_SAVE) continue;
            if (singleSyllable && it.glyph.codePointCount(0, it.glyph.length()) > 1
                    && it.kind != Dict.KIND_COMPOSE) continue;
            return it;
        }
        return null;
    }

    @Override
    public void onEnter() {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            // 先把没上屏的拼音处理掉：有候选就选第一个，没有就原样上屏
            if (buffer.length() > 0) {
                Dict.Item top = firstSelectable();
                if (top != null) {
                    onCandidateItem(top);
                } else {
                    ic.commitText(buffer.toString(), 1);
                    buffer.setLength(0);
                    refresh();
                }
            }
            // 候选上屏之后再断开上下文，避免丢掉这次搭配学习
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            asciiPrefix.setLength(0);
            boolean multiline = editorInfo != null
                    && (editorInfo.inputType & InputType.TYPE_TEXT_FLAG_MULTI_LINE) != 0;
            int action = editorInfo == null ? EditorInfo.IME_ACTION_NONE
                    : editorInfo.imeOptions & EditorInfo.IME_MASK_ACTION;
            if (!multiline && editorInfo != null && editorInfo.actionId != 0) {
                // 自定义动作（部分搜索框/表单会用它）
                ic.performEditorAction(editorInfo.actionId);
            } else if (!multiline && action != EditorInfo.IME_ACTION_NONE
                    && action != EditorInfo.IME_ACTION_UNSPECIFIED) {
                // 搜索、发送、前往、完成、下一项：交给输入框处理
                ic.performEditorAction(action);
            } else if (multiline) {
                ic.commitText("\n", 1);
            } else {
                // 单行又没有声明动作，退回物理回车键
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_ENTER));
                ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_ENTER));
            }
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
            // 某些输入框的 InputConnection 会抛异常，吞掉，别让输入法崩
        }
    }

    /** 长按回车：先把缓冲上屏，再强制换行；搜索/发送框也能用。 */
    @Override
    public void onEnterNewline() {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (buffer.length() > 0) {
                Dict.Item top = firstSelectable();
                if (top != null) {
                    onCandidateItem(top);
                } else {
                    ic.commitText(buffer.toString(), 1);
                    buffer.setLength(0);
                    refresh();
                }
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            asciiPrefix.setLength(0);
            ic.commitText("\n", 1);
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onPunct(String s) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            // 打了拼音再点标点：先把候选上屏，再落标点；纯拉丁缓冲则原样上屏
            if (buffer.length() > 0) {
                Dict.Item top = firstSelectable();
                if (top != null) {
                    onCandidateItem(top);
                } else {
                    ic.commitText(buffer.toString(), 1);
                    buffer.setLength(0);
                    refresh();
                }
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            asciiPrefix.setLength(0);
            ic.commitText(s, 1);
            refresh();
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCandidateItem(Dict.Item item) {
        try {
            // 「存词」不占上屏，只把刚才连着打的字收成自造词
            if (item.kind == Dict.KIND_SAVE) {
                if (smart != null) smart.savePending();
                refresh();
                return;
            }
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            String text = item.glyph;
            String contextGlyph = item.glyph;
            // 「词联」是按上一个汉字开头的整条词组。若整条词组和已上屏内容
            // 共用这个开头，先删掉上一个字再上整条，否则会出现「你你在哪里」。
            if (item.kind == Dict.KIND_HANZI_WORD_PREDICT) {
                String prefix = dict == null ? null : dict.lastHanziOf(lastGlyph);
                if (prefix != null && !prefix.isEmpty() && item.glyph.startsWith(prefix)) {
                    int units = lastCodePointUnits(lastGlyph);
                    boolean removed = units > 0 && ic.deleteSurroundingText(units, 0);
                    if (!removed) {
                        // 少数输入框不支持 deleteSurroundingText：只补共用开头之后的
                        // 部分，至少不会把开头重复一遍。
                        String suffix = item.glyph.substring(prefix.length());
                        text = suffix;
                        contextGlyph = (lastGlyph == null ? "" : lastGlyph) + suffix;
                    }
                }
            }
            ic.commitText(text, 1);
            if (item.key != null && memory != null) memory.bump(item.key);
            Dict.Item learned = text.equals(item.glyph) ? item
                    : new Dict.Item(item.syllable, text, 0, item.kind, null, 0, false);
            if (smart != null) smart.learn(learned, lastGlyph);
            lastGlyph = contextGlyph;
            asciiPrefix.setLength(0);
            buffer.setLength(0);
            refresh();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCandidate(String glyph) {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            ic.commitText(glyph, 1);
            String syl = dict == null ? null : dict.syllableOfGlyph(glyph);
            if (syl != null) {
                if (memory != null) memory.bump("g:" + glyph);
                if (smart != null) {
                    smart.learn(new Dict.Item(syl, glyph, 0, Dict.KIND_GLYPH, "g:" + glyph, 0), lastGlyph);
                }
            } else if (smart != null) {
                smart.clearPending();
            }
            lastGlyph = glyph;
            asciiPrefix.setLength(0);
            buffer.setLength(0);
            refresh();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onClearBuffer() {
        buffer.setLength(0);
        asciiPrefix.setLength(0);
        if (smart != null) smart.breakSequence();
        lastGlyph = null;
        refresh();
        if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
    }

    @Override
    public void onCycleTheme() {
        if (themeMode == Appearance.AUTO) themeMode = Appearance.BLACK;
        else if (themeMode == Appearance.BLACK) themeMode = Appearance.WHITE;
        else themeMode = Appearance.AUTO;
        Appearance.setMode(this, themeMode);
        lastDark = Appearance.isDark(this);
        recreateInputView();
        Toast.makeText(this, "键盘背景：" + Appearance.label(themeMode), Toast.LENGTH_SHORT).show();
    }

    /** 有拼音缓冲时先按当前候选上屏，供切页/英文按键复用。 */
    private void flushBufferForCommit() {
        if (buffer.length() == 0) return;
        InputConnection ic = getCurrentInputConnection();
        if (ic == null) return;
        Dict.Item top = firstSelectable();
        if (top != null) {
            onCandidateItem(top);
        } else {
            ic.commitText(buffer.toString(), 1);
            buffer.setLength(0);
            refresh();
        }
    }

    private void updateEnglishSuggestions() {
        if (view == null || !view.isEnglishTab()) return;
        if (asciiPrefix.length() == 0) syncEnglishPrefixFromInput();
        String prefix = asciiPrefix.toString();
        java.util.List<String> phrases = prefix.isEmpty()
                ? English.topPhrases(6) : java.util.Collections.<String>emptyList();
        view.setEnglishSuggestions(English.suggest(prefix), phrases);
    }

    /** 切页/移光标后从输入框末尾的连续字母还原当前英文词，避免联想词删错前缀。 */
    private void syncEnglishPrefixFromInput() {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            CharSequence before = ic.getTextBeforeCursor(24, 0);
            if (before == null) return;
            String s = before.toString();
            int end = s.length();
            int start = end;
            while (start > 0 && isAsciiLetter(s.charAt(start - 1))) start--;
            if (end <= start) return;
            String word = s.substring(start, end).toLowerCase();
            if (word.length() > 20) word = word.substring(word.length() - 20);
            asciiPrefix.setLength(0);
            asciiPrefix.append(word);
        } catch (Exception ignored) {
        }
    }

    private static boolean isAsciiLetter(char c) {
        return (c >= 'a' && c <= 'z') || (c >= 'A' && c <= 'Z');
    }

    /** 上屏内容最后一个 code point 占几个 UTF-16 单元；用于删掉共用的开头。 */
    private static int lastCodePointUnits(String s) {
        if (s == null || s.isEmpty()) return 0;
        return Character.charCount(s.codePointBefore(s.length()));
    }

    @Override
    public void onTabChanged(int tab) {
        if (view == null) return;
        if (tab == ImeView.TAB_EN) {
            // 带着半截化州拼音切到英文时，先把拼音上屏
            flushBufferForCommit();
            asciiPrefix.setLength(0);
            updateEnglishSuggestions();
        } else {
            asciiPrefix.setLength(0);
            refresh();
        }
    }

    /** 点英文联想词：删掉已敲的前缀，换成完整词并补一个空格。 */
    @Override
    public void onEnglishSuggestion(String word) {
        if (word == null || word.isEmpty()) return;
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (buffer.length() > 0) flushBufferForCommit();
            int n = asciiPrefix.length();
            if (n > 0) {
                boolean ok = ic.deleteSurroundingText(n, 0);
                if (!ok) {
                    for (int i = 0; i < n; i++) {
                        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, KeyEvent.KEYCODE_DEL));
                        ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, KeyEvent.KEYCODE_DEL));
                    }
                }
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            ic.commitText(word + " ", 1);
            asciiPrefix.setLength(0);
            refresh();
            updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onAscii(String text) {
        if (text == null || text.isEmpty()) return;
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            boolean english = view != null && view.isEnglishTab();
            // 切到英文/符号前如果还有拼音，先把当前候选处理掉
            if (buffer.length() > 0) {
                flushBufferForCommit();
            }
            if (english && text.length() == 1 && isAsciiLetter(text.charAt(0))) {
                if (asciiPrefix.length() < 20) {
                    asciiPrefix.append(Character.toLowerCase(text.charAt(0)));
                }
            } else {
                asciiPrefix.setLength(0);
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            ic.commitText(text, 1);
            refresh();
            updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onPasteText(String text) {
        if (text == null || text.isEmpty()) return;
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (buffer.length() > 0) {
                Dict.Item top = firstSelectable();
                if (top != null) {
                    onCandidateItem(top);
                } else {
                    ic.commitText(buffer.toString(), 1);
                    buffer.setLength(0);
                    refresh();
                }
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            asciiPrefix.setLength(0);
            ClipHistory.add(this, text);
            ic.commitText(text, 1);
            refresh();
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onHideKeyboard() {
        // 收起前把没上屏的拼音处理掉，避免输入框里留下半截拼音
        try {
            if (buffer.length() > 0) {
                InputConnection ic = getCurrentInputConnection();
                if (ic != null) {
                    Dict.Item top = firstSelectable();
                    if (top != null) {
                        onCandidateItem(top);
                    } else {
                        ic.commitText(buffer.toString(), 1);
                        buffer.setLength(0);
                        refresh();
                    }
                }
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            asciiPrefix.setLength(0);
        } catch (Exception ignored) {
        }
        requestHideSelf(0);
    }

    @Override
    public void onMoveCursor(int dir) {
        if (buffer.length() > 0) {
            Toast.makeText(this, "先把拼音选上屏，再移动光标", Toast.LENGTH_SHORT).show();
            return;
        }
        asciiPrefix.setLength(0);
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            int code = dir < 0 ? KeyEvent.KEYCODE_DPAD_LEFT : KeyEvent.KEYCODE_DPAD_RIGHT;
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_DOWN, code));
            ic.sendKeyEvent(new KeyEvent(KeyEvent.ACTION_UP, code));
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onCopy() {
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            CharSequence sel = ic.getSelectedText(0);
            if (sel == null || sel.length() == 0) {
                Toast.makeText(this, "先在文字上选中一段再复制", Toast.LENGTH_SHORT).show();
                return;
            }
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm != null) {
                cm.setPrimaryClip(ClipData.newPlainText("化州文输入法", sel));
                ClipHistory.add(this, sel.toString());
                Toast.makeText(this, "已复制", Toast.LENGTH_SHORT).show();
            }
        } catch (Exception ignored) {
        }
    }

    @Override
    public void onPaste() {
        try {
            ClipboardManager cm = (ClipboardManager) getSystemService(CLIPBOARD_SERVICE);
            if (cm == null || !cm.hasPrimaryClip() || cm.getPrimaryClip() == null
                    || cm.getPrimaryClip().getItemCount() == 0) {
                Toast.makeText(this, "剪贴板是空的", Toast.LENGTH_SHORT).show();
                return;
            }
            CharSequence text = cm.getPrimaryClip().getItemAt(0).coerceToText(this);
            if (text == null || text.length() == 0) {
                Toast.makeText(this, "剪贴板没有可粘贴的文字", Toast.LENGTH_SHORT).show();
                return;
            }
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            ClipHistory.add(this, text.toString());
            if (buffer.length() > 0) {
                Dict.Item top = firstSelectable();
                if (top != null) onCandidateItem(top);
                else {
                    ic.commitText(buffer.toString(), 1);
                    buffer.setLength(0);
                    refresh();
                }
            }
            if (smart != null) smart.breakSequence();
            lastGlyph = null;
            asciiPrefix.setLength(0);
            ic.commitText(text, 1);
            refresh();
            if (view != null && view.isEnglishTab()) updateEnglishSuggestions();
        } catch (Exception ignored) {
        }
    }
}

