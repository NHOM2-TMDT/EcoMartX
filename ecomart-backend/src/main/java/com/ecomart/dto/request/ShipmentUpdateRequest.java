package com.ecomart.dto.request;

import com.ecomart.entity.enums.ShippingProvider;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentUpdateRequest {

    @Size(max = 100, message = "Mã vận đơn không được vượt quá 100 ký tự")
    private String trackingCode;

    private ShippingProvider provider;

    private LocalDateTime estimatedDeliveryAt;
}