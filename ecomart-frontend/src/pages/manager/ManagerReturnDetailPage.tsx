import React, { useState, useEffect, useCallback } from 'react';
import { useParams, useNavigate, Link } from 'react-router-dom';
import {
  ArrowLeft,
  RotateCcw,
  CheckCircle2,
  XCircle,
  Truck,
  ShieldCheck,
  Package,
  Clock,
  User,
  MapPin,
  FileText,
  AlertTriangle,
  Loader2,
  ExternalLink,
  ChevronRight,
  Eye,
  Camera,
  RefreshCw,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { useToast } from '../../context/ToastContext';
import {
  ReturnRequest,
  ReturnRequestStatus,
  ReturnRequestType,
  CustomAxiosError,
} from '../../types';
import { ShippingTrackingModal } from '../../components/shipping/ShippingTrackingModal';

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

export const ManagerReturnDetailPage: React.FC = () => {
  const { id } = useParams<{ id: string }>();
  const navigate = useNavigate();
  const { showToast } = useToast();

  const [returnReq, setReturnReq] = useState<ReturnRequest | null>(null);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  // Modals
  const [isApproveModalOpen, setIsApproveModalOpen] = useState<boolean>(false);
  const [adminNote, setAdminNote] = useState<string>('');
  const [isApproving, setIsApproving] = useState<boolean>(false);

  const [isRejectModalOpen, setIsRejectModalOpen] = useState<boolean>(false);
  const [rejectReason, setRejectReason] = useState<string>('');
  const [isRejecting, setIsRejecting] = useState<boolean>(false);

  // QC Form
  const [isQCModalOpen, setIsQCModalOpen] = useState<boolean>(false);
  const [qcPassed, setQcPassed] = useState<boolean>(true);
  const [qcNotes, setQcNotes] = useState<string>('');
  const [qcAction, setQcAction] = useState<ReturnRequestType>('RETURN_REFUND');
  const [isSubmittingQC, setIsSubmittingQC] = useState<boolean>(false);

  // Image preview modal
  const [previewMediaUrl, setPreviewMediaUrl] = useState<string | null>(null);

  // Shipping tracking modal
  const [isTrackingModalOpen, setIsTrackingModalOpen] = useState<boolean>(false);

  const fetchDetail = useCallback(async () => {
    if (!id) return;
    setIsLoading(true);
    try {
      const res = await returnApi.getAdminReturnDetail(Number(id));
      if (res.data) {
        setReturnReq(res.data);
        const currentType = res.data.requestType || res.data.type;
        if (currentType) {
          setQcAction(currentType);
        }
      }
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Không thể tải chi tiết yêu cầu đổi trả', 'error');
      navigate('/manager/returns');
    } finally {
      setIsLoading(false);
    }
  }, [id, navigate, showToast]);

  useEffect(() => {
    fetchDetail();
  }, [fetchDetail]);

  // Handle Approve
  const handleApprove = async () => {
    if (!returnReq) return;
    setIsApproving(true);
    try {
      await returnApi.approveReturn(returnReq.id, adminNote.trim() || undefined);
      showToast('Đã phê duyệt yêu cầu đổi trả và tự động tạo vận đơn thu hồi!', 'success');
      setIsApproveModalOpen(false);
      fetchDetail();
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Có lỗi xảy ra khi phê duyệt', 'error');
    } finally {
      setIsApproving(false);
    }
  };

  // Handle Reject
  const handleReject = async () => {
    if (!returnReq) return;
    if (!rejectReason.trim()) {
      showToast('Vui lòng nhập lý do từ chối', 'warning');
      return;
    }
    setIsRejecting(true);
    try {
      await returnApi.rejectReturn(returnReq.id, rejectReason.trim());
      showToast('Đã từ chối yêu cầu đổi trả', 'success');
      setIsRejectModalOpen(false);
      fetchDetail();
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Có lỗi xảy ra khi từ chối', 'error');
    } finally {
      setIsRejecting(false);
    }
  };

  // Handle QC Inspection
  const handleProcessQC = async () => {
    if (!returnReq) return;
    if (!qcNotes.trim()) {
      showToast('Vui lòng nhập biên bản ghi chú kiểm định chất lượng', 'warning');
      return;
    }
    setIsSubmittingQC(true);
    try {
      await returnApi.processQC(returnReq.id, {
        qcPassed,
        qcNotes: qcNotes.trim(),
        action: qcAction,
      });
      showToast('Đã hoàn tất kiểm định chất lượng sản phẩm (QC)!', 'success');
      setIsQCModalOpen(false);
      fetchDetail();
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Có lỗi xảy ra khi cập nhật QC', 'error');
    } finally {
      setIsSubmittingQC(false);
    }
  };

  if (isLoading) {
    return (
      <div className="py-24 flex flex-col items-center justify-center text-slate-400">
        <Loader2 className="w-10 h-10 animate-spin text-emerald-600 mb-3" />
        <p className="font-semibold text-sm">Đang tải thông tin chi tiết yêu cầu...</p>
      </div>
    );
  }

  if (!returnReq) {
    return null;
  }

  return (
    <div className="space-y-6 pb-12">
      {/* Top Navigation */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div className="flex items-center gap-3">
          <Link
            to="/manager/returns"
            className="p-2 hover:bg-slate-100 rounded-xl text-slate-600 transition-colors"
          >
            <ArrowLeft className="w-5 h-5" />
          </Link>
          <div>
            <div className="flex items-center gap-2.5">
              <h1 className="text-2xl font-black text-slate-900">
                Yêu cầu: {returnReq.requestCode}
              </h1>
              <span className={`px-3 py-1 rounded-full text-xs font-bold border ${
                (returnReq.requestType || returnReq.type) === 'RETURN_REFUND'
                  ? 'bg-amber-100 text-amber-800 border-amber-300'
                  : (returnReq.requestType || returnReq.type) === 'RETURN_EXCHANGE'
                  ? 'bg-blue-100 text-blue-800 border-blue-300'
                  : (returnReq.requestType || returnReq.type) === 'WARRANTY'
                  ? 'bg-emerald-100 text-emerald-800 border-emerald-300'
                  : 'bg-slate-100 text-slate-700 border-slate-200'
              }`}>
                {(returnReq.requestType || returnReq.type) === 'RETURN_REFUND'
                  ? 'Trả hàng - Hoàn tiền'
                  : (returnReq.requestType || returnReq.type) === 'RETURN_EXCHANGE'
                  ? 'Đổi sản phẩm mới'
                  : (returnReq.requestType || returnReq.type) === 'WARRANTY'
                  ? 'Bảo hành sửa chữa'
                  : 'Yêu cầu hỗ trợ'}
              </span>
            </div>
            <p className="text-xs text-slate-400 mt-0.5">
              Tạo lúc: {formatDate(returnReq.createdAt)}
            </p>
          </div>
        </div>

        {/* Action Buttons based on status */}
        <div className="flex items-center gap-2.5 self-start sm:self-auto">
          {returnReq.status === 'PENDING' && (
            <>
              <button
                onClick={() => setIsRejectModalOpen(true)}
                className="inline-flex items-center gap-1.5 px-4 py-2 bg-rose-50 hover:bg-rose-100 text-rose-700 border border-rose-200 text-xs font-bold rounded-xl transition-colors"
              >
                <XCircle className="w-4 h-4 text-rose-600" />
                Từ chối
              </button>
              <button
                onClick={() => setIsApproveModalOpen(true)}
                className="inline-flex items-center gap-1.5 px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-xl shadow-md shadow-emerald-600/20 transition-all"
              >
                <CheckCircle2 className="w-4 h-4" />
                Phê duyệt & Điều vận thu hồi
              </button>
            </>
          )}

          {['APPROVED', 'PICKING', 'RETURNING', 'QC_INSPECTING'].includes(returnReq.status) && (
            <button
              onClick={() => setIsQCModalOpen(true)}
              className="inline-flex items-center gap-1.5 px-4 py-2 bg-cyan-600 hover:bg-cyan-700 text-white text-xs font-bold rounded-xl shadow-md shadow-cyan-600/20 transition-all"
            >
              <ShieldCheck className="w-4 h-4" />
              Kiểm định QC & Ra quyết định
            </button>
          )}

          <button
            onClick={() => fetchDetail()}
            className="p-2 hover:bg-slate-100 rounded-xl text-slate-600 border border-slate-200 transition-colors"
            title="Tải lại"
          >
            <RefreshCw className="w-4 h-4" />
          </button>
        </div>
      </div>

      {/* Main Grid: Info Cards */}
      <div className="grid grid-cols-1 lg:grid-cols-3 gap-6">
        {/* Left Column: Details & Items */}
        <div className="lg:col-span-2 space-y-6">
          {/* Requested Items Card */}
          <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-5 space-y-4">
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <Package className="w-5 h-5 text-emerald-600" />
              Sản phẩm yêu cầu xử lý ({returnReq.items?.length || 0})
            </h2>

            <div className="divide-y divide-slate-100">
              {returnReq.items?.map((item) => {
                const itemImg = item.productImageUrl || item.productImage;
                const itemTotal = item.lineTotal || (item.unitPrice * item.quantity);
                const reqType = returnReq.requestType || returnReq.type;
                const refundVal = item.refundAmount !== undefined && item.refundAmount !== null 
                  ? item.refundAmount 
                  : (reqType === 'RETURN_REFUND' ? itemTotal : 0);

                return (
                  <div key={item.id} className="py-3.5 flex items-center gap-4">
                    <div className="w-16 h-16 rounded-xl border border-slate-200 overflow-hidden bg-slate-50 flex-shrink-0">
                      {itemImg ? (
                        <img
                          src={itemImg}
                          alt={item.productName}
                          className="w-full h-full object-cover"
                        />
                      ) : (
                        <div className="w-full h-full flex items-center justify-center text-slate-400">
                          <Package className="w-6 h-6" />
                        </div>
                      )}
                    </div>

                    <div className="flex-1 min-w-0">
                      <h3 className="text-sm font-bold text-slate-900 line-clamp-1">
                        {item.productName}
                      </h3>
                      <p className="text-xs text-slate-500 mt-0.5">
                        Số lượng yêu cầu:{' '}
                        <span className="font-bold text-slate-800">{item.quantity}</span> x{' '}
                        {formatCurrency(item.unitPrice)}
                      </p>
                      {item.itemReason && (
                        <p className="text-xs text-amber-700 bg-amber-50 rounded px-2 py-0.5 inline-block mt-1 font-medium">
                          Lý do riêng: {item.itemReason}
                        </p>
                      )}
                    </div>

                    <div className="text-right flex-shrink-0">
                      {reqType === 'RETURN_REFUND' ? (
                        <div>
                          <span className="text-xs text-slate-400 block">Hoàn tiền</span>
                          <span className="text-sm font-black text-emerald-600">
                            {formatCurrency(refundVal)}
                          </span>
                        </div>
                      ) : reqType === 'RETURN_EXCHANGE' ? (
                        <div>
                          <span className="text-xs text-slate-400 block">Hình thức</span>
                          <span className="text-xs font-bold text-blue-700 bg-blue-50 px-2.5 py-1 rounded-full border border-blue-200 inline-block mt-0.5">
                            Đổi mới 1:1
                          </span>
                        </div>
                      ) : (
                        <div>
                          <span className="text-xs text-slate-400 block">Hình thức</span>
                          <span className="text-xs font-bold text-emerald-700 bg-emerald-50 px-2.5 py-1 rounded-full border border-emerald-200 inline-block mt-0.5">
                            Bảo hành (0 đ)
                          </span>
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>

            {/* Financial / Resolution Summary */}
            <div className="pt-3.5 border-t border-slate-100 flex items-center justify-between">
              <div>
                <span className="text-xs font-bold text-slate-800 block">
                  {(returnReq.requestType || returnReq.type) === 'RETURN_REFUND'
                    ? 'Tổng tiền hoàn trả dự kiến:'
                    : (returnReq.requestType || returnReq.type) === 'RETURN_EXCHANGE'
                    ? 'Hình thức xử lý đơn hàng:'
                    : 'Chi phí bảo hành & sửa chữa:'}
                </span>
                <span className="text-[11px] text-slate-400">
                  {(returnReq.requestType || returnReq.type) === 'RETURN_REFUND'
                    ? '(Sẽ hoàn về tài khoản / ví ban đầu của khách sau khi QC đạt)'
                    : (returnReq.requestType || returnReq.type) === 'RETURN_EXCHANGE'
                    ? '(Xuất kho gửi đổi sản phẩm mới tương đương cho khách)'
                    : '(Miễn phí theo chính sách bảo hành chính hãng của EcoMart)'}
                </span>
              </div>
              <div className="text-right">
                <span className="text-lg font-black text-emerald-600">
                  {(returnReq.requestType || returnReq.type) === 'RETURN_REFUND'
                    ? formatCurrency(
                        returnReq.refundAmount ||
                        returnReq.items?.reduce((sum, it) => sum + (it.lineTotal || it.unitPrice * it.quantity), 0)
                      )
                    : '0 đ (Miễn phí)'}
                </span>
              </div>
            </div>

            {/* General Reason & Notes */}
            <div className="bg-slate-50 rounded-xl p-4 border border-slate-200 space-y-2">
              <div>
                <span className="text-xs font-bold text-slate-500 uppercase tracking-wider block">
                  Lý do chính của khách hàng
                </span>
                <p className="text-sm font-semibold text-slate-900 mt-0.5">
                  {returnReq.reason}
                </p>
              </div>
              {returnReq.description && (
                <div className="pt-2 border-t border-slate-200">
                  <span className="text-xs font-bold text-slate-500 uppercase tracking-wider block">
                    Mô tả chi tiết lỗi / yêu cầu
                  </span>
                  <p className="text-xs text-slate-700 mt-0.5 whitespace-pre-line">
                    {returnReq.description}
                  </p>
                </div>
              )}
            </div>
          </div>

          {/* Evidence Photos & Videos */}
          <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-5 space-y-4">
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <Camera className="w-5 h-5 text-emerald-600" />
              Hình ảnh & Video bằng chứng ({returnReq.evidences?.length || 0})
            </h2>

            {returnReq.evidences && returnReq.evidences.length > 0 ? (
              <div className="grid grid-cols-2 sm:grid-cols-4 gap-3">
                {returnReq.evidences.map((ev) => (
                  <div
                    key={ev.id}
                    onClick={() => setPreviewMediaUrl(ev.mediaUrl)}
                    className="group relative aspect-square rounded-xl border border-slate-200 overflow-hidden bg-slate-900 cursor-pointer shadow-sm hover:ring-2 hover:ring-emerald-500 transition-all"
                  >
                    {ev.mediaType === 'VIDEO' ? (
                      <video
                        src={ev.mediaUrl}
                        className="w-full h-full object-cover opacity-80"
                      />
                    ) : (
                      <img
                        src={ev.mediaUrl}
                        alt="Bằng chứng"
                        className="w-full h-full object-cover group-hover:scale-105 transition-transform"
                      />
                    )}
                    <div className="absolute inset-0 bg-black/30 opacity-0 group-hover:opacity-100 flex items-center justify-center transition-opacity">
                      <Eye className="w-6 h-6 text-white" />
                    </div>
                  </div>
                ))}
              </div>
            ) : (
              <p className="text-xs text-slate-400 italic">Khách hàng không đính kèm ảnh/video bằng chứng.</p>
            )}
          </div>

          {/* Reverse Shipping Order details */}
          {(returnReq.reverseShipping || returnReq.reverseShippingOrder) && (() => {
            const shipOrder = returnReq.reverseShipping || returnReq.reverseShippingOrder!;
            return (
              <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-5 space-y-4">
                <div className="flex items-center justify-between">
                  <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
                    <Truck className="w-5 h-5 text-emerald-600" />
                    Vận đơn thu hồi hàng (Reverse Logistics)
                  </h2>
                  <button
                    onClick={() => setIsTrackingModalOpen(true)}
                    className="text-xs font-bold text-emerald-600 hover:text-emerald-700 hover:underline flex items-center gap-1"
                  >
                    Xem lộ trình chi tiết
                    <ChevronRight className="w-3.5 h-3.5" />
                  </button>
                </div>

                <div className="grid grid-cols-1 sm:grid-cols-3 gap-4 bg-slate-50 p-4 rounded-xl border border-slate-200 text-xs">
                  <div>
                    <span className="text-slate-400 block font-medium">Mã vận đơn:</span>
                    <span className="font-mono font-bold text-slate-900 text-sm">
                      {shipOrder.trackingNumber}
                    </span>
                  </div>
                  <div>
                    <span className="text-slate-400 block font-medium">Đơn vị vận chuyển:</span>
                    <span className="font-bold text-slate-800">
                      {shipOrder.carrier}
                    </span>
                  </div>
                  <div>
                    <span className="text-slate-400 block font-medium">Trạng thái vận đơn:</span>
                    <span className="inline-block mt-0.5 font-bold text-emerald-700 bg-emerald-100 px-2 py-0.5 rounded">
                      {shipOrder.status}
                    </span>
                  </div>
                </div>
              </div>
            );
          })()}
        </div>

        {/* Right Column: Customer & Order Overview */}
        <div className="space-y-6">
          <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-5 space-y-4">
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <User className="w-5 h-5 text-emerald-600" />
              Thông tin khách & Đơn gốc
            </h2>

            <div className="space-y-3 text-xs">
              <div>
                <span className="text-slate-400 block font-medium">Đơn hàng liên kết:</span>
                <Link
                  to={`/admin/orders/${returnReq.orderId}`}
                  className="font-mono font-bold text-emerald-600 hover:underline flex items-center gap-1 mt-0.5"
                >
                  {returnReq.orderCode}
                  <ExternalLink className="w-3 h-3" />
                </Link>
              </div>

              <div className="pt-2 border-t border-slate-100">
                <span className="text-slate-400 block font-medium">Người gửi yêu cầu:</span>
                <span className="font-bold text-slate-800 text-sm">
                  {returnReq.customerName || '—'}
                </span>
                <span className="text-slate-500 block">{returnReq.customerPhone}</span>
                <span className="text-slate-400 block">{returnReq.customerEmail}</span>
              </div>

              <div className="pt-2 border-t border-slate-100">
                <span className="text-slate-400 block font-medium">Địa chỉ lấy hàng thu hồi:</span>
                <p className="font-medium text-slate-700 mt-0.5 flex items-start gap-1">
                  <MapPin className="w-3.5 h-3.5 text-slate-400 mt-0.5 flex-shrink-0" />
                  <span>{returnReq.pickupAddress || 'Tại địa chỉ giao hàng ban đầu'}</span>
                </p>
              </div>
            </div>
          </div>

          <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-5 space-y-4">
            <h2 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <FileText className="w-5 h-5 text-emerald-600" />
              Nhật ký thẩm định & QC
            </h2>

            <div className="space-y-3 text-xs">
              {returnReq.adminNote && (
                <div className="bg-blue-50/70 p-3 rounded-xl border border-blue-200">
                  <span className="text-[11px] font-bold text-blue-800 uppercase tracking-wider block">
                    Ghi chú của Quản lý
                  </span>
                  <p className="text-xs text-blue-900 mt-1 font-medium">{returnReq.adminNote}</p>
                </div>
              )}

              {returnReq.rejectionReason && (
                <div className="bg-rose-50/70 p-3 rounded-xl border border-rose-200">
                  <span className="text-[11px] font-bold text-rose-800 uppercase tracking-wider block">
                    Lý do từ chối
                  </span>
                  <p className="text-xs text-rose-900 mt-1 font-medium">{returnReq.rejectionReason}</p>
                </div>
              )}

              {returnReq.qcNotes && (
                <div className="bg-cyan-50/70 p-3 rounded-xl border border-cyan-200">
                  <span className="text-[11px] font-bold text-cyan-800 uppercase tracking-wider block">
                    Biên bản kiểm định QC
                  </span>
                  <p className="text-xs text-cyan-900 mt-1 font-medium">{returnReq.qcNotes}</p>
                  <div className="mt-2 flex items-center gap-2">
                    <span className={`px-2 py-0.5 rounded text-[11px] font-bold ${
                      returnReq.status === 'QC_PASSED' || returnReq.status === 'COMPLETED'
                        ? 'bg-emerald-200 text-emerald-800'
                        : 'bg-rose-200 text-rose-800'
                    }`}>
                      {returnReq.status === 'QC_PASSED' || returnReq.status === 'COMPLETED'
                        ? 'ĐẠT TIÊU CHUẨN'
                        : 'KHÔNG ĐẠT'}
                    </span>
                  </div>
                </div>
              )}

              {!returnReq.adminNote && !returnReq.rejectionReason && !returnReq.qcNotes && (
                <p className="text-slate-400 italic">Chưa có ghi chú thẩm định nào.</p>
              )}
            </div>
          </div>
        </div>
      </div>

      {/* APPROVE MODAL */}
      {isApproveModalOpen && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl border border-slate-200">
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <CheckCircle2 className="w-5 h-5 text-emerald-600" />
              Phê duyệt yêu cầu đổi trả
            </h3>
            <p className="text-xs text-slate-600 leading-relaxed">
              Hệ thống sẽ chuyển trạng thái sang <strong>APPROVED</strong> và tự động khởi tạo vận
              đơn thu hồi chiều về (Reverse Shipping) để shipper đến nhận hàng từ khách.
            </p>

            <div>
              <label className="text-xs font-bold text-slate-700 block mb-1">
                Ghi chú cho shipper / khách hàng (tùy chọn):
              </label>
              <textarea
                value={adminNote}
                onChange={(e) => setAdminNote(e.target.value)}
                placeholder="Ví dụ: Đóng gói nguyên tem mác kèm quà tặng khuyến mãi..."
                rows={3}
                className="w-full text-xs p-3 border border-slate-200 rounded-xl focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500"
              />
            </div>

            <div className="flex gap-2 justify-end pt-2">
              <button
                type="button"
                onClick={() => setIsApproveModalOpen(false)}
                className="px-4 py-2 text-xs font-bold text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors"
              >
                Hủy bỏ
              </button>
              <button
                type="button"
                disabled={isApproving}
                onClick={handleApprove}
                className="px-4 py-2 text-xs font-bold text-white bg-emerald-600 hover:bg-emerald-700 rounded-xl shadow-md shadow-emerald-600/20 transition-all flex items-center gap-1.5"
              >
                {isApproving && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                Xác nhận phê duyệt
              </button>
            </div>
          </div>
        </div>
      )}

      {/* REJECT MODAL */}
      {isRejectModalOpen && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl border border-slate-200">
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <XCircle className="w-5 h-5 text-rose-600" />
              Từ chối yêu cầu đổi trả
            </h3>
            <p className="text-xs text-slate-600">
              Vui lòng cung cấp lý do rõ ràng. Thông tin này sẽ được gửi email thông báo cho khách hàng.
            </p>

            <div>
              <label className="text-xs font-bold text-slate-700 block mb-1">
                Lý do từ chối (*):
              </label>
              <textarea
                value={rejectReason}
                onChange={(e) => setRejectReason(e.target.value)}
                placeholder="Ví dụ: Sản phẩm đã quá thời hạn 7 ngày, hoặc tem bảo hành bị rách..."
                rows={3}
                className="w-full text-xs p-3 border border-slate-200 rounded-xl focus:ring-2 focus:ring-rose-500/20 focus:border-rose-500"
              />
            </div>

            <div className="flex gap-2 justify-end pt-2">
              <button
                type="button"
                onClick={() => setIsRejectModalOpen(false)}
                className="px-4 py-2 text-xs font-bold text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors"
              >
                Hủy bỏ
              </button>
              <button
                type="button"
                disabled={isRejecting}
                onClick={handleReject}
                className="px-4 py-2 text-xs font-bold text-white bg-rose-600 hover:bg-rose-700 rounded-xl shadow-md shadow-rose-600/20 transition-all flex items-center gap-1.5"
              >
                {isRejecting && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                Xác nhận từ chối
              </button>
            </div>
          </div>
        </div>
      )}

      {/* QC INSPECTION MODAL */}
      {isQCModalOpen && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-md w-full p-6 space-y-4 shadow-xl border border-slate-200">
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <ShieldCheck className="w-5 h-5 text-cyan-600" />
              Kiểm định chất lượng hàng hoàn (QC)
            </h3>
            <p className="text-xs text-slate-600">
              Kiểm tra hàng khi nhận lại từ shipper tại kho và quyết định hướng giải quyết.
            </p>

            <div className="space-y-3">
              <div>
                <label className="text-xs font-bold text-slate-700 block mb-1">Kết quả kiểm định:</label>
                <div className="flex gap-3">
                  <label className="flex items-center gap-2 cursor-pointer text-xs font-bold">
                    <input
                      type="radio"
                      name="qcPassRadio"
                      checked={qcPassed}
                      onChange={() => setQcPassed(true)}
                      className="text-emerald-600 focus:ring-emerald-500"
                    />
                    <span className="text-emerald-700">Đạt chuẩn (QC Passed)</span>
                  </label>
                  <label className="flex items-center gap-2 cursor-pointer text-xs font-bold">
                    <input
                      type="radio"
                      name="qcPassRadio"
                      checked={!qcPassed}
                      onChange={() => setQcPassed(false)}
                      className="text-rose-600 focus:ring-rose-500"
                    />
                    <span className="text-rose-700">Không đạt (QC Failed)</span>
                  </label>
                </div>
              </div>

              <div>
                <label className="text-xs font-bold text-slate-700 block mb-1">
                  Biên bản kiểm tra tình trạng hàng hóa (*):
                </label>
                <textarea
                  value={qcNotes}
                  onChange={(e) => setQcNotes(e.target.value)}
                  placeholder="Ví dụ: Hàng còn nguyên vỏ hộp, phụ kiện đầy đủ, kiểm tra cắm điện đúng lỗi hư nguồn..."
                  rows={3}
                  className="w-full text-xs p-3 border border-slate-200 rounded-xl focus:ring-2 focus:ring-cyan-500/20 focus:border-cyan-500"
                />
              </div>

              {qcPassed && (
                <div>
                  <label className="text-xs font-bold text-slate-700 block mb-1">
                    Hướng xử lý tiếp theo:
                  </label>
                  <select
                    value={qcAction}
                    onChange={(e) => setQcAction(e.target.value as ReturnRequestType)}
                    className="w-full text-xs p-2.5 border border-slate-200 rounded-xl font-medium"
                  >
                    <option value="RETURN_REFUND">Hoàn tiền lại cho khách & Nhập lại kho</option>
                    <option value="RETURN_EXCHANGE">Xuất gửi sản phẩm mới đổi cho khách</option>
                    <option value="WARRANTY">Gửi đi trung tâm bảo hành sửa chữa</option>
                  </select>
                </div>
              )}
            </div>

            <div className="flex gap-2 justify-end pt-2">
              <button
                type="button"
                onClick={() => setIsQCModalOpen(false)}
                className="px-4 py-2 text-xs font-bold text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors"
              >
                Hủy bỏ
              </button>
              <button
                type="button"
                disabled={isSubmittingQC}
                onClick={handleProcessQC}
                className="px-4 py-2 text-xs font-bold text-white bg-cyan-600 hover:bg-cyan-700 rounded-xl shadow-md shadow-cyan-600/20 transition-all flex items-center gap-1.5"
              >
                {isSubmittingQC && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                Lưu kết quả QC
              </button>
            </div>
          </div>
        </div>
      )}

      {/* Media Preview Modal */}
      {previewMediaUrl && (
        <div
          onClick={() => setPreviewMediaUrl(null)}
          className="fixed inset-0 bg-black/80 backdrop-blur-md z-50 flex items-center justify-center p-4 cursor-pointer"
        >
          <div className="max-w-3xl max-h-[85vh] overflow-hidden rounded-2xl shadow-2xl">
            <img
              src={previewMediaUrl}
              alt="Bằng chứng phóng to"
              className="w-full h-full object-contain"
            />
          </div>
        </div>
      )}

      {/* Reverse Shipping Tracking Modal */}
      {isTrackingModalOpen && returnReq.reverseShippingOrder && (
        <ShippingTrackingModal
          trackingNumber={returnReq.reverseShippingOrder.trackingNumber}
          onClose={() => setIsTrackingModalOpen(false)}
        />
      )}
    </div>
  );
};

export default ManagerReturnDetailPage;
