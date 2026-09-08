package com.ecomart.entity;

import com.ecomart.entity.enums.EvidenceRequestType;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * Evidence image dùng chung cho Return và Warranty (1 bảng, storage_key
 * unique toàn hệ thống). request_type phải khớp đúng một trong hai cột FK
 * (ràng buộc CHECK trong DDL; ownership kiểm tra ở service Phase 3).
 */
@Entity
@Table(
        name = "evidence_images",
        indexes = {
                @Index(name = "idx_evidence_images_return_request", columnList = "return_request_id"),
                @Index(name = "idx_evidence_images_warranty_request", columnList = "warranty_request_id")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class EvidenceImage {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "storage_key", nullable = false, unique = true, length = 255)
    private String storageKey;

    @Column(name = "url", nullable = false, length = 2048)
    private String url;

    @Enumerated(EnumType.STRING)
    @Column(name = "request_type", nullable = false, length = 20)
    private EvidenceRequestType requestType;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "return_request_id")
    private ReturnRequest returnRequest;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "warranty_request_id")
    private WarrantyRequest warrantyRequest;

    @Builder.Default
    @Column(name = "display_order", nullable = false)
    private int displayOrder = 0;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;
}