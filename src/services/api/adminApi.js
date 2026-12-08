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

export async function fetchAdminPostsApi(params = {}) {
  const { data } = await apiClient.get('/admin/posts', { params });
  return data?.data || { items: [], page: 0, size: 30, totalElements: 0, totalPages: 0, last: true };
}

export async function adminDeletePostApi(postId) {
  const { data } = await apiClient.delete(`/admin/posts/${postId}`);
  return data;
}

export async function adminDeleteCommentApi(commentId) {
  const { data } = await apiClient.delete(`/admin/comments/${commentId}`);
  return data;
}

export async function fetchAdminAuditLogsApi() {
  const { data } = await apiClient.get('/admin/audit-logs');
  return data?.data || [];
}
