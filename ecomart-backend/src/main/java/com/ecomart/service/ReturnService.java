package com.ecomart.service;

import com.ecomart.dto.request.CreateReturnRequest;
import com.ecomart.dto.request.MarkReturningRequest;
import com.ecomart.dto.request.RefundRequest;
import com.ecomart.dto.response.PageResponse;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.entity.enums.ReturnRequestStatus;

import java.util.List;

/**
 * Return & manual refund (docs/08 §6.1/§6.2, Phase 3). State machine
 * REQUESTED → APPROVED → RETURNING → RECEIVED → REFUNDED | REPLACED (RET-01..12).
 */
public interface ReturnService {

    // ==========================================
    // CUSTOMER
    // ==========================================

    ReturnResponse createReturn(Long userId, Long orderId, CreateReturnRequest request);

    List<ReturnResponse> getOrderReturns(Long userId, Long orderId);

    ReturnResponse getReturnDetail(Long userId, Long returnRequestId);

    ReturnResponse markReturning(Long userId, Long returnRequestId, MarkReturningRequest request);

    // ==========================================
    // ADMIN / MANAGER OPERATIONS
    // ==========================================

    PageResponse<ReturnResponse> getAdminReturns(int page, int pageSize, ReturnRequestStatus status, String keyword);

    ReturnResponse getAdminReturnDetail(Long returnRequestId);

    ReturnResponse approve(Long returnRequestId, String decisionNote);

    ReturnResponse reject(Long returnRequestId, String decisionNote);

    ReturnResponse receive(Long returnRequestId);

    ReturnResponse createOrCompleteRefund(Long returnRequestId, RefundRequest request, Long operatorId);

    ReturnResponse replace(Long returnRequestId);
}