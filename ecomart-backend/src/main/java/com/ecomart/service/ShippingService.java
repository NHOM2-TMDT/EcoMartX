package com.ecomart.service;

import com.ecomart.dto.request.ShipmentUpdateRequest;
import com.ecomart.dto.response.ShipmentResponse;
import com.ecomart.dto.response.ShippingQuoteResponse;

import java.util.List;

public interface ShippingService {

    // Customer
    ShippingQuoteResponse quoteForUser(Long userId, Long addressId);

    List<ShipmentResponse> getOrderShipments(Long userId, Long orderId);

    // Admin/Manager operations
    ShipmentResponse createShipment(Long orderId);

    ShipmentResponse updateShipment(Long shipmentId, ShipmentUpdateRequest request);

    ShipmentResponse ship(Long shipmentId, String trackingCode);

    ShipmentResponse deliver(Long shipmentId);

    ShipmentResponse markDeliveryFailed(Long shipmentId);

    ShipmentResponse retry(Long shipmentId, String trackingCode);
}