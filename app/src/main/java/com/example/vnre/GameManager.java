package com.example.vnre;

import android.content.Context;
import android.content.SharedPreferences;
import java.util.ArrayList;
import java.util.List;

public class GameManager {

    // Global Variables
    private int currentDay;
    private int money;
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
    private static final int WORK_START_HOUR = 9; // 9:00 AM
    private static final int WORK_END_HOUR = 10; // 10:00 AM (5 minute work day)

    // Singleton instance
    private static GameManager instance;

    /**
     * Listener for game state changes (Money, Energy, Sanity, Time)
     */
    public interface OnStateChangedListener {
        void onStatsChanged(float energy, float sanity, int money, float time);
        void onDayAdvanced(int day);
        void onGameOver(String reason);
    }

    private final List<OnStateChangedListener> listeners = new ArrayList<>();

    public void addListener(OnStateChangedListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
            // Initial update
            listener.onStatsChanged(energy, sanity, money, timeOfDay);
        }
    }

    public void removeListener(OnStateChangedListener listener) {
        listeners.remove(listener);
    }

    private void notifyStatsChanged() {
        for (OnStateChangedListener listener : listeners) {
            listener.onStatsChanged(energy, sanity, money, timeOfDay);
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
        money = 0;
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

    public int getMoney() {
        return money;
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

    // Setters
    public void setMoney(int money) {
        this.money = money;
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void setEnergy(float energy) {
        this.energy = Math.max(0, Math.min(MAX_ENERGY, energy));
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void setSanity(float sanity) {
        this.sanity = Math.max(0, Math.min(MAX_SANITY, sanity));
        notifyStatsChanged();
        checkGameOverStates();
    }

    public void setTimeOfDay(float timeOfDay) {
        this.timeOfDay = Math.max(0, Math.min(23.99f, timeOfDay));
        notifyStatsChanged();
    }

    // Modify sanity by a given amount
    public void modifySanity(float amount) {
        sanity = sanity + amount;
        sanity = Math.max(0, Math.min(MAX_SANITY, sanity));
        checkGameOverStates();
    }

    // Modify energy by a given amount
    public void modifyEnergy(float amount) {
        energy = energy + amount;
        energy = Math.max(0, Math.min(MAX_ENERGY, energy));
        checkGameOverStates();
    }

    // Check for game over conditions
    private void checkGameOverStates() {
        // Condition 1: Exhaustion - if energy <= 0, player passed out at work and was fired
        if (energy <= 0f) {
            isGameOver = true;
            notifyGameOver("You passed out from exhaustion and were fired!");
        }

        // Condition 2: Eviction - if money < 0, player can't pay rent and is evicted
        if (money < 0) {
            isGameOver = true;
            notifyGameOver("You couldn't pay rent and were evicted!");
        }
    }

    // Advance day (separate from sleepAt for flexibility)
    public void advanceDay() {
        currentDay++;
        timeOfDay = 8; // Wake up at 8:00 AM
        resetAiCharges(); // Reset AI charges each day

        // Apply coffee buff if purchased (consumable)
        if (hasCoffeeBuff) {
            energy = 120.0f; // Grant 120% energy for the day
            hasCoffeeBuff = false; // Consume the buff
        }
        notifyDayAdvanced();
        notifyStatsChanged();
    }

    // Sleep Calculation Function
    // Sleep time dictates Energy level for next day
    // Sleeping at 10:00 PM (22:00) gives 100% Energy
    // Sleeping at 2:00 AM (2:00) gives 40% Energy
    public void sleepAt(int sleepHour) {
        // Calculate energy based on sleep time
        // Ideal sleep time: 22:00 (10 PM)
        // Late sleep penalty: -10% energy for each hour after 22:00
        // Minimum energy: 40%
        
        float energyGain = 100.0f;
        
        if (sleepHour >= 22) {
            // Perfect sleep time or later
            energyGain = 100.0f;
        } else if (sleepHour >= 0 && sleepHour < 6) {
            // Very late sleep (midnight to 6 AM)
            int hoursLate = (24 - 22) + sleepHour; // Hours after 22:00
            energyGain = 100.0f - (hoursLate * 10.0f);
        } else if (sleepHour >= 6 && sleepHour < 22) {
            // Early sleep (6 AM to 10 PM)
            energyGain = 100.0f;
        }
        
        // Ensure minimum energy of 40%
        energyGain = Math.max(40.0f, energyGain);
        
        // Apply energy for new day
        energy = energyGain;
        
        // Advance to next day
        currentDay++;
        timeOfDay = 8; // Wake up at 8:00 AM
        
        notifyDayAdvanced();
        notifyStatsChanged();
        
        // Check for burnout penalty
        if (sanity <= 0) {
            isBurnoutDay = true;
            sanity = 20.0f; // Small recovery after burnout
        } else {
            isBurnoutDay = false;
        }
        
        logStats();
    }

    // Burnout Penalty Logic
    public void applyBurnoutPenalty() {
        if (isBurnoutDay) {
            energy = energy * 0.5f; // 50% energy reduction
            money = money - 50; // Lose 50 money
            if (money < 0) money = 0;
            
            System.out.println("BURNOUT PENALTY APPLIED!");
            System.out.println("Energy reduced by 50%");
            System.out.println("Lost 50 money");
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
        
        // Work consumes energy and earns money
        float workEnergyCost = 20.0f;
        int moneyEarned = 50;
        
        energy = energy - workEnergyCost;
        money = money + moneyEarned;
        
        // Work reduces sanity slightly
        sanity = sanity - 5.0f;
        
        System.out.println("Work completed!");
        System.out.println("Energy used: " + workEnergyCost);
        System.out.println("Money earned: " + moneyEarned);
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
        System.out.println("Money: $" + money);
        System.out.println("Energy: " + String.format("%.1f", energy) + "%");
        System.out.println("Sanity: " + String.format("%.1f", sanity) + "%");
        System.out.println("Burnout Day: " + isBurnoutDay);
        System.out.println("Work Hours: " + isWorkHours());
        System.out.println("===============================");
    }

    // Reset game (total hard reset - wipes all progress)
    public void resetGame() {
        // Reset core stats
        currentDay = 1;
        money = 0;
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

        // Reset tutorial system so it shows again on Day 1
        // BUT keep tutorialCompleted flag to remember player has seen tutorial before
        TutorialManager.getInstance().reset();

        System.out.println("Game reset! All progress wiped.");
        logStats();
    }

    // Save/Load System
    private static final String SAVE_PREFS = "GameSave";
    private static final String KEY_CURRENT_DAY = "current_day";
    private static final String KEY_MONEY = "money";
    private static final String KEY_ENERGY = "energy";
    private static final String KEY_SANITY = "sanity";
    private static final String KEY_TIME_OF_DAY = "time_of_day";
    private static final String KEY_HAS_GAMING_PC = "has_gaming_pc";
    private static final String KEY_TUTORIAL_COMPLETED = "tutorial_completed";
    private static final String KEY_HAS_SAVE = "has_save";

    /**
     * Save current game state to SharedPreferences
     */
    public void saveGame(Context context) {
        SharedPreferences prefs = context.getSharedPreferences(SAVE_PREFS, Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = prefs.edit();
        
        editor.putInt(KEY_CURRENT_DAY, currentDay);
        editor.putInt(KEY_MONEY, money);
        editor.putFloat(KEY_ENERGY, energy);
        editor.putFloat(KEY_SANITY, sanity);
        editor.putFloat(KEY_TIME_OF_DAY, timeOfDay);
        editor.putBoolean(KEY_HAS_GAMING_PC, hasGamingPC);
        editor.putBoolean(KEY_TUTORIAL_COMPLETED, tutorialCompleted);
        editor.putBoolean(KEY_HAS_SAVE, true);
        
        editor.apply();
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
        money = prefs.getInt(KEY_MONEY, 0);
        energy = prefs.getFloat(KEY_ENERGY, MAX_ENERGY);
        sanity = prefs.getFloat(KEY_SANITY, MAX_SANITY);
        timeOfDay = prefs.getFloat(KEY_TIME_OF_DAY, 9.0f);
        hasGamingPC = prefs.getBoolean(KEY_HAS_GAMING_PC, false);
        tutorialCompleted = prefs.getBoolean(KEY_TUTORIAL_COMPLETED, false);
        
        // Reset daily state
        aiChargesRemaining = 3;
        hasCoffeeBuff = false;
        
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
