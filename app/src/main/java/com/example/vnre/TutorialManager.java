package com.example.vnre;

import android.content.Context;
import android.content.SharedPreferences;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

/**
 * TutorialManager - Singleton state machine for managing the Day 1 onboarding tutorial
 * 
 * This class implements a clean state-machine pattern to guide new players through
 * the game's core mechanics on their first day. It manages tutorial progression,
 * overlay visibility, and game timer pausing to ensure players learn the mechanics
 * before being exposed to the full game loop.
 * 
 * Architecture Pattern: State Machine
 * - States are defined in the TutorialStep enum
 * - Transitions occur when specific game actions are completed
 * - Tutorial is only active on Day 1 and cannot be re-triggered without explicit reset
 * 
 * Thread Safety: Singleton with lazy initialization, suitable for single-threaded Android UI
 * 
 * @author VNRE Game Development Team
 * @version 1.0
 */
public class TutorialManager {

    /**
     * TutorialStep - Enum defining all possible states in the tutorial flow
     * 
     * The tutorial progresses through these steps in order:
     * STAMPING -> EMAILS -> CLOCK -> HOME_ACTIONS -> DONE
     * 
     * Each step corresponds to a specific game mechanic the player must learn:
     * - STAMPING: Document approval mechanic in Work Phase
     * - EMAILS: Email processing and AI charge management
     * - CLOCK: Time pressure and game loop explanation
     * - HOME_ACTIONS: Sanity recovery and sleep mechanics
     * - DONE: Tutorial complete, never shows again
     */
    public enum TutorialStep {
        /**
         * Step 1: Teach document stamping
         * Player must process at least one document before advancing
         */
        STAMPING,
        
        /**
         * Step 2: Teach email processing
         * Player must process at least one email before advancing
         */
        EMAILS,
        
        /**
         * Step 3: Explain the clock and time pressure
         * Player dismisses overlay and timer resumes
         */
        CLOCK,
        
        /**
         * Step 4: Teach home phase survival mechanics
         * Player learns about sanity recovery and sleep timing
         */
        HOME_ACTIONS,
        
        /**
         * Tutorial complete state
         * Once reached, tutorial never shows again unless resetGame() is called
         */
        DONE
    }

    // ========== Singleton Instance ==========
    
    /**
     * Singleton instance of TutorialManager
     * Lazy initialization on first access
     */
    private static final String PREFS_NAME = "vnre_tutorial_prefs";
    private static final String KEY_STEP_ORDINAL = "tutorial_step_ordinal";

    private static Context appContext;
    private static TutorialManager instance;

    /**
     * Must be called once (e.g. in Application.onCreate or Activity.onCreate)
     * before getInstance() if SharedPreferences persistence is desired.
     */
    public static void init(@NonNull Context context) {
        appContext = context.getApplicationContext();
    }

    /**
     * Private constructor to enforce singleton pattern
     * Prevents external instantiation
     */
    private TutorialManager() {
        // Initialize to first tutorial step; may be overwritten by restore()
        currentStep = TutorialStep.STAMPING;
        restoreState();
    }

    private void restoreState() {
        if (appContext == null) return;
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        int savedOrdinal = prefs.getInt(KEY_STEP_ORDINAL, -1);
        if (savedOrdinal >= 0 && savedOrdinal < TutorialStep.values().length) {
            currentStep = TutorialStep.values()[savedOrdinal];
        }
    }

    private void saveState() {
        if (appContext == null) return;
        SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
        prefs.edit().putInt(KEY_STEP_ORDINAL, currentStep.ordinal()).apply();
    }

    /**
     * Get the singleton instance of TutorialManager.
     * Restores saved step from SharedPreferences if init() was called first.
     *
     * @return The singleton TutorialManager instance
     */
    public static TutorialManager getInstance() {
        if (instance == null) {
            instance = new TutorialManager();
        }
        return instance;
    }

    // ========== State Management ==========
    
    /**
     * Current step in the tutorial progression
     * Starts at STAMPING and progresses through the enum values
     */
    private TutorialStep currentStep;
    
    /**
     * Get the current tutorial step
     * 
     * @return The current TutorialStep
     */
    public TutorialStep getCurrentStep() {
        return currentStep;
    }
    
    /**
     * Advance to the next tutorial step
     * This should be called when the player completes the required action
     * for the current step
     */
    public void advanceToNextStep() {
        TutorialStep[] steps = TutorialStep.values();
        int currentIndex = currentStep.ordinal();

        // Advance to next step if not already at DONE
        if (currentIndex < steps.length - 1) {
            currentStep = steps[currentIndex + 1];
            saveState();
        }
    }

    /**
     * Check whether the current high-level step expects a specific player action.
     * Used by UI to decide whether to auto-advance on a game event.
     *
     * @param action The action the player just performed
     * @return true if this action should advance the tutorial
     */
    public boolean isWaitingForAction(@NonNull TutorialAction action) {
        switch (currentStep) {
            case STAMPING:
                return action == TutorialAction.DOCUMENT_PROCESSED;
            case EMAILS:
                return action == TutorialAction.EMAIL_PROCESSED;
            default:
                return false;
        }
    }
    
    /**
     * Set a specific tutorial step
     * Useful for testing or manual progression control
     * 
     * @param step The TutorialStep to set
     */
    public void setStep(TutorialStep step) {
        this.currentStep = step;
    }

    // ========== Tutorial Activation Logic ==========
    
    /**
     * Check if the tutorial should currently be active
     * 
     * Logic:
     * - Tutorial only runs on Day 1
     * - Tutorial is inactive once it reaches DONE state
     * - Tutorial is inactive if player has completed it before and marked as permanently skipped
     * 
     * @return true if tutorial is active, false otherwise
     */
    public boolean isTutorialActive() {
        GameManager gameManager = GameManager.getInstance();
        
        // Tutorial only active on Day 1 and not yet complete
        // AND player hasn't permanently skipped it before
        return gameManager.getCurrentDay() == 1 && 
               currentStep != TutorialStep.DONE && 
               !gameManager.isTutorialCompleted();
    }
    
    /**
     * Check if the tutorial is complete
     * 
     * @return true if tutorial has reached DONE state
     */
    public boolean isTutorialComplete() {
        return currentStep == TutorialStep.DONE;
    }

    // ========== Step-Specific Queries ==========
    
    /**
     * Check if we're currently in the STAMPING step
     * Used by WorkPhaseActivity to know when to show stamping tutorial
     * 
     * @return true if current step is STAMPING
     */
    public boolean isAtStampingStep() {
        return currentStep == TutorialStep.STAMPING;
    }
    
    /**
     * Check if we're currently in the EMAILS step
     * Used by WorkPhaseActivity to know when to show email tutorial
     * 
     * @return true if current step is EMAILS
     */
    public boolean isAtEmailsStep() {
        return currentStep == TutorialStep.EMAILS;
    }
    
    /**
     * Check if we're currently in the CLOCK step
     * Used by WorkPhaseActivity to know when to show clock tutorial
     * 
     * @return true if current step is CLOCK
     */
    public boolean isAtClockStep() {
        return currentStep == TutorialStep.CLOCK;
    }
    
    /**
     * Check if we're currently in the HOME_ACTIONS step
     * Used by HomeActivity to know when to show home tutorial
     * 
     * @return true if current step is HOME_ACTIONS
     */
    public boolean isAtHomeActionsStep() {
        return currentStep == TutorialStep.HOME_ACTIONS;
    }

    // ========== Reset Functionality ==========
    
    /**
     * Reset the tutorial to its initial state
     * 
     * This should be called from GameManager.resetGame() to ensure
     * a fresh tutorial experience when the player starts a new run.
     * 
     * After calling this, the tutorial will show again on Day 1.
     */
    public void reset() {
        currentStep = TutorialStep.STAMPING;
        if (appContext != null) {
            SharedPreferences prefs = appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
            prefs.edit().remove(KEY_STEP_ORDINAL).apply();
        }
        // Also reset the tutorial completed flag in GameManager
        GameManager.getInstance().setTutorialCompleted(false);
    }

    /**
     * Skip the tutorial entirely
     *
     * Sets the tutorial to DONE state immediately and persists it.
     * Useful for testing or if the player opts out of the tutorial.
     */
    public void skip() {
        currentStep = TutorialStep.DONE;
        saveState();
    }

    // ========== Tutorial Text Messages (Decoupled from UI) ==========

    /**
     * Get the tutorial message text for the current step, loaded from strings.xml.
     *
     * @param context Required to access string resources
     * @return The tutorial message text for the current step
     */
    @NonNull
    public String getCurrentStepMessage(@NonNull Context context) {
        return getStepMessage(context, currentStep);
    }

    /**
     * Get the tutorial message text for a specific step, loaded from strings.xml.
     *
     * @param context Required to access string resources
     * @param step    The TutorialStep to get the message for
     * @return The tutorial message text for the specified step
     */
    @NonNull
    public String getStepMessage(@NonNull Context context, @NonNull TutorialStep step) {
        switch (step) {
            case STAMPING:
                return context.getString(R.string.tutorial_stamping_message);
            case EMAILS:
                return context.getString(R.string.tutorial_emails_message);
            case CLOCK:
                return context.getString(R.string.tutorial_clock_message);
            case HOME_ACTIONS:
                return context.getString(R.string.tutorial_home_actions_message);
            case DONE:
            default:
                return "";
        }
    }

    // ========== Game-Like Progress Features ==========

    /**
     * Get the current step number (1-based) for progress display
     *
     * @return Current step number (1-4), or 0 if DONE
     */
    public int getCurrentStepNumber() {
        return currentStep.ordinal() + 1;
    }

    /**
     * Get the total number of tutorial steps
     *
     * @return Total steps (excluding DONE state)
     */
    public int getTotalSteps() {
        return TutorialStep.values().length - 1; // Exclude DONE
    }

    /**
     * Get the progress percentage (0-100)
     *
     * @return Progress percentage
     */
    public int getProgressPercentage() {
        if (currentStep == TutorialStep.DONE) return 100;
        return (int) ((getCurrentStepNumber() * 100.0) / getTotalSteps());
    }

    /**
     * Get a step title for the current step (short, for UI headers)
     *
     * @param context Required to access string resources
     * @return Step title
     */
    @NonNull
    public String getCurrentStepTitle(@NonNull Context context) {
        return getStepTitle(context, currentStep);
    }

    /**
     * Get a step title for a specific step
     *
     * @param context Required to access string resources
     * @param step    The TutorialStep to get the title for
     * @return Step title
     */
    @NonNull
    public String getStepTitle(@NonNull Context context, @NonNull TutorialStep step) {
        switch (step) {
            case STAMPING:
                return context.getString(R.string.tutorial_work_document_title);
            case EMAILS:
                return context.getString(R.string.tutorial_work_email_title);
            case CLOCK:
                return context.getString(R.string.tutorial_work_clock_title);
            case HOME_ACTIONS:
                return context.getString(R.string.tutorial_work_sanity_title);
            case DONE:
                return context.getString(R.string.app_name);
            default:
                return "";
        }
    }
}
