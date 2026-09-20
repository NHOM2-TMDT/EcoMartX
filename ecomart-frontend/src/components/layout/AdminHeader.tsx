import React from 'react';
import { Link, useNavigate } from 'react-router-dom';
import {
  Menu,
  X,
  Leaf,
  ExternalLink,
  ShieldCheck,
  Sparkles,
  LogOut,
  User as UserIcon,
} from 'lucide-react';
import { useAuth } from '../../providers/AuthProvider';

export interface AdminHeaderProps {
  onToggleSidebar?: () => void;
  isSidebarOpen?: boolean;
}

export const AdminHeader: React.FC<AdminHeaderProps> = ({
  onToggleSidebar,
  isSidebarOpen = false,
}) => {
  const { user, isAdmin, logout } = useAuth();
  const navigate = useNavigate();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  const portalHome = isAdmin ? '/admin/dashboard' : '/manager';
  const portalTitle = isAdmin ? 'Admin Portal' : 'Manager Portal';

  return (
    <header className="sticky top-0 z-30 h-16 bg-white border-b border-gray-200 px-3 sm:px-6 flex items-center justify-between shadow-2xs select-none">
      {/* Cụm bên trái: Nút Hamburger (mobile) + Logo & Badge Portal */}
      <div className="flex items-center gap-2 sm:gap-4">
        {/* Nút Hamburger menu - Chỉ hiển thị trên mobile/tablet (< lg) */}
        <button
          type="button"
          onClick={onToggleSidebar}
          className="lg:hidden p-2 -ml-1 text-slate-700 hover:text-emerald-700 hover:bg-emerald-50 active:scale-95 rounded-xl transition-all cursor-pointer focus:outline-none focus:ring-2 focus:ring-emerald-500/20"
          aria-label={isSidebarOpen ? 'Đóng menu quản trị' : 'Mở menu quản trị'}
          aria-expanded={isSidebarOpen}
        >
          {isSidebarOpen ? (
            <X className="w-5 h-5 text-slate-800" />
          ) : (
            <Menu className="w-5 h-5 text-slate-800" />
          )}
        </button>

        {/* Logo EcoMart & Portal Badge */}
        <Link to={portalHome} className="flex items-center gap-2 group">
          <div className="w-8 h-8 rounded-xl bg-gradient-to-br from-emerald-500 to-emerald-700 text-white flex items-center justify-center shadow-xs group-hover:scale-105 transition-transform flex-shrink-0">
            <Leaf className="w-4 h-4" />
          </div>
          <span className="text-base sm:text-lg font-black text-slate-900 tracking-tight">
            EcoMart
          </span>

          {/* Badge phân hệ Admin/Manager */}
          <span
            className={`inline-flex items-center gap-1 px-2 sm:px-2.5 py-0.5 rounded-full text-[10px] sm:text-xs font-black border transition-colors ${
              isAdmin
                ? 'bg-purple-50 text-purple-800 border-purple-200'
                : 'bg-emerald-50 text-emerald-800 border-emerald-200'
            }`}
          >
            {isAdmin ? (
              <ShieldCheck className="w-3 h-3 text-purple-600" />
            ) : (
              <Sparkles className="w-3 h-3 text-emerald-600" />
            )}
            <span className="hidden xs:inline">{portalTitle}</span>
            <span className="xs:hidden">{isAdmin ? 'Admin' : 'Manager'}</span>
          </span>
        </Link>
      </div>

      {/* Cụm bên phải: Link xem cửa hàng & User profile & Nút đăng xuất */}
      <div className="flex items-center gap-2 sm:gap-3">
        {/* Nút Xem Cửa Hàng (Storefront) */}
        <Link
          to="/"
          target="_blank"
          rel="noopener noreferrer"
          className="inline-flex items-center gap-1.5 px-2.5 sm:px-3 py-1.5 rounded-xl text-xs font-bold text-slate-700 hover:text-emerald-700 bg-slate-100/90 hover:bg-emerald-50 border border-slate-200/80 transition-all shadow-2xs"
          title="Mở giao diện khách hàng trong tab mới"
        >
          <ExternalLink className="w-3.5 h-3.5 text-slate-500 group-hover:text-emerald-600 flex-shrink-0" />
          <span className="hidden sm:inline">Xem Cửa Hàng</span>
        </Link>

        {/* Thông tin tài khoản người dùng */}
        <div className="flex items-center gap-2 pl-2 border-l border-gray-200">
          <div className="w-8 h-8 rounded-xl bg-slate-900 text-white font-bold text-xs flex items-center justify-center shadow-xs flex-shrink-0">
            {user?.fullName ? user.fullName.charAt(0).toUpperCase() : <UserIcon className="w-4 h-4" />}
          </div>

          <div className="hidden md:flex flex-col min-w-0 max-w-[130px]">
            <span className="text-xs font-bold text-slate-800 truncate">
              {user?.fullName || (isAdmin ? 'Admin' : 'Manager')}
            </span>
            <span className="text-[10px] font-semibold text-slate-500 truncate">
              {isAdmin ? 'Quản trị viên' : 'Quản lý vận hành'}
            </span>
          </div>

          {/* Nút đăng xuất nhanh */}
          <button
            type="button"
            onClick={handleLogout}
            className="p-1.5 sm:p-2 text-slate-400 hover:text-rose-600 hover:bg-rose-50 rounded-xl transition-all cursor-pointer"
            title="Đăng xuất khỏi hệ thống"
            aria-label="Đăng xuất"
          >
            <LogOut className="w-4 h-4" />
          </button>
        </div>
      </div>
    </header>
  );
};

export default AdminHeader;
