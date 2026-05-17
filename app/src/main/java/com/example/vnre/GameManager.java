package com.example.vnre;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

public class GameManager {

    // Global Variables
    private int currentDay;
    /** Pay earned during the current work shift (resets each new work day). */
    private int shiftEarnings;
    /** Savings spent at home (shop, activities); persists across days. */
    private int bankBalance;
    /** Amount deposited at the last shift→home transition (for UI toast). */
    private int lastShiftDepositAmount;
    private float energy;
    private float sanity;
    private float timeOfDay; // 0-23.99 representing hours and minutes (e.g., 9.5 = 9:30 AM, 22.25 = 10:15 PM)
    private boolean isBurnoutDay;
    private boolean isGameOver;

    // Email System
    private List<Email> emailQueue;
    private int aiChargesRemaining; // Max 3 per day

    // Shop & Upgrades System
    private boolean hasGamingPC;  // Permanent upgrade: doubles sanity recovery from gaming
    private boolean hasCoffeeBuff; // Consumable: grants 120% energy next day



    // Tutorial System
    private boolean tutorialCompleted; // Tracks if player has completed tutorial at least once

    // Constants
    private static final float MAX_ENERGY = 100.0f;
    private static final float MAX_SANITY = 100.0f;
    /** In-game work shift: 9:00 AM through before 5:00 PM (shift ends at 5 PM). */
    public static final int WORK_START_HOUR = 9;
    public static final int WORK_END_HOUR = 17;
    /** Latest clock value before the player must sleep (home phase ends). */
    public static final float LATE_NIGHT_HOUR = 24f;

    // Singleton instance
    private static GameManager instance;
    private static Context appContext;

    /**
     * Initialize GameManager with context for SharedPreferences access
     */
    public static void init(Context context) {
        appContext = context != null ? context.getApplicationContext() : null;
    }

    /**
     * Listener for game state changes (Money, Energy, Sanity, Time)
     */
    public interface OnStateChangedListener {
        void onStatsChanged(float energy, float sanity, int shiftEarnings, int bankBalance, float time);
        void onDayAdvanced(int day);
        void onGameOver(String reason);
    }

    private final List<OnStateChangedListener> listeners = new ArrayList<>();

    public void addListener(OnStateChangedListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
            // Initial update
            listener.onStatsChanged(energy, sanity, shiftEarnings, bankBalance, timeOfDay);
        }
    }

    public void removeListener(OnStateChangedListener listener) {
        listeners.remove(listener);
    }

    private void notifyStatsChanged() {
        for (OnStateChangedListener listener : listeners) {
            listener.onStatsChanged(energy, sanity, shiftEarnings, bankBalance, timeOfDay);
        }
    }

    private void notifyDayAdvanced() {
        for (OnStateChangedListener listener : listeners) {
            listener.onDayAdvanced(currentDay);
        }
    }

    private void notifyGameOver(String reason) {
        for (OnStateChangedListener listener : listeners) {
            listener.onGameOver(reason);
        }
    }

    private GameManager() {
        // Initialize starting values
        currentDay = 1;
        shiftEarnings = 0;
        bankBalance = 0;
        lastShiftDepositAmount = 0;
        energy = MAX_ENERGY;
        sanity = MAX_SANITY;
        timeOfDay = 9; // Start at 9:00 AM (work hours begin)
        isBurnoutDay = false;
        isGameOver = false;

        // Initialize email system
        emailQueue = new ArrayList<>();
        aiChargesRemaining = 3; // Max 3 AI charges per day

        // Initialize shop & upgrades (Roguelike: start with nothing)
        hasGamingPC = false;
        hasCoffeeBuff = false;
        
        // Initialize tutorial system
        tutorialCompleted = false;
    }

    public static GameManager getInstance() {
        if (instance == null) {
            instance = new GameManager();
        }
        return instance;
    }

    // Getters
    public int getCurrentDay() {
        return currentDay;
    }

    public int getShiftEarnings() {
        return shiftEarnings;
    }

    public int getBankBalance() {
        return bankBalance;
    }

    public int getAndClearLastShiftDepositAmount() {
        int deposited = lastShiftDepositAmount;
        lastShiftDepositAmount = 0;
        return deposited;
    }

    public float getEnergy() {
        return energy;
    }

    public float getSanity() {
        return sanity;
    }

    public float getTimeOfDay() {
        return timeOfDay;
    }

    public boolean isBurnoutDay() {
        return isBurnoutDay;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    /** Clears game-over flag when leaving work shift for home (avoids spurious onGameOver on Home). */
    public void clearGameOverState() {
        isGameOver = false;
    }

    /**
     * Snap clock to end-of-shift and clear game-over before entering home phase.
     */
    public void prepareForHomePhase() {
        isGameOver = false;
        if (timeOfDay < WORK_END_HOUR) {
            timeOfDay = WORK_END_HOUR;
        }
        depositShiftEarningsToBank();
        notifyStatsChanged();
    }

    /** Moves today's shift pay into the home bank and clears the work wallet. */
    public void depositShiftEarningsToBank() {
        if (shiftEarnings <= 0) {
            return;
        }
        lastShiftDepositAmount = shiftEarnings;
        bankBalance += shiftEarnings;
        shiftEarnings = 0;
    }

    /** True when the player should be at home (evening through before sleep). */
    public boolean isHomePhaseHours() {
        return timeOfDay >= WORK_END_HOUR && timeOfDay < LATE_NIGHT_HOUR;
    }

    /** Whether adding {@code hours} would pass midnight and force sleep. */
    public boolean wouldPassMidnightAfterHours(float hours) {
        return timeOfDay + hours >= LATE_NIGHT_HOUR;
    }

    /** Advance evening clock during home activities (capped before midnight). */
    public void advanceTimeByHours(float hours) {
        timeOfDay = Math.min(LATE_NIGHT_HOUR - 0.01f, timeOfDay + hours);
        notifyStatsChanged();
    }

    public void clearEmailQueue() {
        emailQueue.clear();
    }

    public boolean isWorkHours() {
        return timeOfDay >= WORK_START_HOUR && timeOfDay < WORK_END_HOUR;
    }

    // Email System Getters
    public List<Email> getEmailQueue() {
        return emailQueue;
    }

    public int getAiChargesRemaining() {
        return aiChargesRemaining;
    }

    // Email System Methods
    public void addEmailToQueue(Email email) {
        emailQueue.add(email);
    }

    public void removeEmailFromQueue(Email email) {
        emailQueue.remove(email);
    }

    public void useAiCharge() {
        if (aiChargesRemaining > 0) {
            aiChargesRemaining--;
        }
    }

    public void resetAiCharges() {
        aiChargesRemaining = 3; // Reset to max 3 charges
    }

    // Shop & Upgrades Getters
    public boolean hasGamingPC() {
        return hasGamingPC;
    }

    public boolean hasCoffeeBuff() {
        return hasCoffeeBuff;
    }

    // Shop & Upgrades Setters
    public void setGamingPC(boolean hasGamingPC) {
        this.hasGamingPC = hasGamingPC;
    }

    public void setCoffeeBuff(boolean hasCoffeeBuff) {
        this.hasCoffeeBuff = hasCoffeeBuff;
    }

    // Tutorial System Getters
    public boolean isTutorialCompleted() {
        return tutorialCompleted;
    }

    // Tutorial System Setters
    public void setTutorialCompleted(boolean tutorialCompleted) {
        this.tutorialCompleted = tutorialCompleted;
    }

    // ===== ENERGY AND SANITY CLAMPING HELPERS =====

    private float clampEnergy(float value) {
        return Math.max(0, Math.min(MAX_ENERGY, value));
    }

    private float clampSanity(float value) {
        return Math.max(0, Math.min(MAX_SANITY, value));
    }

    // ===== END HELPERS =====

    public void setShiftEarnings(int amount) {
        shiftEarnings = amount;
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void modifyShiftEarnings(int delta) {
        setShiftEarnings(shiftEarnings + delta);
    }

    public void setBankBalance(int amount) {
        bankBalance = amount;
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void modifyBankBalance(int delta) {
        setBankBalance(bankBalance + delta);
    }

    public void setEnergy(float energy) {
        this.energy = clampEnergy(energy);
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void setSanity(float sanity) {
        this.sanity = clampSanity(sanity);
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void setTimeOfDay(float timeOfDay) {
        this.timeOfDay = Math.max(0, Math.min(23.99f, timeOfDay));
        notifyStatsChanged();
    }

    // Modify sanity by a given amount
    public void modifySanity(float amount) {
        sanity = clampSanity(sanity + amount);
        notifyStatsChanged();
        checkGameOverStates();
    }

    // Modify energy by a given amount
    public void modifyEnergy(float amount) {
        energy = clampEnergy(energy + amount);
        notifyStatsChanged();
        checkGameOverStates();
    }

    // Check for game over conditions
    private void checkGameOverStates() {
        // Condition 1: Exhaustion - if energy <= 0, player passed out at work and was fired
        if (energy <= 0f) {
            isGameOver = true;
            notifyGameOver("You passed out from exhaustion and were fired!");
        }

        // Condition 2: Eviction - home bank overdrawn
        if (bankBalance < 0) {
            isGameOver = true;
            notifyGameOver("You couldn't pay rent and were evicted!");
        }

        // Condition 3: Sanity collapse - if sanity <= 0, player breaks down
        if (sanity <= 0f) {
            isGameOver = true;
            notifyGameOver("Your mind couldn't take any more.");
        }
    }

    // Advance day (separate from sleepAt for flexibility)
    public void advanceDay() {
        currentDay++;
        timeOfDay = WORK_START_HOUR;
        shiftEarnings = 0;
        resetAiCharges();
        clearEmailQueue();

        // Apply coffee buff if purchased (consumable) - grants 120% energy without fatigue reduction
        if (hasCoffeeBuff) {
            energy = clampEnergy(120.0f); // Grant 120% energy for the day
            hasCoffeeBuff = false; // Consume the buff
        }
        // Note: Energy is NOT reset here - sleepAt() handles setting energy for the new day
        // This ensures the fatigue penalty from sleepAt() is properly applied each day

        System.out.println("=== DAY ADVANCED TO DAY " + currentDay + " ===");
        System.out.println("Starting energy for Day " + currentDay + ": " + String.format("%.1f", energy) + "%");

        notifyDayAdvanced();
        notifyStatsChanged();
    }

    // Sleep Calculation Function
    // Sleep time dictates Energy level for next day
    // Sleeping at 10:00 PM (22:00) gives 100% Energy (minus fatigue penalty)
    // Sleeping at 2:00 AM (2:00) gives 40% Energy (minus fatigue penalty)
    // NOTE: This only calculates energy. Call advanceDay() separately to increment the day.
    public void sleepAt(int sleepHour) {
        // Calculate energy based on sleep time
        // Ideal sleep time: 22:00 (10 PM) = 100%
        // Each hour after 22:00 = -10% energy
        // Each hour before 22:00 (6 AM - 9:59 PM) = penalized gradually
        // Sleeping too early (before 6 AM) = severely penalized

        float energyGain = 100.0f;

        if (sleepHour >= 22 && sleepHour < 24) {
            // Sleep at 10 PM or later (but before midnight) = 100%
            energyGain = 100.0f;
        }
        else if (sleepHour >= 0 && sleepHour < 6) {
            // VERY LATE: Midnight to 6 AM
            // Calculate actual hours after 22:00 previous day
            int hoursLateFromIdeal = (sleepHour + 24) - 22; // e.g., 0 AM = 2 hours late
            energyGain = 100.0f - (hoursLateFromIdeal * 10.0f);
        }
        else if (sleepHour >= 6 && sleepHour < 22) {
            // TOO EARLY: 6 AM to 9:59 PM
            // Penalty increases the further from 22:00
            int hoursBefore = 22 - sleepHour;

            if (sleepHour < 12) {
                // WAY too early (6 AM - 11:59 AM) = worst penalty
                energyGain = 40.0f;
            } else if (sleepHour < 18) {
                // Early (12 PM - 5:59 PM) = moderate penalty
                energyGain = 70.0f;
            } else {
                // Slightly early (6 PM - 9:59 PM) = minor penalty
                energyGain = 90.0f;
            }
        }

        // Ensure minimum energy of 40%
        energyGain = Math.max(40.0f, Math.min(100.0f, energyGain));

        // PROGRESSIVE FATIGUE: Apply cumulative fatigue penalty based on current day
        // This reduces the energy gained from sleep each day to show increasing tiredness
        float fatiguePenaltyPerDay = 0.03f; // 3% per day
        float fatiguePenalty = currentDay * fatiguePenaltyPerDay;
        energyGain = energyGain * (1.0f - fatiguePenalty);

        // Apply energy for new day
        energy = clampEnergy(energyGain);

        System.out.println("=== SLEEP AT " + sleepHour + ":00 ===");
        System.out.println("Base energy: " + String.format("%.1f", energyGain / (1.0f - fatiguePenalty)) + "%");
        System.out.println("After fatigue penalty (Day " + currentDay + "): " + String.format("%.1f", energy) + "%");

        // Check for burnout penalty
        if (sanity <= 0) {
            isBurnoutDay = true;
            sanity = 20.0f; // Small recovery after burnout
        } else {
            isBurnoutDay = false;
        }

        notifyStatsChanged();
        logStats();
    }

    // Burnout Penalty Logic
    public void applyBurnoutPenalty() {
        if (isBurnoutDay) {
            energy = energy * 0.5f;
            bankBalance = Math.max(0, bankBalance - 50);
            isBurnoutDay = false;
            notifyStatsChanged();
            System.out.println("BURNOUT PENALTY APPLIED!");
        }
    }

    // Time advancement
    public void advanceTime(int hours) {
        timeOfDay += hours;
        if (timeOfDay >= 24) {
            timeOfDay = timeOfDay - 24;
        }
    }

    // Work function (uses energy to earn money)
    public void doWork() {
        if (!isWorkHours()) {
            System.out.println("Not work hours!");
            return;
        }
        
        if (energy < 10) {
            System.out.println("Not enough energy to work!");
            return;
        }
        
        // Work consumes energy and earns money, advances time by 1 hour
        float workEnergyCost = 20.0f;
        int moneyEarned = 50;
        float timeAdvanced = 1.0f; // 1 hour passes per work action
        
        energy = energy - workEnergyCost;
        shiftEarnings += moneyEarned;
        timeOfDay = Math.min(WORK_END_HOUR - 0.01f, timeOfDay + timeAdvanced);
        
        // Work reduces sanity slightly
        sanity = sanity - 5.0f;
        
        notifyStatsChanged();
        checkGameOverStates();
        
        System.out.println("Work completed!");
        System.out.println("Energy used: " + workEnergyCost);
        System.out.println("Money earned: " + moneyEarned);
        System.out.println("Time advanced: " + timeAdvanced + " hours");
        logStats();
    }

    // Rest function (recovers energy and sanity)
    public void rest() {
        energy = Math.min(MAX_ENERGY, energy + 15.0f);
        sanity = Math.min(MAX_SANITY, sanity + 10.0f);
        
        System.out.println("Rest completed!");
        logStats();
    }

    // Console logging for testing
    public void logStats() {
        System.out.println("========== GAME STATS ==========");
        System.out.println("Day: " + currentDay);
        System.out.println("Time: " + timeOfDay + ":00");
        System.out.println("Shift pay: $" + shiftEarnings);
        System.out.println("Bank: $" + bankBalance);
        System.out.println("Energy: " + String.format("%.1f", energy) + "%");
        System.out.println("Sanity: " + String.format("%.1f", sanity) + "%");
        System.out.println("Burnout Day: " + isBurnoutDay);
        System.out.println("Work Hours: " + isWorkHours());
        System.out.println("===============================");
    }

    public void resetDay() {
        // Resets work shift; bank is unchanged (savings persist).
        shiftEarnings = 0;
        lastShiftDepositAmount = 0;
        timeOfDay = 9; // Start at 9:00 AM
        energy = MAX_ENERGY;
        sanity = MAX_SANITY;
        isBurnoutDay = false;
        isGameOver = false; // Ensure game over is cleared
        aiChargesRemaining = 3;
        hasCoffeeBuff = false;
        clearEmailQueue();

        notifyStatsChanged();
        System.out.println("Day state has been reset. Money is now 0.");
        logStats();
    }

    // Reset game (total hard reset - wipes all progress)
    public void resetGame() {
        // Reset core stats
        currentDay = 1;
        shiftEarnings = 0;
        bankBalance = 0;
        lastShiftDepositAmount = 0;
        energy = MAX_ENERGY;
        sanity = MAX_SANITY;
        timeOfDay = 9; // Start at 9:00 AM (work hours begin)
        isBurnoutDay = false;
        isGameOver = false;

        // Reset email system
        emailQueue.clear();
        aiChargesRemaining = 3;

        // Reset shop & upgrades (Roguelike: wipe all progress)
        hasGamingPC = false;
        hasCoffeeBuff = false;

        // Clear all listeners to prevent memory leaks
        listeners.clear();

        // Reset tutorial system so it shows again on Day 1
        // BUT keep tutorialCompleted flag to remember player has seen tutorial before
        TutorialManager.getInstance().reset();

        // NOTE: Do NOT clear the "never show tutorial" flag from SettingsManager
        // If the user checked "never show tutorial again", respect that choice permanently
        // The flag persists across all new games as intended

        System.out.println("Game reset! All progress wiped.");
        logStats();
    }

    // Add a method to completely reset the singleton instance
    public static void resetInstance() {
        if (instance != null) {
            instance = null;
        }
    }

    // Save/Load System
    private static final String SAVE_PREFS = "GameSave";
    private static final String KEY_CURRENT_DAY = "current_day";
    private static final String KEY_MONEY = "money";
    private static final String KEY_SHIFT_EARNINGS = "shift_earnings";
    private static final String KEY_BANK_BALANCE = "bank_balance";
    private static final String KEY_ENERGY = "energy";
    private static final String KEY_SANITY = "sanity";
    private static final String KEY_TIME_OF_DAY = "time_of_day";
    private static final String KEY_HAS_GAMING_PC = "has_gaming_pc";
    private static final String KEY_TUTORIAL_COMPLETED = "tutorial_completed";
    private static final String KEY_BURNOUT_DAY = "burnout_day";
    private static final String KEY_HAS_SAVE = "has_save";

    /**
     * Save current game state to SharedPreferences
     */
    public void saveGame(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SAVE_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        
        editor.putInt(KEY_CURRENT_DAY, currentDay);
        editor.putInt(KEY_SHIFT_EARNINGS, shiftEarnings);
        editor.putInt(KEY_BANK_BALANCE, bankBalance);
        editor.remove(KEY_MONEY);
        editor.putFloat(KEY_ENERGY, energy);
        editor.putFloat(KEY_SANITY, sanity);
        editor.putFloat(KEY_TIME_OF_DAY, timeOfDay);
        editor.putBoolean(KEY_HAS_GAMING_PC, hasGamingPC);
        editor.putBoolean(KEY_TUTORIAL_COMPLETED, tutorialCompleted);
        editor.putBoolean(KEY_BURNOUT_DAY, isBurnoutDay);
        editor.putBoolean(KEY_HAS_SAVE, true);
        
        // Use commit() to ensure data is written synchronously before exit or pause
        editor.commit();
        System.out.println("Game saved successfully!");
    }

    /**
     * Load game state from SharedPreferences
     * @return true if save exists and was loaded, false otherwise
     */
    public boolean loadGame(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SAVE_PREFS, Context.MODE_PRIVATE);
        
        if (!prefs.getBoolean(KEY_HAS_SAVE, false)) {
            System.out.println("No save game found.");
            return false;
        }

        currentDay = prefs.getInt(KEY_CURRENT_DAY, 1);
        if (prefs.contains(KEY_SHIFT_EARNINGS) || prefs.contains(KEY_BANK_BALANCE)) {
            shiftEarnings = prefs.getInt(KEY_SHIFT_EARNINGS, 0);
            bankBalance = prefs.getInt(KEY_BANK_BALANCE, 0);
        } else {
            int legacyMoney = prefs.getInt(KEY_MONEY, 0);
            float savedTime = prefs.getFloat(KEY_TIME_OF_DAY, 9.0f);
            if (savedTime >= WORK_START_HOUR && savedTime < WORK_END_HOUR) {
                shiftEarnings = legacyMoney;
                bankBalance = 0;
            } else {
                shiftEarnings = 0;
                bankBalance = legacyMoney;
            }
        }
        lastShiftDepositAmount = 0;
        energy = prefs.getFloat(KEY_ENERGY, MAX_ENERGY);
        sanity = prefs.getFloat(KEY_SANITY, MAX_SANITY);
        timeOfDay = prefs.getFloat(KEY_TIME_OF_DAY, 9.0f);
        hasGamingPC = prefs.getBoolean(KEY_HAS_GAMING_PC, false);
        tutorialCompleted = prefs.getBoolean(KEY_TUTORIAL_COMPLETED, false);
        isBurnoutDay = prefs.getBoolean(KEY_BURNOUT_DAY, false);

        aiChargesRemaining = 3;
        hasCoffeeBuff = false;
        isGameOver = false;
        emailQueue.clear();

        notifyStatsChanged();
        System.out.println("Game loaded successfully!");
        logStats();
        return true;
    }

    /**
     * Check if a save game exists
     */
    public boolean hasSaveGame(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SAVE_PREFS, Context.MODE_PRIVATE);
        return prefs.getBoolean(KEY_HAS_SAVE, false);
    }

    /**
     * Delete save game
     */
    public void deleteSaveGame(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SAVE_PREFS, Context.MODE_PRIVATE);
        prefs.edit().clear().apply();
        System.out.println("Save game deleted.");
    }
}