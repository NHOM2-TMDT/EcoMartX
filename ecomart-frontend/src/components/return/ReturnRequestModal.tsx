import React, { useRef, useState } from 'react';
import {
  X,
  Loader2,
  ImagePlus,
  Trash2,
  UploadCloud,
} from 'lucide-react';
import { returnApi } from '../../services/returnApi';
import { evidenceApi } from '../../services/evidenceApi';
import { useToast } from '../../context/ToastContext';
import { OrderItem, ReturnReason, CustomAxiosError } from '../../types';
import { RETURN_REASON_LABELS } from '../../utils/constants';
import { resolveMediaUrl } from '../../utils/media';

const MAX_EVIDENCE = 5;
const MAX_FILE_SIZE_MB = 5;

interface EvidenceDraft {
  storageKey: string;
  url: string;
  originalName: string;
}

interface ReturnRequestModalProps {
  orderId: number;
  item: OrderItem;
  maxQuantity: number;
  onSuccess: () => void;
  onClose: () => void;
}

const formatCurrency = (amount: number): string =>
  new Intl.NumberFormat('vi-VN', { style: 'currency', currency: 'VND' }).format(amount || 0);

export const ReturnRequestModal: React.FC<ReturnRequestModalProps> = ({
  orderId,
  item,
  maxQuantity,
  onSuccess,
  onClose,
}) => {
  const { showToast } = useToast();
  const [quantity, setQuantity] = useState<number>(Math.min(1, maxQuantity));
  const [reason, setReason] = useState<ReturnReason | ''>('');
  const [description, setDescription] = useState<string>('');
  const [evidence, setEvidence] = useState<EvidenceDraft[]>([]);
  const [isUploading, setIsUploading] = useState<boolean>(false);
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const handleSelectFiles = async (e: React.ChangeEvent<HTMLInputElement>): Promise<void> => {
    const files = Array.from(e.target.files ?? []);
    e.target.value = '';

    if (evidence.length + files.length > MAX_EVIDENCE) {
      showToast(`Tối đa ${MAX_EVIDENCE} ảnh bằng chứng cho mỗi yêu cầu.`, 'warning');
      return;
    }

    setIsUploading(true);
    try {
      for (const file of files) {
        const typeOk = ['image/jpeg', 'image/png', 'image/webp'].includes(file.type);
        const sizeOk = file.size <= MAX_FILE_SIZE_MB * 1024 * 1024;
        if (!typeOk) {
          showToast(`"${file.name}" không đúng định dạng (chỉ JPG/PNG/WEBP).`, 'error');
          continue;
        }
        if (!sizeOk) {
          showToast(`"${file.name}" vượt quá ${MAX_FILE_SIZE_MB}MB.`, 'error');
          continue;
        }
        const res = await evidenceApi.upload(file);
        const data = res.data;
        setEvidence((prev) => [
          ...prev,
          {
            storageKey: data.storageKey,
            url: data.url,
            originalName: data.originalName || file.name,
          },
        ]);
      }
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Không thể upload ảnh bằng chứng.', 'error');
    } finally {
      setIsUploading(false);
    }
  };

  const handleRemoveEvidence = (storageKey: string): void => {
    setEvidence((prev) => prev.filter((img) => img.storageKey !== storageKey));
  };

  const handleSubmit = async (e: React.FormEvent): Promise<void> => {
    e.preventDefault();
    if (!reason) {
      showToast('Vui lòng chọn lý do trả hàng.', 'warning');
      return;
    }
    if (reason === 'OTHER' && !description.trim()) {
      showToast('Vui lòng mô tả chi tiết lý do trả hàng.', 'warning');
      return;
    }
    if (evidence.length === 0) {
      showToast('Phải có ít nhất một ảnh bằng chứng.', 'warning');
      return;
    }

    setIsSubmitting(true);
    try {
      await returnApi.createReturn(orderId, {
        orderItemId: item.id,
        requestedQuantity: quantity,
        reason,
        description: description.trim() || undefined,
        evidenceKeys: evidence.map((img) => img.storageKey),
      });
      showToast('Đã gửi yêu cầu trả hàng thành công.', 'success');
      onSuccess();
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Không thể gửi yêu cầu trả hàng.', 'error');
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-3xl shadow-2xl w-full max-w-lg p-6 space-y-5 max-h-[90vh] overflow-y-auto">
        <div className="flex items-center justify-between border-b pb-3 border-gray-100">
          <h2 className="text-base font-bold text-slate-900">Yêu Cầu Trả Hàng</h2>
          <button
            type="button"
            onClick={onClose}
            className="p-1 hover:bg-slate-100 rounded-lg text-slate-400"
          >
            <X className="w-5 h-5" />
          </button>
        </div>

        {/* Product preview */}
        <div className="flex items-center gap-3 p-3 bg-slate-50 rounded-2xl">
          {item.productImageUrl ? (
            <img
              src={item.productImageUrl}
              alt={item.productName}
              className="w-12 h-12 rounded-xl object-cover bg-white"
            />
          ) : (
            <div className="w-12 h-12 rounded-xl bg-slate-200 flex items-center justify-center">
              <ImagePlus className="w-5 h-5 text-slate-400" />
            </div>
          )}
          <div className="min-w-0 flex-1">
            <p className="text-xs font-bold text-slate-800 line-clamp-1">{item.productName}</p>
            <p className="text-[11px] text-slate-400">
              {formatCurrency(item.unitPrice)} × {item.quantity} đã mua
            </p>
          </div>
        </div>

        <form onSubmit={handleSubmit} className="space-y-4">
          {/* Quantity */}
          <div>
            <label className="block text-xs font-bold text-slate-700 mb-1.5">
              Số lượng trả hàng <span className="text-rose-500">*</span>
            </label>
            <input
              type="number"
              min={1}
              max={maxQuantity}
              value={quantity}
              onChange={(e) => setQuantity(Math.max(1, Math.min(maxQuantity, Number(e.target.value) || 1)))}
              className="w-full p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs focus:outline-none focus:ring-2 focus:ring-emerald-500"
            />
            <p className="text-[10px] text-slate-400 mt-1">
              Tối đa {maxQuantity} sản phẩm có thể trả
            </p>
          </div>

          {/* Reason */}
          <div>
            <label className="block text-xs font-bold text-slate-700 mb-1.5">
              Lý do trả hàng <span className="text-rose-500">*</span>
            </label>
            <select
              value={reason}
              onChange={(e) => setReason(e.target.value as ReturnReason)}
              className="w-full p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs focus:outline-none focus:ring-2 focus:ring-emerald-500"
            >
              <option value="">Chọn lý do...</option>
              {(Object.keys(RETURN_REASON_LABELS) as ReturnReason[]).map((r) => (
                <option key={r} value={r}>
                  {RETURN_REASON_LABELS[r]}
                </option>
              ))}
            </select>
          </div>

          {/* Description */}
          <div>
            <label className="block text-xs font-bold text-slate-700 mb-1.5">
              Mô tả chi tiết {reason === 'OTHER' ? <span className="text-rose-500">*</span> : '(tùy chọn)'}
            </label>
            <textarea
              rows={3}
              value={description}
              onChange={(e) => setDescription(e.target.value)}
              placeholder="Mô tả tình trạng, vấn đề của sản phẩm..."
              className="w-full p-3 bg-slate-50 border border-slate-200 rounded-xl text-xs focus:outline-none focus:ring-2 focus:ring-emerald-500 resize-none"
              maxLength={2000}
            />
            <p className="text-[10px] text-right text-slate-400 mt-1">{description.length}/2000 ký tự</p>
          </div>

          {/* Evidence upload */}
          <div>
            <label className="block text-xs font-bold text-slate-700 mb-1.5">
              Ảnh bằng chứng <span className="text-rose-500">*</span> ({evidence.length}/{MAX_EVIDENCE})
            </label>
            <div className="grid grid-cols-4 gap-2">
              {evidence.map((img) => (
                <div
                  key={img.storageKey}
                  className="relative aspect-square rounded-xl overflow-hidden border border-gray-200 bg-slate-100 group"
                >
                  <img
                    src={resolveMediaUrl(img.url)}
                    alt={img.originalName}
                    className="w-full h-full object-cover"
                  />
                  <button
                    type="button"
                    onClick={() => handleRemoveEvidence(img.storageKey)}
                    className="absolute top-1 right-1 p-1 bg-black/60 text-white rounded-full opacity-0 group-hover:opacity-100 transition-opacity"
                    aria-label="Xóa ảnh"
                  >
                    <Trash2 className="w-3 h-3" />
                  </button>
                </div>
              ))}
              {evidence.length < MAX_EVIDENCE && (
                <button
                  type="button"
                  onClick={() => fileInputRef.current?.click()}
                  disabled={isUploading}
                  className="aspect-square rounded-xl border-2 border-dashed border-slate-300 hover:border-emerald-400 hover:bg-emerald-50 text-slate-400 hover:text-emerald-600 flex flex-col items-center justify-center gap-1 transition-colors disabled:opacity-50"
                >
                  {isUploading ? (
                    <Loader2 className="w-4 h-4 animate-spin" />
                  ) : (
                    <UploadCloud className="w-4 h-4" />
                  )}
                  <span className="text-[9px] font-bold">Tải ảnh</span>
                </button>
              )}
            </div>
            <input
              ref={fileInputRef}
              type="file"
              accept="image/jpeg,image/png,image/webp"
              multiple
              className="hidden"
              onChange={handleSelectFiles}
            />
            <p className="text-[10px] text-slate-400 mt-1">
              JPG/PNG/WEBP, tối đa {MAX_FILE_SIZE_MB}MB mỗi ảnh
            </p>
          </div>

          <div className="flex gap-2 justify-end pt-2">
            <button
              type="button"
              onClick={onClose}
              className="px-4 py-2 bg-slate-100 hover:bg-slate-200 text-slate-700 text-xs font-bold rounded-xl transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              disabled={isSubmitting || isUploading}
              className="px-5 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-xs font-bold rounded-xl shadow-md shadow-emerald-600/20 flex items-center gap-1.5 transition-colors disabled:opacity-50"
            >
              {isSubmitting && <Loader2 className="w-3.5 h-3.5 animate-spin" />}
              Gửi Yêu Cầu
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default ReturnRequestModal;