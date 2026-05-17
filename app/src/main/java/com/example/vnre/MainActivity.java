package com.example.vnre;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.DisplayMetrics;
import android.view.LayoutInflater;
import android.view.View;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;

import java.util.Random;

/**
 * MainActivity - Entry point of the VNRE game.
 * Handles primary navigation and global settings via dialogs.
 * Updated to properly handle pause button navigation and game state cleanup.
 */
public class MainActivity extends AppCompatActivity {

    private static final int[] MAIN_CCTV_DRAWABLES = {
            R.drawable.cctvview01,
            R.drawable.cctvview02,
            R.drawable.cctvview03,
            R.drawable.cctviewopendors
    };

    /** Interval between CCTV feed changes once the main menu is visible. */
    private static final long MAIN_MENU_CCTV_ROTATE_MS = 5000L;

    private SharedPreferences sharedPreferences;
    private ImageView ivMainCctvBackground;
    private TvStaticNoiseView tvStaticTransition;
    private final Handler mainMenuHandler = new Handler(Looper.getMainLooper());
    private Runnable mainMenuCctvSwapRunnable;
    private boolean mainMenuCctvRevealDone;

    private final Random mainRandom = new Random();
    private int lastMainCctvResId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        TutorialManager.init(getApplicationContext());
        GameManager.init(getApplicationContext());

        ivMainCctvBackground = findViewById(R.id.ivMainCctvBackground);
        tvStaticTransition = findViewById(R.id.tvStaticTransition);
        // Background feed stays hidden until loading finishes (see reveal after intro delay).

        sharedPreferences = getSharedPreferences("MyPrefs", MODE_PRIVATE);
        hideSystemBars();
        
        // Setup back press callback
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                showExitConfirmationDialog();
            }
        });
        
        // Check for save game and show continue button if available
        setupContinueButton();

        findViewById(R.id.btnStartGame).setOnClickListener(v -> {
            // Full new run: wipe save, reset GameManager + tutorial persistence (flow/step prefs).
            GameManager.getInstance().deleteSaveGame(this);
            GameManager.getInstance().resetGame();
            // resetGame() already calls TutorialManager.reset(); do not resetInstance() here or
            // a second GameManager is created mid-reset and tutorial prefs can get out of sync.

            startActivity(new Intent(MainActivity.this, IntroActivity.class));
            overridePendingTransition(R.anim.fade_in, R.anim.fade_out);
        });

        findViewById(R.id.btnSettings).setOnClickListener(v -> showSettingsDialog());
        findViewById(R.id.btnWiki).setOnClickListener(v -> showWikiDialog());
        
        // Start intro animation sequence
        startIntroAnimation();
    }
    
    private void startIntroAnimation() {
        View logoCenter = findViewById(R.id.logoCenter);
        View logoLeft = findViewById(R.id.logoLeft);
        View progressContainer = findViewById(R.id.progressContainer);
        View menuContainer = findViewById(R.id.menuContainer);
        ProgressBar loadingProgress = findViewById(R.id.loadingProgress);
        TextView loadingText = findViewById(R.id.loadingText);
        
        // Step 1: Show center logo and progress bar
        logoCenter.setAlpha(0f);
        progressContainer.setAlpha(0f);
        
        logoCenter.animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(800)
            .setInterpolator(new android.view.animation.OvershootInterpolator())
            .withStartAction(() -> {
                // Start vector animations when visible
                Drawable drawable = ((ImageView) logoCenter).getDrawable();
                if (drawable instanceof Animatable) {
                    ((Animatable) drawable).start();
                }
            })
            .start();
            
        progressContainer.animate()
            .alpha(1f)
            .setStartDelay(400)
            .setDuration(600)
            .setInterpolator(new android.view.animation.DecelerateInterpolator())
            .start();
        
        // Step 2: Animate progress bar
        animateProgressBar(loadingProgress, loadingText);
        
        // Step 3: After loading completes — TV static, fade in CCTV, then logo / menu
        logoCenter.postDelayed(() -> {
            revealMainMenuCctvAfterLoading(() -> runMainMenuIntroAfterLoading(
                    logoCenter, logoLeft, progressContainer, menuContainer));
        }, 2500);
    }

    /**
     * First time only: pick feed, run static, fade CCTV in, then start the periodic static→swap cycle.
     */
    private void revealMainMenuCctvAfterLoading(Runnable thenRunMenuIntro) {
        if (ivMainCctvBackground == null) {
            if (thenRunMenuIntro != null) {
                thenRunMenuIntro.run();
            }
            return;
        }
        randomizeMainCctvBackground();
        ivMainCctvBackground.setVisibility(View.VISIBLE);
        ivMainCctvBackground.setAlpha(0f);
        playMainMenuStaticSequence(false, true, () -> {
            mainMenuCctvRevealDone = true;
            startMainMenuCctvSlideshow();
            if (thenRunMenuIntro != null) {
                thenRunMenuIntro.run();
            }
        });
    }

    /**
     * TV static burst: optionally swap feed while static fully covers the image, optionally fade CCTV in from zero.
     */
    private void playMainMenuStaticSequence(
            boolean swapFeedWhileStaticOpaque,
            boolean fadeInImageFromZero,
            Runnable onComplete) {
        if (tvStaticTransition == null || ivMainCctvBackground == null) {
            if (onComplete != null) {
                onComplete.run();
            }
            return;
        }
        tvStaticTransition.animate().cancel();
        ivMainCctvBackground.animate().cancel();
        tvStaticTransition.stopNoise();

        tvStaticTransition.setVisibility(View.VISIBLE);
        tvStaticTransition.setAlpha(0f);
        tvStaticTransition.bringToFront();
        tvStaticTransition.startNoise();

        tvStaticTransition.animate()
                .alpha(1f)
                .setDuration(130)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    if (swapFeedWhileStaticOpaque) {
                        randomizeMainCctvBackground();
                    }
                    if (fadeInImageFromZero) {
                        ivMainCctvBackground.setAlpha(0f);
                    }
                    tvStaticTransition.animate()
                            .alpha(0f)
                            .setDuration(400)
                            .setInterpolator(new DecelerateInterpolator())
                            .withEndAction(() -> {
                                tvStaticTransition.stopNoise();
                                tvStaticTransition.setVisibility(View.GONE);
                                if (onComplete != null) {
                                    onComplete.run();
                                }
                            })
                            .start();
                    if (fadeInImageFromZero) {
                        ivMainCctvBackground.animate()
                                .alpha(1f)
                                .setDuration(400)
                                .setInterpolator(new DecelerateInterpolator())
                                .start();
                    }
                })
                .start();
    }

    private void startMainMenuCctvSlideshow() {
        stopMainMenuCctvSlideshow();
        if (!mainMenuCctvRevealDone || ivMainCctvBackground == null) {
            return;
        }
        mainMenuCctvSwapRunnable = new Runnable() {
            @Override
            public void run() {
                if (isFinishing() || ivMainCctvBackground == null) {
                    return;
                }
                playMainMenuStaticSequence(true, false,
                        () -> mainMenuHandler.postDelayed(this, MAIN_MENU_CCTV_ROTATE_MS));
            }
        };
        mainMenuHandler.postDelayed(mainMenuCctvSwapRunnable, MAIN_MENU_CCTV_ROTATE_MS);
    }

    private void stopMainMenuCctvSlideshow() {
        if (mainMenuCctvSwapRunnable != null) {
            mainMenuHandler.removeCallbacks(mainMenuCctvSwapRunnable);
        }
    }

    private void runMainMenuIntroAfterLoading(
            View logoCenter,
            View logoLeft,
            View progressContainer,
            View menuContainer) {
        // Slide center logo to left and fade out
        logoCenter.animate()
                .translationX(-400f)
                .alpha(0f)
                .setDuration(800)
                .setInterpolator(new android.view.animation.AccelerateDecelerateInterpolator())
                .start();

        // Fade in left logo
        logoLeft.animate()
                .alpha(0.3f)
                .setStartDelay(400)
                .setDuration(600)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .withStartAction(() -> {
                    Drawable drawable = ((ImageView) logoLeft).getDrawable();
                    if (drawable instanceof Animatable) {
                        ((Animatable) drawable).start();
                    }
                })
                .start();

        // Hide progress bar
        progressContainer.animate()
                .alpha(0f)
                .setDuration(400)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .start();

        // Slide in menu buttons
        menuContainer.animate()
                .translationX(0f)
                .setStartDelay(600)
                .setDuration(600)
                .setInterpolator(new android.view.animation.OvershootInterpolator())
                .withEndAction(() ->
                        GlitchEffect.startRecurringGlitch(menuContainer, 3000, 8000))
                .start();

        // Staggered fade-in for buttons
        int[] buttonIds = {R.id.btnStartGame, R.id.btnContinue, R.id.btnSettings, R.id.btnWiki};
        for (int i = 0; i < buttonIds.length; i++) {
            View button = findViewById(buttonIds[i]);
            if (button != null && button.getVisibility() != View.GONE) {
                button.animate()
                        .alpha(1f)
                        .setDuration(400)
                        .setStartDelay(800 + (i * 100))
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
            }
        }
    }

    /** Random CCTV feed for the main menu; avoids repeating the same drawable when possible. */
    private void randomizeMainCctvBackground() {
        if (ivMainCctvBackground == null) return;
        int pick = MAIN_CCTV_DRAWABLES[0];
        for (int attempt = 0; attempt < 8; attempt++) {
            pick = MAIN_CCTV_DRAWABLES[mainRandom.nextInt(MAIN_CCTV_DRAWABLES.length)];
            if (MAIN_CCTV_DRAWABLES.length < 2 || pick != lastMainCctvResId) {
                break;
            }
        }
        lastMainCctvResId = pick;
        ivMainCctvBackground.setImageResource(pick);
    }

    private void animateProgressBar(ProgressBar progressBar, TextView loadingText) {
        String[] loadingMessages = {
            "► INITIALIZING SYSTEM...",
            "◈ LOADING ASSETS...",
            "▶ VERIFYING INTEGRITY...",
            "◉ PREPARING INTERFACE...",
            "◆ SYSTEM READY"
        };
        
        for (int i = 0; i <= 100; i += 2) {
            final int progress = i;
            final int messageIndex = Math.min(i / 20, loadingMessages.length - 1);
            
            progressBar.postDelayed(() -> {
                progressBar.setProgress(progress);

                // Add typing effect
                String fullMessage = loadingMessages[messageIndex];
                int charsToShow = Math.min((progress * fullMessage.length()) / 100, fullMessage.length());
                String partialMessage = fullMessage.substring(0, charsToShow);

                // Add glitch effect randomly (text only — CCTV stays hidden until loading completes)
                if (Math.random() < 0.1 && progress < 90 && partialMessage.length() > 0) {
                    StringBuilder glitched = new StringBuilder(partialMessage);
                    for (int j = 0; j < 3; j++) {
                        int pos = (int) (Math.random() * partialMessage.length());
                        char glitchChar = (char) (33 + (int) (Math.random() * 94));
                        glitched.setCharAt(pos, glitchChar);
                    }
                    loadingText.setText(glitched.toString());
                } else {
                    loadingText.setText(partialMessage);
                }
            }, i * 25);
        }
    }

    private void showSettingsDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_settings, null);
        
        // Get views
        EditText etApiKey = dialogView.findViewById(R.id.etApiKey);
        Spinner spinnerGraphicsQuality = dialogView.findViewById(R.id.spinnerGraphicsQuality);
        Switch switchSpotlight = dialogView.findViewById(R.id.switchSpotlight);
        TextView tvPerformanceStatus = dialogView.findViewById(R.id.tvPerformanceStatus);
        Button btnSave = dialogView.findViewById(R.id.btnSave);
        Button btnClose = dialogView.findViewById(R.id.btnClose);
        
        // Load current settings
        SettingsManager settings = SettingsManager.getInstance(this);
        etApiKey.setText(settings.getApiKey());
        
        // Setup graphics quality spinner
        String[] qualityOptions = {"Low", "Medium", "High"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, qualityOptions);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerGraphicsQuality.setAdapter(adapter);
        
        switch (settings.getGraphicsQuality()) {
            case LOW:
                spinnerGraphicsQuality.setSelection(0);
                tvPerformanceStatus.setText("Best Performance");
                tvPerformanceStatus.setTextColor(0xFF4ADE80); // Green
                break;
            case MEDIUM:
                spinnerGraphicsQuality.setSelection(1);
                tvPerformanceStatus.setText("Balanced");
                tvPerformanceStatus.setTextColor(0xFF3B82F6); // Blue
                break;
            case HIGH:
                spinnerGraphicsQuality.setSelection(2);
                tvPerformanceStatus.setText("Best Visuals");
                tvPerformanceStatus.setTextColor(0xFFF472B6); // Pink
                break;
        }
        
        switchSpotlight.setChecked(settings.isSpotlightEnabled());
        
        // Create dialog
        Dialog settingsDialog = new Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        settingsDialog.setContentView(dialogView);
        settingsDialog.setCancelable(true);
        
        // Apply system UI flags immediately to prevent navigation bar flash
        if (settingsDialog.getWindow() != null) {
            View decorView = settingsDialog.getWindow().getDecorView();
            int uiOptions = View.SYSTEM_UI_FLAG_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY;
            decorView.setSystemUiVisibility(uiOptions);
        }
        
        // Enforce focused mode when dialog shows
        settingsDialog.setOnShowListener(dialog -> {
            hideSystemBars();
        });
        
        // Animate in (fade in for full-width panel)
        View dimBackground = dialogView.findViewById(R.id.dimBackground);
        View settingsContainer = dialogView.findViewById(R.id.settingsContainer);
        
        dimBackground.animate().alpha(1f).setDuration(300).start();
        settingsContainer.animate().alpha(1f).setDuration(300).setInterpolator(new AccelerateDecelerateInterpolator()).start();
        
        // Save button
        btnSave.setOnClickListener(v -> {
            // Save API key
            settings.setApiKey(etApiKey.getText().toString());
            
            // Save graphics quality from spinner
            int selectedPosition = spinnerGraphicsQuality.getSelectedItemPosition();
            switch (selectedPosition) {
                case 0:
                    settings.setGraphicsQuality(SettingsManager.GraphicsQuality.LOW);
                    break;
                case 1:
                    settings.setGraphicsQuality(SettingsManager.GraphicsQuality.MEDIUM);
                    break;
                case 2:
                    settings.setGraphicsQuality(SettingsManager.GraphicsQuality.HIGH);
                    break;
            }
            
            settings.setSpotlightEnabled(switchSpotlight.isChecked());
            
            Toast.makeText(this, "Settings Saved", Toast.LENGTH_SHORT).show();
        });
        
        // Close button
        btnClose.setOnClickListener(v -> {
            // Animate out and dismiss
            dimBackground.animate().alpha(0f).setDuration(250).start();
            settingsContainer.animate().alpha(0f).setDuration(250).setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> settingsDialog.dismiss()).start();
        });
        
        settingsDialog.show();
    }

    private void showWikiDialog() {
        View dialogView = LayoutInflater.from(this).inflate(R.layout.dialog_wiki, null);
        TextView tvWikiContent = dialogView.findViewById(R.id.tvWikiContent);

        String wikiText = "VNRE - Virtual Office Survival\n\n" +
                "RESOURCE MANAGEMENT:\n" +
                "• Sanity: Don't let it hit 0. Recover at home.\n" +
                "• Money: Earned from correct work. Used for upgrades.\n\n" +
                "CONTROLS:\n" +
                "• MONITOR (Right): Document validation.\n" +
                "• MAINTENANCE (Left): Email and system reboots.\n" +
                "• COFFEE: Recovery during work.";

        tvWikiContent.setText(wikiText);

        new AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("Employee Wiki")
            .setPositiveButton("Close", null)
            .show();
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(
                View.SYSTEM_UI_FLAG_FULLSCREEN | 
                View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | 
                View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) hideSystemBars();
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        stopMainMenuCctvSlideshow();
        if (tvStaticTransition != null) {
            tvStaticTransition.animate().cancel();
            tvStaticTransition.stopNoise();
            tvStaticTransition.setVisibility(View.GONE);
            tvStaticTransition.setAlpha(0f);
        }
        GameManager.getInstance().saveGame(this);
    }

    @Override
    protected void onResume() {
        super.onResume();
        View menu = findViewById(R.id.menuContainer);
        if (mainMenuCctvRevealDone && menu != null && menu.getVisibility() == View.VISIBLE) {
            startMainMenuCctvSlideshow();
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopMainMenuCctvSlideshow();
        mainMenuHandler.removeCallbacksAndMessages(null);
        if (tvStaticTransition != null) {
            tvStaticTransition.stopNoise();
            tvStaticTransition.animate().cancel();
        }
        sharedPreferences = null;
    }
    
    /**
     * Setup continue button based on save game availability
     */
    private void setupContinueButton() {
        GameManager gameManager = GameManager.getInstance();
        Button btnContinue = findViewById(R.id.btnContinue);
        
        if (gameManager.hasSaveGame(this)) {
            btnContinue.setVisibility(View.VISIBLE);
            btnContinue.setOnClickListener(v -> {
                // Show loading screen
                showLoadingScreen();
                
                // Load saved game on background thread
                new Thread(() -> {
                    try {
                        final boolean loadSuccess = gameManager.loadGame(this);
                        
                        // Update UI on main thread
                        runOnUiThread(() -> {
                            if (loadSuccess) {
                                // Continue with loading animation then start activity
                                continueLoadingAnimation();
                            } else {
                                hideLoadingScreen();
                                Toast.makeText(this, "Failed to load save game", Toast.LENGTH_SHORT).show();
                            }
                        });
                    } catch (Exception e) {
                        runOnUiThread(() -> {
                            hideLoadingScreen();
                            Toast.makeText(this, "Error loading save game", Toast.LENGTH_SHORT).show();
                        });
                    }
                }).start();
            });
        } else {
            btnContinue.setVisibility(View.GONE);
        }
    }
    
    /**
     * Show loading screen for continue functionality
     */
    private void showLoadingScreen() {
        View logoCenter = findViewById(R.id.logoCenter);
        View progressContainer = findViewById(R.id.progressContainer);
        View menuContainer = findViewById(R.id.menuContainer);
        View logoLeft = findViewById(R.id.logoLeft);
        
        // Hide menu elements immediately
        if (menuContainer != null) menuContainer.setVisibility(View.GONE);
        
        // Animate logo from left position to center using single logo
        if (logoLeft != null) {
            // Get screen width to calculate center position
            int screenWidth = getResources().getDisplayMetrics().widthPixels;
            int logoWidth = 200; // Logo width in dp
            float centerX = (screenWidth / 2.0f) - (logoWidth / 2.0f);
            float startX = 48; // Starting margin in dp
            
            // Hide center logo completely - we won't use it
            if (logoCenter != null) {
                logoCenter.setVisibility(View.GONE);
            }
            
            // Ensure left logo is visible and at original position
            logoLeft.setAlpha(1f);
            logoLeft.setTranslationX(0f);
            logoLeft.setVisibility(View.VISIBLE);
            
            // Animate left logo to center position and keep it there (reduced by 20%)
            float slideDistance = (centerX - startX) * 0.75f; // Reduce distance by 20%
            logoLeft.animate()
                .translationX(slideDistance) // Move from left to near-center
                .alpha(1f) // Keep fully visible during slide
                .setDuration(800) // Longer duration for smoother slide
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    // Logo is now positioned, show progress container
                    showProgressContainer();
                })
                .start();
        } else {
            // Fallback if logos not found
            if (logoLeft != null) logoLeft.setVisibility(View.GONE);
            if (logoCenter != null) {
                logoCenter.setAlpha(1f);
                logoCenter.setVisibility(View.VISIBLE);
            }
            showProgressContainer();
        }
    }
    
    /**
     * Show progress container and start loading animation
     */
    private void showProgressContainer() {
        View progressContainer = findViewById(R.id.progressContainer);
        
        // Show progress container with fade-in
        if (progressContainer != null) {
            progressContainer.setAlpha(0f);
            progressContainer.setVisibility(View.VISIBLE);
            progressContainer.animate()
                .alpha(1f)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        }
        
        // Reset progress bar and set loading text
        ProgressBar loadingProgress = findViewById(R.id.loadingProgress);
        TextView loadingText = findViewById(R.id.loadingText);
        if (loadingProgress != null) loadingProgress.setProgress(0);
        if (loadingText != null) loadingText.setText("LOADING SAVE DATA...");
    }
    
    /**
     * Continue loading animation and start appropriate activity
     */
    private void continueLoadingAnimation() {
        ProgressBar loadingProgress = findViewById(R.id.loadingProgress);
        TextView loadingText = findViewById(R.id.loadingText);
        
        // Simulate loading progress
        Handler handler = new Handler();
        for (int i = 0; i <= 100; i += 20) {
            final int progress = i;
            handler.postDelayed(() -> {
                if (loadingProgress != null) loadingProgress.setProgress(progress);
                
                if (progress == 100) {
                    // Loading complete, start activity
                    if (loadingText != null) loadingText.setText("INITIALIZING WORKPHASE...");
                    
                    handler.postDelayed(() -> {
                        startContinueActivity();
                    }, 500);
                }
            }, i * 30); // 30ms per step = 1.5 seconds total
        }
    }
    
    /**
     * Hide loading screen and show menu again
     */
    private void hideLoadingScreen() {
        View logoCenter = findViewById(R.id.logoCenter);
        View progressContainer = findViewById(R.id.progressContainer);
        View menuContainer = findViewById(R.id.menuContainer);
        View logoLeft = findViewById(R.id.logoLeft);
        
        // Hide loading elements
        if (progressContainer != null) {
            progressContainer.animate()
                .alpha(0f)
                .setDuration(300)
                .withEndAction(() -> progressContainer.setVisibility(View.GONE))
                .start();
        }
        
        // Hide center logo completely (not used in this animation)
        if (logoCenter != null) {
            logoCenter.setVisibility(View.GONE);
        }
        
        // Reset left logo position with animation
        if (logoLeft != null) {
            logoLeft.animate()
                .translationX(0f) // Reset to original position
                .alpha(1f) // Keep fully visible
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        }
        
        // Show menu elements
        if (menuContainer != null) {
            menuContainer.setAlpha(0f);
            menuContainer.setVisibility(View.VISIBLE);
            menuContainer.setTranslationX(150f); // Reset to original position
            menuContainer.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
        }
    }
    
    /**
     * Start the appropriate activity based on game state
     */
    private void startContinueActivity() {
        GameManager gameManager = GameManager.getInstance();
        Intent intent;
        if (gameManager.isWorkHours()) {
            intent = new Intent(MainActivity.this, WorkPhaseActivity.class);
        } else if (gameManager.isHomePhaseHours()) {
            intent = new Intent(MainActivity.this, HomeActivity.class);
        } else if (gameManager.getTimeOfDay() < GameManager.WORK_START_HOUR) {
            // Early morning save — send to work (advanceDay sets 9:00 AM on new days).
            intent = new Intent(MainActivity.this, WorkPhaseActivity.class);
        } else {
            intent = new Intent(MainActivity.this, HomeActivity.class);
        }
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
    
    /**
     * Show exit confirmation dialog
     */
    private void showExitConfirmationDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Exit Game")
            .setMessage("Are you sure you want to exit VNRE?")
            .setPositiveButton("Exit", (dialog, which) -> {
                // Use finishAffinity() only; do not call System.exit(0) to allow Android to handle process shutdown naturally.
                // This avoids issues with unsaved state, pending writes, and analytics false positives.
                finishAffinity();
            })
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show();
    }
}
