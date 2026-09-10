package com.ecomart.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class EvidenceUploadResponse {

    private String storageKey;
    private String url;
    private String originalName;
    private String contentType;
    private Long sizeBytes;
}