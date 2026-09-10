package com.ecomart.service;

import com.ecomart.entity.EvidenceUpload;
import com.ecomart.entity.enums.EvidenceUploadStatus;
import com.ecomart.exception.BadRequestException;
import com.ecomart.repository.EvidenceUploadRepository;
import com.ecomart.service.media.LocalFileMediaStorageService;
import com.ecomart.service.media.StoredEvidence;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

class LocalFileMediaStorageServiceTest {

    @TempDir
    Path tempDir;

    private EvidenceUploadRepository evidenceUploadRepository;
    private LocalFileMediaStorageService storageService;

    @BeforeEach
    void setUp() {
        evidenceUploadRepository = mock(EvidenceUploadRepository.class);
        storageService = new LocalFileMediaStorageService(
                evidenceUploadRepository, tempDir.toString());
    }

    @Test
    @DisplayName("Lưu ảnh PNG hợp lệ: ghi file, tạo registry, trả storageKey + url")
    void storeEvidence_Success() throws IOException {
        byte[] bytes = new byte[]{1, 2, 3};
        MockMultipartFile file = new MockMultipartFile("file", "evidence.png", "image/png", bytes);
        when(evidenceUploadRepository.save(any(EvidenceUpload.class)))
                .thenAnswer(inv -> inv.getArgument(0));

        StoredEvidence stored = storageService.storeEvidence(1L, file);

        assertThat(stored.storageKey()).isNotBlank();
        assertThat(stored.url()).startsWith("/uploads/evidence/").endsWith(".png");
        assertThat(stored.contentType()).isEqualTo("image/png");
        assertThat(stored.sizeBytes()).isEqualTo(3L);
        assertThat(Files.exists(tempDir)).isTrue();
        verify(evidenceUploadRepository, times(1)).save(any(EvidenceUpload.class));
    }

    @Test
    @DisplayName("Từ chối file không phải ảnh cho phép (MIME sai)")
    void storeEvidence_Throws_WhenBadMime() {
        MockMultipartFile file = new MockMultipartFile("file", "doc.txt", "text/plain", "hello".getBytes());

        assertThatThrownBy(() -> storageService.storeEvidence(1L, file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("JPG, PNG hoặc WEBP");
        verify(evidenceUploadRepository, never()).save(any(EvidenceUpload.class));
    }

    @Test
    @DisplayName("Từ chối file vượt 5MB")
    void storeEvidence_Throws_WhenTooLarge() {
        byte[] big = new byte[(int) LocalFileMediaStorageService.MAX_FILE_SIZE_BYTES + 1];
        MockMultipartFile file = new MockMultipartFile("file", "big.png", "image/png", big);

        assertThatThrownBy(() -> storageService.storeEvidence(1L, file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("5MB");
    }

    @Test
    @DisplayName("Từ chối file rỗng")
    void storeEvidence_Throws_WhenEmpty() {
        MockMultipartFile file = new MockMultipartFile("file", "e.png", "image/png", new byte[0]);

        assertThatThrownBy(() -> storageService.storeEvidence(1L, file))
                .isInstanceOf(BadRequestException.class)
                .hasMessageContaining("không được để trống");
    }

    @Test
    @DisplayName("isOwnedBy: true khi key thuộc user, false khi của user khác")
    void isOwnedBy_ChecksOwnership() {
        EvidenceUpload upload = EvidenceUpload.builder()
                .id(1L)
                .user(com.ecomart.entity.User.builder().id(1L).build())
                .storageKey("key-1")
                .url("/uploads/evidence/1.jpg")
                .contentType("image/jpeg")
                .sizeBytes(10L)
                .build();
        when(evidenceUploadRepository.findByStorageKey("key-1")).thenReturn(Optional.of(upload));

        assertThat(storageService.isOwnedBy(1L, "key-1")).isTrue();
        assertThat(storageService.isOwnedBy(2L, "key-1")).isFalse();
    }

    @Test
    @DisplayName("markAttached đổi trạng thái upload sang ATTACHED")
    void markAttached_SetsStatus() {
        EvidenceUpload upload = EvidenceUpload.builder()
                .id(1L)
                .user(com.ecomart.entity.User.builder().id(1L).build())
                .storageKey("key-1")
                .url("/uploads/evidence/1.jpg")
                .contentType("image/jpeg")
                .sizeBytes(10L)
                .status(EvidenceUploadStatus.UPLOADED)
                .build();
        when(evidenceUploadRepository.findByStorageKey("key-1")).thenReturn(Optional.of(upload));

        storageService.markAttached("key-1");

        assertThat(upload.getStatus()).isEqualTo(EvidenceUploadStatus.ATTACHED);
        verify(evidenceUploadRepository, times(1)).save(upload);
    }
}