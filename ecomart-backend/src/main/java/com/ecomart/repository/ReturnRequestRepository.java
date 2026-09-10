package com.ecomart.repository;

import com.ecomart.entity.ReturnRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface ReturnRequestRepository extends JpaRepository<ReturnRequest, Long>, JpaSpecificationExecutor<ReturnRequest> {

    List<ReturnRequest> findByOrderItem_Order_Id(Long orderId);

    List<ReturnRequest> findByOrderItem_Order_IdOrderByRequestedAtDesc(Long orderId);

    List<ReturnRequest> findByUserId(Long userId);

    List<ReturnRequest> findByOrderItemId(Long orderItemId);

    /**
     * Tổng requestedQuantity của các return request chưa bị REJECTED cho một
     * OrderItem (RET-05): giá trị này không được vượt OrderItem.quantity.
     */
    @Query("SELECT COALESCE(SUM(r.requestedQuantity), 0) FROM ReturnRequest r " +
            "WHERE r.orderItem.id = :orderItemId " +
            "AND r.status <> com.ecomart.entity.enums.ReturnRequestStatus.REJECTED")
    Integer sumActiveRequestedQuantity(@Param("orderItemId") Long orderItemId);
}