package com.example.vnre;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ProgressBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {

    private GameManager game;
    private TutorialManager tutorialManager;
    private TextView tvSanity, tvEnergy, tvMoney, tvClock, tvGamesInfo;
    private ProgressBar pbSanity, pbEnergy;
    private Button btnPlayGames, btnWatchTV, btnSleep, btnShop, btnExercise, btnMeditate, btnSocial, btnHobby;
    
    // Tutorial UI Components
    private View tutorialOverlay;
    private TextView tvTutorialMessage;
    private Button btnTutorialDismiss;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Enable focused mode - hide system UI
        enableFocusedMode();

        game = GameManager.getInstance();
        tutorialManager = TutorialManager.getInstance();

        // Initialize views
        tvSanity = findViewById(R.id.tvSanity);
        tvEnergy = findViewById(R.id.tvEnergy);
        tvMoney = findViewById(R.id.tvMoney);
        tvClock = findViewById(R.id.tvClock);
        tvGamesInfo = findViewById(R.id.tvGamesInfo);
        pbSanity = findViewById(R.id.pbSanity);
        pbEnergy = findViewById(R.id.pbEnergy);
        btnPlayGames = findViewById(R.id.btnPlayGames);
        btnWatchTV = findViewById(R.id.btnWatchTV);
        btnSleep = findViewById(R.id.btnSleep);
        btnShop = findViewById(R.id.btnShop);
        btnExercise = findViewById(R.id.btnExercise);
        btnMeditate = findViewById(R.id.btnMeditate);
        btnSocial = findViewById(R.id.btnSocial);
        btnHobby = findViewById(R.id.btnHobby);
        
        // Initialize tutorial overlay views
        tutorialOverlay = findViewById(R.id.tutorialOverlay);
        tvTutorialMessage = tutorialOverlay.findViewById(R.id.tvTutorialMessage);
        btnTutorialDismiss = tutorialOverlay.findViewById(R.id.btnTutorialDismiss);
        
        // Initialize tutorial overlay
        initializeTutorialOverlay();

        // Set button listeners
        btnPlayGames.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                // Calculate sanity gain based on gaming PC upgrade
                float sanityGain = game.hasGamingPC() ? 40.0f : 20.0f;
                performActivity(2.0f / 60f, sanityGain, 0, 0); // 2.0 minutes
            }
        });

        btnWatchTV.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performActivity(1.0f / 60f, 15.0f, 0, 0); // 1.0 minutes
            }
        });

        btnSleep.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                goToSleep();
            }
        });

        btnShop.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openShop();
            }
        });

        // Exercise button listener
        btnExercise.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performActivity(1.5f / 60f, 25.0f, 10.0f, 0); // 1.5 minutes
            }
        });

        // Meditation button listener
        btnMeditate.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performActivity(0.5f / 60f, 30.0f, 5.0f, 0); // 0.5 minutes
            }
        });

        // Social button listener
        btnSocial.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performActivity(2.0f / 60f, 35.0f, 0, -15); // 2.0 minutes
            }
        });

        // Hobby button listener
        btnHobby.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                performActivity(1.0f / 60f, 20.0f, 0, -10); // 1.0 minutes
            }
        });

        // Enable immersive mode
        enableFocusedMode();

        // Update UI
        updateUI();
        
        // TUTORIAL: Show HOME_ACTIONS tutorial if on Day 1 and at HOME_ACTIONS step
        if (tutorialManager.isTutorialActive() && tutorialManager.isAtHomeActionsStep()) {
            showTutorialOverlay();
        }
    }
    
    /**
     * Initialize tutorial overlay and set up dismiss button listener
     * The dismiss button completes the tutorial and hides the overlay
     */
    private void initializeTutorialOverlay() {
        btnTutorialDismiss.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                handleTutorialDismiss();
            }
        });
    }
    
    /**
     * Show the tutorial overlay with the current step's message
     */
    private void showTutorialOverlay() {
        if (!tutorialManager.isTutorialActive()) {
            return;
        }
        
        // Set the message for the current step
        tvTutorialMessage.setText(tutorialManager.getCurrentStepMessage());
        
        // Show the overlay
        tutorialOverlay.setVisibility(View.VISIBLE);
    }
    
    /**
     * Hide the tutorial overlay
     */
    private void hideTutorialOverlay() {
        tutorialOverlay.setVisibility(View.GONE);
    }
    
    /**
     * Handle tutorial dismiss button click
     * Completes the tutorial and marks it as DONE
     */
    private void handleTutorialDismiss() {
        hideTutorialOverlay();
        
        // Advance to DONE state - tutorial will never show again
        tutorialManager.advanceToNextStep(); // Moves from HOME_ACTIONS to DONE
    }

    // Perform activity with time cost, sanity gain, energy gain, and money cost
    private void performActivity(float costInHours, float sanityGain, float energyGain, int moneyCost) {
        float currentTime = game.getTimeOfDay();
        float newTime = currentTime + costInHours;

        // Check if player has enough money for paid activities
        if (moneyCost < 0 && game.getMoney() < Math.abs(moneyCost)) {
            android.widget.Toast.makeText(this, "Not enough money!", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }

        // Check if activity would exceed 2:00 AM (26.0f in 24-hour format)
        if (newTime >= 26.0f) {
            // Not enough time, force sleep
            goToSleep();
            return;
        }

        // Have enough time, perform activity
        game.setTimeOfDay((int) newTime);
        game.modifySanity(sanityGain);
        game.modifyEnergy(energyGain);
        game.setMoney(game.getMoney() + moneyCost);

        // Check if time reached 2:00 AM after activity
        if (game.getTimeOfDay() >= 26) {
            goToSleep();
        }

        updateUI();
    }

    // Open the shop dialog
    private void openShop() {
        ShopDialog shopDialog = new ShopDialog(this);
        shopDialog.show();
    }

    // Go to sleep and transition to work phase
    private void goToSleep() {
        int sleepHour = (int) game.getTimeOfDay();
        if (sleepHour >= 24) {
            sleepHour = sleepHour - 24;
        }

        game.sleepAt(sleepHour);
        game.advanceDay();
        
        // Auto-save game progress
        game.saveGame(this);

        // Transition to Work Phase
        Intent intent = new Intent(HomeActivity.this, WorkPhaseActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }

    // Format time for display (e.g., 17.0f to "5:00 PM", 25.5f to "1:30 AM")
    private String formatTime(float time) {
        int hour = (int) time;
        int minutes = (int) ((time - hour) * 60);

        String period;
        if (hour >= 12) {
            period = "PM";
        } else {
            period = "AM";
        }

        int displayHour = hour % 12;
        if (displayHour == 0) {
            displayHour = 12;
        }

        return String.format("%d:%02d %s", displayHour, minutes, period);
    }

    // Update UI with current game stats
    private void updateUI() {
        float sanity = game.getSanity();
        float energy = game.getEnergy();
        int money = game.getMoney();
        float time = game.getTimeOfDay();

        tvSanity.setText(String.format("Sanity: %.0f%%", sanity));
        tvEnergy.setText(String.format("Energy: %.0f%%", energy));
        tvMoney.setText(String.format("Money: $%d", money));
        tvClock.setText(formatTime(time));

        pbSanity.setProgress((int) sanity);
        pbEnergy.setProgress((int) energy);

        // Update games info text based on gaming PC upgrade
        float gamesSanityGain = game.hasGamingPC() ? 40.0f : 20.0f;
        tvGamesInfo.setText(String.format("Cost: 2.0 minutes | Sanity Gain: %.0f", gamesSanityGain));
    }

    /**
     * Enables focused mode by hiding system UI elements
     */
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
        if (hasFocus) {
            enableFocusedMode();
        }
    }
    
    @Override
    protected void onPause() {
        super.onPause();
        // Auto-save game state when activity is paused
        if (game != null) {
            game.saveGame(this);
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Ensure focused mode is active when resuming
        enableFocusedMode();
    }
}
