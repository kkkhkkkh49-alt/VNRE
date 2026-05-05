package com.example.vnre;

import java.io.Serializable;

/**
 * Email POJO (Plain Old Java Object)
 * Represents a single email in the inbox that needs to be responded to.
 * Follows Object-Oriented Principles: Encapsulation through private fields with getters.
 * 
 * Enhanced to support attachments, urgency levels, phishing detection, email chains, and spam types.
 * Implements Serializable for passing between activities.
 * 
 * @author VNRE Game Development Team
 * @version 2.0
 */
public class Email implements Serializable {

    // Email Type Enum for categorization
    public enum EmailType {
        NORMAL,
        PHISHING,
        SPAM,
        URGENT,
        CHAIN
    }

    // Urgency Level Enum
    public enum UrgencyLevel {
        LOW,
        MEDIUM,
        HIGH,
        CRITICAL
    }

    // Attachment Type Enum
    public enum AttachmentType {
        NONE,
        DOCUMENT,
        IMAGE,
        ARCHIVE,
        EXECUTABLE
    }

    // Private fields for encapsulation
    private String sender;
    private String subject;
    private String content;
    private String aiPrompt;  // The prompt to send to AI for auto-reply
    private boolean isResponded;
    private String response;  // The response sent (manual or AI-generated)
    
    // New fields for enhanced email features
    private EmailType emailType;
    private UrgencyLevel urgency;
    private AttachmentType attachmentType;
    private boolean hasAttachment;
    private boolean attachmentChecked;  // Whether player checked the attachment
    private long attachmentSize;  // Size of attachment in bytes
    private long receivedDate;  // Timestamp when email was received
    private EmailChainManager.EmailTone tone;  // Email tone for chain management
    private String chainId;  // Chain ID for email chain management
    private String id;  // Unique email identifier
    private boolean isRead;  // Whether email has been read
    private boolean isPhishing;  // Whether this is a phishing email
    private boolean phishingDetected;  // Whether player detected the phishing
    private boolean isSpam;  // Whether this is spam
    private boolean spamIdentified;  // Whether player identified as spam
    private boolean isUrgent;  // Whether this has time pressure
    private float timeLimitMinutes;  // Time limit in minutes for urgent emails
    private float timeRemainingMinutes;  // Remaining time for urgent emails
    private boolean isEmailChain;  // Whether this is part of an email chain
    private int chainIndex;  // Position in the chain (0-based)
    private int chainLength;  // Total length of the chain
    private int penaltyAmount;  // Penalty if not handled correctly
    private int timeWasteMinutes;  // Time wasted if spam is opened

    /**
     * Default constructor for creating empty emails
     */
    public Email() {
        this.sender = "";
        this.subject = "";
        this.content = "";
        this.aiPrompt = "";
        this.isResponded = false;
        this.response = "";
        
        // Initialize new fields with default values
        this.emailType = EmailType.NORMAL;
        this.urgency = UrgencyLevel.LOW;
        this.attachmentType = AttachmentType.NONE;
        this.hasAttachment = false;
        this.attachmentChecked = false;
        this.attachmentSize = 0;
        this.receivedDate = System.currentTimeMillis();
        this.tone = null;
        this.chainId = null;
        this.id = "email_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
        this.isRead = false;
        this.isPhishing = false;
        this.phishingDetected = false;
        this.isSpam = false;
        this.spamIdentified = false;
        this.isUrgent = false;
        this.timeLimitMinutes = 0;
        this.timeRemainingMinutes = 0;
        this.isEmailChain = false;
        this.chainIndex = 0;
        this.chainLength = 1;
        this.penaltyAmount = 0;
        this.timeWasteMinutes = 0;
    }

    /**
     * Parameterized constructor for email creation
     * 
     * @param sender The sender's name
     * @param subject The email subject
     * @param content The email body content
     * @param aiPrompt The prompt for AI auto-reply generation
     */
    public Email(String sender, String subject, String content, String aiPrompt) {
        this.sender = sender;
        this.subject = subject;
        this.content = content;
        this.aiPrompt = aiPrompt;
        this.isResponded = false;
        this.response = "";
        
        // Initialize new fields with default values
        this.emailType = EmailType.NORMAL;
        this.urgency = UrgencyLevel.LOW;
        this.attachmentType = AttachmentType.NONE;
        this.hasAttachment = false;
        this.attachmentChecked = false;
        this.attachmentSize = 0;
        this.receivedDate = System.currentTimeMillis();
        this.tone = null;
        this.chainId = null;
        this.id = "email_" + System.currentTimeMillis() + "_" + (int)(Math.random() * 1000);
        this.isRead = false;
        this.isPhishing = false;
        this.phishingDetected = false;
        this.isSpam = false;
        this.spamIdentified = false;
        this.isUrgent = false;
        this.timeLimitMinutes = 0;
        this.timeRemainingMinutes = 0;
        this.isEmailChain = false;
        this.chainIndex = 0;
        this.chainLength = 1;
        this.penaltyAmount = 0;
        this.timeWasteMinutes = 0;
    }

    // Getters (Encapsulation principle - read-only access to private fields)
    
    /**
     * @return The sender's name
     */
    public String getSender() {
        return sender;
    }

    /**
     * @return The email subject
     */
    public String getSubject() {
        return subject;
    }

    /**
     * @return The email body content
     */
    public String getContent() {
        return content;
    }

    /**
     * @return The AI prompt for auto-reply generation
     */
    public String getAiPrompt() {
        return aiPrompt;
    }

    /**
     * @return Whether the email has been responded to
     */
    public boolean isResponded() {
        return isResponded;
    }

    /**
     * @return The response that was sent
     */
    public String getResponse() {
        return response;
    }

    // Setters (Controlled modification of private fields)
    
    /**
     * @param sender The new sender name
     */
    public void setSender(String sender) {
        this.sender = sender;
    }

    /**
     * @param subject The new subject
     */
    public void setSubject(String subject) {
        this.subject = subject;
    }

    /**
     * @param content The new content
     */
    public void setContent(String content) {
        this.content = content;
    }

    /**
     * @param aiPrompt The new AI prompt
     */
    public void setAiPrompt(String aiPrompt) {
        this.aiPrompt = aiPrompt;
    }

    /**
     * @param responded The new responded status
     */
    public void setResponded(boolean responded) {
        isResponded = responded;
    }

    /**
     * @param response The new response
     */
    public void setResponse(String response) {
        this.response = response;
    }

    /**
     * Override toString() for debugging purposes
     * @return String representation of the email
     */
    @Override
    public String toString() {
        return "Email{" +
                "sender='" + sender + '\'' +
                ", subject='" + subject + '\'' +
                ", content='" + content + '\'' +
                ", aiPrompt='" + aiPrompt + '\'' +
                ", isResponded=" + isResponded +
                ", response='" + response + '\'' +
                ", emailType=" + emailType +
                ", urgency=" + urgency +
                ", hasAttachment=" + hasAttachment +
                ", attachmentType=" + attachmentType +
                ", isPhishing=" + isPhishing +
                ", isSpam=" + isSpam +
                ", isUrgent=" + isUrgent +
                ", timeLimitMinutes=" + timeLimitMinutes +
                ", isEmailChain=" + isEmailChain +
                ", chainIndex=" + chainIndex +
                ", chainLength=" + chainLength +
                ", penaltyAmount=" + penaltyAmount +
                ", timeWasteMinutes=" + timeWasteMinutes +
                '}';
    }

    // ========== NEW GETTERS AND SETTERS FOR ENHANCED FEATURES ==========

    public EmailType getEmailType() {
        return emailType;
    }

    public void setEmailType(EmailType emailType) {
        this.emailType = emailType;
    }

    public UrgencyLevel getUrgency() {
        return urgency;
    }

    public void setUrgency(UrgencyLevel urgency) {
        this.urgency = urgency;
    }

    public AttachmentType getAttachmentType() {
        return attachmentType;
    }

    public void setAttachmentType(AttachmentType attachmentType) {
        this.attachmentType = attachmentType;
    }

    public boolean hasAttachment() {
        return hasAttachment;
    }

    public void setHasAttachment(boolean hasAttachment) {
        this.hasAttachment = hasAttachment;
    }

    public boolean isAttachmentChecked() {
        return attachmentChecked;
    }

    public void setAttachmentChecked(boolean attachmentChecked) {
        this.attachmentChecked = attachmentChecked;
    }

    public boolean isPhishing() {
        return isPhishing;
    }

    public void setPhishing(boolean phishing) {
        isPhishing = phishing;
    }

    public boolean isPhishingDetected() {
        return phishingDetected;
    }

    public void setPhishingDetected(boolean phishingDetected) {
        this.phishingDetected = phishingDetected;
    }

    public boolean isSpam() {
        return isSpam;
    }

    public void setSpam(boolean spam) {
        isSpam = spam;
    }

    public boolean isSpamIdentified() {
        return spamIdentified;
    }

    public void setSpamIdentified(boolean spamIdentified) {
        this.spamIdentified = spamIdentified;
    }

    public boolean isUrgent() {
        return isUrgent;
    }

    public void setUrgent(boolean urgent) {
        isUrgent = urgent;
    }

    public float getTimeLimitMinutes() {
        return timeLimitMinutes;
    }

    public void setTimeLimitMinutes(float timeLimitMinutes) {
        this.timeLimitMinutes = timeLimitMinutes;
        this.timeRemainingMinutes = timeLimitMinutes;
    }

    public float getTimeRemainingMinutes() {
        return timeRemainingMinutes;
    }

    public void setTimeRemainingMinutes(float timeRemainingMinutes) {
        this.timeRemainingMinutes = timeRemainingMinutes;
    }

    public boolean isEmailChain() {
        return isEmailChain;
    }

    public void setEmailChain(boolean emailChain) {
        isEmailChain = emailChain;
    }

    public int getChainIndex() {
        return chainIndex;
    }

    public void setChainIndex(int chainIndex) {
        this.chainIndex = chainIndex;
    }

    public int getChainLength() {
        return chainLength;
    }

    public void setChainLength(int chainLength) {
        this.chainLength = chainLength;
    }

    public int getPenaltyAmount() {
        return penaltyAmount;
    }

    public void setPenaltyAmount(int penaltyAmount) {
        this.penaltyAmount = penaltyAmount;
    }

    public int getTimeWasteMinutes() {
        return timeWasteMinutes;
    }

    public void setTimeWasteMinutes(int timeWasteMinutes) {
        this.timeWasteMinutes = timeWasteMinutes;
    }

    public long getAttachmentSize() {
        return attachmentSize;
    }

    public void setAttachmentSize(long attachmentSize) {
        this.attachmentSize = attachmentSize;
    }

    public long getReceivedDate() {
        return receivedDate;
    }

    public void setReceivedDate(long receivedDate) {
        this.receivedDate = receivedDate;
    }

    public EmailChainManager.EmailTone getTone() {
        return tone;
    }

    public void setTone(EmailChainManager.EmailTone tone) {
        this.tone = tone;
    }

    public String getChainId() {
        return chainId;
    }

    public void setChainId(String chainId) {
        this.chainId = chainId;
    }

    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public boolean isRead() {
        return isRead;
    }

    public void setRead(boolean read) {
        isRead = read;
    }
}
