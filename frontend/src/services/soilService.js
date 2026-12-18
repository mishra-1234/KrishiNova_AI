import apiClient from './apiClient';

export const soilService = {
  async getAll(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/soil', { params: { page, size } });
    return data;
  },

  async getById(id) {
    const { data } = await apiClient.get(`/api/soil/${id}`);
    return data;
  },

  async getByFarm(farmId) {
    const { data } = await apiClient.get(`/api/soil/farm/${farmId}`);
    return data;
  },

  async create(payload) {
    const { data } = await apiClient.post('/api/soil', payload);
    return data;
  },

  async update(id, payload) {
    const { data } = await apiClient.put(`/api/soil/${id}`, payload);
    return data;
  },

  async remove(id) {
    const { data } = await apiClient.delete(`/api/soil/${id}`);
    return data;
  },
};
