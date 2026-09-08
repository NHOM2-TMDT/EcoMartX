package com.ecomart.entity.enums;

/**
 * Refund MVP là hoàn tiền thủ công (doc 08 RET-11). COMPLETED là điều kiện
 * duy nhất để ReturnRequest chuyển REFUNDED.
 */
public enum RefundStatus {
    PENDING,
    COMPLETED,
    FAILED
}