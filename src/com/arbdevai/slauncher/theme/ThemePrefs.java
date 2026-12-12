package com.arbdevai.slauncher.theme;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.Path;
import android.graphics.RectF;
import android.os.Build;

/** SLauncher theme layer-1 preferences (own code, not AOSP). */
public final class ThemePrefs {
    public static final String PREFS = "slauncher_theme";
    public static final String KEY_SHAPE = "icon_shape";
    public static final String KEY_ACCENT_DYNAMIC = "accent_dynamic";
    public static final String KEY_ACCENT_COLOR = "accent_color";
    public static final String KEY_ICON_PACK = "icon_pack";

    public static final String SHAPE_CIRCLE = "circle";
    public static final String SHAPE_SQUIRCLE = "squircle";
    public static final String SHAPE_ROUNDED = "rounded_square";
    public static final String SHAPE_TEARDROP = "teardrop";

    public static final int DEFAULT_ACCENT = 0xFF1A73E8;

    private ThemePrefs() {}

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String shape(Context c) {
        return prefs(c).getString(KEY_SHAPE, SHAPE_CIRCLE);
    }

    public static String iconPack(Context c) {
        return prefs(c).getString(KEY_ICON_PACK, "");
    }

    public static boolean accentDynamic(Context c) {
        return prefs(c).getBoolean(KEY_ACCENT_DYNAMIC, true);
    }

    /** Resolved solid accent: dynamic (wallpaper/system) or user-picked color. */
    public static int accentColor(Context c) {
        if (!accentDynamic(c)) {
            return prefs(c).getInt(KEY_ACCENT_COLOR, DEFAULT_ACCENT);
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            try {
                return c.getColor(android.R.color.system_accent1_600);
            } catch (Exception ignored) { }
        }
        try {
            WallpaperColors wc = WallpaperManager.getInstance(c)
                    .getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (wc != null && wc.getPrimaryColor() != null) {
                return wc.getPrimaryColor().toArgb() | 0xFF000000;
            }
        } catch (Exception ignored) { }
        return DEFAULT_ACCENT;
    }

    /** Clip path for the chosen icon shape inside rect. */
    public static Path shapePath(String shape, RectF r) {
        Path p = new Path();
        float w = r.width(), h = r.height();
        switch (shape == null ? SHAPE_CIRCLE : shape) {
            case SHAPE_ROUNDED:
                p.addRoundRect(r, w * 0.22f, h * 0.22f, Path.Direction.CW);
                break;
            case SHAPE_SQUIRCLE: {
                // Superellipse approximation with cubic beziers.
                float cx = r.centerX(), cy = r.centerY();
                float a = w / 2f, b = h / 2f, k = 0.72f;
                p.moveTo(cx + a, cy);
                p.cubicTo(cx + a, cy + b * k, cx + a * k, cy + b, cx, cy + b);
                p.cubicTo(cx - a * k, cy + b, cx - a, cy + b * k, cx - a, cy);
                p.cubicTo(cx - a, cy - b * k, cx - a * k, cy - b, cx, cy - b);
                p.cubicTo(cx + a * k, cy - b, cx + a, cy - b * k, cx + a, cy);
                p.close();
                break;
            }
            case SHAPE_TEARDROP: {
                float rad = w * 0.5f;
                p.moveTo(r.left, r.top + rad);
                p.arcTo(new RectF(r.left, r.top, r.right, r.bottom), 180, 270, false);
                p.lineTo(r.right, r.bottom);
                p.close();
                break;
            }
            case SHAPE_CIRCLE:
            default:
                p.addOval(r, Path.Direction.CW);
                break;
        }
        return p;
    }

    public static int withAlpha(int color, int alpha) {
        return Color.argb(alpha, Color.red(color), Color.green(color), Color.blue(color));
    }
}
