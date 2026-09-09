package com.ecomart.dto.response;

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
public class ShippingQuoteResponse {

    private ShippingProvider provider;
    private BigDecimal shippingFee;
    private LocalDateTime estimatedDeliveryAt;
}