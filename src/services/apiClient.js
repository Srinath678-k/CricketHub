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

const TOKEN_STORAGE_KEY = 'crickethub_access_token';

function readStoredToken() {
  try {
    if (typeof window !== 'undefined' && window.sessionStorage) {
      return window.sessionStorage.getItem(TOKEN_STORAGE_KEY) || null;
    }
  } catch {
    // Ignore sessionStorage errors (e.g. private browsing restrictions)
  }
  return null;
}

let inMemoryBearerToken = readStoredToken();

export function hydrateBearerToken() {
  if (!inMemoryBearerToken) {
    inMemoryBearerToken = readStoredToken();
  }
  return inMemoryBearerToken;
}

export function setBearerToken(token) {
  inMemoryBearerToken = token || null;
  try {
    if (typeof window !== 'undefined' && window.sessionStorage) {
      if (inMemoryBearerToken) {
        window.sessionStorage.setItem(TOKEN_STORAGE_KEY, inMemoryBearerToken);
      } else {
        window.sessionStorage.removeItem(TOKEN_STORAGE_KEY);
      }
    }
  } catch {
    // Ignore sessionStorage errors
  }
}

export function getBearerToken() {
  return inMemoryBearerToken;
}

export const apiClient = axios.create({
  baseURL: API_BASE_URL,
  timeout: 25000,
  withCredentials: true,
  headers: {
    'Content-Type': 'application/json',
  },
});

const MAX_GET_RETRIES = 2;
let activeSlowRequests = 0;

function emitWakingState(waking) {
  if (typeof window !== 'undefined') {
    window.dispatchEvent(new CustomEvent('crickethub:server-waking', { detail: { waking } }));
  }
}

function attachSlowTimer(config) {
  if (typeof window === 'undefined' || config._slowTimerAttached) return;
  config._slowTimerAttached = true;
  config._slowTimerId = window.setTimeout(() => {
    config._countedAsSlow = true;
    activeSlowRequests += 1;
    if (activeSlowRequests === 1) {
      emitWakingState(true);
    }
  }, 3000);
}

function clearSlowTimer(config) {
  if (typeof window === 'undefined' || !config) return;
  if (config._slowTimerId) {
    window.clearTimeout(config._slowTimerId);
    config._slowTimerId = null;
  }
  if (config._countedAsSlow) {
    config._countedAsSlow = false;
    activeSlowRequests = Math.max(0, activeSlowRequests - 1);
    if (activeSlowRequests === 0) {
      emitWakingState(false);
    }
  }
}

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
  attachSlowTimer(config);
  return config;
});

apiClient.interceptors.response.use(
  (response) => {
    clearSlowTimer(response.config);
    return response;
  },
  async (error) => {
    const config = error?.config;
    if (error?.isBackendUnconfigured) {
      return Promise.reject(error);
    }

    const status = error.response?.status || 0;
    const isGet = (config?.method || '').toLowerCase() === 'get';
    const isTransientColdStart = !error.response || status === 502 || status === 503 || status === 504;

    if (config && isGet && isTransientColdStart) {
      config._retryCount = config._retryCount || 0;
      if (config._retryCount < MAX_GET_RETRIES) {
        config._retryCount += 1;
        emitWakingState(true);
        const delayMs = config._retryCount * 1500;
        await new Promise((resolve) => setTimeout(resolve, delayMs));
        return apiClient.request(config);
      }
    }

    clearSlowTimer(config);
    const data = error.response?.data;

    if (status === 401 && typeof window !== 'undefined') {
      window.dispatchEvent(new CustomEvent('crickethub:unauthorized'));
    }

    const rawMsg = data?.message || '';
    const isGenericForbidden =
      status === 403 &&
      (!rawMsg || /^(access denied|forbidden)$/i.test(rawMsg.trim()));
    const friendlyForbiddenMsg = isGenericForbidden
      ? (config?.url || '').includes('/tournaments')
        ? 'Only the organizer of this tournament can do this.'
        : 'Only the owner or an admin can perform this action.'
      : rawMsg;

    if (status === 403 && typeof window !== 'undefined') {
      window.dispatchEvent(
        new CustomEvent('crickethub:forbidden', {
          detail: { message: friendlyForbiddenMsg },
        })
      );
    }

    error.normalizedMessage = !error.response
      ? 'Server is still waking up or unreachable. Please wait a moment and try again.'
      : (status === 403 ? friendlyForbiddenMsg : rawMsg) || 'Request failed. Please try again.';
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
