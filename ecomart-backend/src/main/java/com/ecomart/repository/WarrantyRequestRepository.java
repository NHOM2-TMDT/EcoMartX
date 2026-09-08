package com.ecomart.repository;

import com.ecomart.entity.WarrantyRequest;
import com.ecomart.entity.enums.WarrantyRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;

@Repository
public interface WarrantyRequestRepository extends JpaRepository<WarrantyRequest, Long> {

    List<WarrantyRequest> findByOrderItem_Order_Id(Long orderId);

    List<WarrantyRequest> findByUserId(Long userId);

    List<WarrantyRequest> findByOrderItemId(Long orderItemId);

    /**
     * WAR-05: một OrderItem không được có quá một warranty request đang mở.
     */
    boolean existsByOrderItemIdAndStatusIn(Long orderItemId, Collection<WarrantyRequestStatus> statuses);
}