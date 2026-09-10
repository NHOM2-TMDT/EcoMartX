package com.ecomart.dto.request;

import jakarta.validation.constraints.NotBlank;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@NoArgsConstructor
@AllArgsConstructor
public class EvidenceKeyRequest {

    @NotBlank(message = "storageKey không được để trống")
    private String storageKey;
}