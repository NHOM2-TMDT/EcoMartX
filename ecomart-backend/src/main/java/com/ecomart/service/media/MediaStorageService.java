package com.ecomart.service.media;

import org.springframework.web.multipart.MultipartFile;

import java.util.Optional;

/**
 * Abstraction lưu trữ ảnh bằng chứng (docs/08 §6.3). MVP dùng
 * {@link LocalFileMediaStorageService} (local mock); khi chọn object storage
 * (S3/MinIO/R2) chỉ cần thêm adapter triển khai interface này — không làm rò
 * rỉ chi tiết storage vào Return/Warranty service.
 */
public interface MediaStorageService {

    /**
     * Lưu file ảnh bằng chứng của user, tạo bản ghi registry (ownership) và
     * trả về storageKey + url tương đối. Giới hạn MIME/size áp dụng tại đây.
     */
    StoredEvidence storeEvidence(Long userId, MultipartFile file);

    /**
     * Kiểm tra storageKey có thuộc user hay không (dùng khi attach vào request).
     */
    boolean isOwnedBy(Long userId, String storageKey);

    /**
     * Lấy thông tin bản ghi upload thuộc user (endpoint /complete).
     */
    Optional<StoredEvidence> getOwnedEvidence(Long userId, String storageKey);

    /**
     * Đánh dấu key đã được attach vào một request (chống reuse/duplicate).
     */
    void markAttached(String storageKey);
}