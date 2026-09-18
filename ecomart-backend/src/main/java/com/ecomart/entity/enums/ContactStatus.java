package com.ecomart.entity.enums;

import com.fasterxml.jackson.annotation.JsonCreator;

public enum ContactStatus {
    NEW,
    RESOLVED;

    @JsonCreator
    public static ContactStatus fromString(String value) {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        String normalized = value.trim().toUpperCase();
        if ("PENDING".equals(normalized) || "NEW".equals(normalized)) {
            return NEW;
        }
        if ("RESOLVED".equals(normalized)) {
            return RESOLVED;
        }
        throw new IllegalArgumentException("Unknown ContactStatus: " + value);
    }
}
