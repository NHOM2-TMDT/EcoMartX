package com.ecomart.controller;

import com.ecomart.dto.request.CreateReturnRequest;
import com.ecomart.dto.request.MarkReturningRequest;
import com.ecomart.dto.response.ApiResponse;
import com.ecomart.dto.response.ReturnResponse;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.ReturnService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * Customer Return API (docs/08 §6.1, Phase 3).
 */
@RestController
@RequestMapping("/api/v1")
@RequiredArgsConstructor
public class ReturnController {

    private final ReturnService returnService;

    @PostMapping("/orders/{orderId}/returns")
    public ResponseEntity<ApiResponse<ReturnResponse>> createReturn(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long orderId,
            @Valid @RequestBody CreateReturnRequest request
    ) {
        ReturnResponse response = returnService.createReturn(currentUser.getId(), orderId, request);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Đã gửi yêu cầu trả hàng thành công.", response));
    }

    @GetMapping("/orders/{orderId}/returns")
    public ResponseEntity<ApiResponse<List<ReturnResponse>>> getOrderReturns(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long orderId
    ) {
        List<ReturnResponse> response = returnService.getOrderReturns(currentUser.getId(), orderId);
        return ResponseEntity.ok(ApiResponse.success("Lấy danh sách yêu cầu trả hàng thành công.", response));
    }

    @GetMapping("/returns/{returnRequestId}")
    public ResponseEntity<ApiResponse<ReturnResponse>> getReturnDetail(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long returnRequestId
    ) {
        ReturnResponse response = returnService.getReturnDetail(currentUser.getId(), returnRequestId);
        return ResponseEntity.ok(ApiResponse.success("Lấy chi tiết yêu cầu trả hàng thành công.", response));
    }

    @PostMapping("/returns/{returnRequestId}/mark-returning")
    public ResponseEntity<ApiResponse<ReturnResponse>> markReturning(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @PathVariable Long returnRequestId,
            @Valid @RequestBody(required = false) MarkReturningRequest request
    ) {
        MarkReturningRequest body = request != null ? request : new MarkReturningRequest();
        ReturnResponse response = returnService.markReturning(currentUser.getId(), returnRequestId, body);
        return ResponseEntity.ok(ApiResponse.success("Đã xác nhận gửi hàng trả thành công.", response));
    }
}