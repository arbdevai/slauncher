package com.arbdevai.slauncher.theme;

import android.app.WallpaperColors;
import android.appwidget.AppWidgetManager;
import android.app.WallpaperManager;
import android.content.BroadcastReceiver;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.Canvas;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Matrix;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.os.Build;
import android.os.Environment;
import android.os.Handler;
import android.os.Looper;
import android.os.ParcelFileDescriptor;
import android.view.View;
import android.view.WindowManager;

import androidx.core.content.ContextCompat;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.lang.ref.WeakReference;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * SLauncher v0.5.17: pre-blurred wallpaper for the home glass
 * surfaces (dock pill, search pill, always-open folder panel,
 * folder popup, closed-folder preview). v0.5.18 adds the
 * Ringkasan + Arus widgets (see widget/WidgetBlur.kt, which
 * composes per-widget RemoteViews bitmaps from this same bitmap).
 * v0.5.19 adds the drawer background + its search pill and the
 * long-press popup (ArrowPopup). Settings and the widget picker
 * deliberately stay unblurred for readability.
 *
 * How it works: with the user's explicit all-files-access grant
 * (MANAGE_EXTERNAL_STORAGE, chosen by the user in settings; never
 * requested at startup) the static system wallpaper is read once,
 * downscaled to about 1/4 of the screen, lifted toward white
 * (v0.5.20 preview-light glass) and box-blurred once on a background thread. The small bitmap is
 * cached in memory and in internal storage; glass surfaces draw
 * the crop that matches their on-screen position under the tint /
 * stroke / highlight they already had. No realtime blur, no
 * per-frame work beyond one small bitmap crop per surface.
 *
 * Fallback is the exact v0.5.16 clear glass whenever blur cannot
 * be trusted:
 *  - all-files access not granted, or
 *  - a live/engine wallpaper is active
 *    ({@code WallpaperManager.getWallpaperInfo() != null}): the
 *    static image on disk may be stale and must NOT be shown, or
 *  - the static wallpaper cannot be read (SecurityException,
 *    null file/drawable, decode failure).
 * A static picture set through the system "Wallpaper & style"
 * screen is ImageWallpaper: wallpaperInfo is null for it and the
 * blur path applies.
 *
 * Recompute triggers only: wallpaper changed broadcast, wallpaper
 * colors changed, permission/state re-check on resume and on
 * surface attach, screen size change, missing/corrupt cache.
 * The bitmap never leaves the device and is never logged.
 */
public final class WallpaperBlur {

    public enum Status {
        /** All-files access not granted; clear glass. */
        NO_PERMISSION,
        /** Live/engine wallpaper active; clear glass, stale static
         *  image deliberately not used. */
        ENGINE_WALLPAPER,
        /** Permission granted, static wallpaper, blur being made. */
        PREPARING,
        /** Permission granted, static wallpaper, blur ready. */
        ACTIVE,
        /** Permission granted, static wallpaper, but reading it
         *  failed; clear glass. */
        UNAVAILABLE,
    }

    /** Tint alpha multiplier while blur is active, so the blurred
     *  wallpaper shows through the existing glass tint. */
    public static final float BLUR_TINT_FACTOR = 0.18f;

    private static final String PREFS = "slauncher_blur";
    private static final String KEY_META = "cache_meta_v2";
    private static final String CACHE_FILE = "wallpaper_blur.png";
    /** Downscale divisor versus the full screen. */
    private static final int DOWNSCALE = 4;
    /** Box blur radius in downscaled pixels (~8px on screen,
     *  mild like the preview; v0.5.19 used 5x3 passes at 1/8
     *  scale and flattened the wallpaper into solid color). */
    private static final int BLUR_RADIUS = 2;
    private static final int BLUR_PASSES = 2;
    private static final float SATURATION = 1.0f;

    private static final Handler MAIN = new Handler(Looper.getMainLooper());
    private static final List<WeakReference<View>> LISTENERS = new ArrayList<>();

    private static volatile Bitmap sBitmap;
    /** Bumped every time a new blur bitmap is published; widget
     *  background caches key on it. */
    private static volatile int sBitmapVersion;
    private static volatile String sBitmapKey;
    private static volatile Status sStatus = Status.NO_PERMISSION;
    private static volatile boolean sComputing;
    private static volatile boolean sFailedForKey;
    private static boolean sWatching;
    private static Context sAppContext;

    private WallpaperBlur() {}

    // ------------------------------------------------------------ state

    public static boolean hasPermission() {
        return Environment.isExternalStorageManager();
    }

    /** True when a live/engine wallpaper is rendering the home
     *  screen. Static ImageWallpaper returns false. */
    public static boolean isEngineWallpaper(Context c) {
        try {
            return WallpaperManager.getInstance(c).getWallpaperInfo() != null;
        } catch (Exception e) {
            return false;
        }
    }

    public static Status status(Context c) {
        // Engine first: granting permission cannot enable blur
        // while an engine renders the wallpaper, and the settings
        // text must say so instead of asking for a broad grant.
        if (isEngineWallpaper(c)) return Status.ENGINE_WALLPAPER;
        if (!hasPermission()) return Status.NO_PERMISSION;
        if (sBitmap != null && sStatus == Status.ACTIVE) return Status.ACTIVE;
        if (sComputing) return Status.PREPARING;
        if (sFailedForKey) return Status.UNAVAILABLE;
        return Status.PREPARING;
    }

    private static volatile boolean sGateOpen;
    private static volatile long sGateCheckedAt;

    /** Blur bitmap ready and allowed to be drawn right now.
     *  Called from draw paths, so the permission/engine binder
     *  checks are cached for 500ms; revoking the grant or
     *  switching to an engine wallpaper still stops the blur
     *  within half a second, and ensure()/status() always check
     *  fresh. */
    public static boolean isActive(Context c) {
        if (sBitmap == null) return false;
        long now = android.os.SystemClock.uptimeMillis();
        if (now - sGateCheckedAt > 500) {
            sGateCheckedAt = now;
            sGateOpen = hasPermission() && !isEngineWallpaper(c);
        }
        return sGateOpen;
    }

    public static int bitmapVersion() {
        return sBitmapVersion;
    }

    /** The blurred bitmap, or null when blur must not be shown
     *  (no permission, engine wallpaper, not computed yet).
     *  Widget backgrounds compose their crop from this. */
    public static Bitmap blurBitmap(Context c) {
        return isActive(c) ? sBitmap : null;
    }

    /** Full screen bounds in px; the blur bitmap maps onto this
     *  rect, so widget crops are computed against it. */
    public static Rect screenBoundsPx(Context c) {
        return screenBounds(c);
    }

    public static void addListener(View v) {
        synchronized (LISTENERS) {
            for (WeakReference<View> ref : LISTENERS) {
                if (ref.get() == v) return;
            }
            LISTENERS.add(new WeakReference<>(v));
        }
    }

    public static void removeListener(View v) {
        synchronized (LISTENERS) {
            Iterator<WeakReference<View>> it = LISTENERS.iterator();
            while (it.hasNext()) {
                View cur = it.next().get();
                if (cur == null || cur == v) it.remove();
            }
        }
    }

    private static void notifyListeners() {
        MAIN.post(() -> {
            List<View> views = new ArrayList<>();
            synchronized (LISTENERS) {
                Iterator<WeakReference<View>> it = LISTENERS.iterator();
                while (it.hasNext()) {
                    View v = it.next().get();
                    if (v == null) it.remove();
                    else views.add(v);
                }
            }
            for (View v : views) v.invalidate();
        });
    }

    // ------------------------------------------------------------ ensure

    /**
     * Cheap state check; call on resume, on surface attach and
     * from settings. Starts the one background compute only when
     * permission + static wallpaper + a stale/missing cache say so.
     */
    public static void ensure(Context context) {
        Context app = context.getApplicationContext();
        sAppContext = app;
        watchWallpaper(app);
        if (isEngineWallpaper(app)) {
            setStatus(Status.ENGINE_WALLPAPER);
            return;
        }
        if (!hasPermission()) {
            setStatus(Status.NO_PERMISSION);
            return;
        }
        String key = cacheKey(app);
        if (sBitmap != null && key.equals(sBitmapKey)) {
            setStatus(Status.ACTIVE);
            return;
        }
        if (sComputing) {
            setStatus(Status.PREPARING);
            return;
        }
        if (sFailedForKey && key.equals(sBitmapKey)) {
            setStatus(Status.UNAVAILABLE);
            return;
        }
        sBitmapKey = key;
        sFailedForKey = false;
        sComputing = true;
        setStatus(Status.PREPARING);
        new Thread(() -> compute(app, key), "slauncher-wallpaper-blur").start();
    }

    /** Wallpaper changed: drop the in-memory key and recompute
     *  (debounced by the caller). Engine/static switches land here
     *  too, so fallback and blur follow without a launcher restart. */
    private static final Runnable REFRESH = WallpaperBlur::refreshForced;

    private static void refreshForced() {
        Context app = sAppContext;
        if (app == null) return;
        sBitmapKey = null;
        sFailedForKey = false;
        ensure(app);
        notifyListeners();
    }

    private static void setStatus(Status next) {
        if (sStatus != next) {
            sStatus = next;
            notifyListeners();
            notifyWidgets();
        }
    }

    /**
     * v0.5.18: Ringkasan + Arus widget backgrounds are RemoteViews
     * bitmaps, so a blur state change (permission granted, engine
     * wallpaper switched, recompute finished) must repaint them;
     * they cannot invalidate like the home glass views. Sent only
     * on an actual status transition, so widget paint calling
     * ensure() cannot loop. Component names are strings to keep
     * this class free of a widget-package dependency.
     */
    private static void notifyWidgets() {
        Context app = sAppContext;
        if (app == null) return;
        try {
            AppWidgetManager mgr = AppWidgetManager.getInstance(app);
            String[] providers = {
                    "com.arbdevai.slauncher.widget.SummaryWidgetProvider",
                    "com.arbdevai.slauncher.widget.CurrentWidgetProvider",
            };
            for (String name : providers) {
                ComponentName component = new ComponentName(app, name);
                int[] ids = mgr.getAppWidgetIds(component);
                if (ids.length == 0) continue;
                Intent intent = new Intent(AppWidgetManager.ACTION_APPWIDGET_UPDATE)
                        .setComponent(component)
                        .putExtra(AppWidgetManager.EXTRA_APPWIDGET_IDS, ids);
                app.sendBroadcast(intent);
            }
        } catch (Exception ignored) {
            // Widgets also repaint on their own tick / resize.
        }
    }

    private static void watchWallpaper(Context app) {
        if (sWatching) return;
        sWatching = true;
        try {
            BroadcastReceiver receiver = new BroadcastReceiver() {
                @Override
                public void onReceive(Context c, Intent intent) {
                    // Coalesce bursts (set wallpaper fires more
                    // than once on some builds).
                    MAIN.removeCallbacks(REFRESH);
                    MAIN.postDelayed(REFRESH, 350);
                }
            };
            ContextCompat.registerReceiver(app, receiver,
                    new IntentFilter(Intent.ACTION_WALLPAPER_CHANGED),
                    ContextCompat.RECEIVER_NOT_EXPORTED);
        } catch (Exception ignored) {
            // Colors listener below still covers most changes.
        }
        try {
            WallpaperManager.getInstance(app).addOnColorsChangedListener(
                    (colors, which) -> {
                        if ((which & WallpaperManager.FLAG_SYSTEM) != 0) {
                            MAIN.removeCallbacks(REFRESH);
                            MAIN.postDelayed(REFRESH, 350);
                        }
                    }, MAIN);
        } catch (Exception ignored) {
        }
    }

    // ------------------------------------------------------------ compute

    private static Rect screenBounds(Context c) {
        try {
            WindowManager wm = c.getSystemService(WindowManager.class);
            if (wm != null) return wm.getMaximumWindowMetrics().getBounds();
        } catch (Exception ignored) {
        }
        int w = c.getResources().getDisplayMetrics().widthPixels;
        int h = c.getResources().getDisplayMetrics().heightPixels;
        return new Rect(0, 0, w, h);
    }

    /**
     * Cache identity: screen size (rotation/resize recomputes),
     * wallpaper id on Android 14+, wallpaper colors and desired
     * size as the cross-version fallback. Any mismatch recomputes.
     */
    private static String cacheKey(Context c) {
        Rect screen = screenBounds(c);
        StringBuilder sb = new StringBuilder();
        sb.append(screen.width()).append('x').append(screen.height());
        try {
            WallpaperManager wm = WallpaperManager.getInstance(c);
            if (Build.VERSION.SDK_INT >= 34) {
                sb.append("|id=").append(wm.getWallpaperId(WallpaperManager.FLAG_SYSTEM));
            }
            WallpaperColors colors = wm.getWallpaperColors(WallpaperManager.FLAG_SYSTEM);
            if (colors != null) {
                sb.append("|c=").append(colors.getPrimaryColor().toArgb());
                if (colors.getSecondaryColor() != null) {
                    sb.append(',').append(colors.getSecondaryColor().toArgb());
                }
                if (colors.getTertiaryColor() != null) {
                    sb.append(',').append(colors.getTertiaryColor().toArgb());
                }
            }
            sb.append("|d=").append(wm.getDesiredMinimumWidth())
                    .append('x').append(wm.getDesiredMinimumHeight());
        } catch (Exception ignored) {
        }
        return sb.toString();
    }

    private static void compute(Context app, String key) {
        Bitmap result = null;
        try {
            result = loadDiskCache(app, key);
            if (result == null) {
                result = buildBlur(app);
                if (result != null) saveDiskCache(app, key, result);
            }
        } catch (Exception ignored) {
            result = null;
        }
        sComputing = false;
        // A newer ensure()/refresh may have superseded this key
        // while computing; only publish if still current, and
        // only while the grant + static wallpaper still hold.
        if (result != null && key.equals(sBitmapKey)
                && hasPermission() && !isEngineWallpaper(app)) {
            sBitmap = result;
            sBitmapVersion++;
            setStatus(Status.ACTIVE);
        } else if (key.equals(sBitmapKey)) {
            sFailedForKey = true;
            if (sBitmap == null) setStatus(Status.UNAVAILABLE);
        } else {
            // Superseded by a wallpaper change mid-compute; run
            // ensure again for the current state.
            MAIN.post(() -> ensure(app));
        }
        notifyListeners();
        notifyWidgets();
    }

    private static Bitmap loadDiskCache(Context app, String key) {
        try {
            SharedPreferences prefs = app.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
            if (!key.equals(prefs.getString(KEY_META, null))) return null;
            File file = new File(app.getFilesDir(), CACHE_FILE);
            if (!file.isFile() || file.length() == 0) return null;
            try (FileInputStream in = new FileInputStream(file)) {
                Bitmap bmp = BitmapFactory.decodeStream(in);
                if (bmp == null || bmp.getWidth() < 8 || bmp.getHeight() < 8) return null;
                return bmp;
            }
        } catch (Exception e) {
            return null;
        }
    }

    private static void saveDiskCache(Context app, String key, Bitmap bmp) {
        try {
            File file = new File(app.getFilesDir(), CACHE_FILE);
            try (FileOutputStream out = new FileOutputStream(file)) {
                bmp.compress(Bitmap.CompressFormat.PNG, 100, out);
            }
            app.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
                    .edit().putString(KEY_META, key).apply();
        } catch (Exception ignored) {
            // Memory cache still serves this session.
        }
    }

    /**
     * Read the static wallpaper once and produce the small blurred
     * bitmap. Returns null on any failure (caller falls back to
     * clear glass). Engine wallpaper is re-checked here so a
     * switch mid-compute cannot publish a stale static image.
     */
    private static Bitmap buildBlur(Context app) {
        if (!hasPermission() || isEngineWallpaper(app)) return null;
        Rect screen = screenBounds(app);
        int targetW = Math.max(16, screen.width() / DOWNSCALE);
        int targetH = Math.max(16, screen.height() / DOWNSCALE);

        Bitmap source = readWallpaperBitmap(app, targetW, targetH);
        if (source == null) return null;
        try {
            Bitmap small = Bitmap.createBitmap(targetW, targetH, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(small);
            Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
            ColorMatrix matrix = new ColorMatrix();
            matrix.setSaturation(SATURATION);
            // v0.5.20 preview glass is LIGHT: lift the blurred
            // wallpaper toward white (c*0.82 + 46, an 18% white
            // veil baked in) instead of saturating it. v0.5.19
            // saturated +12% and laid a dark blue-grey tint over
            // an opaque, over-blurred crop, which read as solid
            // blue/brown panels on the user's phone.
            ColorMatrix lift = new ColorMatrix(new float[]{
                    0.82f, 0, 0, 0, 46,
                    0, 0.82f, 0, 0, 46,
                    0, 0, 0.82f, 0, 46,
                    0, 0, 0, 1, 0});
            matrix.postConcat(lift);
            paint.setColorFilter(new ColorMatrixColorFilter(matrix));
            // Center-crop the source to the screen aspect, matching
            // how ImageWallpaper presents a static picture on one
            // page. Multi-page parallax offset is not exposed to
            // apps, so a scrolling wallpaper can be off by the page
            // offset horizontally; the blur keeps that soft.
            float scale = Math.max((float) targetW / source.getWidth(),
                    (float) targetH / source.getHeight());
            float drawW = source.getWidth() * scale;
            float drawH = source.getHeight() * scale;
            RectF dst = new RectF((targetW - drawW) / 2f, (targetH - drawH) / 2f,
                    (targetW + drawW) / 2f, (targetH + drawH) / 2f);
            canvas.drawBitmap(source, null, dst, paint);
            boxBlur(small, BLUR_RADIUS, BLUR_PASSES);
            return small;
        } finally {
            source.recycle();
        }
    }

    private static Bitmap readWallpaperBitmap(Context app, int targetW, int targetH) {
        WallpaperManager wm = WallpaperManager.getInstance(app);
        // Preferred: decode the wallpaper file sampled down, so a
        // full-resolution picture never lands in memory whole.
        try {
            BitmapFactory.Options bounds = new BitmapFactory.Options();
            bounds.inJustDecodeBounds = true;
            try (ParcelFileDescriptor pfd =
                         wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)) {
                if (pfd != null) {
                    BitmapFactory.decodeFileDescriptor(
                            pfd.getFileDescriptor(), null, bounds);
                }
            }
            if (bounds.outWidth > 0 && bounds.outHeight > 0) {
                BitmapFactory.Options opts = new BitmapFactory.Options();
                opts.inSampleSize = sampleSize(bounds.outWidth, bounds.outHeight,
                        targetW * 2, targetH * 2);
                // Fresh descriptor: the bounds decode may have
                // consumed the first one's file position.
                try (ParcelFileDescriptor pfd =
                             wm.getWallpaperFile(WallpaperManager.FLAG_SYSTEM)) {
                    if (pfd != null) {
                        Bitmap bmp = BitmapFactory.decodeFileDescriptor(
                                pfd.getFileDescriptor(), null, opts);
                        if (bmp != null) return bmp;
                    }
                }
            }
        } catch (IOException | RuntimeException ignored) { // incl. SecurityException
            // Fall through to getDrawable / clear-glass fallback.
        }
        try {
            Drawable drawable = wm.getDrawable();
            if (drawable == null) return null;
            int w = Math.max(1, drawable.getIntrinsicWidth());
            int h = Math.max(1, drawable.getIntrinsicHeight());
            // Cap the intermediate at 2x the blur target per axis,
            // keeping aspect; the center-crop happens in buildBlur.
            float cap = Math.min(1f, Math.min((float) (targetW * 2) / w,
                    (float) (targetH * 2) / h));
            // A very wide/tall wallpaper must still cover the
            // target after cropping, so never cap below cover size.
            float cover = Math.max((float) targetW / w, (float) targetH / h);
            float scale = Math.max(cap, cover);
            int bw = Math.max(1, Math.round(w * scale));
            int bh = Math.max(1, Math.round(h * scale));
            Bitmap bmp = Bitmap.createBitmap(bw, bh, Bitmap.Config.ARGB_8888);
            Canvas canvas = new Canvas(bmp);
            drawable.setBounds(0, 0, bw, bh);
            drawable.draw(canvas);
            return bmp;
        } catch (RuntimeException ignored) { // incl. SecurityException
            return null;
        }
    }

    private static int sampleSize(int w, int h, int reqW, int reqH) {
        int sample = 1;
        while (w / (sample * 2) >= reqW && h / (sample * 2) >= reqH) {
            sample *= 2;
        }
        return sample;
    }

    /** Separable sliding-window box blur, in place. Three passes
     *  approximate a Gaussian well enough at 1/4 scale. */
    private static void boxBlur(Bitmap bmp, int radius, int passes) {
        int w = bmp.getWidth();
        int h = bmp.getHeight();
        int[] pixels = new int[w * h];
        bmp.getPixels(pixels, 0, w, 0, 0, w, h);
        int[] tmp = new int[w * h];
        for (int pass = 0; pass < passes; pass++) {
            blurAxis(pixels, tmp, w, h, radius, true);
            blurAxis(tmp, pixels, w, h, radius, false);
        }
        bmp.setPixels(pixels, 0, w, 0, 0, w, h);
    }

    private static void blurAxis(int[] src, int[] dst, int w, int h,
                                 int radius, boolean horizontal) {
        int lines = horizontal ? h : w;
        int length = horizontal ? w : h;
        int window = radius * 2 + 1;
        for (int line = 0; line < lines; line++) {
            long sumA = 0, sumR = 0, sumG = 0, sumB = 0;
            for (int i = -radius; i <= radius; i++) {
                int p = src[index(line, clamp(i, length), w, horizontal)];
                sumA += (p >>> 24) & 0xFF;
                sumR += (p >> 16) & 0xFF;
                sumG += (p >> 8) & 0xFF;
                sumB += p & 0xFF;
            }
            for (int i = 0; i < length; i++) {
                dst[index(line, i, w, horizontal)] = (int) ((sumA / window) << 24
                        | (sumR / window) << 16 | (sumG / window) << 8 | (sumB / window));
                int outP = src[index(line, clamp(i - radius, length), w, horizontal)];
                int inP = src[index(line, clamp(i + radius + 1, length), w, horizontal)];
                sumA += ((inP >>> 24) & 0xFF) - ((outP >>> 24) & 0xFF);
                sumR += ((inP >> 16) & 0xFF) - ((outP >> 16) & 0xFF);
                sumG += ((inP >> 8) & 0xFF) - ((outP >> 8) & 0xFF);
                sumB += (inP & 0xFF) - (outP & 0xFF);
            }
        }
    }

    private static int index(int line, int pos, int w, boolean horizontal) {
        return horizontal ? line * w + pos : pos * w + line;
    }

    private static int clamp(int v, int length) {
        return Math.max(0, Math.min(length - 1, v));
    }

    // ------------------------------------------------------------ drawing

    private static final Paint BLUR_PAINT =
            new Paint(Paint.FILTER_BITMAP_FLAG | Paint.ANTI_ALIAS_FLAG);
    private static final int[] SCREEN_POS = new int[2];
    private static final RectF SRC_RECT = new RectF();
    private static final RectF DST_RECT = new RectF();
    private static final Path CLIP_PATH = new Path();
    private static final Matrix SRC_MATRIX = new Matrix();
    private static volatile long sLastDrawEnsure;

    /**
     * Draw the blurred crop under a glass surface. {@code view} is
     * the surface's view (for its on-screen position),
     * {@code localBounds} the surface rect in view coordinates,
     * clipped to a rounded rect of {@code radiusPx}. Returns false
     * when blur is not active; the caller then draws exactly the
     * v0.5.16 clear glass.
     */
    public static boolean drawBlur(Canvas canvas, View view, RectF localBounds,
                                   float radiusPx, int alpha) {
        view.getLocationOnScreen(SCREEN_POS);
        CLIP_PATH.reset();
        CLIP_PATH.addRoundRect(localBounds, radiusPx, radiusPx, Path.Direction.CW);
        return drawBlurClipped(canvas, view.getContext(),
                SCREEN_POS[0], SCREEN_POS[1], localBounds, CLIP_PATH, alpha);
    }

    /** Same, with a caller-provided clip path (folder preview
     *  icon shape) and the view's on-screen origin. */
    public static boolean drawBlurClipped(Canvas canvas, Context context,
                                          int screenX, int screenY,
                                          RectF localBounds, Path clipPath,
                                          int alpha) {
        Bitmap bmp = sBitmap;
        if (bmp == null || alpha <= 0 || !isActive(context)) return false;
        Rect screen = screenBounds(context);
        if (screen.width() <= 0 || screen.height() <= 0) return false;
        // Screen size changed since the bitmap was made (rotation):
        // keep drawing this frame, recompute for the next.
        if (!sComputing
                && (Math.abs(bmp.getWidth() * DOWNSCALE - screen.width()) > DOWNSCALE
                || Math.abs(bmp.getHeight() * DOWNSCALE - screen.height()) > DOWNSCALE)) {
            long now = android.os.SystemClock.uptimeMillis();
            if (now - sLastDrawEnsure > 1000) {
                sLastDrawEnsure = now;
                ensure(context);
            }
        }
        float scaleX = (float) bmp.getWidth() / screen.width();
        float scaleY = (float) bmp.getHeight() / screen.height();
        SRC_RECT.set((screenX + localBounds.left) * scaleX,
                (screenY + localBounds.top) * scaleY,
                (screenX + localBounds.right) * scaleX,
                (screenY + localBounds.bottom) * scaleY);
        DST_RECT.set(localBounds);
        // Clamp the source to the bitmap (surface partly
        // off-screen while paging) and shrink the destination by
        // the same proportion so the crop never stretches.
        if (SRC_RECT.left < 0) {
            DST_RECT.left -= SRC_RECT.left / scaleX;
            SRC_RECT.left = 0;
        }
        if (SRC_RECT.top < 0) {
            DST_RECT.top -= SRC_RECT.top / scaleY;
            SRC_RECT.top = 0;
        }
        if (SRC_RECT.right > bmp.getWidth()) {
            DST_RECT.right -= (SRC_RECT.right - bmp.getWidth()) / scaleX;
            SRC_RECT.right = bmp.getWidth();
        }
        if (SRC_RECT.bottom > bmp.getHeight()) {
            DST_RECT.bottom -= (SRC_RECT.bottom - bmp.getHeight()) / scaleY;
            SRC_RECT.bottom = bmp.getHeight();
        }
        if (SRC_RECT.width() <= 0 || SRC_RECT.height() <= 0
                || DST_RECT.width() <= 0 || DST_RECT.height() <= 0) {
            return false;
        }
        int save = canvas.save();
        canvas.clipPath(clipPath);
        BLUR_PAINT.setAlpha(Math.min(255, alpha));
        SRC_MATRIX.setRectToRect(SRC_RECT, DST_RECT, Matrix.ScaleToFit.FILL);
        canvas.drawBitmap(bmp, SRC_MATRIX, BLUR_PAINT);
        canvas.restoreToCount(save);
        return true;
    }
}
