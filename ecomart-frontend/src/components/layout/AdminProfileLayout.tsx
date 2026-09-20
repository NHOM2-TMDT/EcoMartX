import React, { useState, useEffect } from 'react';
import { Outlet, useLocation } from 'react-router-dom';
import AdminHeader from './AdminHeader';
import AdminSidebar from './AdminSidebar';
import OpsBreadcrumb from './OpsBreadcrumb';

/**
 * Layout dành cho trang Hồ Sơ của Manager/Admin.
 * Có AdminHeader và AdminSidebar, nội dung hiển thị trong vùng main bên phải.
 */
export const AdminProfileLayout: React.FC = () => {
  const [isSidebarOpen, setIsSidebarOpen] = useState<boolean>(false);
  const location = useLocation();

  // Tự động đóng Drawer trên mobile khi chuyển route
  useEffect(() => {
    setIsSidebarOpen(false);
  }, [location.pathname]);

  return (
    <div className="h-screen flex flex-col bg-slate-100 text-slate-800 overflow-hidden">
      <AdminHeader
        onToggleSidebar={() => setIsSidebarOpen((prev: boolean) => !prev)}
        isSidebarOpen={isSidebarOpen}
      />
      <div className="flex-1 flex overflow-hidden relative">
        <AdminSidebar
          isOpen={isSidebarOpen}
          onClose={() => setIsSidebarOpen(false)}
        />
        <main className="flex-1 min-w-0 w-full h-full overflow-y-auto overflow-x-hidden p-3.5 sm:p-6 lg:p-8">
          <OpsBreadcrumb />
          <Outlet />
        </main>
      </div>
    </div>
  );
};

export default AdminProfileLayout;
