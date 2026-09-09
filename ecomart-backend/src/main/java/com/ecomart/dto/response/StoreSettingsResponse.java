package com.ecomart.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class StoreSettingsResponse {

    private String storePhone;
    private String storeEmail;
    private String storeAddress;
    private String mapEmbedUrl;

    // Shipping fee config (SHIP-06) — mặc định miễn phí nếu rỗng/thiếu
    private String shippingFixedFee;
    private String shippingFreeThreshold;
    private String shippingEtaDays;
}
