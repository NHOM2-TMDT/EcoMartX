package com.ecomart.entity;

import com.ecomart.entity.enums.EvidenceUploadStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * EvidenceUpload — bảng registry (Phase 3, migration V5) ghi nhận ảnh bằng
 * chứng đã upload bởi ai, trước khi được attach vào Return/Warranty request.
 * Dùng để kiểm tra ownership "chỉ key thuộc current user mới được attach"
 * (docs/08 §6.3) và chống reuse key (storage_key unique toàn hệ thống).
 */
@Entity
@Table(
        name = "evidence_uploads",
        indexes = {
                @Index(name = "idx_evidence_uploads_user_created", columnList = "user_id, created_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvidenceUpload {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "storage_key", nullable = false, unique = true, length = 255)
    private String storageKey;

    @Column(name = "original_name", length = 255)
    private String originalName;

    @Column(name = "content_type", nullable = false, length = 100)
    private String contentType;

    @Column(name = "size_bytes", nullable = false)
    private Long sizeBytes;

    @Column(name = "url", nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    @Builder.Default
    private EvidenceUploadStatus status = EvidenceUploadStatus.UPLOADED;

    @Column(name = "expires_at")
    private LocalDateTime expiresAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}