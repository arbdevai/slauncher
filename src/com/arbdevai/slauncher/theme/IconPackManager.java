package com.arbdevai.slauncher.theme;

import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageInfo;
import android.os.SystemClock;
import android.content.res.Resources;
import android.content.res.XmlResourceParser;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.Rect;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.DrawableWrapper;
import android.text.TextUtils;
import android.util.Log;
import android.util.LruCache;

import org.xmlpull.v1.XmlPullParser;
import org.xmlpull.v1.XmlPullParserFactory;

import java.io.InputStream;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Standard ADW-style icon pack support (own code): reads appfilter.xml
 * from the selected pack (res/xml/appfilter, fallback assets/appfilter.xml)
 * mapping ComponentInfo{pkg/class} -> drawable name, then loads that
 * drawable from the pack's resources.
 *
 * Masking (v0.5.11): appfilter may also declare
 * {@code <iconback img>}, {@code <iconmask img>}, {@code <iconupon img>}
 * and {@code <scale factor>} (the ADW/Nova convention; a pack may list
 * several backs, either as repeated iconback tags or as img1..imgN
 * attributes on one tag). Apps the pack does not map are then rendered
 * as: iconback tile, original icon scaled by factor on top, the whole
 * composite cut by iconmask, iconupon last. The back for an app is
 * picked by package-name hash so the same app always gets the same
 * tile. Mapped apps are untouched, and a pack without iconback/iconmask
 * keeps the previous behavior (unmapped apps fall back to their normal
 * system-shaped/themed icon). Any masking failure (declared drawable
 * missing or broken) also falls back to the normal icon, never crashes.
 *
 * Caching: the rendered masked bitmap is kept in a small LruCache keyed
 * by pack + component + dpi + the app's lastUpdateTime (so an updated
 * app does not keep its old masked icon), cleared whenever a pack is
 * (re)loaded. On top of that the donor IconCache caches the final
 * bitmap like any other icon; the pack name is part of
 * LauncherIconProvider.getSystemIconState(), so switching packs
 * invalidates that cache and no stale masked icon survives.
 *
 * Pack updates (v0.5.12): updating the selected pack APK keeps the same
 * package name, so name alone cannot tell old from new. A pack stamp
 * (longVersionCode + lastUpdateTime, see {@link #packStamp}) is part of
 * both the reload check here and getSystemIconState(), so a same-package
 * pack update reloads resources/appfilter and invalidates the donor
 * cache exactly like switching packs does.
 */
public final class IconPackManager {
    private static final String TAG = "SLauncherIconPack";

    // Rendered masked-icon size. Deliberately above the 192px nodpi
    // PNGs packs ship so the factory never upscales (blurs) the masked
    // bitmap on high-density grids; it scales the returned drawable
    // into the real icon bitmap size.
    private static final int MASK_SIZE = 256;
    private static final float DEFAULT_SCALE = 1f;

    // How long a queried pack stamp may be reused. ensureLoaded() runs
    // per icon during a model load; a PackageManager query per icon is
    // a binder call each, so bursts share one query. The package-change
    // callback in LauncherAppState invalidates this cache before
    // checking, so a real pack update is never hidden by the throttle.
    private static final long STAMP_TTL_MS = 1000;

    private static String sLoadedPack;
    private static String sLoadedStamp = "";
    private static String sStampCachePack;
    private static String sStampCacheValue = "";
    private static long sStampCacheAtMs;
    private static Resources sPackRes;
    private static Map<String, String> sMap = new HashMap<>();
    private static List<String> sIconBacks = new ArrayList<>();
    private static String sIconMask;
    private static String sIconUpon;
    private static float sScale = DEFAULT_SCALE;

    private static final LruCache<String, Bitmap> sMaskedCache =
            new LruCache<String, Bitmap>(4 * 1024 * 1024) {
                @Override
                protected int sizeOf(String key, Bitmap bitmap) {
                    return bitmap.getByteCount();
                }
            };

    private IconPackManager() {}

    public static synchronized Drawable getPackIcon(
            Context context, ComponentName component, int iconDpi) {
        if (!ensureLoaded(context) || component == null) {
            return null;
        }
        String drawableName = sMap.get(component.flattenToString());
        if (drawableName == null) {
            drawableName = sMap.get(component.getPackageName());
        }
        if (TextUtils.isEmpty(drawableName)) {
            return null;
        }
        Drawable drawable = loadPackDrawable(drawableName, iconDpi);
        return drawable == null ? null : new FinalIconDrawable(drawable);
    }

    /**
     * Marker for a drawable that is already a finished icon tile: a
     * mapped pack drawable or a rendered masking composite. The pack
     * tile shape is final, so BaseIconFactory must not wrap it in a
     * white adaptive tile, shrink it by the legacy-icon factor, or cut
     * it with the system mask (that double tile/shrink is what made
     * installed theme icons look wrong); it only applies the same
     * visible-area normalization every icon gets. VectorDrawable pack
     * drawables pass through unchanged: they re-render crisply at
     * whatever bounds the factory sets, intrinsic size comes from the
     * vector's width/height (density-scaled by getDrawableForDensity).
     */
    public static final class FinalIconDrawable extends DrawableWrapper {
        public FinalIconDrawable(Drawable delegate) {
            super(delegate);
        }
    }

    /**
     * Renders {@code base} (the app's normal icon) into the active
     * pack's masking tile, or returns null when masking does not apply:
     * no pack selected, the app is mapped by the pack (mapped apps keep
     * their pack drawable / previous fallback exactly), the pack
     * declares neither iconback nor iconmask, or rendering failed.
     * Callers fall back to {@code base} (plus built-in style) on null.
     */
    public static synchronized Drawable getMaskedIcon(
            Context context, ComponentName component, Drawable base, int iconDpi) {
        if (base == null || component == null || !ensureLoaded(context)) {
            return null;
        }
        if (sIconBacks.isEmpty() && sIconMask == null) {
            return null;
        }
        // Mapped apps are never masked, even if their pack drawable is
        // missing/broken: they keep the exact pre-masking fallback.
        if (sMap.containsKey(component.flattenToString())
                || sMap.containsKey(component.getPackageName())) {
            return null;
        }
        // Day is part of the key so a dynamic calendar icon re-renders
        // after midnight when IconCache re-asks; other apps are not
        // re-asked daily, so this costs them nothing.
        java.util.Calendar now = java.util.Calendar.getInstance();
        String key = sLoadedPack + '|' + sLoadedStamp + '|' + component.flattenToString()
                + '|' + iconDpi + '|' + lastUpdateTime(context, component.getPackageName())
                + '|' + now.get(java.util.Calendar.YEAR)
                + '-' + now.get(java.util.Calendar.DAY_OF_YEAR);
        Bitmap cached = sMaskedCache.get(key);
        if (cached != null) {
            return new FinalIconDrawable(
                    new BitmapDrawable(context.getResources(), cached));
        }
        try {
            Bitmap rendered = renderMasked(component, base, iconDpi);
            if (rendered == null) {
                return null;
            }
            sMaskedCache.put(key, rendered);
            return new FinalIconDrawable(
                    new BitmapDrawable(context.getResources(), rendered));
        } catch (Exception e) {
            Log.w(TAG, "Masking failed for " + component.flattenToString(), e);
            return null;
        }
    }

    private static Bitmap renderMasked(
            ComponentName component, Drawable base, int iconDpi) {
        Drawable back = null;
        if (!sIconBacks.isEmpty()) {
            int index = Math.floorMod(
                    component.getPackageName().hashCode(), sIconBacks.size());
            back = loadPackDrawable(sIconBacks.get(index), iconDpi);
            if (back == null) {
                return null;
            }
        }
        Drawable mask = null;
        if (sIconMask != null) {
            mask = loadPackDrawable(sIconMask, iconDpi);
            if (mask == null) {
                return null;
            }
        }
        Drawable upon = null;
        if (sIconUpon != null) {
            upon = loadPackDrawable(sIconUpon, iconDpi);
            if (upon == null) {
                return null;
            }
        }

        Bitmap out = Bitmap.createBitmap(MASK_SIZE, MASK_SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(out);
        Rect savedBaseBounds = new Rect(base.getBounds());
        try {
            int layer = mask != null
                    ? canvas.saveLayer(0, 0, MASK_SIZE, MASK_SIZE, null) : -1;
            if (back != null) {
                drawFull(back, canvas);
            }
            int scaled = Math.max(1, Math.round(MASK_SIZE * sScale));
            int offset = (MASK_SIZE - scaled) / 2;
            Drawable icon = base.mutate();
            icon.setBounds(offset, offset, offset + scaled, offset + scaled);
            icon.draw(canvas);
            if (mask != null) {
                Bitmap maskBitmap = Bitmap.createBitmap(
                        MASK_SIZE, MASK_SIZE, Bitmap.Config.ARGB_8888);
                drawFull(mask, new Canvas(maskBitmap));
                Paint maskPaint = new Paint(Paint.FILTER_BITMAP_FLAG);
                maskPaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.DST_IN));
                canvas.drawBitmap(maskBitmap, 0, 0, maskPaint);
                canvas.restoreToCount(layer);
            }
            if (upon != null) {
                drawFull(upon, canvas);
            }
        } finally {
            // The caller may still fall back to base; leave it as found.
            base.setBounds(savedBaseBounds);
        }
        return out;
    }

    private static void drawFull(Drawable drawable, Canvas canvas) {
        Drawable d = drawable.mutate();
        d.setBounds(0, 0, MASK_SIZE, MASK_SIZE);
        d.draw(canvas);
    }

    private static Drawable loadPackDrawable(String drawableName, int iconDpi) {
        int id = sPackRes.getIdentifier(drawableName, "drawable", sLoadedPack);
        if (id == 0) {
            id = sPackRes.getIdentifier(drawableName, "mipmap", sLoadedPack);
        }
        if (id == 0) {
            return null;
        }
        try {
            return iconDpi > 0
                    ? sPackRes.getDrawableForDensity(id, iconDpi, null)
                    : sPackRes.getDrawable(id, null);
        } catch (Exception e) {
            Log.w(TAG, "Failed loading pack drawable " + drawableName, e);
            return null;
        }
    }

    private static long lastUpdateTime(Context context, String packageName) {
        try {
            return context.getPackageManager()
                    .getPackageInfo(packageName, 0).lastUpdateTime;
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Stamp identifying the selected pack's current install:
     * {@code longVersionCode:lastUpdateTime}, or "" when no pack is
     * selected or the pack cannot be queried (removed mid-update etc.).
     * Callers treat "" as just another stamp value, so a pack vanishing
     * or reappearing still registers as a change and falls back safely.
     * Result is cached for {@link #STAMP_TTL_MS}; see the field comment.
     */
    public static synchronized String packStamp(Context context) {
        String pack = ThemePrefs.iconPack(context);
        if (TextUtils.isEmpty(pack)) {
            return "";
        }
        long now = SystemClock.uptimeMillis();
        if (pack.equals(sStampCachePack) && now - sStampCacheAtMs < STAMP_TTL_MS) {
            return sStampCacheValue;
        }
        String stamp = "";
        try {
            PackageInfo info = context.getPackageManager().getPackageInfo(pack, 0);
            // minSdk 30, so getLongVersionCode() (API 28+) always exists.
            stamp = info.getLongVersionCode() + ":" + info.lastUpdateTime;
        } catch (Exception e) {
            Log.w(TAG, "Failed querying icon pack stamp for " + pack, e);
        }
        sStampCachePack = pack;
        sStampCacheValue = stamp;
        sStampCacheAtMs = now;
        return stamp;
    }

    /** Drops the throttled stamp so the next query hits PackageManager. */
    public static synchronized void invalidateStampCache() {
        sStampCachePack = null;
        sStampCacheAtMs = 0;
    }

    /** Loads the selected pack if needed; true when a pack is usable. */
    private static boolean ensureLoaded(Context context) {
        String pack = ThemePrefs.iconPack(context);
        if (TextUtils.isEmpty(pack)) {
            return false;
        }
        String stamp = packStamp(context);
        if (!pack.equals(sLoadedPack) || !stamp.equals(sLoadedStamp)) {
            load(context, pack, stamp);
        }
        return sPackRes != null;
    }

    private static void load(Context context, String pack, String stamp) {
        sLoadedPack = pack;
        sLoadedStamp = stamp;
        sPackRes = null;
        sMap = new HashMap<>();
        sIconBacks = new ArrayList<>();
        sIconMask = null;
        sIconUpon = null;
        sScale = DEFAULT_SCALE;
        sMaskedCache.evictAll();
        InputStream in = null;
        XmlPullParser parser = null;
        try {
            Resources res = context.getPackageManager().getResourcesForApplication(pack);
            int xmlId = res.getIdentifier("appfilter", "xml", pack);
            if (xmlId != 0) {
                parser = res.getXml(xmlId);
            } else {
                in = res.getAssets().open("appfilter.xml");
                XmlPullParserFactory f = XmlPullParserFactory.newInstance();
                f.setNamespaceAware(false);
                parser = f.newPullParser();
                parser.setInput(in, "UTF-8");
            }
            int type;
            while ((type = parser.next()) != XmlPullParser.END_DOCUMENT) {
                if (type != XmlPullParser.START_TAG) {
                    continue;
                }
                String name = parser.getName();
                if ("item".equals(name)) {
                    String comp = parser.getAttributeValue(null, "component");
                    String drawable = parser.getAttributeValue(null, "drawable");
                    if (TextUtils.isEmpty(comp) || TextUtils.isEmpty(drawable)) {
                        continue;
                    }
                    // ComponentInfo{com.example/com.example.MainActivity}
                    int open = comp.indexOf('{');
                    int close = comp.lastIndexOf('}');
                    String flat = (open >= 0 && close > open)
                            ? comp.substring(open + 1, close) : comp;
                    ComponentName cn = ComponentName.unflattenFromString(flat);
                    sMap.put(cn != null ? cn.flattenToString() : flat, drawable);
                } else if ("iconback".equals(name)) {
                    // One img, or several backs as img1..imgN; a pack may
                    // also repeat the tag. Collect all, in order.
                    addBack(parser.getAttributeValue(null, "img"));
                    for (int i = 1; i <= 20; i++) {
                        addBack(parser.getAttributeValue(null, "img" + i));
                    }
                } else if ("iconmask".equals(name)) {
                    if (sIconMask == null) {
                        sIconMask = emptyToNull(parser.getAttributeValue(null, "img"));
                    }
                } else if ("iconupon".equals(name)) {
                    if (sIconUpon == null) {
                        sIconUpon = emptyToNull(parser.getAttributeValue(null, "img"));
                    }
                } else if ("scale".equals(name)) {
                    sScale = parseScale(parser.getAttributeValue(null, "factor"));
                }
            }
            sPackRes = res;
            Log.i(TAG, "Loaded icon pack " + pack + " with " + sMap.size()
                    + " mappings, backs=" + sIconBacks.size()
                    + " mask=" + sIconMask + " upon=" + sIconUpon
                    + " scale=" + sScale);
        } catch (Exception e) {
            Log.w(TAG, "Failed loading icon pack " + pack, e);
            sPackRes = null;
            sMap = new HashMap<>();
            sIconBacks = new ArrayList<>();
            sIconMask = null;
            sIconUpon = null;
            sScale = DEFAULT_SCALE;
        } finally {
            if (parser instanceof XmlResourceParser) {
                ((XmlResourceParser) parser).close();
            }
            if (in != null) {
                try {
                    in.close();
                } catch (Exception ignored) { }
            }
        }
    }

    private static void addBack(String img) {
        if (!TextUtils.isEmpty(img) && !sIconBacks.contains(img)) {
            sIconBacks.add(img);
        }
    }

    private static String emptyToNull(String value) {
        return TextUtils.isEmpty(value) ? null : value;
    }

    private static float parseScale(String factor) {
        if (TextUtils.isEmpty(factor)) {
            return DEFAULT_SCALE;
        }
        try {
            float value = Float.parseFloat(factor.trim());
            if (Float.isNaN(value) || Float.isInfinite(value) || value <= 0f) {
                return DEFAULT_SCALE;
            }
            // Packs declare 0..1; clamp so a bad factor cannot blow the
            // icon far past its tile (the mask would cut it anyway).
            return Math.min(value, 1f);
        } catch (NumberFormatException e) {
            return DEFAULT_SCALE;
        }
    }
}
