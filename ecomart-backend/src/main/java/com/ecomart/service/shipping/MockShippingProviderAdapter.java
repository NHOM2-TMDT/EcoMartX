package com.ecomart.service.shipping;

import com.ecomart.entity.enums.ShippingProvider;
import com.ecomart.repository.StoreSettingRepository;
import com.ecomart.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

/**
 * Mock adapter cho MVP (SHIP-05): phí giao hàng quote theo config trong
 * {@code store_settings} (SHIP-06) — fixed fee, free-shipping threshold và ETA
 * theo ngày. Mặc định: miễn phí toàn quốc, ETA 3 ngày. Khi thêm provider thật,
 * bean được chọn theo {@link ShippingProvider} qua registry, không sửa workflow
 * Order/Shipment.
 *
 * <p>Quy tắc fee: nếu chưa cấu hình {@code shippingFreeThreshold} → luôn miễn
 * phí; nếu có threshold và {@code subtotal < threshold} → tính {@code fixedFee},
 * ngược lại miễn phí.
 */
@Service
@Primary
@RequiredArgsConstructor
public class MockShippingProviderAdapter implements ShippingProviderAdapter {

    private final StoreSettingRepository storeSettingRepository;

    @Override
    public ShippingQuote quote(ShippingQuoteRequest request) {
        BigDecimal fixedFee = readDecimal(StoreSettingService.KEY_SHIPPING_FIXED_FEE, BigDecimal.ZERO);
        BigDecimal freeThreshold = readDecimal(StoreSettingService.KEY_SHIPPING_FREE_THRESHOLD, null);
        int etaDays = readInt(StoreSettingService.KEY_SHIPPING_ETA_DAYS, 3);

        BigDecimal fee = BigDecimal.ZERO;
        if (freeThreshold != null && request.subtotalAmount() != null
                && request.subtotalAmount().compareTo(freeThreshold) < 0) {
            fee = fixedFee;
        }

        // Phòng thủ: config sửa trực tiếp DB (vượt qua validation API) không
        // được tạo phí âm hoặc ETA quá khứ/ngoài khoảng cho phép.
        if (fee.compareTo(BigDecimal.ZERO) < 0) {
            fee = BigDecimal.ZERO;
        }
        etaDays = Math.max(1, Math.min(30, etaDays));

        return new ShippingQuote(
                ShippingProvider.MOCK,
                fee,
                LocalDateTime.now().plusDays(etaDays)
        );
    }

    private BigDecimal readDecimal(String key, BigDecimal defaultValue) {
        return storeSettingRepository.findById(key)
                .flatMap(this::parseDecimal)
                .orElse(defaultValue);
    }

    private Optional<BigDecimal> parseDecimal(com.ecomart.entity.StoreSetting setting) {
        String value = setting.getSettingValue();
        if (value == null || value.isBlank()) {
            return Optional.empty();
        }
        try {
            return Optional.of(new BigDecimal(value.trim()));
        } catch (NumberFormatException e) {
            return Optional.empty();
        }
    }

    private int readInt(String key, int defaultValue) {
        BigDecimal value = readDecimal(key, null);
        if (value == null) {
            return defaultValue;
        }
        try {
            return value.intValueExact();
        } catch (ArithmeticException e) {
            return defaultValue;
        }
    }
}