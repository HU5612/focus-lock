package com.focuslock.app;

import android.content.Context;
import android.content.SharedPreferences;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.TimeZone;

/**
 * 所有状态都存在 SharedPreferences 里：
 * 会话（startAt / endAt / strict / violations）、统计、借口墙、历史。
 * 用绝对时间戳，杀进程、重启手机都不会丢。
 */
public final class SessionStore {

    private static final String PREF = "focuslock";

    private SessionStore() {}

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREF, Context.MODE_PRIVATE);
    }

    /* ==================== 会话 ==================== */

    public static long endAt(Context c) { return prefs(c).getLong("endAt", 0L); }

    public static long startAt(Context c) { return prefs(c).getLong("startAt", 0L); }

    public static long planned(Context c) { return prefs(c).getLong("planned", 0L); }

    public static String strict(Context c) { return prefs(c).getString("strict", "normal"); }

    public static int violations(Context c) { return prefs(c).getInt("violations", 0); }

    public static boolean isActive(Context c) {
        return endAt(c) > System.currentTimeMillis();
    }

    public static void start(Context c, long start, long end, long plannedMs, String strict) {
        prefs(c).edit()
                .putLong("startAt", start)
                .putLong("endAt", end)
                .putLong("planned", plannedMs)
                .putString("strict", strict)
                .putInt("violations", 0)
                .remove("excuse")
                .apply();
    }

    public static void addViolation(Context c) {
        SharedPreferences p = prefs(c);
        p.edit().putInt("violations", p.getInt("violations", 0) + 1).apply();
    }

    public static void clearSession(Context c) {
        prefs(c).edit()
                .remove("startAt").remove("endAt").remove("planned")
                .remove("strict").remove("violations").remove("excuse")
                .apply();
    }

    /* ==================== 结算 ==================== */

    public static void finish(Context c, String status, long actualMs, String excuse) {
        SharedPreferences p = prefs(c);
        long now = System.currentTimeMillis();
        String strict = p.getString("strict", "normal");

        if ("completed".equals(status)) {
            p.edit()
                    .putInt("completed", p.getInt("completed", 0) + 1)
                    .putLong("totalMs", p.getLong("totalMs", 0L) + Math.max(0L, actualMs))
                    .putInt("penalty", 0)
                    .apply();
            bumpStreak(c, now);
        } else {
            int add = Rules.penaltyMin(strict);
            p.edit()
                    .putInt("aborted", p.getInt("aborted", 0) + 1)
                    .putInt("streak", 0)
                    .remove("lastDay")
                    .putInt("penalty", Math.min(120, p.getInt("penalty", 0) + add))
                    .apply();
        }

        if (excuse != null && excuse.trim().length() > 0) {
            addExcuse(c, excuse.trim(), status);
        }
        addHistory(c, now, Math.max(0L, actualMs), status);
        clearSession(c);
    }

    private static void bumpStreak(Context c, long now) {
        SharedPreferences p = prefs(c);
        int today = dayIndex(now);
        int last = p.getInt("lastDay", -1);
        if (last == today) return;
        int streak = p.getInt("streak", 0);
        streak = (last == today - 1) ? streak + 1 : 1;
        p.edit().putInt("streak", streak).putInt("lastDay", today).apply();
    }

    private static int dayIndex(long ts) {
        long local = ts + TimeZone.getDefault().getOffset(ts);
        return (int) (local / 86400000L);
    }

    /* ==================== 统计 ==================== */

    public static int streak(Context c) { return prefs(c).getInt("streak", 0); }

    public static int completed(Context c) { return prefs(c).getInt("completed", 0); }

    public static int aborted(Context c) { return prefs(c).getInt("aborted", 0); }

    public static long totalMs(Context c) { return prefs(c).getLong("totalMs", 0L); }

    public static int penalty(Context c) { return prefs(c).getInt("penalty", 0); }

    public static void setPenalty(Context c, int v) { prefs(c).edit().putInt("penalty", v).apply(); }

    /* ==================== 借口墙 / 历史 ==================== */

    public static void addExcuse(Context c, String text, String outcome) {
        try {
            SharedPreferences p = prefs(c);
            JSONArray old = new JSONArray(p.getString("excuses", "[]"));
            JSONArray out = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("at", System.currentTimeMillis());
            o.put("text", text);
            o.put("outcome", outcome);
            out.put(o);
            for (int i = 0; i < old.length() && i < 29; i++) out.put(old.get(i));
            p.edit().putString("excuses", out.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static JSONArray excuses(Context c) {
        try {
            return new JSONArray(prefs(c).getString("excuses", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    private static void addHistory(Context c, long at, long ms, String status) {
        try {
            SharedPreferences p = prefs(c);
            JSONArray old = new JSONArray(p.getString("history", "[]"));
            JSONArray out = new JSONArray();
            JSONObject o = new JSONObject();
            o.put("at", at);
            o.put("ms", ms);
            o.put("status", status);
            out.put(o);
            for (int i = 0; i < old.length() && i < 19; i++) out.put(old.get(i));
            p.edit().putString("history", out.toString()).apply();
        } catch (Exception ignored) {
        }
    }

    public static JSONArray history(Context c) {
        try {
            return new JSONArray(prefs(c).getString("history", "[]"));
        } catch (Exception e) {
            return new JSONArray();
        }
    }

    public static void resetAll(Context c) {
        prefs(c).edit().clear().apply();
    }
}
