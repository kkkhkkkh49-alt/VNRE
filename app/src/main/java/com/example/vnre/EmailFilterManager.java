package com.example.vnre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * Email filtering, search, and organization features including:
 * - Priority filtering
 * - Spam filtering
 * - Search functionality
 * - Email categorization
 * - Smart filters
 * - Email sorting
 */
public class EmailFilterManager {
    
    // Filter types
    public enum FilterType {
        PRIORITY("Priority", "Filter by priority level"),
        SENDER("Sender", "Filter by sender"),
        DATE("Date", "Filter by date range"),
        SUBJECT("Subject", "Filter by subject keywords"),
        CONTENT("Content", "Filter by content keywords"),
        ATTACHMENT("Attachment", "Filter by attachment status"),
        STATUS("Status", "Filter by read/unread status"),
        CATEGORY("Category", "Filter by email category"),
        CUSTOM("Custom", "User-defined custom filters");
        
        private final String name;
        private final String description;
        
        FilterType(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Email categories
    public enum EmailCategory {
        URGENT("Urgent", "High priority emails requiring immediate attention"),
        WORK("Work", "Professional work-related emails"),
        PERSONAL("Personal", "Personal correspondence"),
        SPAM("Spam", "Unsolicited or junk emails"),
        NEWSLETTER("Newsletter", "Subscription emails and newsletters"),
        SYSTEM("System", "System notifications and alerts"),
        ARCHIVE("Archive", "Old emails for reference"),
        IMPORTANT("Important", "Marked as important emails"),
        FOLLOW_UP("Follow Up", "Emails requiring follow-up action"),
        DELETED("Deleted", "Emails marked for deletion");
        
        private final String name;
        private final String description;
        
        EmailCategory(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Search operators
    public enum SearchOperator {
        AND("AND", "All terms must be present"),
        OR("OR", "Any term can be present"),
        NOT("NOT", "Term must not be present"),
        EXACT("EXACT", "Exact phrase match"),
        REGEX("REGEX", "Regular expression pattern");
        
        private final String symbol;
        private final String description;
        
        SearchOperator(String symbol, String description) {
            this.symbol = symbol;
            this.description = description;
        }
        
        public String getSymbol() { return symbol; }
        public String getDescription() { return description; }
    }
    
    // Filter definitions
    private Map<String, EmailFilter> predefinedFilters = new HashMap<>();
    private Map<String, EmailFilter> customFilters = new HashMap<>();
    private List<EmailFilter> activeFilters = new ArrayList<>();
    
    // Search history
    private List<SearchQuery> searchHistory = new ArrayList<>();
    private List<String> recentSearches = new ArrayList<>();
    
    // Auto-categorization rules
    private Map<EmailCategory, List<CategorizationRule>> categorizationRules = new HashMap<>();
    
    // Smart filters
    private Map<String, SmartFilter> smartFilters = new HashMap<>();
    
    public EmailFilterManager() {
        initializePredefinedFilters();
        initializeCategorizationRules();
        initializeSmartFilters();
    }
    
    /**
     * Initialize predefined filters
     */
    private void initializePredefinedFilters() {
        // Priority filters
        predefinedFilters.put("urgent_only", new EmailFilter(
            "urgent_only", "Urgent Only", FilterType.PRIORITY,
            email -> email.isUrgent(),
            "Show only urgent emails"
        ));
        
        predefinedFilters.put("high_priority", new EmailFilter(
            "high_priority", "High Priority", FilterType.PRIORITY,
            email -> email.isUrgent() || email.getSubject().toLowerCase().contains("important"),
            "Show high priority emails"
        ));
        
        // Sender filters
        predefinedFilters.put("from_boss", new EmailFilter(
            "from_boss", "From Boss", FilterType.SENDER,
            email -> email.getSender().toLowerCase().contains("boss") || 
                     email.getSender().toLowerCase().contains("manager"),
            "Show emails from management"
        ));
        
        predefinedFilters.put("from_clients", new EmailFilter(
            "from_clients", "From Clients", FilterType.SENDER,
            email -> email.getSender().toLowerCase().contains("client") ||
                     email.getSender().toLowerCase().contains("customer"),
            "Show emails from clients"
        ));
        
        // Attachment filters
        predefinedFilters.put("with_attachments", new EmailFilter(
            "with_attachments", "With Attachments", FilterType.ATTACHMENT,
            email -> email.hasAttachment(),
            "Show emails with attachments"
        ));
        
        predefinedFilters.put("without_attachments", new EmailFilter(
            "without_attachments", "Without Attachments", FilterType.ATTACHMENT,
            email -> !email.hasAttachment(),
            "Show emails without attachments"
        ));
        
        // Status filters
        predefinedFilters.put("unread_only", new EmailFilter(
            "unread_only", "Unread Only", FilterType.STATUS,
            email -> !email.isRead(),
            "Show only unread emails"
        ));
        
        predefinedFilters.put("read_only", new EmailFilter(
            "read_only", "Read Only", FilterType.STATUS,
            email -> email.isRead(),
            "Show only read emails"
        ));
        
        // Content filters
        predefinedFilters.put("meetings", new EmailFilter(
            "meetings", "Meetings", FilterType.CONTENT,
            email -> email.getContent().toLowerCase().contains("meeting") ||
                     email.getSubject().toLowerCase().contains("meeting"),
            "Show meeting-related emails"
        ));
        
        predefinedFilters.put("deadlines", new EmailFilter(
            "deadlines", "Deadlines", FilterType.CONTENT,
            email -> email.getContent().toLowerCase().contains("deadline") ||
                     email.getSubject().toLowerCase().contains("deadline"),
            "Show deadline-related emails"
        ));
        
        // Spam filter
        predefinedFilters.put("spam_only", new EmailFilter(
            "spam_only", "Spam Only", FilterType.CATEGORY,
            email -> email.isSpam() || email.isPhishing(),
            "Show spam and phishing emails"
        ));
    }
    
    /**
     * Initialize categorization rules
     */
    private void initializeCategorizationRules() {
        // Urgent category rules
        categorizationRules.put(EmailCategory.URGENT, Arrays.asList(
            new CategorizationRule("urgent_keywords", "urgent|asap|immediately|critical|emergency", 
                                 Pattern.CASE_INSENSITIVE),
            new CategorizationRule("urgent_sender", "boss|manager|director", 
                                 Pattern.CASE_INSENSITIVE)
        ));
        
        // Work category rules
        categorizationRules.put(EmailCategory.WORK, Arrays.asList(
            new CategorizationRule("work_keywords", "project|report|meeting|deadline|task", 
                                 Pattern.CASE_INSENSITIVE),
            new CategorizationRule("work_domain", "@company\\.com", Pattern.CASE_INSENSITIVE)
        ));
        
        // Personal category rules
        categorizationRules.put(EmailCategory.PERSONAL, Arrays.asList(
            new CategorizationRule("personal_keywords", "family|friend|personal|weekend|vacation", 
                                 Pattern.CASE_INSENSITIVE),
            new CategorizationRule("personal_domain", "@gmail\\.com|@yahoo\\.com", 
                                 Pattern.CASE_INSENSITIVE)
        ));
        
        // Spam category rules
        categorizationRules.put(EmailCategory.SPAM, Arrays.asList(
            new CategorizationRule("spam_keywords", "lottery|winner|free money|click here|buy now", 
                                 Pattern.CASE_INSENSITIVE),
            new CategorizationRule("spam_sender", "noreply|marketing|promo", 
                                 Pattern.CASE_INSENSITIVE)
        ));
        
        // Newsletter category rules
        categorizationRules.put(EmailCategory.NEWSLETTER, Arrays.asList(
            new CategorizationRule("newsletter_keywords", "newsletter|unsubscribe|weekly|digest", 
                                 Pattern.CASE_INSENSITIVE),
            new CategorizationRule("newsletter_sender", "newsletter|news|update", 
                                 Pattern.CASE_INSENSITIVE)
        ));
    }
    
    /**
     * Initialize smart filters
     */
    private void initializeSmartFilters() {
        // Smart filter for today's emails
        smartFilters.put("today", new SmartFilter("today", "Today's Emails", 
            email -> isEmailFromToday(email)));
        
        // Smart filter for this week's emails
        smartFilters.put("this_week", new SmartFilter("this_week", "This Week's Emails", 
            email -> isEmailFromThisWeek(email)));
        
        // Smart filter for large attachments
        smartFilters.put("large_attachments", new SmartFilter("large_attachments", "Large Attachments", 
            email -> email.hasAttachment() && email.getAttachmentSize() > 1024 * 1024)); // > 1MB
        
        // Smart filter for long emails
        smartFilters.put("long_emails", new SmartFilter("long_emails", "Long Emails", 
            email -> email.getContent().length() > 1000));
        
        // Smart filter for emails requiring action
        smartFilters.put("action_required", new SmartFilter("action_required", "Action Required", 
            email -> requiresAction(email)));
    }
    
    /**
     * Apply filters to email list
     */
    public List<Email> applyFilters(List<Email> emails) {
        List<Email> filteredEmails = new ArrayList<>(emails);
        
        for (EmailFilter filter : activeFilters) {
            filteredEmails = filteredEmails.stream()
                .filter(filter.getPredicate())
                .collect(Collectors.toList());
        }
        
        return filteredEmails;
    }
    
    /**
     * Search emails
     */
    public List<Email> searchEmails(List<Email> emails, SearchQuery query) {
        List<Email> results = new ArrayList<>();
        
        for (Email email : emails) {
            if (matchesSearchQuery(email, query)) {
                results.add(email);
            }
        }
        
        // Add to search history
        searchHistory.add(query);
        if (!recentSearches.contains(query.getQueryString())) {
            recentSearches.add(query.getQueryString());
            if (recentSearches.size() > 10) {
                recentSearches.remove(0);
            }
        }
        
        return results;
    }
    
    /**
     * Check if email matches search query
     */
    private boolean matchesSearchQuery(Email email, SearchQuery query) {
        String searchText = (email.getSubject() + " " + email.getContent() + " " + email.getSender()).toLowerCase();
        String queryString = query.getQueryString().toLowerCase();
        
        switch (query.getOperator()) {
            case AND:
                String[] andTerms = queryString.split("\\s+");
                for (String term : andTerms) {
                    if (!searchText.contains(term)) {
                        return false;
                    }
                }
                return true;
                
            case OR:
                String[] orTerms = queryString.split("\\s+");
                for (String term : orTerms) {
                    if (searchText.contains(term)) {
                        return true;
                    }
                }
                return false;
                
            case NOT:
                return !searchText.contains(queryString);
                
            case EXACT:
                return searchText.contains(queryString);
                
            case REGEX:
                try {
                    Pattern pattern = Pattern.compile(queryString, Pattern.CASE_INSENSITIVE);
                    return pattern.matcher(searchText).find();
                } catch (Exception e) {
                    return false;
                }
                
            default:
                return searchText.contains(queryString);
        }
    }
    
    /**
     * Auto-categorize email
     */
    public EmailCategory categorizeEmail(Email email) {
        Map<EmailCategory, Integer> categoryScores = new HashMap<>();
        
        // Score each category based on rules
        for (Map.Entry<EmailCategory, List<CategorizationRule>> entry : categorizationRules.entrySet()) {
            EmailCategory category = entry.getKey();
            List<CategorizationRule> rules = entry.getValue();
            int score = 0;
            
            for (CategorizationRule rule : rules) {
                if (rule.matches(email)) {
                    score += rule.getWeight();
                }
            }
            
            if (score > 0) {
                categoryScores.put(category, score);
            }
        }
        
        // Return category with highest score
        if (categoryScores.isEmpty()) {
            return EmailCategory.WORK; // Default category
        }
        
        return categoryScores.entrySet().stream()
            .max(Map.Entry.comparingByValue())
            .map(Map.Entry::getKey)
            .orElse(EmailCategory.WORK);
    }
    
    /**
     * Sort emails
     */
    public List<Email> sortEmails(List<Email> emails, SortCriteria criteria, boolean ascending) {
        List<Email> sortedEmails = new ArrayList<>(emails);
        
        Comparator<Email> comparator = getComparator(criteria);
        
        if (!ascending) {
            comparator = comparator.reversed();
        }
        
        sortedEmails.sort(comparator);
        return sortedEmails;
    }
    
    /**
     * Get comparator for sorting
     */
    private Comparator<Email> getComparator(SortCriteria criteria) {
        switch (criteria) {
            case DATE:
                return Comparator.comparing(Email::getReceivedDate);
            case SENDER:
                return Comparator.comparing(Email::getSender);
            case SUBJECT:
                return Comparator.comparing(Email::getSubject);
            case PRIORITY:
                return Comparator.comparing(email -> email.isUrgent() ? 0 : 1);
            case SIZE:
                return Comparator.comparing(email -> email.getContent().length());
            case ATTACHMENTS:
                return Comparator.comparing(email -> email.hasAttachment() ? 0 : 1);
            default:
                return Comparator.comparing(Email::getReceivedDate);
        }
    }
    
    /**
     * Create custom filter
     */
    public EmailFilter createCustomFilter(String id, String name, FilterType type, 
                                        Predicate<Email> predicate, String description) {
        EmailFilter filter = new EmailFilter(id, name, type, predicate, description);
        customFilters.put(id, filter);
        return filter;
    }
    
    /**
     * Add filter to active filters
     */
    public void addActiveFilter(String filterId) {
        EmailFilter filter = getFilterById(filterId);
        if (filter != null) {
            activeFilters.add(filter);
        }
    }
    
    /**
     * Remove filter from active filters
     */
    public void removeActiveFilter(String filterId) {
        activeFilters.removeIf(filter -> filter.getId().equals(filterId));
    }
    
    /**
     * Clear all active filters
     */
    public void clearActiveFilters() {
        activeFilters.clear();
    }
    
    /**
     * Get filter by ID
     */
    private EmailFilter getFilterById(String filterId) {
        EmailFilter filter = predefinedFilters.get(filterId);
        if (filter == null) {
            filter = customFilters.get(filterId);
        }
        return filter;
    }
    
    /**
     * Get all available filters
     */
    public Map<String, EmailFilter> getAllFilters() {
        Map<String, EmailFilter> allFilters = new HashMap<>();
        allFilters.putAll(predefinedFilters);
        allFilters.putAll(customFilters);
        return allFilters;
    }
    
    /**
     * Get filter suggestions
     */
    public List<String> getFilterSuggestions() {
        List<String> suggestions = new ArrayList<>();
        
        // Add predefined filter suggestions
        suggestions.addAll(predefinedFilters.keySet());
        
        // Add smart filter suggestions
        suggestions.addAll(smartFilters.keySet());
        
        return suggestions;
    }
    
    /**
     * Get search suggestions
     */
    public List<String> getSearchSuggestions() {
        return new ArrayList<>(recentSearches);
    }
    
    /**
     * Helper methods
     */
    private boolean isEmailFromToday(Email email) {
        // Simplified - would use actual date comparison
        return true;
    }
    
    private boolean isEmailFromThisWeek(Email email) {
        // Simplified - would use actual date comparison
        return true;
    }
    
    private boolean requiresAction(Email email) {
        String content = email.getContent().toLowerCase();
        return content.contains("please") || content.contains("review") || 
               content.contains("respond") || content.contains("action required");
    }
    
    // Inner classes
    
    /**
     * Email filter
     */
    public static class EmailFilter {
        private final String id;
        private final String name;
        private final FilterType type;
        private final Predicate<Email> predicate;
        private final String description;
        
        public EmailFilter(String id, String name, FilterType type, Predicate<Email> predicate, 
                          String description) {
            this.id = id;
            this.name = name;
            this.type = type;
            this.predicate = predicate;
            this.description = description;
        }
        
        // Getters
        public String getId() { return id; }
        public String getName() { return name; }
        public FilterType getType() { return type; }
        public Predicate<Email> getPredicate() { return predicate; }
        public String getDescription() { return description; }
    }
    
    /**
     * Search query
     */
    public static class SearchQuery {
        private final String queryString;
        private final SearchOperator operator;
        private final FilterType searchType;
        
        public SearchQuery(String queryString, SearchOperator operator, FilterType searchType) {
            this.queryString = queryString;
            this.operator = operator;
            this.searchType = searchType;
        }
        
        // Getters
        public String getQueryString() { return queryString; }
        public SearchOperator getOperator() { return operator; }
        public FilterType getSearchType() { return searchType; }
    }
    
    /**
     * Categorization rule
     */
    private static class CategorizationRule {
        private final String name;
        private final String pattern;
        private final Pattern regexPattern;
        private final int weight;
        
        public CategorizationRule(String name, String pattern, int flags) {
            this.name = name;
            this.pattern = pattern;
            this.regexPattern = Pattern.compile(pattern, flags);
            this.weight = 10; // Default weight
        }
        
        public CategorizationRule(String name, String pattern, int flags, int weight) {
            this.name = name;
            this.pattern = pattern;
            this.regexPattern = Pattern.compile(pattern, flags);
            this.weight = weight;
        }
        
        public boolean matches(Email email) {
            String searchText = (email.getSubject() + " " + email.getContent() + " " + email.getSender()).toLowerCase();
            return regexPattern.matcher(searchText).find();
        }
        
        public int getWeight() { return weight; }
    }
    
    /**
     * Smart filter
     */
    private static class SmartFilter {
        private final String id;
        private final String name;
        private final Predicate<Email> predicate;
        
        public SmartFilter(String id, String name, Predicate<Email> predicate) {
            this.id = id;
            this.name = name;
            this.predicate = predicate;
        }
        
        public String getId() { return id; }
        public String getName() { return name; }
        public Predicate<Email> getPredicate() { return predicate; }
    }
    
    /**
     * Sort criteria
     */
    public enum SortCriteria {
        DATE, SENDER, SUBJECT, PRIORITY, SIZE, ATTACHMENTS
    }
    
    /**
     * Filter statistics
     */
    public static class FilterStats {
        private final int totalEmails;
        private final int filteredEmails;
        private final List<String> activeFilters;
        private final Map<EmailCategory, Integer> categoryCounts;
        
        public FilterStats(int totalEmails, int filteredEmails, List<String> activeFilters,
                          Map<EmailCategory, Integer> categoryCounts) {
            this.totalEmails = totalEmails;
            this.filteredEmails = filteredEmails;
            this.activeFilters = activeFilters;
            this.categoryCounts = categoryCounts;
        }
        
        // Getters
        public int getTotalEmails() { return totalEmails; }
        public int getFilterEmails() { return filteredEmails; }
        public List<String> getActiveFilters() { return activeFilters; }
        public Map<EmailCategory, Integer> getCategoryCounts() { return categoryCounts; }
    }
}
