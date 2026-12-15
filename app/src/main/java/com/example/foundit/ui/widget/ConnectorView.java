package com.example.foundit.ui.widget;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.DashPathEffect;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.PathMeasure;
import android.os.Build;
import android.util.AttributeSet;
import android.view.View;

import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;

import com.example.foundit.R;

/**
 * A dashed curve from point A to point B that draws itself as {@link #setProgress(float)} goes 0 to 1.
 * Used in the login animation to connect a "lost" pin with a "found" pin.
 */
public final class ConnectorView extends View {

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path fullPath = new Path();
    private final Path drawnPath = new Path();
    private final PathMeasure measure = new PathMeasure();
    private float progress;

    public ConnectorView(Context context, @Nullable AttributeSet attrs) {
        super(context, attrs);
        float density = getResources().getDisplayMetrics().density;
        paint.setStyle(Paint.Style.STROKE);
        paint.setColor(Color.WHITE);
        paint.setStrokeWidth(2.5f * density);
        paint.setStrokeCap(Paint.Cap.ROUND);
        paint.setPathEffect(new DashPathEffect(new float[]{7 * density, 7 * density}, 0));
        paint.setShadowLayer(3 * density, 0, density, ContextCompat.getColor(context, R.color.line_shadow));
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.P) {
            // Before Android 9 a shadow on a path only draws in software. Elsewhere stay on the GPU:
            // a full-screen software layer redrawn every frame is too slow on low-end devices.
            setLayerType(LAYER_TYPE_SOFTWARE, null);
        }
    }

    /** Sets the end points; the curve bows upwards between them. */
    public void setPoints(float ax, float ay, float bx, float by) {
        float distance = (float) Math.hypot(bx - ax, by - ay);
        float controlX = (ax + bx) / 2f;
        float controlY = Math.min(ay, by) - distance * 0.22f;
        fullPath.reset();
        fullPath.moveTo(ax, ay);
        fullPath.quadTo(controlX, controlY, bx, by);
        measure.setPath(fullPath, false);
        invalidate();
    }

    public void setProgress(float progress) {
        this.progress = Math.max(0f, Math.min(1f, progress));
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (progress <= 0f) return;
        drawnPath.reset();
        measure.getSegment(0, measure.getLength() * progress, drawnPath, true);
        canvas.drawPath(drawnPath, paint);
    }
}
