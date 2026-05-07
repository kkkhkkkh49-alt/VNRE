package com.example.vnre;

import android.app.AlertDialog;
import android.content.Context;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.AnimationDrawable;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.FrameLayout;
import android.view.MotionEvent;
import android.view.animation.AccelerateDecelerateInterpolator;
import android.view.animation.AccelerateInterpolator;
import android.view.animation.DecelerateInterpolator;
import android.view.animation.OvershootInterpolator;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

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
    private int dailyDocumentQuota;
    private int dailyEmailQuota;

    private Handler workDayHandler;
    private Runnable workDayRunnable;
    private static final long TICK_INTERVAL_MS = 1000; // 1 second ticks for better precision
    private static final float TIME_INCREMENT_PER_TICK = 0.0033f; // 1 second = 0.0033 minutes (5 min = 300 seconds)
    private static final float ENERGY_DRAIN_PER_TICK = 0.33f; // Drain energy over 5 minutes instead of 8 hours
    private static final int WORK_END_HOUR = 10;

    private Vibrator vibrator;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_work_phase);

        // Enable focused mode - hide system UI
        enableFocusedMode();

        gameManager = GameManager.getInstance();
        TutorialManager.init(this);
        tutorialManager = TutorialManager.getInstance();
        random = new Random();
        emailQueue = new ArrayList<>();
        generateInitialEmails();

        dailyDocumentQuota = 2 + (gameManager.getCurrentDay() / 2); // Reduced for 5 minute gameplay
        dailyEmailQuota = 1 + (gameManager.getCurrentDay() / 3); // Reduced for 5 minute gameplay

        initializeViews();
        initializeHaptics();
        setupClickListeners();
        initializeAnimations();

        hideSystemBars();
        loadNextDocument();
        updateStatusBar();
        updateAiChargesDisplay();

        System.out.println("=== CREATING WORK PHASE ===");
        System.out.println("Tutorial active: " + tutorialManager.isTutorialActive());
        System.out.println("Tutorial completed before: " + gameManager.isTutorialCompleted());
        System.out.println("Current day: " + gameManager.getCurrentDay());
        
        if (tutorialManager.isTutorialActive()) {
            System.out.println("Tutorial is active - NOT starting timer");
            if (gameManager.isTutorialCompleted()) {
                // Tutorial completed before, ask if they want to skip
                showSkipTutorialConfirmationDialog();
            } else {
                // First time playing tutorial
                startSpotlightTutorial();
            }
        } else {
            System.out.println("Tutorial not active - starting timer");
            startWorkDayTimer();
        }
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

        btnCoffeeBreak.setOnClickListener(v -> launchCoffeeBreak());
        btnPause.setOnClickListener(v -> toggleRadialMenu());
    }

    private void setupClickListeners() {
        btnViewDocument.setOnClickListener(v -> openDocumentMonitor());
        btnViewEmail.setOnClickListener(v -> openMaintenanceMonitor());
        btnApprove.setOnClickListener(v -> processDocumentDecision(true));
        btnReject.setOnClickListener(v -> processDocumentDecision(false));
        btnExitMonitor.setOnClickListener(v -> closeDocumentMonitor());
        btnExitMaintenance.setOnClickListener(v -> closeMaintenanceMonitor());
        
        // Email View listeners (inside maintenance panel)
        btnCheckAttachment.setOnClickListener(v -> checkAttachment());
        btnAiReply.setOnClickListener(v -> handleAiReply());
        btnManualReply.setOnClickListener(v -> handleManualReply());
        btnBackToMaintenance.setOnClickListener(v -> closeEmailView());
        btnBackToMain.setOnClickListener(v -> showMainMaintenanceView());
        btnOpenInbox.setOnClickListener(v -> showEmailList());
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
        if (currentDocument == null) return;
        boolean isCorrect = (isApproved == currentDocument.isValid());
        documentsProcessed++;
        if (isCorrect) gameManager.setMoney(gameManager.getMoney() + 10);
        else {
            gameManager.setMoney(gameManager.getMoney() - 5);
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

        if (gameManager.isGameOver()) handleGameOver();
        else new Handler().postDelayed(this::loadNextDocument, 300);
    }

    private void loadNextDocument() {
        currentDocument = DocumentGenerator.generateNextDocument(gameManager.getCurrentDay());
        tvApplicantName.setText("NAME: " + currentDocument.getApplicantName());
        tvDate.setText("DATE: " + currentDocument.getDate());
        tvIdNumber.setText("ID: " + currentDocument.getIdNumber());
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
                emailItem.setOnClickListener(v -> openEmailDirect(emailToOpen));
                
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
                gameManager.setMoney(gameManager.getMoney() - currentViewingEmail.getPenaltyAmount());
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
            
            // Remove email from queue and mark as processed
            emailQueue.remove(currentViewingEmail);
            emailsProcessed++;
            updateInboxCount();
            notifyTutorialEmailProcessed();
        } else {
            Toast.makeText(this, "No Charges Left", Toast.LENGTH_SHORT).show();
            
            // Manual handling - check if player missed phishing
            if (currentViewingEmail.isPhishing() && !currentViewingEmail.isPhishingDetected()) {
                gameManager.setMoney(gameManager.getMoney() - currentViewingEmail.getPenaltyAmount());
                gameManager.modifySanity(-20);
                Toast.makeText(this, "Phishing missed! -$" + currentViewingEmail.getPenaltyAmount(), Toast.LENGTH_LONG).show();
            }
        }
        
        // Remove email from queue and mark as processed
        emailQueue.remove(currentViewingEmail);
        emailsProcessed++;
        updateInboxCount();
        notifyTutorialEmailProcessed();

        closeEmailView();
    }
    
    /**
     * Handles manual reply - launches full email composition gameplay
     */
    private void handleManualReply() {
        if (currentViewingEmail == null) return;
        
        stopWorkDayTimer();
        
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
                    
                    // Calculate rewards/penalties
                    int baseMoney = score / 10;
                    int urgentBonus = pendingReplyEmail.isUrgent() ? 20 : 0;
                    int phishingPenalty = 0;
                    int sanityChange = 0;
                    
                    // Handle phishing detection through composition gameplay
                    if (pendingReplyEmail.isPhishing() && !phishingDetected) {
                        phishingPenalty = pendingReplyEmail.getPenaltyAmount();
                        sanityChange = -20;
                        gameManager.setMoney(gameManager.getMoney() - phishingPenalty);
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
                        gameManager.setMoney(gameManager.getMoney() + totalMoney);
                    }
                    
                    // Build feedback message
                    StringBuilder feedback = new StringBuilder();
                    feedback.append("Email replied! Score: ").append(score);
                    if (urgentBonus > 0) feedback.append(" (Urgent +$").append(urgentBonus).append(")");
                    if (baseMoney > 0) feedback.append(" (+$").append(baseMoney).append(")");
                    
                    Toast.makeText(this, feedback.toString(), Toast.LENGTH_SHORT).show();
                }
                
                closeEmailView();
            } else {
                // Cancelled or failed - email stays in queue
                Toast.makeText(this, "Reply cancelled - email remains in inbox", Toast.LENGTH_SHORT).show();
            }
            
            // Clear pending reference
            pendingReplyEmail = null;
            
            // Resume timer
            startWorkDayTimer();
            updateStatusBar();
        }
    }

    private void updateStatusBar() {
        tvSanity.setText(String.format("SANITY: %.0f%%", gameManager.getSanity()));
        tvMoney.setText(String.format("$%d", gameManager.getMoney()));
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
        stopWorkDayTimer();
        startActivity(new Intent(this, CoffeeBreakActivity.class));
        overridePendingTransition(R.anim.slide_in_right, R.anim.fade_out);
    }

    private void startWorkDayTimer() {
        System.out.println("=== STARTING WORK DAY TIMER ===");
        stopWorkDayTimer();
        workDayHandler = new Handler();
        workDayRunnable = new Runnable() {
            @Override
            public void run() {
                float cur = gameManager.getTimeOfDay();
                gameManager.setTimeOfDay(cur + TIME_INCREMENT_PER_TICK);
                gameManager.modifyEnergy(-ENERGY_DRAIN_PER_TICK);
                
                // Decrease sanity if energy drops below 50%
                if (gameManager.getEnergy() < 50.0f) {
                    gameManager.modifySanity(-0.01f);
                }
                
                // Update urgent email time limits
                updateUrgentEmailTimers();
                
                updateStatusBar();

                if (gameManager.isGameOver()) handleGameOver();
                else if (gameManager.getTimeOfDay() >= WORK_END_HOUR) finishDay();
                else workDayHandler.postDelayed(this, TICK_INTERVAL_MS);
                
                System.out.println("Timer tick executed - New time: " + gameManager.getTimeOfDay());
            }
        };
        workDayHandler.post(workDayRunnable);
        System.out.println("Work timer posted to handler");
    }
    
    /**
     * Update time remaining for urgent emails and apply penalties if time runs out
     */
    private void updateUrgentEmailTimers() {
        float timeIncrementMinutes = TIME_INCREMENT_PER_TICK * 60; // Convert hours to minutes
        
        for (Email email : emailQueue) {
            if (email.isUrgent() && email.getTimeRemainingMinutes() > 0) {
                email.setTimeRemainingMinutes(email.getTimeRemainingMinutes() - timeIncrementMinutes);
                
                // If time runs out, apply penalty
                if (email.getTimeRemainingMinutes() <= 0) {
                    gameManager.setMoney(gameManager.getMoney() - email.getPenaltyAmount());
                    gameManager.modifySanity(-10);
                    Toast.makeText(this, "Urgent email timeout! -$" + email.getPenaltyAmount(), Toast.LENGTH_LONG).show();
                    email.setTimeRemainingMinutes(0); // Prevent multiple penalties
                }
            }
        }
    }

    private void stopWorkDayTimer() {
        System.out.println("=== STOPPING WORK DAY TIMER ===");
        if (workDayHandler != null) {
            workDayHandler.removeCallbacks(workDayRunnable);
            System.out.println("Timer callbacks removed");
        }
    }

    private void finishDay() {
        float pay = Math.max(0, 100 - (mistakesMade * 5));
        gameManager.setMoney(gameManager.getMoney() + (int) pay);
        
        // Auto-save game progress
        gameManager.saveGame(this);
        
        new AlertDialog.Builder(this)
            .setTitle("Shift Complete")
            .setMessage("Base Pay: $100\nPenalties: -$" + (mistakesMade * 5) + "\n\nTotal: $" + pay)
            .setCancelable(false)
            .setPositiveButton("Go Home", (d, w) -> {
                Intent intent = new Intent(this, HomeActivity.class);
                intent.setFlags(Intent.FLAG_ACTIVITY_CLEAR_TOP | Intent.FLAG_ACTIVITY_NEW_TASK);
                startActivity(intent);
                finish();
            }).show();
    }

    private void handleGameOver() {
        stopWorkDayTimer();
        new AlertDialog.Builder(this)
            .setTitle("TERMINATED")
            .setMessage("You failed to meet corporate standards.")
            .setCancelable(false)
            .setPositiveButton("Restart", (d, w) -> {
                gameManager.resetGame();
                recreate();
            }).show();
    }

    private void startSpotlightTutorial() {
        tutorialOverlayManager = new TutorialOverlayManager(this);
        int screenH = getResources().getDisplayMetrics().heightPixels;

        // Helper: compute text position based on target view Y coordinate
        java.util.function.Function<Integer, TutorialStepData.TextPosition> computePos = id -> {
            View v = findViewById(id);
            if (v == null) return TutorialStepData.TextPosition.AUTO;
            int[] loc = new int[2];
            v.getLocationOnScreen(loc);
            return (loc[1] < screenH / 2) ? TutorialStepData.TextPosition.BOTTOM : TutorialStepData.TextPosition.TOP;
        };

        // Step 1: Document processing — requires player to actually stamp a document
        tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnViewDocument,
                        getString(R.string.tutorial_work_document_message))
                .title(getString(R.string.tutorial_work_document_title))
                .shape(TutorialStepData.SpotlightShape.ROUNDED_RECT)
                .position(computePos.apply(R.id.btnViewDocument))
                .paddingDp(16f)
                .typewriterDelayMs(25L)
                .allowSkip(true)
                .requiredAction(TutorialAction.DOCUMENT_PROCESSED)
                .build());

        // Step 2: Sanity meter
        tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.tvSanity,
                        getString(R.string.tutorial_work_sanity_message))
                .title(getString(R.string.tutorial_work_sanity_title))
                .shape(TutorialStepData.SpotlightShape.ROUNDED_RECT)
                .position(computePos.apply(R.id.tvSanity))
                .paddingDp(8f)
                .typewriterDelayMs(25L)
                .allowSkip(true)
                .build());

        // Step 3: Email communications — requires player to handle an email
        tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.btnViewEmail,
                        getString(R.string.tutorial_work_email_message))
                .title(getString(R.string.tutorial_work_email_title))
                .shape(TutorialStepData.SpotlightShape.ROUNDED_RECT)
                .position(computePos.apply(R.id.btnViewEmail))
                .paddingDp(16f)
                .typewriterDelayMs(25L)
                .allowSkip(true)
                .requiredAction(TutorialAction.EMAIL_PROCESSED)
                .build());

        // Step 4: Clock / time management
        tutorialOverlayManager.addStep(TutorialStepData.builder(R.id.tvClock,
                        getString(R.string.tutorial_work_clock_message))
                .title(getString(R.string.tutorial_work_clock_title))
                .shape(TutorialStepData.SpotlightShape.ROUNDED_RECT)
                .position(computePos.apply(R.id.tvClock))
                .paddingDp(8f)
                .typewriterDelayMs(30L)
                .allowSkip(true)
                .build());

        tutorialOverlayManager
                .setOnTutorialCompleteListener(() -> {
                    tutorialManager.advanceToNextStep();
                    startWorkDayTimer();
                })
                .setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
                    @Override
                    public void onStepShown(int stepIndex, TutorialStepData step) {
                        // Timer stays paused while tutorial steps show
                    }

                    @Override
                    public void onStepAdvanced(int stepIndex) {
                        // Step advanced
                    }
                })
                .start();
    }

    private void showSkipTutorialConfirmation() {
        new AlertDialog.Builder(this)
            .setTitle("Skip Tutorial?")
            .setMessage("Are you sure you want to skip the tutorial?")
            .setPositiveButton("Yes", (d, w) -> {
                tutorialManager.skip();
                if (tutorialOverlayManager != null) {
                    tutorialOverlayManager.dismiss(true);
                }
                startWorkDayTimer();
                Toast.makeText(this, "Tutorial Skipped", Toast.LENGTH_SHORT).show();
            })
            .setNegativeButton("No", null)
            .show();
    }

    private void showSkipTutorialConfirmationDialog() {
        new AlertDialog.Builder(this)
            .setTitle("Skip Tutorial?")
            .setMessage("Are you sure you want to skip the tutorial?")
            .setCancelable(false)
            .setPositiveButton("Yes", (dialog, which) -> {
                tutorialManager.skip();
                if (tutorialOverlayManager != null) {
                    tutorialOverlayManager.dismiss(true);
                }
                startWorkDayTimer();
                Toast.makeText(this, "Tutorial Skipped", Toast.LENGTH_SHORT).show();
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
        if (!tutorialManager.isTutorialActive() && (tutorialOverlayManager == null || !tutorialOverlayManager.isShowing())) {
            startWorkDayTimer();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        stopWorkDayTimer();
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.destroy();
            tutorialOverlayManager = null;
        }
        // Auto-save game state when activity is paused
        if (gameManager != null) {
            gameManager.saveGame(this);
        }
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
        stopWorkDayTimer();
        isRadialMenuShowing = true;

        radialMenuOverlay = LayoutInflater.from(this).inflate(R.layout.dialog_pause_menu, null);
        
        View dimBackground = radialMenuOverlay.findViewById(R.id.dimBackground);
        androidx.constraintlayout.widget.ConstraintLayout pauseContainer = radialMenuOverlay.findViewById(R.id.pauseContainer);
        
        Button btnResume = radialMenuOverlay.findViewById(R.id.btnResume);
        Button btnRestart = radialMenuOverlay.findViewById(R.id.btnRestart);
        Button btnSettings = radialMenuOverlay.findViewById(R.id.btnSettings);
        Button btnMainMenu = radialMenuOverlay.findViewById(R.id.btnMainMenu);
        
        FrameLayout.LayoutParams params = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT,
                FrameLayout.LayoutParams.MATCH_PARENT
        );
        addContentView(radialMenuOverlay, params);
        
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
        animateIconEntrance(btnSettings, 150);
        animateIconEntrance(btnMainMenu, 200);
        animateIconEntrance(btnRestart, 250);
        
        // Setup click listeners
        btnResume.setOnClickListener(v -> {
            hideRadialMenu();
            startWorkDayTimer();
        });
        
        btnRestart.setOnClickListener(v -> {
            hideRadialMenu();
            restartDay();
        });
        
        btnSettings.setOnClickListener(v -> {
            hideRadialMenu();
            Intent intent = new Intent(this, MainActivity.class);
            intent.putExtra("open_settings", true);
            startActivity(intent);
        });
        
        btnMainMenu.setOnClickListener(v -> {
            hideRadialMenu();
            quitToMainMenu();
        });
    }
    
    private void hideRadialMenu() {
        if (radialMenuOverlay == null) return;
        
        View dimBackground = radialMenuOverlay.findViewById(R.id.dimBackground);
        androidx.constraintlayout.widget.ConstraintLayout pauseContainer = radialMenuOverlay.findViewById(R.id.pauseContainer);
        
        Button btnResume = radialMenuOverlay.findViewById(R.id.btnResume);
        Button btnRestart = radialMenuOverlay.findViewById(R.id.btnRestart);
        Button btnSettings = radialMenuOverlay.findViewById(R.id.btnSettings);
        Button btnMainMenu = radialMenuOverlay.findViewById(R.id.btnMainMenu);

        dimBackground.animate().alpha(0f).setDuration(300).start();
        
        // Animate icons out sequentially (reverse order)
        animateIconExit(btnRestart, 0);
        animateIconExit(btnMainMenu, 50);
        animateIconExit(btnSettings, 100);
        animateIconExit(btnResume, 150);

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
        gameManager.setTimeOfDay(9.0f);
        gameManager.setEnergy(100.0f);
        documentsProcessed = 0;
        emailsProcessed = 0;
        mistakesMade = 0;
        startWorkDayTimer();
        updateStatusBar();
        Toast.makeText(this, "Day Restarted", Toast.LENGTH_SHORT).show();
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
}
