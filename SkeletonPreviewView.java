package com.example.phantomstyle;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Декоративное ESP-превью. Персонажи и значения вымышлены, игра не анализируется. */
public class SkeletonPreviewView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private boolean active;
    private long started = System.currentTimeMillis();

    public SkeletonPreviewView(Context context) { super(context); }

    public void setActive(boolean value) {
        active = value;
        removeCallbacks(frame);
        if (active) post(frame);
        invalidate();
    }

    private final Runnable frame = new Runnable() {
        @Override public void run() {
            if (active) { invalidate(); postDelayed(this, 34); }
        }
    };

    private boolean option(String key, boolean def) {
        SharedPreferences sp = getContext().getSharedPreferences("overlay", Context.MODE_PRIVATE);
        return sp.getBoolean(key, def);
    }

    @Override protected void onDraw(Canvas c) {
        super.onDraw(c);
        if (!active) return;
        float w = getWidth(), h = getHeight();
        if (w <= 0 || h <= 0) return;
        long elapsed = System.currentTimeMillis() - started;
        float t = elapsed / 430f;
        boolean boxes = option("esp_box", true) || option("esp_corner", false);
        boolean hp = option("esp_hp", true);
        boolean names = option("esp_name", true);
        boolean dist = option("esp_dist", true);
        boolean lines = option("esp_snap", false);

        // Soft center reticle and demo watermark.
        p.setColor(Color.argb(95, 40, 235, 190));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(1f);
        c.drawCircle(w * .5f, h * .5f, Math.min(w, h) * .075f, p);
        p.setStyle(Paint.Style.FILL);
        p.setTextSize(10f);
        p.setColor(Color.argb(210, 45, 245, 190));
        c.drawText("SIMULATED ESP  ·  DEMO", dp(14), h - dp(18), p);

        drawActor(c, w * .27f, h * .50f, .78f, t, "PREVIEW 01", "128 M", 76, boxes, hp, names, dist, lines);
        drawActor(c, w * .70f, h * .43f, 1.00f, t + 1.8f, "PREVIEW 02", "191 M", 54, boxes, hp, names, dist, lines);
        drawActor(c, w * .49f, h * .72f, .58f, t + 3.2f, "PREVIEW 03", "64 M", 92, boxes, hp, names, dist, lines);

        if (option("esp_radar", false)) drawRadar(c, w, h, t);
    }

    private int dp(float v) {
        return (int)(v * getResources().getDisplayMetrics().density + .5f);
    }

    private void drawActor(Canvas c, float cx, float cy, float scale, float time,
                           String name, String distance, int health,
                           boolean boxes, boolean hp, boolean names, boolean dist, boolean lines) {
        float s = dp(31) * scale;
        float sway = (float)Math.sin(time) * dp(7) * scale;
        float stride = (float)Math.sin(time * 2f) * dp(9) * scale;
        float headY = cy - s * 2.2f;
        float shoulderY = headY + s * .55f;
        float hipY = cy - s * .15f;
        float bottom = hipY + s * 1.5f;
        float left = cx - s * .83f, right = cx + s * .83f;
        int neon = Color.rgb(45, 242, 188);

        if (lines) {
            p.setColor(Color.argb(100, 45, 242, 188));
            p.setStrokeWidth(dp(1));
            p.setStyle(Paint.Style.STROKE);
            c.drawLine(getWidth() * .5f, getHeight() * .5f, cx, bottom, p);
        }

        p.setColor(Color.argb(220, 45, 242, 188));
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(2) * scale);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
        c.drawCircle(cx, headY, s * .23f, p);
        c.drawLine(cx, headY + s*.25f, cx + sway*.2f, hipY, p);
        c.drawLine(cx - s*.42f, shoulderY, cx + s*.42f, shoulderY, p);
        c.drawLine(cx - s*.42f, shoulderY, cx - s*.42f - sway, shoulderY + s*.65f, p);
        c.drawLine(cx - s*.42f - sway, shoulderY + s*.65f, cx - s*.42f - sway - stride*.3f, shoulderY + s*1.1f, p);
        c.drawLine(cx + s*.42f, shoulderY, cx + s*.42f + sway, shoulderY + s*.65f, p);
        c.drawLine(cx + s*.42f + sway, shoulderY + s*.65f, cx + s*.42f + sway + stride*.3f, shoulderY + s*1.1f, p);
        c.drawLine(cx, hipY, cx - s*.28f + stride*.4f, hipY + s*.75f, p);
        c.drawLine(cx - s*.28f + stride*.4f, hipY + s*.75f, cx - s*.35f + stride, bottom, p);
        c.drawLine(cx, hipY, cx + s*.28f - stride*.4f, hipY + s*.75f, p);
        c.drawLine(cx + s*.28f - stride*.4f, hipY + s*.75f, cx + s*.35f - stride, bottom, p);

        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1.3f));
        p.setColor(Color.argb(185, neon));
        if (boxes) {
            rect.set(left, headY - s*.42f, right, bottom + s*.12f);
            if (option("esp_corner", false)) drawCorners(c, rect, dp(12));
            else c.drawRoundRect(rect, dp(4), dp(4), p);
        }
        p.setStyle(Paint.Style.FILL);
        if (hp) {
            float barX = left - dp(6);
            p.setColor(Color.argb(90, 0, 0, 0));
            c.drawRoundRect(barX, headY - s*.4f, barX + dp(3), bottom, dp(2), dp(2), p);
            p.setColor(health > 60 ? Color.rgb(50, 230, 150) : Color.rgb(255, 190, 65));
            c.drawRoundRect(barX, bottom - (bottom - headY + s*.4f) * health / 100f,
                barX + dp(3), bottom, dp(2), dp(2), p);
        }
        p.setColor(Color.WHITE);
        p.setTextSize(dp(10));
        if (names) c.drawText(name, left, headY - dp(10), p);
        if (dist) {
            p.setColor(Color.rgb(90, 255, 190));
            c.drawText(distance, left, bottom + dp(14), p);
        }
    }

    private void drawCorners(Canvas c, RectF r, float k) {
        float x=r.left, y=r.top, w=r.width(), h=r.height();
        c.drawLine(x,y,x+k,y,p); c.drawLine(x,y,x,y+k,p);
        c.drawLine(x+w-k,y,x+w,y,p); c.drawLine(x+w,y,x+w,y+k,p);
        c.drawLine(x,y+h-k,x,y+h,p); c.drawLine(x,y+h,x+k,y+h,p);
        c.drawLine(x+w-k,y+h,x+w,y+h,p); c.drawLine(x+w,y+h-k,x+w,y+h,p);
    }

    private void drawRadar(Canvas c, float w, float h, float t) {
        float size = dp(104), cx = w - size*.72f, cy = size*.72f;
        p.setStyle(Paint.Style.FILL);
        p.setColor(Color.argb(150, 8, 18, 24));
        c.drawCircle(cx, cy, size*.5f, p);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(dp(1));
        p.setColor(Color.argb(170, 45, 242, 188));
        c.drawCircle(cx, cy, size*.5f, p);
        c.drawLine(cx-size*.42f,cy,cx+size*.42f,cy,p);
        c.drawLine(cx,cy-size*.42f,cx,cy+size*.42f,p);
        p.setStyle(Paint.Style.FILL);
        for (int i=0;i<3;i++) {
            float a=t*.55f+i*2.094f;
            float x=cx+(float)Math.cos(a)*size*.30f;
            float y=cy+(float)Math.sin(a)*size*.30f;
            p.setColor(Color.rgb(60,255,190));
            c.drawCircle(x,y,dp(3),p);
        }
        p.setTextSize(dp(8));
        p.setColor(Color.WHITE);
        c.drawText("RADAR DEMO", cx-size*.45f, cy+size*.62f, p);
    }

    @Override protected void onDetachedFromWindow() {
        active = false;
        removeCallbacks(frame);
        super.onDetachedFromWindow();
    }
}
