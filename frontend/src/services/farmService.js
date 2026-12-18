import apiClient from './apiClient';

export const farmService = {
  async getAll() {
    const { data } = await apiClient.get('/api/farms');
    return data;
  },

  async getById(id) {
    const { data } = await apiClient.get(`/api/farms/${id}`);
    return data;
  },

  async create(payload) {
    const { data } = await apiClient.post('/api/farms', payload);
    return data;
  },

  async update(id, payload) {
    const { data } = await apiClient.put(`/api/farms/${id}`, payload);
    return data;
  },

  async remove(id) {
    const { data } = await apiClient.delete(`/api/farms/${id}`);
    return data;
  },
};
