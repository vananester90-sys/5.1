package com.example.phantomstyle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.view.View;
import java.util.Random;

/** Атмосферные экранные эффекты. Не считывают состояние игры. */
public class WeatherView extends View {
    public static final int NONE = 0, SNOW = 1, RAIN = 2, FOG = 3,
        STORM = 4, AURORA = 5, STARS = 6, LEAVES = 7;
    private static final int MAX = 300;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Random rnd = new Random();
    private final float[] x = new float[MAX], y = new float[MAX], size = new float[MAX], speed = new float[MAX], phase = new float[MAX];
    private int mode = NONE, count = 90, frame;
    private float fog;
    private boolean running;
    private final Runnable tick = new Runnable() {
        @Override public void run() {
            if (!running) return;
            step();
            invalidate();
            postDelayed(this, 33);
        }
    };

    public WeatherView(Context c) { super(c); }

    private float w() { return getWidth() > 0 ? getWidth() : getResources().getDisplayMetrics().widthPixels; }
    private float h() { return getHeight() > 0 ? getHeight() : getResources().getDisplayMetrics().heightPixels; }

    private void seed() {
        for (int i = 0; i < MAX; i++) {
            x[i] = rnd.nextFloat() * w();
            y[i] = rnd.nextFloat() * h();
            size[i] = 2f + rnd.nextFloat() * 5f;
            speed[i] = 2f + rnd.nextFloat() * 7f;
            phase[i] = rnd.nextFloat() * 6.28f;
        }
    }

    public void setMode(int m) {
        mode = Math.max(NONE, Math.min(LEAVES, m));
        removeCallbacks(tick);
        running = mode != NONE;
        if (running) { seed(); post(tick); }
        invalidate();
    }

    public void setCount(int c) { count = Math.max(10, Math.min(MAX, c)); }

    private void step() {
        float width = w(), height = h();
        frame++;
        if (mode == FOG || mode == AURORA || mode == STARS) { fog += 1.2f; return; }
        for (int i = 0; i < count; i++) {
            if (mode == SNOW) {
                y[i] += speed[i] * 0.6f;
                x[i] += (float)Math.sin((y[i] + i * 13f) / 60f) * 1.2f;
            } else if (mode == LEAVES) {
                y[i] += speed[i] * 0.75f;
                x[i] += (float)Math.sin((y[i] + phase[i] * 30f) / 34f) * 2.8f;
                phase[i] += 0.08f;
            } else {
                y[i] += speed[i] * (mode == STORM ? 4.0f : 3.0f);
                x[i] -= mode == STORM ? 5.5f : 2.5f;
            }
            if (y[i] > height + 12) { y[i] = -12f; x[i] = rnd.nextFloat() * (width + 40f); }
            if (x[i] < -24) x[i] = width + 10;
        }
    }

    @Override protected void onDraw(Canvas c) {
        float width = getWidth(), height = getHeight();
        if (mode == SNOW) {
            p.setStyle(Paint.Style.FILL); p.setColor(Color.argb(225, 255, 255, 255));
            for (int i = 0; i < count; i++) c.drawCircle(x[i], y[i], size[i] * 0.65f, p);
        } else if (mode == RAIN || mode == STORM) {
            p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(mode == STORM ? 2.6f : 1.8f);
            p.setColor(Color.argb(170, 170, 205, 255));
            for (int i = 0; i < count; i++) c.drawLine(x[i], y[i], x[i] + 5f, y[i] - speed[i] * (mode == STORM ? 5f : 3.5f), p);
            if (mode == STORM && frame % 47 < 2) c.drawColor(Color.argb(35, 220, 230, 255));
        } else if (mode == FOG) {
            p.setStyle(Paint.Style.FILL); p.setColor(Color.argb(28, 225, 232, 240));
            for (int k = 0; k < 7; k++) {
                float cx = ((k * width / 3f + fog * (1f + k * 0.25f)) % (width * 1.5f)) - width * 0.25f;
                c.drawCircle(cx, height * (0.12f + k * 0.13f), width * 0.42f, p);
            }
        } else if (mode == AURORA) {
            for (int k = 0; k < 5; k++) {
                p.setStyle(Paint.Style.STROKE); p.setStrokeWidth(18f + k * 7f);
                p.setColor(Color.argb(24, k % 2 == 0 ? 50 : 80, 235, 190 + k * 10));
                float shift = (float)Math.sin((fog / 90f) + k) * width * 0.12f;
                c.drawArc(-width * 0.2f + shift, -height * 0.55f + k * 12,
                    width * 1.2f + shift, height * 0.75f + k * 12, 185, 170, false, p);
            }
        } else if (mode == STARS) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < count; i++) {
                int alpha = 90 + (int)(Math.abs(Math.sin(fog / 35f + phase[i])) * 160);
                p.setColor(Color.argb(alpha, 230, 240, 255));
                c.drawCircle(x[i], y[i], Math.max(1f, size[i] * 0.35f), p);
            }
        } else if (mode == LEAVES) {
            p.setStyle(Paint.Style.FILL);
            for (int i = 0; i < count; i++) {
                p.setColor(Color.argb(210, 230, 120 + (i % 3) * 25, 35));
                c.save(); c.rotate((float)Math.sin(phase[i]) * 55f, x[i], y[i]);
                c.drawOval(x[i] - size[i], y[i] - size[i] * 0.55f, x[i] + size[i], y[i] + size[i] * 0.55f, p);
                c.restore();
            }
        }
    }

    @Override protected void onDetachedFromWindow() {
        running = false; removeCallbacks(tick); super.onDetachedFromWindow();
    }
}
