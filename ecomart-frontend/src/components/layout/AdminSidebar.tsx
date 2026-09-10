import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  FolderTree,
  Award,
  Package,
  ShieldCheck,
  Receipt,
  Users,
  Sparkles,
  Star,
  FileText,
  Settings,
  Warehouse,
  MessageSquare,
} from 'lucide-react';
import { useAuth } from '../../providers/AuthProvider';

export const AdminSidebar: React.FC = () => {
  const { user } = useAuth();
  const isAdmin = user?.role === 'ADMIN';
  const isManager = user?.role === 'MANAGER';

  const navItems = [
    ...(isManager
      ? [
          { path: '/manager', label: 'Dashboard', icon: LayoutDashboard, end: true },
          { path: '/manager/categories', label: 'Quản lý Danh mục', icon: FolderTree },
          { path: '/manager/brands', label: 'Quản lý Thương hiệu', icon: Award },
          { path: '/manager/products', label: 'Quản lý Sản phẩm', icon: Package },
          { path: '/manager/inventory', label: 'Quản lý Tồn kho', icon: Warehouse },
          { path: '/manager/certifications', label: 'Chứng nhận xanh', icon: ShieldCheck },
          { path: '/manager/orders', label: 'Quản lý Đơn hàng', icon: Receipt },
          { path: '/manager/reviews', label: 'Quản lý Đánh giá', icon: Star },
          { path: '/manager/contact', label: 'Liên hệ khách hàng', icon: MessageSquare },
          { path: '/manager/content', label: 'Nội Dung Trang', icon: FileText },
        ]
      : []),
    ...(isAdmin
      ? [
          { path: '/admin/users', label: 'Quản lý Người dùng', icon: Users },
          { path: '/admin/settings', label: 'Cài Đặt cửa hàng', icon: Settings },
        ]
      : []),
  ];

  return (
    <aside className="w-64 bg-emerald-950 text-emerald-100 h-full overflow-y-auto p-4 pb-8 flex flex-col gap-2 border-r border-emerald-900/80 flex-shrink-0 select-none">
      <div className="flex items-center gap-2 px-3 py-2.5 text-xs font-black text-emerald-400 uppercase tracking-wider border-b border-emerald-900/60 pb-3 sticky top-0 bg-emerald-950 z-10">
        <Sparkles className="w-4 h-4 text-emerald-400" />
        <span>{isAdmin ? 'EcoMart Admin Portal' : 'EcoMart Manager Portal'}</span>
      </div>

      <nav className="flex flex-col gap-1.5 mt-2">
        {navItems.map((item) => {
          const Icon = item.icon;
          return (
            <NavLink
              key={item.path}
              to={item.path}
              end={item.end}
              className={({ isActive }) =>
                `flex items-center gap-3 px-3.5 py-2.5 rounded-xl text-sm font-semibold transition-all ${
                  isActive
                    ? 'bg-white text-emerald-950 shadow-md font-extrabold border border-white'
                    : 'text-emerald-200/80 hover:text-white hover:bg-emerald-900/60 font-medium'
                }`
              }
            >
              <Icon className="w-4 h-4 flex-shrink-0" />
              <span>{item.label}</span>
            </NavLink>
          );
        })}
      </nav>
    </aside>
  );
};

export default AdminSidebar;
