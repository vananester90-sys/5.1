package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Color;
import android.view.View;

/** Только анимированное Skeleton-превью. Это не ESP и не обнаруживает реальные игровые объекты. */
public class SkeletonPreviewView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private boolean active;
    private long started = System.currentTimeMillis();

    public SkeletonPreviewView(Context context) { super(context); }

    public void setActive(boolean value) {
        active = value;
        if (active) invalidate();
        else removeCallbacks(frame);
    }

    private final Runnable frame = new Runnable() {
        @Override public void run() {
            if (active) { invalidate(); postDelayed(this, 40); }
        }
    };

    @Override protected void onDraw(Canvas c) {
        if (!active) return;
        float w = getWidth(), h = getHeight();
        float t = (System.currentTimeMillis() - started) / 450f;
        drawFigure(c, w * 0.30f, h * 0.52f, 0.82f, t, "PREVIEW 01");
        drawFigure(c, w * 0.68f, h * 0.45f, 1.02f, t + 1.7f, "PREVIEW 02");
        drawFigure(c, w * 0.49f, h * 0.72f, 0.62f, t + 3.1f, "PREVIEW 03");
        p.setColor(Color.argb(185, 30, 230, 190));
        p.setTextSize(12f);
        c.drawText("SKELETON · DEMO PREVIEW", 18f, h - 24f, p);
        postDelayed(frame, 40);
    }

    private void drawFigure(Canvas c, float cx, float cy, float scale, float time, String tag) {
        float s = 34f * scale;
        float sway = (float)Math.sin(time) * 8f * scale;
        float stride = (float)Math.sin(time * 2f) * 11f * scale;
        p.setColor(Color.argb(210, 35, 245, 190));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.2f * scale);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);

        float headY = cy - s * 2.2f;
        c.drawCircle(cx, headY, s * 0.23f, p);
        float neckY = headY + s * 0.25f;
        float hipY = cy - s * 0.15f;
        c.drawLine(cx, neckY, cx + sway * 0.25f, hipY, p);
        float shoulderY = neckY + s * 0.28f;
        float leftShoulder = cx - s * 0.42f, rightShoulder = cx + s * 0.42f;
        c.drawLine(leftShoulder, shoulderY, rightShoulder, shoulderY, p);
        c.drawLine(leftShoulder, shoulderY, leftShoulder - sway, shoulderY + s * 0.65f, p);
        c.drawLine(leftShoulder - sway, shoulderY + s * 0.65f, leftShoulder - sway - stride * 0.35f, shoulderY + s * 1.15f, p);
        c.drawLine(rightShoulder, shoulderY, rightShoulder + sway, shoulderY + s * 0.65f, p);
        c.drawLine(rightShoulder + sway, shoulderY + s * 0.65f, rightShoulder + sway + stride * 0.35f, shoulderY + s * 1.15f, p);
        c.drawLine(cx + sway * 0.25f, hipY, cx - s * 0.28f + stride * 0.45f, hipY + s * 0.75f, p);
        c.drawLine(cx - s * 0.28f + stride * 0.45f, hipY + s * 0.75f, cx - s * 0.35f + stride, hipY + s * 1.5f, p);
        c.drawLine(cx + sway * 0.25f, hipY, cx + s * 0.28f - stride * 0.45f, hipY + s * 0.75f, p);
        c.drawLine(cx + s * 0.28f - stride * 0.45f, hipY + s * 0.75f, cx + s * 0.35f - stride, hipY + s * 1.5f, p);

        p.setColor(Color.argb(165, 35, 245, 190));
        p.setStrokeWidth(1.2f);
        c.drawRect(cx - s * 0.72f, headY - s * 0.4f, cx + s * 0.72f, hipY + s * 1.62f, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(10f * scale);
        c.drawText(tag, cx - s * 0.7f, headY - s * 0.55f, p);
    }

    @Override protected void onDetachedFromWindow() {
        active = false; removeCallbacks(frame); super.onDetachedFromWindow();
    }
}
