package com.arbdevai.slauncher.theme;

import android.app.WallpaperColors;
import android.app.WallpaperManager;
import android.content.Context;
import android.content.SharedPreferences;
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
    // Floor 25%: preview glass folder is mostly transparent; the
    // dark tint + white stroke keep mini icons readable, and the
    // user can raise it back if labels wash out on bright wallpaper.
    // Default 55% (v0.5.13 glass) replaces the old 85% bento panel;
    // an explicitly saved slider value is untouched.
    public static final int FOLDER_OPACITY_MIN_PERCENT = 25;
    public static final int FOLDER_OPACITY_MAX_PERCENT = 100;
    public static final int FOLDER_OPACITY_DEFAULT_PERCENT = 55;

    /** Folder panel (popup + always-open built-in folder) opacity. */
    public static int folderOpacityPercent(Context c) {
        int p = prefs(c).getInt(
                KEY_FOLDER_OPACITY_PERCENT, FOLDER_OPACITY_DEFAULT_PERCENT);
        return Math.max(FOLDER_OPACITY_MIN_PERCENT,
                Math.min(FOLDER_OPACITY_MAX_PERCENT, p));
    }

    public static final String KEY_FOLDER_ALWAYS_OPEN = "folder_always_open";

    /** Built-in folders render always-open as large panels (default). */
    public static boolean folderAlwaysOpen(Context c) {
        return prefs(c).getBoolean(KEY_FOLDER_ALWAYS_OPEN, true);
    }

    /** Scale a color's alpha by the folder opacity setting. */
    public static int withFolderOpacity(Context c, int color) {
        int alpha = Math.round(255f * folderOpacityPercent(c) / 100f);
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
