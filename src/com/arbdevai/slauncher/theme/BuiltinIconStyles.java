package com.arbdevai.slauncher.theme;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.ColorMatrix;
import android.graphics.ColorMatrixColorFilter;
import android.graphics.Paint;
import android.graphics.drawable.AdaptiveIconDrawable;
import android.graphics.drawable.BitmapDrawable;
import android.graphics.drawable.ColorDrawable;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.InsetDrawable;
import android.os.Build;

/**
 * Built-in SLauncher icon styles (own code): an icon pack that ships
 * inside the launcher instead of as a separate APK.
 *
 * Mechanism (audited donor paths):
 * - Glyph source 1: the app's own monochrome/themed layer
 *   (AdaptiveIconDrawable.getMonochrome, API 33+), the same layer the
 *   donor themed-icon path uses (BaseIconFactory.getMonochromeDrawable,
 *   IconProvider ThemeData injection from grayscale_icon_map).
 * - Glyph source 2 (apps without a monochrome layer): an alpha glyph
 *   generated from the original icon — luminance, contrast-stretched,
 *   flipped when the icon edges are bright. Same principle as the
 *   donor MonochromeIconFactory (forced-mono), reimplemented here
 *   because that factory reuses one shared bitmap and is only safe
 *   when drawn immediately; the provider returns drawables that are
 *   rendered later by the icon cache.
 * - The result is a new AdaptiveIconDrawable(solid tile, tinted glyph)
 *   with NO monochrome layer. That matters: BaseIconFactory only
 *   creates a mono bitmap when a monochrome layer exists (forced-mono
 *   flag is DISABLED), and BitmapInfo.newIcon falls back to the normal
 *   bitmap when there is no mono bitmap — so the system themed-icon
 *   colors cannot repaint over the chosen style. Icon shape still
 *   comes from the system mask (config_icon_mask) via the adaptive
 *   icon mask; there is no second shape picker.
 * - Rendered bitmaps are cached by the donor IconCache (DB + memory)
 *   exactly like normal icons; the style id is part of
 *   getSystemIconState() so changing style invalidates the cache.
 *   Generation runs on the model thread during icon loading, once per
 *   icon per style change.
 *
 * One active source: a built-in style and an external icon pack are
 * mutually exclusive in settings (selecting one clears the other).
 * Adding a style: add an id + colors in {@link #build} and a row
 * in SLauncherSettingsActivity; the engine needs no other change.
 */
public final class BuiltinIconStyles {
    public static final String STYLE_NONE = "";
    public static final String STYLE_FRESH = "fresh";
    public static final String STYLE_VOLT = "volt";
    public static final String STYLE_MONO = "mono";
    public static final String STYLE_WARNA = "warna";

    private static final int GLYPH_SIZE = 192;

    // Fallback tiles for S Warna when the original icon has no usable
    // dominant color (near-grey icons). Picked by package hash so the
    // same app always gets the same tile.
    private static final int[] PALETTE = {
            0xFF1A73E8, 0xFF0E7C86, 0xFF188038, 0xFFE8710A,
            0xFFD93025, 0xFF7B1FA2, 0xFFC2185B, 0xFF3949AB,
    };

    private BuiltinIconStyles() {}

    public static String currentStyle(Context context) {
        return ThemePrefs.iconStyle(context);
    }

    public static boolean isActive(Context context) {
        return !STYLE_NONE.equals(currentStyle(context));
    }

    /**
     * Applies the currently selected built-in style to {@code base}.
     * Returns {@code base} unchanged when no style is selected.
     */
    public static Drawable apply(Context context, Drawable base, String packageName) {
        return applyStyle(currentStyle(context), base, packageName);
    }

    /** Applies a specific style; used by the settings preview too. */
    public static Drawable applyStyle(String style, Drawable base, String packageName) {
        if (base == null || style == null || STYLE_NONE.equals(style)) {
            return base;
        }
        try {
            return build(style, base, packageName);
        } catch (Exception e) {
            // A style must never break icon loading; fall back to the
            // original icon for this app only.
            return base;
        }
    }

    // S Fresh polish factors (measured, deliberately mild so brand
    // colors and skin tones do not go neon): saturation x1.18,
    // contrast x1.06 around mid-grey, brightness +5/255.
    private static final float FRESH_SATURATION = 1.18f;
    private static final float FRESH_CONTRAST = 1.06f;
    private static final float FRESH_BRIGHTNESS = 5f;
    private static final int FRESH_CLEAN_TILE = 0xFFF7F8FA;

    /**
     * S Fresh: the original icon stays colored and recognizable,
     * polished brighter/fresher on a clean consistent tile.
     * The tile color is sampled from the icon's own edge (its
     * background), enhanced the same way, so composition and brand
     * contrast survive; transparent/legacy icons get a clean light
     * tile. The enhanced icon is inset to ~88% so every app gets the
     * same breathing room inside the system mask shape.
     */
    private static Drawable buildFresh(Drawable base) {
        Bitmap rendered = render(base);
        Bitmap enhanced = enhance(rendered);
        int tile = edgeTileColor(rendered);
        Drawable fg = new InsetDrawable(new BitmapDrawable(null, enhanced), 0.19f);
        return new AdaptiveIconDrawable(new ColorDrawable(tile), fg);
    }

    private static Bitmap enhance(Bitmap src) {
        ColorMatrix saturation = new ColorMatrix();
        saturation.setSaturation(FRESH_SATURATION);
        float t = (1f - FRESH_CONTRAST) / 2f * 255f + FRESH_BRIGHTNESS;
        ColorMatrix contrast = new ColorMatrix(new float[]{
                FRESH_CONTRAST, 0, 0, 0, t,
                0, FRESH_CONTRAST, 0, 0, t,
                0, 0, FRESH_CONTRAST, 0, t,
                0, 0, 0, 1, 0,
        });
        contrast.preConcat(saturation);
        Paint paint = new Paint(Paint.FILTER_BITMAP_FLAG);
        paint.setColorFilter(new ColorMatrixColorFilter(contrast));
        Bitmap out = Bitmap.createBitmap(src.getWidth(), src.getHeight(),
                Bitmap.Config.ARGB_8888);
        new Canvas(out).drawBitmap(src, 0, 0, paint);
        return out;
    }

    /** Average opaque edge color, enhanced; clean tile if transparent. */
    private static int edgeTileColor(Bitmap src) {
        int size = src.getWidth();
        int[] pixels = new int[size * size];
        src.getPixels(pixels, 0, size, 0, 0, size, size);
        long r = 0;
        long g = 0;
        long b = 0;
        int count = 0;
        int step = Math.max(1, size / 32);
        for (int x = 0; x < size; x += step) {
            int[] edge = {pixels[x], pixels[(size - 1) * size + x]};
            for (int p : edge) {
                if (Color.alpha(p) > 200) {
                    r += Color.red(p);
                    g += Color.green(p);
                    b += Color.blue(p);
                    count++;
                }
            }
        }
        for (int y = 0; y < size; y += step) {
            int[] edge = {pixels[y * size], pixels[y * size + size - 1]};
            for (int p : edge) {
                if (Color.alpha(p) > 200) {
                    r += Color.red(p);
                    g += Color.green(p);
                    b += Color.blue(p);
                    count++;
                }
            }
        }
        if (count < 8) {
            return FRESH_CLEAN_TILE;
        }
        int tile = Color.rgb((int) (r / count), (int) (g / count), (int) (b / count));
        float[] hsv = new float[3];
        Color.colorToHSV(tile, hsv);
        // Clean the tile: slightly calmer than the glyph so the icon
        // pops, and never muddy-dark or blown-out white.
        hsv[1] = Math.min(hsv[1] * 0.92f, 0.85f);
        hsv[2] = Math.max(0.35f, Math.min(0.98f, hsv[2] * 1.03f + 0.01f));
        return Color.HSVToColor(hsv);
    }

    private static Drawable build(String style, Drawable base, String packageName) {
        if (STYLE_FRESH.equals(style)) {
            return buildFresh(base);
        }
        Bitmap rendered = null;
        int bg;
        int glyphColor;
        switch (style) {
            case STYLE_VOLT:
                bg = 0xFF101214;
                glyphColor = 0xFFC6F135;
                break;
            case STYLE_MONO:
                bg = 0xFFF2F2F2;
                glyphColor = 0xFF141619;
                break;
            case STYLE_WARNA:
                rendered = render(base);
                bg = dominantTileColor(rendered, packageName);
                glyphColor = luminance(bg) > 0.6f ? 0xFF141619 : Color.WHITE;
                break;
            default:
                return base;
        }

        Drawable glyph = monochromeGlyph(base);
        if (glyph != null) {
            glyph = glyph.mutate();
            glyph.setTint(glyphColor);
            // Monochrome layers are authored for the adaptive-icon
            // foreground viewport; a small extra inset gives the tile
            // breathing room without shrinking the glyph much.
            glyph = new InsetDrawable(glyph, 0.05f);
        } else {
            if (rendered == null) {
                rendered = render(base);
            }
            Bitmap alpha = generateAlphaGlyph(rendered, glyphColor);
            // The generated glyph spans the full visible icon; as an
            // adaptive foreground it would be scaled up by the extra
            // inset viewport (1 + 2 * 0.25). Inset 0.20 brings it back
            // to ~90% of the original size inside the tile.
            glyph = new InsetDrawable(new BitmapDrawable(null, alpha), 0.20f);
        }
        return new AdaptiveIconDrawable(new ColorDrawable(bg), glyph);
    }

    private static Drawable monochromeGlyph(Drawable base) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && base instanceof AdaptiveIconDrawable) {
            return ((AdaptiveIconDrawable) base).getMonochrome();
        }
        return null;
    }

    private static Bitmap render(Drawable base) {
        Bitmap bitmap = Bitmap.createBitmap(GLYPH_SIZE, GLYPH_SIZE, Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);
        Drawable d = base.mutate();
        d.setBounds(0, 0, GLYPH_SIZE, GLYPH_SIZE);
        d.draw(canvas);
        return bitmap;
    }

    /**
     * Alpha glyph from the rendered icon: luminance weighted by alpha,
     * contrast-stretched to full range, flipped when the border (the
     * icon background) is bright so the foreground shape stays opaque.
     */
    private static Bitmap generateAlphaGlyph(Bitmap src, int glyphColor) {
        int size = src.getWidth();
        int[] pixels = new int[size * size];
        src.getPixels(pixels, 0, size, 0, 0, size, size);
        int[] values = new int[pixels.length];
        int min = 255;
        int max = 0;
        for (int i = 0; i < pixels.length; i++) {
            int p = pixels[i];
            int a = Color.alpha(p);
            int lum = (int) (0.299f * Color.red(p) + 0.587f * Color.green(p)
                    + 0.114f * Color.blue(p));
            int v = lum * a / 255;
            values[i] = v;
            if (a > 16) {
                min = Math.min(min, v);
                max = Math.max(max, v);
            }
        }
        if (min > max) {
            min = 0;
            max = 255;
        }
        // Border average decides flip: bright background -> glyph is
        // the darker foreground, so invert after stretching.
        long borderSum = 0;
        int borderCount = 0;
        for (int x = 0; x < size; x++) {
            borderSum += values[x] + values[(size - 1) * size + x];
            borderCount += 2;
        }
        for (int y = 0; y < size; y++) {
            borderSum += values[y * size] + values[y * size + size - 1];
            borderCount += 2;
        }
        float borderAvg = borderCount == 0 ? 0 : (float) borderSum / borderCount;
        boolean flip = max > min && (borderAvg - min) / (max - min) > 0.5f;

        int rgb = glyphColor & 0x00FFFFFF;
        int[] out = new int[pixels.length];
        int range = Math.max(1, max - min);
        for (int i = 0; i < values.length; i++) {
            int v = Math.round((values[i] - min) * 255f / range);
            v = Math.max(0, Math.min(255, v));
            if (flip) {
                v = 255 - v;
            }
            // Keep fully transparent source pixels transparent so
            // legacy icons keep their silhouette.
            if (Color.alpha(pixels[i]) < 16) {
                v = 0;
            }
            out[i] = (v << 24) | rgb;
        }
        Bitmap glyph = Bitmap.createBitmap(size, size, Bitmap.Config.ARGB_8888);
        glyph.setPixels(out, 0, size, 0, 0, size, size);
        return glyph;
    }

    /** Dominant saturated color of the icon, adjusted into a tile color. */
    private static int dominantTileColor(Bitmap src, String packageName) {
        int size = src.getWidth();
        int[] pixels = new int[size * size];
        src.getPixels(pixels, 0, size, 0, 0, size, size);
        float[] bucketWeight = new float[36];
        long[] bucketR = new long[36];
        long[] bucketG = new long[36];
        long[] bucketB = new long[36];
        float[] hsv = new float[3];
        for (int i = 0; i < pixels.length; i += 4) {
            int p = pixels[i];
            if (Color.alpha(p) < 128) {
                continue;
            }
            Color.colorToHSV(p, hsv);
            if (hsv[1] < 0.25f || hsv[2] < 0.15f) {
                continue;
            }
            int bucket = Math.min(35, (int) (hsv[0] / 10f));
            float weight = hsv[1] * hsv[2];
            bucketWeight[bucket] += weight;
            bucketR[bucket] += (long) (Color.red(p) * weight);
            bucketG[bucket] += (long) (Color.green(p) * weight);
            bucketB[bucket] += (long) (Color.blue(p) * weight);
        }
        int best = -1;
        float bestWeight = 0;
        for (int i = 0; i < 36; i++) {
            if (bucketWeight[i] > bestWeight) {
                bestWeight = bucketWeight[i];
                best = i;
            }
        }
        if (best < 0 || bestWeight <= 0) {
            int hash = packageName == null ? 0 : Math.abs(packageName.hashCode());
            return PALETTE[hash % PALETTE.length];
        }
        int r = (int) (bucketR[best] / bestWeight);
        int g = (int) (bucketG[best] / bestWeight);
        int b = (int) (bucketB[best] / bestWeight);
        Color.RGBToHSV(r, g, b, hsv);
        hsv[1] = Math.max(0.45f, Math.min(0.95f, hsv[1]));
        hsv[2] = Math.max(0.45f, Math.min(0.90f, hsv[2]));
        return Color.HSVToColor(hsv);
    }

    private static float luminance(int color) {
        return (0.299f * Color.red(color) + 0.587f * Color.green(color)
                + 0.114f * Color.blue(color)) / 255f;
    }
}
