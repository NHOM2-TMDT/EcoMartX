package com.ecomart.repository;

import com.ecomart.entity.EvidenceUpload;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface EvidenceUploadRepository extends JpaRepository<EvidenceUpload, Long> {

    Optional<EvidenceUpload> findByStorageKey(String storageKey);
}