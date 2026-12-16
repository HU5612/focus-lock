package com.focuslock.app;

import android.content.Context;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public final class Fmt {

    private Fmt() {}

    /** 毫秒 -> 00:00 或 1:00:00 */
    public static String time(long ms) {
        long t = Math.max(0L, ms) / 1000L;
        long h = t / 3600L;
        long m = (t % 3600L) / 60L;
        long s = t % 60L;
        if (h > 0) return String.format(Locale.US, "%d:%02d:%02d", h, m, s);
        return String.format(Locale.US, "%02d:%02d", m, s);
    }

    public static String stamp(long ts) {
        SimpleDateFormat f = new SimpleDateFormat("M/d HH:mm", Locale.CHINA);
        return f.format(new Date(ts));
    }

    public static int dp(Context c, float v) {
        return (int) (v * c.getResources().getDisplayMetrics().density + 0.5f);
    }

    /** 只保留文字和数字，用来比较抄写是否一致 */
    public static String key(String s) {
        if (s == null) return "";
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char ch = s.charAt(i);
            if (Character.isLetterOrDigit(ch)) sb.append(ch);
        }
        return sb.toString();
    }

    public static int chars(String s) {
        return key(s).length();
    }
}
