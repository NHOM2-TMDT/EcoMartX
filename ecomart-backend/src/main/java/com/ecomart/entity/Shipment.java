package com.ecomart.entity;

import com.ecomart.entity.enums.ShipmentStatus;
import com.ecomart.entity.enums.ShipmentType;
import com.ecomart.entity.enums.ShippingProvider;
import jakarta.persistence.*;
import lombok.*;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Shipment — aggregate độc lập luôn thuộc một Order (doc 08 §5.3).
 * Shipment thay thế (REPLACEMENT) được trỏ từ ReturnRequest/WarrantyRequest
 * qua replacement_shipment_id; không lưu quan hệ ngược ở bảng này để tránh
 * lưu hai chiều cùng một quan hệ trong DB.
 */
@Entity
@Table(
        name = "shipments",
        indexes = {
                @Index(name = "idx_shipments_order_status", columnList = "order_id, status"),
                @Index(name = "idx_shipments_provider_tracking", columnList = "provider, tracking_code")
        }
)
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class Shipment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "order_id", nullable = false)
    private Order order;

    @Enumerated(EnumType.STRING)
    @Column(name = "shipment_type", nullable = false, length = 20)
    @Builder.Default
    private ShipmentType shipmentType = ShipmentType.DELIVERY;

    @Enumerated(EnumType.STRING)
    @Column(name = "provider", nullable = false, length = 20)
    private ShippingProvider provider;

    @Column(name = "tracking_code", length = 100)
    private String trackingCode;

    @Column(name = "shipping_fee", nullable = false, precision = 14, scale = 2)
    @Builder.Default
    private BigDecimal shippingFee = BigDecimal.ZERO;

    @Enumerated(EnumType.STRING)
    @Column(name = "status", nullable = false, length = 20)
    private ShipmentStatus status;

    @Column(name = "estimated_delivery_at")
    private LocalDateTime estimatedDeliveryAt;

    @Column(name = "shipped_at")
    private LocalDateTime shippedAt;

    @Column(name = "delivered_at")
    private LocalDateTime deliveredAt;

    @CreationTimestamp
    @Column(name = "created_at", nullable = false, updatable = false)
    private LocalDateTime createdAt;

    @UpdateTimestamp
    @Column(name = "updated_at")
    private LocalDateTime updatedAt;
}