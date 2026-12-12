package com.noor.app;

import java.util.ArrayList;
import java.util.List;

/** The pure part of the fasting page: how many Ramadan days a month of a given length yields. */
public final class FastingLogic {

    private FastingLogic() { }

    /** Ramadan is a whole month, so its day count is whatever the calendar says for that year. */
    public static List<Integer> ramadanDays(int monthLength) {
        List<Integer> days = new ArrayList<>();
        int len = monthLength < 1 ? 0 : (monthLength > 31 ? 31 : monthLength);
        for (int d = 1; d <= len; d++) days.add(d);
        return days;
    }

    public static String ramadanNote(int day, int monthLength) {
        return "الشهر كله — يوم " + day + " من " + monthLength;
    }
}
