package com.ecomart.dto.response;

import com.ecomart.entity.enums.ReturnReason;
import com.ecomart.entity.enums.ReturnRequestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Chi tiết ReturnRequest (aggregate): kèm evidence images, refund (nếu có) và
 * shipment thay thế (nếu có) — docs/08 §6.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ReturnResponse {

    private Long id;
    private Long orderId;
    private String orderCode;
    private Long orderItemId;
    private String productName;
    private String productImageUrl;
    private java.math.BigDecimal unitPrice;
    private Integer requestedQuantity;
    private ReturnReason reason;
    private String description;
    private ReturnRequestStatus status;
    private String decisionNote;
    private String returnTrackingCode;
    private LocalDateTime requestedAt;
    private LocalDateTime approvedAt;
    private LocalDateTime receivedAt;
    private LocalDateTime resolvedAt;
    private LocalDateTime stockRestoredAt;
    private List<EvidenceImageResponse> evidenceImages;
    private RefundResponse refund;
    private Long replacementShipmentId;
    private ShipmentResponse replacementShipment;
}