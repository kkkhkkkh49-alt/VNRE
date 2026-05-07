package com.example.vnre;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.widget.Button;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import androidx.constraintlayout.widget.ConstraintLayout;
import java.util.Locale;

/**
 * ShiftCompleteActivity - Tactical Results Screen
 * Honkai Star Rail-inspired currency war completion animation
 * Shows shift statistics with dramatic number rolling and tactical reveals
 */
public class ShiftCompleteActivity extends AppCompatActivity {

    // UI Components
    private TextView tvHeader;
    private TextView tvStatusCode;
    private TextView tvDocumentsProcessed;
    private TextView tvEmailsProcessed;
    private TextView tvMissedUrgent;
    private TextView tvMistakesMade;
    private TextView tvBasePay;
    private TextView tvDeductions;
    private TextView tvFinalPay;
    private TextView tvPerformanceRating;
    private Button btnContinue;
    private View topAccentBar;
    private View bottomAccentBar;
    private ConstraintLayout statsContainer;

    // Stats data
    private int documentsProcessed;
    private int emailsProcessed;
    private int missedUrgentEmails;
    private int mistakesMade;
    private int basePay = 100;
    private int deductions;
    private int finalPay;
    private String performanceRating;

    // Animation handlers
    private Handler animationHandler;
    private int currentRevealStep = 0;
    private static final int REVEAL_DELAY_MS = 400;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_shift_complete);

        enableFocusedMode();
        extractIntentData();
        initializeViews();
        setupClickListeners();

        // Start dramatic entrance sequence
        animationHandler = new Handler(Looper.getMainLooper());
        startEntranceAnimation();
    }

    private void extractIntentData() {
        Intent intent = getIntent();
        documentsProcessed = intent.getIntExtra("documents_processed", 0);
        emailsProcessed = intent.getIntExtra("emails_processed", 0);
        missedUrgentEmails = intent.getIntExtra("missed_urgent", 0);
        mistakesMade = intent.getIntExtra("mistakes_made", 0);

        // Calculate pay
        int mistakePenalty = mistakesMade * 5;
        int missedUrgentPenalty = missedUrgentEmails * 15;
        deductions = mistakePenalty + missedUrgentPenalty;
        finalPay = Math.max(0, basePay - deductions);

        // Calculate performance rating
        performanceRating = calculatePerformanceRating();
    }

    private String calculatePerformanceRating() {
        int totalTasks = documentsProcessed + emailsProcessed;
        int totalPenalties = mistakesMade + missedUrgentEmails;

        if (totalPenalties == 0 && totalTasks >= 3) {
            return "[ EXCELLENT ]";
        } else if (totalPenalties <= 1 && totalTasks >= 2) {
            return "[ SATISFACTORY ]";
        } else if (mistakesMade <= 2) {
            return "[ ADEQUATE ]";
        } else {
            return "[ NEEDS IMPROVEMENT ]";
        }
    }

    private void initializeViews() {
        tvHeader = findViewById(R.id.tvHeader);
        tvStatusCode = findViewById(R.id.tvStatusCode);
        tvDocumentsProcessed = findViewById(R.id.tvDocumentsProcessed);
        tvEmailsProcessed = findViewById(R.id.tvEmailsProcessed);
        tvMissedUrgent = findViewById(R.id.tvMissedUrgent);
        tvMistakesMade = findViewById(R.id.tvMistakesMade);
        tvBasePay = findViewById(R.id.tvBasePay);
        tvDeductions = findViewById(R.id.tvDeductions);
        tvFinalPay = findViewById(R.id.tvFinalPay);
        tvPerformanceRating = findViewById(R.id.tvPerformanceRating);
        btnContinue = findViewById(R.id.btnContinue);
        topAccentBar = findViewById(R.id.topAccentBar);
        bottomAccentBar = findViewById(R.id.bottomAccentBar);
        statsContainer = findViewById(R.id.statsContainer);

        // Set initial states for animation
        tvHeader.setAlpha(0f);
        tvHeader.setTranslationY(-50f);
        tvStatusCode.setAlpha(0f);
        statsContainer.setAlpha(0f);
        statsContainer.setTranslationY(100f);
        tvFinalPay.setAlpha(0f);
        tvFinalPay.setScaleX(0.5f);
        tvFinalPay.setScaleY(0.5f);
        tvPerformanceRating.setAlpha(0f);
        btnContinue.setAlpha(0f);
        btnContinue.setEnabled(false);

        // Set accent bars to 0 width for animation
        topAccentBar.setScaleX(0f);
        bottomAccentBar.setScaleX(0f);

        // Set stat values to 0 for number rolling
        tvDocumentsProcessed.setText("0");
        tvEmailsProcessed.setText("0");
        tvMissedUrgent.setText("0");
        tvMistakesMade.setText("0");
        tvBasePay.setText("$0");
        tvDeductions.setText("-$0");
        tvFinalPay.setText("$0");
    }

    private void startEntranceAnimation() {
        // Step 1: Header drop in
        tvHeader.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(new DecelerateInterpolator(1.5f))
                .withEndAction(() -> {
                    // Step 2: Accent bars expand
                    animateAccentBars();
                })
                .start();
    }

    private void animateAccentBars() {
        // Top bar expands from center
        topAccentBar.animate()
                .scaleX(1f)
                .setDuration(500)
                .setInterpolator(new AccelerateDecelerateInterpolator())
                .start();

        // Bottom bar expands with slight delay
        animationHandler.postDelayed(() -> {
            bottomAccentBar.animate()
                    .scaleX(1f)
                    .setDuration(500)
                    .setInterpolator(new AccelerateDecelerateInterpolator())
                    .withEndAction(() -> {
                        // Step 3: Show status code
                        tvStatusCode.animate()
                                .alpha(1f)
                                .setDuration(400)
                                .withEndAction(() -> startStatRevealSequence())
                                .start();
                    })
                    .start();
        }, 200);
    }

    private void startStatRevealSequence() {
        // Step 4: Stats container slides up
        statsContainer.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    // Step 5: Sequential stat reveals with number rolling
                    revealStatWithNumberRoll(tvDocumentsProcessed, documentsProcessed, 0);
                })
                .start();
    }

    private void revealStatWithNumberRoll(TextView textView, int finalValue, int delayIndex) {
        animationHandler.postDelayed(() -> {
            // Highlight the stat row
            textView.setAlpha(0.5f);
            textView.animate()
                    .alpha(1f)
                    .setDuration(200)
                    .start();

            // Roll the number
            rollNumber(textView, 0, finalValue, 800, "$".equals(textView.getText().toString().substring(0,1)));

            // Move to next stat
            currentRevealStep++;
            switch (currentRevealStep) {
                case 1:
                    revealStatWithNumberRoll(tvEmailsProcessed, emailsProcessed, 0);
                    break;
                case 2:
                    revealStatWithNumberRoll(tvMissedUrgent, missedUrgentEmails, 0);
                    break;
                case 3:
                    revealStatWithNumberRoll(tvMistakesMade, mistakesMade, 0);
                    break;
                case 4:
                    animationHandler.postDelayed(this::revealPaySection, 400);
                    break;
            }
        }, delayIndex == 0 ? REVEAL_DELAY_MS : 0);
    }

    private void rollNumber(TextView textView, int startValue, int endValue, long duration, boolean isCurrency) {
        ValueAnimator animator = ValueAnimator.ofInt(startValue, endValue);
        animator.setDuration(duration);
        animator.setInterpolator(new DecelerateInterpolator());

        animator.addUpdateListener(animation -> {
            int currentValue = (int) animation.getAnimatedValue();
            if (isCurrency) {
                textView.setText(String.format(Locale.US, "$%d", currentValue));
            } else {
                textView.setText(String.valueOf(currentValue));
            }
        });

        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Flash effect on completion
                textView.animate()
                        .alpha(0.7f)
                        .setDuration(100)
                        .withEndAction(() -> {
                            textView.animate()
                                    .alpha(1f)
                                    .setDuration(100)
                                    .start();
                        })
                        .start();
            }
        });

        animator.start();
    }

    private void revealPaySection() {
        // Roll base pay
        rollNumber(tvBasePay, 0, basePay, 600, true);

        animationHandler.postDelayed(() -> {
            // Show deductions with red flash if any
            rollNumber(tvDeductions, 0, deductions, 600, true);
            if (deductions > 0) {
                tvDeductions.setTextColor(0xFFff4444); // Red
                flashWarning(tvDeductions);
            }

            animationHandler.postDelayed(() -> {
                // Grand finale: Final pay reveal with dramatic animation
                revealFinalPay();
            }, 800);
        }, 700);
    }

    private void flashWarning(TextView textView) {
        ObjectAnimator flash = ObjectAnimator.ofFloat(textView, "alpha", 1f, 0.3f, 1f);
        flash.setDuration(300);
        flash.setRepeatCount(2);
        flash.start();
    }

    private void revealFinalPay() {
        // Separator line animation could go here

        tvFinalPay.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(800)
                .setInterpolator(new OvershootInterpolator(0.8f))
                .withEndAction(() -> {
                    // Roll the final number with special effect
                    rollNumberWithPulse(tvFinalPay, 0, finalPay, 1000);

                    animationHandler.postDelayed(() -> {
                        // Show performance rating
                        revealPerformanceRating();
                    }, 1200);
                })
                .start();
    }

    private void rollNumberWithPulse(TextView textView, int startValue, int endValue, long duration) {
        ValueAnimator animator = ValueAnimator.ofInt(startValue, endValue);
        animator.setDuration(duration);
        animator.setInterpolator(new DecelerateInterpolator(1.5f));

        animator.addUpdateListener(animation -> {
            int currentValue = (int) animation.getAnimatedValue();
            textView.setText(String.format(Locale.US, "$%d", currentValue));
        });

        animator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                // Dramatic pulse on completion
                textView.animate()
                        .scaleX(1.2f)
                        .scaleY(1.2f)
                        .setDuration(200)
                        .withEndAction(() -> {
                            textView.animate()
                                    .scaleX(1f)
                                    .scaleY(1f)
                                    .setDuration(300)
                                    .setInterpolator(new DecelerateInterpolator())
                                    .start();
                        })
                        .start();
            }
        });

        animator.start();
    }

    private void revealPerformanceRating() {
        tvPerformanceRating.setText(performanceRating);
        tvPerformanceRating.setAlpha(0f);
        tvPerformanceRating.setTranslationY(30f);

        // Set color based on rating
        if (performanceRating.contains("EXCELLENT")) {
            tvPerformanceRating.setTextColor(0xFF00ff00); // Green
        } else if (performanceRating.contains("SATISFACTORY")) {
            tvPerformanceRating.setTextColor(0xFF3B82F6); // Blue
        } else if (performanceRating.contains("ADEQUATE")) {
            tvPerformanceRating.setTextColor(0xFFffd700); // Yellow
        } else {
            tvPerformanceRating.setTextColor(0xFFff4444); // Red
        }

        tvPerformanceRating.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(600)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    // Enable continue button
                    btnContinue.setEnabled(true);
                    btnContinue.animate()
                            .alpha(1f)
                            .setDuration(400)
                            .start();
                })
                .start();
    }

    private void setupClickListeners() {
        btnContinue.setOnClickListener(v -> {
            // Save final pay to game manager
            GameManager gameManager = GameManager.getInstance();
            gameManager.setMoney(gameManager.getMoney() + finalPay);
            gameManager.saveGame(this);

            // Transition to home
            Intent intent = new Intent(this, HomeActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
            startActivity(intent);
            finish();
            overridePendingTransition(R.anim.fade_in, R.anim.slide_out_left);
        });
    }

    private void enableFocusedMode() {
        View decorView = getWindow().getDecorView();
        int uiOptions = View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
        decorView.setSystemUiVisibility(uiOptions);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) enableFocusedMode();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (animationHandler != null) {
            animationHandler.removeCallbacksAndMessages(null);
        }
    }
}
