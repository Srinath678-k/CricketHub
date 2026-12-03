import { apiClient } from '../apiClient';

export async function fetchPlayers(params = {}) {
  const { data } = await apiClient.get('/players', { params });
  return data?.data;
}

export async function fetchPlayerById(id) {
  const { data } = await apiClient.get(`/players/${id}`);
  return data?.data;
}

export async function createPlayer(payload) {
  const { data } = await apiClient.post('/players', payload);
  return data?.data;
}

export async function updatePlayer(id, payload) {
  const { data } = await apiClient.put(`/players/${id}`, payload);
  return data?.data;
}

export async function deletePlayer(id) {
  const { data } = await apiClient.delete(`/players/${id}`);
  return data;
}

export async function fetchMyPlayerProfileApi() {
  const { data } = await apiClient.get('/players/me');
  return data?.data;
}

export async function saveMyPlayerProfileApi(payload) {
  const { data } = await apiClient.put('/players/me', payload);
  return data?.data;
}
