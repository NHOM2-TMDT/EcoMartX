package com.ecomart.dto.request;

import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Ghi chú quyết định khi Manager/Admin approve/reject return (docs/08 §6.2).
 * Reject bắt buộc có decisionNote (kiểm tra ở service).
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ReturnActionRequest {

    @Size(max = 2000, message = "Ghi chú tối đa 2000 ký tự")
    private String decisionNote;
}