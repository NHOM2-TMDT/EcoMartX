package com.ecomart.controller;

import com.ecomart.dto.response.ApiResponse;
import com.ecomart.dto.response.ShippingQuoteResponse;
import com.ecomart.security.UserPrincipal;
import com.ecomart.service.ShippingService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/shipping")
@RequiredArgsConstructor
public class ShippingController {

    private final ShippingService shippingService;

    @GetMapping("/quote")
    public ResponseEntity<ApiResponse<ShippingQuoteResponse>> quote(
            @AuthenticationPrincipal UserPrincipal currentUser,
            @RequestParam Long addressId
    ) {
        ShippingQuoteResponse response = shippingService.quoteForUser(currentUser.getId(), addressId);
        return ResponseEntity.ok(ApiResponse.success("Quote phí giao hàng thành công.", response));
    }
}