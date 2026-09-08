package com.ecomart.entity.enums;

/**
 * Nhà vận chuyển. PROVISIONAL — MVP dùng MOCK qua ShippingProviderAdapter;
 * GHN/GHTK/Viettel Post sẽ thêm giá trị enum + adapter tương ứng (SHIP-05),
 * không làm rò rỉ SDK/provider model vào OrderService.
 */
public enum ShippingProvider {
    MOCK
}