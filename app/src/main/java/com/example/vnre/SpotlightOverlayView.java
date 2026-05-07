package com.example.vnre;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.PorterDuff;
import android.graphics.PorterDuffXfermode;
import android.graphics.RectF;
import android.view.View;

import java.lang.ref.WeakReference;

/**
 * SpotlightOverlayView - Draws a dimmed screen overlay with a transparent "spotlight" hole
 * around a target UI element.
 *
 * Visual Effect:
 * - The entire screen is covered with a semi-transparent black layer (#CC000000 = 80% opacity)
 * - A rounded rectangle "hole" is cut out using PorterDuff.Mode.CLEAR
 * - The target view underneath remains fully visible and bright
 * - Players can only interact with the highlighted element (if touch blocking is enabled)
 *
 * Technical Implementation:
 * - Uses software layer rendering to guarantee PorterDuff xfermode compatibility across devices
 * - Calculates target position dynamically on every draw frame using getLocationInWindow()
 * - Stores target view as a WeakReference to prevent memory leaks
 */
public class SpotlightOverlayView extends View {

    private final Paint dimPaint = new Paint();
    private final Paint holePaint = new Paint();
    private final RectF targetRect = new RectF();
    private WeakReference<View> targetViewRef;

    private float paddingPx = 16f;
    private float cornerRadiusPx = 20f;
    private boolean fullDim = false;

    public SpotlightOverlayView(Context context) {
        super(context);
        init();
    }

    private void init() {
        dimPaint.setColor(Color.parseColor("#CC000000"));
        holePaint.setAntiAlias(true);
        holePaint.setXfermode(new PorterDuffXfermode(PorterDuff.Mode.CLEAR));
        // Software layer is required for reliable PorterDuff CLEAR across all Android versions
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    /**
     * Set the target view to highlight. Pass null for full-screen dim with no hole.
     */
    public void setTargetView(View targetView, float paddingDp, float cornerRadiusDp) {
        this.targetViewRef = targetView != null ? new WeakReference<>(targetView) : null;
        this.fullDim = (targetView == null);
        this.paddingPx = dpToPx(paddingDp);
        this.cornerRadiusPx = dpToPx(cornerRadiusDp);
        invalidate();
    }

    /**
     * Enable full-screen dim mode with no spotlight hole.
     */
    public void setFullDimMode(boolean fullDim) {
        this.fullDim = fullDim;
        if (fullDim) {
            this.targetViewRef = null;
        }
        invalidate();
    }

    @Override
    protected void onDraw(Canvas canvas) {
        if (fullDim || targetViewRef == null) {
            canvas.drawColor(Color.parseColor("#CC000000"));
            return;
        }

        View target = targetViewRef.get();
        if (target == null || target.getWidth() == 0) {
            canvas.drawColor(Color.parseColor("#CC000000"));
            return;
        }

        // Get positions relative to the window (same coordinate space)
        int[] targetLoc = new int[2];
        target.getLocationInWindow(targetLoc);
        int[] myLoc = new int[2];
        getLocationInWindow(myLoc);

        float left = targetLoc[0] - myLoc[0] - paddingPx;
        float top = targetLoc[1] - myLoc[1] - paddingPx;
        float right = left + target.getWidth() + paddingPx * 2;
        float bottom = top + target.getHeight() + paddingPx * 2;

        targetRect.set(left, top, right, bottom);

        // Use saveLayer so PorterDuff CLEAR only affects this layer
        int count = canvas.saveLayer(0, 0, getWidth(), getHeight(), null);
        canvas.drawColor(Color.parseColor("#CC000000"));
        canvas.drawRoundRect(targetRect, cornerRadiusPx, cornerRadiusPx, holePaint);
        canvas.restoreToCount(count);
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
