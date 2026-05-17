package com.example.vnre;

import android.app.AlertDialog;
import android.app.Dialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Color;
import android.graphics.Typeface;
import android.graphics.drawable.AnimationDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.FrameLayout;
import android.view.MotionEvent;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.widget.ProgressBar;
import androidx.activity.OnBackPressedCallback;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * WorkPhaseActivity - FNAF 3 inspired office interface.
 * Unified Monitor (Docs) and Maintenance (Emails) system.
 */
public class WorkPhaseActivity extends AppCompatActivity {

    private TextView tvSanity, tvMoney, tvClock, tvEnergy, tvDay;
    private Button btnViewDocument, btnViewEmail, btnCoffeeBreak, btnPause;
    private View documentSection, emailSection, statusBar;
    
    // Radial menu state
    private View radialMenuOverlay;
    private boolean isRadialMenuShowing = false;

    private ImageView ivDocumentMonitor, ivApplicantPhoto, ivEmailStatic;
    private TextView tvApplicantName, tvDate, tvIdNumber;
    private TextView btnApprove, btnReject, btnExitMonitor, btnExitMaintenance;
    private View documentContentOverlay, emailContentOverlay;
    private AnimationDrawable documentAnimation, documentReverseAnimation;
    private Handler animationHandler;
    private Runnable onAnimationEndRunnable;
    // Character model ImageView - cycles between model01-model04 on document decisions
    private ImageView ivCharacterModel;
    // Tracks current model index (0-3 for model01-model04)
    private int currentModelIndex = 0;
    // Idle state text for document monitor
    private TextView tvNoProfilesText;
    // TV Static Noise View (same implementation as main menu)
    private TvStaticNoiseView tvStaticTransition;
    // Handler for managing profile arrival delays
    private final Handler profileHandler = new Handler(Looper.getMainLooper());
    // Flag to track if a profile is currently active
    private boolean isProfileActive = false;
    // Random for generating delay between profiles (3-7 seconds)
    private final Random profileRandom = new Random();

    private TextView tvAiCharges;
    private AnimationDrawable emailAnimation, emailReverseAnimation;

    // Email View Views (inside maintenance panel)
    private View maintenanceMainView, emailListView, emailView;
    private LinearLayout emailListContainer;
    private TextView btnBackToMain, btnOpenInbox, tvInboxCount, tvInboxStatusList;
    private TextView tvEmailSubject, tvEmailSender, tvEmailBody, tvEmailAttachment, tvEmailUrgency, tvEmailWarning;
    private TextView btnCheckAttachment, btnAiReply, btnManualReply, btnBackToMaintenance;
    private Email currentViewingEmail;

    private TutorialOverlayManager tutorialOverlayManager;

    private GameManager gameManager;
    private Document currentDocument;
    private TutorialManager tutorialManager;
    private List<Email> emailQueue;
    private Random random;

    private int documentsProcessed = 0;
    private int emailsProcessed = 0;
    private int mistakesMade = 0;
    private int documentsCorrectVerify = 0;
    private int documentsCorrectReject = 0;
    private int moneyAtShiftStart;
    private int dailyDocumentQuota;
    private int dailyEmailQuota;

    /** Single looper handler so stopWorkDayTimer can reliably cancel scheduled ticks. */
    private final Handler workDayHandler = new Handler(Looper.getMainLooper());
    /** When false, the current tick exits early and no further postDelayed is scheduled (e.g. pause). */
    private final AtomicBoolean workDayTimerActive = new AtomicBoolean(false);
    /** Elapsed-realtime deadline for the next tick; preserved across pause so resume does not reset the clock. */
    private long workDayNextTickElapsedRealtime = 0L;

    // Separate independent timers: time advancement and energy drain now run on their own schedules
    private final AtomicBoolean timeTimerActive = new AtomicBoolean(false);
    private final AtomicBoolean energyTimerActive = new AtomicBoolean(false);
    private long timeNextTickElapsedRealtime = 0L;
    private long energyNextTickElapsedRealtime = 0L;
    private Runnable timeRunnable;
    private Runnable energyRunnable;
    
    // Coffee animation views and variables
    private LinearLayout coffeeAnimationContainer;
    private TextView tvCoffeeEmoji;
    private TextView tvCoffeeLoading;
    private ProgressBar pbCoffeeLoading;
    private int coffeeProgress = 0;
    private Handler coffeeAnimationHandler;
    private Runnable workDayRunnable;

    // Coffee break energy boost - LIMITED TO 5 USES PER SHIFT
    private boolean isOnCoffeeBreak = false;
    private float energyBoostMultiplier = 1.0f; // 1.0 = normal, 2.0 = doubled recovery
    private int coffeeUsesRemaining = 5; // Maximum 5 coffee breaks per shift

    /**
     * Work shift clock advances in whole in-game hours (9:00 AM → 5:00 PM), one tick per
     * {WORK_DAY_HOUR_TICK_MS} of real time.
     * Fixed at 20 seconds per tick for consistent 1% energy drain every 20 seconds.
     */
    // Separate timers: time increases independently, energy decreases on its own 4-second interval
    private static final long TIME_ADVANCE_TICK_MS = 30_000L;    // Time advances every 30 seconds (1 in-game hour) - updated request
    private static final long ENERGY_DRAIN_TICK_MS = 4_000L;   // Energy decreases every 4 seconds

    /** Size of {@link #buildSpotlightTutorialOverlay()} (step indices {@code 0} … {@code 6}). */
    private static final int SPOTLIGHT_TUTORIAL_TOTAL_STEPS = 7;
    private static final float IN_GAME_HOUR_ADVANCE = 1f;
    /**
     * Energy lost per tick (20 seconds). Fixed at 1% for predictable energy drain.
     * During coffee break (energyBoostMultiplier = 2.0f), energy drain is halved to 0.5%.
     */
    private static final float ENERGY_DRAIN_PER_IN_GAME_HOUR = 1f;
    /** Sanity tick when energy is low, scaled to one in-game hour. */
    private static final float SANITY_DRAIN_LOW_ENERGY_PER_HOUR = 1.5f;

    private Vibrator vibrator;

    // New tutorial flow state
    private TutorialFlow currentTutorialFlow = TutorialFlow.WELCOME;
    private View tutorialGatedView; // The view the player is allowed to click during tutorial
    private boolean tutorialActionGatingEnabled = false;

    /** Prevents double finish-day (timer / resume) and duplicate dialogs. */
    private boolean shiftEndHandled = false;
    private boolean gameOverOverlayShown = false;

    private View shiftEndRoot;
    private TextView tvShiftEndIntro;
    private View shiftEndSuccessContent;
    private View shiftFailContent;
    private TextView tvYouDied;
    private TextView tvClickRestart;
    private LinearLayout shiftEndPanelInner;
    private TextView tvShiftReportTitle;
    private TextView tvShiftResultSanity;
    private TextView tvShiftResultEnergy;
    private TextView tvShiftResultMoney;
    private TextView tvShiftResultEmails;
    private TextView tvShiftResultVerifyOk;
    private TextView tvShiftResultRejectOk;
    private Button btnShiftEndHome;

    private final Handler mainHandler = new Handler(Looper.getMainLooper());
    /** Fallback if staggered shift-end animations fail — still reach home phase. */
    private static final long SHIFT_END_AUTO_HOME_MS = 14_000L;
    private Runnable shiftEndAutoHomeRunnable;
    private GameManager.OnStateChangedListener gameStateListener;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_work_phase);

        // Enable focused mode - hide system UI
        enableFocusedMode();

        GameManager.init(this);
        TutorialManager.init(this);
        gameManager = GameManager.getInstance();
        moneyAtShiftStart = gameManager.getShiftEarnings();
        tutorialManager = TutorialManager.getInstance();
        random = new Random();
        emailQueue = gameManager.getEmailQueue();
        if (emailQueue.isEmpty()) {
            generateInitialEmails();
        }

        dailyDocumentQuota = 2 + (gameManager.getCurrentDay() / 2); // Reduced for 5 minute gameplay
        dailyEmailQuota = 1 + (gameManager.getCurrentDay() / 3); // Reduced for 5 minute gameplay

        initializeViews();
        initializeHaptics();
        setupClickListeners();
        initializeAnimations();

        // Setup back press: hardware back matches pause (save on open); second press closes pause
        getOnBackPressedDispatcher().addCallback(this, new OnBackPressedCallback(true) {
            @Override
            public void handleOnBackPressed() {
                if (isRadialMenuShowing) {
                    hideRadialMenu();
                    if (shouldResumeWorkDayTimerAfterClosingPause()) {
                        startWorkDayTimer();
                    }
                } else {
                    showRadialMenu();
                }
            }
        });

        hideSystemBars();
        setupGameManagerListener();
        loadNextDocument();
        updateStatusBar();
        updateAiChargesDisplay();
        
        // Start the Papers, Please style flow with initial delay (2 seconds after shift starts)
        profileHandler.postDelayed(this::startProfileArrivalSequence, 2000);

        System.out.println("=== CREATING WORK PHASE ===");
        System.out.println("Tutorial active: " + tutorialManager.isTutorialActive());
        System.out.println("Tutorial completed before: " + gameManager.isTutorialCompleted());
        System.out.println("Current day: " + gameManager.getCurrentDay());
        
        // ENSURE MAIN HUD BUTTONS ARE ALWAYS VISIBLE (top layer requirement)
        btnViewDocument.setVisibility(View.VISIBLE);
        btnViewEmail.setVisibility(View.VISIBLE);
        btnCoffeeBreak.setVisibility(View.VISIBLE);
        statusBar.setVisibility(View.VISIBLE);
        
        // FORCE HUD BUTTONS TO FRONT - CRITICAL FOR Z-ORDER
        btnViewEmail.bringToFront();
        btnViewDocument.bringToFront();
        btnCoffeeBreak.bringToFront();

        // REFRESH VIEW LAYER TO APPLY Z-ORDER CHANGES
        btnViewEmail.invalidate();
        btnViewDocument.invalidate();
        btnCoffeeBreak.invalidate();

        if (SettingsManager.getInstance(this).isNeverShowTutorialAgain()) {
            System.out.println("Tutorial permanently skipped - starting timer");
            startWorkDayTimer();
        } else if (tutorialManager.isTutorialActive()) {
            System.out.println("Tutorial is active - checking for saved state");
            // Priority 1: Check for resume data first (flow + step saved together in DB)
            // IMPORTANT: Resume takes priority over flow state - don't clear data yet!
            TutorialManager.TutorialResumeData resumeData = TutorialManager.getSavedTutorialForResume();
            if (resumeData != null) {
                System.out.println("Found saved resume data: flow=" + resumeData.flow + ", step=" + resumeData.stepIndex + " - restoring");
                currentTutorialFlow = resumeData.flow;
                // Restore from the exact step - onPause will re-save if user pauses again
                restoreTutorialOverlay();
                // Do NOT clear resume data immediately - let onPause handle it naturally
                return; // Don't check for flow state if resuming
            }

            // Priority 2: Check old single-flow state as fallback (legacy) - only if not resuming
            TutorialFlow savedFlow = TutorialManager.getSavedTutorialFlowState();
            if (savedFlow != null) {
                System.out.println("Found saved tutorial flow: " + savedFlow + " - restoring");
                // Restore the saved tutorial state instead of starting fresh
                currentTutorialFlow = savedFlow;
                restoreTutorialOverlay();
                return;
            } else if (gameManager.isTutorialCompleted()) {
                // Tutorial completed before, ask if they want to skip
                showSkipTutorialConfirmationDialog();
            } else if (isWorkPhaseGuidedTutorialFinished()) {
                System.out.println("Work-phase guided tutorial finished — resuming work timer");
                startWorkDayTimer();
            } else {
                // First time playing tutorial
                System.out.println("No saved tutorial flow - starting fresh tutorial");
                startSpotlightTutorial();
            }
        } else {
            System.out.println("Tutorial not active - starting timer");
            startWorkDayTimer();
        }
    }

    private void setupGameManagerListener() {
        gameStateListener = new GameManager.OnStateChangedListener() {
            @Override
            public void onStatsChanged(float energy, float sanity, int shiftEarnings, int bankBalance, float time) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || tvEnergy == null) return;
                    tvEnergy.setText(String.format(java.util.Locale.getDefault(), "ENERGY: %.0f%%", energy));
                    tvSanity.setText(String.format(java.util.Locale.getDefault(), "SANITY: %.0f%%", sanity));
                    tvMoney.setText(String.format(java.util.Locale.getDefault(), "$%d", shiftEarnings));
                    tvClock.setText(formatTime(time));

                    if (energy < 25) tvEnergy.setTextColor(getColor(R.color.terminal_error));
                    else tvEnergy.setTextColor(Color.WHITE);

                    if (sanity < 25) {
                        tvSanity.setTextColor(getColor(R.color.terminal_error));
                        if (random.nextFloat() < 0.2f) {
                            GlitchEffect.applyGlitch(findViewById(R.id.rootLayout));
                        }
                    } else {
                        tvSanity.setTextColor(getColor(R.color.terminal_secondary));
                    }
                });
            }

            @Override
            public void onDayAdvanced(int day) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || tvDay == null) return;
                    tvDay.setText("DAY " + day);
                });
            }

            @Override
            public void onGameOver(String reason) {
                runOnUiThread(() -> {
                    if (isFinishing() || isDestroyed() || shiftEndHandled) return;
                    stopAndResetWorkDayTimer();
                    handleGameOver();
                });
            }
        };
        gameManager.addListener(gameStateListener);
    }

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

        return String.format(java.util.Locale.getDefault(), "%d:%02d %s", displayHour, minutes, period);
    }

    private void initializeViews() {
        tvSanity = findViewById(R.id.tvSanity);
        tvMoney = findViewById(R.id.tvMoney);
        tvClock = findViewById(R.id.tvClock);
        tvEnergy = findViewById(R.id.tvEnergy);
        tvDay = findViewById(R.id.tvDay);
        btnViewDocument = findViewById(R.id.btnViewDocument);
        btnViewEmail = findViewById(R.id.btnViewEmail);
        btnCoffeeBreak = findViewById(R.id.btnCoffeeBreak);
        btnPause = findViewById(R.id.btnPause);
        documentSection = findViewById(R.id.documentSection);
        emailSection = findViewById(R.id.emailSection);
        statusBar = findViewById(R.id.statusBar);
        ivDocumentMonitor = findViewById(R.id.ivDocumentMonitor);
        ivApplicantPhoto = findViewById(R.id.ivApplicantPhoto);
        ivEmailStatic = findViewById(R.id.ivEmailStatic);
        tvApplicantName = findViewById(R.id.tvApplicantName);
        tvDate = findViewById(R.id.tvDate);
        tvIdNumber = findViewById(R.id.tvIdNumber);
        btnApprove = findViewById(R.id.btnApprove);
        btnReject = findViewById(R.id.btnReject);
        btnExitMonitor = findViewById(R.id.btnExitMonitor);
        btnExitMaintenance = findViewById(R.id.btnExitMaintenance);
        documentContentOverlay = findViewById(R.id.documentContentOverlay);
        emailContentOverlay = findViewById(R.id.emailContentOverlay);
        animationHandler = new Handler();
        tvAiCharges = findViewById(R.id.tvAiCharges);
        // Initialize character model ImageView
        ivCharacterModel = findViewById(R.id.ivCharacterModel);
        // Initialize idle state text for document monitor
        tvNoProfilesText = findViewById(R.id.tvNoProfilesText);
        // Initialize TV Static Transition view (same as main menu implementation)
        tvStaticTransition = findViewById(R.id.tvStaticTransition);
        
        // Hide model initially (per new Papers, Please style flow)
        ivCharacterModel.setVisibility(View.GONE);
        
        // Set initial profile to hide it initially (will be shown when profile becomes active)
        ivApplicantPhoto.setVisibility(View.GONE);
        // Hide approve/reject buttons initially
        btnApprove.setVisibility(View.GONE);
        btnReject.setVisibility(View.GONE);

        // Email View initialization (inside maintenance panel)
        maintenanceMainView = findViewById(R.id.maintenanceMainView);
        emailListView = findViewById(R.id.emailListView);
        emailView = findViewById(R.id.emailView);
        emailListContainer = findViewById(R.id.emailListContainer);
        btnBackToMain = findViewById(R.id.btnBackToMain);
        btnOpenInbox = findViewById(R.id.btnOpenInbox);
        tvInboxCount = findViewById(R.id.tvInboxCount);
        tvInboxStatusList = findViewById(R.id.tvInboxStatusList);
        tvEmailSubject = findViewById(R.id.tvEmailSubject);
        tvEmailSender = findViewById(R.id.tvEmailSender);
        tvEmailBody = findViewById(R.id.tvEmailBody);
        tvEmailAttachment = findViewById(R.id.tvEmailAttachment);
        tvEmailUrgency = findViewById(R.id.tvEmailUrgency);
        tvEmailWarning = findViewById(R.id.tvEmailWarning);
        btnCheckAttachment = findViewById(R.id.btnCheckAttachment);
        btnAiReply = findViewById(R.id.btnAiReply);
        btnManualReply = findViewById(R.id.btnManualReply);
        btnBackToMaintenance = findViewById(R.id.btnBackToMaintenance);

        // Initialize coffee animation views
        coffeeAnimationContainer = findViewById(R.id.coffeeAnimationContainer);
        tvCoffeeEmoji = findViewById(R.id.tvCoffeeEmoji);
        tvCoffeeLoading = findViewById(R.id.tvCoffeeLoading);
        pbCoffeeLoading = findViewById(R.id.pbCoffeeLoading);
        // Initialize small coffee usage counter TextView
        TextView tvCoffeeUses = findViewById(R.id.tvCoffeeUses);
        
        // Initialize coffee button with starting usage count (5) - update small top-left text
        tvCoffeeUses.setText(String.valueOf(coffeeUsesRemaining));
        btnCoffeeBreak.setOnClickListener(v -> launchCoffeeBreak());
        btnPause.setOnClickListener(v -> toggleRadialMenu());

        shiftEndRoot = findViewById(R.id.shiftEndRoot);
        tvShiftEndIntro = findViewById(R.id.tvShiftEndIntro);
        shiftEndSuccessContent = findViewById(R.id.shiftEndSuccessContent);
        shiftFailContent = findViewById(R.id.shiftFailContent);
        tvYouDied = findViewById(R.id.tvYouDied);
        tvClickRestart = findViewById(R.id.tvClickRestart);
        shiftEndPanelInner = findViewById(R.id.shiftEndPanelInner);
        tvShiftReportTitle = findViewById(R.id.tvShiftReportTitle);
        tvShiftResultSanity = findViewById(R.id.tvShiftResultSanity);
        tvShiftResultEnergy = findViewById(R.id.tvShiftResultEnergy);
        tvShiftResultMoney = findViewById(R.id.tvShiftResultMoney);
        tvShiftResultEmails = findViewById(R.id.tvShiftResultEmails);
        tvShiftResultVerifyOk = findViewById(R.id.tvShiftResultVerifyOk);
        tvShiftResultRejectOk = findViewById(R.id.tvShiftResultRejectOk);
        btnShiftEndHome = findViewById(R.id.btnShiftEndHome);
        if (btnShiftEndHome != null) {
            btnShiftEndHome.setOnClickListener(v -> navigateHomeAfterShift());
        }
    }

    private void setupClickListeners() {
        btnViewDocument.setOnClickListener(v -> {
            if (isAllowedClick(btnViewDocument)) {
                if (currentTutorialFlow == TutorialFlow.DOCUMENT_MONITOR_INTRO) {
                    handleDocumentMonitorClicked();
                } else {
                    openDocumentMonitor();
                }
            }
        });
        btnViewEmail.setOnClickListener(v -> {
            if (isAllowedClick(btnViewEmail)) {
                if (currentTutorialFlow == TutorialFlow.EMAIL_MONITOR_INTRO) {
                    if (tutorialOverlayManager != null) {
                        tutorialOverlayManager.onActionPerformed(TutorialAction.EMAIL_MONITOR_OPENED);
                    }
                    handleEmailMonitorClicked();
                } else {
                    openMaintenanceMonitor();
                }
            }
        });
        btnApprove.setOnClickListener(v -> {
            if (isAllowedClick(btnApprove)) {
                if (currentTutorialFlow == TutorialFlow.DOCUMENT_DECISION_MADE) {
                    if (tutorialOverlayManager != null) {
                        tutorialOverlayManager.advance();
                    }
                }
                processDocumentDecision(true);
            }
        });
        btnReject.setOnClickListener(v -> {
            if (isAllowedClick(btnReject)) {
                if (currentTutorialFlow == TutorialFlow.DOCUMENT_DECISION_MADE) {
                    if (tutorialOverlayManager != null) {
                        tutorialOverlayManager.advance();
                    }
                }
                processDocumentDecision(false);
            }
        });
        btnExitMonitor.setOnClickListener(v -> {
            if (isAllowedClick(btnExitMonitor)) {
                if (currentTutorialFlow == TutorialFlow.DOCUMENT_EXIT) {
                    closeDocumentMonitor();
                    if (tutorialOverlayManager != null) {
                        tutorialOverlayManager.onActionPerformed(TutorialAction.AUTO_ADVANCE);
                    }
                } else {
                    closeDocumentMonitor();
                }
            }
        });
        btnExitMaintenance.setOnClickListener(v -> {
            if (isAllowedClick(btnExitMaintenance)) {
                if (currentTutorialFlow == TutorialFlow.TUTORIAL_COMPLETE
                        && !isWorkPhaseGuidedTutorialFinished()) {
                    closeMaintenanceMonitor();
                    postShowWorkPhaseEndTutorialSequence();
                } else {
                    closeMaintenanceMonitor();
                }
            }
        });

        // Email View listeners (inside maintenance panel)
        btnCheckAttachment.setOnClickListener(v -> {
            if (isAllowedClick(btnCheckAttachment)) checkAttachment();
        });
        btnAiReply.setOnClickListener(v -> {
            if (isAllowedClick(btnAiReply)) handleAiReply();
        });
        btnManualReply.setOnClickListener(v -> {
            if (isAllowedClick(btnManualReply)) {
                if (currentTutorialFlow == TutorialFlow.EMAIL_MANUAL_SELECTED
                        && !TutorialManager.isEmailGameTutorialComplete()
                        && !SettingsManager.getInstance(this).isNeverShowTutorialAgain()) {
                    TutorialManager.saveTutorialFlowState(TutorialFlow.EMAIL_GAME_TUTORIAL);
                }
                handleManualReply();
            }
        });
        btnBackToMaintenance.setOnClickListener(v -> {
            if (isAllowedClick(btnBackToMaintenance)) {
                closeEmailView();
            }
        });
        btnBackToMain.setOnClickListener(v -> {
            if (isAllowedClick(btnBackToMain)) {
                showMainMaintenanceView();
            }
        });
        btnOpenInbox.setOnClickListener(v -> {
            if (isAllowedClick(btnOpenInbox)) {
                if (currentTutorialFlow == TutorialFlow.EMAIL_MONITOR_OPEN) {
                    if (tutorialOverlayManager != null) {
                        tutorialOverlayManager.advance();
                    }
                    handleOpenInboxClicked();
                } else {
                    showEmailList();
                }
            }
        });
    }

    private void openMaintenanceMonitor() {
        // Hide all UI buttons
        btnViewDocument.setVisibility(View.GONE);
        btnViewEmail.setVisibility(View.GONE);
        btnCoffeeBreak.setVisibility(View.GONE);
        statusBar.setVisibility(View.GONE);
        
        // Show maintenance section
        emailSection.setVisibility(View.VISIBLE);
        
        // Hide content initially during animation
        emailContentOverlay.setVisibility(View.GONE);
        
        // Set and play static animation (tile010-tile008)
        ivEmailStatic.setImageDrawable(emailAnimation);
        if (emailAnimation != null) {
            emailAnimation.stop();
            emailAnimation.start();
        }
        
        // Show content after a short delay (e.g., 600ms)
        animationHandler.postDelayed(() -> {
            emailContentOverlay.setVisibility(View.VISIBLE);
            // Show main maintenance view and update inbox count
            showMainMaintenanceView();
        }, 600);
    }

    private void openDocumentMonitor() {
        // Hide all UI buttons
        btnViewDocument.setVisibility(View.GONE);
        btnViewEmail.setVisibility(View.GONE);
        btnCoffeeBreak.setVisibility(View.GONE);
        statusBar.setVisibility(View.GONE);
        
        // Show document section
        documentSection.setVisibility(View.VISIBLE);
        
        // Hide content initially during animation
        documentContentOverlay.setVisibility(View.GONE);
        
        // Play forward animation (m01-m11)
        ivDocumentMonitor.setImageDrawable(documentAnimation);
        documentAnimation.stop();
        documentAnimation.start();
        
        // Show content after animation completes (11 frames * 50ms = 550ms)
        animationHandler.postDelayed(() -> {
            documentContentOverlay.setVisibility(View.VISIBLE);
        }, 600);
    }

    private void closeMaintenanceMonitor() {
        // Hide content immediately
        emailContentOverlay.setVisibility(View.GONE);
        
        // Play reverse animation (tile000-tile010)
        ivEmailStatic.setImageDrawable(emailReverseAnimation);
        if (emailReverseAnimation != null) {
            emailReverseAnimation.stop();
            emailReverseAnimation.start();
        }
        
        // After animation completes (11 frames * 80ms = 880ms), hide monitor and show buttons
        animationHandler.postDelayed(() -> {
            emailSection.setVisibility(View.GONE);
            if (emailReverseAnimation != null) emailReverseAnimation.stop();
            btnViewDocument.setVisibility(View.VISIBLE);
            btnViewEmail.setVisibility(View.VISIBLE);
            btnCoffeeBreak.setVisibility(View.VISIBLE);
            statusBar.setVisibility(View.VISIBLE);
        }, 900);
    }

    private void closeDocumentMonitor() {
        // Hide content immediately (including EXIT button)
        documentContentOverlay.setVisibility(View.GONE);
        
        // Play reverse animation (m11-m01)
        ivDocumentMonitor.setImageDrawable(documentReverseAnimation);
        documentReverseAnimation.stop();
        documentReverseAnimation.start();
        
        // After 0.5s delay + animation time, hide everything and show buttons
        animationHandler.postDelayed(() -> {
            documentSection.setVisibility(View.GONE);
            documentReverseAnimation.stop();
            btnViewDocument.setVisibility(View.VISIBLE);
            btnViewEmail.setVisibility(View.VISIBLE);
            btnCoffeeBreak.setVisibility(View.VISIBLE);
            statusBar.setVisibility(View.VISIBLE);
        }, 1100); // 500ms delay + ~600ms animation
    }

    private void initializeAnimations() {
        // Forward animation (m01 to m11)
        documentAnimation = new AnimationDrawable();
        documentAnimation.setOneShot(true);
        int[] docFrames = {R.drawable.m01, R.drawable.m02, R.drawable.m03, R.drawable.m04, R.drawable.m05, R.drawable.m06, R.drawable.m07, R.drawable.m08, R.drawable.m09, R.drawable.m10, R.drawable.m11};
        for (int f : docFrames) documentAnimation.addFrame(getResources().getDrawable(f), 50);
        
        // Reverse animation (m11 to m01)
        documentReverseAnimation = new AnimationDrawable();
        documentReverseAnimation.setOneShot(true);
        int[] reverseFrames = {R.drawable.m11, R.drawable.m10, R.drawable.m09, R.drawable.m08, R.drawable.m07, R.drawable.m06, R.drawable.m05, R.drawable.m04, R.drawable.m03, R.drawable.m02, R.drawable.m01};
        for (int f : reverseFrames) documentReverseAnimation.addFrame(getResources().getDrawable(f), 50);

        emailAnimation = new AnimationDrawable();
        emailAnimation.setOneShot(true); // Play once
        int[] emailFrames = {R.drawable.tile010, R.drawable.tile009, R.drawable.tile008, R.drawable.tile007, R.drawable.tile006, R.drawable.tile005, R.drawable.tile004, R.drawable.tile003, R.drawable.tile002, R.drawable.tile001, R.drawable.tile000};
        for (int f : emailFrames) emailAnimation.addFrame(getResources().getDrawable(f), 80);
        ivEmailStatic.setImageDrawable(emailAnimation);
        
        // Reverse animation (tile000 to tile010)
        emailReverseAnimation = new AnimationDrawable();
        emailReverseAnimation.setOneShot(true);
        int[] emailReverseFrames = {R.drawable.tile000, R.drawable.tile001, R.drawable.tile002, R.drawable.tile003, R.drawable.tile004, R.drawable.tile005, R.drawable.tile006, R.drawable.tile007, R.drawable.tile008, R.drawable.tile009, R.drawable.tile010};
        for (int f : emailReverseFrames) emailReverseAnimation.addFrame(getResources().getDrawable(f), 80);
    }

    private void togglePanel(View targetPanel) {
        boolean wasVisible = targetPanel.getVisibility() == View.VISIBLE;
        
        // Close everything first
        documentSection.setVisibility(View.GONE);
        emailSection.setVisibility(View.GONE);
        if (documentAnimation != null) documentAnimation.stop();
        if (documentReverseAnimation != null) documentReverseAnimation.stop();
        if (emailAnimation != null) emailAnimation.stop();
        
        // Clear any pending animation callbacks
        animationHandler.removeCallbacksAndMessages(null);

        if (!wasVisible) {
            targetPanel.setVisibility(View.VISIBLE);
            
            // Handle specific logic for email section
            if (targetPanel == emailSection) {
                // Hide triggers
                btnViewDocument.setVisibility(View.GONE);
                btnViewEmail.setVisibility(View.GONE);
                btnCoffeeBreak.setVisibility(View.GONE);
                
                // Start static animation
                if (emailAnimation != null) emailAnimation.start();
            }
        } else {
            // If closing, show triggers again
            btnViewDocument.setVisibility(View.VISIBLE);
            btnViewEmail.setVisibility(View.VISIBLE);
            btnCoffeeBreak.setVisibility(View.VISIBLE);
        }
    }

    private void processDocumentDecision(boolean isApproved) {
        saveTutorialFlowIfActive();  // Save tutorial state before decision processing
        if (currentDocument == null) return;
        boolean isCorrect = (isApproved == currentDocument.isValid());
        documentsProcessed++;
        if (isCorrect) {
            gameManager.modifyShiftEarnings(10);
            if (isApproved) {
                documentsCorrectVerify++;
            } else {
                documentsCorrectReject++;
            }
        } else {
            gameManager.modifyShiftEarnings(-5);
            gameManager.modifySanity(-10);
            mistakesMade++;
        }
        triggerHaptics();
        updateStatusBar();

        // Notify tutorial systems that a document was processed
        if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            tutorialOverlayManager.onActionPerformed(TutorialAction.DOCUMENT_PROCESSED);
        }
        if (tutorialManager.isWaitingForAction(TutorialAction.DOCUMENT_PROCESSED)) {
            tutorialManager.advanceToNextStep();
        }

        if (gameManager.isGameOver()) {
            handleGameOver();
        } else {
            // Return to idle state first
            setIdleState();
            // Generate random delay between 3-7 seconds before next profile arrives
            long randomDelay = 3000 + profileRandom.nextInt(4000); // 3000-7000ms
            profileHandler.postDelayed(this::startProfileArrivalSequence, randomDelay);
        }
    }

    private void loadNextDocument() {
        currentDocument = DocumentGenerator.generateNextDocument(gameManager.getCurrentDay());
        tvApplicantName.setText("NAME: " + currentDocument.getApplicantName());
        tvDate.setText("DATE: " + currentDocument.getDate());
        tvIdNumber.setText("ID: " + currentDocument.getIdNumber());
    }

    /**
     * Sets the document monitor to idle state:
     * - Shows "No profiles to check" text
     * - Hides applicant photo, profile info, and approve/reject buttons
     * - Hides character model
     */
    private void setIdleState() {
        isProfileActive = false;
        // Show idle text
        tvNoProfilesText.setVisibility(View.VISIBLE);
        // Hide profile content
        ivApplicantPhoto.setVisibility(View.GONE);
        tvApplicantName.setVisibility(View.GONE);
        tvDate.setVisibility(View.GONE);
        tvIdNumber.setVisibility(View.GONE);
        // Hide approve/reject buttons
        btnApprove.setVisibility(View.GONE);
        btnReject.setVisibility(View.GONE);
        // Hide character model
        ivCharacterModel.setVisibility(View.GONE);
    }

    /**
     * TV static burst implementation - EXACT same logic as MainActivity's playMainMenuStaticSequence
     * Plays the native TvStaticNoiseView effect over the CCTV feed, just like main menu
     */
    private void playWorkPhaseStaticSequence(Runnable onComplete) {
        if (tvStaticTransition == null) {
            if (onComplete != null) onComplete.run();
            return;
        }
        // Cancel any ongoing animations to prevent conflicts
        tvStaticTransition.animate().cancel();
        tvStaticTransition.stopNoise();

        // Prepare static view
        tvStaticTransition.setVisibility(View.VISIBLE);
        tvStaticTransition.setAlpha(0f);
        tvStaticTransition.bringToFront();
        tvStaticTransition.startNoise();

        // Fade static in quickly (130ms)
        tvStaticTransition.animate()
                .alpha(1f)
                .setDuration(130)
                .setInterpolator(new DecelerateInterpolator())
                .withEndAction(() -> {
                    // Fade static out (400ms)
                    tvStaticTransition.animate()
                            .alpha(0f)
                            .setDuration(400)
                            .setInterpolator(new DecelerateInterpolator())
                            .withEndAction(() -> {
                                tvStaticTransition.stopNoise();
                                tvStaticTransition.setVisibility(View.GONE);
                                if (onComplete != null) onComplete.run();
                            })
                            .start();
                })
                .start();
    }

    /**
     * Starts the sequence for a new profile arrival:
     * 1. Ensures we're in idle state first
     * 2. Plays CCTV static/glitch animation using the main menu's TvStaticNoiseView
     * 3. When static completes, activates profile state
     * 4. Loads next document and shows model + profile info
     */
    private void startProfileArrivalSequence() {
        if (isFinishing() || isDestroyed() || gameManager.isGameOver() || gameManager.getTimeOfDay() >= GameManager.WORK_END_HOUR) {
            return; // Don't start new sequences if activity is ending or shift is over
        }

        // First set to idle state to ensure clean state
        setIdleState();

        // Play exactly the same static sequence as main menu, then activate new profile
        playWorkPhaseStaticSequence(this::activateNewProfile);
    }

    /**
     * Activates a new profile after static effect completes:
     * - Loads next document
     * - Picks random model (avoiding consecutive duplicates)
     * - Shows model, profile photo, and all profile info
     * - Shows approve/reject buttons
     */
    private void activateNewProfile() {
        isProfileActive = true;
        // Hide idle text
        tvNoProfilesText.setVisibility(View.GONE);
        
        // Load next document first
        loadNextDocument();

        // Pick random character model image (model01-model04) - avoid consecutive duplicates
        int newModelIndex;
        do {
            newModelIndex = profileRandom.nextInt(4); // Random 0-3
        } while (newModelIndex == currentModelIndex && 4 > 1); // Only run loop if we have more than 1 model
        currentModelIndex = newModelIndex;
        
        // Update main character model (model01-model04)
        int modelResId = getResources().getIdentifier("model0" + (currentModelIndex + 1), "drawable", getPackageName());
        if (modelResId != 0) {
            ivCharacterModel.setImageResource(modelResId);
            ivCharacterModel.setVisibility(View.VISIBLE);
        }
        
        // Update matching applicant profile picture (profile01-profile04) - always matches the model
        int profileResId = getResources().getIdentifier("profile0" + (currentModelIndex + 1), "drawable", getPackageName());
        if (profileResId != 0) {
            ivApplicantPhoto.setImageResource(profileResId);
            ivApplicantPhoto.setVisibility(View.VISIBLE);
        }

        // Show all profile info text
        tvApplicantName.setVisibility(View.VISIBLE);
        tvDate.setVisibility(View.VISIBLE);
        tvIdNumber.setVisibility(View.VISIBLE);

        // Show approve/reject buttons
        btnApprove.setVisibility(View.VISIBLE);
        btnReject.setVisibility(View.VISIBLE);
    }

    private void showMainMaintenanceView() {
        // Hide other views
        emailListView.setVisibility(View.GONE);
        emailView.setVisibility(View.GONE);
        
        // Show main maintenance view
        maintenanceMainView.setVisibility(View.VISIBLE);
        
        // Update inbox count
        updateInboxCount();
        
        startWorkDayTimer();
    }
    
    private void showEmailList() {
        stopWorkDayTimer();
        
        // Hide other views
        maintenanceMainView.setVisibility(View.GONE);
        emailView.setVisibility(View.GONE);
        
        // Show email list view
        emailListView.setVisibility(View.VISIBLE);
        
        // Clear existing email list
        emailListContainer.removeAllViews();
        
        if (emailQueue.isEmpty()) {
            // Show empty message
            TextView emptyView = new TextView(this);
            emptyView.setText("No new priority emails.");
            emptyView.setTextColor(0xFFa0a0a0);
            emptyView.setTextSize(12);
            emptyView.setTypeface(Typeface.MONOSPACE);
            emptyView.setPadding(16, 16, 16, 16);
            emailListContainer.addView(emptyView);
        } else {
            // Create email list items
            for (int i = 0; i < emailQueue.size(); i++) {
                Email email = emailQueue.get(i);
                
                // Create email item view
                LinearLayout emailItem = new LinearLayout(this);
                emailItem.setOrientation(LinearLayout.VERTICAL);
                emailItem.setBackground(ContextCompat.getDrawable(this, R.drawable.bg_outlined_button));
                emailItem.setPadding(16, 12, 16, 12);
                emailItem.setLayoutParams(new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT
                ));
                
                // Email subject and sender
                TextView emailInfo = new TextView(this);
                emailInfo.setText(email.getSender() + " - " + email.getSubject());
                emailInfo.setTextColor(0xFFFFFFFF);
                emailInfo.setTextSize(12);
                emailInfo.setTypeface(Typeface.MONOSPACE);
                
                // Email indicators
                TextView emailIndicators = new TextView(this);
                StringBuilder indicators = new StringBuilder();
                
                if (email.isUrgent()) {
                    indicators.append("[URGENT - ").append(String.format("%.0f", email.getTimeRemainingMinutes())).append("min] ");
                }
                
                if (email.hasAttachment()) {
                    indicators.append("[ATTACHMENT] ");
                }
                
                if (email.isEmailChain()) {
                    indicators.append("[Chain ").append(email.getChainIndex() + 1).append("/").append(email.getChainLength()).append("] ");
                }
                
                emailIndicators.setText(indicators.toString());
                emailIndicators.setTextColor(0xFFffd700);
                emailIndicators.setTextSize(10);
                emailIndicators.setTypeface(Typeface.MONOSPACE);
                
                emailItem.addView(emailInfo);
                if (indicators.length() > 0) {
                    emailItem.addView(emailIndicators);
                }
                
                // Set click listener to open email
                final Email emailToOpen = email;
                emailItem.setOnClickListener(v -> {
                    if (currentTutorialFlow == TutorialFlow.EMAIL_SELECT) {
                        handleEmailSelectedTutorial();
                    }
                    openEmailDirect(emailToOpen);
                });
                
                emailListContainer.addView(emailItem);
                
                // Add spacing between items
                if (i < emailQueue.size() - 1) {
                    View spacer = new View(this);
                    spacer.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        8
                    ));
                    emailListContainer.addView(spacer);
                }
            }
        }
    }
    
    private void updateInboxCount() {
        if (tvInboxCount != null) {
            tvInboxCount.setText(emailQueue.size() + " EMAILS");
        }
    }

    private void openEmailDirect(Email email) {
        // Handle spam time waste (but don't remove from queue yet)
        if (email.isSpam() && !email.isSpamIdentified()) {
            // Wastes time if spam is opened without identifying
            float timeWaste = email.getTimeWasteMinutes() / 60.0f; // Convert to hours
            gameManager.setTimeOfDay(gameManager.getTimeOfDay() + timeWaste);
            Toast.makeText(this, "Spam! Wasted " + email.getTimeWasteMinutes() + " minutes", Toast.LENGTH_SHORT).show();
        }
        
        // Show email on monitor overlay
        openEmailViewerMonitor(email);
    }
    
    private void openEmail(int index) {
        Email email = emailQueue.get(index);
        openEmailDirect(email);
    }
    
    /**
     * Opens the email view to display an email (simple toggle)
     */
    private void openEmailViewerMonitor(Email email) {
        currentViewingEmail = email;
        
        // Hide other views and show email view
        maintenanceMainView.setVisibility(View.GONE);
        emailListView.setVisibility(View.GONE);
        emailView.setVisibility(View.VISIBLE);
        
        // Populate email data
        tvEmailSubject.setText("SUBJECT: " + email.getSubject());
        tvEmailSender.setText("FROM: " + email.getSender());
        tvEmailBody.setText(email.getContent());
        
        // Handle attachment display
        if (email.hasAttachment()) {
            tvEmailAttachment.setVisibility(View.VISIBLE);
            tvEmailAttachment.setText("[ATTACHMENT: " + email.getAttachmentType() + "]");
            if (!email.isAttachmentChecked()) {
                tvEmailAttachment.setText(tvEmailAttachment.getText() + " - NOT CHECKED");
                btnCheckAttachment.setVisibility(View.VISIBLE);
            } else {
                tvEmailAttachment.setText(tvEmailAttachment.getText() + " - CHECKED");
                btnCheckAttachment.setVisibility(View.GONE);
            }
        } else {
            tvEmailAttachment.setVisibility(View.GONE);
            btnCheckAttachment.setVisibility(View.GONE);
        }
        
        // Handle urgency display
        if (email.isUrgent()) {
            tvEmailUrgency.setVisibility(View.VISIBLE);
            tvEmailUrgency.setText("⏰ TIME LIMIT: " + String.format("%.0f", email.getTimeRemainingMinutes()) + " MIN");
        } else {
            tvEmailUrgency.setVisibility(View.GONE);
        }
        
        // Handle phishing warning
        if (email.isPhishing()) {
            tvEmailWarning.setVisibility(View.VISIBLE);
            tvEmailWarning.setText("⚠️ SUSPICIOUS - CHECK FOR PHISHING");
        } else {
            tvEmailWarning.setVisibility(View.GONE);
        }
    }
    
    /**
     * Closes the email view and returns to email list
     */
    private void closeEmailView() {
        emailView.setVisibility(View.GONE);
        emailListView.setVisibility(View.VISIBLE);
        currentViewingEmail = null;
        startWorkDayTimer();
    }
    
    /**
     * Handles attachment checking
     */
    private void checkAttachment() {
        if (currentViewingEmail != null && currentViewingEmail.hasAttachment()) {
            currentViewingEmail.setAttachmentChecked(true);
            
            // If attachment is dangerous (executable), apply penalty
            if (currentViewingEmail.getAttachmentType() == Email.AttachmentType.EXECUTABLE && currentViewingEmail.isPhishing()) {
                gameManager.modifyShiftEarnings(-currentViewingEmail.getPenaltyAmount());
                gameManager.modifySanity(-15);
                Toast.makeText(this, "DANGEROUS FILE! Security breach! -$" + currentViewingEmail.getPenaltyAmount(), Toast.LENGTH_LONG).show();
            } else {
                Toast.makeText(this, "Attachment checked - Safe", Toast.LENGTH_SHORT).show();
            }
            
            // Update UI
            tvEmailAttachment.setText("[ATTACHMENT: " + currentViewingEmail.getAttachmentType() + "] - CHECKED");
            btnCheckAttachment.setVisibility(View.GONE);
        }
    }
    
    /**
     * Handles AI reply
     */
    private void handleAiReply() {
        if (currentViewingEmail == null) return;
        
        if (gameManager.getAiChargesRemaining() > 0) {
            gameManager.useAiCharge();
            updateAiChargesDisplay();
            
            // AI handles phishing detection
            if (currentViewingEmail.isPhishing()) {
                currentViewingEmail.setPhishingDetected(true);
                Toast.makeText(this, "AI Detected Phishing! Safe response sent", Toast.LENGTH_SHORT).show();
            } else if (currentViewingEmail.isSpam()) {
                currentViewingEmail.setSpamIdentified(true);
                Toast.makeText(this, "AI Identified Spam! Deleted", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "AI Handled Response", Toast.LENGTH_SHORT).show();
            }
            
            emailQueue.remove(currentViewingEmail);
            emailsProcessed++;
            updateInboxCount();
            notifyTutorialEmailProcessed();
            closeEmailView();
        } else {
            Toast.makeText(this, "No Charges Left", Toast.LENGTH_SHORT).show();
            
            if (currentViewingEmail.isPhishing() && !currentViewingEmail.isPhishingDetected()) {
                gameManager.modifyShiftEarnings(-currentViewingEmail.getPenaltyAmount());
                gameManager.modifySanity(-20);
                Toast.makeText(this, "Phishing missed! -$" + currentViewingEmail.getPenaltyAmount(), Toast.LENGTH_LONG).show();
            }
        }
    }
    
     /**
      * Handles manual reply - launches full email composition gameplay
      */
     private void handleManualReply() {
         if (currentViewingEmail == null) return;

         stopWorkDayTimer();

         // Dismiss current tutorial overlay before launching new activity (if in tutorial mode)
         if (currentTutorialFlow == TutorialFlow.EMAIL_MANUAL_SELECTED) {
             if (tutorialOverlayManager != null) {
                 tutorialOverlayManager.dismiss(false);
             }
         }

         // Launch EmailCompositionActivity for skill-based reply
         Intent intent = new Intent(this, EmailCompositionActivity.class);

         // Pass the email to reply to
         intent.putExtra("email_data", currentViewingEmail);
         intent.putExtra("reply_mode", true); // Flag indicating this is a reply to inbox email
         intent.putExtra("current_day", gameManager.getCurrentDay());
         intent.putExtra("emails_processed", emailsProcessed);

         // Pass email-specific penalties/rewards
         intent.putExtra("phishing_penalty", currentViewingEmail.isPhishing() ? currentViewingEmail.getPenaltyAmount() : 0);
         intent.putExtra("urgent_bonus", currentViewingEmail.isUrgent() ? 20 : 0);

         // Store reference to current email for result handling
         pendingReplyEmail = currentViewingEmail;

         startActivityForResult(intent, EMAIL_REPLY_REQUEST);
     }

    private Email pendingReplyEmail;
    private static final int EMAIL_REPLY_REQUEST = 1001;
    
    @Override
    protected void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        
        if (requestCode == EMAIL_REPLY_REQUEST) {
            // Inbox email reply completed
            if (resultCode == RESULT_OK && data != null && pendingReplyEmail != null) {
                int score = data.getIntExtra("email_score", 0);
                boolean wasCompleted = data.getBooleanExtra("email_completed", false);
                boolean phishingDetected = data.getBooleanExtra("phishing_detected", false);

                if (wasCompleted) {
                    // Remove from queue
                    emailQueue.remove(pendingReplyEmail);
                    emailsProcessed++;
                    updateInboxCount();
                    notifyTutorialEmailProcessed();

                    // Check if returning from email game tutorial
                    TutorialFlow savedFlow = TutorialManager.getSavedTutorialFlowState();
                    boolean returningFromGuidedEmailTutorial = savedFlow == TutorialFlow.EMAIL_COMPLETE;
                    if (returningFromGuidedEmailTutorial) {
                        TutorialManager.clearTutorialFlowState();
                        handleTutorialComplete();
                    }
                    
                    // Calculate rewards/penalties
                    int baseMoney = score / 10;
                    int urgentBonus = pendingReplyEmail.isUrgent() ? 20 : 0;
                    int phishingPenalty = 0;
                    int sanityChange = 0;
                    
                    // Handle phishing detection through composition gameplay
                    if (pendingReplyEmail.isPhishing() && !phishingDetected) {
                        phishingPenalty = pendingReplyEmail.getPenaltyAmount();
                        sanityChange = -20;
                        gameManager.modifyShiftEarnings(-phishingPenalty);
                        gameManager.modifySanity(sanityChange);
                        Toast.makeText(this, "⚠️ Phishing missed! -$" + phishingPenalty, Toast.LENGTH_LONG).show();
                    } else if (pendingReplyEmail.isPhishing() && phishingDetected) {
                        // Bonus for catching phishing
                        baseMoney += 25;
                        sanityChange = 5;
                        gameManager.modifySanity(sanityChange);
                        Toast.makeText(this, "🛡️ Phishing detected! +$25 bonus", Toast.LENGTH_SHORT).show();
                    }
                    
                    // Apply money reward
                    int totalMoney = baseMoney + urgentBonus - phishingPenalty;
                    if (totalMoney > 0) {
                        gameManager.modifyShiftEarnings(totalMoney);
                    }
                    
                    // Skip score toast when guided tutorial already confirmed send in composition
                    if (!returningFromGuidedEmailTutorial) {
                        StringBuilder feedback = new StringBuilder();
                        feedback.append("Email replied! Score: ").append(score);
                        if (urgentBonus > 0) feedback.append(" (Urgent +$").append(urgentBonus).append(")");
                        if (baseMoney > 0) feedback.append(" (+$").append(baseMoney).append(")");
                        Toast.makeText(this, feedback.toString(), Toast.LENGTH_SHORT).show();
                    }
                }
                
                closeEmailView();
            } else {
                // Cancelled or failed - email stays in queue
                Toast.makeText(this, "Reply cancelled - email remains in inbox", Toast.LENGTH_SHORT).show();
            }
            
            // Clear pending reference
            pendingReplyEmail = null;
            
            if (shouldRunWorkDayTimer()) {
                startWorkDayTimer();
            }
            updateStatusBar();
        }
    }

    private void updateStatusBar() {
        tvSanity.setText(String.format("SANITY: %.0f%%", gameManager.getSanity()));
        tvMoney.setText(String.format("$%d", gameManager.getShiftEarnings()));
        tvEnergy.setText(String.format("ENERGY: %.0f%%", gameManager.getEnergy()));
        tvDay.setText(String.format("DAY %d", gameManager.getCurrentDay()));
        
        float timeFloat = gameManager.getTimeOfDay();
        int hour = (int) timeFloat;
        int minutes = (int) ((timeFloat - hour) * 60);
        String p = hour >= 12 ? "PM" : "AM";
        int h = hour % 12; if (h == 0) h = 12;
        String timeText = String.format("%d:%02d %s", h, minutes, p);
        tvClock.setText(timeText);
        
        // Debug logging
        System.out.println("Status Update - Day: " + gameManager.getCurrentDay() + ", Time: " + timeText + " (hour=" + hour + ", min=" + minutes + "), Sanity: " + gameManager.getSanity() + ", Energy: " + gameManager.getEnergy());
    }

    private void updateAiChargesDisplay() {
        tvAiCharges.setText(String.format("AI ASSIST: %d/3", gameManager.getAiChargesRemaining()));
    }

    private void launchCoffeeBreak() {
        // Get reference to usage counter TextView
        TextView tvCoffeeUses = findViewById(R.id.tvCoffeeUses);
        
        if (isOnCoffeeBreak) {
            Toast.makeText(this, "Already on break!", Toast.LENGTH_SHORT).show();
            return;
        }
        if (coffeeUsesRemaining <= 0) {
            Toast.makeText(this, "No coffee breaks remaining! (max 5)", Toast.LENGTH_SHORT).show();
            return;
        }

        // Decrement usage counter
        coffeeUsesRemaining--;
        // Update small top-left text to show new remaining count
        tvCoffeeUses.setText(String.valueOf(coffeeUsesRemaining));
        
        // Hide only the interactive bottom buttons, leave PAUSE button visible
        btnCoffeeBreak.setVisibility(View.GONE);
        btnViewDocument.setVisibility(View.GONE);
        btnViewEmail.setVisibility(View.GONE);
        
        isOnCoffeeBreak = true;
        energyBoostMultiplier = 2.0f; // During break, recover energy faster

        // Show coffee drinking animation container at the bottom
        coffeeAnimationContainer.setVisibility(View.VISIBLE);
        coffeeProgress = 0;
        
        // Start coffee animations
        startCoffeeAnimations();

        // Duration: 2 in-game minutes = 2 * 20s (at 20s per tick) = 40s real time
        // Timer ticks: 2 ticks × 20_000ms = 40_000ms with new energy drain system
        Handler breakHandler = new Handler(Looper.getMainLooper());
        breakHandler.postDelayed(() -> {
            isOnCoffeeBreak = false;
            energyBoostMultiplier = 1.0f;
            btnCoffeeBreak.setEnabled(true);
            Toast.makeText(WorkPhaseActivity.this, "Break finished!", Toast.LENGTH_SHORT).show();
        }, 40000); // 40 seconds
    }
    
    /**
     * Starts all coffee drinking animations while game timer continues running
     * - Coffee icon tilting animation
     * - "Drinking coffee..." jumping dots animation
     * - Progress bar filling animation
     * Game loop (time/energy/sanity) remains active throughout
     */
    private void startCoffeeAnimations() {
        // 1. Coffee icon tilting animation
        ObjectAnimator tiltAnimation = ObjectAnimator.ofFloat(tvCoffeeEmoji, "rotation", -8f, 8f);
        tiltAnimation.setDuration(500);
        tiltAnimation.setRepeatCount(ValueAnimator.INFINITE);
        tiltAnimation.setRepeatMode(ValueAnimator.REVERSE);
        tiltAnimation.start();
        
        // 2. Jumping dots animation for the text
        final String[] dotStates = {
                "Brewing",
                "Brewing.",
                "Brewing..",
                "Brewing..."
        };
        final int[] dotIndex = {0}; // Use array to allow modification in inner class
        
        // Bounce animation for the text to make dots "jump"
        ObjectAnimator textBounce = ObjectAnimator.ofFloat(tvCoffeeLoading, "translationY", 0f, -10f);
        textBounce.setDuration(300);
        textBounce.setRepeatCount(ValueAnimator.INFINITE);
        textBounce.setRepeatMode(ValueAnimator.REVERSE);
        textBounce.start();
        
        final Handler dotHandlerRunnable = new Handler();
        Runnable dotRunnable = new Runnable() {
            @Override
            public void run() {
                dotIndex[0] = (dotIndex[0] + 1) % dotStates.length;
                tvCoffeeLoading.setText(dotStates[dotIndex[0]]);
                if (coffeeProgress < 100) {
                    dotHandlerRunnable.postDelayed(this, 400);
                }
            }
        };
        dotHandlerRunnable.post(dotRunnable);
        
        // 3. Progress bar animation (3 second duration, matching original break time)
        ObjectAnimator progressAnimator = ObjectAnimator.ofInt(pbCoffeeLoading, "progress", 0, 100);
        progressAnimator.setDuration(3000);
        progressAnimator.addListener(new AnimatorListenerAdapter() {
            @Override
            public void onAnimationEnd(Animator animation) {
                super.onAnimationEnd(animation);
                // Animation complete - apply energy recovery (matching CoffeeBreakActivity logic)
                Random random = new Random();
                float[] ENERGY_RECOVERY_OPTIONS = {15f, 20f, 25f};
                float energyRecovered = ENERGY_RECOVERY_OPTIONS[random.nextInt(ENERGY_RECOVERY_OPTIONS.length)];
                gameManager.modifyEnergy(energyRecovered);
                
                // Clean up animations and hide container
                tiltAnimation.cancel();
                textBounce.cancel();
                dotHandlerRunnable.removeCallbacks(dotRunnable);
                coffeeAnimationContainer.setVisibility(View.GONE);
                
                // RESTORE the hidden bottom buttons
                btnCoffeeBreak.setVisibility(View.VISIBLE);
                btnViewDocument.setVisibility(View.VISIBLE);
                btnViewEmail.setVisibility(View.VISIBLE);
                // Ensure coffee button stays as just the emoji
                btnCoffeeBreak.setText("☕");
                
                // Reset progress for next time
                pbCoffeeLoading.setProgress(0);
                coffeeProgress = 0;
                
                Toast.makeText(WorkPhaseActivity.this, "Break complete! +" + (int)energyRecovered + "% energy", Toast.LENGTH_SHORT).show();
            }
        });
        progressAnimator.start();
        
        // Store animators to allow cleanup if needed
        coffeeAnimationHandler = new Handler();
    }

    private boolean shouldRunWorkDayTimer() {
        if (shiftEndHandled || gameManager == null || isRadialMenuShowing) {
            return false;
        }
        if (shiftEndRoot != null && shiftEndRoot.getVisibility() == View.VISIBLE) {
            return false;
        }
        if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            return false;
        }
        return true;
    }

     private void startWorkDayTimer() {
         if (!shouldRunWorkDayTimer()) {
             return;
         }
         // Timers are already running - do not reset them
         if (timeTimerActive.get() || energyTimerActive.get()) {
             return;
         }
         System.out.println("=== STARTING INDEPENDENT WORK DAY TIMERS (TIME + ENERGY) ===");

         // --------------------------
         // TIME ADVANCEMENT TIMER (runs every 10 seconds)
         // --------------------------
         if (timeRunnable == null) {
             timeRunnable = new Runnable() {
                 @Override
                 public void run() {
                     if (!timeTimerActive.get() || !shouldRunWorkDayTimer()) {
                         return;
                     }
                     // Only advance game time - energy is handled by separate timer
                     float h = (float) Math.floor(gameManager.getTimeOfDay());
                     gameManager.setTimeOfDay(h + IN_GAME_HOUR_ADVANCE);

                     updateUrgentEmailTimers(IN_GAME_HOUR_ADVANCE);
                     updateStatusBar();

                     if (gameManager.isGameOver()) {
                         stopAndResetWorkDayTimer();
                         handleGameOver();
                     } else if (gameManager.getTimeOfDay() >= GameManager.WORK_END_HOUR) {
                         stopAndResetWorkDayTimer();
                         finishDay();
                     } else if (timeTimerActive.get() && shouldRunWorkDayTimer()) {
                         timeNextTickElapsedRealtime = SystemClock.elapsedRealtime() + TIME_ADVANCE_TICK_MS;
                         workDayHandler.postDelayed(this, TIME_ADVANCE_TICK_MS);
                     }
                 }
             };
         }

         // --------------------------
         // ENERGY DRAIN TIMER (runs every 4 seconds - independent of time)
         // --------------------------
         if (energyRunnable == null) {
             energyRunnable = new Runnable() {
                 @Override
                 public void run() {
                     if (!energyTimerActive.get() || !shouldRunWorkDayTimer()) {
                         return;
                     }
                     // Only decrease energy - time is handled by separate timer
                     float energyDrain = ENERGY_DRAIN_PER_IN_GAME_HOUR / energyBoostMultiplier;
                     gameManager.modifyEnergy(-energyDrain);

                     if (gameManager.getEnergy() < 50.0f) {
                         gameManager.modifySanity(-SANITY_DRAIN_LOW_ENERGY_PER_HOUR);
                     }

                     updateStatusBar();

                     if (energyTimerActive.get() && shouldRunWorkDayTimer()) {
                         energyNextTickElapsedRealtime = SystemClock.elapsedRealtime() + ENERGY_DRAIN_TICK_MS;
                         workDayHandler.postDelayed(this, ENERGY_DRAIN_TICK_MS);
                     }
                 }
             };
         }

         // --------------------------
         // Start both timers independently
         // --------------------------
         long timeDelayMs;
         if (timeNextTickElapsedRealtime <= 0L) {
             timeDelayMs = TIME_ADVANCE_TICK_MS;
         } else {
             timeDelayMs = Math.max(0L, timeNextTickElapsedRealtime - SystemClock.elapsedRealtime());
         }

         long energyDelayMs;
         if (energyNextTickElapsedRealtime <= 0L) {
             energyDelayMs = ENERGY_DRAIN_TICK_MS;
         } else {
             energyDelayMs = Math.max(0L, energyNextTickElapsedRealtime - SystemClock.elapsedRealtime());
         }

         // Activate and schedule both timers
         timeTimerActive.set(true);
         energyTimerActive.set(true);
         timeNextTickElapsedRealtime = SystemClock.elapsedRealtime() + timeDelayMs;
         energyNextTickElapsedRealtime = SystemClock.elapsedRealtime() + energyDelayMs;
         workDayHandler.postDelayed(timeRunnable, timeDelayMs);
         workDayHandler.postDelayed(energyRunnable, energyDelayMs);
     }

    /**
     * Decrements urgent email timers by {@code hoursAdvanced} in-game hours (60 minutes per hour).
     */
    private void updateUrgentEmailTimers(float hoursAdvanced) {
        float timeIncrementMinutes = hoursAdvanced * 60f;

        for (Email email : emailQueue) {
            if (email.isUrgent() && email.getTimeRemainingMinutes() > 0) {
                email.setTimeRemainingMinutes(email.getTimeRemainingMinutes() - timeIncrementMinutes);
                
                // If time runs out, apply penalty
                if (email.getTimeRemainingMinutes() <= 0) {
                    gameManager.modifyShiftEarnings(-email.getPenaltyAmount());
                    gameManager.modifySanity(-10);
                    Toast.makeText(this, "Urgent email timeout! -$" + email.getPenaltyAmount(), Toast.LENGTH_LONG).show();
                    email.setTimeRemainingMinutes(0); // Prevent multiple penalties
                }
            }
        }
    }

    /** Stops the timer but keeps the next-tick deadline so pause/resume can continue the countdown. */
    private void stopWorkDayTimer() {
        System.out.println("=== STOPPING BOTH WORK DAY TIMERS (paused) ===");
        // Stop both independent timers
        timeTimerActive.set(false);
        energyTimerActive.set(false);
        workDayHandler.removeCallbacksAndMessages(null);
    }

    /** Stops both timers and clears all scheduling state (shift end, destroy, day restart). */
    private void stopAndResetWorkDayTimer() {
        System.out.println("=== STOPPING AND RESETTING BOTH WORK DAY TIMERS ===");
        // Stop both independent timers completely
        timeTimerActive.set(false);
        energyTimerActive.set(false);
        workDayHandler.removeCallbacksAndMessages(null);
        // Reset both timers' deadlines and runnables
        timeNextTickElapsedRealtime = 0L;
        energyNextTickElapsedRealtime = 0L;
        timeRunnable = null;
        energyRunnable = null;
        
        // Reset coffee usage counter for NEW SHIFT and restore small counter text
        coffeeUsesRemaining = 5;
        TextView tvCoffeeUses = findViewById(R.id.tvCoffeeUses);
        if (tvCoffeeUses != null) {
            tvCoffeeUses.setText(String.valueOf(coffeeUsesRemaining));
        }
    }

    private void finishDay() {
        if (shiftEndHandled || isFinishing()) return;
        shiftEndHandled = true;
        stopAndResetWorkDayTimer();
        mainHandler.removeCallbacksAndMessages(null);

        float pay = Math.max(0, 100 - (mistakesMade * 5));
        gameManager.modifyShiftEarnings((int) pay);
        gameManager.saveGame(this);

        showShiftEndSuccessFlow();
    }

    private void handleGameOver() {
        if (gameOverOverlayShown || isFinishing()) return;
        gameOverOverlayShown = true;
        shiftEndHandled = true;
        stopAndResetWorkDayTimer();
        mainHandler.removeCallbacksAndMessages(null);

        if (shiftEndRoot == null) {
            gameManager.resetGame();
            recreate();
            return;
        }

        shiftEndSuccessContent.setVisibility(View.GONE);
        tvShiftEndIntro.setVisibility(View.GONE);
        shiftFailContent.setVisibility(View.VISIBLE);
        shiftEndRoot.setVisibility(View.VISIBLE);

        tvYouDied.setText(R.string.shift_end_you_died);
        tvYouDied.setVisibility(View.VISIBLE);
        tvClickRestart.setVisibility(View.VISIBLE);

        tvYouDied.setAlpha(0f);
        tvYouDied.setScaleX(1.15f);
        tvYouDied.setScaleY(1.15f);
        tvClickRestart.setAlpha(0f);

        tvYouDied.animate()
                .alpha(1f)
                .scaleX(1f)
                .scaleY(1f)
                .setDuration(900)
                .setInterpolator(new DecelerateInterpolator())
                .start();

        mainHandler.postDelayed(() ->
                tvClickRestart.animate()
                        .alpha(1f)
                        .setDuration(450)
                        .start(), 700);

        shiftFailContent.setOnClickListener(v -> {
            gameManager.resetGame();
            gameManager.saveGame(this);
            recreate();
        });
    }

    private void navigateHomeAfterShift() {
        if (isFinishing()) return;
        try {
            cancelShiftEndAutoHomeFallback();
            teardownWorkPhaseBeforeLeaving();

            if (gameManager != null) {
                gameManager.prepareForHomePhase();
                gameManager.saveGame(this);
            }

            TutorialManager tutorialMgr = TutorialManager.getInstance();
            if (tutorialMgr != null) {
                tutorialMgr.enterHomePhaseTutorial();
            }

            System.out.println("=== NAVIGATING TO HOME ACTIVITY ===");
            Intent intent = new Intent(WorkPhaseActivity.this, HomeActivity.class);
            intent.addFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_SINGLE_TOP);
            startActivity(intent);
            finish();
        } catch (Exception e) {
            System.err.println("ERROR navigating home after shift: " + e.getMessage());
            e.printStackTrace();
            finish();
        }
    }

    /** Stop timers, overlays, and GameManager callbacks before leaving work phase. */
    private void teardownWorkPhaseBeforeLeaving() {
        shiftEndHandled = true;
        stopAndResetWorkDayTimer();
        isRadialMenuShowing = false;
        cancelShiftEndAutoHomeFallback();
        mainHandler.removeCallbacksAndMessages(null);

        if (shiftEndRoot != null) {
            shiftEndRoot.animate().cancel();
        }
        if (tvShiftEndIntro != null) {
            tvShiftEndIntro.animate().cancel();
        }
        if (shiftEndPanelInner != null) {
            shiftEndPanelInner.animate().cancel();
        }
        if (btnShiftEndHome != null) {
            btnShiftEndHome.animate().cancel();
        }

        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.destroy();
            tutorialOverlayManager = null;
        }

        if (gameManager != null && gameStateListener != null) {
            gameManager.removeListener(gameStateListener);
            gameStateListener = null;
        }
    }

    private void scheduleShiftEndAutoHomeFallback() {
        cancelShiftEndAutoHomeFallback();
        shiftEndAutoHomeRunnable = () -> {
            if (!isFinishing() && shiftEndRoot != null && shiftEndRoot.getVisibility() == View.VISIBLE) {
                System.out.println("=== SHIFT END AUTO HOME FALLBACK ===");
                navigateHomeAfterShift();
            }
        };
        mainHandler.postDelayed(shiftEndAutoHomeRunnable, SHIFT_END_AUTO_HOME_MS);
    }

    private void cancelShiftEndAutoHomeFallback() {
        if (shiftEndAutoHomeRunnable != null) {
            mainHandler.removeCallbacks(shiftEndAutoHomeRunnable);
            shiftEndAutoHomeRunnable = null;
        }
    }

    private void ensureShiftEndHomeButtonVisible() {
        if (isFinishing() || btnShiftEndHome == null) return;
        btnShiftEndHome.setAlpha(1f);
        btnShiftEndHome.setTranslationY(0f);
        btnShiftEndHome.setVisibility(View.VISIBLE);
    }

    /** After pause closes, only resume the shift clock when the work day is still active. */
    private boolean shouldResumeWorkDayTimerAfterClosingPause() {
        return shouldRunWorkDayTimer();
    }

    private void showShiftEndSuccessFlow() {
        // Safety check: if shiftEndRoot is null, skip to home directly
        if (shiftEndRoot == null) {
            System.out.println("=== SHIFT END ROOT NULL - NAVIGATING HOME DIRECTLY ===");
            navigateHomeAfterShift();
            return;
        }

        try {
            prepareShiftEndResultTexts();
            resetShiftEndRowAnimations();
            scheduleShiftEndAutoHomeFallback();

            if (shiftFailContent != null) {
                shiftFailContent.setVisibility(View.GONE);
            }
            if (shiftEndSuccessContent != null) {
                shiftEndSuccessContent.setVisibility(View.GONE);
            }
            if (tvShiftEndIntro == null) {
                transitionShiftEndIntroToReport();
                return;
            }
            tvShiftEndIntro.setVisibility(View.VISIBLE);
            tvShiftEndIntro.setAlpha(0f);
            shiftEndRoot.setVisibility(View.VISIBLE);

            tvShiftEndIntro.animate()
                    .alpha(1f)
                    .setDuration(500)
                    .setInterpolator(new DecelerateInterpolator())
                    .withEndAction(() -> mainHandler.postDelayed(this::transitionShiftEndIntroToReport, 1600))
                    .start();
        } catch (Exception e) {
            System.err.println("ERROR showing shift end success flow: " + e.getMessage());
            e.printStackTrace();
            // Fallback: navigate to home after delay
            mainHandler.postDelayed(this::navigateHomeAfterShift, 1000);
        }
    }

    private void transitionShiftEndIntroToReport() {
        if (isFinishing()) return;

        try {
            if (tvShiftEndIntro == null) {
                if (shiftEndSuccessContent != null) {
                    shiftEndSuccessContent.setVisibility(View.VISIBLE);
                }
                runStaggeredShiftResultAnimations();
                return;
            }
            tvShiftEndIntro.animate()
                    .alpha(0f)
                    .setDuration(350)
                    .withEndAction(() -> {
                        if (isFinishing()) return;
                        tvShiftEndIntro.setVisibility(View.GONE);
                        
                        if (shiftEndSuccessContent != null) {
                            shiftEndSuccessContent.setVisibility(View.VISIBLE);
                        }
                        
                        if (shiftEndPanelInner != null) {
                            shiftEndPanelInner.setAlpha(0f);
                            shiftEndPanelInner.animate()
                                    .alpha(1f)
                                    .setDuration(320)
                                    .withEndAction(this::runStaggeredShiftResultAnimations)
                                    .start();
                        } else {
                            runStaggeredShiftResultAnimations();
                        }
                    })
                    .start();
        } catch (Exception e) {
            System.err.println("ERROR during shift end transition: " + e.getMessage());
            e.printStackTrace();
            // Fallback: show success content immediately
            if (shiftEndSuccessContent != null) {
                shiftEndSuccessContent.setVisibility(View.VISIBLE);
            }
            runStaggeredShiftResultAnimations();
        }
    }

    private void prepareShiftEndResultTexts() {
        if (tvShiftResultSanity == null) return;
        float sanity = gameManager.getSanity();
        float energy = gameManager.getEnergy();
        int netMoney = gameManager.getShiftEarnings() - moneyAtShiftStart;

        tvShiftResultSanity.setText(getString(R.string.shift_end_sanity, sanity));
        tvShiftResultEnergy.setText(getString(R.string.shift_end_energy, energy));
        tvShiftResultMoney.setText(getString(R.string.shift_end_money_net, netMoney));
        tvShiftResultEmails.setText(getString(R.string.shift_end_emails, emailsProcessed));
        tvShiftResultVerifyOk.setText(getString(R.string.shift_end_verify_ok, documentsCorrectVerify));
        tvShiftResultRejectOk.setText(getString(R.string.shift_end_reject_ok, documentsCorrectReject));
    }

    private void resetShiftEndRowAnimations() {
        View[] animated = {
                tvShiftReportTitle,
                tvShiftResultSanity,
                tvShiftResultEnergy,
                tvShiftResultMoney,
                tvShiftResultEmails,
                tvShiftResultVerifyOk,
                tvShiftResultRejectOk,
                btnShiftEndHome
        };
        for (View v : animated) {
            if (v == null) continue;
            v.setAlpha(0f);
            v.setTranslationY(20f);
        }
    }

    private void runStaggeredShiftResultAnimations() {
        View[] rows = {
                tvShiftReportTitle,
                tvShiftResultSanity,
                tvShiftResultEnergy,
                tvShiftResultMoney,
                tvShiftResultEmails,
                tvShiftResultVerifyOk,
                tvShiftResultRejectOk,
                btnShiftEndHome
        };
        final long stepMs = 260L;
        for (int i = 0; i < rows.length; i++) {
            final View row = rows[i];
            if (row == null) continue;
            mainHandler.postDelayed(() -> animateShiftEndRowIn(row), i * stepMs);
        }
        mainHandler.postDelayed(this::ensureShiftEndHomeButtonVisible, rows.length * stepMs + 500L);
    }

    private void animateShiftEndRowIn(View row) {
        row.animate()
                .alpha(1f)
                .translationY(0f)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
    }

    /**
     * Build the HUD “spotlight” tutorial (same sequence as a fresh Day 1 start).
     * Caller must invoke {@link TutorialOverlayManager#start()} or {@link TutorialOverlayManager#startFrom(int)}.
     */
    private TutorialOverlayManager buildSpotlightTutorialOverlay() {
        TutorialOverlayManager mgr = new TutorialOverlayManager(this);

        mgr.addStep(TutorialStepData.builderNoTarget(
                        getString(R.string.tutorial_welcome_message))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.tvDay,
                        getString(R.string.tutorial_day_highlight))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.tvClock,
                        getString(R.string.tutorial_time_highlight))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.tvEnergy,
                        getString(R.string.tutorial_energy_highlight))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.tvMoney,
                        getString(R.string.tutorial_money_highlight))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.tvSanity,
                        getString(R.string.tutorial_sanity_highlight))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.btnViewDocument,
                        getString(R.string.tutorial_document_monitor_intro))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.LEFT)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.DOCUMENT_PROCESSED)
                .build());

        mgr.setOnTutorialCompleteListener(() -> {
                    tutorialManager.advanceToNextStep();
                    startWorkDayTimer();
                })
                .setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
                    @Override
                    public void onStepShown(int stepIndex, TutorialStepData step) {
                        updateTutorialFlowState(stepIndex);
                    }

                    @Override
                    public void onStepAdvanced(int stepIndex) {
                    }
                });
        return mgr;
    }

    private void startSpotlightTutorial() {
        currentTutorialFlow = TutorialFlow.WELCOME;
        tutorialOverlayManager = buildSpotlightTutorialOverlay();
        tutorialOverlayManager.start();
    }

    /** Clamp persisted overlay step indices into {@code [0, stepCount-1]} so invalid saves never dismiss the overlay. */
    private static int clampStepIndex(int savedIndex, int stepCount) {
        if (stepCount <= 0) return 0;
        int max = Math.max(0, stepCount - 1);
        return Math.min(Math.max(0, savedIndex), max);
    }



    private void updateTutorialFlowState(int stepIndex) {
        switch (stepIndex) {
            case 0:
                currentTutorialFlow = TutorialFlow.WELCOME;
                tutorialActionGatingEnabled = false;
                break;
            case 1:
                currentTutorialFlow = TutorialFlow.HIGHLIGHT_DAY;
                tutorialGatedView = tvDay;
                tutorialActionGatingEnabled = true;
                break;
            case 2:
                currentTutorialFlow = TutorialFlow.HIGHLIGHT_TIME;
                tutorialGatedView = tvClock;
                break;
            case 3:
                currentTutorialFlow = TutorialFlow.HIGHLIGHT_ENERGY;
                tutorialGatedView = tvEnergy;
                break;
            case 4:
                currentTutorialFlow = TutorialFlow.HIGHLIGHT_MONEY;
                tutorialGatedView = tvMoney;
                break;
            case 5:
                currentTutorialFlow = TutorialFlow.HIGHLIGHT_SANITY;
                tutorialGatedView = tvSanity;
                break;
            case 6:
                currentTutorialFlow = TutorialFlow.DOCUMENT_MONITOR_INTRO;
                tutorialGatedView = btnViewDocument;
                break;
        }
    }

    private void setTutorialGatedView(View view) {
        tutorialGatedView = view;
        tutorialActionGatingEnabled = (view != null);
    }

    private boolean isTutorialActionGated() {
        return tutorialActionGatingEnabled && tutorialGatedView != null;
    }

    private void saveTutorialFlowIfActive() {
        if (currentTutorialFlow != null && tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            // Save flow + step atomically to avoid inconsistent resume state
            int stepIndex = tutorialOverlayManager.getCurrentStepIndex();
            TutorialManager.saveTutorialProgressForResume(currentTutorialFlow, stepIndex);
        }
    }

    private boolean isAllowedClick(View clickedView) {
        if (!tutorialActionGatingEnabled) return true;
        if (tutorialGatedView == null) return true;
        return clickedView == tutorialGatedView;
    }

    private void handleDocumentMonitorClicked() {
        saveTutorialFlowIfActive();  // Save tutorial state before transition
        currentTutorialFlow = TutorialFlow.DOCUMENT_VIEW_OPEN;
        tutorialActionGatingEnabled = false;
        openDocumentMonitor();

        // Show validation guidance message below (no dim) - with continue button
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_document_validation))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());

        // Add document decision guidance based on current document - no continue button, auto-advance after click
        boolean isValid = currentDocument != null && currentDocument.isValid();
        String decisionMessage = isValid ? getString(R.string.tutorial_document_approve_hint) : getString(R.string.tutorial_document_reject_hint);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(decisionMessage)
                .dimMode(false)
                .position(TutorialStepData.TextPosition.BOTTOM)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.DOCUMENT_PROCESSED)
                .build());

        // Add "great" message
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_document_correct))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());

        // Add exit button highlight
        tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnExitMonitor,
                        getString(R.string.tutorial_document_exit))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.RIGHT)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.AUTO_ADVANCE)
                .build());

        tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
            currentTutorialFlow = TutorialFlow.EMAIL_MONITOR_INTRO;
            tutorialActionGatingEnabled = false;
            tutorialOverlayManager = new TutorialOverlayManager(this);
            tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnViewEmail,
                            getString(R.string.tutorial_email_monitor_intro))
                    .dimMode(true)
                    .position(TutorialStepData.TextPosition.TOP)
                    .typewriterDelayMs(5L)
                    .allowSkip(true)
                    .requiredAction(TutorialAction.EMAIL_MONITOR_OPENED)
                    .build());

            tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
                setTutorialGatedView(btnViewEmail);
                tutorialActionGatingEnabled = true;
            }).start();
        }).setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
            @Override
            public void onStepShown(int stepIndex, TutorialStepData step) {
                if (stepIndex == 1) { // Decision hint step
                    currentTutorialFlow = TutorialFlow.DOCUMENT_DECISION_MADE;
                    setTutorialGatedView(isValid ? btnApprove : btnReject);
                    tutorialActionGatingEnabled = true;
                } else if (stepIndex == 3) { // Exit button step
                    currentTutorialFlow = TutorialFlow.DOCUMENT_EXIT;
                    setTutorialGatedView(btnExitMonitor);
                    tutorialActionGatingEnabled = true;
                } else {
                    tutorialActionGatingEnabled = false;
                }
            }

            @Override
            public void onStepAdvanced(int stepIndex) {
            }
        }).start();
    }

    private void handleEmailMonitorClicked() {
        saveTutorialFlowIfActive();  // Save tutorial state before transition
        currentTutorialFlow = TutorialFlow.EMAIL_MONITOR_OPEN;
        tutorialActionGatingEnabled = false;
        openMaintenanceMonitor();

        // Show message for inbox button (no dim, repositioned to left)
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_open))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.LEFT)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());

        tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
            tutorialActionGatingEnabled = false;
            // The showEmailList() will be called by the click handler
        }).start();
    }

    private void handleOpenInboxClicked() {
        currentTutorialFlow = TutorialFlow.EMAIL_SELECT;
        tutorialActionGatingEnabled = false;
        showEmailList();

        // Highlight top email
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_select))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
            tutorialActionGatingEnabled = true;
            // Player must click an email item (will be handled in email item click listener)
        }).start();
    }

    public void handleEmailSelectedTutorial() {
        if (currentTutorialFlow != TutorialFlow.EMAIL_SELECT) return;

        currentTutorialFlow = TutorialFlow.EMAIL_REPLY_CHOICE;
        tutorialActionGatingEnabled = false;

        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_choices))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.TOP)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_manual))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.TOP)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .build());

        tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
            currentTutorialFlow = TutorialFlow.EMAIL_MANUAL_SELECTED;
            setTutorialGatedView(btnManualReply);
            tutorialActionGatingEnabled = true;
        }).start();
    }

    private void handleTutorialComplete() {
        currentTutorialFlow = TutorialFlow.TUTORIAL_COMPLETE;
        tutorialActionGatingEnabled = false;
        TutorialManager.saveTutorialFlowState(TutorialFlow.TUTORIAL_COMPLETE);

        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
            tutorialOverlayManager = null;
        }
    }

    /** True once the player has finished the Day 1 spotlight + email orientation (clock step or later). */
    private boolean isWorkPhaseGuidedTutorialFinished() {
        return tutorialManager.getCurrentStep().ordinal()
                >= TutorialManager.TutorialStep.CLOCK.ordinal();
    }

    private void postShowWorkPhaseEndTutorialSequence() {
        if (animationHandler != null) {
            animationHandler.postDelayed(this::showClockTutorialOverlay, 400);
        } else {
            showClockTutorialOverlay();
        }
    }

    /** Centered overlay — same style as other tutorial messages. */
    private void showClockTutorialOverlay() {
        if (!tutorialManager.isTutorialActive() || isFinishing()) {
            showTutorialOrientationCompleteOverlay();
            return;
        }
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(
                        getString(R.string.tutorial_clock_message))
                .title(getString(R.string.tutorial_work_clock_title))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .typewriterDelayMs(5L)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());
        tutorialOverlayManager.setOnTutorialCompleteListener(this::showTutorialOrientationCompleteOverlay)
                .start();
    }

    /** Shown after the player closes the email monitor during Day 1 orientation. */
    private void showTutorialOrientationCompleteOverlay() {
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        currentTutorialFlow = TutorialFlow.TUTORIAL_COMPLETE;
        TutorialManager.saveTutorialFlowState(TutorialFlow.TUTORIAL_COMPLETE);
        TutorialManager.saveTutorialProgressForResume(TutorialFlow.TUTORIAL_COMPLETE, 0);
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(
                        getString(R.string.tutorial_complete_message))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());
        tutorialOverlayManager.setOnTutorialCompleteListener(this::showTutorialFinalMessage).start();
    }

    private void showTutorialFinalMessage() {
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(false);
        }
        currentTutorialFlow = null;
        tutorialActionGatingEnabled = false;
        TutorialManager.clearTutorialFlowState();
        TutorialManager.clearTutorialStepIndex();
        TutorialManager.clearTutorialResumeData();
        tutorialManager.advanceToStepIfBehind(TutorialManager.TutorialStep.CLOCK);
        if (gameManager != null) {
            gameManager.saveGame(this);
        }
        startWorkDayTimer();
    }

    /**
     * Restore tutorial overlay after onPause destroyed it.
     * This method re-creates the appropriate tutorial step based on the saved flow state.
     * Used when returning from another activity (e.g., CoffeeBreak) to resume guidance.
     */
    private void restoreTutorialOverlay() {
        // Safety check
        if (tutorialOverlayManager != null) {
            return; // Already showing
        }
        
        if (currentTutorialFlow == null) {
            return; // No flow to restore
        }
        
        // Get the saved step index
        int savedStepIndex = TutorialManager.getSavedTutorialStepIndex();

        // Re-create overlay based on current flow state
        // Each flow state should recreate its corresponding tutorial UI
        switch (currentTutorialFlow) {
            case WELCOME:
            case HIGHLIGHT_DAY:
            case HIGHLIGHT_TIME:
            case HIGHLIGHT_ENERGY:
            case HIGHLIGHT_MONEY:
            case HIGHLIGHT_SANITY:
            case DOCUMENT_MONITOR_INTRO: {
                int si = clampStepIndex(savedStepIndex, SPOTLIGHT_TUTORIAL_TOTAL_STEPS);
                tutorialOverlayManager = buildSpotlightTutorialOverlay();
                tutorialOverlayManager.startFrom(si);
                break;
            }

            case EMAIL_MONITOR_INTRO: {
                tutorialOverlayManager = new TutorialOverlayManager(this);
                tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnViewEmail,
                                getString(R.string.tutorial_email_monitor_intro))
                        .dimMode(true)
                        .position(TutorialStepData.TextPosition.TOP)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .requiredAction(TutorialAction.EMAIL_MONITOR_OPENED)
                        .build());
                tutorialOverlayManager
                        .setOnTutorialCompleteListener(() -> {
                            setTutorialGatedView(btnViewEmail);
                            tutorialActionGatingEnabled = true;
                        })
                        .setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
                            @Override
                            public void onStepShown(int stepIndex, TutorialStepData step) {
                                // connectSkipTutorialButton() removed - skip button deleted
                            }

                            @Override
                            public void onStepAdvanced(int stepIndex) {
                            }
                        })
                        .startFrom(clampStepIndex(savedStepIndex, 1));
                break;
            }

            case EMAIL_REPLY_CHOICE: {
                openMaintenanceMonitor();
                Runnable replyOverlayRunnable = () -> {
                    showEmailList();
                    tutorialOverlayManager = new TutorialOverlayManager(this);
                    tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_choices))
                            .dimMode(false)
                            .position(TutorialStepData.TextPosition.TOP)
                            .typewriterDelayMs(5L)
                            .allowSkip(true)
                            .build());
                    tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_manual))
                            .dimMode(false)
                            .position(TutorialStepData.TextPosition.TOP)
                            .typewriterDelayMs(5L)
                            .allowSkip(true)
                            .build());
                    tutorialOverlayManager
                            .setOnTutorialCompleteListener(() -> {
                                currentTutorialFlow = TutorialFlow.EMAIL_MANUAL_SELECTED;
                                setTutorialGatedView(btnManualReply);
                                tutorialActionGatingEnabled = true;
                            })
                            .setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
                                @Override
                                public void onStepShown(int stepIndex, TutorialStepData step) {
                                    // connectSkipTutorialButton() removed - skip button deleted
                                }

                                @Override
                                public void onStepAdvanced(int stepIndex) {
                                }
                            })
                            .startFrom(clampStepIndex(savedStepIndex, 2));
                };
                if (animationHandler != null) {
                    animationHandler.postDelayed(replyOverlayRunnable, 650);
                } else {
                    replyOverlayRunnable.run();
                }
                break;
            }

            case EMAIL_MANUAL_SELECTED:
                TutorialManager.saveTutorialProgressForResume(TutorialFlow.EMAIL_MANUAL_SELECTED, 0);
                if (emailSection == null || emailSection.getVisibility() != View.VISIBLE) {
                    openMaintenanceMonitor();
                    if (animationHandler != null) {
                        animationHandler.postDelayed(this::showEmailList, 650);
                    } else {
                        showEmailList();
                    }
                } else if (emailListView == null || emailListView.getVisibility() != View.VISIBLE) {
                    showEmailList();
                }
                break;

            case EMAIL_COMPLETE:
                TutorialManager.clearTutorialResumeData();
                TutorialManager.clearTutorialFlowState();
                handleTutorialComplete();
                postShowWorkPhaseEndTutorialSequence();
                break;

            case TUTORIAL_COMPLETE:
                TutorialManager.clearTutorialResumeData();
                tutorialActionGatingEnabled = false;
                if (isWorkPhaseGuidedTutorialFinished()) {
                    TutorialManager.clearTutorialFlowState();
                    currentTutorialFlow = null;
                    startWorkDayTimer();
                } else {
                    currentTutorialFlow = TutorialFlow.TUTORIAL_COMPLETE;
                    postShowWorkPhaseEndTutorialSequence();
                }
                break;

            case DOCUMENT_VIEW_OPEN:
            case DOCUMENT_DECISION_MADE:
            case DOCUMENT_EXIT: {
                // Ensure document monitor is open so target views exist
                if (currentDocument == null) loadNextDocument();
                openDocumentMonitor();
                final int documentOverlaySteps = 4;
                int docStep = clampStepIndex(savedStepIndex, documentOverlaySteps);

                // Recreate document guidance with all steps
                tutorialOverlayManager = new TutorialOverlayManager(this);
                tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_document_validation))
                        .dimMode(false)
                        .position(TutorialStepData.TextPosition.BOTTOM)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .requiredAction(TutorialAction.NONE)
                        .build());

                // Add document decision guidance based on current document - no continue button, auto-advance after click
                boolean isValid = currentDocument != null && currentDocument.isValid();
                String decisionMessage = isValid ? getString(R.string.tutorial_document_approve_hint) : getString(R.string.tutorial_document_reject_hint);
                tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(decisionMessage)
                        .dimMode(false)
                        .position(TutorialStepData.TextPosition.BOTTOM)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .requiredAction(TutorialAction.DOCUMENT_PROCESSED)
                        .build());

                // Add "great" message
                tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_document_correct))
                        .dimMode(false)
                        .position(TutorialStepData.TextPosition.CENTER)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .requiredAction(TutorialAction.NONE)
                        .build());

                // Add exit button highlight
                tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnExitMonitor,
                                getString(R.string.tutorial_document_exit))
                        .dimMode(true)
                        .position(TutorialStepData.TextPosition.RIGHT)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .requiredAction(TutorialAction.AUTO_ADVANCE)
                        .build());

                tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
                    currentTutorialFlow = TutorialFlow.EMAIL_MONITOR_INTRO;
                    tutorialActionGatingEnabled = false;
                    tutorialOverlayManager = new TutorialOverlayManager(this);
                    tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnViewEmail,
                                    getString(R.string.tutorial_email_monitor_intro))
                            .dimMode(true)
                            .position(TutorialStepData.TextPosition.TOP)
                            .typewriterDelayMs(5L)
                            .allowSkip(true)
                            .requiredAction(TutorialAction.EMAIL_MONITOR_OPENED)
                            .build());

                    tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
                        setTutorialGatedView(btnViewEmail);
                        tutorialActionGatingEnabled = true;
                    }).start();
                }).setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
                    @Override
                    public void onStepShown(int stepIndex, TutorialStepData step) {
                        if (stepIndex == 1) { // Decision hint step
                            currentTutorialFlow = TutorialFlow.DOCUMENT_DECISION_MADE;
                            setTutorialGatedView(isValid ? btnApprove : btnReject);
                            tutorialActionGatingEnabled = true;
                        } else if (stepIndex == 3) { // Exit button step
                            currentTutorialFlow = TutorialFlow.DOCUMENT_EXIT;
                            setTutorialGatedView(btnExitMonitor);
                            tutorialActionGatingEnabled = true;
                        } else {
                            tutorialActionGatingEnabled = false;
                        }
                    }

                    @Override
                    public void onStepAdvanced(int stepIndex) {
                    }
                });
                // Wait for monitor open animation to finish before showing overlay
                Runnable docOverlayStart = () -> tutorialOverlayManager.startFrom(docStep);
                if (animationHandler != null) {
                    animationHandler.postDelayed(docOverlayStart, 650);
                } else {
                    docOverlayStart.run();
                }
                break;
            }

            case EMAIL_MONITOR_OPEN:
                // Ensure maintenance/email monitor is open so target views exist
                openMaintenanceMonitor();

                // Recreate email monitor guidance
                tutorialOverlayManager = new TutorialOverlayManager(this);
                tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_open))
                        .dimMode(false)
                        .position(TutorialStepData.TextPosition.LEFT)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .requiredAction(TutorialAction.NONE)
                        .build());

                tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
                    tutorialActionGatingEnabled = false;
                    // The showEmailList() will be called by the click handler
                });
                if (animationHandler != null) {
                    animationHandler.postDelayed(
                            () -> tutorialOverlayManager.startFrom(clampStepIndex(savedStepIndex, 1)), 650);
                } else {
                    tutorialOverlayManager.startFrom(clampStepIndex(savedStepIndex, 1));
                }
                break;

            case EMAIL_SELECT:
                // Ensure email list is visible so items exist
                showEmailList();

                // Recreate email selection guidance
                tutorialOverlayManager = new TutorialOverlayManager(this);
                tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_select))
                        .dimMode(false)
                        .position(TutorialStepData.TextPosition.CENTER)
                        .typewriterDelayMs(5L)
                        .allowSkip(true)
                        .build());

                tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
                    tutorialActionGatingEnabled = true;
                    // Player must click an email item (will be handled in email item click listener)
                });
                // Start overlay immediately since showEmailList is synchronous
                tutorialOverlayManager.startFrom(clampStepIndex(savedStepIndex, 1));
                break;

            default:
                // Orphan snapshot (unexpected enum / old build): discard so Continue never gets stuck silently.
                TutorialManager.clearTutorialResumeData();
                TutorialManager.clearTutorialFlowState();
                TutorialManager.clearTutorialStepIndex();
                currentTutorialFlow = null;
                tutorialActionGatingEnabled = false;
                if (tutorialManager.isTutorialActive()) {
                    startSpotlightTutorial();
                } else {
                    startWorkDayTimer();
                }
                break;
        }
    }

    private void showSkipTutorialConfirmation() {
        new AlertDialog.Builder(this)
            .setTitle("Skip Tutorial?")
            .setMessage("Are you sure you want to skip the tutorial?")
            .setPositiveButton("Yes", (d, w) -> {
                // Complete tutorial cleanup
                skipTutorialCompletely();
            })
            .setNegativeButton("No", null)
            .show();
    }

    public void skipTutorialCompletely() {
        // 1) Mark tutorial as skipped in TutorialManager (sets state to DONE and persists)
        tutorialManager.skip();

        // 2) Mark tutorial as permanently completed in GameManager and persist the game
        gameManager.setTutorialCompleted(true);
        // Persist immediately so the flag survives process death
        gameManager.saveGame(this);

        // NOTE: Do NOT set "never show" flag here. That's only set if the user explicitly checks the checkbox
        // This allows the tutorial to resume on new game without the "never show" flag

        // 4) Dismiss and destroy any active overlay
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(true);
            tutorialOverlayManager.destroy();
            tutorialOverlayManager = null;
        }

        // Skip button removed per request

        // 6) Reset in-memory tutorial gating state so UI is fully interactive
        tutorialActionGatingEnabled = false;
        tutorialGatedView = null;
        currentTutorialFlow = null;

        // 7) Clear any saved tutorial flow/step index to prevent restoration of overlay state
        TutorialManager.clearTutorialFlowState();
        TutorialManager.clearTutorialStepIndex();
        TutorialManager.clearTutorialResumeData();
        TutorialManager.markEmailGameTutorialComplete();

        // 8) Ensure the game timer is running now that tutorial is gone
        startWorkDayTimer();

        // 9) Provide quick user feedback
        Toast.makeText(this, "Tutorial Skipped", Toast.LENGTH_SHORT).show();
    }

    private void showSkipTutorialConfirmationDialog() {
        CheckBox checkBox = new CheckBox(this);
        checkBox.setText("Never show tutorial again");
        checkBox.setTextColor(0xFFFFFFFF);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setPadding(50, 20, 50, 0);
        layout.addView(checkBox);

        new AlertDialog.Builder(this)
            .setTitle("Skip Tutorial?")
            .setMessage("Are you sure you want to skip the tutorial?")
            .setView(layout)
            .setCancelable(false)
            .setPositiveButton("Yes", (dialog, which) -> {
                if (checkBox.isChecked()) {
                    SettingsManager.getInstance(this).setNeverShowTutorialAgain(true);
                }
                // Use the complete cleanup method
                skipTutorialCompletely();
            })
            .setNegativeButton("No", (dialog, which) -> startSpotlightTutorial())
            .show();
    }

    private void generateInitialEmails() {
        // Use the new EmailGenerator to create diverse email types based on current day
        int numEmails = dailyEmailQuota;
        
        for (int i = 0; i < numEmails; i++) {
            Email email = EmailGenerator.generateEmailForDay(gameManager.getCurrentDay());
            emailQueue.add(email);
        }
        
        // Ensure at least 2 emails always exist
        if (emailQueue.size() < 2) {
            emailQueue.add(EmailGenerator.generateRandomEmail());
            emailQueue.add(EmailGenerator.generateRandomEmail());
        }
    }

    private void initializeHaptics() {
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
    }

    private void triggerHaptics() {
        if (vibrator == null || !vibrator.hasVibrator()) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) vibrator.vibrate(VibrationEffect.createOneShot(50, VibrationEffect.DEFAULT_AMPLITUDE));
        else vibrator.vibrate(50);
    }

    private void hideSystemBars() {
        getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_FULLSCREEN | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY);
    }

    @Override
    protected void onResume() {
        super.onResume();
        enableFocusedMode();

        // Check if we're coming back from another activity (e.g., EmailCompositionActivity)
        // and need to handle UI auto-open
        TutorialManager.TutorialResumeData resumeData = TutorialManager.getSavedTutorialForResume();
        if (resumeData != null && resumeData.flow != TutorialFlow.EMAIL_GAME_TUTORIAL) {
            // Only handle non-email-game tutorials here (EmailCompositionActivity handles its own)
            handleTutorialAutoUIOpen(resumeData.flow);
        }

        // If the overlay was destroyed in onPause but we're still mid-tutorial (same Activity instance),
        // rebuild from memory + persisted step. Otherwise Continue / prefs-only snapshots also hydrate here.
        if (tutorialManager.isTutorialActive()
                && tutorialOverlayManager == null
                && !isWorkPhaseGuidedTutorialFinished()
                && (resumeData == null || resumeData.flow != TutorialFlow.EMAIL_GAME_TUTORIAL)) {
            if (currentTutorialFlow != null) {
                restoreTutorialOverlay();
            } else if (resumeData != null) {
                currentTutorialFlow = resumeData.flow;
                restoreTutorialOverlay();
            } else {
                TutorialFlow savedFlow = TutorialManager.getSavedTutorialFlowState();
                if (savedFlow != null) {
                    currentTutorialFlow = savedFlow;
                    restoreTutorialOverlay();
                }
            }
        }

        // --- Timer/Overlay Consistency ---
        if (shouldRunWorkDayTimer()) {
            startWorkDayTimer();
        } else {
            stopWorkDayTimer();
        }
    }
    
    /**
     * Auto-opens UI elements required for tutorial steps that need them.
     * For example, if a tutorial step requires viewing an email, automatically open the email.
     */
    private void handleTutorialAutoUIOpen(TutorialFlow flow) {
        if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            return;
        }
        switch (flow) {
            case EMAIL_REPLY_CHOICE:
            case EMAIL_MANUAL_SELECTED:
                if (emailSection == null || emailSection.getVisibility() != View.VISIBLE) {
                    openMaintenanceMonitor();
                    if (animationHandler != null) {
                        animationHandler.postDelayed(this::showEmailList, 650);
                    } else {
                        showEmailList();
                    }
                } else if (emailListView == null || emailListView.getVisibility() != View.VISIBLE) {
                    showEmailList();
                }
                break;

            case EMAIL_MONITOR_OPEN:
                if (emailSection == null || emailSection.getVisibility() != View.VISIBLE) {
                    openMaintenanceMonitor();
                }
                break;

            case EMAIL_INBOX_OPEN:
            case EMAIL_SELECT:
                if (emailSection == null || emailSection.getVisibility() != View.VISIBLE) {
                    openMaintenanceMonitor();
                    if (animationHandler != null) {
                        animationHandler.postDelayed(this::showEmailList, 650);
                    } else {
                        showEmailList();
                    }
                } else {
                    showEmailList();
                }
                break;

            case DOCUMENT_VIEW_OPEN:
            case DOCUMENT_VALIDATION_GUIDE:
            case DOCUMENT_DECISION_MADE:
            case DOCUMENT_EXIT:
                if (documentSection == null || documentSection.getVisibility() != View.VISIBLE
                        || (documentContentOverlay != null
                        && documentContentOverlay.getVisibility() != View.VISIBLE)) {
                    if (currentDocument == null) loadNextDocument();
                    openDocumentMonitor();
                }
                break;

            default:
                break;
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopWorkDayTimer();
        
        // Save tutorial state before destroying overlay to enable recovery on resume
        if (tutorialManager.isTutorialActive() && currentTutorialFlow != null) {
            int stepIndex = (tutorialOverlayManager != null && tutorialOverlayManager.isShowing())
                    ? tutorialOverlayManager.getCurrentStepIndex()
                    : TutorialManager.getSavedTutorialStepIndex();
            TutorialManager.saveTutorialProgressForResume(currentTutorialFlow, stepIndex);
        }
        
        // Destroy overlay and CLEAR gating state to prevent UI lock
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.destroy();
            tutorialOverlayManager = null;
        }
        
        // CRITICAL FIX: Clear tutorial gating state when overlay is destroyed
        // This prevents the "soft lock" where buttons don't respond after pause
        // even though there's no visible tutorial overlay
        tutorialActionGatingEnabled = false;
        tutorialGatedView = null;
        
        // Auto-save game state when activity is paused
        if (gameManager != null) {
            gameManager.saveGame(this);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        cancelShiftEndAutoHomeFallback();
        stopAndResetWorkDayTimer();
        mainHandler.removeCallbacksAndMessages(null);
        // Clean up profile handler to prevent memory leaks
        profileHandler.removeCallbacksAndMessages(null);
        // Clean up TV Static Transition view
        if (tvStaticTransition != null) {
            tvStaticTransition.stopNoise();
            tvStaticTransition.animate().cancel();
            tvStaticTransition = null;
        }

        if (gameManager != null && gameStateListener != null) {
            gameManager.removeListener(gameStateListener);
            gameStateListener = null;
        }
        
        // Clean up tutorial overlay
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.destroy();
            tutorialOverlayManager = null;
        }
        
        // Clean up radial menu overlay
        isRadialMenuShowing = false;
        if (radialMenuOverlay != null) {
            ViewGroup rootView = (ViewGroup) findViewById(android.R.id.content);
            if (rootView != null && radialMenuOverlay.getParent() != null) {
                rootView.removeView(radialMenuOverlay);
            }
            radialMenuOverlay = null;
        }
        
        // Clean up animations to prevent memory leaks
        if (documentAnimation != null) {
            documentAnimation.stop();
            documentAnimation = null;
        }
        if (documentReverseAnimation != null) {
            documentReverseAnimation.stop();
            documentReverseAnimation = null;
        }
        if (emailAnimation != null) {
            emailAnimation.stop();
            emailAnimation = null;
        }
        if (emailReverseAnimation != null) {
            emailReverseAnimation.stop();
            emailReverseAnimation = null;
        }
        
        // Clear references
        gameManager = null;
        tutorialManager = null;
    }

    // Radial Menu Functionality - Toggles from pause button location
    private void toggleRadialMenu() {
        if (isRadialMenuShowing && radialMenuOverlay != null) {
            hideRadialMenu();
        } else {
            showRadialMenu();
        }
    }
    
    private void showRadialMenu() {
        // Prevent pause menu during/after shift end
        if (shiftEndHandled || gameManager.isGameOver()) {
            return;
        }

        if (gameManager != null) {
            gameManager.saveGame(this);
        }

        if (isRadialMenuShowing && radialMenuOverlay != null) {
            return;
        }

        // Mark paused before stopping the clock so onResume() never restarts the timer while pausing.
        isRadialMenuShowing = true;
        stopWorkDayTimer();

        radialMenuOverlay = LayoutInflater.from(this).inflate(R.layout.dialog_pause_menu, null);
        
        View dimBackground = radialMenuOverlay.findViewById(R.id.dimBackground);
        androidx.constraintlayout.widget.ConstraintLayout pauseContainer = radialMenuOverlay.findViewById(R.id.pauseContainer);
        
        Button btnResume = radialMenuOverlay.findViewById(R.id.btnResume);
        Button btnRestart = radialMenuOverlay.findViewById(R.id.btnRestart);
        Button btnSettings = radialMenuOverlay.findViewById(R.id.btnSettings);
        Button btnMainMenu = radialMenuOverlay.findViewById(R.id.btnMainMenu);
        
        // Add overlay to root view and ensure it's on top layer
        ViewGroup rootView = (ViewGroup) findViewById(android.R.id.content);
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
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
        pauseContainer.setTranslationX(300f);
        
        pauseContainer.animate()
                .alpha(1f)
                .translationX(0f)
                .setDuration(400)
                .setInterpolator(new DecelerateInterpolator())
                .start();
                
        // Sequentially animate icons
        animateIconEntrance(btnResume, 100);
        animateIconEntrance(btnRestart, 150);
        animateIconEntrance(btnSettings, 200);
        animateIconEntrance(btnMainMenu, 250);
        
        // Setup click listeners
        btnResume.setOnClickListener(v -> {
            hideRadialMenu();
            if (shouldResumeWorkDayTimerAfterClosingPause()) {
                startWorkDayTimer();
            }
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
            // Save tutorial progress if active (atomic save)
            if (tutorialManager.isTutorialActive() && currentTutorialFlow != null) {
                int stepIndex = (tutorialOverlayManager != null && tutorialOverlayManager.isShowing())
                        ? tutorialOverlayManager.getCurrentStepIndex()
                        : TutorialManager.getSavedTutorialStepIndex();
                TutorialManager.saveTutorialProgressForResume(currentTutorialFlow, stepIndex);
            }
            // Save game progress
            if (gameManager != null) {
                gameManager.saveGame(WorkPhaseActivity.this);
            }
            // --- FIX: Stop work day timer when exiting to main menu ---
            stopWorkDayTimer();
            // Navigate to main menu
            quitToMainMenu();
        });
    }
    
    private void hideRadialMenu() {
        if (radialMenuOverlay == null) {
            isRadialMenuShowing = false;
            return;
        }
        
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
                .translationX(300f)
                .setDuration(350)
                .setInterpolator(new AccelerateInterpolator())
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
                .setInterpolator(new OvershootInterpolator(1.2f))
                .start();
    }
    
    private void animateIconExit(View icon, long delay) {
        icon.animate()
                .alpha(0f)
                .scaleX(0.5f)
                .scaleY(0.5f)
                .setDuration(200)
                .setStartDelay(delay)
                .setInterpolator(new AccelerateInterpolator())
                .start();
    }
    
    private void removeOverlay(View overlayView) {
        if (overlayView != null && overlayView.getParent() != null) {
            ((ViewGroup) overlayView.getParent()).removeView(overlayView);
        }
    }

    private void restartDay() {
        // 1. Reset game state for the day using GameManager
        gameManager.resetDay();

        // 2. Reset local UI and state
        documentsProcessed = 0;
        emailsProcessed = 0;
        mistakesMade = 0;
        gameManager.clearEmailQueue();
        generateInitialEmails();
        loadNextDocument();
        updateStatusBar();
        updateAiChargesDisplay();

        if (documentSection.getVisibility() == View.VISIBLE) {
            closeDocumentMonitor();
        }
        if (emailSection.getVisibility() == View.VISIBLE) {
            closeMaintenanceMonitor();
        }

        stopAndResetWorkDayTimer();
        startWorkDayTimer();

        // Close the pause menu
        if (isRadialMenuShowing) {
            toggleRadialMenu();
        }

        Toast.makeText(this, "Day has been restarted.", Toast.LENGTH_SHORT).show();
    }

    private void quitToMainMenu() {
        Intent intent = new Intent(this, MainActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
        startActivity(intent);
        finish();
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

    private void notifyTutorialEmailProcessed() {
        if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            tutorialOverlayManager.onActionPerformed(TutorialAction.EMAIL_PROCESSED);
        }
        if (tutorialManager.isWaitingForAction(TutorialAction.EMAIL_PROCESSED)) {
            tutorialManager.advanceToNextStep();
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
                    | View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                    | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                    | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                    | View.SYSTEM_UI_FLAG_LAYOUT_STABLE;
            decorView.setSystemUiVisibility(uiOptions);
        }
        
        // Enforce focused mode when dialog shows
        settingsDialog.setOnShowListener(dialog -> {
            enableFocusedMode();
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
}