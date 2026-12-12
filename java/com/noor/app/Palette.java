package com.noor.app;

public final class Palette {
    public static boolean dark;
    public static int bg, surface, surfaceAlt, text, textMuted, textFaint;
    public static int primary, primaryDeep, gold, goldDeep, goldSoft;
    public static int divider, stroke, navBg, onPrimary, chipBg, overlay;
    /** The reading surface of the story page and the text on it. */
    public static int page, pageText;

    private Palette() {}

    public static void apply(boolean isDark) {
        dark = isDark;
        if (isDark) {
            bg = 0xFF071411; surface = 0xFF0E211B; surfaceAlt = 0xFF122A22;
            text = 0xFFF2EEE3; textMuted = 0xFFA7B8AD; textFaint = 0xFF6E8579;
            primary = 0xFF0F3128; primaryDeep = 0xFF071C17;
            gold = 0xFFD9B667; goldDeep = 0xFFB08F3E; goldSoft = 0xFF21352C;
            divider = 0xFF1C352B; stroke = 0xFF1F3A2F; navBg = 0xFF0A1B16;
            onPrimary = 0xFFF6F1E4; chipBg = 0xFF152C24; overlay = 0xCC06120E;
            page = 0xFF0E1A1D; pageText = 0xFFEDF2EF;
        } else {
            bg = 0xFFF8F5ED; surface = 0xFFFFFFFF; surfaceAlt = 0xFFF2EEE2;
            text = 0xFF12251D; textMuted = 0xFF6C7F75; textFaint = 0xFF98A79E;
            primary = 0xFF0B3B2E; primaryDeep = 0xFF062A20;
            gold = 0xFFB8892B; goldDeep = 0xFF8F6A1F; goldSoft = 0xFFF1E6CB;
            divider = 0xFFE7E0D0; stroke = 0xFFEDE7D7; navBg = 0xFFFFFFFF;
            onPrimary = 0xFFF8F4E9; chipBg = 0xFFF3EFE3; overlay = 0xCC071411;
            page = 0xFFFDFBF3; pageText = 0xFF16241D;
        }
    }
}
