import { apiClient } from '../apiClient';

export async function fetchAdminOverviewApi() {
  const { data } = await apiClient.get('/admin/overview');
  return data?.data;
}

export async function fetchAdminUsersApi(search) {
  const { data } = await apiClient.get('/admin/users', {
    params: search ? { search } : undefined,
  });
  return data?.data || [];
}

export async function updateAdminUserStatusApi(userId, active) {
  const { data } = await apiClient.put(`/admin/users/${userId}/status`, { active });
  return data?.data;
}

export async function updateAdminUserRoleApi(userId, role) {
  const { data } = await apiClient.put(`/admin/users/${userId}/role`, { role });
  return data?.data;
}

export async function adminDeleteTeamApi(teamId) {
  const { data } = await apiClient.delete(`/admin/teams/${teamId}`);
  return data;
}

export async function adminDeleteMatchApi(matchId) {
  const { data } = await apiClient.delete(`/admin/matches/${matchId}`);
  return data;
}

export async function adminDeleteTournamentApi(tournamentId) {
  const { data } = await apiClient.delete(`/admin/tournaments/${tournamentId}`);
  return data;
}
