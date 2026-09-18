import React from 'react';
import { ToastItem } from '../../types';
import { CheckCircle2, AlertCircle, AlertTriangle, X } from 'lucide-react';

interface ToastContainerProps {
  toasts: ToastItem[];
  onRemove: (id: string) => void;
}

const ToastContainer: React.FC<ToastContainerProps> = ({ toasts, onRemove }) => {
  if (toasts.length === 0) {
    return null;
  }

  return (
    <div
      className="fixed top-3 right-3 z-[9999] flex flex-col items-end gap-2 pointer-events-none"
      aria-live="polite"
    >
      {toasts.map((toast) => {
        const isSuccess = toast.type === 'success';
        const isError = toast.type === 'error';
        const isWarning = toast.type === 'warning';

        return (
          <div
            key={toast.id}
            className={`pointer-events-auto flex items-center gap-2 py-2 pl-2.5 pr-1.5 rounded-lg shadow-md text-white text-xs font-medium max-w-[75vw] sm:max-w-[280px] animate-slide-in ${
              isSuccess ? 'bg-emerald-600' : ''
            } ${isError ? 'bg-rose-600' : ''} ${
              isWarning ? 'bg-amber-500' : ''
            }`}
            role="alert"
          >
            {isSuccess && <CheckCircle2 className="w-3.5 h-3.5 flex-shrink-0" />}
            {isError && <AlertCircle className="w-3.5 h-3.5 flex-shrink-0" />}
            {isWarning && <AlertTriangle className="w-3.5 h-3.5 flex-shrink-0" />}

            <span className="truncate">{toast.message}</span>

            <button
              type="button"
              onClick={() => onRemove(toast.id)}
              className="p-0.5 rounded hover:bg-white/20 transition-colors flex-shrink-0"
              aria-label="Đóng thông báo"
            >
              <X className="w-3 h-3" />
            </button>
          </div>
        );
      })}
    </div>
  );
};

export default ToastContainer;