# -*- coding: utf-8 -*-
"""v5.1：回车键永远换行；去掉会惹麻烦的 performEditorAction / getTextBeforeCursor；
   输入法回调里加防御性 try/catch，避免一按就闪退。"""
import pathlib

ROOT = pathlib.Path(__file__).resolve().parent.parent
SVC = ROOT / "src" / "com" / "huazhou" / "ime" / "HzImeService.java"
VIEW = ROOT / "src" / "com" / "huazhou" / "ime" / "ImeView.java"

s = SVC.read_text(encoding="utf-8")

old_enter = s[s.index("    @Override\n    public void onEnter() {"):s.index("    @Override\n    public void onPunct(String s) {")]
new_enter = '''    @Override
    public void onEnter() {
        // 回车键就是换行：先把没上屏的拼音上屏，再插一个换行
        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic == null) return;
            if (buffer.length() > 0) {
                ic.commitText(buffer.toString(), 1);
                buffer.setLength(0);
                refresh();
            }
            ic.commitText("\\n", 1);
        } catch (Exception ignored) {
            // 某些输入框的 InputConnection 会抛异常，吞掉，别让输入法崩
        }
    }

'''
s = s.replace(old_enter, new_enter)

# refresh 里去掉 updateEnterKey，并给 InputConnection 调用加保护
old_refresh = '''        InputConnection ic = getCurrentInputConnection();
        if (ic != null) {
            if (buffer.length() == 0) ic.finishComposingText();
            else ic.setComposingText(buffer.toString(), 1);
        }
        updateEnterKey();'''
new_refresh = '''        try {
            InputConnection ic = getCurrentInputConnection();
            if (ic != null) {
                if (buffer.length() == 0) ic.finishComposingText();
                else ic.setComposingText(buffer.toString(), 1);
            }
        } catch (Exception ignored) {
        }'''
assert old_refresh in s
s = s.replace(old_refresh, new_refresh)
SVC.write_text(s, encoding="utf-8")

v = VIEW.read_text(encoding="utf-8")
v = v.replace('    private TextView enterKey;\n', '')
v = v.replace('''        enterKey = key("回车", KEY_FUNC, TEXT, 13);
        enterKey.setOnClickListener(v -> cb.onEnter());
        r4.addView(enterKey, keyLp(1.4f));''',
              '''        TextView enter = key("回车", KEY_FUNC, TEXT, 13);
        enter.setOnClickListener(v -> cb.onEnter());
        r4.addView(enter, keyLp(1.4f));''')
start = v.index('    /** 输入框里有字时显示「确认」，没字时显示「回车」。 */')
end = v.index('    private View tabKey(String label, final int tabIndex) {')
v = v[:start] + v[end:]
VIEW.write_text(v, encoding="utf-8")

# 版本号
m = ROOT / "AndroidManifest.xml"
t = m.read_text(encoding="utf-8")
t = t.replace('android:versionCode="6"', 'android:versionCode="7"')
t = t.replace('android:versionName="5.0"', 'android:versionName="5.1"')
m.write_text(t, encoding="utf-8")

b = ROOT / "build.ps1"
u = b.read_text(encoding="utf-8")
u = u.replace("'--version-code', '6', '--version-name', '5.0'", "'--version-code', '7', '--version-name', '5.1'")
u = u.replace("huazhou-ime-v5.0.apk", "huazhou-ime-v5.1.apk")
b.write_text(u, encoding="utf-8")
print("patched to v5.1 / versionCode 7")
