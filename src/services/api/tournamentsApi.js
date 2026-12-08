import { apiClient } from '../apiClient';

export async function fetchTournaments(params = {}) {
  const { data } = await apiClient.get('/tournaments', { params });
  return data?.data;
}

export async function fetchTournamentById(id) {
  const { data } = await apiClient.get(`/tournaments/${id}`);
  return data?.data;
}

export async function createTournamentApi(payload) {
  const { data } = await apiClient.post('/tournaments', payload);
  return data?.data;
}

export async function updateTournamentApi(id, payload) {
  const { data } = await apiClient.put(`/tournaments/${id}`, payload);
  return data?.data;
}

export async function deleteTournamentApi(id) {
  const { data } = await apiClient.delete(`/tournaments/${id}`);
  return data;
}

export async function fetchTournamentFixturesApi(tournamentId, params = {}) {
  const { data } = await apiClient.get(`/tournaments/${tournamentId}/fixtures`, { params });
  return data?.data || [];
}

export async function createTournamentFixtureApi(tournamentId, payload) {
  const { data } = await apiClient.post(`/tournaments/${tournamentId}/fixtures`, payload);
  return data?.data;
}

export async function updateFixtureApi(fixtureId, payload) {
  const { data } = await apiClient.put(`/fixtures/${fixtureId}`, payload);
  return data?.data;
}

export async function deleteFixtureApi(fixtureId) {
  const { data } = await apiClient.delete(`/fixtures/${fixtureId}`);
  return data;
}

export async function fetchTournamentPointsTableApi(tournamentId) {
  const { data } = await apiClient.get(`/tournaments/${tournamentId}/points-table`);
  return data?.data;
}

export async function fetchTournamentStandingsApi(tournamentId) {
  const { data } = await apiClient.get(`/tournaments/${tournamentId}/standings`);
  return data?.data;
}

export async function fetchTournamentOverviewApi(tournamentId) {
  const { data } = await apiClient.get(`/tournaments/${tournamentId}/overview`);
  return data?.data;
}

export async function fetchTournamentBracketApi(tournamentId) {
  const { data } = await apiClient.get(`/tournaments/${tournamentId}/bracket`);
  return data?.data;
}

export async function fetchUpcomingFixturesApi() {
  const { data } = await apiClient.get('/fixtures/upcoming');
  return data?.data || [];
}

export async function fetchLiveFixturesApi() {
  const { data } = await apiClient.get('/fixtures/live');
  return data?.data || [];
}

export async function fetchCompletedFixturesApi() {
  const { data } = await apiClient.get('/fixtures/completed');
  return data?.data || [];
}

export async function setTournamentStatusApi(id, status) {
  const { data } = await apiClient.patch(`/tournaments/${id}/status`, { status });
  return data?.data;
}

export async function fetchTournamentRegistrationsApi(id) {
  const { data } = await apiClient.get(`/tournaments/${id}/teams`);
  return data?.data || [];
}

export async function registerTeamForTournamentApi(id, teamId) {
  const { data } = await apiClient.post(`/tournaments/${id}/teams/register`, { teamId });
  return data?.data;
}

export async function reviewTournamentRegistrationApi(id, teamId, status) {
  const { data } = await apiClient.patch(`/tournaments/${id}/teams/${teamId}/status`, { status });
  return data?.data;
}

export async function previewTournamentFixturesApi(id, payload) {
  const { data } = await apiClient.post(`/tournaments/${id}/fixtures/preview`, payload);
  return data?.data;
}

export async function generateTournamentFixturesApi(id, payload) {
  const { data } = await apiClient.post(`/tournaments/${id}/fixtures/generate`, payload);
  return data?.data || [];
}

export async function recalculateTournamentStandingsApi(id) {
  const { data } = await apiClient.post(`/tournaments/${id}/standings/recalculate`);
  return data?.data;
}

export async function advanceKnockoutRoundApi(id, payload = {}) {
  const { data } = await apiClient.post(`/tournaments/${id}/knockout/advance`, payload);
  return data?.data || [];
}
