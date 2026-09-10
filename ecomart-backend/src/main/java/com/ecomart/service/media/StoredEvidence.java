package com.ecomart.service.media;

/**
 * Kết quả lưu ảnh bằng chứng (Phase 3). url là đường dẫn tương đối
 * (/uploads/...), client tự ghép origin backend khi hiển thị.
 */
public record StoredEvidence(
        String storageKey,
        String url,
        String originalName,
        String contentType,
        long sizeBytes
) {
}