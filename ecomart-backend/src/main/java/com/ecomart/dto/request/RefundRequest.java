package com.ecomart.dto.request;

import com.ecomart.entity.enums.RefundMethod;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;

/**
 * Tạo/cập nhật manual refund (docs/08 §6.2, RET-11). amount phải > 0 và không
 * vượt hạn mức pro-rata lineTotal của số lượng trả. complete = true chuyển
 * refund PENDING → COMPLETED (chỉ một lần) và ReturnRequest → REFUNDED.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RefundRequest {

    @NotNull(message = "Số tiền hoàn không được để trống")
    @DecimalMin(value = "0.01", message = "Số tiền hoàn phải lớn hơn 0")
    private BigDecimal amount;

    @NotNull(message = "Phương thức hoàn tiền không được để trống")
    private RefundMethod method;

    @Size(max = 100, message = "Mã tham chiếu ngoài tối đa 100 ký tự")
    private String externalReference;

    @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự")
    private String note;

    private Boolean complete;
}