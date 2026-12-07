import axios from 'axios';

export const API_BASE_URL = import.meta.env.VITE_API_BASE_URL || '/api';

const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 180000,
});

export function extractErrorMessage(error) {
  if (error?.response?.data) {
    const data = error.response.data;
    if (typeof data === 'object') {
      if (data.message) return data.message;
      if (data.error) return data.error;
      if (Array.isArray(data.details) && data.details.length > 0) {
        return data.details.join(', ');
      }
    }
    if (typeof data === 'string' && data.trim().length > 0 && !data.trim().startsWith('<')) {
      return data;
    }
  }
  if (error?.response?.status === 500 && !error?.response?.data?.message) {
    return 'Unable to reach the backend server on port 8080. Please ensure Spring Boot and MySQL are running.';
  }
  if (error?.code === 'ERR_NETWORK' || error?.message === 'Network Error') {
    return 'Cannot connect to the backend server. Please verify the Spring Boot backend is running on port 8080.';
  }
  if (error?.message) return error.message;
  return 'An unexpected error occurred while communicating with the server.';
}

export async function getHealth() {
  const response = await apiClient.get('/health');
  return response.data;
}

export async function uploadExcelFile(file, onUploadProgress) {
  const formData = new FormData();
  formData.append('file', file);

  const response = await apiClient.post('/files/upload', formData, {
    onUploadProgress: (progressEvent) => {
      if (onUploadProgress && progressEvent.total) {
        const percent = Math.round((progressEvent.loaded * 100) / progressEvent.total);
        onUploadProgress(percent);
      }
    },
  });
  return response.data;
}

export async function getWorkbookInfo(fileId) {
  const response = await apiClient.get(`/files/${fileId}/workbook`);
  return response.data;
}

export async function convertToPdf(fileId, conversionRequest) {
  const response = await apiClient.post(`/conversions/${fileId}/convert`, conversionRequest);
  return response.data;
}

export async function getConversion(conversionId) {
  const response = await apiClient.get(`/conversions/${conversionId}`);
  return response.data;
}

export async function getConversionHistory() {
  const response = await apiClient.get('/conversions/history');
  return response.data;
}

export async function deleteConversionHistory(conversionId) {
  const response = await apiClient.delete(`/conversions/history/${conversionId}`);
  return response.data;
}

export function getPreviewUrl(conversionId, sheetIndex = null) {
  const base = `${API_BASE_URL}/conversions/${conversionId}/preview`;
  return sheetIndex !== null && sheetIndex !== undefined ? `${base}?sheetIndex=${sheetIndex}` : base;
}

export function getDownloadUrl(conversionId, sheetIndex = null) {
  const base = `${API_BASE_URL}/conversions/${conversionId}/download`;
  return sheetIndex !== null && sheetIndex !== undefined ? `${base}?sheetIndex=${sheetIndex}` : base;
}

export default apiClient;
