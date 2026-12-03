package com.huazhou.ime;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.os.Bundle;
import android.provider.Settings;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.ViewGroup;
import android.view.inputmethod.InputMethodManager;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.ScrollView;
import android.widget.TextView;
import android.widget.Toast;

import java.io.File;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.util.List;

/** 安装引导页：启用输入法、切换输入法、试打、导出字体。 */
public class SetupActivity extends Activity {

    private float d;
    private PrefsContext userCtx;
    private LinearLayout userBox;
    private Typeface hzFont;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        d = getResources().getDisplayMetrics().density;
        try {
            hzFont = Typeface.createFromAsset(getAssets(), "hzfont.ttf");
        } catch (Exception ignored) {
        }

        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(0xFFF4F5F7);
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(px(20), px(24), px(20), px(32));
        scroll.addView(root, new ScrollView.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView title = new TextView(this);
        String ver = "";
        try {
            ver = "  v" + getPackageManager().getPackageInfo(getPackageName(), 0).versionName;
        } catch (Exception ignored) {
        }
        title.setText("化州文输入法" + ver);
        title.setTextSize(TypedValue.COMPLEX_UNIT_SP, 26);
        title.setTextColor(0xFF11324D);
        title.setTypeface(Typeface.DEFAULT_BOLD);
        root.addView(title);

        TextView sub = new TextView(this);
        sub.setText("键盘键帽直接用 fa1zau4 化州文字母。敲拉丁拼音、选 1-6 声调，候选里挑字上屏；"
                + "「符号」页有中文标点、英文标点、数字九宫格、字母表、常用表情和剪贴历史。"
                + "英文页会按已敲字母联想常用英语词，空前缀时还给常用短句。共收录 "
                + syllableCount() + " 个带调音节、" + wordCount() + " 个词语（含粤语/普通话常用短语）、"
                + hanziCount() + " 个汉字候选、" + glossCount() + " 条释义。");
        sub.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        sub.setTextColor(0xFF5B6672);
        sub.setPadding(0, px(6), 0, px(18));
        root.addView(sub);

        root.addView(step("1", "启用输入法", "在系统设置里勾选「化州文输入法」", v -> {
            try {
                startActivity(new Intent(Settings.ACTION_INPUT_METHOD_SETTINGS));
            } catch (Exception e) {
                toast("打不开系统设置，请手动到 设置-语言与输入法 里启用");
            }
        }));

        root.addView(step("2", "切换到本输入法", "在任意输入框长按，或点下面的按钮选择", v -> {
            InputMethodManager imm = (InputMethodManager) getSystemService(INPUT_METHOD_SERVICE);
            if (imm != null) imm.showInputMethodPicker();
        }));

        root.addView(sectionTitle("键盘背景"));

        TextView themeNote = new TextView(this);
        themeNote.setText("默认跟随手机的深色/浅色模式：手机开深色键盘就变黑，开浅色就变白。"
                + "也可以在这里固定成黑色或白色；键盘「更多」页的「主题」键可以快速循环切换。"
                + "键盘用上浅下深的渐变、圆角键帽和细描边，深浅色都保留立体感。");
        themeNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        themeNote.setTextColor(0xFF5B6672);
        themeNote.setPadding(0, 0, 0, px(8));
        root.addView(themeNote);

        RadioGroup themeGroup = new RadioGroup(this);
        themeGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] themeNames = {"跟随系统", "黑色", "白色"};
        int[] themeValues = {Appearance.AUTO, Appearance.BLACK, Appearance.WHITE};
        for (int i = 0; i < themeNames.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(2000 + i);
            rb.setText(themeNames[i]);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            rb.setTextColor(0xFF1B1F24);
            rb.setTag(themeValues[i]);
            themeGroup.addView(rb, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        int cur = Appearance.mode(this);
        for (int i = 0; i < themeValues.length; i++) {
            if (themeValues[i] == cur) themeGroup.check(2000 + i);
        }
        themeGroup.setOnCheckedChangeListener((group, id) -> {
            int mode = (Integer) group.findViewById(id).getTag();
            Appearance.setMode(this, mode);
            toast("键盘背景已设为「" + Appearance.label(mode) + "」，重新打开键盘生效");
        });
        root.addView(themeGroup);

        root.addView(sectionTitle("键盘配色"));

        TextView accentNote = new TextView(this);
        accentNote.setText("只改按键强调色，不影响黑/白背景。靛蓝最稳，青瓷偏清透，暖砂偏暖；"
                + "声调排、底部功能键和回车会跟着变色。");
        accentNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        accentNote.setTextColor(0xFF5B6672);
        accentNote.setPadding(0, 0, 0, px(8));
        root.addView(accentNote);

        RadioGroup accentGroup = new RadioGroup(this);
        accentGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] accentNames = {"靛蓝", "青瓷", "暖砂"};
        int[] accentValues = {Appearance.ACCENT_INDIGO, Appearance.ACCENT_JADE, Appearance.ACCENT_AMBER};
        for (int i = 0; i < accentNames.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(2200 + i);
            rb.setText(accentNames[i]);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            rb.setTextColor(0xFF1B1F24);
            rb.setTag(accentValues[i]);
            accentGroup.addView(rb, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        int curAccent = Appearance.accent(this);
        for (int i = 0; i < accentValues.length; i++) {
            if (accentValues[i] == curAccent) accentGroup.check(2200 + i);
        }
        accentGroup.setOnCheckedChangeListener((group, id) -> {
            int a = (Integer) group.findViewById(id).getTag();
            Appearance.setAccent(this, a);
            toast("键盘配色已设为「" + Appearance.accentLabel(a) + "」，重新打开键盘生效");
        });
        root.addView(accentGroup);

        root.addView(sectionTitle("键盘手感"));

        TextView feelNote = new TextView(this);
        feelNote.setText("键盘高度：紧凑适合小屏/单手，宽松键更好按但占屏幕。"
                + "按键震动默认打开，系统触感关闭时不会震；不喜欢可以关掉。"
                + "回车键短按跟随输入框（搜索/发送/完成），长按强制换行。");
        feelNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        feelNote.setTextColor(0xFF5B6672);
        feelNote.setPadding(0, 0, 0, px(8));
        root.addView(feelNote);

        RadioGroup heightGroup = new RadioGroup(this);
        heightGroup.setOrientation(RadioGroup.HORIZONTAL);
        String[] heightNames = {"紧凑", "标准", "宽松"};
        int[] heightValues = {Appearance.HEIGHT_COMPACT, Appearance.HEIGHT_NORMAL, Appearance.HEIGHT_LARGE};
        for (int i = 0; i < heightNames.length; i++) {
            RadioButton rb = new RadioButton(this);
            rb.setId(2100 + i);
            rb.setText(heightNames[i]);
            rb.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
            rb.setTextColor(0xFF1B1F24);
            rb.setTag(heightValues[i]);
            heightGroup.addView(rb, new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        }
        int curHeight = Appearance.keyHeight(this);
        for (int i = 0; i < heightValues.length; i++) {
            if (heightValues[i] == curHeight) heightGroup.check(2100 + i);
        }
        heightGroup.setOnCheckedChangeListener((group, id) -> {
            int h = (Integer) group.findViewById(id).getTag();
            Appearance.setKeyHeight(this, h);
            toast("键盘高度已设为「" + Appearance.keyHeightLabel(h) + "」，重新打开键盘生效");
        });
        root.addView(heightGroup);

        CheckBox haptic = new CheckBox(this);
        haptic.setText("按键震动");
        haptic.setTextSize(TypedValue.COMPLEX_UNIT_SP, 14);
        haptic.setTextColor(0xFF1B1F24);
        haptic.setChecked(Appearance.haptic(this));
        haptic.setOnCheckedChangeListener((buttonView, checked) -> {
            Appearance.setHaptic(this, checked);
            toast(checked ? "按键震动已打开" : "按键震动已关闭");
        });
        root.addView(haptic);

        root.addView(sectionTitle("自造词"));

        TextView userNote = new TextView(this);
        userNote.setText("输入法会把连着打两次的词自动收进来，也可以在键盘上点「存词」。"
                + "这里能查看和删除学错的词；删除后重新点输入框生效。");
        userNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        userNote.setTextColor(0xFF5B6672);
        userNote.setPadding(0, 0, 0, px(8));
        root.addView(userNote);

        userCtx = new PrefsContext(this);
        userBox = new LinearLayout(this);
        userBox.setOrientation(LinearLayout.VERTICAL);
        root.addView(userBox);
        renderUserWords();

        Button clearUsers = new Button(this);
        clearUsers.setText("清空全部自造词");
        clearUsers.setAllCaps(false);
        clearUsers.setOnClickListener(v -> confirmClearUsers());
        root.addView(clearUsers, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        root.addView(sectionTitle("试打"));

        EditText test = new EditText(this);
        test.setHint("在这里试打：ba4、ngo5、tui2");
        test.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
        test.setMinLines(3);
        test.setGravity(Gravity.TOP | Gravity.START);
        test.setBackground(round(0xFFFFFFFF, 12));
        test.setPadding(px(14), px(12), px(14), px(12));
        test.setLayoutParams(new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        root.addView(test);

        root.addView(sectionTitle("字体"));

        TextView fontNote = new TextView(this);
        fontNote.setText("化州文字形在字体文件里。本 APK 已内置该字体，键盘和候选栏可直接显示；"
                + "若要把化州文粘到别的 App 里也显示正常，需要把字体装进手机系统（部分品牌机支持）。"
                + "点下面按钮可把字体导出到文件。");
        fontNote.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
        fontNote.setTextColor(0xFF5B6672);
        fontNote.setPadding(0, 0, 0, px(10));
        root.addView(fontNote);

        Button export = new Button(this);
        export.setText("导出字体 hzfont.ttf");
        export.setAllCaps(false);
        export.setOnClickListener(v -> exportFont());
        root.addView(export, new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setContentView(scroll);
    }

    private void renderUserWords() {
        if (userBox == null || userCtx == null) return;
        userBox.removeAllViews();
        List<String[]> list = userCtx.userWords(null);
        if (list.isEmpty()) {
            TextView empty = new TextView(this);
            empty.setText("还没有自造词。连着打同一个组合两次会自动收录。");
            empty.setTextSize(TypedValue.COMPLEX_UNIT_SP, 13);
            empty.setTextColor(0xFF8A94A0);
            empty.setPadding(px(4), px(2), 0, px(6));
            userBox.addView(empty);
            return;
        }
        for (String[] w : list) {
            final String pron = w[0];
            final String glyph = w[1];
            LinearLayout row = new LinearLayout(this);
            row.setOrientation(LinearLayout.HORIZONTAL);
            row.setGravity(Gravity.CENTER_VERTICAL);
            row.setBackground(round(0xFFFFFFFF, 10));
            row.setPadding(px(10), px(4), px(6), px(4));
            LinearLayout.LayoutParams rlp = new LinearLayout.LayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
            rlp.bottomMargin = px(6);
            row.setLayoutParams(rlp);

            TextView g = new TextView(this);
            g.setText(glyph);
            if (hzFont != null && !Dict.isHanziText(glyph)) g.setTypeface(hzFont);
            g.setTextSize(TypedValue.COMPLEX_UNIT_SP, 18);
            g.setTextColor(0xFF1B1F24);
            row.addView(g);

            TextView p = new TextView(this);
            p.setText("  " + pron + "  " + w[2] + "次");
            p.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11);
            p.setTextColor(0xFF6B7480);
            p.setLayoutParams(new LinearLayout.LayoutParams(0,
                    ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
            row.addView(p);

            Button del = new Button(this);
            del.setText("删除");
            del.setAllCaps(false);
            del.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            del.setOnClickListener(v -> {
                userCtx.removeUserWord(pron, glyph);
                renderUserWords();
                toast("已删除该自造词");
            });
            row.addView(del);
            userBox.addView(row);
        }
    }

    private void confirmClearUsers() {
        new AlertDialog.Builder(this)
                .setMessage("清空全部自造词？已收录的词都会删掉。")
                .setNegativeButton("取消", null)
                .setPositiveButton("清空", (dialog, which) -> {
                    userCtx.clearUserWords();
                    renderUserWords();
                    toast("自造词已清空");
                })
                .show();
    }

    private int hanziCount() {
        int n = 0;
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(getAssets().open("dict.tsv"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\\t", -1);
                if (p.length >= 3) n += p[2].length();
            }
            r.close();
        } catch (Exception ignored) {
        }
        return n;
    }

    private int glossCount() {
        int n = 0;
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(getAssets().open("dict.tsv"), "UTF-8"));
            String line;
            while ((line = r.readLine()) != null) {
                String[] p = line.split("\\t", -1);
                if (p.length >= 4 && !p[3].isEmpty()) n++;
            }
            r.close();
        } catch (Exception ignored) {
        }
        return n;
    }

    private int wordCount() {
        int n = 0;
        n += countLines("words.tsv");
        n += countLines("corpus.tsv");
        return n;
    }

    private int countLines(String asset) {
        int n = 0;
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(getAssets().open(asset), "UTF-8"));
            while (r.readLine() != null) n++;
            r.close();
        } catch (Exception ignored) {
        }
        return n;
    }

    private int syllableCount() {
        int n = 0;
        try {
            java.io.BufferedReader r = new java.io.BufferedReader(
                    new java.io.InputStreamReader(getAssets().open("dict.tsv"), "UTF-8"));
            while (r.readLine() != null) n++;
            r.close();
        } catch (Exception ignored) {
        }
        return n;
    }

    private void exportFont() {
        try {
            File dir = getExternalFilesDir(null);
            if (dir == null) dir = getFilesDir();
            File out = new File(dir, "hzfont.ttf");
            InputStream in = getAssets().open("hzfont.ttf");
            FileOutputStream fos = new FileOutputStream(out);
            byte[] buf = new byte[1 << 16];
            int n;
            while ((n = in.read(buf)) > 0) fos.write(buf, 0, n);
            fos.close();
            in.close();
            toast("已导出：" + out.getAbsolutePath());
        } catch (Exception e) {
            toast("导出失败：" + e.getMessage());
        }
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_LONG).show();
    }

    private interface Click {
        void onClick(android.view.View v);
    }

    private ViewGroup step(String num, String title, String desc, Click click) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.HORIZONTAL);
        box.setBackground(round(0xFFFFFFFF, 14));
        box.setPadding(px(14), px(14), px(14), px(14));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = px(10);
        box.setLayoutParams(lp);
        box.setOnClickListener(click::onClick);

        TextView badge = new TextView(this);
        badge.setText(num);
        badge.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        badge.setTextColor(0xFFFFFFFF);
        badge.setGravity(Gravity.CENTER);
        badge.setBackground(round(0xFF2E6DB4, 20));
        LinearLayout.LayoutParams blp = new LinearLayout.LayoutParams(px(30), px(30));
        blp.rightMargin = px(12);
        box.addView(badge, blp);

        LinearLayout col = new LinearLayout(this);
        col.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(this);
        t.setText(title);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 16);
        t.setTextColor(0xFF1B1F24);
        t.setTypeface(Typeface.DEFAULT_BOLD);
        col.addView(t);
        TextView s = new TextView(this);
        s.setText(desc);
        s.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        s.setTextColor(0xFF6B7480);
        col.addView(s);
        box.addView(col);
        return box;
    }

    private TextView sectionTitle(String s) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
        t.setTextColor(0xFF8A94A0);
        t.setPadding(0, px(18), 0, px(8));
        return t;
    }

    private GradientDrawable round(int color, float radiusDp) {
        GradientDrawable g = new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(radiusDp * d);
        return g;
    }

    private int px(float dp) {
        return Math.round(dp * d);
    }
}
