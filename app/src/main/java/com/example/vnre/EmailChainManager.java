package com.example.vnre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Manages email chain mechanics including:
 * - Follow-up emails and responses
 * - Decision trees based on player choices
 * - Multi-step conversations
 * - Story progression through email threads
 */
public class EmailChainManager {
    
    private Map<String, EmailChain> activeChains = new HashMap<>();
    private Map<String, List<Email>> completedChains = new HashMap<>();
    private Random random = new Random();
    
    // Chain templates for different scenarios
    private Map<String, EmailChainTemplate> chainTemplates = new HashMap<>();
    
    public EmailChainManager() {
        initializeChainTemplates();
    }
    
    /**
     * Process player response and determine next email in chain
     */
    public void processResponse(Email currentEmail, String playerResponse) {
        String chainId = currentEmail.getChainId();
        
        if (chainId == null || chainId.isEmpty()) {
            // Start new chain
            startNewChain(currentEmail, playerResponse);
        } else {
            // Continue existing chain
            continueChain(chainId, currentEmail, playerResponse);
        }
    }
    
    /**
     * Get next email in the chain based on player response
     */
    public Email getNextEmail(Email currentEmail) {
        String chainId = currentEmail.getChainId();
        
        if (chainId == null || chainId.isEmpty()) {
            return null;
        }
        
        EmailChain chain = activeChains.get(chainId);
        if (chain == null) {
            return null;
        }
        
        return chain.getNextEmail();
    }
    
    /**
     * Check if email has follow-up responses
     */
    public boolean hasFollowUp(Email email) {
        String chainId = email.getChainId();
        if (chainId == null || chainId.isEmpty()) {
            return false;
        }
        
        EmailChain chain = activeChains.get(chainId);
        return chain != null && chain.hasMoreEmails();
    }
    
    /**
     * Start a new email chain
     */
    private void startNewChain(Email initialEmail, String playerResponse) {
        String chainId = generateChainId();
        EmailChainTemplate template = selectTemplate(initialEmail);
        
        EmailChain chain = new EmailChain(chainId, template, initialEmail, playerResponse);
        activeChains.put(chainId, chain);
        
        // Update the initial email with chain ID
        initialEmail.setChainId(chainId);
        
        // Generate next email in chain
        chain.generateNextEmail(playerResponse);
    }
    
    /**
     * Continue an existing email chain
     */
    private void continueChain(String chainId, Email currentEmail, String playerResponse) {
        EmailChain chain = activeChains.get(chainId);
        if (chain != null) {
            chain.processResponse(currentEmail, playerResponse);
            
            if (chain.isComplete()) {
                completeChain(chainId);
            } else {
                chain.generateNextEmail(playerResponse);
            }
        }
    }
    
    /**
     * Complete an email chain
     */
    private void completeChain(String chainId) {
        EmailChain chain = activeChains.remove(chainId);
        if (chain != null) {
            completedChains.put(chainId, chain.getAllEmails());
            
            // Apply chain completion rewards
            applyChainRewards(chain);
        }
    }
    
    /**
     * Apply rewards for completing email chains
     */
    private void applyChainRewards(EmailChain chain) {
        // This would integrate with the main game system
        // For now, we'll just log the completion
        System.out.println("Email chain completed: " + chain.getChainId());
        System.out.println("Chain type: " + chain.getTemplate().getType());
        System.out.println("Player score: " + chain.getPlayerScore());
    }
    
    /**
     * Select appropriate template for email
     */
    private EmailChainTemplate selectTemplate(Email email) {
        if (email.isUrgent()) {
            return chainTemplates.get("urgent_issue");
        } else if (email.isPhishing()) {
            return chainTemplates.get("security_incident");
        } else if (email.hasAttachment()) {
            return chainTemplates.get("document_review");
        } else if (email.getSubject().toLowerCase().contains("complaint")) {
            return chainTemplates.get("customer_complaint");
        } else if (email.getSubject().toLowerCase().contains("praise")) {
            return chainTemplates.get("positive_feedback");
        } else {
            return chainTemplates.get("standard_communication");
        }
    }
    
    /**
     * Generate unique chain ID
     */
    private String generateChainId() {
        return "chain_" + System.currentTimeMillis() + "_" + random.nextInt(1000);
    }
    
    /**
     * Initialize email chain templates
     */
    private void initializeChainTemplates() {
        // Urgent issue chain
        EmailChainTemplate urgentIssue = new EmailChainTemplate("urgent_issue", 3, 5);
        urgentIssue.addStep(new ChainStep(
            "initial_urgent",
            "URGENT: Critical System Failure",
            "We need immediate assistance with a critical system failure. The main server is down.",
            "tech_support@company.com",
            EmailTone.URGENT
        ));
        urgentIssue.addStep(new ChainStep(
            "followup_details",
            "RE: URGENT: Critical System Failure",
            "Thank you for your response. We need more details about the issue. What specific error messages are you seeing?",
            "tech_support@company.com",
            EmailTone.PROFESSIONAL
        ));
        urgentIssue.addStep(new ChainStep(
            "resolution",
            "RE: URGENT: Critical System Failure - RESOLVED",
            "Thank you for your assistance. The issue has been resolved. Please confirm everything is working on your end.",
            "tech_support@company.com",
            EmailTone.PROFESSIONAL
        ));
        chainTemplates.put("urgent_issue", urgentIssue);
        
        // Security incident chain
        EmailChainTemplate securityIncident = new EmailChainTemplate("security_incident", 2, 4);
        securityIncident.addStep(new ChainStep(
            "phishing_alert",
            "Suspicious Email Detected",
            "We've detected a suspicious email that appears to be a phishing attempt. Please review and advise.",
            "security@company.com",
            EmailTone.CAUTIOUS
        ));
        securityIncident.addStep(new ChainStep(
            "investigation",
            "RE: Suspicious Email Detected",
            "Thank you for the alert. Our security team is investigating. Please forward any similar emails you receive.",
            "security@company.com",
            EmailTone.PROFESSIONAL
        ));
        chainTemplates.put("security_incident", securityIncident);
        
        // Document review chain
        EmailChainTemplate documentReview = new EmailChainTemplate("document_review", 2, 3);
        documentReview.addStep(new ChainStep(
            "review_request",
            "Document Review Required",
            "Please review the attached document and provide your feedback by end of day.",
            "manager@company.com",
            EmailTone.PROFESSIONAL
        ));
        documentReview.addStep(new ChainStep(
            "followup_review",
            "RE: Document Review Required",
            "Thank you for your review. We've incorporated your feedback. Please review the revised version.",
            "manager@company.com",
            EmailTone.PROFESSIONAL
        ));
        chainTemplates.put("document_review", documentReview);
        
        // Customer complaint chain
        EmailChainTemplate customerComplaint = new EmailChainTemplate("customer_complaint", 3, 4);
        customerComplaint.addStep(new ChainStep(
            "complaint_initial",
            "Customer Complaint - Case #12345",
            "We received a customer complaint about poor service. Please investigate and respond within 24 hours.",
            "customer_service@company.com",
            EmailTone.EMPATHETIC
        ));
        customerComplaint.addStep(new ChainStep(
            "complaint_followup",
            "RE: Customer Complaint - Case #12345",
            "Thank you for your response. The customer is still not satisfied. Please propose a solution.",
            "customer_service@company.com",
            EmailTone.EMPATHETIC
        ));
        customerComplaint.addStep(new ChainStep(
            "complaint_resolution",
            "RE: Customer Complaint - Case #12345 - RESOLVED",
            "Thank you for handling this professionally. The customer has accepted your solution.",
            "customer_service@company.com",
            EmailTone.CELEBRATORY
        ));
        chainTemplates.put("customer_complaint", customerComplaint);
        
        // Positive feedback chain
        EmailChainTemplate positiveFeedback = new EmailChainTemplate("positive_feedback", 2, 3);
        positiveFeedback.addStep(new ChainStep(
            "feedback_initial",
            "Excellent Work Recognition",
            "Your recent work has been outstanding! The client specifically mentioned your attention to detail.",
            "hr@company.com",
            EmailTone.CELEBRATORY
        ));
        positiveFeedback.addStep(new ChainStep(
            "reward_notification",
            "RE: Excellent Work Recognition - Bonus Approved",
            "Congratulations! Based on your excellent performance, you've been approved for a performance bonus.",
            "hr@company.com",
            EmailTone.CELEBRATORY
        ));
        chainTemplates.put("positive_feedback", positiveFeedback);
        
        // Standard communication chain
        EmailChainTemplate standardCommunication = new EmailChainTemplate("standard_communication", 1, 2);
        standardCommunication.addStep(new ChainStep(
            "standard_initial",
            "General Inquiry",
            "We have a general inquiry regarding our services. Please provide information.",
            "info@company.com",
            EmailTone.PROFESSIONAL
        ));
        chainTemplates.put("standard_communication", standardCommunication);
    }
    
    /**
     * Get all completed chains
     */
    public Map<String, List<Email>> getCompletedChains() {
        return completedChains;
    }
    
    /**
     * Get active chains count
     */
    public int getActiveChainsCount() {
        return activeChains.size();
    }
    
    /**
     * Get completed chains count
     */
    public int getCompletedChainsCount() {
        return completedChains.size();
    }
    
    // Inner classes
    
    /**
     * Represents a complete email chain
     */
    private class EmailChain {
        private String chainId;
        private EmailChainTemplate template;
        private List<Email> emails = new ArrayList<>();
        private List<String> playerResponses = new ArrayList<>();
        private int currentStep = 0;
        private int playerScore = 0;
        private boolean isComplete = false;
        
        public EmailChain(String chainId, EmailChainTemplate template, Email initialEmail, String playerResponse) {
            this.chainId = chainId;
            this.template = template;
            this.emails.add(initialEmail);
            this.playerResponses.add(playerResponse);
        }
        
        public void processResponse(Email currentEmail, String playerResponse) {
            playerResponses.add(playerResponse);
            
            // Calculate score based on response quality
            int responseScore = calculateResponseScore(currentEmail, playerResponse);
            playerScore += responseScore;
            
            currentStep++;
            
            if (currentStep >= template.getMaxSteps()) {
                isComplete = true;
            }
        }
        
        public void generateNextEmail(String playerResponse) {
            if (hasMoreEmails()) {
                ChainStep nextStep = template.getStep(currentStep);
                Email nextEmail = createEmailFromStep(nextStep, playerResponse);
                emails.add(nextEmail);
            }
        }
        
        private Email createEmailFromStep(ChainStep step, String playerResponse) {
            Email email = new Email();
            email.setSubject(step.getSubject());
            email.setSender(step.getSender());
            email.setContent(generateDynamicContent(step.getContent(), playerResponse));
            email.setChainId(chainId);
            email.setTone(step.getTone());
            
            // Set additional properties based on content
            if (step.getContent().toLowerCase().contains("urgent")) {
                email.setUrgent(true);
            }
            if (step.getContent().toLowerCase().contains("attachment")) {
                email.setHasAttachment(true);
                email.setAttachmentType(Email.AttachmentType.DOCUMENT);
            }
            
            return email;
        }
        
        private String generateDynamicContent(String templateContent, String playerResponse) {
            // Generate dynamic content based on player response
            String content = templateContent;
            
            // Add references to player's response
            if (playerResponse.toLowerCase().contains("immediately") || playerResponse.toLowerCase().contains("asap")) {
                content += "\n\nWe appreciate your prompt attention to this matter.";
            }
            
            if (playerResponse.toLowerCase().contains("sorry") || playerResponse.toLowerCase().contains("apologize")) {
                content += "\n\nWe understand your concerns and appreciate your professionalism.";
            }
            
            return content;
        }
        
        private int calculateResponseScore(Email email, String response) {
            int score = 0;
            
            // Tone matching
            if (email.getTone() != null) {
                EmailTone expectedTone = EmailTone.valueOf(email.getTone().toString());
                EmailTone actualTone = analyzeTone(response);
                if (expectedTone == actualTone) {
                    score += 50;
                } else {
                    score += 25;
                }
            }
            
            // Response length (appropriate length gets bonus)
            int wordCount = response.split("\\s+").length;
            if (wordCount >= 10 && wordCount <= 50) {
                score += 25;
            } else if (wordCount >= 5 && wordCount <= 75) {
                score += 15;
            }
            
            // Keywords
            if (response.toLowerCase().contains("thank")) score += 10;
            if (response.toLowerCase().contains("please")) score += 10;
            if (response.toLowerCase().contains("will")) score += 5;
            
            return Math.min(score, 100);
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
        
        // Getters
        public String getChainId() { return chainId; }
        public EmailChainTemplate getTemplate() { return template; }
        public List<Email> getAllEmails() { return emails; }
        public List<String> getPlayerResponses() { return playerResponses; }
        public int getPlayerScore() { return playerScore; }
        public boolean isComplete() { return isComplete; }
        public boolean hasMoreEmails() { return currentStep < template.getSteps().size(); }
        public Email getNextEmail() { return hasMoreEmails() ? emails.get(currentStep) : null; }
    }
    
    /**
     * Template for email chains
     */
    private class EmailChainTemplate {
        private String type;
        private int minSteps;
        private int maxSteps;
        private List<ChainStep> steps = new ArrayList<>();
        
        public EmailChainTemplate(String type, int minSteps, int maxSteps) {
            this.type = type;
            this.minSteps = minSteps;
            this.maxSteps = maxSteps;
        }
        
        public void addStep(ChainStep step) {
            steps.add(step);
        }
        
        // Getters
        public String getType() { return type; }
        public int getMinSteps() { return minSteps; }
        public int getMaxSteps() { return maxSteps; }
        public List<ChainStep> getSteps() { return steps; }
        public ChainStep getStep(int index) { return index < steps.size() ? steps.get(index) : null; }
    }
    
    /**
     * Individual step in email chain
     */
    private class ChainStep {
        private String stepId;
        private String subject;
        private String content;
        private String sender;
        private EmailTone tone;
        
        public ChainStep(String stepId, String subject, String content, String sender, EmailTone tone) {
            this.stepId = stepId;
            this.subject = subject;
            this.content = content;
            this.sender = sender;
            this.tone = tone;
        }
        
        // Getters
        public String getStepId() { return stepId; }
        public String getSubject() { return subject; }
        public String getContent() { return content; }
        public String getSender() { return sender; }
        public EmailTone getTone() { return tone; }
    }
    
    // Enum for email tones
    public enum EmailTone {
        PROFESSIONAL, URGENT, CAUTIOUS, EMPATHETIC, CELEBRATORY
    }
}
