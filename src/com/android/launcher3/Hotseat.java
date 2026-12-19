/*
 * Copyright (C) 2011 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.launcher3;

import static com.android.launcher3.LauncherAnimUtils.VIEW_TRANSLATE_X;
import static com.android.launcher3.util.MultiTranslateDelegate.INDEX_BUBBLE_ADJUSTMENT_ANIM;

import android.animation.AnimatorSet;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.SearchManager;
import android.content.ActivityNotFoundException;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.drawable.Drawable;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.LayerDrawable;
import android.graphics.Rect;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewDebug;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.TextView;

import com.android.launcher3.util.HorizontalInsettableView;
import com.android.launcher3.util.MultiTranslateDelegate;
import com.android.launcher3.views.ActivityContext;
import com.arbdevai.slauncher.theme.BlurGlassDrawable;
import com.arbdevai.slauncher.theme.WallpaperBlur;

/**
 * View class that represents the bottom row of the home screen.
 */
public class Hotseat extends CellLayout implements Insettable {

    // Ratio of empty space, qsb should take up to appear visually centered.
    public static final float QSB_CENTER_FACTOR = .325f;
    private static final int BUBBLE_BAR_ADJUSTMENT_ANIMATION_DURATION_MS = 250;

    @ViewDebug.ExportedProperty(category = "launcher")
    private boolean mHasVerticalHotseat;
    private Workspace<?> mWorkspace;
    private boolean mSendTouchToWorkspace;

    private final View mQsb;

    // SLauncher v0.5.13: fake-glass dock pill (cached drawable,
    // bounds refreshed in onDraw; no blur, Helio G35 friendly).
    private GradientDrawable mDockGlass;
    private final Rect mDockGlassBounds = new Rect();
    private final RectF mDockGlassBoundsF = new RectF();
    private boolean mDockGlassBlur;

    public Hotseat(Context context) {
        this(context, null);
    }

    public Hotseat(Context context, AttributeSet attrs) {
        this(context, attrs, 0);
    }

    public Hotseat(Context context, AttributeSet attrs, int defStyle) {
        super(context, attrs, defStyle);

        // SLauncher v0.5.14: the hosted Google QSB widget (wide,
        // below the dock, stuck to it) is replaced by a small
        // glass search pill ABOVE the dock, like the preview
        // theme. It occupies the old QSB slot, so state alpha /
        // translation handling keeps applying to it. Tapping it
        // opens the same global search the QSB opened.
        mQsb = createSearchPill(context);
        addView(mQsb);
    }

    /**
     * Returns orientation specific cell X given invariant order in the hotseat
     */
    public int getCellXFromOrder(int rank) {
        return mHasVerticalHotseat ? 0 : rank;
    }

    /**
     * Returns orientation specific cell Y given invariant order in the hotseat
     */
    public int getCellYFromOrder(int rank) {
        return mHasVerticalHotseat ? (getCountY() - (rank + 1)) : 0;
    }

    /**
     * SLauncher v0.5.14: small translucent glass pill with a
     * magnifier and "Cari", centered above the dock. Visual
     * height is the QSB slot height minus 4dp insets top/bottom
     * (46dp slot -> 38dp pill), leaving a clear gap to the dock
     * pill below and to the workspace above.
     */
    private View createSearchPill(Context context) {
        float density = context.getResources().getDisplayMetrics().density;
        TextView pill = new TextView(context);
        pill.setText("Cari");
        pill.setTextColor(0xE6FFFFFF);
        pill.setTextSize(14);
        pill.setGravity(Gravity.CENTER);
        pill.setCompoundDrawablePadding(Math.round(6 * density));
        Drawable icon = context.getDrawable(R.drawable.ic_allapps_search);
        if (icon != null) {
            icon = icon.mutate();
            int iconSize = Math.round(18 * density);
            icon.setBounds(0, 0, iconSize, iconSize);
            icon.setTint(0xE6FFFFFF);
            pill.setCompoundDrawables(icon, null, null, null);
        }
        // v0.5.17: same clear-glass gradient/stroke as v0.5.16;
        // while the pre-blurred wallpaper is active the pill draws
        // its blurred crop underneath and the tint alpha drops
        // (35/30/25% -> 22/19/15%) so the wallpaper shows through.
        BlurGlassDrawable glass = new BlurGlassDrawable(19 * density,
                new int[]{0x594A5568, 0x4D3A4556, 0x402A3444},
                new int[]{0x384A5568, 0x303A4556, 0x262A3444},
                Math.max(1, Math.round(density)), 0x8CFFFFFF);
        glass.setHostView(pill);
        LayerDrawable inset = new LayerDrawable(new Drawable[]{glass});
        int vInset = Math.round(4 * density);
        inset.setLayerInset(0, 0, vInset, 0, vInset);
        pill.setBackground(inset);
        pill.setClickable(true);
        pill.setFocusable(true);
        pill.setContentDescription("Cari");
        pill.setOnClickListener(v -> launchSearch(context));
        return pill;
    }

    /** Same destination the old QSB tap opened: global search. */
    private void launchSearch(Context context) {
        try {
            SearchManager searchManager =
                    context.getSystemService(SearchManager.class);
            ComponentName globalSearch = searchManager != null
                    ? searchManager.getGlobalSearchActivity() : null;
            Intent intent;
            if (globalSearch != null) {
                intent = new Intent(Intent.ACTION_MAIN)
                        .setComponent(globalSearch);
            } else {
                intent = new Intent(Intent.ACTION_WEB_SEARCH);
            }
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            context.startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            try {
                context.startActivity(new Intent(Intent.ACTION_WEB_SEARCH)
                        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK));
            } catch (ActivityNotFoundException ignored) {
                // No search provider installed; pill stays inert
                // rather than crashing the launcher.
            }
        }
    }

    @Override
    protected void onAttachedToWindow() {
        super.onAttachedToWindow();
        WallpaperBlur.addListener(this);
        WallpaperBlur.ensure(getContext());
    }

    @Override
    protected void onDetachedFromWindow() {
        WallpaperBlur.removeListener(this);
        super.onDetachedFromWindow();
    }

    @Override
    public void invalidate() {
        super.invalidate();
        // The search pill is a child with its own display list;
        // blur state changes must repaint it too.
        if (mQsb != null) mQsb.invalidate();
    }

    public void resetLayout(boolean hasVerticalHotseat) {
        ActivityContext activityContext = ActivityContext.lookupContext(getContext());
        boolean bubbleBarEnabled = activityContext.isBubbleBarEnabled();
        boolean hasBubbles = activityContext.hasBubbles();
        removeAllViewsInLayout();
        mHasVerticalHotseat = hasVerticalHotseat;
        DeviceProfile dp = mActivity.getDeviceProfile();

        if (bubbleBarEnabled) {
            float adjustedBorderSpace = dp.getHotseatAdjustedBorderSpaceForBubbleBar(getContext());
            if (hasBubbles && Float.compare(adjustedBorderSpace, 0f) != 0) {
                getShortcutsAndWidgets().setTranslationProvider(child -> {
                    int index = getShortcutsAndWidgets().indexOfChild(child);
                    float borderSpaceDelta = adjustedBorderSpace - dp.hotseatBorderSpace;
                    return dp.iconSizePx + index * borderSpaceDelta;
                });
                if (mQsb instanceof HorizontalInsettableView) {
                    HorizontalInsettableView insettableQsb = (HorizontalInsettableView) mQsb;
                    final float insetFraction = (float) dp.iconSizePx / dp.hotseatQsbWidth;
                    // post this to the looper so that QSB has a chance to redraw itself, e.g.
                    // after device rotation
                    mQsb.post(() -> insettableQsb.setHorizontalInsets(insetFraction));
                }
            } else {
                getShortcutsAndWidgets().setTranslationProvider(null);
                if (mQsb instanceof HorizontalInsettableView) {
                    ((HorizontalInsettableView) mQsb).setHorizontalInsets(0);
                }
            }
        }

        resetCellSize(dp);
        if (hasVerticalHotseat) {
            setGridSize(1, dp.numShownHotseatIcons);
        } else {
            setGridSize(dp.numShownHotseatIcons, 1);
        }
    }

    /**
     * Adjust the hotseat icons for the bubble bar.
     *
     * <p>When the bubble bar becomes visible, if needed, this method animates the hotseat icons
     * to reduce the spacing between them and make room for the bubble bar. The QSB width is
     * animated as well to align with the hotseat icons.
     *
     * <p>When the bubble bar goes away, any adjustments that were previously made are reversed.
     */
    public void adjustForBubbleBar(boolean isBubbleBarVisible) {
        DeviceProfile dp = mActivity.getDeviceProfile();
        float adjustedBorderSpace = dp.getHotseatAdjustedBorderSpaceForBubbleBar(getContext());
        if (Float.compare(adjustedBorderSpace, 0f) == 0) {
            return;
        }

        ShortcutAndWidgetContainer icons = getShortcutsAndWidgets();
        AnimatorSet animatorSet = new AnimatorSet();
        float borderSpaceDelta = adjustedBorderSpace - dp.hotseatBorderSpace;

        // update the translation provider for future layout passes of hotseat icons.
        if (isBubbleBarVisible) {
            icons.setTranslationProvider(child -> {
                int index = icons.indexOfChild(child);
                return dp.iconSizePx + index * borderSpaceDelta;
            });
        } else {
            icons.setTranslationProvider(null);
        }

        for (int i = 0; i < icons.getChildCount(); i++) {
            View child = icons.getChildAt(i);
            float tx = isBubbleBarVisible ? dp.iconSizePx + i * borderSpaceDelta : 0;
            if (child instanceof Reorderable) {
                MultiTranslateDelegate mtd = ((Reorderable) child).getTranslateDelegate();
                animatorSet.play(
                        mtd.getTranslationX(INDEX_BUBBLE_ADJUSTMENT_ANIM).animateToValue(tx));
            } else {
                animatorSet.play(ObjectAnimator.ofFloat(child, VIEW_TRANSLATE_X, tx));
            }
        }
        if (mQsb instanceof HorizontalInsettableView) {
            HorizontalInsettableView horizontalInsettableQsb = (HorizontalInsettableView) mQsb;
            ValueAnimator qsbAnimator = ValueAnimator.ofFloat(0f, 1f);
            qsbAnimator.addUpdateListener(animation -> {
                float fraction = qsbAnimator.getAnimatedFraction();
                float insetFraction = isBubbleBarVisible
                        ? (float) dp.iconSizePx * fraction / dp.hotseatQsbWidth
                        : (float) dp.iconSizePx * (1 - fraction) / dp.hotseatQsbWidth;
                horizontalInsettableQsb.setHorizontalInsets(insetFraction);
            });
            animatorSet.play(qsbAnimator);
        }
        animatorSet.setDuration(BUBBLE_BAR_ADJUSTMENT_ANIMATION_DURATION_MS).start();
    }

    @Override
    public void setInsets(Rect insets) {
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) getLayoutParams();
        DeviceProfile grid = mActivity.getDeviceProfile();

        if (grid.isVerticalBarLayout()) {
            mQsb.setVisibility(View.GONE);
            lp.height = ViewGroup.LayoutParams.MATCH_PARENT;
            if (grid.isSeascape()) {
                lp.gravity = Gravity.LEFT;
                lp.width = grid.hotseatBarSizePx + insets.left;
            } else {
                lp.gravity = Gravity.RIGHT;
                lp.width = grid.hotseatBarSizePx + insets.right;
            }
        } else {
            mQsb.setVisibility(View.VISIBLE);
            lp.gravity = Gravity.BOTTOM;
            lp.width = ViewGroup.LayoutParams.MATCH_PARENT;
            lp.height = grid.hotseatBarSizePx;
        }

        Rect padding = grid.getHotseatLayoutPadding(getContext());
        setPadding(padding.left, padding.top, padding.right, padding.bottom);
        setLayoutParams(lp);
        InsettableFrameLayout.dispatchInsets(this, insets);
    }

    /**
     * SLauncher v0.5.13: floating glass pill behind the dock icon
     * row, like the preview theme -- translucent dark gradient,
     * thin bright stroke, rounded ends, side/top/bottom margins.
     * Pure background: cell layout, drag, long-press and the QSB
     * below keep their exact donor behaviour. Alpha follows the
     * icons so state transitions fade the pill with them.
     */
    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        DeviceProfile dp = mActivity.getDeviceProfile();
        if (dp.isVerticalBarLayout() || dp.isTaskbarPresent
                || getWidth() <= 0 || getHeight() <= 0) {
            return;
        }
        float density = getResources().getDisplayMetrics().density;
        int marginX = Math.round(10 * density);
        // SLauncher v0.5.14: icon row sits below the search pill;
        // the glass dock wraps just the icon row.
        int top = getPaddingTop() - Math.round(6 * density);
        int bottom = Math.min(getHeight() - Math.round(4 * density),
                getPaddingTop() + dp.hotseatCellHeightPx
                        + Math.round(6 * density));
        if (bottom <= top) {
            return;
        }
        Rect bounds = mDockGlassBounds;
        bounds.set(marginX, top, getWidth() - marginX, bottom);
        // v0.5.17: blurred wallpaper crop under the tint while
        // active; tint alpha then drops 40/35/30% -> 25/22/19%.
        // Without blur this is exactly the v0.5.16 dock pill.
        mDockGlassBoundsF.set(bounds);
        boolean blur = WallpaperBlur.drawBlur(canvas, this, mDockGlassBoundsF,
                30 * density, Math.round(255 * getIconsAlpha()));
        if (mDockGlass == null || blur != mDockGlassBlur) {
            mDockGlassBlur = blur;
            mDockGlass = new GradientDrawable(
                    GradientDrawable.Orientation.TL_BR,
                    blur ? new int[]{0x404A5568, 0x383A4556, 0x302A3444}
                            : new int[]{0x664A5568, 0x593A4556, 0x4D2A3444});
            mDockGlass.setCornerRadius(30 * density);
            mDockGlass.setStroke(
                    Math.max(1, Math.round(density)), 0x8CFFFFFF);
        }
        mDockGlass.setBounds(bounds);
        mDockGlass.setAlpha(Math.round(255 * getIconsAlpha()));
        mDockGlass.draw(canvas);
    }

    public void setWorkspace(Workspace<?> w) {
        mWorkspace = w;
        setCellLayoutContainer(w);
    }

    @Override
    public boolean onInterceptTouchEvent(MotionEvent ev) {
        // We allow horizontal workspace scrolling from within the Hotseat. We do this by delegating
        // touch intercept the Workspace, and if it intercepts, delegating touch to the Workspace
        // for the remainder of the this input stream.
        int yThreshold = getMeasuredHeight() - getPaddingBottom();
        if (mWorkspace != null && ev.getY() <= yThreshold) {
            mSendTouchToWorkspace = mWorkspace.onInterceptTouchEvent(ev);
            return mSendTouchToWorkspace;
        }
        return false;
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        // See comment in #onInterceptTouchEvent
        if (mSendTouchToWorkspace) {
            final int action = event.getAction();
            switch (action & MotionEvent.ACTION_MASK) {
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    mSendTouchToWorkspace = false;
            }
            return mWorkspace.onTouchEvent(event);
        }
        // Always let touch follow through to Workspace.
        return false;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);

        DeviceProfile dp = mActivity.getDeviceProfile();
        // SLauncher: hotseatQsbWidth is only filled for scalable grids
        // (DeviceProfile.recalculateHotseatWidthAndBorderSpace returns early
        // otherwise), leaving it 0px on phone grids and the QSB invisible.
        // Fall back to the full width minus a fixed side margin per side
        // (workspacePadding resolves to 0 on phone grids, which made the
        // pill span edge to edge). onLayout centers it, so the margin is
        // equal on both sides.
        // SLauncher v0.5.14: compact centered pill, ~44% of the
        // screen width (preview theme), never full width.
        float density = getResources().getDisplayMetrics().density;
        int qsbWidth = Math.round(getMeasuredWidth() * 0.44f);
        qsbWidth = Math.max(Math.round(140 * density),
                Math.min(Math.round(220 * density), qsbWidth));
        qsbWidth = Math.min(qsbWidth, getMeasuredWidth());
        mQsb.measure(MeasureSpec.makeMeasureSpec(Math.max(0, qsbWidth), MeasureSpec.EXACTLY),
                MeasureSpec.makeMeasureSpec(dp.hotseatQsbHeight, MeasureSpec.EXACTLY));
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);

        int qsbMeasuredWidth = mQsb.getMeasuredWidth();
        int left;
        DeviceProfile dp = mActivity.getDeviceProfile();
        if (dp.isQsbInline) {
            int qsbSpace = dp.hotseatBorderSpace;
            left = Utilities.isRtl(getResources()) ? r - getPaddingRight() + qsbSpace
                    : l + getPaddingLeft() - qsbMeasuredWidth - qsbSpace;
        } else {
            left = (r - l - qsbMeasuredWidth) / 2;
        }
        int right = left + qsbMeasuredWidth;

        int bottom = b - t - dp.getQsbOffsetY();
        int top = bottom - dp.hotseatQsbHeight;
        mQsb.layout(left, top, right, bottom);
    }

    /**
     * Sets the alpha value of just our ShortcutAndWidgetContainer.
     */
    public void setIconsAlpha(float alpha) {
        getShortcutsAndWidgets().setAlpha(alpha);
    }

    /**
     * Sets the alpha value of just our QSB.
     */
    public void setQsbAlpha(float alpha) {
        mQsb.setAlpha(alpha);
    }

    public float getIconsAlpha() {
        return getShortcutsAndWidgets().getAlpha();
    }

    /**
     * Returns the QSB inside hotseat
     */
    public View getQsb() {
        return mQsb;
    }

}
