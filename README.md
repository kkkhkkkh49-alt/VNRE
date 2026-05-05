# VNRE - Virtual Office Survival Game

A roguelike survival game where you play as an overworked office employee trying to balance work performance, mental health, and financial stability.

## Game Overview

VNRE is a resource management game with two distinct phases: **Work Phase** and **Home Phase**. Your goal is to survive as many days as possible while managing three critical resources: **Energy**, **Sanity**, and **Money**.

## Core Gameplay Loop

### Work Phase (9:00 AM - 5:00 PM)

During work hours, you must complete two types of tasks while managing time pressure:

#### Document Stamping
- **Objective**: Review incoming documents and stamp them as **Approved** (green stamp) or **Denied** (red stamp)
- **Mechanic**: Drag stamps onto documents to process them
- **Scoring**:
  - Correct decision: +$10
  - Incorrect decision: -$5, -10 Sanity
- **Difficulty Scaling**: Error probability increases each day (20% on Day 1 → 70% on Day 20+)
- **Common Errors**: Expired dates, missing IDs, invalid name formats, suspicious patterns

#### Email Processing
- **Objective**: Respond to emails in your inbox
- **Manual Response**: Choose from 3 pre-written options (costs 5 Energy, takes 1 hour)
- **AI Auto-Reply**: Uses 1 of 3 daily AI charges (no energy cost, instant)
  - Can use real AI API if configured in settings
  - Falls back to mock responses if no API key provided
- **Strategy**: Save AI charges for complex emails or when energy is low

#### Time Pressure
- Real-time timer: 1 in-game hour = 10 real-time seconds
- Work day ends at 5:00 PM
- Passive sanity drain throughout the day
- Must meet daily quotas:
  - Document quota: 5 + (Day × 2)
  - Email quota: 2 + Day

#### End of Shift
At 5:00 PM, you receive a paycheck based on performance:
- Base pay: $100
- Mistake penalty: -$5 per mistake
- Missed quota penalty: -$10 per missed document/email
- Final pay cannot be negative

### Home Phase (5:00 PM - Sleep)

After work, you must recover sanity before the next day:

#### Sanity Recovery Activities
- **Play Games**: Costs 2 hours, gains 20 Sanity (40 with Gaming PC upgrade)
- **Watch TV**: Costs 1 hour, gains 15 Sanity
- **Shop**: Purchase upgrades and consumables

#### Sleep Mechanics
- Sleep timing determines next day's Energy:
  - 10:00 PM or earlier: 100% Energy
  - After 10:00 PM: -10% Energy per hour
  - Minimum Energy: 40% (even if you sleep at 6 AM)
- **Warning**: If you stay up past 2:00 AM, you're forced to sleep with minimal energy

#### Shop System
Access the shop from home to purchase:
- **Premium Coffee** ($20): Consumable - grants 120% Energy next day
- **Gaming PC** ($150): Permanent upgrade - doubles sanity recovery from gaming

## Resource Management

### Energy (0-100%)
- **Used by**: Manual email responses (5 energy each)
- **Recovery**: Determined by sleep timing
- **Game Over**: If Energy reaches 0, you pass out at work and get fired

### Sanity (0-100%)
- **Drained by**: 
  - Passive work stress (continuous drain)
  - Incorrect document decisions (-10)
  - Mistakes (-10 additional penalty)
- **Recovered by**: Home activities (games, TV)
- **Burnout**: If Sanity reaches 0, you suffer a burnout penalty:
  - 50% Energy reduction next day
  - Lose $50
  - Sanity recovers to 20%

### Money
- **Earned by**: 
  - Correct document decisions (+$10)
  - End-of-shift paycheck
- **Spent on**: Shop items
- **Game Over**: If Money goes negative, you can't pay rent and get evicted

## Tutorial System

On Day 1, a guided tutorial teaches core mechanics:
1. **STAMPING**: Learn document approval system
2. **EMAILS**: Learn email processing and AI charge management
3. **CLOCK**: Understand time pressure and quotas
4. **HOME_ACTIONS**: Learn sanity recovery and sleep timing

The tutorial pauses the game timer to ensure you learn mechanics before facing pressure.

## Difficulty Progression

The game gets harder each day:
- **Day 1**: 20% error rate in documents, 7 document quota, 3 email quota
- **Day 10**: 50% error rate, 25 document quota, 12 email quota
- **Day 20+**: 70% error rate, 45+ document quota, 22+ email quota
- Email pile-up rate increases (emails arrive faster as days progress)

## Game Over Conditions

The game ends if either condition is met:
1. **Exhaustion**: Energy reaches 0 (passed out at work, fired)
2. **Eviction**: Money goes negative (couldn't pay rent)

When game over occurs, all progress is wiped (roguelike design).

## Technical Features

### Architecture
- **Singleton Pattern**: GameManager and TutorialManager use singleton for global state
- **State Machine**: Tutorial system uses clean state machine pattern
- **Single Responsibility**: Separate classes for document/email generation
- **Object-Oriented Design**: Encapsulated purchase logic, modular activities

### UI/UX
- **Immersive Mode**: Full-screen gameplay with hidden system bars
- **Drag-and-Drop**: Custom stamp implementation with smooth finger-following
- **Game Feel**: Screen shake, haptic feedback, audio feedback ("juice")
- **Real-time Timer**: Handler-based game loop with tick-based time progression

### Audio & Haptics
- SoundPool for short sound effects (stamp, purchase)
- Vibration API for haptic feedback
- Modern VibrationEffect on Android O+, legacy fallback for older devices

## File Structure

### Core Game Logic
- `GameManager.java`: Global state management, resource tracking, game loop
- `TutorialManager.java`: Tutorial state machine and progression
- `Document.java` / `DocumentGenerator.java`: Document data and generation
- `Email.java` / `EmailGenerator.java`: Email data and generation

### Activities
- `WorkPhaseActivity.java`: Main gameplay (stamping minigame, timer, quotas)
- `EmailActivity.java`: Email inbox and response system
- `HomeActivity.java`: Home phase activities and shop access
- `ShopDialog.java`: In-game store for upgrades/consumables

## Strategy Tips

1. **Prioritize AI Charges**: Use your 3 daily AI charges when energy is low or for complex emails
2. **Watch the Clock**: Balance sanity recovery with sleep timing - staying up late hurts next day's performance
3. **Invest Wisely**: Gaming PC pays off long-term by doubling sanity recovery
4. **Accuracy Over Speed**: Mistakes cost both money and sanity - take time to review documents
5. **Manage Burnout**: If sanity is critical, prioritize recovery over quota completion

## Development Notes

- **API Integration**: Email AI response supports real OpenAI/Anthropic API (configure in settings)
- **Sound Files**: TODO - Add actual sound files to `res/raw/` for stamp and purchase effects
- **Localization**: Tutorial messages centralized in TutorialManager for easy translation
- **Testing**: Tutorial can be skipped via `TutorialManager.skip()` for testing purposes

---

**Version**: 1.0  
**Platform**: Android  
**Genre**: Roguelike Survival / Resource Management
