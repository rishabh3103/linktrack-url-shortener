import { apiClient } from './api';

export const dashboardService = {
  async getSummary() {
    const { data } = await apiClient.get('/api/dashboard/summary');
    return data.data;
  },

  async getClicks(range = '30d', granularity = 'daily') {
    const { data } = await apiClient.get('/api/dashboard/clicks', {
      params: { range, granularity },
    });
    return data.data;
  },

  async getTopLinks(limit = 5) {
    const { data } = await apiClient.get('/api/dashboard/top-links', {
      params: { limit },
    });
    return data.data;
  },

  async getReferrers(range = '30d') {
    const { data } = await apiClient.get('/api/dashboard/referrers', {
      params: { range },
    });
    return data.data;
  },

  async getDevices(range = '30d') {
    const { data } = await apiClient.get('/api/dashboard/devices', {
      params: { range },
    });
    return data.data;
  },

  async getBrowsers(range = '30d') {
    const { data } = await apiClient.get('/api/dashboard/browsers', {
      params: { range },
    });
    return data.data;
  },

  async getCountries(range = '30d') {
    const { data } = await apiClient.get('/api/dashboard/countries', {
      params: { range },
    });
    return data.data;
  },
};
