import axios from 'axios';

export const API_BASE_URL =
  import.meta.env.VITE_API_BASE_URL || 'http://localhost:8080/api';

let inMemoryBearerToken = null;

export function setBearerToken(token) {
  inMemoryBearerToken = token || null;
}

export function getBearerToken() {
  return inMemoryBearerToken;
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 10000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

apiClient.interceptors.request.use((config) => {
  if (inMemoryBearerToken) {
    config.headers.Authorization = `Bearer ${inMemoryBearerToken}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    const status = error.response?.status || 0;
    const data = error.response?.data;

    if (status === 401 && typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('crickethub:unauthorized'));
    }

    error.normalizedMessage = !error.response
      ? 'Unable to reach the CricketHub server. Start the backend (port 8080) and make sure MySQL is running, then refresh.'
      : data?.message || 'Request failed. Please try again.';
    error.fieldErrors = data?.errors || {};
    error.statusCode = status;

    return Promise.reject(error);
  }
);

export async function checkBackendHealth() {
  const response = await apiClient.get('/health');
  return response.data;
}
