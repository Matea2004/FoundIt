package com.example.foundit.util;

import android.view.View;
import android.view.ViewGroup;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

/**
 * The app draws edge to edge (behind the status and navigation bars).
 * These helpers push content away from the bars and the keyboard.
 */
public final class InsetsHelper {

    private InsetsHelper() {
    }

    /** Adds the status bar (top) and navigation bar / keyboard (bottom) height to the view's padding. */
    public static void padForSystemBars(View view, boolean top, boolean bottom) {
        final int left = view.getPaddingLeft();
        final int right = view.getPaddingRight();
        final int topPad = view.getPaddingTop();
        final int bottomPad = view.getPaddingBottom();
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(
                    WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            Insets ime = windowInsets.getInsets(WindowInsetsCompat.Type.ime());
            v.setPadding(
                    left + bars.left,
                    topPad + (top ? bars.top : 0),
                    right + bars.right,
                    bottomPad + (bottom ? Math.max(bars.bottom, ime.bottom) : 0));
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(view);
    }

    /** Moves a floating view below the status bar by adding to its top margin. */
    public static void marginBelowStatusBar(View view) {
        ViewGroup.MarginLayoutParams lp = (ViewGroup.MarginLayoutParams) view.getLayoutParams();
        final int baseTop = lp.topMargin;
        ViewCompat.setOnApplyWindowInsetsListener(view, (v, windowInsets) -> {
            Insets bars = windowInsets.getInsets(WindowInsetsCompat.Type.systemBars());
            ViewGroup.MarginLayoutParams params = (ViewGroup.MarginLayoutParams) v.getLayoutParams();
            params.topMargin = baseTop + bars.top;
            v.setLayoutParams(params);
            return windowInsets;
        });
        ViewCompat.requestApplyInsets(view);
    }
}
