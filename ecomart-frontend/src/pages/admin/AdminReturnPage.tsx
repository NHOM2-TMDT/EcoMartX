import React, { useState, useEffect, useCallback, useRef } from 'react';
import { Link } from 'react-router-dom';
import {
  RotateCcw,
  Search,
  ChevronRight,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { useToast } from '../../context/ToastContext';
import {
  ReturnRequest,
  ReturnRequestStatus,
  AdminReturnFilterParams,
  CustomAxiosError,
} from '../../types';
import {
  RETURN_STATUS_LABELS,
  RETURN_STATUS_BADGES,
  RETURN_REASON_LABELS,
} from '../../utils/constants';

type TabStatus = 'ALL' | ReturnRequestStatus;

const STATUS_TABS: { value: TabStatus; label: string }[] = [
  { value: 'ALL', label: 'Tất cả' },
  { value: 'REQUESTED', label: 'Chờ duyệt' },
  { value: 'APPROVED', label: 'Đã duyệt' },
  { value: 'RETURNING', label: 'Đang gửi trả' },
  { value: 'RECEIVED', label: 'Kho đã nhận' },
  { value: 'REFUNDED', label: 'Đã hoàn tiền' },
  { value: 'REPLACED', label: 'Đã thay thế' },
  { value: 'REJECTED', label: 'Đã từ chối' },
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

export const AdminReturnPage: React.FC = () => {
  const { showToast } = useToast();

  const [returns, setReturns] = useState<ReturnRequest[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [activeTab, setActiveTab] = useState<TabStatus>('ALL');
  const [keyword, setKeyword] = useState<string>('');
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [totalPages, setTotalPages] = useState<number>(1);

  const debounceRef = useRef<ReturnType<typeof setTimeout> | null>(null);

  const fetchReturns = useCallback(
    async (kw: string = keyword) => {
      setIsLoading(true);
      const params: AdminReturnFilterParams = {
        page: currentPage,
        pageSize: 15,
        keyword: kw || undefined,
        status: activeTab === 'ALL' ? undefined : activeTab,
      };
      try {
        const res = await returnApi.adminGetReturns(params);
        const data = res.data;
        setReturns(data?.items || data?.content || []);
        setTotalPages(data?.pagination?.totalPages ?? data?.totalPages ?? 1);
      } catch (error: unknown) {
        const customError = error as CustomAxiosError;
        showToast(customError.response?.data?.message || 'Không thể tải danh sách yêu cầu trả hàng.', 'error');
      } finally {
        setIsLoading(false);
      }
    },
    [activeTab, currentPage, keyword, showToast]
  );

  useEffect(() => {
    fetchReturns();
  }, [fetchReturns]);

  const handleKeywordChange = (e: React.ChangeEvent<HTMLInputElement>): void => {
    const val = e.target.value;
    setKeyword(val);
    setCurrentPage(1);
    if (debounceRef.current) clearTimeout(debounceRef.current);
    debounceRef.current = setTimeout(() => {
      fetchReturns(val);
    }, 300);
  };

  const handleTabChange = (tab: TabStatus): void => {
    setActiveTab(tab);
    setCurrentPage(1);
  };

  return (
    <div className="space-y-6 pb-8">
      {/* Header */}
      <div>
        <h1 className="text-2xl font-extrabold text-slate-900">Quản Lý Trả Hàng</h1>
        <p className="text-xs text-slate-500 mt-0.5">
          Duyệt yêu cầu trả hàng, xác nhận kho nhận hàng, hoàn tiền hoặc thay thế
        </p>
      </div>

      {/* Filters */}
      <div className="bg-white border border-gray-200/80 rounded-2xl p-4 shadow-sm space-y-3">
        <div className="flex gap-1.5 flex-wrap">
          {STATUS_TABS.map((tab) => (
            <button
              key={tab.value}
              type="button"
              onClick={() => handleTabChange(tab.value)}
              className={`px-3.5 py-2 text-xs font-bold rounded-xl whitespace-nowrap transition-all ${
                activeTab === tab.value
                  ? 'bg-emerald-600 text-white'
                  : 'text-slate-600 hover:bg-slate-100'
              }`}
            >
              {tab.label}
            </button>
          ))}
        </div>

        <div className="relative">
          <Search className="absolute left-3 top-1/2 -translate-y-1/2 w-4 h-4 text-slate-400" />
          <input
            type="text"
            value={keyword}
            onChange={handleKeywordChange}
            placeholder="Tìm kiếm mã đơn, tên sản phẩm..."
            className="w-full pl-9 pr-4 py-2.5 bg-slate-50 border border-slate-200 rounded-xl text-xs text-slate-900 placeholder-slate-400 focus:outline-none focus:ring-2 focus:ring-emerald-400 focus:border-transparent"
          />
        </div>
      </div>

      {/* Table */}
      {isLoading ? (
        <div className="space-y-3">
          {[1, 2, 3, 4].map((i) => (
            <div key={i} className="h-14 bg-slate-100 animate-pulse rounded-xl" />
          ))}
        </div>
      ) : returns.length === 0 ? (
        <div className="py-16 text-center bg-white border border-gray-200 rounded-2xl shadow-sm space-y-3">
          <RotateCcw className="w-10 h-10 text-slate-300 mx-auto" />
          <p className="text-sm font-semibold text-slate-500">Không có yêu cầu trả hàng nào phù hợp.</p>
        </div>
      ) : (
        <div className="bg-white border border-gray-200/80 rounded-2xl shadow-sm overflow-hidden">
          <div className="overflow-x-auto">
            <table className="w-full text-xs">
              <thead>
                <tr className="bg-slate-50 border-b border-gray-200">
                  {['Mã đơn', 'Sản phẩm', 'SL trả', 'Lý do', 'Trạng thái', 'Ngày yêu cầu', 'Thao tác'].map(
                    (h) => (
                      <th key={h} className="px-4 py-3 text-left font-bold text-slate-600 whitespace-nowrap">
                        {h}
                      </th>
                    )
                  )}
                </tr>
              </thead>
              <tbody className="divide-y divide-gray-100">
                {returns.map((r) => (
                  <tr key={r.id} className="hover:bg-slate-50/50 transition-colors">
                    <td className="px-4 py-3 font-extrabold text-slate-900 whitespace-nowrap">
                      #{r.orderCode}
                    </td>
                    <td className="px-4 py-3 text-slate-700">
                      <p className="font-semibold line-clamp-1 max-w-[220px]">{r.productName}</p>
                    </td>
                    <td className="px-4 py-3 font-bold text-slate-900">× {r.requestedQuantity}</td>
                    <td className="px-4 py-3 text-slate-600">{RETURN_REASON_LABELS[r.reason]}</td>
                    <td className="px-4 py-3">
                      <span className={`px-2 py-0.5 rounded-full text-[10px] font-bold ${RETURN_STATUS_BADGES[r.status]}`}>
                        {RETURN_STATUS_LABELS[r.status]}
                      </span>
                    </td>
                    <td className="px-4 py-3 text-slate-500 whitespace-nowrap">{formatDate(r.requestedAt)}</td>
                    <td className="px-4 py-3">
                      <Link
                        to={`/admin/returns/${r.id}`}
                        className="inline-flex items-center gap-1 px-2.5 py-1 bg-emerald-50 hover:bg-emerald-100 text-emerald-700 text-[10px] font-bold rounded-lg border border-emerald-200 transition-colors"
                      >
                        Xử lý
                        <ChevronRight className="w-3 h-3" />
                      </Link>
                    </td>
                  </tr>
                ))}
              </tbody>
            </table>
          </div>
        </div>
      )}

      {/* Pagination */}
      {totalPages > 1 && (
        <div className="flex items-center justify-center gap-2">
          {Array.from({ length: totalPages }, (_, i) => i + 1).map((p) => (
            <button
              key={p}
              type="button"
              onClick={() => setCurrentPage(p)}
              className={`w-9 h-9 rounded-xl text-xs font-bold transition-all ${
                currentPage === p
                  ? 'bg-emerald-600 text-white shadow-md'
                  : 'bg-white border border-gray-200 text-slate-600 hover:bg-slate-50'
              }`}
            >
              {p}
            </button>
          ))}
        </div>
      )}
    </div>
  );
};

export default AdminReturnPage;