package com.example.foundit.util;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.drawable.Drawable;

import androidx.annotation.ColorInt;
import androidx.annotation.DrawableRes;
import androidx.core.content.ContextCompat;

import com.example.foundit.data.Categories;
import com.example.foundit.model.Item;
import com.google.android.gms.maps.model.BitmapDescriptor;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;

import java.util.HashMap;
import java.util.Map;

/**
 * Draws the round map pins: a white ring with a short tail, the status colour inside,
 * and the category icon in white. Used on the map and in the login animation.
 */
public final class MarkerFactory {

    // Both caches stay small: at most one entry per category, status colour, size and theme.
    private static final Map<String, BitmapDescriptor> CACHE = new HashMap<>();
    private static final Map<String, Bitmap> BITMAPS = new HashMap<>();

    private MarkerFactory() {
    }

    /** Pin for a map marker. Selected pins are drawn larger. */
    public static BitmapDescriptor pin(Context context, Item item, boolean selected) {
        String key = item.getCategory() + "|" + ItemStyle.color(item) + "|" + selected
                + "|" + context.getResources().getConfiguration().uiMode;
        BitmapDescriptor cached = CACHE.get(key);
        if (cached == null) {
            int color = ContextCompat.getColor(context, ItemStyle.color(item));
            cached = BitmapDescriptorFactory.fromBitmap(
                    pinBitmap(context, Categories.icon(item.getCategory()), color, selected));
            CACHE.put(key, cached);
        }
        return cached;
    }

    /** Where the tip of the tail is, as a fraction of the bitmap height (for marker anchors). */
    public static float anchorY(boolean large) {
        Dims d = new Dims(1f, large);
        return (d.pad + d.diameter + d.tail) / d.height;
    }

    /** The pin as a bitmap. Cached, so the login animation doesn't redraw and re-upload it every loop. */
    public static Bitmap pinBitmap(Context context, @DrawableRes int iconRes, @ColorInt int color, boolean large) {
        float density = context.getResources().getDisplayMetrics().density;
        String key = iconRes + "|" + color + "|" + large + "|" + density;
        Bitmap cached = BITMAPS.get(key);
        if (cached == null) {
            cached = drawPin(context, iconRes, color, large, density);
            BITMAPS.put(key, cached);
        }
        return cached;
    }

    private static Bitmap drawPin(Context context, @DrawableRes int iconRes, @ColorInt int color,
                                  boolean large, float density) {
        Dims d = new Dims(density, large);
        Bitmap bitmap = Bitmap.createBitmap(Math.round(d.width), Math.round(d.height), Bitmap.Config.ARGB_8888);
        Canvas canvas = new Canvas(bitmap);

        float cx = d.width / 2f;
        float cy = d.pad + d.diameter / 2f;
        float radius = d.diameter / 2f;

        // White body: circle plus tail, with a soft shadow.
        Path body = new Path();
        body.addCircle(cx, cy, radius, Path.Direction.CW);
        Path tail = new Path();
        float tailTop = d.pad + d.diameter - d.tail * 0.6f;
        tail.moveTo(cx - d.tailWidth / 2f, tailTop);
        tail.lineTo(cx + d.tailWidth / 2f, tailTop);
        tail.lineTo(cx, d.pad + d.diameter + d.tail);
        tail.close();
        body.op(tail, Path.Op.UNION);

        Paint white = new Paint(Paint.ANTI_ALIAS_FLAG);
        white.setColor(Color.WHITE);
        white.setShadowLayer(d.pad * 0.6f, 0, d.pad * 0.25f, 0x55000000);
        canvas.drawPath(body, white);

        // Coloured disc.
        Paint fill = new Paint(Paint.ANTI_ALIAS_FLAG);
        fill.setColor(color);
        canvas.drawCircle(cx, cy, radius - d.ring, fill);

        // Category icon.
        Drawable icon = ContextCompat.getDrawable(context, iconRes);
        if (icon != null) {
            icon = icon.mutate();
            icon.setTint(Color.WHITE);
            int half = Math.round(d.diameter * 0.25f);
            icon.setBounds(Math.round(cx) - half, Math.round(cy) - half, Math.round(cx) + half, Math.round(cy) + half);
            icon.draw(canvas);
        }
        return bitmap;
    }

    /** Pin measurements in pixels. */
    private static final class Dims {
        final float diameter, ring, tail, tailWidth, pad, width, height;

        Dims(float density, boolean large) {
            diameter = (large ? 50 : 40) * density;
            ring = 3 * density;
            tail = 9 * density;
            tailWidth = 14 * density;
            pad = 6 * density;
            width = diameter + 2 * pad;
            height = diameter + tail + 2 * pad;
        }
    }
}
