/**
 * Base path khu vực vận hành theo vai trò.
 * ADMIN dùng /admin; MANAGER dùng /manager. API backend vẫn là /api/v1/admin/*.
 */
export const getOpsBasePath = (role?: string): '/admin' | '/manager' =>
  role === 'ADMIN' ? '/admin' : '/manager';

export const getOpsProfilePath = (role?: string): string => `${getOpsBasePath(role)}/profile`;
