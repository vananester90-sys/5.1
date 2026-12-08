package com.example.phantomstyle;

import android.app.ActivityManager;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.Service;
import android.content.Intent;
import android.content.IntentFilter;
import android.net.Uri;
import android.os.BatteryManager;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.PixelFormat;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.media.ToneGenerator;
import android.media.AudioManager;
import android.os.Build;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.os.SystemClock;
import android.view.Choreographer;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.FrameLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class FloatingMenuService extends Service {
    private static final String[] STYLES = {"Точка", "Крест", "Крест с зазором", "Круг", "Круг + точка"};
    private static final int[] COLORS = {
        Color.rgb(255, 40, 40), Color.rgb(40, 255, 80), Color.WHITE,
        Color.rgb(0, 230, 255), Color.rgb(255, 235, 40), Color.rgb(255, 60, 255)};
    private static final String[] TABS = {"HOME", "VISUALS", "AIM", "ESP", "SETUP"};
    private static final String[] WEATHER = {"Выкл", "Снег", "Дождь", "Туман", "Гроза", "Аврора", "Звёзды", "Листопад"};
    private static final String[] TARGETS = {"Голова", "Грудь", "Ближайшая"};
    private static final String[] FILTERS = {"Выкл", "Затемнение", "Тёплый", "Холодный", "Зелёный"};
    private static final String[] GRIDS = {"Выкл", "Центр-линии", "Сетка 3x3"};
    private static final String DEMO_NOTE = "◈ DEMO · BETA — визуальный макет, не подключён к игре и не отслеживает игроков.";

    private interface IntCb { void set(int v); }

    private WindowManager wm;
    private SharedPreferences sp;
    private final Handler h = new Handler(Looper.getMainLooper());
    private int[] th;
    private View panel, body;
    private FrameLayout visualRoot;
    private SkeletonPreviewView skeletonPreview;
    private ToneGenerator tone;
    private boolean soundOn = true;
    private TextView header, hud;
    private LinearLayout tabBar, content, panelBox;
    private ScrollView menuScroll;
    private int menuSize;
    private GradientDrawable panelBg, headerBg;
    private WindowManager.LayoutParams pParams;
    private FrameLayout.LayoutParams xParams, hParams;
    private CrosshairView xv;
    private FovView fv;
    private FilterView flv;
    private GuideView gdv;
    private WeatherView wv;
    private boolean expanded = true, xOn, fpsOn, clockOn, timerOn, fovShow, hudBottom, fcRunning, battOn, ramOn;
    private int xStyle, xColor, xSize, xOffX, xOffY, weather, wCount, fov, tab = 0, filterMode, filterStr, gridMode;
    private int panelX, panelY, tickN, frames, fps;
    private long startTime, fpsLast;

    private final Choreographer.FrameCallback fc = new Choreographer.FrameCallback() {
        @Override public void doFrame(long t) {
            frames++;
            if (fpsOn && fcRunning) Choreographer.getInstance().postFrameCallback(this);
            else fcRunning = false;
        }
    };

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            tickN++;
            int idx = Themes.index(FloatingMenuService.this);
            if (idx == Themes.RAINBOW) setAccent(Themes.rainbow(0f));
            if (tickN % 10 == 0) updateHud();
            h.postDelayed(this, 50);
        }
    };

    @Override public void onCreate() {
        super.onCreate();
        sp = getSharedPreferences("overlay", MODE_PRIVATE);
        xOn = sp.getBoolean("x_on", true);
        xStyle = sp.getInt("x_style", 1);
        xColor = sp.getInt("x_color", 0);
        xSize = sp.getInt("x_size", 12);
        xOffX = sp.getInt("x_ox", 0);
        xOffY = sp.getInt("x_oy", 0);
        fpsOn = sp.getBoolean("fps", true);
        clockOn = sp.getBoolean("clock", false);
        timerOn = sp.getBoolean("timer", false);
        weather = sp.getInt("weather", 0);
        wCount = sp.getInt("wcount", 90);
        fovShow = sp.getBoolean("fov_show", false);
        fov = sp.getInt("fov", 120);
        hudBottom = sp.getBoolean("hud_bottom", false);
        battOn = sp.getBoolean("batt", false);
        ramOn = sp.getBoolean("ram", false);
        filterMode = sp.getInt("filter", 0);
        filterStr = sp.getInt("filter_str", 30);
        gridMode = sp.getInt("grid", 0);
        startTime = SystemClock.elapsedRealtime();
        panelX = dp(12);
        panelY = dp(80);
        menuSize = sp.getInt("menu_size", 100);
        menuSize = Math.max(80, Math.min(130, menuSize));
        th = Themes.get(this);
        soundOn = sp.getBoolean("sound", true);
        try { tone = new ToneGenerator(AudioManager.STREAM_MUSIC, 18); }
        catch (Exception ignored) { tone = null; }
        startAsForeground();
        try {
            wm = (WindowManager) getSystemService(WINDOW_SERVICE);
            showVisualRoot();
            showWeather();
            showFilter();
            showGuide();
            showFov();
            showCrosshair();
            showSkeletonPreview();
            showHud();
            showPanel();
            tick.run();
        } catch (Exception e) {
            stopSelf();
        }
    }

    private int dp(int v) {
        return (int) (v * getResources().getDisplayMetrics().density + 0.5f);
    }

    private int overlayType() {
        return Build.VERSION.SDK_INT >= 26
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;
    }

    private void startAsForeground() {
        String channel = "insurace_overlay";
        if (Build.VERSION.SDK_INT >= 26) {
            NotificationChannel ch = new NotificationChannel(channel, "Floating menu", NotificationManager.IMPORTANCE_LOW);
            ((NotificationManager) getSystemService(NOTIFICATION_SERVICE)).createNotificationChannel(ch);
        }
        Notification.Builder b = Build.VERSION.SDK_INT >= 26
            ? new Notification.Builder(this, channel) : new Notification.Builder(this);
        b.setContentTitle("INSURACE OXIDE")
            .setContentText("Плавающее окно запущено")
            .setSmallIcon(android.R.drawable.ic_menu_view)
            .setOngoing(true);
        startForeground(41, b.build());
    }

    private GradientDrawable bg(int color, int radius) {
        GradientDrawable d = new GradientDrawable();
        int st = Themes.styleIndex(this);
        d.setColor(st == 2 ? Color.argb(195, Color.red(color), Color.green(color), Color.blue(color)) : color);
        d.setCornerRadius(dp(st == 1 ? 3 : (st == 2 ? radius + 6 : radius)));
        d.setStroke(strokeW(), th[Themes.ACCENT]);
        return d;
    }

    private int strokeW() {
        switch (Themes.styleIndex(this)) {
            case 0: return 2;
            case 3: return 5;
            default: return 1;
        }
    }

    private TextView item(String text, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(text);
        t.setTextSize(size);
        t.setTextColor(color);
        t.setPadding(dp(8), dp(6), dp(8), dp(6));
        if (bold) t.setTypeface(Typeface.DEFAULT, Typeface.BOLD);
        return t;
    }

    /** Единственное пассивное окно визуальных эффектов: касания проходят к приложению под ним. */
    private void showVisualRoot() {
        visualRoot = new FrameLayout(this);
        wm.addView(visualRoot, ghost(-1, -1, Gravity.TOP | Gravity.LEFT));
    }

    private void addVisual(View view, FrameLayout.LayoutParams params) {
        if (visualRoot != null) visualRoot.addView(view, params);
    }

    private void playUiSound() {
        if (soundOn && tone != null) {
            try { tone.startTone(ToneGenerator.TONE_PROP_BEEP, 28); } catch (Exception ignored) {}
        }
    }


    private WindowManager.LayoutParams ghost(int w, int hh, int gravity) {
        WindowManager.LayoutParams p = new WindowManager.LayoutParams(w, hh, overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN
                | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT);
        p.gravity = gravity;
        if (Build.VERSION.SDK_INT >= 31) p.alpha = 0.8f;
        return p;
    }

    // ---------- Оверлеи ----------
    private void showWeather() {
        wv = new WeatherView(this);
        addVisual(wv, new FrameLayout.LayoutParams(-1, -1));
        applyWeather();
    }

    private void applyWeather() {
        wv.setCount(wCount);
        wv.setMode(weather);
        sp.edit().putInt("weather", weather).putInt("wcount", wCount).apply();
    }

    private void showFilter() {
        flv = new FilterView(this);
        addVisual(flv, new FrameLayout.LayoutParams(-1, -1));
        applyFilter();
    }

    private void applyFilter() {
        flv.set(filterMode, filterStr);
        sp.edit().putInt("filter", filterMode).putInt("filter_str", filterStr).apply();
    }

    private void showGuide() {
        gdv = new GuideView(this);
        addVisual(gdv, new FrameLayout.LayoutParams(-1, -1));
        applyGuide();
    }

    private void applyGuide() {
        gdv.setMode(gridMode);
        sp.edit().putInt("grid", gridMode).apply();
    }

    private void showFov() {
        fv = new FovView(this);
        addVisual(fv, new FrameLayout.LayoutParams(-1, -1));
        applyFov();
    }

    private void applyFov() {
        fv.setRadius(dp(fov));
        fv.setColor(th[Themes.ACCENT]);
        fv.setVisibility(fovShow ? View.VISIBLE : View.INVISIBLE);
        sp.edit().putBoolean("fov_show", fovShow).putInt("fov", fov).apply();
    }

    private void showCrosshair() {
        xv = new CrosshairView(this);
        xParams = new FrameLayout.LayoutParams(dp(240), dp(240), Gravity.CENTER);
        addVisual(xv, xParams);
        applyCrosshair();
    }

    private void applyCrosshair() {
        xv.configure(xStyle, COLORS[xColor], dp(4 + xSize), dp(2));
        xv.setVisibility(xOn ? View.VISIBLE : View.INVISIBLE);
        xParams.leftMargin = dp(xOffX);
        xParams.topMargin = dp(xOffY);
        try { xv.setLayoutParams(xParams); } catch (Exception ignored) {}
        sp.edit().putBoolean("x_on", xOn).putInt("x_style", xStyle).putInt("x_color", xColor)
            .putInt("x_size", xSize).putInt("x_ox", xOffX).putInt("x_oy", xOffY).apply();
    }

    private void showSkeletonPreview() {
        skeletonPreview = new SkeletonPreviewView(this);
        skeletonPreview.setVisibility(View.GONE);
        addVisual(skeletonPreview, new FrameLayout.LayoutParams(-1, -1));
        updateSkeletonPreview();
    }

    private void updateSkeletonPreview() {
        if (skeletonPreview == null) return;
        boolean enabled = sp.getBoolean("esp_on", false) && sp.getBoolean("esp_skel", false);
        skeletonPreview.setVisibility((enabled && !expanded) ? View.VISIBLE : View.GONE);
        skeletonPreview.setActive(enabled && !expanded);
    }

    private void showHud() {
        hud = new TextView(this);
        hud.setTextSize(12);
        hud.setTextColor(Color.WHITE);
        hud.setTypeface(Typeface.MONOSPACE, Typeface.BOLD);
        hud.setPadding(dp(8), dp(3), dp(8), dp(3));
        GradientDrawable g = new GradientDrawable();
        g.setColor(Color.argb(150, 0, 0, 0));
        g.setCornerRadius(dp(8));
        hud.setBackground(g);
        hParams = new FrameLayout.LayoutParams(FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT,
            Gravity.TOP | Gravity.CENTER_HORIZONTAL);
        addVisual(hud, hParams);
        applyHud();
    }

    private void applyHud() {
        hud.setVisibility((fpsOn || clockOn || timerOn || battOn || ramOn) ? View.VISIBLE : View.GONE);
        hParams.gravity = (hudBottom ? Gravity.BOTTOM : Gravity.TOP) | Gravity.CENTER_HORIZONTAL;
        hParams.topMargin = hudBottom ? 0 : dp(6);
        hParams.bottomMargin = hudBottom ? dp(6) : 0;
        try { hud.setLayoutParams(hParams); } catch (Exception ignored) {}
        if (fpsOn && !fcRunning) {
            fcRunning = true;
            frames = 0;
            fpsLast = SystemClock.elapsedRealtime();
            Choreographer.getInstance().postFrameCallback(fc);
        }
        sp.edit().putBoolean("fps", fpsOn).putBoolean("clock", clockOn).putBoolean("timer", timerOn)
            .putBoolean("batt", battOn).putBoolean("ram", ramOn)
            .putBoolean("hud_bottom", hudBottom).apply();
        updateHud();
    }

    private void part(StringBuilder sb, String s) {
        if (sb.length() > 0) sb.append("  |  ");
        sb.append(s);
    }

    private String batteryText() {
        Intent b = registerReceiver(null, new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        if (b == null) return "BAT ?";
        int lvl = b.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
        int sc = b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
        int temp = b.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0);
        int pct = sc > 0 ? lvl * 100 / sc : lvl;
        return String.format(Locale.US, "BAT %d%% %.1f°C", pct, temp / 10f);
    }

    private String ramText() {
        ActivityManager am = (ActivityManager) getSystemService(ACTIVITY_SERVICE);
        ActivityManager.MemoryInfo mi = new ActivityManager.MemoryInfo();
        am.getMemoryInfo(mi);
        return "RAM free " + (mi.availMem / 1048576L) + "MB";
    }

    private void updateHud() {
        if (hud == null) return;
        long now = SystemClock.elapsedRealtime();
        if (fpsOn) {
            long dt = now - fpsLast;
            if (dt >= 450) {
                fps = Math.round(frames * 1000f / dt);
                frames = 0;
                fpsLast = now;
            }
        }
        StringBuilder sb = new StringBuilder();
        if (fpsOn) part(sb, "FPS " + fps + " (экран)");
        if (clockOn) part(sb, new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date()));
        if (timerOn) {
            long sec = (now - startTime) / 1000L;
            part(sb, String.format(Locale.US, "⏱ %02d:%02d:%02d", sec / 3600, (sec / 60) % 60, sec % 60));
        }
        if (battOn) part(sb, batteryText());
        if (ramOn) part(sb, ramText());
        hud.setText(sb.toString());
    }

    // ---------- Тема ----------
    private void setAccent(int c) {
        if (panelBg != null) panelBg.setStroke(strokeW(), c);
        if (headerBg != null) headerBg.setStroke(strokeW(), c);
        if (header != null) header.setTextColor(c);
        if (fv != null) fv.setColor(c);
    }

    private void applyThemeDynamics() {
        int idx = Themes.index(this);
        if (idx == Themes.GRADIENT) {
            headerBg.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
            headerBg.setColors(new int[]{Themes.GRAD[0], Themes.GRAD[1]});
            header.setTextColor(Color.WHITE);
            panelBg.setStroke(strokeW(), Themes.GRAD[1]);
        }
        if (fv != null) fv.setColor(th[Themes.ACCENT]);
    }

    private void rebuildPanel() {
        try { wm.removeView(panel); } catch (Exception ignored) {}
        th = Themes.get(this);
        showPanel();
    }

    // ---------- Элементы меню ----------
    private TextView toggle(final String label, final String key, boolean def, final boolean demo, final Runnable after) {
        final TextView t = item("", 13, th[Themes.TEXT], false);
        final boolean[] st = {sp.getBoolean(key, def)};
        final Runnable paint = new Runnable() {
            @Override public void run() {
                t.setText((st[0] ? "● " : "○ ") + label + (demo ? "  [DEMO · BETA]" : "  [BETA]"));
                t.setTextColor(st[0] ? th[Themes.ACCENT] : th[Themes.MUTED]);
            }
        };
        paint.run();
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                st[0] = !st[0];
                playUiSound();
                try { t.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); } catch (Exception ignored) {}
                sp.edit().putBoolean(key, st[0]).apply();
                paint.run();
                if (after != null) after.run();
            }
        });
        return t;
    }

    private TextView cycle(final String prefix, final String[] names, final String key, final boolean demo, final Runnable after) {
        final TextView t = item("", 13, th[Themes.TEXT], false);
        final int[] st = {sp.getInt(key, 0) % names.length};
        final Runnable paint = new Runnable() {
            @Override public void run() { t.setText(prefix + ": " + names[st[0]] + (demo ? "  [DEMO · BETA]" : "  [BETA]")); }
        };
        paint.run();
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                st[0] = (st[0] + 1) % names.length;
                playUiSound();
                sp.edit().putInt(key, st[0]).apply();
                paint.run();
                if (after != null) after.run();
            }
        });
        return t;
    }

    private void slider(final String prefix, final int min, int max, int val, final boolean demo, final IntCb cb) {
        final TextView lbl = item(prefix + ": " + val + (demo ? "  [DEMO · BETA]" : "  [BETA]"), 13, th[Themes.TEXT], false);
        content.addView(lbl);
        SeekBar sb = new SeekBar(this);
        sb.setMax(max - min);
        sb.setProgress(val - min);
        sb.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                lbl.setText(prefix + ": " + (p + min) + (demo ? "  [DEMO · BETA]" : "  [BETA]"));
                cb.set(p + min);
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {}
        });
        content.addView(sb);
    }

    private TextView button(String text, final Runnable r) {
        TextView t = item(text, 13, th[Themes.TEXT], true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(bg(th[Themes.BG], 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.setMargins(0, dp(4), 0, dp(4));
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                playUiSound();
                try { v.performHapticFeedback(android.view.HapticFeedbackConstants.KEYBOARD_TAP); } catch (Exception ignored) {}
                r.run();
            }
        });
        return t;
    }

    private TextView offsetBtn(String s, final int dx, final int dy) {
        TextView t = item(s, 16, th[Themes.TEXT], true);
        t.setGravity(Gravity.CENTER);
        t.setBackground(bg(th[Themes.BG], 8));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, -2, 1f);
        lp.setMargins(dp(2), 0, dp(2), 0);
        t.setLayoutParams(lp);
        t.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                if (dx == 0 && dy == 0) { xOffX = 0; xOffY = 0; }
                else { xOffX += dx; xOffY += dy; }
                applyCrosshair();
            }
        });
        return t;
    }

    private void buildTabs() {
        tabBar.removeAllViews();
        for (int i = 0; i < TABS.length; i++) {
            final int idx = i;
            TextView t = item(TABS[i], 11, i == tab ? th[Themes.ACCENT] : th[Themes.MUTED], true);
            t.setGravity(Gravity.CENTER);
            t.setPadding(dp(2), dp(7), dp(2), dp(7));
            t.setBackground(i == tab ? bg(th[Themes.BG], 8) : null);
            t.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
            t.setOnClickListener(new View.OnClickListener() {
                @Override public void onClick(View v) {
                    tab = idx;
                    playUiSound();
                    buildTabs();
                    buildContent();
                }
            });
            tabBar.addView(t);
        }
    }

    private void buildContent() {
        content.removeAllViews();
        switch (tab) {
            case 0: buildMain(); break;
            case 1: buildVisuals(); break;
            case 2: buildAim(); break;
            case 3: buildEsp(); break;
            default: buildMisc(); break;
        }
    }

    private void buildMain() {
        final TextView on = item("", 13, th[Themes.TEXT], true);
        final Runnable paint = new Runnable() {
            @Override public void run() {
                on.setText(xOn ? "● Прицел: ВКЛ" : "○ Прицел: ВЫКЛ");
                on.setTextColor(xOn ? th[Themes.ACCENT] : th[Themes.MUTED]);
            }
        };
        paint.run();
        on.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { xOn = !xOn; paint.run(); applyCrosshair(); }
        });
        content.addView(on);

        final TextView style = item("Стиль: " + STYLES[xStyle], 13, th[Themes.TEXT], false);
        style.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                xStyle = (xStyle + 1) % STYLES.length;
                style.setText("Стиль: " + STYLES[xStyle]);
                applyCrosshair();
            }
        });
        content.addView(style);

        final TextView color = item("Цвет: ●●●", 13, COLORS[xColor], true);
        color.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                xColor = (xColor + 1) % COLORS.length;
                color.setTextColor(COLORS[xColor]);
                applyCrosshair();
            }
        });
        content.addView(color);

        slider("Размер", 0, 36, xSize, false, new IntCb() {
            @Override public void set(int v) { xSize = v; applyCrosshair(); }
        });

        content.addView(item("Позиция прицела:", 12, th[Themes.MUTED], false));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.addView(offsetBtn("◀", -2, 0));
        row.addView(offsetBtn("▲", 0, -2));
        row.addView(offsetBtn("▼", 0, 2));
        row.addView(offsetBtn("▶", 2, 0));
        row.addView(offsetBtn("⟲", 0, 0));
        content.addView(row);
    }

    private void buildVisuals() {
        content.addView(item("ТЕМЫ", 11, th[Themes.MUTED], true));
        content.addView(button("Тема: " + Themes.NAMES[Themes.index(this)] + "  ›", new Runnable() {
            @Override public void run() { Themes.next(FloatingMenuService.this); rebuildPanel(); }
        }));
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        content.addView(row);
        TextView rb = button("RAINBOW", new Runnable() {
            @Override public void run() { Themes.setIndex(FloatingMenuService.this, Themes.RAINBOW); rebuildPanel(); }
        });
        TextView gr = button("GRADIENT", new Runnable() {
            @Override public void run() { Themes.setIndex(FloatingMenuService.this, Themes.GRADIENT); rebuildPanel(); }
        });
        rb.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        gr.setLayoutParams(new LinearLayout.LayoutParams(0, -2, 1f));
        row.addView(rb);
        row.addView(gr);

        content.addView(item("ПОГОДА НА ЭКРАНЕ", 11, th[Themes.MUTED], true));
        content.addView(cycle("Погода", WEATHER, "weather", false, new Runnable() {
            @Override public void run() { weather = sp.getInt("weather", 0); applyWeather(); }
        }));
        slider("Интенсивность", 10, 300, wCount, false, new IntCb() {
            @Override public void set(int v) { wCount = v; applyWeather(); }
        });

        content.addView(item("ЭКРАН", 11, th[Themes.MUTED], true));
        content.addView(cycle("Фильтр", FILTERS, "filter", false, new Runnable() {
            @Override public void run() { filterMode = sp.getInt("filter", 0); applyFilter(); }
        }));
        slider("Сила фильтра", 5, 100, filterStr, false, new IntCb() {
            @Override public void set(int v) { filterStr = v; applyFilter(); }
        });
        content.addView(cycle("Сетка", GRIDS, "grid", false, new Runnable() {
            @Override public void run() { gridMode = sp.getInt("grid", 0); applyGuide(); }
        }));

        content.addView(item("ИНФОРМАЦИЯ", 11, th[Themes.MUTED], true));
        content.addView(toggle("Счётчик FPS (частота экрана)", "fps", true, false, new Runnable() {
            @Override public void run() { fpsOn = sp.getBoolean("fps", true); applyHud(); }
        }));
        content.addView(toggle("Часы", "clock", false, false, new Runnable() {
            @Override public void run() { clockOn = sp.getBoolean("clock", false); applyHud(); }
        }));
        content.addView(toggle("Таймер сессии", "timer", false, false, new Runnable() {
            @Override public void run() { timerOn = sp.getBoolean("timer", false); applyHud(); }
        }));
        content.addView(toggle("Батарея и температура", "batt", false, false, new Runnable() {
            @Override public void run() { battOn = sp.getBoolean("batt", false); applyHud(); }
        }));
        content.addView(toggle("Свободная RAM", "ram", false, false, new Runnable() {
            @Override public void run() { ramOn = sp.getBoolean("ram", false); applyHud(); }
        }));
        content.addView(button("Сбросить таймер", new Runnable() {
            @Override public void run() { startTime = SystemClock.elapsedRealtime(); updateHud(); }
        }));
    }

    private void buildAim() {
        content.addView(item(DEMO_NOTE, 11, Color.rgb(255, 190, 60), true));
        content.addView(toggle("Aimbot", "aim_on", false, true, null));
        content.addView(toggle("Показывать круг FOV", "fov_show", false, false, new Runnable() {
            @Override public void run() { fovShow = sp.getBoolean("fov_show", false); applyFov(); }
        }));
        slider("FOV (радиус круга)", 20, 220, fov, false, new IntCb() {
            @Override public void set(int v) { fov = v; applyFov(); }
        });
        slider("Сглаживание", 1, 30, sp.getInt("aim_smooth", 8), true, new IntCb() {
            @Override public void set(int v) { sp.edit().putInt("aim_smooth", v).apply(); }
        });
        content.addView(cycle("Цель", TARGETS, "aim_target", true, null));
        content.addView(toggle("Только видимые", "aim_vis", true, true, null));
        content.addView(toggle("Игнорировать своих", "aim_team", true, true, null));
        content.addView(toggle("Предикт движения", "aim_pred", false, true, null));
        content.addView(toggle("Компенсация отдачи", "aim_rcs", false, true, null));
        content.addView(toggle("Triggerbot", "aim_trig", false, true, null));
    }

    private void buildEsp() {
        content.addView(item(DEMO_NOTE, 11, Color.rgb(255, 190, 60), true));
        content.addView(toggle("ESP", "esp_on", false, true, new Runnable() { @Override public void run() { updateSkeletonPreview(); } }));
        content.addView(toggle("Box 2D", "esp_box", true, true, null));
        content.addView(toggle("Corner box", "esp_corner", false, true, null));
        content.addView(toggle("Skeleton", "esp_skel", false, true, new Runnable() { @Override public void run() { updateSkeletonPreview(); } }));
        content.addView(toggle("Полоса здоровья", "esp_hp", true, true, null));
        content.addView(toggle("Имя", "esp_name", true, true, null));
        content.addView(toggle("Дистанция", "esp_dist", true, true, null));
        content.addView(toggle("Snaplines", "esp_snap", false, true, null));
        content.addView(toggle("Радар", "esp_radar", false, true, null));
        content.addView(toggle("Лут ESP", "esp_loot", false, true, null));
        content.addView(toggle("Транспорт ESP", "esp_veh", false, true, null));
        content.addView(toggle("Chams", "esp_chams", false, true, null));
        slider("Макс. дистанция", 50, 1000, sp.getInt("esp_maxd", 300), true, new IntCb() {
            @Override public void set(int v) { sp.edit().putInt("esp_maxd", v).apply(); }
        });
    }

    private void buildMisc() {
        content.addView(item("НАСТРОЙКИ МЕНЮ", 11, th[Themes.MUTED], true));
        content.addView(item("Размер меню: " + menuSize + "%", 12, th[Themes.TEXT], true));
        SeekBar sizeBar = new SeekBar(this);
        sizeBar.setMax(50);
        sizeBar.setProgress(menuSize - 80);
        sizeBar.setProgressTintList(android.content.res.ColorStateList.valueOf(th[Themes.ACCENT]));
        sizeBar.setThumbTintList(android.content.res.ColorStateList.valueOf(th[Themes.ACCENT]));
        sizeBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (!fromUser) return;
                menuSize = 80 + progress;
                sp.edit().putInt("menu_size", menuSize).apply();
                View first = content.getChildAt(1);
                if (first instanceof TextView) ((TextView) first).setText("Размер меню: " + menuSize + "%");
                applyMenuSize();
            }
            @Override public void onStartTrackingTouch(SeekBar bar) {}
            @Override public void onStopTrackingTouch(SeekBar bar) {}
        });
        content.addView(sizeBar);
        content.addView(button("Стиль меню: " + Themes.STYLE_NAMES[Themes.styleIndex(this)] + "  ›", new Runnable() {
            @Override public void run() { Themes.nextStyle(FloatingMenuService.this); rebuildPanel(); }
        }));
        content.addView(cycle("Позиция HUD", new String[]{"Сверху", "Снизу"}, "hud_pos", false, new Runnable() {
            @Override public void run() { hudBottom = sp.getInt("hud_pos", 0) == 1; applyHud(); }
        }));
        content.addView(item("ЭФФЕКТЫ", 11, th[Themes.MUTED], true));
        content.addView(toggle("Звук интерфейса", "sound", true, false, new Runnable() {
            @Override public void run() { soundOn = sp.getBoolean("sound", true); }
        }));
        content.addView(item("ИНФО", 11, th[Themes.MUTED], true));
        content.addView(item("INSURACE OXIDE 5.4", 14, th[Themes.ACCENT], true));
        content.addView(item("Создатель: @KREFAUND (Telegram)\nПокупка ключей у него.", 12, th[Themes.TEXT], false));
        content.addView(button("Открыть Telegram  @KREFAUND", new Runnable() {
            @Override public void run() {
                try {
                    Intent i = new Intent(Intent.ACTION_VIEW, Uri.parse("https://t.me/KREFAUND"));
                    i.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(i);
                } catch (Exception ignored) {}
            }
        }));
        content.addView(item("Оверлей: прицел, круг FOV, погода, фильтр, сетка, FPS, часы, таймер, батарея, RAM.\n"
            + "AIM и ESP: DEMO-превью, без связи с игрой и без обнаружения реальных игроков.", 11, th[Themes.MUTED], false));
    }

    // ---------- Панель ----------
    private void showPanel() {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(8), dp(8), dp(8), dp(8));
        box.setElevation(dp(12));
        box.setMinimumWidth(dp(280 * menuSize / 100));
        panelBg = bg(th[Themes.PANEL], 22);
        panelBg.setStroke(dp(1), (th[Themes.ACCENT] & 0x00FFFFFF) | 0x99000000);
        box.setBackground(panelBg);
        panelBox = box;

        header = item("✦  INSURACE OXIDE  •  BETA  ▾", 14, Color.WHITE, true);
        header.setLetterSpacing(0.045f);
        header.setMinHeight(dp(44));
        headerBg = bg(th[Themes.BG], 10);
        headerBg.setOrientation(GradientDrawable.Orientation.LEFT_RIGHT);
        headerBg.setColors(new int[]{th[Themes.ACCENT], th[Themes.PANEL]});
        header.setBackground(headerBg);
        header.setElevation(dp(5));
        box.addView(header);
        TextView subtitle = item("VISUAL CONTROL  ·  ANDROID", 9, th[Themes.MUTED], true);
        subtitle.setPadding(dp(10), dp(4), dp(8), dp(5));
        box.addView(subtitle);

        LinearLayout b = new LinearLayout(this);
        b.setOrientation(LinearLayout.VERTICAL);
        body = b;
        box.addView(b);

        tabBar = new LinearLayout(this);
        tabBar.setOrientation(LinearLayout.HORIZONTAL);
        b.addView(tabBar);

        ScrollView sv = new ScrollView(this);
        menuScroll = sv;
        content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        sv.addView(content);
        b.addView(sv, new LinearLayout.LayoutParams(-1, dp(340 * menuSize / 100)));
        buildTabs();
        buildContent();

        TextView close = item("ЗАКРЫТЬ", 12, Color.WHITE, true);
        close.setGravity(Gravity.CENTER);
        close.setBackground(bg(Color.rgb(116, 45, 62), 10));
        LinearLayout.LayoutParams cl = new LinearLayout.LayoutParams(-1, -2);
        cl.setMargins(0, dp(8), 0, 0);
        close.setLayoutParams(cl);
        close.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { stopSelf(); }
        });
        b.addView(close);

        panel = box;
        pParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        pParams.gravity = Gravity.TOP | Gravity.LEFT;
        pParams.x = panelX;
        pParams.y = panelY;

        header.setOnTouchListener(new View.OnTouchListener() {
            private int startX, startY;
            private float downX, downY;
            private boolean moved;
            @Override public boolean onTouch(View v, MotionEvent e) {
                int a = e.getAction();
                if (a == MotionEvent.ACTION_DOWN) {
                    startX = pParams.x; startY = pParams.y;
                    downX = e.getRawX(); downY = e.getRawY();
                    moved = false;
                    return true;
                }
                if (a == MotionEvent.ACTION_MOVE) {
                    float mx = e.getRawX() - downX, my = e.getRawY() - downY;
                    if (Math.abs(mx) > dp(6) || Math.abs(my) > dp(6)) moved = true;
                    if (moved) {
                        pParams.x = startX + (int) mx;
                        pParams.y = startY + (int) my;
                        panelX = pParams.x;
                        panelY = pParams.y;
                        wm.updateViewLayout(panel, pParams);
                    }
                    return true;
                }
                if (a == MotionEvent.ACTION_UP) {
                    if (!moved) toggleBody();
                    return true;
                }
                return false;
            }
        });
        wm.addView(panel, pParams);
        applyMenuSize();
        applyThemeDynamics();
        body.setVisibility(expanded ? View.VISIBLE : View.GONE);
        header.setText(expanded ? "✦  INSURACE OXIDE  •  BETA  ▾" : "✦  INSURACE OXIDE  •  BETA  ▸");
    }

    private void applyMenuSize() {
        if (panelBox == null || menuScroll == null) return;
        int width = dp(280 * menuSize / 100);
        int height = dp(340 * menuSize / 100);
        panelBox.setMinimumWidth(width);
        if (pParams != null) pParams.width = width;
        ViewGroup.LayoutParams lp = menuScroll.getLayoutParams();
        if (lp != null) {
            lp.height = height;
            menuScroll.setLayoutParams(lp);
        }
        try {
            if (panel != null && panel.isAttachedToWindow()) wm.updateViewLayout(panel, pParams);
        } catch (Exception ignored) {}
    }

    private void toggleBody() {
        expanded = !expanded;
        if (expanded) {
            body.setAlpha(0f);
            body.setVisibility(View.VISIBLE);
            body.animate().alpha(1f).setDuration(160).start();
        } else {
            body.animate().alpha(0f).setDuration(110).withEndAction(new Runnable() {
                @Override public void run() { if (!expanded) body.setVisibility(View.GONE); }
            }).start();
        }
        header.setText(expanded ? "✦  INSURACE OXIDE  •  BETA  ▾" : "✦  INSURACE OXIDE  •  BETA  ▸");
        updateSkeletonPreview();
        playUiSound();
        try { wm.updateViewLayout(panel, pParams); } catch (Exception ignored) {}
    }

    @Override public int onStartCommand(Intent intent, int flags, int startId) {
        return START_NOT_STICKY;
    }

    @Override public void onDestroy() {
        h.removeCallbacks(tick);
        fcRunning = false;
        if (wm != null) {
            View[] all = {panel, visualRoot};
            for (View v : all) {
                if (v != null) { try { wm.removeView(v); } catch (Exception ignored) {} }
            }
        }
        if (tone != null) { try { tone.release(); } catch (Exception ignored) {} tone = null; }
        stopForeground(true);
        super.onDestroy();
    }

    @Override public IBinder onBind(Intent intent) { return null; }
}
