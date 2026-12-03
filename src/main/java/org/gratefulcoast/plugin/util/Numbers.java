package org.gratefulcoast.plugin.util;

import java.util.Locale;

public final class Numbers {

    private static final String[] SUFFIX = {"", "K", "M", "B", "T"};

    private Numbers() {}

    /** Under 10,000 shown in full; above that K, M, B, T; beyond a thousand trillion, scientific. */
    public static String compact(double value) {
        double abs = Math.abs(value);
        if (abs < 10_000.0) return String.format(Locale.ROOT, "%,.1f", value);
        if (abs >= 1e15) return String.format(Locale.ROOT, "%.2e", value);
        int i = 0;
        double scaled = abs;
        while (scaled >= 1_000.0) {
            scaled /= 1_000.0;
            i++;
        }
        if (Math.round(scaled * 100.0) >= 100_000L && i < SUFFIX.length - 1) {   // 999.999K -> 1.00M
            scaled /= 1_000.0;
            i++;
        }
        return String.format(Locale.ROOT, "%s%.2f%s", value < 0 ? "-" : "", scaled, SUFFIX[i]);
    }

    public static String compact(long value) {
        if (Math.abs(value) < 10_000L) return String.format(Locale.ROOT, "%,d", value);
        return compact((double) value);
    }

    /** a + b, clamped at the limits of long instead of wrapping around. */
    public static long addSaturating(long a, long b) {
        long r = a + b;
        if (((a ^ r) & (b ^ r)) < 0) return a < 0 ? Long.MIN_VALUE : Long.MAX_VALUE;
        return r;
    }
}