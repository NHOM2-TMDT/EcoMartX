package com.ecomart.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ShipmentActionRequest {

    @Size(max = 100, message = "Mã vận đơn không được vượt quá 100 ký tự")
    private String trackingCode;
}