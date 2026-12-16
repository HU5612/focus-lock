package com.focuslock.app;

import java.util.Random;

/** 锁屏上的句子、第一重要抄的句子。改这里就能换文案。 */
public final class Quotes {

    private Quotes() {}

    private static final Random R = new Random();

    public static final String[] LOCK = {
            "你不是没有时间，你只是把时间给了别人。",
            "手机不会跑，但这一刻会。",
            "你锁住的不是手机，是那个总想逃走的自己。",
            "什么都不做，也算赢。",
            "现在的无聊，是大脑在重新学习安静。",
            "不必急着证明自己有多忙。",
            "还有一会儿。你比你以为的更能坐得住。",
            "如果你现在打开它，你打开的可能是同一个空。",
            "刚才是你自己把它锁上的。",
            "呼吸。数字在动，这就够了。"
    };

    public static final String[] SENTENCE = {
            "我锁上手机，是因为我不想再被自己说服一次。",
            "现在放下很容易，可我已经坚持到这里了。",
            "如果这件事真的紧急，明天处理也不会更糟。",
            "我不是在放弃手机，我是在选择接下来的自己。",
            "这一次，让我说了算。"
    };

    public static String pick(String[] arr) {
        return arr[R.nextInt(arr.length)];
    }

    public static String pickOther(String[] arr, String avoid) {
        String v = pick(arr);
        if (arr.length > 1 && v.equals(avoid)) {
            for (String s : arr) {
                if (!s.equals(avoid)) return s;
            }
        }
        return v;
    }
}
