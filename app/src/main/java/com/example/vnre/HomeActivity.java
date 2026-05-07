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
    private TextView tvSanity, tvEnergy, tvMoney, tvClock, tvGamesInfo;
    private ProgressBar pbSanity, pbEnergy;
    private Button btnPlayGames, btnSleep, btnShop, btnSocial, btnHobby;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        // Enable focused mode - hide system UI
        enableFocusedMode();

        game = GameManager.getInstance();

        initializeViews();
        setupGameManagerListener();
        setupClickListeners();
        
        // Start atmospheric effects
        GlitchEffect.startRecurringGlitch(findViewById(R.id.statusPanel), 8000, 20000);
    }

    private void setupGameManagerListener() {
        game.addListener(new GameManager.OnStateChangedListener() {
            @Override
            public void onStatsChanged(float energy, float sanity, int money, float time) {
                runOnUiThread(() -> {
                    tvSanity.setText(String.format(java.util.Locale.getDefault(), "Sanity: %.0f%%", sanity));
                    tvEnergy.setText(String.format(java.util.Locale.getDefault(), "Energy: %.0f%%", energy));
                    tvMoney.setText(String.format(java.util.Locale.getDefault(), "Credits: $%d", money));
                    tvClock.setText(formatTime(time));

                    pbSanity.setProgress((int) sanity);
                    pbEnergy.setProgress((int) energy);
                    
                    // Update games info text based on gaming PC upgrade
                    float gamesSanityGain = game.hasGamingPC() ? 40.0f : 20.0f;
                    tvGamesInfo.setText(String.format(java.util.Locale.getDefault(), "Cost: 2.0 hours | Sanity Gain: %.0f", gamesSanityGain));
                });
            }

            @Override
            public void onDayAdvanced(int day) {}

            @Override
            public void onGameOver(String reason) {
                runOnUiThread(() -> {
                    Intent intent = new Intent(HomeActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                });
            }
        });
    }

    private void initializeViews() {
        tvSanity = findViewById(R.id.tvSanity);
        tvEnergy = findViewById(R.id.tvEnergy);
        tvMoney = findViewById(R.id.tvMoney);
        tvClock = findViewById(R.id.tvClock);
        tvGamesInfo = findViewById(R.id.tvGamesInfo);
        pbSanity = findViewById(R.id.pbSanity);
        pbEnergy = findViewById(R.id.pbEnergy);
        btnPlayGames = findViewById(R.id.btnPlayGames);
        btnSleep = findViewById(R.id.btnSleep);
        btnShop = findViewById(R.id.btnShop);
        btnSocial = findViewById(R.id.btnSocial);
        btnHobby = findViewById(R.id.btnHobby);
    }

    private void setupClickListeners() {
        btnPlayGames.setOnClickListener(v -> {
            float sanityGain = game.hasGamingPC() ? 40.0f : 20.0f;
            performActivity(2.0f, sanityGain, 0, 0); 
        });

        btnSleep.setOnClickListener(v -> goToSleep());
        btnShop.setOnClickListener(v -> openShop());

        btnSocial.setOnClickListener(v -> performActivity(2.0f, 35.0f, 0, -15));
        btnHobby.setOnClickListener(v -> performActivity(1.0f, 20.0f, 0, -10));
    }

    // Perform activity with time cost (hours), sanity gain, energy gain, and money cost
    private void performActivity(float costInHours, float sanityGain, float energyGain, int moneyCost) {
        float currentTime = game.getTimeOfDay();
        float newTime = currentTime + costInHours;

        if (moneyCost < 0 && game.getMoney() < Math.abs(moneyCost)) {
            android.widget.Toast.makeText(this, "INSUFFICIENT CREDITS", android.widget.Toast.LENGTH_SHORT).show();
            return;
        }

        if (newTime >= 26.0f) {
            goToSleep();
            return;
        }

        game.setTimeOfDay(newTime);
        game.modifySanity(sanityGain);
        game.modifyEnergy(energyGain);
        game.setMoney(game.getMoney() + moneyCost);
        
        // Visual feedback
        GlitchEffect.applyGlitch(findViewById(R.id.statusPanel));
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
