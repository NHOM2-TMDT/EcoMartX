/**
 * Backend trả url tương đối (/uploads/...) cho ảnh bằng chứng (Phase 3).
 * Ghép origin backend từ VITE_API_BASE_URL để hiển thị được.
 */
const API_BASE_URL: string =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8081/api/v1';

const API_ORIGIN: string = API_BASE_URL.replace(/\/api\/v1\/?$/, '');

export const resolveMediaUrl = (url?: string): string => {
  if (!url) return '';
  if (/^https?:\/\//.test(url)) return url;
  return `${API_ORIGIN}${url.startsWith('/') ? '' : '/'}${url}`;
};