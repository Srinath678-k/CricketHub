import { apiClient } from '../apiClient';

export async function updateMatchAvailabilityApi(matchId, payload) {
  const { data } = await apiClient.put(`/matches/${matchId}/availability`, payload);
  return data?.data;
}

export async function fetchMatchAvailabilityApi(matchId) {
  const { data } = await apiClient.get(`/matches/${matchId}/availability`);
  return data?.data || [];
}

export async function fetchPlayingXiApi(matchId) {
  const { data } = await apiClient.get(`/matches/${matchId}/playing-xi`);
  return data?.data || [];
}

export async function setPlayingXiApi(matchId, payload) {
  const { data } = await apiClient.put(`/matches/${matchId}/playing-xi`, payload);
  return data?.data;
}
