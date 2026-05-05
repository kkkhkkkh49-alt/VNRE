package com.example.vnre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Email routing and forwarding gameplay mechanics including:
 * - Department assignment challenges
 * - Priority sorting
 * - Escalation handling
 * - CC/BCC management
 * - Routing accuracy scoring
 */
public class EmailRouter {
    
    // Department definitions
    public enum Department {
        TECH_SUPPORT("Technical Support", "tech@company.com", "#0066cc"),
        HR("Human Resources", "hr@company.com", "#ff6600"),
        ACCOUNTING("Accounting", "finance@company.com", "#00aa00"),
        SALES("Sales", "sales@company.com", "#cc00cc"),
        MARKETING("Marketing", "marketing@company.com", "#ff0066"),
        LEGAL("Legal", "legal@company.com", "#666666"),
        MANAGEMENT("Management", "manager@company.com", "#aa0000"),
        CUSTOMER_SERVICE("Customer Service", "support@company.com", "#00aaff"),
        SECURITY("Security", "security@company.com", "#ff0000"),
        GENERAL("General", "info@company.com", "#888888");
        
        private final String name;
        private final String email;
        private final String color;
        
        Department(String name, String email, String color) {
            this.name = name;
            this.email = email;
            this.color = color;
        }
        
        public String getName() { return name; }
        public String getEmail() { return email; }
        public String getColor() { return color; }
    }
    
    // Priority levels
    public enum Priority {
        LOW(1, "#00aa00"),
        MEDIUM(2, "#ffaa00"),
        HIGH(3, "#ff6600"),
        URGENT(4, "#ff0000"),
        CRITICAL(5, "#aa0000");
        
        private final int level;
        private final String color;
        
        Priority(int level, String color) {
            this.level = level;
            this.color = color;
        }
        
        public int getLevel() { return level; }
        public String getColor() { return color; }
    }
    
    // Routing challenges
    private List<RoutingChallenge> activeChallenges = new ArrayList<>();
    private Map<String, Integer> routingScores = new HashMap<>();
    private int totalRoutedEmails = 0;
    private int correctRoutes = 0;
    private Random random = new Random();
    
    // Department expertise levels
    private Map<Department, Double> departmentExpertise = new HashMap<>();
    
    public EmailRouter() {
        initializeDepartmentExpertise();
        initializeRoutingChallenges();
    }
    
    /**
     * Initialize department expertise levels (player's knowledge of each department)
     */
    private void initializeDepartmentExpertise() {
        departmentExpertise.put(Department.TECH_SUPPORT, 0.8);
        departmentExpertise.put(Department.HR, 0.6);
        departmentExpertise.put(Department.ACCOUNTING, 0.5);
        departmentExpertise.put(Department.SALES, 0.7);
        departmentExpertise.put(Department.MARKETING, 0.6);
        departmentExpertise.put(Department.LEGAL, 0.4);
        departmentExpertise.put(Department.MANAGEMENT, 0.7);
        departmentExpertise.put(Department.CUSTOMER_SERVICE, 0.8);
        departmentExpertise.put(Department.SECURITY, 0.6);
        departmentExpertise.put(Department.GENERAL, 0.9);
    }
    
    /**
     * Initialize routing challenges
     */
    private void initializeRoutingChallenges() {
        // Technical issues challenge
        activeChallenges.add(new RoutingChallenge(
            "tech_support_challenge",
            "Route technical support emails",
            Department.TECH_SUPPORT,
            5,
            100
        ));
        
        // HR matters challenge
        activeChallenges.add(new RoutingChallenge(
            "hr_challenge",
            "Route HR-related emails",
            Department.HR,
            3,
            75
        ));
        
        // Security alerts challenge
        activeChallenges.add(new RoutingChallenge(
            "security_challenge",
            "Route security-related emails",
            Department.SECURITY,
            2,
            150
        ));
        
        // Customer service challenge
        activeChallenges.add(new RoutingChallenge(
            "customer_service_challenge",
            "Route customer service emails",
            Department.CUSTOMER_SERVICE,
            4,
            80
        ));
    }
    
    /**
     * Determine the correct department for an email
     */
    public Department determineCorrectDepartment(Email email) {
        String subject = email.getSubject().toLowerCase();
        String content = email.getContent().toLowerCase();
        String sender = email.getSender().toLowerCase();
        
        // Technical support keywords
        if (containsAny(subject + " " + content, 
            "error", "bug", "crash", "technical", "system", "server", "password", "login", "software", "hardware")) {
            return Department.TECH_SUPPORT;
        }
        
        // Security keywords
        if (containsAny(subject + " " + content,
            "security", "phishing", "suspicious", "hack", "breach", "malware", "virus", "threat")) {
            return Department.SECURITY;
        }
        
        // HR keywords
        if (containsAny(subject + " " + content,
            "hr", "human resources", "hire", "fire", "employee", "vacation", "leave", "salary", "benefits", "complaint")) {
            return Department.HR;
        }
        
        // Accounting keywords
        if (containsAny(subject + " " + content,
            "accounting", "finance", "invoice", "payment", "billing", "budget", "expense", "tax", "payroll")) {
            return Department.ACCOUNTING;
        }
        
        // Sales keywords
        if (containsAny(subject + " " + content,
            "sales", "purchase", "order", "quote", "proposal", "contract", "deal", "customer", "client")) {
            return Department.SALES;
        }
        
        // Marketing keywords
        if (containsAny(subject + " " + content,
            "marketing", "advertising", "campaign", "promotion", "social media", "brand", "website", "seo")) {
            return Department.MARKETING;
        }
        
        // Legal keywords
        if (containsAny(subject + " " + content,
            "legal", "lawyer", "contract", "agreement", "lawsuit", "compliance", "regulation", "policy")) {
            return Department.LEGAL;
        }
        
        // Customer service keywords
        if (containsAny(subject + " " + content,
            "customer", "support", "help", "service", "complaint", "feedback", "satisfaction", "ticket")) {
            return Department.CUSTOMER_SERVICE;
        }
        
        // Management keywords
        if (containsAny(subject + " " + content,
            "management", "manager", "director", "executive", "board", "meeting", "report", "strategy")) {
            return Department.MANAGEMENT;
        }
        
        // Default to general
        return Department.GENERAL;
    }
    
    /**
     * Determine priority level for an email
     */
    public Priority determinePriority(Email email) {
        String subject = email.getSubject().toLowerCase();
        String content = email.getContent().toLowerCase();
        
        // Critical keywords
        if (containsAny(subject + " " + content,
            "critical", "emergency", "down", "failure", "security breach", "legal action", "urgent")) {
            return Priority.CRITICAL;
        }
        
        // Urgent keywords
        if (containsAny(subject + " " + content,
            "urgent", "asap", "immediately", "important", "priority", "quickly")) {
            return Priority.URGENT;
        }
        
        // High priority keywords
        if (containsAny(subject + " " + content,
            "high priority", "soon", "prompt", "attention", "deadline")) {
            return Priority.HIGH;
        }
        
        // Medium priority keywords
        if (containsAny(subject + " " + content,
            "please", "review", "respond", "update", "information")) {
            return Priority.MEDIUM;
        }
        
        // Default to low priority
        return Priority.LOW;
    }
    
    /**
     * Route an email and calculate score
     */
    public RoutingResult routeEmail(Email email, Department selectedDepartment, 
                                 List<Department> ccDepartments, List<Department> bccDepartments) {
        totalRoutedEmails++;
        
        // Determine correct department
        Department correctDepartment = determineCorrectDepartment(email);
        
        // Determine correct priority
        Priority priority = determinePriority(email);
        
        // Calculate routing score
        int routingScore = calculateRoutingScore(email, selectedDepartment, correctDepartment, 
                                               ccDepartments, bccDepartments);
        
        // Update statistics
        if (selectedDepartment == correctDepartment) {
            correctRoutes++;
            updateDepartmentExpertise(selectedDepartment, 0.1);
        } else {
            updateDepartmentExpertise(selectedDepartment, -0.05);
        }
        
        // Check for challenge completion
        checkChallengeCompletion(selectedDepartment, routingScore);
        
        return new RoutingResult(correctDepartment, selectedDepartment, priority, routingScore, 
                               ccDepartments, bccDepartments);
    }
    
    /**
     * Calculate routing score based on department selection and CC/BCC choices
     */
    private int calculateRoutingScore(Email email, Department selected, Department correct, 
                                    List<Department> ccDepts, List<Department> bccDepts) {
        int score = 0;
        
        // Primary department routing (70% of score)
        if (selected == correct) {
            score += 70;
        } else {
            // Partial credit for related departments
            if (areDepartmentsRelated(selected, correct)) {
                score += 35;
            }
        }
        
        // CC/BCC scoring (30% of score)
        int ccScore = calculateCCScore(email, ccDepts, correct);
        int bccScore = calculateBCCScore(email, bccDepts, correct);
        score += (ccScore + bccScore) / 2;
        
        return Math.min(score, 100);
    }
    
    /**
     * Calculate CC score
     */
    private int calculateCCScore(Email email, List<Department> ccDepts, Department correct) {
        if (ccDepts.isEmpty()) return 15; // Neutral score for no CC
        
        int score = 0;
        boolean hasCorrectDept = ccDepts.contains(correct);
        
        if (hasCorrectDept) {
            score += 20;
        }
        
        // Check for appropriate CC departments
        for (Department dept : ccDepts) {
            if (shouldCCDepartment(email, dept, correct)) {
                score += 10;
            } else {
                score -= 5; // Penalty for inappropriate CC
            }
        }
        
        return Math.max(0, Math.min(score, 30));
    }
    
    /**
     * Calculate BCC score
     */
    private int calculateBCCScore(Email email, List<Department> bccDepts, Department correct) {
        if (bccDepts.isEmpty()) return 15; // Neutral score for no BCC
        
        int score = 0;
        
        // BCC is typically for privacy, so fewer is better
        if (bccDepts.size() <= 2) {
            score += 20;
        } else {
            score -= 10;
        }
        
        // Check for appropriate BCC departments
        for (Department dept : bccDepts) {
            if (shouldBCCDepartment(email, dept, correct)) {
                score += 10;
            } else {
                score -= 5;
            }
        }
        
        return Math.max(0, Math.min(score, 30));
    }
    
    /**
     * Check if department should be CC'd
     */
    private boolean shouldCCDepartment(Email email, Department dept, Department primary) {
        String content = email.getContent().toLowerCase();
        
        // Management should be CC'd for important matters
        if (dept == Department.MANAGEMENT && 
            (email.isUrgent() || content.contains("important") || content.contains("report"))) {
            return true;
        }
        
        // Security should be CC'd for suspicious emails
        if (dept == Department.SECURITY && email.isPhishing()) {
            return true;
        }
        
        // HR should be CC'd for employee-related matters
        if (dept == Department.HR && 
            (content.contains("employee") || content.contains("complaint") || content.contains("hr"))) {
            return true;
        }
        
        // Don't CC the same department as primary
        return dept != primary;
    }
    
    /**
     * Check if department should be BCC'd
     */
    private boolean shouldBCCDepartment(Email email, Department dept, Department primary) {
        String content = email.getContent().toLowerCase();
        
        // Legal should be BCC'd for sensitive matters
        if (dept == Department.LEGAL && 
            (content.contains("legal") || content.contains("confidential") || content.contains("sensitive"))) {
            return true;
        }
        
        // Security should be BCC'd for security incidents
        if (dept == Department.SECURITY && 
            (content.contains("security") || content.contains("breach") || content.contains("incident"))) {
            return true;
        }
        
        // Don't BCC the same department as primary
        return dept != primary;
    }
    
    /**
     * Check if two departments are related
     */
    private boolean areDepartmentsRelated(Department dept1, Department dept2) {
        // Define related department groups
        if ((dept1 == Department.TECH_SUPPORT && dept2 == Department.SECURITY) ||
            (dept1 == Department.SECURITY && dept2 == Department.TECH_SUPPORT)) {
            return true;
        }
        
        if ((dept1 == Department.HR && dept2 == Department.MANAGEMENT) ||
            (dept1 == Department.MANAGEMENT && dept2 == Department.HR)) {
            return true;
        }
        
        if ((dept1 == Department.SALES && dept2 == Department.MARKETING) ||
            (dept1 == Department.MARKETING && dept2 == Department.SALES)) {
            return true;
        }
        
        if ((dept1 == Department.ACCOUNTING && dept2 == Department.MANAGEMENT) ||
            (dept1 == Department.MANAGEMENT && dept2 == Department.ACCOUNTING)) {
            return true;
        }
        
        return false;
    }
    
    /**
     * Update department expertise
     */
    private void updateDepartmentExpertise(Department dept, double change) {
        double current = departmentExpertise.getOrDefault(dept, 0.5);
        double updated = Math.max(0.0, Math.min(1.0, current + change));
        departmentExpertise.put(dept, updated);
    }
    
    /**
     * Check challenge completion
     */
    private void checkChallengeCompletion(Department dept, int score) {
        for (RoutingChallenge challenge : activeChallenges) {
            if (challenge.getTargetDepartment() == dept) {
                challenge.incrementProgress(score);
                
                if (challenge.isComplete()) {
                    // Challenge completed - award bonus
                    awardChallengeBonus(challenge);
                }
            }
        }
    }
    
    /**
     * Award bonus for completing challenge
     */
    private void awardChallengeBonus(RoutingChallenge challenge) {
        // This would integrate with the main game system
        System.out.println("Challenge completed: " + challenge.getName());
        System.out.println("Bonus awarded: " + challenge.getBonusPoints());
    }
    
    /**
     * Get routing statistics
     */
    public RoutingStats getRoutingStats() {
        double accuracy = totalRoutedEmails > 0 ? (double) correctRoutes / totalRoutedEmails : 0.0;
        return new RoutingStats(totalRoutedEmails, correctRoutes, accuracy, departmentExpertise, activeChallenges);
    }
    
    /**
     * Get suggested departments for an email
     */
    public List<DepartmentSuggestion> getDepartmentSuggestions(Email email) {
        List<DepartmentSuggestion> suggestions = new ArrayList<>();
        Department correct = determineCorrectDepartment(email);
        
        // Always include the correct department
        suggestions.add(new DepartmentSuggestion(correct, 100, true));
        
        // Add related departments with lower confidence
        for (Department dept : Department.values()) {
            if (dept != correct && areDepartmentsRelated(dept, correct)) {
                double expertise = departmentExpertise.getOrDefault(dept, 0.5);
                suggestions.add(new DepartmentSuggestion(dept, (int) (expertise * 60), false));
            }
        }
        
        // Add one random department as a distractor
        List<Department> remainingDepts = new ArrayList<>();
        for (Department dept : Department.values()) {
            if (!suggestions.stream().anyMatch(s -> s.getDepartment() == dept)) {
                remainingDepts.add(dept);
            }
        }
        
        if (!remainingDepts.isEmpty()) {
            Department randomDept = remainingDepts.get(random.nextInt(remainingDepts.size()));
            suggestions.add(new DepartmentSuggestion(randomDept, 20, false));
        }
        
        return suggestions;
    }
    
    /**
     * Helper method to check if text contains any of the keywords
     */
    private boolean containsAny(String text, String... keywords) {
        for (String keyword : keywords) {
            if (text.contains(keyword)) {
                return true;
            }
        }
        return false;
    }
    
    // Inner classes
    
    /**
     * Result of email routing
     */
    public static class RoutingResult {
        private final Department correctDepartment;
        private final Department selectedDepartment;
        private final Priority priority;
        private final int score;
        private final List<Department> ccDepartments;
        private final List<Department> bccDepartments;
        
        public RoutingResult(Department correct, Department selected, Priority priority, int score,
                           List<Department> ccDepts, List<Department> bccDepts) {
            this.correctDepartment = correct;
            this.selectedDepartment = selected;
            this.priority = priority;
            this.score = score;
            this.ccDepartments = ccDepts;
            this.bccDepartments = bccDepts;
        }
        
        // Getters
        public Department getCorrectDepartment() { return correctDepartment; }
        public Department getSelectedDepartment() { return selectedDepartment; }
        public Priority getPriority() { return priority; }
        public int getScore() { return score; }
        public List<Department> getCcDepartments() { return ccDepartments; }
        public List<Department> getBccDepartments() { return bccDepartments; }
        public boolean isCorrect() { return correctDepartment == selectedDepartment; }
    }
    
    /**
     * Department suggestion with confidence
     */
    public static class DepartmentSuggestion {
        private final Department department;
        private final int confidence;
        private final boolean isCorrect;
        
        public DepartmentSuggestion(Department department, int confidence, boolean isCorrect) {
            this.department = department;
            this.confidence = confidence;
            this.isCorrect = isCorrect;
        }
        
        // Getters
        public Department getDepartment() { return department; }
        public int getConfidence() { return confidence; }
        public boolean isCorrect() { return isCorrect; }
    }
    
    /**
     * Routing statistics
     */
    public static class RoutingStats {
        private final int totalRouted;
        private final int correctRoutes;
        private final double accuracy;
        private final Map<Department, Double> departmentExpertise;
        private final List<RoutingChallenge> activeChallenges;
        
        public RoutingStats(int totalRouted, int correctRoutes, double accuracy,
                          Map<Department, Double> departmentExpertise,
                          List<RoutingChallenge> activeChallenges) {
            this.totalRouted = totalRouted;
            this.correctRoutes = correctRoutes;
            this.accuracy = accuracy;
            this.departmentExpertise = departmentExpertise;
            this.activeChallenges = activeChallenges;
        }
        
        // Getters
        public int getTotalRouted() { return totalRouted; }
        public int getCorrectRoutes() { return correctRoutes; }
        public double getAccuracy() { return accuracy; }
        public Map<Department, Double> getDepartmentExpertise() { return departmentExpertise; }
        public List<RoutingChallenge> getActiveChallenges() { return activeChallenges; }
    }
    
    /**
     * Routing challenge
     */
    private static class RoutingChallenge {
        private final String name;
        private final String description;
        private final Department targetDepartment;
        private final int requiredEmails;
        private final int bonusPoints;
        private int progress;
        private int completedEmails;
        
        public RoutingChallenge(String name, String description, Department targetDept,
                              int requiredEmails, int bonusPoints) {
            this.name = name;
            this.description = description;
            this.targetDepartment = targetDept;
            this.requiredEmails = requiredEmails;
            this.bonusPoints = bonusPoints;
            this.progress = 0;
            this.completedEmails = 0;
        }
        
        public void incrementProgress(int score) {
            progress += score;
            completedEmails++;
        }
        
        public boolean isComplete() {
            return completedEmails >= requiredEmails && progress >= (requiredEmails * 70);
        }
        
        // Getters
        public String getName() { return name; }
        public String getDescription() { return description; }
        public Department getTargetDepartment() { return targetDepartment; }
        public int getRequiredEmails() { return requiredEmails; }
        public int getBonusPoints() { return bonusPoints; }
        public int getProgress() { return progress; }
        public int getCompletedEmails() { return completedEmails; }
    }
}
