# Tutorial Persistence Feature - Quick Start Guide

## What Was Implemented

The game now saves tutorial progress when players quit during a tutorial and automatically resumes from that exact step when they return.

## Key Features

✅ **Auto-Save**: Tutorial step is saved when the activity pauses  
✅ **Auto-Resume**: Tutorial restarts from the saved step when activity resumes  
✅ **Auto-Open**: Required UI elements (emails, documents) automatically open  
✅ **Clean Cleanup**: Resume data is cleared after tutorial completion  
✅ **Cross-Activity**: Works when transitioning between activities during tutorial

## How It Works (For Users)

1. **Start Tutorial**: Tutorial begins as normal
2. **Quit Midway**: User presses back or minimizes app while tutorial is showing
3. **Return**: User reopens app or returns to the activity
4. **Resume**: Tutorial automatically continues from the exact same step
5. **Complete**: Tutorial finishes and progresses are tracked normally

## How It Works (For Developers)

### In EmailCompositionActivity

```java
// In onCreate - Check if resuming a previous session
TutorialManager.TutorialResumeData resumeData = 
    TutorialManager.getSavedTutorialForResume();
if (resumeData != null && resumeData.flow == TutorialFlow.EMAIL_GAME_TUTORIAL) {
    resumeEmailGameTutorial(resumeData.stepIndex);
    TutorialManager.clearTutorialResumeData();
}

// In onPause - Save current progress if tutorial is showing
if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
    TutorialManager.saveTutorialProgressForResume(
        TutorialFlow.EMAIL_GAME_TUTORIAL,
        tutorialOverlayManager.getCurrentStepIndex()
    );
}
```

### In WorkPhaseActivity

```java
// In onPause - Save when tutorial is interrupted
if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
    int stepIndex = tutorialOverlayManager.getCurrentStepIndex();
    TutorialManager.saveTutorialProgressForResume(currentTutorialFlow, stepIndex);
}

// In onResume - Auto-open UI if needed
TutorialManager.TutorialResumeData resumeData = 
    TutorialManager.getSavedTutorialForResume();
if (resumeData != null && resumeData.flow != TutorialFlow.EMAIL_GAME_TUTORIAL) {
    handleTutorialAutoUIOpen(resumeData.flow);
}
```

## Using This Feature in Your Own Tutorials

To add tutorial persistence to a new tutorial in any activity:

### Step 1: Save Progress on Each Step
Add a step listener to your tutorial:

```java
tutorialOverlayManager.setOnTutorialStepListener(
    new TutorialOverlayManager.OnTutorialStepListener() {
        @Override
        public void onStepShown(int index, TutorialStepData step) {
            // Save the current step when it's shown
            TutorialManager.saveTutorialProgressForResume(YOUR_TUTORIAL_FLOW, index);
        }
        
        @Override
        public void onStepAdvanced(int index) {
            // Save the next step when user advances
            TutorialManager.saveTutorialProgressForResume(YOUR_TUTORIAL_FLOW, index + 1);
        }
    }
);
```

### Step 2: Clear on Completion
Update your complete listener:

```java
.setOnTutorialCompleteListener(() -> {
    TutorialManager.clearTutorialResumeData();
    // ... rest of completion logic
})
```

### Step 3: Handle Resume in onCreate
Check for saved tutorial and resume:

```java
TutorialManager.TutorialResumeData resumeData = 
    TutorialManager.getSavedTutorialForResume();
if (resumeData != null && resumeData.flow == YOUR_TUTORIAL_FLOW) {
    resumeYourTutorial(resumeData.stepIndex);
    TutorialManager.clearTutorialResumeData();
}
```

### Step 4: Save in onPause
Capture state when user leaves:

```java
@Override
protected void onPause() {
    super.onPause();
    if (tutorialOverlayManager != null && tutorialOverlayManager.isShowing()) {
        TutorialManager.saveTutorialProgressForResume(
            YOUR_TUTORIAL_FLOW,
            tutorialOverlayManager.getCurrentStepIndex()
        );
    }
}
```

## API Reference

### TutorialManager Methods

```java
// Save tutorial progress for later resuming
void saveTutorialProgressForResume(TutorialFlow flow, int stepIndex)

// Get saved tutorial progress
TutorialResumeData getSavedTutorialForResume()

// Clear saved resume data
void clearTutorialResumeData()

// Inner class to hold resume data
class TutorialResumeData {
    TutorialFlow flow;
    int stepIndex;
}
```

### Lifecycle Hooks

```java
// In onCreate - Check and resume
TutorialManager.TutorialResumeData resumeData = 
    TutorialManager.getSavedTutorialForResume();

// In onPause - Save progress
TutorialManager.saveTutorialProgressForResume(flow, stepIndex);

// On completion - Clean up
TutorialManager.clearTutorialResumeData();
```

## SharedPreferences Storage

The tutorial resume data is stored locally in SharedPreferences:

- **Keys**: `tutorial_flow_resume`, `tutorial_step_resume`
- **Scope**: App-wide (survives activity recreation)
- **Persistence**: Permanent until explicitly cleared
- **Isolation**: Each tutorial flow type has its own save

## Important Notes

⚠️ **Always clear resume data** after resuming the tutorial  
⚠️ **Save in onPause** to catch app minimization  
⚠️ **Check in onCreate** to handle activity recreation  
⚠️ **Initialize TutorialManager** early (in Application.onCreate or main Activity.onCreate)  
⚠️ **Use proper flow types** - ensure TutorialFlow enum has your flow type

## Troubleshooting

### Tutorial doesn't resume
- Check that resume data is being saved in onPause
- Verify TutorialManager is initialized with context
- Check that you're calling `getSavedTutorialForResume()` in onCreate

### Tutorial resumes incorrectly
- Ensure step listener is saving progress correctly
- Verify step indices match between save and restore
- Check that OnTutorialCompleteListener is clearing resume data

### UI doesn't auto-open
- Add logic to `handleTutorialAutoUIOpen()` for your flow type
- Ensure UI elements are initialized before opening
- Check that tutorial flow enum matches the handler case

### Resume data persists after reset
- Verify `TutorialManager.reset()` is clearing resume data
- Check that reset is being called on game restart
- Clear app data from settings if stuck

## Testing Checklist

- [ ] Start tutorial and quit midway
- [ ] Reopen app and verify tutorial resumes
- [ ] Complete tutorial and verify resume data is cleared
- [ ] Test with app minimization and returning
- [ ] Test with different tutorial flows
- [ ] Test with game reset between sessions
- [ ] Verify UI elements auto-open correctly

