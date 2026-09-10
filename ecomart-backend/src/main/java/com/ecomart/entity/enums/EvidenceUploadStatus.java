package com.ecomart.entity.enums;

/**
 * Trạng thái bản ghi upload bằng chứng (bảng evidence_uploads, Phase 3).
 * UPLOADED — vừa upload, chưa attach; ATTACHED — đã gắn vào request;
 * EXPIRED — hết hạn (chưa dùng MVP).
 */
public enum EvidenceUploadStatus {
    UPLOADED,
    ATTACHED,
    EXPIRED
}