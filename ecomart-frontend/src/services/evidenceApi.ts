import axiosClient from '../lib/axiosClient';
import { ApiResponse, EvidenceUploadResponse } from '../types';

/**
 * Service upload ảnh bằng chứng (Evidence Media API — Phase 3)
 * Axios tự bỏ Content-Type application/json khi body là FormData
 * để trình duyệt tự gán multipart boundary.
 */
export const evidenceApi = {
  /**
   * Upload ảnh bằng chứng (JPG/PNG/WEBP, tối đa 5MB/file)
   */
  upload: (file: File): Promise<ApiResponse<EvidenceUploadResponse>> => {
    const formData = new FormData();
    formData.append('file', file);
    return axiosClient.post('/media/evidence/upload', formData);
  },

  /**
   * Xác nhận storageKey thuộc current user (idempotent)
   */
  complete: (storageKey: string): Promise<ApiResponse<EvidenceUploadResponse>> =>
    axiosClient.post('/media/evidence/complete', { storageKey }),
};

export default evidenceApi;