# Tutorial Fix Verification Guide

## What Was Fixed
The tutorial now uses atomic transactional database saves instead of multiple separate saves, preventing partial-write bugs when the app is paused or killed during a tutorial.

## Test These Scenarios (Do them in order)

### Test 1: Fresh Tutorial Start & Basic Flow
1. Install/run the app fresh (or clear app data)
2. Start a new game (Day 1 tutorial should activate)
3. Complete the welcome screen and step through 2-3 tutorial steps
4. **Expected**: Tutorial overlays appear correctly, buttons respond

✅ **Pass if**: Tutorial flows smoothly without UI freezing or wrong overlays showing

---

### Test 2: Pause & Resume During Tutorial (Key Test)
1. Start tutorial, advance to any step (e.g., document/email view)
2. Press **Home** button (don't kill app, just pause it)
3. Wait 5 seconds
4. Tap app icon to return
5. **Expected**: Tutorial resumes at the **exact same step** you left

✅ **Pass if**: Overlay and step match where you paused; no "soft lock" (buttons unresponsive)

---

### Test 3: Force-Stop & Resume (Critical Test)
1. Start tutorial, advance to any step (e.g., highlight energy or document monitor)
2. Open **Settings** → **Apps** → **VNRE** (or your app name) → **Force Stop**
3. Reopen the app by tapping the app icon
4. **Expected**: Tutorial resumes at the **exact same step**; database restored the state

✅ **Pass if**: Same step restored; game state consistent

---

### Test 4: Email Game Tutorial Resume
1. Progress through work-phase tutorial until you reach **Email Manual Reply**
2. Click "Manual Reply" → launches email-composition activity
3. Email game tutorial starts; advance to step 2 or 3
4. Press **Home** or force-stop (Settings → Force Stop)
5. Reopen app
6. **Expected**: Email game tutorial resumes at the same step

✅ **Pass if**: Email game overlay shows at correct step

---

### Test 5: Tutorial Completion & Cleanup
1. Complete the entire tutorial to the end
2. Close app completely
3. Reopen app (Day 2+)
4. **Expected**: No tutorial overlay; resume data cleared

✅ **Pass if**: Game plays without tutorial reappearing; no resume data persists

---

### Test 6: Skip Tutorial
1. Start game, reach tutorial screen
2. Tap **Skip Tutorial** button
3. Confirm in dialog
4. Close and reopen app
5. **Expected**: Tutorial does not appear again

✅ **Pass if**: Tutorial stays skipped

---

### Test 7: UI Responsiveness After Pause
1. Start tutorial, pause (press Home)
2. Resume
3. Try clicking all buttons (Approve, Reject, View Email, View Document, etc.)
4. **Expected**: All buttons respond immediately

✅ **Pass if**: No buttons are "stuck" or unresponsive; no hidden overlay blocking clicks

---

## What to Watch For (Red Flags)
- ❌ Tutorial overlay shows wrong step after resume
- ❌ Buttons don't respond (UI "soft lock") after resuming from pause
- ❌ Tutorial appears on Day 2+ after being completed
- ❌ Crash or exception in Logcat when resuming
- ❌ Resume data not cleared after tutorial completion

## If Something Fails
Check **Logcat** (Android Studio → View → Tool Windows → Logcat):
- Search for `TutorialDB` logs
- Look for any `Exception` or `Error` messages
- Note the exact step/scenario and report it

## Summary
All 7 tests pass = **Tutorial is fixed and bugproof** ✅
If any fail, check Logcat and report the issue.

