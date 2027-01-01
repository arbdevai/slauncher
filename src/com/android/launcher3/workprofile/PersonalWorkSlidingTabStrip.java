/*
 * Copyright (C) 2017 The Android Open Source Project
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
package com.android.launcher3.workprofile;

import android.content.Context;
import android.content.res.ColorStateList;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.util.AttributeSet;
import android.widget.Button;
import android.widget.LinearLayout;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.android.launcher3.DeviceProfile;
import com.android.launcher3.R;
import com.android.launcher3.pageindicators.PageIndicator;
import com.android.launcher3.views.ActivityContext;

/**
 * Supports two indicator colors, dedicated for personal and work tabs.
 */
public class PersonalWorkSlidingTabStrip extends LinearLayout implements PageIndicator {
    private final boolean mIsAlignOnIcon;
    private OnActivePageChangedListener mOnActivePageChangedListener;
    private int mLastActivePage = 0;

    public PersonalWorkSlidingTabStrip(@NonNull Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        TypedArray typedArray = context.obtainStyledAttributes(attrs,
                R.styleable.PersonalWorkSlidingTabStrip);
        mIsAlignOnIcon = typedArray.getBoolean(
                R.styleable.PersonalWorkSlidingTabStrip_alignOnIcon, false);
        typedArray.recycle();
    }

    @Override
    protected void onFinishInflate() {
        super.onFinishInflate();
        updateTabTextColor(mLastActivePage);
    }

    /**
     * Highlights tab with index pos.
     *
     * SLauncher v0.5.21: floating capsule switch skin. The active half is
     * dynamic-accent glass (never a locked solid blue), the inactive half
     * stays transparent over the dark glass capsule, and label/icon tint
     * flips by accent luminance so it reads on light and dark wallpapers.
     */
    public void updateTabTextColor(int pos) {
        int accent = com.arbdevai.slauncher.theme.ThemePrefs.accentColor(getContext());
        float density = getResources().getDisplayMetrics().density;
        double luminance = (0.299 * Color.red(accent) + 0.587 * Color.green(accent)
                + 0.114 * Color.blue(accent)) / 255.0;
        int activeText = 0xFF06283D; // pale glass pill always takes dark text
        for (int i = 0; i < getChildCount(); i++) {
            Button tab = (Button) getChildAt(i);
            boolean selected = i == pos;
            tab.setSelected(selected);
            if (selected) {
                // Glass accent: lighten the wallpaper accent toward white
                // (mockup C pale glass) instead of the dull solid
                // system_accent1_600, with a diagonal gradient.
                int light = Color.rgb(
                        Color.red(accent) + (255 - Color.red(accent)) * 55 / 100,
                        Color.green(accent) + (255 - Color.green(accent)) * 55 / 100,
                        Color.blue(accent) + (255 - Color.blue(accent)) * 55 / 100);
                GradientDrawable bg = new GradientDrawable(
                        GradientDrawable.Orientation.TL_BR,
                        new int[]{Color.argb(0xE6, Color.red(light), Color.green(light),
                                Color.blue(light)),
                                Color.argb(0xB8, Color.red(accent), Color.green(accent),
                                        Color.blue(accent))});
                bg.setShape(GradientDrawable.RECTANGLE);
                bg.setCornerRadius(99 * density);
                bg.setStroke(Math.max(1, Math.round(density)), 0x66FFFFFF);
                tab.setBackground(bg);
                tab.setTextColor(activeText);
                tab.setCompoundDrawableTintList(ColorStateList.valueOf(activeText));
            } else {
                tab.setBackgroundColor(Color.TRANSPARENT);
                tab.setTextColor(0xFFF2F5F7);
                tab.setCompoundDrawableTintList(ColorStateList.valueOf(0xFFF2F5F7));
            }
        }
    }

    @Override
    protected void onLayout(boolean changed, int l, int t, int r, int b) {
        super.onLayout(changed, l, t, r, b);
        // Button does not centre compound-drawable+text as a group at
        // match_parent width (briefcase stuck at the half's left edge in
        // the user screenshot). Centre the group manually via start
        // padding on any tab carrying a start drawable.
        for (int i = 0; i < getChildCount(); i++) {
            Button tab = (Button) getChildAt(i);
            android.graphics.drawable.Drawable icon =
                    tab.getCompoundDrawablesRelative()[0];
            if (icon == null) continue;
            int group = icon.getIntrinsicWidth() + tab.getCompoundDrawablePadding()
                    + Math.round(tab.getPaint().measureText(tab.getText().toString()));
            int pad = Math.max(0, (tab.getWidth() - group) / 2);
            if (tab.getPaddingStart() != pad) {
                tab.setGravity(android.view.Gravity.START
                        | android.view.Gravity.CENTER_VERTICAL);
                tab.setPaddingRelative(pad, 0, 0, 0);
            }
        }
    }

    @Override
    public void setScroll(int currentScroll, int totalScroll) {
    }

    @Override
    public void setActiveMarker(int activePage) {
        updateTabTextColor(activePage);
        if (mOnActivePageChangedListener != null && mLastActivePage != activePage) {
            mOnActivePageChangedListener.onActivePageChanged(activePage);
        }
        mLastActivePage = activePage;
    }

    public void setOnActivePageChangedListener(OnActivePageChangedListener listener) {
        mOnActivePageChangedListener = listener;
    }

    @Override
    public void setMarkersCount(int numMarkers) {
    }

    @Override
    public boolean hasOverlappingRendering() {
        return false;
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        if (mIsAlignOnIcon) {
            // If any padding is not specified, restrict the width to emulate padding
            int size = MeasureSpec.getSize(widthMeasureSpec);
            size = getTabWidth(getContext(), size);
            widthMeasureSpec = MeasureSpec.makeMeasureSpec(size, MeasureSpec.EXACTLY);
        }
        super.onMeasure(widthMeasureSpec, heightMeasureSpec);
    }

    /**
     * Returns distance between left and right app icons
     */
    public static int getTabWidth(Context context, int totalWidth) {
        DeviceProfile grid = ActivityContext.lookupContext(context).getDeviceProfile();
        int iconPadding = totalWidth / grid.numShownAllAppsColumns - grid.allAppsIconSizePx;
        return totalWidth - iconPadding;
    }

    /**
     * Interface definition for a callback to be invoked when an active page has been changed.
     */
    public interface OnActivePageChangedListener {
        /** Called when the active page has been changed. */
        void onActivePageChanged(int currentActivePage);
    }
}
