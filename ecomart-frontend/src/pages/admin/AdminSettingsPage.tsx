import React, { useEffect, useState } from 'react';
import { Settings, Store, Phone, Mail, MapPin, Save } from 'lucide-react';
import { storeSettingApi } from '../../services/storeSettingApi';
import { useToast } from '../../context/ToastContext';
import { UpdateStoreSettingPayload } from '../../types';

export const AdminSettingsPage: React.FC = () => {
  const { showToast } = useToast();
  const [settingsForm, setSettingsForm] = useState<UpdateStoreSettingPayload>({
    storePhone: '',
    storeEmail: '',
    storeAddress: '',
    mapEmbedUrl: '',
  });
  const [loadingSettings, setLoadingSettings] = useState<boolean>(true);
  const [savingSettings, setSavingSettings] = useState<boolean>(false);

  useEffect(() => {
    let isMounted = true;
    const controller = new AbortController();

    const fetchStoreSettings = async (): Promise<void> => {
      setLoadingSettings(true);
      try {
        const response = await storeSettingApi.getSettings(controller.signal);
        if (isMounted && response.data) {
          setSettingsForm({
            storePhone: response.data.storePhone || '',
            storeEmail: response.data.storeEmail || '',
            storeAddress: response.data.storeAddress || '',
            mapEmbedUrl: response.data.mapEmbedUrl || '',
          });
        }
      } catch (err: unknown) {
        if ((err as Error).name !== 'CanceledError') {
          showToast('Không thể tải cấu hình cửa hàng.', 'error');
        }
      } finally {
        if (isMounted) {
          setLoadingSettings(false);
        }
      }
    };

    fetchStoreSettings();

    return () => {
      isMounted = false;
      controller.abort();
    };
  }, [showToast]);

  const handleSaveSettings = async (e: React.FormEvent<HTMLFormElement>): Promise<void> => {
    e.preventDefault();
    setSavingSettings(true);

    try {
      const response = await storeSettingApi.updateSettings({
        storePhone: settingsForm.storePhone?.trim(),
        storeEmail: settingsForm.storeEmail?.trim(),
        storeAddress: settingsForm.storeAddress?.trim(),
        mapEmbedUrl: settingsForm.mapEmbedUrl?.trim(),
      });

      if (response.success) {
        showToast(response.message || 'Cập nhật cấu hình cửa hàng thành công!', 'success');
      } else {
        showToast(response.message || 'Không thể cập nhật cấu hình.', 'error');
      }
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message;
      showToast(msg || 'Có lỗi xảy ra khi lưu cấu hình.', 'error');
    } finally {
      setSavingSettings(false);
    }
  };

  return (
    <div className="space-y-8 pb-12">
      <div>
        <h1 className="text-2xl sm:text-3xl font-black text-slate-900 tracking-tight flex items-center gap-2.5">
          <div className="p-2.5 bg-emerald-500/10 text-emerald-600 rounded-2xl">
            <Settings className="w-6 h-6" />
          </div>
          Cấu Hình Cửa Hàng
        </h1>
        <p className="text-sm text-slate-500 mt-1">
          Chỉ Admin được cập nhật điện thoại, email, địa chỉ và Google Maps hiển thị công khai.
        </p>
      </div>

      <div className="bg-white rounded-3xl p-6 sm:p-8 border border-gray-100 shadow-sm max-w-4xl space-y-6">
        <div className="border-b border-gray-100 pb-4">
          <h2 className="text-lg font-bold text-slate-900 flex items-center gap-2">
            <Store className="w-5 h-5 text-emerald-600" />
            Thông Tin Công Khai
          </h2>
          <p className="text-xs text-slate-500 mt-0.5">
            Hiển thị ở chân trang và trang Liên hệ. Manager không có quyền sửa các trường này.
          </p>
        </div>

        {loadingSettings ? (
          <div className="space-y-4 animate-pulse">
            <div className="h-12 bg-slate-100 rounded-2xl" />
            <div className="h-12 bg-slate-100 rounded-2xl" />
            <div className="h-12 bg-slate-100 rounded-2xl" />
          </div>
        ) : (
          <form onSubmit={handleSaveSettings} className="space-y-5">
            <div className="grid grid-cols-1 sm:grid-cols-2 gap-5">
              <div>
                <label htmlFor="setting-phone" className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                  Số điện thoại hotline
                </label>
                <div className="relative">
                  <Phone className="w-4 h-4 text-slate-400 absolute left-4 top-1/2 -translate-y-1/2" />
                  <input
                    id="setting-phone"
                    type="text"
                    value={settingsForm.storePhone || ''}
                    onChange={(e) =>
                      setSettingsForm((prev) => ({ ...prev, storePhone: e.target.value }))
                    }
                    placeholder="0987 654 321"
                    className="w-full pl-11 pr-4 py-3 rounded-2xl border border-gray-200 text-sm font-medium outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
                  />
                </div>
              </div>

              <div>
                <label htmlFor="setting-email" className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                  Email hỗ trợ cửa hàng
                </label>
                <div className="relative">
                  <Mail className="w-4 h-4 text-slate-400 absolute left-4 top-1/2 -translate-y-1/2" />
                  <input
                    id="setting-email"
                    type="email"
                    value={settingsForm.storeEmail || ''}
                    onChange={(e) =>
                      setSettingsForm((prev) => ({ ...prev, storeEmail: e.target.value }))
                    }
                    placeholder="support@ecomart.vn"
                    className="w-full pl-11 pr-4 py-3 rounded-2xl border border-gray-200 text-sm font-medium outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
                  />
                </div>
              </div>
            </div>

            <div>
              <label htmlFor="setting-address" className="block text-xs font-bold text-slate-700 uppercase tracking-wider mb-1.5">
                Địa chỉ văn phòng / Cửa hàng chính
              </label>
              <div className="relative">
                <MapPin className="w-4 h-4 text-slate-400 absolute left-4 top-1/2 -translate-y-1/2" />
                <input
                  id="setting-address"
                  type="text"
                  value={settingsForm.storeAddress || ''}
                  onChange={(e) =>
                    setSettingsForm((prev) => ({ ...prev, storeAddress: e.target.value }))
                  }
                  placeholder="123 Đường Sinh Thái, Phường Bến Nghé, Quận 1, TP. Hồ Chí Minh"
                  className="w-full pl-11 pr-4 py-3 rounded-2xl border border-gray-200 text-sm font-medium outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
                />
              </div>
            </div>

            <div>
              <div className="flex justify-between items-center mb-1.5">
                <label htmlFor="setting-map" className="text-xs font-bold text-slate-700 uppercase tracking-wider">
                  Đường dẫn nhúng Google Maps (iframe src)
                </label>
              </div>
              <input
                id="setting-map"
                type="text"
                value={settingsForm.mapEmbedUrl || ''}
                onChange={(e) =>
                  setSettingsForm((prev) => ({ ...prev, mapEmbedUrl: e.target.value }))
                }
                placeholder="https://www.google.com/maps/embed?pb=..."
                className="w-full px-4 py-3 rounded-2xl border border-gray-200 font-mono text-xs text-slate-800 outline-none focus:border-emerald-500 focus:ring-2 focus:ring-emerald-500/20"
              />
            </div>

            {settingsForm.mapEmbedUrl && (
              <div className="space-y-2 pt-2">
                <div className="text-xs font-bold text-slate-700 uppercase tracking-wider">
                  Xem Trước Bản Đồ Nhúng
                </div>
                <div className="overflow-hidden rounded-2xl border border-gray-200 shadow-inner">
                  <iframe
                    src={settingsForm.mapEmbedUrl}
                    title="Xem trước bản đồ"
                    className="w-full h-[220px] border-0"
                    loading="lazy"
                  />
                </div>
              </div>
            )}

            <div className="pt-4 border-t border-gray-100 flex justify-end">
              <button
                type="submit"
                disabled={savingSettings}
                className="inline-flex items-center gap-2 px-8 py-3 rounded-2xl bg-emerald-600 hover:bg-emerald-500 text-white font-bold text-sm disabled:opacity-50"
              >
                {savingSettings ? (
                  <>
                    <div className="w-4 h-4 border-2 border-white/30 border-t-white rounded-full animate-spin" />
                    <span>Đang lưu...</span>
                  </>
                ) : (
                  <>
                    <Save className="w-4 h-4" />
                    <span>Lưu Cài Đặt</span>
                  </>
                )}
              </button>
            </div>
          </form>
        )}
      </div>
    </div>
  );
};

export default AdminSettingsPage;
