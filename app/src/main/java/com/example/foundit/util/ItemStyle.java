package com.example.foundit.util;

import android.content.res.ColorStateList;
import android.view.View;
import android.widget.ImageView;
import android.widget.TextView;

import androidx.annotation.ColorRes;
import androidx.annotation.StringRes;
import androidx.core.content.ContextCompat;
import androidx.core.view.ViewCompat;
import androidx.core.widget.ImageViewCompat;

import com.example.foundit.R;
import com.example.foundit.model.Item;

/**
 * Colours and labels for an item's status: Lost (red), Found (green) or Returned (indigo).
 */
public final class ItemStyle {

    private ItemStyle() {
    }

    @ColorRes
    public static int color(Item item) {
        if (item.isReturned()) return R.color.returned;
        return item.isLost() ? R.color.lost : R.color.found;
    }

    @ColorRes
    public static int tint(Item item) {
        if (item.isReturned()) return R.color.returned_tint;
        return item.isLost() ? R.color.lost_tint : R.color.found_tint;
    }

    @StringRes
    public static int label(Item item) {
        if (item.isReturned()) return R.string.status_returned;
        return item.isLost() ? R.string.status_lost : R.string.status_found;
    }

    public static void bindStatusPill(TextView pill, Item item) {
        pill.setText(label(item));
        pill.setTextColor(ContextCompat.getColor(pill.getContext(), color(item)));
        tintBackground(pill, tint(item));
    }

    public static void tintBackground(View view, @ColorRes int color) {
        ViewCompat.setBackgroundTintList(view,
                ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), color)));
    }

    public static void tintImage(ImageView view, @ColorRes int color) {
        ImageViewCompat.setImageTintList(view,
                ColorStateList.valueOf(ContextCompat.getColor(view.getContext(), color)));
    }
}
