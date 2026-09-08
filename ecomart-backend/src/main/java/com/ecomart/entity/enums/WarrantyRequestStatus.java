package com.ecomart.entity.enums;

/**
 * Vòng đời WarrantyRequest (doc 08 §4.3):
 * REQUESTED -> APPROVED -> RECEIVED -> PROCESSING -> COMPLETED
 * REQUESTED -> REJECTED
 */
public enum WarrantyRequestStatus {
    REQUESTED,
    APPROVED,
    REJECTED,
    RECEIVED,
    PROCESSING,
    COMPLETED
}