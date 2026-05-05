package com.example.vnre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.regex.Pattern;

/**
 * Email content puzzles and mini-games including:
 * - Code breaking and hidden messages
 * - Pattern recognition for phishing detection
 * - Information extraction challenges
 * - Attachment mini-games
 * - Email formatting challenges
 * - Subject line creation
 * - Signature customization
 */
public class EmailPuzzleManager {
    
    // Puzzle types
    public enum PuzzleType {
        CODE_BREAKING("Code Breaking", "Decode hidden messages in emails"),
        PHISHING_DETECTION("Phishing Detection", "Identify phishing attempts"),
        INFORMATION_EXTRACTION("Information Extraction", "Find specific data in emails"),
        ATTACHMENT_PUZZLE("Attachment Puzzle", "Solve puzzles to unlock attachments"),
        EMAIL_FORMATTING("Email Formatting", "Format emails correctly"),
        SUBJECT_LINE("Subject Line Creation", "Write effective subject lines"),
        SIGNATURE_CUSTOMIZATION("Signature Customization", "Create professional signatures"),
        WORD_SEARCH("Word Search", "Find keywords in email content"),
        ANAGRAM_SOLVER("Anagram Solver", "Unscramble words to form messages"),
        CRYPTOGRAM("Cryptogram", "Decode encrypted messages");
        
        private final String name;
        private final String description;
        
        PuzzleType(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Puzzle difficulty levels
    public enum PuzzleDifficulty {
        EASY(1, 50, 100),
        MEDIUM(2, 100, 200),
        HARD(3, 150, 300),
        EXPERT(4, 200, 500);
        
        private final int level;
        private final int timeLimit;
        private final int baseScore;
        
        PuzzleDifficulty(int level, int timeLimit, int baseScore) {
            this.level = level;
            this.timeLimit = timeLimit;
            this.baseScore = baseScore;
        }
        
        public int getLevel() { return level; }
        public int getTimeLimit() { return timeLimit; }
        public int getBaseScore() { return baseScore; }
    }
    
    // Active puzzles
    private Map<String, EmailPuzzle> activePuzzles = new HashMap<>();
    private List<PuzzleHistory> completedPuzzles = new ArrayList<>();
    private Random random = new Random();
    
    // Puzzle statistics
    private int totalPuzzlesCompleted = 0;
    private int totalPuzzlesFailed = 0;
    private long totalPuzzleScore = 0;
    private Map<PuzzleType, Integer> puzzleTypeStats = new HashMap<>();
    
    public EmailPuzzleManager() {
        initializePuzzleStats();
    }
    
    /**
     * Initialize puzzle statistics
     */
    private void initializePuzzleStats() {
        for (PuzzleType type : PuzzleType.values()) {
            puzzleTypeStats.put(type, 0);
        }
    }
    
    /**
     * Check if email has puzzle content
     */
    public boolean hasPuzzle(Email email) {
        // Check for puzzle indicators in email content
        String content = email.getContent().toLowerCase();
        String subject = email.getSubject().toLowerCase();
        
        // Code breaking indicators
        if (content.contains("code") || content.contains("decode") || content.contains("cipher") ||
            content.contains("encrypted") || content.contains("secret message")) {
            return true;
        }
        
        // Phishing indicators
        if (email.isPhishing() || content.contains("verify") || content.contains("suspicious") ||
            content.contains("click here") || content.contains("urgent action required")) {
            return true;
        }
        
        // Information extraction indicators
        if (content.contains("find") || content.contains("extract") || content.contains("locate") ||
            content.contains("identify") || content.contains("search for")) {
            return true;
        }
        
        // Attachment puzzle indicators
        if (email.hasAttachment() && (content.contains("puzzle") || content.contains("solve") ||
            content.contains("unlock") || content.contains("challenge"))) {
            return true;
        }
        
        // Formatting challenge indicators
        if (content.contains("format") || content.contains("organize") || content.contains("structure")) {
            return true;
        }
        
        // Subject line challenge indicators
        if (subject.contains("re:") || subject.contains("fwd:") || content.contains("subject")) {
            return true;
        }
        
        return false;
    }
    
    /**
     * Get puzzle for email
     */
    public EmailPuzzle getPuzzle(Email email) {
        String puzzleId = "puzzle_" + email.getId();
        
        if (activePuzzles.containsKey(puzzleId)) {
            return activePuzzles.get(puzzleId);
        }
        
        // Create new puzzle based on email content
        EmailPuzzle puzzle = createPuzzleForEmail(email);
        if (puzzle != null) {
            activePuzzles.put(puzzleId, puzzle);
        }
        
        return puzzle;
    }
    
    /**
     * Create appropriate puzzle for email
     */
    private EmailPuzzle createPuzzleForEmail(Email email) {
        String content = email.getContent().toLowerCase();
        String subject = email.getSubject().toLowerCase();
        
        // Determine puzzle type based on email content
        PuzzleType puzzleType = determinePuzzleType(email);
        PuzzleDifficulty difficulty = determinePuzzleDifficulty(email);
        
        switch (puzzleType) {
            case CODE_BREAKING:
                return createCodeBreakingPuzzle(email, difficulty);
            case PHISHING_DETECTION:
                return createPhishingDetectionPuzzle(email, difficulty);
            case INFORMATION_EXTRACTION:
                return createInformationExtractionPuzzle(email, difficulty);
            case ATTACHMENT_PUZZLE:
                return createAttachmentPuzzle(email, difficulty);
            case EMAIL_FORMATTING:
                return createFormattingPuzzle(email, difficulty);
            case SUBJECT_LINE:
                return createSubjectLinePuzzle(email, difficulty);
            case WORD_SEARCH:
                return createWordSearchPuzzle(email, difficulty);
            case ANAGRAM_SOLVER:
                return createAnagramPuzzle(email, difficulty);
            case CRYPTOGRAM:
                return createCryptogramPuzzle(email, difficulty);
            default:
                return null;
        }
    }
    
    /**
     * Determine puzzle type based on email content
     */
    private PuzzleType determinePuzzleType(Email email) {
        String content = email.getContent().toLowerCase();
        String subject = email.getSubject().toLowerCase();
        
        if (email.isPhishing()) {
            return PuzzleType.PHISHING_DETECTION;
        }
        
        if (content.contains("code") || content.contains("decode") || content.contains("cipher")) {
            return PuzzleType.CODE_BREAKING;
        }
        
        if (content.contains("find") || content.contains("extract") || content.contains("locate")) {
            return PuzzleType.INFORMATION_EXTRACTION;
        }
        
        if (email.hasAttachment() && (content.contains("puzzle") || content.contains("solve"))) {
            return PuzzleType.ATTACHMENT_PUZZLE;
        }
        
        if (content.contains("format") || content.contains("organize")) {
            return PuzzleType.EMAIL_FORMATTING;
        }
        
        if (subject.contains("re:") || content.contains("subject")) {
            return PuzzleType.SUBJECT_LINE;
        }
        
        // Random puzzle type if no specific indicators
        PuzzleType[] types = PuzzleType.values();
        return types[random.nextInt(types.length)];
    }
    
    /**
     * Determine puzzle difficulty based on email complexity
     */
    private PuzzleDifficulty determinePuzzleDifficulty(Email email) {
        int complexity = 0;
        
        // Add complexity based on email properties
        if (email.isUrgent()) complexity++;
        if (email.isPhishing()) complexity += 2;
        if (email.hasAttachment()) complexity++;
        if (email.getContent().length() > 500) complexity++;
        
        if (complexity >= 4) return PuzzleDifficulty.EXPERT;
        if (complexity >= 3) return PuzzleDifficulty.HARD;
        if (complexity >= 2) return PuzzleDifficulty.MEDIUM;
        return PuzzleDifficulty.EASY;
    }
    
    /**
     * Create code breaking puzzle
     */
    private EmailPuzzle createCodeBreakingPuzzle(Email email, PuzzleDifficulty difficulty) {
        String secretMessage = generateSecretMessage(difficulty);
        String cipherText = encodeMessage(secretMessage, difficulty);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("cipherText", cipherText);
        puzzleData.put("hint", generateCipherHint(difficulty));
        puzzleData.put("algorithm", getCipherAlgorithm(difficulty));
        
        return new EmailPuzzle(PuzzleType.CODE_BREAKING, difficulty, puzzleData, secretMessage);
    }
    
    /**
     * Create phishing detection puzzle
     */
    private EmailPuzzle createPhishingDetectionPuzzle(Email email, PuzzleDifficulty difficulty) {
        List<String> phishingIndicators = generatePhishingIndicators(difficulty);
        List<String> legitimateElements = generateLegitimateElements(difficulty);
        
        // Mix phishing and legitimate elements
        List<String> allElements = new ArrayList<>();
        allElements.addAll(phishingIndicators);
        allElements.addAll(legitimateElements);
        Collections.shuffle(allElements);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("elements", allElements);
        puzzleData.put("phishingCount", phishingIndicators.size());
        puzzleData.put("emailContent", email.getContent());
        
        return new EmailPuzzle(PuzzleType.PHISHING_DETECTION, difficulty, puzzleData, 
                             phishingIndicators.toString());
    }
    
    /**
     * Create information extraction puzzle
     */
    private EmailPuzzle createInformationExtractionPuzzle(Email email, PuzzleDifficulty difficulty) {
        List<String> targetInfo = generateTargetInformation(difficulty);
        String emailContent = embedInformationInEmail(email.getContent(), targetInfo);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("emailContent", emailContent);
        puzzleData.put("targetInfo", targetInfo);
        puzzleData.put("hints", generateExtractionHints(difficulty));
        
        return new EmailPuzzle(PuzzleType.INFORMATION_EXTRACTION, difficulty, puzzleData, 
                             targetInfo.toString());
    }
    
    /**
     * Create attachment puzzle
     */
    private EmailPuzzle createAttachmentPuzzle(Email email, PuzzleDifficulty difficulty) {
        String puzzleType = generateAttachmentPuzzleType(difficulty);
        Map<String, Object> puzzleData = new HashMap<>();
        
        switch (puzzleType) {
            case "pattern":
                puzzleData.put("pattern", generateVisualPattern(difficulty));
                puzzleData.put("solution", generatePatternSolution(difficulty));
                break;
            case "sequence":
                puzzleData.put("sequence", generateNumberSequence(difficulty));
                puzzleData.put("nextNumber", generateNextInSequence(difficulty));
                break;
            case "riddle":
                puzzleData.put("riddle", generateRiddle(difficulty));
                puzzleData.put("answer", generateRiddleAnswer(difficulty));
                break;
        }
        
        puzzleData.put("puzzleType", puzzleType);
        
        return new EmailPuzzle(PuzzleType.ATTACHMENT_PUZZLE, difficulty, puzzleData, 
                             puzzleData.get("solution").toString());
    }
    
    /**
     * Create formatting puzzle
     */
    private EmailPuzzle createFormattingPuzzle(Email email, PuzzleDifficulty difficulty) {
        List<String> unformattedText = generateUnformattedText(difficulty);
        List<String> correctlyFormattedText = generateCorrectFormat(unformattedText);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("unformattedText", unformattedText);
        puzzleData.put("formatRules", getFormattingRules(difficulty));
        
        return new EmailPuzzle(PuzzleType.EMAIL_FORMATTING, difficulty, puzzleData, 
                             correctlyFormattedText.toString());
    }
    
    /**
     * Create subject line puzzle
     */
    private EmailPuzzle createSubjectLinePuzzle(Email email, PuzzleDifficulty difficulty) {
        String emailContent = email.getContent();
        String bestSubject = generateOptimalSubject(emailContent, difficulty);
        List<String> subjectOptions = generateSubjectOptions(emailContent, bestSubject, difficulty);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("emailContent", emailContent);
        puzzleData.put("subjectOptions", subjectOptions);
        puzzleData.put("evaluationCriteria", getSubjectEvaluationCriteria());
        
        return new EmailPuzzle(PuzzleType.SUBJECT_LINE, difficulty, puzzleData, bestSubject);
    }
    
    /**
     * Create word search puzzle
     */
    private EmailPuzzle createWordSearchPuzzle(Email email, PuzzleDifficulty difficulty) {
        List<String> targetWords = generateTargetWords(email, difficulty);
        char[][] wordGrid = generateWordGrid(targetWords, difficulty);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("wordGrid", wordGrid);
        puzzleData.put("targetWords", targetWords);
        puzzleData.put("gridSize", getGridSize(difficulty));
        
        return new EmailPuzzle(PuzzleType.WORD_SEARCH, difficulty, puzzleData, targetWords.toString());
    }
    
    /**
     * Create anagram puzzle
     */
    private EmailPuzzle createAnagramPuzzle(Email email, PuzzleDifficulty difficulty) {
        String targetPhrase = generateTargetPhrase(difficulty);
        String scrambledPhrase = scramblePhrase(targetPhrase);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("scrambledPhrase", scrambledPhrase);
        puzzleData.put("hint", generateAnagramHint(targetPhrase, difficulty));
        puzzleData.put("wordCount", targetPhrase.split("\\s+").length);
        
        return new EmailPuzzle(PuzzleType.ANAGRAM_SOLVER, difficulty, puzzleData, targetPhrase);
    }
    
    /**
     * Create cryptogram puzzle
     */
    private EmailPuzzle createCryptogramPuzzle(Email email, PuzzleDifficulty difficulty) {
        String originalMessage = generateCryptogramMessage(difficulty);
        String encryptedMessage = createCryptogram(originalMessage);
        
        Map<String, Object> puzzleData = new HashMap<>();
        puzzleData.put("encryptedMessage", encryptedMessage);
        puzzleData.put("frequencyHint", generateFrequencyHint(originalMessage));
        puzzleData.put("patternHint", generatePatternHint(originalMessage));
        
        return new EmailPuzzle(PuzzleType.CRYPTOGRAM, difficulty, puzzleData, originalMessage);
    }
    
    /**
     * Check puzzle solution
     */
    public PuzzleResult checkPuzzleSolution(String puzzleId, String userSolution) {
        EmailPuzzle puzzle = activePuzzles.get(puzzleId);
        if (puzzle == null) {
            return new PuzzleResult(false, "Puzzle not found", 0);
        }
        
        boolean isCorrect = validateSolution(puzzle, userSolution);
        int score = isCorrect ? calculatePuzzleScore(puzzle) : 0;
        
        if (isCorrect) {
            totalPuzzlesCompleted++;
            totalPuzzleScore += score;
            puzzleTypeStats.put(puzzle.getType(), puzzleTypeStats.get(puzzle.getType()) + 1);
            
            // Move to completed puzzles
            completedPuzzles.add(new PuzzleHistory(puzzle, System.currentTimeMillis(), score));
            activePuzzles.remove(puzzleId);
        } else {
            totalPuzzlesFailed++;
        }
        
        String message = isCorrect ? "Puzzle solved correctly!" : "Incorrect solution. Try again.";
        return new PuzzleResult(isCorrect, message, score);
    }
    
    /**
     * Validate puzzle solution
     */
    private boolean validateSolution(EmailPuzzle puzzle, String userSolution) {
        switch (puzzle.getType()) {
            case CODE_BREAKING:
                return validateCodeBreaking(puzzle, userSolution);
            case PHISHING_DETECTION:
                return validatePhishingDetection(puzzle, userSolution);
            case INFORMATION_EXTRACTION:
                return validateInformationExtraction(puzzle, userSolution);
            case ATTACHMENT_PUZZLE:
                return validateAttachmentPuzzle(puzzle, userSolution);
            case EMAIL_FORMATTING:
                return validateFormatting(puzzle, userSolution);
            case SUBJECT_LINE:
                return validateSubjectLine(puzzle, userSolution);
            case WORD_SEARCH:
                return validateWordSearch(puzzle, userSolution);
            case ANAGRAM_SOLVER:
                return validateAnagram(puzzle, userSolution);
            case CRYPTOGRAM:
                return validateCryptogram(puzzle, userSolution);
            default:
                return false;
        }
    }
    
    /**
     * Calculate puzzle score
     */
    private int calculatePuzzleScore(EmailPuzzle puzzle) {
        int baseScore = puzzle.getDifficulty().getBaseScore();
        
        // Apply type multiplier
        double typeMultiplier = getPuzzleTypeMultiplier(puzzle.getType());
        
        // Apply time bonus (if completed quickly)
        double timeMultiplier = 1.0; // Would be calculated based on completion time
        
        return (int) (baseScore * typeMultiplier * timeMultiplier);
    }
    
    /**
     * Get puzzle type multiplier
     */
    private double getPuzzleTypeMultiplier(PuzzleType type) {
        switch (type) {
            case CODE_BREAKING:
            case CRYPTOGRAM:
                return 1.5;
            case PHISHING_DETECTION:
                return 1.3;
            case INFORMATION_EXTRACTION:
            case ATTACHMENT_PUZZLE:
                return 1.2;
            case EMAIL_FORMATTING:
            case SUBJECT_LINE:
                return 1.0;
            case WORD_SEARCH:
            case ANAGRAM_SOLVER:
                return 0.8;
            default:
                return 1.0;
        }
    }
    
    // Helper methods for puzzle generation
    
    private String generateSecretMessage(PuzzleDifficulty difficulty) {
        String[] messages = {
            "The meeting is at 3 PM",
            "Password is dragon123",
            "Server room needs maintenance",
            "Urgent backup required",
            "Security breach detected"
        };
        
        return messages[random.nextInt(messages.length)];
    }
    
    private String encodeMessage(String message, PuzzleDifficulty difficulty) {
        // Simple Caesar cipher for demonstration
        int shift = difficulty.getLevel() + 1;
        StringBuilder encoded = new StringBuilder();
        
        for (char c : message.toCharArray()) {
            if (Character.isLetter(c)) {
                char base = Character.isUpperCase(c) ? 'A' : 'a';
                encoded.append((char) ((c - base + shift) % 26 + base));
            } else {
                encoded.append(c);
            }
        }
        
        return encoded.toString();
    }
    
    private String generateCipherHint(PuzzleDifficulty difficulty) {
        switch (difficulty) {
            case EASY:
                return "Each letter is shifted by 2 positions";
            case MEDIUM:
                return "Try Caesar cipher with different shifts";
            case HARD:
                return "The key is related to the difficulty level";
            case EXPERT:
                return "Multiple encryption methods used";
            default:
                return "Look for patterns in the text";
        }
    }
    
    private String getCipherAlgorithm(PuzzleDifficulty difficulty) {
        switch (difficulty) {
            case EASY:
                return "Caesar Cipher";
            case MEDIUM:
                return "Substitution Cipher";
            case HARD:
                return "Vigenère Cipher";
            case EXPERT:
                return "Custom Algorithm";
            default:
                return "Unknown";
        }
    }
    
    private List<String> generatePhishingIndicators(PuzzleDifficulty difficulty) {
        List<String> indicators = new ArrayList<>();
        
        indicators.add("Urgent action required");
        indicators.add("Click here immediately");
        indicators.add("Verify your account");
        indicators.add("Suspicious sender domain");
        indicators.add("Generic greeting");
        
        if (difficulty.ordinal() >= PuzzleDifficulty.MEDIUM.ordinal()) {
            indicators.add("Misspelled company name");
            indicators.add("Threatening language");
        }
        
        if (difficulty.ordinal() >= PuzzleDifficulty.HARD.ordinal()) {
            indicators.add("Fake security alert");
            indicators.add("Unusual attachment type");
        }
        
        Collections.shuffle(indicators);
        return indicators.subList(0, Math.min(indicators.size(), difficulty.getLevel() + 2));
    }
    
    private List<String> generateLegitimateElements(PuzzleDifficulty difficulty) {
        List<String> elements = new ArrayList<>();
        
        elements.add("Professional signature");
        elements.add("Proper grammar");
        elements.add("Known sender domain");
        elements.add("Personalized greeting");
        elements.add("Clear business purpose");
        
        Collections.shuffle(elements);
        return elements.subList(0, Math.min(elements.size(), difficulty.getLevel() + 1));
    }
    
    // Validation methods for different puzzle types
    
    private boolean validateCodeBreaking(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.equalsIgnoreCase(correctSolution);
    }
    
    private boolean validatePhishingDetection(EmailPuzzle puzzle, String userSolution) {
        // User should list the phishing indicators
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.toLowerCase().contains("phishing") || 
               userSolution.toLowerCase().contains("suspicious");
    }
    
    private boolean validateInformationExtraction(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.toLowerCase().contains(correctSolution.toLowerCase());
    }
    
    private boolean validateAttachmentPuzzle(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.equalsIgnoreCase(correctSolution);
    }
    
    private boolean validateFormatting(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.toLowerCase().contains(correctSolution.toLowerCase());
    }
    
    private boolean validateSubjectLine(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.equalsIgnoreCase(correctSolution);
    }
    
    private boolean validateWordSearch(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.toLowerCase().contains(correctSolution.toLowerCase());
    }
    
    private boolean validateAnagram(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.equalsIgnoreCase(correctSolution);
    }
    
    private boolean validateCryptogram(EmailPuzzle puzzle, String userSolution) {
        String correctSolution = (String) puzzle.getSolution();
        return userSolution.equalsIgnoreCase(correctSolution);
    }
    
    // Placeholder methods for complex puzzle generation
    private List<String> generateTargetInformation(PuzzleDifficulty difficulty) { 
        return Arrays.asList("meeting time", "phone number", "address"); 
    }
    
    private String embedInformationInEmail(String content, List<String> info) { 
        return content + " Meeting at 3 PM, call 555-1234, visit 123 Main St."; 
    }
    
    private List<String> generateExtractionHints(PuzzleDifficulty difficulty) { 
        return Arrays.asList("Look for times", "Find contact info"); 
    }
    
    private String generateAttachmentPuzzleType(PuzzleDifficulty difficulty) { 
        return "pattern"; 
    }
    
    private String generateVisualPattern(PuzzleDifficulty difficulty) { 
        return "○△○□△○△□"; 
    }
    
    private String generatePatternSolution(PuzzleDifficulty difficulty) { 
        return "○△○□"; 
    }
    
    private List<Integer> generateNumberSequence(PuzzleDifficulty difficulty) { 
        return Arrays.asList(2, 4, 8, 16); 
    }
    
    private Integer generateNextInSequence(PuzzleDifficulty difficulty) { 
        return 32; 
    }
    
    private String generateRiddle(PuzzleDifficulty difficulty) { 
        return "I have cities but no houses. What am I?"; 
    }
    
    private String generateRiddleAnswer(PuzzleDifficulty difficulty) { 
        return "map"; 
    }
    
    private List<String> generateUnformattedText(PuzzleDifficulty difficulty) { 
        return Arrays.asList("dear sir", "no punctuation", "all lowercase"); 
    }
    
    private List<String> generateCorrectFormat(List<String> unformatted) { 
        return Arrays.asList("Dear Sir,", "Proper punctuation.", "All lowercase."); 
    }
    
    private List<String> getFormattingRules(PuzzleDifficulty difficulty) { 
        return Arrays.asList("Use proper salutation", "Add punctuation"); 
    }
    
    private String generateOptimalSubject(String content, PuzzleDifficulty difficulty) { 
        return "Meeting Schedule Update"; 
    }
    
    private List<String> generateSubjectOptions(String content, String best, PuzzleDifficulty difficulty) { 
        return Arrays.asList(best, "Meeting", "Update", "Hello"); 
    }
    
    private List<String> getSubjectEvaluationCriteria() { 
        return Arrays.asList("Clarity", "Relevance", "Professionalism"); 
    }
    
    private List<String> generateTargetWords(Email email, PuzzleDifficulty difficulty) { 
        return Arrays.asList("urgent", "meeting", "report"); 
    }
    
    private char[][] generateWordGrid(List<String> words, PuzzleDifficulty difficulty) { 
        return new char[10][10]; // Simplified 
    }
    
    private int getGridSize(PuzzleDifficulty difficulty) { 
        return 10; 
    }
    
    private String generateTargetPhrase(PuzzleDifficulty difficulty) { 
        return "email response"; 
    }
    
    private String scramblePhrase(String phrase) { 
        return "response email"; 
    }
    
    private String generateAnagramHint(String phrase, PuzzleDifficulty difficulty) { 
        return "Two words related to communication"; 
    }
    
    private String generateCryptogramMessage(PuzzleDifficulty difficulty) { 
        return "Send report today"; 
    }
    
    private String createCryptogram(String message) { 
        return "Vhf gurprz gbqnl"; // Simple ROT13 
    }
    
    private String generateFrequencyHint(String message) { 
        return "E is the most common letter"; 
    }
    
    private String generatePatternHint(String message) { 
        return "Look for repeated patterns"; 
    }
    
    /**
     * Get puzzle statistics
     */
    public PuzzleStats getPuzzleStats() {
        return new PuzzleStats(totalPuzzlesCompleted, totalPuzzlesFailed, totalPuzzleScore, 
                             puzzleTypeStats, activePuzzles.size());
    }
    
    /**
     * Get active puzzles count
     */
    public int getActivePuzzlesCount() {
        return activePuzzles.size();
    }
    
    // Inner classes
    
    /**
     * Email puzzle data structure
     */
    public static class EmailPuzzle {
        private final PuzzleType type;
        private final PuzzleDifficulty difficulty;
        private final Map<String, Object> puzzleData;
        private final Object solution;
        private final long creationTime;
        
        public EmailPuzzle(PuzzleType type, PuzzleDifficulty difficulty, Map<String, Object> puzzleData, 
                          Object solution) {
            this.type = type;
            this.difficulty = difficulty;
            this.puzzleData = puzzleData;
            this.solution = solution;
            this.creationTime = System.currentTimeMillis();
        }
        
        // Getters
        public PuzzleType getType() { return type; }
        public PuzzleDifficulty getDifficulty() { return difficulty; }
        public Map<String, Object> getPuzzleData() { return puzzleData; }
        public Object getSolution() { return solution; }
        public long getCreationTime() { return creationTime; }
    }
    
    /**
     * Puzzle result
     */
    public static class PuzzleResult {
        private final boolean success;
        private final String message;
        private final int score;
        
        public PuzzleResult(boolean success, String message, int score) {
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
     * Puzzle history
     */
    private static class PuzzleHistory {
        private final EmailPuzzle puzzle;
        private final long completionTime;
        private final int score;
        
        public PuzzleHistory(EmailPuzzle puzzle, long completionTime, int score) {
            this.puzzle = puzzle;
            this.completionTime = completionTime;
            this.score = score;
        }
        
        // Getters
        public EmailPuzzle getPuzzle() { return puzzle; }
        public long getCompletionTime() { return completionTime; }
        public int getScore() { return score; }
    }
    
    /**
     * Puzzle statistics
     */
    public static class PuzzleStats {
        private final int completed;
        private final int failed;
        private final long totalScore;
        private final Map<PuzzleType, Integer> typeStats;
        private final int activePuzzles;
        
        public PuzzleStats(int completed, int failed, long totalScore, 
                          Map<PuzzleType, Integer> typeStats, int activePuzzles) {
            this.completed = completed;
            this.failed = failed;
            this.totalScore = totalScore;
            this.typeStats = typeStats;
            this.activePuzzles = activePuzzles;
        }
        
        // Getters
        public int getCompleted() { return completed; }
        public int getFailed() { return failed; }
        public long getTotalScore() { return totalScore; }
        public Map<PuzzleType, Integer> getTypeStats() { return typeStats; }
        public int getActivePuzzles() { return activePuzzles; }
    }
}
