package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Color;

public final class Themes {
    public static final int BG = 0, PANEL = 1, ACCENT = 2, TEXT = 3, MUTED = 4, BTN = 5;
    public static final String[] NAMES = {
        "Mint", "Violet", "Crimson", "Ocean", "Light", "Sunset", "Toxic", "Mono",
        "Gold", "Neon Pink", "RAINBOW", "GRADIENT", "Ice Blue", "Cyber Purple",
        "Emerald", "Ruby", "Amber", "Arctic", "Lava", "Sakura", "Deep Space",
        "Lime", "Copper", "Midnight"
    };
    public static final int RAINBOW = 10, GRADIENT = 11;
    public static final String[] STYLE_NAMES = {"Classic", "Flat", "Glass", "Neon"};
    public static final int[] GRAD = {Color.rgb(255, 60, 200), Color.rgb(60, 140, 255)};
    private static final int[][] T = {
        {Color.rgb(8,10,17), Color.rgb(22,27,40), Color.rgb(0,214,170), Color.rgb(255,255,255), Color.rgb(150,164,184), Color.rgb(5,15,20)},
        {Color.rgb(12,8,22), Color.rgb(30,22,48), Color.rgb(168,110,255), Color.rgb(255,255,255), Color.rgb(170,160,195), Color.rgb(15,5,30)},
        {Color.rgb(16,8,10), Color.rgb(38,20,24), Color.rgb(255,70,90), Color.rgb(255,255,255), Color.rgb(190,160,165), Color.rgb(25,5,8)},
        {Color.rgb(6,12,24), Color.rgb(16,30,52), Color.rgb(50,160,255), Color.rgb(255,255,255), Color.rgb(150,170,200), Color.rgb(3,10,22)},
        {Color.rgb(238,241,246), Color.rgb(255,255,255), Color.rgb(0,150,120), Color.rgb(20,26,36), Color.rgb(100,110,125), Color.rgb(255,255,255)},
        {Color.rgb(20,8,6), Color.rgb(44,22,16), Color.rgb(255,140,50), Color.rgb(255,255,255), Color.rgb(200,170,150), Color.rgb(30,10,5)},
        {Color.rgb(8,14,6), Color.rgb(20,34,16), Color.rgb(150,255,40), Color.rgb(255,255,255), Color.rgb(160,190,150), Color.rgb(8,18,4)},
        {Color.rgb(10,10,10), Color.rgb(28,28,28), Color.rgb(220,220,220), Color.rgb(255,255,255), Color.rgb(150,150,150), Color.rgb(10,10,10)},
        {Color.rgb(16,13,6), Color.rgb(38,32,16), Color.rgb(255,200,50), Color.rgb(255,255,255), Color.rgb(190,175,140), Color.rgb(25,18,3)},
        {Color.rgb(14,6,16), Color.rgb(36,16,40), Color.rgb(255,70,200), Color.rgb(255,255,255), Color.rgb(190,150,190), Color.rgb(30,5,28)},
        {Color.rgb(5,14,24), Color.rgb(16,38,58), Color.rgb(70,210,255), Color.rgb(255,255,255), Color.rgb(155,195,215), Color.rgb(4,18,30)},
        {Color.rgb(16,8,30), Color.rgb(38,18,64), Color.rgb(190,110,255), Color.rgb(255,255,255), Color.rgb(190,165,215), Color.rgb(20,8,35)},
        {Color.rgb(5,20,15), Color.rgb(15,45,32), Color.rgb(40,230,145), Color.rgb(255,255,255), Color.rgb(145,195,170), Color.rgb(4,22,15)},
        {Color.rgb(25,6,16), Color.rgb(55,15,32), Color.rgb(255,55,105), Color.rgb(255,255,255), Color.rgb(205,155,170), Color.rgb(30,5,18)},
        {Color.rgb(25,17,5), Color.rgb(55,38,12), Color.rgb(255,175,45), Color.rgb(255,255,255), Color.rgb(205,180,140), Color.rgb(30,20,5)},
        {Color.rgb(7,18,28), Color.rgb(18,42,60), Color.rgb(105,225,255), Color.rgb(255,255,255), Color.rgb(160,195,210), Color.rgb(5,20,32)},
        {Color.rgb(28,8,5), Color.rgb(62,18,8), Color.rgb(255,95,35), Color.rgb(255,255,255), Color.rgb(210,155,135), Color.rgb(35,8,4)},
        {Color.rgb(28,8,25), Color.rgb(58,20,50), Color.rgb(255,125,205), Color.rgb(255,255,255), Color.rgb(205,160,195), Color.rgb(32,8,28)},
        {Color.rgb(8,8,25), Color.rgb(20,20,55), Color.rgb(120,135,255), Color.rgb(255,255,255), Color.rgb(155,165,205), Color.rgb(8,8,32)},
        {Color.rgb(15,25,5), Color.rgb(35,55,12), Color.rgb(190,255,55), Color.rgb(255,255,255), Color.rgb(175,200,145), Color.rgb(18,28,5)},
        {Color.rgb(24,14,8), Color.rgb(52,32,20), Color.rgb(220,145,85), Color.rgb(255,255,255), Color.rgb(195,165,145), Color.rgb(28,16,10)},
        {Color.rgb(5,8,18), Color.rgb(15,20,38), Color.rgb(105,155,255), Color.rgb(255,255,255), Color.rgb(145,165,195), Color.rgb(5,8,22)},
        {Color.rgb(22,10,30), Color.rgb(45,20,58), Color.rgb(225,105,255), Color.rgb(255,255,255), Color.rgb(195,160,210), Color.rgb(25,8,32)},
        {Color.rgb(8,24,22), Color.rgb(18,48,42), Color.rgb(80,235,190), Color.rgb(255,255,255), Color.rgb(155,200,185), Color.rgb(8,28,24)}
    };

    private Themes() {}

    public static int rainbow(float offset) {
        float hue = (((System.currentTimeMillis() % 6000L) / 6000f) * 360f + offset) % 360f;
        return Color.HSVToColor(new float[]{hue, 0.85f, 1f});
    }

    public static int index(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("theme", 0) % NAMES.length;
    }

    public static int[] get(Context c) {
        int i = index(c);
        if (i == RAINBOW) {
            int[] base = T[1].clone();
            base[ACCENT] = rainbow(0f);
            return base;
        }
        if (i == GRADIENT) {
            int[] base = T[1].clone();
            base[ACCENT] = GRAD[0];
            return base;
        }
        return T[i % T.length];
    }

    public static void setIndex(Context c, int i) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit().putInt("theme", i % NAMES.length).apply();
    }

    public static void next(Context c) {
        setIndex(c, (index(c) + 1) % NAMES.length);
    }

    public static int styleIndex(Context c) {
        return c.getSharedPreferences("settings", Context.MODE_PRIVATE).getInt("mstyle", 0) % STYLE_NAMES.length;
    }

    public static void nextStyle(Context c) {
        c.getSharedPreferences("settings", Context.MODE_PRIVATE).edit()
            .putInt("mstyle", (styleIndex(c) + 1) % STYLE_NAMES.length).apply();
    }
}
