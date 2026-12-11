package com.noor.app;

import android.content.Context;
import android.graphics.Typeface;

public final class Fonts {
    private static Typeface ui, uiBold, uiLight, quran, quranBold, story;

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
        if (quran == null) quran = Typeface.createFromAsset(c.getAssets(), "fonts/ScheherazadeNew-Regular.ttf");
        return quran;
    }

    /** Bold system Arabic face (same family WhatsApp uses) for the stories screens. */
    public static Typeface story(Context c) {
        if (story == null) story = Typeface.create("sans-serif", Typeface.BOLD);
        return story;
    }

    public static Typeface quranBold(Context c) {
        if (quranBold == null) quranBold = Typeface.createFromAsset(c.getAssets(), "fonts/ScheherazadeNew-Bold.ttf");
        return quranBold;
    }
}
