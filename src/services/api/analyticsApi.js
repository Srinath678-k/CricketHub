import { apiClient } from '../apiClient';

export async function fetchPlayerStatistics(id, params = {}) {
  const { data } = await apiClient.get(`/players/${id}/statistics`, {
    params: { completedOnly: true, ...params },
  });
  return data?.data;
}

export async function fetchPlayerMatchHistory(id, params = {}) {
  const { data } = await apiClient.get(`/players/${id}/match-history`, { params });
  return data?.data || [];
}

export async function fetchPlayerMatchHistoryPaged(id, params = {}) {
  const { data } = await apiClient.get(`/players/${id}/match-history/paged`, { params });
  return data?.data;
}

export async function fetchMatchScorecard(id) {
  const { data } = await apiClient.get(`/matches/${id}/scorecard`);
  return data?.data;
}

export async function fetchMatchAnalysis(id) {
  const { data } = await apiClient.get(`/matches/${id}/analysis`);
  return data?.data;
}
