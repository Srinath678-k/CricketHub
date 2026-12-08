import axios from 'axios';

function normalizeApiBaseUrl(rawUrl) {
  const trimmed = (rawUrl || '').trim().replace(/\/+$/, '');
  if (!trimmed) return '';
  return trimmed.endsWith('/api') ? trimmed : `${trimmed}/api`;
}

const configuredUrl = normalizeApiBaseUrl(import.meta.env.VITE_API_BASE_URL);
export const IS_BACKEND_CONFIGURED = Boolean(configuredUrl) || !import.meta.env.PROD;

export const API_BASE_URL =
  configuredUrl || (!import.meta.env.PROD ? 'http://localhost:8080/api' : '');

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
  if (!IS_BACKEND_CONFIGURED) {
    return Promise.reject({
      isBackendUnconfigured: true,
      normalizedMessage:
        'Production backend URL (VITE_API_BASE_URL) is not configured. Static GitHub Pages cannot host Spring Boot or MySQL.',
    });
  }
  if (inMemoryBearerToken) {
    config.headers.Authorization = `Bearer ${inMemoryBearerToken}`;
  }
  return config;
});

apiClient.interceptors.response.use(
  (response) => response,
  (error) => {
    if (error?.isBackendUnconfigured) {
      return Promise.reject(error);
    }
    const status = error.response?.status || 0;
    const data = error.response?.data;

    if (status === 401 && typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('crickethub:unauthorized'));
    }

    error.normalizedMessage = !error.response
      ? 'Unable to reach the CricketHub server. Ensure the Spring Boot backend and MySQL are running, then refresh.'
      : data?.message || 'Request failed. Please try again.';
    error.fieldErrors = data?.errors || {};
    error.statusCode = status;

    return Promise.reject(error);
  }
);

export async function checkBackendHealth() {
  if (!IS_BACKEND_CONFIGURED) {
    throw {
      isBackendUnconfigured: true,
      normalizedMessage:
        'Production backend URL (VITE_API_BASE_URL) is not configured.',
    };
  }
  const response = await apiClient.get('/health');
  return response.data;
}
