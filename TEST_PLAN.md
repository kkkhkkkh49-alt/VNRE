# Tutorial Persistence - Complete Test Plan

## Test Environment Setup

### Prerequisites
- Game APK built with tutorial persistence changes
- Device/emulator with Android 5.0+ (API 21+)
- Network optional (feature is offline)
- Sufficient storage for saved game data

### Test Account
- Fresh account for each test (no prior tutorial completion)
- Or clear app data between tests: Settings → Apps → VNRE → Clear Data

---

## Test Suite 1: Basic Resume Functionality

### Test 1.1: Resume Email Game Tutorial
**Objective**: Verify email game tutorial resumes from saved step

**Steps**:
1. Start new game (Day 1)
2. Progress through initial tutorials until email composition screen opens
3. Let email game tutorial start (Step 0: Introduction)
4. Wait for tutorial to advance to Step 3 (email blanks explanation)
5. **[QUIT]** Press back button or minimize app
6. ReOpen app within 5 minutes
7. **[VERIFY]** Tutorial should resume at Step 3, not restart from Step 0

**Expected Result**: Tutorial content matches Step 3, not introduction

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial shows Step 3 and continues from there
- ❌ FAIL: Tutorial restarts from beginning or shows wrong step

---

### Test 1.2: Resume After Multiple Intermediate Steps  
**Objective**: Verify persistence works at different step indices

**Steps**:
1. Start email game tutorial
2. Advance to Step 5 (swap words mention)
3. **[QUIT]** Exit activity
4. **[REOPEN]** Return to game
5. **[VERIFY]** Step 5 displays
6. **[ADVANCE]** Continue and go to Step 7 (send button)
7. **[QUIT]** Exit again
8. **[REOPEN]** Return to game
9. **[VERIFY]** Step 7 displays, not Step 5

**Expected Result**: Each resume shows the most recently saved step

**Pass/Fail Criteria**:
- ✅ PASS: Both Step 5 and Step 7 resume correctly
- ❌ FAIL: Shows wrong step or previous step instead

---

### Test 1.3: Verify Resume Data Cleared After Completion
**Objective**: Ensure resume data is removed after tutorial completes

**Steps**:
1. Interrupt tutorial at Step 4
2. Exit app (resume data saved)
3. Reopen app and resume from Step 4
4. Continue clicking Next through all remaining steps
5. Complete tutorial (Step 9: Success)
6. Exit app and close game
7. **[REOPEN]** Start new game on Day 1
8. **[VERIFY]** Email game tutorial starts fresh from Step 0, not Step 9

**Expected Result**: Resume data cleared, tutorial starts from beginning

**Pass/Fail Criteria**:
- ✅ PASS: New game shows tutorial Step 0
- ❌ FAIL: Shows Step 9 or any previous step instead

---

## Test Suite 2: Auto-UI Opening

### Test 2.1: Auto-Open Email View When Resuming
**Objective**: Verify email view automatically opens when resuming email tutorial

**Steps**:
1. Progress in main game until email view opens during tutorial
2. Exit email view and return to maintain email inbox visible
3. **[QUIT]** Close game or go to phone home
4. **[REOPEN]** Resume game
5. **[VERIFY]** Email inbox should be visible (auto-opened)

**Expected Result**: Email interface visible without user clicking anything

**Pass/Fail Criteria**:
- ✅ PASS: Email view auto-opens and tutorial continues
- ❌ FAIL: Main game view shows instead of email view

---

### Test 2.2: Auto-Open Document View When Resuming
**Objective**: Verify document view auto-opens for document tutorials

**Steps**:
1. Progress until document tutorial is active
2. Exit document view 
3. **[QUIT]** Exit app
4. **[REOPEN]** Return to game
5. **[VERIFY]** Document view should auto-open

**Expected Result**: Document interface visible, tutorial continues

**Pass/Fail Criteria**:
- ✅ PASS: Document view auto-opens
- ❌ FAIL: Requires manual click to open document

---

## Test Suite 3: Edge Cases & Error Handling

### Test 3.1: Rapid Pause/Resume Cycles
**Objective**: Verify correct state with rapid switching

**Steps**:
1. Start email game tutorial at Step 2
2. Quickly exit and reenter app 5 times
3. **[VERIFY]** Each time should resume from Step 2
4. No crashes or corrupted state

**Expected Result**: Consistent state, no data corruption

**Pass/Fail Criteria**:
- ✅ PASS: Always resumes from Step 2
- ❌ FAIL: Step increments incorrectly or crashes

---

### Test 3.2: Step Index Out of Bounds
**Objective**: Verify graceful handling of invalid step indices

**Steps**:
1. Manually corrupt saved step index (if possible) to value > 9
2. Reopen app with email game tutorial routine
3. **[VERIFY]** App doesn't crash, handles gracefully

**Expected Result**: Tutorial skips to end or starts fresh

**Pass/Fail Criteria**:
- ✅ PASS: App doesn't crash, tutorial completes or resets
- ❌ FAIL: App crashes or shows error

---

### Test 3.3: Resume with Missing Tutorial Flow
**Objective**: Verify handling of corrupted resume data

**Steps**:
1. Manually delete tutorial_flow_resume from shared preferences
2. Reopen app while tutorial supposed to resume
3. **[VERIFY]** App doesn't crash, starts fresh tutorial

**Expected Result**: Graceful degradation to fresh start

**Pass/Fail Criteria**:
- ✅ PASS: Fresh tutorial starts, no crash
- ❌ FAIL: App crashes or shows wrong content

---

### Test 3.4: Resume After Game Reset
**Objective**: Verify game reset properly clears resume data

**Steps**:
1. Interrupt tutorial at Step 4
2. Complete the day and reach game over
3. Select "New Game" / "Reset"
4. **[VERIFY]** Day 1 tutorial starts fresh from Step 0
5. NOT resuming from Step 4

**Expected Result**: Fresh game has fresh tutorial

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial starts from Step 0
- ❌ FAIL: Shows Step 4 or intermediate state

---

## Test Suite 4: Tutorial State Machine

### Test 4.1: Tutorial Complete Flow
**Objective**: Verify complete tutorial from start to finish with save/resume

**Steps**:
1. Start email game tutorial
2. Go through Steps 0, 1, 2
3. **[QUIT]** Exit at Step 3
4. **[RESUME]** Return to game
5. Continue Steps 3, 4, 5
6. **[QUIT]** Exit at Step 6
7. **[RESUME]** Return to game
8. Continue Steps 6, 7, 8 to completion
9. **[VERIFY]** Resume data cleared after Step 8 (final step)

**Expected Result**: Tutorial completes successfully with multiple quit/resume cycles

**Pass/Fail Criteria**:
- ✅ PASS: Each resume shows correct step, tutorial completes
- ❌ FAIL: Any step shows wrong content or resume fails

---

### Test 4.2: Tutorial Skip Behavior
**Objective**: Verify skipped tutorials don't leave resume data

**Steps**:
1. Start tutorial
2. Click "Skip Tutorial" button at any step
3. Confirm "Never show again" is checked
4. **[VERIFY]** Tutorial overlay closes
5. Exit app
6. **[REOPEN]** Start new game
7. **[VERIFY]** Tutorial doesn't show (correctly skipped)

**Expected Result**: Skip prevents both immediate and future tutorials

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial skipped and doesn't reappear
- ❌ FAIL: Tutorial shows again on new game

---

## Test Suite 5: Day 1 Specific

### Test 5.1: Day 1 Tutorial Progression
**Objective**: Verify tutorial properly gates progression through Day 1

**Steps**:
1. Start Day 1 (first time playing)
2. Progress through spotlight tutorial (welcome, highlights)
3. Process document (tutorial gates this action)
4. **[VERIFY]** Progress to emails tutorial
5. Interrupt and resume multiple times
6. Complete all tutorials
7. End shift
8. **[VERIFY]** Day 2 doesn't show tutorial overlay

**Expected Result**: Tutorial only shows on Day 1, completes, doesn't repeat

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial Day 1 only, completes successfully
- ❌ FAIL: Tutorial shows on Day 2 or doesn't complete Day 1

---

### Test 5.2: Day 1 Resume with Timer Running
**Objective**: Verify timer doesn't break during tutorial resume

**Steps**:
1. Start Day 1 tutorial
2. Wait for work day timer to start
3. Interrupt tutorial while timer is running
4. Resume tutorial
5. **[VERIFY]** Timer continues running correctly
6. Complete tutorial and verify gameplay continues

**Expected Result**: Timer unaffected by tutorial pause/resume

**Pass/Fail Criteria**:
- ✅ PASS: Timer continues correctly through resume
- ❌ FAIL: Timer resets or displays incorrectly

---

## Test Suite 6: Different Tutorial Flows

### Test 6.1: Email Workflow Tutorial
**Objective**: Test email-related tutorial flows

**Flows to test**:
- EMAIL_MONITOR_INTRO
- EMAIL_MONITOR_OPEN  
- EMAIL_INBOX_OPEN
- EMAIL_SELECT
- EMAIL_REPLY_CHOICE
- EMAIL_MANUAL_SELECTED
- EMAIL_GAME_TUTORIAL (main)

**Steps for each**:
1. Progress game to trigger specific flow
2. Interrupt at a tutorial step
3. Resume and verify correct state
4. Complete flow

**Expected Result**: All email flows save and resume correctly

**Pass/Fail Criteria**:
- ✅ PASS: All flows resume from correct step
- ❌ FAIL: Any flow shows wrong content

---

### Test 6.2: Document Workflow Tutorial  
**Objective**: Test document-related tutorial flows

**Flows to test**:
- DOCUMENT_MONITOR_INTRO
- DOCUMENT_VIEW_OPEN
- DOCUMENT_VALIDATION_GUIDE
- DOCUMENT_DECISION_MADE
- DOCUMENT_EXIT

**Steps for each**:
1. Process document during tutorial
2. Interrupt at tutorial step
3. Resume and verify
4. Complete flow

**Expected Result**: All document flows save and resume correctly

**Pass/Fail Criteria**:
- ✅ PASS: All flows resume correctly
- ❌ FAIL: Flows show wrong content

---

## Test Suite 7: Performance & Stability

### Test 7.1: Memory Leak Check
**Objective**: Verify no memory leaks from repeated resume

**Steps**:
1. Use Android Profiler to monitor memory
2. Resume tutorial 20 times
3. Monitor memory usage
4. Complete game session

**Expected Result**: Memory usage stable, no continuous growth

**Pass/Fail Criteria**:
- ✅ PASS: Memory stable, no unusual growth
- ❌ FAIL: Memory continuously increases (leak)

---

### Test 7.2: Crash Resistance
**Objective**: Verify app doesn't crash under stress

**Steps**:
1. Rapid quit/resume 50+ times
2. Try with device in different orientations
3. Interrupt during animation transitions
4. Force kill and restart app

**Expected Result**: App stable, no crashes

**Pass/Fail Criteria**:
- ✅ PASS: No crashes, data preserved
- ❌ FAIL: Any crash or ANR

---

### Test 7.3: Long Duration Resume
**Objective**: Verify resume works after extended absence

**Steps**:
1. Interrupt tutorial
2. Leave app in background for 1 hour
3. Return to app
4. Resume tutorial
5. Complete tutorial and session

**Expected Result**: Resume still works after long absence

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial resumes correctly
- ❌ FAIL: Resume data lost or app crashes

---

## Test Suite 8: Cross-Activity Transitions

### Test 8.1: Tutorial Active Across Activities
**Objective**: Verify tutorial state preserved across activity transitions

**Steps**:
1. Tutorial active in WorkPhaseActivity
2. Navigate to EmailCompositionActivity
3. Exit back to WorkPhaseActivity
4. **[VERIFY]** Tutorial resumes in correct state

**Expected Result**: Tutorial state preserved across transitions

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial continues after returning
- ❌ FAIL: Tutorial lost or resets

---

### Test 8.2: Home Button During Tutorial
**Objective**: Verify home button properly saves state

**Steps**:
1. Tutorial running in activity
2. Press home button
3. Return via app switcher or home screen
4. **[VERIFY]** Tutorial resumes

**Expected Result**: Home button triggers onPause save correctly

**Pass/Fail Criteria**:
- ✅ PASS: Tutorial resumes after home button
- ❌ FAIL: Tutorial state lost

---

## Testing Checklist

### Pre-Testing
- [ ] Build clean APK with tutorial persistence changes
- [ ] Test device/emulator ready
- [ ] All dependencies installed
- [ ] Network connectivity verified
- [ ] Device has sufficient storage

### During Testing
- [ ] Run tests in order (dependencies between suites)
- [ ] Log any crashes with stack traces
- [ ] Screenshot failures for documentation
- [ ] Note timing (some tests need real delays)
- [ ] Test multiple devices/emulators

### Post-Testing
- [ ] Compile results
- [ ] Categorize by severity
- [ ] Create bug reports for failures
- [ ] Document OS/device combinations tested
- [ ] Archive test logs

---

## Test Reporting

### For Each Failed Test

**Report Template**:
```
Test: [Name]
Status: FAIL/ERROR
Severity: Critical/High/Medium/Low

Steps to Reproduce:
1. ...
2. ...

Expected Result:
...

Actual Result:
...

Screenshots/Logs:
[Attach evidence]

Device:
- OS: Android X.X
- API Level: XX
- Device/Emulator: [Model]

Reproducibility: 
- First time
- Intermittent
- Always reproducible
```

---

## Success Criteria

**Overall Pass**: 95%+ of tests pass
**Critical Issues**: 0 crashes or data loss
**High Priority**: No tutorial shows wrong content
**Quality**: All performance tests pass

---

## Regression Testing

After any changes to tutorial system, re-run:
- Test 1.1 (Basic Resume)
- Test 4.1 (Complete Flow)
- Test 7.2 (Crash Resistance)
- All flows that were changed

---

## Automated Testing (Future)

Consider implementing:
- Unit tests for TutorialManager persistence methods
- Integration tests for activity lifecycle
- UI tests using Espresso for tutorial flow
- Performance tests for memory/CPU under stress

