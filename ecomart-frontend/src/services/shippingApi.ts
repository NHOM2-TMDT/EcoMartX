import axiosClient from '../lib/axiosClient';
import {
  ApiResponse,
  Shipment,
  ShipmentUpdatePayload,
  ShipmentActionPayload,
  ShippingQuoteResponse,
} from '../types';

/**
 * Service quản lý Vận chuyển (Shipping API — Phase 2)
 * Quote phí giao hàng + vòng đời Shipment (Customer & Admin)
 */
export const shippingApi = {
  // ==========================================
  // CUSTOMER ENDPOINTS
  // ==========================================

  /**
   * Quote phí giao hàng theo địa chỉ + giỏ hàng hiện tại (SHIP-06/07)
   */
  quoteShipping: (
    addressId: number
  ): Promise<ApiResponse<ShippingQuoteResponse>> =>
    axiosClient.get('/shipping/quote', { params: { addressId } }),

  /**
   * Lấy danh sách shipment / tracking của một đơn hàng (chỉ đơn của chính mình)
   */
  getOrderShipments: (orderId: number): Promise<ApiResponse<Shipment[]>> =>
    axiosClient.get(`/orders/${orderId}/shipments`),

  // ==========================================
  // ADMIN ENDPOINTS
  // ==========================================

  /**
   * Tạo shipment giao hàng cho đơn đã xác nhận (khi chưa tự tạo ở checkout)
   */
  adminCreateShipment: (orderId: number): Promise<ApiResponse<Shipment>> =>
    axiosClient.post(`/admin/orders/${orderId}/shipments`),

  /**
   * Cập nhật provider/tracking/ETA trước khi ship
   */
  adminUpdateShipment: (
    shipmentId: number,
    data: ShipmentUpdatePayload
  ): Promise<ApiResponse<Shipment>> =>
    axiosClient.patch(`/admin/shipments/${shipmentId}`, data),

  /**
   * Bàn giao vận chuyển (CREATED → SHIPPED; Order → SHIPPING)
   */
  adminShip: (
    shipmentId: number,
    data?: ShipmentActionPayload
  ): Promise<ApiResponse<Shipment>> =>
    axiosClient.post(`/admin/shipments/${shipmentId}/ship`, data),

  /**
   * Xác nhận giao hàng thành công (SHIPPED → DELIVERED; Order → DELIVERED)
   */
  adminDeliver: (shipmentId: number): Promise<ApiResponse<Shipment>> =>
    axiosClient.post(`/admin/shipments/${shipmentId}/deliver`),

  /**
   * Ghi nhận giao hàng thất bại (Order → DELIVERY_FAILED)
   */
  adminDeliveryFailed: (shipmentId: number): Promise<ApiResponse<Shipment>> =>
    axiosClient.post(`/admin/shipments/${shipmentId}/delivery-failed`),

  /**
   * Giao lại sau thất bại (DELIVERY_FAILED → SHIPPED; Order → SHIPPING)
   */
  adminRetryShipment: (
    shipmentId: number,
    data?: ShipmentActionPayload
  ): Promise<ApiResponse<Shipment>> =>
    axiosClient.post(`/admin/shipments/${shipmentId}/retry`, data),
};

export default shippingApi;