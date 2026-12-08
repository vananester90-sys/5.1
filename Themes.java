package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Color;

public final class Themes {
    public static final int BG = 0, PANEL = 1, ACCENT = 2, TEXT = 3, MUTED = 4, BTN = 5;
    public static final String[] NAMES = {"Mint", "Violet", "Crimson", "Ocean", "Light", "Sunset",
        "Toxic", "Mono", "Gold", "Neon Pink", "RAINBOW", "GRADIENT"};
    public static final int RAINBOW = 10, GRADIENT = 11;
    public static final String[] STYLE_NAMES = {"Classic", "Flat", "Glass", "Neon"};
    public static final int[] GRAD = {Color.rgb(255, 60, 200), Color.rgb(60, 140, 255)};
    private static final int[][] T = {
        {Color.rgb(8, 10, 17), Color.rgb(22, 27, 40), Color.rgb(0, 214, 170), Color.WHITE, Color.rgb(150, 164, 184), Color.rgb(5, 15, 20)},
        {Color.rgb(12, 8, 22), Color.rgb(30, 22, 48), Color.rgb(168, 110, 255), Color.WHITE, Color.rgb(170, 160, 195), Color.rgb(15, 5, 30)},
        {Color.rgb(16, 8, 10), Color.rgb(38, 20, 24), Color.rgb(255, 70, 90), Color.WHITE, Color.rgb(190, 160, 165), Color.rgb(25, 5, 8)},
        {Color.rgb(6, 12, 24), Color.rgb(16, 30, 52), Color.rgb(50, 160, 255), Color.WHITE, Color.rgb(150, 170, 200), Color.rgb(3, 10, 22)},
        {Color.rgb(238, 241, 246), Color.WHITE, Color.rgb(0, 150, 120), Color.rgb(20, 26, 36), Color.rgb(100, 110, 125), Color.WHITE},
        {Color.rgb(20, 8, 6), Color.rgb(44, 22, 16), Color.rgb(255, 140, 50), Color.WHITE, Color.rgb(200, 170, 150), Color.rgb(30, 10, 5)},
        {Color.rgb(8, 14, 6), Color.rgb(20, 34, 16), Color.rgb(150, 255, 40), Color.WHITE, Color.rgb(160, 190, 150), Color.rgb(8, 18, 4)},
        {Color.rgb(10, 10, 10), Color.rgb(28, 28, 28), Color.rgb(220, 220, 220), Color.WHITE, Color.rgb(150, 150, 150), Color.rgb(10, 10, 10)},
        {Color.rgb(16, 13, 6), Color.rgb(38, 32, 16), Color.rgb(255, 200, 50), Color.WHITE, Color.rgb(190, 175, 140), Color.rgb(25, 18, 3)},
        {Color.rgb(14, 6, 16), Color.rgb(36, 16, 40), Color.rgb(255, 70, 200), Color.WHITE, Color.rgb(190, 150, 190), Color.rgb(30, 5, 28)}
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
        if (i < T.length) return T[i];
        int[] base = T[1].clone();
        base[ACCENT] = (i == RAINBOW) ? rainbow(0f) : GRAD[0];
        return base;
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
