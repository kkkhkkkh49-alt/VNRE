package com.example.vnre;

/**
 * Document POJO (Plain Old Java Object)
 * Represents a single document that needs to be reviewed and stamped.
 * Follows Object-Oriented Principles: Encapsulation through private fields with getters.
 * 
 * @author VNRE Game Development Team
 * @version 1.0
 */
public class Document {

    // Private fields for encapsulation
    private String applicantName;
    private String date;
    private String idNumber;
    private boolean isValid;
    private String errorType; // Describes the error if document is invalid

    /**
     * Default constructor for creating empty documents
     */
    public Document() {
        this.applicantName = "";
        this.date = "";
        this.idNumber = "";
        this.isValid = true;
        this.errorType = "";
    }

    /**
     * Parameterized constructor for document creation
     * 
     * @param applicantName The name of the applicant
     * @param date The date on the document
     * @param idNumber The identification number
     * @param isValid Whether the document is valid according to rules
     * @param errorType Description of the error if invalid
     */
    public Document(String applicantName, String date, String idNumber, boolean isValid, String errorType) {
        this.applicantName = applicantName;
        this.date = date;
        this.idNumber = idNumber;
        this.isValid = isValid;
        this.errorType = errorType;
    }

    // Getters (Encapsulation principle - read-only access to private fields)
    
    /**
     * @return The applicant's name
     */
    public String getApplicantName() {
        return applicantName;
    }

    /**
     * @return The date on the document
     */
    public String getDate() {
        return date;
    }

    /**
     * @return The identification number
     */
    public String getIdNumber() {
        return idNumber;
    }

    /**
     * @return Whether the document is valid according to business rules
     */
    public boolean isValid() {
        return isValid;
    }

    /**
     * @return The type of error if document is invalid, empty string if valid
     */
    public String getErrorType() {
        return errorType;
    }

    // Setters (Controlled modification of private fields)
    
    /**
     * @param applicantName The new applicant name
     */
    public void setApplicantName(String applicantName) {
        this.applicantName = applicantName;
    }

    /**
     * @param date The new date
     */
    public void setDate(String date) {
        this.date = date;
    }

    /**
     * @param idNumber The new identification number
     */
    public void setIdNumber(String idNumber) {
        this.idNumber = idNumber;
    }

    /**
     * @param valid The new validity status
     */
    public void setValid(boolean valid) {
        isValid = valid;
    }

    /**
     * @param errorType The new error type description
     */
    public void setErrorType(String errorType) {
        this.errorType = errorType;
    }

    /**
     * Override toString() for debugging purposes
     * @return String representation of the document
     */
    @Override
    public String toString() {
        return "Document{" +
                "applicantName='" + applicantName + '\'' +
                ", date='" + date + '\'' +
                ", idNumber='" + idNumber + '\'' +
                ", isValid=" + isValid +
                ", errorType='" + errorType + '\'' +
                '}';
    }
}
