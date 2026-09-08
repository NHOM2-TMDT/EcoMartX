package com.ecomart.service.shipping;

import com.ecomart.entity.enums.ShippingProvider;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Mock adapter cho MVP (SHIP-05): miễn phí giao hàng, ETA 3 ngày. Khi thêm
 * provider thật, bean được chọn theo {@link ShippingProvider} qua registry,
 * không sửa workflow Order/Shipment.
 */
@Service
@Primary
public class MockShippingProviderAdapter implements ShippingProviderAdapter {

    @Override
    public ShippingQuote quote(ShippingQuoteRequest request) {
        return new ShippingQuote(
                ShippingProvider.MOCK,
                BigDecimal.ZERO,
                LocalDateTime.now().plusDays(3)
        );
    }
}