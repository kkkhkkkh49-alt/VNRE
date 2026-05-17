package com.example.vnre;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ValueAnimator;
import android.view.View;
import android.view.animation.LinearInterpolator;

import java.util.Random;

/**
 * Utility class to apply random glitch effects to Android Views.
 */
public class GlitchEffect {

    private static final Random random = new Random();

    /**
     * Applies a one-shot glitch effect to a view.
     * Randomly offsets the view's translation and changes its alpha.
     */
    public static void applyGlitch(final View view) {
        if (view == null) return;

        final float originalX = view.getTranslationX();
        final float originalY = view.getTranslationY();
        final float originalAlpha = view.getAlpha();

        ValueAnimator glitchAnimator = ValueAnimator.ofFloat(0, 1);
        glitchAnimator.setDuration(150);
        glitchAnimator.setInterpolator(new LinearInterpolator());

        glitchAnimator.addUpdateListener(new ValueAnimator.AnimatorUpdateListener() {
            @Override
            public void onAnimationUpdate(ValueAnimator animation) {
                // Apply random jump
                if (random.nextFloat() < 0.4f) {
                    view.setTranslationX(originalX + (random.nextFloat() * 20 - 10));
                    view.setTranslationY(originalY + (random.nextFloat() * 10 - 5));
                    view.setAlpha(random.nextFloat() * 0.5f + 0.3f);
                } else {
                    view.setTranslationX(originalX);
                    view.setTranslationY(originalY);
                    view.setAlpha(originalAlpha);
                }
            }
        });

        glitchAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Reset to original state
                view.setTranslationX(originalX);
                view.setTranslationY(originalY);
                view.setAlpha(originalAlpha);
            }
        });

        glitchAnimator.start();
    }

    /**
     * Starts a recurring random glitch on a view.
     */
    public static void startRecurringGlitch(final View view, final int minDelayMs, final int maxDelayMs) {
        if (view == null) return;

        stopRecurringGlitch(view);

        Runnable loop = new Runnable() {
            @Override
            public void run() {
                if (!view.isAttachedToWindow()) {
                    return;
                }
                applyGlitch(view);
                int nextDelay = random.nextInt(maxDelayMs - minDelayMs) + minDelayMs;
                view.postDelayed(this, nextDelay);
            }
        };
        view.setTag(loop);
        view.postDelayed(loop, random.nextInt(maxDelayMs));
    }

    /** Cancels pending recurring glitch callbacks for the view. */
    public static void stopRecurringGlitch(final View view) {
        if (view == null) return;
        Object tag = view.getTag();
        if (tag instanceof Runnable) {
            view.removeCallbacks((Runnable) tag);
            view.setTag(null);
        }
    }
}
