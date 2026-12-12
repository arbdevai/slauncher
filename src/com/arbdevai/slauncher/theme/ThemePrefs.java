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
    public static final int ICON_SIZE_MAX_PERCENT = 120;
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
