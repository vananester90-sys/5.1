package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.view.View;

/** Цветной фильтр поверх экрана: затемнение, тёплый, холодный, зелёный. */
public class FilterView extends View {
    private int mode = 0, strength = 30;

    public FilterView(Context c) {
        super(c);
    }

    public void set(int mode, int strength) {
        this.mode = mode;
        this.strength = strength;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        if (mode == 0) return;
        int a = (int) (200f * strength / 100f);
        switch (mode) {
            case 1: c.drawColor(Color.argb(a, 0, 0, 0)); break;
            case 2: c.drawColor(Color.argb(a, 255, 140, 40)); break;
            case 3: c.drawColor(Color.argb(a, 40, 110, 255)); break;
            default: c.drawColor(Color.argb(a, 30, 200, 60)); break;
        }
    }
}
