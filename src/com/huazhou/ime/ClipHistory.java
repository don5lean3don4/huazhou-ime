package com.huazhou.ime;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.ArrayList;
import java.util.List;

/**
 * 最近剪贴板：只记录用户在本输入法里复制/粘贴过的文字，最多 8 条。
 * 存在 hz_clipboard 里，不联网、不上传。
 */
public final class ClipHistory {

    private static final String FILE = "hz_clipboard";
    private static final String PREFIX = "c";
    private static final int MAX = 8;
    private static final int MAX_CHARS = 2000;

    private ClipHistory() {
    }

    public static List<String> list(Context c) {
        List<String> out = new ArrayList<>();
        try {
            SharedPreferences sp = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
            for (int i = 0; i < MAX; i++) {
                String s = sp.getString(PREFIX + i, "");
                if (s != null && !s.isEmpty()) out.add(s);
            }
        } catch (Exception ignored) {
        }
        return out;
    }

    public static void add(Context c, String text) {
        if (text == null) return;
        String s = text.trim();
        if (s.isEmpty()) return;
        if (s.length() > MAX_CHARS) s = s.substring(0, MAX_CHARS);
        List<String> old = list(c);
        old.remove(s);
        old.add(0, s);
        while (old.size() > MAX) old.remove(old.size() - 1);
        save(c, old);
    }

    public static void remove(Context c, String text) {
        List<String> old = list(c);
        old.remove(text);
        save(c, old);
    }

    public static void clear(Context c) {
        try {
            c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().clear().apply();
        } catch (Exception ignored) {
        }
    }

    private static void save(Context c, List<String> list) {
        try {
            SharedPreferences.Editor e = c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit();
            e.clear();
            for (int i = 0; i < list.size() && i < MAX; i++) {
                e.putString(PREFIX + i, list.get(i));
            }
            e.apply();
        } catch (Exception ignored) {
        }
    }
}
