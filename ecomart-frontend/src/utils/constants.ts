import { OrderStatus, ShipmentStatus } from '../types';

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

export const ROLES = {
  CUSTOMER: 'CUSTOMER',
  ADMIN: 'ADMIN',
} as const;
