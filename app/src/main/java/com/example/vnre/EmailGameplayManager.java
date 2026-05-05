package com.example.vnre;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Timer;
import java.util.TimerTask;

/**
 * Manages all email gameplay mechanics including:
 * - Email composition challenges
 * - Time-based challenges
 * - Resource management
 * - Relationship building
 * - Story progression
 */
public class EmailGameplayManager {
    
    private static final String TAG = "EmailGameplayManager";
    
    // Core gameplay components
    private EmailTypingChallenge typingChallenge;
    private EmailToneMatcher toneMatcher;
    private EmailChainManager chainManager;
    private EmailRouter emailRouter;
    private TimeChallengeManager timeManager;
    private RelationshipManager relationshipManager;
    private ResourceSystem resourceSystem;
    private StoryManager storyManager;
    private DifficultyManager difficultyManager;
    private EmailPuzzleManager puzzleManager;
    
    // Game state
    private Context context;
    private EmailCompositionActivity activity;
    private Random random = new Random();
    private Handler mainHandler = new Handler(Looper.getMainLooper());
    
    // Email gameplay data
    private Map<String, Integer> npcRelationships = new HashMap<>();
    private List<String> completedEmailChains = new ArrayList<>();
    private int currentDifficulty = 1;
    private int totalScore = 0;
    private int comboMultiplier = 1;
    
    public EmailGameplayManager(Context context, EmailCompositionActivity activity) {
        this.context = context;
        this.activity = activity;
        
        initializeGameplayComponents();
        initializeGameplayData();
    }
    
    private void initializeGameplayComponents() {
        typingChallenge = new EmailTypingChallenge();
        toneMatcher = new EmailToneMatcher();
        chainManager = new EmailChainManager();
        emailRouter = new EmailRouter();
        timeManager = new TimeChallengeManager();
        relationshipManager = new RelationshipManager();
        resourceSystem = new ResourceSystem();
        storyManager = new StoryManager();
        difficultyManager = new DifficultyManager();
        puzzleManager = new EmailPuzzleManager();
    }
    
    private void initializeGameplayData() {
        // Initialize NPC relationships
        npcRelationships.put("boss", 50);
        npcRelationships.put("client_john", 30);
        npcRelationships.put("hr_sarah", 40);
        npcRelationships.put("tech_support", 60);
        npcRelationships.put("accounting", 35);
        
        // Initialize resource system
        resourceSystem.initializeResources();
        
        // Initialize story progression
        storyManager.initializeStory();
    }
    
    /**
     * Main method to handle email response with full gameplay mechanics
     */
    public void handleEmailResponse(Email email, String responseText, boolean isAIAssisted) {
        Log.d(TAG, "Handling email response with gameplay mechanics");
        
        // 1. Typing Challenge Evaluation
        TypingResult typingResult = typingChallenge.evaluateResponse(responseText, email);
        
        // 2. Tone Matching Evaluation
        ToneMatchResult toneResult = toneMatcher.evaluateTone(responseText, email);
        
        // 3. Resource Management
        if (isAIAssisted) {
            resourceSystem.spendAICredits(1);
        }
        resourceSystem.spendTime(typingResult.getTimeSpent());
        resourceSystem.updateEnergy(typingResult.getAccuracy());
        
        // 4. Relationship Building
        relationshipManager.updateRelationship(email.getSender(), toneResult.getScore());
        
        // 5. Story Progression
        storyManager.processEmailResponse(email, responseText, typingResult.getScore());
        
        // 6. Chain Management
        chainManager.processResponse(email, responseText);
        
        // 7. Score Calculation
        int totalScore = calculateTotalScore(typingResult, toneResult, isAIAssisted);
        updatePlayerScore(totalScore);
        
        // 8. Difficulty Adjustment
        difficultyManager.adjustDifficulty(typingResult.getScore(), toneResult.getScore());
        
        // 9. Check for time challenges
        timeManager.checkTimeChallenge(email, typingResult.getTimeSpent());
        
        // 10. Check for puzzle completion
        puzzleManager.checkPuzzleCompletion(email, responseText);
        
        // Show results to player
        showGameplayResults(typingResult, toneResult, totalScore);
    }
    
    private int calculateTotalScore(TypingResult typingResult, ToneMatchResult toneResult, boolean isAIAssisted) {
        // Weight skill components more heavily
        double typingWeight = 0.4;  // 40% weight for typing skill
        double toneWeight = 0.35;   // 35% weight for tone matching
        double speedWeight = 0.15;  // 15% weight for speed
        double accuracyWeight = 0.1; // 10% weight for accuracy
        
        // Calculate weighted base score
        int typingScore = (int) (typingResult.getScore() * typingWeight * 100);
        int toneScore = (int) (toneResult.getScore() * toneWeight * 100);
        int speedScore = calculateSpeedScore(typingResult.getTimeSpent());
        int accuracyScore = (int) (typingResult.getAccuracy() * accuracyWeight * 100);
        
        int baseScore = typingScore + toneScore + speedScore + accuracyScore;
        
        // Apply combo multiplier (reduced to prevent over-scaling)
        baseScore = (int) (baseScore * (1 + (comboMultiplier - 1) * 0.2));
        
        // AI assistance penalty (increased for balance)
        if (isAIAssisted) {
            baseScore = (int) (baseScore * 0.5); // 50% penalty for AI assistance
        }
        
        // Difficulty bonus (scaled better)
        baseScore += currentDifficulty * 15;
        
        // Skill mastery bonuses
        if (typingResult.getAccuracy() >= 95) {
            baseScore += 30; // Accuracy mastery bonus
        }
        if (toneResult.getScore() >= 90) {
            baseScore += 25; // Tone mastery bonus
        }
        
        return Math.max(0, baseScore); // Ensure non-negative score
    }
    
    private int calculateSpeedScore(long timeSpent) {
        if (timeSpent < 20) return 30;      // Excellent speed
        if (timeSpent < 30) return 25;      // Great speed  
        if (timeSpent < 45) return 20;      // Good speed
        if (timeSpent < 60) return 15;      // Average speed
        if (timeSpent < 90) return 10;      // Slow speed
        return 5;                           // Very slow
    }
    
    private void updatePlayerScore(int score) {
        totalScore += score;
        
        // Update combo multiplier
        if (score > 80) {
            comboMultiplier = Math.min(comboMultiplier + 1, 5);
        } else if (score < 50) {
            comboMultiplier = Math.max(comboMultiplier - 1, 1);
        }
        
        // Update activity if available
        // Note: updateGameStats method removed in fill-in-blanks implementation
    }
    
    private void showGameplayResults(TypingResult typingResult, ToneMatchResult toneResult, int totalScore) {
        StringBuilder resultMessage = new StringBuilder();
        resultMessage.append("Email Response Results:\n");
        resultMessage.append("Typing Score: ").append(typingResult.getScore()).append("%\n");
        resultMessage.append("Tone Match: ").append(toneResult.getScore()).append("%\n");
        resultMessage.append("Total Score: ").append(totalScore).append("\n");
        resultMessage.append("Combo: x").append(comboMultiplier);
        
        if (typingResult.getTimeSpent() < 30) {
            resultMessage.append("\n⚡ Speed Bonus!");
        }
        
        if (toneResult.getScore() == 100) {
            resultMessage.append("\n🎯 Perfect Tone!");
        }
        
        // Show results on main thread
        mainHandler.post(() -> {
            Toast.makeText(context, resultMessage.toString(), Toast.LENGTH_LONG).show();
        });
    }
    
    /**
     * Get current gameplay statistics
     */
    public GameplayStats getGameplayStats() {
        return new GameplayStats(
            totalScore,
            comboMultiplier,
            currentDifficulty,
            resourceSystem.getCurrentResources(),
            npcRelationships,
            storyManager.getStoryProgress()
        );
    }
    
    /**
     * Start a time-based challenge
     */
    public void startTimeChallenge(String challengeType, int duration) {
        // Convert string to ChallengeType
        TimeChallengeManager.ChallengeType type;
        switch (challengeType.toUpperCase()) {
            case "RESPONSE_DEADLINE":
                type = TimeChallengeManager.ChallengeType.RESPONSE_DEADLINE;
                break;
            case "URGENT_BURST":
                type = TimeChallengeManager.ChallengeType.URGENT_BURST;
                break;
            case "SHIFT_END":
                type = TimeChallengeManager.ChallengeType.SHIFT_END;
                break;
            default:
                type = TimeChallengeManager.ChallengeType.RESPONSE_DEADLINE;
                break;
        }
        
        // Convert duration to Difficulty (simple mapping)
        TimeChallengeManager.Difficulty difficulty = duration <= 30 ? TimeChallengeManager.Difficulty.EASY :
                                                     duration <= 60 ? TimeChallengeManager.Difficulty.MEDIUM :
                                                     TimeChallengeManager.Difficulty.HARD;
        
        timeManager.startChallenge(type, difficulty, new TimeChallengeManager.TimeChallengeCallback() {
            @Override
            public void onChallengeStarted(TimeChallengeManager.TimeChallenge challenge) {
                // Handle challenge started
            }
            
            @Override
            public void onChallengeProgress(int progress, long timeRemaining) {
                // Handle challenge progress
            }
            
            @Override
            public void onChallengeCompleted(boolean success, int bonusPoints) {
                onTimeChallengeCompleted(success, bonusPoints);
            }
        });
    }
    
    private void onTimeChallengeCompleted(boolean completed, int bonusScore) {
        if (completed) {
            totalScore += bonusScore;
            mainHandler.post(() -> {
                Toast.makeText(context, "Time Challenge Completed! +" + bonusScore + " points", Toast.LENGTH_SHORT).show();
            });
        } else {
            mainHandler.post(() -> {
                Toast.makeText(context, "Time Challenge Failed!", Toast.LENGTH_SHORT).show();
            });
        }
    }
    
    /**
     * Get next email in chain
     */
    public Email getNextEmailInChain(Email currentEmail) {
        return chainManager.getNextEmail(currentEmail);
    }
    
    /**
     * Check if email has puzzle content
     */
    public boolean hasPuzzle(Email email) {
        return puzzleManager.hasPuzzle(email);
    }
    
    /**
     * Get puzzle for email
     */
    public EmailPuzzle getPuzzle(Email email) {
        return puzzleManager.getPuzzle(email);
    }
    
    // Inner classes for different gameplay mechanics
    
    /**
     * Typing challenge system
     */
    private class EmailTypingChallenge {
        private long startTime;
        private String targetText;
        private int maxTimeSeconds = 120; // 2 minutes max
        
        public TypingResult evaluateResponse(String response, Email email) {
            startTime = System.currentTimeMillis();
            targetText = generateTargetResponse(email);
            
            long timeSpent = (System.currentTimeMillis() - startTime) / 1000;
            
            // Calculate accuracy
            int accuracy = calculateTypingAccuracy(response, targetText);
            
            // Calculate words per minute
            int wpm = calculateWPM(response, timeSpent);
            
            // Calculate score based on accuracy, speed, and time
            int score = calculateTypingScore(accuracy, wpm, timeSpent);
            
            return new TypingResult(score, accuracy, wpm, timeSpent);
        }
        
        private String generateTargetResponse(Email email) {
            // Generate expected response based on email content
            if (email.isUrgent()) {
                return "I will address this urgent matter immediately.";
            } else if (email.isPhishing()) {
                return "This appears to be a phishing attempt. I will not respond.";
            } else if (email.hasAttachment()) {
                return "Thank you for the attachment. I will review it shortly.";
            } else {
                return "Thank you for your email. I will review and respond accordingly.";
            }
        }
        
        private int calculateTypingAccuracy(String response, String target) {
            if (response.isEmpty() || target.isEmpty()) return 0;
            
            // Simple accuracy calculation based on word matching
            String[] responseWords = response.toLowerCase().split("\\s+");
            String[] targetWords = target.toLowerCase().split("\\s+");
            
            int matches = 0;
            for (String word : responseWords) {
                for (String targetWord : targetWords) {
                    if (word.contains(targetWord) || targetWord.contains(word)) {
                        matches++;
                        break;
                    }
                }
            }
            
            return Math.min((matches * 100) / targetWords.length, 100);
        }
        
        private int calculateWPM(String response, long timeSpent) {
            if (timeSpent == 0) return 0;
            
            int wordCount = response.split("\\s+").length;
            return (int) ((wordCount * 60) / timeSpent);
        }
        
        private int calculateTypingScore(int accuracy, int wpm, long timeSpent) {
            int score = 0;
            
            // Accuracy component (60% of score)
            score += (accuracy * 60) / 100;
            
            // Speed component (30% of score)
            int speedScore = Math.min((wpm * 30) / 40, 30); // 40 WPM = max speed score
            score += speedScore;
            
            // Time component (10% of score)
            int timeScore = Math.max(10 - (int) (timeSpent / 12), 0); // Less time = better score
            score += timeScore;
            
            return Math.min(score, 100);
        }
    }
    
    /**
     * Tone matching system
     */
    private class EmailToneMatcher {
        public ToneMatchResult evaluateTone(String response, Email email) {
            EmailTone expectedTone = determineExpectedTone(email);
            EmailTone actualTone = analyzeTone(response);
            
            int score = calculateToneScore(expectedTone, actualTone);
            
            return new ToneMatchResult(expectedTone, actualTone, score);
        }
        
        private EmailTone determineExpectedTone(Email email) {
            if (email.isUrgent()) {
                return EmailTone.URGENT;
            } else if (email.isPhishing()) {
                return EmailTone.CAUTIOUS;
            } else if (email.getSubject().toLowerCase().contains("complaint")) {
                return EmailTone.EMPATHETIC;
            } else if (email.getSubject().toLowerCase().contains("congratulations")) {
                return EmailTone.CELEBRATORY;
            } else {
                return EmailTone.PROFESSIONAL;
            }
        }
        
        private EmailTone analyzeTone(String response) {
            String lowerResponse = response.toLowerCase();
            
            if (lowerResponse.contains("urgent") || lowerResponse.contains("immediately")) {
                return EmailTone.URGENT;
            } else if (lowerResponse.contains("careful") || lowerResponse.contains("suspicious")) {
                return EmailTone.CAUTIOUS;
            } else if (lowerResponse.contains("sorry") || lowerResponse.contains("understand")) {
                return EmailTone.EMPATHETIC;
            } else if (lowerResponse.contains("congratulations") || lowerResponse.contains("excellent")) {
                return EmailTone.CELEBRATORY;
            } else {
                return EmailTone.PROFESSIONAL;
            }
        }
        
        private int calculateToneScore(EmailTone expected, EmailTone actual) {
            if (expected == actual) {
                return 100;
            } else {
                // Partial matches get partial scores
                return 50;
            }
        }
    }
    
    /**
     * Resource management system
     */
    private class ResourceSystem {
        private int aiCredits = 3;
        private float timeAvailable = 480; // 8 hours in minutes
        private float energy = 100;
        private int reputation = 50;
        
        public void initializeResources() {
            aiCredits = 3;
            timeAvailable = 480;
            energy = 100;
            reputation = 50;
        }
        
        public boolean spendAICredits(int amount) {
            if (aiCredits >= amount) {
                aiCredits -= amount;
                return true;
            }
            return false;
        }
        
        public void spendTime(float minutes) {
            timeAvailable = Math.max(0, timeAvailable - minutes);
        }
        
        public void updateEnergy(int accuracy) {
            // High accuracy preserves energy, low accuracy drains it
            if (accuracy > 80) {
                energy = Math.min(100, energy + 5);
            } else if (accuracy < 50) {
                energy = Math.max(0, energy - 10);
            }
        }
        
        public ResourceStatus getCurrentResources() {
            return new ResourceStatus(aiCredits, timeAvailable, energy, reputation);
        }
    }
    
    /**
     * Data classes for gameplay results
     */
    public static class TypingResult {
        private final int score;
        private final int accuracy;
        private final int wpm;
        private final long timeSpent;
        
        public TypingResult(int score, int accuracy, int wpm, long timeSpent) {
            this.score = score;
            this.accuracy = accuracy;
            this.wpm = wpm;
            this.timeSpent = timeSpent;
        }
        
        public int getScore() { return score; }
        public int getAccuracy() { return accuracy; }
        public int getWpm() { return wpm; }
        public long getTimeSpent() { return timeSpent; }
    }
    
    public static class ToneMatchResult {
        private final EmailTone expectedTone;
        private final EmailTone actualTone;
        private final int score;
        
        public ToneMatchResult(EmailTone expectedTone, EmailTone actualTone, int score) {
            this.expectedTone = expectedTone;
            this.actualTone = actualTone;
            this.score = score;
        }
        
        public EmailTone getExpectedTone() { return expectedTone; }
        public EmailTone getActualTone() { return actualTone; }
        public int getScore() { return score; }
    }
    
    public static class GameplayStats {
        private final int totalScore;
        private final int comboMultiplier;
        private final int difficulty;
        private final ResourceStatus resources;
        private final Map<String, Integer> relationships;
        private final int storyProgress;
        
        public GameplayStats(int totalScore, int comboMultiplier, int difficulty, 
                           ResourceStatus resources, Map<String, Integer> relationships, 
                           int storyProgress) {
            this.totalScore = totalScore;
            this.comboMultiplier = comboMultiplier;
            this.difficulty = difficulty;
            this.resources = resources;
            this.relationships = relationships;
            this.storyProgress = storyProgress;
        }
        
        // Getters
        public int getTotalScore() { return totalScore; }
        public int getComboMultiplier() { return comboMultiplier; }
        public int getDifficulty() { return difficulty; }
        public ResourceStatus getResources() { return resources; }
        public Map<String, Integer> getRelationships() { return relationships; }
        public int getStoryProgress() { return storyProgress; }
    }
    
    public static class ResourceStatus {
        private final int aiCredits;
        private final float timeAvailable;
        private final float energy;
        private final int reputation;
        
        public ResourceStatus(int aiCredits, float timeAvailable, float energy, int reputation) {
            this.aiCredits = aiCredits;
            this.timeAvailable = timeAvailable;
            this.energy = energy;
            this.reputation = reputation;
        }
        
        // Getters
        public int getAiCredits() { return aiCredits; }
        public float getTimeAvailable() { return timeAvailable; }
        public float getEnergy() { return energy; }
        public int getReputation() { return reputation; }
    }
    
    // Enums
    public enum EmailTone {
        PROFESSIONAL, URGENT, CAUTIOUS, EMPATHETIC, CELEBRATORY
    }
    
    // Placeholder classes for other systems (to be implemented)
    // EmailChainManager is now imported as a separate class
    
    // EmailRouter is now imported as a separate class
    
    // TimeChallengeManager is now imported as a separate class
    
    private class RelationshipManager {
        public void updateRelationship(String npc, int score) { }
    }
    
    private class StoryManager {
        public void initializeStory() { }
        public void processEmailResponse(Email email, String response, int score) { }
        public int getStoryProgress() { return 0; }
    }
    
    private class DifficultyManager {
        public void adjustDifficulty(int typingScore, int toneScore) { }
    }
    
    private class EmailPuzzleManager {
        public boolean hasPuzzle(Email email) { return false; }
        public EmailPuzzle getPuzzle(Email email) { return null; }
        public void checkPuzzleCompletion(Email email, String response) { }
    }
    
    public static class EmailPuzzle {
        // Puzzle data structure
    }
}
