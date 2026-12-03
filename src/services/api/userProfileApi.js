import { API_BASE_URL, apiClient } from '../apiClient';

export function resolveUploadUrl(url) {
  if (!url) return '';
  if (url.startsWith('http://') || url.startsWith('https://') || url.startsWith('data:')) {
    return url;
  }
  const backendOrigin = API_BASE_URL.replace(/\/api\/?$/, '');
  return `${backendOrigin}${url.startsWith('/') ? '' : '/'}${url}`;
}

export async function fetchMyProfileApi() {
  const { data } = await apiClient.get('/users/me');
  return data?.data;
}

export async function updateMyProfileApi(payload) {
  const { data } = await apiClient.put('/users/me', payload);
  return data?.data;
}

export async function uploadProfilePictureApi(file, onProgress) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post('/users/me/profile-picture', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (evt) => {
      if (onProgress && evt.total) {
        onProgress(Math.round((evt.loaded * 100) / evt.total));
      }
    },
  });
  return data?.data;
}

export async function removeProfilePictureApi() {
  const { data } = await apiClient.delete('/users/me/profile-picture');
  return data?.data;
}

export async function uploadCoverImageApi(file, onProgress) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post('/users/me/cover-image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
    onUploadProgress: (evt) => {
      if (onProgress && evt.total) {
        onProgress(Math.round((evt.loaded * 100) / evt.total));
      }
    },
  });
  return data?.data;
}

export async function removeCoverImageApi() {
  const { data } = await apiClient.delete('/users/me/cover-image');
  return data?.data;
}

export async function changePasswordApi(payload) {
  const { data } = await apiClient.put('/users/me/change-password', payload);
  return data;
}

export async function fetchMyDashboardApi() {
  const { data } = await apiClient.get('/users/me/dashboard');
  return data?.data;
}

export async function fetchPersonalizedFeedApi(filter = 'ALL') {
  const { data } = await apiClient.get('/users/me/feed', { params: { filter } });
  return data?.data;
}

export async function fetchUserPreferencesApi() {
  const { data } = await apiClient.get('/users/me/preferences');
  return data?.data;
}

export async function updateUserPreferencesApi(payload) {
  const { data } = await apiClient.put('/users/me/preferences', payload);
  return data?.data;
}

export async function fetchUserActivityApi() {
  const { data } = await apiClient.get('/users/me/activity');
  return data?.data || [];
}

export async function recordUserActivityApi(payload) {
  const { data } = await apiClient.post('/users/me/activity', payload);
  return data?.data;
}

export async function clearUserActivityApi() {
  const { data } = await apiClient.delete('/users/me/activity');
  return data;
}

export async function followTournamentApi(tournamentId) {
  const { data } = await apiClient.post(`/users/me/follow/tournaments/${tournamentId}`);
  return data?.data;
}

export async function unfollowTournamentApi(tournamentId) {
  const { data } = await apiClient.delete(`/users/me/follow/tournaments/${tournamentId}`);
  return data?.data;
}
