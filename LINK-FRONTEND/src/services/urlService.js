import { apiClient } from './api';

export const urlService = {
  async createUrl(payload) {
    const { data } = await apiClient.post('/api/urls', payload);
    return data.data;
  },

  async listUrls(params = {}) {
    const { data } = await apiClient.get('/api/urls', { params });
    return data.data;
  },

  async getUrl(id) {
    const { data } = await apiClient.get(`/api/urls/${id}`);
    return data.data;
  },

  async updateUrl(id, payload) {
    const { data } = await apiClient.put(`/api/urls/${id}`, payload);
    return data.data;
  },

  async updateStatus(id, active) {
    const { data } = await apiClient.patch(`/api/urls/${id}/status`, { active });
    return data.data;
  },

  async deleteUrl(id) {
    const { data } = await apiClient.delete(`/api/urls/${id}`);
    return data;
  },

  async getUrlAnalytics(id, range = '30d') {
    const { data } = await apiClient.get(`/api/urls/${id}/analytics`, {
      params: { range },
    });
    return data.data;
  },

  async fetchQrBlob(id, { size = 300, download = false } = {}) {
    const response = await apiClient.get(`/api/urls/${id}/qr`, {
      params: { size, download },
      responseType: 'blob',
    });
    return response.data;
  },
};
