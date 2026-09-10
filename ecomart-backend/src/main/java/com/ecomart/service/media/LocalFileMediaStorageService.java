package com.ecomart.service.media;

import com.ecomart.entity.EvidenceUpload;
import com.ecomart.entity.User;
import com.ecomart.entity.enums.EvidenceUploadStatus;
import com.ecomart.exception.BadRequestException;
import com.ecomart.repository.EvidenceUploadRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Local mock storage cho ảnh bằng chứng (Phase 3 — quyết định đã chốt).
 * Lưu file vào {@code app.media.evidence-dir} (mặc định ./uploads/evidence)
 * theo cây năm/tháng, url trả về là đường dẫn tương đối được serve qua
 * {@code /uploads/**} (WebMvcConfig). Giới hạn provisional: MIME
 * jpeg/png/webp, tối đa 5MB mỗi file (docs/08 backlog Phase 0).
 */
@Service
public class LocalFileMediaStorageService implements MediaStorageService {

    public static final long MAX_FILE_SIZE_BYTES = 5L * 1024 * 1024;
    private static final Set<String> ALLOWED_CONTENT_TYPES =
            Set.of("image/jpeg", "image/png", "image/webp");
    private static final Map<String, String> EXTENSION_BY_TYPE = Map.of(
            "image/jpeg", "jpg",
            "image/png", "png",
            "image/webp", "webp"
    );

    private final EvidenceUploadRepository evidenceUploadRepository;
    private final Path evidenceRoot;

    public LocalFileMediaStorageService(
            EvidenceUploadRepository evidenceUploadRepository,
            @Value("${app.media.evidence-dir:./uploads/evidence}") String evidenceDir
    ) {
        this.evidenceUploadRepository = evidenceUploadRepository;
        this.evidenceRoot = Path.of(evidenceDir).toAbsolutePath().normalize();
    }

    @Override
    public StoredEvidence storeEvidence(Long userId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("Ảnh bằng chứng không được để trống");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_CONTENT_TYPES.contains(contentType)) {
            throw new BadRequestException("Chỉ chấp nhận ảnh định dạng JPG, PNG hoặc WEBP");
        }
        if (file.getSize() > MAX_FILE_SIZE_BYTES) {
            throw new BadRequestException("Kích thước ảnh tối đa 5MB");
        }

        String storageKey = UUID.randomUUID().toString();
        String extension = EXTENSION_BY_TYPE.get(contentType);
        LocalDate now = LocalDate.now();
        String yearMonth = now.getYear() + "/" + String.format("%02d", now.getMonthValue());

        Path targetDir = evidenceRoot.resolve(yearMonth);
        String fileName = storageKey + "." + extension;
        try {
            Files.createDirectories(targetDir);
            Path target = targetDir.resolve(fileName);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            throw new BadRequestException("Không thể lưu ảnh bằng chứng: " + e.getMessage());
        }

        String relativeUrl = "/uploads/evidence/" + yearMonth + "/" + fileName;

        EvidenceUpload upload = EvidenceUpload.builder()
                .user(User.builder().id(userId).build())
                .storageKey(storageKey)
                .originalName(file.getOriginalFilename())
                .contentType(contentType)
                .sizeBytes(file.getSize())
                .url(relativeUrl)
                .status(EvidenceUploadStatus.UPLOADED)
                .build();
        evidenceUploadRepository.save(upload);

        return new StoredEvidence(
                storageKey,
                relativeUrl,
                file.getOriginalFilename(),
                contentType,
                file.getSize()
        );
    }

    @Override
    public boolean isOwnedBy(Long userId, String storageKey) {
        return evidenceUploadRepository.findByStorageKey(storageKey)
                .map(upload -> upload.getUser().getId().equals(userId))
                .orElse(false);
    }

    @Override
    public Optional<StoredEvidence> getOwnedEvidence(Long userId, String storageKey) {
        return evidenceUploadRepository.findByStorageKey(storageKey)
                .filter(upload -> upload.getUser().getId().equals(userId))
                .map(upload -> new StoredEvidence(
                        upload.getStorageKey(),
                        upload.getUrl(),
                        upload.getOriginalName(),
                        upload.getContentType(),
                        upload.getSizeBytes()));
    }

    @Override
    public void markAttached(String storageKey) {
        evidenceUploadRepository.findByStorageKey(storageKey)
                .ifPresent(upload -> {
                    upload.setStatus(EvidenceUploadStatus.ATTACHED);
                    evidenceUploadRepository.save(upload);
                });
    }
}