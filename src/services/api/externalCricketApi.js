import { apiClient } from '../apiClient';

export async function fetchExternalStatusApi() {
  const { data } = await apiClient.get('/external/status');
  return data?.data;
}

export async function fetchExternalLiveMatchesApi() {
  const { data } = await apiClient.get('/external/matches/live');
  return data?.data;
}

export async function fetchExternalUpcomingMatchesApi() {
  const { data } = await apiClient.get('/external/matches/upcoming');
  return data?.data;
}

export async function fetchExternalMatchesApi() {
  const { data } = await apiClient.get('/external/matches');
  return data?.data;
}

export async function fetchExternalScorecardApi(externalId) {
  const { data } = await apiClient.get(`/external/matches/${encodeURIComponent(externalId)}/scorecard`);
  return data?.data;
}

export async function fetchExternalSeriesApi() {
  const { data } = await apiClient.get('/external/series');
  return data?.data;
}

export async function fetchExternalPlayersApi(search) {
  const { data } = await apiClient.get('/external/players', {
    params: search ? { search } : undefined,
  });
  return data?.data;
}
