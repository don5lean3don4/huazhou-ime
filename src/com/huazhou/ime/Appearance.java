package com.huazhou.ime;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

/** 键盘外观与手感设置：背景模式、键盘高度、按键震动。 */
public final class Appearance {

    public static final int AUTO = 0;
    public static final int BLACK = 1;
    public static final int WHITE = 2;

    public static final int HEIGHT_COMPACT = 0;
    public static final int HEIGHT_NORMAL = 1;
    public static final int HEIGHT_LARGE = 2;

    public static final int ACCENT_INDIGO = 0;
    public static final int ACCENT_JADE = 1;
    public static final int ACCENT_AMBER = 2;

    private static final String FILE = "hz_settings";
    private static final String KEY = "bg_mode";
    private static final String KEY_HEIGHT = "key_height";
    private static final String KEY_HAPTIC = "haptic";
    private static final String KEY_ACCENT = "accent";

    private Appearance() {
    }

    public static int mode(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
            int m = sp.getInt(KEY, AUTO);
            return (m == BLACK || m == WHITE) ? m : AUTO;
        } catch (Exception e) {
            return AUTO;
        }
    }

    public static void setMode(Context c, int mode) {
        try {
            c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY, mode).apply();
        } catch (Exception ignored) {
        }
    }

    public static boolean isDark(Context c) {
        int m = mode(c);
        if (m == BLACK) return true;
        if (m == WHITE) return false;
        int ui = c.getResources().getConfiguration().uiMode & Configuration.UI_MODE_NIGHT_MASK;
        return ui == Configuration.UI_MODE_NIGHT_YES;
    }

    public static String label(int mode) {
        if (mode == BLACK) return "黑色";
        if (mode == WHITE) return "白色";
        return "跟随系统";
    }

    public static int keyHeight(Context c) {
        try {
            SharedPreferences sp = c.getSharedPreferences(FILE, Context.MODE_PRIVATE);
            int h = sp.getInt(KEY_HEIGHT, HEIGHT_NORMAL);
            return (h == HEIGHT_COMPACT || h == HEIGHT_LARGE) ? h : HEIGHT_NORMAL;
        } catch (Exception e) {
            return HEIGHT_NORMAL;
        }
    }

    public static void setKeyHeight(Context c, int height) {
        try {
            c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY_HEIGHT, height).apply();
        } catch (Exception ignored) {
        }
    }

    /** 键高缩放系数；候选栏和顶部拼音栏不跟着缩放，避免候选被挤掉。 */
    public static float keyScale(Context c) {
        int h = keyHeight(c);
        if (h == HEIGHT_COMPACT) return 0.86f;
        if (h == HEIGHT_LARGE) return 1.14f;
        return 1.0f;
    }

    public static String keyHeightLabel(int height) {
        if (height == HEIGHT_COMPACT) return "紧凑";
        if (height == HEIGHT_LARGE) return "宽松";
        return "标准";
    }

    /** 默认开：系统触感关闭时 performHapticFeedback 不会震。 */
    public static boolean haptic(Context c) {
        try {
            return c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                    .getBoolean(KEY_HAPTIC, true);
        } catch (Exception e) {
            return true;
        }
    }

    public static void setHaptic(Context c, boolean on) {
        try {
            c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putBoolean(KEY_HAPTIC, on).apply();
        } catch (Exception ignored) {
        }
    }

    public static int accent(Context c) {
        try {
            int a = c.getSharedPreferences(FILE, Context.MODE_PRIVATE)
                    .getInt(KEY_ACCENT, ACCENT_INDIGO);
            return (a == ACCENT_JADE || a == ACCENT_AMBER) ? a : ACCENT_INDIGO;
        } catch (Exception e) {
            return ACCENT_INDIGO;
        }
    }

    public static void setAccent(Context c, int accent) {
        try {
            c.getSharedPreferences(FILE, Context.MODE_PRIVATE).edit().putInt(KEY_ACCENT, accent).apply();
        } catch (Exception ignored) {
        }
    }

    public static String accentLabel(int accent) {
        if (accent == ACCENT_JADE) return "青瓷";
        if (accent == ACCENT_AMBER) return "暖砂";
        return "靛蓝";
    }
}
