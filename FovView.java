package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Рисует круг FOV по центру экрана. Только визуальный элемент. */
public class FovView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private float radius = 200f;
    private int color = 0xFF00D6AA;

    public FovView(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(4f);
    }

    public void setRadius(float r) { radius = r; invalidate(); }

    public void setColor(int c) { color = c; invalidate(); }

    @Override protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f, cy = getHeight() / 2f;
        p.setColor(0xAA000000);
        p.setStrokeWidth(7f);
        c.drawCircle(cx, cy, radius, p);
        p.setColor(color);
        p.setStrokeWidth(4f);
        c.drawCircle(cx, cy, radius, p);
    }
}
