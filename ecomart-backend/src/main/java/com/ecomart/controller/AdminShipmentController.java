package com.ecomart.controller;

import com.ecomart.dto.request.ShipmentActionRequest;
import com.ecomart.dto.request.ShipmentUpdateRequest;
import com.ecomart.dto.response.ApiResponse;
import com.ecomart.dto.response.ShipmentResponse;
import com.ecomart.service.ShippingService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/admin")
@RequiredArgsConstructor
public class AdminShipmentController {

    private final ShippingService shippingService;

    @PostMapping("/orders/{orderId}/shipments")
    public ResponseEntity<ApiResponse<ShipmentResponse>> createShipment(@PathVariable Long orderId) {
        ShipmentResponse response = shippingService.createShipment(orderId);
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(ApiResponse.success("Tạo shipment thành công.", response));
    }

    @PatchMapping("/shipments/{shipmentId}")
    public ResponseEntity<ApiResponse<ShipmentResponse>> updateShipment(
            @PathVariable Long shipmentId,
            @Valid @RequestBody ShipmentUpdateRequest request
    ) {
        ShipmentResponse response = shippingService.updateShipment(shipmentId, request);
        return ResponseEntity.ok(ApiResponse.success("Cập nhật shipment thành công.", response));
    }

    @PostMapping("/shipments/{shipmentId}/ship")
    public ResponseEntity<ApiResponse<ShipmentResponse>> ship(
            @PathVariable Long shipmentId,
            @RequestBody(required = false) ShipmentActionRequest request
    ) {
        ShipmentResponse response = shippingService.ship(shipmentId, request != null ? request.getTrackingCode() : null);
        return ResponseEntity.ok(ApiResponse.success("Bàn giao vận chuyển thành công.", response));
    }

    @PostMapping("/shipments/{shipmentId}/deliver")
    public ResponseEntity<ApiResponse<ShipmentResponse>> deliver(@PathVariable Long shipmentId) {
        ShipmentResponse response = shippingService.deliver(shipmentId);
        return ResponseEntity.ok(ApiResponse.success("Xác nhận giao hàng thành công.", response));
    }

    @PostMapping("/shipments/{shipmentId}/delivery-failed")
    public ResponseEntity<ApiResponse<ShipmentResponse>> markDeliveryFailed(@PathVariable Long shipmentId) {
        ShipmentResponse response = shippingService.markDeliveryFailed(shipmentId);
        return ResponseEntity.ok(ApiResponse.success("Ghi nhận giao hàng thất bại thành công.", response));
    }

    @PostMapping("/shipments/{shipmentId}/retry")
    public ResponseEntity<ApiResponse<ShipmentResponse>> retry(
            @PathVariable Long shipmentId,
            @RequestBody(required = false) ShipmentActionRequest request
    ) {
        ShipmentResponse response = shippingService.retry(shipmentId, request != null ? request.getTrackingCode() : null);
        return ResponseEntity.ok(ApiResponse.success("Giao lại hàng thành công.", response));
    }
}