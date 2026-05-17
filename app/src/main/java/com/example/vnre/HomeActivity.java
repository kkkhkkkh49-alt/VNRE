package com.example.vnre;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.FrameLayout;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

public class HomeActivity extends AppCompatActivity {

    private GameManager game;
    private GameManager.OnStateChangedListener gameStateListener;
    private TutorialManager tutorialManager;
    private TextView tvDay, tvSanity, tvEnergy, tvMoney, tvClock, tvGamesInfo;
    private ProgressBar pbSanity, pbEnergy;
    private Button btnPlayGames, btnSleep, btnShop, btnSocial, btnHobby;
    private Button btnExercise, btnMeditate, btnWatchTV;
    private boolean homeTutorialShown;
    
    private Button btnPause;
    // Pause menu variables (same as WorkPhaseActivity)
    private View radialMenuOverlay;
    private boolean isRadialMenuShowing = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_home);

        GameManager.init(getApplicationContext());
        TutorialManager.init(getApplicationContext());

        enableFocusedMode();

        game = GameManager.getInstance();
        tutorialManager = TutorialManager.getInstance();

        if (game.isBurnoutDay()) {
            game.applyBurnoutPenalty();
            Toast.makeText(this, R.string.home_burnout_toast, Toast.LENGTH_LONG).show();
        }
        game.clearGameOverState();
        if (game.isHomePhaseHours() && game.getShiftEarnings() > 0) {
            game.depositShiftEarningsToBank();
        }

        initializeViews();
        setupGameManagerListener();
        setupClickListeners();
        updateUI();
        maybeShowHomeTutorial();
        showDepositToastIfNeeded();

        // Setup back press to toggle pause menu (same as WorkPhaseActivity)
        getOnBackPressedDispatcher().addCallback(this, new androidx.activity.OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isRadialMenuShowing) {
                    hideRadialMenu();
                } else {
                    showRadialMenu();
                }
            }
        });

        GlitchEffect.startRecurringGlitch(getStatusPanelForEffects(), 8000, 20000);
    }

    private void showDepositToastIfNeeded() {
        int deposited = game.getAndClearLastShiftDepositAmount();
        if (deposited > 0) {
            Toast.makeText(this, getString(R.string.home_shift_deposited, deposited), Toast.LENGTH_LONG).show();
        }
    }

    private void maybeShowHomeTutorial() {
        if (homeTutorialShown || tutorialManager == null) {
            return;
        }
        if (!tutorialManager.isAtHomeActionsStep()) {
            return;
        }
        homeTutorialShown = true;
        new AlertDialog.Builder(this)
                .setTitle(tutorialManager.getCurrentStepTitle(this))
                .setMessage(tutorialManager.getCurrentStepMessage(this))
                .setPositiveButton(android.R.string.ok, (d, w) -> { })
                .setCancelable(false)
                .show();
    }

    private void setupGameManagerListener() {
        gameStateListener = new GameManager.OnStateChangedListener() {
            @Override
            public void onStatsChanged(float energy, float sanity, int shiftEarnings, int bankBalance, float time) {
                runOnUiThread(() -> bindStats(energy, sanity, bankBalance, time));
            }

            @Override
            public void onDayAdvanced(int day) {
                runOnUiThread(() -> {
                    if (tvDay != null) {
                        tvDay.setText(getString(R.string.home_day_label, day));
                    }
                });
            }

            @Override
            public void onGameOver(String reason) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed()) return;
                    Intent intent = new Intent(HomeActivity.this, MainActivity.class);
                    intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
                    startActivity(intent);
                    finish();
                });
            }
        };
        game.addListener(gameStateListener);
    }

    private void initializeViews() {
        tvDay = findViewById(R.id.tvDay);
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
        btnExercise = findViewById(R.id.btnExercise);
        btnMeditate = findViewById(R.id.btnMeditate);
        btnWatchTV = findViewById(R.id.btnWatchTV);
        btnPause = findViewById(R.id.btnPause);
    }

    private void setupClickListeners() {
        setActivityClick(btnPlayGames, () -> {
            float sanityGain = game.hasGamingPC() ? 40.0f : 20.0f;
            performActivity(2.0f, sanityGain, 0, 0);
        });
        setActivityClick(btnSocial, () -> performActivity(2.0f, 35.0f, 0, -15));
        setActivityClick(btnHobby, () -> performActivity(1.0f, 20.0f, 0, -10));
        setActivityClick(btnExercise, () -> performActivity(1.5f, 25.0f, 10.0f, 0));
        setActivityClick(btnMeditate, () -> performActivity(0.5f, 30.0f, 5.0f, 0));
        setActivityClick(btnWatchTV, () -> performActivity(1.0f, 15.0f, 0, 0));
        setActivityClick(btnShop, this::openShop);
        setActivityClick(btnSleep, this::goToSleep);
        
        // Pause button click listener
        btnPause.setOnClickListener(v -> {
            if (isRadialMenuShowing) {
                hideRadialMenu();
            } else {
                showRadialMenu();
            }
        });
    }

    private void setActivityClick(Button button, Runnable action) {
        if (button == null) return;
        button.setOnClickListener(v -> action.run());
    }

    private void performActivity(float costInHours, float sanityGain, float energyGain, int moneyCost) {
        if (moneyCost < 0 && game.getBankBalance() < Math.abs(moneyCost)) {
            Toast.makeText(this, R.string.home_insufficient_bank, Toast.LENGTH_SHORT).show();
            return;
        }

        if (game.wouldPassMidnightAfterHours(costInHours)) {
            goToSleep();
            return;
        }

        game.advanceTimeByHours(costInHours);
        game.modifySanity(sanityGain);
        game.modifyEnergy(energyGain);
        if (moneyCost != 0) {
            game.modifyBankBalance(moneyCost);
        }

        GlitchEffect.applyGlitch(getStatusPanelForEffects());
    }

    private void openShop() {
        new ShopDialog(this).show();
    }

    private void goToSleep() {
        int sleepHour = (int) game.getTimeOfDay();
        if (sleepHour >= 24) {
            sleepHour = sleepHour - 24;
        }

        game.sleepAt(sleepHour);

        if (tutorialManager.isAtHomeActionsStep()) {
            tutorialManager.completeHomeTutorial();
            game.setTutorialCompleted(true);
        }

        game.advanceDay();
        game.saveGame(this);

        Intent intent = new Intent(HomeActivity.this, WorkPhaseActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
        startActivity(intent);
        finish();
    }

    private void bindStats(float energy, float sanity, int bankBalance, float time) {
        if (isFinishing() || isDestroyed() || tvSanity == null) return;

        tvSanity.setText(getString(R.string.home_sanity_label, sanity));
        tvEnergy.setText(getString(R.string.home_energy_label, energy));
        tvMoney.setText(getString(R.string.home_bank_label, bankBalance));
        tvClock.setText(formatTime(time));

        if (pbSanity != null) {
            pbSanity.setProgress((int) sanity);
        }
        if (pbEnergy != null) {
            pbEnergy.setProgress((int) energy);
        }

        if (tvGamesInfo != null) {
            float gamesSanityGain = game.hasGamingPC() ? 40.0f : 20.0f;
            tvGamesInfo.setText(getString(R.string.home_games_info, gamesSanityGain));
        }
    }

    private String formatTime(float time) {
        int hour = (int) time;
        int minutes = (int) ((time - hour) * 60);

        String period = hour >= 12 ? "PM" : "AM";
        int displayHour = hour % 12;
        if (displayHour == 0) {
            displayHour = 12;
        }

        return String.format(java.util.Locale.getDefault(), "%d:%02d %s", displayHour, minutes, period);
    }

    private void updateUI() {
        if (tvSanity == null) return;
        if (tvDay != null) {
            tvDay.setText(getString(R.string.home_day_label, game.getCurrentDay()));
        }
        bindStats(game.getEnergy(), game.getSanity(), game.getBankBalance(), game.getTimeOfDay());
    }

    private View getStatusPanelForEffects() {
        View panel = findViewById(R.id.statusCard);
        return panel;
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
        if (hasFocus) {
            enableFocusedMode();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (game != null) {
            game.saveGame(this);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableFocusedMode();
        updateUI();
    }

    private void showRadialMenu() {
        if (isRadialMenuShowing) return;
        isRadialMenuShowing = true;

        // Inflate pause menu layout (dialog_pause_menu.xml)
        View radialMenuOverlay = getLayoutInflater().inflate(R.layout.dialog_pause_menu, null);
        View dimBackground = radialMenuOverlay.findViewById(R.id.dimBackground);
        
        androidx.constraintlayout.widget.ConstraintLayout pauseContainer = radialMenuOverlay.findViewById(R.id.pauseContainer);
        
        Button btnResume = radialMenuOverlay.findViewById(R.id.btnResume);
        Button btnRestart = radialMenuOverlay.findViewById(R.id.btnRestart);
        Button btnSettings = radialMenuOverlay.findViewById(R.id.btnSettings);
        Button btnMainMenu = radialMenuOverlay.findViewById(R.id.btnMainMenu);
        
        // Add overlay to root view and ensure it's on top layer
        ViewGroup rootView = (ViewGroup) findViewById(android.R.id.content);
        android.widget.FrameLayout.LayoutParams params = new android.widget.FrameLayout.LayoutParams(
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                android.widget.FrameLayout.LayoutParams.MATCH_PARENT
        );
        rootView.addView(radialMenuOverlay, params);
        // Bring overlay to front to ensure top layer
        radialMenuOverlay.bringToFront();
        // Set elevation to ensure it's above all other views
        radialMenuOverlay.setElevation(Integer.MAX_VALUE);
        
        // Enforce focused mode when pause menu shows
        enableFocusedMode();
        
        // Setup entrance animations
        dimBackground.animate().alpha(1f).setDuration(400).start();
        
        pauseContainer.setVisibility(View.VISIBLE);
        pauseContainer.setAlpha(0f);
        pauseContainer.setTranslationX(240f);
        
        pauseContainer.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(400)
                .setInterpolator(new android.view.animation.DecelerateInterpolator())
                .start();
                
        // Sequentially animate icons
        animateIconEntrance(btnResume, 100);
        animateIconEntrance(btnRestart, 150);
        animateIconEntrance(btnSettings, 200);
        animateIconEntrance(btnMainMenu, 250);
        
        // Setup click listeners
        btnResume.setOnClickListener(v -> {
            hideRadialMenu();
        });
        
        btnRestart.setOnClickListener(v -> {
            hideRadialMenu();
            restartDay();
        });
        
        btnSettings.setOnClickListener(v -> {
            hideRadialMenu();
            showSettingsDialog();
        });
        
        btnMainMenu.setOnClickListener(v -> {
            hideRadialMenu();
            quitToMainMenu();
        });
        
        dimBackground.setOnClickListener(v -> {
            hideRadialMenu();
        });
        
        this.radialMenuOverlay = radialMenuOverlay;
    }
    
    private void hideRadialMenu() {
        if (!isRadialMenuShowing || radialMenuOverlay == null) return;
        isRadialMenuShowing = false;
        
        View dimBackground = radialMenuOverlay.findViewById(R.id.dimBackground);
        androidx.constraintlayout.widget.ConstraintLayout pauseContainer = radialMenuOverlay.findViewById(R.id.pauseContainer);
        
        Button btnResume = radialMenuOverlay.findViewById(R.id.btnResume);
        Button btnRestart = radialMenuOverlay.findViewById(R.id.btnRestart);
        Button btnSettings = radialMenuOverlay.findViewById(R.id.btnSettings);
        Button btnMainMenu = radialMenuOverlay.findViewById(R.id.btnMainMenu);
        
        dimBackground.animate().alpha(0f).setDuration(300).start();
        
        // Animate icons out sequentially (reverse order)
        animateIconExit(btnRestart, 0);
        animateIconExit(btnMainMenu, 0);
        animateIconExit(btnSettings, 0);
        animateIconExit(btnResume, 0);

        pauseContainer.animate()
                .alpha(0f)
                .translationX(240f)
                .setDuration(350)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .withEndAction(() -> {
                    removeOverlay(radialMenuOverlay);
                    radialMenuOverlay = null;
                    isRadialMenuShowing = false;
                })
                .start();
    }
    
    private void animateIconEntrance(View icon, long delay) {
        icon.setAlpha(0f);
        icon.setScaleX(0.5f);
        icon.setScaleY(0.5f);
        icon.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(300)
                .setStartDelay(delay)
                .setInterpolator(new android.view.animation.OvershootInterpolator(1.2f))
                .start();
    }
    
    private void animateIconExit(View icon, long delay) {
        icon.animate()
                .alpha(0f)
                .scaleX(0.5f)
                .scaleY(0.5f)
                .setDuration(200)
                .setStartDelay(delay)
                .setInterpolator(new android.view.animation.AccelerateInterpolator())
                .start();
    }
    
    private void removeOverlay(View overlayView) {
        if (overlayView != null && overlayView.getParent() != null) {
            ((android.view.ViewGroup) overlayView.getParent()).removeView(overlayView);
        }
    }
    
    private void restartDay() {
        // Reset game state for the day using GameManager
        game.resetDay();
        updateUI();
        Toast.makeText(this, "Day has been restarted.", Toast.LENGTH_SHORT).show();
    }
    
    private void quitToMainMenu() {
        android.content.Intent intent = new android.content.Intent(this, MainActivity.class);
        intent.setFlags(android.content.Intent.FLAG_ACTIVITY_CLEAR_TOP | android.content.Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
    }
    
    private void showSettingsDialog() {
        android.view.View dialogView = getLayoutInflater().inflate(R.layout.dialog_settings, null);
        
        // Get views
        android.widget.EditText etApiKey = dialogView.findViewById(R.id.etApiKey);
        android.widget.Spinner spinnerGraphicsQuality = dialogView.findViewById(R.id.spinnerGraphicsQuality);
        android.widget.Switch switchSpotlight = dialogView.findViewById(R.id.switchSpotlight);
        android.widget.TextView tvPerformanceStatus = dialogView.findViewById(R.id.tvPerformanceStatus);
        android.widget.Button btnSave = dialogView.findViewById(R.id.btnSave);
        android.widget.Button btnClose = dialogView.findViewById(R.id.btnClose);
        
        // Load current settings
        SettingsManager settings = SettingsManager.getInstance(this);
        etApiKey.setText(settings.getApiKey());
        
        // Setup graphics quality spinner
        String[] qualityOptions = {"Low", "Medium", "High"};
        android.widget.ArrayAdapter<String> adapter = new android.widget.ArrayAdapter<>(this, android.R.layout.simple_spinner_item, qualityOptions);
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
        android.app.Dialog settingsDialog = new android.app.Dialog(this, android.R.style.Theme_Black_NoTitleBar_Fullscreen);
        settingsDialog.setContentView(dialogView);
        settingsDialog.setCancelable(true);
        
        // Apply system UI flags immediately to prevent navigation bar flash
        if (settingsDialog.getWindow() != null) {
            android.view.View decorView = settingsDialog.getWindow().getDecorView();
            int uiOptions = android.view.View.SYSTEM_UI_FLAG_FULLSCREEN
                    | android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                    | android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | android.view.View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | android.view.View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | android.view.View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
            decorView.setSystemUiVisibility(uiOptions);
        }
        
        btnSave.setOnClickListener(v -> {
            settings.setApiKey(etApiKey.getText().toString());
            settings.setSpotlightEnabled(switchSpotlight.isChecked());
            switch (spinnerGraphicsQuality.getSelectedItemPosition()) {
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
            settingsDialog.dismiss();
            Toast.makeText(HomeActivity.this, "Settings saved", Toast.LENGTH_SHORT).show();
        });
        
        btnClose.setOnClickListener(v -> settingsDialog.dismiss());
        settingsDialog.show();
    }

    @Override
    protected void onDestroy() {
        View statusPanel = getStatusPanelForEffects();
        if (statusPanel != null) {
            GlitchEffect.stopRecurringGlitch(statusPanel);
        }
        if (game != null && gameStateListener != null) {
            game.removeListener(gameStateListener);
        }
        gameStateListener = null;
        game = null;
        tutorialManager = null;
        super.onDestroy();
    }
}