package com.ecomart.entity;

import com.ecomart.entity.enums.WarrantyOutcome;
import com.ecomart.entity.enums.WarrantyRequestStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * WarrantyRequest — gắn với OrderItem; một item chỉ có tối đa một request
 * đang mở (WAR-05, bảo đảm thêm bằng partial unique index trong migration).
 * Kết quả nghiệp vụ chỉ là REPAIR/REPLACE/REJECT (WAR-06).
 */
@Entity
@Table(
        name = "warranty_requests",
        indexes = {
                @Index(name = "idx_warranty_requests_order_item_status", columnList = "order_item_id, status"),
                @Index(name = "idx_warranty_requests_user_requested_at", columnList = "user_id, requested_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class WarrantyRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "description", nullable = false, columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private WarrantyRequestStatus status;

    @Enumerated(EnumType.STRING)
    @Column(name = "outcome", length = 20)
    private WarrantyOutcome outcome;

    @Column(name = "decision_note", columnDefinition = "TEXT")
    private String decisionNote;

    @Column(name = "processing_note", columnDefinition = "TEXT")
    private String processingNote;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "replacement_shipment_id")
    private Shipment replacementShipment;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}