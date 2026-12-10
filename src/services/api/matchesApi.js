import { apiClient } from '../apiClient';

export async function fetchMatches(params = {}) {
  const { data } = await apiClient.get('/matches', { params });
  return data?.data;
}

export async function fetchMatchById(id) {
  const { data } = await apiClient.get(`/matches/${id}`);
  return data?.data;
}

export async function createMatchApi(payload) {
  const { data } = await apiClient.post('/matches', payload);
  return data?.data;
}

export async function updateMatchApi(id, payload) {
  const { data } = await apiClient.put(`/matches/${id}`, payload);
  return data?.data;
}

export async function deleteMatchApi(id) {
  const { data } = await apiClient.delete(`/matches/${id}`);
  return data;
}

export async function updateMatchStatusApi(id, status, reason) {
  const { data } = await apiClient.patch(`/matches/${id}/status`, { status, reason });
  return data?.data;
}

export async function fetchMyLiveMatches() {
  const { data } = await apiClient.get('/matches/my-live');
  return data?.data || [];
}

export async function setPlayerOfTheMatchApi(id, playerOfTheMatch) {
  const { data } = await apiClient.patch(`/matches/${id}/player-of-the-match`, {
    playerOfTheMatch,
  });
  return data?.data;
}
