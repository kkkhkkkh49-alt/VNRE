package com.example.vnre;

/**
 * Enum defining player actions that the tutorial system can validate.
 * Each action maps to a specific mechanic the player must perform to advance
 * a tutorial step that requires action validation.
 */
public enum TutorialAction {
    NONE,               // No action required; step advances via Next button
    DOCUMENT_PROCESSED, // Player must approve or reject a document
    EMAIL_PROCESSED,    // Player must handle an email (AI reply, manual, or dismiss)
    PAUSE_OPENED,       // Player must open the pause menu
    COFFEE_BREAK_USED   // Player must use the coffee break button
}
