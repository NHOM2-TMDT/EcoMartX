import React, { useState, useEffect } from 'react';
import { Link } from 'react-router-dom';
import {
  User as UserIcon,
  MapPin,
  Lock,
  Mail,
  Phone,
  ShieldCheck,
  Plus,
  Save,
  RefreshCw,
  Eye,
  EyeOff,
  Calendar,
  CheckCircle2,
  Star,
  Package,
  Edit2,
  X,
  Loader2,
  ArrowRight,
} from 'lucide-react';
import { useAuth } from '../../providers/AuthProvider';
import { useToast } from '../../context/ToastContext';
import { userApi } from '../../services/userApi';
import { addressApi } from '../../services/addressApi';
import { reviewApi } from '../../services/reviewApi';
import AddressCard from '../../components/address/AddressCard';
import AddressModal from '../../components/address/AddressModal';
import { Address, Review, CustomAxiosError } from '../../types';

export const ProfilePage: React.FC = () => {
  const { user, updateUser } = useAuth();
  const { showToast } = useToast();

  const isCustomer = user?.role === 'CUSTOMER';
  const [activeTab, setActiveTab] = useState<'info' | 'address' | 'password' | 'reviews'>('info');

  const [profileForm, setProfileForm] = useState({
    fullName: user?.fullName || '',
    phoneNumber: user?.phoneNumber || '',
  });
  const [isSavingProfile, setIsSavingProfile] = useState<boolean>(false);

  const [addresses, setAddresses] = useState<Address[]>([]);
  const [isLoadingAddresses, setIsLoadingAddresses] = useState<boolean>(false);
  const [isAddressModalOpen, setIsAddressModalOpen] = useState<boolean>(false);
  const [addressToEdit, setAddressToEdit] = useState<Address | null>(null);

  const [passwordForm, setPasswordForm] = useState({
    currentPassword: '',
    newPassword: '',
    confirmPassword: '',
  });
  const [passwordErrors, setPasswordErrors] = useState<{
    currentPassword?: string;
    newPassword?: string;
    confirmPassword?: string;
  }>({});
  const [showCurrentPassword, setShowCurrentPassword] = useState<boolean>(false);
  const [showNewPassword, setShowNewPassword] = useState<boolean>(false);
  const [showConfirmPassword, setShowConfirmPassword] = useState<boolean>(false);
  const [isChangingPassword, setIsChangingPassword] = useState<boolean>(false);

  const [myReviews, setMyReviews] = useState<Review[]>([]);
  const [isLoadingReviews, setIsLoadingReviews] = useState<boolean>(false);
  const [reviewPage, setReviewPage] = useState<number>(1);
  const [reviewTotalPages, setReviewTotalPages] = useState<number>(1);
  const [reviewToEdit, setReviewToEdit] = useState<Review | null>(null);

  const fetchMyReviews = (page: number = 1) => {
    setIsLoadingReviews(true);
    reviewApi
      .getMyReviews({ page, pageSize: 6 })
      .then((res) => {
        if (res.data) {
          setMyReviews(res.data.items || res.data.content || []);
          setReviewTotalPages(
            res.data.pagination?.totalPages ?? res.data.totalPages ?? 1
          );
        }
      })
      .catch(() => {
        showToast('Không thể tải danh sách đánh giá.', 'error');
      })
      .finally(() => {
        setIsLoadingReviews(false);
      });
  };

  useEffect(() => {
    if (activeTab === 'reviews') {
      fetchMyReviews(reviewPage);
    }
  }, [activeTab, reviewPage]);

  useEffect(() => {
    if (user) {
      setProfileForm({
        fullName: user.fullName || '',
        phoneNumber: user.phoneNumber || '',
      });
    }
  }, [user]);

  useEffect(() => {
    if (activeTab !== 'address') {
      return;
    }

    const controller = new AbortController();
    setIsLoadingAddresses(true);

    addressApi
      .getAddresses(controller.signal)
      .then((response) => {
        setAddresses(response.data);
      })
      .catch((error: unknown) => {
        const customError = error as CustomAxiosError;
        if (customError.name === 'CanceledError') {
          return;
        }
        showToast('Không thể tải danh sách địa chỉ.', 'error');
      })
      .finally(() => {
        if (!controller.signal.aborted) {
          setIsLoadingAddresses(false);
        }
      });

    return () => {
      controller.abort();
    };
  }, [activeTab, showToast]);

  const handleSaveProfile = async (e: React.FormEvent<HTMLFormElement>): Promise<void> => {
    e.preventDefault();

    if (!profileForm.fullName.trim()) {
      showToast('Họ và tên không được để trống', 'warning');
      return;
    }

    const phoneRegex = /^(03|05|07|08|09)\d{8}$/;
    if (profileForm.phoneNumber && !phoneRegex.test(profileForm.phoneNumber.trim())) {
      showToast('Số điện thoại không đúng định dạng', 'warning');
      return;
    }

    setIsSavingProfile(true);

    try {
      const response = await userApi.updateProfile({
        fullName: profileForm.fullName.trim(),
        phoneNumber: profileForm.phoneNumber.trim() || undefined,
      });

      updateUser(response.data);
      showToast('Cập nhật thông tin cá nhân thành công!', 'success');
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(
        customError.response?.data?.message || 'Cập nhật thông tin thất bại.',
        'error'
      );
    } finally {
      setIsSavingProfile(false);
    }
  };

  const handleAddressSaved = (savedAddress: Address): void => {
    setAddresses((prevAddresses) => {
      let updatedList = [...prevAddresses];
      const existsIndex = updatedList.findIndex((item) => item.id === savedAddress.id);

      if (existsIndex >= 0) {
        updatedList[existsIndex] = savedAddress;
      } else {
        updatedList.unshift(savedAddress);
      }

      if (savedAddress.isDefault) {
        updatedList = updatedList.map((item) => ({
          ...item,
          isDefault: item.id === savedAddress.id,
        }));
      }

      return updatedList;
    });
  };

  const handleDeleteAddress = async (addressId: number): Promise<void> => {
    try {
      await addressApi.deleteAddress(addressId);
      setAddresses((prev) => prev.filter((item) => item.id !== addressId));
      showToast('Đã xóa địa chỉ nhận hàng.', 'success');
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Xóa địa chỉ thất bại.', 'error');
    }
  };

  const handleSetDefaultAddress = async (address: Address): Promise<void> => {
    setAddresses((prev) =>
      prev.map((item) => ({
        ...item,
        isDefault: item.id === address.id,
      }))
    );

    try {
      await addressApi.updateAddress(address.id, {
        recipientName: address.recipientName,
        recipientPhone: address.recipientPhone,
        province: address.province,
        district: address.district,
        ward: address.ward,
        addressDetail: address.addressDetail,
        isDefault: true,
      });
      showToast(`Đã đặt địa chỉ "${address.recipientName}" làm mặc định.`, 'success');
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(customError.response?.data?.message || 'Không thể đặt mặc định.', 'error');
      addressApi.getAddresses().then((res) => setAddresses(res.data));
    }
  };

  const handleChangePassword = async (e: React.FormEvent<HTMLFormElement>): Promise<void> => {
    e.preventDefault();

    const errors: { currentPassword?: string; newPassword?: string; confirmPassword?: string } = {};

    if (!passwordForm.currentPassword) {
      errors.currentPassword = 'Vui lòng nhập mật khẩu hiện tại';
    }

    if (!passwordForm.newPassword) {
      errors.newPassword = 'Vui lòng nhập mật khẩu mới';
    } else if (passwordForm.newPassword.length < 6) {
      errors.newPassword = 'Mật khẩu mới phải có ít nhất 6 ký tự';
    }

    if (!passwordForm.confirmPassword) {
      errors.confirmPassword = 'Vui lòng xác nhận mật khẩu mới';
    } else if (passwordForm.newPassword !== passwordForm.confirmPassword) {
      errors.confirmPassword = 'Mật khẩu xác nhận không khớp';
    }

    setPasswordErrors(errors);
    if (Object.keys(errors).length > 0) {
      return;
    }

    setIsChangingPassword(true);

    try {
      await userApi.changePassword({
        currentPassword: passwordForm.currentPassword,
        newPassword: passwordForm.newPassword,
        confirmPassword: passwordForm.confirmPassword,
      });

      showToast('Đổi mật khẩu thành công!', 'success');
      setPasswordForm({
        currentPassword: '',
        newPassword: '',
        confirmPassword: '',
      });
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(
        customError.response?.data?.message || 'Mật khẩu hiện tại không chính xác.',
        'error'
      );
    } finally {
      setIsChangingPassword(false);
    }
  };

  return (
    <div className="max-w-4xl mx-auto py-5 px-4 sm:px-6 lg:px-8 space-y-4">
      {/* Tiêu đề & Giới thiệu */}
      <div className="bg-white rounded-2xl p-4 sm:p-5 border border-gray-100 shadow-sm">
        <div className="flex items-start gap-3">
          <div className="w-12 h-12 rounded-xl bg-emerald-50 text-emerald-600 flex items-center justify-center font-black text-lg shadow-inner flex-shrink-0">
            {user?.fullName?.charAt(0)?.toUpperCase() || 'U'}
          </div>
          <div className="min-w-0 flex-1 pt-0.5">
            <div className="flex items-center gap-2 flex-wrap">
              <h1 className="text-base font-black text-slate-900 tracking-tight leading-tight truncate">
                {user?.fullName || 'Tài Khoản Khách Hàng'}
              </h1>
              <span className="inline-flex items-center gap-1 text-[10px] font-bold text-emerald-700 bg-emerald-50 px-1.5 py-0.5 rounded whitespace-nowrap flex-shrink-0">
                <ShieldCheck className="w-3 h-3" />
                Đã xác thực
              </span>
            </div>
            <p className="text-xs text-slate-500 truncate mt-0.5">{user?.email}</p>
          </div>
        </div>

        <div className="flex flex-wrap items-center gap-2 mt-3.5">
          {isCustomer && (
            <Link
              to="/orders"
              className="inline-flex items-center gap-1.5 px-3 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold rounded-lg shadow-sm hover:shadow-md transition-all"
            >
              <Package className="w-3.5 h-3.5" />
              <span>Lịch Sử Đơn Hàng</span>
              <ArrowRight className="w-3 h-3" />
            </Link>
          )}

          <div className="flex items-center gap-1.5 text-[11px] text-slate-500 bg-slate-50 px-2.5 py-2 rounded-lg border border-gray-100">
            <Calendar className="w-3.5 h-3.5 text-emerald-600 flex-shrink-0" />
            <span>Tham gia EcoMart từ 2026</span>
          </div>
        </div>
      </div>

      {/* Navigation Tabs - dạng pill segmented control, gọn nhỏ */}
      <div className="flex items-center gap-1 bg-slate-100 p-1 rounded-xl overflow-x-auto">
        <button
          type="button"
          onClick={() => setActiveTab('info')}
          className={`flex items-center justify-center gap-1 px-2.5 sm:px-4 py-2 text-[11px] sm:text-xs font-bold rounded-lg transition-all duration-200 flex-1 sm:flex-none whitespace-nowrap ${
            activeTab === 'info'
              ? 'bg-white text-emerald-600 shadow-sm'
              : 'text-slate-500 hover:text-slate-700'
          }`}
        >
          <UserIcon className="w-3.5 h-3.5 flex-shrink-0" />
          <span>Thông Tin</span>
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('address')}
          className={`flex items-center justify-center gap-1 px-2.5 sm:px-4 py-2 text-[11px] sm:text-xs font-bold rounded-lg transition-all duration-200 flex-1 sm:flex-none whitespace-nowrap ${
            activeTab === 'address'
              ? 'bg-white text-emerald-600 shadow-sm'
              : 'text-slate-500 hover:text-slate-700'
          }`}
        >
          <MapPin className="w-3.5 h-3.5 flex-shrink-0" />
          <span>Địa Chỉ</span>
          {addresses.length > 0 && (
            <span className="px-1 py-0.5 text-[9px] bg-emerald-100 text-emerald-800 rounded-full font-extrabold leading-none">
              {addresses.length}
            </span>
          )}
        </button>

        <button
          type="button"
          onClick={() => setActiveTab('password')}
          className={`flex items-center justify-center gap-1 px-2.5 sm:px-4 py-2 text-[11px] sm:text-xs font-bold rounded-lg transition-all duration-200 flex-1 sm:flex-none whitespace-nowrap ${
            activeTab === 'password'
              ? 'bg-white text-emerald-600 shadow-sm'
              : 'text-slate-500 hover:text-slate-700'
          }`}
        >
          <Lock className="w-3.5 h-3.5 flex-shrink-0" />
          <span>Mật Khẩu</span>
        </button>

        {isCustomer && (
          <button
            type="button"
            onClick={() => setActiveTab('reviews')}
            className={`flex items-center justify-center gap-1 px-2.5 sm:px-4 py-2 text-[11px] sm:text-xs font-bold rounded-lg transition-all duration-200 flex-1 sm:flex-none whitespace-nowrap ${
              activeTab === 'reviews'
                ? 'bg-white text-emerald-600 shadow-sm'
                : 'text-slate-500 hover:text-slate-700'
            }`}
          >
            <Star className="w-3.5 h-3.5 flex-shrink-0" />
            <span>Đánh Giá</span>
            {myReviews.length > 0 && (
              <span className="px-1 py-0.5 text-[9px] bg-amber-100 text-amber-800 rounded-full font-extrabold leading-none">
                {myReviews.length}
              </span>
            )}
          </button>
        )}
      </div>

      {/* Nội dung Tab */}
      <div className="bg-white rounded-2xl p-4 sm:p-6 border border-gray-100 shadow-sm">
        {activeTab === 'info' && (
          <form onSubmit={handleSaveProfile} className="max-w-md mx-auto space-y-3.5">
            <div className="space-y-1">
              <label className="text-[11px] font-bold text-slate-700">Email (Không thể thay đổi)</label>
              <div className="relative">
                <Mail className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="email"
                  value={user?.email || ''}
                  disabled
                  className="w-full pl-8 pr-3 py-2 bg-slate-100 border border-gray-200 rounded-lg text-xs text-slate-500 cursor-not-allowed"
                />
              </div>
            </div>

            <div className="space-y-1">
              <label className="text-[11px] font-bold text-slate-700">Họ và Tên</label>
              <div className="relative">
                <UserIcon className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="text"
                  required
                  placeholder="Nhập họ và tên"
                  value={profileForm.fullName}
                  onChange={(e) => setProfileForm((prev) => ({ ...prev, fullName: e.target.value }))}
                  disabled={isSavingProfile}
                  className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-gray-200 rounded-lg text-xs focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
                />
              </div>
            </div>

            <div className="space-y-1">
              <label className="text-[11px] font-bold text-slate-700">Số Điện Thoại</label>
              <div className="relative">
                <Phone className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type="tel"
                  placeholder="0912345678"
                  value={profileForm.phoneNumber}
                  onChange={(e) => setProfileForm((prev) => ({ ...prev, phoneNumber: e.target.value }))}
                  disabled={isSavingProfile}
                  className="w-full pl-8 pr-3 py-2 bg-slate-50 border border-gray-200 rounded-lg text-xs focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
                />
              </div>
            </div>

            <button
              type="submit"
              disabled={isSavingProfile}
              className="px-4 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-lg text-xs shadow-md hover:shadow-lg transition-all duration-200 disabled:opacity-50 flex items-center gap-1.5"
            >
              {isSavingProfile ? (
                <>
                  <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                  <span>Đang lưu...</span>
                </>
              ) : (
                <>
                  <Save className="w-3.5 h-3.5" />
                  <span>Lưu Thay Đổi</span>
                </>
              )}
            </button>
          </form>
        )}

        {activeTab === 'address' && (
          <div className="space-y-5">
            <div className="flex items-center justify-between gap-2">
              <div>
                <h2 className="text-sm font-bold text-slate-900">Danh Sách Địa Chỉ Nhận Hàng</h2>
                <p className="text-[11px] text-slate-500">Quản lý các địa chỉ giao hàng của bạn khi đặt mua tại EcoMart</p>
              </div>

              <button
                type="button"
                onClick={() => {
                  setAddressToEdit(null);
                  setIsAddressModalOpen(true);
                }}
                className="px-3 py-2 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold rounded-lg shadow-sm hover:shadow transition-all flex items-center gap-1 flex-shrink-0"
              >
                <Plus className="w-3.5 h-3.5" />
                <span className="hidden sm:inline">Thêm Địa Chỉ Mới</span>
              </button>
            </div>

            {isLoadingAddresses ? (
              <div className="py-10 flex flex-col items-center justify-center gap-2 text-slate-400">
                <RefreshCw className="w-5 h-5 animate-spin text-emerald-600" />
                <span className="text-[11px] font-medium">Đang tải danh sách địa chỉ...</span>
              </div>
            ) : addresses.length === 0 ? (
              <div className="py-10 text-center bg-slate-50 border border-dashed border-gray-200 rounded-xl p-5 space-y-2.5">
                <MapPin className="w-8 h-8 text-slate-300 mx-auto" />
                <p className="text-xs font-semibold text-slate-600">Bạn chưa có địa chỉ nhận hàng nào</p>
                <button
                  type="button"
                  onClick={() => {
                    setAddressToEdit(null);
                    setIsAddressModalOpen(true);
                  }}
                  className="text-[11px] font-bold text-emerald-600 hover:underline"
                >
                  + Thêm địa chỉ đầu tiên
                </button>
              </div>
            ) : (
              <div className="grid grid-cols-1 md:grid-cols-2 gap-3">
                {addresses.map((address) => (
                  <AddressCard
                    key={address.id}
                    address={address}
                    onEdit={(item) => {
                      setAddressToEdit(item);
                      setIsAddressModalOpen(true);
                    }}
                    onDelete={handleDeleteAddress}
                    onSetDefault={handleSetDefaultAddress}
                  />
                ))}
              </div>
            )}
          </div>
        )}

        {activeTab === 'password' && (
          <form onSubmit={handleChangePassword} className="max-w-md mx-auto space-y-3.5">
            <div className="space-y-1">
              <label className="text-[11px] font-bold text-slate-700">Mật khẩu hiện tại</label>
              <div className="relative">
                <Lock className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type={showCurrentPassword ? 'text' : 'password'}
                  required
                  placeholder="••••••••"
                  value={passwordForm.currentPassword}
                  onChange={(e) => {
                    setPasswordForm((prev) => ({ ...prev, currentPassword: e.target.value }));
                    if (passwordErrors.currentPassword) {
                      setPasswordErrors((prev) => ({ ...prev, currentPassword: undefined }));
                    }
                  }}
                  disabled={isChangingPassword}
                  className="w-full pl-8 pr-9 py-2 bg-slate-50 border border-gray-200 rounded-lg text-xs focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
                />
                <button
                  type="button"
                  onClick={() => setShowCurrentPassword(!showCurrentPassword)}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 transition-colors"
                  aria-label={showCurrentPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                >
                  {showCurrentPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                </button>
              </div>
              {passwordErrors.currentPassword && (
                <p className="text-[10px] text-rose-500 font-medium pl-1">{passwordErrors.currentPassword}</p>
              )}
            </div>

            <div className="space-y-1">
              <label className="text-[11px] font-bold text-slate-700">Mật khẩu mới</label>
              <div className="relative">
                <Lock className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type={showNewPassword ? 'text' : 'password'}
                  required
                  placeholder="Tối thiểu 6 ký tự"
                  value={passwordForm.newPassword}
                  onChange={(e) => {
                    setPasswordForm((prev) => ({ ...prev, newPassword: e.target.value }));
                    if (passwordErrors.newPassword) {
                      setPasswordErrors((prev) => ({ ...prev, newPassword: undefined }));
                    }
                  }}
                  disabled={isChangingPassword}
                  className="w-full pl-8 pr-9 py-2 bg-slate-50 border border-gray-200 rounded-lg text-xs focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
                />
                <button
                  type="button"
                  onClick={() => setShowNewPassword(!showNewPassword)}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 transition-colors"
                  aria-label={showNewPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                >
                  {showNewPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                </button>
              </div>
              {passwordErrors.newPassword && (
                <p className="text-[10px] text-rose-500 font-medium pl-1">{passwordErrors.newPassword}</p>
              )}
            </div>

            <div className="space-y-1">
              <label className="text-[11px] font-bold text-slate-700">Xác nhận mật khẩu mới</label>
              <div className="relative">
                <Lock className="w-3.5 h-3.5 absolute left-3 top-1/2 -translate-y-1/2 text-slate-400" />
                <input
                  type={showConfirmPassword ? 'text' : 'password'}
                  required
                  placeholder="Nhập lại mật khẩu mới"
                  value={passwordForm.confirmPassword}
                  onChange={(e) => {
                    setPasswordForm((prev) => ({ ...prev, confirmPassword: e.target.value }));
                    if (passwordErrors.confirmPassword) {
                      setPasswordErrors((prev) => ({ ...prev, confirmPassword: undefined }));
                    }
                  }}
                  disabled={isChangingPassword}
                  className="w-full pl-8 pr-9 py-2 bg-slate-50 border border-gray-200 rounded-lg text-xs focus:outline-none focus:border-emerald-500 focus:bg-white focus:ring-2 focus:ring-emerald-500/20 transition-all"
                />
                <button
                  type="button"
                  onClick={() => setShowConfirmPassword(!showConfirmPassword)}
                  className="absolute right-2.5 top-1/2 -translate-y-1/2 text-slate-400 hover:text-slate-600 transition-colors"
                  aria-label={showConfirmPassword ? 'Ẩn mật khẩu' : 'Hiện mật khẩu'}
                >
                  {showConfirmPassword ? <EyeOff className="w-3.5 h-3.5" /> : <Eye className="w-3.5 h-3.5" />}
                </button>
              </div>
              {passwordErrors.confirmPassword && (
                <p className="text-[10px] text-rose-500 font-medium pl-1">{passwordErrors.confirmPassword}</p>
              )}
            </div>

            <button
              type="submit"
              disabled={isChangingPassword}
              className="px-4 py-2.5 bg-emerald-600 hover:bg-emerald-700 text-white font-bold rounded-lg text-xs shadow-md hover:shadow-lg transition-all duration-200 disabled:opacity-50 flex items-center gap-1.5"
            >
              {isChangingPassword ? (
                <>
                  <RefreshCw className="w-3.5 h-3.5 animate-spin" />
                  <span>Đang xử lý...</span>
                </>
              ) : (
                <>
                  <CheckCircle2 className="w-3.5 h-3.5" />
                  <span>Cập Nhật Mật Khẩu</span>
                </>
              )}
            </button>
          </form>
        )}

        {activeTab === 'reviews' && (
          <div className="space-y-5">
            <div className="flex items-center justify-between border-b pb-3 border-gray-100">
              <div>
                <h3 className="text-sm font-bold text-slate-900">
                  Lịch Sử Đánh Giá Sản Phẩm
                </h3>
                <p className="text-[11px] text-slate-500 mt-0.5">
                  Tất cả nhận xét và đánh giá bạn đã viết cho các sản phẩm đã mua
                </p>
              </div>
            </div>

            {isLoadingReviews ? (
              <div className="space-y-2.5 py-5">
                {[1, 2, 3].map((i) => (
                  <div key={i} className="h-20 bg-slate-50 animate-pulse rounded-xl" />
                ))}
              </div>
            ) : myReviews.length === 0 ? (
              <div className="text-center py-12 text-slate-400 space-y-2.5">
                <Star className="w-10 h-10 mx-auto text-slate-300 stroke-1" />
                <p className="text-xs font-bold text-slate-700">
                  Bạn chưa có đánh giá nào
                </p>
                <p className="text-[11px] max-w-sm mx-auto">
                  Sau khi nhận hàng thành công từ các đơn hàng, bạn có thể gửi đánh giá cho từng sản phẩm tại trang chi tiết đơn hàng.
                </p>
              </div>
            ) : (
              <div className="space-y-3">
                {myReviews.map((rev) => (
                  <div
                    key={rev.id}
                    className="p-3 border border-gray-100 rounded-xl bg-slate-50/50 hover:bg-slate-50 transition-colors flex flex-col sm:flex-row items-start sm:items-center justify-between gap-3"
                  >
                    <div className="flex items-center gap-3 min-w-0 flex-1">
                      {rev.productImageUrl ? (
                        <img
                          src={rev.productImageUrl}
                          alt={rev.productName}
                          className="w-12 h-12 rounded-lg object-cover bg-white flex-shrink-0"
                        />
                      ) : (
                        <div className="w-12 h-12 rounded-lg bg-slate-200 flex items-center justify-center flex-shrink-0">
                          <Package className="w-5 h-5 text-slate-400" />
                        </div>
                      )}
                      <div className="min-w-0 flex-1">
                        <Link
                          to={`/products/${rev.productId}`}
                          className="text-[11px] font-bold text-slate-900 hover:text-emerald-600 transition-colors line-clamp-1"
                        >
                          {rev.productName}
                        </Link>
                        <div className="flex items-center gap-1.5 mt-0.5">
                          <div className="flex items-center text-amber-400 text-[11px]">
                            {[1, 2, 3, 4, 5].map((s) => (
                              <span key={s}>{s <= rev.rating ? '★' : '☆'}</span>
                            ))}
                          </div>
                          <span className="text-[10px] text-slate-400">
                            {new Intl.DateTimeFormat('vi-VN', {
                              day: '2-digit',
                              month: '2-digit',
                              year: 'numeric',
                            }).format(new Date(rev.createdAt))}
                          </span>
                        </div>
                        {rev.comment && (
                          <p className="text-[11px] text-slate-600 mt-0.5 line-clamp-2">
                            "{rev.comment}"
                          </p>
                        )}
                      </div>
                    </div>

                    <button
                      type="button"
                      onClick={() => setReviewToEdit(rev)}
                      className="px-2.5 py-1.5 bg-white border border-gray-200 hover:border-emerald-500 hover:text-emerald-600 text-slate-600 text-[11px] font-bold rounded-lg transition-all shadow-xs flex items-center gap-1 flex-shrink-0"
                    >
                      <Edit2 className="w-3 h-3" />
                      Chỉnh sửa
                    </button>
                  </div>
                ))}

                {reviewTotalPages > 1 && (
                  <div className="flex items-center justify-center gap-1.5 pt-3">
                    {Array.from({ length: reviewTotalPages }, (_, i) => i + 1).map((p) => (
                      <button
                        key={p}
                        type="button"
                        onClick={() => setReviewPage(p)}
                        className={`w-7 h-7 rounded-lg text-[11px] font-bold transition-all ${
                          reviewPage === p
                            ? 'bg-emerald-600 text-white shadow-sm'
                            : 'bg-white border border-gray-200 text-slate-600 hover:bg-slate-50'
                        }`}
                      >
                        {p}
                      </button>
                    ))}
                  </div>
                )}
              </div>
            )}
          </div>
        )}
      </div>

      <AddressModal
        isOpen={isAddressModalOpen}
        addressToEdit={addressToEdit}
        onClose={() => setIsAddressModalOpen(false)}
        onSuccess={handleAddressSaved}
      />

      {reviewToEdit && (
        <EditReviewModal
          review={reviewToEdit}
          onSuccess={() => {
            setReviewToEdit(null);
            fetchMyReviews(reviewPage);
          }}
          onClose={() => setReviewToEdit(null)}
        />
      )}
    </div>
  );
};

interface EditReviewModalProps {
  review: Review;
  onSuccess: () => void;
  onClose: () => void;
}

const EditReviewModal: React.FC<EditReviewModalProps> = ({ review, onSuccess, onClose }) => {
  const { showToast } = useToast();
  const [rating, setRating] = useState<number>(review.rating);
  const [hoverRating, setHoverRating] = useState<number>(0);
  const [comment, setComment] = useState<string>(review.comment || '');
  const [isSubmitting, setIsSubmitting] = useState<boolean>(false);

  const handleSubmit = async (e: React.FormEvent): Promise<void> => {
    e.preventDefault();
    setIsSubmitting(true);
    try {
      await reviewApi.updateReview(review.id, {
        rating,
        comment: comment.trim() || undefined,
      });
      showToast('Cập nhật đánh giá thành công!', 'success');
      onSuccess();
    } catch (error: unknown) {
      const customError = error as CustomAxiosError;
      showToast(
        customError.response?.data?.message || 'Không thể cập nhật đánh giá.',
        'error'
      );
    } finally {
      setIsSubmitting(false);
    }
  };

  return (
    <div className="fixed inset-0 bg-black/40 backdrop-blur-sm flex items-center justify-center z-50 p-4">
      <div className="bg-white rounded-2xl shadow-2xl w-full max-w-sm p-5 space-y-4 animate-in fade-in zoom-in-95">
        <div className="flex items-center justify-between border-b pb-2.5 border-gray-100">
          <h2 className="text-sm font-bold text-slate-900">Chỉnh Sửa Đánh Giá</h2>
          <button
            type="button"
            onClick={onClose}
            className="p-1 hover:bg-slate-100 rounded-lg text-slate-400"
          >
            <X className="w-4 h-4" />
          </button>
        </div>

        <p className="text-[11px] font-bold text-slate-800 line-clamp-1">
          {review.productName}
        </p>

        <form onSubmit={handleSubmit} className="space-y-3.5">
          <div className="text-center space-y-1">
            <div className="flex items-center justify-center gap-1">
              {[1, 2, 3, 4, 5].map((star) => {
                const active = (hoverRating || rating) >= star;
                return (
                  <button
                    key={star}
                    type="button"
                    onMouseEnter={() => setHoverRating(star)}
                    onMouseLeave={() => setHoverRating(0)}
                    onClick={() => setRating(star)}
                    className="p-0.5 transition-transform hover:scale-125 focus:outline-none"
                  >
                    <Star
                      className={`w-6 h-6 ${
                        active
                          ? 'text-amber-400 fill-amber-400'
                          : 'text-slate-300'
                      }`}
                    />
                  </button>
                );
              })}
            </div>
          </div>

          <div>
            <label className="block text-[11px] font-bold text-slate-700 mb-1">
              Nội dung nhận xét
            </label>
            <textarea
              rows={4}
              value={comment}
              onChange={(e) => setComment(e.target.value)}
              placeholder="Cập nhật cảm nhận của bạn về sản phẩm..."
              className="w-full p-2.5 bg-slate-50 border border-slate-200 rounded-lg text-[11px] focus:outline-none focus:ring-2 focus:ring-emerald-500 resize-none"
              maxLength={1000}
            />
          </div>

          <div className="flex gap-2 justify-end pt-1">
            <button
              type="button"
              onClick={onClose}
              className="px-3 py-1.5 bg-slate-100 hover:bg-slate-200 text-slate-700 text-[11px] font-bold rounded-lg transition-colors"
            >
              Hủy
            </button>
            <button
              type="submit"
              disabled={isSubmitting}
              className="px-4 py-1.5 bg-emerald-600 hover:bg-emerald-700 text-white text-[11px] font-bold rounded-lg shadow-md shadow-emerald-600/20 flex items-center gap-1 transition-colors disabled:opacity-50"
            >
              {isSubmitting && <Loader2 className="w-3 h-3 animate-spin" />}
              Lưu Thay Đổi
            </button>
          </div>
        </form>
      </div>
    </div>
  );
};

export default ProfilePage;