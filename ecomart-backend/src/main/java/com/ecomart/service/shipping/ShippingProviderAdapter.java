package com.ecomart.service.shipping;

/**
 * Adapter boundary cho nhà vận chuyển (SHIP-05). MVP dùng
 * {@link MockShippingProviderAdapter}; GHN/GHTK/Viettel Post chỉ cần thêm
 * adapter triển khai interface này — không làm rò rỉ SDK/provider model
 * vào OrderService.
 */
public interface ShippingProviderAdapter {

    /**
     * Quote phí giao hàng và ETA dự kiến theo khu vực giao hàng.
     */
    ShippingQuote quote(ShippingQuoteRequest request);
}