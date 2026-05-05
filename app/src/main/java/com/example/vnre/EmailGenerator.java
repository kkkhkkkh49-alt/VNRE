package com.example.vnre;

import java.util.Random;

/**
 * EmailGenerator Utility Class
 * Responsible for generating emails with randomized data for the inbox system.
 * Follows Single Responsibility Principle: Only handles email generation logic.
 * 
 * Enhanced to generate diverse email types: attachments, phishing, urgent, chains, and spam.
 * 
 * @author VNRE Game Development Team
 * @version 2.0
 */
public class EmailGenerator {

    // Random instance for generating random data
    private static final Random random = new Random();

    // Sample data pools for email generation
    private static final String[] SENDERS = {
        "boss@company.com", "hr@company.com", "client@business.com",
        "support@vendor.com", "manager@company.com", "colleague@company.com",
        "security@company.com", "finance@company.com", "it@company.com"
    };

    private static final String[] SUBJECTS = {
        "Meeting Request", "Project Update", "Invoice Inquiry",
        "Deadline Extension", "Budget Approval", "Team Meeting",
        "Urgent: Security Alert", "Password Reset Required", "Document Review",
        "Quarterly Report Due", "Client Feedback Needed"
    };

    private static final String[] CONTENTS = {
        "Review attached docs. Feedback needed by EOD.",
        "Schedule meeting for quarterly report discussion.",
        "Confirm invoice amount for payment processing.",
        "Request deadline extension due to circumstances.",
        "Approve marketing campaign budget ASAP.",
        "Team meeting moved to Tue 2PM.",
        "Account flagged. Verify immediately.",
        "Reset password before account lock.",
        "Review contract. Sign by Friday.",
        "Quarterly report due tomorrow. Submit section."
    };

    private static final String[] AI_PROMPTS = {
        "Write a professional response agreeing to review documents by end of day.",
        "Write a professional response confirming availability for a meeting about the quarterly report.",
        "Write a professional response confirming the invoice amount for payment processing.",
        "Write a professional response requesting a project deadline extension with valid reasoning.",
        "Write a professional response approving the marketing campaign budget.",
        "Write a professional response acknowledging the team meeting rescheduling.",
        "Write a professional response acknowledging the security alert and confirming verification.",
        "Write a professional response declining the password reset and reporting suspicious activity.",
        "Write a professional response confirming contract review and signature timeline.",
        "Write a professional response confirming quarterly report submission."
    };

    // Phishing email data
    private static final String[] PHISHING_SENDERS = {
        "support@security-update.com", "admin@company-verify.com",
        "hr@employee-portal.net", "security@account-alert.com"
    };

    private static final String[] PHISHING_SUBJECTS = {
        "URGENT: Your account will be suspended!",
        "Verify your identity immediately",
        "Password expiration notice",
        "Security breach detected - act now"
    };

    private static final String[] PHISHING_CONTENTS = {
        "Your account has been compromised. Click this link to verify your identity and restore access: http://suspicious-link.com/verify",
        "We detected unusual login activity. Please update your password immediately at: http://fake-security.com/reset",
        "Your password expires in 24 hours. Click here to reset: http://phishing-site.com/update",
        "Security alert: Your account will be suspended unless you verify at: http://malicious-site.com/confirm"
    };

    // Spam email data
    private static final String[] SPAM_SENDERS = {
        "newsletter@promo.com", "deals@marketing.com",
        "winner@lottery.com", "promo@special-offer.com"
    };

    private static final String[] SPAM_SUBJECTS = {
        "You've won a prize!", "Limited time offer - 50% off!",
        "Exclusive deal just for you", "Congratulations!"
    };

    private static final String[] SPAM_CONTENTS = {
        "Congratulations! You've been selected for a special prize. Click to claim now!",
        "Limited time offer: 50% off everything. Don't miss out!",
        "Exclusive deal just for you. Act now before it expires!",
        "You're our lucky winner! Claim your prize today!"
    };

    // Urgent email data
    private static final String[] URGENT_SUBJECTS = {
        "URGENT: Client deadline in 2 hours",
        "CRITICAL: Server down - immediate action required",
        "URGENT: Legal document needs signature",
        "CRITICAL: Budget approval needed now"
    };

    private static final String[] URGENT_CONTENTS = {
        "Client deadline is in 2 hours. We need the final report immediately or we lose the contract.",
        "Main server is down. Clients cannot access services. Immediate restart required.",
        "Legal document needs your signature within the hour or we face legal consequences.",
        "Budget must be approved by end of day or project funding is cancelled."
    };

    // Email chain data
    private static final String[] CHAIN_SUBJECTS = {
        "Re: Project timeline discussion",
        "Re: Budget approval process",
        "Re: Team meeting notes",
        "Re: Client feedback review"
    };

    private static final String[][] CHAIN_CONTENTS = {
        {
            "Initial inquiry about project timeline. When can we expect completion?",
            "Thanks for the update. Can we move the deadline up by 2 weeks?",
            "That's not feasible. We need more resources to accelerate.",
            "Let's discuss in tomorrow's meeting."
        },
        {
            "Budget approval request for Q3 marketing campaign.",
            "Can you provide more details on expected ROI?",
            "ROI projection attached. Please review.",
            "Looks good. Forwarding to finance for final approval."
        },
        {
            "Team meeting notes from today's standup.",
            "Thanks for sharing. I have a question about item 3.",
            "Clarification: Item 3 refers to the new deployment schedule.",
            "Got it. I'll update the team."
        },
        {
            "Client feedback on the latest deliverable.",
            "They want changes to the UI design.",
            "Those changes are out of scope. Should we charge extra?",
            "Yes, let's prepare a change order."
        }
    };

    /**
     * Generates a random email with sample data
     * 
     * @return A new Email object with randomized content
     */
    public static Email generateRandomEmail() {
        String sender = SENDERS[random.nextInt(SENDERS.length)];
        String subject = SUBJECTS[random.nextInt(SUBJECTS.length)];
        String content = CONTENTS[random.nextInt(CONTENTS.length)];
        String aiPrompt = AI_PROMPTS[random.nextInt(AI_PROMPTS.length)];

        Email email = new Email(sender, subject, content, aiPrompt);
        
        // Randomly add attachment (30% chance)
        if (random.nextFloat() < 0.3f) {
            email.setHasAttachment(true);
            Email.AttachmentType[] attachmentTypes = {
                Email.AttachmentType.DOCUMENT,
                Email.AttachmentType.IMAGE,
                Email.AttachmentType.ARCHIVE
            };
            email.setAttachmentType(attachmentTypes[random.nextInt(attachmentTypes.length)]);
        }
        
        return email;
    }

    /**
     * Generates a specific email for testing purposes
     * 
     * @param sender The sender email
     * @param subject The email subject
     * @param content The email content
     * @param aiPrompt The AI prompt for auto-reply
     * @return A new Email object with specified content
     */
    public static Email generateSpecificEmail(String sender, String subject, String content, String aiPrompt) {
        return new Email(sender, subject, content, aiPrompt);
    }

    /**
     * Generates a phishing email that player must detect
     * 
     * @return A phishing email with suspicious content
     */
    public static Email generatePhishingEmail() {
        String sender = PHISHING_SENDERS[random.nextInt(PHISHING_SENDERS.length)];
        String subject = PHISHING_SUBJECTS[random.nextInt(PHISHING_SUBJECTS.length)];
        String content = PHISHING_CONTENTS[random.nextInt(PHISHING_CONTENTS.length)];
        String aiPrompt = "Write a response identifying this as a phishing attempt and declining to click any links.";

        Email email = new Email(sender, subject, content, aiPrompt);
        email.setEmailType(Email.EmailType.PHISHING);
        email.setPhishing(true);
        email.setPenaltyAmount(50); // $50 penalty if not detected
        email.setUrgency(Email.UrgencyLevel.HIGH);
        email.setTimeLimitMinutes(2); // 2 minutes to respond (reduced for 5-minute gameplay)
        
        return email;
    }

    /**
     * Generates a spam email that wastes time if opened
     * 
     * @return A spam email with promotional content
     */
    public static Email generateSpamEmail() {
        String sender = SPAM_SENDERS[random.nextInt(SPAM_SENDERS.length)];
        String subject = SPAM_SUBJECTS[random.nextInt(SPAM_SUBJECTS.length)];
        String content = SPAM_CONTENTS[random.nextInt(SPAM_CONTENTS.length)];
        String aiPrompt = "Write a response declining the offer and marking as spam.";

        Email email = new Email(sender, subject, content, aiPrompt);
        email.setEmailType(Email.EmailType.SPAM);
        email.setSpam(true);
        email.setTimeWasteMinutes(5); // Wastes 5 minutes if opened
        
        return email;
    }

    /**
     * Generates an urgent email with time pressure
     * 
     * @return An urgent email with time limit
     */
    public static Email generateUrgentEmail() {
        String sender = SENDERS[random.nextInt(SENDERS.length)];
        String subject = URGENT_SUBJECTS[random.nextInt(URGENT_SUBJECTS.length)];
        String content = URGENT_CONTENTS[random.nextInt(URGENT_CONTENTS.length)];
        String aiPrompt = "Write an immediate response acknowledging the urgency and taking action.";

        Email email = new Email(sender, subject, content, aiPrompt);
        email.setEmailType(Email.EmailType.URGENT);
        email.setUrgent(true);
        email.setUrgency(Email.UrgencyLevel.CRITICAL);
        
        // Random time limit between 2-4 minutes (reduced for 5-minute gameplay)
        float timeLimit = 2 + random.nextInt(3); // 2-4 minutes
        email.setTimeLimitMinutes(timeLimit);
        email.setPenaltyAmount(25); // $25 penalty if not handled in time
        
        return email;
    }

    /**
     * Generates an email chain (series of related emails)
     * 
     * @return An array of emails forming a chain
     */
    public static Email[] generateEmailChain() {
        int chainIndex = random.nextInt(CHAIN_SUBJECTS.length);
        String subject = CHAIN_SUBJECTS[chainIndex];
        String[] chainContents = CHAIN_CONTENTS[chainIndex];
        int chainLength = chainContents.length;
        
        Email[] chain = new Email[chainLength];
        
        for (int i = 0; i < chainLength; i++) {
            String sender = SENDERS[random.nextInt(SENDERS.length)];
            String content = chainContents[i];
            String aiPrompt = "Write a professional response to continue the email conversation.";
            
            Email email = new Email(sender, subject, content, aiPrompt);
            email.setEmailType(Email.EmailType.CHAIN);
            email.setEmailChain(true);
            email.setChainIndex(i);
            email.setChainLength(chainLength);
            
            chain[i] = email;
        }
        
        return chain;
    }

    /**
     * Generates an email with an attachment that needs to be checked
     * 
     * @return An email with attachment
     */
    public static Email generateAttachmentEmail() {
        String sender = SENDERS[random.nextInt(SENDERS.length)];
        String subject = "Document for Review: " + SUBJECTS[random.nextInt(SUBJECTS.length)];
        String content = "Please review the attached document and provide feedback. Ensure you check the file for any issues.";
        String aiPrompt = "Write a response confirming you have reviewed the attachment.";

        Email email = new Email(sender, subject, content, aiPrompt);
        email.setHasAttachment(true);
        
        // Random attachment type
        Email.AttachmentType[] attachmentTypes = {
            Email.AttachmentType.DOCUMENT,
            Email.AttachmentType.IMAGE,
            Email.AttachmentType.ARCHIVE,
            Email.AttachmentType.EXECUTABLE
        };
        email.setAttachmentType(attachmentTypes[random.nextInt(attachmentTypes.length)]);
        
        // If executable, it's potentially dangerous
        if (email.getAttachmentType() == Email.AttachmentType.EXECUTABLE) {
            email.setPhishing(true);
            email.setPenaltyAmount(30);
        }
        
        return email;
    }

    /**
     * Generates a mixed email based on game day difficulty
     * Higher days = more dangerous emails
     * 
     * @param currentDay The current game day
     * @return A generated email of appropriate type
     */
    public static Email generateEmailForDay(int currentDay) {
        // Base probabilities
        float phishingChance = Math.min(0.4f, 0.05f + (currentDay * 0.03f));
        float spamChance = Math.min(0.3f, 0.1f + (currentDay * 0.02f));
        float urgentChance = Math.min(0.5f, 0.2f + (currentDay * 0.04f));
        float chainChance = Math.min(0.25f, 0.05f + (currentDay * 0.02f));
        float attachmentChance = Math.min(0.6f, 0.3f + (currentDay * 0.03f));
        
        float roll = random.nextFloat();
        
        // Determine email type based on probabilities
        if (roll < phishingChance) {
            return generatePhishingEmail();
        } else if (roll < phishingChance + spamChance) {
            return generateSpamEmail();
        } else if (roll < phishingChance + spamChance + urgentChance) {
            return generateUrgentEmail();
        } else if (roll < phishingChance + spamChance + urgentChance + chainChance) {
            Email[] chain = generateEmailChain();
            return chain[0]; // Return first email of chain
        } else if (roll < phishingChance + spamChance + urgentChance + chainChance + attachmentChance) {
            return generateAttachmentEmail();
        } else {
            return generateRandomEmail();
        }
    }
}
