package com.ecomart.service.shipping;

import java.math.BigDecimal;

/**
 * Dữ liệu đầu vào để quote phí giao hàng (SHIP-06: quote theo khu vực từ
 * địa chỉ; chưa tính weight trong MVP).
 */
public record ShippingQuoteRequest(
        String province,
        BigDecimal subtotalAmount
) {
}