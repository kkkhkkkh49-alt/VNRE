package com.example.vnre;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.graphics.drawable.Animatable;
import android.graphics.drawable.Drawable;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.activity.OnBackPressedCallback;

/**
 * MainActivity - Entry point of the VNRE game.
 * Handles primary navigation and global settings via dialogs.
 * Updated to properly handle pause button navigation and game state cleanup.
 */
public class MainActivity extends AppCompatActivity {

    private SharedPreferences sharedPreferences;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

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
            // Start new game (delete existing save)
            GameManager.getInstance().deleteSaveGame(this);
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
        
        // Step 3: After loading complete, slide logo to left and show menu
        logoCenter.postDelayed(() -> {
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
                    // Start vector animations when visible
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
                .withEndAction(() -> {
                    // Start recurring glitches on menu for professional atmosphere
                    GlitchEffect.startRecurringGlitch(menuContainer, 3000, 8000);
                })
                .start();
            
            // Staggered fade-in for buttons
            int[] buttonIds = {R.id.btnStartGame, R.id.btnContinue, R.id.btnSettings, R.id.btnWiki};
            for (int i = 0; i < buttonIds.length; i++) {
                View button = findViewById(buttonIds[i]);
                if (button != null && button.getVisibility() != View.GONE) {
                    button.animate()
                        .alpha(1f)
                        .setDuration(400)
                        .setStartDelay(800 + (i * 100)) // 100ms delay between buttons
                        .setInterpolator(new android.view.animation.DecelerateInterpolator())
                        .start();
                }
            }
        }, 2500);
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
                
                // Add glitch effect randomly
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
        EditText etApiKey = dialogView.findViewById(R.id.etApiKey);
        
        etApiKey.setText(sharedPreferences.getString("api_key", ""));

        new AlertDialog.Builder(this)
            .setView(dialogView)
            .setTitle("System Settings")
            .setPositiveButton("Save", (dialog, which) -> {
                sharedPreferences.edit().putString("api_key", etApiKey.getText().toString()).apply();
                Toast.makeText(this, "API Key Saved", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("Cancel", null)
            .show();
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
        // Auto-save game state when activity is paused
        GameManager.getInstance().saveGame(this);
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
                // Load saved game
                if (gameManager.loadGame(this)) {
                    // Determine which activity to load based on time of day
                    Intent intent;
                    if (gameManager.getTimeOfDay() >= 9.0f && gameManager.getTimeOfDay() < 17.0f) {
                        // During work hours, go to WorkPhaseActivity
                        intent = new Intent(MainActivity.this, WorkPhaseActivity.class);
                    } else {
                        // Outside work hours, go to HomeActivity
                        intent = new Intent(MainActivity.this, HomeActivity.class);
                    }
                    intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                    startActivity(intent);
                    finish();
                } else {
                    Toast.makeText(this, "Failed to load save game", Toast.LENGTH_SHORT).show();
                }
            });
        } else {
            btnContinue.setVisibility(View.GONE);
        }
    }
    
    /**
     * Show exit confirmation dialog
     */
    private void showExitConfirmationDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Exit Game")
            .setMessage("Are you sure you want to exit VNRE?")
            .setPositiveButton("Exit", (dialog, which) -> {
                finishAffinity(); // Close all activities and exit app
                System.exit(0);
            })
            .setNegativeButton("Cancel", null)
            .setCancelable(false)
            .show();
    }
}
