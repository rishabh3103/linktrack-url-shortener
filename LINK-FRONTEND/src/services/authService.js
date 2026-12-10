import { apiClient } from './api';

export const authService = {
  async register(payload) {
    const { data } = await apiClient.post('/api/auth/register', payload);
    return data.data;
  },

  async login(payload) {
    const { data } = await apiClient.post('/api/auth/login', payload);
    return data.data;
  },

  async me() {
    const { data } = await apiClient.get('/api/auth/me');
    return data.data;
  },

  async logout() {
    await apiClient.post('/api/auth/logout');
  },

  async changePassword(payload) {
    const { data } = await apiClient.post('/api/auth/change-password', payload);
    return data.data;
  },
};
