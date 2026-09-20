import React from 'react';
import { ArrowLeft, Eye } from 'lucide-react';

interface StorePreviewBannerProps {
  dashboardPath: string;
  onBack: () => void;
}

export const StorePreviewBanner: React.FC<StorePreviewBannerProps> = ({
  dashboardPath,
  onBack,
}) => {
  const isAdminDashboard = dashboardPath === '/admin';

  return (
    <div className="sticky top-0 z-50 bg-emerald-900 text-white border-b border-emerald-800 shadow-md">
      <div className="max-w-[1320px] mx-auto px-3 sm:px-6 lg:px-8 py-1.5 sm:py-2.5 flex items-center justify-between gap-2">
        <div className="flex items-center gap-1.5 sm:gap-2.5 min-w-0">
          <span className="inline-flex items-center justify-center w-6 h-6 sm:w-8 sm:h-8 rounded-md sm:rounded-lg bg-white/10 flex-shrink-0">
            <Eye className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
          </span>
          <div className="min-w-0">
            <p className="text-[11px] sm:text-sm font-bold leading-tight truncate">
              Chế độ xem sàn EcoMart
            </p>
            <p className="hidden sm:block text-[11px] text-emerald-100/80 leading-tight">
              Chỉ xem giao diện khách hàng. Không thể mua hàng, giỏ hàng hay thanh toán.
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={onBack}
          className="inline-flex items-center justify-center gap-1 sm:gap-2 px-2.5 py-1.5 sm:px-4 sm:py-2 rounded-lg sm:rounded-xl bg-white text-emerald-900 text-[10px] sm:text-xs font-bold hover:bg-emerald-50 transition-colors shadow-sm flex-shrink-0"
          aria-label="Quay lại trang dashboard"
        >
          <ArrowLeft className="w-3.5 h-3.5 sm:w-4 sm:h-4" />
          <span className="hidden sm:inline">
            Quay lại Dashboard {isAdminDashboard ? 'Admin' : 'Manager'}
          </span>
          <span className="sm:hidden">Quay lại</span>
        </button>
      </div>
    </div>
  );
};

export default StorePreviewBanner;
