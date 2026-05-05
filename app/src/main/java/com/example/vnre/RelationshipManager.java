package com.example.vnre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Relationship building system through email interactions including:
 * - Client satisfaction management
 * - Internal communication coordination
 * - Conflict resolution through email
 * - Trust building with NPCs
 * - Relationship progression tracking
 * - Reputation system
 */
public class RelationshipManager {
    
    // Relationship levels
    public enum RelationshipLevel {
        STRANGER(0, "Stranger", "#666666"),
        ACQUAINTANCE(20, "Acquaintance", "#888888"),
        COLLEAGUE(40, "Colleague", "#aaaaaa"),
        FRIEND(60, "Friend", "#00aaff"),
        TRUSTED(80, "Trusted", "#00ff00"),
        PARTNER(100, "Partner", "#ffd700");
        
        private final int threshold;
        private final String name;
        private final String color;
        
        RelationshipLevel(int threshold, String name, String color) {
            this.threshold = threshold;
            this.name = name;
            this.color = color;
        }
        
        public int getThreshold() { return threshold; }
        public String getName() { return name; }
        public String getColor() { return color; }
        
        public static RelationshipLevel getLevel(int score) {
            for (RelationshipLevel level : values()) {
                if (score >= level.threshold) {
                    return level;
                }
            }
            return STRANGER;
        }
    }
    
    // NPC personalities and preferences
    public enum PersonalityType {
        PROFESSIONAL("Professional", "Prefers formal communication, values efficiency"),
        FRIENDLY("Friendly", "Enjoys casual conversation, values personal connection"),
        URGENT("Urgent", "Values quick responses, appreciates directness"),
        DETAIL_ORIENTED("Detail Oriented", "Values thorough responses, appreciates details"),
        CASUAL("Casual", "Prefers relaxed communication, values informality"),
        FORMAL("Formal", "Expects proper etiquette, values tradition");
        
        private final String name;
        private final String description;
        
        PersonalityType(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Relationship data
    private Map<String, NPC> npcs = new HashMap<>();
    private Map<String, Integer> relationshipScores = new HashMap<>();
    private Map<String, List<InteractionHistory>> interactionHistory = new HashMap<>();
    private Map<String, RelationshipMilestone> milestones = new HashMap<>();
    
    // Global reputation
    private int globalReputation = 50;
    private int clientSatisfactionScore = 50;
    private int internalCommunicationScore = 50;
    private int conflictResolutionScore = 50;
    
    // Trust metrics
    private Map<String, Double> trustLevels = new HashMap<>();
    private Map<String, Integer> loyaltyScores = new HashMap<>();
    
    private Random random = new Random();
    
    public RelationshipManager() {
        initializeNPCs();
        initializeRelationshipScores();
        initializeMilestones();
    }
    
    /**
     * Initialize NPCs with personalities and preferences
     */
    private void initializeNPCs() {
        // Boss
        npcs.put("boss", new NPC("boss", "John Manager", "manager@company.com", 
                                PersonalityType.PROFESSIONAL, 0.8, 0.6));
        
        // Client John
        npcs.put("client_john", new NPC("client_john", "John Smith", "john@client.com", 
                                       PersonalityType.FRIENDLY, 0.7, 0.8));
        
        // HR Sarah
        npcs.put("hr_sarah", new NPC("hr_sarah", "Sarah Johnson", "sarah@hr.com", 
                                    PersonalityType.FORMAL, 0.6, 0.7));
        
        // Tech Support
        npcs.put("tech_support", new NPC("tech_support", "Tech Team", "tech@company.com", 
                                        PersonalityType.DETAIL_ORIENTED, 0.8, 0.5));
        
        // Accounting
        npcs.put("accounting", new NPC("accounting", "Finance Dept", "finance@company.com", 
                                      PersonalityType.PROFESSIONAL, 0.7, 0.6));
        
        // Customer Service
        npcs.put("customer_service", new NPC("customer_service", "Support Team", "support@company.com", 
                                            PersonalityType.FRIENDLY, 0.6, 0.8));
        
        // Legal
        npcs.put("legal", new NPC("legal", "Legal Team", "legal@company.com", 
                                PersonalityType.FORMAL, 0.5, 0.7));
        
        // Marketing
        npcs.put("marketing", new NPC("marketing", "Marketing Team", "marketing@company.com", 
                                     PersonalityType.CASUAL, 0.7, 0.6));
    }
    
    /**
     * Initialize relationship scores
     */
    private void initializeRelationshipScores() {
        for (String npcId : npcs.keySet()) {
            relationshipScores.put(npcId, 30); // Start as acquaintances
            trustLevels.put(npcId, 0.5); // Neutral trust
            loyaltyScores.put(npcId, 30); // Low initial loyalty
            interactionHistory.put(npcId, new ArrayList<>());
        }
    }
    
    /**
     * Initialize relationship milestones
     */
    private void initializeMilestones() {
        milestones.put("first_contact", new RelationshipMilestone("first_contact", "First Contact", 10));
        milestones.put("trusted_colleague", new RelationshipMilestone("trusted_colleague", "Trusted Colleague", 60));
        milestones.put("close_friend", new RelationshipMilestone("close_friend", "Close Friend", 75));
        milestones.put("partner", new RelationshipMilestone("partner", "Business Partner", 90));
        milestones.put("confidant", new RelationshipMilestone("confidant", "Confidant", 95));
    }
    
    /**
     * Update relationship based on email interaction
     */
    public void updateRelationship(String npcId, int interactionScore) {
        if (!npcs.containsKey(npcId)) {
            return;
        }
        
        NPC npc = npcs.get(npcId);
        int currentScore = relationshipScores.getOrDefault(npcId, 0);
        
        // Calculate relationship change
        int relationshipChange = calculateRelationshipChange(npc, interactionScore);
        int newScore = Math.max(0, Math.min(100, currentScore + relationshipChange));
        
        // Update relationship score
        relationshipScores.put(npcId, newScore);
        
        // Update trust level
        updateTrustLevel(npcId, interactionScore);
        
        // Update loyalty score
        updateLoyaltyScore(npcId, relationshipChange);
        
        // Record interaction
        recordInteraction(npcId, interactionScore, relationshipChange);
        
        // Check for milestones
        checkMilestones(npcId, newScore);
        
        // Update global scores
        updateGlobalScores(npcId, relationshipChange);
    }
    
    /**
     * Calculate relationship change based on NPC personality and interaction
     */
    private int calculateRelationshipChange(NPC npc, int interactionScore) {
        int baseChange = 0;
        
        if (interactionScore >= 80) {
            baseChange = 5; // Excellent interaction
        } else if (interactionScore >= 60) {
            baseChange = 3; // Good interaction
        } else if (interactionScore >= 40) {
            baseChange = 1; // Average interaction
        } else if (interactionScore >= 20) {
            baseChange = -1; // Poor interaction
        } else {
            baseChange = -3; // Very poor interaction
        }
        
        // Apply personality modifier
        double personalityModifier = getPersonalityModifier(npc.getPersonality(), interactionScore);
        baseChange = (int) (baseChange * personalityModifier);
        
        // Apply trust modifier
        double trustModifier = trustLevels.getOrDefault(npc.getId(), 0.5);
        baseChange = (int) (baseChange * (0.5 + trustModifier));
        
        return baseChange;
    }
    
    /**
     * Get personality modifier for interaction score
     */
    private double getPersonalityModifier(PersonalityType personality, int interactionScore) {
        switch (personality) {
            case PROFESSIONAL:
                return interactionScore >= 60 ? 1.2 : 0.8;
            case FRIENDLY:
                return interactionScore >= 40 ? 1.1 : 0.9;
            case URGENT:
                return interactionScore >= 70 ? 1.3 : 0.7;
            case DETAIL_ORIENTED:
                return interactionScore >= 80 ? 1.4 : 0.6;
            case CASUAL:
                return interactionScore >= 30 ? 1.1 : 0.9;
            case FORMAL:
                return interactionScore >= 70 ? 1.2 : 0.8;
            default:
                return 1.0;
        }
    }
    
    /**
     * Update trust level based on interaction
     */
    private void updateTrustLevel(String npcId, int interactionScore) {
        double currentTrust = trustLevels.getOrDefault(npcId, 0.5);
        double trustChange = 0.0;
        
        if (interactionScore >= 80) {
            trustChange = 0.05;
        } else if (interactionScore >= 60) {
            trustChange = 0.02;
        } else if (interactionScore < 40) {
            trustChange = -0.03;
        } else if (interactionScore < 20) {
            trustChange = -0.05;
        }
        
        double newTrust = Math.max(0.0, Math.min(1.0, currentTrust + trustChange));
        trustLevels.put(npcId, newTrust);
    }
    
    /**
     * Update loyalty score based on relationship change
     */
    private void updateLoyaltyScore(String npcId, int relationshipChange) {
        int currentLoyalty = loyaltyScores.getOrDefault(npcId, 30);
        int loyaltyChange = 0;
        
        if (relationshipChange > 0) {
            loyaltyChange = relationshipChange / 2; // Loyalty changes more slowly
        } else {
            loyaltyChange = relationshipChange; // Negative changes affect loyalty more
        }
        
        int newLoyalty = Math.max(0, Math.min(100, currentLoyalty + loyaltyChange));
        loyaltyScores.put(npcId, newLoyalty);
    }
    
    /**
     * Record interaction history
     */
    private void recordInteraction(String npcId, int interactionScore, int relationshipChange) {
        InteractionHistory history = new InteractionHistory(
            System.currentTimeMillis(), 
            interactionScore, 
            relationshipChange,
            relationshipScores.get(npcId)
        );
        
        List<InteractionHistory> historyList = interactionHistory.get(npcId);
        historyList.add(history);
        
        // Keep only last 20 interactions
        if (historyList.size() > 20) {
            historyList.remove(0);
        }
    }
    
    /**
     * Check for relationship milestones
     */
    private void checkMilestones(String npcId, int newScore) {
        NPC npc = npcs.get(npcId);
        
        for (RelationshipMilestone milestone : milestones.values()) {
            if (newScore >= milestone.getThreshold()) {
                // Check if milestone already achieved
                if (!npc.hasAchievedMilestone(milestone.getId())) {
                    npc.addAchievedMilestone(milestone.getId());
                    awardMilestoneBonus(npcId, milestone);
                }
            }
        }
    }
    
    /**
     * Award milestone bonus
     */
    private void awardMilestoneBonus(String npcId, RelationshipMilestone milestone) {
        // This would integrate with the main game system
        System.out.println("Milestone achieved with " + npcId + ": " + milestone.getName());
        
        // Increase global reputation
        globalReputation += 5;
        
        // Special rewards for important milestones
        if (milestone.getId().equals("partner")) {
            // Unlock special content or abilities
            System.out.println("Unlocked business partner benefits with " + npcId);
        }
    }
    
    /**
     * Update global scores based on relationship changes
     */
    private void updateGlobalScores(String npcId, int relationshipChange) {
        NPC npc = npcs.get(npcId);
        
        // Update client satisfaction
        if (npcId.contains("client")) {
            clientSatisfactionScore = Math.max(0, Math.min(100, 
                clientSatisfactionScore + relationshipChange));
        }
        
        // Update internal communication
        if (!npcId.contains("client")) {
            internalCommunicationScore = Math.max(0, Math.min(100, 
                internalCommunicationScore + relationshipChange));
        }
        
        // Update global reputation
        globalReputation = Math.max(0, Math.min(100, 
            globalReputation + (relationshipChange / 2)));
    }
    
    /**
     * Handle conflict resolution through email
     */
    public ConflictResolutionResult resolveConflict(String npcId1, String npcId2, String resolutionApproach) {
        if (!npcs.containsKey(npcId1) || !npcs.containsKey(npcId2)) {
            return new ConflictResolutionResult(false, "Invalid NPC IDs", 0);
        }
        
        NPC npc1 = npcs.get(npcId1);
        NPC npc2 = npcs.get(npcId2);
        
        // Calculate conflict resolution score
        int resolutionScore = calculateConflictResolutionScore(npc1, npc2, resolutionApproach);
        
        if (resolutionScore >= 60) {
            // Successful resolution
            updateRelationship(npcId1, resolutionScore);
            updateRelationship(npcId2, resolutionScore);
            conflictResolutionScore = Math.max(0, Math.min(100, conflictResolutionScore + 10));
            
            return new ConflictResolutionResult(true, "Conflict resolved successfully", resolutionScore);
        } else {
            // Failed resolution
            updateRelationship(npcId1, resolutionScore - 10);
            updateRelationship(npcId2, resolutionScore - 10);
            conflictResolutionScore = Math.max(0, conflictResolutionScore - 5);
            
            return new ConflictResolutionResult(false, "Conflict resolution failed", resolutionScore);
        }
    }
    
    /**
     * Calculate conflict resolution score
     */
    private int calculateConflictResolutionScore(NPC npc1, NPC npc2, String resolutionApproach) {
        int baseScore = 50;
        
        // Analyze resolution approach
        String approach = resolutionApproach.toLowerCase();
        
        if (approach.contains("compromise") || approach.contains("middle ground")) {
            baseScore += 20;
        }
        
        if (approach.contains("professional") || approach.contains("respectful")) {
            baseScore += 15;
        }
        
        if (approach.contains("understand") || approach.contains("empathy")) {
            baseScore += 10;
        }
        
        // Consider NPC personalities
        if (npc1.getPersonality() == PersonalityType.PROFESSIONAL && 
            approach.contains("professional")) {
            baseScore += 10;
        }
        
        if (npc2.getPersonality() == PersonalityType.FRIENDLY && 
            approach.contains("friendly")) {
            baseScore += 10;
        }
        
        // Consider current relationship levels
        int relationship1 = relationshipScores.get(npc1.getId());
        int relationship2 = relationshipScores.get(npc2.getId());
        
        if (relationship1 > 60 && relationship2 > 60) {
            baseScore += 10; // Good relationships help
        }
        
        return Math.min(100, baseScore);
    }
    
    /**
     * Get relationship status for NPC
     */
    public RelationshipStatus getRelationshipStatus(String npcId) {
        if (!npcs.containsKey(npcId)) {
            return null;
        }
        
        NPC npc = npcs.get(npcId);
        int score = relationshipScores.getOrDefault(npcId, 0);
        RelationshipLevel level = RelationshipLevel.getLevel(score);
        double trust = trustLevels.getOrDefault(npcId, 0.5);
        int loyalty = loyaltyScores.getOrDefault(npcId, 0);
        
        return new RelationshipStatus(npc, score, level, trust, loyalty, 
                                   interactionHistory.get(npcId));
    }
    
    /**
     * Get all relationship statuses
     */
    public Map<String, RelationshipStatus> getAllRelationshipStatuses() {
        Map<String, RelationshipStatus> statuses = new HashMap<>();
        
        for (String npcId : npcs.keySet()) {
            statuses.put(npcId, getRelationshipStatus(npcId));
        }
        
        return statuses;
    }
    
    /**
     * Get relationship suggestions for NPC
     */
    public List<String> getRelationshipSuggestions(String npcId) {
        List<String> suggestions = new ArrayList<>();
        
        if (!npcs.containsKey(npcId)) {
            return suggestions;
        }
        
        NPC npc = npcs.get(npcId);
        int currentScore = relationshipScores.getOrDefault(npcId, 0);
        
        // Suggestions based on personality
        switch (npc.getPersonality()) {
            case PROFESSIONAL:
                suggestions.add("Use formal language and proper etiquette");
                suggestions.add("Be concise and to the point");
                suggestions.add("Include professional greetings and closings");
                break;
            case FRIENDLY:
                suggestions.add("Use warm, conversational tone");
                suggestions.add("Share appropriate personal details");
                suggestions.add("Show genuine interest in their well-being");
                break;
            case URGENT:
                suggestions.add("Respond quickly to their emails");
                suggestions.add("Be direct and action-oriented");
                suggestions.add("Acknowledge urgency in your responses");
                break;
            case DETAIL_ORIENTED:
                suggestions.add("Provide thorough, detailed responses");
                suggestions.add("Include relevant data and specifics");
                suggestions.add("Anticipate follow-up questions");
                break;
            case CASUAL:
                suggestions.add("Use relaxed, informal language");
                suggestions.add("Keep communication light and friendly");
                suggestions.add("Include appropriate humor");
                break;
            case FORMAL:
                suggestions.add("Maintain strict professional etiquette");
                suggestions.add("Use proper titles and formal address");
                suggestions.add("Follow traditional business communication standards");
                break;
        }
        
        // Suggestions based on current relationship level
        if (currentScore < 40) {
            suggestions.add("Focus on building trust through consistent communication");
            suggestions.add("Be reliable and follow through on commitments");
        } else if (currentScore < 70) {
            suggestions.add("Deepen the relationship with more personal engagement");
            suggestions.add("Show appreciation for their collaboration");
        } else {
            suggestions.add("Maintain the strong relationship with regular check-ins");
            suggestions.add("Consider them for important collaborations");
        }
        
        return suggestions;
    }
    
    /**
     * Get global relationship statistics
     */
    public GlobalRelationshipStats getGlobalStats() {
        return new GlobalRelationshipStats(
            globalReputation,
            clientSatisfactionScore,
            internalCommunicationScore,
            conflictResolutionScore,
            relationshipScores,
            trustLevels,
            loyaltyScores
        );
    }
    
    // Inner classes
    
    /**
     * NPC data structure
     */
    private static class NPC {
        private final String id;
        private final String name;
        private final String email;
        private final PersonalityType personality;
        private final double responsiveness;
        private final double cooperation;
        private final List<String> achievedMilestones = new ArrayList<>();
        
        public NPC(String id, String name, String email, PersonalityType personality, 
                   double responsiveness, double cooperation) {
            this.id = id;
            this.name = name;
            this.email = email;
            this.personality = personality;
            this.responsiveness = responsiveness;
            this.cooperation = cooperation;
        }
        
        // Getters
        public String getId() { return id; }
        public String getName() { return name; }
        public String getEmail() { return email; }
        public PersonalityType getPersonality() { return personality; }
        public double getResponsiveness() { return responsiveness; }
        public double getCooperation() { return cooperation; }
        public List<String> getAchievedMilestones() { return achievedMilestones; }
        
        public void addAchievedMilestone(String milestoneId) {
            achievedMilestones.add(milestoneId);
        }
        
        public boolean hasAchievedMilestone(String milestoneId) {
            return achievedMilestones.contains(milestoneId);
        }
    }
    
    /**
     * Relationship milestone
     */
    private static class RelationshipMilestone {
        private final String id;
        private final String name;
        private final int threshold;
        
        public RelationshipMilestone(String id, String name, int threshold) {
            this.id = id;
            this.name = name;
            this.threshold = threshold;
        }
        
        // Getters
        public String getId() { return id; }
        public String getName() { return name; }
        public int getThreshold() { return threshold; }
    }
    
    /**
     * Interaction history record
     */
    private static class InteractionHistory {
        private final long timestamp;
        private final int interactionScore;
        private final int relationshipChange;
        private final int newRelationshipScore;
        
        public InteractionHistory(long timestamp, int interactionScore, int relationshipChange, 
                                int newRelationshipScore) {
            this.timestamp = timestamp;
            this.interactionScore = interactionScore;
            this.relationshipChange = relationshipChange;
            this.newRelationshipScore = newRelationshipScore;
        }
        
        // Getters
        public long getTimestamp() { return timestamp; }
        public int getInteractionScore() { return interactionScore; }
        public int getRelationshipChange() { return relationshipChange; }
        public int getNewRelationshipScore() { return newRelationshipScore; }
    }
    
    /**
     * Relationship status
     */
    public static class RelationshipStatus {
        private final NPC npc;
        private final int score;
        private final RelationshipLevel level;
        private final double trust;
        private final int loyalty;
        private final List<InteractionHistory> history;
        
        public RelationshipStatus(NPC npc, int score, RelationshipLevel level, double trust, 
                                 int loyalty, List<InteractionHistory> history) {
            this.npc = npc;
            this.score = score;
            this.level = level;
            this.trust = trust;
            this.loyalty = loyalty;
            this.history = history;
        }
        
        // Getters
        public NPC getNpc() { return npc; }
        public int getScore() { return score; }
        public RelationshipLevel getLevel() { return level; }
        public double getTrust() { return trust; }
        public int getLoyalty() { return loyalty; }
        public List<InteractionHistory> getHistory() { return history; }
    }
    
    /**
     * Conflict resolution result
     */
    public static class ConflictResolutionResult {
        private final boolean success;
        private final String message;
        private final int score;
        
        public ConflictResolutionResult(boolean success, String message, int score) {
            this.success = success;
            this.message = message;
            this.score = score;
        }
        
        // Getters
        public boolean isSuccess() { return success; }
        public String getMessage() { return message; }
        public int getScore() { return score; }
    }
    
    /**
     * Global relationship statistics
     */
    public static class GlobalRelationshipStats {
        private final int globalReputation;
        private final int clientSatisfaction;
        private final int internalCommunication;
        private final int conflictResolution;
        private final Map<String, Integer> relationshipScores;
        private final Map<String, Double> trustLevels;
        private final Map<String, Integer> loyaltyScores;
        
        public GlobalRelationshipStats(int globalReputation, int clientSatisfaction, 
                                     int internalCommunication, int conflictResolution,
                                     Map<String, Integer> relationshipScores,
                                     Map<String, Double> trustLevels,
                                     Map<String, Integer> loyaltyScores) {
            this.globalReputation = globalReputation;
            this.clientSatisfaction = clientSatisfaction;
            this.internalCommunication = internalCommunication;
            this.conflictResolution = conflictResolution;
            this.relationshipScores = relationshipScores;
            this.trustLevels = trustLevels;
            this.loyaltyScores = loyaltyScores;
        }
        
        // Getters
        public int getGlobalReputation() { return globalReputation; }
        public int getClientSatisfaction() { return clientSatisfaction; }
        public int getInternalCommunication() { return internalCommunication; }
        public int getConflictResolution() { return conflictResolution; }
        public Map<String, Integer> getRelationshipScores() { return relationshipScores; }
        public Map<String, Double> getTrustLevels() { return trustLevels; }
        public Map<String, Integer> getLoyaltyScores() { return loyaltyScores; }
    }
}
