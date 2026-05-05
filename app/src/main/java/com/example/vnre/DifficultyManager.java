package com.example.vnre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Progressive difficulty system for emails including:
 * - Dynamic difficulty adjustment based on player performance
 * - Email complexity scaling
 * - Challenge progression
 * - Adaptive learning system
 * - Difficulty modifiers and bonuses
 */
public class DifficultyManager {
    
    // Difficulty levels
    public enum DifficultyLevel {
        TUTORIAL("Tutorial", 1, 0.5, 0.8, "#00ff00"),
        BEGINNER("Beginner", 2, 0.7, 0.9, "#00cc00"),
        INTERMEDIATE("Intermediate", 3, 1.0, 1.0, "#ffaa00"),
        ADVANCED("Advanced", 4, 1.3, 1.1, "#ff6600"),
        EXPERT("Expert", 5, 1.6, 1.2, "#ff0000"),
        MASTER("Master", 6, 2.0, 1.3, "#cc0000");
        
        private final String name;
        private final int level;
        private final double complexityMultiplier;
        private final double scoreMultiplier;
        private final String color;
        
        DifficultyLevel(String name, int level, double complexityMultiplier, 
                       double scoreMultiplier, String color) {
            this.name = name;
            this.level = level;
            this.complexityMultiplier = complexityMultiplier;
            this.scoreMultiplier = scoreMultiplier;
            this.color = color;
        }
        
        public String getName() { return name; }
        public int getLevel() { return level; }
        public double getComplexityMultiplier() { return complexityMultiplier; }
        public double getScoreMultiplier() { return scoreMultiplier; }
        public String getColor() { return color; }
        
        public static DifficultyLevel getLevel(int level) {
            for (DifficultyLevel diff : values()) {
                if (diff.level == level) {
                    return diff;
                }
            }
            return BEGINNER;
        }
    }
    
    // Performance metrics
    private static class PerformanceMetrics {
        private int totalEmailsProcessed = 0;
        private int successfulResponses = 0;
        private int failedResponses = 0;
        private double averageResponseTime = 0.0;
        private double averageAccuracy = 0.0;
        private int comboCount = 0;
        private int maxCombo = 0;
        private int recentPerformanceScore = 50; // Last 10 emails
        
        public void updatePerformance(boolean success, double responseTime, double accuracy) {
            totalEmailsProcessed++;
            
            if (success) {
                successfulResponses++;
                comboCount++;
                maxCombo = Math.max(maxCombo, comboCount);
            } else {
                failedResponses++;
                comboCount = 0;
            }
            
            // Update averages
            averageResponseTime = (averageResponseTime * (totalEmailsProcessed - 1) + responseTime) / totalEmailsProcessed;
            averageAccuracy = (averageAccuracy * (totalEmailsProcessed - 1) + accuracy) / totalEmailsProcessed;
            
            // Update recent performance (simplified rolling average)
            int score = success ? (int) (accuracy * 100) : 0;
            recentPerformanceScore = (recentPerformanceScore * 9 + score) / 10;
        }
        
        public double getSuccessRate() {
            return totalEmailsProcessed > 0 ? (double) successfulResponses / totalEmailsProcessed : 0.0;
        }
        
        // Getters
        public int getTotalEmailsProcessed() { return totalEmailsProcessed; }
        public int getSuccessfulResponses() { return successfulResponses; }
        public int getFailedResponses() { return failedResponses; }
        public double getAverageResponseTime() { return averageResponseTime; }
        public double getAverageAccuracy() { return averageAccuracy; }
        public int getComboCount() { return comboCount; }
        public int getMaxCombo() { return maxCombo; }
        public int getRecentPerformanceScore() { return recentPerformanceScore; }
    }
    
    // Difficulty adjustment factors
    private static class DifficultyFactors {
        private double emailComplexityFactor = 1.0;
        private double timePressureFactor = 1.0;
        private double puzzleDifficultyFactor = 1.0;
        private double relationshipComplexityFactor = 1.0;
        private double resourceManagementFactor = 1.0;
        
        public void adjustFactors(double performance) {
            // Adjust factors based on performance (0-100 scale)
            if (performance > 85) {
                // Player excelling, increase difficulty significantly
                emailComplexityFactor = Math.min(2.5, emailComplexityFactor + 0.15);
                timePressureFactor = Math.min(2.5, timePressureFactor + 0.1);
                puzzleDifficultyFactor = Math.min(2.5, puzzleDifficultyFactor + 0.15);
                relationshipComplexityFactor = Math.min(2.0, relationshipComplexityFactor + 0.08);
            } else if (performance > 70) {
                // Player doing well, moderate increase
                emailComplexityFactor = Math.min(2.0, emailComplexityFactor + 0.08);
                timePressureFactor = Math.min(2.0, timePressureFactor + 0.05);
                puzzleDifficultyFactor = Math.min(2.0, puzzleDifficultyFactor + 0.08);
            } else if (performance < 35) {
                // Player struggling, decrease difficulty
                emailComplexityFactor = Math.max(0.4, emailComplexityFactor - 0.08);
                timePressureFactor = Math.max(0.4, timePressureFactor - 0.05);
                puzzleDifficultyFactor = Math.max(0.4, puzzleDifficultyFactor - 0.08);
                relationshipComplexityFactor = Math.max(0.6, relationshipComplexityFactor - 0.05);
            }
        }
        
        // Getters
        public double getEmailComplexityFactor() { return emailComplexityFactor; }
        public double getTimePressureFactor() { return timePressureFactor; }
        public double getPuzzleDifficultyFactor() { return puzzleDifficultyFactor; }
        public double getRelationshipComplexityFactor() { return relationshipComplexityFactor; }
        public double getResourceManagementFactor() { return resourceManagementFactor; }
    }
    
    // Current state
    private DifficultyLevel currentDifficulty = DifficultyLevel.BEGINNER;
    private PerformanceMetrics performanceMetrics = new PerformanceMetrics();
    private DifficultyFactors difficultyFactors = new DifficultyFactors();
    
    // Difficulty progression
    private int experiencePoints = 0;
    private int experienceToNextLevel = 100;
    private List<DifficultyMilestone> milestones = new ArrayList<>();
    
    // Adaptive learning
    private Map<String, Double> playerSkillLevels = new HashMap<>();
    private List<DifficultyAdjustment> adjustmentHistory = new ArrayList<>();
    
    private Random random = new Random();
    
    public DifficultyManager() {
        initializeSkillLevels();
        initializeMilestones();
    }
    
    /**
     * Initialize player skill levels
     */
    private void initializeSkillLevels() {
        playerSkillLevels.put("typing_speed", 0.3); // Start lower for more challenge
        playerSkillLevels.put("tone_matching", 0.4);
        playerSkillLevels.put("email_routing", 0.3);
        playerSkillLevels.put("puzzle_solving", 0.35);
        playerSkillLevels.put("time_management", 0.4);
        playerSkillLevels.put("relationship_building", 0.45);
    }
    
    /**
     * Initialize difficulty milestones
     */
    private void initializeMilestones() {
        milestones.add(new DifficultyMilestone("first_email", "First Email Processed", 1, 50));
        milestones.add(new DifficultyMilestone("combo_5", "5x Combo", 2, 100));
        milestones.add(new DifficultyMilestone("accuracy_master", "90% Accuracy", 3, 200));
        milestones.add(new DifficultyMilestone("speed_demon", "Under 30s Response", 4, 150));
        milestones.add(new DifficultyMilestone("perfect_week", "Perfect Week", 5, 500));
    }
    
    /**
     * Adjust difficulty based on player performance
     */
    public void adjustDifficulty(int typingScore, int toneScore) {
        int overallScore = (typingScore + toneScore) / 2;
        boolean success = overallScore >= 60;
        double responseTime = 60.0; // Would be actual response time
        double accuracy = overallScore / 100.0;
        
        // Update performance metrics
        performanceMetrics.updatePerformance(success, responseTime, accuracy);
        
        // Update skill levels
        updateSkillLevels(typingScore, toneScore);
        
        // Adjust difficulty factors
        difficultyFactors.adjustFactors(overallScore);
        
        // Check for difficulty level progression
        checkDifficultyProgression();
        
        // Check milestones
        checkMilestones();
        
        // Record adjustment
        recordDifficultyAdjustment(overallScore);
    }
    
    /**
     * Update player skill levels
     */
    private void updateSkillLevels(int typingScore, int toneScore) {
        // Update typing speed skill
        double currentTypingSkill = playerSkillLevels.get("typing_speed");
        double newTypingSkill = (currentTypingSkill * 0.9 + (typingScore / 100.0) * 0.1);
        playerSkillLevels.put("typing_speed", newTypingSkill);
        
        // Update tone matching skill
        double currentToneSkill = playerSkillLevels.get("tone_matching");
        double newToneSkill = (currentToneSkill * 0.9 + (toneScore / 100.0) * 0.1);
        playerSkillLevels.put("tone_matching", newToneSkill);
        
        // Update other skills based on performance
        double overallPerformance = (typingScore + toneScore) / 200.0;
        
        for (String skill : playerSkillLevels.keySet()) {
            if (!skill.equals("typing_speed") && !skill.equals("tone_matching")) {
                double currentSkill = playerSkillLevels.get(skill);
                double newSkill = (currentSkill * 0.95 + overallPerformance * 0.05);
                playerSkillLevels.put(skill, newSkill);
            }
        }
    }
    
    /**
     * Check for difficulty level progression
     */
    private void checkDifficultyProgression() {
        double performance = performanceMetrics.getRecentPerformanceScore();
        int emailsProcessed = performanceMetrics.getTotalEmailsProcessed();
        
        // Check if ready for next difficulty level
        DifficultyLevel nextLevel = getNextDifficultyLevel();
        
        if (nextLevel != null && isReadyForNextLevel(performance, emailsProcessed)) {
            currentDifficulty = nextLevel;
            experiencePoints = 0;
            experienceToNextLevel = calculateExperienceToNextLevel(nextLevel);
            
            // Award level-up bonus
            awardLevelUpBonus(nextLevel);
        }
    }
    
    /**
     * Check if player is ready for next difficulty level
     */
    private boolean isReadyForNextLevel(double performance, int emailsProcessed) {
        switch (currentDifficulty) {
            case TUTORIAL:
                return emailsProcessed >= 5 && performance >= 70;
            case BEGINNER:
                return emailsProcessed >= 20 && performance >= 75;
            case INTERMEDIATE:
                return emailsProcessed >= 50 && performance >= 80;
            case ADVANCED:
                return emailsProcessed >= 100 && performance >= 85;
            case EXPERT:
                return emailsProcessed >= 200 && performance >= 90;
            case MASTER:
                return false; // Max level
            default:
                return false;
        }
    }
    
    /**
     * Get next difficulty level
     */
    private DifficultyLevel getNextDifficultyLevel() {
        switch (currentDifficulty) {
            case TUTORIAL:
                return DifficultyLevel.BEGINNER;
            case BEGINNER:
                return DifficultyLevel.INTERMEDIATE;
            case INTERMEDIATE:
                return DifficultyLevel.ADVANCED;
            case ADVANCED:
                return DifficultyLevel.EXPERT;
            case EXPERT:
                return DifficultyLevel.MASTER;
            case MASTER:
                return null;
            default:
                return null;
        }
    }
    
    /**
     * Calculate experience needed for next level
     */
    private int calculateExperienceToNextLevel(DifficultyLevel level) {
        switch (level) {
            case BEGINNER:
                return 100;
            case INTERMEDIATE:
                return 250;
            case ADVANCED:
                return 500;
            case EXPERT:
                return 1000;
            case MASTER:
                return 2000;
            default:
                return 100;
        }
    }
    
    /**
     * Award level-up bonus
     */
    private void awardLevelUpBonus(DifficultyLevel newLevel) {
        // This would integrate with the main game system
        System.out.println("Level up! Reached " + newLevel.getName() + " difficulty");
        
        // Award experience bonus
        experiencePoints += 50;
        
        // Unlock new features based on level
        switch (newLevel) {
            case INTERMEDIATE:
                // Unlock email chains
                break;
            case ADVANCED:
                // unlock advanced puzzles
                break;
            case EXPERT:
                // Unlock master challenges
                break;
            case MASTER:
                // Unlock all features
                break;
        }
    }
    
    /**
     * Check for milestone achievements
     */
    private void checkMilestones() {
        for (DifficultyMilestone milestone : milestones) {
            if (!milestone.isAchieved() && checkMilestoneCondition(milestone)) {
                milestone.setAchieved(true);
                awardMilestoneReward(milestone);
            }
        }
    }
    
    /**
     * Check if milestone condition is met
     */
    private boolean checkMilestoneCondition(DifficultyMilestone milestone) {
        switch (milestone.getId()) {
            case "first_email":
                return performanceMetrics.getTotalEmailsProcessed() >= 1;
            case "combo_5":
                return performanceMetrics.getMaxCombo() >= 5;
            case "accuracy_master":
                return performanceMetrics.getAverageAccuracy() >= 0.9;
            case "speed_demon":
                return performanceMetrics.getAverageResponseTime() < 30;
            case "perfect_week":
                return performanceMetrics.getRecentPerformanceScore() >= 95;
            default:
                return false;
        }
    }
    
    /**
     * Award milestone reward
     */
    private void awardMilestoneReward(DifficultyMilestone milestone) {
        experiencePoints += milestone.getRewardPoints();
        System.out.println("Milestone achieved: " + milestone.getName() + 
                          " (+" + milestone.getRewardPoints() + " XP)");
    }
    
    /**
     * Record difficulty adjustment
     */
    private void recordDifficultyAdjustment(int performanceScore) {
        DifficultyAdjustment adjustment = new DifficultyAdjustment(
            System.currentTimeMillis(),
            currentDifficulty,
            performanceScore,
            difficultyFactors
        );
        
        adjustmentHistory.add(adjustment);
        
        // Keep only last 100 adjustments
        if (adjustmentHistory.size() > 100) {
            adjustmentHistory.remove(0);
        }
    }
    
    /**
     * Generate email with appropriate difficulty
     */
    public Email generateEmailWithDifficulty() {
        Email email = new Email();
        
        // Apply difficulty factors
        double complexity = currentDifficulty.getComplexityMultiplier() * 
                          difficultyFactors.getEmailComplexityFactor();
        
        // Generate email based on complexity
        generateEmailContent(email, complexity);
        
        return email;
    }
    
    /**
     * Generate email content based on complexity
     */
    private void generateEmailContent(Email email, double complexity) {
        // Base content generation
        email.setSubject(generateSubject(complexity));
        email.setSender(generateSender(complexity));
        email.setContent(generateContent(complexity));
        
        // Apply complexity modifiers
        if (complexity > 1.5) {
            email.setUrgent(true);
            email.setPhishing(random.nextBoolean());
        }
        
        if (complexity > 1.2) {
            email.setHasAttachment(true);
            email.setAttachmentType(Email.AttachmentType.DOCUMENT);
        }
        
        if (complexity > 1.0) {
            // Add more complex language
            email.setContent(makeContentComplex(email.getContent()));
        }
    }
    
    /**
     * Generate subject based on complexity
     */
    private String generateSubject(double complexity) {
        String[] simpleSubjects = {
            "Meeting Reminder", "Update Required", "Question About Project",
            "Follow-up", "Information Request"
        };
        
        String[] complexSubjects = {
            "URGENT: Critical System Failure - Immediate Action Required",
            "CONFIDENTIAL: Strategic Partnership Proposal - Review Needed",
            "Multi-department Coordination: Q4 Budget Analysis",
            "Security Alert: Suspicious Activity Detected - Investigation Required",
            "Complex Technical Issue: Database Optimization Strategy"
        };
        
        if (complexity < 1.0) {
            return simpleSubjects[random.nextInt(simpleSubjects.length)];
        } else if (complexity < 1.5) {
            return "RE: " + simpleSubjects[random.nextInt(simpleSubjects.length)];
        } else {
            return complexSubjects[random.nextInt(complexSubjects.length)];
        }
    }
    
    /**
     * Generate sender based on complexity
     */
    private String generateSender(double complexity) {
        String[] simpleSenders = {
            "colleague@company.com", "manager@company.com", "hr@company.com"
        };
        
        String[] complexSenders = {
            "international.client@globalcorp.com", "executive.board@company.com",
            "legal.department@firm.com", "technical.lead@enterprise.com"
        };
        
        if (complexity < 1.2) {
            return simpleSenders[random.nextInt(simpleSenders.length)];
        } else {
            return complexSenders[random.nextInt(complexSenders.length)];
        }
    }
    
    /**
     * Generate content based on complexity
     */
    private String generateContent(double complexity) {
        String[] simpleContent = {
            "Please review the attached document.",
            "Can we schedule a meeting for next week?",
            "I need your input on this project.",
            "Thank you for your help with this matter.",
            "Please let me know your thoughts on this."
        };
        
        String[] complexContent = {
            "Given the current market conditions and our strategic objectives, " +
            "we need to conduct a comprehensive analysis of our operational efficiency " +
            "and identify potential areas for optimization while maintaining our " +
            "commitment to quality standards and regulatory compliance.",
            
            "In light of the recent developments in the international regulatory " +
            "landscape, it is imperative that we reassess our current compliance " +
            "framework and implement necessary modifications to ensure alignment " +
            "with emerging standards and best practices.",
            
            "The technical infrastructure requires immediate attention due to " +
            "escalating performance issues that are impacting our core business " +
            "operations. We must prioritize a systematic approach to identify " +
            "root causes and implement sustainable solutions."
        };
        
        if (complexity < 1.0) {
            return simpleContent[random.nextInt(simpleContent.length)];
        } else {
            return complexContent[random.nextInt(complexContent.length)];
        }
    }
    
    /**
     * Make content more complex
     */
    private String makeContentComplex(String content) {
        // Add technical jargon and complex phrasing
        content = content.replace("need", "require");
        content = content.replace("help", "assistance");
        content = content.replace("think", "consider");
        
        return content;
    }
    
    /**
     * Get current difficulty status
     */
    public DifficultyStatus getDifficultyStatus() {
        return new DifficultyStatus(
            currentDifficulty,
            experiencePoints,
            experienceToNextLevel,
            performanceMetrics,
            difficultyFactors,
            playerSkillLevels,
            milestones.stream().filter(DifficultyMilestone::isAchieved).count(),
            milestones.size()
        );
    }
    
    /**
     * Get difficulty recommendations
     */
    public List<String> getDifficultyRecommendations() {
        List<String> recommendations = new ArrayList<>();
        
        double performance = performanceMetrics.getRecentPerformanceScore();
        
        if (performance > 85) {
            recommendations.add("Excellent performance! Consider increasing difficulty settings.");
            recommendations.add("Try advanced email chains and complex puzzles.");
        } else if (performance > 70) {
            recommendations.add("Good performance! Focus on improving response speed.");
            recommendations.add("Practice with more complex email scenarios.");
        } else if (performance > 50) {
            recommendations.add("Moderate performance. Review email composition basics.");
            recommendations.add("Focus on tone matching and accuracy.");
        } else {
            recommendations.add("Performance needs improvement. Consider tutorial mode.");
            recommendations.add("Practice with simpler emails to build confidence.");
        }
        
        // Skill-specific recommendations
        for (Map.Entry<String, Double> entry : playerSkillLevels.entrySet()) {
            String skill = entry.getKey();
            double level = entry.getValue();
            
            if (level < 0.5) {
                switch (skill) {
                    case "typing_speed":
                        recommendations.add("Practice typing exercises to improve speed.");
                        break;
                    case "tone_matching":
                        recommendations.add("Study professional email tone examples.");
                        break;
                    case "email_routing":
                        recommendations.add("Learn about company departments and functions.");
                        break;
                    case "puzzle_solving":
                        recommendations.add("Try brain training games to improve puzzle skills.");
                        break;
                    case "time_management":
                        recommendations.add("Use time management techniques for email processing.");
                        break;
                    case "relationship_building":
                        recommendations.add("Focus on building professional relationships.");
                        break;
                }
            }
        }
        
        return recommendations;
    }
    
    // Inner classes
    
    /**
     * Difficulty milestone
     */
    private static class DifficultyMilestone {
        private final String id;
        private final String name;
        private final int requiredLevel;
        private final int rewardPoints;
        private boolean achieved = false;
        
        public DifficultyMilestone(String id, String name, int requiredLevel, int rewardPoints) {
            this.id = id;
            this.name = name;
            this.requiredLevel = requiredLevel;
            this.rewardPoints = rewardPoints;
        }
        
        // Getters
        public String getId() { return id; }
        public String getName() { return name; }
        public int getRequiredLevel() { return requiredLevel; }
        public int getRewardPoints() { return rewardPoints; }
        public boolean isAchieved() { return achieved; }
        
        public void setAchieved(boolean achieved) { this.achieved = achieved; }
    }
    
    /**
     * Difficulty adjustment record
     */
    private static class DifficultyAdjustment {
        private final long timestamp;
        private final DifficultyLevel difficulty;
        private final int performanceScore;
        private final DifficultyFactors factors;
        
        public DifficultyAdjustment(long timestamp, DifficultyLevel difficulty, 
                                 int performanceScore, DifficultyFactors factors) {
            this.timestamp = timestamp;
            this.difficulty = difficulty;
            this.performanceScore = performanceScore;
            this.factors = factors;
        }
        
        // Getters
        public long getTimestamp() { return timestamp; }
        public DifficultyLevel getDifficulty() { return difficulty; }
        public int getPerformanceScore() { return performanceScore; }
        public DifficultyFactors getFactors() { return factors; }
    }
    
    /**
     * Difficulty status
     */
    public static class DifficultyStatus {
        private final DifficultyLevel currentLevel;
        private final int experiencePoints;
        private final int experienceToNextLevel;
        private final PerformanceMetrics performance;
        private final DifficultyFactors factors;
        private final Map<String, Double> skillLevels;
        private final long achievedMilestones;
        private final int totalMilestones;
        
        public DifficultyStatus(DifficultyLevel currentLevel, int experiencePoints, 
                               int experienceToNextLevel, PerformanceMetrics performance,
                               DifficultyFactors factors, Map<String, Double> skillLevels,
                               long achievedMilestones, int totalMilestones) {
            this.currentLevel = currentLevel;
            this.experiencePoints = experiencePoints;
            this.experienceToNextLevel = experienceToNextLevel;
            this.performance = performance;
            this.factors = factors;
            this.skillLevels = skillLevels;
            this.achievedMilestones = achievedMilestones;
            this.totalMilestones = totalMilestones;
        }
        
        // Getters
        public DifficultyLevel getCurrentLevel() { return currentLevel; }
        public int getExperiencePoints() { return experiencePoints; }
        public int getExperienceToNextLevel() { return experienceToNextLevel; }
        public PerformanceMetrics getPerformance() { return performance; }
        public DifficultyFactors getFactors() { return factors; }
        public Map<String, Double> getSkillLevels() { return skillLevels; }
        public long getAchievedMilestones() { return achievedMilestones; }
        public int getTotalMilestones() { return totalMilestones; }
    }
}
