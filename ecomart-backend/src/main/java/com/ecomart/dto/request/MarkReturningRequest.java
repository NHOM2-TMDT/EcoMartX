package com.ecomart.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Customer xác nhận đã gửi hàng trả (APPROVED → RETURNING, docs/08 §6.1).
 * returnTrackingCode là tuỳ chọn.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class MarkReturningRequest {

    @Size(max = 100, message = "Mã vận đơn trả hàng tối đa 100 ký tự")
    private String returnTrackingCode;
}