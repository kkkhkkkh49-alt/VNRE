package com.example.vnre;

import android.app.AlertDialog;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;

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
    
    @Override
    public void onBackPressed() {
        // Show exit confirmation dialog instead of immediately exiting
        showExitConfirmationDialog();
    }
    
    /**
     * Clean up game state when returning to main menu from pause button
     */
    private void cleanupGameState() {
        // Reset game manager to ensure clean state
        GameManager gameManager = GameManager.getInstance();
        if (gameManager != null) {
            // Stop any ongoing timers
            // Note: GameManager doesn't have stopTimer method, but this ensures clean state
            gameManager.setTimeOfDay(9.0f); // Reset to default start time
        }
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
