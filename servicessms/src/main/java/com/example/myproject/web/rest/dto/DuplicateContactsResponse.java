package com.example.myproject.web.rest.dto;

import com.example.myproject.domain.Contact;
import com.fasterxml.jackson.annotation.JsonIgnore;
import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.ArrayList;
import java.util.List;
import java.util.List;

public class DuplicateContactsResponse {

    @JsonProperty("uniqueContacts")
    private List<Contact> uniqueContacts;

    @JsonProperty("duplicateContacts")
    private List<Contact> duplicateContacts;

    @JsonProperty("errorContacts")
    private List<Contact> errorContacts;

    @JsonProperty("totalFileLines")
    private int totalFileLines;

    @JsonProperty("totalInserted")
    private int totalInserted;

    @JsonProperty("totalDuplicates")
    private int totalDuplicates;

    @JsonProperty("totalErrors")
    private int totalErrors;

    @JsonProperty("errorFileLocation")
    private String errorFileLocation;

    @JsonProperty("duplicateFileLocation")
    private String duplicateFileLocation;

    @JsonProperty("progressId")
    private String progressId;

    @JsonIgnore
    private List<Contact> allContactsToInsert; // Temporary for async insertion, not exposed in JSON

    public DuplicateContactsResponse() {}

    public DuplicateContactsResponse(
        List<Contact> uniqueContacts,
        List<Contact> duplicateContacts,
        List<Contact> errorContacts,
        int totalFileLines,
        int totalInserted,
        int totalDuplicates,
        int totalErrors,
        String errorFileLocation,
        String duplicateFileLocation,
        String progressId
    ) {
        this.uniqueContacts = uniqueContacts;
        this.duplicateContacts = duplicateContacts;
        this.errorContacts = errorContacts;
        this.totalFileLines = totalFileLines;
        this.totalInserted = totalInserted;
        this.totalDuplicates = totalDuplicates;
        this.totalErrors = totalErrors;
        this.errorFileLocation = errorFileLocation;
        this.duplicateFileLocation = duplicateFileLocation;
        this.progressId = progressId != null ? progressId : java.util.UUID.randomUUID().toString();
    }

    // Getters and setters
    public List<Contact> getUniqueContacts() {
        return uniqueContacts;
    }

    public void setUniqueContacts(List<Contact> uniqueContacts) {
        this.uniqueContacts = uniqueContacts;
    }

    public List<Contact> getDuplicateContacts() {
        return duplicateContacts;
    }

    public void setDuplicateContacts(List<Contact> duplicateContacts) {
        this.duplicateContacts = duplicateContacts;
    }

    public List<Contact> getErrorContacts() {
        return errorContacts;
    }

    public void setErrorContacts(List<Contact> errorContacts) {
        this.errorContacts = errorContacts;
    }

    public int getTotalFileLines() {
        return totalFileLines;
    }

    public void setTotalFileLines(int totalFileLines) {
        this.totalFileLines = totalFileLines;
    }

    public int getTotalInserted() {
        return totalInserted;
    }

    public void setTotalInserted(int totalInserted) {
        this.totalInserted = totalInserted;
    }

    public int getTotalDuplicates() {
        return totalDuplicates;
    }

    public void setTotalDuplicates(int totalDuplicates) {
        this.totalDuplicates = totalDuplicates;
    }

    public int getTotalErrors() {
        return totalErrors;
    }

    public void setTotalErrors(int totalErrors) {
        this.totalErrors = totalErrors;
    }

    public String getErrorFileLocation() {
        return errorFileLocation;
    }

    public void setErrorFileLocation(String errorFileLocation) {
        this.errorFileLocation = errorFileLocation;
    }

    public String getDuplicateFileLocation() {
        return duplicateFileLocation;
    }

    public void setDuplicateFileLocation(String duplicateFileLocation) {
        this.duplicateFileLocation = duplicateFileLocation;
    }

    public String getProgressId() {
        return progressId;
    }

    public void setProgressId(String progressId) {
        this.progressId = progressId;
    }

    public List<Contact> getAllContactsToInsert() {
        return allContactsToInsert;
    }

    public void setAllContactsToInsert(List<Contact> allContactsToInsert) {
        this.allContactsToInsert = allContactsToInsert;
    }
}
