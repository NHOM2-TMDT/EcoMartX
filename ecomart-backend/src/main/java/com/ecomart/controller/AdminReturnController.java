package com.ecomart.controller;

import com.ecomart.dto.request.RefundRequest;
import com.ecomart.dto.request.ReturnActionRequest;
import com.ecomart.dto.response.ApiResponse;
import com.ecomart.dto.response.PageResponse;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.entity.enums.ReturnRequestStatus;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

/**
 * Manager/Admin Return operations (docs/08 §6.2, Phase 3): queue, approve,
 * reject, receive (kho nhận hàng + cộng tồn kho), refund thủ công, replace.
 */
@RestController
@RequestMapping("/api/v1/admin/returns")
@RequiredArgsConstructor
public class AdminReturnController {

    private final ReturnService returnService;

    @GetMapping
    public ResponseEntity<ApiResponse<PageResponse<ReturnResponse>>> getAdminReturns(
            @RequestParam(required = false) ReturnRequestStatus status,
            @RequestParam(required = false) String keyword,
            @RequestParam(defaultValue = "1") int page,
            @RequestParam(defaultValue = "10") int pageSize
    ) {
        PageResponse<ReturnResponse> response = returnService.getAdminReturns(page, pageSize, status, keyword);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách yêu cầu trả hàng thành công.", response));
    }

    @GetMapping("/{returnRequestId}")
    public ResponseEntity<ApiResponse<ReturnResponse>> getAdminReturnDetail(@PathVariable Long returnRequestId) {
        ReturnResponse response = returnService.getAdminReturnDetail(returnRequestId);
        return ResponseEntity.ok(ApiResponse.success("Lấy chi tiết yêu cầu trả hàng thành công.", response));
    }

    @PostMapping("/{returnRequestId}/approve")
    public ResponseEntity<ApiResponse<ReturnResponse>> approve(
            @PathVariable Long returnRequestId,
            @Valid @RequestBody(required = false) ReturnActionRequest request
    ) {
        ReturnResponse response = returnService.approve(
                returnRequestId,
                request != null ? request.getDecisionNote() : null);
        return ResponseEntity.ok(ApiResponse.success("Đã duyệt yêu cầu trả hàng thành công.", response));
    }

    @PostMapping("/{returnRequestId}/reject")
    public ResponseEntity<ApiResponse<ReturnResponse>> reject(
            @PathVariable Long returnRequestId,
            @Valid @RequestBody(required = false) ReturnActionRequest request
    ) {
        ReturnResponse response = returnService.reject(
                returnRequestId,
                request != null ? request.getDecisionNote() : null);
        return ResponseEntity.ok(ApiResponse.success("Đã từ chối yêu cầu trả hàng.", response));
    }

    @PostMapping("/{returnRequestId}/receive")
    public ResponseEntity<ApiResponse<ReturnResponse>> receive(@PathVariable Long returnRequestId) {
        ReturnResponse response = returnService.receive(returnRequestId);
        return ResponseEntity.ok(ApiResponse.success("Đã xác nhận kho nhận hàng và cộng tồn kho.", response));
    }

    @PostMapping("/{returnRequestId}/refund")
    public ResponseEntity<ApiResponse<ReturnResponse>> refund(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long returnRequestId,
            @Valid @RequestBody RefundRequest request
    ) {
        ReturnResponse response = returnService.createOrCompleteRefund(
                returnRequestId, request, currentUser.getId());
        return ResponseEntity.ok(ApiResponse.success("Xử lý hoàn tiền thành công.", response));
    }

    @PostMapping("/{returnRequestId}/replace")
    public ResponseEntity<ApiResponse<ReturnResponse>> replace(@PathVariable Long returnRequestId) {
        ReturnResponse response = returnService.replace(returnRequestId);
        return ResponseEntity.ok(ApiResponse.success("Đã tạo shipment thay thế thành công.", response));
    }
}