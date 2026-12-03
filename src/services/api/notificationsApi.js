import { apiClient } from '../apiClient';

export const PHASE15_NOTIFICATION_TYPES = [
  { value: 'MATCH_STARTING_SOON', label: 'Match Starting Soon' },
  { value: 'MATCH_STARTED', label: 'Match Started' },
  { value: 'WICKET', label: 'Wicket' },
  { value: 'BOUNDARY', label: 'Boundary' },
  { value: 'FIFTY', label: 'Fifty' },
  { value: 'CENTURY', label: 'Century' },
  { value: 'INNINGS_COMPLETED', label: 'Innings Completed' },
  { value: 'MATCH_COMPLETED', label: 'Match Completed' },
  { value: 'MATCH_RESULT', label: 'Match Result' },
  { value: 'TOURNAMENT_UPDATE', label: 'Tournament Update' },
  { value: 'FAVORITE_TEAM_UPDATE', label: 'Favorite Team Update' },
  { value: 'FAVORITE_PLAYER_UPDATE', label: 'Favorite Player Update' },
  { value: 'COMMUNITY_INTERACTION', label: 'Community Interaction' },
];

export async function fetchNotificationsApi(category) {
  const params = category && category !== 'All' ? { category } : undefined;
  const { data } = await apiClient.get('/notifications', { params });
  return data?.data || [];
}

export async function fetchUnreadCountApi() {
  const { data } = await apiClient.get('/notifications/unread-count');
  return data?.data?.unreadCount ?? 0;
}

export async function markNotificationReadApi(id) {
  const { data } = await apiClient.put(`/notifications/${id}/read`);
  return data?.data;
}

export async function markAllNotificationsReadApi() {
  const { data } = await apiClient.put('/notifications/read-all');
  return data;
}

export async function deleteNotificationApi(id) {
  const { data } = await apiClient.delete(`/notifications/${id}`);
  return data;
}

export async function fetchNotificationPreferencesApi() {
  const { data } = await apiClient.get('/notification-preferences');
  return data?.data;
}

export async function updateNotificationPreferencesApi(preferences) {
  const { data } = await apiClient.put('/notification-preferences', preferences);
  return data?.data;
}

export async function fetchFollowingApi() {
  const { data } = await apiClient.get('/users/me/following');
  return data?.data || { teams: [], players: [] };
}

export async function followTeamApi(teamId) {
  const { data } = await apiClient.post(`/users/me/follow/teams/${teamId}`);
  return data?.data;
}

export async function unfollowTeamApi(teamId) {
  const { data } = await apiClient.delete(`/users/me/follow/teams/${teamId}`);
  return data?.data;
}

export async function followPlayerApi(playerId) {
  const { data } = await apiClient.post(`/users/me/follow/players/${playerId}`);
  return data?.data;
}

export async function unfollowPlayerApi(playerId) {
  const { data } = await apiClient.delete(`/users/me/follow/players/${playerId}`);
  return data?.data;
}
