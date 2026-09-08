package com.ecomart.entity.enums;

/**
 * Loại request mà một evidence image thuộc về (bảng evidence_images dùng chung).
 * storage_key unique toàn hệ thống do media service (Phase 3) cấp.
 */
public enum EvidenceRequestType {
    RETURN,
    WARRANTY
}