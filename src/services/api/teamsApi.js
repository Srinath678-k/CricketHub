import { apiClient } from '../apiClient';

export async function fetchTeams(params = {}) {
  const { data } = await apiClient.get('/teams', { params });
  return data?.data;
}

export async function fetchTeamById(id) {
  const { data } = await apiClient.get(`/teams/${id}`);
  return data?.data;
}

export async function createTeamApi(payload) {
  const { data } = await apiClient.post('/teams', payload);
  return data?.data;
}

export async function updateTeamApi(id, payload) {
  const { data } = await apiClient.put(`/teams/${id}`, payload);
  return data?.data;
}

export async function deleteTeamApi(id) {
  const { data } = await apiClient.delete(`/teams/${id}`);
  return data;
}
