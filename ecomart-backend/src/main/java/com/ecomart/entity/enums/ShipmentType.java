package com.ecomart.entity.enums;

/**
 * Loại shipment. Shipment luôn thuộc một Order (nguồn chân lý), shipment
 * thay thế được trỏ từ ReturnRequest/WarrantyRequest.replacementShipmentId.
 */
public enum ShipmentType {
    DELIVERY,
    REPLACEMENT
}