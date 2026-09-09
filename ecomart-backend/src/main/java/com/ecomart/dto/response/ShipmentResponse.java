package com.ecomart.dto.response;

import com.ecomart.entity.enums.ShipmentStatus;
import com.ecomart.entity.enums.ShipmentType;
import com.ecomart.entity.enums.ShippingProvider;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentResponse {

    private Long id;
    private Long orderId;
    private ShipmentType shipmentType;
    private ShippingProvider provider;
    private String trackingCode;
    private BigDecimal shippingFee;
    private ShipmentStatus status;
    private LocalDateTime estimatedDeliveryAt;
    private LocalDateTime shippedAt;
    private LocalDateTime deliveredAt;
    private LocalDateTime createdAt;
}