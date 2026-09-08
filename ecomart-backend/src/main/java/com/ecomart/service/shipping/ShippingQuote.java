package com.ecomart.service.shipping;

import com.ecomart.entity.enums.ShippingProvider;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Kết quả quote từ ShippingProviderAdapter: provider, phí giao hàng và ETA
 * dự kiến; được snapshot vào Order/Shipment tại checkout (SHIP-07).
 */
public record ShippingQuote(
        ShippingProvider provider,
        BigDecimal shippingFee,
        LocalDateTime estimatedDeliveryAt
) {
}