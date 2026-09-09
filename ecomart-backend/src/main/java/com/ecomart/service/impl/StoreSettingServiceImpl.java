package com.ecomart.service.impl;

import com.ecomart.dto.request.UpdateStoreSettingsRequest;
import com.ecomart.dto.response.StoreSettingsResponse;
import com.ecomart.entity.StoreSetting;
import com.ecomart.exception.BadRequestException;
import com.ecomart.repository.StoreSettingRepository;
import com.ecomart.service.StoreSettingService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class StoreSettingServiceImpl implements StoreSettingService {

    private final StoreSettingRepository storeSettingRepository;

    @Override
    @Transactional(readOnly = true)
    public StoreSettingsResponse getSettings() {
        Map<String, String> settingsMap = storeSettingRepository.findAll().stream()
                .filter(s -> ALLOWED_SETTING_KEYS.contains(s.getSettingKey()))
                .collect(Collectors.toMap(StoreSetting::getSettingKey, s -> s.getSettingValue() != null ? s.getSettingValue() : ""));

        return StoreSettingsResponse.builder()
                .storePhone(settingsMap.getOrDefault(KEY_STORE_PHONE, ""))
                .storeEmail(settingsMap.getOrDefault(KEY_STORE_EMAIL, ""))
                .storeAddress(settingsMap.getOrDefault(KEY_STORE_ADDRESS, ""))
                .mapEmbedUrl(settingsMap.getOrDefault(KEY_MAP_EMBED_URL, ""))
                .shippingFixedFee(settingsMap.getOrDefault(KEY_SHIPPING_FIXED_FEE, ""))
                .shippingFreeThreshold(settingsMap.getOrDefault(KEY_SHIPPING_FREE_THRESHOLD, ""))
                .shippingEtaDays(settingsMap.getOrDefault(KEY_SHIPPING_ETA_DAYS, ""))
                .build();
    }

    @Override
    @Transactional
    public StoreSettingsResponse updateSettings(UpdateStoreSettingsRequest request) {
        // Validate toàn bộ trước khi ghi — không persist nửa chừng khi có giá trị lỗi.
        validateShippingConfig(request);

        if (request.getStorePhone() != null) {
            upsertSetting(KEY_STORE_PHONE, request.getStorePhone().trim());
        }
        if (request.getStoreEmail() != null) {
            upsertSetting(KEY_STORE_EMAIL, request.getStoreEmail().trim());
        }
        if (request.getStoreAddress() != null) {
            upsertSetting(KEY_STORE_ADDRESS, request.getStoreAddress().trim());
        }
        if (request.getMapEmbedUrl() != null) {
            upsertSetting(KEY_MAP_EMBED_URL, request.getMapEmbedUrl().trim());
        }
        if (request.getShippingFixedFee() != null) {
            upsertSetting(KEY_SHIPPING_FIXED_FEE, request.getShippingFixedFee().trim());
        }
        if (request.getShippingFreeThreshold() != null) {
            upsertSetting(KEY_SHIPPING_FREE_THRESHOLD, request.getShippingFreeThreshold().trim());
        }
        if (request.getShippingEtaDays() != null) {
            upsertSetting(KEY_SHIPPING_ETA_DAYS, request.getShippingEtaDays().trim());
        }

        return getSettings();
    }

    /**
     * Validate cấu hình phí ship (SHIP-06). Rỗng/null = dùng default, bỏ qua.
     * Chặn giá trị âm (fee/threshold) và ETA ngoài 1–30 ngày — frontend có min/max
     * nhưng có thể bị bypass bằng request trực tiếp; adapter sẽ tạo phí âm hoặc
     * ETA quá khứ nếu không chặn server-side.
     */
    private void validateShippingConfig(UpdateStoreSettingsRequest request) {
        validateMoneySetting(request.getShippingFixedFee(),
                "Phí giao hàng cố định phải là số không âm, tối đa 2 chữ số thập phân.");
        validateMoneySetting(request.getShippingFreeThreshold(),
                "Ngưỡng miễn phí giao hàng phải là số không âm, tối đa 2 chữ số thập phân.");
        validateEtaDays(request.getShippingEtaDays());
    }

    private void validateMoneySetting(String rawValue, String message) {
        if (rawValue == null || rawValue.isBlank()) {
            return;
        }
        try {
            BigDecimal value = new BigDecimal(rawValue.trim());
            if (value.compareTo(BigDecimal.ZERO) < 0 || value.stripTrailingZeros().scale() > 2) {
                throw new BadRequestException(message);
            }
        } catch (NumberFormatException e) {
            throw new BadRequestException(message);
        }
    }

    private void validateEtaDays(String rawValue) {
        if (rawValue == null || rawValue.isBlank()) {
            return;
        }
        int days;
        try {
            days = Integer.parseInt(rawValue.trim());
        } catch (NumberFormatException e) {
            throw new BadRequestException("Số ngày giao dự kiến phải là số nguyên từ 1 đến 30.");
        }
        if (days < 1 || days > 30) {
            throw new BadRequestException("Số ngày giao dự kiến phải là số nguyên từ 1 đến 30.");
        }
    }

    private void upsertSetting(String key, String value) {
        StoreSetting setting = storeSettingRepository.findById(key)
                .orElseGet(() -> StoreSetting.builder().settingKey(key).build());

        setting.setSettingValue(value);
        setting.setUpdatedAt(LocalDateTime.now());
        storeSettingRepository.save(setting);
    }
}
