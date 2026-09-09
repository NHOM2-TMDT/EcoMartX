package com.ecomart.service;

import com.ecomart.dto.request.UpdateStoreSettingsRequest;
import com.ecomart.dto.response.StoreSettingsResponse;
import com.ecomart.entity.StoreSetting;
import com.ecomart.exception.BadRequestException;
import com.ecomart.repository.StoreSettingRepository;
import com.ecomart.service.impl.StoreSettingServiceImpl;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class StoreSettingServiceTest {

    @Mock
    private StoreSettingRepository storeSettingRepository;

    @InjectMocks
    private StoreSettingServiceImpl storeSettingService;

    @Test
    @DisplayName("Lấy cấu hình cửa hàng thành công theo whitelist keys (kể cả phí ship)")
    void getSettings_Success() {
        StoreSetting phoneSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_STORE_PHONE).settingValue("0281234567").build();
        StoreSetting emailSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_STORE_EMAIL).settingValue("contact@ecomart.vn").build();
        StoreSetting feeSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_SHIPPING_FIXED_FEE).settingValue("25000").build();
        StoreSetting etaSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_SHIPPING_ETA_DAYS).settingValue("3").build();

        when(storeSettingRepository.findAll()).thenReturn(List.of(phoneSetting, emailSetting, feeSetting, etaSetting));

        StoreSettingsResponse response = storeSettingService.getSettings();

        assertThat(response).isNotNull();
        assertThat(response.getStorePhone()).isEqualTo("0281234567");
        assertThat(response.getStoreEmail()).isEqualTo("contact@ecomart.vn");
        assertThat(response.getStoreAddress()).isEmpty();
        assertThat(response.getShippingFixedFee()).isEqualTo("25000");
        assertThat(response.getShippingEtaDays()).isEqualTo("3");
        assertThat(response.getShippingFreeThreshold()).isEmpty();
    }

    @Test
    @DisplayName("Cập nhật cấu hình cửa hàng chỉ upsert các key hợp lệ trong whitelist")
    void updateSettings_Success_OnlyUpsertsWhitelistedKeys() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .storePhone("0909999999")
                .storeAddress("456 Eco Street, District 1")
                .shippingFreeThreshold("500000")
                .build();

        when(storeSettingRepository.findById(StoreSettingService.KEY_STORE_PHONE)).thenReturn(Optional.empty());
        when(storeSettingRepository.findById(StoreSettingService.KEY_STORE_ADDRESS)).thenReturn(Optional.empty());
        when(storeSettingRepository.findById(StoreSettingService.KEY_SHIPPING_FREE_THRESHOLD)).thenReturn(Optional.empty());

        StoreSetting phoneSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_STORE_PHONE).settingValue("0909999999").build();
        StoreSetting addressSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_STORE_ADDRESS).settingValue("456 Eco Street, District 1").build();
        StoreSetting thresholdSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_SHIPPING_FREE_THRESHOLD).settingValue("500000").build();
        when(storeSettingRepository.findAll()).thenReturn(List.of(phoneSetting, addressSetting, thresholdSetting));

        StoreSettingsResponse response = storeSettingService.updateSettings(request);

        assertThat(response).isNotNull();
        assertThat(response.getStorePhone()).isEqualTo("0909999999");
        assertThat(response.getStoreAddress()).isEqualTo("456 Eco Street, District 1");
        assertThat(response.getShippingFreeThreshold()).isEqualTo("500000");
        verify(storeSettingRepository, times(3)).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - chặn phí giao hàng âm, không persist gì")
    void updateSettings_RejectsNegativeShippingFee() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingFixedFee("-100")
                .build();

        assertThatThrownBy(() -> storeSettingService.updateSettings(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không âm");
        verify(storeSettingRepository, never()).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - chặn ngưỡng miễn phí âm")
    void updateSettings_RejectsNegativeFreeThreshold() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingFreeThreshold("-1")
                .build();

        assertThatThrownBy(() -> storeSettingService.updateSettings(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không âm");
        verify(storeSettingRepository, never()).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - chặn phí giao hàng hơn 2 chữ số thập phân")
    void updateSettings_RejectsFeeWithMoreThanTwoDecimals() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingFixedFee("25.999")
                .build();

        assertThatThrownBy(() -> storeSettingService.updateSettings(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("thập phân");
        verify(storeSettingRepository, never()).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - chặn ETA dưới 1 ngày")
    void updateSettings_RejectsEtaDaysBelowOne() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingEtaDays("0")
                .build();

        assertThatThrownBy(() -> storeSettingService.updateSettings(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("1 đến 30");
        verify(storeSettingRepository, never()).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - chặn ETA trên 30 ngày")
    void updateSettings_RejectsEtaDaysAboveThirty() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingEtaDays("31")
                .build();

        assertThatThrownBy(() -> storeSettingService.updateSettings(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("1 đến 30");
        verify(storeSettingRepository, never()).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - chặn ETA không phải số nguyên")
    void updateSettings_RejectsNonIntegerEtaDays() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingEtaDays("3.5")
                .build();

        assertThatThrownBy(() -> storeSettingService.updateSettings(request))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("1 đến 30");
        verify(storeSettingRepository, never()).save(any(StoreSetting.class));
    }

    @Test
    @DisplayName("Cập nhật settings - nhận giá trị hợp lệ (fee 0, threshold 0, ETA 30)")
    void updateSettings_AcceptsBoundaryValidValues() {
        UpdateStoreSettingsRequest request = UpdateStoreSettingsRequest.builder()
                .shippingFixedFee("0")
                .shippingFreeThreshold("0")
                .shippingEtaDays("30")
                .build();

        when(storeSettingRepository.findById(StoreSettingService.KEY_SHIPPING_FIXED_FEE)).thenReturn(Optional.empty());
        when(storeSettingRepository.findById(StoreSettingService.KEY_SHIPPING_FREE_THRESHOLD)).thenReturn(Optional.empty());
        when(storeSettingRepository.findById(StoreSettingService.KEY_SHIPPING_ETA_DAYS)).thenReturn(Optional.empty());

        StoreSetting feeSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_SHIPPING_FIXED_FEE).settingValue("0").build();
        StoreSetting thresholdSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_SHIPPING_FREE_THRESHOLD).settingValue("0").build();
        StoreSetting etaSetting = StoreSetting.builder().settingKey(StoreSettingService.KEY_SHIPPING_ETA_DAYS).settingValue("30").build();
        when(storeSettingRepository.findAll()).thenReturn(List.of(feeSetting, thresholdSetting, etaSetting));

        StoreSettingsResponse response = storeSettingService.updateSettings(request);

        assertThat(response.getShippingFixedFee()).isEqualTo("0");
        assertThat(response.getShippingFreeThreshold()).isEqualTo("0");
        assertThat(response.getShippingEtaDays()).isEqualTo("30");
        verify(storeSettingRepository, times(3)).save(any(StoreSetting.class));
    }
}
