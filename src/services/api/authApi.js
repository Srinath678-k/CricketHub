import { apiClient } from '../apiClient';

export async function registerUser(payload) {
  const { data } = await apiClient.post('/auth/register', payload);
  return data;
}

export async function loginUser(credentials) {
  const { data } = await apiClient.post('/auth/login', credentials);
  return data;
}

export async function fetchCurrentUser() {
  const { data } = await apiClient.get('/auth/me');
  return data;
}

export async function logoutUser() {
  const { data } = await apiClient.post('/auth/logout');
  return data;
}

export async function verifyEmailApi(token) {
  const { data } = await apiClient.post('/auth/verify-email', { token });
  return data;
}

export async function resendVerificationApi(email) {
  const { data } = await apiClient.post('/auth/resend-verification', { email });
  return data;
}

export async function forgotPasswordApi(email) {
  const { data } = await apiClient.post('/auth/forgot-password', { email });
  return data;
}

export async function resetPasswordApi(payload) {
  const { data } = await apiClient.post('/auth/reset-password', payload);
  return data;
}
