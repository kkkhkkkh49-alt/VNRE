package com.example.vnre;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

import java.lang.ref.WeakReference;

/**
 * GlowBorderView - Draws an animated glowing border around a target UI element.
 * Uses a pulsing blue glow effect that matches the WorkPhase theme.
 */
public class GlowBorderView extends View {

    private final Paint glowPaint = new Paint();
    private final Paint borderPaint = new Paint();
    private final RectF targetRect = new RectF();
    private WeakReference<View> targetViewRef;
    
    private float paddingPx = 12f;
    private float cornerRadiusPx = 8f;
    private float glowAlpha = 128;
    private boolean increasing = true;
    private int glowColor = Color.parseColor("#3b82f6");
    private int borderColor = Color.parseColor("#93c5fd");
    
    private android.animation.ValueAnimator animator;

    public GlowBorderView(Context context) {
        super(context);
        init();
    }

    private void init() {
        // Glow paint - soft blue outer glow
        glowPaint.setAntiAlias(true);
        glowPaint.setStyle(Paint.Style.STROKE);
        glowPaint.setStrokeWidth(dpToPx(6));
        
        // Border paint - solid inner line
        borderPaint.setAntiAlias(true);
        borderPaint.setStyle(Paint.Style.STROKE);
        borderPaint.setStrokeWidth(dpToPx(2));
        
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        startAnimation();
    }

    public void setColors(int glow, int border) {
        this.glowColor = glow;
        this.borderColor = border;
        glowPaint.setColor(glow);
        glowPaint.setShadowLayer(dpToPx(15), 0, 0, glow);
        borderPaint.setColor(border);
        invalidate();
    }

    public void setTargetView(View targetView, float paddingDp, float cornerRadiusDp) {
        this.targetViewRef = targetView != null ? new WeakReference<>(targetView) : null;
        this.paddingPx = dpToPx(paddingDp);
        this.cornerRadiusPx = dpToPx(cornerRadiusDp);
        invalidate();
    }

    private void startAnimation() {
        animator = android.animation.ValueAnimator.ofFloat(0f, 1f);
        animator.setDuration(1500);
        animator.setRepeatCount(android.animation.ValueAnimator.INFINITE);
        animator.setRepeatMode(android.animation.ValueAnimator.REVERSE);
        animator.setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator());
        animator.addUpdateListener(animation -> {
            float value = (float) animation.getAnimatedValue();
            
            // Neon Flicker Effect: Randomly drop alpha slightly
            float flicker = (float) (Math.random() < 0.05 ? 0.6 : 1.0);
            glowAlpha = (80 + (value * 100)) * flicker; 

            glowPaint.setAlpha((int) glowAlpha);
            invalidate();
        });
        animator.start();
    }

    @Override
    protected void onDetachedFromWindow() {
        super.onDetachedFromWindow();
        if (animator != null) {
            animator.cancel();
        }
    }

    @Override
    protected void onDraw(Canvas canvas) {
        View target = targetViewRef != null ? targetViewRef.get() : null;
        if (target == null || target.getWidth() == 0) return;

        int[] targetLoc = new int[2];
        target.getLocationInWindow(targetLoc);
        int[] myLoc = new int[2];
        getLocationInWindow(myLoc);

        float left = targetLoc[0] - myLoc[0] - paddingPx;
        float top = targetLoc[1] - myLoc[1] - paddingPx;
        float right = left + target.getWidth() + paddingPx * 2;
        float bottom = top + target.getHeight() + paddingPx * 2;

        targetRect.set(left, top, right, bottom);

        // Draw glow first (behind)
        canvas.drawRoundRect(targetRect, cornerRadiusPx, cornerRadiusPx, glowPaint);
        
        // Draw solid border on top
        canvas.drawRoundRect(targetRect, cornerRadiusPx, cornerRadiusPx, borderPaint);
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
