package com.example.vnre;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Story integration through email narrative progression including:
 * - Plot advancement through email interactions
 * - Character development via email correspondence
 * - Mystery solving through email investigation
 * - Branching narratives based on email choices
 * - Story chapters and progression tracking
 */
public class StoryManager {
    
    // Story chapters
    public enum StoryChapter {
        INTRODUCTION("Introduction", "Getting started with the email job", 0),
        FIRST_WEEK("First Week", "Learning the ropes and meeting colleagues", 1),
        CRITICAL_INCIDENT("Critical Incident", "A major crisis unfolds", 2),
        INVESTIGATION("Investigation", "Uncovering hidden truths", 3),
        CONFRONTATION("Confrontation", "Facing the challenges", 4),
        RESOLUTION("Resolution", "Bringing closure to the story", 5),
        EPILOGUE("Epilogue", "The aftermath and new beginnings", 6);
        
        private final String name;
        private final String description;
        private final int chapterNumber;
        
        StoryChapter(String name, String description, int chapterNumber) {
            this.name = name;
            this.description = description;
            this.chapterNumber = chapterNumber;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
        public int getChapterNumber() { return chapterNumber; }
    }
    
    // Story characters
    public enum StoryCharacter {
        BOSS("John Manager", "Your direct supervisor", "boss@company.com"),
        MENTOR("Sarah Chen", "Senior colleague who guides you", "sarah@company.com"),
        RIVAL("Mike Johnson", "Competitive colleague", "mike@company.com"),
        MYSTERIOUS_CLIENT("Anonymous Client", "Mysterious figure with secrets", "unknown@secure.com"),
        WHISTLEBLOWER("Deep Throat", "Insider with crucial information", "whistle@secure.com"),
        IT_GUY("Tech Support", "IT specialist with system access", "tech@company.com");
        
        private final String name;
        private final String description;
        private final String email;
        
        StoryCharacter(String name, String description, String email) {
            this.name = name;
            this.description = description;
            this.email = email;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
        public String getEmail() { return email; }
    }
    
    // Story events
    public static class StoryEvent {
        private final String id;
        private final String title;
        private final String description;
        private final StoryChapter chapter;
        private final List<String> requiredEmails;
        private final List<String> triggerKeywords;
        private final StoryCharacter involvedCharacter;
        private final boolean isCritical;
        private final List<StoryChoice> choices;
        
        public StoryEvent(String id, String title, String description, StoryChapter chapter,
                         List<String> requiredEmails, List<String> triggerKeywords,
                         StoryCharacter involvedCharacter, boolean isCritical, List<StoryChoice> choices) {
            this.id = id;
            this.title = title;
            this.description = description;
            this.chapter = chapter;
            this.requiredEmails = requiredEmails;
            this.triggerKeywords = triggerKeywords;
            this.involvedCharacter = involvedCharacter;
            this.isCritical = isCritical;
            this.choices = choices;
        }
        
        // Getters
        public String getId() { return id; }
        public String getTitle() { return title; }
        public String getDescription() { return description; }
        public StoryChapter getChapter() { return chapter; }
        public List<String> getRequiredEmails() { return requiredEmails; }
        public List<String> getTriggerKeywords() { return triggerKeywords; }
        public StoryCharacter getInvolvedCharacter() { return involvedCharacter; }
        public boolean isCritical() { return isCritical; }
        public List<StoryChoice> getChoices() { return choices; }
    }
    
    // Story choices
    public static class StoryChoice {
        private final String id;
        private final String text;
        private final String consequence;
        private final Map<String, Integer> relationshipChanges;
        private final List<String> unlockEvents;
        
        public StoryChoice(String id, String text, String consequence, 
                          Map<String, Integer> relationshipChanges, List<String> unlockEvents) {
            this.id = id;
            this.text = text;
            this.consequence = consequence;
            this.relationshipChanges = relationshipChanges;
            this.unlockEvents = unlockEvents;
        }
        
        // Getters
        public String getId() { return id; }
        public String getText() { return text; }
        public String getConsequence() { return consequence; }
        public Map<String, Integer> getRelationshipChanges() { return relationshipChanges; }
        public List<String> getUnlockEvents() { return unlockEvents; }
    }
    
    // Current story state
    private StoryChapter currentChapter = StoryChapter.INTRODUCTION;
    private Map<String, Boolean> completedEvents = new HashMap<>();
    private Map<String, Integer> characterRelationships = new HashMap<>();
    private List<String> discoveredClues = new ArrayList<>();
    private List<String> unlockedEvents = new ArrayList<>();
    private int storyProgress = 0;
    
    // Story data
    private Map<String, StoryEvent> storyEvents = new HashMap<>();
    private Map<StoryCharacter, CharacterInfo> characterInfos = new HashMap<>();
    private List<StoryChapter> completedChapters = new ArrayList<>();
    
    private Random random = new Random();
    
    public StoryManager() {
        initializeStoryEvents();
        initializeCharacters();
        initializeStoryState();
    }
    
    /**
     * Initialize story events
     */
    private void initializeStoryEvents() {
        // Introduction events
        storyEvents.put("first_day", new StoryEvent(
            "first_day",
            "First Day at Work",
            "Your first day processing emails. Meet your boss and learn the basics.",
            StoryChapter.INTRODUCTION,
            List.of("welcome_email", "introduction"),
            List.of("welcome", "introduction", "first day"),
            StoryCharacter.BOSS,
            false,
            List.of(
                new StoryChoice("friendly", "Be friendly and enthusiastic", 
                              "Your boss appreciates your positive attitude.", 
                              Map.of("boss", 10), List.of("mentor_meeting")),
                new StoryChoice("professional", "Be professional and reserved", 
                              "Your boss respects your professionalism.", 
                              Map.of("boss", 5), List.of("formal_training"))
            )
        ));
        
        // First week events
        storyEvents.put("mentor_meeting", new StoryEvent(
            "mentor_meeting",
            "Mentor Meeting",
            "Sarah Chen offers to guide you through the email system.",
            StoryChapter.FIRST_WEEK,
            List.of("mentor_introduction"),
            List.of("mentor", "guide", "help", "training"),
            StoryCharacter.MENTOR,
            false,
            List.of(
                new StoryChoice("accept", "Accept mentorship gratefully", 
                              "Sarah becomes your trusted mentor.", 
                              Map.of("mentor", 20), List.of("advanced_training")),
                new StoryChoice("decline", "Politely decline, prefer to learn alone", 
                              "Sarah respects your independence but keeps her distance.", 
                              Map.of("mentor", -5), List.of("solo_path"))
            )
        ));
        
        storyEvents.put("rival_challenge", new StoryEvent(
            "rival_challenge",
            "Rival's Challenge",
            "Mike Johnson challenges your email processing skills.",
            StoryChapter.FIRST_WEEK,
            List.of("competition_email"),
            List.of("challenge", "competition", "contest", "bet"),
            StoryCharacter.RIVAL,
            false,
            List.of(
                new StoryChoice("accept_challenge", "Accept the challenge", 
                              "A friendly rivalry begins.", 
                              Map.of("rival", 10), List.of("email_competition")),
                new StoryChoice("decline_challenge", "Decline politely", 
                              "Mike sees you as avoiding conflict.", 
                              Map.of("rival", -5), List.of("peaceful_path"))
            )
        ));
        
        // Critical incident events
        storyEvents.put("system_breach", new StoryEvent(
            "system_breach",
            "System Breach",
            "A security breach is detected. Critical emails need immediate attention.",
            StoryChapter.CRITICAL_INCIDENT,
            List.of("security_alert", "breach_notification"),
            List.of("security", "breach", "hack", "urgent", "critical"),
            StoryCharacter.IT_GUY,
            true,
            List.of(
                new StoryChoice("help_immediately", "Help immediately without questions", 
                              "Your quick thinking prevents major damage.", 
                              Map.of("tech", 20, "boss", 15), List.of("hero_recognition")),
                new StoryChoice("verify_first", "Verify the threat before acting", 
                              "Your caution is appreciated but causes delays.", 
                              Map.of("tech", 5, "boss", 0), List.of("cautious_approach"))
            )
        ));
        
        storyEvents.put("mysterious_client", new StoryEvent(
            "mysterious_client",
            "Mysterious Client",
            "An anonymous client sends cryptic emails with hidden messages.",
            StoryChapter.CRITICAL_INCIDENT,
            List.of("cryptic_email", "hidden_message"),
            List.of("mysterious", "cryptic", "hidden", "secret", "anonymous"),
            StoryCharacter.MYSTERIOUS_CLIENT,
            true,
            List.of(
                new StoryChoice("investigate", "Investigate the mysterious emails", 
                              "You uncover a conspiracy within the company.", 
                              Map.of("mystery", 30), List.of("conspiracy_uncovered")),
                new StoryChoice("ignore", "Focus on your regular work", 
                              "You miss important clues about the company's secrets.", 
                              Map.of("mystery", -10), List.of("oblivious_path"))
            )
        ));
        
        // Investigation events
        storyEvents.put("whistleblower_contact", new StoryEvent(
            "whistleblower_contact",
            "Whistleblower Contact",
            "A whistleblower reaches out with crucial information.",
            StoryChapter.INVESTIGATION,
            List.of("whistleblower_email"),
            List.of("whistleblower", "inside", "information", "evidence", "proof"),
            StoryCharacter.WHISTLEBLOWER,
            true,
            List.of(
                new StoryChoice("protect_whistleblower", "Protect the whistleblower's identity", 
                              "You gain their trust and valuable information.", 
                              Map.of("whistle", 25), List.of("deep_investigation")),
                new StoryChoice("report_to_boss", "Report to your boss immediately", 
                              "The whistleblower goes into hiding.", 
                              Map.of("whistle", -20, "boss", 5), List.of("official_investigation"))
            )
        ));
        
        storyEvents.put("evidence_gathering", new StoryEvent(
            "evidence_gathering",
            "Evidence Gathering",
            "Collect and analyze evidence from email communications.",
            StoryChapter.INVESTIGATION,
            List.of("evidence_emails", "document_requests"),
            List.of("evidence", "proof", "documents", "records", "investigation"),
            StoryCharacter.MENTOR,
            true,
            List.of(
                new StoryChoice("thorough_analysis", "Conduct thorough analysis", 
                              "You uncover the full scope of the conspiracy.", 
                              Map.of("mentor", 15, "whistle", 10), List.of("full_conspiracy")),
                new StoryChoice("quick_summary", "Provide quick summary", 
                              "You miss some important details.", 
                              Map.of("mentor", 5), List.of("partial_evidence"))
            )
        ));
        
        // Confrontation events
        storyEvents.put("final_confrontation", new StoryEvent(
            "final_confrontation",
            "Final Confrontation",
            "Confront the conspirators with the evidence you've gathered.",
            StoryChapter.CONFRONTATION,
            List.of("confrontation_email", "evidence_presentation"),
            List.of("confront", "evidence", "truth", "justice", "expose"),
            StoryCharacter.BOSS,
            true,
            List.of(
                new StoryChoice("direct_confrontation", "Direct confrontation with evidence", 
                              "Your courage brings justice to the company.", 
                              Map.of("boss", 30), List.of("justice_served")),
                new StoryChoice("strategic_approach", "Use strategic approach", 
                              "Your method saves careers but still exposes the truth.", 
                              Map.of("boss", 20), List.of("diplomatic_solution"))
            )
        ));
    }
    
    /**
     * Initialize character information
     */
    private void initializeCharacters() {
        for (StoryCharacter character : StoryCharacter.values()) {
            characterInfos.put(character, new CharacterInfo(character, 50));
        }
    }
    
    /**
     * Initialize story state
     */
    private void initializeStoryState() {
        currentChapter = StoryChapter.INTRODUCTION;
        storyProgress = 0;
        
        // Initialize all events as not completed
        for (String eventId : storyEvents.keySet()) {
            completedEvents.put(eventId, false);
        }
        
        // Initialize character relationships
        for (StoryCharacter character : StoryCharacter.values()) {
            characterRelationships.put(character.name(), 50);
        }
        
        // Unlock initial events
        unlockedEvents.add("first_day");
    }
    
    /**
     * Process email response and advance story
     */
    public void processEmailResponse(Email email, String response, int score) {
        // Check for story event triggers
        checkStoryEventTriggers(email, response);
        
        // Update character relationships
        updateCharacterRelationships(email, score);
        
        // Check for chapter progression
        checkChapterProgression();
        
        // Update story progress
        updateStoryProgress();
    }
    
    /**
     * Check for story event triggers
     */
    private void checkStoryEventTriggers(Email email, String response) {
        String emailContent = (email.getSubject() + " " + email.getContent() + " " + response).toLowerCase();
        
        for (StoryEvent event : storyEvents.values()) {
            if (!completedEvents.get(event.getId()) && unlockedEvents.contains(event.getId())) {
                // Check if event conditions are met
                if (shouldTriggerEvent(event, emailContent)) {
                    triggerStoryEvent(event);
                }
            }
        }
    }
    
    /**
     * Check if event should be triggered
     */
    private boolean shouldTriggerEvent(StoryEvent event, String emailContent) {
        // Check for required emails
        for (String requiredEmail : event.getRequiredEmails()) {
            if (!emailContent.contains(requiredEmail.toLowerCase())) {
                return false;
            }
        }
        
        // Check for trigger keywords
        for (String keyword : event.getTriggerKeywords()) {
            if (emailContent.contains(keyword.toLowerCase())) {
                return true;
            }
        }
        
        return false;
    }
    
    /**
     * Trigger story event
     */
    private void triggerStoryEvent(StoryEvent event) {
        completedEvents.put(event.getId(), true);
        
        // Add to discovered clues
        discoveredClues.add(event.getId());
        
        // Unlock new events based on choices
        if (event.getChoices() != null && !event.getChoices().isEmpty()) {
            // In a real implementation, this would present choices to the player
            // For now, we'll simulate a choice
            StoryChoice chosenChoice = event.getChoices().get(0);
            processStoryChoice(chosenChoice);
        }
        
        // Update story progress
        storyProgress += 10;
        
        // Check for chapter completion
        checkChapterCompletion(event.getChapter());
    }
    
    /**
     * Process story choice
     */
    private void processStoryChoice(StoryChoice choice) {
        // Apply relationship changes
        for (Map.Entry<String, Integer> change : choice.getRelationshipChanges().entrySet()) {
            String characterName = change.getKey();
            int changeValue = change.getValue();
            
            int currentRelationship = characterRelationships.getOrDefault(characterName, 50);
            int newRelationship = Math.max(0, Math.min(100, currentRelationship + changeValue));
            characterRelationships.put(characterName, newRelationship);
        }
        
        // Unlock new events
        if (choice.getUnlockEvents() != null) {
            unlockedEvents.addAll(choice.getUnlockEvents());
        }
        
        storyProgress += 5;
    }
    
    /**
     * Update character relationships based on email interactions
     */
    private void updateCharacterRelationships(Email email, int score) {
        String sender = email.getSender().toLowerCase();
        
        for (StoryCharacter character : StoryCharacter.values()) {
            if (sender.contains(character.email.toLowerCase())) {
                String characterName = character.name();
                int currentRelationship = characterRelationships.getOrDefault(characterName, 50);
                
                // Update relationship based on email score
                int relationshipChange = 0;
                if (score >= 80) {
                    relationshipChange = 5;
                } else if (score >= 60) {
                    relationshipChange = 2;
                } else if (score < 40) {
                    relationshipChange = -2;
                }
                
                int newRelationship = Math.max(0, Math.min(100, currentRelationship + relationshipChange));
                characterRelationships.put(characterName, newRelationship);
                
                // Update character info
                CharacterInfo info = characterInfos.get(character);
                info.updateRelationship(newRelationship);
                break;
            }
        }
    }
    
    /**
     * Check for chapter progression
     */
    private void checkChapterProgression() {
        int completedInCurrentChapter = 0;
        int totalInCurrentChapter = 0;
        
        for (StoryEvent event : storyEvents.values()) {
            if (event.getChapter() == currentChapter) {
                totalInCurrentChapter++;
                if (completedEvents.get(event.getId())) {
                    completedInCurrentChapter++;
                }
            }
        }
        
        // Progress to next chapter if 70% complete
        if (totalInCurrentChapter > 0 && (completedInCurrentChapter * 100 / totalInCurrentChapter) >= 70) {
            progressToNextChapter();
        }
    }
    
    /**
     * Progress to next chapter
     */
    private void progressToNextChapter() {
        completedChapters.add(currentChapter);
        
        switch (currentChapter) {
            case INTRODUCTION:
                currentChapter = StoryChapter.FIRST_WEEK;
                unlockedEvents.add("mentor_meeting");
                unlockedEvents.add("rival_challenge");
                break;
            case FIRST_WEEK:
                currentChapter = StoryChapter.CRITICAL_INCIDENT;
                unlockedEvents.add("system_breach");
                unlockedEvents.add("mysterious_client");
                break;
            case CRITICAL_INCIDENT:
                currentChapter = StoryChapter.INVESTIGATION;
                unlockedEvents.add("whistleblower_contact");
                unlockedEvents.add("evidence_gathering");
                break;
            case INVESTIGATION:
                currentChapter = StoryChapter.CONFRONTATION;
                unlockedEvents.add("final_confrontation");
                break;
            case CONFRONTATION:
                currentChapter = StoryChapter.RESOLUTION;
                break;
            case RESOLUTION:
                currentChapter = StoryChapter.EPILOGUE;
                break;
            case EPILOGUE:
                // Story complete
                break;
        }
        
        storyProgress += 20;
    }
    
    /**
     * Check for chapter completion
     */
    private void checkChapterCompletion(StoryChapter chapter) {
        int completedInChapter = 0;
        int totalInChapter = 0;
        
        for (StoryEvent event : storyEvents.values()) {
            if (event.getChapter() == chapter) {
                totalInChapter++;
                if (completedEvents.get(event.getId())) {
                    completedInChapter++;
                }
            }
        }
        
        if (completedInChapter == totalInChapter && totalInChapter > 0) {
            // Chapter fully completed
            awardChapterCompletionBonus(chapter);
        }
    }
    
    /**
     * Award chapter completion bonus
     */
    private void awardChapterCompletionBonus(StoryChapter chapter) {
        storyProgress += 50;
        System.out.println("Chapter completed: " + chapter.getName());
    }
    
    /**
     * Update overall story progress
     */
    private void updateStoryProgress() {
        int totalEvents = storyEvents.size();
        int completedEventsCount = 0;
        
        for (Boolean completed : completedEvents.values()) {
            if (completed) {
                completedEventsCount++;
            }
        }
        
        storyProgress = (completedEventsCount * 100) / totalEvents;
    }
    
    /**
     * Get story status
     */
    public StoryStatus getStoryStatus() {
        return new StoryStatus(
            currentChapter,
            storyProgress,
            completedChapters,
            discoveredClues,
            characterRelationships,
            unlockedEvents.size(),
            storyEvents.size()
        );
    }
    
    /**
     * Get available story events
     */
    public List<StoryEvent> getAvailableEvents() {
        List<StoryEvent> availableEvents = new ArrayList<>();
        
        for (String eventId : unlockedEvents) {
            if (!completedEvents.get(eventId)) {
                StoryEvent event = storyEvents.get(eventId);
                if (event != null) {
                    availableEvents.add(event);
                }
            }
        }
        
        return availableEvents;
    }
    
    /**
     * Get character information
     */
    public CharacterInfo getCharacterInfo(StoryCharacter character) {
        return characterInfos.get(character);
    }
    
    /**
     * Get story clues
     */
    public List<String> getDiscoveredClues() {
        return new ArrayList<>(discoveredClues);
    }
    
    /**
     * Check if story is complete
     */
    public boolean isStoryComplete() {
        return currentChapter == StoryChapter.EPILOGUE && 
               completedChapters.contains(StoryChapter.RESOLUTION);
    }
    
    // Inner classes
    
    /**
     * Character information
     */
    public static class CharacterInfo {
        private final StoryCharacter character;
        private int relationshipLevel;
        private List<String> knownSecrets = new ArrayList<>();
        private boolean isAlly = false;
        private boolean isAntagonist = false;
        
        public CharacterInfo(StoryCharacter character, int initialRelationship) {
            this.character = character;
            this.relationshipLevel = initialRelationship;
        }
        
        public void updateRelationship(int newLevel) {
            this.relationshipLevel = newLevel;
            
            // Update alliance status
            isAlly = relationshipLevel >= 70;
            isAntagonist = relationshipLevel <= 30;
        }
        
        public void addKnownSecret(String secret) {
            knownSecrets.add(secret);
        }
        
        // Getters
        public StoryCharacter getCharacter() { return character; }
        public int getRelationshipLevel() { return relationshipLevel; }
        public List<String> getKnownSecrets() { return knownSecrets; }
        public boolean isAlly() { return isAlly; }
        public boolean isAntagonist() { return isAntagonist; }
    }
    
    /**
     * Story status
     */
    public static class StoryStatus {
        private final StoryChapter currentChapter;
        private final int progress;
        private final List<StoryChapter> completedChapters;
        private final List<String> discoveredClues;
        private final Map<String, Integer> characterRelationships;
        private final int unlockedEvents;
        private final int totalEvents;
        
        public StoryStatus(StoryChapter currentChapter, int progress, 
                          List<StoryChapter> completedChapters, List<String> discoveredClues,
                          Map<String, Integer> characterRelationships, int unlockedEvents, int totalEvents) {
            this.currentChapter = currentChapter;
            this.progress = progress;
            this.completedChapters = completedChapters;
            this.discoveredClues = discoveredClues;
            this.characterRelationships = characterRelationships;
            this.unlockedEvents = unlockedEvents;
            this.totalEvents = totalEvents;
        }
        
        // Getters
        public StoryChapter getCurrentChapter() { return currentChapter; }
        public int getProgress() { return progress; }
        public List<StoryChapter> getCompletedChapters() { return completedChapters; }
        public List<String> getDiscoveredClues() { return discoveredClues; }
        public Map<String, Integer> getCharacterRelationships() { return characterRelationships; }
        public int getUnlockedEvents() { return unlockedEvents; }
        public int getTotalEvents() { return totalEvents; }
    }
}
