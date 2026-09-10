import React, { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import {
  ArrowLeft,
  Loader2,
  RotateCcw,
  AlertCircle,
  CheckCircle2,
  XCircle,
  Package,
  Banknote,
  Truck,
  ImageIcon,
  X,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { useToast } from '../../context/ToastContext';
import {
  ReturnRequest,
  RefundMethod,
  CustomAxiosError,
} from '../../types';
import {
  RETURN_STATUS_LABELS,
  RETURN_STATUS_BADGES,
  RETURN_REASON_LABELS,
  REFUND_METHOD_LABELS,
  REFUND_STATUS_LABELS,
  SHIPMENT_STATUS_LABELS,
} from '../../utils/constants';
import { resolveMediaUrl } from '../../utils/media';

const formatCurrency = (amount: number): string =>
  new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount || 0);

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

// =============================================
// Confirm Modal (Receive / Replace)
// =============================================
interface ConfirmModalProps {
  title: string;
  description: string;
  confirmLabel: string;
  danger?: boolean;
  isSubmitting: boolean;
  onConfirm: () => Promise<void>;
  onClose: () => void;
}

const ConfirmModal: React.FC<ConfirmModalProps> = ({
  title,
  description,
  confirmLabel,
  danger,
  isSubmitting,
  onConfirm,
  onClose,
}) => {
  return (
    <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl shadow-2xl w-full max-w-md p-6 space-y-4">
        <div className="flex items-center justify-between">
          <h2 className="text-sm font-bold text-slate-900">{title}</h2>
          <button type="button" onClick={onClose} className="p-1 hover:bg-slate-100 rounded-lg text-slate-400">
            <X className="w-4 h-4" />
          </button>
        </div>
        <div className={`flex items-start gap-2 p-3 rounded-xl border ${danger ? 'bg-amber-50 border-amber-200' : 'bg-sky-50 border-sky-200'}`}>
          <AlertCircle className={`w-4 h-4 flex-shrink-0 mt-0.5 ${danger ? 'text-amber-600' : 'text-sky-600'}`} />
          <p className={`text-xs ${danger ? 'text-amber-800' : 'text-sky-800'}`}>{description}</p>
        </div>
        <div className="flex gap-2 justify-end">
          <button type="button" onClick={onClose} className="px-4 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-xl">
            Đóng
          </button>
          <button
            type="button"
            onClick={onConfirm}
            disabled={isSubmitting}
            className={`px-4 py-2 text-white text-xs font-bold rounded-xl flex items-center gap-1.5 disabled:opacity-50 ${
              danger ? 'bg-amber-600 hover:bg-amber-700' : 'bg-teal-600 hover:bg-teal-700'
            }`}
          >
            {isSubmitting && <Loader2 className="w-3 h-3 animate-spin" />}
            {confirmLabel}
          </button>
        </div>
      </div>
    </div>
  );
};

// =============================================
// Main Component
// =============================================
export const AdminReturnDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [request, setRequest] = useState<ReturnRequest | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [isAction, setIsAction] = useState<boolean>(false);

  // Approve / Reject
  const [decisionNote, setDecisionNote] = useState<string>('');

  // Refund form
  const [refundAmount, setRefundAmount] = useState<string>('');
  const [refundMethod, setRefundMethod] = useState<RefundMethod>('BANK_TRANSFER');
  const [externalReference, setExternalReference] = useState<string>('');
  const [refundNote, setRefundNote] = useState<string>('');

  // Confirm modals
  const [confirmReceive, setConfirmReceive] = useState<boolean>(false);
  const [confirmReplace, setConfirmReplace] = useState<boolean>(false);

  const fetchDetail = useCallback(async (): Promise<void> => {
    if (!id) return;
    setIsLoading(true);
    try {
      const res = await returnApi.adminGetReturnDetail(Number(id));
      setRequest(res.data);
      const ceiling = (res.data.unitPrice || 0) * res.data.requestedQuantity;
      setRefundAmount(ceiling > 0 ? String(ceiling) : '');
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Không tìm thấy yêu cầu trả hàng.', 'error');
      navigate('/admin/returns');
    } finally {
      setIsLoading(false);
    }
  }, [id, navigate, showToast]);

  useEffect(() => {
    fetchDetail();
  }, [fetchDetail]);

  const runAction = async (action: () => Promise<unknown>, successMsg: string): Promise<void> => {
    setIsAction(true);
    try {
      await action();
      showToast(successMsg, 'success');
      setConfirmReceive(false);
      setConfirmReplace(false);
      await fetchDetail();
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Thao tác thất bại.', 'error');
    } finally {
      setIsAction(false);
    }
  };

  const handleApprove = (): Promise<void> =>
    runAction(() => returnApi.adminApprove(request!.id, { decisionNote: decisionNote.trim() || undefined }),
      'Đã duyệt yêu cầu trả hàng.');

  const handleReject = (): Promise<void> =>
    runAction(() => returnApi.adminReject(request!.id, { decisionNote: decisionNote.trim() }),
      'Đã từ chối yêu cầu trả hàng.');

  const handleReceive = (): Promise<void> =>
    runAction(() => returnApi.adminReceive(request!.id),
      'Đã xác nhận kho nhận hàng và cộng tồn kho.');

  const handleRefund = (complete: boolean): Promise<void> => {
    if (!request) return Promise.resolve();
    const amount = Number(refundAmount);
    if (!amount || amount <= 0) {
      showToast('Vui lòng nhập số tiền hoàn hợp lệ.', 'warning');
      return Promise.resolve();
    }
    const ceiling = (request.unitPrice || 0) * request.requestedQuantity;
    if (amount > ceiling) {
      showToast(`Số tiền hoàn vượt hạn mức (tối đa ${formatCurrency(ceiling)}).`, 'warning');
      return Promise.resolve();
    }
    return runAction(
      () =>
        returnApi.adminRefund(request!.id, {
          amount,
          method: refundMethod,
          externalReference: externalReference.trim() || undefined,
          note: refundNote.trim() || undefined,
          complete,
        }),
      complete ? 'Đã hoàn tất hoàn tiền.' : 'Đã tạo bản ghi hoàn tiền (PENDING).'
    );
  };

  const handleReplace = (): Promise<void> =>
    runAction(() => returnApi.adminReplace(request!.id),
      'Đã tạo shipment thay thế và trừ tồn kho.');

  if (isLoading) {
    return (
      <div className="flex items-center justify-center py-24">
        <Loader2 className="w-8 h-8 animate-spin text-emerald-600" />
      </div>
    );
  }

  if (!request) return null;

  const ceiling = (request.unitPrice || 0) * request.requestedQuantity;

  return (
    <>
      {confirmReceive && (
        <ConfirmModal
          title="Xác nhận kho đã nhận hàng"
          description="Tồn kho sẽ được cộng MỘT LẦN đúng số lượng trả. Thao tác này không thể hoàn tác."
          confirmLabel="Xác nhận nhận hàng"
          danger
          isSubmitting={isAction}
          onConfirm={handleReceive}
          onClose={() => setConfirmReceive(false)}
        />
      )}
      {confirmReplace && (
        <ConfirmModal
          title="Thay thế hàng"
          description="Hệ thống sẽ trừ tồn kho và tạo shipment thay thế (phí 0). Yêu cầu sẽ chuyển sang ĐÃ THAY THẾ."
          confirmLabel="Tạo shipment thay thế"
          isSubmitting={isAction}
          onConfirm={handleReplace}
          onClose={() => setConfirmReplace(false)}
        />
      )}

      <div className="space-y-6 pb-8">
        {/* Header */}
        <div className="flex flex-wrap items-center justify-between gap-4 bg-white p-5 rounded-2xl border border-gray-200/80 shadow-sm">
          <div className="flex items-center gap-3">
            <button
              type="button"
              onClick={() => navigate('/admin/returns')}
              className="p-2 hover:bg-slate-100 rounded-xl transition-colors text-slate-500"
              aria-label="Quay lại"
            >
              <ArrowLeft className="w-4 h-4" />
            </button>
            <div>
              <h1 className="text-lg font-bold text-slate-900">Yêu cầu trả hàng #{request.id}</h1>
              <p className="text-xs text-slate-400">
                Đơn <Link to={`/admin/orders/${request.orderId}`} className="text-emerald-600 font-bold hover:underline">
                  #{request.orderCode}
                </Link>{' '}
                · Yêu cầu lúc {formatDate(request.requestedAt)}
              </p>
            </div>
          </div>
          <span className={`px-3 py-1 rounded-full text-xs font-bold ${RETURN_STATUS_BADGES[request.status]}`}>
            {RETURN_STATUS_LABELS[request.status]}
          </span>
        </div>

        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
          {/* Thông tin yêu cầu */}
          <div className="lg:col-span-2 space-y-4">
            {/* Sản phẩm + lý do */}
            <div className="bg-white border border-gray-200/80 rounded-2xl shadow-sm p-5 space-y-3">
              <h2 className="text-sm font-bold text-slate-900">Thông Tin Yêu Cầu</h2>
              <div className="flex items-center gap-3 p-3 bg-slate-50 rounded-xl">
                {request.productImageUrl ? (
                  <img src={request.productImageUrl} alt={request.productName} className="w-14 h-14 rounded-xl object-cover bg-white" />
                ) : (
                  <div className="w-14 h-14 rounded-xl bg-slate-200 flex items-center justify-center">
                    <Package className="w-6 h-6 text-slate-400" />
                  </div>
                )}
                <div className="min-w-0 flex-1">
                  <p className="text-xs font-bold text-slate-900 line-clamp-1">{request.productName}</p>
                  <p className="text-[11px] text-slate-400 mt-0.5">
                    {formatCurrency(request.unitPrice || 0)} · Trả {request.requestedQuantity} sản phẩm
                  </p>
                </div>
                <div className="text-right">
                  <p className="text-[11px] font-bold text-slate-500">{RETURN_REASON_LABELS[request.reason]}</p>
                  <p className="text-[11px] text-slate-400">Hạn mức hoàn: {formatCurrency(ceiling)}</p>
                </div>
              </div>

              {request.description && (
                <div>
                  <p className="text-xs font-bold text-slate-700 mb-1">Mô tả của khách</p>
                  <p className="text-xs text-slate-600 bg-slate-50 border border-gray-100 rounded-xl p-3">{request.description}</p>
                </div>
              )}

              {request.decisionNote && (
                <div>
                  <p className="text-xs font-bold text-slate-700 mb-1">Ghi chú quyết định</p>
                  <p className="text-xs text-slate-600 bg-amber-50 border border-amber-100 rounded-xl p-3">{request.decisionNote}</p>
                </div>
              )}

              {/* Evidence */}
              <div>
                <p className="text-xs font-bold text-slate-700 mb-1.5 flex items-center gap-1.5">
                  <ImageIcon className="w-3.5 h-3.5 text-emerald-600" /> Ảnh bằng chứng
                </p>
                {(request.evidenceImages ?? []).length === 0 ? (
                  <p className="text-[11px] text-slate-400">Không có ảnh.</p>
                ) : (
                  <div className="flex gap-2 flex-wrap">
                    {request.evidenceImages?.map((img) => (
                      <a
                        key={img.id}
                        href={resolveMediaUrl(img.url)}
                        target="_blank"
                        rel="noreferrer"
                        className="w-24 h-24 rounded-xl overflow-hidden border border-gray-200 bg-slate-100 block"
                      >
                        <img src={resolveMediaUrl(img.url)} alt={`Bằng chứng ${img.displayOrder + 1}`} className="w-full h-full object-cover" />
                      </a>
                    ))}
                  </div>
                )}
              </div>

              {/* Timeline */}
              <div className="grid grid-cols-2 gap-2 text-[11px]">
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-400">Yêu cầu lúc</p>
                  <p className="font-bold text-slate-700 mt-0.5">{formatDate(request.requestedAt)}</p>
                </div>
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-400">Duyệt lúc</p>
                  <p className="font-bold text-slate-700 mt-0.5">{formatDate(request.approvedAt)}</p>
                </div>
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-400">Kho nhận lúc</p>
                  <p className="font-bold text-slate-700 mt-0.5">{formatDate(request.receivedAt)}</p>
                </div>
                <div className="bg-slate-50 rounded-lg p-2.5">
                  <p className="text-slate-400">Hoàn tất lúc</p>
                  <p className="font-bold text-slate-700 mt-0.5">{formatDate(request.resolvedAt)}</p>
                </div>
              </div>
            </div>

            {/* Refund / Replacement result */}
            {request.refund && (
              <div className="bg-white border border-gray-200/80 rounded-2xl shadow-sm p-5 space-y-2">
                <h2 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                  <Banknote className="w-4 h-4 text-emerald-600" /> Thông Tin Hoàn Tiền
                </h2>
                <div className="flex justify-between text-xs text-slate-600">
                  <span>Số tiền:</span>
                  <span className="font-extrabold text-emerald-700">{formatCurrency(request.refund.amount)}</span>
                </div>
                <div className="flex justify-between text-xs text-slate-600">
                  <span>Phương thức:</span>
                  <span className="font-semibold">{REFUND_METHOD_LABELS[request.refund.method]}</span>
                </div>
                <div className="flex justify-between text-xs text-slate-600">
                  <span>Trạng thái:</span>
                  <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${request.refund.status === 'COMPLETED' ? 'bg-emerald-100 text-emerald-800' : 'bg-amber-100 text-amber-800'}`}>
                    {REFUND_STATUS_LABELS[request.refund.status]}
                  </span>
                </div>
                {request.refund.externalReference && (
                  <div className="flex justify-between text-xs text-slate-600">
                    <span>Tham chiếu ngoài:</span>
                    <span className="font-mono font-semibold">{request.refund.externalReference}</span>
                  </div>
                )}
                {request.refund.processedAt && (
                  <div className="flex justify-between text-xs text-slate-600">
                    <span>Xử lý lúc:</span>
                    <span className="font-semibold">{formatDate(request.refund.processedAt)}</span>
                  </div>
                )}
                {request.refund.note && (
                  <p className="text-[11px] text-slate-500 bg-slate-50 rounded-lg p-2">{request.refund.note}</p>
                )}
              </div>
            )}

            {request.replacementShipment && (
              <div className="bg-white border border-gray-200/80 rounded-2xl shadow-sm p-5 space-y-2">
                <h2 className="text-sm font-bold text-slate-900 flex items-center gap-2">
                  <Truck className="w-4 h-4 text-violet-600" /> Shipment Thay Thế
                </h2>
                <div className="flex justify-between text-xs text-slate-600">
                  <span>Đơn vị vận chuyển:</span>
                  <span className="font-semibold">{request.replacementShipment.provider}</span>
                </div>
                <div className="flex justify-between text-xs text-slate-600">
                  <span>Trạng thái:</span>
                  <span className="font-semibold">{SHIPMENT_STATUS_LABELS[request.replacementShipment.status]}</span>
                </div>
                {request.replacementShipment.trackingCode && (
                  <div className="flex justify-between text-xs text-slate-600">
                    <span>Mã vận đơn:</span>
                    <span className="font-mono font-semibold">{request.replacementShipment.trackingCode}</span>
                  </div>
                )}
                {request.replacementShipment.estimatedDeliveryAt && (
                  <div className="flex justify-between text-xs text-slate-600">
                    <span>Dự kiến giao:</span>
                    <span className="font-semibold">{formatDate(request.replacementShipment.estimatedDeliveryAt)}</span>
                  </div>
                )}
              </div>
            )}
          </div>

          {/* Panel xử lý */}
          <div className="space-y-4">
            <div className="bg-white border border-gray-200/80 rounded-2xl shadow-sm p-4 space-y-3">
              <h3 className="text-xs font-bold text-slate-900">Xử Lý Yêu Cầu</h3>

              {request.status === 'REQUESTED' && (
                <div className="space-y-3">
                  <div>
                    <label className="block text-[11px] font-bold text-slate-700 mb-1">Ghi chú quyết định</label>
                    <textarea
                      rows={3}
                      value={decisionNote}
                      onChange={(e) => setDecisionNote(e.target.value)}
                      placeholder="Ghi chú cho khách (bắt buộc khi từ chối)..."
                      className="w-full p-2.5 bg-slate-50 border border-slate-200 rounded-xl text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500 resize-none"
                    />
                  </div>
                  <button
                    type="button"
                    onClick={handleApprove}
                    disabled={isAction}
                    className="w-full py-2.5 bg-blue-600 hover:bg-blue-700 text-white text-xs font-bold rounded-xl flex items-center justify-center gap-1.5 disabled:opacity-50"
                  >
                    {isAction ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <CheckCircle2 className="w-3.5 h-3.5" />}
                    Duyệt Yêu Cầu
                  </button>
                  <button
                    type="button"
                    onClick={handleReject}
                    disabled={isAction}
                    className="w-full py-2.5 bg-rose-50 hover:bg-rose-100 text-rose-600 text-xs font-bold rounded-xl border border-rose-200 flex items-center justify-center gap-1.5 disabled:opacity-50"
                  >
                    <XCircle className="w-3.5 h-3.5" />
                    Từ Chối
                  </button>
                </div>
              )}

              {request.status === 'APPROVED' && (
                <p className="text-[11px] text-slate-500">
                  Yêu cầu đã duyệt. Đang chờ khách hàng gửi hàng trả về cửa hàng.
                  {request.returnTrackingCode && (
                    <span className="block mt-1 font-semibold text-slate-700">
                      Mã vận đơn trả hàng: {request.returnTrackingCode}
                    </span>
                  )}
                </p>
              )}

              {request.status === 'RETURNING' && (
                <div className="space-y-2">
                  <p className="text-[11px] text-slate-500">
                    Khách đang gửi hàng trả. Khi kho nhận hàng và kiểm tra, xác nhận để cộng tồn kho.
                    {request.returnTrackingCode && (
                      <span className="block mt-1 font-semibold text-slate-700">Mã vận đơn trả hàng: {request.returnTrackingCode}</span>
                    )}
                  </p>
                  <button
                    type="button"
                    onClick={() => setConfirmReceive(true)}
                    disabled={isAction}
                    className="w-full py-2.5 bg-teal-600 hover:bg-teal-700 text-white text-xs font-bold rounded-xl flex items-center justify-center gap-1.5 disabled:opacity-50"
                  >
                    {isAction ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <Package className="w-3.5 h-3.5" />}
                    Kho Đã Nhận Hàng
                  </button>
                </div>
              )}

              {request.status === 'RECEIVED' && (
                <div className="space-y-3">
                  <p className="text-[11px] text-slate-500">
                    Kho đã nhận hàng ({formatDate(request.receivedAt)}). Chọn hoàn tiền hoặc thay thế (RET-10 — chỉ một trong hai).
                  </p>

                  {/* Refund form */}
                  <div className="space-y-2 p-3 bg-slate-50 rounded-xl">
                    <p className="text-[11px] font-bold text-slate-700 flex items-center gap-1.5">
                      <Banknote className="w-3 h-3 text-emerald-600" /> Hoàn Tiền Thủ Công
                    </p>
                    <div>
                      <label className="block text-[10px] font-bold text-slate-500 mb-1">Số tiền (tối đa {formatCurrency(ceiling)})</label>
                      <input
                        type="number"
                        min={0.01}
                        step={1000}
                        value={refundAmount}
                        onChange={(e) => setRefundAmount(e.target.value)}
                        className="w-full p-2 bg-white border border-slate-200 rounded-lg text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500"
                      />
                    </div>
                    <div>
                      <label className="block text-[10px] font-bold text-slate-500 mb-1">Phương thức</label>
                      <select
                        value={refundMethod}
                        onChange={(e) => setRefundMethod(e.target.value as RefundMethod)}
                        className="w-full p-2 bg-white border border-slate-200 rounded-lg text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500"
                      >
                        <option value="BANK_TRANSFER">Chuyển khoản</option>
                        <option value="CASH">Tiền mặt</option>
                      </select>
                    </div>
                    <div>
                      <label className="block text-[10px] font-bold text-slate-500 mb-1">Mã tham chiếu ngoài</label>
                      <input
                        type="text"
                        value={externalReference}
                        onChange={(e) => setExternalReference(e.target.value)}
                        placeholder="Ví dụ: mã giao dịch ngân hàng"
                        className="w-full p-2 bg-white border border-slate-200 rounded-lg text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500"
                      />
                    </div>
                    <div>
                      <label className="block text-[10px] font-bold text-slate-500 mb-1">Ghi chú</label>
                      <textarea
                        rows={2}
                        value={refundNote}
                        onChange={(e) => setRefundNote(e.target.value)}
                        className="w-full p-2 bg-white border border-slate-200 rounded-lg text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500 resize-none"
                      />
                    </div>
                    <div className="flex gap-1.5 pt-1">
                      <button
                        type="button"
                        onClick={() => handleRefund(false)}
                        disabled={isAction}
                        className="flex-1 py-2 bg-slate-700 hover:bg-slate-800 text-white text-[11px] font-bold rounded-lg disabled:opacity-50"
                      >
                        Lưu (PENDING)
                      </button>
                      <button
                        type="button"
                        onClick={() => handleRefund(true)}
                        disabled={isAction}
                        className="flex-1 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold rounded-lg flex items-center justify-center gap-1 disabled:opacity-50"
                      >
                        {isAction ? <Loader2 className="w-3 h-3 animate-spin" /> : <CheckCircle2 className="w-3 h-3" />}
                        Hoàn Tất
                      </button>
                    </div>
                  </div>

                  {/* Replace */}
                  <div className="space-y-2 p-3 bg-slate-50 rounded-xl">
                    <p className="text-[11px] font-bold text-slate-700 flex items-center gap-1.5">
                      <Truck className="w-3 h-3 text-violet-600" /> Thay Thế Hàng
                    </p>
                    <p className="text-[10px] text-slate-500">
                      Trừ tồn kho và tạo shipment thay thế (phí 0). Không được thực hiện nếu đã tạo hoàn tiền.
                    </p>
                    <button
                      type="button"
                      onClick={() => setConfirmReplace(true)}
                      disabled={isAction}
                      className="w-full py-2.5 bg-violet-600 hover:bg-violet-700 text-white text-xs font-bold rounded-xl flex items-center justify-center gap-1.5 disabled:opacity-50"
                    >
                      {isAction ? <Loader2 className="w-3.5 h-3.5 animate-spin" /> : <RotateCcw className="w-3.5 h-3.5" />}
                      Thay Thế Hàng
                    </button>
                  </div>
                </div>
              )}

              {request.status === 'REFUNDED' && (
                <p className="text-[11px] text-emerald-700 flex items-center gap-1.5">
                  <CheckCircle2 className="w-3 h-3" /> Đã hoàn tất hoàn tiền cho khách hàng.
                </p>
              )}

              {request.status === 'REPLACED' && (
                <p className="text-[11px] text-violet-700 flex items-center gap-1.5">
                  <Truck className="w-3 h-3" /> Đã tạo shipment thay thế. Theo dõi ở panel Shipment Thay Thế.
                </p>
              )}

              {request.status === 'REJECTED' && (
                <p className="text-[11px] text-rose-600">
                  Yêu cầu đã bị từ chối. {request.decisionNote && `Lý do: ${request.decisionNote}`}
                </p>
              )}
            </div>
          </div>
        </div>
      </div>
    </>
  );
};

export default AdminReturnDetailPage;