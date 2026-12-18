import apiClient from './apiClient';

export const adminService = {
  async getDashboard() {
    const { data } = await apiClient.get('/api/admin/dashboard');
    return data;
  },

  async getAllUsers() {
    const { data } = await apiClient.get('/api/admin/users');
    return data;
  },

  async getUserById(id) {
    const { data } = await apiClient.get(`/api/admin/users/${id}`);
    return data;
  },

  async updateUserStatus(id, active) {
    const { data } = await apiClient.put(`/api/admin/users/${id}/status`, { active });
    return data;
  },

  async getAllFarms(page = 0, size = 20) {
    const { data } = await apiClient.get('/api/admin/farms', { params: { page, size } });
    return data;
  },

  async getFarmById(id) {
    const { data } = await apiClient.get(`/api/admin/farms/${id}`);
    return data;
  },
};
