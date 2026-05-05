package com.example.vnre;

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
    private static TutorialManager instance;
    
    /**
     * Private constructor to enforce singleton pattern
     * Prevents external instantiation
     */
    private TutorialManager() {
        // Initialize to first tutorial step
        currentStep = TutorialStep.STAMPING;
    }
    
    /**
     * Get the singleton instance of TutorialManager
     * Thread-safe for Android's single-threaded UI model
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
        // Also reset the tutorial completed flag in GameManager
        GameManager.getInstance().setTutorialCompleted(false);
    }
    
    /**
     * Skip the tutorial entirely
     * 
     * Sets the tutorial to DONE state immediately.
     * Useful for testing or if the player opts out of the tutorial.
     */
    public void skip() {
        currentStep = TutorialStep.DONE;
    }

    // ========== Tutorial Text Messages ==========
    
    /**
     * Get the tutorial message text for the current step
     * 
     * This provides a centralized location for all tutorial text,
     * making it easy to update or localize messages later.
     * 
     * @return The tutorial message text for the current step
     */
    public String getCurrentStepMessage() {
        switch (currentStep) {
            case STAMPING:
                return "Welcome to the company. Check the document for errors. " +
                       "Drag the Green stamp if it's correct, Red if it's wrong.";
            
            case EMAILS:
                return "Good. Now check your Inbox. Manual replies drain Energy. " +
                       "Use your 3 AI Auto-Replies for the tough ones.";
            
            case CLOCK:
                return "You have a quota to meet before 5:00 PM. " +
                       "Every mistake costs you Sanity and Pay. Don't go crazy. Good luck.";
            
            case HOME_ACTIONS:
                return "You survived. But your Sanity is low. Play games or watch TV to recover it, " +
                       "but watch the clock! If you stay up past midnight, you'll have no Energy for tomorrow. " +
                       "Go to sleep.";
            
            case DONE:
                return ""; // No message for completed tutorial
            
            default:
                return "";
        }
    }
    
    /**
     * Get the tutorial message text for a specific step
     * 
     * @param step The TutorialStep to get the message for
     * @return The tutorial message text for the specified step
     */
    public String getStepMessage(TutorialStep step) {
        switch (step) {
            case STAMPING:
                return "Welcome to the company. Check the document for errors. " +
                       "Drag the Green stamp if it's correct, Red if it's wrong.";
            
            case EMAILS:
                return "Good. Now check your Inbox. Manual replies drain Energy. " +
                       "Use your 3 AI Auto-Replies for the tough ones.";
            
            case CLOCK:
                return "You have a quota to meet before 5:00 PM. " +
                       "Every mistake costs you Sanity and Pay. Don't go crazy. Good luck.";
            
            case HOME_ACTIONS:
                return "You survived. But your Sanity is low. Play games or watch TV to recover it, " +
                       "but watch the clock! If you stay up past midnight, you'll have no Energy for tomorrow. " +
                       "Go to sleep.";
            
            case DONE:
                return "";
            
            default:
                return "";
        }
    }
}
