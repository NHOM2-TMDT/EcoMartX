package com.ecomart.entity.enums;

/**
 * Vòng đời ReturnRequest (doc 08 §4.2):
 * REQUESTED -> APPROVED -> RETURNING -> RECEIVED -> REFUNDED | REPLACED
 * REQUESTED -> REJECTED
 */
public enum ReturnRequestStatus {
    REQUESTED,
    APPROVED,
    REJECTED,
    RETURNING,
    RECEIVED,
    REFUNDED,
    REPLACED
}