package com.ecomart.dto.request;

import com.ecomart.entity.enums.ReturnReason;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/**
 * Yêu cầu tạo ReturnRequest (docs/08 §6.1, RET-01..07).
 * evidenceKeys là storageKey do media service (Phase 3) cấp, phải thuộc
 * current user và chưa được attach vào request khác.
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class CreateReturnRequest {

    @NotNull(message = "orderItemId không được để trống")
    private Long orderItemId;

    @NotNull(message = "Số lượng trả hàng không được để trống")
    @Min(value = 1, message = "Số lượng trả hàng phải lớn hơn 0")
    private Integer requestedQuantity;

    @NotNull(message = "Lý do trả hàng không được để trống")
    private ReturnReason reason;

    @Size(max = 2000, message = "Mô tả tối đa 2000 ký tự")
    private String description;

    @NotEmpty(message = "Phải có ít nhất một ảnh bằng chứng")
    @Size(max = 5, message = "Tối đa 5 ảnh bằng chứng cho mỗi yêu cầu")
    private List<@NotBlank(message = "storageKey không được để trống") String> evidenceKeys;
}