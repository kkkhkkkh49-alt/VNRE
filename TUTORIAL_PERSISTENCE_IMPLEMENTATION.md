# Tutorial Persistence Feature Implementation

## Overview

This document describes the tutorial persistence system implemented in the VNRE game. When a user quits during a tutorial, the system saves their progress and automatically resumes the tutorial from where they left off when they return to the game.

## Feature Goals

1. **Save Tutorial Progress**: When a user backs out of an activity while a tutorial is showing, save the current step index
2. **Resume Tutorial**: When the user returns to that activity, automatically resume the tutorial from the saved step
3. **Auto-Open UI Elements**: If a tutorial step requires a specific UI element to be open (e.g., an email or document), automatically open it
4. **Clear Resume Data**: Once a tutorial completes, clear the saved resume data to prevent glitches

## Architecture

### New TutorialManager Methods

#### `saveTutorialProgressForResume(TutorialFlow flow, int stepIndex)`
Saves the current tutorial flow state and step index for resuming.
- Called when tutorial is interrupted (e.g., user backs out during tutorial)
- Stores: flow state and current step number
- Persists to SharedPreferences using new keys: `tutorial_flow_resume` and `tutorial_step_resume`

#### `getSavedTutorialForResume()`
Retrieves the saved tutorial flow and step for resuming.
- Returns: `TutorialResumeData` object containing flow and stepIndex, or null if no saved data
- Used on activity creation/resume to check if tutorial should be restored

#### `clearTutorialResumeData()`
Clears the saved resume data.
- Called when:
  - Tutorial is successfully resumed
  - Tutorial completes
  - Game is reset
- Prevents stale resume data from causing issues on subsequent sessions

### New Data Structure

#### `TutorialManager.TutorialResumeData`
```java
public static class TutorialResumeData {
    public final TutorialFlow flow;
    public final int stepIndex;
    
    public TutorialResumeData(@NonNull TutorialFlow flow, int stepIndex) {
        this.flow = flow;
        this.stepIndex = stepIndex;
    }
}
```
Container for tutorial resume information. Immutable for thread safety.

### Updated TutorialOverlayManager

#### `getSteps()`
New method to retrieve the list of all tutorial steps.
- Returns: ArrayList copy of the steps list
- Used for serialization and debugging

## Implementation in Activities

### EmailCompositionActivity

#### New Methods

**`resumeEmailGameTutorial(int stepIndex)`**
- Recreates the full email game tutorial (same steps as `startEmailGameTutorial`)
- Calls `startFrom(stepIndex)` instead of `start()` to begin from the saved step
- Includes a `OnTutorialStepListener` that saves progress on each step:
  - `onStepShown`: Saves current step when displayed
  - `onStepAdvanced`: Saves next step when user advances

#### Lifecycle Integration

**onCreate:**
```java
// Check if resuming a tutorial from a previous session
TutorialManager.TutorialResumeData resumeData = TutorialManager.getSavedTutorialForResume();
if (resumeData != null && resumeData.flow == TutorialFlow.EMAIL_GAME_TUTORIAL) {
    resumeEmailGameTutorial(resumeData.stepIndex);
    TutorialManager.clearTutorialResumeData();
}
```

**onPause:**
```java
// Save tutorial state if currently showing
if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
    TutorialManager.saveTutorialProgressForResume(
        TutorialFlow.EMAIL_GAME_TUTORIAL,
        tutorialOverlayManager.getCurrentStepIndex()
    );
}
```

**startEmailGameTutorial:**
- Updated complete listener to call `clearTutorialResumeData()` when tutorial finishes
- Added step listener to save progress on each step shown/advanced

### WorkPhaseActivity

#### Updated onPause
```java
// Save the current step index within the tutorial overlay
if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
    int stepIndex = tutorialOverlayManager.getCurrentStepIndex();
    TutorialManager.saveTutorialStepIndex(stepIndex);
    // Also save to resume data for persistence
    TutorialManager.saveTutorialProgressForResume(currentTutorialFlow, stepIndex);
}
```

#### Updated onResume
```java
// Check if we're coming back from another activity
TutorialManager.TutorialResumeData resumeData = TutorialManager.getSavedTutorialForResume();
if (resumeData != null && resumeData.flow != TutorialFlow.EMAIL_GAME_TUTORIAL) {
    // Only handle non-email-game tutorials here
    handleTutorialAutoUIOpen(resumeData.flow);
}
```

#### New Method: `handleTutorialAutoUIOpen(TutorialFlow flow)`
Automatically opens UI elements required by tutorial steps:
- **EMAIL flows**: Opens email inbox/view via `handleOpenInboxClicked()`
- **DOCUMENT flows**: Opens document view via `handleDocumentMonitorClicked()`
- **Other flows**: No action (handled by existing tutorial logic)

## Data Persistence

### SharedPreferences Keys
- `tutorial_flow_resume`: The TutorialFlow enum name (String)
- `tutorial_step_resume`: The current step index (int)

### Lifecycle of Resume Data

1. **Save on Interrupt**: When `onPause` is called during tutorial
2. **Restore on Return**: When `onCreate` or `onResume` is called in the tutorial activity
3. **Clear on Resume**: After resuming the tutorial via `startFrom(stepIndex)`
4. **Clear on Complete**: When tutorial's complete listener is invoked
5. **Clear on Reset**: When game is reset via `TutorialManager.reset()`

## Usage Scenarios

### Scenario 1: User Quits During Email Game Tutorial

1. User is viewing step 3 of email game tutorial
2. User presses back button → `EmailCompositionActivity.onPause()` is called
3. System saves: `{flow: EMAIL_GAME_TUTORIAL, stepIndex: 3}`
4. User reopens app → `EmailCompositionActivity.onCreate()` is called
5. System detects resume data and calls `resumeEmailGameTutorial(3)`
6. Tutorial resumes from step 3
7. When user completes or skips tutorial, resume data is cleared

### Scenario 2: User Navigates Between Activities

1. Tutorial is showing in WorkPhaseActivity
2. User navigates to another activity → `onPause` saves tutorial state
3. User returns → `onResume` restores tutorial if still active
4. If tutorial requires specific UI (like email view), it auto-opens

### Scenario 3: Game Reset

1. User quits and then resets game
2. `TutorialManager.reset()` is called
3. All tutorial state (including resume data) is cleared
4. Tutorial starts fresh on new game

## Testing Checklist

- [ ] Start a tutorial and quit mid-way
- [ ] Reopen the app and verify tutorial resumes from same step
- [ ] Complete the tutorial after resuming
- [ ] Skip a tutorial and verify it doesn't resume
- [ ] Quit during different tutorial flows (email, document, etc.)
- [ ] Reset game and verify tutorial starts fresh
- [ ] Verify UI elements auto-open when needed
- [ ] Check that resume data is cleared after completion
- [ ] Test with different tutorial flows (WELCOME, EMAIL_GAME_TUTORIAL, etc.)

## Integration Points

### Affected Classes
1. **TutorialManager**: Core persistence logic
2. **EmailCompositionActivity**: Email tutorial persistence
3. **WorkPhaseActivity**: Main tutorial persistence and auto-UI opening
4. **TutorialOverlayManager**: No changes needed (already supports `startFrom()`)
5. **TutorialFlow**: No changes needed
6. **TutorialStepData**: No changes needed

### Backward Compatibility
- Old tutorial flow state methods still work alongside new resume methods
- Existing activity lifecycle code unaffected
- New methods are additive; no existing methods were removed

## Future Enhancements

1. **Tutorial History**: Track multiple interrupted tutorials for analytics
2. **Partial Completion**: Award partial points for tutorials completed over multiple sessions
3. **Visual Indicator**: Show user that tutorial is resuming (not starting fresh)
4. **Tutorial Bookmarking**: Allow users to intentionally save/restore tutorial checkpoints
5. **Cross-Session Persistence**: Save tutorial progress to cloud for account continuity

## Code Examples

### Checking if Tutorial Can Resume
```java
TutorialManager.TutorialResumeData resumeData = TutorialManager.getSavedTutorialForResume();
if (resumeData != null && resumeData.flow == TutorialFlow.EMAIL_GAME_TUTORIAL) {
    resumeEmailGameTutorial(resumeData.stepIndex);
}
```

### Saving Progress During Tutorial
```java
.setOnTutorialStepListener(new OnTutorialStepListener() {
    @Override
    public void onStepShown(int index, TutorialStepData step) {
        TutorialManager.saveTutorialProgressForResume(TutorialFlow.EMAIL_GAME_TUTORIAL, index);
    }
})
```

### Clearing Resume Data
```java
// After tutorial completes or resets
TutorialManager.clearTutorialResumeData();
```

## Notes

- Ensure `TutorialManager.init(context)` is called in Application.onCreate() for persistence to work
- Resume data is stored per app instance; clearing app data will clear resume progress
- Step indices start at 0; ensure tutorial view restoration doesn't expect 1-based indexing

