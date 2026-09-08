package com.ecomart.entity.enums;

/**
 * Kết quả nghiệp vụ của warranty (doc 08 WAR-06). REJECT chỉ dùng khi
 * trạng thái WarrantyRequest là REJECTED; REPAIR/REPLACE khi COMPLETED.
 */
public enum WarrantyOutcome {
    REPAIR,
    REPLACE,
    REJECT
}