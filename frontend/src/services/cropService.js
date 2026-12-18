import apiClient from './apiClient';

export const cropService = {
  async getCrops({ season, page = 0, size = 50 } = {}) {
    const params = { page, size };
    if (season) params.season = season;
    const { data } = await apiClient.get('/api/crops', { params });
    return data;
  },

  async getCropById(id) {
    const { data } = await apiClient.get(`/api/crops/${id}`);
    return data;
  },

  async getCropCycles(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/crop-cycles', { params: { page, size } });
    return data;
  },

  async getCropCycleById(id) {
    const { data } = await apiClient.get(`/api/crop-cycles/${id}`);
    return data;
  },

  async createCropCycle(payload) {
    const { data } = await apiClient.post('/api/crop-cycles', payload);
    return data;
  },

  async updateCropCycle(id, payload) {
    const { data } = await apiClient.put(`/api/crop-cycles/${id}`, payload);
    return data;
  },

  async deleteCropCycle(id) {
    const { data } = await apiClient.delete(`/api/crop-cycles/${id}`);
    return data;
  },
};
