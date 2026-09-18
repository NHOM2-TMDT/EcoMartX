import React, { useEffect, useState, useCallback } from 'react';
import { Link } from 'react-router-dom';
import {
  RotateCcw,
  Package,
  Clock,
  CheckCircle2,
  XCircle,
  Truck,
  AlertTriangle,
  ArrowRight,
  ShieldCheck,
  ChevronRight,
  Loader2,
  ExternalLink,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { useToast } from '../../context/ToastContext';
import { ReturnRequest, ReturnRequestStatus, ReturnRequestType } from '../../types';
import ShippingTrackingModal from '../../components/shipping/ShippingTrackingModal';

export const CustomerReturnsPage: React.FC = () => {
  const { showToast } = useToast();

  const [requests, setRequests] = useState<ReturnRequest[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [activeTab, setActiveTab] = useState<string>('ALL');
  const [selectedTrackingNumber, setSelectedTrackingNumber] = useState<string | null>(null);
  const [cancellingId, setCancellingId] = useState<number | null>(null);

  const fetchRequests = useCallback(() => {
    setIsLoading(true);
    const statusParam = activeTab === 'ALL' ? undefined : (activeTab as ReturnRequestStatus);

    returnApi
      .getMyReturns({ status: statusParam, page: 1, pageSize: 50 })
      .then((res) => {
        if (res.data) {
          setRequests(res.data.items || res.data.content || []);
        }
      })
      .catch((err) => {
        showToast(err?.response?.data?.message || 'Không thể tải danh sách đổi trả', 'error');
      })
      .finally(() => setIsLoading(false));
  }, [activeTab]);

  useEffect(() => {
    fetchRequests();
  }, [fetchRequests]);

  const handleCancel = async (requestId: number) => {
    if (!window.confirm('Bạn có chắc chắn muốn hủy yêu cầu đổi trả này không?')) return;
    setCancellingId(requestId);
    try {
      await returnApi.cancelReturn(requestId);
      showToast('Đã hủy yêu cầu đổi trả thành công', 'success');
      fetchRequests();
    } catch (err: any) {
      showToast(err?.response?.data?.message || 'Không thể hủy yêu cầu', 'error');
    } finally {
      setCancellingId(null);
    }
  };

  const formatDate = (dateStr?: string): string => {
    if (!dateStr) return '';
    return new Intl.DateTimeFormat('vi-VN', {
      day: '2-digit',
      month: '2-digit',
      year: 'numeric',
      hour: '2-digit',
      minute: '2-digit',
    }).format(new Date(dateStr));
  };

  const getStatusConfig = (status: ReturnRequestStatus) => {
    const configs: Record<ReturnRequestStatus, { label: string; color: string; icon: any }> = {
      PENDING: { label: 'Chờ duyệt', color: 'bg-amber-50 text-amber-700 border-amber-200', icon: Clock },
      APPROVED: { label: 'Đã duyệt (Chờ lấy hàng)', color: 'bg-blue-50 text-blue-700 border-blue-200', icon: CheckCircle2 },
      PICKING: { label: 'Bưu tá đang lấy hàng', color: 'bg-indigo-50 text-indigo-700 border-indigo-200', icon: Truck },
      RETURNING: { label: 'Đang chuyển về kho', color: 'bg-indigo-50 text-indigo-700 border-indigo-200', icon: Truck },
      QC_INSPECTING: { label: 'Kho đang kiểm định (QC)', color: 'bg-purple-50 text-purple-700 border-purple-200', icon: Package },
      QC_PASSED: { label: 'QC Đạt yêu cầu', color: 'bg-emerald-50 text-emerald-700 border-emerald-200', icon: CheckCircle2 },
      QC_FAILED: { label: 'QC Không đạt (Trả lại khách)', color: 'bg-rose-50 text-rose-700 border-rose-200', icon: AlertTriangle },
      COMPLETED: { label: 'Hoàn tất xử lý', color: 'bg-emerald-50 text-emerald-700 border-emerald-200', icon: CheckCircle2 },
      REJECTED: { label: 'Đã từ chối', color: 'bg-rose-50 text-rose-700 border-rose-200', icon: XCircle },
      CANCELLED: { label: 'Khách đã hủy', color: 'bg-slate-100 text-slate-700 border-slate-200', icon: XCircle },
    };
    return configs[status] || { label: status, color: 'bg-slate-100 text-slate-700 border-slate-200', icon: Clock };
  };

  const getTypeLabel = (type: ReturnRequestType) => {
    const map: Record<ReturnRequestType, string> = {
      RETURN_REFUND: 'Trả hàng & Hoàn tiền',
      RETURN_EXCHANGE: 'Đổi sản phẩm mới',
      WARRANTY: 'Bảo hành chính hãng',
    };
    return map[type] || type;
  };

  return (
    <div className="max-w-5xl mx-auto px-4 py-8 space-y-6">
      {/* Page Title */}
      <div className="flex items-center justify-between">
        <div>
          <h1 className="text-xl font-black text-slate-900 flex items-center gap-2">
            <RotateCcw className="w-6 h-6 text-emerald-600" />
            Yêu Cầu Đổi Trả & Bảo Hành Của Tôi
          </h1>
          <p className="text-xs text-slate-500 mt-1">
            Theo dõi tiến độ duyệt, lịch trình thu hồi bưu kiện và kết quả hoàn tiền
          </p>
        </div>
        <Link
          to="/orders"
          className="text-xs font-bold text-emerald-600 hover:text-emerald-700 flex items-center gap-1"
        >
          Xem lịch sử đơn hàng <ArrowRight className="w-3.5 h-3.5" />
        </Link>
      </div>

      {/* Tabs */}
      <div className="flex gap-2 border-b border-slate-200 pb-1 overflow-x-auto text-xs font-bold">
        {[
          { key: 'ALL', label: 'Tất cả' },
          { key: 'PENDING', label: 'Chờ duyệt' },
          { key: 'APPROVED', label: 'Đang thu hồi' },
          { key: 'QC_INSPECTING', label: 'Kiểm định QC' },
          { key: 'COMPLETED', label: 'Hoàn tất' },
          { key: 'REJECTED', label: 'Từ chối' },
        ].map((tab) => (
          <button
            key={tab.key}
            onClick={() => setActiveTab(tab.key)}
            className={`px-4 py-2 rounded-t-xl transition-all ${
              activeTab === tab.key
                ? 'border-b-2 border-emerald-600 text-emerald-700 bg-emerald-50/50'
                : 'text-slate-500 hover:text-slate-800'
            }`}
          >
            {tab.label}
          </button>
        ))}
      </div>

      {/* Request List */}
      {isLoading ? (
        <div className="py-20 flex flex-col items-center justify-center gap-3 text-slate-400">
          <Loader2 className="w-8 h-8 animate-spin text-emerald-600" />
          <p className="text-xs font-medium">Đang tải danh sách yêu cầu...</p>
        </div>
      ) : requests.length === 0 ? (
        <div className="p-12 text-center bg-white border border-slate-200/80 rounded-2xl space-y-3">
          <div className="w-12 h-12 rounded-full bg-slate-100 flex items-center justify-center mx-auto text-slate-400">
            <RotateCcw className="w-6 h-6" />
          </div>
          <h3 className="text-sm font-bold text-slate-900">Chưa có yêu cầu đổi trả nào</h3>
          <p className="text-xs text-slate-500 max-w-sm mx-auto">
            Khi bạn có sản phẩm cần đổi trả hoặc bảo hành trong các đơn hàng đã hoàn tất, yêu cầu sẽ hiển thị tại đây.
          </p>
          <Link
            to="/orders"
            className="inline-block mt-2 px-4 py-2 bg-emerald-600 text-white rounded-xl text-xs font-bold hover:bg-emerald-700 transition-colors shadow-sm"
          >
            Kiểm tra đơn hàng đã mua
          </Link>
        </div>
      ) : (
        <div className="space-y-4">
          {requests.map((req) => {
            const statusCfg = getStatusConfig(req.status);
            const StatusIcon = statusCfg.icon;

            return (
              <div
                key={req.id}
                className="bg-white border border-slate-200/80 rounded-2xl shadow-sm p-5 space-y-4 hover:border-slate-300 transition-all"
              >
                {/* Header row */}
                <div className="flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
                  <div>
                    <div className="flex items-center gap-2">
                      <span className="font-mono text-xs font-black text-slate-900">{req.requestCode}</span>
                      <span className="text-slate-300">•</span>
                      <span className="text-xs font-bold text-emerald-600">{getTypeLabel(req.requestType)}</span>
                    </div>
                    <p className="text-[11px] text-slate-400 mt-0.5">
                      Đơn hàng #{req.orderCode} • Tạo lúc: {formatDate(req.createdAt)}
                    </p>
                  </div>

                  <div className="flex items-center gap-2">
                    <span
                      className={`inline-flex items-center gap-1 px-3 py-1 rounded-full text-xs font-bold border ${statusCfg.color}`}
                    >
                      <StatusIcon className="w-3.5 h-3.5" />
                      {statusCfg.label}
                    </span>
                  </div>
                </div>

                {/* Items */}
                <div className="space-y-2">
                  {req.items.map((item) => (
                    <div key={item.id} className="flex items-center justify-between text-xs gap-3">
                      <div className="flex items-center gap-2.5 min-w-0 flex-1">
                        {item.productImageUrl ? (
                          <img
                            src={item.productImageUrl}
                            alt=""
                            className="w-10 h-10 rounded-lg object-cover border border-slate-100 flex-shrink-0"
                          />
                        ) : (
                          <div className="w-10 h-10 rounded-lg bg-slate-100 flex items-center justify-center flex-shrink-0">
                            <Package className="w-5 h-5 text-slate-400" />
                          </div>
                        )}
                        <span className="font-bold text-slate-800 truncate">{item.productName}</span>
                      </div>
                      <div className="text-right flex-shrink-0">
                        <span className="text-slate-500 block">
                          SL: <strong className="text-slate-800">{item.quantity}</strong> ×{' '}
                          {item.unitPrice.toLocaleString('vi-VN')} ₫
                        </span>
                      </div>
                    </div>
                  ))}
                </div>

                {/* Info summary */}
                <div className="grid grid-cols-1 md:grid-cols-2 gap-3 p-3.5 bg-slate-50 rounded-xl text-xs">
                  <div>
                    <span className="text-slate-400 font-medium">Lý do:</span>{' '}
                    <span className="font-semibold text-slate-800">{req.reason}</span>
                    {req.customerNote && (
                      <p className="text-slate-500 mt-1 italic">"{req.customerNote}"</p>
                    )}
                  </div>
                  <div>
                    <span className="text-slate-400 font-medium">Địa chỉ lấy hàng:</span>{' '}
                    <span className="font-semibold text-slate-800">{req.pickupAddress}</span>
                  </div>
                </div>

                {/* Reverse Shipping tracking / QC notes if any */}
                {req.reverseShipping && (
                  <div className="p-3 bg-blue-50/60 border border-blue-200 rounded-xl flex items-center justify-between text-xs">
                    <div className="flex items-center gap-2">
                      <Truck className="w-4 h-4 text-blue-600" />
                      <div>
                        <span className="font-bold text-slate-900">Vận đơn thu hồi: </span>
                        <span className="font-mono font-semibold text-blue-700">
                          {req.reverseShipping.trackingNumber}
                        </span>
                      </div>
                    </div>
                    <button
                      type="button"
                      onClick={() => setSelectedTrackingNumber(req.reverseShipping!.trackingNumber)}
                      className="px-3 py-1 bg-white hover:bg-blue-50 text-blue-700 border border-blue-300 rounded-lg font-bold text-[11px] transition-colors shadow-2xs"
                    >
                      Tra cứu hành trình
                    </button>
                  </div>
                )}

                {req.adminNote && (
                  <div className="p-3 bg-amber-50 border border-amber-200 rounded-xl text-xs text-amber-800">
                    <span className="font-bold">CSKH ghi chú: </span> {req.adminNote}
                  </div>
                )}

                {req.rejectionReason && (
                  <div className="p-3 bg-rose-50 border border-rose-200 rounded-xl text-xs text-rose-800">
                    <span className="font-bold">Lý do từ chối: </span> {req.rejectionReason}
                  </div>
                )}

                {req.qcNotes && (
                  <div className="p-3 bg-purple-50 border border-purple-200 rounded-xl text-xs text-purple-800">
                    <span className="font-bold">Kết quả kiểm định Kho QC: </span> {req.qcNotes}
                  </div>
                )}

                {/* Footer action */}
                <div className="flex items-center justify-between pt-1">
                  {req.refundAmount && req.refundAmount > 0 ? (
                    <span className="text-xs font-bold text-slate-600">
                      Tiền hoàn: <span className="font-black text-emerald-600">{req.refundAmount.toLocaleString('vi-VN')} ₫</span>
                    </span>
                  ) : (
                    <div />
                  )}

                  {req.status === 'PENDING' && (
                    <button
                      type="button"
                      disabled={cancellingId === req.id}
                      onClick={() => handleCancel(req.id)}
                      className="px-3 py-1.5 bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 rounded-lg text-xs font-bold transition-colors disabled:opacity-50"
                    >
                      {cancellingId === req.id ? 'Đang hủy...' : 'Hủy yêu cầu này'}
                    </button>
                  )}
                </div>
              </div>
            );
          })}
        </div>
      )}

      {/* Tracking Modal */}
      {selectedTrackingNumber && (
        <ShippingTrackingModal
          trackingNumber={selectedTrackingNumber}
          onClose={() => setSelectedTrackingNumber(null)}
        />
      )}
    </div>
  );
};
export default CustomerReturnsPage;
