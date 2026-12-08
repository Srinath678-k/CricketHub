import { apiClient } from '../apiClient';

export async function fetchCommunityPostsApi(params = {}) {
  const { data } = await apiClient.get('/community/posts', { params });
  return data?.data;
}

export async function createCommunityPostApi(payload) {
  const { data } = await apiClient.post('/community/posts', payload);
  return data?.data;
}

export async function toggleLikePostApi(postId) {
  const { data } = await apiClient.post(`/community/posts/${postId}/like`);
  return data?.data;
}

export async function addCommentPostApi(postId, content) {
  const { data } = await apiClient.post(`/community/posts/${postId}/comments`, { content });
  return data?.data;
}

export async function deleteCommunityPostApi(postId) {
  const { data } = await apiClient.delete(`/community/posts/${postId}`);
  return data;
}

export async function updateCommunityPostApi(postId, payload) {
  const { data } = await apiClient.put(`/community/posts/${postId}`, payload);
  return data?.data;
}

export async function deleteCommunityCommentApi(postId, commentId) {
  const { data } = await apiClient.delete(`/community/posts/${postId}/comments/${commentId}`);
  return data;
}

export async function uploadCommunityImageApi(file) {
  const formData = new FormData();
  formData.append('file', file);
  const { data } = await apiClient.post('/uploads/community-image', formData, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
  return data?.data;
}
