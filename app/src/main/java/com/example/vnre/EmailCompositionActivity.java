package com.example.vnre;

import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipDescription;
import android.content.Intent;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Point;
import android.graphics.Typeface;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.util.TypedValue;
import android.view.DragEvent;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Button;
import android.widget.GridLayout;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Email Composition Activity - Fill in the Blanks Gameplay:
 * - Drag and drop words to fill blanks in email templates
 * - AI auto-complete feature
 * - Word bank with multiple choice options
 * - Scoring based on correct word choices
 */
public class EmailCompositionActivity extends AppCompatActivity {
    
    // UI Components
    private LinearLayout emailTemplateContainer;
    private GridLayout wordBankContainer;
    private TextView tvSender;
    private TextView tvSubject;
    private TextView tvBlanksFilled;
    private TextView tvAiCharges;
    private Button btnSendEmail;
    private Button btnAiAssist;
    private Button btnClearBlanks;
    private Button btnBack;
    
    // Game data
    private Email currentEmail;
    private List<BlankSlot> blankSlots = new ArrayList<>();
    private List<String> wordBank = new ArrayList<>();
    private String[] correctAnswers;
    private int filledBlanksCount = 0;
    private int totalBlanks = 5;
    private int aiAssistCount = 3;
    private boolean isAiAssisted = false;
    private long startTime;
    private int timeLimitSeconds = 60; // Reduced for 5-minute gameplay
    private long timeRemaining;
    private Timer timer;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    
    // Reply mode
    private boolean isReplyMode = false;
    private boolean phishingDetected = false;

    // Tutorial overlay
    private TutorialOverlayManager tutorialOverlayManager;

    /** Composition countdown is frozen while the guided overlay is showing */
    private boolean compositionTimerPausedForTutorial;

    /** Set when the email-game overlay is finished or skipped so {@link #onPause} does not re-save it. */
    private boolean emailGameTutorialFinished;

    /** True while the guided drag-and-drop tutorial is active for this composition session. */
    private boolean emailGameGuidedSession;

    /** Guided send finished wrap-up overlays; Back returns results to work phase. */
    private boolean pendingReturnToWorkAfterTutorial;

    private String pendingResultResponse;
    private int pendingResultScore;
    private boolean pendingResultsReady;

    /** Inclusive upper bound for persisted step indices ({@code 0 … EMAIL_GAME_TUTORIAL_LAST_STEP_INDEX}). */
    private static final int EMAIL_GAME_TUTORIAL_LAST_STEP_INDEX = 6;

    // Email templates for different tones
    private EmailTemplate currentTemplate;
    
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_email_composition);

        // Enable focused mode - hide system UI
        enableFocusedMode();

        // Get current email from intent
        getCurrentEmail();

        // Get reply mode parameters
        getReplyModeParams();

        // Initialize UI
        initializeUI();

        // Setup listeners
        setupListeners();

        if (!tryStartEmailCompositionTutorialFromSavedState()) {
            startCompositionTimerIfEligible();
        }
    }

    private boolean tryStartEmailCompositionTutorialFromSavedState() {
        if (SettingsManager.getInstance(this).isNeverShowTutorialAgain()
                || TutorialManager.isEmailGameTutorialComplete()) {
            TutorialManager.clearEmailGameTutorialPendingState();
            return false;
        }

        TutorialManager.TutorialResumeData resumeData = TutorialManager.getSavedTutorialForResume();
        if (resumeData != null && resumeData.flow == TutorialFlow.EMAIL_GAME_TUTORIAL) {
            pauseCompositionTimerForTutorial();
            beginEmailGameTutorial(clampEmailTutorialStep(resumeData.stepIndex));
            return true;
        }
        TutorialFlow savedFlow = TutorialManager.getSavedTutorialFlowState();
        if (savedFlow == TutorialFlow.EMAIL_GAME_TUTORIAL) {
            pauseCompositionTimerForTutorial();
            beginEmailGameTutorial(0);
            TutorialManager.clearTutorialFlowState();
            return true;
        }
        return false;
    }

    private static int clampEmailTutorialStep(int stepIndex) {
        return Math.max(0, Math.min(stepIndex, EMAIL_GAME_TUTORIAL_LAST_STEP_INDEX));
    }

    private void pauseCompositionTimerForTutorial() {
        compositionTimerPausedForTutorial = true;
        cancelCompositionTimer();
    }

    private void resumeCompositionTimerAfterTutorial() {
        compositionTimerPausedForTutorial = false;
        startCompositionTimerIfEligible();
    }

    private void cancelCompositionTimer() {
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }

    /**
     * Starts the countdown once gameplay actually matters (tutorial finished / skipped).
     */
    private void startCompositionTimerIfEligible() {
        if (compositionTimerPausedForTutorial) {
            return;
        }
        if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            return;
        }
        if (timer != null) {
            return;
        }
        timer = new Timer();
        timer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                mainHandler.post(() -> {
                    timeRemaining--;
                    if (timeRemaining <= 0) {
                        cancelCompositionTimer();
                        Toast.makeText(EmailCompositionActivity.this, "Time's up!", Toast.LENGTH_LONG).show();
                        finish();
                    }
                });
            }
        }, 1000, 1000);
    }

    private void notifyEmailTutorial(@NonNull TutorialAction action) {
        if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
            tutorialOverlayManager.onActionPerformed(action);
        }
    }

    private void beginEmailGameTutorial(int startStepIndex) {
        emailGameGuidedSession = true;
        tutorialOverlayManager = new TutorialOverlayManager(this);
        buildEmailGameTutorialSteps(tutorialOverlayManager);
        tutorialOverlayManager
                .setOnTutorialCompleteListener(() -> {
                    tutorialOverlayManager = null;
                    resumeCompositionTimerAfterTutorial();
                })
                .setOnTutorialStepListener(new TutorialOverlayManager.OnTutorialStepListener() {
                    @Override
                    public void onStepShown(int index, TutorialStepData step) {
                        TutorialManager.saveTutorialProgressForResume(TutorialFlow.EMAIL_GAME_TUTORIAL, index);
                    }

                    @Override
                    public void onStepAdvanced(int index) {
                        TutorialManager.saveTutorialProgressForResume(TutorialFlow.EMAIL_GAME_TUTORIAL, index + 1);
                    }
                });
        if (startStepIndex <= 0) {
            tutorialOverlayManager.start();
        } else {
            tutorialOverlayManager.startFrom(clampEmailTutorialStep(startStepIndex));
        }
    }

    /** Skip control invoked from {@link TutorialOverlayManager}. */
    public void skipEmailCompositionTutorial() {
        emailGameTutorialFinished = true;
        emailGameGuidedSession = false;
        pendingReturnToWorkAfterTutorial = false;
        pendingResultsReady = false;
        compositionTimerPausedForTutorial = false;
        TutorialManager.markEmailGameTutorialCompleteForWorkPhase();
        if (tutorialOverlayManager != null) {
            tutorialOverlayManager.dismiss(true);
        }
        tutorialOverlayManager = null;
        resumeCompositionTimerAfterTutorial();
    }

    private void buildEmailGameTutorialSteps(@NonNull TutorialOverlayManager mgr) {
        mgr.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_game_intro))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .typewriterDelayMs(12L)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.wordBankContainer, getString(R.string.tutorial_email_game_wordbank))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.LEFT)
                .typewriterDelayMs(12L)
                .allowSkip(true)
                .paddingDp(8f)
                .requiredAction(TutorialAction.NONE)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.emailTemplateContainer, getString(R.string.tutorial_email_game_drag_action))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.AUTO)
                .typewriterDelayMs(12L)
                .allowSkip(true)
                .paddingDp(8f)
                .spotlightUnion(R.id.wordBankContainer, R.id.emailTemplateContainer)
                .requiredAction(TutorialAction.EMAIL_GAME_DRAG_BANK_TO_EMPTY)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.emailTemplateContainer, getString(R.string.tutorial_email_game_swap))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.AUTO)
                .typewriterDelayMs(12L)
                .allowSkip(true)
                .paddingDp(8f)
                .spotlightUnion(R.id.wordBankContainer, R.id.emailTemplateContainer)
                .requiredAction(TutorialAction.EMAIL_GAME_SWAP_OR_REPLACE_BLANK)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.wordBankContainer, getString(R.string.tutorial_email_game_return))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.LEFT)
                .typewriterDelayMs(12L)
                .allowSkip(true)
                .paddingDp(8f)
                .spotlightUnion(R.id.wordBankContainer, R.id.emailTemplateContainer)
                .requiredAction(TutorialAction.EMAIL_GAME_RETURN_WORD_TO_BANK)
                .build());

        mgr.addStep(TutorialStepData.builder(R.id.btnClearBlanks, getString(R.string.tutorial_email_game_clear))
                .dimMode(true)
                .position(TutorialStepData.TextPosition.TOP)
                .typewriterDelayMs(12L)
                .allowSkip(true)
                .paddingDp(10f)
                .requiredAction(TutorialAction.EMAIL_GAME_CLEAR_BLANKS)
                .build());

        mgr.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_game_finish))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.TOP)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());
    }

    /** After the email results popup: training complete, then return-to-work hint. */
    private void showPostSendTutorialChain() {
        pauseCompositionTimerForTutorial();
        tutorialOverlayManager = new TutorialOverlayManager(this);
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_email_complete))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());
        tutorialOverlayManager.addStep(TutorialStepData.builderNoTarget(getString(R.string.tutorial_back_to_main))
                .dimMode(false)
                .position(TutorialStepData.TextPosition.CENTER)
                .allowSkip(true)
                .requiredAction(TutorialAction.NONE)
                .build());
        tutorialOverlayManager.setOnTutorialCompleteListener(() -> {
            tutorialOverlayManager = null;
            emailGameTutorialFinished = true;
            emailGameGuidedSession = false;
            pendingReturnToWorkAfterTutorial = true;
        });
        tutorialOverlayManager.start();
    }

    /** Returns to work phase without a second sent-email dialog; tutorial already confirmed send. */
    private void returnGuidedResultsToWorkPhase() {
        int correctCount = 0;
        for (int i = 0; i < blankSlots.size(); i++) {
            BlankSlot slot = blankSlots.get(i);
            if (slot.isFilled && slot.getFilledWord().equalsIgnoreCase(correctAnswers[i])) {
                correctCount++;
            }
        }
        String response = pendingResultResponse != null ? pendingResultResponse : "";
        if (currentEmail != null && currentEmail.isPhishing()) {
            phishingDetected = response.toLowerCase().contains("phishing")
                    || response.toLowerCase().contains("suspicious")
                    || response.toLowerCase().contains("report");
        }
        int timeSpent = Math.max(0, timeLimitSeconds - (int) timeRemaining);
        Intent resultIntent = new Intent();
        resultIntent.putExtra("email_score", pendingResultScore);
        resultIntent.putExtra("email_completed", true);
        resultIntent.putExtra("correct_answers", correctCount);
        resultIntent.putExtra("total_blanks", totalBlanks);
        resultIntent.putExtra("time_spent", timeSpent);
        resultIntent.putExtra("ai_assisted", isAiAssisted);
        resultIntent.putExtra("response_text", response);
        resultIntent.putExtra("phishing_detected", phishingDetected);
        resultIntent.putExtra("is_reply_mode", isReplyMode);
        setResult(RESULT_OK, resultIntent);
        pendingResultsReady = false;
        finish();
    }

    private void getCurrentEmail() {
        Intent intent = getIntent();
        if (intent != null && intent.hasExtra("email_data")) {
            currentEmail = (Email) intent.getSerializableExtra("email_data");
        }
        
        if (currentEmail == null) {
            currentEmail = new Email();
            currentEmail.setSubject("Urgent: System Maintenance Required");
            currentEmail.setSender("tech_support@company.com");
            currentEmail.setContent("We need immediate assistance with server maintenance.");
            currentEmail.setUrgent(true);
        }
    }
    
    private void getReplyModeParams() {
        Intent intent = getIntent();
        if (intent != null) {
            isReplyMode = intent.getBooleanExtra("reply_mode", false);
        }
    }
    
    private void initializeUI() {
        startTime = System.currentTimeMillis();
        timeRemaining = timeLimitSeconds;
        
        // Initialize UI components
        emailTemplateContainer = findViewById(R.id.emailTemplateContainer);
        wordBankContainer = findViewById(R.id.wordBankContainer);
        tvSender = findViewById(R.id.tvSender);
        tvSubject = findViewById(R.id.tvSubject);
        tvBlanksFilled = findViewById(R.id.tvBlanksFilled);
        tvAiCharges = findViewById(R.id.tvAiCharges);
        btnSendEmail = findViewById(R.id.btnSendEmail);
        btnAiAssist = findViewById(R.id.btnAiAssist);
        btnClearBlanks = findViewById(R.id.btnClearBlanks);
        btnBack = findViewById(R.id.btnBack);
        
        // Update email info
        if (currentEmail != null) {
            tvSender.setText("From: " + currentEmail.getSender());
            tvSubject.setText("Subject: " + currentEmail.getSubject());
        }
        
        // Create email template with blanks
        createEmailTemplate();
        
        // Update UI counters
        updateBlanksCounter();
        tvAiCharges.setText("AI: " + aiAssistCount + "/3");
    }
    
    private void createEmailTemplate() {
        // Select template based on email type
        if (currentEmail.isUrgent()) {
            setupUrgentTemplate();
        } else if (currentEmail.isPhishing()) {
            setupPhishingTemplate();
        } else if (currentEmail.hasAttachment()) {
            setupAttachmentTemplate();
        } else {
            setupStandardTemplate();
        }
    }
    
    private void setupStandardTemplate() {
        // Template: "Thank you for your email about ______. I will ______ this matter and ______ you with an update ______. Please let me know if you need ______ assistance."
        String[] templateParts = {
            "Thank you for your email about ",
            ". I will ",
            " this matter and ",
            " you with an update ",
            ". Please let me know if you need ",
            " assistance."
        };
        
        correctAnswers = new String[]{"the project", "review", "contact", "shortly", "any further"};
        
        // Create word bank with correct answers + distractors
        wordBank.clear();
        wordBank.addAll(Arrays.asList(correctAnswers));
        wordBank.addAll(Arrays.asList("the meeting", "investigate", "email", "tomorrow", "immediate"));
        wordBank.addAll(Arrays.asList("your request", "process", "inform", "soon", "additional"));
        Collections.shuffle(wordBank);
        
        buildTemplateUI(templateParts);
    }
    
    private void setupUrgentTemplate() {
        // Template for urgent emails
        String[] templateParts = {
            "I understand this is ",
            ". I will ",
            " this issue ",
            " and provide you with ",
            ". Thank you for ",
            "."
        };
        
        correctAnswers = new String[]{"urgent", "address", "immediately", "an update", "bringing this to my attention"};
        
        wordBank.clear();
        wordBank.addAll(Arrays.asList(correctAnswers));
        wordBank.addAll(Arrays.asList("important", "handle", "quickly", "feedback", "contacting me"));
        wordBank.addAll(Arrays.asList("critical", "resolve", "today", "a response", "the notification"));
        Collections.shuffle(wordBank);
        
        buildTemplateUI(templateParts);
    }
    
    private void setupPhishingTemplate() {
        // Template for phishing detection
        String[] templateParts = {
            "This email appears to be ",
            ". I will not ",
            " and will ",
            " this to the ",
            ". Please be ",
            " with similar messages."
        };
        
        correctAnswers = new String[]{"suspicious", "respond", "report", "security team", "careful"};
        
        wordBank.clear();
        wordBank.addAll(Arrays.asList(correctAnswers));
        wordBank.addAll(Arrays.asList("legitimate", "click links", "verify", "IT department", "cautious"));
        wordBank.addAll(Arrays.asList("dangerous", "open attachments", "forward", "administrator", "alert"));
        Collections.shuffle(wordBank);
        
        buildTemplateUI(templateParts);
    }
    
    private void setupAttachmentTemplate() {
        // Template for emails with attachments
        String[] templateParts = {
            "Thank you for sending the ",
            ". I have ",
            " it and will ",
            " you with my ",
            " by ",
            "."
        };
        
        correctAnswers = new String[]{"attachment", "reviewed", "provide", "feedback", "end of day"};
        
        wordBank.clear();
        wordBank.addAll(Arrays.asList(correctAnswers));
        wordBank.addAll(Arrays.asList("document", "examined", "send", "response", "tomorrow"));
        wordBank.addAll(Arrays.asList("file", "received", "update", "thoughts", "next week"));
        Collections.shuffle(wordBank);
        
        buildTemplateUI(templateParts);
    }
    
    private void buildTemplateUI(String[] templateParts) {
        blankSlots.clear();
        emailTemplateContainer.removeAllViews();
        
        totalBlanks = correctAnswers.length;
        
        // Create horizontal layout for template
        LinearLayout templateRow = new LinearLayout(this);
        templateRow.setOrientation(LinearLayout.VERTICAL);
        templateRow.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        
        LinearLayout currentLine = new LinearLayout(this);
        currentLine.setOrientation(LinearLayout.HORIZONTAL);
        currentLine.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT,
            LinearLayout.LayoutParams.WRAP_CONTENT
        ));
        
        for (int i = 0; i < templateParts.length; i++) {
            // Add text part
            TextView textPart = new TextView(this);
            textPart.setText(templateParts[i]);
            textPart.setTextColor(Color.parseColor("#ffffff"));
            textPart.setTextSize(TypedValue.COMPLEX_UNIT_SP, 12);
            textPart.setPadding(2, 2, 2, 2);
            currentLine.addView(textPart);
            
            // Add blank slot if not the last part
            if (i < correctAnswers.length) {
                Button blankButton = createBlankSlot(i);
                currentLine.addView(blankButton);
                
                // Start new line every 2 blanks for readability
                if ((i + 1) % 2 == 0 && i < correctAnswers.length - 1) {
                    templateRow.addView(currentLine);
                    currentLine = new LinearLayout(this);
                    currentLine.setOrientation(LinearLayout.HORIZONTAL);
                    currentLine.setLayoutParams(new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT,
                        LinearLayout.LayoutParams.WRAP_CONTENT
                    ));
                }
            }
        }
        
        templateRow.addView(currentLine);
        emailTemplateContainer.addView(templateRow);
        
        // Build word bank
        buildWordBank();
    }
    
    private Button createBlankSlot(int index) {
        Button blankButton = new Button(this);
        blankButton.setText("___");
        blankButton.setTextColor(Color.parseColor("#ffd700"));
        blankButton.setBackgroundResource(R.drawable.blank_slot_bg);
        
        // Get responsive dimensions
        int padding = (int) getResources().getDimension(R.dimen.word_button_padding);
        float textSize = getResources().getDimension(R.dimen.blank_button_text_size);
        // Set compact blank button size
        int minWidth = (int) (getResources().getDisplayMetrics().density * 25);
        
        // Set compact padding for blank button
        blankButton.setPadding(3, 1, 3, 1);
        blankButton.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
        blankButton.setTypeface(null, Typeface.BOLD);
        blankButton.setMinWidth(minWidth);
        blankButton.setTag(index);
        
        BlankSlot slot = new BlankSlot(index, blankButton);
        blankSlots.add(slot);
        
        // Add drop functionality
        blankButton.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    // Highlight drop zone more prominently
                    v.setBackgroundColor(Color.parseColor("#666699"));
                    v.setScaleX(1.1f);
                    v.setScaleY(1.1f);
                    break;
                    
                case DragEvent.ACTION_DRAG_ENTERED:
                    // Stronger visual feedback
                    v.setBackgroundColor(Color.parseColor("#8888bb"));
                    v.setScaleX(1.15f);
                    v.setScaleY(1.15f);
                    break;
                    
                case DragEvent.ACTION_DRAG_EXITED:
                    // Reset visual
                    if (!slot.isFilled) {
                        v.setBackgroundColor(Color.parseColor("#333333"));
                    } else {
                        v.setBackgroundColor(Color.parseColor("#2a4a2a"));
                    }
                    v.setScaleX(1.0f);
                    v.setScaleY(1.0f);
                    break;
                    
                case DragEvent.ACTION_DROP:
                    // Handle the drop
                    ClipData data = event.getClipData();
                    if (data != null && data.getItemCount() > 0) {
                        String droppedWord = data.getItemAt(0).getText().toString();
                        Object localState = event.getLocalState();

                        if (!slot.isFilled) {
                            // Empty slot - fill it normally
                            slot.fill(droppedWord);
                            updateBlanksCounter();

                            // Remove the dragged word from word bank if it came from there
                            removeWordFromBank(droppedWord);

                            notifyEmailTutorial(TutorialAction.EMAIL_GAME_DRAG_BANK_TO_EMPTY);

                            // Check if all blanks filled
                            if (filledBlanksCount == totalBlanks) {
                                Toast.makeText(EmailCompositionActivity.this, "All blanks filled! Ready to send.", Toast.LENGTH_SHORT).show();
                            }
                        } else {
                            // Slot is already filled - handle replacement or swap
                            String existingWord = slot.getFilledWord();

                            // Don't do anything if dropping the same word
                            if (!existingWord.equals(droppedWord)) {
                                if (localState instanceof View) {
                                    View sourceView = (View) localState;
                                    Object sourceTag = sourceView.getTag();

                                    if (sourceTag instanceof Integer) {
                                        int sourceIndex = (Integer) sourceTag;
                                        // Word came from another blank - SWAP
                                        if (sourceIndex >= 0 && sourceIndex < blankSlots.size()) {
                                            BlankSlot sourceSlot = blankSlots.get(sourceIndex);
                                            // Put existing word into source slot
                                            sourceSlot.fill(existingWord);
                                            // Put dropped word into current slot
                                            slot.fill(droppedWord);
                                            Toast.makeText(EmailCompositionActivity.this,
                                                    "Words swapped!", Toast.LENGTH_SHORT).show();
                                            notifyEmailTutorial(TutorialAction.EMAIL_GAME_SWAP_OR_REPLACE_BLANK);
                                        }
                                    } else {
                                        // Word came from word bank - REPLACE
                                        // Return existing word to bank
                                        addWordToBank(existingWord);
                                        // Fill with new word
                                        slot.fill(droppedWord);
                                        // Remove new word from bank
                                        removeWordFromBank(droppedWord);
                                        Toast.makeText(EmailCompositionActivity.this,
                                                "Word replaced!", Toast.LENGTH_SHORT).show();
                                        notifyEmailTutorial(TutorialAction.EMAIL_GAME_SWAP_OR_REPLACE_BLANK);
                                    }
                                } else {
                                    // Word came from word bank - REPLACE
                                    addWordToBank(existingWord);
                                    slot.fill(droppedWord);
                                    removeWordFromBank(droppedWord);
                                    Toast.makeText(EmailCompositionActivity.this,
                                            "Word replaced!", Toast.LENGTH_SHORT).show();
                                    notifyEmailTutorial(TutorialAction.EMAIL_GAME_SWAP_OR_REPLACE_BLANK);
                                }
                                updateBlanksCounter();
                            }
                        }
                    }
                    return true;
                    
                case DragEvent.ACTION_DRAG_ENDED:
                    // Reset visual
                    if (!slot.isFilled) {
                        v.setBackgroundColor(Color.parseColor("#333333"));
                    } else {
                        v.setBackgroundColor(Color.parseColor("#2a4a2a"));
                    }
                    v.setScaleX(1.0f);
                    v.setScaleY(1.0f);
                    break;
                    
                default:
                    break;
            }
            return true;
        });
        
        // Make blank clickable to clear selection
        blankButton.setOnClickListener(v -> {
            if (slot.isFilled) {
                String word = slot.getFilledWord();
                slot.clear();
                updateBlanksCounter();
                
                // Return the word to the word bank
                addWordToBank(word);
                notifyEmailTutorial(TutorialAction.EMAIL_GAME_RETURN_WORD_TO_BANK);
            }
        });
        
        // Add drag-back functionality for filled blanks
        blankButton.setOnTouchListener((v, event) -> {
            if (slot.isFilled && event.getAction() == MotionEvent.ACTION_DOWN) {
                String word = slot.getFilledWord();
                ClipData.Item item = new ClipData.Item(word);
                ClipData data = new ClipData("word_return", new String[]{"text/plain"}, item);
                View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(v);
                
                // Pass the blank button as local state
                v.startDragAndDrop(data, shadowBuilder, v, View.DRAG_FLAG_OPAQUE);
                return true;
            }
            return false;
        });
        
        return blankButton;
    }
    
    private void buildWordBank() {
        wordBankContainer.removeAllViews();
        
        // Configure responsive column count
        int columns = getResources().getInteger(R.integer.wordbank_columns);
        wordBankContainer.setColumnCount(columns);
        
        // Add drop listener to word bank container for drag-back functionality
        wordBankContainer.setOnDragListener((v, event) -> {
            switch (event.getAction()) {
                case DragEvent.ACTION_DRAG_STARTED:
                    return true;
                    
                case DragEvent.ACTION_DRAG_ENTERED:
                    v.setBackgroundColor(Color.parseColor("#444466"));
                    return true;
                    
                case DragEvent.ACTION_DRAG_EXITED:
                    v.setBackgroundColor(Color.parseColor("#1a1a2e"));
                    return true;
                    
                case DragEvent.ACTION_DROP:
                    ClipData data = event.getClipData();
                    if (data != null && data.getItemCount() > 0) {
                        String returnedWord = data.getItemAt(0).getText().toString();
                        Object localState = event.getLocalState();
                        if (localState instanceof View) {
                            View dragView = (View) localState;
                            Object tag = dragView.getTag();
                            if (tag instanceof Integer) {
                                int slotIndex = (Integer) tag;
                                if (slotIndex >= 0 && slotIndex < blankSlots.size()) {
                                    BlankSlot slot = blankSlots.get(slotIndex);
                                    if (slot.isFilled && slot.getFilledWord().equals(returnedWord)) {
                                        slot.clear();
                                        updateBlanksCounter();
                                        notifyEmailTutorial(TutorialAction.EMAIL_GAME_RETURN_WORD_TO_BANK);
                                    }
                                }
                            }
                        }
                        if (!wordBank.contains(returnedWord)) {
                            wordBank.add(returnedWord);
                            rebuildWordBank();
                            Toast.makeText(EmailCompositionActivity.this, "Word returned to bank", Toast.LENGTH_SHORT).show();
                        }
                    }
                    return true;
                    
                case DragEvent.ACTION_DRAG_ENDED:
                    v.setBackgroundColor(Color.parseColor("#1a1a2e"));
                    return true;
                    
                default:
                    break;
            }
            return false;
        });
        
        // Get responsive dimensions
        int padding = (int) getResources().getDimension(R.dimen.word_button_padding);
        float textSize = getResources().getDimension(R.dimen.word_button_text_size);
        
        for (String word : wordBank) {
            Button wordButton = new Button(this);
            wordButton.setText(word);
            wordButton.setTextColor(Color.parseColor("#ffffff"));
            wordButton.setBackgroundResource(R.drawable.word_button_bg);
            // Reduced padding for more compact buttons
            wordButton.setPadding(4, 4, 4, 4);
            // Keep original text size
            wordButton.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
            wordButton.setTypeface(null, Typeface.BOLD);
            wordButton.setAllCaps(false);
            wordButton.setSingleLine(true);
            wordButton.setEllipsize(null);
            
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = (int) (getResources().getDisplayMetrics().density * 32);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(3, 3, 3, 3);
            wordButton.setLayoutParams(params);
            
            // Add drag functionality using OnTouchListener
            wordButton.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    // Create ClipData
                    ClipData.Item item = new ClipData.Item(word);
                    ClipData data = new ClipData("word", new String[]{"text/plain"}, item);
                    
                    // Create custom drag shadow builder that manually draws
                    View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(v) {
                        @Override
                        public void onProvideShadowMetrics(Point shadowSize, Point shadowTouchPoint) {
                            int width = v.getWidth();
                            int height = v.getHeight();
                            shadowSize.set(width, height);
                            shadowTouchPoint.set(width / 2, height / 2);
                        }
                        
                        @Override
                        public void onDrawShadow(Canvas canvas) {
                            // Draw white background
                            Paint bgPaint = new Paint();
                            bgPaint.setColor(Color.WHITE);
                            bgPaint.setStyle(Paint.Style.FILL);
                            canvas.drawRect(0, 0, v.getWidth(), v.getHeight(), bgPaint);
                            
                            // Draw black border
                            Paint borderPaint = new Paint();
                            borderPaint.setColor(Color.BLACK);
                            borderPaint.setStyle(Paint.Style.STROKE);
                            borderPaint.setStrokeWidth(3);
                            canvas.drawRect(0, 0, v.getWidth(), v.getHeight(), borderPaint);
                            
                            // Draw text
                            Paint textPaint = new Paint();
                            textPaint.setColor(Color.BLACK);
                            textPaint.setTextSize(wordButton.getTextSize());
                            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                            textPaint.setTextAlign(Paint.Align.CENTER);
                            textPaint.setAntiAlias(true);
                            
                            float x = v.getWidth() / 2f;
                            float y = v.getHeight() / 2f + (wordButton.getTextSize() / 3);
                            canvas.drawText(wordButton.getText().toString(), x, y, textPaint);
                        }
                    };
                    
                    // Start drag
                    v.startDragAndDrop(data, shadowBuilder, v, View.DRAG_FLAG_OPAQUE);
                    return true;
                }
                return false;
            });
            
            wordButton.setOnClickListener(v -> onWordSelected(word, wordButton));
            
            wordBankContainer.addView(wordButton);
        }
    }
    
    private void onWordSelected(String word, Button wordButton) {
        // Find first empty blank slot
        for (BlankSlot slot : blankSlots) {
            if (!slot.isFilled) {
                slot.fill(word);
                
                // Visual feedback on word button
                wordButton.setBackgroundColor(Color.parseColor("#00aa00"));
                wordButton.setEnabled(false);
                
                updateBlanksCounter();
                
                // Check if all blanks filled
                if (filledBlanksCount == totalBlanks) {
                    Toast.makeText(this, "All blanks filled! Ready to send.", Toast.LENGTH_SHORT).show();
                }
                notifyEmailTutorial(TutorialAction.EMAIL_GAME_DRAG_BANK_TO_EMPTY);
                return;
            }
        }
        
        Toast.makeText(this, "All blanks are already filled!", Toast.LENGTH_SHORT).show();
    }
    
    private void updateBlanksCounter() {
        filledBlanksCount = 0;
        for (BlankSlot slot : blankSlots) {
            if (slot.isFilled) filledBlanksCount++;
        }
        tvBlanksFilled.setText("Blanks: " + filledBlanksCount + "/" + totalBlanks);
    }
    
    private String generateTargetResponse(Email email) {
        if (email.isUrgent()) {
            return "I will address this urgent matter immediately and provide an update shortly.";
        } else if (email.isPhishing()) {
            return "This appears to be a phishing attempt. I will not respond and will report it.";
        } else if (email.hasAttachment()) {
            return "Thank you for the attachment. I will review it thoroughly and respond accordingly.";
        } else {
            return "Thank you for your email. I have received your message and will review it promptly.";
        }
    }
    
    private void setupListeners() {
        // Send email button
        btnSendEmail.setOnClickListener(v -> sendEmail());
        
        // AI assist button - fills remaining blanks with correct answers
        btnAiAssist.setOnClickListener(v -> useAIAssist());
        
        // Clear blanks button
        btnClearBlanks.setOnClickListener(v -> clearAllBlanks());
        
        // Back button
        btnBack.setOnClickListener(v -> {
            if (pendingReturnToWorkAfterTutorial && pendingResultsReady) {
                TutorialManager.markEmailGameTutorialCompleteForWorkPhase();
                compositionTimerPausedForTutorial = false;
                returnGuidedResultsToWorkPhase();
            } else {
                finish();
            }
        });
    }
    
    private void useAIAssist() {
        if (aiAssistCount <= 0) {
            Toast.makeText(this, "No AI assists remaining!", Toast.LENGTH_SHORT).show();
            return;
        }
        
        // Find first empty blank and fill with correct answer
        boolean filled = false;
        for (int i = 0; i < blankSlots.size(); i++) {
            BlankSlot slot = blankSlots.get(i);
            if (!slot.isFilled) {
                slot.fill(correctAnswers[i]);
                filled = true;
                break;
            }
        }
        
        if (!filled) {
            Toast.makeText(this, "All blanks already filled!", Toast.LENGTH_SHORT).show();
            return;
        }
        
        aiAssistCount--;
        isAiAssisted = true;
        tvAiCharges.setText("AI: " + aiAssistCount + "/3");
        updateBlanksCounter();
        
        Toast.makeText(this, "AI filled one blank! (" + aiAssistCount + " left)", Toast.LENGTH_SHORT).show();
    }
    
    private void clearAllBlanks() {
        // Collect all filled words before clearing
        List<String> filledWords = new ArrayList<>();
        for (BlankSlot slot : blankSlots) {
            if (slot.isFilled) {
                filledWords.add(slot.getFilledWord());
            }
            slot.clear();
        }
        
        // Restore all filled words back to the word bank
        for (String word : filledWords) {
            if (!wordBank.contains(word)) {
                wordBank.add(word);
            }
        }
        
        updateBlanksCounter();
        rebuildWordBank();
        Toast.makeText(this, "All blanks cleared and words restored", Toast.LENGTH_SHORT).show();
        notifyEmailTutorial(TutorialAction.EMAIL_GAME_CLEAR_BLANKS);
    }
    
    private void rebuildWordBank() {
        // Re-enable all word buttons
        wordBankContainer.removeAllViews();
        
        // Get responsive dimensions
        int padding = (int) getResources().getDimension(R.dimen.word_button_padding);
        float textSize = getResources().getDimension(R.dimen.word_button_text_size);
        
        for (String word : wordBank) {
            Button wordButton = new Button(this);
            wordButton.setText(word);
            wordButton.setTextColor(Color.parseColor("#ffffff"));
            wordButton.setBackgroundResource(R.drawable.word_button_bg);
            // Reduced padding for more compact buttons
            wordButton.setPadding(4, 4, 4, 4);
            // Keep original text size
            wordButton.setTextSize(TypedValue.COMPLEX_UNIT_PX, textSize);
            wordButton.setTypeface(null, Typeface.BOLD);
            wordButton.setAllCaps(false);
            wordButton.setSingleLine(true);
            wordButton.setEllipsize(null);
            
            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.width = 0;
            params.height = (int) (getResources().getDisplayMetrics().density * 32);
            params.columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f);
            params.setMargins(3, 3, 3, 3);
            wordButton.setLayoutParams(params);

            // Add drag functionality using OnTouchListener
            wordButton.setOnTouchListener((v, event) -> {
                if (event.getAction() == MotionEvent.ACTION_DOWN) {
                    // Create ClipData
                    ClipData.Item item = new ClipData.Item(word);
                    ClipData data = new ClipData("word", new String[]{"text/plain"}, item);
                    
                    // Create custom drag shadow builder that manually draws
                    View.DragShadowBuilder shadowBuilder = new View.DragShadowBuilder(v) {
                        @Override
                        public void onProvideShadowMetrics(Point shadowSize, Point shadowTouchPoint) {
                            int width = v.getWidth();
                            int height = v.getHeight();
                            shadowSize.set(width, height);
                            shadowTouchPoint.set(width / 2, height / 2);
                        }
                        
                        @Override
                        public void onDrawShadow(Canvas canvas) {
                            // Draw white background
                            Paint bgPaint = new Paint();
                            bgPaint.setColor(Color.WHITE);
                            bgPaint.setStyle(Paint.Style.FILL);
                            canvas.drawRect(0, 0, v.getWidth(), v.getHeight(), bgPaint);
                            
                            // Draw black border
                            Paint borderPaint = new Paint();
                            borderPaint.setColor(Color.BLACK);
                            borderPaint.setStyle(Paint.Style.STROKE);
                            borderPaint.setStrokeWidth(3);
                            canvas.drawRect(0, 0, v.getWidth(), v.getHeight(), borderPaint);
                            
                            // Draw text
                            Paint textPaint = new Paint();
                            textPaint.setColor(Color.BLACK);
                            textPaint.setTextSize(wordButton.getTextSize());
                            textPaint.setTypeface(Typeface.DEFAULT_BOLD);
                            textPaint.setTextAlign(Paint.Align.CENTER);
                            textPaint.setAntiAlias(true);
                            
                            float x = v.getWidth() / 2f;
                            float y = v.getHeight() / 2f + (wordButton.getTextSize() / 3);
                            canvas.drawText(wordButton.getText().toString(), x, y, textPaint);
                        }
                    };
                    
                    // Start drag
                    v.startDragAndDrop(data, shadowBuilder, v, View.DRAG_FLAG_OPAQUE);
                    return true;
                }
                return false;
            });
            
            wordButton.setOnClickListener(v -> onWordSelected(word, wordButton));
            wordBankContainer.addView(wordButton);
        }
    }
    
    private void removeWordFromBank(String word) {
        // Remove word from bank and rebuild
        wordBank.remove(word);
        rebuildWordBank();
    }
    
    private void addWordToBank(String word) {
        // Add word back to bank and rebuild
        if (!wordBank.contains(word)) {
            wordBank.add(word);
            rebuildWordBank();
        }
    }
    
        
        
        
        
        
        
        
        
        
        
        
        
    private void sendEmail() {
        // Check if all blanks are filled
        if (filledBlanksCount < totalBlanks) {
            if (!isGuidedEmailTutorialBlockingPopups()) {
                Toast.makeText(this, "Please fill all blanks before sending!", Toast.LENGTH_LONG).show();
            }
            return;
        }

        cancelCompositionTimer();

        // Build final response
        StringBuilder response = new StringBuilder();
        for (int i = 0; i < blankSlots.size(); i++) {
            BlankSlot slot = blankSlots.get(i);
            response.append(slot.getFilledWord());
            if (i < blankSlots.size() - 1) {
                response.append(" ");
            }
        }

        int score = calculateScore();

        if (emailGameGuidedSession && !emailGameTutorialFinished) {
            pendingResultResponse = response.toString();
            pendingResultScore = score;
            pendingResultsReady = true;
            showResultsDialog(response.toString(), score, this::showPostSendTutorialChain);
            return;
        }

        showResultsDialog(response.toString(), score, null);
    }

    private boolean isGuidedEmailTutorialBlockingPopups() {
        return emailGameGuidedSession
                && !emailGameTutorialFinished
                && (tutorialOverlayManager == null || tutorialOverlayManager.isShowing()
                || pendingReturnToWorkAfterTutorial);
    }
    
    private int calculateScore() {
        int correctCount = 0;
        for (int i = 0; i < blankSlots.size(); i++) {
            BlankSlot slot = blankSlots.get(i);
            if (slot.isFilled && slot.getFilledWord().equalsIgnoreCase(correctAnswers[i])) {
                correctCount++;
            }
        }
        
        // Base score: 20 points per correct answer
        int baseScore = correctCount * 20;
        
        // Time bonus
        int timeBonus = (int) (timeRemaining / 10);
        
        // AI penalty
        if (isAiAssisted) {
            baseScore = (int) (baseScore * 0.7);
        }
        
        return baseScore + timeBonus;
    }

    // BlankSlot helper class
    private class BlankSlot {
        int index;
        Button button;
        String filledWord = null;
        boolean isFilled = false;
        
        BlankSlot(int index, Button button) {
            this.index = index;
            this.button = button;
        }
        
        void fill(String word) {
            this.filledWord = word;
            this.isFilled = true;
            button.setText(word);
            button.setTextColor(Color.parseColor("#00ff00"));
            button.setBackgroundColor(Color.parseColor("#2a4a2a"));
        }
        
        void clear() {
            this.filledWord = null;
            this.isFilled = false;
            button.setText("_____");
            button.setTextColor(Color.parseColor("#ffd700"));
            button.setBackgroundColor(Color.parseColor("#333333"));
        }
        
        String getFilledWord() {
            return filledWord != null ? filledWord : "";
        }
    }
    
    // Email template helper class
    private class EmailTemplate {
        String[] parts;
        String[] correctWords;
        List<String> wordBank;
        
        EmailTemplate(String[] parts, String[] correctWords, List<String> distractors) {
            this.parts = parts;
            this.correctWords = correctWords;
            this.wordBank = new ArrayList<>();
            this.wordBank.addAll(Arrays.asList(correctWords));
            this.wordBank.addAll(distractors);
            Collections.shuffle(this.wordBank);
        }
    }
    
    private void showResultsDialog(String response, int score, Runnable onContinueAfter) {
        StringBuilder resultsMessage = new StringBuilder();
        resultsMessage.append("Email Sent Successfully!\n\n");
        resultsMessage.append("=== PERFORMANCE ===\n");
        resultsMessage.append("Score: ").append(score).append("\n");
        
        // Count correct answers
        int correctCount = 0;
        for (int i = 0; i < blankSlots.size(); i++) {
            BlankSlot slot = blankSlots.get(i);
            if (slot.isFilled && slot.getFilledWord().equalsIgnoreCase(correctAnswers[i])) {
                correctCount++;
            }
        }
        final int finalCorrectCount = correctCount;
        
        resultsMessage.append("Correct Answers: ").append(correctCount).append("/").append(totalBlanks).append("\n");
        resultsMessage.append("Time Used: ").append((timeLimitSeconds - timeRemaining)).append(" seconds\n");
        
        if (correctCount == totalBlanks) {
            resultsMessage.append("\n🏆 PERFECT SCORE!");
        } else if (correctCount >= totalBlanks * 0.8) {
            resultsMessage.append("\n⭐ EXCELLENT!");
        } else if (correctCount >= totalBlanks * 0.6) {
            resultsMessage.append("\n✅ GOOD EFFORT!");
        } else {
            resultsMessage.append("\n❌ NEEDS IMPROVEMENT");
        }
        
        if (isAiAssisted) {
            resultsMessage.append("\n\n⚠️ AI assistance used (-30% score)");
        }
        
        // Detect phishing for phishing emails
        if (currentEmail.isPhishing()) {
            phishingDetected = response.toLowerCase().contains("phishing") || 
                             response.toLowerCase().contains("suspicious") || 
                             response.toLowerCase().contains("report");
            if (phishingDetected) {
                resultsMessage.append("\n\n🛡️ PHISHING DETECTED! +25 bonus");
            }
        }
        
        new AlertDialog.Builder(this)
            .setTitle("Email Results")
            .setMessage(resultsMessage.toString())
            .setPositiveButton("Continue", (dialog, which) -> {
                if (onContinueAfter != null) {
                    onContinueAfter.run();
                    return;
                }
                Intent resultIntent = new Intent();
                resultIntent.putExtra("email_score", score);
                resultIntent.putExtra("email_completed", true);
                resultIntent.putExtra("correct_answers", finalCorrectCount);
                resultIntent.putExtra("total_blanks", totalBlanks);
                resultIntent.putExtra("time_spent", Math.max(0, timeLimitSeconds - (int) timeRemaining));
                resultIntent.putExtra("ai_assisted", isAiAssisted);
                resultIntent.putExtra("response_text", response);
                resultIntent.putExtra("phishing_detected", phishingDetected);
                resultIntent.putExtra("is_reply_mode", isReplyMode);
                setResult(RESULT_OK, resultIntent);
                finish();
            })
            .setCancelable(false)
            .show();
    }
    
    /**
     * Enables focused mode by hiding system UI elements
     */
    private void enableFocusedMode() {
        // Hide system bars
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
            // Re-enable focused mode when window gains focus
            enableFocusedMode();
        }
    }
    
    @Override
    protected void onResume() {
        super.onResume();
        // Ensure focused mode is active when resuming
        enableFocusedMode();
    }
    
    @Override
    protected void onPause() {
        super.onPause();

        // Save in-progress tutorial only if not finished/skipped (onPause can run during dismiss)
        if (!emailGameTutorialFinished
                && !TutorialManager.isEmailGameTutorialComplete()
                && tutorialOverlayManager != null
                && tutorialOverlayManager.isShowing()) {
            TutorialManager.saveTutorialProgressForResume(
                    TutorialFlow.EMAIL_GAME_TUTORIAL,
                    tutorialOverlayManager.getCurrentStepIndex());
        }

        // Cancel timer when paused to prevent background execution
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
        // Auto-save game state when activity is paused
        GameManager.getInstance().saveGame(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        
        // Clean up timer
        if (timer != null) {
            timer.cancel();
            timer = null;
        }
    }
}
