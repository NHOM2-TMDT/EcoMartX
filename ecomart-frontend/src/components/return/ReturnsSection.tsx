import React, { useState, useEffect, useCallback } from 'react';
import {
  RotateCcw,
  Loader2,
  CheckCircle2,
  Truck,
  Banknote,
  Package,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { useToast } from '../../context/ToastContext';
import {
  Order,
  OrderItem,
  ReturnRequest,
  CustomAxiosError,
} from '../../types';
import {
  RETURN_STATUS_LABELS,
  RETURN_STATUS_BADGES,
  RETURN_REASON_LABELS,
  REFUND_STATUS_LABELS,
  REFUND_METHOD_LABELS,
} from '../../utils/constants';
import { resolveMediaUrl } from '../../utils/media';
import ReturnRequestModal from './ReturnRequestModal';

const RETURN_DEADLINE_DAYS = 7;

const formatDate = (dateStr?: string): string => {
  if (!dateStr) return '—';
  return new Intl.DateTimeFormat('vi-VN', {
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(dateStr));
};

const formatCurrency = (amount: number): string =>
  new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount || 0);

interface ReturnsSectionProps {
  order: Order;
}

export const ReturnsSection: React.FC<ReturnsSectionProps> = ({ order }) => {
  const { showToast } = useToast();
  const [returns, setReturns] = useState<ReturnRequest[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(false);
  const [modalTarget, setModalTarget] = useState<OrderItem | null>(null);
  const [markReturningInputs, setMarkReturningInputs] = useState<Record<number, string>>({});
  const [isMarkingId, setIsMarkingId] = useState<number | null>(null);

  const fetchReturns = useCallback(async (): Promise<void> => {
    setIsLoading(true);
    try {
      const res = await returnApi.getOrderReturns(order.id);
      setReturns(res.data || []);
    } catch {
      setReturns([]);
    } finally {
      setIsLoading(false);
    }
  }, [order.id]);

  useEffect(() => {
    fetchReturns();
  }, [fetchReturns]);

  const withinDeadline = (): boolean => {
    if (!order.completedAt) return false;
    const deadline = new Date(order.completedAt);
    deadline.setDate(deadline.getDate() + RETURN_DEADLINE_DAYS);
    return deadline.getTime() >= Date.now();
  };

  const isEligible = order.status === 'COMPLETED' && withinDeadline();

  const activeRequestedQuantity = (orderItemId: number): number =>
    returns
      .filter((r) => r.orderItemId === orderItemId && r.status !== 'REJECTED')
      .reduce((sum, r) => sum + r.requestedQuantity, 0);

  const remainingQuantity = (item: OrderItem): number =>
    Math.max(0, item.quantity - activeRequestedQuantity(item.id));

  const handleMarkReturning = async (returnRequestId: number): Promise<void> => {
    setIsMarkingId(returnRequestId);
    try {
      await returnApi.markReturning(returnRequestId, {
        returnTrackingCode: markReturningInputs[returnRequestId]?.trim() || undefined,
      });
      showToast('Đã xác nhận gửi hàng trả. Cửa hàng sẽ kiểm tra khi nhận hàng.', 'success');
      setMarkReturningInputs({});
      await fetchReturns();
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Không thể xác nhận gửi hàng trả.', 'error');
    } finally {
      setIsMarkingId(null);
    }
  };

  const renderReturnActionHint = (r: ReturnRequest): React.ReactNode => {
    switch (r.status) {
      case 'APPROVED':
        return (
          <div className="space-y-1.5">
            <p className="text-[11px] text-slate-500">
              Yêu cầu đã được duyệt. Vui lòng đóng gói và gửi hàng trả về cửa hàng.
            </p>
            <div className="flex gap-1.5">
              <input
                type="text"
                value={markReturningInputs[r.id] ?? ''}
                onChange={(e) =>
                  setMarkReturningInputs((prev) => ({ ...prev, [r.id]: e.target.value }))
                }
                placeholder="Mã vận đơn trả hàng (nếu có)"
                className="flex-1 p-2 bg-slate-50 border border-slate-200 rounded-lg text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500"
              />
              <button
                type="button"
                onClick={() => handleMarkReturning(r.id)}
                disabled={isMarkingId === r.id}
                className="px-3 py-2 bg-sky-600 hover:bg-sky-700 text-white text-[11px] font-bold rounded-lg flex items-center gap-1 disabled:opacity-50"
              >
                {isMarkingId === r.id ? (
                  <Loader2 className="w-3 h-3 animate-spin" />
                ) : (
                  <Truck className="w-3 h-3" />
                )}
                Đã gửi hàng trả
              </button>
            </div>
          </div>
        );
      case 'RETURNING':
        return (
          <p className="text-[11px] text-slate-500 flex items-center gap-1.5">
            <Truck className="w-3 h-3 text-sky-500" />
            Hàng đang được gửi trả. Cửa hàng sẽ xác nhận khi kho nhận hàng.
            {r.returnTrackingCode && (
              <span className="font-semibold text-slate-700">Mã vận đơn: {r.returnTrackingCode}</span>
            )}
          </p>
        );
      case 'RECEIVED':
        return (
          <p className="text-[11px] text-slate-500 flex items-center gap-1.5">
            <Package className="w-3 h-3 text-teal-500" />
            Kho đã nhận hàng. Cửa hàng đang xử lý hoàn tiền hoặc thay thế.
          </p>
        );
      case 'REFUNDED':
        return r.refund ? (
          <p className="text-[11px] text-emerald-700 flex items-center gap-1.5">
            <Banknote className="w-3 h-3" />
            Đã hoàn tiền {formatCurrency(r.refund.amount)} qua{' '}
            {REFUND_METHOD_LABELS[r.refund.method]} ({REFUND_STATUS_LABELS[r.refund.status]})
            {r.refund.processedAt && <span> — {formatDate(r.refund.processedAt)}</span>}
          </p>
        ) : (
          <p className="text-[11px] text-emerald-700 flex items-center gap-1.5">
            <CheckCircle2 className="w-3 h-3" /> Yêu cầu trả hàng đã hoàn tất (hoàn tiền)
          </p>
        );
      case 'REPLACED':
        return (
          <p className="text-[11px] text-violet-700 flex items-center gap-1.5">
            <Truck className="w-3 h-3" />
            Đã tạo shipment thay thế.
            {r.replacementShipment?.trackingCode && (
              <span className="font-semibold">Mã vận đơn: {r.replacementShipment.trackingCode}</span>
            )}
          </p>
        );
      case 'REJECTED':
        return (
          <p className="text-[11px] text-rose-600">
            Yêu cầu bị từ chối. {r.decisionNote && `Lý do: ${r.decisionNote}`}
          </p>
        );
      default:
        return (
          <p className="text-[11px] text-amber-600">
            Yêu cầu đang chờ cửa hàng duyệt (trong vòng 7 ngày kể từ ngày hoàn thành đơn).
          </p>
        );
    }
  };

  return (
    <div className="bg-white border border-gray-200/80 rounded-2xl shadow-sm p-5 space-y-4">
      <div className="flex items-center justify-between gap-2">
        <h2 className="text-sm font-bold text-slate-900 flex items-center gap-2">
          <RotateCcw className="w-4 h-4 text-emerald-600" />
          Trả Hàng / Đổi Trả
        </h2>
        {order.status === 'COMPLETED' && !withinDeadline() && (
          <span className="text-[10px] font-bold text-rose-500 bg-rose-50 border border-rose-100 px-2 py-1 rounded-lg">
            Đã quá hạn {RETURN_DEADLINE_DAYS} ngày
          </span>
        )}
      </div>

      {!isEligible && returns.length === 0 && (
        <p className="text-[11px] text-slate-400">
          {order.status === 'COMPLETED'
            ? 'Đã quá hạn yêu cầu trả hàng (7 ngày kể từ khi đơn hoàn thành).'
            : 'Yêu cầu trả hàng chỉ khả dụng khi đơn đã hoàn thành (COMPLETED).'}
        </p>
      )}

      {/* Yêu cầu trả hàng theo từng sản phẩm */}
      {isEligible && (
        <div className="divide-y divide-gray-50">
          {order.items.map((item) => {
            const remaining = remainingQuantity(item);
            return (
              <div key={item.id} className="flex items-center justify-between gap-3 py-2">
                <div className="min-w-0 flex-1">
                  <p className="text-xs font-bold text-slate-900 line-clamp-1">{item.productName}</p>
                  <p className="text-[11px] text-slate-400">
                    Đã mua {item.quantity} · Còn có thể trả: {remaining}
                  </p>
                </div>
                <button
                  type="button"
                  onClick={() => setModalTarget(item)}
                  disabled={remaining <= 0}
                  className="inline-flex items-center gap-1 px-3 py-1.5 bg-amber-50 hover:bg-amber-100 text-amber-700 text-[11px] font-bold rounded-xl border border-amber-200 transition-colors disabled:opacity-40 disabled:cursor-not-allowed"
                >
                  <RotateCcw className="w-3 h-3" />
                  Yêu cầu trả hàng
                </button>
              </div>
            );
          })}
        </div>
      )}

      {/* Danh sách yêu cầu trả hàng */}
      {isLoading ? (
        <div className="flex items-center justify-center py-6">
          <Loader2 className="w-5 h-5 animate-spin text-emerald-600" />
        </div>
      ) : returns.length > 0 ? (
        <div className="space-y-3">
          {returns.map((r) => (
            <div key={r.id} className="p-3 bg-slate-50 rounded-xl space-y-2">
              <div className="flex items-start justify-between gap-2">
                <div className="min-w-0 flex-1">
                  <p className="text-xs font-bold text-slate-900 line-clamp-1">
                    {r.productName} × {r.requestedQuantity}
                  </p>
                  <p className="text-[11px] text-slate-500 mt-0.5">
                    {RETURN_REASON_LABELS[r.reason]} · Yêu cầu lúc {formatDate(r.requestedAt)}
                  </p>
                </div>
                <span
                  className={`px-2 py-0.5 rounded-full text-[10px] font-bold whitespace-nowrap ${
                    RETURN_STATUS_BADGES[r.status]
                  }`}
                >
                  {RETURN_STATUS_LABELS[r.status]}
                </span>
              </div>

              {r.description && (
                <p className="text-[11px] text-slate-600 bg-white border border-gray-100 rounded-lg p-2">
                  {r.description}
                </p>
              )}

              {/* Evidence gallery */}
              {(r.evidenceImages ?? []).length > 0 && (
                <div className="flex gap-1.5 flex-wrap">
                  {r.evidenceImages?.map((img) => (
                    <a
                      key={img.id}
                      href={resolveMediaUrl(img.url)}
                      target="_blank"
                      rel="noreferrer"
                      className="w-12 h-12 rounded-lg overflow-hidden border border-gray-200 bg-white block"
                    >
                      <img
                        src={resolveMediaUrl(img.url)}
                        alt={`Bằng chứng ${img.displayOrder + 1}`}
                        className="w-full h-full object-cover"
                      />
                    </a>
                  ))}
                </div>
              )}

              {renderReturnActionHint(r)}
            </div>
          ))}
        </div>
      ) : (
        <p className="text-[11px] text-slate-400">Chưa có yêu cầu trả hàng nào cho đơn này.</p>
      )}

      {/* Modal tạo yêu cầu */}
      {modalTarget && (
        <ReturnRequestModal
          orderId={order.id}
          item={modalTarget}
          maxQuantity={remainingQuantity(modalTarget)}
          onSuccess={() => {
            setModalTarget(null);
            fetchReturns();
          }}
          onClose={() => setModalTarget(null)}
        />
      )}
    </div>
  );
};

export default ReturnsSection;