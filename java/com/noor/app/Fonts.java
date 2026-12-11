package com.noor.app;

import android.content.Context;
import android.graphics.Typeface;

public final class Fonts {
    private static Typeface ui, uiBold, uiLight, quran, quranBold;

    private Fonts() {}

    public static Typeface ui(Context c) {
        if (ui == null) ui = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Regular.ttf");
        return ui;
    }

    public static Typeface uiBold(Context c) {
        if (uiBold == null) uiBold = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Bold.ttf");
        return uiBold;
    }

    public static Typeface uiLight(Context c) {
        if (uiLight == null) uiLight = Typeface.createFromAsset(c.getAssets(), "fonts/Tajawal-Light.ttf");
        return uiLight;
    }

    public static Typeface quran(Context c) {
        if (quran == null) quran = Typeface.createFromAsset(c.getAssets(), "fonts/Amiri-Regular.ttf");
        return quran;
    }

    public static Typeface quranBold(Context c) {
        if (quranBold == null) quranBold = Typeface.createFromAsset(c.getAssets(), "fonts/Amiri-Bold.ttf");
        return quranBold;
    }
}
