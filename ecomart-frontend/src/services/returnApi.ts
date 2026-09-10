import axiosClient from '../lib/axiosClient';
import {
  ApiResponse,
  PageResponse,
  ReturnRequest,
  CreateReturnPayload,
  MarkReturningPayload,
  RefundPayload,
  AdminReturnFilterParams,
  ReturnRequestStatus,
} from '../types';

/**
 * Service quản lý Trả hàng & Hoàn tiền (Return API — Phase 3)
 * Kết nối Customer & Admin endpoints theo docs/08 §6.1/§6.2.
 */
export const returnApi = {
  // ==========================================
  // CUSTOMER ENDPOINTS
  // ==========================================

  /**
   * Tạo yêu cầu trả hàng cho một OrderItem của đơn COMPLETED (RET-01..07)
   */
  createReturn: (
    orderId: number,
    data: CreateReturnPayload
  ): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/orders/${orderId}/returns`, data),

  /**
   * Danh sách yêu cầu trả hàng của đơn (chỉ đơn của chính mình)
   */
  getOrderReturns: (orderId: number): Promise<ApiResponse<ReturnRequest[]>> =>
    axiosClient.get(`/orders/${orderId}/returns`),

  /**
   * Chi tiết yêu cầu trả hàng của customer
   */
  getReturnDetail: (returnRequestId: number): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.get(`/returns/${returnRequestId}`),

  /**
   * Customer xác nhận đã gửi hàng trả (APPROVED → RETURNING)
   */
  markReturning: (
    returnRequestId: number,
    data?: MarkReturningPayload
  ): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/returns/${returnRequestId}/mark-returning`, data),

  // ==========================================
  // ADMIN / MANAGER ENDPOINTS
  // ==========================================

  /**
   * Queue yêu cầu trả hàng (filter status + keyword + phân trang)
   */
  adminGetReturns: (
    params: AdminReturnFilterParams,
    signal?: AbortSignal
  ): Promise<ApiResponse<PageResponse<ReturnRequest>>> =>
    axiosClient.get('/admin/returns', { params, signal }),

  /**
   * Chi tiết yêu cầu trả hàng (Admin)
   */
  adminGetReturnDetail: (returnRequestId: number): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.get(`/admin/returns/${returnRequestId}`),

  /**
   * Duyệt yêu cầu (REQUESTED → APPROVED)
   */
  adminApprove: (
    returnRequestId: number,
    data?: { decisionNote?: string }
  ): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/admin/returns/${returnRequestId}/approve`, data),

  /**
   * Từ chối yêu cầu (REQUESTED → REJECTED, bắt buộc decisionNote)
   */
  adminReject: (
    returnRequestId: number,
    data: { decisionNote: string }
  ): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/admin/returns/${returnRequestId}/reject`, data),

  /**
   * Kho nhận hàng + cộng tồn kho một lần (RETURNING → RECEIVED)
   */
  adminReceive: (returnRequestId: number): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/admin/returns/${returnRequestId}/receive`),

  /**
   * Tạo / hoàn tất hoàn tiền thủ công (RECEIVED → REFUNDED khi complete)
   */
  adminRefund: (
    returnRequestId: number,
    data: RefundPayload
  ): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/admin/returns/${returnRequestId}/refund`, data),

  /**
   * Thay thế hàng: trừ tồn kho + tạo shipment thay thế (RECEIVED → REPLACED)
   */
  adminReplace: (returnRequestId: number): Promise<ApiResponse<ReturnRequest>> =>
    axiosClient.post(`/admin/returns/${returnRequestId}/replace`),
};

export type { ReturnRequestStatus };
export default returnApi;