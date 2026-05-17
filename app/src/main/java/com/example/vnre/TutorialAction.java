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
    COFFEE_BREAK_USED,  // Player must use the coffee break button
    AUTO_ADVANCE,       // Hide continue button, auto-advance after target click
    EMAIL_MONITOR_OPENED, // Player must open the email monitor
    EMAIL_INBOX_OPENED, // Player must open the email inbox

    /** Email composition minigame: drag from word bank into an empty blank */
    EMAIL_GAME_DRAG_BANK_TO_EMPTY,
    /** Swap between blanks or replace a filled blank using the bank */
    EMAIL_GAME_SWAP_OR_REPLACE_BLANK,
    /** Drag a filled word back onto the word bank */
    EMAIL_GAME_RETURN_WORD_TO_BANK,
    EMAIL_GAME_CLEAR_BLANKS,
    EMAIL_GAME_SEND_EMAIL
}
