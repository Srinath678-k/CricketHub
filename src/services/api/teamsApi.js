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

export async function setTeamStatusApi(id, active) {
  const { data } = await apiClient.patch(`/teams/${id}/status`, { active });
  return data?.data;
}

export async function fetchTeamSquadApi(id, params = {}) {
  const { data } = await apiClient.get(`/teams/${id}/squad`, { params });
  return data?.data || [];
}

export async function addSquadMemberApi(teamId, payload) {
  const { data } = await apiClient.post(`/teams/${teamId}/squad`, payload);
  return data?.data;
}

export async function removeSquadMemberApi(teamId, playerId) {
  const { data } = await apiClient.delete(`/teams/${teamId}/squad/${playerId}`);
  return data?.data;
}

export async function assignTeamLeadershipApi(teamId, payload) {
  const { data } = await apiClient.put(`/teams/${teamId}/leadership`, payload);
  return data?.data;
}
