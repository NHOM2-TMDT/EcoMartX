import React, { useState, useEffect, useCallback } from 'react';
import {
  Truck,
  RotateCcw,
  ArrowRight,
  Clock,
  CheckCircle2,
  XCircle,
  RefreshCw,
  Loader2,
  Package,
  Calculator,
  Zap,
} from 'lucide-react';
import { shippingApi } from '../../services/shippingApi';
import { useToast } from '../../context/ToastContext';
import {
  ShippingOrder,
  ShippingCarrier,
  ShippingStatus,
  ShippingType,
  CustomAxiosError,
} from '../../types';
import { ShippingTrackingModal } from '../../components/shipping/ShippingTrackingModal';

const TYPE_TABS: { value: 'ALL' | ShippingType; label: string }[] = [
  { value: 'ALL', label: 'Tất cả vận đơn' },
  { value: 'FORWARD', label: 'Chiều đi (Giao khách)' },
  { value: 'REVERSE', label: 'Chiều về (Thu hồi hàng)' },
];

const CARRIER_OPTIONS: { value: string; label: string }[] = [
  { value: '', label: 'Tất cả đơn vị vận chuyển' },
  { value: 'ECO_EXPRESS', label: 'Eco Express (Nội bộ)' },
  { value: 'GHN', label: 'Giao Hàng Nhanh (GHN)' },
  { value: 'GHTK', label: 'Giao Hàng Tiết Kiệm (GHTK)' },
  { value: 'VIETTEL_POST', label: 'Viettel Post' },
];

const STATUS_OPTIONS: { value: string; label: string }[] = [
  { value: '', label: 'Tất cả trạng thái' },
  { value: 'READY_TO_PICK', label: 'Chờ lấy hàng' },
  { value: 'PICKING', label: 'Đang lấy hàng' },
  { value: 'DELIVERING', label: 'Đang giao / trung chuyển' },
  { value: 'ARRIVED_AT_LOCAL_HUB', label: 'Đã đến bưu cục phát (Giao trong 24h)' },
  { value: 'DELIVERED', label: 'Giao thành công' },
  { value: 'DELIVERY_FAILED', label: 'Giao thất bại' },
  { value: 'RETURNED_TO_SENDER', label: 'Đã hoàn về kho' },
  { value: 'CANCELLED', label: 'Đã hủy vận đơn' },
];

const PROVINCES = [
  'Hà Nội',
  'Hồ Chí Minh',
  'Đà Nẵng',
  'Hải Phòng',
  'Cần Thơ',
  'Bình Dương',
  'Đồng Nai',
  'Khánh Hòa',
  'Lâm Đồng',
  'Quảng Ninh',
  'Huế',
  'Bắc Ninh',
];

const formatCurrency = (amount?: number): string =>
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

const getShippingStatusBadge = (status: ShippingStatus) => {
  const map: Record<ShippingStatus, { label: string; color: string; icon: React.ReactNode }> = {
    READY_TO_PICK: { label: 'Chờ lấy hàng', color: 'bg-amber-100 text-amber-800 border-amber-200', icon: <Clock className="w-3.5 h-3.5" /> },
    PICKING: { label: 'Đang lấy hàng', color: 'bg-indigo-100 text-indigo-800 border-indigo-200', icon: <Truck className="w-3.5 h-3.5" /> },
    DELIVERING: { label: 'Đang giao hàng', color: 'bg-blue-100 text-blue-800 border-blue-200', icon: <Truck className="w-3.5 h-3.5" /> },
    ARRIVED_AT_LOCAL_HUB: { label: 'Đến bưu cục (Giao 24h)', color: 'bg-amber-100 text-amber-800 border-amber-300 dark:bg-amber-950/40 dark:text-amber-300 dark:border-amber-800', icon: <Clock className="w-3.5 h-3.5" /> },
    DELIVERED: { label: 'Giao thành công', color: 'bg-emerald-100 text-emerald-800 border-emerald-200', icon: <CheckCircle2 className="w-3.5 h-3.5" /> },
    DELIVERY_FAILED: { label: 'Giao thất bại', color: 'bg-rose-100 text-rose-800 border-rose-200', icon: <XCircle className="w-3.5 h-3.5" /> },
    RETURNED_TO_SENDER: { label: 'Đã hoàn kho', color: 'bg-purple-100 text-purple-800 border-purple-200', icon: <RotateCcw className="w-3.5 h-3.5" /> },
    CANCELLED: { label: 'Đã hủy', color: 'bg-slate-100 text-slate-700 border-slate-200', icon: <XCircle className="w-3.5 h-3.5" /> },
  };
  const config = map[status] || { label: status, color: 'bg-slate-100 text-slate-700 border-slate-200', icon: null };
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-bold border ${config.color}`}>
      {config.icon}
      {config.label}
    </span>
  );
};

export const ManagerShippingPage: React.FC = () => {
  const { showToast } = useToast();

  const [activeTypeTab, setActiveTypeTab] = useState<'ALL' | ShippingType>('ALL');
  const [carrierFilter, setCarrierFilter] = useState<string>('');
  const [statusFilter, setStatusFilter] = useState<string>('');
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [pageSize] = useState<number>(10);

  const [shippings, setShippings] = useState<ShippingOrder[]>([]);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [totalElements, setTotalElements] = useState<number>(0);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  // Status Update Modal
  const [updatingShipping, setUpdatingShipping] = useState<ShippingOrder | null>(null);
  const [nextStatus, setNextStatus] = useState<ShippingStatus>('DELIVERING');
  const [updateLocation, setUpdateLocation] = useState<string>('');
  const [updateNote, setUpdateNote] = useState<string>('');
  const [isUpdatingStatus, setIsUpdatingStatus] = useState<boolean>(false);

  // Tracking details modal
  const [trackingNumberToView, setTrackingNumberToView] = useState<string | null>(null);

  // Simulation fast-forward state
  const [isSimulating, setIsSimulating] = useState<boolean>(false);

  const handleAdvanceSimulation = async (trackingNumber?: string) => {
    try {
      setIsSimulating(true);
      const res = await shippingApi.advanceSimulation(trackingNumber);
      showToast(res?.message || 'Đã mô phỏng bước kế tiếp thành công!', 'success');
      fetchShippings();
    } catch (err: any) {
      showToast(err?.response?.data?.message || 'Lỗi khi mô phỏng tiến trình vận chuyển', 'error');
    } finally {
      setIsSimulating(false);
    }
  };

  // Quick 2-way Fee Estimator Tool
  const [showEstimator, setShowEstimator] = useState<boolean>(false);
  const [fromProvince, setFromProvince] = useState<string>('Hà Nội');
  const [toProvince, setToProvince] = useState<string>('Hồ Chí Minh');
  const [weightKg, setWeightKg] = useState<number>(1.5);
  const [estimateType, setEstimateType] = useState<ShippingType>('FORWARD');
  const [estimatedFee, setEstimatedFee] = useState<number | null>(null);
  const [isEstimating, setIsEstimating] = useState<boolean>(false);

  const fetchShippings = useCallback(async () => {
    setIsLoading(true);
    try {
      const res = await shippingApi.getAdminShippings({
        type: activeTypeTab === 'ALL' ? undefined : activeTypeTab,
        status: statusFilter ? (statusFilter as ShippingStatus) : undefined,
        carrier: carrierFilter ? (carrierFilter as ShippingCarrier) : undefined,
        page: currentPage,
        pageSize,
      });

      if (res.data) {
        setShippings(res.data.items || res.data.content || []);
        setTotalPages(res.data.totalPages || 1);
        setTotalElements(res.data.totalElements || 0);
      }
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Không thể tải danh sách vận đơn', 'error');
    } finally {
      setIsLoading(false);
    }
  }, [activeTypeTab, statusFilter, carrierFilter, currentPage, pageSize, showToast]);

  useEffect(() => {
    fetchShippings();
  }, [fetchShippings]);

  const handleUpdateStatusSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!updatingShipping) return;
    setIsUpdatingStatus(true);
    try {
      await shippingApi.updateStatus(updatingShipping.trackingNumber, {
        status: nextStatus,
        location: updateLocation.trim() || undefined,
        note: updateNote.trim() || undefined,
      });
      showToast(`Cập nhật trạng thái vận đơn ${updatingShipping.trackingNumber} thành công!`, 'success');
      setUpdatingShipping(null);
      fetchShippings();
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Có lỗi xảy ra khi cập nhật', 'error');
    } finally {
      setIsUpdatingStatus(false);
    }
  };

  const handleEstimateFee = async () => {
    setIsEstimating(true);
    try {
      const res = await shippingApi.estimateFee({
        fromProvince,
        toProvince,
        weightKg,
        type: estimateType,
      });
      if (res.data !== undefined) {
        setEstimatedFee(res.data);
      }
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Không thể tính phí vận chuyển', 'error');
    } finally {
      setIsEstimating(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900 flex items-center gap-2.5">
            <Truck className="w-7 h-7 text-emerald-600" />
            Vận đơn & Giao nhận 2 Chiều (Manager Portal)
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Quản lý điều phối giao hàng chiều đi (Forward) và thu hồi đổi trả / bảo hành chiều về (Reverse).
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            onClick={() => handleAdvanceSimulation()}
            disabled={isSimulating}
            className="inline-flex items-center gap-2 px-3.5 py-2 bg-gradient-to-r from-amber-500 to-orange-500 hover:from-amber-600 hover:to-orange-600 text-white font-bold text-xs rounded-xl shadow-sm hover:shadow transition-all disabled:opacity-50"
            title="Tua nhanh 1 bước mô phỏng cho tất cả vận đơn đang giao (Bộ lập lịch ngầm tự chạy 1 phút/bước)"
          >
            {isSimulating ? (
              <Loader2 className="w-4 h-4 animate-spin" />
            ) : (
              <Zap className="w-4 h-4 text-amber-100 fill-amber-100" />
            )}
            ⚡ Tua nhanh mô phỏng
          </button>
          <button
            onClick={() => setShowEstimator(!showEstimator)}
            className="inline-flex items-center gap-2 px-3.5 py-2 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 font-bold text-xs rounded-xl border border-emerald-200 transition-colors"
          >
            <Calculator className="w-4 h-4" />
            Tính phí 2 chiều
          </button>
          <button
            onClick={() => fetchShippings()}
            disabled={isLoading}
            className="inline-flex items-center gap-2 px-3.5 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 font-bold text-xs rounded-xl transition-colors"
          >
            <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
            Làm mới
          </button>
        </div>
      </div>

      {/* Quick 2-way Fee Estimator Panel */}
      {showEstimator && (
        <div className="bg-gradient-to-br from-emerald-500/10 via-white to-teal-500/10 rounded-2xl border border-emerald-200 p-5 space-y-4 shadow-sm animate-in fade-in duration-200">
          <div className="flex items-center justify-between">
            <h3 className="text-sm font-black text-emerald-900 flex items-center gap-2">
              <Calculator className="w-4 h-4 text-emerald-600" />
              Công cụ ước tính phí vận chuyển 2 chiều
            </h3>
            <span className="text-xs text-emerald-700 font-medium">Theo bảng cước chuẩn Eco Express & GHN</span>
          </div>

          <div className="grid grid-cols-1 sm:grid-cols-4 gap-3 text-xs">
            <div>
              <label className="font-bold text-slate-700 block mb-1">Tỉnh/TP đi:</label>
              <select
                value={fromProvince}
                onChange={(e) => setFromProvince(e.target.value)}
                className="w-full p-2 border border-slate-200 rounded-xl bg-white font-medium"
              >
                {PROVINCES.map((p) => (
                  <option key={p} value={p}>
                    {p}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="font-bold text-slate-700 block mb-1">Tỉnh/TP đến:</label>
              <select
                value={toProvince}
                onChange={(e) => setToProvince(e.target.value)}
                className="w-full p-2 border border-slate-200 rounded-xl bg-white font-medium"
              >
                {PROVINCES.map((p) => (
                  <option key={p} value={p}>
                    {p}
                  </option>
                ))}
              </select>
            </div>

            <div>
              <label className="font-bold text-slate-700 block mb-1">Khối lượng (kg):</label>
              <input
                type="number"
                step="0.1"
                min="0.1"
                value={weightKg}
                onChange={(e) => setWeightKg(Number(e.target.value))}
                className="w-full p-2 border border-slate-200 rounded-xl bg-white font-medium"
              />
            </div>

            <div>
              <label className="font-bold text-slate-700 block mb-1">Chiều vận chuyển:</label>
              <select
                value={estimateType}
                onChange={(e) => setEstimateType(e.target.value as ShippingType)}
                className="w-full p-2 border border-slate-200 rounded-xl bg-white font-medium"
              >
                <option value="FORWARD">Chiều đi (Giao hàng)</option>
                <option value="REVERSE">Chiều về (Thu hồi đổi trả)</option>
              </select>
            </div>
          </div>

          <div className="flex items-center justify-between pt-2">
            <button
              onClick={handleEstimateFee}
              disabled={isEstimating}
              className="px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs rounded-xl shadow-md shadow-emerald-600/20 transition-all flex items-center gap-1.5"
            >
              {isEstimating && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
              Tính toán cước phí
            </button>

            {estimatedFee !== null && (
              <div className="text-right">
                <span className="text-xs text-slate-500 block">Ước tính cước phí:</span>
                <span className="text-lg font-black text-emerald-700">
                  {formatCurrency(estimatedFee)}
                </span>
              </div>
            )}
          </div>
        </div>
      )}

      {/* Filter Bar */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 space-y-4">
        <div className="flex gap-2 border-b border-slate-100 pb-3">
          {TYPE_TABS.map((tab) => (
            <button
              key={tab.value}
              onClick={() => {
                setActiveTypeTab(tab.value);
                setCurrentPage(1);
              }}
              className={`px-4 py-2 rounded-xl text-xs font-bold transition-all ${
                activeTypeTab === tab.value
                  ? 'bg-emerald-600 text-white shadow-sm shadow-emerald-600/20'
                  : 'bg-slate-100 hover:bg-slate-200 text-slate-600'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <div className="flex flex-col sm:flex-row gap-3">
          <select
            value={carrierFilter}
            onChange={(e) => {
              setCarrierFilter(e.target.value);
              setCurrentPage(1);
            }}
            className="px-3 py-2 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:ring-2 focus:ring-emerald-500/20 text-slate-700 font-medium"
          >
            {CARRIER_OPTIONS.map((c) => (
              <option key={c.value} value={c.value}>
                {c.label}
              </option>
            ))}
          </select>

          <select
            value={statusFilter}
            onChange={(e) => {
              setStatusFilter(e.target.value);
              setCurrentPage(1);
            }}
            className="px-3 py-2 text-xs bg-slate-50 border border-slate-200 rounded-xl focus:ring-2 focus:ring-emerald-500/20 text-slate-700 font-medium"
          >
            {STATUS_OPTIONS.map((s) => (
              <option key={s.value} value={s.value}>
                {s.label}
              </option>
            ))}
          </select>

          {(carrierFilter || statusFilter || activeTypeTab !== 'ALL') && (
            <button
              onClick={() => {
                setActiveTypeTab('ALL');
                setCarrierFilter('');
                setStatusFilter('');
                setCurrentPage(1);
              }}
              className="px-3 py-2 text-xs font-bold text-slate-500 hover:text-slate-800 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors whitespace-nowrap self-start sm:self-auto"
            >
              Xóa bộ lọc
            </button>
          )}
        </div>
      </div>

      {/* Main Table */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
        {isLoading ? (
          <div className="py-20 flex flex-col items-center justify-center text-slate-400">
            <Loader2 className="w-8 h-8 animate-spin text-emerald-600 mb-2" />
            <p className="text-sm font-semibold">Đang tải danh sách vận đơn...</p>
          </div>
        ) : shippings.length === 0 ? (
          <div className="py-16 text-center">
            <Package className="w-12 h-12 text-slate-300 mx-auto mb-3" />
            <p className="text-base font-bold text-slate-800">Không tìm thấy vận đơn nào</p>
            <p className="text-xs text-slate-400 mt-1 max-w-sm mx-auto">
              Không có vận đơn nào khớp với bộ lọc. Hãy thử kiểm tra lại các tùy chọn.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm text-slate-600">
              <thead className="bg-slate-50/80 border-b border-slate-200 text-xs font-bold text-slate-500 uppercase tracking-wider">
                <tr>
                  <th className="px-5 py-3.5">Mã vận đơn</th>
                  <th className="px-5 py-3.5">Chiều / Loại</th>
                  <th className="px-5 py-3.5">Đơn vị vận chuyển</th>
                  <th className="px-5 py-3.5">Người gửi → Người nhận</th>
                  <th className="px-5 py-3.5">Cước & TL</th>
                  <th className="px-5 py-3.5">Trạng thái</th>
                  <th className="px-5 py-3.5">Ngày tạo</th>
                  <th className="px-5 py-3.5 text-right">Hành động</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {shippings.map((ship) => (
                  <tr key={ship.id} className="hover:bg-slate-50/80 transition-colors">
                    <td className="px-5 py-4 font-mono font-bold text-emerald-700">
                      {ship.trackingNumber}
                    </td>
                    <td className="px-5 py-4">
                      {ship.type === 'FORWARD' ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-blue-50 text-blue-700 border border-blue-200">
                          <ArrowRight className="w-3 h-3" />
                          Chiều đi
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-50 text-amber-700 border border-amber-200">
                          <RotateCcw className="w-3 h-3" />
                          Thu hồi
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4 font-semibold text-slate-800">
                      {ship.carrier}
                    </td>
                    <td className="px-5 py-4 text-xs">
                      <div className="font-semibold text-slate-900">{ship.senderName}</div>
                      <div className="text-slate-400">→ {ship.recipientName} ({ship.recipientPhone})</div>
                    </td>
                    <td className="px-5 py-4">
                      <div className="font-bold text-slate-900 text-xs">
                        {formatCurrency(ship.shippingFee)}
                      </div>
                      <div className="text-[11px] text-slate-400">{ship.weightKg} kg</div>
                    </td>
                    <td className="px-5 py-4">
                      {getShippingStatusBadge(ship.status)}
                    </td>
                    <td className="px-5 py-4 text-xs text-slate-500 whitespace-nowrap">
                      {formatDate(ship.createdAt)}
                    </td>
                    <td className="px-5 py-4 text-right whitespace-nowrap">
                      <div className="flex items-center justify-end gap-1.5">
                        <button
                          onClick={() => setTrackingNumberToView(ship.trackingNumber)}
                          className="px-2.5 py-1 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-lg transition-colors"
                        >
                          Lộ trình
                        </button>
                        {['READY_TO_PICK', 'PICKING', 'DELIVERING', 'ARRIVED_AT_LOCAL_HUB'].includes(ship.status) && (
                          <button
                            onClick={() => handleAdvanceSimulation(ship.trackingNumber)}
                            disabled={isSimulating}
                            title="Tua nhanh bước kế tiếp cho vận đơn này"
                            className="px-2 py-1 bg-amber-50 hover:bg-amber-100 text-amber-700 text-xs font-bold rounded-lg border border-amber-200 transition-colors flex items-center gap-1"
                          >
                            <Zap className="w-3 h-3 text-amber-600 fill-amber-600" />
                            Tua
                          </button>
                        )}
                        <button
                          onClick={() => {
                            setUpdatingShipping(ship);
                            setNextStatus(ship.status);
                            setUpdateLocation('');
                            setUpdateNote('');
                          }}
                          className="px-2.5 py-1 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 text-xs font-bold rounded-lg border border-emerald-200 transition-colors"
                        >
                          Đổi trạng thái
                        </button>
                      </div>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        )}

        {/* Pagination Bar */}
        {totalPages > 1 && (
          <div className="px-5 py-3.5 bg-slate-50/60 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
            <span>
              Trang <strong>{currentPage}</strong> / <strong>{totalPages}</strong> (Tổng{' '}
              <strong>{totalElements}</strong> vận đơn)
            </span>
            <div className="flex gap-1.5">
              <button
                disabled={currentPage <= 1}
                onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
                className="px-3 py-1 rounded-lg border border-slate-200 bg-white hover:bg-slate-100 disabled:opacity-40 font-semibold transition-colors"
              >
                Trước
              </button>
              <button
                disabled={currentPage >= totalPages}
                onClick={() => setCurrentPage((p) => Math.min(totalPages, p + 1))}
                className="px-3 py-1 rounded-lg border border-slate-200 bg-white hover:bg-slate-100 disabled:opacity-40 font-semibold transition-colors"
              >
                Sau
              </button>
            </div>
          </div>
        )}
      </div>

      {/* STATUS UPDATE MODAL */}
      {updatingShipping && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <form
            onSubmit={handleUpdateStatusSubmit}
            className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl border border-slate-200"
          >
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <Truck className="w-5 h-5 text-emerald-600" />
              Cập nhật trạng thái vận đơn
            </h3>
            <p className="text-xs text-slate-500 font-mono">
              Vận đơn: <strong>{updatingShipping.trackingNumber}</strong> ({updatingShipping.carrier})
            </p>

            <div className="space-y-3 text-xs">
              <div>
                <label className="font-bold text-slate-700 block mb-1">Trạng thái mới (*):</label>
                <select
                  value={nextStatus}
                  onChange={(e) => setNextStatus(e.target.value as ShippingStatus)}
                  className="w-full p-2.5 border border-slate-200 rounded-xl font-medium"
                >
                  <option value="READY_TO_PICK">Chờ lấy hàng (READY_TO_PICK)</option>
                  <option value="PICKING">Shipper đang lấy hàng (PICKING)</option>
                  <option value="DELIVERING">Đang giao / trung chuyển (DELIVERING)</option>
                  <option value="ARRIVED_AT_LOCAL_HUB">Đã đến bưu cục phát - Giao 24h (ARRIVED_AT_LOCAL_HUB)</option>
                  <option value="DELIVERED">Giao thành công (DELIVERED)</option>
                  <option value="DELIVERY_FAILED">Giao thất bại (DELIVERY_FAILED)</option>
                  <option value="RETURNED_TO_SENDER">Đã hoàn hàng về kho (RETURNED_TO_SENDER)</option>
                  <option value="CANCELLED">Hủy vận đơn (CANCELLED)</option>
                </select>
              </div>

              <div>
                <label className="font-bold text-slate-700 block mb-1">Địa điểm hiện tại:</label>
                <input
                  type="text"
                  value={updateLocation}
                  onChange={(e) => setUpdateLocation(e.target.value)}
                  placeholder="Ví dụ: Bưu cục Cầu Giấy, Kho phân loại Tân Bình..."
                  className="w-full p-2.5 border border-slate-200 rounded-xl"
                />
              </div>

              <div>
                <label className="font-bold text-slate-700 block mb-1">Ghi chú hành trình:</label>
                <input
                  type="text"
                  value={updateNote}
                  onChange={(e) => setUpdateNote(e.target.value)}
                  placeholder="Ví dụ: Kiện hàng đã đến kho trung chuyển..."
                  className="w-full p-2.5 border border-slate-200 rounded-xl"
                />
              </div>
            </div>

            <div className="flex gap-2 justify-end pt-2">
              <button
                type="button"
                onClick={() => setUpdatingShipping(null)}
                className="px-4 py-2 text-xs font-bold text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={isUpdatingStatus}
                className="px-4 py-2 text-xs font-bold text-white bg-emerald-600 hover:bg-emerald-700 rounded-xl shadow-md shadow-emerald-600/20 transition-all flex items-center gap-1.5"
              >
                {isUpdatingStatus && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                Lưu trạng thái
              </button>
            </div>
          </form>
        </div>
      )}

      {/* Tracking Details Modal */}
      {trackingNumberToView && (
        <ShippingTrackingModal
          trackingNumber={trackingNumberToView}
          onClose={() => setTrackingNumberToView(null)}
        />
      )}
    </div>
  );
};

export default ManagerShippingPage;
