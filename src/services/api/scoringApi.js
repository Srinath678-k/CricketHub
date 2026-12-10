import { apiClient } from '../apiClient';

export async function fetchLiveScore(matchId) {
  const { data } = await apiClient.get(`/matches/${matchId}/live-score`);
  return data?.data;
}

export async function startInningsApi(matchId, payload) {
  const { data } = await apiClient.post(`/matches/${matchId}/innings/start`, payload);
  return data?.data;
}

export async function recordDeliveryApi(inningsId, payload) {
  const { data } = await apiClient.post(`/innings/${inningsId}/deliveries`, payload);
  return data?.data;
}

export async function undoDeliveryApi(inningsId) {
  const { data } = await apiClient.post(`/innings/${inningsId}/undo`);
  return data?.data;
}

export async function fetchInningsScorecard(inningsId) {
  const { data } = await apiClient.get(`/innings/${inningsId}/scorecard`);
  return data?.data;
}

export async function completeInningsApi(inningsId) {
  const { data } = await apiClient.post(`/innings/${inningsId}/complete`);
  return data?.data;
}

export async function completeMatchApi(matchId) {
  const { data } = await apiClient.post(`/matches/${matchId}/complete`);
  return data?.data;
}

export async function updateActivePlayersApi(inningsId, payload) {
  const { data } = await apiClient.patch(`/innings/${inningsId}/active-players`, payload);
  return data?.data;
}
