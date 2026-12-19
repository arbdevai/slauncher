package com.arbdevai.slauncher.theme;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.os.Build;

/**
 * SLauncher theme preferences (own code).
 *
 * Icon shape, accent color and themed icons are owned by the SYSTEM
 * (Wallpaper &amp; style picker): the picker writes themed_icons through
 * GridCustomizationsProvider and shape/accent come from system overlays /
 * dynamic color, already proven working on the user's LineageOS 21.
 * We deliberately do NOT keep a second source of truth for those.
 * The theme choices stored here are the ones the system does not
 * provide: an external icon pack, or a built-in SLauncher icon style
 * (see BuiltinIconStyles). Exactly one source is active at a time —
 * selecting one clears the other in settings. When a pack is selected
 * it wins over the app icon; apps without a pack drawable fall back to
 * their normal (system-shaped, possibly themed) icon.
 */
public final class ThemePrefs {
    public static final String PREFS = "slauncher_theme";
    public static final String KEY_ICON_PACK = "icon_pack";
    public static final String KEY_ICON_STYLE = "icon_style";
    public static final String KEY_ICON_SIZE_PERCENT = "icon_size_percent";
    public static final int ICON_SIZE_MIN_PERCENT = 80;
    public static final int ICON_SIZE_MAX_PERCENT = 140;
    public static final int ICON_SIZE_DEFAULT_PERCENT = 100;
    public static final int DEFAULT_ACCENT = 0xFF1A73E8;

    private ThemePrefs() {}

    public static SharedPreferences prefs(Context c) {
        return c.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
    }

    public static String iconPack(Context c) {
        return prefs(c).getString(KEY_ICON_PACK, "");
    }

    /** Built-in icon style id (BuiltinIconStyles), "" when inactive. */
    public static String iconStyle(Context c) {
        return prefs(c).getString(KEY_ICON_STYLE, "");
    }

    /**
     * User icon-size scale, percent of the grid's own icon size.
     * The grid (device_profiles.xml via InvariantDeviceProfile) stays
     * the single source of the base size; this is only a multiplier
     * applied to copies of its iconSize/allAppsIconSize arrays in
     * InvariantDeviceProfile.initGrid, so home, dock, drawer and
     * folder children all scale together and donor cell-fit guards
     * still shrink icons that would overflow their cell.
     */
    public static int iconSizePercent(Context c) {
        int p = prefs(c).getInt(KEY_ICON_SIZE_PERCENT, ICON_SIZE_DEFAULT_PERCENT);
        return Math.max(ICON_SIZE_MIN_PERCENT, Math.min(ICON_SIZE_MAX_PERCENT, p));
    }

    public static float iconSizeFactor(Context c) {
        return iconSizePercent(c) / 100f;
    }

    public static final String KEY_DRAWER_OPACITY_PERCENT = "drawer_opacity_percent";
    // Floor 40%: drawer labels are light text on the dark scrim; below
    // this a bright wallpaper washes them out. 100% = donor opaque.
    public static final int DRAWER_OPACITY_MIN_PERCENT = 40;
    public static final int DRAWER_OPACITY_MAX_PERCENT = 100;
    public static final int DRAWER_OPACITY_DEFAULT_PERCENT = 100;

    /** Drawer (All Apps scrim) background opacity, percent. */
    public static int drawerOpacityPercent(Context c) {
        int p = prefs(c).getInt(
                KEY_DRAWER_OPACITY_PERCENT, DRAWER_OPACITY_DEFAULT_PERCENT);
        return Math.max(DRAWER_OPACITY_MIN_PERCENT,
                Math.min(DRAWER_OPACITY_MAX_PERCENT, p));
    }

    /** Apply drawer opacity to a scrim color's alpha channel. */
    public static int withDrawerOpacity(Context c, int color) {
        int alpha = Math.round(255f * drawerOpacityPercent(c) / 100f);
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    public static final String KEY_FOLDER_OPACITY_PERCENT = "folder_opacity_percent";
    public static final String KEY_FOLDER_GLASS_MIGRATED = "folder_glass_migrated_v0516";
    // Slider percent is relative to the v0.5.15 glass language:
    // 55% (default) renders the folder gradient at exactly the
    // widget stops (alpha 40/35/30%, blue-grey, white stroke 55%).
    // The slider scales those stop alphas (25% -> ~18/16/14%,
    // 100% -> ~73/64/55%), it no longer means raw alpha, which
    // made the folder far more opaque than every other surface.
    public static final int FOLDER_OPACITY_MIN_PERCENT = 25;
    public static final int FOLDER_OPACITY_MAX_PERCENT = 100;
    public static final int FOLDER_OPACITY_DEFAULT_PERCENT = 55;

    /**
     * Folder panel (popup + always-open built-in folder) opacity.
     * One-time v0.5.16 migration: a value saved under the old
     * raw-alpha semantics above the glass default (e.g. the old
     * 85% bento default) is capped to 55 so the folder matches
     * the widgets immediately after update; the user can raise
     * the slider again afterwards and that choice is kept.
     */
    public static int folderOpacityPercent(Context c) {
        SharedPreferences p = prefs(c);
        int v = p.getInt(
                KEY_FOLDER_OPACITY_PERCENT, FOLDER_OPACITY_DEFAULT_PERCENT);
        if (!p.getBoolean(KEY_FOLDER_GLASS_MIGRATED, false)) {
            if (p.contains(KEY_FOLDER_OPACITY_PERCENT)
                    && v > FOLDER_OPACITY_DEFAULT_PERCENT) {
                v = FOLDER_OPACITY_DEFAULT_PERCENT;
                p.edit().putInt(KEY_FOLDER_OPACITY_PERCENT, v)
                        .putBoolean(KEY_FOLDER_GLASS_MIGRATED, true).apply();
            } else {
                p.edit().putBoolean(KEY_FOLDER_GLASS_MIGRATED, true).apply();
            }
        }
        return Math.max(FOLDER_OPACITY_MIN_PERCENT,
                Math.min(FOLDER_OPACITY_MAX_PERCENT, v));
    }

    /**
     * Folder popup glass gradient from its center stop: alpha
     * stops 40/35/30% (scaled from the center alpha, so the
     * folder slider and the blur tint reduction flow through),
     * start lightened, end darkened. Shared by the open/close
     * morph (FolderAnimationManager) and the settled popup
     * (Folder) so both render the identical surface.
     */
    public static void applyFolderGlassGradient(
            GradientDrawable bg, int centerColor) {
        bg.setOrientation(GradientDrawable.Orientation.BL_TR);
        int a = Color.alpha(centerColor);
        bg.setColors(new int[]{
                withAlpha(shade(centerColor, 1.35f), Math.round(a * 40f / 35f)),
                centerColor,
                withAlpha(shade(centerColor, 0.72f), Math.round(a * 30f / 35f))});
    }

    private static int withAlpha(int color, int alpha) {
        return (color & 0x00FFFFFF) | (Math.min(255, alpha) << 24);
    }

    private static int shade(int color, float factor) {
        return Color.argb(Color.alpha(color),
                Math.min(255, Math.round(Color.red(color) * factor)),
                Math.min(255, Math.round(Color.green(color) * factor)),
                Math.min(255, Math.round(Color.blue(color) * factor)));
    }

    public static final String KEY_FOLDER_ALWAYS_OPEN = "folder_always_open";

    /** Built-in folders render always-open as large panels (default). */
    public static boolean folderAlwaysOpen(Context c) {
        return prefs(c).getBoolean(KEY_FOLDER_ALWAYS_OPEN, true);
    }

    /**
     * Scale a glass stop color's alpha by the folder slider,
     * relative to the 55% glass default: at 55 the stop alpha is
     * unchanged (widget-identical), at 100 it is 100/55x.
     *
     * v0.5.17: while the pre-blurred wallpaper is active under
     * the folder surfaces (panel, popup, closed preview -- the
     * only consumers of this method), the tint alpha is lowered
     * by WallpaperBlur.BLUR_TINT_FACTOR so the blurred wallpaper
     * shows through; the slider stays relative exactly as before.
     * Without blur the result is identical to v0.5.16.
     */
    public static int withFolderOpacity(Context c, int color) {
        int base = (color >>> 24) & 0xFF;
        float factor = folderOpacityPercent(c)
                / (float) FOLDER_OPACITY_DEFAULT_PERCENT;
        if (WallpaperBlur.isActive(c)) {
            factor *= WallpaperBlur.BLUR_TINT_FACTOR;
        }
        int alpha = Math.min(255, Math.round(base * factor));
        return (color & 0x00FFFFFF) | (alpha << 24);
    }

    public static final String KEY_WIDGET_STYLE = "widget_style";
    public static final String WIDGET_STYLE_BENTO = "bento";
    public static final String WIDGET_STYLE_CLASSIC = "classic";
    public static final String WIDGET_STYLE_DUO = "duo";
    public static final String WIDGET_STYLE_STRIP = "strip";

    /** Ringkasan widget style id; bento is the default since v0.5.2. */
    public static String widgetStyle(Context c) {
        String v = prefs(c).getString(KEY_WIDGET_STYLE, WIDGET_STYLE_BENTO);
        if (WIDGET_STYLE_CLASSIC.equals(v) || WIDGET_STYLE_DUO.equals(v)
                || WIDGET_STYLE_STRIP.equals(v)) {
            return v;
        }
        return WIDGET_STYLE_BENTO;
    }

    // Blur status bridge for the Kotlin settings screen. CI run
    // 50537791422 showed the Kotlin compiler intermittently
    // failing to resolve WallpaperBlur (Java) directly while
    // ThemePrefs resolves fine, so settings reads the status
    // through here as plain ints.
    public static final int BLUR_NO_PERMISSION = 0;
    public static final int BLUR_ENGINE_WALLPAPER = 1;
    public static final int BLUR_PREPARING = 2;
    public static final int BLUR_ACTIVE = 3;
    public static final int BLUR_UNAVAILABLE = 4;

    /** Ensure blur state is current, then return its status. */
    public static int blurStatus(Context c) {
        WallpaperBlur.ensure(c);
        switch (WallpaperBlur.status(c)) {
            case ENGINE_WALLPAPER: return BLUR_ENGINE_WALLPAPER;
            case PREPARING: return BLUR_PREPARING;
            case ACTIVE: return BLUR_ACTIVE;
            case UNAVAILABLE: return BLUR_UNAVAILABLE;
            case NO_PERMISSION:
            default: return BLUR_NO_PERMISSION;
        }
    }

    /** Read-only system accent (dynamic color), for our own settings UI. */
    public static int accentColor(Context c) {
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
}
