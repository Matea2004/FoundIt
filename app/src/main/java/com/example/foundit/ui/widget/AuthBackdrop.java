package com.example.foundit.ui.widget;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;

import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsControllerCompat;

/**
 * Shared look of the sign-in and register screens: the aerial photo slowly drifting,
 * white status bar icons, and the form easing in.
 */
public final class AuthBackdrop {

    private AuthBackdrop() {
    }

    /** White system bar icons over the dark photo. */
    public static void useLightBars(Activity activity) {
        WindowInsetsControllerCompat controller =
                WindowCompat.getInsetsController(activity.getWindow(), activity.getWindow().getDecorView());
        controller.setAppearanceLightStatusBars(false);
        controller.setAppearanceLightNavigationBars(false);
    }

    /** Slow zoom and pan of the background photo, back and forth. Returns the animator so it can be cancelled. */
    public static ObjectAnimator startDrift(View photo) {
        float shift = 16 * photo.getResources().getDisplayMetrics().density;
        ObjectAnimator drift = ObjectAnimator.ofPropertyValuesHolder(photo,
                PropertyValuesHolder.ofFloat(View.SCALE_X, 1.12f, 1.24f),
                PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.12f, 1.24f),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_X, -shift, shift),
                PropertyValuesHolder.ofFloat(View.TRANSLATION_Y, shift * 0.5f, -shift * 0.5f));
        drift.setDuration(24000);
        drift.setRepeatCount(ValueAnimator.INFINITE);
        drift.setRepeatMode(ValueAnimator.REVERSE);
        drift.setInterpolator(new AccelerateDecelerateInterpolator());
        drift.start();
        return drift;
    }

    /** Each child of the form fades and slides up, one after another. */
    public static void animateEntrance(ViewGroup content, long startDelay) {
        float rise = 22 * content.getResources().getDisplayMetrics().density;
        for (int i = 0; i < content.getChildCount(); i++) {
            View child = content.getChildAt(i);
            child.setAlpha(0f);
            child.setTranslationY(rise);
            child.animate()
                    .alpha(1f)
                    .translationY(0f)
                    .setStartDelay(startDelay + i * 70L)
                    .setDuration(650)
                    .setInterpolator(new DecelerateInterpolator(2f))
                    .start();
        }
    }
}
