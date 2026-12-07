package com.wjsams.portablemegachest.util;

public final class CountFormat {
    private CountFormat() {}

    /** Compact count for UI: 999, 1.5k, 12k, 1.2M. */
    public static String compact(int value) {
        if (value < 0) {
            value = 0;
        }
        if (value < 1000) {
            return Integer.toString(value);
        }
        if (value < 10_000) {
            int tenths = value / 100;
            int whole = tenths / 10;
            int frac = tenths % 10;
            return frac == 0 ? whole + "k" : whole + "." + frac + "k";
        }
        if (value < 1_000_000) {
            return (value / 1000) + "k";
        }
        int tenths = value / 100_000;
        int whole = tenths / 10;
        int frac = tenths % 10;
        return frac == 0 ? whole + "M" : whole + "." + frac + "M";
    }

    public static String ratio(int current, int max) {
        return compact(current) + "/" + compact(max);
    }
}
