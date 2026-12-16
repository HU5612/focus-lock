package com.focuslock.app;

/** 三档难度的全部参数，集中在这里改。 */
public final class Rules {

    private Rules() {}

    public static int waitSec(String s) {
        return "iron".equals(s) ? 90 : ("gentle".equals(s) ? 15 : 45);
    }

    public static int cooldownSec(String s) {
        return "iron".equals(s) ? 75 : ("gentle".equals(s) ? 20 : 45);
    }

    public static int holdSec(String s) {
        return "iron".equals(s) ? 12 : ("gentle".equals(s) ? 4 : 8);
    }

    public static int penaltyMin(String s) {
        return "iron".equals(s) ? 20 : ("gentle".equals(s) ? 0 : 10);
    }

    public static String name(String s) {
        return "iron".equals(s) ? "铁壁" : ("gentle".equals(s) ? "温和" : "标准");
    }

    public static String desc(String s) {
        if ("iron".equals(s)) return "冷静期 90 秒、冷却 75 秒、按住 12 秒。每次提前解锁都会脱一层皮。";
        if ("gentle".equals(s)) return "冷静期 15 秒，代价轻。但借口会被永久存档。";
        return "冷静期 45 秒、冷却 45 秒，必须写下非走不可的理由。下次锁定自动加时 10 分钟。";
    }
}
