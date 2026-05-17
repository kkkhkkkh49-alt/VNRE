# Tutorial Resume Fix - Test Guide

## Issue Fixed
**What was wrong**: When user quit mid-tutorial and returned (pause/resume or new game continue), the tutorial would restart from step 1 instead of resuming from the saved step.

**Root cause**: Resume data (flow + step) was being saved to database, but the code checking for it in `onCreate()` was looking at the old SharedPreferences key instead of the database.

**What changed**:
1. `WorkPhaseActivity.onCreate()` now checks `getSavedTutorialForResume()` (database) first
2. `TutorialManager.getSavedTutorialStepIndex()` now reads from database resume data first

---

## Test Scenario: Quit Mid-Tutorial & Resume

### Test Case 1: Pause & Resume (Exact Step Recovery)
**Goal**: Verify tutorial resumes at exact same step after pause

1. Start fresh game (Day 1 new game)
2. Advance through welcome screen
3. Reach any tutorial step (e.g., "Document Monitor Intro" or status bar highlight)
   - Note which **step number** is showing (e.g., step 2/6)
4. Press **Home** button (app goes to background)
5. Wait 3 seconds
6. Tap app icon to return
7. **VERIFY**: 
   - ✅ Same tutorial overlay appears (same step, same flow)
   - ✅ Not step 1, not a fresh start
   - ✅ Step counter shows same position (e.g., still step 2/6)

---

### Test Case 2: Force-Stop & Resume (Critical)
**Goal**: Verify database persistence survives force-stop

1. Start game, advance to step 3 (e.g., email monitor intro)
2. Settings → Apps → VNRE → **Force Stop**
3. Reopeniapp icon
4. **VERIFY**:
   - ✅ Tutorial resumes at step 3 (not step 1)
   - ✅ Database loaded the saved flow + step
   - ✅ No crash on resume

---

### Test Case 3: Continue Game Day 1→2 (If Applicable)
**Goal**: Verify resume works across days if tutorial isn't complete by Day 1 end

1. Start Day 1, tutorial begins
2. Advance to step 4-5 of tutorial
3. Continue playing (finish Day 1 shift)
4. Progress to Day 2
5. **VERIFY**:
   - Tutorial either:
     - (A) Resumes at same step if not completed, OR
     - (B) Shows completed message if finished, OR
     - (C) Doesn't show (already completed)

---

### Test Case 4: Tutorial Completion & Cleanup
**Goal**: Verify resume data clears after completion

1. Complete entire tutorial
2. Close app
3. Reopen app (Day 2+)
4. **VERIFY**:
   - ✅ No tutorial overlay appears
   - ✅ Resume data was cleared
   - ✅ Game plays normally

---

### Test Case 5: Multiple Pause/Resume Cycles
**Goal**: Verify save persists through multiple pauses

1. Start tutorial, advance to step 2
2. Press Home, wait, return → verify at step 2
3. Press Home again, wait, return → verify still at step 2
4. Advance to step 3
5. Press Home, wait, return → **VERIFY**: at step 3 (not step 2)

---

## What the Logs Should Show
Open Logcat (Android Studio) and search for `TutorialDB`:
- On save: `saveProgress` called with correct flow + step
- On resume: `SwitchBoard returning flow + stepIndex from DB
- On complete: `clearProgress` called

No exceptions = ✅ Good

---

## Checklist: All Tests Pass?
- [ ] Test 1: Pause/Resume works (same step)
- [ ] Test 2: Force-Stop/Resume works (database intact)
- [ ] Test 3: Day 1→2 transition (if applicable)
- [ ] Test 4: Completion clears data
- [ ] Test 5: Multiple pause cycles preserve step

**If all checks pass**: ✅ **Tutorial resume is fixed!**

**If any test fails**: 
- Check Logcat for `TutorialDB` errors
- Verify step number in logs vs. UI
- Report exact step where it breaks

