# VNRE Gameplay Execution Flow

## Application Entry Points & Flow

### 1. App Launch → MainActivity
**File**: `MainActivity.java`

**Execution Flow**:
1. `onCreate()` initializes SharedPreferences for API key storage
2. Sets up 3 main buttons:
   - **btnStartGame** → Launches `IntroActivity.java`
   - **btnSettings** → Shows settings dialog (API key input only)
   - **btnWiki** → Shows game info dialog
3. Calls `hideSystemBars()` for immersive mode

---

### 2. Story Intro → IntroActivity
**File**: `IntroActivity.java`

**Execution Flow**:
1. `onCreate()` initializes 4 story frames with typewriter text effect
2. Displays frames sequentially:
   - Frame 1: "You just got a new job at a corporate office..."
   - Frame 2: "The pay is terrible, but you have no other options..."
   - Frame 3: "Don't mess up. One mistake and you're out on the street."
   - Frame 4: "Let's see how long you can survive in this rat race..."
3. **Auto-advance**: 3-second timer after typewriter completes
4. **Tap to skip**: User can tap to skip typewriter or advance frame
5. After last frame → Launches `WorkPhaseActivity.java`

---

### 3. Work Phase → WorkPhaseActivity
**File**: `WorkPhaseActivity.java`

#### Initialization (onCreate)
```java
1. Get GameManager singleton instance
2. Set daily quotas based on current day:
   - Documents: 5 + (currentDay × 2)
   - Emails: 2 + currentDay
3. Generate initial email queue (HR, IT messages)
4. Initialize all UI views (monitors, buttons, status bar)
5. Initialize animations (m01-m11 document, tile010-tile000 maintenance)
6. Load first document via DocumentGenerator
7. Check tutorial state:
   - IF tutorial active:
     - IF gameManager.isTutorialCompleted() == true:
       → Show custom dialog: "Skip Tutorial?" with "Never show tutorial again" checkbox
     - ELSE (first time player):
       → Show tutorialOverlay, timer PAUSED
       → "Skip Tutorial ->" button visible at top right (TextView, no background)
   - ELSE → Start work day timer immediately
```

#### Core Game Timer (startWorkDayTimer)
```java
- TICK_INTERVAL_MS = 100ms (10 ticks per second)
- TIME_INCREMENT_PER_TICK = 0.01f (1 tick = 0.01 in-game hour)
- SANITY_DRAIN_PER_TICK = 0.05f (sanity drains continuously)
- WORK_END_HOUR = 17 (5:00 PM)

Every 100ms:
1. Advance time: timeOfDay += 0.01
2. Drain sanity: sanity -= 0.05
3. Update status bar display
4. IF timeOfDay >= 17:00 → Call finishDay()
5. IF sanity <= 0 OR energy <= 0 → Call handleGameOver()
```

#### Document Monitor Flow
**Opening Document Monitor**:
```java
1. Hide all UI buttons (Document, Email, Coffee, StatusBar)
2. Show documentSection with elevation 100dp
3. Hide documentContentOverlay (UI hidden initially)
4. Play forward animation: m01 → m11 (11 frames × 50ms = 550ms)
5. After 600ms delay → Show documentContentOverlay
6. Display current document:
   - tvApplicantName: "NAME: " + currentDocument.getApplicantName()
   - tvDate: "DATE: " + currentDocument.getDate()
   - tvIdNumber: "ID: " + currentDocument.getIdNumber()
```

**Processing Document Decision**:
```java
processDocumentDecision(isApproved):
1. Check if decision matches document.isValid()
2. IF correct:
   - money += $10
   - documentsProcessed++
3. IF wrong:
   - money -= $5
   - sanity -= 10
   - mistakesMade++
   - triggerHaptics() (50ms vibration)
4. Check game over conditions
5. IF not game over → loadNextDocument() after 300ms delay
6. DocumentGenerator.generateNextDocument(currentDay):
   - Error chance: min(70, 20 + (day × 3))%
   - Random name from FIRST_NAMES + LAST_NAMES
   - Random date (valid 2020-2024 OR expired 1990-1999)
   - Random ID (valid 4-digit OR invalid short ID)
```

**Closing Document Monitor**:
```java
1. Hide documentContentOverlay immediately
2. Play reverse animation: m11 → m01
3. After 1100ms (500ms delay + 600ms animation):
   - Hide documentSection
   - Stop animation
   - Show all UI buttons again
   - Resume work timer
```

#### Maintenance Monitor Flow
**Opening Maintenance Monitor**:
```java
1. Hide all UI buttons
2. Show emailSection with 80% width constraint
3. Hide emailContentOverlay
4. Play animation: tile010 → tile000 (11 frames × 80ms = 880ms)
5. After 600ms delay → Show emailContentOverlay
6. Display maintenance UI:
   - INBOX TERMINAL row (OPEN button)
   - SMTP SERVER row (SEND button)
   - AI ASSIST: X/3 display
   - REBOOT COMMUNICATIONS row
   - EXIT button
```

**Inbox Terminal (showInboxDialog)**:
```java
1. PAUSE work timer (stopWorkDayTimer)
2. Show AlertDialog with email queue
3. IF emails exist:
   - Display sender + subject for each
   - "Open First" button → Calls openEmail(0)
4. "Close" button → RESUME work timer (startWorkDayTimer)
```

**Open Email (openEmail)**:
```java
1. Remove email from queue
2. emailsProcessed++
3. Show AlertDialog:
   - Title: email.subject
   - Message: email.content + "\n\nUse AI Assist?"
4. "AI Reply" button:
   - IF aiChargesRemaining > 0:
     - useAiCharge() (decrement counter)
     - updateAiChargesDisplay()
     - Toast: "AI Handled Response"
   - ELSE: Toast "No Charges Left"
5. "Manual" button: Just closes dialog
6. Both buttons → RESUME work timer
```

**Send Email (showSendEmailDialog)**:
```java
1. PAUSE work timer
2. Show AlertDialog: "Send daily report to HR?"
3. "Send" button:
   - emailsProcessed++
   - updateStatusBar()
4. "Cancel" button: Do nothing
5. Both buttons → RESUME work timer
```

**Closing Maintenance Monitor**:
```java
1. Hide emailContentOverlay immediately
2. Play reverse animation: tile000 → tile010
3. After 900ms (880ms animation + buffer):
   - Hide emailSection
   - Show all UI buttons
   - Resume work timer
```

#### Coffee Break Flow
**Launching Coffee Break**:
```java
launchCoffeeBreak():
1. PAUSE work timer (stopWorkDayTimer)
2. Start CoffeeBreakActivity with slide animation
```

**CoffeeBreakActivity**:
```java
1. Show coffee drinking animation (fade in/out)
2. BREAK_DURATION_MS = 3000ms (3 seconds real-time)
3. After 3 seconds:
   - energy += 15.0f
   - Display "Break Complete!" + "Energy Recovered: +15"
   - Enable "Return to Work" button
4. Player taps button → Returns to WorkPhaseActivity
5. Work timer automatically RESUMES in onResume()
```

#### End of Work Day (finishDay)
```java
1. STOP work timer
2. Calculate pay:
   - basePay = 100
   - penalty = mistakesMade × $5
   - finalPay = max(0, basePay - penalty)
3. money += finalPay
4. Show AlertDialog:
   - Title: "Shift Complete"
   - Message: "Base Pay: $100\nPenalties: -$X\n\nTotal: $Y"
5. "Go Home" button:
   - finish() // Close WorkPhaseActivity
   - Launch HomeActivity
```

---

### 4. Home Phase → HomeActivity
**File**: `HomeActivity.java`

#### Initialization (onCreate)
```java
1. Get GameManager and TutorialManager instances
2. Initialize all UI views:
   - tvSanity, tvEnergy, tvMoney, tvClock (status display)
   - pbSanity, pbEnergy (progress bars)
   - btnPlayGames, btnWatchTV, btnSleep, btnShop (action buttons)
3. Set button click listeners
4. Check tutorial: IF at HOME_ACTIONS step → Show tutorial overlay
5. Call updateUI() to display current stats
```

#### Home Activities
**Play Games (btnPlayGames)**:
```java
performActivity(2.0f hours, sanityGain):
1. Check if newTime >= 26.0f (2:00 AM):
   - IF yes → Force sleep (goToSleep())
   - ELSE:
     - timeOfDay += 2.0 hours
     - sanity += (hasGamingPC ? 40.0f : 20.0f)
     - IF timeOfDay >= 26 → Force sleep
     - ELSE → updateUI()
```

**Watch TV (btnWatchTV)**:
```java
performActivity(1.0f hours, 15.0f sanity):
1. Same logic as games but:
   - Costs 1 hour
   - Gains 15 sanity (no upgrade bonus)
```

**Shop (btnShop)**:
```java
openShop():
1. Create ShopDialog
2. Show dialog with 2 items:
   - Premium Coffee ($20): setCoffeeBuff(true) → 120% energy tomorrow
   - Gaming PC ($150): setGamingPC(true) → Permanent sanity boost (doubles game recovery)
3. IF purchased:
   - Deduct money
   - Play purchase sound (SoundPool)
   - Show Toast confirmation
4. Gaming PC button disabled after purchase (one-time buy)
```

**Sleep (btnSleep)**:
```java
goToSleep():
1. Get current sleep hour
2. Calculate energy for tomorrow:
   - IF sleepHour >= 22 (10 PM): energyGain = 100%
   - IF sleepHour between 0-6 (midnight-6 AM): energyGain = 100% - (hoursLate × 10%)
   - IF sleepHour between 6-22: energyGain = 100%
   - Minimum energy: 40%
3. Apply energy: energy = energyGain
4. Apply coffee buff IF purchased: energy = 120%
5. Check burnout:
   - IF sanity <= 0:
     - isBurnoutDay = true
     - energy *= 0.5 (50% reduction)
     - money -= $50
     - sanity = 20%
6. Advance day: currentDay++, timeOfDay = 8:00 AM
7. Reset AI charges: aiChargesRemaining = 3
8. Launch WorkPhaseActivity (new work day begins)
9. finish() // Close HomeActivity
```

---

### 5. Tutorial System → TutorialManager
**File**: `TutorialManager.java`

#### Tutorial Steps (State Machine)
```java
Enum TutorialStep:
1. STAMPING → "Welcome... Drag the Green stamp if correct, Red if wrong"
2. EMAILS → "Good. Now check your Inbox. Use your 3 AI Auto-Replies..."
3. CLOCK → "You have a quota before 5:00 PM. Every mistake costs Sanity..."
4. HOME_ACTIONS → "You survived. Play games or watch TV to recover Sanity..."
5. DONE → Tutorial complete
```

#### Tutorial Activation Logic
```java
isTutorialActive():
- Returns TRUE only if:
  1. currentDay == 1 (Day 1 only)
  2. currentStep != DONE
  3. !gameManager.isTutorialCompleted() (player hasn't permanently skipped)

Flow:
1. WorkPhaseActivity.onCreate() checks isTutorialActive()
2. IF true:
   - IF gameManager.isTutorialCompleted() == true:
     → Show custom dialog: "Skip Tutorial?" with "Never show tutorial again" checkbox
   - ELSE (first time player):
     → Show tutorialOverlay, timer PAUSED
     → "Skip Tutorial ->" button visible at top right (TextView, no background)
3. User clicks "GOT IT" dismiss → advanceToNextStep()
4. IF step was HOME_ACTIONS → advanceToNextStep() → DONE
5. Once DONE, tutorial never shows again (unless resetGame())

#### Skip Tutorial Flow (First Time)
```java
showSkipTutorialConfirmation():
1. User clicks "Skip Tutorial ->" text button
2. Show AlertDialog:
   - Title: "Skip Tutorial?"
   - Message: "Are you sure you want to skip the tutorial?"
   - Buttons: "Yes" / "No"
3. IF "Yes" clicked:
   - tutorialManager.skip() // Sets step to DONE
   - tutorialOverlay.setVisibility(GONE)
   - startWorkDayTimer() // Resume game
   - Toast: "Tutorial Skipped"
4. IF "No" clicked:
   - Dialog dismissed, tutorial continues
```

#### Skip Tutorial Flow (Returning Player)
```java
showSkipTutorialConfirmationDialog():
1. Player starts new game after completing tutorial before
2. Show custom dialog with layout (dialog_skip_tutorial.xml):
   - Title: "Skip Tutorial?"
   - Message: "Do you want to skip the tutorial?"
   - CheckBox: "Never show tutorial again"
   - Buttons: "Yes" / "No"
3. IF "No" clicked:
   - Dialog dismissed
   - Show tutorialOverlay normally
4. IF "Yes" clicked:
   - IF checkbox checked:
     - gameManager.setTutorialCompleted(true) // Permanent skip
   - tutorialManager.skip()
   - dialog.dismiss()
   - startWorkDayTimer()
   - Toast: "Tutorial Skipped"
```

#### Permanent Tutorial Skip
```java
GameManager.tutorialCompleted flag:
- Persists across game resets (not wiped by resetGame())
- Only reset by TutorialManager.reset() (full fresh start)
- When true: TutorialManager.isTutorialActive() returns false
- Prevents tutorial from ever showing again unless manually reset
```

---

### 6. Game Over Conditions

#### GameManager.checkGameOverStates()
```java
1. IF energy <= 0:
   - isGameOver = true
   - Message: "You passed out from exhaustion and were fired!"
   
2. IF money < 0:
   - isGameOver = true
   - Message: "You couldn't pay rent and were evicted!"
```

#### WorkPhaseActivity.handleGameOver()
```java
1. STOP work timer
2. Show AlertDialog:
   - Title: "TERMINATED"
   - Message: "You failed to meet corporate standards."
3. "Restart" button:
   - gameManager.resetGame() // Wipes ALL progress
   - TutorialManager.reset() // Resets tutorial
   - recreate() // Restart activity fresh
```

---

## Resource Flow Summary

### Energy Flow
```
SLEEP → Sets starting energy for day (40%-120%)
    ↓
WORK PHASE → Decays slowly (passive drain)
    ↓
MANUAL EMAIL → -5 energy per response
    ↓
COFFEE BREAK → +15 energy (3-second mini-game)
    ↓
BURNOUT → -50% energy penalty
```

### Sanity Flow
```
HOME ACTIVITIES → +15 to +40 sanity (games/TV)
    ↓
WORK PHASE → Continuous passive drain (-0.05 per tick)
    ↓
WRONG DOCUMENT → -10 sanity per mistake
    ↓
BURNOUT → Reset to 20% (if hits 0)
```

### Money Flow
```
CORRECT DOCUMENT → +$10
    ↓
END OF DAY PAYCHECK → $100 - (mistakes × $5)
    ↓
WRONG DOCUMENT → -$5
    ↓
SHOP PURCHASES → -$20 (coffee) or -$150 (PC)
    ↓
BURNOUT → -$50 penalty
```

---

## Animation & Visual Effects

### Document Monitor
- **Open**: m01 → m02 → ... → m11 (forward, 550ms)
- **Close**: m11 → m10 → ... → m01 (reverse, 550ms)
- **ScaleType**: fitXY (fills screen)

### Maintenance Monitor
- **Open**: tile010 → tile009 → ... → tile000 (880ms)
- **Close**: tile000 → tile001 → ... → tile010 (880ms)
- **Width**: 80% of screen (constrained)
- **Position**: -40dp bottom margin, 20dp top margin, -40dp translationY

### Haptics
- **Vibration**: 50ms on wrong document decision
- Uses VibrationEffect on Android O+, legacy fallback for older devices

---

## File Dependencies & Architecture

### Singleton Pattern
```
GameManager (global state)
    ↓ Used by
WorkPhaseActivity, HomeActivity, CoffeeBreakActivity, ShopDialog

TutorialManager (tutorial state)
    ↓ Used by
WorkPhaseActivity, HomeActivity
```

### Data Generation
```
DocumentGenerator.generateNextDocument(day)
    ↓ Returns
Document (name, date, id, isValid, errorType)

EmailGenerator (similar pattern for emails)
```

### Activity Transitions
```
MainActivity → IntroActivity → WorkPhaseActivity → HomeActivity
                    ↓                    ↓
              CoffeeBreakActivity   ShopDialog (modal)
```

---

## Key Constants Reference

| Constant | Value | Purpose |
|----------|-------|---------|
| TICK_INTERVAL_MS | 100ms | Game loop tick rate |
| TIME_INCREMENT_PER_TICK | 0.01f | Hours added per tick |
| SANITY_DRAIN_PER_TICK | 0.05f | Sanity loss per tick |
| WORK_END_HOUR | 17 | 5:00 PM shift end |
| BREAK_DURATION_MS | 3000ms | Coffee break duration |
| ENERGY_RECOVERY | 15.0f | Coffee break energy gain |
| COFFEE_COST | $20 | Premium coffee price |
| PC_COST | $150 | Gaming PC price |
| MAX_ENERGY | 100.0f | Energy cap |
| MAX_SANITY | 100.0f | Sanity cap |

---

**Document Version**: 1.0  
**Last Updated**: Based on current codebase analysis
