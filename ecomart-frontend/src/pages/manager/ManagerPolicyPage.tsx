import React, { useState, useEffect, useCallback } from 'react';
import {
  ShieldAlert,
  Plus,
  Edit2,
  Trash2,
  CheckCircle2,
  XCircle,
  RefreshCw,
  Loader2,
  RotateCcw,
  ShieldCheck,
  Globe,
  FolderTree,
  Package,
} from 'lucide-react';
import { policyApi } from '../../services/policyApi';
import { useToast } from '../../context/ToastContext';
import {
  Policy,
  PolicyPayload,
  PolicyType,
  CustomAxiosError,
} from '../../types';

export const ManagerPolicyPage: React.FC = () => {
  const { showToast } = useToast();

  const [policies, setPolicies] = useState<Policy[]>([]);
  const [isLoading, setIsLoading] = useState<boolean>(true);
  const [typeFilter, setTypeFilter] = useState<string>('');
  const [currentPage, setCurrentPage] = useState<number>(1);
  const [pageSize] = useState<number>(10);
  const [totalPages, setTotalPages] = useState<number>(1);
  const [totalElements, setTotalElements] = useState<number>(0);

  // Modal State
  const [isModalOpen, setIsModalOpen] = useState<boolean>(false);
  const [editingPolicy, setEditingPolicy] = useState<Policy | null>(null);
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);

  // Form fields
  const [name, setName] = useState<string>('');
  const [policyType, setPolicyType] = useState<PolicyType>('RETURN');
  const [applicableType, setApplicableType] = useState<'GLOBAL' | 'CATEGORY' | 'PRODUCT'>('GLOBAL');
  const [categoryId, setCategoryId] = useState<string>('');
  const [productId, setProductId] = useState<string>('');
  const [durationDays, setDurationDays] = useState<number>(7);
  const [feeBearer, setFeeBearer] = useState<'SHOP' | 'CUSTOMER' | 'SPLIT_50_50'>('SHOP');
  const [conditions, setConditions] = useState<string>('');
  const [isActive, setIsActive] = useState<boolean>(true);

  // Delete State
  const [deletingPolicy, setDeletingPolicy] = useState<Policy | null>(null);
  const [isDeleting, setIsDeleting] = useState<boolean>(false);

  const fetchPolicies = useCallback(async () => {
    setIsLoading(true);
    try {
      const res = await policyApi.getPolicies({
        type: typeFilter ? (typeFilter as PolicyType) : undefined,
        page: currentPage,
        pageSize,
      });

      if (res.data) {
        setPolicies(res.data.items || res.data.content || []);
        setTotalPages(res.data.totalPages || 1);
        setTotalElements(res.data.totalElements || 0);
      }
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Không thể tải danh sách chính sách', 'error');
    } finally {
      setIsLoading(false);
    }
  }, [typeFilter, currentPage, pageSize, showToast]);

  useEffect(() => {
    fetchPolicies();
  }, [fetchPolicies]);

  const handleOpenCreateModal = () => {
    setEditingPolicy(null);
    setName('');
    setPolicyType('RETURN');
    setApplicableType('GLOBAL');
    setCategoryId('');
    setProductId('');
    setDurationDays(7);
    setFeeBearer('SHOP');
    setConditions('');
    setIsActive(true);
    setIsModalOpen(true);
  };

  const handleOpenEditModal = (p: Policy) => {
    setEditingPolicy(p);
    setName(p.name);
    setPolicyType(p.type);
    setApplicableType(p.applicableType);
    setCategoryId(p.categoryId ? String(p.categoryId) : '');
    setProductId(p.productId ? String(p.productId) : '');
    setDurationDays(p.durationDays);
    setFeeBearer(p.feeBearer);
    setConditions(p.conditions || '');
    setIsActive(p.isActive);
    setIsModalOpen(true);
  };

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!name.trim()) {
      showToast('Vui lòng nhập tên chính sách', 'warning');
      return;
    }
    if (durationDays < 1) {
      showToast('Thời hạn hiệu lực phải lớn hơn 0 ngày', 'warning');
      return;
    }

    const payload: PolicyPayload = {
      name: name.trim(),
      type: policyType,
      applicableType,
      categoryId: applicableType === 'CATEGORY' && categoryId ? Number(categoryId) : undefined,
      productId: applicableType === 'PRODUCT' && productId ? Number(productId) : undefined,
      durationDays,
      feeBearer,
      conditions: conditions.trim() || undefined,
      isActive,
    };

    setIsSubmitting(true);
    try {
      if (editingPolicy) {
        await policyApi.updatePolicy(editingPolicy.id, payload);
        showToast('Cập nhật chính sách thành công!', 'success');
      } else {
        await policyApi.createPolicy(payload);
        showToast('Tạo mới chính sách thành công!', 'success');
      }
      setIsModalOpen(false);
      fetchPolicies();
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Có lỗi xảy ra khi lưu chính sách', 'error');
    } finally {
      setIsSubmitting(false);
    }
  };

  const handleDelete = async () => {
    if (!deletingPolicy) return;
    setIsDeleting(true);
    try {
      await policyApi.deletePolicy(deletingPolicy.id);
      showToast('Đã xóa chính sách thành công!', 'success');
      setDeletingPolicy(null);
      fetchPolicies();
    } catch (err: unknown) {
      const customErr = err as CustomAxiosError;
      showToast(customErr.response?.data?.message || 'Không thể xóa chính sách này', 'error');
    } finally {
      setIsDeleting(false);
    }
  };

  return (
    <div className="space-y-6">
      {/* Header */}
      <div className="flex flex-col sm:flex-row sm:items-center justify-between gap-4">
        <div>
          <h1 className="text-2xl font-black text-slate-900 flex items-center gap-2.5">
            <ShieldAlert className="w-7 h-7 text-emerald-600" />
            Chính sách Đổi trả & Bảo hành (Manager Portal)
          </h1>
          <p className="text-sm text-slate-500 mt-1">
            Cấu hình thời hạn, điều kiện kiểm định và phân bổ chi phí 2 chiều cho sàn, danh mục hoặc sản phẩm.
          </p>
        </div>

        <div className="flex items-center gap-2.5">
          <button
            onClick={() => fetchPolicies()}
            disabled={isLoading}
            className="inline-flex items-center gap-2 px-3.5 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 font-bold text-xs rounded-xl transition-colors"
          >
            <RefreshCw className={`w-4 h-4 ${isLoading ? 'animate-spin' : ''}`} />
            Làm mới
          </button>
          <button
            onClick={handleOpenCreateModal}
            className="inline-flex items-center gap-2 px-4 py-2 bg-emerald-600 hover:bg-emerald-700 text-white font-bold text-xs rounded-xl shadow-md shadow-emerald-600/20 transition-all"
          >
            <Plus className="w-4 h-4" />
            Tạo chính sách mới
          </button>
        </div>
      </div>

      {/* Filter Bar */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm p-4 flex flex-col sm:flex-row justify-between items-center gap-3">
        <div className="flex items-center gap-2 w-full sm:w-auto">
          <span className="text-xs font-bold text-slate-500 uppercase tracking-wider">Lọc theo loại:</span>
          <select
            value={typeFilter}
            onChange={(e) => {
              setTypeFilter(e.target.value);
              setCurrentPage(1);
            }}
            className="px-3 py-1.5 text-xs bg-slate-50 border border-slate-200 rounded-xl font-medium"
          >
            <option value="">Tất cả loại chính sách</option>
            <option value="RETURN">Chính sách Đổi trả (RETURN)</option>
            <option value="WARRANTY">Chính sách Bảo hành (WARRANTY)</option>
          </select>
        </div>

        <span className="text-xs text-slate-400 font-medium">
          Thứ tự ưu tiên: <strong>Sản phẩm</strong> &gt; <strong>Danh mục</strong> &gt; <strong>Toàn sàn</strong>
        </span>
      </div>

      {/* Table */}
      <div className="bg-white rounded-2xl border border-slate-200 shadow-sm overflow-hidden">
        {isLoading ? (
          <div className="py-20 flex flex-col items-center justify-center text-slate-400">
            <Loader2 className="w-8 h-8 animate-spin text-emerald-600 mb-2" />
            <p className="text-sm font-semibold">Đang tải danh sách chính sách...</p>
          </div>
        ) : policies.length === 0 ? (
          <div className="py-16 text-center">
            <ShieldAlert className="w-12 h-12 text-slate-300 mx-auto mb-3" />
            <p className="text-base font-bold text-slate-800">Chưa có chính sách nào</p>
            <p className="text-xs text-slate-400 mt-1 max-w-sm mx-auto">
              Nhấn &quot;Tạo chính sách mới&quot; để thiết lập điều kiện đổi trả và bảo hành cho hệ thống.
            </p>
          </div>
        ) : (
          <div className="overflow-x-auto">
            <table className="w-full text-left text-sm text-slate-600">
              <thead className="bg-slate-50/80 border-b border-slate-200 text-xs font-bold text-slate-500 uppercase tracking-wider">
                <tr>
                  <th className="px-5 py-3.5">Tên chính sách</th>
                  <th className="px-5 py-3.5">Loại</th>
                  <th className="px-5 py-3.5">Phạm vi áp dụng</th>
                  <th className="px-5 py-3.5">Thời hạn</th>
                  <th className="px-5 py-3.5">Bên chịu cước</th>
                  <th className="px-5 py-3.5">Trạng thái</th>
                  <th className="px-5 py-3.5 text-right">Thao tác</th>
                </tr>
              </thead>
              <tbody className="divide-y divide-slate-100">
                {policies.map((p) => (
                  <tr key={p.id} className="hover:bg-slate-50/80 transition-colors">
                    <td className="px-5 py-4">
                      <div className="font-bold text-slate-900">{p.name}</div>
                      {p.conditions && (
                        <div className="text-xs text-slate-400 line-clamp-1 max-w-xs mt-0.5">
                          {p.conditions}
                        </div>
                      )}
                    </td>
                    <td className="px-5 py-4">
                      {p.type === 'RETURN' ? (
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-amber-50 text-amber-700 border border-amber-200">
                          <RotateCcw className="w-3 h-3" />
                          Đổi trả
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 px-2.5 py-0.5 rounded-full text-xs font-bold bg-emerald-50 text-emerald-700 border border-emerald-200">
                          <ShieldCheck className="w-3 h-3" />
                          Bảo hành
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4">
                      {p.applicableType === 'GLOBAL' && (
                        <span className="inline-flex items-center gap-1 text-xs font-semibold text-slate-700">
                          <Globe className="w-3.5 h-3.5 text-slate-400" />
                          Toàn sàn
                        </span>
                      )}
                      {p.applicableType === 'CATEGORY' && (
                        <span className="inline-flex items-center gap-1 text-xs font-semibold text-blue-700 bg-blue-50 px-2 py-0.5 rounded border border-blue-200">
                          <FolderTree className="w-3.5 h-3.5" />
                          Danh mục #{p.categoryId}
                        </span>
                      )}
                      {p.applicableType === 'PRODUCT' && (
                        <span className="inline-flex items-center gap-1 text-xs font-semibold text-purple-700 bg-purple-50 px-2 py-0.5 rounded border border-purple-200">
                          <Package className="w-3.5 h-3.5" />
                          Sản phẩm #{p.productId}
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4">
                      <span className="font-bold text-slate-900">{p.durationDays} ngày</span>
                    </td>
                    <td className="px-5 py-4">
                      {p.feeBearer === 'SHOP' && (
                        <span className="text-xs font-bold text-emerald-700 bg-emerald-50 px-2 py-0.5 rounded">
                          Shop hỗ trợ 100%
                        </span>
                      )}
                      {p.feeBearer === 'CUSTOMER' && (
                        <span className="text-xs font-bold text-amber-700 bg-amber-50 px-2 py-0.5 rounded">
                          Khách hàng thanh toán
                        </span>
                      )}
                      {p.feeBearer === 'SPLIT_50_50' && (
                        <span className="text-xs font-bold text-indigo-700 bg-indigo-50 px-2 py-0.5 rounded">
                          Chia đôi 50/50
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4">
                      {p.isActive ? (
                        <span className="inline-flex items-center gap-1 text-xs font-bold text-emerald-600">
                          <CheckCircle2 className="w-3.5 h-3.5" />
                          Đang kích hoạt
                        </span>
                      ) : (
                        <span className="inline-flex items-center gap-1 text-xs font-bold text-slate-400">
                          <XCircle className="w-3.5 h-3.5" />
                          Đã tắt
                        </span>
                      )}
                    </td>
                    <td className="px-5 py-4 text-right">
                      <div className="flex items-center justify-end gap-1.5">
                        <button
                          onClick={() => handleOpenEditModal(p)}
                          className="p-1.5 text-slate-500 hover:text-emerald-600 hover:bg-slate-100 rounded-lg transition-colors"
                          title="Chỉnh sửa"
                        >
                          <Edit2 className="w-4 h-4" />
                        </button>
                        <button
                          onClick={() => setDeletingPolicy(p)}
                          className="p-1.5 text-slate-500 hover:text-rose-600 hover:bg-rose-50 rounded-lg transition-colors"
                          title="Xóa"
                        >
                          <Trash2 className="w-4 h-4" />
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
              <strong>{totalElements}</strong> chính sách)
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

      {/* CREATE / EDIT MODAL */}
      {isModalOpen && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <form
            onSubmit={handleSubmit}
            className="bg-white rounded-2xl max-w-lg w-full p-6 space-y-4 shadow-xl border border-slate-200"
          >
            <h3 className="text-lg font-bold text-slate-900 flex items-center gap-2">
              <ShieldAlert className="w-5 h-5 text-emerald-600" />
              {editingPolicy ? 'Cập nhật chính sách' : 'Tạo mới chính sách'}
            </h3>

            <div className="space-y-3 text-xs">
              <div>
                <label className="font-bold text-slate-700 block mb-1">Tên chính sách (*):</label>
                <input
                  type="text"
                  value={name}
                  onChange={(e) => setName(e.target.value)}
                  placeholder="Ví dụ: Chính sách đổi trả điện tử 7 ngày..."
                  className="w-full p-2.5 border border-slate-200 rounded-xl"
                  required
                />
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Loại chính sách (*):</label>
                  <select
                    value={policyType}
                    onChange={(e) => setPolicyType(e.target.value as PolicyType)}
                    className="w-full p-2.5 border border-slate-200 rounded-xl font-medium"
                  >
                    <option value="RETURN">Đổi trả (RETURN)</option>
                    <option value="WARRANTY">Bảo hành (WARRANTY)</option>
                  </select>
                </div>

                <div>
                  <label className="font-bold text-slate-700 block mb-1">Thời hạn hiệu lực (Ngày) (*):</label>
                  <input
                    type="number"
                    min="1"
                    value={durationDays}
                    onChange={(e) => setDurationDays(Number(e.target.value))}
                    className="w-full p-2.5 border border-slate-200 rounded-xl font-medium"
                    required
                  />
                </div>
              </div>

              <div className="grid grid-cols-2 gap-3">
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Phạm vi áp dụng (*):</label>
                  <select
                    value={applicableType}
                    onChange={(e) => setApplicableType(e.target.value as 'GLOBAL' | 'CATEGORY' | 'PRODUCT')}
                    className="w-full p-2.5 border border-slate-200 rounded-xl font-medium"
                  >
                    <option value="GLOBAL">Toàn bộ sàn (Mặc định)</option>
                    <option value="CATEGORY">Theo danh mục sản phẩm</option>
                    <option value="PRODUCT">Theo sản phẩm cụ thể</option>
                  </select>
                </div>

                <div>
                  <label className="font-bold text-slate-700 block mb-1">Bên chịu cước 2 chiều (*):</label>
                  <select
                    value={feeBearer}
                    onChange={(e) => setFeeBearer(e.target.value as 'SHOP' | 'CUSTOMER' | 'SPLIT_50_50')}
                    className="w-full p-2.5 border border-slate-200 rounded-xl font-medium"
                  >
                    <option value="SHOP">Shop chịu 100%</option>
                    <option value="CUSTOMER">Khách hàng chịu 100%</option>
                    <option value="SPLIT_50_50">Chia đôi 50/50</option>
                  </select>
                </div>
              </div>

              {applicableType === 'CATEGORY' && (
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Mã Danh mục (Category ID) (*):</label>
                  <input
                    type="number"
                    value={categoryId}
                    onChange={(e) => setCategoryId(e.target.value)}
                    placeholder="Nhập ID danh mục, ví dụ: 1"
                    className="w-full p-2.5 border border-slate-200 rounded-xl"
                    required
                  />
                </div>
              )}

              {applicableType === 'PRODUCT' && (
                <div>
                  <label className="font-bold text-slate-700 block mb-1">Mã Sản phẩm (Product ID) (*):</label>
                  <input
                    type="number"
                    value={productId}
                    onChange={(e) => setProductId(e.target.value)}
                    placeholder="Nhập ID sản phẩm, ví dụ: 10"
                    className="w-full p-2.5 border border-slate-200 rounded-xl"
                    required
                  />
                </div>
              )}

              <div>
                <label className="font-bold text-slate-700 block mb-1">
                  Điều kiện kiểm định / Quy định chi tiết:
                </label>
                <textarea
                  value={conditions}
                  onChange={(e) => setConditions(e.target.value)}
                  placeholder="Ví dụ: Sản phẩm còn nguyên bao bì, chưa qua sử dụng, tem niêm phong không rách..."
                  rows={3}
                  className="w-full p-2.5 border border-slate-200 rounded-xl"
                />
              </div>

              <div className="pt-1">
                <label className="flex items-center gap-2 cursor-pointer font-bold text-slate-800">
                  <input
                    type="checkbox"
                    checked={isActive}
                    onChange={(e) => setIsActive(e.target.checked)}
                    className="rounded text-emerald-600 focus:ring-emerald-500"
                  />
                  <span>Kích hoạt áp dụng chính sách này ngay</span>
                </label>
              </div>
            </div>

            <div className="flex gap-2 justify-end pt-2">
              <button
                type="button"
                onClick={() => setIsModalOpen(false)}
                className="px-4 py-2 text-xs font-bold text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors"
              >
                Hủy bỏ
              </button>
              <button
                type="submit"
                disabled={isSubmitting}
                className="px-4 py-2 text-xs font-bold text-white bg-emerald-600 hover:bg-emerald-700 rounded-xl shadow-md shadow-emerald-600/20 transition-all flex items-center gap-1.5"
              >
                {isSubmitting && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                Lưu chính sách
              </button>
            </div>
          </form>
        </div>
      )}

      {/* DELETE CONFIRM MODAL */}
      {deletingPolicy && (
        <div className="fixed inset-0 bg-black/40 backdrop-blur-sm z-50 flex items-center justify-center p-4">
          <div className="bg-white rounded-2xl max-w-sm w-full p-6 space-y-4 shadow-xl border border-slate-200">
            <h3 className="text-base font-bold text-slate-900 flex items-center gap-2">
              <Trash2 className="w-5 h-5 text-rose-600" />
              Xác nhận xóa chính sách
            </h3>
            <p className="text-xs text-slate-600">
              Bạn có chắc chắn muốn xóa chính sách <strong>{deletingPolicy.name}</strong> không? Hành
              động này không thể hoàn tác.
            </p>

            <div className="flex gap-2 justify-end pt-2">
              <button
                type="button"
                onClick={() => setDeletingPolicy(null)}
                className="px-3.5 py-2 text-xs font-bold text-slate-600 bg-slate-100 hover:bg-slate-200 rounded-xl transition-colors"
              >
                Hủy
              </button>
              <button
                type="button"
                disabled={isDeleting}
                onClick={handleDelete}
                className="px-3.5 py-2 text-xs font-bold text-white bg-rose-600 hover:bg-rose-700 rounded-xl shadow-md shadow-rose-600/20 transition-all flex items-center gap-1.5"
              >
                {isDeleting && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
                Xóa ngay
              </button>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};

export default ManagerPolicyPage;
