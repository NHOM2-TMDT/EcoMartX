package com.ecomart.entity.enums;

/**
 * Vòng đời Shipment (doc 08 §4.4):
 * CREATED -> SHIPPED -> DELIVERED
 * SHIPPED -> DELIVERY_FAILED -> SHIPPED (giao lại)
 * CANCELLED chỉ hợp lệ trước SHIPPED.
 */
public enum ShipmentStatus {
    CREATED,
    SHIPPED,
    DELIVERED,
    DELIVERY_FAILED,
    CANCELLED
}