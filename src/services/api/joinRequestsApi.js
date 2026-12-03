import { apiClient } from '../apiClient';

export async function submitJoinRequestApi(teamId, payload = {}) {
  const { data } = await apiClient.post(`/teams/${teamId}/join-requests`, payload);
  return data?.data;
}

export async function fetchTeamJoinRequestsApi(teamId) {
  const { data } = await apiClient.get(`/teams/${teamId}/join-requests`);
  return data?.data || [];
}

export async function approveJoinRequestApi(requestId) {
  const { data } = await apiClient.put(`/join-requests/${requestId}/approve`);
  return data?.data;
}

export async function rejectJoinRequestApi(requestId) {
  const { data } = await apiClient.put(`/join-requests/${requestId}/reject`);
  return data?.data;
}

export async function fetchMyJoinRequestsApi() {
  const { data } = await apiClient.get('/me/join-requests');
  return data?.data || [];
}

export async function cancelJoinRequestApi(requestId) {
  const { data } = await apiClient.delete(`/join-requests/${requestId}`);
  return data;
}
