package com.huazhou.ime;

import android.content.Context;
import android.graphics.Typeface;
import android.graphics.fonts.Font;
import android.graphics.fonts.FontFamily;
import android.os.Build;

/**
 * 字体装配：化州文字形用自带 hzfont.ttf，
 * 汉字用随包的开源字体 hzhanzi.otf（思源黑体子集，SIL OFL 1.1）。
 * API 29 以下没有 CustomFallbackBuilder，退回旧行为（汉字用系统字体）。
 */
public final class Fonts {

    private static Typeface cached;

    private Fonts() {}

    public static synchronized Typeface load(Context ctx) {
        if (cached != null) return cached;
        Typeface base;
        try {
            base = Typeface.createFromAsset(ctx.getAssets(), "hzfont.ttf");
        } catch (Throwable t) {
            return Typeface.DEFAULT;
        }
        cached = base;
        if (Build.VERSION.SDK_INT < 29) return cached;
        try {
            FontFamily baseFam = new FontFamily.Builder(
                    new Font.Builder(ctx.getAssets(), "hzfont.ttf").build()
            ).build();
            FontFamily hanziFam = new FontFamily.Builder(
                    new Font.Builder(ctx.getAssets(), "hzhanzi.otf").build()
            ).build();
            cached = new Typeface.CustomFallbackBuilder(baseFam)
                    .addCustomFallback(hanziFam)
                    .build();
        } catch (Throwable t) {
            cached = base;
        }
        return cached;
    }
}