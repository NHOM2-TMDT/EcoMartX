package com.ecomart.dto.response;

import com.ecomart.entity.enums.RefundMethod;
import com.ecomart.entity.enums.RefundStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RefundResponse {

    private Long id;
    private Long returnRequestId;
    private BigDecimal amount;
    private RefundStatus status;
    private RefundMethod method;
    private String externalReference;
    private String note;
    private String processedByUserName;
    private LocalDateTime processedAt;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;
}