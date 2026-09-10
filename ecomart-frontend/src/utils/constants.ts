import {
  OrderStatus,
  ShipmentStatus,
  ReturnReason,
  ReturnRequestStatus,
  RefundStatus,
  RefundMethod,
} from '../types';

export const ORDER_STATUS: Record<OrderStatus, OrderStatus> = {
  PENDING: 'PENDING',
  CONFIRMED: 'CONFIRMED',
  SHIPPING: 'SHIPPING',
  DELIVERED: 'DELIVERED',
  DELIVERY_FAILED: 'DELIVERY_FAILED',
  COMPLETED: 'COMPLETED',
  CANCELLED: 'CANCELLED',
};

export const ORDER_STATUS_LABELS: Record<OrderStatus, string> = {
  PENDING: 'Chờ xác nhận',
  CONFIRMED: 'Đã xác nhận',
  SHIPPING: 'Đang giao hàng',
  DELIVERED: 'Đã giao',
  DELIVERY_FAILED: 'Giao thất bại',
  COMPLETED: 'Đã hoàn thành',
  CANCELLED: 'Đã hủy',
};

export const ORDER_STATUS_BADGES: Record<OrderStatus, string> = {
  PENDING: 'bg-amber-100 text-amber-800 border border-amber-200',
  CONFIRMED: 'bg-blue-100 text-blue-800 border border-blue-200',
  SHIPPING: 'bg-sky-100 text-sky-800 border border-sky-200',
  DELIVERED: 'bg-teal-100 text-teal-800 border border-teal-200',
  DELIVERY_FAILED: 'bg-orange-100 text-orange-800 border border-orange-200',
  COMPLETED: 'bg-emerald-100 text-emerald-800 border border-emerald-200',
  CANCELLED: 'bg-rose-100 text-rose-800 border border-rose-200',
};

export const SHIPMENT_STATUS_LABELS: Record<ShipmentStatus, string> = {
  CREATED: 'Đã tạo',
  SHIPPED: 'Đang giao',
  DELIVERED: 'Đã giao',
  DELIVERY_FAILED: 'Giao thất bại',
  CANCELLED: 'Đã hủy',
};

export const SHIPMENT_STATUS_BADGES: Record<ShipmentStatus, string> = {
  CREATED: 'bg-slate-100 text-slate-700 border border-slate-200',
  SHIPPED: 'bg-sky-100 text-sky-800 border border-sky-200',
  DELIVERED: 'bg-teal-100 text-teal-800 border border-teal-200',
  DELIVERY_FAILED: 'bg-orange-100 text-orange-800 border border-orange-200',
  CANCELLED: 'bg-rose-100 text-rose-800 border border-rose-200',
};

export const RETURN_STATUS_LABELS: Record<ReturnRequestStatus, string> = {
  REQUESTED: 'Chờ duyệt',
  APPROVED: 'Đã duyệt',
  REJECTED: 'Đã từ chối',
  RETURNING: 'Đang gửi hàng trả',
  RECEIVED: 'Kho đã nhận',
  REFUNDED: 'Đã hoàn tiền',
  REPLACED: 'Đã thay thế',
};

export const RETURN_STATUS_BADGES: Record<ReturnRequestStatus, string> = {
  REQUESTED: 'bg-amber-100 text-amber-800 border border-amber-200',
  APPROVED: 'bg-blue-100 text-blue-800 border border-blue-200',
  REJECTED: 'bg-rose-100 text-rose-800 border border-rose-200',
  RETURNING: 'bg-sky-100 text-sky-800 border border-sky-200',
  RECEIVED: 'bg-teal-100 text-teal-800 border border-teal-200',
  REFUNDED: 'bg-emerald-100 text-emerald-800 border border-emerald-200',
  REPLACED: 'bg-violet-100 text-violet-800 border border-violet-200',
};

export const RETURN_REASON_LABELS: Record<ReturnReason, string> = {
  WRONG_ITEM: 'Nhầm hàng',
  DAMAGED: 'Hàng bị hư hỏng',
  DEFECTIVE: 'Hàng lỗi',
  NOT_AS_DESCRIBED: 'Không đúng mô tả',
  CHANGE_MIND: 'Đổi ý không cần nữa',
  OTHER: 'Lý do khác',
};

export const REFUND_STATUS_LABELS: Record<RefundStatus, string> = {
  PENDING: 'Chờ xử lý',
  COMPLETED: 'Đã hoàn tiền',
  FAILED: 'Thất bại',
};

export const REFUND_STATUS_BADGES: Record<RefundStatus, string> = {
  PENDING: 'bg-amber-100 text-amber-800 border border-amber-200',
  COMPLETED: 'bg-emerald-100 text-emerald-800 border border-emerald-200',
  FAILED: 'bg-rose-100 text-rose-800 border border-rose-200',
};

export const REFUND_METHOD_LABELS: Record<RefundMethod, string> = {
  CASH: 'Tiền mặt',
  BANK_TRANSFER: 'Chuyển khoản',
};

export const ROLES = {
  CUSTOMER: 'CUSTOMER',
  ADMIN: 'ADMIN',
} as const;
