package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

/** Направляющие линии экрана: центр-линии или сетка 3x3. */
public class GuideView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private int mode = 0;

    public GuideView(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2f);
        p.setColor(0x99FFFFFF);
    }

    public void setMode(int m) {
        mode = m;
        invalidate();
    }

    @Override protected void onDraw(Canvas c) {
        float w = getWidth(), h = getHeight();
        if (mode == 1) {
            c.drawLine(w / 2f, 0, w / 2f, h, p);
            c.drawLine(0, h / 2f, w, h / 2f, p);
        } else if (mode == 2) {
            for (int i = 1; i < 3; i++) {
                c.drawLine(w * i / 3f, 0, w * i / 3f, h, p);
                c.drawLine(0, h * i / 3f, w, h * i / 3f, p);
            }
        }
    }
}
