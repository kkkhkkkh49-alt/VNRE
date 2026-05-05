package com.example.vnre;

import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Time-based email challenges including:
 * - Response deadlines
 * - Urgent email bursts
 * - Work shift management
 * - Peak hour simulation
 * - Time pressure scoring
 */
public class TimeChallengeManager {
    
    // Challenge types
    public enum ChallengeType {
        RESPONSE_DEADLINE("Response Deadline", "Respond to emails within time limit"),
        URGENT_BURST("Urgent Email Burst", "Handle sudden influx of urgent emails"),
        SHIFT_END("Shift End", "Process all emails before shift ends"),
        PEAK_HOUR("Peak Hour", "Manage increased email volume during busy period"),
        SPEED_ROUND("Speed Round", "Quick responses for maximum points"),
        MARATHON("Email Marathon", "Sustained performance over extended period");
        
        private final String name;
        private final String description;
        
        ChallengeType(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Challenge difficulty levels
    public enum Difficulty {
        EASY(1.0, 0.8),
        MEDIUM(1.5, 1.0),
        HARD(2.0, 1.2),
        EXTREME(3.0, 1.5);
        
        private final double timeMultiplier;
        private final double scoreMultiplier;
        
        Difficulty(double timeMultiplier, double scoreMultiplier) {
            this.timeMultiplier = timeMultiplier;
            this.scoreMultiplier = scoreMultiplier;
        }
        
        public double getTimeMultiplier() { return timeMultiplier; }
        public double getScoreMultiplier() { return scoreMultiplier; }
    }
    
    // Active challenges
    private List<TimeChallenge> activeChallenges = new ArrayList<>();
    private Map<String, TimeChallenge> challengeHistory = new HashMap<>();
    private TimeChallenge currentChallenge;
    
    // Timing components
    private Timer challengeTimer;
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    private Random random = new Random();
    
    // Challenge statistics
    private int totalChallengesCompleted = 0;
    private int totalChallengesFailed = 0;
    private long totalBonusPoints = 0;
    private double averageCompletionTime = 0.0;
    
    // Work shift management
    private static final int SHIFT_DURATION_MINUTES = 480; // 8 hours
    private static final int LUNCH_DURATION_MINUTES = 60;
    private long shiftStartTime;
    private long shiftEndTime;
    private boolean isShiftActive = false;
    private int emailsProcessedThisShift = 0;
    
    public TimeChallengeManager() {
        initializeWorkShift();
    }
    
    /**
     * Initialize work shift
     */
    private void initializeWorkShift() {
        long currentTime = System.currentTimeMillis();
        shiftStartTime = currentTime;
        shiftEndTime = currentTime + (SHIFT_DURATION_MINUTES * 60 * 1000);
        isShiftActive = true;
        emailsProcessedThisShift = 0;
    }
    
    /**
     * Start a new time challenge
     */
    public void startChallenge(ChallengeType type, Difficulty difficulty, TimeChallengeCallback callback) {
        // Stop any existing challenge
        if (currentChallenge != null) {
            stopChallenge(false);
        }
        
        // Create new challenge
        currentChallenge = new TimeChallenge(type, difficulty, callback);
        activeChallenges.add(currentChallenge);
        
        // Start challenge timer
        startChallengeTimer();
        
        // Notify callback
        mainHandler.post(() -> callback.onChallengeStarted(currentChallenge));
    }
    
    /**
     * Start challenge timer
     */
    private void startChallengeTimer() {
        if (challengeTimer != null) {
            challengeTimer.cancel();
        }
        
        challengeTimer = new Timer();
        challengeTimer.scheduleAtFixedRate(new TimerTask() {
            @Override
            public void run() {
                if (currentChallenge != null) {
                    currentChallenge.updateProgress();
                    
                    if (currentChallenge.isExpired()) {
                        mainHandler.post(() -> {
                            stopChallenge(false);
                            currentChallenge.getCallback().onChallengeCompleted(false, 0);
                        });
                    } else if (currentChallenge.isComplete()) {
                        mainHandler.post(() -> {
                            stopChallenge(true);
                            int bonusPoints = currentChallenge.calculateBonusPoints();
                            currentChallenge.getCallback().onChallengeCompleted(true, bonusPoints);
                        });
                    } else {
                        // Update progress
                        mainHandler.post(() -> currentChallenge.getCallback().onChallengeProgress(
                            currentChallenge.getProgress(), currentChallenge.getTimeRemaining()));
                    }
                }
            }
        }, 1000, 1000); // Update every second
    }
    
    /**
     * Stop current challenge
     */
    public void stopChallenge(boolean completed) {
        if (currentChallenge != null) {
            if (completed) {
                totalChallengesCompleted++;
                totalBonusPoints += currentChallenge.calculateBonusPoints();
                updateAverageCompletionTime(currentChallenge.getCompletionTime());
            } else {
                totalChallengesFailed++;
            }
            
            // Store in history
            challengeHistory.put(currentChallenge.getId(), currentChallenge);
            
            // Remove from active
            activeChallenges.remove(currentChallenge);
            
            currentChallenge = null;
        }
        
        if (challengeTimer != null) {
            challengeTimer.cancel();
            challengeTimer = null;
        }
    }
    
    /**
     * Process email within time challenge
     */
    public void processEmail(Email email, long processingTime) {
        if (currentChallenge != null) {
            currentChallenge.processEmail(email, processingTime);
        }
        
        // Update shift statistics
        if (isShiftActive) {
            emailsProcessedThisShift++;
            
            // Check if shift is ending
            long currentTime = System.currentTimeMillis();
            if (currentTime >= shiftEndTime) {
                endShift();
            }
        }
    }
    
    /**
     * Check if email meets time challenge requirements
     */
    public boolean checkTimeChallenge(Email email, long responseTime) {
        if (currentChallenge == null) {
            return false;
        }
        
        return currentChallenge.checkEmailRequirement(email, responseTime);
    }
    
    /**
     * Generate random time challenge
     */
    public TimeChallenge generateRandomChallenge() {
        ChallengeType[] types = ChallengeType.values();
        Difficulty[] difficulties = Difficulty.values();
        
        ChallengeType type = types[random.nextInt(types.length)];
        Difficulty difficulty = difficulties[random.nextInt(difficulties.length)];
        
        return new TimeChallenge(type, difficulty, null);
    }
    
    /**
     * Get shift status
     */
    public ShiftStatus getShiftStatus() {
        long currentTime = System.currentTimeMillis();
        long timeRemaining = isShiftActive ? (shiftEndTime - currentTime) / 1000 : 0;
        
        return new ShiftStatus(isShiftActive, timeRemaining, emailsProcessedThisShift, 
                             calculateShiftEfficiency());
    }
    
    /**
     * End work shift
     */
    private void endShift() {
        isShiftActive = false;
        
        // Calculate shift performance
        double efficiency = calculateShiftEfficiency();
        
        // Award shift completion bonus
        if (efficiency > 0.8) {
            totalBonusPoints += 200;
        } else if (efficiency > 0.6) {
            totalBonusPoints += 100;
        }
        
        // Start new shift after break
        mainHandler.postDelayed(() -> {
            initializeWorkShift();
        }, LUNCH_DURATION_MINUTES * 60 * 1000);
    }
    
    /**
     * Calculate shift efficiency
     */
    private double calculateShiftEfficiency() {
        long shiftDuration = (shiftEndTime - shiftStartTime) / 1000 / 60; // in minutes
        if (shiftDuration <= 0) return 0.0;
        
        // Efficiency based on emails processed per minute
        double emailsPerMinute = (double) emailsProcessedThisShift / shiftDuration;
        
        // Normalize efficiency (target: 1 email per 2 minutes = 0.5 efficiency)
        return Math.min(emailsPerMinute * 2, 1.0);
    }
    
    /**
     * Update average completion time
     */
    private void updateAverageCompletionTime(long completionTime) {
        if (totalChallengesCompleted == 1) {
            averageCompletionTime = completionTime;
        } else {
            averageCompletionTime = (averageCompletionTime * (totalChallengesCompleted - 1) + completionTime) / totalChallengesCompleted;
        }
    }
    
    /**
     * Get challenge statistics
     */
    public ChallengeStats getChallengeStats() {
        double successRate = (totalChallengesCompleted + totalChallengesFailed) > 0 ? 
                           (double) totalChallengesCompleted / (totalChallengesCompleted + totalChallengesFailed) : 0.0;
        
        return new ChallengeStats(totalChallengesCompleted, totalChallengesFailed, successRate, 
                                totalBonusPoints, averageCompletionTime, activeChallenges.size());
    }
    
    /**
     * Get current challenge
     */
    public TimeChallenge getCurrentChallenge() {
        return currentChallenge;
    }
    
    /**
     * Check if any challenge is active
     */
    public boolean hasActiveChallenge() {
        return currentChallenge != null;
    }
    
    // Inner classes
    
    /**
     * Time challenge implementation
     */
    public static class TimeChallenge {
        private final String id;
        private final ChallengeType type;
        private final Difficulty difficulty;
        private final TimeChallengeCallback callback;
        private final long startTime;
        private final long duration;
        private final List<Email> processedEmails = new ArrayList<>();
        private final Map<String, Long> emailProcessingTimes = new HashMap<>();
        
        private int progress = 0;
        private int targetProgress;
        private boolean completed = false;
        private boolean expired = false;
        
        public TimeChallenge(ChallengeType type, Difficulty difficulty, TimeChallengeCallback callback) {
            this.id = "challenge_" + System.currentTimeMillis();
            this.type = type;
            this.difficulty = difficulty;
            this.callback = callback;
            this.startTime = System.currentTimeMillis();
            this.duration = calculateDuration();
            this.targetProgress = calculateTargetProgress();
        }
        
        private long calculateDuration() {
            long baseDuration;
            
            switch (type) {
                case RESPONSE_DEADLINE:
                    baseDuration = 60000; // 1 minute
                    break;
                case URGENT_BURST:
                    baseDuration = 180000; // 3 minutes
                    break;
                case SPEED_ROUND:
                    baseDuration = 90000; // 1.5 minutes
                    break;
                case PEAK_HOUR:
                    baseDuration = 300000; // 5 minutes
                    break;
                case SHIFT_END:
                    baseDuration = 600000; // 10 minutes
                    break;
                case MARATHON:
                    baseDuration = 900000; // 15 minutes
                    break;
                default:
                    baseDuration = 120000; // 2 minutes
            }
            
            return (long) (baseDuration * difficulty.getTimeMultiplier());
        }
        
        private int calculateTargetProgress() {
            switch (type) {
                case RESPONSE_DEADLINE:
                    return 1;
                case URGENT_BURST:
                    return (int) (3 * difficulty.getTimeMultiplier());
                case SPEED_ROUND:
                    return (int) (5 * difficulty.getTimeMultiplier());
                case PEAK_HOUR:
                    return (int) (8 * difficulty.getTimeMultiplier());
                case SHIFT_END:
                    return (int) (10 * difficulty.getTimeMultiplier());
                case MARATHON:
                    return (int) (15 * difficulty.getTimeMultiplier());
                default:
                    return 3;
            }
        }
        
        public void processEmail(Email email, long processingTime) {
            processedEmails.add(email);
            emailProcessingTimes.put(email.getId(), processingTime);
            progress++;
            
            if (progress >= targetProgress) {
                completed = true;
            }
        }
        
        public boolean checkEmailRequirement(Email email, long responseTime) {
            switch (type) {
                case RESPONSE_DEADLINE:
                    return responseTime <= duration;
                case URGENT_BURST:
                    return email.isUrgent() && responseTime <= (duration / targetProgress);
                case SPEED_ROUND:
                    return responseTime <= 30000; // 30 seconds
                case PEAK_HOUR:
                    return responseTime <= 60000; // 1 minute
                default:
                    return true;
            }
        }
        
        public void updateProgress() {
            long currentTime = System.currentTimeMillis();
            if (currentTime >= startTime + duration) {
                expired = true;
            }
        }
        
        public int calculateBonusPoints() {
            int basePoints = 100;
            
            // Apply difficulty multiplier
            basePoints = (int) (basePoints * difficulty.getScoreMultiplier());
            
            // Apply type multiplier
            switch (type) {
                case RESPONSE_DEADLINE:
                    basePoints *= 1.2;
                    break;
                case URGENT_BURST:
                    basePoints *= 1.5;
                    break;
                case SPEED_ROUND:
                    basePoints *= 1.3;
                    break;
                case MARATHON:
                    basePoints *= 2.0;
                    break;
            }
            
            // Time bonus (faster completion = more points)
            long completionTime = getCompletionTime();
            double timeBonus = Math.max(0.5, 1.0 - (completionTime / (double) duration));
            basePoints = (int) (basePoints * timeBonus);
            
            return basePoints;
        }
        
        // Getters
        public String getId() { return id; }
        public ChallengeType getType() { return type; }
        public Difficulty getDifficulty() { return difficulty; }
        public TimeChallengeCallback getCallback() { return callback; }
        public long getStartTime() { return startTime; }
        public long getDuration() { return duration; }
        public int getProgress() { return progress; }
        public int getTargetProgress() { return targetProgress; }
        public List<Email> getProcessedEmails() { return processedEmails; }
        public boolean isComplete() { return completed; }
        public boolean isExpired() { return expired; }
        public long getTimeRemaining() { 
            long elapsed = System.currentTimeMillis() - startTime;
            return Math.max(0, duration - elapsed);
        }
        public long getCompletionTime() { 
            return completed ? (processedEmails.isEmpty() ? 0 : 
                              System.currentTimeMillis() - startTime) : 0;
        }
    }
    
    /**
     * Shift status information
     */
    public static class ShiftStatus {
        private final boolean isActive;
        private final long timeRemaining;
        private final int emailsProcessed;
        private final double efficiency;
        
        public ShiftStatus(boolean isActive, long timeRemaining, int emailsProcessed, double efficiency) {
            this.isActive = isActive;
            this.timeRemaining = timeRemaining;
            this.emailsProcessed = emailsProcessed;
            this.efficiency = efficiency;
        }
        
        // Getters
        public boolean isActive() { return isActive; }
        public long getTimeRemaining() { return timeRemaining; }
        public int getEmailsProcessed() { return emailsProcessed; }
        public double getEfficiency() { return efficiency; }
    }
    
    /**
     * Challenge statistics
     */
    public static class ChallengeStats {
        private final int completed;
        private final int failed;
        private final double successRate;
        private final long totalBonusPoints;
        private final double averageCompletionTime;
        private final int activeChallenges;
        
        public ChallengeStats(int completed, int failed, double successRate, long totalBonusPoints,
                             double averageCompletionTime, int activeChallenges) {
            this.completed = completed;
            this.failed = failed;
            this.successRate = successRate;
            this.totalBonusPoints = totalBonusPoints;
            this.averageCompletionTime = averageCompletionTime;
            this.activeChallenges = activeChallenges;
        }
        
        // Getters
        public int getCompleted() { return completed; }
        public int getFailed() { return failed; }
        public double getSuccessRate() { return successRate; }
        public long getTotalBonusPoints() { return totalBonusPoints; }
        public double getAverageCompletionTime() { return averageCompletionTime; }
        public int getActiveChallenges() { return activeChallenges; }
    }
    
    /**
     * Callback interface for time challenge events
     */
    public interface TimeChallengeCallback {
        void onChallengeStarted(TimeChallenge challenge);
        void onChallengeProgress(int progress, long timeRemaining);
        void onChallengeCompleted(boolean success, int bonusPoints);
    }
}
