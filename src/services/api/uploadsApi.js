import { apiClient } from '../apiClient';

export async function uploadTeamLogoApi(file) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post('/uploads/team-logo', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data?.data?.url;
}

export async function uploadPlayerPhotoApi(file) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post('/uploads/player-photo', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data?.data?.url;
}
