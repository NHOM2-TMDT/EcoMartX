package com.ecomart.controller;

import com.ecomart.dto.request.EvidenceKeyRequest;
import com.ecomart.dto.response.ApiResponse;
import com.ecomart.dto.response.EvidenceUploadResponse;
import com.ecomart.exception.ForbiddenException;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.media.MediaStorageService;
import com.ecomart.service.media.StoredEvidence;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

/**
 * Evidence media API (docs/08 §6.3, Phase 3). Local mock storage; mọi key chỉ
 * được attach vào request khi thuộc current user (ownership kiểm tra ở
 * Return/Warranty service qua MediaStorageService).
 */
@RestController
@RequestMapping("/api/v1/media/evidence")
@RequiredArgsConstructor
public class EvidenceMediaController {

    private final MediaStorageService mediaStorageService;

    @PostMapping("/upload")
    public ResponseEntity<ApiResponse<EvidenceUploadResponse>> upload(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam("file") MultipartFile file
    ) {
        StoredEvidence stored = mediaStorageService.storeEvidence(currentUser.getId(), file);
        EvidenceUploadResponse response = EvidenceUploadResponse.builder()
                .storageKey(stored.storageKey())
                .url(stored.url())
                .originalName(stored.originalName())
                .contentType(stored.contentType())
                .sizeBytes(stored.sizeBytes())
                .build();
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Upload ảnh bằng chứng thành công.", response));
    }

    @PostMapping("/complete")
    public ResponseEntity<ApiResponse<EvidenceUploadResponse>> complete(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @Valid @RequestBody EvidenceKeyRequest request
    ) {
        StoredEvidence stored = mediaStorageService.getOwnedEvidence(currentUser.getId(), request.getStorageKey())
                .orElseThrow(() -> new ForbiddenException(
                        "storageKey không thuộc quyền sở hữu của bạn hoặc không tồn tại"));
        EvidenceUploadResponse response = EvidenceUploadResponse.builder()
                .storageKey(stored.storageKey())
                .url(stored.url())
                .originalName(stored.originalName())
                .contentType(stored.contentType())
                .sizeBytes(stored.sizeBytes())
                .build();
        return ResponseEntity.ok(ApiResponse.success("Xác nhận ảnh bằng chứng thành công.", response));
    }
}