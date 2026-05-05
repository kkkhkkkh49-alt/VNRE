package com.example.vnre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Resource management system for email gameplay including:
 * - AI credits management
 * - Time management and work shifts
 * - Energy/stress system
 * - Reputation tracking
 * - Resource regeneration
 * - Resource optimization strategies
 */
public class ResourceSystem {
    
    // Resource types
    public enum ResourceType {
        AI_CREDITS("AI Credits", "Used for AI assistance in email responses"),
        TIME("Time", "Available work time in minutes"),
        ENERGY("Energy", "Player's mental energy for tasks"),
        REPUTATION("Reputation", "Professional reputation score"),
        FOCUS("Focus", "Concentration level for complex tasks"),
        STAMINA("Stamina", "Physical and mental endurance");
        
        private final String name;
        private final String description;
        
        ResourceType(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Resource states
    public enum ResourceState {
        CRITICAL("Critical", 0, 20, "#ff0000"),
        LOW("Low", 21, 40, "#ff6600"),
        MEDIUM("Medium", 41, 70, "#ffaa00"),
        HIGH("High", 71, 90, "#00ff00"),
        OPTIMAL("Optimal", 91, 100, "#00cc00");
        
        private final String name;
        private final int minValue;
        private final int maxValue;
        private final String color;
        
        ResourceState(String name, int minValue, int maxValue, String color) {
            this.name = name;
            this.minValue = minValue;
            this.maxValue = maxValue;
            this.color = color;
        }
        
        public static ResourceState getState(int value) {
            for (ResourceState state : values()) {
                if (value >= state.minValue && value <= state.maxValue) {
                    return state;
                }
            }
            return CRITICAL;
        }
        
        public String getName() { return name; }
        public String getColor() { return color; }
    }
    
    // Resource values
    private Map<ResourceType, Integer> resourceValues = new HashMap<>();
    private Map<ResourceType, Integer> maxResourceValues = new HashMap<>();
    private Map<ResourceType, Double> resourceRegenerationRates = new HashMap<>();
    
    // Resource management settings
    private boolean autoRegenerationEnabled = true;
    private double resourceEfficiency = 1.0;
    private List<ResourceBonus> activeBonuses = new ArrayList<>();
    
    // Resource usage history
    private List<ResourceUsage> usageHistory = new ArrayList<>();
    private Map<ResourceType, Long> lastUsageTime = new HashMap<>();
    
    // Work shift management
    private static final int SHIFT_DURATION_MINUTES = 480; // 8 hours
    private static final int BREAK_DURATION_MINUTES = 60;
    private long shiftStartTime;
    private long shiftEndTime;
    private boolean isOnBreak = false;
    
    private Random random = new Random();
    
    public ResourceSystem() {
        initializeResources();
        initializeRegenerationRates();
        startWorkShift();
    }
    
    /**
     * Initialize resource values
     */
    private void initializeResources() {
        // AI Credits
        resourceValues.put(ResourceType.AI_CREDITS, 3);
        maxResourceValues.put(ResourceType.AI_CREDITS, 10);
        
        // Time (8 hours in minutes)
        resourceValues.put(ResourceType.TIME, SHIFT_DURATION_MINUTES);
        maxResourceValues.put(ResourceType.TIME, SHIFT_DURATION_MINUTES);
        
        // Energy
        resourceValues.put(ResourceType.ENERGY, 100);
        maxResourceValues.put(ResourceType.ENERGY, 100);
        
        // Reputation
        resourceValues.put(ResourceType.REPUTATION, 50);
        maxResourceValues.put(ResourceType.REPUTATION, 100);
        
        // Focus
        resourceValues.put(ResourceType.FOCUS, 80);
        maxResourceValues.put(ResourceType.FOCUS, 100);
        
        // Stamina
        resourceValues.put(ResourceType.STAMINA, 100);
        maxResourceValues.put(ResourceType.STAMINA, 100);
    }
    
    /**
     * Initialize regeneration rates
     */
    private void initializeRegenerationRates() {
        resourceRegenerationRates.put(ResourceType.AI_CREDITS, 0.0); // No regeneration
        resourceRegenerationRates.put(ResourceType.TIME, 0.0); // No regeneration
        resourceRegenerationRates.put(ResourceType.ENERGY, 0.5); // 0.5 per minute
        resourceRegenerationRates.put(ResourceType.REPUTATION, 0.1); // 0.1 per minute
        resourceRegenerationRates.put(ResourceType.FOCUS, 0.3); // 0.3 per minute
        resourceRegenerationRates.put(ResourceType.STAMINA, 0.2); // 0.2 per minute
    }
    
    /**
     * Start work shift
     */
    private void startWorkShift() {
        shiftStartTime = System.currentTimeMillis();
        shiftEndTime = shiftStartTime + (SHIFT_DURATION_MINUTES * 60 * 1000);
        isOnBreak = false;
        
        // Reset time resource
        resourceValues.put(ResourceType.TIME, SHIFT_DURATION_MINUTES);
    }
    
    /**
     * Check if resource is available
     */
    public boolean hasResource(ResourceType type, int amount) {
        int currentValue = resourceValues.getOrDefault(type, 0);
        return currentValue >= amount;
    }
    
    /**
     * Spend resource
     */
    public boolean spendResource(ResourceType type, int amount, String reason) {
        if (!hasResource(type, amount)) {
            return false;
        }
        
        int currentValue = resourceValues.getOrDefault(type, 0);
        int newValue = Math.max(0, currentValue - amount);
        resourceValues.put(type, newValue);
        
        // Record usage
        recordResourceUsage(type, amount, reason);
        
        // Apply resource penalties
        applyResourcePenalties(type, amount);
        
        return true;
    }
    
    /**
     * Add resource
     */
    public void addResource(ResourceType type, int amount, String reason) {
        int currentValue = resourceValues.getOrDefault(type, 0);
        int maxValue = maxResourceValues.getOrDefault(type, 100);
        int newValue = Math.min(maxValue, currentValue + amount);
        resourceValues.put(type, newValue);
        
        // Record usage (negative amount for addition)
        recordResourceUsage(type, -amount, reason);
    }
    
    /**
     * Record resource usage
     */
    private void recordResourceUsage(ResourceType type, int amount, String reason) {
        ResourceUsage usage = new ResourceUsage(
            System.currentTimeMillis(),
            type,
            amount,
            reason,
            resourceValues.get(type)
        );
        
        usageHistory.add(usage);
        lastUsageTime.put(type, System.currentTimeMillis());
        
        // Keep only last 100 usage records
        if (usageHistory.size() > 100) {
            usageHistory.remove(0);
        }
    }
    
    /**
     * Apply resource penalties based on usage
     */
    private void applyResourcePenalties(ResourceType type, int amount) {
        switch (type) {
            case AI_CREDITS:
                // Using AI credits reduces focus slightly
                modifyResource(ResourceType.FOCUS, -2, "AI usage focus cost");
                break;
                
            case TIME:
                // Using time reduces energy
                modifyResource(ResourceType.ENERGY, -1, "Time usage energy cost");
                break;
                
            case ENERGY:
                // Low energy affects focus and stamina
                if (getResourceValue(ResourceType.ENERGY) < 30) {
                    modifyResource(ResourceType.FOCUS, -1, "Low energy focus penalty");
                    modifyResource(ResourceType.STAMINA, -1, "Low energy stamina penalty");
                }
                break;
                
            case FOCUS:
                // Low focus affects performance
                if (getResourceValue(ResourceType.FOCUS) < 20) {
                    // Would affect email response quality in main game
                }
                break;
                
            case STAMINA:
                // Low stamina affects all resources
                if (getResourceValue(ResourceType.STAMINA) < 20) {
                    modifyResource(ResourceType.ENERGY, -2, "Low stamina energy penalty");
                    modifyResource(ResourceType.FOCUS, -2, "Low stamina focus penalty");
                }
                break;
        }
    }
    
    /**
     * Modify resource (for penalties/bonuses)
     */
    private void modifyResource(ResourceType type, int amount, String reason) {
        int currentValue = resourceValues.getOrDefault(type, 0);
        int newValue = Math.max(0, Math.min(maxResourceValues.get(type), currentValue + amount));
        resourceValues.put(type, newValue);
        
        recordResourceUsage(type, amount, reason);
    }
    
    /**
     * Regenerate resources
     */
    public void regenerateResources() {
        if (!autoRegenerationEnabled) {
            return;
        }
        
        long currentTime = System.currentTimeMillis();
        
        for (ResourceType type : ResourceType.values()) {
            double regenerationRate = resourceRegenerationRates.getOrDefault(type, 0.0);
            
            if (regenerationRate > 0) {
                // Check time since last usage (no regeneration if recently used)
                Long lastUsage = lastUsageTime.get(type);
                if (lastUsage == null || (currentTime - lastUsage) > 60000) { // 1 minute cooldown
                    int regenerationAmount = (int) (regenerationRate * resourceEfficiency);
                    addResource(type, regenerationAmount, "Natural regeneration");
                }
            }
        }
    }
    
    /**
     * Take break
     */
    public void takeBreak() {
        if (!isOnBreak) {
            isOnBreak = true;
            
            // Boost regeneration during break
            resourceRegenerationRates.put(ResourceType.ENERGY, 2.0);
            resourceRegenerationRates.put(ResourceType.FOCUS, 1.5);
            resourceRegenerationRates.put(ResourceType.STAMINA, 1.0);
            
            // Schedule break end
            // In a real implementation, this would use a timer
        }
    }
    
    /**
     * End break
     */
    public void endBreak() {
        if (isOnBreak) {
            isOnBreak = false;
            
            // Reset regeneration rates
            initializeRegenerationRates();
        }
    }
    
    /**
     * Apply resource bonus
     */
    public void applyResourceBonus(ResourceBonus bonus) {
        activeBonuses.add(bonus);
        
        // Apply bonus effects
        for (ResourceBonus.Effect effect : bonus.getEffects()) {
            switch (effect.getType()) {
                case ADD:
                    addResource(effect.getResourceType(), effect.getAmount(), bonus.getName());
                    break;
                case MULTIPLY:
                    // Would apply multiplier to regeneration rate
                    break;
                case REDUCE_COST:
                    // Would reduce cost of resource usage
                    break;
            }
        }
    }
    
    /**
     * Check and remove expired bonuses
     */
    public void updateBonuses() {
        long currentTime = System.currentTimeMillis();
        activeBonuses.removeIf(bonus -> currentTime >= bonus.getExpiryTime());
    }
    
    /**
     * Get resource value
     */
    public int getResourceValue(ResourceType type) {
        return resourceValues.getOrDefault(type, 0);
    }
    
    /**
     * Get resource state
     */
    public ResourceState getResourceState(ResourceType type) {
        int value = getResourceValue(type);
        return ResourceState.getState(value);
    }
    
    /**
     * Get resource percentage
     */
    public double getResourcePercentage(ResourceType type) {
        int current = getResourceValue(type);
        int max = maxResourceValues.getOrDefault(type, 100);
        return max > 0 ? (double) current / max : 0.0;
    }
    
    /**
     * Get all resource statuses
     */
    public Map<ResourceType, ResourceStatus> getAllResourceStatuses() {
        Map<ResourceType, ResourceStatus> statuses = new HashMap<>();
        
        for (ResourceType type : ResourceType.values()) {
            int value = getResourceValue(type);
            int maxValue = maxResourceValues.get(type);
            ResourceState state = getResourceState(type);
            double percentage = getResourcePercentage(type);
            
            statuses.put(type, new ResourceStatus(type, value, maxValue, state, percentage));
        }
        
        return statuses;
    }
    
    /**
     * Get resource optimization suggestions
     */
    public List<String> getOptimizationSuggestions() {
        List<String> suggestions = new ArrayList<>();
        
        // Check for critical resources
        for (ResourceType type : ResourceType.values()) {
            ResourceState state = getResourceState(type);
            
            if (state == ResourceState.CRITICAL) {
                suggestions.add("Critical " + type.getName() + " level! Take immediate action.");
            } else if (state == ResourceState.LOW) {
                suggestions.add("Low " + type.getName() + " level. Consider resource management strategies.");
            }
        }
        
        // Energy management
        int energy = getResourceValue(ResourceType.ENERGY);
        if (energy < 30) {
            suggestions.add("Consider taking a break to restore energy.");
            suggestions.add("Use AI assistance to reduce mental strain.");
        }
        
        // Time management
        int time = getResourceValue(ResourceType.TIME);
        if (time < 60) {
            suggestions.add("Limited time remaining. Focus on high-priority emails.");
            suggestions.add("Consider using AI credits for faster responses.");
        }
        
        // Focus management
        int focus = getResourceValue(ResourceType.FOCUS);
        if (focus < 40) {
            suggestions.add("Low focus may affect email quality. Take a short break.");
            suggestions.add("Start with simpler emails to rebuild focus.");
        }
        
        // AI credits management
        int aiCredits = getResourceValue(ResourceType.AI_CREDITS);
        if (aiCredits == 0) {
            suggestions.add("No AI credits remaining. Save them for urgent emails.");
        } else if (aiCredits > 5) {
            suggestions.add("Good AI credit reserve. Use them strategically for complex emails.");
        }
        
        return suggestions;
    }
    
    /**
     * Get resource usage statistics
     */
    public ResourceUsageStats getUsageStats() {
        Map<ResourceType, Integer> totalUsage = new HashMap<>();
        Map<ResourceType, Integer> totalGains = new HashMap<>();
        Map<ResourceType, Long> lastUsage = new HashMap<>();
        
        for (ResourceUsage usage : usageHistory) {
            ResourceType type = usage.getResourceType();
            int amount = usage.getAmount();
            
            if (amount > 0) {
                totalUsage.put(type, totalUsage.getOrDefault(type, 0) + amount);
            } else {
                totalGains.put(type, totalGains.getOrDefault(type, 0) + Math.abs(amount));
            }
            
            lastUsage.put(type, usage.getTimestamp());
        }
        
        return new ResourceUsageStats(totalUsage, totalGains, lastUsage, usageHistory.size());
    }
    
    /**
     * Check if work shift is active
     */
    public boolean isShiftActive() {
        long currentTime = System.currentTimeMillis();
        return currentTime < shiftEndTime && !isOnBreak;
    }
    
    /**
     * Get shift status
     */
    public ShiftStatus getShiftStatus() {
        long currentTime = System.currentTimeMillis();
        long timeRemaining = isShiftActive() ? (shiftEndTime - currentTime) / 1000 / 60 : 0;
        
        return new ShiftStatus(isShiftActive(), isOnBreak, timeRemaining, 
                             getResourceValue(ResourceType.TIME));
    }
    
    /**
     * Reset resources for new shift
     */
    public void resetForNewShift() {
        initializeResources();
        startWorkShift();
        usageHistory.clear();
        activeBonuses.clear();
    }
    
    // Inner classes
    
    /**
     * Resource status
     */
    public static class ResourceStatus {
        private final ResourceType type;
        private final int currentValue;
        private final int maxValue;
        private final ResourceState state;
        private final double percentage;
        
        public ResourceStatus(ResourceType type, int currentValue, int maxValue, 
                            ResourceState state, double percentage) {
            this.type = type;
            this.currentValue = currentValue;
            this.maxValue = maxValue;
            this.state = state;
            this.percentage = percentage;
        }
        
        // Getters
        public ResourceType getType() { return type; }
        public int getCurrentValue() { return currentValue; }
        public int getMaxValue() { return maxValue; }
        public ResourceState getState() { return state; }
        public double getPercentage() { return percentage; }
    }
    
    /**
     * Resource usage record
     */
    private static class ResourceUsage {
        private final long timestamp;
        private final ResourceType type;
        private final int amount;
        private final String reason;
        private final int remainingValue;
        
        public ResourceUsage(long timestamp, ResourceType type, int amount, 
                           String reason, int remainingValue) {
            this.timestamp = timestamp;
            this.type = type;
            this.amount = amount;
            this.reason = reason;
            this.remainingValue = remainingValue;
        }
        
        // Getters
        public long getTimestamp() { return timestamp; }
        public ResourceType getResourceType() { return type; }
        public int getAmount() { return amount; }
        public String getReason() { return reason; }
        public int getRemainingValue() { return remainingValue; }
    }
    
    /**
     * Resource bonus
     */
    public static class ResourceBonus {
        private final String name;
        private final long expiryTime;
        private final List<Effect> effects = new ArrayList<>();
        
        public ResourceBonus(String name, long durationMinutes) {
            this.name = name;
            this.expiryTime = System.currentTimeMillis() + (durationMinutes * 60 * 1000);
        }
        
        public void addEffect(EffectType type, ResourceType resourceType, int amount) {
            effects.add(new Effect(type, resourceType, amount));
        }
        
        // Getters
        public String getName() { return name; }
        public long getExpiryTime() { return expiryTime; }
        public List<Effect> getEffects() { return effects; }
        
        public enum EffectType {
            ADD, MULTIPLY, REDUCE_COST
        }
        
        public static class Effect {
            private final EffectType type;
            private final ResourceType resourceType;
            private final int amount;
            
            public Effect(EffectType type, ResourceType resourceType, int amount) {
                this.type = type;
                this.resourceType = resourceType;
                this.amount = amount;
            }
            
            // Getters
            public EffectType getType() { return type; }
            public ResourceType getResourceType() { return resourceType; }
            public int getAmount() { return amount; }
        }
    }
    
    /**
     * Resource usage statistics
     */
    public static class ResourceUsageStats {
        private final Map<ResourceType, Integer> totalUsage;
        private final Map<ResourceType, Integer> totalGains;
        private final Map<ResourceType, Long> lastUsage;
        private final int totalTransactions;
        
        public ResourceUsageStats(Map<ResourceType, Integer> totalUsage, 
                                 Map<ResourceType, Integer> totalGains,
                                 Map<ResourceType, Long> lastUsage, int totalTransactions) {
            this.totalUsage = totalUsage;
            this.totalGains = totalGains;
            this.lastUsage = lastUsage;
            this.totalTransactions = totalTransactions;
        }
        
        // Getters
        public Map<ResourceType, Integer> getTotalUsage() { return totalUsage; }
        public Map<ResourceType, Integer> getTotalGains() { return totalGains; }
        public Map<ResourceType, Long> getLastUsage() { return lastUsage; }
        public int getTotalTransactions() { return totalTransactions; }
    }
    
    /**
     * Shift status
     */
    public static class ShiftStatus {
        private final boolean isActive;
        private final boolean isOnBreak;
        private final long timeRemaining;
        private final int timeResource;
        
        public ShiftStatus(boolean isActive, boolean isOnBreak, long timeRemaining, int timeResource) {
            this.isActive = isActive;
            this.isOnBreak = isOnBreak;
            this.timeRemaining = timeRemaining;
            this.timeResource = timeResource;
        }
        
        // Getters
        public boolean isActive() { return isActive; }
        public boolean isOnBreak() { return isOnBreak; }
        public long getTimeRemaining() { return timeRemaining; }
        public int getTimeResource() { return timeResource; }
    }
}
