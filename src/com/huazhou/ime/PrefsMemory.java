package com.huazhou.ime;

import android.content.Context;
import android.content.SharedPreferences;

/** 用 SharedPreferences 保存记忆，卸载前一直有效。 */
public class PrefsMemory implements Memory {

    private static final String FILE = "hz_memory";
    private final SharedPreferences sp;

    public PrefsMemory(Context ctx) {
        sp = ctx.getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    @Override
    public int score(String key) {
        if (key == null) return 0;
        try {
            return sp.getInt(key, 0);
        } catch (Exception e) {
            return 0;
        }
    }

    @Override
    public void bump(String key) {
        if (key == null) return;
        try {
            sp.edit().putInt(key, Math.min(9999, score(key) + 1)).apply();
        } catch (Exception ignored) {
        }
    }
}
