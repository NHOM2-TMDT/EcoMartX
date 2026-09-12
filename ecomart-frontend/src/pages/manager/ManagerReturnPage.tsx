import React, { useState, useEffect, useCallback } from 'react';
import { Link } from 'react-router-dom';
import {
  RotateCcw,
  Search,
  Clock,
  CheckCircle2,
  XCircle,
  Truck,
  ShieldCheck,
  ChevronRight,
  Loader2,
  RefreshCw,
  Package,
  FileQuestion,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { useToast } from '../../context/ToastContext';
import {
  ReturnRequest,
  ReturnRequestStatus,
  ReturnRequestType,
  CustomAxiosError,
} from '../../types';

type TabStatus = 'ALL' | ReturnRequestStatus;

const STATUS_TABS: { value: TabStatus; label: string }[] = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'PENDING', label: 'Chờ duyệt' },
  { value: 'APPROVED', label: 'Đã duyệt' },
  { value: 'RETURNING', label: 'Đang thu hồi' },
  { value: 'QC_INSPECTING', label: 'Chờ kiểm định (QC)' },
  { value: 'COMPLETED', label: 'Hoàn tất' },
  { value: 'REJECTED', label: 'Từ chối' },
  { value: 'CANCELLED', label: 'Khách hủy' },
];

const TYPE_FILTER_OPTIONS: { value: string; label: string }[] = [
  { value: '', label: 'Tất cả hình thức' },
  { value: 'RETURN_REFUND', label: 'Trả hàng - Hoàn tiền' },
  { value: 'RETURN_EXCHANGE', label: 'Đổi hàng mới' },
  { value: 'WARRANTY', label: 'Bảo hành sửa chữa' },
];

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

const getStatusBadge = (status: ReturnRequestStatus) => {
  const map: Record<ReturnRequestStatus, { label: string; color: string; icon: React.ReactNode }> = {
    PENDING: { label: 'Chờ duyệt', color: 'bg-amber-100 text-amber-800 border-amber-200', icon: <Clock className="w-3.5 h-3.5" /> },
    APPROVED: { label: 'Đã duyệt', color: 'bg-blue-100 text-blue-800 border-blue-200', icon: <CheckCircle2 className="w-3.5 h-3.5" /> },
    REJECTED: { label: 'Từ chối', color: 'bg-rose-100 text-rose-800 border-rose-200', icon: <XCircle className="w-3.5 h-3.5" /> },
    PICKING: { label: 'Đang lấy hàng', color: 'bg-indigo-100 text-indigo-800 border-indigo-200', icon: <Truck className="w-3.5 h-3.5" /> },
    RETURNING: { label: 'Đang chuyển về kho', color: 'bg-purple-100 text-purple-800 border-purple-200', icon: <Truck className="w-3.5 h-3.5" /> },
    QC_INSPECTING: { label: 'Đang kiểm định', color: 'bg-cyan-100 text-cyan-800 border-cyan-200', icon: <ShieldCheck className="w-3.5 h-3.5" /> },
    QC_PASSED: { label: 'QC Đạt', color: 'bg-emerald-100 text-emerald-800 border-emerald-200', icon: <CheckCircle2 className="w-3.5 h-3.5" /> },
    QC_FAILED: { label: 'QC Thất bại', color: 'bg-orange-100 text-orange-800 border-orange-200', icon: <XCircle className="w-3.5 h-3.5" /> },
    COMPLETED: { label: 'Hoàn tất', color: 'bg-teal-100 text-teal-800 border-teal-200', icon: <CheckCircle2 className="w-3.5 h-3.5" /> },
    CANCELLED: { label: 'Đã hủy', color: 'bg-slate-100 text-slate-700 border-slate-200', icon: <XCircle className="w-3.5 h-3.5" /> },
  };
  const config = map[status] || { label: status, color: 'bg-slate-100 text-slate-700 border-slate-200', icon: null };
  return (
    <span className={`inline-flex items-center gap-1.5 px-2.5 py-1 rounded-full text-xs font-semibold border ${config.color}`}>
      {config.icon}
      {config.label}
    </span>
  );
};

const getTypeBadge = (type?: ReturnRequestType | string) => {
  if (!type) {
    return (
      <span className="inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-bold border bg-slate-100 text-slate-600 border-slate-200">
        Khác
      </span>
    );
  }
  const map: Record<string, { label: string; color: string }> = {
    RETURN_REFUND: { label: 'Trả hàng - Hoàn tiền', color: 'bg-amber-100 text-amber-800 border-amber-300' },
    RETURN_EXCHANGE: { label: 'Đổi sản phẩm mới', color: 'bg-blue-100 text-blue-800 border-blue-300' },
    WARRANTY: { label: 'Bảo hành sửa chữa', color: 'bg-emerald-100 text-emerald-800 border-emerald-300' },
  };
  const config = map[type] || { label: type, color: 'bg-slate-100 text-slate-700 border-slate-200' };
  return (
    <span className={`inline-flex items-center px-2.5 py-0.5 rounded-full text-[11px] font-bold border ${config.color}`}>
      {config.label}
    </span>
  );
};

export const ManagerReturnPage: React.FC = () => {
  const { showToast } = useToast();

  const [activeTab, setActiveTab] = useState<TabStatus>('ALL');
  const [selectedType, setSelectedType] = useState<string>('');
  const [searchKeyword, setSearchKeyword] = useState<string>('');
  const [searchInput, setSearchInput] = useState<string>('');
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [pageSize] = useState<number>(10);

  const [returns, setReturns] = useState<ReturnRequest[]>([]);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [totalElements, setTotalElements] = useState<number>(0);
  const [isLoading, setIsLoading] = useState<boolean>(true);

  // Statistics
  const [stats, setStats] = useState({
    total: 0,
    pending: 0,
    processing: 0,
    completed: 0,
  });

  const fetchReturns = useCallback(async () => {
    setIsLoading(true);
    try {
      const res = await returnApi.getAdminReturns({
        status: activeTab === 'ALL' ? undefined : activeTab,
        type: selectedType ? (selectedType as ReturnRequestType) : undefined,
        keyword: searchKeyword.trim() || undefined,
        page: currentPage,
        pageSize,
      });

      if (res.data) {
        setReturns(res.data.items || res.data.content || []);
        setTotalPages(res.data.totalPages || 1);
        setTotalElements(res.data.totalElements || 0);
      }
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Không thể tải danh sách đổi trả', 'error');
    } finally {
      setIsLoading(false);
    }
  }, [activeTab, selectedType, searchKeyword, currentPage, pageSize, showToast]);

  useEffect(() => {
    fetchReturns();
  }, [fetchReturns]);

  // Load stats counts
  useEffect(() => {
    returnApi.getAdminReturns({ page: 1, pageSize: 100 }).then((res) => {
      if (res.data) {
        const items = res.data.items || res.data.content || [];
        setStats({
          total: res.data.totalElements || items.length,
          pending: items.filter((r) => r.status === 'PENDING').length,
          processing: items.filter((r) => ['APPROVED', 'PICKING', 'RETURNING', 'QC_INSPECTING'].includes(r.status)).length,
          completed: items.filter((r) => r.status === 'COMPLETED').length,
        });
      }
    }).catch(() => {});
  }, []);

  const handleSearchSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    setSearchKeyword(searchInput);
    setCurrentPage(1);
  };

  const handleClearFilter = () => {
    setActiveTab('ALL');
    setSelectedType('');
    setSearchInput('');
    setSearchKeyword('');
    setCurrentPage(1);
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900 flex items-center gap-2.5">
            <RotateCcw className="w-7 h-7 text-emerald-600" />
            Quản lý Đổi trả & Bảo hành (Manager Portal)
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Tiếp nhận, thẩm định yêu cầu, giám sát vận đơn thu hồi và kiểm tra chất lượng (QC).
          </p>
        </div>
        <button
          onClick={() => fetchReturns()}
          disabled={isLoading}
          className="inline-flex items-center gap-2 px-4 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 font-semibold text-sm rounded-xl transition-colors self-start sm:self-auto"
        >
          <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
          Làm mới
        </button>
      </div>

      {/* Metric Cards */}
      <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
        <div className="bg-white p-4 rounded-2xl border border-slate-200 shadow-sm">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold uppercase tracking-wider text-slate-500">Tổng yêu cầu</span>
            <div className="p-2 bg-slate-100 rounded-xl text-slate-600">
              <Package className="w-4 h-4" />
            </div>
          </div>
          <p className="text-2xl font-black text-slate-900 mt-2">{stats.total}</p>
        </div>

        <div className="bg-white p-4 rounded-2xl border border-amber-200 shadow-sm bg-gradient-to-br from-white to-amber-50/40">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold uppercase tracking-wider text-amber-700">Chờ duyệt gấp</span>
            <div className="p-2 bg-amber-100 rounded-xl text-amber-700">
              <Clock className="w-4 h-4" />
            </div>
          </div>
          <p className="text-2xl font-black text-amber-900 mt-2">{stats.pending}</p>
        </div>

        <div className="bg-white p-4 rounded-2xl border border-blue-200 shadow-sm bg-gradient-to-br from-white to-blue-50/40">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold uppercase tracking-wider text-blue-700">Đang xử lý / QC</span>
            <div className="p-2 bg-blue-100 rounded-xl text-blue-700">
              <Truck className="w-4 h-4" />
            </div>
          </div>
          <p className="text-2xl font-black text-blue-900 mt-2">{stats.processing}</p>
        </div>

        <div className="bg-white p-4 rounded-2xl border border-emerald-200 shadow-sm bg-gradient-to-br from-white to-emerald-50/40">
          <div className="flex items-center justify-between">
            <span className="text-xs font-bold uppercase tracking-wider text-emerald-700">Đã hoàn tất</span>
            <div className="p-2 bg-emerald-100 rounded-xl text-emerald-700">
              <CheckCircle2 className="w-4 h-4" />
            </div>
          </div>
          <p className="text-2xl font-black text-emerald-900 mt-2">{stats.completed}</p>
        </div>
      </div>

      {/* Filters & Status Tabs */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 space-y-4">
        {/* Horizontal Status Tabs */}
        <div className="flex gap-2 overflow-x-auto pb-2 scrollbar-thin">
          {STATUS_TABS.map((tab) => (
            <button
              key={tab.value}
              onClick={() => {
                setActiveTab(tab.value);
                setCurrentPage(1);
              }}
              className={`px-3.5 py-1.5 rounded-xl text-xs font-bold whitespace-nowrap transition-all ${
                activeTab === tab.value
                  ? 'bg-emerald-600 text-white shadow-sm shadow-emerald-600/20'
                  : 'bg-slate-100 hover:bg-slate-200 text-slate-600'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        {/* Search Bar & Type Dropdown */}
        <div className="flex flex-col sm:flex-row gap-3">
          <form onSubmit={handleSearchSubmit} className="flex-1 relative">
            <Search className="w-4 h-4 text-slate-400 absolute left-3.5 top-1/2 -translate-y-1/2" />
            <input
              type="text"
              value={searchInput}
              onChange={(e) => setSearchInput(e.target.value)}
              placeholder="Tìm theo mã yêu cầu, mã đơn, tên khách hàng hoặc SĐT..."
              className="w-full pl-9 pr-24 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-emerald-500/20 focus:border-emerald-500 transition-all"
            />
            <button
              type="submit"
              className="absolute right-1.5 top-1/2 -translate-y-1/2 px-3 py-1 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-lg transition-colors"
            >
              Tìm kiếm
            </button>
          </form>

          <div className="flex gap-2">
            <select
              value={selectedType}
              onChange={(e) => {
                setSelectedType(e.target.value);
                setCurrentPage(1);
              }}
              className="px-3 py-2 text-sm bg-slate-50 border border-slate-200 rounded-xl focus:outline-none focus:ring-2 focus:ring-emerald-500/20 text-slate-700 font-medium"
            >
              {TYPE_FILTER_OPTIONS.map((opt) => (
                <option key={opt.value} value={opt.value}>
                  {opt.label}
                </option>
              ))}
            </select>

            {(searchKeyword || selectedType || activeTab !== 'ALL') && (
              <button
                onClick={handleClearFilter}
                className="px-3 py-2 text-xs font-bold text-slate-500 hover:text-slate-800 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors whitespace-nowrap"
              >
                Xóa bộ lọc
              </button>
            )}
          </div>
        </div>
      </div>

      {/* Main Table */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
        {isLoading ? (
          <div className="py-20 flex flex-col items-center justify-center text-slate-400">
            <Loader2 className="w-8 h-8 animate-spin text-emerald-600 mb-2" />
            <p className="text-sm font-semibold">Đang tải danh sách yêu cầu...</p>
          </div>
        ) : returns.length === 0 ? (
          <div className="py-16 text-center">
            <FileQuestion className="w-12 h-12 text-slate-300 mx-auto mb-3" />
            <p className="text-base font-bold text-slate-800">Không tìm thấy yêu cầu đổi trả nào</p>
            <p className="text-xs text-slate-400 mt-1 max-w-sm mx-auto">
              Không có yêu cầu phù hợp với bộ lọc hiện tại. Thử thay đổi điều kiện tìm kiếm hoặc trạng thái.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm text-slate-600">
              <thead className="bg-slate-50/80 border-b border-slate-200 text-xs font-bold text-slate-500 uppercase tracking-wider">
                <tr>
                  <th className="px-5 py-3.5">Mã yêu cầu</th>
                  <th className="px-5 py-3.5">Mã đơn hàng</th>
                  <th className="px-5 py-3.5">Hình thức</th>
                  <th className="px-5 py-3.5">Khách hàng</th>
                  <th className="px-5 py-3.5">Lý do & Số món</th>
                  <th className="px-5 py-3.5">Trạng thái</th>
                  <th className="px-5 py-3.5">Ngày tạo</th>
                  <th className="px-5 py-3.5 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {returns.map((req) => {
                  const itemCount = req.items?.length || 0;
                  return (
                    <tr key={req.id} className="hover:bg-slate-50/80 transition-colors">
                      <td className="px-5 py-4 font-mono font-bold text-emerald-700">
                        {req.requestCode}
                      </td>
                      <td className="px-5 py-4 font-mono font-semibold text-slate-800">
                        <Link
                          to={`/admin/orders/${req.orderId}`}
                          className="hover:text-emerald-600 hover:underline"
                        >
                          {req.orderCode}
                        </Link>
                      </td>
                      <td className="px-5 py-4">
                        {getTypeBadge(req.requestType || req.type)}
                      </td>
                      <td className="px-5 py-4">
                        <div className="font-semibold text-slate-900">{req.customerName || 'Khách hàng'}</div>
                        <div className="text-xs text-slate-400">{req.customerPhone || '—'}</div>
                      </td>
                      <td className="px-5 py-4">
                        <div className="font-medium text-slate-800 line-clamp-1 max-w-[200px]" title={req.reason}>
                          {req.reason}
                        </div>
                        <div className="text-xs text-slate-400 mt-0.5">
                          {itemCount} sản phẩm yêu cầu
                        </div>
                      </td>
                      <td className="px-5 py-4">
                        {getStatusBadge(req.status)}
                      </td>
                      <td className="px-5 py-4 text-xs text-slate-500 whitespace-nowrap">
                        {formatDate(req.createdAt)}
                      </td>
                      <td className="px-5 py-4 text-right">
                        <Link
                          to={`/manager/returns/${req.id}`}
                          className="inline-flex items-center gap-1 px-3 py-1.5 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 text-xs font-bold rounded-lg border border-emerald-200 transition-colors"
                        >
                          <span>Xử lý</span>
                          <ChevronRight className="w-3.5 h-3.5" />
                        </Link>
                      </td>
                    </tr>
                  );
                })}
              </tbody>
            </table>
          </div>
        )}

        {/* Pagination Bar */}
        {totalPages > 1 && (
          <div className="px-5 py-3.5 bg-slate-50/60 border-t border-slate-200 flex items-center justify-between text-xs text-slate-600">
            <span>
              Hiển thị trang <strong>{currentPage}</strong> trên <strong>{totalPages}</strong> (Tổng{' '}
              <strong>{totalElements}</strong> yêu cầu)
            </span>
            <div className="flex gap-1.5">
              <button
                disabled={currentPage <= 1}
                onClick={() => setCurrentPage((p) => Math.max(1, p - 1))}
                className="px-3 py-1 rounded-lg border border-slate-200 bg-white hover:bg-slate-100 disabled:opacity-40 font-semibold transition-colors"
              >
                Trước
              </button>
              {Array.from({ length: totalPages }, (_, i) => i + 1)
                .slice(Math.max(0, currentPage - 3), Math.min(totalPages, currentPage + 2))
                .map((pageNum) => (
                  <button
                    key={pageNum}
                    onClick={() => setCurrentPage(pageNum)}
                    className={`px-3 py-1 rounded-lg border text-xs font-bold transition-colors ${
                      currentPage === pageNum
                        ? 'bg-emerald-600 text-white border-emerald-600 shadow-sm'
                        : 'bg-white border-slate-200 hover:bg-slate-100 text-slate-700'
                    }`}
                  >
                    {pageNum}
                  </button>
                ))}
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
    </div>
  );
};

export default ManagerReturnPage;
