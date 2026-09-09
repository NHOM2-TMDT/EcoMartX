package com.ecomart.service;

import com.ecomart.dto.request.UpdateStoreSettingsRequest;
import com.ecomart.dto.response.StoreSettingsResponse;

import java.util.Set;

public interface StoreSettingService {

    String KEY_STORE_PHONE = "storePhone";
    String KEY_STORE_EMAIL = "storeEmail";
    String KEY_STORE_ADDRESS = "storeAddress";
    String KEY_MAP_EMBED_URL = "mapEmbedUrl";

    // Shipping fee config (SHIP-06) — đọc bởi MockShippingProviderAdapter; mặc định miễn phí.
    String KEY_SHIPPING_FIXED_FEE = "shippingFixedFee";
    String KEY_SHIPPING_FREE_THRESHOLD = "shippingFreeThreshold";
    String KEY_SHIPPING_ETA_DAYS = "shippingEtaDays";

    Set<String> ALLOWED_SETTING_KEYS = Set.of(
            KEY_STORE_PHONE, KEY_STORE_EMAIL, KEY_STORE_ADDRESS, KEY_MAP_EMBED_URL,
            KEY_SHIPPING_FIXED_FEE, KEY_SHIPPING_FREE_THRESHOLD, KEY_SHIPPING_ETA_DAYS);

    StoreSettingsResponse getSettings();

    StoreSettingsResponse updateSettings(UpdateStoreSettingsRequest request);
}
