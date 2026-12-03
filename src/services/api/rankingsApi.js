import { apiClient } from '../apiClient';

export async function fetchBattingRankings(params = {}) {
  const { data } = await apiClient.get('/rankings/batting', { params });
  return data?.data;
}

export async function fetchBowlingRankings(params = {}) {
  const { data } = await apiClient.get('/rankings/bowling', { params });
  return data?.data;
}

export async function fetchAllRounderRankings(params = {}) {
  const { data } = await apiClient.get('/rankings/all-rounders', { params });
  return data?.data;
}

export async function fetchTopPerformers(params = {}) {
  const { data } = await apiClient.get('/rankings/top-performers', { params });
  return data?.data;
}

export async function comparePlayersApi(playerIds, params = {}) {
  const { data } = await apiClient.get('/players/compare', {
    params: {
      playerIds: playerIds.join(','),
      ...params,
    },
  });
  return data?.data;
}

export async function fetchPlayerRankingHistory(id, params = {}) {
  const { data } = await apiClient.get(`/players/${id}/ranking-history`, { params });
  return data?.data;
}
