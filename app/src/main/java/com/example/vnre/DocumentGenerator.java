package com.example.vnre;

import java.util.Random;

/**
 * DocumentGenerator Utility Class
 * Responsible for generating documents with randomized data and calculated difficulty.
 * Follows Single Responsibility Principle: Only handles document generation logic.
 * 
 * Difficulty scaling: As currentDay increases, probability of flawed documents increases.
 * 
 * @author VNRE Game Development Team
 * @version 1.0
 */
public class DocumentGenerator {

    // Random instance for generating random data
    private static final Random random = new Random();

    // Sample data pools for document generation
    private static final String[] FIRST_NAMES = {
        "John", "Jane", "Michael", "Sarah", "David", "Emily", "Robert", "Lisa",
        "William", "Jennifer", "James", "Amanda", "Richard", "Jessica", "Joseph"
    };

    private static final String[] LAST_NAMES = {
        "Smith", "Johnson", "Williams", "Brown", "Jones", "Garcia", "Miller",
        "Davis", "Rodriguez", "Martinez", "Hernandez", "Lopez", "Gonzalez"
    };

    private static final String[] ERROR_TYPES = {
        "Expired Date", "Missing ID", "Invalid Name Format", "Suspicious Pattern"
    };

    /**
     * Generates the next document based on the current game day.
     * Difficulty scales with currentDay - higher days = more flawed documents.
     * 
     * @param currentDay The current day in the game (used for difficulty calculation)
     * @return A new Document object with randomized data and validity status
     */
    public static Document generateNextDocument(int currentDay) {
        // Calculate probability of flawed document based on day
        // Day 1: 20% chance of error, Day 10: 50% chance, Day 20+: 70% chance
        int errorChance = Math.min(70, 20 + (currentDay * 3));
        boolean shouldHaveError = random.nextInt(100) < errorChance;

        // Generate basic document data
        String applicantName = generateRandomName();
        String date = generateRandomDate(shouldHaveError);
        String idNumber = generateRandomID(shouldHaveError);
        boolean isValid = !shouldHaveError;
        String errorType = shouldHaveError ? ERROR_TYPES[random.nextInt(ERROR_TYPES.length)] : "";

        return new Document(applicantName, date, idNumber, isValid, errorType);
    }

    /**
     * Generates a random full name from the name pools
     * 
     * @return A random full name (e.g., "John Smith")
     */
    private static String generateRandomName() {
        String firstName = FIRST_NAMES[random.nextInt(FIRST_NAMES.length)];
        String lastName = LAST_NAMES[random.nextInt(LAST_NAMES.length)];
        return firstName + " " + lastName;
    }

    /**
     * Generates a random date, potentially with errors
     * 
     * @param shouldHaveError Whether to intentionally generate an invalid date
     * @return A date string (format: YYYY-MM-DD)
     */
    private static String generateRandomDate(boolean shouldHaveError) {
        if (shouldHaveError && random.nextBoolean()) {
            // Generate an expired date (year 1999 or earlier)
            int year = 1990 + random.nextInt(10); // 1990-1999
            int month = 1 + random.nextInt(12);
            int day = 1 + random.nextInt(28);
            return String.format("%04d-%02d-%02d", year, month, day);
        } else {
            // Generate a valid recent date (2020-2024)
            int year = 2020 + random.nextInt(5);
            int month = 1 + random.nextInt(12);
            int day = 1 + random.nextInt(28);
            return String.format("%04d-%02d-%02d", year, month, day);
        }
    }

    /**
     * Generates a random ID number, potentially with errors
     * 
     * @param shouldHaveError Whether to intentionally generate an invalid ID
     * @return An ID number string
     */
    private static String generateRandomID(boolean shouldHaveError) {
        if (shouldHaveError && random.nextBoolean()) {
            // Generate a missing or incomplete ID
            return "ID-" + (random.nextInt(100)); // Short ID
        } else {
            // Generate a valid full ID
            return "ID-" + (1000 + random.nextInt(9000)); // 4-digit ID
        }
    }
}
