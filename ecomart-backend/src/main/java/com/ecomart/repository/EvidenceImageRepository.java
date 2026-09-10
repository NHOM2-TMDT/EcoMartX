package com.ecomart.repository;

import com.ecomart.entity.EvidenceImage;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface EvidenceImageRepository extends JpaRepository<EvidenceImage, Long> {

    List<EvidenceImage> findByReturnRequestId(Long returnRequestId);

    List<EvidenceImage> findByWarrantyRequestId(Long warrantyRequestId);

    /**
     * storage_key unique toàn hệ thống — chống attach cùng một ảnh vào hai
     * request khác nhau (RET-07).
     */
    boolean existsByStorageKey(String storageKey);
}