package com.example.vnre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * AI assistant improvements with smart suggestions including:
 * - Context-aware response suggestions
 * - Email composition assistance
 * - Priority and urgency detection
 * - Smart categorization
 * - Template recommendations
 * - Learning from user behavior
 */
public class AIAssistantManager {
    
    // AI suggestion types
    public enum SuggestionType {
        RESPONSE_TEMPLATE("Response Template", "Pre-written email response templates"),
        TONE_ADJUSTMENT("Tone Adjustment", "Suggestions for adjusting email tone"),
        PRIORITY_DETECTION("Priority Detection", "AI-detected priority levels"),
        CATEGORY_SUGGESTION("Category Suggestion", "Suggested email categories"),
        ACTION_ITEMS("Action Items", "Extracted action items from emails"),
        QUICK_REPLY("Quick Reply", "Quick response options"),
        FOLLOW_UP_REMINDER("Follow Up Reminder", "Reminders for follow-up actions"),
        ATTACHMENT_GUIDANCE("Attachment Guidance", "Guidance on handling attachments"),
        TIME_MANAGEMENT("Time Management", "Time-saving suggestions"),
        RELATIONSHIP_INSIGHT("Relationship Insight", "Insights on relationship building");
        
        private final String name;
        private final String description;
        
        SuggestionType(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // AI confidence levels
    public enum ConfidenceLevel {
        LOW("Low", 0.3, "#ff6666"),
        MEDIUM("Medium", 0.6, "#ffaa00"),
        HIGH("High", 0.8, "#00ff00"),
        VERY_HIGH("Very High", 0.95, "#00cc00");
        
        private final String name;
        private final double threshold;
        private final String color;
        
        ConfidenceLevel(String name, double threshold, String color) {
            this.name = name;
            this.threshold = threshold;
            this.color = color;
        }
        
        public String getName() { return name; }
        public double getThreshold() { return threshold; }
        public String getColor() { return color; }
        
        public static ConfidenceLevel fromScore(double score) {
            if (score >= VERY_HIGH.threshold) return VERY_HIGH;
            if (score >= HIGH.threshold) return HIGH;
            if (score >= MEDIUM.threshold) return MEDIUM;
            return LOW;
        }
    }
    
    // AI suggestion
    public static class AISuggestion {
        private final String id;
        private final SuggestionType type;
        private final String title;
        private final String content;
        private final ConfidenceLevel confidence;
        private final Map<String, Object> metadata;
        
        public AISuggestion(String id, SuggestionType type, String title, String content,
                           ConfidenceLevel confidence, Map<String, Object> metadata) {
            this.id = id;
            this.type = type;
            this.title = title;
            this.content = content;
            this.confidence = confidence;
            this.metadata = metadata;
        }
        
        // Getters
        public String getId() { return id; }
        public SuggestionType getType() { return type; }
        public String getTitle() { return title; }
        public String getContent() { return content; }
        public ConfidenceLevel getConfidence() { return confidence; }
        public Map<String, Object> getMetadata() { return metadata; }
    }
    
    // Response templates
    private Map<String, ResponseTemplate> responseTemplates = new HashMap<>();
    
    // User behavior learning
    private Map<String, UserBehaviorPattern> behaviorPatterns = new HashMap<>();
    
    // AI learning data
    private List<AISuggestion> suggestionHistory = new ArrayList<>();
    private Map<String, Integer> suggestionFeedback = new HashMap<>();
    private Map<SuggestionType, Double> typeAccuracy = new HashMap<>();
    
    private Random random = new Random();
    
    public AIAssistantManager() {
        initializeResponseTemplates();
        initializeBehaviorPatterns();
        initializeTypeAccuracy();
    }
    
    /**
     * Initialize response templates
     */
    private void initializeResponseTemplates() {
        // Professional templates
        responseTemplates.put("professional_acknowledgment", new ResponseTemplate(
            "professional_acknowledgment",
            "Professional Acknowledgment",
            "Thank you for your email. I have received your message and will review it promptly. I will respond as soon as possible with the information you need.",
            "professional", "acknowledgment"
        ));
        
        responseTemplates.put("professional_inquiry", new ResponseTemplate(
            "professional_inquiry",
            "Professional Inquiry Response",
            "Thank you for your inquiry. I appreciate you reaching out and will be happy to assist you. Let me review your request and I will get back to you with a detailed response.",
            "professional", "inquiry"
        ));
        
        responseTemplates.put("professional_urgent", new ResponseTemplate(
            "professional_urgent",
            "Professional Urgent Response",
            "I have received your urgent message and am giving it immediate attention. I understand the time-sensitive nature of this matter and will prioritize it accordingly.",
            "professional", "urgent"
        ));
        
        // Casual templates
        responseTemplates.put("casual_friendly", new ResponseTemplate(
            "casual_friendly",
            "Casual Friendly Response",
            "Thanks for reaching out! I've got your message and will take a look. I'll get back to you soon with what you need.",
            "casual", "friendly"
        ));
        
        responseTemplates.put("casual_quick", new ResponseTemplate(
            "casual_quick",
            "Casual Quick Response",
            "Got it! I'll check this out and get back to you shortly.",
            "casual", "quick"
        ));
        
        // Formal templates
        responseTemplates.put("formal_official", new ResponseTemplate(
            "formal_official",
            "Formal Official Response",
            "Dear Sir/Madam,\n\nI acknowledge receipt of your correspondence and wish to assure you that it will receive my prompt attention. I shall provide a comprehensive response at the earliest opportunity.\n\nYours sincerely,\n[Your Name]",
            "formal", "official"
        ));
        
        // Specialized templates
        responseTemplates.put("meeting_confirmation", new ResponseTemplate(
            "meeting_confirmation",
            "Meeting Confirmation",
            "I confirm my availability for the proposed meeting. The scheduled time works well for me, and I look forward to our discussion. Please let me know if there are any specific topics you'd like me to prepare.",
            "professional", "meeting"
        ));
        
        responseTemplates.put("deadline_extension", new ResponseTemplate(
            "deadline_extension",
            "Deadline Extension Request",
            "I understand the importance of meeting deadlines and would like to request a brief extension. I am committed to delivering high-quality work and believe additional time will ensure the best possible outcome.",
            "professional", "deadline"
        ));
        
        responseTemplates.put("information_request", new ResponseTemplate(
            "information_request",
            "Information Request",
            "Thank you for your request. I would be happy to provide the information you need. Could you please specify any particular aspects you'd like me to focus on to ensure I address your requirements comprehensively?",
            "professional", "information"
        ));
    }
    
    /**
     * Initialize user behavior patterns
     */
    private void initializeBehaviorPatterns() {
        behaviorPatterns.put("morning_productivity", new UserBehaviorPattern(
            "morning_productivity", "User is more productive in morning hours", 0.8
        ));
        
        behaviorPatterns.put("prefers_templates", new UserBehaviorPattern(
            "prefers_templates", "User frequently uses response templates", 0.7
        ));
        
        behaviorPatterns.put("quick_responder", new UserBehaviorPattern(
            "quick_responder", "User responds quickly to urgent emails", 0.9
        ));
        
        behaviorPatterns.put("detail_oriented", new UserBehaviorPattern(
            "detail_oriented", "User provides detailed responses", 0.6
        ));
    }
    
    /**
     * Initialize type accuracy tracking
     */
    private void initializeTypeAccuracy() {
        for (SuggestionType type : SuggestionType.values()) {
            typeAccuracy.put(type, 0.5); // Start with neutral accuracy
        }
    }
    
    /**
     * Generate AI suggestions for email
     */
    public List<AISuggestion> generateSuggestions(Email email, String userResponse) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        // Response template suggestions
        suggestions.addAll(generateTemplateSuggestions(email));
        
        // Tone adjustment suggestions
        suggestions.addAll(generateToneSuggestions(email, userResponse));
        
        // Priority detection
        suggestions.addAll(generatePrioritySuggestions(email));
        
        // Category suggestions
        suggestions.addAll(generateCategorySuggestions(email));
        
        // Action item extraction
        suggestions.addAll(generateActionItemSuggestions(email));
        
        // Quick reply options
        suggestions.addAll(generateQuickReplySuggestions(email));
        
        // Follow-up reminders
        suggestions.addAll(generateFollowUpSuggestions(email));
        
        // Attachment guidance
        if (email.hasAttachment()) {
            suggestions.addAll(generateAttachmentSuggestions(email));
        }
        
        // Time management suggestions
        suggestions.addAll(generateTimeManagementSuggestions(email));
        
        // Relationship insights
        suggestions.addAll(generateRelationshipSuggestions(email));
        
        // Sort by confidence and limit to top suggestions
        suggestions.sort((a, b) -> Double.compare(b.getConfidence().getThreshold(), a.getConfidence().getThreshold()));
        
        return suggestions.subList(0, Math.min(suggestions.size(), 5));
    }
    
    /**
     * Generate template suggestions
     */
    private List<AISuggestion> generateTemplateSuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        // Determine appropriate template based on email content
        String content = email.getContent().toLowerCase();
        String subject = email.getSubject().toLowerCase();
        
        ResponseTemplate template = null;
        ConfidenceLevel confidence = ConfidenceLevel.MEDIUM;
        
        if (email.isUrgent() || content.contains("urgent") || subject.contains("urgent")) {
            template = responseTemplates.get("professional_urgent");
            confidence = ConfidenceLevel.HIGH;
        } else if (content.contains("meeting") || subject.contains("meeting")) {
            template = responseTemplates.get("meeting_confirmation");
            confidence = ConfidenceLevel.HIGH;
        } else if (content.contains("deadline") || subject.contains("deadline")) {
            template = responseTemplates.get("deadline_extension");
            confidence = ConfidenceLevel.MEDIUM;
        } else if (content.contains("information") || content.contains("request")) {
            template = responseTemplates.get("information_request");
            confidence = ConfidenceLevel.MEDIUM;
        } else if (content.contains("thank you") || content.contains("appreciate")) {
            template = responseTemplates.get("professional_acknowledgment");
            confidence = ConfidenceLevel.HIGH;
        } else {
            template = responseTemplates.get("professional_inquiry");
            confidence = ConfidenceLevel.MEDIUM;
        }
        
        if (template != null) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("templateId", template.getId());
            metadata.put("category", template.getCategory());
            
            suggestions.add(new AISuggestion(
                "template_" + template.getId(),
                SuggestionType.RESPONSE_TEMPLATE,
                "Suggested Response: " + template.getName(),
                template.getContent(),
                confidence,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate tone adjustment suggestions
     */
    private List<AISuggestion> generateToneSuggestions(Email email, String userResponse) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        if (userResponse == null || userResponse.trim().isEmpty()) {
            return suggestions;
        }
        
        // Analyze current tone
        String currentTone = analyzeTone(userResponse);
        String expectedTone = determineExpectedTone(email);
        
        if (!currentTone.equals(expectedTone)) {
            String suggestion = generateToneAdjustment(currentTone, expectedTone);
            ConfidenceLevel confidence = calculateToneConfidence(currentTone, expectedTone);
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("currentTone", currentTone);
            metadata.put("expectedTone", expectedTone);
            
            suggestions.add(new AISuggestion(
                "tone_adjustment",
                SuggestionType.TONE_ADJUSTMENT,
                "Tone Adjustment Recommended",
                suggestion,
                confidence,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate priority detection suggestions
     */
    private List<AISuggestion> generatePrioritySuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        // AI priority detection
        boolean aiDetectedUrgent = detectUrgency(email);
        boolean markedUrgent = email.isUrgent();
        
        if (aiDetectedUrgent != markedUrgent) {
            String suggestion = aiDetectedUrgent ? 
                "This email appears to be urgent based on content analysis." :
                "This email may not require urgent attention.";
            
            ConfidenceLevel confidence = aiDetectedUrgent ? ConfidenceLevel.HIGH : ConfidenceLevel.MEDIUM;
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("aiDetectedUrgent", aiDetectedUrgent);
            metadata.put("markedUrgent", markedUrgent);
            
            suggestions.add(new AISuggestion(
                "priority_detection",
                SuggestionType.PRIORITY_DETECTION,
                "Priority Detection",
                suggestion,
                confidence,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate category suggestions
     */
    private List<AISuggestion> generateCategorySuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        String suggestedCategory = categorizeEmail(email);
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("suggestedCategory", suggestedCategory);
        metadata.put("confidence", 0.8);
        
        suggestions.add(new AISuggestion(
            "category_suggestion",
            SuggestionType.CATEGORY_SUGGESTION,
            "Suggested Category: " + suggestedCategory,
            "Based on content analysis, this email should be categorized as: " + suggestedCategory,
            ConfidenceLevel.HIGH,
            metadata
        ));
        
        return suggestions;
    }
    
    /**
     * Generate action item suggestions
     */
    private List<AISuggestion> generateActionItemSuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        List<String> actionItems = extractActionItems(email);
        
        if (!actionItems.isEmpty()) {
            StringBuilder content = new StringBuilder("Action items detected:\n");
            for (int i = 0; i < actionItems.size(); i++) {
                content.append((i + 1)).append(". ").append(actionItems.get(i)).append("\n");
            }
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("actionItems", actionItems);
            metadata.put("count", actionItems.size());
            
            suggestions.add(new AISuggestion(
                "action_items",
                SuggestionType.ACTION_ITEMS,
                "Action Items Detected (" + actionItems.size() + ")",
                content.toString(),
                ConfidenceLevel.MEDIUM,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate quick reply suggestions
     */
    private List<AISuggestion> generateQuickReplySuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        String[] quickReplies = {
            "Acknowledged. I'll review and respond shortly.",
            "Thank you for the information.",
            "I understand and will take appropriate action.",
            "Received. I'll get back to you with details.",
            "Noted. I'll prioritize this accordingly."
        };
        
        for (int i = 0; i < Math.min(3, quickReplies.length); i++) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("quickReplyIndex", i);
            
            suggestions.add(new AISuggestion(
                "quick_reply_" + i,
                SuggestionType.QUICK_REPLY,
                "Quick Reply Option " + (i + 1),
                quickReplies[i],
                ConfidenceLevel.MEDIUM,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate follow-up suggestions
     */
    private List<AISuggestion> generateFollowUpSuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        if (shouldFollowUp(email)) {
            String followUpTime = calculateFollowUpTime(email);
            
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("followUpTime", followUpTime);
            
            suggestions.add(new AISuggestion(
                "follow_up_reminder",
                SuggestionType.FOLLOW_UP_REMINDER,
                "Follow-up Recommended",
                "Consider following up on this email " + followUpTime,
                ConfidenceLevel.MEDIUM,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate attachment suggestions
     */
    private List<AISuggestion> generateAttachmentSuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        Map<String, Object> metadata = new HashMap<>();
        metadata.put("hasAttachment", email.hasAttachment());
        metadata.put("attachmentType", email.getAttachmentType());
        
        String suggestion = email.hasAttachment() ?
            "This email contains an attachment. Remember to scan it for security before opening." :
            "No attachment detected. Consider if any documents should be attached to your response.";
        
        suggestions.add(new AISuggestion(
            "attachment_guidance",
            SuggestionType.ATTACHMENT_GUIDANCE,
            "Attachment Guidance",
            suggestion,
            ConfidenceLevel.HIGH,
            metadata
        ));
        
        return suggestions;
    }
    
    /**
     * Generate time management suggestions
     */
    private List<AISuggestion> generateTimeManagementSuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        // Check if this is a good time for complex emails
        boolean isComplexEmail = isComplexEmail(email);
        boolean isProductiveTime = isProductiveTime();
        
        if (isComplexEmail && !isProductiveTime) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("complexity", "high");
            metadata.put("productivity", "low");
            
            suggestions.add(new AISuggestion(
                "time_management",
                SuggestionType.TIME_MANAGEMENT,
                "Time Management Suggestion",
                "This appears to be a complex email. Consider addressing it during your peak productivity hours for better results.",
                ConfidenceLevel.MEDIUM,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Generate relationship suggestions
     */
    private List<AISuggestion> generateRelationshipSuggestions(Email email) {
        List<AISuggestion> suggestions = new ArrayList<>();
        
        String sender = email.getSender();
        String relationshipInsight = analyzeRelationship(sender);
        
        if (relationshipInsight != null) {
            Map<String, Object> metadata = new HashMap<>();
            metadata.put("sender", sender);
            metadata.put("relationshipType", relationshipInsight);
            
            suggestions.add(new AISuggestion(
                "relationship_insight",
                SuggestionType.RELATIONSHIP_INSIGHT,
                "Relationship Insight",
                relationshipInsight,
                ConfidenceLevel.MEDIUM,
                metadata
            ));
        }
        
        return suggestions;
    }
    
    /**
     * Provide feedback on AI suggestion
     */
    public void provideFeedback(String suggestionId, boolean helpful) {
        suggestionFeedback.put(suggestionId, helpful ? 1 : 0);
        
        // Update type accuracy based on feedback
        AISuggestion suggestion = findSuggestionById(suggestionId);
        if (suggestion != null) {
            double currentAccuracy = typeAccuracy.getOrDefault(suggestion.getType(), 0.5);
            double newAccuracy = helpful ? 
                Math.min(1.0, currentAccuracy + 0.1) : 
                Math.max(0.0, currentAccuracy - 0.05);
            typeAccuracy.put(suggestion.getType(), newAccuracy);
        }
    }
    
    /**
     * Learn from user behavior
     */
    public void learnFromBehavior(String action, String context) {
        // Update behavior patterns based on user actions
        // This would be more sophisticated in a real implementation
    }
    
    /**
     * Helper methods
     */
    private String analyzeTone(String text) {
        String lowerText = text.toLowerCase();
        
        if (lowerText.contains("urgent") || lowerText.contains("immediately")) {
            return "urgent";
        } else if (lowerText.contains("dear") || lowerText.contains("sincerely")) {
            return "formal";
        } else if (lowerText.contains("hi") || lowerText.contains("hey")) {
            return "casual";
        } else {
            return "professional";
        }
    }
    
    private String determineExpectedTone(Email email) {
        if (email.isUrgent()) return "urgent";
        if (email.getSubject().toLowerCase().contains("formal")) return "formal";
        return "professional";
    }
    
    private String generateToneAdjustment(String current, String expected) {
        return "Consider adjusting your tone from " + current + " to " + expected + 
               " for better communication effectiveness.";
    }
    
    private ConfidenceLevel calculateToneConfidence(String current, String expected) {
        return current.equals(expected) ? ConfidenceLevel.LOW : ConfidenceLevel.HIGH;
    }
    
    private boolean detectUrgency(Email email) {
        String content = (email.getSubject() + " " + email.getContent()).toLowerCase();
        return content.contains("urgent") || content.contains("asap") || 
               content.contains("immediately") || content.contains("emergency");
    }
    
    private String categorizeEmail(Email email) {
        String content = (email.getSubject() + " " + email.getContent()).toLowerCase();
        
        if (content.contains("meeting") || content.contains("schedule")) return "Meetings";
        if (content.contains("project") || content.contains("task")) return "Projects";
        if (content.contains("invoice") || content.contains("payment")) return "Financial";
        if (content.contains("hr") || content.contains("human resources")) return "HR";
        return "General";
    }
    
    private List<String> extractActionItems(Email email) {
        List<String> actionItems = new ArrayList<>();
        String content = email.getContent().toLowerCase();
        
        if (content.contains("please review")) {
            actionItems.add("Review document/request");
        }
        if (content.contains("respond by")) {
            actionItems.add("Respond by deadline");
        }
        if (content.contains("call")) {
            actionItems.add("Make phone call");
        }
        if (content.contains("meeting")) {
            actionItems.add("Schedule/attend meeting");
        }
        
        return actionItems;
    }
    
    private boolean shouldFollowUp(Email email) {
        String content = email.getContent().toLowerCase();
        return content.contains("let me know") || content.contains("keep me updated") ||
               content.contains("follow up");
    }
    
    private String calculateFollowUpTime(Email email) {
        if (email.isUrgent()) return "within 2 hours";
        return "within 24 hours";
    }
    
    private boolean isComplexEmail(Email email) {
        return email.getContent().length() > 500 || email.hasAttachment() || 
               email.getSubject().toLowerCase().contains("complex");
    }
    
    private boolean isProductiveTime() {
        // Simplified - would check actual time
        return true;
    }
    
    private String analyzeRelationship(String sender) {
        if (sender.contains("boss") || sender.contains("manager")) {
            return "This is from your manager - maintain professional tone and prompt response.";
        } else if (sender.contains("client")) {
            return "This is from a client - prioritize and be extra courteous.";
        } else if (sender.contains("hr")) {
            return "This is from HR - follow company protocols and be thorough.";
        }
        return null;
    }
    
    private AISuggestion findSuggestionById(String suggestionId) {
        for (AISuggestion suggestion : suggestionHistory) {
            if (suggestion.getId().equals(suggestionId)) {
                return suggestion;
            }
        }
        return null;
    }
    
    /**
     * Get AI statistics
     */
    public AIStats getAIStats() {
        return new AIStats(
            suggestionHistory.size(),
            suggestionFeedback.size(),
            typeAccuracy,
            behaviorPatterns.size()
        );
    }
    
    // Inner classes
    
    /**
     * Response template
     */
    private static class ResponseTemplate {
        private final String id;
        private final String name;
        private final String content;
        private final String tone;
        private final String category;
        
        public ResponseTemplate(String id, String name, String content, String tone, String category) {
            this.id = id;
            this.name = name;
            this.content = content;
            this.tone = tone;
            this.category = category;
        }
        
        // Getters
        public String getId() { return id; }
        public String getName() { return name; }
        public String getContent() { return content; }
        public String getTone() { return tone; }
        public String getCategory() { return category; }
    }
    
    /**
     * User behavior pattern
     */
    private static class UserBehaviorPattern {
        private final String id;
        private final String description;
        private final double confidence;
        
        public UserBehaviorPattern(String id, String description, double confidence) {
            this.id = id;
            this.description = description;
            this.confidence = confidence;
        }
        
        // Getters
        public String getId() { return id; }
        public String getDescription() { return description; }
        public double getConfidence() { return confidence; }
    }
    
    /**
     * AI statistics
     */
    public static class AIStats {
        private final int totalSuggestions;
        private final int feedbackCount;
        private final Map<SuggestionType, Double> typeAccuracy;
        private final int behaviorPatterns;
        
        public AIStats(int totalSuggestions, int feedbackCount, 
                       Map<SuggestionType, Double> typeAccuracy, int behaviorPatterns) {
            this.totalSuggestions = totalSuggestions;
            this.feedbackCount = feedbackCount;
            this.typeAccuracy = typeAccuracy;
            this.behaviorPatterns = behaviorPatterns;
        }
        
        // Getters
        public int getTotalSuggestions() { return totalSuggestions; }
        public int getFeedbackCount() { return feedbackCount; }
        public Map<SuggestionType, Double> getTypeAccuracy() { return typeAccuracy; }
        public int getBehaviorPatterns() { return behaviorPatterns; }
    }
}
