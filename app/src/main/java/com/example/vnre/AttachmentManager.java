package com.example.vnre;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/**
 * Enhanced attachment management and preview system including:
 * - Attachment preview functionality
 * - Batch attachment checking
 * - Download attachments to device storage
 * - Attachment scanner for malicious files
 * - Attachment mini-games
 * - Attachment organization
 */
public class AttachmentManager {
    
    // Attachment types
    public enum AttachmentType {
        DOCUMENT("Document", ".pdf,.doc,.docx,.txt,.rtf", "Document files"),
        IMAGE("Image", ".jpg,.jpeg,.png,.gif,.bmp,.webp", "Image files"),
        VIDEO("Video", ".mp4,.avi,.mov,.wmv,.flv,.webm", "Video files"),
        AUDIO("Audio", ".mp3,.wav,.ogg,.flac,.aac", "Audio files"),
        ARCHIVE("Archive", ".zip,.rar,.7z,.tar,.gz", "Archive files"),
        SPREADSHEET("Spreadsheet", ".xls,.xlsx,.csv", "Spreadsheet files"),
        PRESENTATION("Presentation", ".ppt,.pptx", "Presentation files"),
        EXECUTABLE("Executable", ".exe,.msi,.app,.deb,.rpm", "Executable files"),
        UNKNOWN("Unknown", "", "Unknown file type");
        
        private final String name;
        private final String extensions;
        private final String description;
        
        AttachmentType(String name, String extensions, String description) {
            this.name = name;
            this.extensions = extensions;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getExtensions() { return extensions; }
        public String getDescription() { return description; }
        
        public static AttachmentType fromExtension(String extension) {
            String ext = extension.toLowerCase();
            for (AttachmentType type : values()) {
                if (type.extensions.contains(ext)) {
                    return type;
                }
            }
            return UNKNOWN;
        }
    }
    
    // Attachment security levels
    public enum SecurityLevel {
        SAFE("Safe", "No threats detected"),
        SUSPICIOUS("Suspicious", "Potential threats detected"),
        DANGEROUS("Dangerous", "Malicious content detected"),
        UNKNOWN("Unknown", "Not yet scanned");
        
        private final String name;
        private final String description;
        
        SecurityLevel(String name, String description) {
            this.name = name;
            this.description = description;
        }
        
        public String getName() { return name; }
        public String getDescription() { return description; }
    }
    
    // Attachment data
    public static class EmailAttachment {
        private final String id;
        private final String fileName;
        private final String fileType;
        private final long fileSize;
        private final AttachmentType type;
        private final SecurityLevel securityLevel;
        private final boolean isChecked;
        private final boolean isDownloaded;
        private final Map<String, Object> metadata;
        
        public EmailAttachment(String id, String fileName, String fileType, long fileSize,
                             AttachmentType type, SecurityLevel securityLevel, boolean isChecked, boolean isDownloaded) {
            this.id = id;
            this.fileName = fileName;
            this.fileType = fileType;
            this.fileSize = fileSize;
            this.type = type;
            this.securityLevel = securityLevel;
            this.isChecked = isChecked;
            this.isDownloaded = isDownloaded;
            this.metadata = new HashMap<>();
        }
        
        // Getters
        public String getId() { return id; }
        public String getFileName() { return fileName; }
        public String getFileType() { return fileType; }
        public long getFileSize() { return fileSize; }
        public AttachmentType getType() { return type; }
        public SecurityLevel getSecurityLevel() { return securityLevel; }
        public boolean isChecked() { return isChecked; }
        public boolean isDownloaded() { return isDownloaded; }
        public Map<String, Object> getMetadata() { return metadata; }
    }
    
    // Attachment mini-game
    public static class AttachmentMiniGame {
        private final String id;
        private final String name;
        private final String description;
        private final AttachmentType requiredType;
        private final int difficulty;
        private final Map<String, Object> gameData;
        
        public AttachmentMiniGame(String id, String name, String description, 
                                AttachmentType requiredType, int difficulty, Map<String, Object> gameData) {
            this.id = id;
            this.name = name;
            this.description = description;
            this.requiredType = requiredType;
            this.difficulty = difficulty;
            this.gameData = gameData;
        }
        
        // Getters
        public String getId() { return id; }
        public String getName() { return name; }
        public String getDescription() { return description; }
        public AttachmentType getRequiredType() { return requiredType; }
        public int getDifficulty() { return difficulty; }
        public Map<String, Object> getGameData() { return gameData; }
    }
    
    // Current state
    private Map<String, EmailAttachment> attachments = new HashMap<>();
    private List<AttachmentMiniGame> miniGames = new ArrayList<>();
    private Map<String, SecurityLevel> securityScanResults = new HashMap<>();
    private List<String> downloadedAttachments = new ArrayList<>();
    private List<String> checkedAttachments = new ArrayList<>();
    
    // Statistics
    private int totalAttachmentsProcessed = 0;
    private int maliciousAttachmentsBlocked = 0;
    private int safeAttachmentsDownloaded = 0;
    private int miniGamesCompleted = 0;
    
    private Random random = new Random();
    
    public AttachmentManager() {
        initializeMiniGames();
    }
    
    /**
     * Initialize attachment mini-games
     */
    private void initializeMiniGames() {
        // Pattern recognition game
        miniGames.add(new AttachmentMiniGame(
            "pattern_recognition",
            "Pattern Recognition",
            "Identify the correct pattern in the image attachment",
            AttachmentType.IMAGE,
            2,
            Map.of("pattern", "○△○□△○△□", "solution", "○△○□")
        ));
        
        // Document puzzle game
        miniGames.add(new AttachmentMiniGame(
            "document_puzzle",
            "Document Puzzle",
            "Solve the puzzle hidden in the document",
            AttachmentType.DOCUMENT,
            3,
            Map.of("puzzle", "Find the hidden code: 123-456-789", "answer", "123456789")
        ));
        
        // Archive extraction game
        miniGames.add(new AttachmentMiniGame(
            "archive_extraction",
            "Archive Extraction",
            "Extract the correct file from the archive",
            AttachmentType.ARCHIVE,
            2,
            Map.of("files", Arrays.asList("report.pdf", "image.jpg", "data.csv"), "correct", "report.pdf")
        ));
        
        // Spreadsheet analysis game
        miniGames.add(new AttachmentMiniGame(
            "spreadsheet_analysis",
            "Spreadsheet Analysis",
            "Find the correct value in the spreadsheet",
            AttachmentType.SPREADSHEET,
            3,
            Map.of("data", Arrays.asList(100, 250, 180, 320, 150), "target", 250)
        ));
    }
    
    /**
     * Create attachment for email
     */
    public EmailAttachment createAttachment(String emailId) {
        String attachmentId = "att_" + emailId + "_" + System.currentTimeMillis();
        
        // Generate random attachment properties
        AttachmentType type = generateRandomAttachmentType();
        String fileName = generateFileName(type);
        String fileType = getFileExtension(type);
        long fileSize = generateFileSize(type);
        SecurityLevel securityLevel = generateSecurityLevel(type);
        
        EmailAttachment attachment = new EmailAttachment(
            attachmentId, fileName, fileType, fileSize, type, securityLevel, false, false
        );
        
        // Add metadata
        attachment.getMetadata().put("emailId", emailId);
        attachment.getMetadata().put("createdTime", System.currentTimeMillis());
        attachment.getMetadata().put("scanRequired", securityLevel != SecurityLevel.SAFE);
        
        attachments.put(attachmentId, attachment);
        totalAttachmentsProcessed++;
        
        return attachment;
    }
    
    /**
     * Generate random attachment type
     */
    private AttachmentType generateRandomAttachmentType() {
        AttachmentType[] types = {
            AttachmentType.DOCUMENT, AttachmentType.IMAGE, AttachmentType.SPREADSHEET,
            AttachmentType.PRESENTATION, AttachmentType.ARCHIVE
        };
        
        return types[random.nextInt(types.length)];
    }
    
    /**
     * Generate file name for attachment type
     */
    private String generateFileName(AttachmentType type) {
        String[] documentNames = {"report", "proposal", "contract", "invoice", "memo"};
        String[] imageNames = {"screenshot", "photo", "diagram", "chart", "logo"};
        String[] spreadsheetNames = {"data", "budget", "analysis", "report", "summary"};
        String[] presentationNames = {"slides", "presentation", "deck", "overview", "proposal"};
        String[] archiveNames = {"backup", "package", "bundle", "collection", "files"};
        
        String[] names;
        switch (type) {
            case DOCUMENT:
                names = documentNames;
                break;
            case IMAGE:
                names = imageNames;
                break;
            case SPREADSHEET:
                names = spreadsheetNames;
                break;
            case PRESENTATION:
                names = presentationNames;
                break;
            case ARCHIVE:
                names = archiveNames;
                break;
            default:
                names = documentNames;
        }
        
        String baseName = names[random.nextInt(names.length)];
        int number = random.nextInt(100) + 1;
        return baseName + "_" + number;
    }
    
    /**
     * Get file extension for attachment type
     */
    private String getFileExtension(AttachmentType type) {
        switch (type) {
            case DOCUMENT:
                return random.nextBoolean() ? ".pdf" : ".docx";
            case IMAGE:
                return random.nextBoolean() ? ".png" : ".jpg";
            case SPREADSHEET:
                return random.nextBoolean() ? ".xlsx" : ".csv";
            case PRESENTATION:
                return ".pptx";
            case ARCHIVE:
                return ".zip";
            default:
                return ".txt";
        }
    }
    
    /**
     * Generate file size for attachment type
     */
    private long generateFileSize(AttachmentType type) {
        switch (type) {
            case DOCUMENT:
                return (long) (random.nextInt(5000) + 1000) * 1024; // 1MB - 5MB
            case IMAGE:
                return (long) (random.nextInt(2000) + 500) * 1024; // 500KB - 2MB
            case SPREADSHEET:
                return (long) (random.nextInt(1000) + 200) * 1024; // 200KB - 1MB
            case PRESENTATION:
                return (long) (random.nextInt(3000) + 1000) * 1024; // 1MB - 3MB
            case ARCHIVE:
                return (long) (random.nextInt(10000) + 2000) * 1024; // 2MB - 10MB
            default:
                return (long) (random.nextInt(1000) + 100) * 1024; // 100KB - 1MB
        }
    }
    
    /**
     * Generate security level for attachment type
     */
    private SecurityLevel generateSecurityLevel(AttachmentType type) {
        // Most attachments are safe, with occasional suspicious ones
        int roll = random.nextInt(100);
        
        if (roll < 70) {
            return SecurityLevel.SAFE;
        } else if (roll < 90) {
            return SecurityLevel.SUSPICIOUS;
        } else if (roll < 98) {
            return SecurityLevel.DANGEROUS;
        } else {
            return SecurityLevel.UNKNOWN;
        }
    }
    
    /**
     * Scan attachment for security threats
     */
    public SecurityLevel scanAttachment(String attachmentId) {
        EmailAttachment attachment = attachments.get(attachmentId);
        if (attachment == null) {
            return SecurityLevel.UNKNOWN;
        }
        
        SecurityLevel scanResult = performSecurityScan(attachment);
        securityScanResults.put(attachmentId, scanResult);
        
        // Update attachment security level
        EmailAttachment updatedAttachment = new EmailAttachment(
            attachment.getId(), attachment.getFileName(), attachment.getFileType(),
            attachment.getFileSize(), attachment.getType(), scanResult,
            attachment.isChecked(), attachment.isDownloaded()
        );
        updatedAttachment.getMetadata().putAll(attachment.getMetadata());
        attachments.put(attachmentId, updatedAttachment);
        
        return scanResult;
    }
    
    /**
     * Perform security scan
     */
    private SecurityLevel performSecurityScan(EmailAttachment attachment) {
        // Simulate security scanning
        if (attachment.getSecurityLevel() == SecurityLevel.DANGEROUS) {
            maliciousAttachmentsBlocked++;
            return SecurityLevel.DANGEROUS;
        }
        
        if (attachment.getSecurityLevel() == SecurityLevel.SUSPICIOUS) {
            // Additional checks for suspicious files
            if (attachment.getType() == AttachmentType.EXECUTABLE) {
                return SecurityLevel.DANGEROUS;
            }
            
            if (attachment.getFileSize() > 10 * 1024 * 1024) { // > 10MB
                return SecurityLevel.SUSPICIOUS;
            }
        }
        
        return SecurityLevel.SAFE;
    }
    
    /**
     * Check attachment
     */
    public boolean checkAttachment(String attachmentId) {
        EmailAttachment attachment = attachments.get(attachmentId);
        if (attachment == null) {
            return false;
        }
        
        // Scan if not already scanned
        if (!securityScanResults.containsKey(attachmentId)) {
            scanAttachment(attachmentId);
        }
        
        SecurityLevel securityLevel = securityScanResults.get(attachmentId);
        
        // Only allow checking safe attachments
        if (securityLevel == SecurityLevel.SAFE) {
            checkedAttachments.add(attachmentId);
            
            // Update attachment
            EmailAttachment updatedAttachment = new EmailAttachment(
                attachment.getId(), attachment.getFileName(), attachment.getFileType(),
                attachment.getFileSize(), attachment.getType(), attachment.getSecurityLevel(),
                true, attachment.isDownloaded()
            );
            updatedAttachment.getMetadata().putAll(attachment.getMetadata());
            attachments.put(attachmentId, updatedAttachment);
            
            return true;
        }
        
        return false;
    }
    
    /**
     * Download attachment
     */
    public boolean downloadAttachment(String attachmentId) {
        EmailAttachment attachment = attachments.get(attachmentId);
        if (attachment == null) {
            return false;
        }
        
        // Must be checked first
        if (!attachment.isChecked()) {
            return false;
        }
        
        // Only download safe attachments
        if (attachment.getSecurityLevel() == SecurityLevel.SAFE) {
            downloadedAttachments.add(attachmentId);
            safeAttachmentsDownloaded++;
            
            // Update attachment
            EmailAttachment updatedAttachment = new EmailAttachment(
                attachment.getId(), attachment.getFileName(), attachment.getFileType(),
                attachment.getFileSize(), attachment.getType(), attachment.getSecurityLevel(),
                attachment.isChecked(), true
            );
            updatedAttachment.getMetadata().putAll(attachment.getMetadata());
            attachments.put(attachmentId, updatedAttachment);
            
            return true;
        }
        
        return false;
    }
    
    /**
     * Batch check attachments
     */
    public Map<String, Boolean> batchCheckAttachments(List<String> attachmentIds) {
        Map<String, Boolean> results = new HashMap<>();
        
        for (String attachmentId : attachmentIds) {
            results.put(attachmentId, checkAttachment(attachmentId));
        }
        
        return results;
    }
    
    /**
     * Get attachment preview
     */
    public AttachmentPreview getAttachmentPreview(String attachmentId) {
        EmailAttachment attachment = attachments.get(attachmentId);
        if (attachment == null) {
            return null;
        }
        
        return generatePreview(attachment);
    }
    
    /**
     * Generate attachment preview
     */
    private AttachmentPreview generatePreview(EmailAttachment attachment) {
        String previewText = generatePreviewText(attachment);
        boolean hasMiniGame = hasMiniGame(attachment);
        
        return new AttachmentPreview(
            attachment.getId(),
            attachment.getFileName(),
            attachment.getType(),
            attachment.getFileSize(),
            attachment.getSecurityLevel(),
            previewText,
            hasMiniGame
        );
    }
    
    /**
     * Generate preview text for attachment
     */
    private String generatePreviewText(EmailAttachment attachment) {
        switch (attachment.getType()) {
            case DOCUMENT:
                return "Document preview: " + attachment.getFileName() + "\n" +
                       "This appears to be a " + getFileTypeDescription(attachment.getFileType()) + 
                       " document. Content preview would show the first few lines.";
                       
            case IMAGE:
                return "Image preview: " + attachment.getFileName() + "\n" +
                       "Image file (" + formatFileSize(attachment.getFileSize()) + "). " +
                       "Preview would show a thumbnail of the image.";
                       
            case SPREADSHEET:
                return "Spreadsheet preview: " + attachment.getFileName() + "\n" +
                       "Contains " + (random.nextInt(100) + 10) + " rows of data. " +
                       "Preview would show the first few rows and columns.";
                       
            case PRESENTATION:
                return "Presentation preview: " + attachment.getFileName() + "\n" +
                       "Contains " + (random.nextInt(20) + 5) + " slides. " +
                       "Preview would show slide thumbnails.";
                       
            case ARCHIVE:
                return "Archive preview: " + attachment.getFileName() + "\n" +
                       "Contains " + (random.nextInt(50) + 5) + " files. " +
                       "Preview would show the file list.";
                       
            default:
                return "File preview: " + attachment.getFileName() + "\n" +
                       "File type: " + attachment.getType().getName() + " (" + 
                       formatFileSize(attachment.getFileSize()) + ")";
        }
    }
    
    /**
     * Check if attachment has mini-game
     */
    private boolean hasMiniGame(EmailAttachment attachment) {
        for (AttachmentMiniGame game : miniGames) {
            if (game.getRequiredType() == attachment.getType()) {
                return true;
            }
        }
        return false;
    }
    
    /**
     * Get mini-game for attachment
     */
    public AttachmentMiniGame getMiniGame(String attachmentId) {
        EmailAttachment attachment = attachments.get(attachmentId);
        if (attachment == null) {
            return null;
        }
        
        for (AttachmentMiniGame game : miniGames) {
            if (game.getRequiredType() == attachment.getType()) {
                return game;
            }
        }
        
        return null;
    }
    
    /**
     * Complete mini-game
     */
    public boolean completeMiniGame(String attachmentId, String solution) {
        AttachmentMiniGame game = getMiniGame(attachmentId);
        if (game == null) {
            return false;
        }
        
        String correctSolution = (String) game.getGameData().get("answer");
        if (correctSolution == null) {
            correctSolution = (String) game.getGameData().get("solution");
        }
        
        boolean success = solution != null && solution.equalsIgnoreCase(correctSolution);
        
        if (success) {
            miniGamesCompleted++;
            // Award bonus or unlock content
        }
        
        return success;
    }
    
    /**
     * Get attachment statistics
     */
    public AttachmentStats getAttachmentStats() {
        Map<AttachmentType, Integer> typeCounts = new HashMap<>();
        Map<SecurityLevel, Integer> securityCounts = new HashMap<>();
        
        for (EmailAttachment attachment : attachments.values()) {
            typeCounts.put(attachment.getType(), typeCounts.getOrDefault(attachment.getType(), 0) + 1);
            securityCounts.put(attachment.getSecurityLevel(), 
                              securityCounts.getOrDefault(attachment.getSecurityLevel(), 0) + 1);
        }
        
        return new AttachmentStats(
            totalAttachmentsProcessed,
            maliciousAttachmentsBlocked,
            safeAttachmentsDownloaded,
            miniGamesCompleted,
            typeCounts,
            securityCounts,
            checkedAttachments.size(),
            downloadedAttachments.size()
        );
    }
    
    /**
     * Helper methods
     */
    private String getFileTypeDescription(String extension) {
        switch (extension) {
            case ".pdf":
                return "PDF document";
            case ".docx":
            case ".doc":
                return "Word document";
            case ".xlsx":
            case ".xls":
                return "Excel spreadsheet";
            case ".pptx":
            case ".ppt":
                return "PowerPoint presentation";
            default:
                return "document file";
        }
    }
    
    private String formatFileSize(long size) {
        if (size < 1024) {
            return size + " B";
        } else if (size < 1024 * 1024) {
            return (size / 1024) + " KB";
        } else {
            return (size / (1024 * 1024)) + " MB";
        }
    }
    
    // Inner classes
    
    /**
     * Attachment preview
     */
    public static class AttachmentPreview {
        private final String id;
        private final String fileName;
        private final AttachmentType type;
        private final long fileSize;
        private final SecurityLevel securityLevel;
        private final String previewText;
        private final boolean hasMiniGame;
        
        public AttachmentPreview(String id, String fileName, AttachmentType type, long fileSize,
                               SecurityLevel securityLevel, String previewText, boolean hasMiniGame) {
            this.id = id;
            this.fileName = fileName;
            this.type = type;
            this.fileSize = fileSize;
            this.securityLevel = securityLevel;
            this.previewText = previewText;
            this.hasMiniGame = hasMiniGame;
        }
        
        // Getters
        public String getId() { return id; }
        public String getFileName() { return fileName; }
        public AttachmentType getType() { return type; }
        public long getFileSize() { return fileSize; }
        public SecurityLevel getSecurityLevel() { return securityLevel; }
        public String getPreviewText() { return previewText; }
        public boolean hasMiniGame() { return hasMiniGame; }
    }
    
    /**
     * Attachment statistics
     */
    public static class AttachmentStats {
        private final int totalProcessed;
        private final int maliciousBlocked;
        private final int safeDownloaded;
        private final int miniGamesCompleted;
        private final Map<AttachmentType, Integer> typeCounts;
        private final Map<SecurityLevel, Integer> securityCounts;
        private final int checkedCount;
        private final int downloadedCount;
        
        public AttachmentStats(int totalProcessed, int maliciousBlocked, int safeDownloaded,
                              int miniGamesCompleted, Map<AttachmentType, Integer> typeCounts,
                              Map<SecurityLevel, Integer> securityCounts, int checkedCount, int downloadedCount) {
            this.totalProcessed = totalProcessed;
            this.maliciousBlocked = maliciousBlocked;
            this.safeDownloaded = safeDownloaded;
            this.miniGamesCompleted = miniGamesCompleted;
            this.typeCounts = typeCounts;
            this.securityCounts = securityCounts;
            this.checkedCount = checkedCount;
            this.downloadedCount = downloadedCount;
        }
        
        // Getters
        public int getTotalProcessed() { return totalProcessed; }
        public int getMaliciousBlocked() { return maliciousBlocked; }
        public int getSafeDownloaded() { return safeDownloaded; }
        public int getMiniGamesCompleted() { return miniGamesCompleted; }
        public Map<AttachmentType, Integer> getTypeCounts() { return typeCounts; }
        public Map<SecurityLevel, Integer> getSecurityCounts() { return securityCounts; }
        public int getCheckedCount() { return checkedCount; }
        public int getDownloadedCount() { return downloadedCount; }
    }
}
