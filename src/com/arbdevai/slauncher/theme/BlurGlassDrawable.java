package com.arbdevai.slauncher.theme;

import android.graphics.Canvas;
import android.graphics.ColorFilter;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

import java.lang.ref.WeakReference;

/**
 * Glass pill background that can sit on the pre-blurred wallpaper
 * (v0.5.17). Draws, in order: the blurred crop matching this
 * drawable's on-screen position (only while WallpaperBlur is
 * active), the existing diagonal tint gradient (alpha lowered
 * while blur is active so the wallpaper shows through), and the
 * existing bright stroke. Without blur it renders exactly the
 * v0.5.16 clear-glass gradient.
 */
public final class BlurGlassDrawable extends Drawable {

    private final float mRadiusPx;
    private final int[] mClearColors;
    private final int[] mBlurColors;
    private final GradientDrawable mTint;
    private final RectF mBoundsF = new RectF();
    private int mAlpha = 255;
    private WeakReference<View> mHostView;

    public BlurGlassDrawable(float radiusPx,
                             int[] clearColors, int[] blurColors,
                             int strokeWidthPx, int strokeColor) {
        mRadiusPx = radiusPx;
        mClearColors = clearColors;
        mBlurColors = blurColors;
        mTint = new GradientDrawable(GradientDrawable.Orientation.TL_BR, clearColors);
        mTint.setCornerRadius(radiusPx);
        mTint.setStroke(strokeWidthPx, strokeColor);
    }

    /** The view hosting this drawable (possibly through a
     *  LayerDrawable inset); its on-screen position anchors the
     *  blurred crop. */
    public void setHostView(View view) {
        mHostView = new WeakReference<>(view);
    }

    @Override
    public void draw(Canvas canvas) {
        Rect bounds = getBounds();
        if (bounds.width() <= 0 || bounds.height() <= 0) return;
        boolean blur = false;
        View view = mHostView != null ? mHostView.get() : null;
        if (view != null) {
            mBoundsF.set(bounds);
            // The drawable may be inset inside its view (search
            // pill), so the crop uses bounds in view coordinates.
            blur = WallpaperBlur.drawBlur(canvas, view, mBoundsF, mRadiusPx, mAlpha);
        }
        mTint.setColors(blur ? mBlurColors : mClearColors);
        mTint.setBounds(bounds);
        mTint.setAlpha(mAlpha);
        mTint.draw(canvas);
    }

    @Override
    public void setAlpha(int alpha) {
        if (mAlpha != alpha) {
            mAlpha = alpha;
            invalidateSelf();
        }
    }

    @Override
    public int getAlpha() {
        return mAlpha;
    }

    @Override
    public void setColorFilter(ColorFilter colorFilter) {
        mTint.setColorFilter(colorFilter);
    }

    @Override
    public int getOpacity() {
        return PixelFormat.TRANSLUCENT;
    }
}
