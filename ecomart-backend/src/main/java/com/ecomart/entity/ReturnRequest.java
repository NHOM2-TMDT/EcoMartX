package com.ecomart.entity;

import com.ecomart.entity.enums.ReturnReason;
import com.ecomart.entity.enums.ReturnRequestStatus;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.time.LocalDateTime;

/**
 * ReturnRequest — gắn trực tiếp với OrderItem để hỗ trợ return một phần
 * đơn hàng (doc 08 RET-04). stockRestoredAt là guard chống cộng tồn kho
 * lần hai khi kho xác nhận RECEIVED (RET-09).
 */
@Entity
@Table(
        name = "return_requests",
        indexes = {
                @Index(name = "idx_return_requests_order_item_status", columnList = "order_item_id, status"),
                @Index(name = "idx_return_requests_user_requested_at", columnList = "user_id, requested_at")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class ReturnRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_item_id", nullable = false)
    private OrderItem orderItem;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @Column(name = "requested_quantity", nullable = false)
    private Integer requestedQuantity;

    @Enumerated(EnumType.STRING)
    @Column(name = "reason", nullable = false, length = 30)
    private ReturnReason reason;

    @Column(name = "description", columnDefinition = "TEXT")
    private String description;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ReturnRequestStatus status;

    @Column(name = "decision_note", columnDefinition = "TEXT")
    private String decisionNote;

    @Column(name = "return_tracking_code", length = 100)
    private String returnTrackingCode;

    @Column(name = "requested_at", nullable = false)
    private LocalDateTime requestedAt;

    @Column(name = "approved_at")
    private LocalDateTime approvedAt;

    @Column(name = "received_at")
    private LocalDateTime receivedAt;

    @Column(name = "resolved_at")
    private LocalDateTime resolvedAt;

    @Column(name = "stock_restored_at")
    private LocalDateTime stockRestoredAt;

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