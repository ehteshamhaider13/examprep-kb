package com.examprep.model;

import java.util.UUID;

/**
 * Embedded Course Learning Outcome (CLO) entity belonging to a Subject.
 */
public final class CLO {
    private final String id;
    private String code;
    private String description;

    public CLO(String code, String description) {
        if (code == null || code.isBlank() || description == null || description.isBlank()) {
            throw new IllegalArgumentException("CLO code and description are required.");
        }
        this.id = UUID.randomUUID().toString();
        this.code = code.trim().toUpperCase();
        this.description = description.trim();
    }

    public CLO update(String code, String description) {
        if (code != null && !code.isBlank()) {
            this.code = code.trim().toUpperCase();
        }
        if (description != null && !description.isBlank()) {
            this.description = description.trim();
        }
        return this;
    }

    public String getId() { return id; }
    public String getCode() { return code; }
    public String getDescription() { return description; }

    @Override
    public String toString() {
        return code + ": " + description;
    }
}