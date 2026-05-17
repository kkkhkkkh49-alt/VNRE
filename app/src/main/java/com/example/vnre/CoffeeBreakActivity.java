package com.example.vnre;

import android.content.Intent;
import android.graphics.drawable.AnimationDrawable;
import android.os.Bundle;
import android.os.Handler;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import java.util.Random;

/**
 * CoffeeBreakActivity - Break area activity for taking coffee breaks
 * 
 * Features:
 * - Loading screen with drinking coffee animation
 * - Energy recovery after break duration
 * - Returns to WorkPhaseActivity after completion
 * 
 * Follows Single Responsibility Principle:
 * - Only handles break logic and animation
 * - Uses GameManager for state management
 * 
 * @author VNRE Game Development Team
 * @version 1.0
 */
public class CoffeeBreakActivity extends AppCompatActivity {

    // UI Components
    private ConstraintLayout rootLayout;
    private TextView tvSanity, tvEnergy, tvMoney, tvClock;
    private ImageView ivCoffeeAnimation;
    private TextView tvBreakMessage, tvEnergyRecovery;

    // Game State
    private GameManager gameManager;

    // Animation
    private AnimationDrawable coffeeAnimation;
    private AlphaAnimation fadeInOutAnimation;

    // Break Duration
    private static final long BREAK_DURATION_MS = 3000; // 3 seconds break
    private static final float[] ENERGY_RECOVERY_OPTIONS = {10.0f, 20.0f, 30.0f}; // Random energy recovery options
    private Random random;

    // Handler for timing
    private Handler breakHandler;
    private Runnable breakRunnable;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        // Initialize game manager
        gameManager = GameManager.getInstance();
        random = new Random();

        // Initialize UI components
        initializeViews();

        // Update status bar
        updateStatusBar();

        // Initialize animations
        initializeAnimations();

        // Start break timer
        startBreakTimer();

        // Set up back press handler
        OnBackPressedCallback onBackPressedCallback = new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                // Prevent back button during break
            }
        };
        getOnBackPressedDispatcher().addCallback(this, onBackPressedCallback);
    }

    /**
     * Initialize all UI view references
     */
    private void initializeViews() {
        rootLayout = findViewById(R.id.rootLayout);

        // Status bar
        tvSanity = findViewById(R.id.tvSanity);
        tvEnergy = findViewById(R.id.tvEnergy);
        tvMoney = findViewById(R.id.tvMoney);
        tvClock = findViewById(R.id.tvClock);


    }

    /**
     * Initialize coffee drinking animation
     * Uses a simple fade in/out animation to simulate drinking
     */
    private void initializeAnimations() {
        // Create fade in/out animation for coffee cup
        fadeInOutAnimation = new AlphaAnimation(0.3f, 1.0f);
        fadeInOutAnimation.setDuration(500);
        fadeInOutAnimation.setRepeatCount(Animation.INFINITE);
        fadeInOutAnimation.setRepeatMode(Animation.REVERSE);

        ivCoffeeAnimation.startAnimation(fadeInOutAnimation);
    }

    /**
     * Start the break timer
     * After duration, apply energy recovery and enable return button
     */
    private void startBreakTimer() {
        breakHandler = new Handler();
        breakRunnable = new Runnable() {
            @Override
            public void run() {
                // Apply random energy recovery
                float energyRecovered = ENERGY_RECOVERY_OPTIONS[random.nextInt(ENERGY_RECOVERY_OPTIONS.length)];
                gameManager.modifyEnergy(energyRecovered);

                // Update UI
                updateStatusBar();
                tvBreakMessage.setText("Break Complete!");
                tvEnergyRecovery.setText(String.format("Energy Recovered: +%.0f", energyRecovered));

                // Stop animation
                if (fadeInOutAnimation != null) {
                    fadeInOutAnimation.cancel();
                }
                ivCoffeeAnimation.setAlpha(1.0f);

                // Automatically return to work after a short delay
                new Handler().postDelayed(new Runnable() {
                    @Override
                    public void run() {
                        returnToWork();
                    }
                }, 1500); // 1.5 second delay before returning
            }
        };

        // Schedule break completion
        breakHandler.postDelayed(breakRunnable, BREAK_DURATION_MS);
    }

    /**
     * Update status bar with current game stats
     */
    private void updateStatusBar() {
        tvSanity.setText(String.format("Sanity: %.0f%%", gameManager.getSanity()));
        tvEnergy.setText(String.format("Energy: %.0f%%", gameManager.getEnergy()));
        tvMoney.setText(String.format("Shift pay: $%d", gameManager.getShiftEarnings()));

        int hour = (int) gameManager.getTimeOfDay();
        String period = hour >= 12 ? "PM" : "AM";
        int displayHour = hour % 12;
        if (displayHour == 0) displayHour = 12;
        tvClock.setText(String.format("%d:00 %s", displayHour, period));
    }

    /**
     * Return to work phase
     * Finishes this activity and returns to WorkPhaseActivity
     */
    private void returnToWork() {
        finish();
        overridePendingTransition(R.anim.fade_in, R.anim.slide_out_left);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();

        // Clean up handler
        if (breakHandler != null && breakRunnable != null) {
            breakHandler.removeCallbacks(breakRunnable);
            breakHandler = null;
            breakRunnable = null;
        }

        // Clean up animation
        if (fadeInOutAnimation != null) {
            fadeInOutAnimation.cancel();
            fadeInOutAnimation = null;
        }
        
        // Clean up coffee animation
        if (coffeeAnimation != null) {
            coffeeAnimation.stop();
            coffeeAnimation = null;
        }
        
        // Clean up game manager reference
        gameManager = null;
    }
}